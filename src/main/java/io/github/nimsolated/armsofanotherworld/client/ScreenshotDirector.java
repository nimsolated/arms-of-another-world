package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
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
 * <p>It holds only the check of the work in progress, so a run stays short. With none in progress the run still loads the client, opens
 * a world and closes, which is what the CI job needs to catch a crash while the client loads. The checks of finished work (the swing and
 * ability pictures, the charge and dash check, the mastery menu check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and
 * Verdict pick check, the attack and Deep Wounds pick check, the level 10 check) are in the git history of this file and can be brought back when that work
 * changes again. The check in it now is the ability icon check.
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
    private static final int TOP_LEVEL = 10;
    private static final List<ResourceLocation> ABILITIES = List.of(ReaperAbilities.BLOOD_SIPHON, ReaperAbilities.CRIMSON_PACT, ReaperAbilities.CRIMSON_FLOWER,
            ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD);
    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_ICONS, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static String shotName;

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
                    enter(Phase.CHECKING_THE_ICONS);
                }
            }
            case CHECKING_THE_ICONS -> checkTheIcons(minecraft);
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
        if (ENABLED && phase == Phase.CHECKING_THE_ICONS && shotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, "01_" + shotName + ".png", minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            shotName = null;
        }
    }

    /**
     * The ability icons on the HUD as the real client draws them: at the top mastery level with nothing cooling down, then with every ability halfway
     * through its cooldown, so the sweep is drawn over each icon. Fails if the client never gets that HUD state.
     */
    private static void checkTheIcons(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        int waited = ticksInPhase - stageStart;
        HudState hud = HudStore.get();
        switch (stage) {
            case 0 -> {
                minecraft.options.hideGui = false;
                look(minecraft, 0.0f, 0.0f);
                server.execute(() -> server.getPlayerList().getPlayer(minecraft.player.getUUID())
                        .setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty()));
                nextStage();
            }
            case 1 -> {
                look(minecraft, 0.0f, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS && hud != null && hud.masteryLevel() >= TOP_LEVEL && hud.cooldowns().isEmpty()) {
                    LOGGER.info("[screenshots] Icon check: the HUD is drawn at level {} with every ability ready", hud.masteryLevel());
                    shotName = "hud_ability_icons";
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The HUD state never reached the client at the top level with nothing cooling down (%s)".formatted(hud));
                }
            }
            case 2 -> {
                look(minecraft, 0.0f, 0.0f);
                if (shotName == null) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        long now = player.level().getGameTime();
                        CooldownTracker<ResourceLocation> cooldowns = CooldownTracker.empty();
                        for (ResourceLocation ability : ABILITIES) {
                            long total = ReaperAbilities.cooldownTicks(player, ability);
                            cooldowns = cooldowns.started(ability, now - total / 2, total);
                        }
                        player.setData(ReaperAttachments.ABILITY_COOLDOWNS, cooldowns);
                    });
                    nextStage();
                }
            }
            case 3 -> {
                look(minecraft, 0.0f, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS && hud != null && hud.cooldowns().keySet().containsAll(ABILITIES)) {
                    LOGGER.info("[screenshots] Icon check: the HUD is drawn with every ability halfway through its cooldown");
                    shotName = "hud_ability_icons_cooling_down";
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The cooldowns of the four abilities never reached the client's HUD (%s)".formatted(hud));
                }
            }
            case 4 -> {
                if (shotName == null) {
                    enter(Phase.FINISHING);
                }
            }
            default -> {
            }
        }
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
