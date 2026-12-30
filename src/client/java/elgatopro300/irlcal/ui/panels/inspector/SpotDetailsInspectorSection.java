package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;

/**
 * Collapsible point-specific (radius, fade), spot-specific (cone, distance, fade) or area-specific
 * (rectangle, distance) inspector section.
 */
public class SpotDetailsInspectorSection implements InspectorSection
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

    private boolean expanded = true;
    private float animHeight = -1F;

    public SpotDetailsInspectorSection(LightInstance light, Runnable onUpdate)
    {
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
    public float getOccupiedHeight()
    {
        return InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + (int) Math.max(0F, this.animHeight);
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
    public int render(UIContext ctx, int x, int currentY, int w)
    {
        int rowStep = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;
        float targetH = this.expanded ? rowStep * this.bodyRows() : 0F;

        this.animHeight = InspectorUiHelper.animateHeight(this.animHeight, targetH);

        int lightCol = 0xFF000000 | ((int) (this.light.r * 255) << 16) | ((int) (this.light.g * 255) << 8) | (int) (this.light.b * 255);
        String specTitle = this.light.isArea() ? UIKeys.PANEL_AREA_SETTINGS.get()
            : this.light.isSpot() ? UIKeys.PANEL_SPOT_SETTINGS.get() : UIKeys.PANEL_POINT_SETTINGS.get();

        InspectorUiHelper.drawAccordionHeader(
            ctx,
            x,
            currentY,
            w,
            this.expanded,
            this.light.isArea() ? Icons.AREA_LIGHT : (this.light.isSpot() ? Icons.SPOT_LIGHT : Icons.POINT_LIGHT),
            lightCol,
            specTitle,
            0xFFEF6C00,
            0xFFE65100
        );
        currentY += InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;

        int animH = (int) this.animHeight;

        if (animH > 0)
        {
            ctx.batcher.clip(x + 2, currentY, w - 4, animH);
            this.renderBody(ctx, x, currentY, w, rowStep);
            ctx.batcher.unclip();
            currentY += animH;
        }

        return currentY;
    }

    @Override
    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int currentY, int w)
    {
        if (InspectorUiHelper.isHeaderHit(mx, relativeMy, x, currentY, w))
        {
            this.expanded = !this.expanded;
            return true;
        }

        if (!this.expanded)
        {
            return false;
        }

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

    private void renderBody(UIContext ctx, int x, int currentY, int w, int rowStep)
    {
        int drawY = currentY;

        if (!this.light.isDirectional())
        {
            this.renderTrack(ctx, this.trackRadius, this.light.radius, x, drawY, w);
            this.renderTrack(ctx, this.trackFade, this.light.fade, x, drawY + rowStep, w);
            return;
        }

        if (this.light.isArea())
        {
            drawY = this.areaControls.render(ctx, x, drawY, w, rowStep);
            this.renderTrack(ctx, this.trackDistance, this.light.distance, x, drawY, w);
            return;
        }

        this.renderTrack(ctx, this.trackAngle, this.light.angle, x, drawY, w);
        drawY += rowStep;
        this.renderTrack(ctx, this.trackSoft, this.light.soft, x, drawY, w);
        drawY += rowStep;
        this.softConeSwitch.setValue(this.light.softCone);
        this.softConeSwitch.resize(x, drawY, w, InspectorUiHelper.ELEMENT_H);
        this.softConeSwitch.render(ctx);
        drawY += rowStep;
        this.renderTrack(ctx, this.trackDistance, this.light.distance, x, drawY, w);
        drawY += rowStep;
        this.renderTrack(ctx, this.trackFade, this.light.fade, x, drawY, w);
    }

    private void renderTrack(UIContext ctx, UITrackpad track, float value, int x, int y, int w)
    {
        track.resize(x + 10, y, w - 20, InspectorUiHelper.ELEMENT_H);
        track.setValue(value);
        track.render(ctx);
    }

    private void notifyUpdate()
    {
        if (this.onUpdate != null)
        {
            this.onUpdate.run();
        }
    }
}
