package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;

import dev.android.dynamicisland.island.model.IslandItem;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class IslandItemChangeLoggerTest {
    @Test
    public void recordsAddedChangedAndRemovedItemsIncludingMinimizedState() {
        List<String> events = new ArrayList<>();
        IslandItemChangeLogger logger = new IslandItemChangeLogger(events::add);
        IslandItem playing = item("media:player", IslandItem.Kind.MEDIA, "example.music");
        IslandItem download = item("live:download", IslandItem.Kind.LIVE, "example.store");
        logger.record(new ItemLedger.Arrangement(List.of(playing), List.of(download), 0, false, Long.MAX_VALUE));
        assertEquals(List.of(
                "item added media:player [MEDIA example.music]",
                "item added live:download [LIVE minimized example.store]"), events);

        events.clear();
        IslandItem updated = item("media:player", IslandItem.Kind.EVENT, "example.music");
        logger.record(new ItemLedger.Arrangement(List.of(updated), List.of(), 0, false, Long.MAX_VALUE));
        assertEquals(List.of(
                "item changed media:player [EVENT example.music]",
                "item removed live:download [LIVE minimized example.store]"), events);
    }

    private static IslandItem item(String key, IslandItem.Kind kind, String packageName) {
        IslandItem item = new IslandItem(key);
        item.kind = kind;
        item.packageName = packageName;
        return item;
    }
}
