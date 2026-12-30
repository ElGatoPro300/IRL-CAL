package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Section made of one control per row, which may show only the first while the option it turns on is off. */
public class RowsInspectorSection extends AccordionSection
{
    private final Icon icon;
    private final IKey title;
    private final BooleanSupplier enabled;
    private final List<Row> rows = new ArrayList<>();

    /**
     * @param enabled whether the rows after the first are shown
     */
    public RowsInspectorSection(EditorSessionState session, String id, int accent, Icon icon, IKey title, BooleanSupplier enabled)
    {
        super(session, id, accent);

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
    protected Icon getIcon()
    {
        return this.icon;
    }

    @Override
    protected IKey getTitle()
    {
        return this.title;
    }

    @Override
    protected int getBodyHeight()
    {
        return this.visibleRows() * ROW_STEP;
    }

    @Override
    protected void renderBody(UIContext ctx, int x, int y, int w)
    {
        for (int i = 0; i < this.visibleRows(); i++)
        {
            Row row = this.rows.get(i);

            row.sync.run();
            row.element.resize(x + row.margin, y + i * ROW_STEP, w - row.margin * 2, InspectorUiHelper.ELEMENT_H);
            row.element.render(ctx);
        }
    }

    @Override
    protected boolean clickBody(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        for (int i = 0; i < this.visibleRows(); i++)
        {
            if (this.rows.get(i).element.mouseClicked(mx, my, btn))
            {
                return true;
            }
        }

        return false;
    }

    private int visibleRows()
    {
        return this.enabled.getAsBoolean() ? this.rows.size() : Math.min(1, this.rows.size());
    }

    private record Row(UIElement element, int margin, Runnable sync)
    {}
}
