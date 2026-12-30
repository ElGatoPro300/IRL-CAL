package elgatopro300.irlcal.ui.camera;

import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.math.OrbitMath;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

import org.joml.Vector3d;

/**
 * Moves the player as the camera of the editor: it flies with the keys, turns around the
 * selected light, and comes closer to it with the wheel.
 */
public final class EditorCamera
{
    private static final int BUTTON_LEFT = 0;
    private static final int BUTTON_RIGHT = 1;
    private static final int BUTTON_MIDDLE = 2;

    private static final float LOOK_SPEED = 0.15F;
    private static final float ORBIT_SPEED = 0.4F;
    private static final double PAN_SPEED = 0.005D;
    private static final double MIN_DISTANCE = 0.5D;
    private static final double MAX_DISTANCE = 256D;
    private static final double MIN_FOCUS = 3D;
    private static final double MAX_FOCUS = 16D;

    private final EditorSessionState session;

    public EditorCamera(EditorSessionState session)
    {
        this.session = session;
    }

    /** Moves the camera with the pressed keys. Call it every frame, also while the keys go somewhere else. */
    public void fly(boolean keysTaken)
    {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player == null)
        {
            return;
        }

        player.setVelocity(0D, 0D, 0D);
        player.noClip = true;

        if (keysTaken)
        {
            return;
        }

        Vector3d move = OrbitMath.rotation(player.getYaw(), player.getPitch())
            .transform(new Vector3d(0D, 0D, this.axis(CalInputKeys.KEY_W, CalInputKeys.KEY_S)));

        move.add(OrbitMath.rotation(player.getYaw(), 0F).transform(new Vector3d(this.axis(CalInputKeys.KEY_A, CalInputKeys.KEY_D), 0D, 0D)));
        move.y += this.axis(CalInputKeys.KEY_SPACE, CalInputKeys.KEY_LEFT_SHIFT);

        if (move.lengthSquared() > 1.0E-6D)
        {
            move.normalize(this.flightSpeed() * CalPlatform.lastFrameDuration());
            place(player, eye(player).add(move));
        }
    }

    /** Turns or moves the camera with a drag inside the view. */
    public boolean drag(LightInstance light, int button, double dx, double dy)
    {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player == null)
        {
            return false;
        }

        boolean orbit = button == BUTTON_LEFT && this.isOrbiting(light);

        if (button == BUTTON_MIDDLE)
        {
            double distance = light == null ? MIN_FOCUS : Math.max(MIN_DISTANCE, eye(player).distance(light.x, light.y, light.z));

            place(player, OrbitMath.pan(eye(player), player.getYaw(), player.getPitch(), dx * distance * PAN_SPEED, dy * distance * PAN_SPEED));

            return true;
        }

        if (button != BUTTON_LEFT && button != BUTTON_RIGHT)
        {
            return false;
        }

        float speed = orbit ? ORBIT_SPEED : LOOK_SPEED;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        float newYaw = yaw + (float) dx * speed;
        float newPitch = Math.max(-90F, Math.min(90F, pitch + (float) dy * speed));
        Vector3d eye = eye(player);

        player.setYaw(newYaw);
        player.setPitch(newPitch);

        if (orbit)
        {
            place(player, OrbitMath.orbit(eye, position(light), yaw, pitch, newYaw, newPitch));
        }

        return true;
    }

    /** Brings the camera closer to the light, or changes the speed of the flight when there is none to turn around. */
    public void scroll(LightInstance light, double amount)
    {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player != null && this.isOrbiting(light) && !CalPlatform.hasControlDown())
        {
            place(player, OrbitMath.dolly(eye(player), position(light), amount, MIN_DISTANCE, MAX_DISTANCE));

            return;
        }

        this.session.cameraSpeedIndex = Math.max(1, Math.min(40, this.session.cameraSpeedIndex + (int) Math.signum(amount)));
        this.session.lastScrollY = this.session.getCameraSpeed();
    }

    /** Puts the light in the middle of the view without turning the camera. */
    public void focus(LightInstance light)
    {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;

        if (player == null || light == null)
        {
            return;
        }

        double range = light.isDirectional() ? light.distance : light.radius;
        double distance = Math.max(MIN_FOCUS, Math.min(MAX_FOCUS, range * 0.75D));

        place(player, OrbitMath.focus(position(light), player.getYaw(), player.getPitch(), distance));
    }

    private boolean isOrbiting(LightInstance light)
    {
        return this.session.orbitCamera && light != null;
    }

    private double axis(int positive, int negative)
    {
        return (this.isFlightKey(positive) ? 1D : 0D) - (this.isFlightKey(negative) ? 1D : 0D);
    }

    private boolean isFlightKey(int keyCode)
    {
        return this.session.isKeyPressed(keyCode) && !this.session.isTakenByShortcut(keyCode);
    }

    private double flightSpeed()
    {
        double speed = 0.15D * this.session.getCameraSpeed();

        if (this.session.isKeyPressed(CalInputKeys.KEY_LEFT_CONTROL) || this.session.isKeyPressed(CalInputKeys.KEY_RIGHT_CONTROL))
        {
            speed *= 3D;
        }

        if (this.session.isKeyPressed(CalInputKeys.KEY_LEFT_ALT) || this.session.isKeyPressed(CalInputKeys.KEY_RIGHT_ALT))
        {
            speed *= 0.25D;
        }

        return speed;
    }

    private static Vector3d position(LightInstance light)
    {
        return new Vector3d(light.x, light.y, light.z);
    }

    private static Vector3d eye(ClientPlayerEntity player)
    {
        return new Vector3d(player.getX(), player.getEyeY(), player.getZ());
    }

    private static void place(ClientPlayerEntity player, Vector3d eye)
    {
        player.setPosition(eye.x, eye.y - (player.getEyeY() - player.getY()), eye.z);
        /* The game eases the camera from the position of the last tick, which would trail behind its rotation */
        player.resetPosition();
    }
}
