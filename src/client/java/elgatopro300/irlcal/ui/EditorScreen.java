package elgatopro300.irlcal.ui;

import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.WorldCapture;
import elgatopro300.irlcal.light.LightBackendGate;
import elgatopro300.irlcal.light.LightFramePipeline;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.camera.EditorCamera;
import elgatopro300.irlcal.ui.panels.UIEditorPanel;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Full-screen editor host: opens and closes the session, and shares the input between the
 * panels, the gizmo and the camera.
 */
public class EditorScreen extends UIScreen
{
    private static final int NO_BUTTON = -1;
    /** Moving further than this while pressing turns a click into a drag. */
    private static final double CLICK_REACH = 3D;

    private final EditorSessionState session;
    private final UIEditorPanel panel;
    private final EditorCamera camera;

    private CalPlatform.EditorSessionBackup sessionBackup;
    private double lastMouseX;
    private double lastMouseY;
    /** Button that was pressed over the world, so its drag moves the camera. */
    private int viewButton = NO_BUTTON;
    private double viewDragged;

    public EditorScreen(EditorSessionState session)
    {
        this(session, new EditorCamera(session));
    }

    private EditorScreen(EditorSessionState session, EditorCamera camera)
    {
        this(session, camera, new UIEditorPanel(session, camera));
    }

    private EditorScreen(EditorSessionState session, EditorCamera camera, UIEditorPanel panel)
    {
        super(panel, session.trackpads);
        this.session = session;
        this.camera = camera;
        this.panel = panel;
    }

    @Override
    protected void onScreenDisplayed()
    {
        EditorSettings.INSTANCE.load();
        this.sessionBackup = CalPlatform.enterEditorSession(EditorSettings.INSTANCE.guiScale);
        WorldCapture.INSTANCE.setEnabled(true);
    }

    @Override
    protected void onScreenRemoved()
    {
        this.session.clearPressedKeys();
        WorldCapture.INSTANCE.setEnabled(false);
        LightGizmo.INSTANCE.getState().viewScale = 1F;

        if (this.sessionBackup != null)
        {
            EditorSettings.INSTANCE.guiScale = CalPlatform.leaveEditorSession(this.sessionBackup);
            EditorSettings.INSTANCE.save();
            this.sessionBackup = null;
        }
    }

    @Override
    protected void onScreenCloseRequest()
    {
        if (this.panel.isClosing())
        {
            this.closeNativeScreen();
        }
        else
        {
            this.panel.close();
        }
    }

    @Override
    protected boolean onScreenKeyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (LightGizmo.INSTANCE.isDragging() && this.sendKeyToGizmo(keyCode, modifiers))
        {
            return true;
        }

        this.session.addPressedKey(keyCode);

        if (super.onScreenKeyPressed(keyCode, scanCode, modifiers))
        {
            this.session.takeForShortcut(keyCode);

            return true;
        }

