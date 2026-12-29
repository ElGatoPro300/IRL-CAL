package elgatopro300.irlcal.ui;

import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.ui.elements.trackpad.TrackpadFocus;

public class UIContext {
    public Batcher2D batcher;
    public TrackpadFocus trackpads;
    public int mouseX;
    public int mouseY;
    public long tick;
    public int screenW;
    public int screenH;
}
