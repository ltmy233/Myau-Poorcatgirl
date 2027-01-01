package meowtils.furiahvisuals.gui.widget;

import java.util.ArrayList;
import java.util.List;
import meowtils.furiahvisuals.gui.Density;
import meowtils.furiahvisuals.gui.Theme;
import meowtils.furiahvisuals.gui.Ui;
import meowtils.furiahvisuals.setting.Setting;
import meowtils.furiahvisuals.zh.Zh;
import meowtils.furiahvisuals.zh.ZhLayout;

public final class NoteWidget extends Widget {
    private final Setting setting;
    private final List<String> lines = new ArrayList<>();
    private float wrappedFor = -1.0F;
    private float wrappedSize = -1.0F;

    private static float size() {
        return Density.compact() ? 7.4F : 8.0F;
    }

    private static float line() {
        return Density.compact() ? 10.0F : 11.0F;
    }

    public NoteWidget(Setting setting) {
        this.setting = setting;
    }

    private void wrap() {
        float var1 = size();
        if ((this.w != this.wrappedFor || var1 != this.wrappedSize) && !(this.w <= 0.0F)) {
            this.wrappedFor = this.w;
            this.wrappedSize = var1;
            this.lines.clear();
            this.lines.addAll(ZhLayout.lines(Zh.text(this.setting.getDescription()), size(), this.w));
        }
    }

    @Override
    public float height() {
        this.wrap();
        return (float)Math.max(1, this.lines.size()) * line() + (Density.compact() ? 3.0F : 6.0F);
    }

    @Override
    public boolean isVisible() {
        return this.setting.isVisible();
    }

    @Override
    public void render(float mx, float my, float dt, int accent) {
        this.wrap();

        for (int i = 0; i < this.lines.size(); i++) {
            Ui.zh$text(this.lines.get(i), this.x, this.y + 2.0F + (float)i * line(), size(), Theme.TEXT_MUTED);
        }
    }
}
