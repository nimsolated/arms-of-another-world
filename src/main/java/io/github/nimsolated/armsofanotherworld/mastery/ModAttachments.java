package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {

    /** At most this many classes are read from a message of weapon looks, so a broken one cannot ask for a huge map. */
    private static final int MAX_LOOK_CLASSES = 64;

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /** Kept through death, and sent only to its owner: nobody else's client needs another player's mastery. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MasteryData>> MASTERY =
            REGISTER.register("mastery", () -> AttachmentType.builder(() -> MasteryData.EMPTY)
                    .serialize(MasteryData.CODEC)
                    .copyOnDeath()
                    .sync((holder, receiver) -> holder == receiver, MasteryData.STREAM_CODEC)
                    .build());

    /** The picks of every class, kept through death and sent only to the player they belong to, like the mastery itself. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PickData>> MASTERY_PICKS =
            REGISTER.register("mastery_picks", () -> AttachmentType.builder(() -> PickData.EMPTY)
                    .serialize(PickData.CODEC)
                    .copyOnDeath()
                    .sync((holder, receiver) -> holder == receiver, PickData.STREAM_CODEC)
                    .build());

    /**
     * The look of each class weapon of the player (class id to tier, see {@link WeaponLooks}). Sent to everyone who sees the player, who draw the
     * player's weapon with it; never saved, because it is worked out again from the mastery.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, Integer>>> WEAPON_LOOKS =
            REGISTER.register("weapon_looks", () -> AttachmentType.<Map<ResourceLocation, Integer>>builder(() -> Map.of())
                    // Everyone who sees the player and whose connection takes the message (a fake or test player's does not).
                    .sync((holder, receiver) -> Connections.canReceive(receiver, SyncAttachmentsPayload.TYPE),
                            ByteBufCodecs.<ByteBuf, ResourceLocation, Integer, Map<ResourceLocation, Integer>>map(HashMap::new, ResourceLocation.STREAM_CODEC,
                            ByteBufCodecs.VAR_INT, MAX_LOOK_CLASSES))
                    .build());

    private ModAttachments() {
    }
}
