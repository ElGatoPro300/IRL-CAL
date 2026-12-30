package elgatopro300.irlcal.ui.dock;

/** Tabs of the settings of the light editor, in the order they are shown. */
public enum EditorTab
{
    LIGHTS,
    TRANSFORM,
    LIGHT,
    FOG,
    TEXTURE,
    ANIMATION,
    TOOLS;

    /** True for the tabs that edit the selected light, which are empty without one. */
    public boolean needsLight()
    {
        return this != LIGHTS && this != TOOLS;
    }

    public EditorTab next(int step)
    {
        EditorTab[] tabs = values();

        return tabs[Math.floorMod(this.ordinal() + step, tabs.length)];
    }
}
