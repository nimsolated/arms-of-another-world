package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.SnowGolem;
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
 * the checks of the work in progress and closes the game, so a change can be checked by what the real client does and by its pictures,
 * instead of by hand.
 *
 * <p>It holds only the checks of the work in progress, so a run stays short. The check now in it is the critical hit's damage number: two
 * snow golems stand out of the scythe's reach, so a combo hit lands only on the one it is aimed at. The server hits the left one at 0%
 * Critical Chance and the right one at 100%, the check waits until the client has a plain number and a critical one, holds both at the
 * same age and takes two pictures: {@code 01_critical_pop.png} a few ticks after the critical hit, with both numbers held one tick old, where
 * the right number pops in bold, bigger still and flashing white-gold, over the star burst and the sparks on its snow golem; and
 * {@code 02_critical_number.png} once the burst is gone, with both numbers held ten ticks old, where the right number has settled to 1.5
 * times the size of the left one and to its damage type's colour. The checks of
 * finished work are in the git history of this file: the swing and ability pictures, the charge and dash check, the mastery menu
 * check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and Verdict pick check, the attack and Deep Wounds pick check,
 * the level 10 check, the ability icon check, the scythe's mastery look check, the audit's client fixes (a login after a server
 * switch, the mastery menu right after one, the inventory key, and ability 2 with toggled sneak) and the stats panel check.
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
    private static final List<String> SETUP_COMMANDS = List.of("gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "time set noon", "weather clear");

    /** The player looks along +z (south) and a little down, so both snow golems and the numbers over them are in view. */
    private static final float LOOK_YAW = 0f;
    private static final float LOOK_PITCH = 10f;
    /** Beyond the scythe's 3.5 block reach, so a hit aimed at one snow golem never lands on the other. */
    private static final double TARGETS_AHEAD = 4.0;
    private static final double TARGETS_SIDEWAYS = 1.5;
    private static final float TARGET_HEALTH = 200f;
    /** Longer than the combo's 16 tick interval, so the second swing is a hit and not a press inside the interval. */
    private static final int TICKS_BETWEEN_THE_HITS = 24;
    /** Long enough for CI's software rendering to send and draw a number; a working client takes a few ticks. */
    private static final int TICKS_TO_WAIT_FOR_A_NUMBER = 600;
    /** Both numbers are held this many ticks after their arrival: risen a little and still fully visible. */
    private static final long HELD_NUMBER_AGE_TICKS = 10;
    /** The pop picture is held one tick old: still big and mostly white-gold. */
    private static final long POP_NUMBER_AGE_TICKS = 1;
    /**
     * A particle sent with the number is only drawn after the client's next particle tick, and the burst is at its brightest two ticks
     * later, so the pop picture waits this long after the critical number arrives.
     */
    private static final int TICKS_BEFORE_THE_POP_SHOT = 3;
    /** The pose and the numbers hold still this long before the picture. */
    private static final int TICKS_BEFORE_THE_SHOT = 40;
    /** Pictures are written on another thread, so the game stays open a moment after the last one. */
    private static final int TICKS_TO_FINISH_WRITING = 40;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, WAITING_FOR_THE_PLAIN_NUMBER, WAITING_FOR_THE_CRITICAL_NUMBER,
        TAKING_THE_POP_SHOT, TAKING_THE_SHOT, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static boolean shotRequested;
    private static SnowGolem leftTarget;
    private static SnowGolem rightTarget;
    @Nullable
    private static DamageNumberStore.Number heldPlain;
    @Nullable
    private static DamageNumberStore.Number heldCritical;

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
                    hit(minecraft, false);
                    enter(Phase.WAITING_FOR_THE_PLAIN_NUMBER);
                }
            }
            case WAITING_FOR_THE_PLAIN_NUMBER -> {
                captureTheNumbers();
                if (heldPlain != null && ticksInPhase >= TICKS_BETWEEN_THE_HITS) {
                    LOGGER.info("[screenshots] The hit at 0% Critical Chance gave a plain number: {}", heldPlain.text());
                    hit(minecraft, true);
                    enter(Phase.WAITING_FOR_THE_CRITICAL_NUMBER);
                } else if (ticksInPhase > TICKS_TO_WAIT_FOR_A_NUMBER) {
                    throw failed("The hit at 0% Critical Chance never showed a plain number; the client has " + numbers());
                }
            }
            case WAITING_FOR_THE_CRITICAL_NUMBER -> {
                captureTheNumbers();
                if (heldCritical == null && ticksInPhase > TICKS_TO_WAIT_FOR_A_NUMBER) {
                    throw failed("The hit at 100% Critical Chance never showed a critical number; the client has " + numbers());
                }
            }
            case TAKING_THE_POP_SHOT -> shotRequested = ticksInPhase >= TICKS_BEFORE_THE_POP_SHOT;
            case TAKING_THE_SHOT -> shotRequested = ticksInPhase >= TICKS_BEFORE_THE_SHOT;
            case FINISHING -> {
                if (ticksInPhase >= TICKS_TO_FINISH_WRITING) {
                    close(minecraft);
                }
            }
            default -> {
            }
        }
    }

    /**
     * Before each frame: the view stays fixed, and every number is held at one age from the first hit on, so the plain number is
     * still there when the critical one arrives and the picture is repeatable.
     */
    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ENABLED || minecraft.player == null || minecraft.level == null || phase.ordinal() < Phase.WAITING_FOR_THE_PLAIN_NUMBER.ordinal()
                || phase == Phase.DONE) {
            return;
        }
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        // The game does not draw the hands while the interface is hidden.
        minecraft.options.hideGui = false;
        // Setting the mastery level announces every pick in the chat, which would cover the targets.
        minecraft.gui.getChat().clearMessages(false);
        look(minecraft, LOOK_PITCH, LOOK_YAW);
        captureTheNumbers();
        holdTheNumbers(minecraft.level.getGameTime() - (phase == Phase.TAKING_THE_POP_SHOT ? POP_NUMBER_AGE_TICKS : HELD_NUMBER_AGE_TICKS));
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || !shotRequested || (phase != Phase.TAKING_THE_POP_SHOT && phase != Phase.TAKING_THE_SHOT)) {
            return;
        }
        shotRequested = false;
        Minecraft minecraft = Minecraft.getInstance();
        boolean pop = phase == Phase.TAKING_THE_POP_SHOT;
        Screenshot.grab(minecraft.gameDirectory, pop ? "01_critical_pop.png" : "02_critical_number.png", minecraft.getMainRenderTarget(),
                message -> LOGGER.info("[screenshots] {}", message.getString()));
        enter(pop ? Phase.TAKING_THE_SHOT : Phase.FINISHING);
    }

    /**
     * Keeps the first plain number, and once the critical hit is made the first critical one. Called before the store is cleared,
     * since a number can arrive in a frame with no client tick.
     */
    private static void captureTheNumbers() {
        if (heldPlain == null) {
            heldPlain = firstNumber(number -> !number.critical());
        }
        if (phase == Phase.WAITING_FOR_THE_CRITICAL_NUMBER && heldCritical == null) {
            heldCritical = firstNumber(DamageNumberStore.Number::critical);
            if (heldCritical != null) {
                LOGGER.info("[screenshots] The hit at 100% Critical Chance gave a critical number: {}", heldCritical.text());
                enter(Phase.TAKING_THE_POP_SHOT);
            }
        }
    }

    @Nullable
    private static DamageNumberStore.Number firstNumber(Predicate<DamageNumberStore.Number> test) {
        for (DamageNumberStore.Number number : DamageNumberStore.numbers()) {
            if (test.test(number)) {
                return number;
            }
        }
        return null;
    }

    private static List<String> numbers() {
        List<String> described = new ArrayList<>();
        DamageNumberStore.numbers().forEach(number -> described.add(number.text() + (number.critical() ? " (critical)" : "")));
        return described;
    }

    /**
     * Leaves only the two numbers of the check, both at the same age. The saved test world may keep picks of earlier runs, so the
     * hits can also bring Infused Blade and bleed numbers, which would crowd the picture.
     */
    private static void holdTheNumbers(long spawnedAt) {
        if (heldPlain == null) {
            return;
        }
        DamageNumberStore.clear();
        DamageNumberStore.add(aged(heldPlain, spawnedAt));
        if (heldCritical != null) {
            DamageNumberStore.add(aged(heldCritical, spawnedAt));
        }
    }

    private static DamageNumberStore.Number aged(DamageNumberStore.Number number, long spawnedAt) {
        return new DamageNumberStore.Number(number.x(), number.y(), number.z(), number.text(), number.rgb(), spawnedAt,
                number.offsetX(), number.offsetZ(), number.critical());
    }

    /** A combo hit on the server, aimed at the left snow golem at 0% Critical Chance or at the right one at 100%. */
    private static void hit(Minecraft minecraft, boolean critical) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            throw failed("There is no integrated server to hit on");
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            player.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(critical ? 100 : 0);
            ReaperCombat.comboHit(player, critical ? rightTarget : leftTarget, player.serverLevel().getGameTime());
        });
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

    /**
     * Fixed weather and time, a player on the ground at the spawn holding the scythe at the full mastery level, and two still snow golems
     * ahead of them to hit, all on the server's own thread.
     */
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
            ServerLevel level = player.serverLevel();
            // The test world is saved, so a mob of an earlier run may still be in it. The world is peaceful, so every mob is one.
            level.getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
            double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            player.teleportTo(0.5, ground, 0.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
            MasteryService.setXp(player, ModClasses.CRIMSON_REAPER, FULL_MASTERY_XP);
            player.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(0);
            // Facing +z, the player's left is +x.
            leftTarget = target(level, 0.5 + TARGETS_SIDEWAYS, ground, 0.5 + TARGETS_AHEAD);
            rightTarget = target(level, 0.5 - TARGETS_SIDEWAYS, ground, 0.5 + TARGETS_AHEAD);
        });
    }

    /** A still target that survives every hit, is not removed by the peaceful difficulty and is bloodless, so no bleed covers the numbers. */
    private static SnowGolem target(ServerLevel level, double x, double y, double z) {
        SnowGolem target = EntityType.SNOW_GOLEM.create(level);
        if (target == null) {
            throw failed("A snow golem could not be made");
        }
        target.moveTo(x, y, z, 180f, 0f);
        target.setYHeadRot(180f);
        target.setNoAi(true);
        target.setPersistenceRequired();
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TARGET_HEALTH);
        target.setHealth(TARGET_HEALTH);
        level.addFreshEntity(target);
        return target;
    }
}
