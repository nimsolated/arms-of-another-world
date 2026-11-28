package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphon;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.SiphonLinkVisualStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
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
import net.minecraft.world.entity.animal.IronGolem;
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
    private static final int PICKS_SETTLE_TICKS = 10;
    private static final int PICKS_WAIT_LIMIT_TICKS = 400;
    /** How long past its last drain a client keeps drawing a link (the server's margin is smaller), so the end the client was told is within this of the last drain. */
    private static final long LINK_END_MARGIN_TICKS = 10;
    private static final long TICKS_BEFORE_THE_LINK_IS_LOOKED_AT = 30;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_PICKS, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static int shotsTaken;
    private static String shotName;
    private static final AtomicLong castGameTime = new AtomicLong();
    /** The target of the check, made on the server's thread and only read here. */
    private static volatile IronGolem witness;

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
            String file = "%02d_%s.png".formatted(++shotsTaken, shotName);
            Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            shotName = null;
        }
    }

    /**
     * The Longer Siphon and Pact of the Blade picks, as the real client sees them. The server picks them, casts Blood Siphon and Crimson Pact
     * on a golem in front of the player, and the client must be told what a player's client is: a link that ends nine drains later and not
     * six, and a Pact that gives 6 Weapon Power over 9 seconds (the HUD's state). A picture of the HUD and the stream is taken, and the check
     * then waits past the old six seconds to see the link still drawn, and past the new end to see it gone and nine drains' worth taken from the golem.
     */
    private static void checkThePicks(Minecraft minecraft) {
        ResourceLocation reaper = ModClasses.CRIMSON_REAPER;
        IntegratedServer server = minecraft.getSingleplayerServer();
        int waited = ticksInPhase - stageStart;
        long gameTime = minecraft.level.getGameTime();
        if (stage > 0 && stage < 3) {
            look(minecraft, 0.0f, 0.0f);
        }
        switch (stage) {
            case 0 -> {
                minecraft.options.hideGui = false;
                look(minecraft, 0.0f, 0.0f);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                    MasteryPickService.forceRespec(player, reaper);
                    MasteryPickService.pick(player, reaper, ReaperPicks.SIPHON_LEVEL, PickOption.A);
                    MasteryPickService.pick(player, reaper, ReaperPicks.PACT_LEVEL, PickOption.B);
                    player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                    player.setHealth(player.getMaxHealth());
                    player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
                    player.setYRot(0.0f);
                    player.setXRot(0.0f);
                    player.setYHeadRot(0.0f);
                    ServerLevel level = player.serverLevel();
                    level.getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                    IronGolem golem = EntityType.IRON_GOLEM.create(level);
                    golem.moveTo(0.5, player.getY(), 4.5, 180.0f, 0.0f);
                    golem.setNoAi(true);
                    golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000.0);
                    golem.setHealth(1_000.0f);
                    level.addFreshEntity(golem);
                    witness = golem;
                });
                nextStage();
            }
            case 1 -> {
                if (waited >= PICKS_SETTLE_TICKS) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        long now = player.level().getGameTime();
                        castGameTime.set(now);
                        ReaperAbilities.cast(player, 1, now);
                        ReaperAbilities.cast(player, 2, now);
                    });
                    nextStage();
                }
            }
            case 2 -> {
                HudState hud = HudStore.get();
                if (castGameTime.get() > 0 && !SiphonLinkVisualStore.links().isEmpty() && hud != null && hud.pactEndsAt() != 0) {
                    long linkEnds = SiphonLinkVisualStore.links().values().iterator().next().endsAt();
                    long drainsEnd = castGameTime.get() + BloodSiphon.instances(true) * 20L;
                    if (linkEnds < drainsEnd || linkEnds > drainsEnd + LINK_END_MARGIN_TICKS) {
                        throw failed("The client was told the link ends at %d, but nine drains end at %d".formatted(linkEnds, drainsEnd));
                    }
                    if (!hud.pactWeaponPower() || hud.pactPower() != 6 || hud.pactTotalTicks() != 180) {
                        throw failed("The HUD was told of the wrong pact: " + hud);
                    }
                    LOGGER.info("[screenshots] Pick check: the client was told of a link ending {} ticks after the cast, and of a pact of +{} Weapon Power", linkEnds - castGameTime.get(), hud.pactPower());
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The link and the pact never reached the client (cast at %d, links %s, hud %s, golem lost %.1f)".formatted(castGameTime.get(), SiphonLinkVisualStore.links(), hud, witness == null ? -1.0 : witness.getMaxHealth() - witness.getHealth()));
                }
            }
            case 3 -> {
                if (waited >= TICKS_BEFORE_THE_LINK_IS_LOOKED_AT) {
                    shotName = "siphon_link_and_pact_hud";
                    nextStage();
                }
            }
            case 4 -> {
                // Past the old six seconds the link must still be drawn: it lasts nine.
                if (shotName == null && gameTime > castGameTime.get() + 140) {
                    if (SiphonLinkVisualStore.links().isEmpty()) {
                        throw failed("The link was gone after the old six seconds, but it should last nine");
                    }
                    LOGGER.info("[screenshots] Pick check: the link is still drawn {} ticks after the cast", gameTime - castGameTime.get());
                    nextStage();
                }
            }
            case 5 -> {
                if (gameTime > castGameTime.get() + 210) {
                    double taken = witness.getMaxHealth() - witness.getHealth();
                    double expected = BloodSiphon.totalHealth(MasteryService.levelOf(minecraft.player, reaper), BloodSiphon.instances(true));
                    if (!SiphonLinkVisualStore.links().isEmpty()) {
                        throw failed("The link was still drawn after its nine drains");
                    }
                    if (Math.abs(taken - expected) > 0.05) {
                        throw failed("The golem lost %.2f, but nine drains take %.2f".formatted(taken, expected));
                    }
                    LOGGER.info("[screenshots] Pick check: nine drains took {} from the golem and the link is gone", "%.2f".formatted(taken));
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
