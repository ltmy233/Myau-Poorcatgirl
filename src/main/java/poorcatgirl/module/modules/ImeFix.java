package poorcatgirl.module.modules;

import poorcatgirl.event.EventTarget;
import poorcatgirl.event.types.EventType;
import poorcatgirl.events.TickEvent;
import poorcatgirl.mixin.IAccessorGuiChat;
import poorcatgirl.module.Module;
import poorcatgirl.property.properties.BooleanProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiCommandBlock;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiEditSign;

/**
 * 中文输入法冲突。
 *
 * <p>游戏里（鼠标锁定、没有任何输入框）如果输入法停在中文状态，按键会被输入法截走：
 * WASD 变成选字、空格和数字键失灵。这个模块在游戏过程中把游戏窗口的键盘布局切成
 * 美式键盘，输入法完全不介入按键；进入聊天、告示牌、书本这些要打字的界面时再切回
 * 原来的中文输入法，中文输入照旧可用。
 *
 * <p>切换只作用于游戏窗口本身，不影响系统的全局输入法，也不影响别的程序。
 */
public class ImeFix extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** 上一次实际应用的状态，避免每 tick 重复调系统接口。 */
    private Boolean appliedState = null;

    public final BooleanProperty allowChat = new BooleanProperty("allow-chat-input", true);
    public final BooleanProperty allowSign = new BooleanProperty("allow-sign-input", false);
    public final BooleanProperty allowBook = new BooleanProperty("allow-book-input", false);
    /** 背包 / 箱子界面默认保持英文，避免打开背包时输入法变回中文。 */
    public final BooleanProperty allowInventory = new BooleanProperty("allow-inventory-input", false);
    /** 聊天框支持整句中文上屏（绕过 LWJGL 2 只能收一个字的限制）。 */
    public final BooleanProperty chatChinese = new BooleanProperty("chat-chinese", true);

    public ImeFix() {
        super("ImeFix", false);
    }

    /** 当前界面是不是要打字的界面（聊天、告示牌、书本、命令方块、带输入框的容器）。 */
    private boolean isTypingScreen() {
        GuiScreen screen = mc.currentScreen;
        if (screen == null) {
            return false;
        }
        if (screen instanceof GuiChat && this.allowChat.getValue()) {
            return true;
        }
        if (screen instanceof GuiEditSign && this.allowSign.getValue()) {
            return true;
        }
        if (screen instanceof GuiScreenBook && this.allowBook.getValue()) {
            return true;
        }
        if (screen instanceof GuiCommandBlock) {
            return true;
        }
        // 背包、箱子这些界面里有文本框，允许用中文搜物品 / 改名。
        return screen instanceof GuiContainer && this.allowInventory.getValue();
    }

    /** 只有真正在游戏世界里、且当前没有输入框时才切英文。 */
    private boolean shouldUseEnglish() {
        return this.isEnabled()
                && mc.theWorld != null
                && mc.thePlayer != null
                && !this.isTypingScreen();
    }

    /** 聊天界面上挂着输入法钩子时，把攒下的整串中文写进输入框。 */
    private void flushChineseInput() {
        if (!(mc.currentScreen instanceof GuiChat) || !this.chatChinese.getValue()) {
            return;
        }
        String text = ImeChatHook.drain();
        if (text.isEmpty()) {
            return;
        }
        try {
            GuiTextField field = ((IAccessorGuiChat) mc.currentScreen).getInputField();
            if (field != null) {
                field.writeText(text);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 只有聊天框需要挂输入法钩子，其他界面原版能正常收英文。 */
    private void updateChatHook() {
        boolean want = this.isEnabled()
                && this.chatChinese.getValue()
                && mc.currentScreen instanceof GuiChat;
        if (want) {
            ImeChatHook.install(ImeNative.getWindowHandle());
        } else {
            ImeChatHook.uninstall();
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() != EventType.PRE) {
            return;
        }
        this.updateChatHook();
        this.flushChineseInput();
        boolean english = this.shouldUseEnglish();
        if (english) {
            // 每 tick 都尝试压回英文：用户手动切回中文输入法时也会被重新纠正。
            // ImeNative 内部会先读当前布局，已经是英文就直接返回，不会重复发消息。
            ImeUtil.setEnglish(true);
            this.appliedState = true;
            return;
        }
        if (this.appliedState != null && !this.appliedState) {
            return;
        }
        if (ImeUtil.setEnglish(false)) {
            this.appliedState = false;
        }
    }

    @Override
    public void onEnabled() {
        this.appliedState = null;
    }

    @Override
    public void onDisabled() {
        // 关掉时把输入法还给用户，别把窗口留在英文键盘上。
        ImeUtil.setEnglish(false);
        ImeChatHook.uninstall();
        this.appliedState = null;
    }

    @Override
    public String[] getSuffix() {
        return new String[]{"ENG"};
    }
}
