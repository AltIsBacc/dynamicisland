package dev.android.dynamicisland.xposed.integration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PackageHookRegistryTest {
    private static final class TestHook implements PackageHook {
        private final String packageName;

        TestHook(String packageName) {
            this.packageName = packageName;
        }

        @Override
        public String packageName() {
            return packageName;
        }

        @Override
        public String name() {
            return packageName;
        }

        @Override
        public void install(XC_LoadPackage.LoadPackageParam params) {
        }
    }

    @Test
    public void selectsOnlyIntegrationsForTheLoadedPackage() {
        PackageHook systemUi = new TestHook("com.android.systemui");
        PackageHook targetApp = new TestHook("com.example.target");
        PackageHookRegistry registry = new PackageHookRegistry(Arrays.asList(systemUi, targetApp));

        assertEquals(List.of(targetApp), registry.forPackage("com.example.target"));
        assertEquals(List.of(systemUi), registry.forPackage("com.android.systemui"));
        assertTrue(registry.forPackage("com.example.other").isEmpty());
    }

    @Test
    public void defaultRegistryKeepsSystemUiAsTheOnlyActiveIntegration() {
        List<PackageHook> systemUi = PackageHookRegistry.getDefault().forPackage("com.android.systemui");

        assertEquals(1, systemUi.size());
        assertEquals("System UI", systemUi.get(0).name());
        assertTrue(PackageHookRegistry.getDefault().forPackage("com.example.target").isEmpty());
    }
}
