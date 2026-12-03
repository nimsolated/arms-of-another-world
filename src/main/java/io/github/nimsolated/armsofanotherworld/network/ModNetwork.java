package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.framework.hud.DamageNumberText;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetStore;
import io.github.nimsolated.armsofanotherworld.hud.VisualStores;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Every message of the mod. The client's inputs go to the server and are handled on its main thread; the server's state, numbers and
 * effects go to the clients and are handled on theirs.
 */
public final class ModNetwork {

    /**
     * Raise it with every change to a message: one added, removed, or with its fields or their order changed. A client and a server of
     * different versions are then turned away at login with NeoForge's mismatch screen, instead of failing to read each other's messages.
     * 2: the stat sheet (#131) and the critical hit flag of damage numbers (#133).
     */
    private static final String PROTOCOL_VERSION = "2";
    private static final double SIDEWAYS_SPREAD_BLOCKS = 0.5;

    private ModNetwork() {
    }

    /** A number from a kind this version does not know is ignored, and so is every number while the setting is off. */
    private static void showDamageNumber(DamageNumberPayload payload, long now) {
        Optional<DamageNumberKind> kind = DamageNumberKind.byId(payload.kind());
        String text = DamageNumberText.format(payload.amount());
        if (kind.isEmpty() || text.isEmpty() || !ClientConfig.damageNumbersEnabled()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        DamageNumberStore.add(new DamageNumberStore.Number(payload.x(), payload.y(), payload.z(), text, kind.get().rgb(), now,
                (random.nextDouble() - 0.5) * SIDEWAYS_SPREAD_BLOCKS, (random.nextDouble() - 0.5) * SIDEWAYS_SPREAD_BLOCKS, payload.critical()));
    }

    /** A swing of an animation this version does not know is ignored. */
    private static void showScytheSwing(ScytheSwingPayload payload, long now) {
        if (payload.animation() == ScytheSwingPayload.STOP) {
            ScytheSwingStore.stop(payload.entityId());
        } else if (payload.animation() >= 0 && payload.animation() < ScytheAnimations.ALL.size()) {
            ScytheSwingStore.start(payload.entityId(), ScytheAnimations.ALL.get(payload.animation()), now, payload.speedPercent());
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION)
                .playToServer(AttackInputPayload.TYPE, AttackInputPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ReaperInput.onAction(player, payload.action(), player.level().getGameTime());
                    }
                })
                .playToServer(ReapDashDonePayload.TYPE, ReapDashDonePayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ReaperInput.onDashDone(player, player.level().getGameTime());
                    }
                })
                .playToServer(MasteryPickPayload.TYPE, MasteryPickPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        MasteryPickService.handlePick(player, payload.classId(), payload.level(), payload.option());
                    }
                })
                .playToServer(MasteryRespecPayload.TYPE, MasteryRespecPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        MasteryPickService.handleRespec(player, payload.classId(), player.level().getGameTime());
                    }
                })
                .playToServer(AbilityCastPayload.TYPE, AbilityCastPayload.CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ReaperAbilities.cast(player, payload.slot(), player.level().getGameTime());
                    }
                })
                .playToClient(ScytheSwingPayload.TYPE, ScytheSwingPayload.CODEC, (payload, context) -> showScytheSwing(payload, context.player().level().getGameTime()))
                .playToClient(HudStatePayload.TYPE, HudStatePayload.CODEC, (payload, context) -> HudStore.set(payload.state()))
                .playToClient(StatSheetPayload.TYPE, StatSheetPayload.CODEC, (payload, context) -> StatSheetStore.set(payload.sheet()))
                .playToClient(DamageNumberPayload.TYPE, DamageNumberPayload.CODEC, (payload, context) -> showDamageNumber(payload, context.player().level().getGameTime()))
                .playToClient(ComboStatePayload.TYPE, ComboStatePayload.CODEC, (payload, context) -> ComboHudStore.set(payload.hitNumber(), payload.endsAt()))
                .playToClient(ReapDashPayload.TYPE, ReapDashPayload.CODEC, (payload, context) -> ReapDashStore.start(payload.ticks(), payload.blocks(), payload.yawDegrees()))
                .playToClient(PactAuraPayload.TYPE, PactAuraPayload.CODEC,
                        (payload, context) -> VisualStores.PACT_AURAS.record(payload.reaperId(), payload.endsAt()))
                .playToClient(SiphonLinkPayload.TYPE, SiphonLinkPayload.CODEC,
                        (payload, context) -> VisualStores.SIPHON_LINKS.record(payload.casterId(), new VisualStores.SiphonLink(payload.targetId(), payload.endsAt())))
                .playToClient(DeepWoundsVisualPayload.TYPE, DeepWoundsVisualPayload.CODEC,
                        (payload, context) -> VisualStores.DEEP_WOUNDS.record(payload.targetId(), new VisualStores.Wounds(payload.stacks(), payload.expiresAt())))
                .playToClient(DeepWoundsStacksPayload.TYPE, DeepWoundsStacksPayload.CODEC, (payload, context) -> DeepWoundsHudStore.record(
                        payload.targetId(), payload.stacks(), payload.max(), payload.expiresAt(), context.player().level().getGameTime()));
    }
}
