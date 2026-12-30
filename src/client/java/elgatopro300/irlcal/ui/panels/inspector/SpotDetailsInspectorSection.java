package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.panels.timeline.TrackGroup;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Collapsible point-specific (radius, fade), spot-specific (cone, distance, fade) or area-specific
 * (rectangle, distance) inspector section.
 */
public class SpotDetailsInspectorSection extends AccordionSection
{
    private final LightInstance light;
    private final Runnable onUpdate;
    private final UITrackpad trackRadius;
    private final UITrackpad trackAngle;
    private final UITrackpad trackSoft;
    private final UITrackpad trackDistance;
    private final UITrackpad trackFade;
    private final UISwitch softConeSwitch;
    private final AreaShapeControls areaControls;

    public SpotDetailsInspectorSection(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        super(session, "shape", TrackGroup.LIGHT.color);

        this.light = light;
        this.onUpdate = onUpdate;

        this.trackRadius = new UITrackpad(UIKeys.PROP_RADIUS, light.radius, 0.1F, 128F, val ->
        {
            this.light.radius = val;
            this.notifyUpdate();
        }).setArrowStep(0.5F);

        this.trackAngle = new UITrackpad(UIKeys.PROP_OUTER_ANGLE, light.angle, 1F, 179F, val ->
        {
            this.light.angle = val;
            this.notifyUpdate();
        }).setArrowStep(1F);

        this.trackSoft = new UITrackpad(UIKeys.PROP_SOFT, light.soft, 0F, 60F, val ->
        {
            this.light.soft = val;
            this.notifyUpdate();
        }).setArrowStep(1F);

        this.trackDistance = new UITrackpad(UIKeys.PROP_DISTANCE, light.distance, 0.1F, 128F, val ->
        {
            this.light.distance = val;
            this.notifyUpdate();
        }).setArrowStep(1F);

        this.trackFade = new UITrackpad(UIKeys.PROP_FADE, light.fade, 0F, 1F, val ->
        {
            this.light.fade = val;
            this.notifyUpdate();
        });

        this.softConeSwitch = new UISwitch(UIKeys.PROP_SOFT_CONE, light.softCone, val ->
        {
            this.light.softCone = val;
            this.notifyUpdate();
        });

        this.areaControls = new AreaShapeControls(light, this::notifyUpdate);
    }

    @Override
    protected Icon getIcon()
    {
        return this.light.isDirectional() ? Icons.FRUSTUM : Icons.SPHERE;
    }

    @Override
    protected IKey getTitle()
    {
        return this.light.isArea() ? UIKeys.PANEL_AREA_SETTINGS : this.light.isSpot() ? UIKeys.PANEL_SPOT_SETTINGS : UIKeys.PANEL_POINT_SETTINGS;
    }

    @Override
    protected int getBodyHeight()
    {
        return ROW_STEP * this.bodyRows();
    }

    private int bodyRows()
    {
        if (this.light.isArea())
        {
            return 1 + AreaShapeControls.ROWS;
        }

        return this.light.isSpot() ? 5 : 2;
    }

    @Override
    protected boolean clickBody(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        if (!this.light.isDirectional())
        {
            return this.trackRadius.mouseClicked(mx, my, btn) || this.trackFade.mouseClicked(mx, my, btn);
        }

        if (this.trackDistance.mouseClicked(mx, my, btn))
        {
            return true;
        }

        if (this.light.isArea())
        {
            return this.areaControls.mouseClicked(mx, my, btn);
        }

        return this.trackAngle.mouseClicked(mx, my, btn)
            || this.trackSoft.mouseClicked(mx, my, btn)
            || this.softConeSwitch.mouseClicked(mx, my, btn)
            || this.trackFade.mouseClicked(mx, my, btn);
    }

    @Override
    protected void renderBody(UIContext ctx, int x, int y, int w)
    {
        int drawY = y;

        if (!this.light.isDirectional())
        {
            InspectorUiHelper.renderTrack(ctx, this.trackRadius, this.light.radius, x, drawY, w);
            InspectorUiHelper.renderTrack(ctx, this.trackFade, this.light.fade, x, drawY + ROW_STEP, w);
            return;
        }

        if (this.light.isArea())
        {
            drawY = this.areaControls.render(ctx, x, drawY, w, ROW_STEP);
            InspectorUiHelper.renderTrack(ctx, this.trackDistance, this.light.distance, x, drawY, w);
            return;
        }

        InspectorUiHelper.renderTrack(ctx, this.trackAngle, this.light.angle, x, drawY, w);
        drawY += ROW_STEP;
        InspectorUiHelper.renderTrack(ctx, this.trackSoft, this.light.soft, x, drawY, w);
        drawY += ROW_STEP;
        this.softConeSwitch.setValue(this.light.softCone);
        this.softConeSwitch.resize(x, drawY, w, InspectorUiHelper.ELEMENT_H);
        this.softConeSwitch.render(ctx);
        drawY += ROW_STEP;
        InspectorUiHelper.renderTrack(ctx, this.trackDistance, this.light.distance, x, drawY, w);
        drawY += ROW_STEP;
        InspectorUiHelper.renderTrack(ctx, this.trackFade, this.light.fade, x, drawY, w);
    }

    private void notifyUpdate()
    {
        if (this.onUpdate != null)
        {
            this.onUpdate.run();
        }
    }
}
