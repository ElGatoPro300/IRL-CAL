package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightKeyframe;

import java.util.List;

/** Copied keyframes of a track. Their times start at the first one of all the copied tracks. */
public record CopiedTrack(String property, List<LightKeyframe> keyframes)
{
}
