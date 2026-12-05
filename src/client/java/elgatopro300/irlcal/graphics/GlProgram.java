package elgatopro300.irlcal.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Compiles and links raw OpenGL programs outside Minecraft's shader system, and
 * loads GLSL sources bundled on the classpath. Shared by {@link GlDraw} and the
 * screen passes.
 */
public final class GlProgram
{
    private GlProgram()
    {}

    /**
     * Compiles and links a vertex + fragment program; {@code label} names it in
     * the thrown error when the driver rejects it.
     */
    public static int compile(String vertSrc, String fragSrc, String label)
    {
        int vert = compileShader(GL20.GL_VERTEX_SHADER, vertSrc, label);
        int frag;

        try
        {
            frag = compileShader(GL20.GL_FRAGMENT_SHADER, fragSrc, label);
        }
        catch (IllegalStateException e)
        {
            GL20.glDeleteShader(vert);
            throw e;
        }

        int prog = GL20.glCreateProgram();

        GL20.glAttachShader(prog, vert);
        GL20.glAttachShader(prog, frag);
        GL20.glLinkProgram(prog);
        GL20.glDeleteShader(vert);
        GL20.glDeleteShader(frag);

        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
        {
            String log = GL20.glGetProgramInfoLog(prog);

            GL20.glDeleteProgram(prog);
            throw new IllegalStateException(label + " shader link failed: " + log);
        }

        return prog;
    }

    /**
     * Reads a UTF-8 text resource from the classpath, e.g.
     * {@code /assets/cal/shaders/flare/flare.fsh}.
     */
    public static String readResource(String path)
    {
        try (InputStream in = GlProgram.class.getResourceAsStream(path))
        {
            if (in == null)
            {
                throw new IllegalStateException("Missing shader resource: " + path);
            }

            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Cannot read shader resource: " + path, e);
        }
    }

    private static int compileShader(int type, String src, String label)
    {
        int shader = GL20.glCreateShader(type);

        GL20.glShaderSource(shader, src);
        GL20.glCompileShader(shader);

        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE)
        {
            String log = GL20.glGetShaderInfoLog(shader);

            GL20.glDeleteShader(shader);
            throw new IllegalStateException(label + " shader compile failed: " + log);
        }

        return shader;
    }
}
