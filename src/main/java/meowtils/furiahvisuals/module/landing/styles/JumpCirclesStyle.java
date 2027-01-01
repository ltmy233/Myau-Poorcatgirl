package meowtils.furiahvisuals.module.landing.styles;

import meowtils.furiahvisuals.fx.FxFrame;
import meowtils.furiahvisuals.fx.Ground;
import meowtils.furiahvisuals.fx.Neon;
import meowtils.furiahvisuals.module.landing.LandingFx;
import meowtils.furiahvisuals.module.landing.LandingImpactModule;
import meowtils.furiahvisuals.module.landing.LandingStyle;
import meowtils.furiahvisuals.module.landing.LandingStyleBase;
import meowtils.furiahvisuals.render.Easing;
import meowtils.furiahvisuals.render.RenderState;
import meowtils.furiahvisuals.render.Textures;
import meowtils.furiahvisuals.render.Vfx;
import meowtils.furiahvisuals.setting.ColorSetting;
import meowtils.furiahvisuals.setting.Displayable;
import meowtils.furiahvisuals.setting.ModeSetting;
import meowtils.furiahvisuals.setting.SliderSetting;

public final class JumpCirclesStyle extends LandingStyleBase {
    private static final int SEGMENTS = 96;
    private static final int DASHES = 26;
    public final SliderSetting rings = this.setting(new SliderSetting("circles.rings", "Rings", "How many rings, 80 ms apart.", 1.0, 3.0, 2.0, 1.0));
    public final SliderSetting radius = this.setting(
        new SliderSetting("circles.radius", "Radius", "How far the rings reach.", 0.5, 3.0, 1.5, 0.05).unit(" blocks")
    );
    public final SliderSetting thickness = this.setting(
        new SliderSetting("circles.thickness", "Thickness", "Width of the rings.", 0.5, 2.0, 1.0, 0.05).unit("x")
    );
    public final ModeSetting<JumpCirclesStyle.Line> line = this.setting(
        new ModeSetting<>("circles.line", "Line", "How the rings are drawn.", JumpCirclesStyle.Line.class, JumpCirclesStyle.Line.SOLID)
    );
    private int offset;

    public JumpCirclesStyle(LandingImpactModule module) {
        super(module, LandingStyle.JUMP_CIRCLES, 1.2F, 1.6F, new ColorSetting("circles.color", "Color", "Ring glow (gradient: around each ring).", -5215233));
    }

    @Override
    public void render(LandingFx fx, FxFrame f) {
        float p = fx.progress();
        float fadeAll = 1.0F - Easing.smoothstep(0.5F, 1.0F, p);
        int n = this.rings.getInt();
        double maxR = this.radius.get() * (double)fx.size;
        float th = this.thickness.getFloat();
        float stagger = 0.08F / fx.style.baseSeconds();
        RenderState.decal(true);
        this.offset = 0;

        for (int k = 0; k < n; k++) {
            float q = Easing.clamp01((p - (float)k * stagger) / 0.55F);
            if (!(q <= 0.0F)) {
                double r = Math.max(0.04, maxR * (double)Easing.outQuint(q) * (1.0 - 0.12 * (double)k));
                float a = fx.alpha() * fadeAll * Easing.smoothstep(0.0F, 0.05F, q) * (1.0F - 0.18F * (float)k);
                if (!(a <= 0.003F)) {
                    float shift = (float)k * 0.21F;
                    if (k == 0) {
                        RenderState.translucent(false);
                        Ground.disc(f, fx.ground, Textures.RADIAL_FILL, fx.x(), fx.z(), r, 0.0, alpha(this.color.getColor(0.5F), 0.3F * a), 4, 32);
                        RenderState.additive();
                    }

                    double w = 0.115 * (double)th * Math.sqrt((double)fx.size);
                    switch ((JumpCirclesStyle.Line)this.line.get()) {
                        case DASHED:
                            for (int d = 0; d < 26; d++) {
                                double a0 = (Math.PI * 2) * (double)d / 26.0 + (double)p * 0.4;
                                double span = 0.14016336454477538;
                                int c = alpha(this.color.getColor(loop((float)d / 26.0F + shift)), a);

                                for (int i = 0; i <= 4; i++) {
                                    double ang = a0 + span * (double)i / 4.0;
                                    Vfx.X[this.offset + i] = fx.x() + Math.cos(ang) * r;
                                    Vfx.Z[this.offset + i] = fx.z() + Math.sin(ang) * r;
                                    Vfx.W[this.offset + i] = (float)w;
                                    Vfx.C[this.offset + i] = c;
                                }

                                Ground.toRender(f, fx.ground, this.offset, 5);
                                Neon.addFlat(this.offset, 5);
                                this.offset += 5;
                            }
                            break;
                        case DOUBLE:
                            this.ring(fx, f, r, w * 0.8, a, shift);
                            this.ring(fx, f, r * 0.84, w * 0.6, a * 0.75F, shift + 0.3F);
                            break;
                        default:
                            this.ring(fx, f, r, w, a, shift);
                    }
                }
            }
        }

        Neon.flush();
        RenderState.decal(false);
    }

    private void ring(LandingFx fx, FxFrame f, double r, double w, float a, float shift) {
        int count = Ground.ringPoints(f, fx.ground, this.offset, fx.x(), fx.z(), r, w, 96, this.color, 0, a, shift);
        Neon.addFlat(this.offset, count);
        this.offset += count;
    }

    public static enum Line implements Displayable {
        SOLID("Solid", "One unbroken ring"),
        DASHED("Dashed", "A ring of dashes"),
        DOUBLE("Double", "Two rings side by side");

        private final String displayName;
        private final String description;

        private Line(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        @Override
        public String displayName() {
            return this.displayName;
        }

        @Override
        public String description() {
            return this.description;
        }
    }
}
