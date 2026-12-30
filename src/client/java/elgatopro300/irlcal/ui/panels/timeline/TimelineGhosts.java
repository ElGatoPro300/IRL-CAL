package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.KeyframeShape;
import elgatopro300.irlcal.animation.LightAnimationTrack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Keyframes that a click would create, shown before it.
 *
 * @param isCopy whether they repeat others, instead of being new
 */
public record TimelineGhosts(Map<LightAnimationTrack, List<Float>> times, KeyframeShape shape, boolean isCopy)
{
    static final TimelineGhosts NONE = new TimelineGhosts(Map.of(), KeyframeShape.SQUARE, false);

    List<Float> of(LightAnimationTrack track)
    {
        return this.times.getOrDefault(track, new ArrayList<>());
    }
}
