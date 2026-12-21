package dev.android.dynamicisland.island.profiling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** An immutable 100-tick profiling window. */
public final class ProfileResults {
    static final class Data {
        final long nanos;
        final long calls;
        final long maxTickNanos;

        Data(long nanos, long calls, long maxTickNanos) {
            this.nanos = nanos;
            this.calls = calls;
            this.maxTickNanos = maxTickNanos;
        }
    }

    private final String rootName;
    private final Map<String, Data> nodes;
    private final Map<String, List<String>> children;

    ProfileResults(String rootName, Map<String, Data> nodes) {
        this.rootName = rootName;
        this.nodes = Collections.unmodifiableMap(new HashMap<>(nodes));
        Map<String, List<String>> kids = new HashMap<>();
        for (String path : nodes.keySet()) {
            if (path.equals(rootName)) continue;
            int slash = path.lastIndexOf('/');
            if (slash <= 0) continue;
            String parent = path.substring(0, slash);
            kids.computeIfAbsent(parent, k -> new ArrayList<>()).add(path);
        }
        for (List<String> list : kids.values()) {
            list.sort(Comparator.comparingLong((String path) -> {
                Data d = nodes.get(path);
                return d == null ? 0 : d.nanos;
            }).reversed());
        }
        children = kids;
    }

    /** Renders the tree as indented text. */
    public String render(int maxDepth, double minPercentOfTotal, int maxChars) {
        Data root = nodes.get(rootName);
        if (root == null || root.nanos <= 0) return "";
        StringBuilder out = new StringBuilder();
        append(out, rootName, 0, maxDepth, minPercentOfTotal, maxChars, root.nanos, 100.0, root);
        if (out.length() > maxChars) {
            return out.substring(0, Math.max(0, maxChars));
        }
        return out.toString().trim().isEmpty() ? "" : out.toString().replaceAll("\\n$", "");
    }

    private void append(StringBuilder out, String path, int depth, int maxDepth,
                        double minPercentOfTotal, int maxChars, long rootNanos,
                        double percentTotal, Data data) {
        if (depth > maxDepth) return;
        if (percentTotal < minPercentOfTotal) return;
        double percentParent = depth == 0 || data.nanos == 0 ? 100.0 : 100.0;
        // Parent percentage is computed by the caller through parentNanos.
        appendLine(out, path, depth, percentParent, percentTotal, data, maxChars);
        List<String> kids = children.get(path);
        if (kids == null) return;
        for (String child : kids) {
            Data cd = nodes.get(child);
            if (cd == null) continue;
            double childTotal = rootNanos == 0 ? 0 : 100.0 * cd.nanos / rootNanos;
            double childParent = data.nanos == 0 ? 0 : 100.0 * cd.nanos / data.nanos;
            appendChild(out, child, depth + 1, maxDepth, minPercentOfTotal, maxChars, rootNanos, childTotal, childParent, cd);
        }
    }

    private void appendChild(StringBuilder out, String path, int depth, int maxDepth,
                             double minPercentOfTotal, int maxChars, long rootNanos,
                             double percentTotal, double percentParent, Data data) {
        if (depth > maxDepth) return;
        if (percentTotal < minPercentOfTotal) return;
        appendLine(out, path, depth, percentParent, percentTotal, data, maxChars);
        List<String> kids = children.get(path);
        if (kids == null) return;
        for (String child : kids) {
            Data cd = nodes.get(child);
            if (cd == null) continue;
            double childTotal = rootNanos == 0 ? 0 : 100.0 * cd.nanos / rootNanos;
            double childParent = data.nanos == 0 ? 0 : 100.0 * cd.nanos / data.nanos;
            appendChild(out, child, depth + 1, maxDepth, minPercentOfTotal, maxChars, rootNanos, childTotal, childParent, cd);
        }
    }

    private void appendLine(StringBuilder out, String path, int depth, double percentParent,
                            double percentTotal, Data data, int maxChars) {
        if (out.length() >= maxChars) return;
        int labelStart = path.equals(rootName) ? 0 : path.lastIndexOf('/') + 1;
        String label = path.substring(labelStart);
        String indent = depth == 0 ? "" : "  ".repeat(depth);
        double avgMs = data.calls == 0 ? 0 : data.nanos / (double) data.calls / 1_000_000.0;
        double maxMs = data.maxTickNanos / 1_000_000.0;
        String line = String.format(Locale.US, "%s%s   %.1f%% of parent  %.1f%% total  calls %d  avg %.2f ms  max %.2f ms%n",
                indent, label, percentParent, percentTotal, data.calls, avgMs, maxMs);
        if (out.length() + line.length() > maxChars) {
            int room = maxChars - out.length();
            if (room > 0) out.append(line, 0, room);
            return;
        }
        out.append(line);
    }
}
