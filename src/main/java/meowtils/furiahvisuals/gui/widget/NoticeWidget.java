package meowtils.furiahvisuals.gui.widget;

import java.util.ArrayList;
import java.util.List;
import meowtils.furiahvisuals.gui.Theme;
import meowtils.furiahvisuals.gui.Ui;
import meowtils.furiahvisuals.module.Module;
import meowtils.furiahvisuals.render.ColorUtil;
import meowtils.furiahvisuals.zh.ZhLayout;

public final class NoticeWidget extends Widget {
    private static final float SIZE = 8.6F;
    private static final float LINE = 11.0F;
    private final Module module;
    private final List<String> lines = new ArrayList<>();
    private String wrappedText;
    private float wrappedWidth;

    public NoticeWidget(Module module) {
        this.module = module;
    }

    @Override
    public boolean isVisible() {
        return this.module.getNotice() != null;
    }

    @Override
    public float height() {
        Module.Notice n = this.module.getNotice();
        if (n == null) {
            return this.lines.isEmpty() ? 0.0F : 18.0F + (float)this.lines.size() * 11.0F;
        } else {
            this.wrap(n.text);
            return 18.0F + (float)this.lines.size() * 11.0F;
        }
    }

    private void wrap(String var1) {
        float var2 = this.w - 40.0F;
        if (!var1.equals(this.wrappedText) || !(Math.abs(var2 - this.wrappedWidth) < 0.5F)) {
            this.wrappedText = var1;
            this.wrappedWidth = var2;
            this.lines.clear();
            this.lines.addAll(ZhLayout.lines(var1, 8.6F, var2));
        }
    }

    @Override
    public void render(float mx, float my, float dt, int accent) {
        Module.Notice n = this.module.getNotice();
        if (n != null) {
            this.wrap(n.text);
            float h = this.height() - 8.0F;
            int tone = n.blocking ? Theme.DANGER : accent;
            Ui.roundRect(this.x, this.y + 2.0F, this.w, h, 8.0F, ColorUtil.withAlpha(tone, 0.12F));
            Ui.outline(this.x, this.y + 2.0F, this.w, h, 8.0F, 0.8F, ColorUtil.withAlpha(tone, 0.45F));
            float bx = this.x + 14.0F;
            float by = this.y + 2.0F + 7.0F + 5.5F;
            Ui.circle(bx, by, 6.5F, ColorUtil.withAlpha(tone, 0.9F));
            String mark = n.blocking ? "!" : "i";
            Ui.zh$textMiddle(mark, bx - Ui.zh$widthBold(mark, 8.4F) / 2.0F, by, 8.4F, -1, true);
            float ty = this.y + 2.0F + 7.0F;

            for (String line : this.lines) {
                Ui.zh$text(line, this.x + 28.0F, ty, 8.6F, Theme.TEXT);
                ty += 11.0F;
            }
        }
    }
}
