package poorcatgirl.command.commands;

import poorcatgirl.command.Command;
import poorcatgirl.music.MusicMod;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * .music / .yun 网易云播放器入口。
 * 不带参数开界面；带参数当搜索词；pause/play/next/prev/stop/logout/3d/set 是子命令。
 */
public class MusicCommand2 extends Command {
    public MusicCommand2() {
        super(new ArrayList<>(Arrays.asList("music", "yun", "netease")));
    }

    @Override
    public void runCommand(ArrayList<String> args) {
        StringBuilder text = new StringBuilder(".music");
        for (int i = 1; i < args.size(); i++) {
            text.append(' ').append(args.get(i));
        }
        MusicMod.onChat(Minecraft.getMinecraft(), text.toString());
    }
}
