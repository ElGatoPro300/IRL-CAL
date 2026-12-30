package elgatopro300.irlcal.ui.dock;

import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

/**
 * Arrangement of the light editor chosen by the user: the settings beside the view and the
 * timeline below it. Pure data, saved as a short text.
 */
public final class EditorLayout
{
    public static final int MIN_SETTINGS_W = 236;
    public static final int MIN_TIMELINE_H = 90;

    /** The part of the window the settings take until they are resized, as in the editors of BBS CML. */
    private static final float SETTINGS_PART = 0.28F;
    private static final int DEFAULT_TIMELINE_H = 150;
    /** What was saved before the view had its own frame starts differently, and is ignored. */
    private static final String VERSION = "v2";
    private static final String SECTION_SEPARATOR = ";";
    /** Sections that start folded. */
    private static final Set<String> FOLDED = Set.of("profile");

    public boolean showSettings = true;
    public boolean showTimeline;
    public boolean swappedSides;
    /** Zero follows the size of the window. */
    public int settingsW;
    public int timelineH = DEFAULT_TIMELINE_H;
    public final Set<String> foldedSections = new TreeSet<>(FOLDED);

    public void reset()
    {
        this.showSettings = true;
        this.showTimeline = false;
        this.swappedSides = false;
        this.settingsW = 0;
        this.timelineH = DEFAULT_TIMELINE_H;
        this.foldedSections.clear();
        this.foldedSections.addAll(FOLDED);
    }

    public void toggleSection(String id)
    {
        if (!this.foldedSections.remove(id))
        {
            this.foldedSections.add(id);
        }
    }

    public int settingsWidth(int windowW)
    {
        int width = this.settingsW > 0 ? this.settingsW : Math.round(windowW * SETTINGS_PART);

        return Math.max(MIN_SETTINGS_W, Math.min(windowW / 2, width));
    }

    public int timelineHeight(int windowH)
    {
        return Math.max(MIN_TIMELINE_H, Math.min(windowH / 2, this.timelineH));
    }

    public String serialize()
    {
        return String.join(",", VERSION, flag(this.showSettings), flag(this.showTimeline), flag(this.swappedSides),
            String.valueOf(this.settingsW), String.valueOf(this.timelineH), String.join(SECTION_SEPARATOR, this.foldedSections));
    }

    public boolean deserialize(String raw)
    {
        String[] parts = raw == null ? new String[0] : raw.split(",", -1);

        /* The folded sections came later */
        if (parts.length != 6 && parts.length != 7 || !parts[0].equals(VERSION))
        {
            return false;
        }

        try
        {
            int savedSettingsW = Integer.parseInt(parts[4]);
            int savedTimelineH = Integer.parseInt(parts[5]);

            this.showSettings = parts[1].equals("1");
            this.showTimeline = parts[2].equals("1");
            this.swappedSides = parts[3].equals("1");
            this.settingsW = Math.max(0, savedSettingsW);
            this.timelineH = Math.max(MIN_TIMELINE_H, savedTimelineH);

            if (parts.length == 7)
            {
                this.foldedSections.clear();
                Arrays.stream(parts[6].split(SECTION_SEPARATOR)).filter((id) -> !id.isEmpty()).forEach(this.foldedSections::add);
            }

            return true;
        }
        catch (NumberFormatException e)
        {
            return false;
        }
    }

    private static String flag(boolean value)
    {
        return value ? "1" : "0";
    }
}
