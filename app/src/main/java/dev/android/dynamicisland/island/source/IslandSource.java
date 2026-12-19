package dev.android.dynamicisland.island.source;

import android.content.Context;
import dev.android.dynamicisland.island.model.IslandItem;
import java.util.Objects;

/** Common Android-context access for island sources. */
public abstract class IslandSource {
    protected final SourceContext sourceContext;
    /** The caller context, preserving wrappers that customize services. */
    protected final Context ctx;
    /** Stable application context for work that outlives the caller's UI context. */
    protected final Context appContext;
    private volatile UpdateSink sink;

    protected IslandSource(Context context) {
        this(new SourceContext(context));
    }

    protected IslandSource(SourceContext sourceContext) {
        this.sourceContext = Objects.requireNonNull(sourceContext, "sourceContext");
        ctx = sourceContext.context();
        appContext = sourceContext.applicationContext();
    }

    public final void attachSink(UpdateSink sink) {
        this.sink = sink;
    }

    protected final void notifyUpdated() {
        UpdateSink s = sink;
        if (s != null) s.onSourceUpdated(this);
    }

    public String id() {
        return getClass().getSimpleName();
    }

    public void collect(SourceFrame frame, java.util.List<IslandItem> out) { }

    public boolean dependsOnForeground() { return false; }
}
