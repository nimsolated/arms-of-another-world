package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudSlots;
import io.github.nimsolated.armsofanotherworld.client.hud.Keywords;
import io.github.nimsolated.armsofanotherworld.framework.hud.CooldownText;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickRules;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryProgress;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPicks;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.MasteryPickPayload;
import io.github.nimsolated.armsofanotherworld.network.MasteryRespecPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector2ic;

/**
 * The menu where a class's mastery picks are seen and made. It knows no class by name: it draws the rows of the class's pick book, with
 * the level and the picks the server has told this client about, and only asks the server to pick or reset. The server decides, so a
 * click that is not allowed changes nothing and the buttons just show what the server stored.
 */
public final class MasteryScreen extends Screen {

    private static final int ROW_HEIGHT = 22;
    private static final int BUTTON_HEIGHT = 20;
    private static final int LABEL_WIDTH = 140;
    private static final int OPTION_WIDTH = 130;
    private static final int GAP = 4;
    private static final int TOP = 44;
    private static final int TITLE_COLOR = 0xFFFFFFFF;
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int LOCKED_COLOR = 0xFF707070;
    private static final int BAR_BACKGROUND = 0xFF303030;
    private static final int BAR_FILL = 0xFFFFD54A;
    private static final int BAR_HEIGHT = 4;
    /** Level 10's tooltip has a line per ability, too tall at the 170 px of vanilla's widget tooltips, so it is drawn this wide. */
    private static final int CAPSTONE_TOOLTIP_WIDTH = 300;
    /** Vanilla draws a tooltip's lines 10 px apart and its background 3 px around them, and keeps it at least this far from the edge. */
    private static final int TOOLTIP_LINE_HEIGHT = 10;
    private static final int TOOLTIP_BACKGROUND = 3;
    private static final int TOOLTIP_EDGE = 8;

    private record Row(int level, Button optionA, Button optionB) {
    }

    private final ResourceLocation classId;
    private final ClassPickBook book;
    private final List<Row> rows = new ArrayList<>();
    private Button capstone;
    private List<FormattedCharSequence> capstoneLines = List.of();
    private Button respec;
    private int left;
    private int shownLevel = Integer.MIN_VALUE;
    private ClassPicks shownPicks;

    public MasteryScreen(ResourceLocation classId, ClassPickBook book) {
        super(Component.translatable("screen.armsofanotherworld.mastery.title", ModClasses.nameOf(classId)));
        this.classId = classId;
        this.book = book;
    }

    @Override
    protected void init() {
        rows.clear();
        int optionsLeft = (width - (LABEL_WIDTH + GAP + 2 * OPTION_WIDTH + GAP)) / 2;
        left = optionsLeft;
        int firstOption = optionsLeft + LABEL_WIDTH + GAP;
        int secondOption = firstOption + OPTION_WIDTH + GAP;
        int y = TOP;
        for (int level : book.pickLevels()) {
            Button optionA = addRenderableWidget(Button.builder(Component.empty(), button -> pick(level, PickOption.A))
                    .bounds(firstOption, y, OPTION_WIDTH, BUTTON_HEIGHT).build());
            Button optionB = addRenderableWidget(Button.builder(Component.empty(), button -> pick(level, PickOption.B))
                    .bounds(secondOption, y, OPTION_WIDTH, BUTTON_HEIGHT).build());
            optionA.setTooltip(Tooltip.create(pickTooltip(book, level, PickOption.A)));
            optionB.setTooltip(Tooltip.create(pickTooltip(book, level, PickOption.B)));
            rows.add(new Row(level, optionA, optionB));
            y += ROW_HEIGHT;
        }
        // The capstone has no choice, so it is a button that does nothing and only shows what the level gives.
        capstone = addRenderableWidget(Button.builder(Component.empty(), button -> {
        }).bounds(firstOption, y, 2 * OPTION_WIDTH + GAP, BUTTON_HEIGHT).build());
        Component capstoneText = capstoneTooltip(classId, book);
        // The button keeps a vanilla tooltip so that the narrator reads it; render draws the wider one in its place.
        capstone.setTooltip(Tooltip.create(capstoneText));
        capstoneLines = font.split(capstoneText, Math.min(CAPSTONE_TOOLTIP_WIDTH, width - 2 * TOOLTIP_EDGE));
        y += ROW_HEIGHT + GAP;
        int respecWidth = 2 * OPTION_WIDTH + GAP;
        respec = addRenderableWidget(Button.builder(Component.empty(), button -> PacketDistributor.sendToServer(new MasteryRespecPayload(classId)))
                .bounds(firstOption, y, respecWidth, BUTTON_HEIGHT).build());
        respec.setTooltip(Tooltip.create(Component.translatable("screen.armsofanotherworld.mastery.respec_hint")));
        shownLevel = Integer.MIN_VALUE;
        refresh();
    }

