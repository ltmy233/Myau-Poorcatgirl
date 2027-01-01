package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.util.ResourceLocation
 *  org.lwjgl.opengl.GL20
 */

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;
import meowtils.furiahvisuals.core.FuriahsVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL20;

public final class GlShader {
    private final int programId;
    private final boolean errored;
    private final Map<String, Integer> uniformCache = new HashMap<String, Integer>();
    private final String name;

    private GlShader(String name, int programId, boolean errored) {
        this.name = name;
        this.programId = programId;
        this.errored = errored;
    }

    public boolean isErrored() {
        return this.errored;
    }

    public void bind() {
        if (this.errored) {
            return;
        }
        GL20.glUseProgram((int)this.programId);
    }

    public void unbind() {
        GL20.glUseProgram((int)0);
    }

    public void delete() {
        if (this.programId > 0) {
            GL20.glDeleteProgram((int)this.programId);
        }
    }

    private int location(String uniform) {
        if (this.errored || this.programId <= 0) {
            return -1;
        }
        Integer cached = this.uniformCache.get(uniform);
        if (cached != null) {
            return cached;
        }
        int loc = GL20.glGetUniformLocation((int)this.programId, (CharSequence)uniform);
        this.uniformCache.put(uniform, loc);
        return loc;
    }

    public void set1f(String uniform, float v) {
        int l = this.location(uniform);
        if (l >= 0) {
            GL20.glUniform1f((int)l, (float)v);
        }
    }

    public void set1i(String uniform, int v) {
        int l = this.location(uniform);
        if (l >= 0) {
            GL20.glUniform1i((int)l, (int)v);
        }
    }

    public void set2f(String uniform, float x, float y) {
        int l = this.location(uniform);
        if (l >= 0) {
            GL20.glUniform2f((int)l, (float)x, (float)y);
        }
    }

    public void set3f(String uniform, float x, float y, float z) {
        int l = this.location(uniform);
        if (l >= 0) {
            GL20.glUniform3f((int)l, (float)x, (float)y, (float)z);
        }
    }

    public void setMat4(String uniform, FloatBuffer mat) {
        int l = this.location(uniform);
        if (l >= 0) {
            mat.position(0);
            GL20.glUniformMatrix4((int)l, (boolean)false, (FloatBuffer)mat);
        }
    }

    public static GlShader load(String shaderName) {
        String vert = GlShader.read("shaders/" + shaderName + ".vert");
        String frag = GlShader.read("shaders/" + shaderName + ".frag");
        if (vert == null || frag == null) {
            FuriahsVisuals.LOG.error("RC Client: blur shader '" + shaderName + "' missing from jar resources");
            return new GlShader(shaderName, -1, true);
        }
        int vs = GL20.glCreateShader((int)35633);
        GL20.glShaderSource((int)vs, (CharSequence)vert);
        GL20.glCompileShader((int)vs);
        if (GL20.glGetShaderi((int)vs, (int)35713) == 0) {
            FuriahsVisuals.LOG.error("RC Client: " + shaderName + ".vert compile failed: " + GL20.glGetShaderInfoLog((int)vs, (int)4000));
            GL20.glDeleteShader((int)vs);
            return new GlShader(shaderName, -1, true);
        }
        int fs = GL20.glCreateShader((int)35632);
        GL20.glShaderSource((int)fs, (CharSequence)frag);
        GL20.glCompileShader((int)fs);
        if (GL20.glGetShaderi((int)fs, (int)35713) == 0) {
            FuriahsVisuals.LOG.error("RC Client: " + shaderName + ".frag compile failed: " + GL20.glGetShaderInfoLog((int)fs, (int)4000));
            GL20.glDeleteShader((int)vs);
            GL20.glDeleteShader((int)fs);
            return new GlShader(shaderName, -1, true);
        }
        int program = GL20.glCreateProgram();
        GL20.glAttachShader((int)program, (int)vs);
        GL20.glAttachShader((int)program, (int)fs);
        GL20.glLinkProgram((int)program);
        GL20.glDeleteShader((int)vs);
        GL20.glDeleteShader((int)fs);
        if (GL20.glGetProgrami((int)program, (int)35714) == 0) {
            FuriahsVisuals.LOG.error("RC Client: " + shaderName + " link failed: " + GL20.glGetProgramInfoLog((int)program, (int)4000));
            GL20.glDeleteProgram((int)program);
            return new GlShader(shaderName, -1, true);
        }
        return new GlShader(shaderName, program, false);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static String read(String path) {
        try {
            String string;
            ResourceLocation rl = new ResourceLocation("furiahsvisuals", path);
            InputStream is = Minecraft.getMinecraft().getResourceManager().getResource(rl).getInputStream();
            try {
                int n;
                InputStreamReader reader = new InputStreamReader(is, "UTF-8");
                StringBuilder sb = new StringBuilder(4096);
                char[] buf = new char[2048];
                while ((n = reader.read(buf)) > 0) {
                    sb.append(buf, 0, n);
                }
                string = sb.toString();
            }
            catch (Throwable throwable) {
                try {
                    is.close();
                    throw throwable;
                }
                catch (Throwable t) {
                    FuriahsVisuals.LOG.error("RC Client: could not read shader " + path + ": " + t);
                    return null;
                }
            }
            try {
                is.close();
            } catch (Throwable ignored) {
            }
            return string;
        } catch (Throwable t) {
            FuriahsVisuals.LOG.error("RC Client: could not open shader " + path + ": " + t);
            return null;
        }
    }
}

