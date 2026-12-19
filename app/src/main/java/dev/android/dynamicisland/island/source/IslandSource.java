package dev.android.dynamicisland.island.source;

import android.content.Context;
import java.util.Objects;

/** Common Android-context access for island sources. */
public abstract class IslandSource {
    protected final SourceContext sourceContext;
    /** The caller context, preserving wrappers that customize services. */
    protected final Context ctx;
    /** Stable application context for work that outlives the caller's UI context. */
    protected final Context appContext;

    protected IslandSource(Context context) {
        this(new SourceContext(context));
    }

    protected IslandSource(SourceContext sourceContext) {
        this.sourceContext = Objects.requireNonNull(sourceContext, "sourceContext");
        ctx = sourceContext.context();
        appContext = sourceContext.applicationContext();
    }
}
