package dev.android.dynamicisland.island;

import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.xposed.XLog;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Emits a quiet event log when the island's displayed items change between refreshes. */
final class IslandItemChangeLogger {
    private final Consumer<String> log;
    private Map<String, String> previous = new LinkedHashMap<>();

    IslandItemChangeLogger() {
        this(XLog::event);
    }

    IslandItemChangeLogger(Consumer<String> log) {
        this.log = log;
    }

    void record(ItemLedger.Arrangement arrangement) {
        Map<String, String> current = new LinkedHashMap<>();
        for (IslandItem item : arrangement.shown) {
            current.put(item.key, describe(item, false));
        }
        for (IslandItem item : arrangement.bubbled) {
            current.put(item.key, describe(item, true));
        }
        for (Map.Entry<String, String> entry : current.entrySet()) {
            if (!entry.getValue().equals(previous.get(entry.getKey()))) {
                log.accept((previous.containsKey(entry.getKey()) ? "item changed " : "item added ")
                        + entry.getKey() + " [" + entry.getValue() + "]");
            }
        }
        for (Map.Entry<String, String> entry : previous.entrySet()) {
            if (!current.containsKey(entry.getKey())) {
                log.accept("item removed " + entry.getKey() + " [" + entry.getValue() + "]");
            }
        }
        previous = current;
    }

    private static String describe(IslandItem item, boolean minimized) {
        return item.kind + (minimized ? " minimized" : "") + (item.packageName == null ? "" : " " + item.packageName);
    }
}
