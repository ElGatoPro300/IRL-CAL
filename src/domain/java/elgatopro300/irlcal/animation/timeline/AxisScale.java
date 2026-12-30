package elgatopro300.irlcal.animation.timeline;

/** One axis of a view that can be moved and zoomed: which value is under each pixel. */
public final class AxisScale
{
    private static final double ZOOM_STEP = 1.2D;
    private static final double[] DECADE = { 1D, 2D, 5D, 10D };

    private final double minZoom;
    private final double maxZoom;

    /** The value at the start of the axis. */
    private double start;
    /** Pixels for each unit. */
    private double zoom;

    public AxisScale(double zoom, double minZoom, double maxZoom)
    {
        this.zoom = zoom;
        this.minZoom = minZoom;
        this.maxZoom = maxZoom;
    }

    public double getStart()
    {
        return this.start;
    }

    public double getZoom()
    {
        return this.zoom;
    }

    public double toPixels(double value)
    {
        return (value - this.start) * this.zoom;
    }

    public double fromPixels(double pixels)
    {
        return this.start + pixels / this.zoom;
    }

    public void move(double pixels)
    {
        this.start -= pixels / this.zoom;
    }

    public void setStart(double start)
    {
        this.start = start;
    }

    /** Keeps the value under a pixel where it is. */
    public void zoomAt(double pixels, double steps)
    {
        double value = this.fromPixels(pixels);

        this.setZoom(this.zoom * Math.pow(ZOOM_STEP, steps));
        this.start = value - pixels / this.zoom;
    }

    /** Shows the same values on an axis with other size. */
    public void resize(double from, double to)
    {
        if (from > 0D && to > 0D)
        {
            this.setZoom(this.zoom * to / from);
        }
    }

    /** Shows everything from one value to another, with space left on both sides. */
    public void fit(double min, double max, double pixels, double margin)
    {
        double space = Math.max(1D, pixels - margin * 2D);

        if (max - min < 1E-6D)
        {
            this.start = min - pixels / 2D / this.zoom;

            return;
        }

        this.setZoom(space / (max - min));
        this.start = (min + max) / 2D - pixels / 2D / this.zoom;
    }

    /** The smallest of 1, 2, 5, 10, 20, 50... times {@code unit} that takes at least {@code pixels}. */
    public double gridStep(double unit, double pixels)
    {
        double needed = pixels / this.zoom / unit;

        if (needed <= 1D)
        {
            return unit;
        }

        double decade = Math.pow(10D, Math.floor(Math.log10(needed)));

        for (double factor : DECADE)
        {
            if (decade * factor >= needed - 1E-9D)
            {
                return unit * decade * factor;
            }
        }

        return unit * decade * 10D;
    }

    private void setZoom(double zoom)
    {
        this.zoom = Math.max(this.minZoom, Math.min(this.maxZoom, zoom));
    }
}
