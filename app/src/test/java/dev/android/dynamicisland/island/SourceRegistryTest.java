package dev.android.dynamicisland.island;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import dev.android.dynamicisland.island.source.IslandSource;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SourceRegistryTest {
    private static final class TestSource extends IslandSource {
        TestSource(Context context) {
            super(context);
        }
    }

    @Test
    public void registersAndLooksUpSourcesByType() {
        SourceRegistry registry = new SourceRegistry();
        TestSource source = new TestSource(RuntimeEnvironment.getApplication());

        assertSame(source, registry.register(source));
        assertSame(source, registry.get(TestSource.class));
        assertThrows(IllegalStateException.class, () -> registry.register(new TestSource(RuntimeEnvironment.getApplication())));
        assertThrows(IllegalStateException.class, () -> registry.get(IslandSource.class));
    }
}
