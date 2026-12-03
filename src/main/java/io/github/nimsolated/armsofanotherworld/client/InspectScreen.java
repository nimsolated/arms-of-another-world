package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudLayer;
import io.github.nimsolated.armsofanotherworld.client.hud.ClassHudSlots;
import io.github.nimsolated.armsofanotherworld.client.hud.Keywords;
import io.github.nimsolated.armsofanotherworld.client.hud.StatPanelLayer;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilityTexts;
import io.github.nimsolated.armsofanotherworld.framework.damage.DamageResistance;
import io.github.nimsolated.armsofanotherworld.framework.hud.StatText;
import io.github.nimsolated.armsofanotherworld.framework.stats.CooldownReduction;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStore;
import io.github.nimsolated.armsofanotherworld.hud.StatSheetStore;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec2;

/**
 * What is open while the inspect key is held ({@link InspectClient}): it frees the cursor and draws nothing but the tooltip of the stat
 * cell or ability slot under it, so the HUD it is drawn over stays in sight. It does not pause the game.
 */
public final class InspectScreen extends Screen {

    private static final int MAX_LINE_WIDTH = 200;
    private static final int ABILITY_NAME = 0xFFD54A;
    private static final int DESCRIPTION = 0xAAAAAA;
    private static final double PERCENT = 100.0;
    private static final double TICKS_PER_SECOND = 20.0;

    /** What the pointer was over the last frame, for the client test run: "stat:attack_speed", "ability:blood_siphon", or "" for nothing. */
    private static String hovered = "";
    /** The plain text of the tooltip drawn the last frame, a line for each line it was built from, for the client test run. */
    private static List<String> tooltipText = List.of();

    /** What the tooltip was built for, so it is built again only when that or what it shows changes. */
    private record Shown(Object target, @Nullable Object state, @Nullable StatSheet sheet) {
    }

    @Nullable
    private Shown shown;
    private List<FormattedCharSequence> lines = List.of();

    InspectScreen() {
        super(Component.translatable("key." + ModIdentity.MOD_ID + ".inspect"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Nothing: the world and the HUD stay in sight under it. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Vec2 parked = InspectClient.parkedPointer();
        double x = parked == null ? mouseX : parked.x;
        double y = parked == null ? mouseY : parked.y;
        StatSheet sheet = StatSheetStore.get();
        HudState state = HudStore.get();
        Stat stat = StatPanelLayer.statAt(x, y);
        ClassHudSlots.Slot slot = stat == null ? ClassHudLayer.slotAt(x, y) : null;

        Shown now = stat != null && sheet != null ? new Shown(stat, null, sheet)
                : slot != null && state != null ? new Shown(slot, state, sheet) : null;
        if (now == null) {
            shown = null;
            lines = List.of();
            hovered = "";
            tooltipText = List.of();
            return;
        }
        if (!now.equals(shown)) {
            List<Component> components = stat != null ? statTooltip(stat, sheet) : abilityTooltip(slot, state, sheet);
            List<FormattedCharSequence> split = new ArrayList<>();
            for (Component component : components) {
                split.addAll(font.split(component, MAX_LINE_WIDTH));
            }
            lines = List.copyOf(split);
            tooltipText = components.stream().map(Component::getString).toList();
            hovered = stat != null ? "stat:" + stat.id() : "ability:" + slot.id().getPath();
            shown = now;
        }
        graphics.renderTooltip(font, lines, (int) x, (int) y);
    }

    @Override
    public void removed() {
        hovered = "";
        tooltipText = List.of();
    }

    /**
     * A text in the player's language, read the way the game reads its own: a lone "%" ("it never reaches 100%") stays a percent
     * sign, where I18n.get's String.format would show "Format error" instead of the text.
     */
    private static String text(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** Its name in its color, its value, what it means, and for a resistance how much of its damage gets through. */
    static List<Component> statTooltip(Stat stat, StatSheet sheet) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable(stat.translationKey()).withColor(Keywords.colorOf(stat)));
        tooltip.add(Component.literal(stat.text(sheet)).withStyle(ChatFormatting.WHITE));
        tooltip.add(Keywords.highlight(text(stat.translationKey() + ".description"), DESCRIPTION));
        if (stat == Stat.WEAPON_RESISTANCE) {
            tooltip.add(damageTaken(sheet.weaponResistance(), DamageNumberKind.WEAPON));
        } else if (stat == Stat.OTHERWORLDLY_RESISTANCE) {
            tooltip.add(damageTaken(sheet.otherworldlyResistance(), DamageNumberKind.OTHERWORLDLY));
        }
        return tooltip;
    }

    private static Component damageTaken(double resistance, DamageNumberKind kind) {
        String share = StatText.percent(DamageResistance.damageMultiplier(resistance) * PERCENT);
        return Keywords.highlight(text("tooltip." + ModIdentity.MOD_ID + ".damage_taken", share, text(Keywords.damageKindKey(kind))), DESCRIPTION);
    }

    /**
     * Its name, its key (or that it is the passive), the mastery level it unlocks at while it is locked, its cooldown after the player's
     * Cooldown Reduction, its description with the numbers of the config, and a line for the pick and the capstone level that change it.
     */
    // shortcut: the Reaper's cooldowns and texts are asked for by name; give ClassHudSlots a way to reach each class's when the second
    // class (#127) gets a HUD.
    static List<Component> abilityTooltip(ClassHudSlots.Slot slot, HudState state, @Nullable StatSheet sheet) {
        String key = "ability." + ModIdentity.MOD_ID + "." + slot.id().getPath();
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable(key).withColor(ABILITY_NAME));
        if (slot.kind() == ClassHudSlots.Kind.PASSIVE) {
            tooltip.add(Component.translatable("tooltip." + ModIdentity.MOD_ID + ".passive").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip." + ModIdentity.MOD_ID + ".key", AbilityKeys.BY_SLOT[slot.keyIndex()].getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.GRAY));
            int unlockLevel = slot.keyIndex() < state.unlockLevels().size() ? state.unlockLevels().get(slot.keyIndex()) : 0;
            if (state.masteryLevel() < unlockLevel) {
                tooltip.add(Component.translatable("tooltip." + ModIdentity.MOD_ID + ".unlocks_at", unlockLevel).withStyle(ChatFormatting.RED));
            }
            // The sheet's percent is the player's whole factor, the attribute's and the picks', as the server works it out.
            double factor = sheet == null ? 1.0 : 1.0 - sheet.cooldownReductionPercent() / PERCENT;
            long ticks = CooldownReduction.ticks(ReaperAbilities.baseCooldownTicks(slot.id()), factor);
            tooltip.add(Component.translatable("tooltip." + ModIdentity.MOD_ID + ".cooldown", StatText.trimmed(ticks / TICKS_PER_SECOND))
                    .withStyle(ChatFormatting.GRAY));
        }
        Object[] args = ReaperAbilityTexts.args(slot.id(), state.masteryLevel());
        tooltip.add(Keywords.highlight(text(key + ".description", args), DESCRIPTION));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (ReaperAbilityTexts.PickLine pick : ReaperAbilityTexts.pickLines(slot.id(), player)) {
                tooltip.add(pick.name().copy().append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                        .append(Keywords.highlight(text(pick.textKey()), DESCRIPTION)));
            }
        }
        return tooltip;
    }

    public static String hovered() {
        return hovered;
    }

    public static List<String> tooltipText() {
        return tooltipText;
    }
}
