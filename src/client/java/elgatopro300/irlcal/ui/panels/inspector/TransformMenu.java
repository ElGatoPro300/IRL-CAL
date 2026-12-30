package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightTransform;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.elements.popup.PopupAction;
import elgatopro300.irlcal.ui.elements.popup.UIPopupMenu;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu of the transform of a light: copy, paste, reset and invert.
 */
public class TransformMenu
{
    private final LightInstance light;
    private final EditorSessionState session;
    private final Runnable onUpdate;

    public TransformMenu(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        this.light = light;
        this.session = session;
        this.onUpdate = onUpdate;
    }

    /** Opens the menu at the cursor. */
    public void open(int mx, int my)
    {
        List<PopupAction> items = new ArrayList<>();
        LightTransform copied = this.session.copiedTransform;

        items.add(new PopupAction(Icons.COPY, UIKeys.TRANSFORM_COPY.get(), () -> this.session.copiedTransform = LightTransform.of(this.light)));

        if (copied != null)
        {
            items.add(new PopupAction(Icons.PASTE, UIKeys.TRANSFORM_PASTE.get(), () -> this.edit(() ->
            {
                copied.applyPosition(this.light);

                if (this.light.isDirectional())
                {
                    copied.applyRotation(this.light);
                }
            })));
        }

        if (this.light.isDirectional())
        {
            if (copied != null)
            {
                items.add(new PopupAction(Icons.ALL_DIRECTIONS, UIKeys.TRANSFORM_PASTE_POSITION.get(), () -> this.edit(() -> copied.applyPosition(this.light))));
                items.add(new PopupAction(Icons.ORBIT, UIKeys.TRANSFORM_PASTE_ROTATION.get(), () -> this.edit(() -> copied.applyRotation(this.light))));
            }

            items.add(new PopupAction(Icons.REFRESH, UIKeys.TRANSFORM_RESET_ROTATION.get(), () -> this.edit(() -> LightTransform.resetRotation(this.light))));
            items.add(new PopupAction(Icons.EXCHANGE, UIKeys.TRANSFORM_INVERT_DIRECTION.get(), () -> this.edit(() -> LightTransform.invertDirection(this.light))));
        }

        this.session.popups.open(new UIPopupMenu(items, mx, my, this.session.frame.windowW, this.session.frame.windowH));
    }

    private void edit(Runnable change)
    {
        UndoManager.pushState();
        change.run();
        this.onUpdate.run();
    }
}
