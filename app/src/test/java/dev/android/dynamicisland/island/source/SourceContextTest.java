package dev.android.dynamicisland.island.source;

import static org.junit.Assert.assertSame;

import android.content.Context;
import android.content.ContextWrapper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SourceContextTest {
    @Test
    public void usesApplicationContextInsteadOfTheCallerContext() {
        Context application = RuntimeEnvironment.getApplication();
        Context caller = new ContextWrapper(application);

        SourceContext context = new SourceContext(caller);

        assertSame(caller, context.context());
        assertSame(application, context.applicationContext());
    }

    @Test
    public void fallsBackWhenApplicationContextIsUnavailable() {
        Context caller = new ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override
            public Context getApplicationContext() {
                return null;
            }
        };

        SourceContext context = new SourceContext(caller);

        assertSame(caller, context.context());
        assertSame(caller, context.applicationContext());
    }

    @Test
    public void reusesOneApplicationScopedContext() {
        Context caller = new ContextWrapper(RuntimeEnvironment.getApplication());
        SourceContext context = new SourceContext(caller);

        assertSame(context.applicationScope(), context.applicationScope());
        assertSame(context.applicationContext(), context.applicationScope().context());
    }
}
