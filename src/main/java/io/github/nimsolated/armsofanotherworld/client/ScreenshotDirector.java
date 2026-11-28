package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsVisualStore;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.slf4j.Logger;

/**
 * A development tool that does nothing unless the game is started with {@code -Darmsofanotherworld.screenshots=true} (the
 * {@code runClientShots} Gradle task). It opens a flat test world by itself, puts the player in a set scene holding the scythe, runs
 * the check of the piece of work in progress, saves its pictures to {@code <game folder>/screenshots/} and closes the game, so a change
 * can be checked by looking at the pictures and by what the real client does, instead of by hand.
 *
 * <p>It holds only the check of the work in progress, so a run stays short. With none in progress the run still loads the client, opens
 * a world and closes, which is what the CI job needs to catch a crash while the client loads. The checks of finished work (the swing and
 * ability pictures, the charge and dash check, the mastery menu check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and
 * Verdict pick check) are in the git history of this file and can be brought back when that work changes again. The check in it now is the
 * Agile Reaper and Deeper Wounds pick check, with real key input.
 */
@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ScreenshotDirector {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("armsofanotherworld.screenshots");

    private static final String WORLD_NAME = "shots";
    private static final long WORLD_SEED = 12345L;
    /** A stuck run must not hang the build, so it fails after this long. The limit is wide because CI draws with software rendering. */
    private static final long TIMEOUT_NANOS = 8L * 60 * 1_000_000_000L;
    private static final int TICKS_BEFORE_OPENING_THE_WORLD = 40;
    private static final int TICKS_TO_SETTLE_IN_THE_WORLD = 100;
    /** More than enough for the top mastery level. */
    private static final double FULL_MASTERY_XP = 30_000;
    /** The pictures are written on another thread, so the game waits a little after the last one before it closes. */
    private static final int TICKS_TO_FINISH_WRITING = 40;
    private static final List<String> SETUP_COMMANDS = List.of("gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "time set noon", "weather clear");

    // The checks wait for each thing to happen instead of reading at fixed ticks, because the client and the server do not keep the same
    // pace when the game draws slowly (CI draws with software rendering). Each wait has a long limit, past which it fails.
    private static final int PICKS_SETTLE_TICKS = 10;
    private static final int PICKS_WAIT_LIMIT_TICKS = 400;
    /** The attack button is held longer than the half second a charge takes, so the hold is surely long enough on the server. */
    private static final int CHARGE_HOLD_TICKS = 16;
    private static final double DASH_BLOCKS_LEAST = 5.95;
    private static final double DASH_BLOCKS_MOST = 6.05;
    /** A tap is held shorter than the quarter second after which a hold is no longer a tap. */
    private static final int TAP_HOLD_TICKS = 2;
    /** From the start of the first tap to the start of the second: more than the 8 ticks of the picked interval, less than the 16 of the usual one. */
    private static final int TICKS_BETWEEN_TAPS = 10;
    /** The combo's swing lasts 10 ticks, and 5 at twice the speed. */
    private static final int FASTEST_SWING_TICKS = 7;
    /** A cow is lower than the player's eyes (1.4 blocks against 1.62), so the Reaper looks down a little to have it under the crosshair 2.5 blocks away. */
    private static final float COW_AIM_PITCH = 20.0f;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_PICKS, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static String shotName;
    private static double startZ;
    private static boolean dashSeenRunning;
    private static int swingSeenAt = -1;
    private static int swingGoneAt = -1;
    private static int firstTapAt;
    private static volatile int cowId;

    private ScreenshotDirector() {
    }

    /**
     * Makes the run quiet and keeps screens out of the way, before the game picks its first screen. The game speaks "Press Enter to
     * enable narrator" on its accessibility screen for as long as {@code onboardAccessibility} is true, and a run that opens its world
     * by itself never completes that screen, so it would speak on every launch. The tutorial toast would also be in the pictures.
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!ENABLED) {
            return;
        }
        event.enqueueWork(() -> {
            var options = Minecraft.getInstance().options;
            options.onboardAccessibility = false;
            options.narrator().set(NarratorStatus.OFF);
            options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
            options.tutorialStep = TutorialSteps.NONE;
        });
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED || phase == Phase.DONE) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (startedAt == 0) {
            startedAt = System.nanoTime();
            minecraft.options.pauseOnLostFocus = false;
        }
        if (System.nanoTime() - startedAt > TIMEOUT_NANOS) {
            throw failed("Timed out in %s".formatted(phase));
        }
        ticksInPhase++;
        switch (phase) {
            case WAITING_FOR_THE_GAME -> {
                // The resource loading overlay is gone and no world is open: the game is ready to be told what to do.
                if (minecraft.level == null && minecraft.getOverlay() == null && ticksInPhase > TICKS_BEFORE_OPENING_THE_WORLD) {
                    openTheWorld(minecraft);
                    enter(Phase.OPENING_THE_WORLD);
                }
            }
            case OPENING_THE_WORLD -> {
                if (minecraft.level != null && minecraft.player != null && minecraft.screen == null) {
                    enter(Phase.SETTLING_IN_THE_WORLD);
                }
            }
            case SETTLING_IN_THE_WORLD -> {
                if (ticksInPhase == 1) {
                    setUpTheScene(minecraft);
                } else if (ticksInPhase >= TICKS_TO_SETTLE_IN_THE_WORLD) {
                    enter(Phase.CHECKING_THE_PICKS);
                }
            }
            case CHECKING_THE_PICKS -> checkThePicks(minecraft);
            case FINISHING -> {
                if (ticksInPhase >= TICKS_TO_FINISH_WRITING) {
                    close(minecraft);
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onFrameEnd(RenderFrameEvent.Post event) {
        if (ENABLED && phase == Phase.CHECKING_THE_PICKS && shotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, "01_" + shotName + ".png", minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            shotName = null;
        }
    }

    /**
     * The Agile Reaper and Deeper Wounds picks, as the real client sees them, with real key presses. The player holds the attack button and lets it go:
     * the client must run a dash of 6 blocks, not 3. Then the player taps twice 10 ticks apart at a cow: the second tap must count as the second hit of
     * the combo (the usual 16 tick interval would refuse it, the picked 8 tick one does not), and the swing of the first must be over in 7 ticks (twice
     * the speed; it takes 10). Last, twelve Deep Wounds stacks are put on the cow, which the client's display must show as 12 of 12, with a picture.
     */
    private static void checkThePicks(Minecraft minecraft) {
        ResourceLocation reaper = ModClasses.CRIMSON_REAPER;
        IntegratedServer server = minecraft.getSingleplayerServer();
        InputConstants.Key attack = minecraft.options.keyAttack.getKey();
        int waited = ticksInPhase - stageStart;
        int playerId = minecraft.player.getId();
        switch (stage) {
            case 0 -> {
                minecraft.options.hideGui = false;
                look(minecraft, 0.0f, 0.0f);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                    MasteryPickService.forceRespec(player, reaper);
                    MasteryPickService.pick(player, reaper, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
                    MasteryPickService.pick(player, reaper, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B);
                    player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                    player.getData(ReaperAttachments.ATTACK_HOLD).clearChargedCooldown();
                    player.setHealth(player.getMaxHealth());
                    player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
                    player.setYRot(0.0f);
                    player.setXRot(0.0f);
                    player.setYHeadRot(0.0f);
                    player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                });
                nextStage();
            }
            case 1 -> {
                look(minecraft, 0.0f, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS) {
                    startZ = minecraft.player.getZ();
                    KeyMapping.click(attack);
                    KeyMapping.set(attack, true);
                    nextStage();
                }
            }
            case 2 -> {
                look(minecraft, 0.0f, 0.0f);
                if (waited >= CHARGE_HOLD_TICKS) {
                    KeyMapping.set(attack, false);
                    nextStage();
                }
            }
            case 3 -> {
                look(minecraft, 0.0f, 0.0f);
                boolean running = ReapDashStore.current() != null;
                dashSeenRunning |= running;
                if (dashSeenRunning && !running && waited > 12) {
                    double forward = minecraft.player.getZ() - startZ;
                    if (forward < DASH_BLOCKS_LEAST || forward > DASH_BLOCKS_MOST) {
                        throw failed("The player dashed %.2f blocks, but 6 were expected with the Agile Reaper pick".formatted(forward));
                    }
                    LOGGER.info("[screenshots] Pick check: the real client ran a dash of {} blocks", "%.2f".formatted(forward));
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                        cowId = cow(player.serverLevel(), 0.5, player.getY(), player.getZ() + 2.5).getId();
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The dash never ran or never ended on the client (seen running: %s)".formatted(dashSeenRunning));
                }
            }
            case 4 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                // The reap of the charged attack is still swinging for a moment, and would be taken for the first swing of the combo.
                if (waited >= PICKS_SETTLE_TICKS && ScytheSwingStore.animation(playerId) == null) {
                    KeyMapping.click(attack);
                    KeyMapping.set(attack, true);
                    firstTapAt = ticksInPhase;
                    nextStage();
                }
            }
            case 5 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                int sinceFirstTap = ticksInPhase - firstTapAt;
                if (sinceFirstTap >= TAP_HOLD_TICKS && sinceFirstTap < TICKS_BETWEEN_TAPS) {
                    KeyMapping.set(attack, false);
                }
                // The swing of the first hit (the combo's first animation): from the tick it shows to the tick it is gone.
                boolean swinging = ScytheAnimations.COMBO_1.equals(ScytheSwingStore.animation(playerId));
                if (swinging && swingSeenAt < 0) {
                    swingSeenAt = ticksInPhase;
                } else if (!swinging && swingSeenAt >= 0 && swingGoneAt < 0) {
                    swingGoneAt = ticksInPhase;
                }
                if (sinceFirstTap == TICKS_BETWEEN_TAPS) {
                    KeyMapping.click(attack);
                    KeyMapping.set(attack, true);
                }
                if (sinceFirstTap == TICKS_BETWEEN_TAPS + TAP_HOLD_TICKS) {
                    KeyMapping.set(attack, false);
                    nextStage();
                }
            }
            case 6 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                if (ComboHudStore.hitNumber() >= 2) {
                    int swingTicks = swingGoneAt - swingSeenAt;
                    if (swingSeenAt < 0 || swingGoneAt < 0 || swingTicks > FASTEST_SWING_TICKS) {
                        throw failed("The first swing lasted %d ticks (seen at %d, gone at %d), but at twice the speed it should be over in %d".formatted(swingTicks, swingSeenAt, swingGoneAt, FASTEST_SWING_TICKS));
                    }
                    LOGGER.info("[screenshots] Pick check: the second tap {} ticks after the first counted as hit {}, and the first swing lasted {} ticks", TICKS_BETWEEN_TAPS, ComboHudStore.hitNumber(), swingTicks);
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        Entity cow = player.serverLevel().getEntity(cowId);
                        DeepWounds.apply(player, (net.minecraft.world.entity.LivingEntity) cow, 12, player.level().getGameTime(), 10, 10);
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The second tap, %d ticks after the first, was not counted as the second hit (combo at %d)".formatted(TICKS_BETWEEN_TAPS, ComboHudStore.hitNumber()));
                }
            }
            case 7 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                var entry = DeepWoundsHudStore.entries().get(cowId);
                if (entry != null && entry.stacks() >= 12) {
                    int drawn = DeepWoundsVisualStore.stacks(cowId, minecraft.level.getGameTime());
                    if (entry.stacks() != 12 || entry.max() != 12 || drawn != 12) {
                        throw failed("The display was told %d of %d stacks and %d drops to draw, but 12 of 12 and 12 drops (two rows) were expected".formatted(entry.stacks(), entry.max(), drawn));
                    }
                    LOGGER.info("[screenshots] Pick check: the display shows {} of {} stacks and draws {} drops", entry.stacks(), entry.max(), drawn);
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The twelve stacks never reached the client (entry: %s)".formatted(entry));
                }
            }
            case 8 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS) {
                    shotName = "deep_wounds_twelve_of_twelve";
                    nextStage();
                }
            }
            case 9 -> {
                if (shotName == null) {
                    enter(Phase.FINISHING);
                }
            }
            default -> {
            }
        }
    }

    /** A cow that nothing can move and that takes a great deal to kill, so the pick's effects can be read off it. */
    private static Mob cow(ServerLevel level, double x, double y, double z) {
        Mob cow = EntityType.COW.create(level);
        cow.moveTo(x, y, z, 180.0f, 0.0f);
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
        cow.setHealth(1_000.0f);
        level.addFreshEntity(cow);
        return cow;
    }

    /** The player's own client decides where they look, so a facing set on the server would be overwritten at once. */
    private static void look(Minecraft minecraft, float pitch, float yaw) {
        minecraft.player.setYRot(yaw);
        minecraft.player.setXRot(pitch);
        minecraft.player.yRotO = yaw;
        minecraft.player.xRotO = pitch;
        minecraft.player.yHeadRot = yaw;
        minecraft.player.yHeadRotO = yaw;
        minecraft.player.yBodyRot = yaw;
        minecraft.player.yBodyRotO = yaw;
    }

    private static void nextStage() {
        stage++;
        stageStart = ticksInPhase;
    }

    private static void enter(Phase next) {
        phase = next;
        ticksInPhase = 0;
    }

    /** A failed run crashes the game, so that the Gradle task and the CI job that run it fail too (closing it would exit with success). */
    private static IllegalStateException failed(String reason) {
        phase = Phase.DONE;
        return new IllegalStateException("[screenshots] " + reason);
    }

    private static void close(Minecraft minecraft) {
        phase = Phase.DONE;
        minecraft.stop();
    }

    private static void openTheWorld(Minecraft minecraft) {
        if (minecraft.getLevelSource().levelExists(WORLD_NAME)) {
            minecraft.createWorldOpenFlows().openWorld(WORLD_NAME, () -> {
            });
            return;
        }
        LevelSettings settings = new LevelSettings(WORLD_NAME, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD_NAME, settings, new WorldOptions(WORLD_SEED, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    /** Fixed weather and time, and a player on the ground at the spawn holding the scythe at the full mastery level, all on the server's own thread. */
    private static void setUpTheScene(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            throw failed("There is no integrated server to set the scene on");
        }
        server.execute(() -> {
            CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
            for (String command : SETUP_COMMANDS) {
                server.getCommands().performPrefixedCommand(source, command);
            }
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            // The test world is saved, so a mob of an earlier run may still be in it. The world is peaceful, so every mob is one.
            player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
            player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
            MasteryService.setXp(player, ModClasses.CRIMSON_REAPER, FULL_MASTERY_XP);
        });
    }
}
