package dev.android.dynamicisland.island;

import android.content.Context;
import android.os.Handler;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.source.calls.CallSource;
import dev.android.dynamicisland.island.source.calls.IncomingCallSource;
import dev.android.dynamicisland.island.source.calls.WhatsAppCallClock;
import dev.android.dynamicisland.island.source.SourceContext;
import java.util.List;

/** Owns active-call and incoming-call sources. */
final class CallSourceGroup {
    final IncomingCallSource incoming;
    final CallSource calls;

    CallSourceGroup(SourceContext sourceContext, Handler main, Runnable onChange, WhatsAppCallClock callClock) {
        Context context = sourceContext.applicationContext();
        incoming = new IncomingCallSource(context);
        calls = new CallSource(context, main, onChange, callClock);
    }

    void collect(List<IslandItem> items, String foreground) {
        SourceGuard.guarded("calls", () -> calls.collect(items, foreground));
        SourceGuard.guarded("incoming calls", () -> incoming.collect(items, foreground));
    }
}