    /** A pick's text with its stat, damage type and ability names colored, as the inspect tooltips color them. */
    static Component pickTooltip(ClassPickBook book, int level, PickOption option) {
        return Keywords.highlight(Keywords.text(book.descriptionKey(level, option)), Keywords.DESCRIPTION);
    }

    /**
     * What the capstone level gives: its line for the whole class, then a line for each ability that has a part in it, in the order of
     * the class HUD's slots, each starting with the ability's name. The tooltip breaks its lines at the "\n" between them.
     */
    static Component capstoneTooltip(ResourceLocation classId, ClassPickBook book) {
        MutableComponent tooltip = Keywords.highlight(Keywords.text(book.capstoneKey()), Keywords.DESCRIPTION);
        for (ClassHudSlots.Slot slot : ClassHudSlots.of(classId)) {
            String part = book.capstoneKey(slot.id().getPath());
            if (Language.getInstance().has(part)) {
                tooltip.append("\n").append(Component.translatable(slot.nameKey()).withColor(Keywords.ABILITY_NAME))
                        .append(Component.literal(": ").withColor(Keywords.DESCRIPTION))
                        .append(Keywords.highlight(Keywords.text(part), Keywords.DESCRIPTION));
            }
        }
        return tooltip;
    }

    /** The button of a pick, for the client run. */
    Button optionButton(int level, PickOption option) {
        for (Row row : rows) {
            if (row.level() == level) {
                return option == PickOption.A ? row.optionA() : row.optionB();
            }
        }
        throw new IllegalArgumentException("no pick at level " + level);
    }

    /** The capstone level's button, for the client run. */
    Button capstoneButton() {
        return capstone;
    }

    /** The level 10 tooltip's lines as they are drawn, for the client run. */
    List<FormattedCharSequence> capstoneLines() {
        return capstoneLines;
    }

    /** Where the level 10 tooltip is drawn, its background included, while the pointer is at (x, y): for the client run. */
    ScreenRectangle capstoneTooltipArea(int x, int y) {
        int textWidth = capstoneLines.stream().mapToInt(font::width).max().orElse(0);
        int textHeight = capstoneLines.size() * TOOLTIP_LINE_HEIGHT - (capstoneLines.size() == 1 ? 2 : 0);
        Vector2ic at = capstonePositioner(x, y).positionTooltip(width, height, x, y, textWidth, textHeight);
        return new ScreenRectangle(at.x() - TOOLTIP_BACKGROUND, at.y() - TOOLTIP_BACKGROUND, textWidth + 2 * TOOLTIP_BACKGROUND,
                textHeight + 2 * TOOLTIP_BACKGROUND);
    }

    /**
     * Places the level 10 tooltip beside the pointer and keeps it on the screen. Vanilla's widget tooltips are put above the pointer
     * when they do not fit below it and are not kept on the screen, which cut the top off this one.
     */
    private static ClientTooltipPositioner capstonePositioner(int pointerX, int pointerY) {
        return (screenWidth, screenHeight, x, y, tooltipWidth, tooltipHeight) ->
                DefaultTooltipPositioner.INSTANCE.positionTooltip(screenWidth, screenHeight, pointerX, pointerY, tooltipWidth, tooltipHeight);
    }

    private void pick(int level, PickOption option) {
        PacketDistributor.sendToServer(new MasteryPickPayload(classId, level, option.id()));
    }

    /**
     * Read from the player's own synced mastery, like the picks: the HUD state is only sent once a class weapon has been held, so right after a
     * login it would say level 0.
     */
    private int level() {
        return minecraft == null || minecraft.player == null ? 0 : MasteryService.levelOf(minecraft.player, classId);
    }

