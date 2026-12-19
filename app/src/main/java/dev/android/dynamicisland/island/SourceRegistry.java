package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.source.IslandSource;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Owns the live source instances and provides type-safe lookup. */
final class SourceRegistry {
    private final Map<Class<? extends IslandSource>, IslandSource> sources = new LinkedHashMap<>();

    <T extends IslandSource> T register(T source) {
        Objects.requireNonNull(source, "source");
        Class<? extends IslandSource> type = source.getClass();
        if (sources.putIfAbsent(type, source) != null) {
            throw new IllegalStateException("Source already registered: " + type.getName());
        }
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
