package elgatopro300.irlcal.core.gpu;

import org.lwjgl.opengl.GL33C;

import java.util.ArrayDeque;

/** {@link GpuTimer} with OpenGL's elapsed time queries. */
public final class GlTimer implements GpuTimer
{
    private static final int LIMIT = 4096;

    private final ArrayDeque<Integer> free = new ArrayDeque<>();
    private int allocated;

    private static int current()
    {
        return GL33C.glGetQueryi(GL33C.GL_TIME_ELAPSED, GL33C.GL_CURRENT_QUERY);
    }

    /**
     * Minecraft's own timer (F3 GPU usage, debug recorder) may own the query target
     * for the whole frame: starting another one is an error, and ending it would
     * break Minecraft's.
     */
    @Override
    public int begin()
    {
        if (current() != 0)
        {
            return BUSY;
        }

        Integer query = this.free.pollFirst();

        if (query == null)
        {
            if (this.allocated >= LIMIT)
            {
                return FULL;
            }

            this.allocated += 1;
            query = GL33C.glGenQueries();
        }

        GL33C.glBeginQuery(GL33C.GL_TIME_ELAPSED, query);

        if (current() != query)
        {
            this.free.addLast(query);

            return FULL;
        }

        return query;
    }

    @Override
    public boolean end(int id)
    {
        if (current() != id)
        {
            this.discard(id);

            return false;
        }

        GL33C.glEndQuery(GL33C.GL_TIME_ELAPSED);

        return true;
    }

    @Override
    public long poll(int id)
    {
        if (GL33C.glGetQueryObjecti(id, GL33C.GL_QUERY_RESULT_AVAILABLE) == 0)
        {
            return PENDING;
        }

        this.free.addLast(id);

        return GL33C.glGetQueryObjecti64(id, GL33C.GL_QUERY_RESULT);
    }

    @Override
    public void discard(int id)
    {
        GL33C.glDeleteQueries(id);
        this.allocated -= 1;
    }
}
