package meowtils.furiahvisuals.module.targetaura.effects;

import meowtils.furiahvisuals.module.targetaura.AuraEffect;
import meowtils.furiahvisuals.module.targetaura.EffectContext;
import meowtils.furiahvisuals.module.targetaura.EffectType;
import meowtils.furiahvisuals.module.targetaura.TargetAuraModule;
import meowtils.furiahvisuals.render.Easing;
import meowtils.furiahvisuals.render.RenderState;
import meowtils.furiahvisuals.render.Textures;
import meowtils.furiahvisuals.render.Vfx;
import meowtils.furiahvisuals.setting.ColorSetting;
import meowtils.furiahvisuals.setting.SliderSetting;

public final class PulseWaveEffect extends AuraEffect {
    public final SliderSetting interval = this.setting(new SliderSetting("pulse.interval", "Interval", "Time between waves.", 0.3, 3.0, 1.0, 0.05).unit("s"));
    public final SliderSetting thickness = this.setting(new SliderSetting("pulse.thickness", "Thickness", "Width of each wave.", 0.5, 2.0, 1.0, 0.05).unit("x"));

    public PulseWaveEffect(TargetAuraModule module) {
        super(module, EffectType.PULSE_WAVE, "pulse", new ColorSetting("pulse.color", "Color", "Wave color (gradient: young to old wave).", -13176371));
    }

    @Override
    public void render(EffectContext c) {
        float sz = this.size(c);
        float a = this.intensity(c) * c.groundAlpha;
        if (!(a <= 0.003F)) {
            float spd = this.speed();
            float thick = this.thickness.getFloat();
            double every = this.interval.get();
            double duration = 1.35 / (double)spd;
            double maxRadius = 2.3 * (double)sz;
            double x = c.x;
            double y = c.groundY + 0.015;
            double z = c.z;
            RenderState.decal(true);

            int newest;
            double age;
            for (int k = newest = (int)Math.floor(c.time / every); k >= 0 && !((age = c.time - (double)k * every) >= duration); k--) {
                float p = (float)(age / duration);
                double radius = Math.max(0.05, maxRadius * (double)Easing.outCubic(p));
                double width = (0.14 + 0.45 * (double)p) * (double)thick * (double)sz;
                float fade = (float)Math.pow((double)(1.0F - p), 1.3);
                int col = this.color(c, p);
                Vfx.flatBand(Textures.WAVE, x, y, z, Math.max(0.0, radius - width), radius, 0.0, Math.PI * 2, 128, alpha(col, 0.85F * fade * a));
            }

            for (int var32 = newest; var32 >= 0 && !((age = c.time - (double)var32 * every) >= duration); var32--) {
                float p = (float)(age / duration);
                double radius = Math.max(0.05, maxRadius * (double)Easing.outCubic(p));
                float fade = (float)Math.pow((double)(1.0F - p), 1.3);
                Vfx.flatRing(Textures.LINE_CORE, x, y, z, radius, 0.032 * (double)sz * (double)thick, 128, core(this.color(c, p), 0.85F * fade * a));
            }

            float flash = (float)Math.exp(-(c.time - (double)newest * every) * 5.0);
            Vfx.flatSprite(Textures.GLOW, x, y, z, 0.6 * (double)sz * (1.0 + 0.35 * (double)flash), 0.0, alpha(this.color(c, 0.0F), (0.25F + 0.5F * flash) * a));
            Vfx.flatRing(Textures.LINE_GLOW, x, y, z, 0.42 * (double)sz, 0.16 * (double)sz, 96, alpha(this.color(c, 0.0F), (0.2F + 0.3F * flash) * a));
            Vfx.flatRing(Textures.LINE_CORE, x, y, z, 0.42 * (double)sz, 0.025 * (double)sz, 96, core(this.color(c, 0.0F), (0.35F + 0.45F * flash) * a));
            RenderState.decal(false);
        }
    }
}
