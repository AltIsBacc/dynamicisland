package dev.android.dynamicisland.island.source;

import java.util.Collection;
import java.util.Set;

/** The shared state of one gathering pass. */
public final class SourceFrame {
    public final String foreground;                    // may be null
    public final boolean foregroundConfirmed;
    public final Set<String> hiddenByForeground;   // collected into by sources
    public final Collection<String> packages;      // collected into by sources

    public SourceFrame(String foreground, boolean confirmed,
                       Set<String> hidden, Collection<String> packages) {
        this.foreground = foreground;
        this.foregroundConfirmed = confirmed;
        this.hiddenByForeground = hidden;
        this.packages = packages;
    }
}
