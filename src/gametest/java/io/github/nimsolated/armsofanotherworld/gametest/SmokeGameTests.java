package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {

    private static final String TEMPLATE = "empty";
    private static final String FRAMEWORK_PACKAGE_INFO =
            "io.github.nimsolated.armsofanotherworld.framework.package-info";

    private SmokeGameTests() {
    }

    /** Proves the mod loads and that the framework classes are on the same classpath as the mod. */
    @GameTest(template = TEMPLATE)
    public static void modAndFrameworkAreLoaded(GameTestHelper helper) {
        if (!ModList.get().isLoaded(ModIdentity.MOD_ID)) {
            helper.fail("The mod " + ModIdentity.MOD_ID + " is not loaded");
            return;
        }
        try {
            Class.forName(FRAMEWORK_PACKAGE_INFO);
        } catch (ClassNotFoundException missing) {
            helper.fail("The framework is not on the classpath: " + missing.getMessage());
            return;
        }
        helper.succeed();
    }
}