        return !this.panel.isUsingKeys() && this.sendKeyToGizmo(keyCode, modifiers);
    }

    @Override
    protected boolean onScreenCharTyped(char character, int modifiers)
    {
        return LightGizmo.INSTANCE.onCharTyped(character) || super.onScreenCharTyped(character, modifiers);
    }

    @Override
    protected boolean onScreenKeyReleased(int keyCode, int scanCode, int modifiers)
    {
        this.session.removePressedKey(keyCode);
        LightGizmo.INSTANCE.onKeyReleased(keyCode);

        return false;
    }

    @Override
    protected boolean onScreenMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount)
    {
        this.session.lastScrollX = horizontalAmount;

        return super.onScreenMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    protected boolean onScreenMouseClicked(double mouseX, double mouseY, int button)
    {
        this.trackMouse(mouseX, mouseY);

        if (LightGizmo.INSTANCE.isDragging() && LightGizmo.INSTANCE.getState().modalGesture && this.sendClickToGizmo(button))
        {
            return true;
        }

        boolean inView = this.session.frame.isInView(mouseX, mouseY);

        /* The menu of the right button opens at once, and closes if the press becomes a drag */
        if (super.onScreenMouseClicked(mouseX, mouseY, button))
        {
            if (inView && button == 1 && !this.panel.isUsingKeys())
            {
                this.pressView(button);
            }

            return true;
        }

        if (!inView)
        {
            return false;
        }

        if (this.sendClickToGizmo(button))
        {
            return true;
        }

        this.pressView(button);

        return false;
    }

    @Override
    protected boolean onScreenMouseReleased(double mouseX, double mouseY, int button)
    {
        boolean clickedView = button == this.viewButton && button == 0 && this.viewDragged < CLICK_REACH;

        if (button == this.viewButton)
        {
            this.viewButton = NO_BUTTON;
        }

        /* Only a click deselects, as dragging the same empty space turns the camera around the light */
        if (clickedView)
        {
            LightGizmo.INSTANCE.setSelectedLight(null);

            return true;
        }

        return super.onScreenMouseReleased(mouseX, mouseY, button)
            || LightGizmo.INSTANCE.onMouseReleased(this.gizmoX(mouseX), this.gizmoY(mouseY), button);
    }

    @Override
    protected boolean onScreenMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY)
    {
        this.trackMouse(mouseX, mouseY);

        if (button == this.viewButton)
        {
            this.viewDragged += Math.abs(deltaX) + Math.abs(deltaY);

            if (this.viewDragged >= CLICK_REACH)
            {
                this.panel.closeContextMenu();
                this.camera.drag(LightGizmo.INSTANCE.getSelectedLight(), button, deltaX, deltaY);
            }

            return true;
        }

        return super.onScreenMouseDragged(mouseX, mouseY, button, deltaX, deltaY)
            || LightGizmo.INSTANCE.onMouseDragged(this.gizmoX(mouseX), this.gizmoY(mouseY), button, deltaX, deltaY);
    }

    @Override
    protected void onScreenMouseMoved(double mouseX, double mouseY)
    {
        this.trackMouse(mouseX, mouseY);
        LightGizmo.INSTANCE.updateHover(this.gizmoX(mouseX), this.gizmoY(mouseY));
    }

    @Override
    protected void onScreenTick()
    {
        super.onScreenTick();

        if (this.panel.isFullyClosed())
        {
            this.closeNativeScreen();
        }
    }

    @Override
    protected void onScreenRender(Object ctx, int mouseX, int mouseY, float delta)
    {
        LightGizmo.INSTANCE.updateHover(this.gizmoX(mouseX), this.gizmoY(mouseY));
        this.camera.fly(this.panel.isUsingKeys() || LightGizmo.INSTANCE.isDragging());

        /*
         * Draw the 3D gizmo/billboards directly via GlDraw in the GUI phase, over the composited
         * world, so they survive Iris shader pipelines. The view then shows a copy of both.
         */
        if (LightBackendGate.available() && !LightFramePipeline.drawsGizmoAfterWorld())
        {
            LightGizmo.INSTANCE.renderOverlay();
            WorldCapture.INSTANCE.capture();
        }

        super.onScreenRender(ctx, mouseX, mouseY, delta);
    }

    private void pressView(int button)
    {
        this.viewButton = button;
        this.viewDragged = 0D;
    }

    private void trackMouse(double mouseX, double mouseY)
    {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
    }

    private boolean sendClickToGizmo(int button)
    {
        return LightGizmo.INSTANCE.onMouseClicked(this.gizmoX(this.lastMouseX), this.gizmoY(this.lastMouseY), button);
    }

    private boolean sendKeyToGizmo(int keyCode, int modifiers)
    {
        return LightGizmo.INSTANCE.onKeyPressed(keyCode, modifiers, this.gizmoX(this.lastMouseX), this.gizmoY(this.lastMouseY));
    }

    /** The gizmo works in the whole window, which the view shows smaller. */
    private double gizmoX(double mouseX)
    {
        return this.session.frame.toWindowX(mouseX);
    }

    private double gizmoY(double mouseY)
    {
        return this.session.frame.toWindowY(mouseY);
    }
}
