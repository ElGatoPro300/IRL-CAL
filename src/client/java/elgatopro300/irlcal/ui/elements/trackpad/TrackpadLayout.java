package elgatopro300.irlcal.ui.elements.trackpad;

/**
 * Where the parts of a trackpad are. A compact one, without label, has an arrow at each side.
 */
public record TrackpadLayout(int x, int y, int w, int h, boolean compact)
{
    public int bodyX()
    {
        return this.compact ? this.x + TrackpadRenderer.ARROW_W : this.x;
    }

    public int bodyW()
    {
        return this.w - TrackpadRenderer.ARROW_W * 2;
    }

    public int lessX()
    {
        return this.compact ? this.x : this.moreX() - TrackpadRenderer.ARROW_W;
    }

    public int moreX()
    {
        return this.x + this.w - TrackpadRenderer.ARROW_W;
    }

    public boolean isBody(int mx, int my)
    {
        return this.isInside(mx, my, this.bodyX(), this.bodyW());
    }

    public boolean isLess(int mx, int my)
    {
        return this.isInside(mx, my, this.lessX(), TrackpadRenderer.ARROW_W);
    }

    public boolean isMore(int mx, int my)
    {
        return this.isInside(mx, my, this.moreX(), TrackpadRenderer.ARROW_W);
    }

    private boolean isInside(int mx, int my, int left, int width)
    {
        return mx >= left && mx < left + width && my >= this.y && my < this.y + this.h;
    }
}
