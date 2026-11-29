package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudStore;
import io.github.nimsolated.armsofanotherworld.hud.DamageNumberStore;
import io.github.nimsolated.armsofanotherworld.hud.DeepWoundsHudStore;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.ReapDashStore;
import io.github.nimsolated.armsofanotherworld.hud.ScytheSwingStore;
import io.github.nimsolated.armsofanotherworld.hud.VisualStores;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryCurves;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.mastery.PickBooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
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
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

/**
 * A development tool that does nothing unless the game is started with {@code -Darmsofanotherworld.screenshots=true} (the
 * {@code runClientShots} Gradle task). It opens a flat test world by itself, puts the player in a set scene holding the scythe, runs
 * the checks of the work in progress, saves its pictures to {@code <game folder>/screenshots/} and closes the game, so a change
 * can be checked by looking at the pictures and by what the real client does, instead of by hand.
 *
 * <p>It holds only the checks of the work in progress, so a run stays short. With none in progress the run still loads the client, opens
 * a world and closes, which is what the CI job needs to catch a crash while the client loads. The checks of finished work (the swing and
 * ability pictures, the charge and dash check, the mastery menu check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and
 * Verdict pick check, the attack and Deep Wounds pick check, the level 10 check, the ability icon check, the scythe's mastery look check) are
 * in the git history of this file and can be brought back when that work changes again. The checks in it now are those of the client
 * fixes from the audit: nothing left over from before a login after a server switch, the mastery menu's level right after one, the inventory key, and ability 2
 * with toggled sneak.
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
    private static final int SETTLE_TICKS = 10;
    private static final int WAIT_LIMIT_TICKS = 400;
    /** An id no entity has, so what is put in the stores before the login cannot be mistaken for what the server says after it. */
    private static final int NO_ENTITY = -7;
    private static final long FAR_FUTURE = Long.MAX_VALUE / 2;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, CHECKING, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int stage;
    private static int stageStart;
    private static int shotNumber;
    private static String shotName;
    private static HudState seededHudState;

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
            // A run that failed during the toggled sneak check left the option on in the test game folder.
            options.toggleCrouch().set(false);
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
                    enter(Phase.CHECKING);
                }
            }
            case CHECKING -> check(minecraft);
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
        if (ENABLED && phase == Phase.CHECKING && shotName != null) {
            Minecraft minecraft = Minecraft.getInstance();
            String file = "%02d_%s.png".formatted(++shotNumber, shotName);
            Screenshot.grab(minecraft.gameDirectory, file, minecraft.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
            shotName = null;
        }
    }

    /**
     * Something in every store the client keeps about the world it is in. A proxy moves a player from one server to the next by sending the
     * connection back to its configuration phase, without the logout the stores used to be cleared on, so whatever is in them when a login
     * begins must be gone after it.
     */
    private static void seedTheStores() {
        seededHudState = new HudState(ClassSwitchState.Phase.NEUTRAL, Optional.empty(), 0, 0, Map.of(), 7, List.of(), 0, 0, 0, false, 0, 0, 0);
        HudStore.set(seededHudState);
        ComboHudStore.set(3, FAR_FUTURE);
        DamageNumberStore.add(new DamageNumberStore.Number(0, 0, 0, "seeded", 0xFFFFFF, 0, 0, 0));
        DeepWoundsHudStore.record(NO_ENTITY, 3, 6, FAR_FUTURE, 0);
        ReapDashStore.start(10, 2.0, 0.0);
        ScytheSwingStore.start(NO_ENTITY, ScytheAnimations.COMBO_1, 0);
        VisualStores.PACT_AURAS.record(NO_ENTITY, FAR_FUTURE);
        VisualStores.SIPHON_LINKS.record(NO_ENTITY, new VisualStores.SiphonLink(NO_ENTITY, FAR_FUTURE));
        VisualStores.DEEP_WOUNDS.record(NO_ENTITY, new VisualStores.Wounds(3, FAR_FUTURE));
    }

    private static void checkNothingIsLeftFromBeforeTheLogin() {
        List<String> left = new ArrayList<>();
        if (HudStore.get() == seededHudState) {
            left.add("the HUD state");
        }
        if (ComboHudStore.hitNumber() != 0) {
            left.add("the combo");
        }
        if (DamageNumberStore.size() != 0) {
            left.add("damage numbers");
        }
        if (!DeepWoundsHudStore.entries().isEmpty()) {
            left.add("the HUD's Deep Wounds targets");
        }
        if (ReapDashStore.current() != null) {
            left.add("a dash");
        }
        if (ScytheSwingStore.size() != 0) {
            left.add("a swing");
        }
        if (!VisualStores.PACT_AURAS.entries().isEmpty() || !VisualStores.SIPHON_LINKS.entries().isEmpty() || !VisualStores.DEEP_WOUNDS.entries().isEmpty()) {
            left.add("effects on entities");
        }
        if (!left.isEmpty()) {
            throw failed("What the client was told before the login is still there after it: " + String.join(", ", left));
        }
        LOGGER.info("[screenshots] Login check: nothing from before the login is left");
    }

    private static void check(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        int waited = ticksInPhase - stageStart;
        if (minecraft.player != null) {
            look(minecraft, 0.0f, 0.0f);
        }
        switch (stage) {
            // A server switch behind a proxy sends the connection back to its configuration phase and logs in again with no logout in between,
            // which singleplayer cannot do (NeoForge drops a connection that reconfigures), so the login event is fired the way NeoForge fires it.
            case 0 -> {
                seedTheStores();
                ClientHooks.firePlayerLogin(minecraft.gameMode, minecraft.player, minecraft.getConnection().getConnection());
                checkNothingIsLeftFromBeforeTheLogin();
                nextStage();
            }
            // The mastery menu right after a login: the player holds no class weapon, so the server keeps no class state and sends no HUD state.
            case 1 -> {
                server.execute(() -> {
                    ServerPlayer player = serverPlayer(minecraft, server);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.removeData(ClassAttachments.CLASS_STATE);
                });
                nextStage();
            }
            case 2 -> {
                if (waited >= SETTLE_TICKS) {
                    HudStore.clear();
                    minecraft.setScreen(new MasteryScreen(ModClasses.CRIMSON_REAPER, PickBooks.of(ModClasses.CRIMSON_REAPER).orElseThrow()));
                    nextStage();
                }
            }
            case 3 -> {
                int level = minecraft.screen instanceof MasteryScreen menu ? menu.level() : -1;
                if (waited >= SETTLE_TICKS && level == MasteryCurves.MAX_LEVEL) {
                    LOGGER.info("[screenshots] Menu check: right after a login, with no class weapon held, the menu shows level {}", level);
                    shotName = "mastery_menu_after_login";
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("With no class weapon held since the login the mastery menu shows level %d, not %d".formatted(level, MasteryCurves.MAX_LEVEL));
                }
            }
            case 4 -> {
                if (shotName == null) {
                    minecraft.setScreen(null);
                    server.execute(() -> serverPlayer(minecraft, server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get())));
                    nextStage();
                }
            }
            // The inventory key: G opens the inventory while ability 3 has E, and Tab is left to the player list.
            case 5 -> {
                if (waited == 1) {
                    resetTheKeys(minecraft);
                    if (AbilityKeys.OPEN_INVENTORY.getDefaultKey().equals(minecraft.options.keyPlayerList.getDefaultKey())) {
                        throw failed("The inventory key's default is the player list's key, %s".formatted(AbilityKeys.OPEN_INVENTORY.getDefaultKey().getName()));
                    }
                }
                if (waited >= SETTLE_TICKS && minecraft.screen == null && minecraft.player.getMainHandItem().getItem() instanceof ClassWeaponItem) {
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_G));
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("The player never held the scythe again");
                }
            }
            case 6 -> {
                if (minecraft.screen instanceof EffectRenderingInventoryScreen<?>) {
                    LOGGER.info("[screenshots] Inventory key check: G opened the inventory");
                    minecraft.setScreen(null);
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("G did not open the inventory while the scythe was held, the screen is %s".formatted(minecraft.screen));
                }
            }
            case 7 -> {
                if (waited >= SETTLE_TICKS) {
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_TAB));
                    nextStage();
                }
            }
            case 8 -> {
                if (minecraft.screen != null) {
                    throw failed("Tab opened %s while the scythe was held, and it belongs to the player list".formatted(minecraft.screen));
                }
                if (waited >= SETTLE_TICKS) {
                    LOGGER.info("[screenshots] Inventory key check: Tab opened nothing");
                    nextStage();
                }
            }
            // Ability 2 on the sneak key with "Sneak: Toggle" on: a tap toggles sneak and must still cast Crimson Pact.
            case 9 -> {
                HudState state = HudStore.get();
                if (state != null && state.phase() == ClassSwitchState.Phase.ACTIVE) {
                    server.execute(() -> serverPlayer(minecraft, server).removeData(ReaperAttachments.ABILITY_COOLDOWNS));
                    minecraft.options.toggleCrouch().set(true);
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("The Reaper class never became active again after the scythe was given back");
                }
            }
            case 10 -> {
                if (waited >= SETTLE_TICKS && HudStore.get().cooldowns().isEmpty()) {
                    KeyMapping.set(minecraft.options.keyShift.getKey(), true);
                    KeyMapping.click(minecraft.options.keyShift.getKey());
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("The cooldowns were not cleared before the toggled sneak check");
                }
            }
            case 11 -> {
                KeyMapping.set(minecraft.options.keyShift.getKey(), false);
                nextStage();
            }
            case 12 -> {
                if (HudStore.get().cooldowns().containsKey(ReaperAbilities.CRIMSON_PACT)) {
                    LOGGER.info("[screenshots] Toggled sneak check: a tap of the sneak key cast Crimson Pact");
                    minecraft.options.toggleCrouch().set(false);
                    minecraft.options.keyShift.setDown(false);
                    nextStage();
                } else if (waited > WAIT_LIMIT_TICKS) {
                    throw failed("With Sneak: Toggle on, a tap of the sneak key did not cast Crimson Pact");
                }
            }
            // The HUD with its key labels, and the Pact's cooldown and timer from the check before.
            case 13 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.options.hideGui = false;
                if (waited >= SETTLE_TICKS) {
                    minecraft.gui.getChat().clearMessages(false);
                    shotName = "hud_first_person";
                    nextStage();
                }
            }
            default -> {
                if (shotName == null) {
                    enter(Phase.FINISHING);
                }
            }
        }
    }

    /** Earlier runs save their key bindings in the test game folder, so every key a check presses starts from its default. */
    private static void resetTheKeys(Minecraft minecraft) {
        for (KeyMapping key : List.of(AbilityKeys.OPEN_INVENTORY, AbilityKeys.ABILITY_2, AbilityKeys.ABILITY_3, minecraft.options.keyInventory,
                minecraft.options.keyShift, minecraft.options.keyPlayerList)) {
            key.setKey(key.getDefaultKey());
        }
        KeyMapping.resetMapping();
    }

    private static ServerPlayer serverPlayer(Minecraft minecraft, IntegratedServer server) {
        return server.getPlayerList().getPlayer(minecraft.player.getUUID());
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
