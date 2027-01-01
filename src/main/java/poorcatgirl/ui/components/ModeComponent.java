package poorcatgirl.ui.components;

import poorcatgirl.enums.ChatColors;
import poorcatgirl.property.properties.ModeProperty;
import poorcatgirl.ui.Component;
import poorcatgirl.ui.Lang;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

import java.util.concurrent.atomic.AtomicInteger;

public class ModeComponent implements Component {
    private final ModeProperty property;
    private final ModuleComponent parentModule;
    private int x;
    private int y;
    private int offsetY;

    public ModeComponent(ModeProperty desc, ModuleComponent parentModule, int offsetY) {
        this.property = desc;
        this.parentModule = parentModule;
        this.x = parentModule.category.getX() + parentModule.category.getWidth();
        this.y = parentModule.category.getY() + parentModule.offsetY;
        this.offsetY = offsetY;
    }

    public void draw(AtomicInteger offset) {
        String mode = this.property.getModeString();
        mode = Lang.t(mode.replace("_", " "));
        String label = Lang.t(this.property.getName()) + ": ";
        String value = ChatColors.formatColor("&9" + mode.substring(0, 1).toUpperCase() + mode.substring(1).toLowerCase());
        float scale = poorcatgirl.ui.UiText.fit(Minecraft.getMinecraft().fontRendererObj, label + value,
                poorcatgirl.ui.UiText.settingsScale(), this.parentModule.category.getWidth() - 8.0F, 0.5F);
        float x = this.parentModule.category.getX() + 4;
        float y = this.parentModule.category.getY() + this.offsetY;
        poorcatgirl.ui.UiText.drawInRow(Minecraft.getMinecraft().fontRendererObj, label, x, y, 12.0F, 0xffffffff, true, scale);
        poorcatgirl.ui.UiText.drawInRow(Minecraft.getMinecraft().fontRendererObj, value,
                x + poorcatgirl.ui.UiText.width(Minecraft.getMinecraft().fontRendererObj, label, scale),
                y, 12.0F, -1, true, scale);
    }

    public void update(int mousePosX, int mousePosY) {
        this.y = this.parentModule.category.getY() + this.offsetY;
        this.x = this.parentModule.category.getX();
    }

    public void setComponentStartAt(int newOffsetY) {
        this.offsetY = newOffsetY;
    }

    @Override
    public int getHeight() {
        return 12;
    }


    public void mouseDown(int x, int y, int button) {
        if (isHovered(x, y)) {
            if (button == 0) {
                this.property.nextMode();
            } else if (button == 1) {
                this.property.previousMode();
            }
        }
    }

    @Override
    public void mouseReleased(int x, int y, int button) {

    }

    @Override
    public void keyTyped(char chatTyped, int keyCode) {

    }

    private boolean isHovered(int x, int y) {
        return x > this.x && x < this.x + this.parentModule.category.getWidth() && y > this.y && y < this.y + 11;
    }

    @Override
    public boolean isVisible() {
        return property.isVisible();
    }
}
