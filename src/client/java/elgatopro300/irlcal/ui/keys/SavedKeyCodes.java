package elgatopro300.irlcal.ui.keys;

import java.util.function.IntUnaryOperator;

/**
 * Pure Domain translation of the key codes in the settings file. The file always holds GLFW codes, while
 * Minecraft 26.3+ reports the scancodes of SDL, so one file works on every version.
 */
public final class SavedKeyCodes
{
    /* The first printable key of GLFW, while every letter of SDL is below it */
    private static final int FIRST_GLFW = 32;
    /* Keeps a key that only SDL knows from being taken for another one */
    private static final int ONLY_SDL = 1000;

    /** Runs of keys in the same order on both sides: first GLFW code, first SDL scancode, length. */
    private static final int[][] RUNS = {
        {32, 44, 1}, {39, 52, 1}, {44, 54, 1}, {45, 45, 1}, {46, 55, 2}, {48, 39, 1}, {49, 30, 9},
        {59, 51, 1}, {61, 46, 1}, {65, 4, 26}, {91, 47, 1}, {92, 49, 1}, {93, 48, 1}, {96, 53, 1},
        {256, 41, 1}, {257, 40, 1}, {258, 43, 1}, {259, 42, 1}, {260, 73, 1}, {261, 76, 1}, {262, 79, 4},
        {266, 75, 1}, {267, 78, 1}, {268, 74, 1}, {269, 77, 1}, {280, 57, 1}, {281, 71, 1}, {282, 83, 1},
        {283, 70, 1}, {284, 72, 1}, {290, 58, 12}, {302, 104, 12}, {320, 98, 1}, {321, 89, 9}, {330, 99, 1},
        {331, 84, 4}, {335, 88, 1}, {336, 103, 1}, {340, 225, 1}, {341, 224, 1}, {342, 226, 2},
        {344, 229, 1}, {345, 228, 1}, {346, 230, 2}, {348, 101, 1}
    };

    private SavedKeyCodes()
    {}

    public static int toGlfw(int scancode)
    {
        return scancode <= 0 ? scancode : translate(scancode, 1, 0, scancode + ONLY_SDL);
    }

    public static int toScancode(int glfw)
    {
        return glfw <= 0 ? glfw : translate(glfw, 0, 1, glfw > ONLY_SDL ? glfw - ONLY_SDL : -1);
    }

    /** Whether a saved code can only be a scancode: earlier versions wrote them unchanged on Minecraft 26.3+. */
    public static boolean isScancode(int saved)
    {
        return saved > 0 && saved < FIRST_GLFW;
    }

    /** Applies {@code operator} to the key of every shortcut in the text of {@link KeybindRegistry#serialize()}. */
    public static String convert(String keybinds, IntUnaryOperator operator)
    {
        StringBuilder result = new StringBuilder();

        for (String pair : keybinds.split(";"))
        {
            int start = pair.indexOf('=') + 1;
            KeyCombo combo = start > 0 ? KeyCombo.deserialize(pair.substring(start)) : null;

            if (combo == null)
            {
                continue;
            }

            KeyCombo converted = new KeyCombo(operator.applyAsInt(combo.keyCode), combo.ctrl, combo.shift, combo.alt);

            result.append(result.length() > 0 ? ";" : "").append(pair, 0, start).append(converted.serialize());
        }

        return result.toString();
    }

    private static int translate(int code, int from, int to, int fallback)
    {
        for (int[] run : RUNS)
        {
            if (code >= run[from] && code < run[from] + run[2])
            {
                return run[to] + code - run[from];
            }
        }

        return fallback;
    }
}
