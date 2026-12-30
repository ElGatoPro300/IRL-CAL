import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.interp.KeyframeSegment;
import elgatopro300.irlcal.animation.timeline.AxisScale;
import elgatopro300.irlcal.animation.timeline.KeyframeOperations;
import elgatopro300.irlcal.bbs.domain.guide.SpotGuideMath;
import elgatopro300.irlcal.bbs.domain.replay.ReplayFrameState;
import elgatopro300.irlcal.bbs.domain.replay.ReplaySelections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Behavior contracts executable without Minecraft, CML, Fabric or Iris. */
public final class DomainRegression
{
    private static int assertions;

    private static void check(boolean value, String message)
    {
        assertions++;
        if (!value) throw new AssertionError(message);
    }

    private static void near(float actual, float expected)
    {
        check(Float.isNaN(actual) && Float.isNaN(expected) || Math.abs(actual - expected) < 0.0001F,
            "Ray result: " + actual + " != " + expected);
    }

    private static void replayLifecycle()
    {
        ReplayFrameState<Object, Object> state = new ReplayFrameState<>();
        Object world = new Object();
        Object entity = new Object();
        Object form = new Object();
        state.beginFrame(world);
        state.register("film", "a", entity, form);
        int id = state.resolve("film", "a");
        check(id > 0 && state.entity(entity) == id && state.form(form) == id, "Identity ownership");
        check(state.resolve("other", "a") == 0, "Cross-film isolation");
        state.beginFrame(world);
        check(state.resolve("film", "a") == 0 && state.entity(entity) == null, "Frame clears active entries");
        state.register("film", "a", entity, form);
        check(state.resolve("film", "a") == id, "World token remains stable");
        state.set(17);
        Runnable captured = state.capture(() -> check(state.currentId() == 17, "Deferred ownership"));
        state.set(23);
        captured.run();
        check(state.currentId() == 23, "Outer scope restored");
        Runnable throwing = state.capture(() -> { throw new IllegalStateException("fixture"); });
        state.set(99);
        try { throwing.run(); throw new AssertionError("Expected failure"); }
        catch (IllegalStateException expected) { check(state.currentId() == 99, "Exception restoration"); }
        state.set(0);
        Runnable untagged = state.capture(() -> check(state.currentId() == 0, "Zero does not inherit ambient tag"));
        state.set(17);
        untagged.run();
        check(state.currentId() == 17 && state.capture(null) == null, "Null callback and scope");
        ReplayFrameState<Object, Object> other = new ReplayFrameState<>();
        check(other.currentId() == 0 && other.resolve("film", "a") == 0, "Instance isolation");
        state.beginFrame(new Object());
        check(state.resolve("film", "a") == 0 && state.form(form) == null && state.currentId() == 0, "World cleanup");
        state.register("film", "b", entity, form);
        check(state.resolve("film", "b") == 1, "New world restarts tokens");
        state.reset();
        check(state.resolve("film", "b") == 0, "Disconnect cleanup");
    }

    private static void selections()
    {
        LinkedHashSet<String> ids = new LinkedHashSet<>(List.of("b", "a"));
        ReplaySelections.Selection selected = new ReplaySelections.Selection("film", ids, ReplaySelections.Mode.SELECTED);
        ids.clear();
        check(selected.replays().equals(new LinkedHashSet<>(List.of("b", "a"))), "Defensive snapshot");
        check(selected.replays().iterator().next().equals("b"), "Stable order");
        check(selected.belongsTo("film") && !selected.belongsTo(null) && !selected.belongsTo("other"), "Film identifier comparison");
        try { selected.replays().clear(); throw new AssertionError("Mutable selection"); }
        catch (UnsupportedOperationException expected) { check(!selected.isEmpty(), "Immutable selection"); }
    }

    private static void guideMath()
    {
        near(SpotGuideMath.range(1F, 0F, 5F, -1F, 0F, 0F), 5F);
        near(SpotGuideMath.range(0F, 0F, 0F, 0F, 0F, 1F), Float.NaN);
        near(SpotGuideMath.angle(10F, 0F, 0F, 0F, 0F, 1F, 10F, 179F), 90F);
        near(SpotGuideMath.angle(0F, 0F, 0F, 1F, 0F, 0F, 10F, 179F), Float.NaN);
        near(SpotGuideMath.angle(0F, 0F, 11F, 0F, 0F, 1F, 10F, 179F), Float.NaN);
        Random random = new Random(84219L);
        for (int i = 0; i < 10000; i++)
        {
            float ox = random.nextFloat() * 40F - 20F;
            float oy = random.nextFloat() * 40F - 20F;
            float oz = random.nextFloat() * 40F - 20F;
            float dx = random.nextFloat() * 2F - 1F;
            float dy = random.nextFloat() * 2F - 1F;
            float dz = random.nextFloat() * 2F - 1F;
            float range = random.nextFloat() * 128F;
            float maximum = 1F + random.nextFloat() * 178F;
            float a = dx * dx + dy * dy + dz * dz;
            float denominator = a - dz * dz;
            float oldRange = denominator < 1E-5F ? Float.NaN : Math.max(0.1F, Math.min(128F,
                (a * oz - dz * (ox * dx + oy * dy + oz * dz)) / denominator));
            near(SpotGuideMath.range(ox, oy, oz, dx, dy, dz), oldRange);
            float z = Math.max(range, 0.05F);
            float t = (z - oz) / dz;
            float x = ox + dx * t;
            float y = oy + dy * t;
            float oldAngle = Math.abs(dz) < 1E-5F || t <= 0F ? Float.NaN : Math.max(1F, Math.min(maximum,
                (float) Math.toDegrees(2D * Math.atan2(Math.sqrt(x * x + y * y), Math.abs(z)))));
            near(SpotGuideMath.angle(ox, oy, oz, dx, dy, dz, range, maximum), oldAngle);
        }
    }

