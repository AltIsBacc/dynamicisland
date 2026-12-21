package dev.android.dynamicisland.island;

import android.content.Context;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.view.IslandView;
import dev.android.dynamicisland.island.window.IslandWindow;
import java.util.function.Supplier;

/** Owns the reply editor lifecycle and the fallback to opening a conversation. */
final class IslandReplyHandler {
    private final Context context;
    private final ItemLauncher launcher;
    private final Supplier<IslandWindow> window;
    private final Supplier<IslandView> view;

    IslandReplyHandler(Context context, ItemLauncher launcher, Supplier<IslandWindow> window, Supplier<IslandView> view) {
        this.context = context;
        this.launcher = launcher;
        this.window = window;
        this.view = view;
    }

    void handle(IslandItem item, IslandItem.Action action) {
        if (action.remoteInputs != null && action.intent != null && start(item, action)) {
            return;
        }
        if (action.remoteInputs != null && item.contentIntent != null) {
            launcher.open(item, null);
            return;
        }
        launcher.runAction(action);
    }

    boolean start(IslandItem item, IslandItem.Action action) {
        if (!ReplyInputs.hasFreeForm(action.remoteInputs)) {
            return false;
        }
        IslandWindow activeWindow = window.get();
        if (activeWindow == null) {
            return false;
        }
        CharSequence name = item.title == null ? "" : item.title;
        long originalExpiry = item.expiresAtUptime;
        boolean shown = activeWindow.showReply(IslandText.get(context, "island_reply_to", name),
                IslandText.get(context, "island_send"), new IslandWindow.ReplyListener() {
                    @Override
                    public void onSend(CharSequence text) {
                        if (launcher.sendReply(action, text)) {
                            end(activeWindow);
                        } else {
                            activeWindow.replyFailed(IslandText.get(context, "island_reply_failed"));
                        }
                    }

                    @Override
                    public void onDismiss() {
                        end(activeWindow);
                    }
                });
        if (shown) {
            // The timers stop while the user types: the card's countdown and the popup's lifetime.
            item.expiresAtUptime = Long.MAX_VALUE / 2;
            view.get().setHeld(true);
        } else {
            item.expiresAtUptime = originalExpiry;
        }
        return shown;
    }

    void closeIfOpen() {
        IslandWindow activeWindow = window.get();
        if (activeWindow != null && activeWindow.isReplying()) {
            activeWindow.hideReply();
        }
    }

    private void end(IslandWindow activeWindow) {
        activeWindow.hideReply();
        IslandView activeView = view.get();
        activeView.setHeld(false);
        activeView.collapse();
    }
}
