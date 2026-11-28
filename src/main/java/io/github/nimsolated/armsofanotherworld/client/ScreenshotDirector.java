package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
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
 * the check of the piece of work in progress, saves its pictures to {@code <game folder>/screenshots/} and closes the game, so a change
 * can be checked by looking at the pictures and by what the real client does, instead of by hand.
 *
 * <p>It holds only the check of the work in progress, so a run stays short. The checks of finished work (the swing and ability
 * pictures, the charge and dash check) are in the git history of this file and can be brought back when that work changes again.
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
    /** Short, because a button that has been hovered for half a second shows its tooltip, which would cover the rows in the picture. */
    private static final int MENU_SETTLE_TICKS = 3;
    private static final int MENU_WAIT_LIMIT_TICKS = 200;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_MENU, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int menuStage;
    private static int menuStageStart;
    private static int menuShotsTaken;
    private static String menuShotName;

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
                    enter(Phase.CHECKING_THE_MENU);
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

    @SubscribeEvent
    public static void onFrameEnd(RenderFrameEvent.Post event) {
        if (ENABLED && phase == Phase.CHECKING_THE_MENU && menuShotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            String file = "%02d_%s.png".formatted(++menuShotsTaken, menuShotName);
            Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            menuShotName = null;
        }
    }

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
        // The window system may ignore a request to move the real cursor (an unfocused window under a virtual display does), so the position the game
        // reads is set directly.
        try {
            for (String field : List.of("xpos", "ypos")) {
                java.lang.reflect.Field position = MouseHandler.class.getDeclaredField(field);
                position.setAccessible(true);
                position.setDouble(minecraft.mouseHandler, 2.0);
            }
        } catch (ReflectiveOperationException e) {
            throw failed("The mouse position could not be moved: " + e);
        }
    }

    private static void nextMenuStage() {
        menuStage++;
        menuStageStart = ticksInPhase;
    }

    /** A click on the middle of a button, as the mouse does it. */
    private static void clickInTheMenu(Minecraft minecraft, AbstractWidget button) {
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
