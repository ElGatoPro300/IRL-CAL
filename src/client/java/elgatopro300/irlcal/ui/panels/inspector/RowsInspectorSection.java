package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Section made of one control per row, which may show only the first while the option it turns on is off. */
public class RowsInspectorSection implements InspectorSection
{
    private static final int ROW_STEP = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;

    private final Icon icon;
    private final IKey title;
    private final BooleanSupplier enabled;
    private final List<Row> rows = new ArrayList<>();

    private boolean expanded = true;
    private float animHeight = -1F;

    /**
     * @param enabled whether the rows after the first are shown
     */
    public RowsInspectorSection(Icon icon, IKey title, BooleanSupplier enabled)
    {
        this.icon = icon;
        this.title = title;
        this.enabled = enabled;
    }

    /** The value is read every frame, as the gizmo, the timeline and undoing change it too. */
    public RowsInspectorSection toggle(UISwitch toggle, BooleanSupplier value)
    {
        this.rows.add(new Row(toggle, 0, () -> toggle.setValue(value.getAsBoolean())));

        return this;
    }

    public RowsInspectorSection trackpad(UITrackpad trackpad, Supplier<Float> value)
    {
        this.rows.add(new Row(trackpad, 10, () -> trackpad.setValue(value.get())));

        return this;
    }

    @Override
    public int render(UIContext ctx, int x, int y, int w)
    {
        this.animHeight = InspectorUiHelper.animateHeight(this.animHeight, this.expanded ? this.visibleRows() * ROW_STEP : 0F);
        InspectorUiHelper.drawAccordionHeader(ctx, x, y, w, this.expanded, this.icon, UITheme.TEXT_SECONDARY, this.title.get(), 0, 0);

        int rowY = y + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;
        int height = (int) this.animHeight;

        if (height > 0)
        {
            ctx.batcher.clip(x + 2, rowY, w - 4, height);

            for (int i = 0; i < this.visibleRows(); i++)
            {
                Row row = this.rows.get(i);

                row.sync.run();
                row.element.resize(x + row.margin, rowY + i * ROW_STEP, w - row.margin * 2, InspectorUiHelper.ELEMENT_H);
                row.element.render(ctx);
            }

            ctx.batcher.unclip();
        }

        return rowY + Math.max(0, height);
    }

    @Override
    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        if (InspectorUiHelper.isHeaderHit(mx, relativeMy, x, y, w))
        {
            this.expanded = !this.expanded;

            return true;
        }

        for (int i = 0; this.expanded && i < this.visibleRows(); i++)
        {
            if (this.rows.get(i).element.mouseClicked(mx, my, btn))
            {
                return true;
            }
        }

        return false;
    }

    @Override
    public float getOccupiedHeight()
    {
        return InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + (int) Math.max(0F, this.animHeight);
    }

    private int visibleRows()
    {
        return this.enabled.getAsBoolean() ? this.rows.size() : Math.min(1, this.rows.size());
    }

    private record Row(UIElement element, int margin, Runnable sync)
    {}
}
