package io.github.nimsolated.armsofanotherworld.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilityTexts;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbers the ability tooltips are filled with, checked against the English texts with the config loaded. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AbilityTextGameTests {

    private static final String TEMPLATE = "empty";
    /** A placeholder of a translation: "%s" or "%2$s". "%%" is a percent sign, not one. */
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?s");
    private static final List<ResourceLocation> ABILITIES = List.of(ReaperAbilities.DEEP_WOUNDS, ReaperAbilities.BLOOD_SIPHON,
            ReaperAbilities.CRIMSON_PACT, ReaperAbilities.CRIMSON_FLOWER, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD);

    private AbilityTextGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void everyAbilityDescriptionGetsOneNumberForEachOfItsPlaceholders(GameTestHelper helper) throws IOException {
        JsonObject lang;
        try (InputStream stream = AbilityTextGameTests.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (ResourceLocation ability : ABILITIES) {
            String text = lang.get("ability." + ModIdentity.MOD_ID + "." + ability.getPath() + ".description").getAsString();
            String[] args = ReaperAbilityTexts.args(ability, 10);
            helper.assertValueEqual(args.length, placeholders(text), ability.getPath() + ": the numbers given and the placeholders");
            String filled = String.format(text, (Object[]) args);
            helper.assertTrue(!PLACEHOLDER.matcher(filled).find() && !filled.contains("%%"), ability.getPath() + " is filled in: " + filled);
        }
        helper.assertValueEqual(ReaperAbilityTexts.args(ReaperAbilities.CRIMSON_FLOWER, 0)[2], "260", "the Flower's 2.6 share is written as 260 (%)");
        helper.assertValueEqual(ReaperAbilityTexts.args(ResourceLocation.withDefaultNamespace("stone"), 0).length, 0, "an id that is no ability has none");
        helper.succeed();
    }

    /** How many different placeholders a text has, so "%1$s" used twice counts once. */
    private static int placeholders(String text) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        Set<String> seen = new HashSet<>();
        int unnumbered = 0;
        while (matcher.find()) {
            if (matcher.group(1) == null) {
                unnumbered++;
            } else {
                seen.add(matcher.group(1));
            }
        }
        return seen.size() + unnumbered;
    }
}
