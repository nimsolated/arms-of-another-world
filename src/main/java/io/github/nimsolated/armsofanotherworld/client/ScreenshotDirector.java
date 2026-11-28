package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.hud.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.CameraType;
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
 * ability pictures, the charge and dash check, the mastery menu check, the Blood Siphon and Crimson Pact pick check) are in the git history
 * of this file and can be brought back when that work changes again. The check in it now is the Crimson Flower and Verdict pick check.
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

    private static final int PICKS_SETTLE_TICKS = 10;
    private static final int PICKS_WAIT_LIMIT_TICKS = 400;
    private static final long TICKS_BEFORE_THE_RING_IS_PHOTOGRAPHED = 30;
    /** A cow is lower than the player's eyes (1.4 blocks against 1.62), so the Reaper looks down a little to have it under the crosshair 4 blocks away. */
    private static final float COW_AIM_PITCH = 13.0f;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_THE_PICKS, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static String shotName;
    private static final AtomicLong castGameTime = new AtomicLong();
    /** The cows of the check, made on the server's thread and only read here. */
    private static volatile int verdictCowId;
    private static volatile int[] flowerCowIds = new int[0];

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
     * The Sharpened Petals and Objective Verdict picks, as the real client sees them. First the server casts Verdict on a cow: the client must be shown
     * the landing as Weapon Damage (its number in the Weapon color, since the damage type decides it) and the cow with the maximum Deep Wounds stacks.
     * Then it plants a flower at the Reaper's feet with three cows around it at 2.05, 4.05 and 7.05 blocks (nearest points): the client must be told a burst
     * 9 blocks wide that comes 60 ticks after planting, and then the stacks of 6, 4 and 2 on those cows. A picture of the ring is taken from above.
     */
    private static void checkThePicks(Minecraft minecraft) {
        ResourceLocation reaper = ModClasses.CRIMSON_REAPER;
        IntegratedServer server = minecraft.getSingleplayerServer();
        int waited = ticksInPhase - stageStart;
        long gameTime = minecraft.level.getGameTime();
        if (stage >= 1 && stage <= 2) {
            look(minecraft, COW_AIM_PITCH, 0.0f);
        }
        switch (stage) {
            case 0 -> {
                minecraft.options.hideGui = false;
                look(minecraft, COW_AIM_PITCH, 0.0f);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                    MasteryPickService.forceRespec(player, reaper);
                    MasteryPickService.pick(player, reaper, ReaperPicks.FLOWER_LEVEL, PickOption.B);
                    MasteryPickService.pick(player, reaper, ReaperPicks.VERDICT_LEVEL, PickOption.B);
                    player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                    player.setHealth(player.getMaxHealth());
                    player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
                    player.setYRot(0.0f);
                    player.setXRot(COW_AIM_PITCH);
                    player.setYHeadRot(0.0f);
                    ServerLevel level = player.serverLevel();
                    level.getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                    verdictCowId = cow(level, 0.5, player.getY(), 4.5).getId();
                });
                nextStage();
            }
            case 1 -> {
                if (waited >= PICKS_SETTLE_TICKS) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        long now = player.level().getGameTime();
                        castGameTime.set(now);
                        ReaperAbilities.cast(player, 4, now);
                    });
                    nextStage();
                }
            }
            case 2 -> {
                // 60 ticks of delay, and the message about the stacks comes with the landing.
                var entry = DeepWoundsHudStore.entries().get(verdictCowId);
                if (castGameTime.get() > 0 && entry != null && entry.stacks() > 0) {
                    boolean weaponNumber = false;
                    for (DamageNumberStore.Number number : DamageNumberStore.numbers()) {
                        weaponNumber |= number.rgb() == DamageNumberKind.WEAPON.rgb();
                    }
                    if (entry.stacks() != 6 || !weaponNumber) {
                        throw failed("The landing showed %d stacks (6 expected) and a Weapon colored number: %s".formatted(entry.stacks(), weaponNumber));
                    }
                    LOGGER.info("[screenshots] Pick check: Objective Verdict landed {} ticks after the cast as a Weapon colored number with {} stacks on the cow", gameTime - castGameTime.get(), entry.stacks());
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                        player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                        ServerLevel level = player.serverLevel();
                        double y = player.getY();
                        // The flower is planted at the Reaper's feet (they look straight down), so the cows' nearest points are 2.05, 4.05 and 7.05 blocks away.
                        flowerCowIds = new int[] {cow(level, 0.5 + 2.5, y, 0.5).getId(), cow(level, 0.5 + 4.5, y, 0.5).getId(), cow(level, 0.5 + 7.5, y, 0.5).getId()};
                    });
                    DeepWoundsHudStore.clear();
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The Verdict's landing never reached the client (stacks entry: %s, cast at %d, now %d, entries %s, hud %s, scythes %d, cow %d)".formatted(entry, castGameTime.get(), gameTime, DeepWoundsHudStore.entries(), HudStore.get(), minecraft.level.getEntitiesOfClass(io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity.class, minecraft.player.getBoundingBox().inflate(40)).size(), verdictCowId));
                }
            }
            case 3 -> {
                if (flowerCowIds.length == 3 && waited >= PICKS_SETTLE_TICKS) {
                    look(minecraft, 90.0f, 0.0f);
                    minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.setXRot(90.0f);
                        long now = player.level().getGameTime();
                        castGameTime.set(now);
                        ReaperAbilities.cast(player, 3, now);
                    });
                    nextStage();
                }
            }
            case 4 -> {
                look(minecraft, 90.0f, 0.0f);
                CrimsonFlowerEntity flower = null;
                for (CrimsonFlowerEntity candidate : minecraft.level.getEntitiesOfClass(CrimsonFlowerEntity.class, minecraft.player.getBoundingBox().inflate(40))) {
                    flower = candidate;
                }
                if (flower != null && castGameTime.get() > 0) {
                    long fuse = flower.burstAtTick() - castGameTime.get();
                    if (Math.abs(flower.radiusBlocks() - 9.0f) > 0.01 || fuse != 60) {
                        throw failed("The client was told a flower of radius %.2f bursting %d ticks after planting, not 9 and 60".formatted(flower.radiusBlocks(), fuse));
                    }
                    LOGGER.info("[screenshots] Pick check: the client was told of a flower of radius {} that bursts {} ticks after planting", flower.radiusBlocks(), fuse);
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The flower never reached the client");
                }
            }
            case 5 -> {
                look(minecraft, 90.0f, 0.0f);
                if (waited >= TICKS_BEFORE_THE_RING_IS_PHOTOGRAPHED) {
                    shotName = "flower_ring_from_above";
                    nextStage();
                }
            }
            case 6 -> {
                if (shotName == null && gameTime > castGameTime.get() + 80) {
                    int[] expected = {6, 4, 2};
                    for (int cow = 0; cow < 3; cow++) {
                        var entry = DeepWoundsHudStore.entries().get(flowerCowIds[cow]);
                        int stacks = entry == null ? 0 : entry.stacks();
                        if (stacks != expected[cow]) {
                            throw failed("Cow %d showed %d stacks, but %d were expected by its distance from the flower".formatted(cow + 1, stacks, expected[cow]));
                        }
                    }
                    LOGGER.info("[screenshots] Pick check: the cows 2, 4 and 7 blocks from the flower showed 6, 4 and 2 stacks");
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
