package elgatopro300.irlcal.ui.dock;

/**
 * Where each part of the light editor is in this frame, and how a point of the view maps to
 * the window, as the view shows the whole window smaller. Pure geometry.
 */
public final class EditorFrame
{
    public int windowW;
    public int windowH;
    public int settingsX;
    public int settingsW;
    /** The side left for the view, the timeline and the status bar. */
    public int cellX;
    public int cellW;
    public int timelineY;
    public int timelineH;
    public int statusY;
    public int viewX;
    public int viewY;
    public int viewW;
    public int viewH;
    /** False while the world is drawn behind the whole editor instead of inside the view. */
    public boolean framed;

    /**
     * @param padding empty space around the view
     */
    public void compute(int windowW, int windowH, boolean swapped, int settingsW, int timelineH, int statusH, int padding)
    {
        this.windowW = windowW;
        this.windowH = windowH;
        this.settingsW = settingsW;
        this.settingsX = swapped ? 0 : windowW - settingsW;
        this.cellX = swapped ? settingsW : 0;
        this.cellW = Math.max(0, windowW - settingsW);
        this.statusY = windowH - statusH;
        this.timelineH = timelineH;
        this.timelineY = this.statusY - timelineH;

        int spaceW = Math.max(0, this.cellW - padding * 2);
        int spaceH = Math.max(0, this.timelineY - padding * 2);
        float scale = windowW <= 0 || windowH <= 0 ? 0F : Math.min(spaceW / (float) windowW, spaceH / (float) windowH);

        this.viewW = Math.round(windowW * scale);
        this.viewH = Math.round(windowH * scale);
        this.viewX = this.cellX + (this.cellW - this.viewW) / 2;
        this.viewY = (this.timelineY - this.viewH) / 2;
    }

    public boolean isInSettings(double x, double y)
    {
        return x >= this.settingsX && x < this.settingsX + this.settingsW && y >= 0D && y < this.windowH;
    }

    public boolean isInTimeline(double x, double y)
    {
        return x >= this.cellX && x < this.cellX + this.cellW && y >= this.timelineY && y < this.timelineY + this.timelineH;
    }

    public boolean isInView(double x, double y)
    {
        return x >= this.viewX && x < this.viewX + this.viewW && y >= this.viewY && y < this.viewY + this.viewH;
    }

    /** The view is a smaller copy of the window: this is the point of the window under a point of the view. */
    public double toWindowX(double x)
    {
        return this.framed && this.viewW > 0 ? (x - this.viewX) * this.windowW / this.viewW : x;
    }

    public double toWindowY(double y)
    {
        return this.framed && this.viewH > 0 ? (y - this.viewY) * this.windowH / this.viewH : y;
    }

    /** How many times larger the window is than the view. */
    public float shrink()
    {
        return this.framed && this.viewW > 0 ? this.windowW / (float) this.viewW : 1F;
    }
}
