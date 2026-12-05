package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudSlots;
import io.github.nimsolated.armsofanotherworld.client.hud.Keywords;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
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
 * <p>It holds only the checks of the work in progress, so a run stays short. The check now in it is the mastery menu's tooltips: at full
 * mastery, with Longer Siphon picked, it opens the menu, checks that no pick tooltip and not the level 10 one shows a "Format error", a
 * "%%" or a raw language key, points at Reaching Verdict (level 7, option A) and then at the level 10 button through
 * {@link InspectClient}'s pointer seam, waits for each to be hovered, checks the tooltip as the game splits it into lines (the text, its
 * colored keywords, and level 10's line per ability) and takes {@code 01_pick_tooltip.png} and {@code 02_capstone_tooltip.png}.
 * The checks of finished work are in the git history of this file: the swing and ability pictures, the charge and dash check, the
 * mastery menu check, the Blood Siphon and Crimson Pact pick check, the Crimson Flower and Verdict pick check, the attack and Deep Wounds
 * pick check, the level 10 check, the ability icon check, the scythe's mastery look check, the audit's client fixes (a login after a
 * server switch, the mastery menu right after one, the inventory key, and ability 2 with toggled sneak), the stats panel check, the
 * critical hit check, the check of damage numbers inside a head (#134), the inspect key check with its stat and ability tooltips, the
 * stats panel corner check (#140), the ability name colors (#144) and the check that every stat and ability tooltip reads naturally (#152).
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
    /** Pictures are written on another thread, so the game stays open a moment after the last one. */
    private static final int TICKS_TO_FINISH_WRITING = 40;

    private enum Phase {
        WAITING_FOR_THE_GAME, OPENING_THE_WORLD, SETTLING_IN_THE_WORLD, OPENING_THE_MENU, OVER_A_PICK, OVER_LEVEL_10, FINISHING, DONE
    }

    /** A tooltip as the game draws it: its lines, and their text joined by spaces with the color of each of its characters. */
    private record Drawn(List<String> lines, String text, List<Integer> colors) {

        /** Whether {@code words} is in the text with every letter of it in {@code color}. */
        boolean colored(String words, int color) {
            int at = text.indexOf(words);
            if (at < 0) {
                return false;
            }
            for (int i = at; i < at + words.length(); i++) {
                if (text.charAt(i) != ' ' && colors.get(i) != color) {
                    return false;
                }
            }
            return true;
        }
    }

    private static Phase phase = Phase.WAITING_FOR_THE_GAME;
    private static long startedAt;
    private static int ticksInPhase;
    private static int ticksHovered;
    private static String pendingShot;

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
                } else if (ticksInPhase >= TICKS_TO_SETTLE_IN_THE_WORLD
                        && MasteryService.levelOf(minecraft.player, ModClasses.CRIMSON_REAPER) >= ReaperPicks.CAPSTONE_LEVEL
                        && MasteryPickService.picksOf(minecraft.player, ModClasses.CRIMSON_REAPER).picks().get(ReaperPicks.SIPHON_LEVEL).isPresent()) {
                    // Picking a mastery level announces it in the chat, which is no part of the check.
                    minecraft.gui.getChat().clearMessages(false);
                    minecraft.setScreen(new MasteryScreen(ModClasses.CRIMSON_REAPER, ReaperPicks.BOOK));
                    enter(Phase.OPENING_THE_MENU);
                } else if (ticksInPhase > TICKS_TO_SETTLE_IN_THE_WORLD + TICKS_TO_WAIT) {
                    throw failed("The full mastery and the Longer Siphon pick never reached the client");
                }
            }
            case OPENING_THE_MENU -> {
                checkEveryTooltipReadsNaturally(menu(minecraft));
                enter(Phase.OVER_A_PICK);
            }
            case OVER_A_PICK -> {
                Button pick = menu(minecraft).optionButton(ReaperPicks.VERDICT_LEVEL, PickOption.A);
                overAButton(pick, "01_pick_tooltip.png", () -> pick.getTooltip().toCharSequence(minecraft),
                        ScreenshotDirector::checkThePickTooltip, Phase.OVER_LEVEL_10);
            }
            case OVER_LEVEL_10 -> {
                MasteryScreen menu = menu(minecraft);
                overAButton(menu.capstoneButton(), "02_capstone_tooltip.png", menu::capstoneLines, drawn -> {
                    checkTheLevel10Tooltip(drawn);
                    checkItIsAllOnTheScreen(menu);
                }, Phase.FINISHING);
            }
            case FINISHING -> {
                if (ticksInPhase == 1) {
                    InspectClient.parkPointerForTest(null);
                    minecraft.setScreen(null);
                }
                if (ticksInPhase >= TICKS_TO_FINISH_WRITING) {
                    close(minecraft);
                }
            }
            default -> {
            }
        }
    }

    private static MasteryScreen menu(Minecraft minecraft) {
        if (minecraft.screen instanceof MasteryScreen menu) {
            return menu;
        }
        throw failed("The mastery menu is not open; the screen is " + minecraft.screen);
    }

    /**
     * Points at the button, waits until the menu says it is hovered, checks its tooltip's {@code lines} as the game draws them, has a
     * picture taken of it, and goes on to {@code next}.
     */
    private static void overAButton(Button button, String picture, Supplier<List<FormattedCharSequence>> lines, Consumer<Drawn> check,
            Phase next) {
        if (ticksInPhase == 1) {
            InspectClient.parkPointerForTest(new Vec2(button.getX() + button.getWidth() / 2f, button.getY() + button.getHeight() / 2f));
        }
        if (!button.isHovered()) {
            ticksHovered = 0;
            if (ticksInPhase > TICKS_TO_WAIT) {
                throw failed("The pointer never got over the button \"%s\"".formatted(button.getMessage().getString()));
            }
            return;
        }
        ticksHovered++;
        if (ticksHovered == TICKS_BEFORE_A_SHOT) {
            check.accept(drawn(lines.get()));
            pendingShot = picture;
        } else if (ticksHovered > TICKS_BEFORE_A_SHOT && pendingShot == null) {
            // The picture has been taken.
            ticksHovered = 0;
            enter(next);
        }
    }

    private static Drawn drawn(List<FormattedCharSequence> drawnLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        List<Integer> colors = new ArrayList<>();
        for (FormattedCharSequence sequence : drawnLines) {
            if (!text.isEmpty()) {
                // The game drops the space where it breaks a line, so the lines are joined with one again.
                text.append(' ');
                colors.add(-1);
            }
            StringBuilder line = new StringBuilder();
            sequence.accept((index, style, codePoint) -> {
                line.appendCodePoint(codePoint);
                text.appendCodePoint(codePoint);
                colors.add(style.getColor() == null ? -1 : style.getColor().getValue());
                return true;
            });
            lines.add(line.toString());
        }
        return new Drawn(List.copyOf(lines), text.toString(), List.copyOf(colors));
    }

    /** Every pick's tooltip and the level 10 one, as the menu built them, without a "Format error", a "%%" or a raw language key. */
    private static void checkEveryTooltipReadsNaturally(MasteryScreen menu) {
        List<Tooltip> tooltips = new ArrayList<>();
        for (int level : ReaperPicks.BOOK.pickLevels()) {
            tooltips.add(menu.optionButton(level, PickOption.A).getTooltip());
            tooltips.add(menu.optionButton(level, PickOption.B).getTooltip());
        }
        tooltips.add(menu.capstoneButton().getTooltip());
        for (Tooltip tooltip : tooltips) {
            String text = drawn(tooltip.toCharSequence(Minecraft.getInstance())).text();
            if (text.contains("Format error") || text.contains("%%") || text.contains(ModIdentity.MOD_ID + ".")) {
                throw failed("A mastery menu tooltip does not read naturally: \"%s\"".formatted(text));
            }
        }
        LOGGER.info("[screenshots] All {} mastery menu tooltips read naturally", tooltips.size());
    }

    /** Reaching Verdict's text, whole, with its stat and damage type names in their colors and the rest in the tooltip's gray. */
    private static void checkThePickTooltip(Drawn tooltip) {
        LOGGER.info("[screenshots] The pick tooltip reads {}", tooltip.lines());
        String expected = Keywords.text(ReaperPicks.BOOK.descriptionKey(ReaperPicks.VERDICT_LEVEL, PickOption.A));
        boolean right = tooltip.text().equals(expected) && tooltip.colored("Grants 10%", Keywords.DESCRIPTION)
                && tooltip.colored("Cooldown Reduction", Keywords.colorOf(Stat.COOLDOWN_REDUCTION))
                && tooltip.colored("Otherworldly Power", Keywords.colorOf(Stat.OTHERWORLDLY_POWER))
                && tooltip.colored("Otherworldly Damage", DamageNumberKind.OTHERWORLDLY.rgb());
        if (!right) {
            throw failed("The pick tooltip is wrong: %s".formatted(tooltip.lines()));
        }
    }

    /**
     * The level 10 line for the whole class first, then a line for each ability, in the HUD's order, that starts with its name in gold,
     * with the keywords inside the lines colored.
     */
    private static void checkTheLevel10Tooltip(Drawn tooltip) {
        LOGGER.info("[screenshots] The level 10 tooltip reads {}", tooltip.lines());
        List<String> lines = tooltip.lines();
        boolean right = lines.getFirst().startsWith("Every ability is enhanced again") && tooltip.text().contains("by 1.3%.")
                && tooltip.colored("Weapon Power", Keywords.colorOf(Stat.WEAPON_POWER))
                && tooltip.colored("Otherworldly Resistance", Keywords.colorOf(Stat.OTHERWORLDLY_RESISTANCE));
        int line = 0;
        for (ClassHudSlots.Slot slot : ClassHudSlots.of(ModClasses.CRIMSON_REAPER)) {
            String name = Keywords.text(slot.nameKey());
            line++;
            while (line < lines.size() && !lines.get(line).startsWith(name + ": ")) {
                line++;
            }
            right &= line < lines.size() && tooltip.colored(name, Keywords.ABILITY_NAME);
        }
        if (!right) {
            throw failed("The level 10 tooltip is wrong: %s".formatted(lines));
        }
    }

    /** The whole level 10 tooltip, its background included, is drawn on the screen: none of it is cut off at an edge. */
    private static void checkItIsAllOnTheScreen(MasteryScreen menu) {
        Vec2 pointer = InspectClient.parkedPointer();
        ScreenRectangle area = menu.capstoneTooltipArea((int) pointer.x, (int) pointer.y);
        LOGGER.info("[screenshots] The level 10 tooltip is drawn at x {} to {}, y {} to {} on a {}x{} screen", area.left(), area.right(),
                area.top(), area.bottom(), menu.width, menu.height);
        if (area.left() < 0 || area.top() < 0 || area.right() > menu.width || area.bottom() > menu.height) {
            throw failed("The level 10 tooltip runs off the screen: %s on %dx%d".formatted(area, menu.width, menu.height));
        }
    }

    /** Before each frame the view stays fixed, in first person with the GUI shown. */
    @SubscribeEvent
    public static void onRenderFramePre(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ENABLED || minecraft.player == null || phase.ordinal() < Phase.OPENING_THE_MENU.ordinal() || phase == Phase.DONE) {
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
            // The menu then shows a chosen pick in green. The world is saved, so a later run finds it picked.
            MasteryPickService.pick(player, ModClasses.CRIMSON_REAPER, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        });
    }
}
