package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything the client needs to draw the HUD that only the server knows: the class phase, the running cooldowns and the
 * unlock level of each ability. Times are ticks of the world's clock, and the end of a phase is only given while it is
 * counting down, so this record stays equal from one tick to the next until something really changes.
 *
 * @param phaseEndsAt the tick an attunement ends at, or 0 in the other phases
 * @param phaseTotalTicks how long that attunement lasts in all, or 0 in the other phases
 * @param pactEndsAt the tick a running Crimson Pact ends at, or 0 when none is running
 * @param pactTotalTicks how long that pact lasts in all, or 0 when none is running
 * @param pactPower the power the running pact gives, rounded, or 0 when none is running
 * @param pactWeaponPower whether that power is Weapon Power (the Pact of the Blade pick) and not Otherworldly Power
 * @param guardEndsAt the tick the resistance from the player's own Crimson Flower burst (level 10) ends at, or 0 when it is not on
 * @param guardResistance the Weapon and Otherworldly Resistance it gives, rounded, or 0 when it is not on
 * @param unlockLevels the mastery level each ability key unlocks at, key 1 first
 * @param xpPermille how far through the current mastery level the player is, in thousandths, and 1000 at the top level
 */
public record HudState(Phase phase, Optional<ResourceLocation> heldClass, long phaseEndsAt, long phaseTotalTicks,
        Map<ResourceLocation, AbilityCooldown> cooldowns, int masteryLevel, List<Integer> unlockLevels, long pactEndsAt,
        long pactTotalTicks, int pactPower, boolean pactWeaponPower, long guardEndsAt, int guardResistance, int xpPermille) {

    /** At most this many cooldowns are read from a message, so a broken one cannot ask for a huge map. */
    private static final int MAX_COOLDOWNS = 64;

    public record AbilityCooldown(long readyAt, long totalTicks) {
    }

    /** At most this many unlock levels are read from a message. */
    private static final int MAX_UNLOCK_LEVELS = 8;

    public HudState {
        cooldowns = Map.copyOf(cooldowns);
        unlockLevels = List.copyOf(unlockLevels);
    }

    public static final StreamCodec<ByteBuf, HudState> STREAM_CODEC = StreamCodec.of(HudState::write, HudState::read);

    private static void write(ByteBuf raw, HudState state) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(raw);
        buffer.writeEnum(state.phase);
        buffer.writeOptional(state.heldClass, FriendlyByteBuf::writeResourceLocation);
        buffer.writeVarLong(state.phaseEndsAt);
        buffer.writeVarLong(state.phaseTotalTicks);
        buffer.writeVarInt(state.cooldowns.size());
        state.cooldowns.forEach((ability, cooldown) -> {
            buffer.writeResourceLocation(ability);
            buffer.writeVarLong(cooldown.readyAt);
            buffer.writeVarLong(cooldown.totalTicks);
        });
        buffer.writeVarInt(state.masteryLevel);
        buffer.writeVarInt(state.unlockLevels.size());
        state.unlockLevels.forEach(buffer::writeVarInt);
        buffer.writeVarLong(state.pactEndsAt);
        buffer.writeVarLong(state.pactTotalTicks);
        buffer.writeVarInt(state.pactPower);
        buffer.writeBoolean(state.pactWeaponPower);
        buffer.writeVarLong(state.guardEndsAt);
        buffer.writeVarInt(state.guardResistance);
        buffer.writeVarInt(state.xpPermille);
    }

    private static HudState read(ByteBuf raw) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(raw);
        Phase phase = buffer.readEnum(Phase.class);
        Optional<ResourceLocation> heldClass = buffer.readOptional(FriendlyByteBuf::readResourceLocation);
        long phaseEndsAt = buffer.readVarLong();
        long phaseTotalTicks = buffer.readVarLong();
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_COOLDOWNS) {
            throw new io.netty.handler.codec.DecoderException("too many cooldowns: " + count);
        }
        Map<ResourceLocation, AbilityCooldown> cooldowns = new HashMap<>();
        for (int index = 0; index < count; index++) {
            cooldowns.put(buffer.readResourceLocation(), new AbilityCooldown(buffer.readVarLong(), buffer.readVarLong()));
        }
        int masteryLevel = buffer.readVarInt();
        int levelCount = buffer.readVarInt();
        if (levelCount < 0 || levelCount > MAX_UNLOCK_LEVELS) {
            throw new io.netty.handler.codec.DecoderException("too many unlock levels: " + levelCount);
        }
        List<Integer> unlockLevels = new ArrayList<>();
        for (int index = 0; index < levelCount; index++) {
            unlockLevels.add(buffer.readVarInt());
        }
        return new HudState(phase, heldClass, phaseEndsAt, phaseTotalTicks, cooldowns, masteryLevel, unlockLevels,
                buffer.readVarLong(), buffer.readVarLong(), buffer.readVarInt(), buffer.readBoolean(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt());
    }
}
