package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.client.hud.StatPanelLayer;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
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
 * <p>It holds only the checks of the work in progress, so a run stays short. The check now in it is the stats panel's: it waits until
 * the panel draws a fresh Reaper's values, sets Critical Chance on the server, waits until the panel shows it, and takes one picture
 * ({@code 01_stat_panel.png}). The checks of finished work are in the git history of this file: the swing and ability pictures, the
 * charge and dash check, the mastery menu
 * check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and Verdict pick check, the attack and Deep Wounds pick check,
 * the level 10 check, the ability icon check, the scythe's mastery look check, and the audit's client fixes (a login after a server
 * switch, the mastery menu right after one, the inventory key, and ability 2 with toggled sneak).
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

    /** Long enough for CI's software rendering to send and draw a sheet; a working client takes a few ticks. */
    private static final int TICKS_TO_WAIT_FOR_THE_PANEL = 600;
    /** The pose and the panel hold still this long before the picture. */
    private static final int TICKS_BEFORE_THE_SHOT = 12;
    /** Pictures are written on another thread, so the game stays open a moment after the last one. */
    private static final int TICKS_TO_FINISH_WRITING = 40;
    private static final double CRITICAL_CHANCE_FOR_THE_CHECK = 25;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, WAITING_FOR_THE_PANEL, WAITING_FOR_THE_CHANGE, TAKING_THE_SHOT,
        FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static boolean shotRequested;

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
                    enter(Phase.WAITING_FOR_THE_PANEL);
                }
            }
            case WAITING_FOR_THE_PANEL -> {
                // A fresh Reaper at full mastery with nothing picked: base power, the 16 tick combo, a player's walk and jump.
                if (panelShows(0, "10.0") && panelShows(2, "1.25/s") && panelShows(8, "4.3/s") && panelShows(9, "1.25")
                        && panelShows(15, "200%")) {
                    LOGGER.info("[screenshots] The stats panel shows a fresh Reaper's values: {}", StatPanelLayer.drawnTexts());
                    setCriticalChance(minecraft, CRITICAL_CHANCE_FOR_THE_CHECK);
                    enter(Phase.WAITING_FOR_THE_CHANGE);
                } else if (ticksInPhase > TICKS_TO_WAIT_FOR_THE_PANEL) {
                    throw failed("The stats panel never showed a fresh Reaper's values; it drew " + StatPanelLayer.drawnTexts());
                }
            }
            case WAITING_FOR_THE_CHANGE -> {
                if (panelShows(14, "25%")) {
                    LOGGER.info("[screenshots] The stats panel followed Critical Chance set on the server");
                    enter(Phase.TAKING_THE_SHOT);
                } else if (ticksInPhase > TICKS_TO_WAIT_FOR_THE_PANEL) {
                    throw failed("The stats panel never showed the new Critical Chance; it drew " + StatPanelLayer.drawnTexts());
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

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || phase != Phase.TAKING_THE_SHOT || !shotRequested) {
            return;
        }
        shotRequested = false;
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, "01_stat_panel.png", minecraft.getMainRenderTarget(),
                message -> LOGGER.info("[screenshots] {}", message.getString()));
        enter(Phase.FINISHING);
    }

    private static boolean panelShows(int cell, String text) {
        List<String> drawn = StatPanelLayer.drawnTexts();
        return cell < drawn.size() && drawn.get(cell).equals(text);
    }

    private static void setCriticalChance(Minecraft minecraft, double value) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            throw failed("There is no integrated server to change a stat on");
        }
        server.execute(() -> server.getPlayerList().getPlayers().getFirst().getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(value));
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
            // The saved world keeps the last run's value, and the check needs to see it change.
            player.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(0);
        });
    }
}
