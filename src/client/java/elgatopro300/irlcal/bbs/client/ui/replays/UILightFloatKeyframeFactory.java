package elgatopro300.irlcal.bbs.client.ui.replays;

import elgatopro300.irlcal.bbs.client.ui.forms.editors.panels.IrliteTrackpads;

import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIFloatKeyframeFactory;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.factories.KeyframeFactories;

/** Keeps BBS numeric editing (auto keys, selection, undo, G and Bezier handles),
 * swapping only the value field for the same bounded slider used by our form panels. */
public final class UILightFloatKeyframeFactory extends UIFloatKeyframeFactory
{
    private final LightKeyframeRanges.Range range;

    /**
     * The bounded editor for a float keyframe of a light track, or {@code null} for any other keyframe
     * that shares the property name, so BBS falls back to its own editor.
     */
    public static UIKeyframeFactory<Float> create(Keyframe<Float> keyframe, UIKeyframes editor)
    {
        if (editor == null || editor.getGraph() == null || keyframe.getFactory() != KeyframeFactories.FLOAT)
        {
            return null;
        }

        UIKeyframeSheet sheet = editor.getGraph().getSheet(keyframe);
        LightKeyframeRanges.Range range = sheet == null || sheet.isBoneTrack ? null : LightKeyframeRanges.of(sheet.property);

        return range == null ? null : new UILightFloatKeyframeFactory(keyframe, editor, range);
    }

    public UILightFloatKeyframeFactory(Keyframe<Float> keyframe, UIKeyframes editor, LightKeyframeRanges.Range range)
    {
        super(keyframe, editor);
        this.range = range;

        UITrackpad previous = this.value;
        this.value = IrliteTrackpads.create((v) ->
        {
            Keyframe<Float> target = this.keyframe;
            this.setKeyframeValue(v);
            this.editor.getGraph().setValue(target.getValue(), true);
        }, range.min(), range.max());
        // Opening a legacy out-of-range key is read-only; only an edit clamps it.
        this.value.setValue(keyframe.getValue());
        this.scroll.addBefore(previous, this.value);
        previous.removeFromParent();
    }

    @Override
    protected void setKeyframeValue(double value)
    {
        super.setKeyframeValue(this.range.clamp(value));
    }
}
