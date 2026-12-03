package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudLayer;
import io.github.nimsolated.armsofanotherworld.client.hud.Keywords;
import io.github.nimsolated.armsofanotherworld.client.hud.StatPanelLayer;
import io.github.nimsolated.armsofanotherworld.config.ClientConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.HudCorner;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetStore;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.phys.Vec2;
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
 * <p>It holds only the checks of the work in progress, so a run stays short. The check now in it is the inspect key: with the scythe held
 * at full mastery it holds the key through {@link InspectClient}'s test seam and waits for the overlay, parks the pointer over the Attack
 * Speed cell and then over Blood Siphon's slot, waits for each to be the one hovered, checks its tooltip and takes
 * {@code 01_stat_tooltip.png} and {@code 02_ability_tooltip.png} (Longer Siphon is picked, so its line and the capstone's follow the
 * description), lets the key go and waits for the overlay to close, and checks that it never opens while the GUI is hidden; and that
 * the tooltip of every stat and ability reads naturally, without a "Format error" or a raw language key, and that ability names in a text are colored
 * gold. The checks of finished work are in the git history of this file: the swing and ability pictures,
 * the charge and dash check, the mastery menu check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and Verdict pick
 * check, the attack and Deep Wounds pick check, the level 10 check, the ability icon check, the scythe's mastery look check, the audit's
 * client fixes (a login after a server switch, the mastery menu right after one, the inventory key, and ability 2 with toggled sneak), the
 * stats panel check, the critical hit check and the check of damage numbers inside a head (#134).
 *
 * <p>After the inspect check it moves the stats panel to the top right corner, with a potion effect on so that the panel must make room
 * for its icon, and then to the bottom left one (#140). In each it waits for the panel to be drawn there, checks that the inspect key
 * still finds its Weapon Power cell, takes {@code 03_panel_top_right.png} and {@code 04_panel_bottom_left.png}, and puts it back.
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
    private static final double FULL_MASTERY_XP = 30_000;

    private static final float LOOK_YAW = 0f;
    private static final float LOOK_PITCH = 10f;
    /** How long each step may wait for what it expects before the run fails. */
    private static final int TICKS_TO_WAIT = 100;
    /** Once the right tooltip is up, a few more ticks so the picture is taken of a frame that drew it. */
    private static final int TICKS_BEFORE_A_SHOT = 3;
    /** How long a held key with the GUI hidden is given to (wrongly) open the overlay. */
    private static final int TICKS_WITH_THE_GUI_HIDDEN = 20;
    /** Pictures are written on another thread, so the game stays open a moment after the last one. */
    private static final int TICKS_TO_FINISH_WRITING = 40;
    /** The second slot from the left: Blood Siphon. */
    private static final int SIPHON_SLOT = 1;
    /** The corners the stats panel is moved to after the inspect check, in order. */
    private static final List<HudCorner> OTHER_CORNERS = List.of(HudCorner.TOP_RIGHT, HudCorner.BOTTOM_LEFT);
    /** Where vanilla's row of good potion effect icons ends, which a panel in the top right corner must start below. */
    private static final int GOOD_EFFECTS_BOTTOM = 25;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, HOLDING_THE_KEY, OVER_A_STAT, OVER_AN_ABILITY, LETTING_GO,
        HOLDING_WITH_THE_GUI_HIDDEN, IN_ANOTHER_CORNER, FINISHING, DONE
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int ticksHovered;
    private static String pendingShot;
    private static int cornerIndex;
    /** Where the check of one corner is: 0 waits for the panel there, 1 for its tooltip, 2 for the picture, 3 for the overlay to close. */
    private static int cornerStep;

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
                } else if (ticksInPhase >= TICKS_TO_SETTLE_IN_THE_WORLD && HudStore.get() != null && StatSheetStore.get() != null
                        && StatPanelLayer.cellCenter(Stat.ATTACK_SPEED) != null && ClassHudLayer.slotCenter(SIPHON_SLOT) != null) {
                    // Picking a mastery level announces it in the chat, which is no part of the check.
                    minecraft.gui.getChat().clearMessages(false);
                    InspectClient.holdForTest(true);
                    enter(Phase.HOLDING_THE_KEY);
                } else if (ticksInPhase > TICKS_TO_SETTLE_IN_THE_WORLD + TICKS_TO_WAIT) {
                    throw failed("The stats panel and the class HUD were never drawn");
                }
            }
            case HOLDING_THE_KEY -> {
                if (minecraft.screen instanceof InspectScreen) {
                    LOGGER.info("[screenshots] Holding the inspect key opened the overlay");
                    checkEveryTooltipReadsNaturally();
                    checkTheAbilityNameColors();
                    InspectClient.parkPointerForTest(StatPanelLayer.cellCenter(Stat.ATTACK_SPEED));
                    enter(Phase.OVER_A_STAT);
                } else if (ticksInPhase > TICKS_TO_WAIT) {
                    throw failed("Holding the inspect key never opened the overlay; the screen is " + minecraft.screen);
                }
            }
            case OVER_A_STAT -> waitForTheTooltip("stat:attack_speed", "01_stat_tooltip.png", Phase.OVER_AN_ABILITY);
            case OVER_AN_ABILITY -> waitForTheTooltip("ability:blood_siphon", "02_ability_tooltip.png", Phase.LETTING_GO);
            case LETTING_GO -> {
                if (minecraft.screen == null) {
                    LOGGER.info("[screenshots] Letting the inspect key go closed the overlay");
                    minecraft.options.hideGui = true;
                    InspectClient.holdForTest(true);
                    enter(Phase.HOLDING_WITH_THE_GUI_HIDDEN);
                } else if (ticksInPhase > TICKS_TO_WAIT) {
                    throw failed("Letting the inspect key go never closed the overlay; the screen is " + minecraft.screen);
                }
            }
            case HOLDING_WITH_THE_GUI_HIDDEN -> {
                if (minecraft.screen instanceof InspectScreen) {
                    throw failed("The inspect overlay opened while the GUI was hidden");
                }
                if (ticksInPhase >= TICKS_WITH_THE_GUI_HIDDEN) {
                    LOGGER.info("[screenshots] The inspect overlay stayed shut while the GUI was hidden");
                    InspectClient.holdForTest(false);
                    minecraft.options.hideGui = false;
                    onTheServer(minecraft, player -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60)));
                    enter(Phase.IN_ANOTHER_CORNER);
                }
            }
            case IN_ANOTHER_CORNER -> inAnotherCorner(minecraft);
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
     * Waits until the overlay says the parked pointer is over {@code expected}, checks the tooltip it built, has a picture taken of it,
     * and goes on: over Blood Siphon's slot after the stat, or letting the key go after the ability.
     */
    private static void waitForTheTooltip(String expected, String picture, Phase next) {
        if (!expected.equals(InspectScreen.hovered())) {
            ticksHovered = 0;
            if (ticksInPhase > TICKS_TO_WAIT) {
                throw failed("The pointer never got the tooltip of %s; it is over \"%s\"".formatted(expected, InspectScreen.hovered()));
            }
            return;
        }
        ticksHovered++;
        if (ticksHovered == TICKS_BEFORE_A_SHOT) {
            checkTheTooltip(expected, InspectScreen.tooltipText());
            pendingShot = picture;
        } else if (ticksHovered > TICKS_BEFORE_A_SHOT && pendingShot == null) {
            // The picture has been taken.
            ticksHovered = 0;
            if (next == Phase.OVER_AN_ABILITY) {
                InspectClient.parkPointerForTest(ClassHudLayer.slotCenter(SIPHON_SLOT));
            } else {
                InspectClient.parkPointerForTest(null);
                InspectClient.holdForTest(false);
            }
            enter(next);
        }
    }

    /**
     * Moves the stats panel to the next of {@link #OTHER_CORNERS}, holds the inspect key, waits for the panel to be drawn in that corner,
     * points at its Weapon Power cell until that is the one hovered, has a picture taken, and lets go. After the last corner the panel goes
     * back to the top left and the potion effect is taken off.
     */
    private static void inAnotherCorner(Minecraft minecraft) {
        HudCorner corner = OTHER_CORNERS.get(cornerIndex);
        if (ticksInPhase == 1) {
            ClientConfig.setStatsPanelCornerForTest(corner);
            InspectClient.holdForTest(true);
            cornerStep = 0;
            ticksHovered = 0;
            return;
        }
        if (ticksInPhase > TICKS_TO_WAIT * 2) {
            throw failed("The stats panel's check in the %s corner stopped at step %d; its Weapon Power cell is at %s, the overlay %s"
                    .formatted(corner, cornerStep, describe(StatPanelLayer.cellCenter(Stat.WEAPON_POWER)),
                            minecraft.screen instanceof InspectScreen ? "open" : "shut"));
        }
        switch (cornerStep) {
            case 0 -> {
                Vec2 cell = StatPanelLayer.cellCenter(Stat.WEAPON_POWER);
                if (minecraft.screen instanceof InspectScreen && cell != null && isIn(minecraft, corner, cell)) {
                    LOGGER.info("[screenshots] The stats panel is drawn in the {} corner, its Weapon Power cell at {}", corner, describe(cell));
                    InspectClient.parkPointerForTest(cell);
                    cornerStep = 1;
                }
            }
            case 1 -> {
                ticksHovered = "stat:weapon_power".equals(InspectScreen.hovered()) ? ticksHovered + 1 : 0;
                if (ticksHovered == TICKS_BEFORE_A_SHOT) {
                    pendingShot = corner == HudCorner.TOP_RIGHT ? "03_panel_top_right.png" : "04_panel_bottom_left.png";
                    cornerStep = 2;
                }
            }
            case 2 -> {
                if (pendingShot == null) {
                    InspectClient.parkPointerForTest(null);
                    InspectClient.holdForTest(false);
                    cornerStep = 3;
                }
            }
            default -> {
                if (minecraft.screen == null) {
                    cornerIndex++;
                    if (cornerIndex < OTHER_CORNERS.size()) {
                        enter(Phase.IN_ANOTHER_CORNER);
                    } else {
                        ClientConfig.setStatsPanelCornerForTest(HudCorner.TOP_LEFT);
                        onTheServer(minecraft, ServerPlayer::removeAllEffects);
                        enter(Phase.FINISHING);
                    }
                }
            }
        }
    }

    /**
     * Whether a point is in the half of the screen the corner is in. At the top right it must also be below the potion effect icon the
     * player has, so a panel drawn over the icon does not count.
     */
    private static boolean isIn(Minecraft minecraft, HudCorner corner, Vec2 point) {
        double width = minecraft.getWindow().getGuiScaledWidth();
        double height = minecraft.getWindow().getGuiScaledHeight();
        return switch (corner) {
            case TOP_LEFT -> point.x < width / 2 && point.y < height / 2;
            case TOP_RIGHT -> point.x > width / 2 && point.y > GOOD_EFFECTS_BOTTOM && point.y < height / 2;
            case BOTTOM_LEFT -> point.x < width / 2 && point.y > height / 2;
        };
    }

    private static String describe(Vec2 point) {
        return point == null ? "nowhere" : "(%.1f, %.1f)".formatted(point.x, point.y);
    }

    /** Runs something on the server's own thread with its one player. */
    private static void onTheServer(Minecraft minecraft, Consumer<ServerPlayer> action) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    /**
     * Builds the tooltip of every stat and every ability slot and fails on one the language could not fill: a "Format error" (a lone
     * "%" read by String.format), a "%%" left unread, or a raw language key.
     */
    private static void checkEveryTooltipReadsNaturally() {
        List<List<Component>> tooltips = new ArrayList<>();
        for (Stat stat : Stat.values()) {
            tooltips.add(InspectScreen.statTooltip(stat, StatSheetStore.get()));
        }
        for (int index = 0; ClassHudLayer.slotCenter(index) != null; index++) {
            Vec2 center = ClassHudLayer.slotCenter(index);
            tooltips.add(InspectScreen.abilityTooltip(ClassHudLayer.slotAt(center.x, center.y), HudStore.get(), StatSheetStore.get()));
        }
        for (List<Component> tooltip : tooltips) {
            for (Component line : tooltip) {
                String text = line.getString();
                if (text.contains("Format error") || text.contains("%%") || text.contains(ModIdentity.MOD_ID + ".")) {
                    throw failed("A tooltip does not read naturally: \"%s\"".formatted(text));
                }
            }
        }
        LOGGER.info("[screenshots] All {} stat and ability tooltips read naturally", tooltips.size());
    }

    /** A text that names abilities gets them in gold, the longest name whole ("Verdict of the Blood God"), and the rest stays plain (#144). */
    private static void checkTheAbilityNameColors() {
        int plain = 0xAAAAAA;
        Map<String, Integer> colors = new LinkedHashMap<>();
        Keywords.highlight("Blood Siphon stacks Deep Wounds before Verdict of the Blood God lands.", plain).visit((style, text) -> {
            colors.put(text, style.getColor() == null ? -1 : style.getColor().getValue());
            return Optional.empty();
        }, Style.EMPTY);
        LOGGER.info("[screenshots] The ability names are colored {}", colors);
        int gold = Keywords.ABILITY_NAME;
        if (colors.getOrDefault("Blood Siphon", -1) != gold || colors.getOrDefault("Deep Wounds", -1) != gold
                || colors.getOrDefault("Verdict of the Blood God", -1) != gold || colors.getOrDefault(" stacks ", -1) != plain) {
            throw failed("The ability names in a text are not colored gold: " + colors);
        }
    }

    /** The lines the tooltip must have, so a picture of the wrong or an empty tooltip fails the run. */
    private static void checkTheTooltip(String hovered, List<String> lines) {
        LOGGER.info("[screenshots] The tooltip of {} reads {}", hovered, lines);
        boolean right;
        if (hovered.startsWith("stat:")) {
            String shownValue = StatPanelLayer.drawnTexts().get(Stat.ATTACK_SPEED.ordinal());
            right = lines.size() == 3 && lines.get(0).equals("Attack Speed") && lines.get(1).equals(shownValue)
                    && lines.get(2).startsWith("How many basic attacks");
        } else {
            right = lines.size() == 6 && lines.get(0).equals("Blood Siphon") && lines.get(1).startsWith("Key: ")
                    && lines.get(2).startsWith("Cooldown: ") && lines.get(2).endsWith(" s") && lines.get(3).contains("Otherworldly Damage")
                    && !lines.get(3).contains("%") && lines.get(4).equals("Longer Siphon: Increases the duration by 50% of the original.")
                    && lines.get(5).startsWith("Level 10: Lasts until its target dies");
        }
        if (!right) {
            throw failed("The tooltip of %s is wrong: %s".formatted(hovered, lines));
        }
    }

    /** Before each frame the view stays fixed, in first person with the GUI shown (unless a step hides it). */
    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ENABLED || minecraft.player == null || phase.ordinal() < Phase.HOLDING_THE_KEY.ordinal() || phase == Phase.DONE) {
            return;
        }
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        look(minecraft, LOOK_PITCH, LOOK_YAW);
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || pendingShot == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screenshot.grab(minecraft.gameDirectory, pendingShot, minecraft.getMainRenderTarget(),
                message -> LOGGER.info("[screenshots] {}", message.getString()));
        pendingShot = null;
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

    /** Fixed weather and time, and a player on the ground at the spawn holding the scythe at the full mastery level, all on the server's own thread. */
    private static void setUpTheScene(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null) {
            throw failed("There is no integrated server to set the scene on");
        }
        minecraft.options.hideGui = false;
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
            // Blood Siphon's tooltip then shows the pick's line and the capstone's (#143). The world is saved, so a later run finds it picked.
            MasteryPickService.pick(player, ModClasses.CRIMSON_REAPER, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        });
    }
}
