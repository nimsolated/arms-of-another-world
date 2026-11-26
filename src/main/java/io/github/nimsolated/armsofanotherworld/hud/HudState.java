package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything the client needs to draw the HUD that only the server knows: the class phase, the running cooldowns and the
 * unlock level of the ultimate. Times are ticks of the world's clock, and the end of a phase is only given while it is
 * counting down, so this record stays equal from one tick to the next until something really changes.
 *
 * @param phaseEndsAt the tick an attunement or a swap lock ends at, or 0 in the other phases
 * @param phaseTotalTicks how long that attunement or lock lasts in all, or 0 in the other phases
 * @param pactEndsAt the tick a running Crimson Pact ends at, or 0 when none is running
 * @param pactTotalTicks how long that pact lasts in all, or 0 when none is running
 * @param pactPower the Otherworldly Power the running pact gives, rounded, or 0 when none is running
 * @param xpPermille how far through the current mastery level the player is, in thousandths, and 1000 at the top level
 */
public record HudState(Phase phase, Optional<ResourceLocation> heldClass, long phaseEndsAt, long phaseTotalTicks,
        Map<ResourceLocation, AbilityCooldown> cooldowns, int masteryLevel, int ultimateUnlockLevel, long pactEndsAt,
        long pactTotalTicks, int pactPower, int xpPermille) {

    /** At most this many cooldowns are read from a message, so a broken one cannot ask for a huge map. */
    private static final int MAX_COOLDOWNS = 64;

    public record AbilityCooldown(long readyAt, long totalTicks) {
    }

    public HudState {
        cooldowns = Map.copyOf(cooldowns);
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
        buffer.writeVarInt(state.ultimateUnlockLevel);
        buffer.writeVarLong(state.pactEndsAt);
        buffer.writeVarLong(state.pactTotalTicks);
        buffer.writeVarInt(state.pactPower);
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
        return new HudState(phase, heldClass, phaseEndsAt, phaseTotalTicks, cooldowns, buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarLong(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt());
    }
}
