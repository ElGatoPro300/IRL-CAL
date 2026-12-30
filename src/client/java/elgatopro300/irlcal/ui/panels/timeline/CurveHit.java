package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightKeyframe;

/** What of a curve is under the cursor: the point of a keyframe, or one of its handles. */
record CurveHit(LightKeyframe keyframe, int component, Part part)
{
    enum Part
    {
        POINT, LEFT, RIGHT
    }
}
