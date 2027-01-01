package poorcatgirl.command.commands;

import poorcatgirl.Poorcatgirl;
import poorcatgirl.command.Command;
import poorcatgirl.util.ChatUtil;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/**
 * 读取准星所指方块的注册名，方便填进连点的方块黑/白名单。
 */
public class BlockIdCommand extends Command {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public BlockIdCommand() {
        super(new ArrayList<>(Arrays.asList("blockid", "bid", "whatblock")));
    }

    @Override
    public void runCommand(ArrayList<String> args) {
        if (mc.theWorld == null || mc.thePlayer == null) {
            ChatUtil.sendFormatted(String.format("%s&c只在游戏内可用&r", Poorcatgirl.clientName));
            return;
        }
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop == null || mop.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            ChatUtil.sendFormatted(String.format("%s&c准星没对着方块&r", Poorcatgirl.clientName));
            return;
        }
        BlockPos pos = mop.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        Object name = Block.blockRegistry.getNameForObject(block);
        if (name == null) {
            ChatUtil.sendFormatted(String.format("%s&c这个方块没有注册名&r", Poorcatgirl.clientName));
            return;
        }
        String id = name.toString().toLowerCase(Locale.ROOT);
        String shortId = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
        ChatUtil.sendFormatted(String.format("%s方块&r: &b%s&r", Poorcatgirl.clientName, id));
        ChatUtil.sendFormatted(String.format("&7填列表时写 &f%s&7 就行&r", shortId));
    }
}
