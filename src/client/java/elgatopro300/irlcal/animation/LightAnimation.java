package elgatopro300.irlcal.animation;

import elgatopro300.irlcal.manager.LightEffectsProfile;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tracks of a light. While it is enabled, the values with keyframes are written on the light; the rest are left
 * to be edited.
 */
public class LightAnimation
{
    public boolean enabled;

    public List<LightAnimationTrack> tracks = new ArrayList<>();

    public transient boolean isPlaying;
    public transient long playbackTimeMs;

    private transient long lastTimeMs = -1L;
    /** What the light had in each value before its keyframes changed it. */
    private transient Map<String, float[]> baseValues = new HashMap<>();

    /** Goes on with the time, if it is playing, and writes the animated values on the light. */
    public void apply(LightInstance light, long now)
    {
        if (!this.enabled || this.tracks == null)
        {
            return;
        }

        if (this.isPlaying && this.lastTimeMs > 0L)
        {
            this.playbackTimeMs += now - this.lastTimeMs;
        }

        this.lastTimeMs = now;

        for (LightAnimationTrack track : this.tracks)
        {
            if (track == null || track.property == null)
            {
                continue;
            }

            if (track.hasKeyframes())
            {
                float[] base = this.baseValues.computeIfAbsent(track.property, (property) -> LightProperties.read(light, property));

                LightProperties.write(light, track.property, track.evaluate(this.playbackTimeMs, base));
            }
            else
            {
                float[] base = this.baseValues.remove(track.property);

                /* Its last keyframe was just removed */
                if (base != null)
                {
                    LightProperties.write(light, track.property, base);
                }
            }
        }
    }

    /** The value a track has now: of its keyframes, or of the light without them. */
    public float[] currentValue(LightInstance light, LightAnimationTrack track, float localTime)
    {
        return track.evaluateLocal(localTime, LightProperties.read(light, track.property));
    }

    /** Stops changing the light, which goes back to the values it had. */
    public void disable(LightInstance light)
    {
        this.enabled = false;
        this.isPlaying = false;
        this.baseValues.forEach((property, value) -> LightProperties.write(light, property, value));
        this.baseValues.clear();
    }

    /** Goes on where another one was, after the light has been replaced by an older or newer copy. */
    public void continueFrom(LightAnimation other)
    {
        this.isPlaying = other.isPlaying;
        this.playbackTimeMs = other.playbackTimeMs;
        this.lastTimeMs = other.lastTimeMs;
        this.baseValues.putAll(other.baseValues);
    }

    /** Takes the values of the light as they are now as the ones without animation. */
    public void resetBase()
    {
        this.baseValues.clear();
    }

    /** Milliseconds of the longest track. */
    public float getLength()
    {
        float length = 1F;

        for (LightAnimationTrack track : this.tracks)
        {
            length = Math.max(length, track.duration);
        }

        return length;
    }

    /** Where the playback is inside of the length of the animation. */
    public float getCursor()
    {
        float length = this.getLength();

        for (LightAnimationTrack track : this.tracks)
        {
            if (track.looping)
            {
                return this.playbackTimeMs % length;
            }
        }

        return Math.min(length, this.playbackTimeMs);
    }

    public LightAnimationTrack getTrack(String property)
    {
        for (LightAnimationTrack track : this.tracks)
        {
            if (track.property.equals(property))
            {
                return track;
            }
        }

        return null;
    }

    /** Leaves only the tracks that the light can have, in their order, and adds the missing ones without keyframes. */
    public void synchronizeTracks(LightKind kind, LightEffectsProfile profile)
    {
        List<String> properties = LightProperties.of(kind, profile);

        if (this.tracks == null)
        {
            this.tracks = new ArrayList<>();
        }

        this.tracks.removeIf((track) -> track == null || track.property == null || track.keyframes == null);

        List<LightAnimationTrack> ordered = new ArrayList<>();

        for (String property : properties)
        {
            LightAnimationTrack track = this.getTrack(property);

            if (track == null)
            {
                track = new LightAnimationTrack(property);
                track.duration = this.tracks.isEmpty() ? LightAnimationTrack.DEFAULT_DURATION : this.getLength();
            }

            ordered.add(track);
        }

        this.tracks = ordered;
    }
}