    private static List<LightKeyframe> track(float... ticksAndValues)
    {
        List<LightKeyframe> track = new ArrayList<>();

        for (int i = 0; i < ticksAndValues.length; i += 2)
        {
            track.add(new LightKeyframe(ticksAndValues[i], new float[] { ticksAndValues[i + 1] }));
        }

        return track;
    }

    private static double at(List<LightKeyframe> track, float time, boolean looping)
    {
        return KeyframeSegment.find(track, time, 2000F, looping).sample(0, 0F);
    }

    private static void keyframeCurves()
    {
        for (LightInterpolation mode : LightInterpolation.values())
        {
            List<LightKeyframe> track = track(0F, 1F, 500F, 3F, 900F, -2F, 1600F, 4F);

            for (LightKeyframe keyframe : track) keyframe.interp = mode;

            boolean passesNear = mode == LightInterpolation.BSPLINE || mode == LightInterpolation.NURBS;
            boolean smooth = mode != LightInterpolation.STEP && mode != LightInterpolation.CONSTANT;

            for (boolean looping : new boolean[] { false, true })
            {
                double last = at(track, 0F, looping);

                for (int time = 1; time < 2000; time++)
                {
                    double value = at(track, time, looping);

                    check(Double.isFinite(value), mode + " is finite");
                    check(!smooth || Math.abs(value - last) < 0.9D, mode + " jumps at " + time + ": " + last + " -> " + value);
                    last = value;
                }

                if (!passesNear)
                {
                    for (LightKeyframe keyframe : track)
                    {
                        check(Math.abs(at(track, keyframe.tick, looping) - keyframe.value) < 0.05D, mode + " passes through its keyframes");
                    }
                }

                check(!looping || !smooth || Math.abs(at(track, 1999.99F, true) - at(track, 0F, true)) < 0.1D, mode + " closes the loop");
            }
        }

        List<LightKeyframe> track = track(100F, 1F, 1100F, 2F);

        near((float) at(track, 0F, false), 1F);
        near((float) at(track, 1900F, false), 2F);
        track.get(0).duration = 500F;
        near((float) at(track, 350F, false), 1.5F);
        near((float) at(track, 800F, false), 2F);
        check(KeyframeSegment.find(new ArrayList<>(), 0F, 2000F, true) == null, "No keyframes");
    }

    private static void keyframeOperations()
    {
        List<LightKeyframe> track = track(0F, 1F, 100F, 2F, 150F, 3F, 900F, 7F);
        LinkedHashSet<LightKeyframe> selection = new LinkedHashSet<>(List.of(track.get(0), track.get(3)));

        KeyframeOperations.spread(track, selection);
        near(track.get(1).tick, 300F);
        near(track.get(2).tick, 600F);
        check(selection.size() == 4, "Spread selects what it moved");

        KeyframeOperations.adjustValues(track, new LinkedHashSet<>(track.subList(0, 2)), 1, true);
        near(track.get(0).value, 2F);

        Map<LightKeyframe, Float> original = new HashMap<>();

        for (LightKeyframe keyframe : track) original.put(keyframe, keyframe.tick);

        near(KeyframeOperations.move(original, 5000F, 2000F), 1100F);
        near(track.get(3).tick, 2000F);
        near(KeyframeOperations.move(original, -5F, 2000F), 0F);
        KeyframeOperations.scaleTime(original, 0.5F, 50F, 2000F);
        near(track.get(1).tick, 150F);
        near(track.get(3).tick, 450F);

        LinkedHashSet<LightKeyframe> pair = new LinkedHashSet<>(List.of(track.get(2), track.get(3)));
        List<LightKeyframe> added = KeyframeOperations.stack(track, pair, 50F, 700F, 2000F);

        check(added.size() == 4 && track.size() == 8, "Stack repeats until the cursor");
        near(added.get(0).tick, 500F);
        near(added.get(3).tick, 850F);
        added.get(0).tick = 650F;
        KeyframeOperations.removeOverlapped(track, new LinkedHashSet<>(List.of(added.get(0))));
        check(track.size() == 7, "A moved keyframe takes the place of the one under it");

        AxisScale scale = new AxisScale(0.1D, 0.001D, 10D);

        scale.fit(0D, 2000D, 300D, 30D);
        near((float) scale.toPixels(0D), 30F);
        near((float) scale.toPixels(2000D), 270F);
        double value = scale.fromPixels(120D);
        scale.zoomAt(120D, 3D);
        near((float) scale.fromPixels(120D), (float) value);
        check(scale.gridStep(50D, 60D) * scale.getZoom() >= 60D, "Grid lines have room");
    }

    public static void main(String[] args)
    {
        keyframeCurves();
        keyframeOperations();
        replayLifecycle();
        selections();
        guideMath();
        System.out.println("PASS: domain lifecycle, selection, guide and keyframe math: " + assertions + " assertions, no engine dependencies");
    }
}
