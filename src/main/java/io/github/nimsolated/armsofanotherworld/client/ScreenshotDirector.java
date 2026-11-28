package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModEntities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.SiphonLinkVisualStore;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
 * Verdict pick check, the attack and Deep Wounds pick check) are in the git history of this file and can be brought back when that work changes again.
 * The check in it now is the level 10 check.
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
    /** The flower's guard lasts 240 ticks on the server; the client sees it start and end a tick or two off. */
    private static final int GUARD_LEAST_TICKS = 235;
    private static final int GUARD_MOST_TICKS = 260;
    private static final double GUARD_RESISTANCE = 30.0;
    /** With the level 10 enhancement a Deep Wounds stack lasts 240 ticks (120 without it). */
    private static final long STACK_TICKS_LEAST = 200;
    private static final long STACK_TICKS_MOST = 245;
    /** The Blood Siphon of level 10 must still be drawn this long after the cast, where the usual one ends after about 6 s. */
    private static final long SIPHON_STILL_DRAWN_TICKS = 300;
    /** The target is moved this far away once the link is drawn: past the usual 18 block break and within the 24 of level 10. */
    private static final double SIPHON_FAR_BLOCKS = 21.0;
    /** The stream is measured only after this, once the motes let off at the target's near place have arrived. */
    private static final long SIPHON_FAR_SETTLE_TICKS = 60;
    /** A mote this close to the Reaper's chest has reached them. */
    private static final double MOTE_ARRIVED_BLOCKS = 2.0;
    /** A cow is lower than the player's eyes (1.4 blocks against 1.62), so the Reaper looks down a little to have it under the crosshair 2.5 blocks away. */
    private static final float COW_AIM_PITCH = 20.0f;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING_LEVEL_TEN, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static String shotName;
    private static long guardSeenAt = -1;
    private static long guardGoneAt = -1;
    private static long siphonSeenAt = -1;
    private static boolean hudShotTaken;
    private static double closestMote = Double.MAX_VALUE;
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
                    enter(Phase.CHECKING_LEVEL_TEN);
                }
            }
            case CHECKING_LEVEL_TEN -> checkLevelTen(minecraft);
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
        if (ENABLED && phase == Phase.CHECKING_LEVEL_TEN && shotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, "01_" + shotName + ".png", minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            shotName = null;
        }
    }

    /**
     * The level 10 enhancements, as the real client sees them. A Crimson Flower that grants its guard is planted on the player: the client must see +30
     * Weapon and Otherworldly Resistance on its own attributes, and see them gone about 12 seconds later; with a Crimson Pact cast as well, the HUD state
     * must hold both effects, with a picture of the HUD. The Verdict then kills a cow with 1 health
     * and the client's synced kill counter must read 1. A Deep Wounds stack put on a cow must be shown to last about 240 ticks (the usual is 120). A
     * Blood Siphon on a cow with a great deal of health, moved 21 blocks away, must still be drawn 15 seconds after the cast (the usual one ends after 6)
     * with its stream reaching the Reaper, and be gone once the cow is. Last, the mastery menu is shown with its kill counter line, with a picture.
     */
    private static void checkLevelTen(Minecraft minecraft) {
        ResourceLocation reaper = ModClasses.CRIMSON_REAPER;
        IntegratedServer server = minecraft.getSingleplayerServer();
        int waited = ticksInPhase - stageStart;
        int playerId = minecraft.player.getId();
        long clientNow = minecraft.level.getGameTime();
        trackTheGuard(minecraft, clientNow);
        switch (stage) {
            case 0 -> {
                minecraft.options.hideGui = false;
                look(minecraft, 0.0f, 0.0f);
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                    MasteryPickService.forceRespec(player, reaper);
                    MasteryPickService.addCounter(player, reaper, ReaperPicks.COUNTER_VERDICT_KILLS,
                            -MasteryPickService.counter(player, reaper, ReaperPicks.COUNTER_VERDICT_KILLS));
                    player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                    player.setHealth(player.getMaxHealth());
                    player.teleportTo(0.5, player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5);
                    player.setYRot(0.0f);
                    player.setXRot(0.0f);
                    player.setYHeadRot(0.0f);
                    player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                    player.serverLevel().getEntities(EntityTypeTest.forClass(CrimsonFlowerEntity.class), flower -> true).forEach(Entity::discard);
                });
                nextStage();
            }
            case 1 -> {
                look(minecraft, 0.0f, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        CrimsonFlowerEntity flower = new CrimsonFlowerEntity(ModEntities.CRIMSON_FLOWER.get(), player.serverLevel());
                        flower.moveTo(player.getX(), player.getY(), player.getZ());
                        flower.plant(player, 10, 10, 10, 6.0, false, true);
                        player.serverLevel().addFreshEntity(flower);
                    });
                    nextStage();
                }
            }
            case 2 -> {
                look(minecraft, 0.0f, 0.0f);
                if (guardSeenAt >= 0) {
                    LOGGER.info("[screenshots] Level 10 check: the client sees +{} Weapon and Otherworldly Resistance", GUARD_RESISTANCE);
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        // A Crimson Pact as well, so the HUD has two effects to show at once.
                        ReaperAbilities.cast(player, 2, player.level().getGameTime());
                        player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                        Mob cow = EntityType.COW.create(player.serverLevel());
                        cow.moveTo(0.5, player.getY(), player.getZ() + 2.5, 180.0f, 0.0f);
                        cow.setNoAi(true);
                        cow.setHealth(1.0f);
                        player.serverLevel().addFreshEntity(cow);
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The client never saw the flower's +30 Weapon and Otherworldly Resistance");
                }
            }
            case 3 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                HudState hud = HudStore.get();
                boolean bothShown = hud != null && hud.pactEndsAt() > clientNow && hud.guardEndsAt() > clientNow && hud.guardResistance() == (int) GUARD_RESISTANCE;
                if (!hudShotTaken) {
                    if (bothShown && waited >= PICKS_SETTLE_TICKS) {
                        LOGGER.info("[screenshots] Level 10 check: the HUD shows the Crimson Pact and the flower's +{} resistance for {} more ticks", hud.guardResistance(),
                                hud.guardEndsAt() - clientNow);
                        shotName = "hud_pact_and_flower_resistance";
                        hudShotTaken = true;
                    } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                        throw failed("The HUD state never showed both the Crimson Pact and the flower's resistance (%s)".formatted(hud));
                    }
                } else if (shotName == null) {
                    server.execute(() -> ReaperAbilities.cast(server.getPlayerList().getPlayer(minecraft.player.getUUID()), 4,
                            minecraft.level.getGameTime()));
                    nextStage();
                }
            }
            case 4 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                int kills = MasteryPickService.counter(minecraft.player, reaper, ReaperPicks.COUNTER_VERDICT_KILLS);
                if (kills >= 1) {
                    if (kills != 1) {
                        throw failed("The client's kill counter reads %d, but 1 was expected".formatted(kills));
                    }
                    LOGGER.info("[screenshots] Level 10 check: the Verdict killed the cow and the client's counter reads {}", kills);
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                        cowId = cow(player.serverLevel(), 0.5, player.getY(), player.getZ() + 2.5).getId();
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The Verdict never killed the cow with 1 health, or the client was never told (counter %d)".formatted(kills));
                }
            }
            case 5 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                if (waited >= PICKS_SETTLE_TICKS) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        DeepWounds.apply(player, (LivingEntity) player.serverLevel().getEntity(cowId), 1, player.level().getGameTime(), 10, 10);
                    });
                    nextStage();
                }
            }
            case 6 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                var entry = DeepWoundsHudStore.entries().get(cowId);
                if (entry != null) {
                    long lasts = entry.expiresAt() - clientNow;
                    if (lasts < STACK_TICKS_LEAST || lasts > STACK_TICKS_MOST) {
                        throw failed("The stack was shown to last %d more ticks, but about 240 were expected at level 10".formatted(lasts));
                    }
                    LOGGER.info("[screenshots] Level 10 check: a Deep Wounds stack lasts {} more ticks", lasts);
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
                        ReaperAbilities.cast(player, 1, player.level().getGameTime());
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The Deep Wounds stack never reached the client");
                }
            }
            case 7 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                boolean drawn = SiphonLinkVisualStore.links().containsKey(playerId);
                if (siphonSeenAt >= 0 && clientNow - siphonSeenAt >= SIPHON_FAR_SETTLE_TICKS) {
                    closestMote = Math.min(closestMote, closestBloodMote(minecraft));
                }
                if (drawn && siphonSeenAt < 0) {
                    siphonSeenAt = clientNow;
                    // Farther than the usual 18 block break, where the level 10 link still holds and its stream must still reach the Reaper.
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.serverLevel().getEntity(cowId).teleportTo(0.5, player.getY(), player.getZ() + SIPHON_FAR_BLOCKS);
                    });
                } else if (!drawn && siphonSeenAt >= 0) {
                    throw failed("The Blood Siphon stopped being drawn %d ticks after the cast, but it should last until the cow is gone".formatted(clientNow - siphonSeenAt));
                } else if (siphonSeenAt >= 0 && clientNow - siphonSeenAt >= SIPHON_STILL_DRAWN_TICKS) {
                    if (closestMote > MOTE_ARRIVED_BLOCKS) {
                        throw failed("The stream of a target %.0f blocks away never reached the Reaper (the closest mote came within %.1f blocks)".formatted(SIPHON_FAR_BLOCKS, closestMote));
                    }
                    LOGGER.info("[screenshots] Level 10 check: the Blood Siphon is still drawn {} ticks after the cast, and its stream from {} blocks away comes within {} blocks of the Reaper",
                            clientNow - siphonSeenAt, SIPHON_FAR_BLOCKS, "%.2f".formatted(closestMote));
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                        player.serverLevel().getEntities(EntityTypeTest.forClass(Mob.class), mob -> true).forEach(Entity::discard);
                    });
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS + (int) SIPHON_STILL_DRAWN_TICKS) {
                    throw failed("The Blood Siphon was never drawn on the client");
                }
            }
            case 8 -> {
                look(minecraft, COW_AIM_PITCH, 0.0f);
                if (!SiphonLinkVisualStore.links().containsKey(playerId)) {
                    LOGGER.info("[screenshots] Level 10 check: the Blood Siphon is gone with its target");
                    nextStage();
                } else if (waited > PICKS_WAIT_LIMIT_TICKS) {
                    throw failed("The Blood Siphon is still drawn after its target is gone");
                }
            }
            case 9 -> {
                look(minecraft, 0.0f, 0.0f);
                if (guardGoneAt >= 0 || waited > PICKS_WAIT_LIMIT_TICKS) {
                    if (guardGoneAt < 0) {
                        throw failed("The flower's resistance never ended on the client");
                    }
                    long guarded = guardGoneAt - guardSeenAt;
                    if (guarded < GUARD_LEAST_TICKS || guarded > GUARD_MOST_TICKS) {
                        throw failed("The flower's resistance lasted %d ticks, but about 240 (12 s) were expected".formatted(guarded));
                    }
                    LOGGER.info("[screenshots] Level 10 check: the flower's resistance lasted {} ticks", guarded);
                    MasteryMenuClient.open(minecraft);
                    if (!(minecraft.screen instanceof MasteryScreen)) {
                        throw failed("The mastery menu did not open");
                    }
                    nextStage();
                }
            }
            case 10 -> {
                parkTheCursor(minecraft);
                if (waited >= PICKS_SETTLE_TICKS) {
                    shotName = "mastery_menu_with_verdict_kills";
                    nextStage();
                }
            }
            case 11 -> {
                if (shotName == null) {
                    minecraft.setScreen(null);
                    enter(Phase.FINISHING);
                }
            }
            default -> {
            }
        }
    }

    /**
     * A menu opened by the game puts the cursor where the screen was opened from, which may be over a button and then covers rows with its tooltip.
     * The mouse handler keeps the position in fields that only the window's own events move, so they are set directly.
     */
    private static void parkTheCursor(Minecraft minecraft) {
        try {
            for (String field : new String[] {"xpos", "ypos"}) {
                var handle = net.minecraft.client.MouseHandler.class.getDeclaredField(field);
                handle.setAccessible(true);
                handle.setDouble(minecraft.mouseHandler, 2.0);
            }
        } catch (ReflectiveOperationException exception) {
            throw failed("The cursor could not be moved out of the way: " + exception);
        }
    }

    /**
     * How close the nearest Blood Siphon mote is to the player's chest. The particle engine keeps its particles to itself, so they are read through its
     * one map field.
     */
    private static double closestBloodMote(Minecraft minecraft) {
        double chestY = minecraft.player.getY(0.65);
        double closest = Double.MAX_VALUE;
        try {
            for (var field : net.minecraft.client.particle.ParticleEngine.class.getDeclaredFields()) {
                if (!java.util.Map.class.isAssignableFrom(field.getType()) || java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                field.setAccessible(true);
                for (Object queue : ((java.util.Map<?, ?>) field.get(minecraft.particleEngine)).values()) {
                    if (!(queue instanceof Iterable<?> particles)) {
                        continue;
                    }
                    for (Object particle : particles) {
                        if (particle instanceof BloodDrainParticle mote) {
                            var at = mote.getBoundingBox().getCenter();
                            closest = Math.min(closest, at.distanceTo(new net.minecraft.world.phys.Vec3(minecraft.player.getX(), chestY, minecraft.player.getZ())));
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException exception) {
            throw failed("The particles could not be read: " + exception);
        }
        return closest;
    }

    /** Notes the client ticks at which its own player's resistances went up by 30 and came back down, whatever the check is doing meanwhile. */
    private static void trackTheGuard(Minecraft minecraft, long clientNow) {
        double weapon = minecraft.player.getAttributeValue(ModAttributes.WEAPON_RESISTANCE);
        double otherworldly = minecraft.player.getAttributeValue(ModAttributes.OTHERWORLDLY_RESISTANCE);
        if (guardSeenAt < 0 && weapon == GUARD_RESISTANCE && otherworldly == GUARD_RESISTANCE) {
            guardSeenAt = clientNow;
        } else if (guardSeenAt >= 0 && guardGoneAt < 0 && weapon == 0 && otherworldly == 0) {
            guardGoneAt = clientNow;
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