    private int xpPermille() {
        return minecraft == null || minecraft.player == null ? 0 : MasteryProgress.permille(ServerConfig.masteryCurve(), MasteryService.xpOf(minecraft.player, classId));
    }

    private ClassPicks picks() {
        return minecraft == null || minecraft.player == null ? ClassPicks.EMPTY : MasteryPickService.picksOf(minecraft.player, classId);
    }

    private long now() {
        return minecraft == null || minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    @Override
    public void tick() {
        refresh();
    }

    /** Brings the buttons in line with the level and picks last synced. The respec text counts down, so it is set every time. */
    private void refresh() {
        int level = level();
        ClassPicks picks = picks();
        if (level != shownLevel || !picks.equals(shownPicks)) {
            shownLevel = level;
            shownPicks = picks;
            for (Row row : rows) {
                boolean reached = level >= row.level();
                MasteryPicks stored = picks.picks();
                style(row.optionA(), row.level(), PickOption.A, reached, stored);
                style(row.optionB(), row.level(), PickOption.B, reached, stored);
            }
            capstone.setMessage(Component.translatable("screen.armsofanotherworld.mastery.capstone", book.capstoneLevel())
                    .withStyle(level >= book.capstoneLevel() ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        }
        long wait = PickRules.remainingTicks(now(), picks.respecReadyAt());
        respec.active = !picks.picks().isEmpty() && wait == 0;
        respec.setMessage(wait == 0
                ? Component.translatable("screen.armsofanotherworld.mastery.respec")
                : Component.translatable("screen.armsofanotherworld.mastery.respec_wait", CooldownText.of(wait)));
    }

    private void style(Button button, int level, PickOption option, boolean reached, MasteryPicks stored) {
        boolean chosen = stored.get(level).filter(picked -> picked == option).isPresent();
        Component name = Component.translatable(book.nameKey(level, option));
        Component label = Component.translatable("screen.armsofanotherworld.mastery.option", option.name(), name);
        // A choice is shown in green (not bold, which would not fit the button), and a level whose pick is made keeps only that one enabled: changing it is a reset.
        button.setMessage(chosen ? label.copy().withStyle(ChatFormatting.GREEN) : label);
        button.active = reached && stored.get(level).isEmpty();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (AbilityKeys.MASTERY_MENU.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** The game keeps running behind the menu, so a respec cooldown keeps counting down and nothing about the world pauses. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The client run cannot move the real mouse, so it points at a button through the inspect overlay's seam.
        Vec2 parked = InspectClient.parkedPointer();
        if (parked != null) {
            mouseX = (int) parked.x;
            mouseY = (int) parked.y;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (capstone.isHovered()) {
            // Replaces the button's own tooltip for this frame.
            setTooltipForNextRenderPass(capstoneLines, capstonePositioner(mouseX, mouseY), true);
        }
        graphics.drawCenteredString(font, title, width / 2, 10, TITLE_COLOR);
        int barWidth = LABEL_WIDTH + GAP + 2 * OPTION_WIDTH + GAP;
        int permille = xpPermille();
        graphics.drawString(font, Component.translatable("screen.armsofanotherworld.mastery.level", level()), left, 22, LABEL_COLOR);
        graphics.fill(left, 34, left + barWidth, 34 + BAR_HEIGHT, BAR_BACKGROUND);
        graphics.fill(left, 34, left + barWidth * permille / 1000, 34 + BAR_HEIGHT, BAR_FILL);
        int level = level();
        for (Row row : rows) {
            Component name = Component.translatable("screen.armsofanotherworld.mastery.row", row.level(), Component.translatable(book.targetKey(row.level())));
            boolean reached = level >= row.level();
            graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(name, LABEL_WIDTH)), left, row.optionA().getY() + 6, reached ? LABEL_COLOR : LOCKED_COLOR);
        }
        // The class's counters, which a reset of the picks does not touch.
        int counterY = respec.getY() + BUTTON_HEIGHT + 6;
        ClassPicks classPicks = picks();
        for (String counter : book.counters()) {
            graphics.drawCenteredString(font, Component.translatable(book.counterKey(counter), classPicks.counter(counter)), width / 2, counterY, LABEL_COLOR);
            counterY += 11;
        }
    }
}
