package meowtils.furiahvisuals.hook;

import java.lang.reflect.Field;
import meowtils.furiahvisuals.core.FuriahsVisuals;
import meowtils.furiahvisuals.module.misc.rc.RcHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.profiler.Profiler;
import poorcatgirl.fv.host.event.AttackEntityEvent;
import poorcatgirl.fv.host.event.ChatReceivedEvent;
import poorcatgirl.fv.host.event.ClientTickEvent;
import poorcatgirl.fv.host.event.KeyInputEvent;
import poorcatgirl.fv.host.event.ClientTickEvent.Phase;
import poorcatgirl.fv.host.event.api.EventTarget;

public final class Install {
    static final String[] PROFILER_HOOKS = new String[]{"beforeHand", "beforeHud", "lightmapStart", "lightmapEnd"};
    private static final Field PROFILER = Hooks.field(Minecraft.class, "mcProfiler", "mcProfiler");
    private static boolean installed;
    private static boolean pending;

    private Install() {
    }

    public static boolean installed() {
        return installed;
    }

    public static synchronized void install() {
        if (!installed) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.ingameGUI != null && mc.getRenderManager() != null && mc.effectRenderer != null && mc.mouseHelper != null && mc.getItemRenderer() != null) {
                pending = false;
                installed = true;
                Bridge.setActive(true);
                InputHooks.reset();
                step("resources", new Runnable() {
                    @Override
                    public void run() {
                        ResourceHooks.install();
                    }
                });
                step("profiler", new Runnable() {
                    @Override
                    public void run() {
                        FvProfiler f = Swap.upgrade(Minecraft.getMinecraft().mcProfiler, Profiler.class, FvProfiler.class);
                        if (f != null && Install.PROFILER != null) {
                            Swap.set(Install.PROFILER, Minecraft.getMinecraft(), f);
                            Hooks.on(Install.PROFILER_HOOKS);
                        } else {
                            FuriahsVisuals.LOG.warn("Hooks: the profiler could not be swapped; the profiler-driven frame hooks stay off (the Mixin ones still run)");
                        }
                    }
                });
                // 这些点由 Poorcatgirl 的 Mixin 直接驱动（MixinFuriahFrame / MixinFuriahHud /
                // MixinEntityRenderer），不依赖 profiler 能不能被替换，所以无条件登记。
                step("frame hooks", new Runnable() {
                    @Override
                    public void run() {
                        Hooks.on("beforeHand", "beforeHud", "afterHud", "lightmapStart", "lightmapEnd");
                    }
                });
                step("world", new Runnable() {
                    @Override
                    public void run() {
                        WorldHooks.sync(true);
                        ParticleSwaps.syncWorld(true);
                    }
                });
                step("HUD", new Runnable() {
                    @Override
                    public void run() {
                        HudHooks.install();
                    }
                });
                step("particles", new Runnable() {
                    @Override
                    public void run() {
                        ParticleSwaps.install();
                    }
                });
                step("rendering", new Runnable() {
                    @Override
                    public void run() {
                        RenderSwaps.install();
                    }
                });
                step("camera", new Runnable() {
                    @Override
                    public void run() {
                        CameraHooks.install();
                    }
                });
                step("skins", new Runnable() {
                    @Override
                    public void run() {
                        SkinSwap.install();
                    }
                });
                step("rc client", new Runnable() {
                    @Override
                    public void run() {
                        RcHooks.install();
                    }
                });
                FuriahsVisuals.LOG.info("Hooks in: {}", new Object[]{Hooks.INSTALLED});
            } else {
                pending = true;
            }
        }
    }

    public static synchronized void uninstall() {
        pending = false;
        if (installed) {
            installed = false;
            Bridge.setActive(false);
            step("rc client", new Runnable() {
                @Override
                public void run() {
                    RcHooks.uninstall();
                }
            });
            step("skins", new Runnable() {
                @Override
                public void run() {
                    SkinSwap.uninstall();
                }
            });
            step("camera", new Runnable() {
                @Override
                public void run() {
                    CameraHooks.uninstall();
                }
            });
            step("rendering", new Runnable() {
                @Override
                public void run() {
                    RenderSwaps.uninstall();
                }
            });
            step("particles", new Runnable() {
                @Override
                public void run() {
                    ParticleSwaps.uninstall();
                }
            });
            step("HUD", new Runnable() {
                @Override
                public void run() {
                    HudHooks.uninstall();
                }
            });
            step("world", new Runnable() {
                @Override
                public void run() {
                    WorldHooks.restoreWeather();
                    WorldHooks.restoreTemperature();
                    WorldHooks.sync(false);
                }
            });
            step("profiler", new Runnable() {
                @Override
                public void run() {
                    Minecraft mc = Minecraft.getMinecraft();
                    if (Swap.ours(mc.mcProfiler, FvProfiler.class) && Install.PROFILER != null) {
                        Swap.set(Install.PROFILER, mc, Swap.downgrade(mc.mcProfiler, Profiler.class));
                    }

                    Hooks.off(Install.PROFILER_HOOKS);
                }
            });
            step("resources", new Runnable() {
                @Override
                public void run() {
                    ResourceHooks.uninstall();
                }
            });
            Hooks.INSTALLED.clear();
        }
    }

    private static void step(String what, Runnable r) {
        try {
            r.run();
        } catch (Throwable var3) {
            FuriahsVisuals.LOG.error("Hooks: the {} step failed", new Object[]{what, var3});
        }
    }

    static void sync() {
        if (installed) {
            WorldHooks.sync(true);
            ParticleSwaps.syncWorld(true);
            SkinSwap.sync();
            InputHooks.checkScreen();
            HudHooks.syncScreen();
        }
    }

    public static final class Listener {
        @EventTarget
        public void onTick(ClientTickEvent event) {
            if (Install.pending) {
                Install.install();
            }

            if (Install.installed && event.getPhase() == Phase.POST) {
                ParticleSwaps.tickEnd();

                try {
                    Install.sync();
                    if (Bridge.active()) {
                        Bridge.events().onClientTick();
                    }
                } catch (Throwable var3) {
                    FuriahsVisuals.LOG.error("Hooks: the client tick threw", var3);
                }
            }
        }

        @EventTarget
        public void onAttack(AttackEntityEvent event) {
            if (Install.installed) {
                ParticleSwaps.attack();
                if (Bridge.active()) {
                    Bridge.events().onAttack(event.getPlayer(), event.getTarget());
                }
            }
        }

        @EventTarget
        public void onChat(ChatReceivedEvent event) {
            if (Install.installed && Bridge.active()) {
                Bridge.events().onChat(event.getComponent(), event.getType());
            }
        }

        @EventTarget
        public void onKey(KeyInputEvent event) {
            if (Install.installed) {
                InputHooks.keyInput();
            }
        }
    }
}
