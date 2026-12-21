package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import dev.android.dynamicisland.island.source.IslandSource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class IslandSourceRegistryTest {
    private static final class TestSource extends IslandSource {
        TestSource(Context context) {
            super(context);
        }

        void fire() {
            notifyUpdated();
        }
    }

    private static final class OtherSource extends IslandSource {
        OtherSource(Context context) {
            super(context);
        }
    }

    @Test
    public void registersAndLooksUpSourcesByType() {
        IslandSourceRegistry registry = new IslandSourceRegistry();
        TestSource source = new TestSource(RuntimeEnvironment.getApplication());

        assertSame(source, registry.register(source));
        assertSame(source, registry.get(TestSource.class));
        assertThrows(IllegalStateException.class, () -> registry.register(new TestSource(RuntimeEnvironment.getApplication())));
        assertThrows(IllegalStateException.class, () -> registry.get(IslandSource.class));
    }

    @Test
    public void allKeepsRegistrationOrder() {
        IslandSourceRegistry registry = new IslandSourceRegistry();
        Context app = RuntimeEnvironment.getApplication();
        TestSource first = registry.register(new TestSource(app));
        OtherSource second = registry.register(new OtherSource(app));

        assertEquals(List.of(first, second), registry.all());
    }

    @Test
    public void listenerIsCalledWhenSourceNotifies() {
        IslandSourceRegistry registry = new IslandSourceRegistry();
        TestSource first = registry.register(new TestSource(RuntimeEnvironment.getApplication()));
        List<IslandSource> calls = new ArrayList<>();
        registry.addListener(calls::add);

        first.fire();

        assertEquals(List.of(first), calls);
    }
}
