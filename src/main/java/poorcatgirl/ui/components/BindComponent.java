package poorcatgirl.ui.components;

import poorcatgirl.Poorcatgirl;
import poorcatgirl.module.modules.GuiModule;
import poorcatgirl.module.modules.HUD;
import poorcatgirl.ui.Component;
import poorcatgirl.ui.Lang;
import poorcatgirl.ui.dataset.BindStage;
import poorcatgirl.util.KeyBindUtil;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.concurrent.atomic.AtomicInteger;

public class BindComponent implements Component {
    private boolean isBinding;
    private static BindComponent escapeOwner;
    private final ModuleComponent parentModule;
    private int offsetY;
    private int x;
    private int y;

    public BindComponent(ModuleComponent b, int offsetY) {
        this.parentModule = b;
        this.x = b.category.getX() + b.category.getWidth();
        this.y = b.category.getY() + b.offsetY;
        this.offsetY = offsetY;
    }

    public void draw(AtomicInteger offset) {
        String displayText = this.isBinding ? Lang.t(BindStage.binding) : Lang.t(BindStage.bind) + ": " + KeyBindUtil.getKeyName(this.parentModule.mod.getKey());
        float scale = poorcatgirl.ui.UiText.fit(Minecraft.getMinecraft().fontRendererObj, displayText,
                poorcatgirl.ui.UiText.settingsScale(), this.parentModule.category.getWidth() - 8.0F, 0.5F);
        this.renderText(displayText, ((HUD) Poorcatgirl.moduleManager.modules.get(HUD.class)).getColor(System.currentTimeMillis(), offset.get()).getRGB(), scale);
    }

    @Override
    public void update(int mousePosX, int mousePosY) {
        boolean h = this.isHovered(mousePosX, mousePosY);
        this.y = this.parentModule.category.getY() + this.offsetY;
        this.x = this.parentModule.category.getX();
    }

    public void mouseDown(int x, int y, int button) {
        if (this.isHovered(x, y) && button == 0 && this.parentModule.panelExpand) {
            this.isBinding = !this.isBinding;
        } else if (this.isBinding && this.parentModule.panelExpand) {
            int keyIndex = button - 100;
            
            if (button == 0) {
                this.isBinding = false;
            } else {
            
                this.parentModule.mod.setKey(keyIndex);
                this.isBinding = false;
            }
        }
        if (this.isBinding) {
            escapeOwner = this;
        } else if (escapeOwner == this) {
            escapeOwner = null;
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {

    }

    @Override
    public void keyTyped(char chatTyped, int keyCode) {
        if (this.isBinding) {
            if (keyCode == 1) {
                this.parentModule.mod.setKey(0);
            } else if (keyCode == 11) {
                if (this.parentModule.mod instanceof GuiModule) {
                    this.parentModule.mod.setKey(54);
                } else {
                    this.parentModule.mod.setKey(0);
                }
            } else {
                this.parentModule.mod.setKey(keyCode);
            }

            this.isBinding = false;
            if (escapeOwner == this) {
                escapeOwner = null;
            }
        }
    }

    public static boolean consumeEscape(char typedChar, int key) {
        BindComponent owner = escapeOwner;
        if (owner == null) {
            return false;
        }
        escapeOwner = null;
        owner.keyTyped(typedChar, key);
        return true;
    }

    @Override
    public void setComponentStartAt(int newOffsetY) {
        this.offsetY = newOffsetY;
    }

    public boolean isHovered(int x, int y) {
        return x > this.x && x < this.x + this.parentModule.category.getWidth() && y > this.y - 1 && y < this.y + 12;
    }

    public int getHeight() {
        return 12;
    }

    @Override
    public boolean isVisible() {
        return true;
    }

    private void renderText(String s, int color, float scale) {
        poorcatgirl.ui.UiText.drawInRow(Minecraft.getMinecraft().fontRendererObj, s,
                this.parentModule.category.getX() + 4,
                this.parentModule.category.getY() + this.offsetY, 12.0F, color, true, scale);
    }
}
