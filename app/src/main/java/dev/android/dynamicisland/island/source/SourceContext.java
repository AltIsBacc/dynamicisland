package dev.android.dynamicisland.island.source;

import android.content.Context;
import java.util.Objects;

/** Supplied and application Android contexts available to an island source. */
public final class SourceContext {
    private final Context context;
    private final Context applicationContext;
    private final SourceContext applicationScope;

    public SourceContext(Context context) {
        this.context = Objects.requireNonNull(context, "context");
        Context application = context.getApplicationContext();
        applicationContext = application != null ? application : context;
        applicationScope = applicationContext == context
                ? this
                : new SourceContext(applicationContext, applicationContext);
    }

    private SourceContext(Context context, Context applicationContext) {
        this.context = context;
        this.applicationContext = applicationContext;
        applicationScope = this;
    }

    public Context context() {
        return context;
    }

    public Context applicationContext() {
        return applicationContext;
    }

    /** A shared context whose caller and application contexts are both the stable application context. */
    public SourceContext applicationScope() {
        return applicationScope;
    }
}
