package meowtils.furiahvisuals.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import meowtils.furiahvisuals.gui.GuiCheck;
import meowtils.furiahvisuals.gui.GuiColors;
import meowtils.furiahvisuals.gui.UiProbe;
import meowtils.furiahvisuals.module.Module;
import meowtils.furiahvisuals.module.watermark.IslandCheck;
import meowtils.furiahvisuals.module.weapons.WeaponsModule;
import meowtils.furiahvisuals.setting.BooleanSetting;
import meowtils.furiahvisuals.setting.Setting;
import meowtils.furiahvisuals.zh.Zh;
import net.minecraft.client.Minecraft;
import poorcatgirl.fv.host.handler.command.ClientCommand;

final class FuriahCommand extends ClientCommand {
    public String getName() {
        return "furiah";
    }

    String getCommandUsage() {
        return "/furiah [movehud | dummy [remove|jump|run|kill [crit]] | weapon [reload|play <clip>] | gui [check|overlay|colors]]";
    }

    public List<String> getAliases() {
        return Collections.singletonList("furiahsvisuals");
    }

    public void process(String[] args) {
        if (FuriahsVisuals.instance != null && FuriahsVisuals.instance.isRunning()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (args.length == 0) {
                FuriahsVisuals.instance.openMenuNextTick();
            } else if (!"movehud".equalsIgnoreCase(args[0]) && !"hud".equalsIgnoreCase(args[0])) {
                if ("gui".equalsIgnoreCase(args[0])) {
                    String what = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
                    if (what.equals("check") && args.length > 2 && args[2].equalsIgnoreCase("island")) {
                        if (!IslandCheck.start("the menu was not checked", 0)) {
                            FuriahsVisuals.chat("The island's check needs a world and the WaterMark on.");
                        }
                    } else if (what.equals("check")) {
                        GuiCheck.request();
                    } else if (what.equals("overlay")) {
                        UiProbe.overlay = !UiProbe.overlay;
                        FuriahsVisuals.chat(
                            UiProbe.overlay ? "GUI overlay on: the menu outlines every control and text, overlapping ones in red." : "GUI overlay off."
                        );
                    } else if (!what.equals("colors") && !what.equals("colours")) {
                        FuriahsVisuals.chat("Usage: /furiah gui check [island] | overlay | colors");
                    } else {
                        GuiColors.request();
                    }
                } else if ("weapon".equalsIgnoreCase(args[0]) || "weapons".equalsIgnoreCase(args[0])) {
                    Module m = FuriahsVisuals.instance.getModules().get("weapons");
                    if (m instanceof WeaponsModule) {
                        FuriahsVisuals.chat(((WeaponsModule)m).command(Arrays.copyOfRange(args, 1, args.length)));
                    }
                } else if (!"dummy".equalsIgnoreCase(args[0])) {
                    FuriahsVisuals.chat(Zh.text("Usage: ") + this.getCommandUsage());
                } else {
                    String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
                    if (action.isEmpty() || action.equals("spawn")) {
                        TestDummy.spawn(mc);
                    } else if (action.equals("remove")) {
                        TestDummy.remove(mc, true);
                    } else if (action.equals("run")) {
                        if (TestDummy.runAround(mc, Long.MAX_VALUE, true)) {
                            FuriahsVisuals.chat(
                                "The test dummy runs circles around you (sprinting, jumping now and then) to try Trails with All players, team colors, Fair play and Calm in combat; §f/furiah dummy remove§7 stops it."
                            );
                        }
                    } else if (action.equals("kill")) {
                        boolean crit = args.length > 2 && "crit".equalsIgnoreCase(args[2]);
                        if (!mc.isSingleplayer()) {
                            FuriahsVisuals.chat("The test dummy only works in singleplayer (the menu's Test kill plays on a copy of you).");
                        } else if (TestDummy.isDead()) {
                            FuriahsVisuals.chat("The test dummy is already dead; it comes back in a moment.");
                        } else if (!FuriahsVisuals.instance.getKillEffects().isEnabled()) {
                            FuriahsVisuals.chat("Kill Effects is switched off.");
                        } else {
                            FuriahsVisuals.instance.getKillEffects().testKill(mc, crit);
                        }
                    } else if (action.equals("jump")) {
                        BooleanSetting jumps = dummyJumpSetting();
                        boolean on = !TestDummy.isJumping();
                        if (jumps != null) {
                            jumps.set(on);
                        } else {
                            TestDummy.setJumping(on);
                        }

                        FuriahsVisuals.chat(on ? "The test dummy now jumps every 2 seconds." : "The test dummy stopped jumping.");
                    } else {
                        FuriahsVisuals.chat(Zh.text("Usage: ") + this.getCommandUsage());
                    }
                }
            } else {
                if (mc.theWorld != null) {
                    FuriahsVisuals.instance.openMoveHudNextTick();
                }
            }
        } else {
            FuriahsVisuals.chat("Switch the Furiah's Visuals module on in Meowtils first.");
        }
    }

    private static BooleanSetting dummyJumpSetting() {
        Module m = FuriahsVisuals.instance.getModules().get("landing_impact");
        if (m == null) {
            return null;
        } else {
            for (Setting s : m.getSettings()) {
                if (s instanceof BooleanSetting && s.getId().equals("dummyJumps")) {
                    return (BooleanSetting)s;
                }
            }

            return null;
        }
    }
}
