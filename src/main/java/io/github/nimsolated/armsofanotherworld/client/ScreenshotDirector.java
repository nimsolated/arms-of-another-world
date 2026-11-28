package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictPhase;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import net.minecraft.client.CameraType;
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
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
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
 * {@code runClientShots} Gradle task). It opens a flat test world by itself, puts the player in a set scene holding the scythe,
 * saves a screenshot for each entry of {@link #SHOTS} to {@code <game folder>/screenshots/} and closes the game, so a change to how
 * things look can be checked by looking at the pictures instead of by hand.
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
    private static final int TICKS_TO_SETTLE_AFTER_A_CHANGE = 12;
    private static final int TICKS_TO_SETTLE_AFTER_A_HIT = 6;
    private static final int TICKS_BEFORE_THE_LOOK_TURNS_AFTER_A_CAST = 3;
    // The charge check: when the button goes down, how long it is held (longer than the half second a charge takes), and how long
    // after the press and the release the server's animation is read.
    private static final int CHARGE_PROBE_PRESS_TICK = 6;
    // The check waits for each thing to happen instead of reading at fixed ticks, because the client and the server do not keep the
    // same pace when the game draws slowly (CI draws with software rendering). Each wait has a long limit, past which it fails.
    /** How long the button is kept down after the charge pose shows, so the hold is surely long enough on the server (a charge takes 10 ticks). */
    private static final int CHARGE_PROBE_HOLD_AFTER_POSE = 16;
    private static final int CHARGE_PROBE_WAIT_LIMIT = 200;
    /** After the sweep's swing shows, the player is given a few ticks to finish moving before the distance is read. */
    private static final int CHARGE_PROBE_SETTLE_AFTER_SWEEP = 8;
    /** The dash is over before the sweep, so the player has gone at least this far by the time its swing shows (the last push may not have landed). */
    private static final double DASH_BLOCKS_AT_SWEEP_LEAST = 1.5;
    private static final double DASH_BLOCKS_LEAST = 2.95;
    private static final double DASH_BLOCKS_MOST = 3.05;
    private static final long CLIENT_HITCH_MILLISECONDS = 500;
    private static final double CHARGE_WITNESS_BLOCKS_AHEAD = 6.3;
    /** Where the player stood when the button was let go, to measure the dash from. */
    private static double dashEndForward;
    private static double dashEndSideways;
    private static boolean dashKeyDone;
    private static boolean dashSeenRunning;
    private static double dashStartX;
    private static double dashStartZ;
    private static int chargePoseSeenAt;
    private static int releasedAt;
    private static int sweepSeenAt;
    private static final double TARGET_DISTANCE_BLOCKS = 3.5;
    private static final double ABILITY_TARGET_DISTANCE_BLOCKS = 4.0;
    private static final float FLOWER_AIM_PITCH = 35.0f;
    private static final float FAR_SIDE_YAW_DEGREES = 90.0f;
    private static final double FAR_SIDE_BLOCKS = 12.0;
    private static final int TICKS_TO_SETTLE_AFTER_THE_FLOWER_BURST = 6;
    private static final int TICKS_TO_SETTLE_AFTER_THE_FALL_BEGINS = 3;
    /** More than enough for the top mastery level, so that every ability is unlocked. */
    private static final double FULL_MASTERY_XP = 30_000;
    /** To the player's left, so that the player does not hide it from the camera behind them. */
    private static final double TARGET_SIDE_BLOCKS = 1.4;
    private static final double TARGET_POWER = 10.0;
    /** The target of the Deep Wounds pictures, once it has been made. Only the server thread touches it. */
    private static IronGolem target;
    /** The client tick of the current picture at which the moment it waits for was first seen, or -1 while it has not been. */
    private static int phaseSeenAt = -1;
    /** The pictures are written on another thread, so the game waits a little after the last one before it closes. */
    private static final int TICKS_TO_FINISH_WRITING = 40;
    /** The glow pulses, so every picture holds it at a point of its beat: the top of the strong throb, or the rest between beats. */
    private static final double BRIGHT_PHASE = 0.08;
    private static final double DIM_PHASE = 0.7;
    private static final List<String> SETUP_COMMANDS = List.of("gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "time set noon", "weather clear");

    /**
     * One picture: where the camera is, where the player looks, and which swing is frozen at which part of its length (a swing of
     * {@code null} is the ready stance).
     */
    private record Shot(String name, CameraType camera, float pitch, String animation, double part, boolean leftHanded, double pulsePhase,
            int stacksOnTarget, int castSlot, int ticksAfterCast, float pitchAfterCast) {

        Shot(String name, CameraType camera, float pitch, String animation, double part, boolean leftHanded, double pulsePhase) {
            this(name, camera, pitch, animation, part, leftHanded, pulsePhase, 0, 0, 0, 0);
        }

        Shot(String name, CameraType camera, float pitch, String animation, double part, boolean leftHanded) {
            this(name, camera, pitch, animation, part, leftHanded, BRIGHT_PHASE, 0, 0, 0, 0);
        }

        /** The ready stance with a still target ahead that carries this many Deep Wounds stacks. */
        static Shot bleeding(String name, CameraType camera, int stacks) {
            return new Shot(name, camera, 0, null, 0, false, BRIGHT_PHASE, stacks, 0, 0, 0);
        }

        /**
         * The player casts the ability on this key slot (1 to 4) at a still target straight ahead, and the picture is taken this many ticks
         * later. The cast is made looking level; the look turns to {@code pitchAfterCast} a few ticks later, so that a picture from above can
         * show a cast that was aimed ahead.
         */
        static Shot ability(String name, CameraType camera, int slot, int ticksAfterCast, float pitchAfterCast, boolean leftHanded) {
            return new Shot(name, camera, 0, null, 0, leftHanded, BRIGHT_PHASE, 0, slot, ticksAfterCast, pitchAfterCast);
        }

        static Shot of(String name, CameraType camera, String animation, double part) {
            return new Shot(name, camera, 0, animation, part, false);
        }
    }

    private static final List<Shot> SHOTS = List.of(
            Shot.of("first_person_idle", CameraType.FIRST_PERSON, null, 0),
            Shot.of("first_person_combo_1", CameraType.FIRST_PERSON, ScytheAnimations.COMBO_1, 0.5),
            Shot.of("first_person_combo_3", CameraType.FIRST_PERSON, ScytheAnimations.COMBO_3, 0.5),
            Shot.of("first_person_charge", CameraType.FIRST_PERSON, ScytheAnimations.CHARGE, 0.99),
            Shot.of("front_idle", CameraType.THIRD_PERSON_FRONT, null, 0),
            Shot.of("front_combo_1", CameraType.THIRD_PERSON_FRONT, ScytheAnimations.COMBO_1, 0.5),
            Shot.of("front_combo_2", CameraType.THIRD_PERSON_FRONT, ScytheAnimations.COMBO_2, 0.5),
            Shot.of("front_combo_3", CameraType.THIRD_PERSON_FRONT, ScytheAnimations.COMBO_3, 0.5),
            Shot.of("front_charge", CameraType.THIRD_PERSON_FRONT, ScytheAnimations.CHARGE, 0.99),
            Shot.of("front_reap", CameraType.THIRD_PERSON_FRONT, ScytheAnimations.REAP, 0.5),
            Shot.of("back_idle", CameraType.THIRD_PERSON_BACK, null, 0),
            // Looking straight down from behind the head puts the camera above the player: the scythe as seen from the top.
            new Shot("top_idle", CameraType.THIRD_PERSON_BACK, 90, null, 0, false),
            new Shot("front_idle_left_handed", CameraType.THIRD_PERSON_FRONT, 0, null, 0, true),
            new Shot("top_idle_left_handed", CameraType.THIRD_PERSON_BACK, 90, null, 0, true),
            new Shot("first_person_idle_left_handed", CameraType.FIRST_PERSON, 0, null, 0, true),
            new Shot("first_person_idle_glow_dim", CameraType.FIRST_PERSON, 0, null, 0, false, DIM_PHASE),
            new Shot("front_idle_glow_dim", CameraType.THIRD_PERSON_FRONT, 0, null, 0, false, DIM_PHASE),
            new Shot("back_idle_glow_dim", CameraType.THIRD_PERSON_BACK, 0, null, 0, false, DIM_PHASE),
            Shot.bleeding("bleed_1_stack", CameraType.THIRD_PERSON_BACK, 1),
            Shot.bleeding("bleed_3_stacks", CameraType.THIRD_PERSON_BACK, 3),
            Shot.bleeding("bleed_6_stacks", CameraType.THIRD_PERSON_BACK, 6),
            Shot.bleeding("bleed_3_stacks_first_person", CameraType.FIRST_PERSON, 3),
            Shot.ability("siphon_first_person_early", CameraType.FIRST_PERSON, 1, 8, 0, false),
            Shot.ability("siphon_first_person_mid", CameraType.FIRST_PERSON, 1, 44, 0, false),
            Shot.ability("siphon_third_person_back", CameraType.THIRD_PERSON_BACK, 1, 40, 40, false),
            Shot.ability("siphon_from_above", CameraType.THIRD_PERSON_BACK, 1, 40, 90, false),
            Shot.ability("siphon_first_person_left_handed", CameraType.FIRST_PERSON, 1, 44, 0, true),
            Shot.ability("pact_first_person_cast", CameraType.FIRST_PERSON, 2, 5, 0, false),
            Shot.ability("pact_first_person_aura", CameraType.FIRST_PERSON, 2, 40, 0, false),
            Shot.ability("pact_third_person_back", CameraType.THIRD_PERSON_BACK, 2, 40, 25, false),
            Shot.ability("pact_from_above", CameraType.THIRD_PERSON_BACK, 2, 40, 90, false),
            Shot.ability("pact_first_person_left_handed", CameraType.FIRST_PERSON, 2, 40, 0, true),
            Shot.ability("flower_first_person_sprout", CameraType.FIRST_PERSON, 3, 5, 35, false),
            Shot.ability("flower_third_person_idle", CameraType.THIRD_PERSON_BACK, 3, 30, 55, false),
            Shot.ability("flower_from_above_ring", CameraType.THIRD_PERSON_BACK, 3, 30, 90, false),
            Shot.ability("flower_third_person_arming", CameraType.THIRD_PERSON_BACK, 3, 50, 55, false),
            Shot.ability("flower_third_person_burst", CameraType.THIRD_PERSON_BACK, 3, 63, 55, false),
            Shot.ability("flower_first_person_burst", CameraType.FIRST_PERSON, 3, 63, 25, false),
            Shot.ability("verdict_first_person_appear", CameraType.FIRST_PERSON, 4, 4, -30, false),
            Shot.ability("verdict_first_person_hover", CameraType.FIRST_PERSON, 4, 25, -30, false),
            Shot.ability("verdict_from_above_sigil", CameraType.THIRD_PERSON_BACK, 4, 30, 90, false),
            Shot.ability("verdict_far_side_hover", CameraType.FIRST_PERSON, 4, 30, -15, false),
            Shot.ability("verdict_far_side_fall", CameraType.FIRST_PERSON, 4, 50, -15, false),
            Shot.ability("verdict_far_side_cut", CameraType.FIRST_PERSON, 4, 50, -15, false),
            Shot.ability("verdict_third_person_impact", CameraType.THIRD_PERSON_BACK, 4, 60, -5, false),
            Shot.ability("verdict_first_person_impact", CameraType.FIRST_PERSON, 4, 60, -20, false));

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_CHARGE, SHOOTING, CHECKING_THE_MENU, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int shotIndex;
    private static int ticksSinceChange;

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
            throw failed("Timed out in %s at shot %d".formatted(phase, shotIndex));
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
                    enter(Phase.CHECKING_THE_CHARGE);
                }
            }
            case CHECKING_THE_CHARGE -> checkTheCharge(minecraft);
            case SHOOTING -> {
                ticksSinceChange++;
                Shot shot = SHOTS.get(shotIndex);
                if (waitsForAPhase(shot) && phaseSeenAt < 0 && thePhaseIsOn(minecraft, shot)) {
                    phaseSeenAt = ticksSinceChange;
                }
                if (shot.castSlot() > 0 && ticksSinceChange == TICKS_BEFORE_THE_LOOK_TURNS_AFTER_A_CAST) {
                    // A picture named "far_side" is taken from the side of the target, far enough away for the whole giant scythe and its arc to be in view.
                    if (shot.name().contains("far_side")) {
                        moveToTheFarSide(minecraft, shot.pitchAfterCast());
                    }
                    look(minecraft, shot.pitchAfterCast(), shot.name().contains("far_side") ? FAR_SIDE_YAW_DEGREES : 0);
                }
            }
            case CHECKING_THE_MENU -> checkTheMenu(minecraft);
            case FINISHING -> {
                if (ticksInPhase >= TICKS_TO_FINISH_WRITING) {
                    close(minecraft);
                }
            }
            default -> {
            }
        }
    }

    /** Holds the swing of the current picture at its moment, every frame, so that it does not play on or end. */
    @SubscribeEvent
    public static void onFrameStart(RenderFrameEvent.Pre event) {
        if (!ENABLED || phase != Phase.SHOOTING) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Shot shot = SHOTS.get(shotIndex);
        if (shot.animation() != null && minecraft.player != null && minecraft.level != null) {
            long ticksIn = (long) (shot.part() * ScytheSwing.lengthSeconds(shot.animation()) * 20);
            ScytheSwingStore.start(minecraft.player.getId(), shot.animation(), minecraft.level.getGameTime() - ticksIn);
        }
    }

    @SubscribeEvent
    public static void onFrameEnd(RenderFrameEvent.Post event) {
        if (ENABLED && phase == Phase.CHECKING_THE_MENU && menuShotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            String file = "%02d_%s.png".formatted(SHOTS.size() + ++menuShotsTaken, menuShotName);
            Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            menuShotName = null;
            return;
        }
        if (!ENABLED || phase != Phase.SHOOTING) {
            return;
        }
        // A hit's spatter of blood is only in the air for a few ticks, so a picture of it is taken soon after.
        Shot current = SHOTS.get(shotIndex);
        int settle = current.castSlot() > 0 ? current.ticksAfterCast()
                : current.stacksOnTarget() > 0 ? TICKS_TO_SETTLE_AFTER_A_HIT : TICKS_TO_SETTLE_AFTER_A_CHANGE;
        // A burst, a fall or a landing is waited for, not counted: the client sees it a variable few ticks after the server makes it, more so with software rendering.
        if (waitsForAPhase(current) ? phaseSeenAt < 0 || ticksSinceChange - phaseSeenAt < ticksToSettleAfterThePhase(current)
                : ticksSinceChange < settle) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        String file = "%02d_%s.png".formatted(shotIndex + 1, SHOTS.get(shotIndex).name());
        Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
        shotIndex++;
        if (shotIndex < SHOTS.size()) {
            show(minecraft, SHOTS.get(shotIndex));
        } else {
            minecraft.options.mainHand().set(HumanoidArm.RIGHT);
            ScythePulseClient.hold(null);
            enter(Phase.CHECKING_THE_MENU);
        }
    }

    /**
     * Holds the attack button down while looking at the ground, the way a player holds it at a block, and checks what the server
     * makes of it: the charge pose while the button is down, and the reap once it is let go. The key is pressed as the game itself
     * presses it, so everything the game does for a held button at a block happens (it sends a click for every tick of the hold).
     */
    private static void checkTheCharge(Minecraft minecraft) {
        InputConstants.Key attack = minecraft.options.keyAttack.getKey();
        int playerId = minecraft.player.getId();
        String animation = ScytheSwingStore.animation(playerId);
        if (releasedAt != 0 && !dashKeyDone) {
            boolean running = ReapDashStore.current() != null;
            if (running) {
                if (!dashSeenRunning) {
                    // The forward key is held for as long as the client runs the dash, which must ignore it: it would add to a dash that did not.
                    dashSeenRunning = true;
                    KeyMapping.set(minecraft.options.keyUp.getKey(), true);
                }
                // The last position seen while the dash runs is where it ends: the tick after, the player has the keys back.
                dashEndForward = minecraft.player.getZ() - dashStartZ;
                dashEndSideways = minecraft.player.getX() - dashStartX;
            } else if (dashSeenRunning) {
                KeyMapping.set(minecraft.options.keyUp.getKey(), false);
                dashKeyDone = true;
            }
        }
        if (ticksInPhase == 1) {
            spawnTheChargeWitness(minecraft);
            look(minecraft, 90);
            chargePoseSeenAt = 0;
            dashSeenRunning = false;
            dashKeyDone = false;
            releasedAt = 0;
            sweepSeenAt = 0;
        } else if (ticksInPhase == CHARGE_PROBE_PRESS_TICK) {
            LOGGER.info("[screenshots] Charge check: looking at {}, mouse grabbed: {}", minecraft.hitResult == null ? null : minecraft.hitResult.getType(),
                    minecraft.mouseHandler.isMouseGrabbed());
            KeyMapping.set(attack, true);
            KeyMapping.click(attack);
        } else if (ticksInPhase > CHARGE_PROBE_PRESS_TICK && releasedAt == 0) {
            if (chargePoseSeenAt == 0 && ScytheAnimations.CHARGE.equals(animation)) {
                chargePoseSeenAt = ticksInPhase;
                LOGGER.info("[screenshots] Charge check: the charge pose showed {} ticks after the press", ticksInPhase - CHARGE_PROBE_PRESS_TICK);
            }
            if (chargePoseSeenAt != 0 && ticksInPhase >= chargePoseSeenAt + CHARGE_PROBE_HOLD_AFTER_POSE) {
                dashStartX = minecraft.player.getX();
                dashStartZ = minecraft.player.getZ();
                KeyMapping.set(attack, false);
                releasedAt = ticksInPhase;
            } else if (ticksInPhase > CHARGE_PROBE_PRESS_TICK + CHARGE_PROBE_WAIT_LIMIT) {
                KeyMapping.set(attack, false);
                throw failed("Holding the attack button at a block did not start the charge (the animation is %s)".formatted(animation));
            }
        } else if (releasedAt != 0 && sweepSeenAt == 0) {
            if (ticksInPhase == releasedAt + 1) {
                hitchTheClient();
            }
            if (ScytheAnimations.REAP.equals(animation)) {
                sweepSeenAt = ticksInPhase;
                // The dash comes first: by the time the sweep's swing shows, the player has already gone (nearly) all the way.
                double forward = minecraft.player.getZ() - dashStartZ;
                LOGGER.info("[screenshots] Charge check: the sweep's swing showed {} ticks after the release, with the player {} blocks forward",
                        ticksInPhase - releasedAt, "%.2f".formatted(forward));
                if (forward < DASH_BLOCKS_AT_SWEEP_LEAST) {
                    throw failed("The sweep came before the dash was over (the player had gone %.2f blocks)".formatted(forward));
                }
            } else if (ticksInPhase > releasedAt + CHARGE_PROBE_WAIT_LIMIT) {
                throw failed("Letting go of a charge at a block did not reap (the animation is %s)".formatted(animation));
            }
        } else if (sweepSeenAt != 0 && ticksInPhase == sweepSeenAt + CHARGE_PROBE_SETTLE_AFTER_SWEEP) {
            // The player faces south (+z), and the dash goes the way they face whatever their pitch is.
            double forward = dashEndForward;
            double sideways = dashEndSideways;
            LOGGER.info("[screenshots] Charge check: the player dashed {} blocks forward and {} sideways", "%.2f".formatted(forward), "%.2f".formatted(sideways));
            if (forward < DASH_BLOCKS_LEAST || forward > DASH_BLOCKS_MOST || Math.abs(sideways) > 0.5) {
                throw failed("The charged attack's dash went %.2f blocks forward and %.2f sideways, not about 3 forward".formatted(forward, sideways));
            }
            // The witness is 3.3 blocks from where the dash ends and more than the 3.5 block circle from anywhere short of about 2.8 along, so
            // it is hit only by a sweep that is centered where the dash ended.
            boolean witnessHit = theChargeWitnessWasHit(minecraft);
            LOGGER.info("[screenshots] Charge check: the witness {} blocks ahead of the start {} hit by the sweep", CHARGE_WITNESS_BLOCKS_AHEAD, witnessHit ? "was" : "was NOT");
            if (!witnessHit) {
                throw failed("The sweep did not reach something %.1f blocks ahead of where the charge started, which is 3.3 blocks from where the dash ended, so it was not centered where the dash ended".formatted(CHARGE_WITNESS_BLOCKS_AHEAD));
            }
        } else if (sweepSeenAt != 0 && ticksInPhase == sweepSeenAt + CHARGE_PROBE_SETTLE_AFTER_SWEEP + 20) {
            removeTheChargeWitness(minecraft);
            enter(Phase.SHOOTING);
            show(minecraft, SHOTS.getFirst());
        }
    }

    /** A still iron golem ahead of the player, for the charge check to see whether the sweep reached it. Done on the server's thread. */
    private static void spawnTheChargeWitness(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = player.serverLevel();
            IronGolem witness = EntityType.IRON_GOLEM.create(level);
            witness.setNoAi(true);
            witness.setPersistenceRequired();
            witness.moveTo(player.getX(), player.getY(), player.getZ() + CHARGE_WITNESS_BLOCKS_AHEAD, 180.0f, 0.0f);
            level.addFreshEntity(witness);
        });
    }

    private static IronGolem theChargeWitness(Minecraft minecraft) {
        AABB around = minecraft.player.getBoundingBox().inflate(0.0, 4.0, CHARGE_WITNESS_BLOCKS_AHEAD + 2.0);
        return minecraft.level.getEntitiesOfClass(IronGolem.class, around).stream()
                .min(java.util.Comparator.comparingDouble(golem -> Math.abs(golem.getZ() - dashStartZ - CHARGE_WITNESS_BLOCKS_AHEAD))).orElse(null);
    }

    private static boolean theChargeWitnessWasHit(Minecraft minecraft) {
        IronGolem witness = theChargeWitness(minecraft);
        return witness != null && witness.getHealth() < witness.getMaxHealth();
    }

    private static void removeTheChargeWitness(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> server.getPlayerList().getPlayers().getFirst().serverLevel()
                    .getEntitiesOfClass(IronGolem.class, server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(0.0, 4.0, CHARGE_WITNESS_BLOCKS_AHEAD + 2.0))
                    .forEach(Entity::discard));
        }
    }

    /**
     * A stutter of the client, as a busy machine or a loading chunk gives: this thread stops for a while, and the integrated server, which
     * has a thread of its own, goes on ticking. The client then has several ticks to catch up on at once, and the messages that came in
     * meanwhile (a push, then the stop) are all there before it has run them. The dash must still be 3 blocks.
     */
    private static void hitchTheClient() {
        LOGGER.info("[screenshots] Charge check: the client stops for {} ms, right after the release", CLIENT_HITCH_MILLISECONDS);
        try {
            Thread.sleep(CLIENT_HITCH_MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // The mastery menu check: the stages, in order, and what each waits for.
    /** Short, because a button that has been hovered for half a second shows its tooltip, which would cover the rows in the picture. */
    private static final int MENU_SETTLE_TICKS = 3;
    private static final int MENU_WAIT_LIMIT_TICKS = 200;
    private static int menuStage;
    private static int menuStageStart;
    private static int menuShotsTaken;
    private static String menuShotName;

    /**
     * Opens the mastery menu over the world and clicks in it the way a player does: a pick, then the reset. Each click must reach the
     * server and come back as the data the menu draws from, which is polled for, so a menu whose message never arrives fails the run. A
     * picture is taken with the pick made and another after the reset.
     */
    private static void checkTheMenu(Minecraft minecraft) {
        ResourceLocation reaper = ModClasses.CRIMSON_REAPER;
        int waited = ticksInPhase - menuStageStart;
        switch (menuStage) {
            case 0 -> {
                // The scene gave the full mastery level. Start from no picks, then pick two levels so the picture shows chosen and free rows.
                minecraft.options.hideGui = false;
                IntegratedServer server = minecraft.getSingleplayerServer();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                    MasteryPickService.forceRespec(player, reaper);
                    MasteryPickService.pick(player, reaper, 1, PickOption.A);
                    MasteryPickService.pick(player, reaper, 7, PickOption.B);
                });
                nextMenuStage();
            }
            case 1 -> {
                if (waited >= MENU_SETTLE_TICKS) {
                    openTheMenu(minecraft);
                    nextMenuStage();
                }
            }
            case 2 -> {
                if (waited >= MENU_SETTLE_TICKS) {
                    clickInTheMenu(minecraft, ((MasteryScreen) minecraft.screen).optionButton(5, PickOption.B));
                    nextMenuStage();
                }
            }
            case 3 -> {
                if (MasteryPickService.picksOf(minecraft.player, reaper).picks().get(5).orElse(null) == PickOption.B) {
                    LOGGER.info("[screenshots] Menu check: the click on option B at level 5 was stored, {} ticks after it", waited);
                    nextMenuStage();
                } else if (waited > MENU_WAIT_LIMIT_TICKS) {
                    throw failed("The pick clicked in the mastery menu never came back as stored");
                }
            }
            case 4 -> {
                if (waited >= MENU_SETTLE_TICKS) {
                    menuShotName = "mastery_menu_with_picks";
                    nextMenuStage();
                }
            }
            case 5 -> {
                if (menuShotName == null && waited >= MENU_SETTLE_TICKS) {
                    clickInTheMenu(minecraft, ((MasteryScreen) minecraft.screen).respecButton());
                    nextMenuStage();
                }
            }
            case 6 -> {
                if (MasteryPickService.picksOf(minecraft.player, reaper).picks().isEmpty()) {
                    LOGGER.info("[screenshots] Menu check: the reset cleared the picks, {} ticks after the click", waited);
                    nextMenuStage();
                } else if (waited > MENU_WAIT_LIMIT_TICKS) {
                    throw failed("The reset clicked in the mastery menu never came back");
                }
            }
            case 7 -> {
                if (waited >= MENU_SETTLE_TICKS) {
                    // Opened again, so that no button has been hovered long enough to show its tooltip.
                    openTheMenu(minecraft);
                    nextMenuStage();
                }
            }
            case 8 -> {
                if (waited >= MENU_SETTLE_TICKS) {
                    menuShotName = "mastery_menu_after_reset";
                    nextMenuStage();
                }
            }
            case 9 -> {
                if (menuShotName == null && waited >= MENU_SETTLE_TICKS) {
                    minecraft.setScreen(null);
                    enter(Phase.FINISHING);
                }
            }
            default -> {
            }
        }
    }

    /** Opens the menu with the key's own method, and moves the cursor out of the way: a screen puts it in the middle, over a button, and its tooltip would cover the rows. */
    private static void openTheMenu(Minecraft minecraft) {
        MasteryMenuClient.open(minecraft);
        if (!(minecraft.screen instanceof MasteryScreen)) {
            throw failed("The mastery menu did not open");
        }
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(minecraft.getWindow().getWindow(), 2, 2);
    }

    private static void nextMenuStage() {
        menuStage++;
        menuStageStart = ticksInPhase;
    }

    /** A click on the middle of a button, as the mouse does it. */
    private static void clickInTheMenu(Minecraft minecraft, net.minecraft.client.gui.components.AbstractWidget button) {
        double x = button.getX() + button.getWidth() / 2.0;
        double y = button.getY() + button.getHeight() / 2.0;
        if (!button.active) {
            throw failed("The button to click in the mastery menu is not active");
        }
        minecraft.screen.mouseClicked(x, y, 0);
        minecraft.screen.mouseReleased(x, y, 0);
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

    /** Fixed weather and time, and a player on the ground at the spawn holding the scythe, all on the server's own thread. */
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
            // The test world is saved, so the target of an earlier run (the Deep Wounds and ability pictures) may still be in it. The world is peaceful, so every mob is one.
            player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
            player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        });
    }

    /**
     * An iron golem (the world is peaceful, which removes hostile mobs) with no mind, that nothing can hurt, a few blocks in front of the
     * player and facing them, made to carry exactly this many Deep Wounds stacks as of now.
     */
    private static void putStacksOnTheTarget(Minecraft minecraft, int stacks) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = player.serverLevel();
            // Back at the middle, where an earlier picture may have moved the player from.
            player.teleportTo(level, 0.5, player.getY(), 0.5, 0.0f, 0.0f);
            if (target == null || !target.isAlive()) {
                target = EntityType.IRON_GOLEM.create(level);
                target.moveTo(player.getX() + TARGET_SIDE_BLOCKS, player.getY(), player.getZ() + TARGET_DISTANCE_BLOCKS, 180.0f, 0.0f);
                target.setYHeadRot(180.0f);
                target.setYBodyRot(180.0f);
                target.setNoAi(true);
                target.setInvulnerable(true);
                target.setPersistenceRequired();
                level.addFreshEntity(target);
            }
            target.removeData(ReaperAttachments.DEEP_WOUNDS);
            DeepWounds.apply(player, target, stacks, level.getGameTime(), TARGET_POWER);
        });
    }

    /**
     * Sets the scene for a cast and makes it, on the server's thread: the player has every ability unlocked and ready, no link or effect of an
     * earlier cast, and a still iron golem straight ahead (the world is peaceful, which removes hostile mobs) to cast at.
     */
    /** The pictures of a flower bursting and of the giant scythe falling and landing are taken when the client has reached that moment. */
    private static boolean waitsForAPhase(Shot shot) {
        return (shot.castSlot() == 3 && shot.name().endsWith("burst"))
                || (shot.castSlot() == 4 && (shot.name().endsWith("fall") || shot.name().endsWith("cut") || shot.name().endsWith("impact")));
    }

    private static boolean thePhaseIsOn(Minecraft minecraft, Shot shot) {
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        AABB around = minecraft.player.getBoundingBox().inflate(32);
        if (shot.castSlot() == 3) {
            return !minecraft.level.getEntitiesOfClass(CrimsonFlowerEntity.class, around, CrimsonFlowerEntity::isBursting).isEmpty();
        }
        return !minecraft.level.getEntitiesOfClass(VerdictScytheEntity.class, around,
                scythe -> shot.name().endsWith("fall") || shot.name().endsWith("cut") ? scythe.phase() == VerdictPhase.FALL : scythe.isLanded()).isEmpty();
    }

    private static int ticksToSettleAfterThePhase(Shot shot) {
        return shot.name().endsWith("fall") ? TICKS_TO_SETTLE_AFTER_THE_FALL_BEGINS
                : shot.name().endsWith("cut") ? TICKS_TO_SETTLE_AFTER_THE_FALL_BEGINS + 4 : TICKS_TO_SETTLE_AFTER_THE_FLOWER_BURST;
    }

    /** Puts the player on the far side of the target, across the way the scythe swings, facing it. Done on the server's thread. */
    private static void moveToTheFarSide(Minecraft minecraft, float pitch) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            if (target != null) {
                player.teleportTo(player.serverLevel(), target.getX() + FAR_SIDE_BLOCKS, player.getY(), target.getZ(), FAR_SIDE_YAW_DEGREES, pitch);
            }
        });
    }

    private static void castOnTheTarget(Minecraft minecraft, int slot) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = player.serverLevel();
            if (target == null || !target.isAlive()) {
                target = EntityType.IRON_GOLEM.create(level);
                target.setNoAi(true);
                target.setInvulnerable(true);
                target.setPersistenceRequired();
                target.moveTo(player.getX(), player.getY(), player.getZ() + ABILITY_TARGET_DISTANCE_BLOCKS, 180.0f, 0.0f);
                target.setYHeadRot(180.0f);
                target.setYBodyRot(180.0f);
                level.addFreshEntity(target);
            }
            target.moveTo(player.getX(), player.getY(), player.getZ() + ABILITY_TARGET_DISTANCE_BLOCKS, 180.0f, 0.0f);
            // The drains ignore invulnerability, so without this the golem would die over the course of the shots.
            target.setHealth(target.getMaxHealth());
            target.removeData(ReaperAttachments.DEEP_WOUNDS);
            // A flower or a scythe from an earlier picture would burst or land inside this one.
            level.getEntitiesOfClass(CrimsonFlowerEntity.class, player.getBoundingBox().inflate(32)).forEach(Entity::discard);
            level.getEntitiesOfClass(VerdictScytheEntity.class, player.getBoundingBox().inflate(32, 32, 32)).forEach(Entity::discard);
            if (player.hasData(ReaperAttachments.SIPHON_LINK)) {
                BloodSiphonCast.endLink(player);
            }
            if (player.hasData(ReaperAttachments.PACT_BUFF)) {
                CrimsonPactCast.endBuff(player);
            }
            player.setHealth(player.getMaxHealth());
            player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
            MasteryService.setXp(player, ModClasses.CRIMSON_REAPER, FULL_MASTERY_XP);
            // Crimson Flower is planted on the ground where the Reaper aims, so it is cast looking down at it.
            player.setXRot(slot == 3 ? FLOWER_AIM_PITCH : 0.0f);
            player.setYRot(0.0f);
            player.setYHeadRot(0.0f);
            ReaperAbilities.cast(player, slot, level.getGameTime());
        });
    }

    /** Turns the player to face south at this pitch. Every copy of the angles is set, or the view blends from the old ones for a while. */
    private static void look(Minecraft minecraft, float pitch) {
        look(minecraft, pitch, 0);
    }

    /** Turns the player to this yaw (0 is south) and pitch, every copy of it, so the view does not blend from the old look. */
    private static void look(Minecraft minecraft, float pitch, float yaw) {
        if (minecraft.player != null) {
            minecraft.player.setYRot(yaw);
            minecraft.player.setXRot(pitch);
            minecraft.player.yRotO = yaw;
            minecraft.player.xRotO = pitch;
            minecraft.player.yHeadRot = yaw;
            minecraft.player.yHeadRotO = yaw;
            minecraft.player.yBodyRot = yaw;
            minecraft.player.yBodyRotO = yaw;
        }
    }

    /** Puts the camera, the player's look and the hand of this picture in place, and starts counting down to taking it. */
    private static void show(Minecraft minecraft, Shot shot) {
        minecraft.options.setCameraType(shot.camera());
        ScythePulseClient.hold(shot.pulsePhase());
        // The game does not draw the hands of the first person view while the interface is hidden, so only the other views hide it.
        minecraft.options.hideGui = shot.camera() != CameraType.FIRST_PERSON;
        minecraft.options.mainHand().set(shot.leftHanded() ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
        look(minecraft, shot.pitch());
        if (shot.stacksOnTarget() > 0) {
            putStacksOnTheTarget(minecraft, shot.stacksOnTarget());
        }
        if (shot.castSlot() > 0) {
            castOnTheTarget(minecraft, shot.castSlot());
        }
        ticksSinceChange = 0;
        phaseSeenAt = -1;
        LOGGER.info("[screenshots] Showing {}", shot.name());
    }
}
