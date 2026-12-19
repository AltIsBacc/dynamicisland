package dev.android.dynamicisland.island.source;

import android.content.Context;
import java.util.Objects;

/** Supplied and application Android contexts available to an island source. */
public final class SourceContext {
    private final Context context;
    private final Context applicationContext;

    public SourceContext(Context context) {
        this.context = Objects.requireNonNull(context, "context");
        Context application = context.getApplicationContext();
        applicationContext = application != null ? application : context;
    }

    public Context context() {
        return context;
    }

    public Context applicationContext() {
        return applicationContext;
    }
}
