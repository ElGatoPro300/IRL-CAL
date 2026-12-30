package elgatopro300.irlcal.animation.timeline;

import elgatopro300.irlcal.animation.LightKeyframe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the timeline does with the selected keyframes of a track, which is a list in the order of their time. */
public final class KeyframeOperations
{
    private KeyframeOperations()
    {
    }

    public static List<LightKeyframe> selected(List<LightKeyframe> track, Set<LightKeyframe> selection)
    {
        List<LightKeyframe> selected = new ArrayList<>();

        for (LightKeyframe keyframe : track)
        {
            if (selection.contains(keyframe))
            {
                selected.add(keyframe);
            }
        }

        return selected;
    }

    /** Leaves the same time between all the keyframes from the first selected one to the last one. */
    public static void spread(List<LightKeyframe> track, Set<LightKeyframe> selection)
    {
        List<LightKeyframe> selected = selected(track, selection);

        if (selected.size() < 2)
        {
            return;
        }

        int first = track.indexOf(selected.get(0));
        int last = track.indexOf(selected.get(selected.size() - 1));
        float start = track.get(first).tick;
        float distance = (track.get(last).tick - start) / (last - first);

        for (int i = first; i <= last; i++)
        {
            track.get(i).tick = start + distance * (i - first);
        }

        selection.addAll(track.subList(first, last + 1));
    }

    public static float snap(float time, float step)
    {
        return Math.round(time / step) * step;
    }

    /** Adds to the other selected keyframes the difference between the first two, or the last two. */
    public static void adjustValues(List<LightKeyframe> track, Set<LightKeyframe> selection, int components, boolean fromLast)
    {
        List<LightKeyframe> selected = selected(track, selection);
        int count = selected.size();

        if (count < 2)
        {
            return;
        }

        LightKeyframe reference = selected.get(fromLast ? count - 1 : 0);
        LightKeyframe neighbor = selected.get(fromLast ? count - 2 : 1);
        float[] difference = new float[components];

        for (int i = 0; i < components; i++)
        {
            difference[i] = reference.get(i, 0F) - neighbor.get(i, 0F);
        }

        for (LightKeyframe keyframe : selected)
        {
            for (int i = 0; i < components && keyframe != reference; i++)
            {
                keyframe.set(i, keyframe.get(i, 0F) + difference[i]);
            }
        }
    }

    /** Moves keyframes away from, or closer to, the first one of them. */
    public static void scaleTime(Map<LightKeyframe, Float> original, float ratio, float step, float limit)
    {
        float anchor = first(original.values());

        for (Map.Entry<LightKeyframe, Float> entry : original.entrySet())
        {
            float time = anchor + (entry.getValue() - anchor) * ratio;

            entry.getKey().tick = clamp(step > 0F ? snap(time, step) : time, limit);
        }
    }

    /**
     * Moves keyframes together: the limits stop all of them at once, so they keep the time between them.
     *
     * @return how far they were moved
     */
    public static float move(Map<LightKeyframe, Float> original, float offset, float limit)
    {
        float min = first(original.values());
        float max = min;

        for (float time : original.values())
        {
            max = Math.max(max, time);
        }

        float allowed = Math.max(-min, Math.min(limit - max, offset));

        for (Map.Entry<LightKeyframe, Float> entry : original.entrySet())
        {
            entry.getKey().tick = entry.getValue() + allowed;
        }

        return allowed;
    }

    /** The times that {@link #stack} fills, repeating the selected keyframes one or more times after themselves. */
    public static List<Float> stackTimes(List<LightKeyframe> selected, float gap, float until, float limit)
    {
        List<Float> times = new ArrayList<>();

        if (selected.isEmpty())
        {
            return times;
        }

        float min = selected.get(0).tick;
        float max = selected.get(selected.size() - 1).tick;
        float length = max - min + gap;
        int count = length <= 0F ? 0 : (int) Math.max(1D, Math.ceil((until - max) / length));

        for (int i = 0; i < count; i++)
        {
            for (LightKeyframe keyframe : selected)
            {
                float time = max + gap + keyframe.tick - min + length * i;

                if (time > limit)
                {
                    return times;
                }

                times.add(time);
            }
        }

        return times;
    }

    /** @return the added keyframes */
    public static List<LightKeyframe> stack(List<LightKeyframe> track, Set<LightKeyframe> selection, float gap, float until, float limit)
    {
        List<LightKeyframe> selected = selected(track, selection);
        List<LightKeyframe> added = new ArrayList<>();
        List<Float> times = stackTimes(selected, gap, until, limit);

        for (int i = 0; i < times.size(); i++)
        {
            added.add(insert(track, selected.get(i % selected.size()), times.get(i)));
        }

        return added;
    }

    /** Puts a copy of a keyframe at a time, in place of the one that is already there. */
    public static LightKeyframe insert(List<LightKeyframe> track, LightKeyframe keyframe, float time)
    {
        LightKeyframe copy = keyframe.copy();

        copy.tick = time;
        track.removeIf((other) -> Math.abs(other.tick - time) < 0.5F);
        track.add(copy);
        track.sort((a, b) -> Float.compare(a.tick, b.tick));

        return copy;
    }

    /** After moving keyframes, the ones that were not moved leave their place to the ones now over them. */
    public static void removeOverlapped(List<LightKeyframe> track, Set<LightKeyframe> moved)
    {
        List<LightKeyframe> kept = selected(track, moved);

        track.removeIf((other) ->
        {
            if (moved.contains(other))
            {
                return false;
            }

            for (LightKeyframe keyframe : kept)
            {
                if (Math.abs(keyframe.tick - other.tick) < 0.5F)
                {
                    return true;
                }
            }

            return false;
        });
        track.sort((a, b) -> Float.compare(a.tick, b.tick));
    }

    public static boolean hasSameValue(LightKeyframe a, LightKeyframe b, int components)
    {
        for (int i = 0; i < components; i++)
        {
            if (Math.abs(a.get(i, 0F) - b.get(i, 0F)) > 1E-5F)
            {
                return false;
            }
        }

        return true;
    }

    private static float first(Collection<Float> times)
    {
        float first = Float.MAX_VALUE;

        for (float time : times)
        {
            first = Math.min(first, time);
        }

        return first;
    }

    private static float clamp(float time, float limit)
    {
        return Math.max(0F, Math.min(limit, time));
    }
}
