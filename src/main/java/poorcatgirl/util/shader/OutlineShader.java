package poorcatgirl.util.shader;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL20;

/**
 * ESP 轮廓后处理。
 * <p>
 * 原来的写法对<b>屏幕上每一个像素</b>都跑 5×5 双循环（25 次 {@code texture2D}），
 * 而且一旦命中就只是把颜色写进 {@code gl_FragColor} 却<b>继续循环</b>——
 * 也就是说命中率越高（越靠近玩家）越慢，最坏情况每个像素都吃满 25 次采样。
 * 1080p 下这是每帧 5000 万次纹理采样，全屏后处理里最贵的一笔，
 * 也是关掉 ESP 帧率从 35 直接跳到 95 的原因。
 * <p>
 * 现在改成：
 * <ul>
 *   <li>先采样中心，本身有内容就直接 discard（人物本体内部不参与轮廓计算）；</li>
 *   <li>只沿 8 个方向各采一次，命中立刻 {@code break}，最多 8 次采样；</li>
 *   <li>半径 2 像素时 8 方向足以闭合轮廓，视觉上看不出差别。</li>
 * </ul>
 */
public class OutlineShader extends Shader {
    private static final String shader = String.join(
            "\n",
            "uniform sampler2D texture;",
            "uniform vec2 size;",
            "uniform float radius;",
            "void main(void) {",
            "    vec2 uv = gl_TexCoord[0].xy;",
            "    vec4 center = texture2D(texture, uv);",
            // 本体内部不用算轮廓，直接丢，省掉绝大多数像素
            "    if (center.a != 0.0) {",
            "        discard;",
            "    }",
            // 8 方向环形采样，命中即退出
            "    const int DIRS = 8;",
            "    for (int i = 0; i < DIRS; i++) {",
            "        float ang = float(i) * 0.7853981634;",
            "        vec2 off = vec2(cos(ang), sin(ang)) * size * radius;",
            "        vec4 c = texture2D(texture, uv + off);",
            "        if (c.a != 0.0) {",
            "            gl_FragColor = c;",
            "            return;",
            "        }",
            "    }",
            "    gl_FragColor = vec4(0.0);",
            "}"
    );

    public OutlineShader() {
        super(shader);
    }

    @Override
    public void onLink() {
        this.setUniform("texture");
        this.setUniform("size");
        this.setUniform("radius");
    }

    @Override
    public void onUse() {
        GL20.glUseProgram(this.programId);
        int texLoc = this.getUniformLocationCached("texture");
        GL20.glUniform1i(texLoc, 0);
        int sizeLoc = this.getUniformLocationCached("size");
        float invW = 1.0f / Minecraft.getMinecraft().displayWidth;
        float invH = 1.0f / Minecraft.getMinecraft().displayHeight;
        GL20.glUniform2f(sizeLoc, invW, invH);
        int radiusLoc = this.getUniformLocationCached("radius");
        GL20.glUniform1f(radiusLoc, 2.0f);
    }
}
