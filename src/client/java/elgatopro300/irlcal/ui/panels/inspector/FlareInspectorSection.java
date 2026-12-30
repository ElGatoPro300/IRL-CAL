package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.FlareStyle;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.panels.timeline.TrackGroup;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Collapsible lens flare section (strength, style, size), shown for every light kind.
 * Left click on the style row picks the next style, right click the previous one.
 */
public class FlareInspectorSection extends AccordionSection
{
    private static final int ROWS = 3;
    private static final int BUTTON_RIGHT = 1;

    private final LightInstance light;
    private final Runnable onUpdate;
    private final UITrackpad trackStrength;
    private final UITrackpad trackScale;

    public FlareInspectorSection(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        super(session, "flare", TrackGroup.EFFECTS.color);

        this.light = light;
        this.onUpdate = onUpdate;

        this.trackStrength = new UITrackpad(UIKeys.PROP_FLARE_STRENGTH, light.flareStrength, 0F, 2F, val ->
        {
            this.light.flareStrength = val;
            this.notifyUpdate();
        }).setArrowStep(0.05F);

        this.trackScale = new UITrackpad(UIKeys.PROP_FLARE_SCALE, light.flareScale, 0.25F, 4F, val ->
        {
            this.light.flareScale = val;
            this.notifyUpdate();
        }).setArrowStep(0.05F);
    }

    /**
     * Localized name of a flare style.
     */
    public static IKey styleKey(FlareStyle style)
    {
        return switch (style)
        {
            case ANAMORPHIC -> UIKeys.FLARE_STYLE_ANAMORPHIC;
            case SUN -> UIKeys.FLARE_STYLE_SUN;
            case CLEAN -> UIKeys.FLARE_STYLE_CLEAN;
            default -> UIKeys.FLARE_STYLE_STAR;
        };
    }

    @Override
    protected Icon getIcon()
    {
        return Icons.SUN;
    }

    @Override
    protected IKey getTitle()
    {
        return UIKeys.PANEL_FLARE;
    }

    @Override
    protected int getBodyHeight()
    {
        return ROW_STEP * ROWS;
    }

    @Override
    protected boolean clickBody(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, y + ROW_STEP, w))
        {
            FlareStyle current = this.light.flareStyle == null ? FlareStyle.STAR : this.light.flareStyle;

            this.light.flareStyle = current.cycle(btn == BUTTON_RIGHT ? -1 : 1);
            this.notifyUpdate();

            return true;
        }

        return this.trackStrength.mouseClicked(mx, my, btn) || this.trackScale.mouseClicked(mx, my, btn);
    }

    @Override
    protected void renderBody(UIContext ctx, int x, int y, int w)
    {
        FlareStyle style = this.light.flareStyle == null ? FlareStyle.STAR : this.light.flareStyle;

        InspectorUiHelper.renderTrack(ctx, this.trackStrength, this.light.flareStrength, x, y, w);
        InspectorUiHelper.renderPicker(ctx, x, y + ROW_STEP, w, UIKeys.PROP_FLARE_STYLE.get(), styleKey(style).get(), false);
        InspectorUiHelper.renderTrack(ctx, this.trackScale, this.light.flareScale, x, y + ROW_STEP * 2, w);
    }

    private void notifyUpdate()
    {
        if (this.onUpdate != null)
        {
            this.onUpdate.run();
        }
    }
}
