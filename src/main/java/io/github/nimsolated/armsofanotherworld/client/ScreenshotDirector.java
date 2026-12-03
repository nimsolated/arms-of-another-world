package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import java.util.List;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.SnowGolem;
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
 * {@code runClientShots} Gradle task). It opens a flat test world by itself, puts the player in a set scene, runs the checks of the work
 * in progress and closes the game, so a change can be checked by what the real client does and by its pictures, instead of by hand.
 *
 * <p>It holds only the checks of the work in progress, so a run stays short. The check now in it is that a damage number is drawn over
 * whatever is in front of it (#134): a magenta number is held at the middle of a still snow golem's pumpkin head, the picture
 * {@code 01_number_inside_a_head.png} is taken, and the run fails unless enough magenta pixels are on the screen. The checks of finished
 * work are in the git history of this file: the swing and ability pictures, the charge and dash check, the mastery menu check, the
 * Blood Siphon and Crimson Pact pick check, the Crimson Flower and Verdict pick check, the attack and Deep Wounds pick check, the level
 * 10 check, the ability icon check, the scythe's mastery look check, the audit's client fixes (a login after a server switch, the
 * mastery menu right after one, the inventory key, and ability 2 with toggled sneak), the stats panel check and the critical hit check.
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
    private static final List<String> SETUP_COMMANDS = List.of("gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false", "time set noon", "weather clear");

    /** The player looks straight along +z (south) at the snow golem's head. */
    private static final float LOOK_YAW = 0f;
    private static final float LOOK_PITCH = 0f;
    private static final double TARGET_AHEAD = 3.0;
    /** The middle of a snow golem's pumpkin, below the top of its 1.9 block box by half the pumpkin's 0.625 blocks. */
    private static final double HEAD_MIDDLE_BELOW_TOP = 0.3125;
    /** Small enough to sit wholly inside the pumpkin, and a color nothing else in the scene has. */
    private static final String PROBE_TEXT = "88";
    private static final int PROBE_RGB = 0xFF00FF;
    /** A drawn "88" covers about a thousand pixels from three blocks away; a hidden one none. */
    private static final int MIN_PROBE_PIXELS = 100;
    private static final int TICKS_BEFORE_THE_SHOT = 20;
    /** Pictures are written on another thread, so the game stays open a moment after the last one. */
    private static final int TICKS_TO_FINISH_WRITING = 40;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, TAKING_THE_SHOT, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static boolean shotRequested;
    /** Set on the server thread when the scene is made, read on the render thread. */
    private static volatile double headX;
    private static volatile double headY;
    private static volatile double headZ;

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
                    enter(Phase.TAKING_THE_SHOT);
                }
            }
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

    /** Before each frame: the view stays fixed, and only the probe number is shown, a moment old so it has not risen. */
    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ENABLED || minecraft.player == null || minecraft.level == null || phase != Phase.TAKING_THE_SHOT) {
            return;
        }
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        minecraft.options.hideGui = false;
        look(minecraft, LOOK_PITCH, LOOK_YAW);
        DamageNumberStore.clear();
        DamageNumberStore.add(new DamageNumberStore.Number(headX, headY, headZ, PROBE_TEXT, PROBE_RGB, minecraft.level.getGameTime(), 0, 0, false));
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || phase != Phase.TAKING_THE_SHOT || !shotRequested) {
            return;
        }
        shotRequested = false;
        Minecraft minecraft = Minecraft.getInstance();
        int drawn;
        try (NativeImage picture = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            drawn = probePixels(picture);
        }
        Screenshot.grab(minecraft.gameDirectory, "01_number_inside_a_head.png", minecraft.getMainRenderTarget(),
                message -> LOGGER.info("[screenshots] {}", message.getString()));
        LOGGER.info("[screenshots] The number inside the snow golem's head covers {} pixels", drawn);
        if (drawn < MIN_PROBE_PIXELS) {
            throw failed("The number inside the snow golem's head was hidden by it: only %d of its pixels were drawn".formatted(drawn));
        }
        enter(Phase.FINISHING);
    }

    /** Magenta has the same red and blue, so the count does not depend on the order the picture keeps its channels in. */
    private static int probePixels(NativeImage picture) {
        int count = 0;
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int pixel = picture.getPixelRGBA(x, y);
                int low = pixel & 0xFF;
                int green = (pixel >> 8) & 0xFF;
                int high = (pixel >> 16) & 0xFF;
                if (low > 200 && high > 200 && green < 80) {
                    count++;
                }
            }
        }
        return count;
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

    /** Fixed weather and time, a player on the ground at the spawn, and a still snow golem ahead of them, all on the server's own thread. */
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
            SnowGolem target = EntityType.SNOW_GOLEM.create(level);
            if (target == null) {
                throw failed("A snow golem could not be made");
            }
            target.moveTo(0.5, ground, 0.5 + TARGET_AHEAD, 180f, 0f);
            target.setYHeadRot(180f);
            target.setNoAi(true);
            target.setPersistenceRequired();
            level.addFreshEntity(target);
            headX = target.getX();
            headY = target.getY() + target.getBbHeight() - HEAD_MIDDLE_BELOW_TOP;
            headZ = target.getZ();
        });
    }
}
