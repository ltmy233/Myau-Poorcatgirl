package poorcatgirl.module.modules;

import poorcatgirl.event.EventTarget;
import poorcatgirl.event.types.EventType;
import poorcatgirl.events.TickEvent;
import poorcatgirl.mixin.IAccessorMinecraft;
import poorcatgirl.module.Module;
import poorcatgirl.property.properties.BooleanProperty;
import poorcatgirl.property.properties.IntProperty;
import poorcatgirl.property.properties.ModeProperty;
import poorcatgirl.property.properties.TextProperty;
import poorcatgirl.util.BlockUtil;
import poorcatgirl.util.ItemUtil;
import poorcatgirl.util.RandomUtil;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 右键连点。按住右键时按设定 CPS 反复触发"使用物品"，
 * 并可以按方块决定哪些方块不连点（黑名单）或只给哪些方块连点（白名单）。
 */
public class RightClicker extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final String MINECRAFT_PREFIX = "minecraft:";

    private long clickDelay = 0L;
    private int cachedFilterHash = Integer.MIN_VALUE;
    private List<String> cachedFilter = new ArrayList<>();

    public final IntProperty minCPS = new IntProperty("min-cps", 6, 1, 20);
    public final IntProperty maxCPS = new IntProperty("max-cps", 10, 1, 20);
    public final ModeProperty blockMode = new ModeProperty(
            "block-mode", 0,
            new String[]{"ALL", "BLACKLIST", "WHITELIST"}
    );
    public final TextProperty blockList = new TextProperty(
            "block-list", "", () -> this.blockMode.getValue() != 0
    );
    public final BooleanProperty skipInteractable = new BooleanProperty("skip-interactable", true);
    public final BooleanProperty skipWhileUsing = new BooleanProperty("skip-while-using", true);
    public final BooleanProperty blocksOnly = new BooleanProperty("blocks-only", false);

    public RightClicker() {
        super("RightClicker", false);
    }

    private long getNextClickDelay() {
        return 1000L / RandomUtil.nextLong(this.minCPS.getValue(), this.maxCPS.getValue());
    }

    /** "minecraft:chest" 和 "CHEST" 都归一成 "chest"。 */
    private static String normalizeBlockName(String name) {
        String value = name.trim().toLowerCase(Locale.ROOT);
        if (value.startsWith(MINECRAFT_PREFIX)) {
            value = value.substring(MINECRAFT_PREFIX.length());
        }
        return value;
    }

    /** 解析方块列表；文本没变就复用上次的结果。 */
    private List<String> getFilter() {
        String raw = this.blockList.getValue();
        int hash = raw == null ? 0 : raw.toLowerCase(Locale.ROOT).hashCode();
        if (hash != this.cachedFilterHash) {
            this.cachedFilterHash = hash;
            List<String> parsed = new ArrayList<>();
            if (raw != null) {
                for (String entry : raw.split(",")) {
                    String normalized = normalizeBlockName(entry);
                    if (!normalized.isEmpty() && !parsed.contains(normalized)) {
                        parsed.add(normalized);
                    }
                }
            }
            this.cachedFilter = parsed;
        }
        return this.cachedFilter;
    }

    /** 手上拿着能放下去的方块（不含箱子、门这类交互方块）。 */
    private boolean isHoldingPlaceableBlock() {
        return ItemUtil.isBlock(mc.thePlayer.getHeldItem());
    }

    private String getLookingAtBlockName() {
        if (mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != MovingObjectType.BLOCK) {
            return null;
        }
        BlockPos pos = mc.objectMouseOver.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        Object name = Block.blockRegistry.getNameForObject(block);
        return name == null ? null : normalizeBlockName(name.toString());
    }

    /** 准星方块的中文显示名，用来匹配列表里填的中文（比如「黑曜石」）。 */
    private String getLookingAtBlockDisplayName() {
        if (mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != MovingObjectType.BLOCK) {
            return null;
        }
        BlockPos pos = mc.objectMouseOver.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        try {
            return block.getLocalizedName().trim().toLowerCase(Locale.ROOT);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 这个 tick 要不要按模块的 CPS 连点。
     * false 表示完全不碰 rightClickDelayTimer，交回原版处理。
     */
    private boolean shouldClick() {
        if (this.blocksOnly.getValue() && !this.isHoldingPlaceableBlock()) {
            // 仅手持方块：拿剑、镐、食物时不连点，省得误触。
            return false;
        }
        String blockName = this.getLookingAtBlockName();
        if (blockName == null) {
            // 没对着方块（空气、实体）：吃东西、拉弓、扔珍珠都按普通连点走。
            return true;
        }
        if (this.skipInteractable.getValue() && BlockUtil.isInteractable(mc.objectMouseOver.getBlockPos())) {
            // 箱子、门、按钮这类方块反复连点会变成乱开关，交回原版。
            return false;
        }
        if (this.blockMode.getValue() == 0) {
            return true;
        }
        List<String> filter = this.getFilter();
        String displayName = this.getLookingAtBlockDisplayName();
        boolean listed = filter.contains(blockName)
                || (displayName != null && filter.contains(displayName));
        // 黑名单：列表内不连点；白名单：只有列表内连点。
        return this.blockMode.getValue() == 1 ? !listed : listed;
    }

    /**
     * 是否正在接管使用键。FastPlace 也改 rightClickDelayTimer，
     * 两个同时开会互相顶掉，那边遇到 true 就让行。
     */
    public boolean ownsRightClick() {
        return this.isEnabled()
                && mc.currentScreen == null
                && mc.gameSettings.keyBindUseItem.isKeyDown();
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() != EventType.PRE) {
            return;
        }
        if (this.clickDelay > 0L) {
            this.clickDelay -= 50L;
        }
        if (!this.isEnabled() || mc.currentScreen != null || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (!mc.gameSettings.keyBindUseItem.isKeyDown()) {
            return;
        }
        if (this.skipWhileUsing.getValue() && mc.thePlayer.isUsingItem()) {
            // 正在吃东西/拉弓：原版自己会处理，别打断。
            return;
        }
        if (!this.shouldClick()) {
            return;
        }
        IAccessorMinecraft accessor = (IAccessorMinecraft) mc;
        if (this.clickDelay <= 0L) {
            this.clickDelay = this.clickDelay + this.getNextClickDelay();
            accessor.callRightClickMouse();
        }
        // 抵消 runTick 开头的自减，挡掉原版按住自动重复的那一次，避免 CPS 超标。
        if (accessor.getRightClickDelayTimer() <= 1) {
            accessor.setRightClickDelayTimer(2);
        }
    }

    @Override
    public void onEnabled() {
        this.clickDelay = 0L;
    }

    @Override
    public void verifyValue(String mode) {
        if (this.minCPS.getName().equals(mode)) {
            if (this.minCPS.getValue() > this.maxCPS.getValue()) {
                this.maxCPS.setValue(this.minCPS.getValue());
            }
        } else if (this.maxCPS.getName().equals(mode)) {
            if (this.minCPS.getValue() > this.maxCPS.getValue()) {
                this.minCPS.setValue(this.maxCPS.getValue());
            }
        }
    }

    @Override
    public String[] getSuffix() {
        return new String[]{
                this.minCPS.getValue().equals(this.maxCPS.getValue())
                        ? this.minCPS.getValue().toString()
                        : String.format("%d-%d", this.minCPS.getValue(), this.maxCPS.getValue())
        };
    }
}
