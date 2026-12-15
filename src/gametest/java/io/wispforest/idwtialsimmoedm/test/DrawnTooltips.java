package io.wispforest.idwtialsimmoedm.test;

import java.util.List;

/**
 * The text of the last tooltip the GUI drew, written by the test-only tooltip recorder mixin.
 */
public final class DrawnTooltips {
    private static volatile List<String> last = List.of();

    private DrawnTooltips() {
    }

    public static void record(List<String> lines) {
        last = List.copyOf(lines);
    }

    public static void clear() {
        last = List.of();
    }

    public static List<String> last() {
        return last;
    }
}
