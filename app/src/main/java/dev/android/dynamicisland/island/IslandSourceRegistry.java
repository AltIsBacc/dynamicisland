package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.source.IslandSource;
import dev.android.dynamicisland.island.source.UpdateSink;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** Owns the live source instances and provides type-safe lookup. */
final class IslandSourceRegistry {
    private final Map<Class<? extends IslandSource>, IslandSource> sources = new LinkedHashMap<>();
    private final CopyOnWriteArrayList<UpdateSink> listeners = new CopyOnWriteArrayList<>();

    void addListener(UpdateSink l) {
        listeners.add(Objects.requireNonNull(l, "listener"));
    }

    List<IslandSource> all() {
        return Collections.unmodifiableList(new ArrayList<>(sources.values()));
    }

    <T extends IslandSource> T register(T source) {
        Objects.requireNonNull(source, "source");
        Class<? extends IslandSource> type = source.getClass();
        if (sources.putIfAbsent(type, source) != null) {
            throw new IllegalStateException("Source already registered: " + type.getName());
        }
        source.attachSink(s -> {
            for (UpdateSink l : listeners) l.onSourceUpdated(s);
        });
        return source;
    }

    <T extends IslandSource> T get(Class<T> type) {
        IslandSource source = sources.get(Objects.requireNonNull(type, "type"));
        if (source == null) {
            throw new IllegalStateException("Source is not registered: " + type.getName());
        }
        return type.cast(source);
    }
}
