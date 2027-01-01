package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 *
 * 移植自 com.rcclient.performance.CappedEffectRenderer。
 * 原版继承 EffectRenderer；这里改成继承 FuriahVisuals 自己的 FvEffectRenderer，
 * 这样粒子数量上限和 FuriahVisuals 的粒子特效（拖尾 / 击杀特效）可以同时生效。
 */

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import meowtils.furiahvisuals.hook.ParticleSwaps;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.world.World;

public class CappedEffectRenderer
extends ParticleSwaps.FvEffectRenderer {
    private static boolean fxLayersResolved;
    private static Field fxLayersField;
    private static Field particleTypesField;

    public CappedEffectRenderer(World worldIn, TextureManager rendererIn, EffectRenderer original) {
        super(worldIn, rendererIn);
        this.copyStateFrom(original);
    }

    private void copyStateFrom(EffectRenderer original) {
        if (original == null) {
            return;
        }
        try {
            Field f = CappedEffectRenderer.particleTypes();
            if (f == null) {
                return;
            }
            Object pt = f.get(original);
            if (pt != null) {
                f.set(this, pt);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static synchronized Field fxLayers() {
        if (fxLayersResolved) {
            return fxLayersField;
        }
        fxLayersResolved = true;
        Field f = null;
        try {
            f = EffectRenderer.class.getDeclaredField("fxLayers");
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        if (f == null) {
            try {
                f = EffectRenderer.class.getDeclaredField("field_78876_b");
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        if (f == null) {
            for (Field candidate : EffectRenderer.class.getDeclaredFields()) {
                Class<?> type = candidate.getType();
                if (!type.isArray() || type.getComponentType() != List[].class) continue;
                f = candidate;
                break;
            }
        }
        if (f != null) {
            try {
                f.setAccessible(true);
            }
            catch (Throwable ignored) {
                f = null;
            }
        }
        fxLayersField = f;
        return f;
    }

    private static synchronized Field particleTypes() {
        if (particleTypesField != null) {
            return particleTypesField;
        }
        Field f = null;
        try {
            f = EffectRenderer.class.getDeclaredField("particleTypes");
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        if (f == null) {
            try {
                f = EffectRenderer.class.getDeclaredField("field_178932_g");
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        if (f == null) {
            for (Field candidate : EffectRenderer.class.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(candidate.getType())) continue;
                f = candidate;
                break;
            }
        }
        if (f != null) {
            try {
                f.setAccessible(true);
            }
            catch (Throwable ignored) {
                f = null;
            }
        }
        particleTypesField = f;
        return f;
    }

    public void addEffect(EntityFX effect) {
        int count;
        if (RcParticles.isSuppressed()) {
            return;
        }
        if (effect == null) {
            return;
        }
        if (RcOptions.perfEnabled && RcOptions.perfParticleCap > 0 && (count = this.getCurrentCount()) >= RcOptions.perfParticleCap) {
            return;
        }
        super.addEffect(effect);
    }

    private int getCurrentCount() {
        Field field = CappedEffectRenderer.fxLayers();
        if (field == null) {
            return 0;
        }
        try {
            Object value = field.get(this);
            if (!(value instanceof List[][])) {
                return 0;
            }
            List[][] layers = (List[][])value;
            int count = 0;
            for (List[] row : layers) {
                if (row == null) continue;
                for (List list : row) {
                    if (list == null) continue;
                    count += list.size();
                }
            }
            return count;
        }
        catch (Throwable t) {
            return 0;
        }
    }
}
