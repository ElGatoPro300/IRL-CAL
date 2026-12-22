package elgatopro300.irlcal.core.gpu;

import elgatopro300.irlcal.core.platform.CalRenderBackend;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/** GPU storage of one GLSL interface block, on OpenGL or on the native backend. */
public final class LightBlock
{
    private final String name;
    private final int glTarget;
    private final int binding;

    private int glId;

    public LightBlock(String name, int glTarget, int binding)
    {
        this.name = name;
        this.glTarget = glTarget;
        this.binding = binding;
    }

    /** Creates the storage, or replaces it. The previous contents are lost on OpenGL. */
    public void allocate(long bytes)
    {
        if (CalRenderBackend.nativeBackend() != null)
        {
            return;
        }

        if (this.glId == 0)
        {
            this.glId = GL15.glGenBuffers();
        }

        GL15.glBindBuffer(this.glTarget, this.glId);
        GL15.glBufferData(this.glTarget, bytes, GL15.GL_DYNAMIC_DRAW);
        GL15.glBindBuffer(this.glTarget, 0);
    }

    /** Largest size the block can reach. */
    public long limit()
    {
        NativeLightBackend backend = CalRenderBackend.nativeBackend();

        return backend == null ? Long.MAX_VALUE : backend.blockCapacity(this.name);
    }

    /** Attaches the storage to its binding point; native backends keep it attached. */
    public void bind()
    {
        if (this.glId != 0)
        {
            /* BindBufferBase also sets the generic target, so clear it again. */
            GL30.glBindBufferBase(this.glTarget, this.binding, this.glId);
            GL15.glBindBuffer(this.glTarget, 0);
        }
    }

    public void write(long offset, ByteBuffer data)
    {
        NativeLightBackend backend = CalRenderBackend.nativeBackend();

        if (backend != null)
        {
            backend.writeBlock(this.name, offset, data);

            return;
        }

        GL15.glBindBuffer(this.glTarget, this.glId);
        GL15.glBufferSubData(this.glTarget, offset, data);
        GL15.glBindBuffer(this.glTarget, 0);
    }

    /** OpenGL name, or 0 before the first allocation and on native backends. */
    public int glId()
    {
        return this.glId;
    }

    public void delete()
    {
        if (this.glId != 0)
        {
            GL15.glDeleteBuffers(this.glId);
            this.glId = 0;
        }
    }
}
