package poorcatgirl.module;

import com.google.gson.JsonObject;
import poorcatgirl.Poorcatgirl;
import poorcatgirl.module.modules.HUD;
import poorcatgirl.property.Property;
import poorcatgirl.util.KeyBindUtil;

import java.util.ArrayList;

public abstract class Module {
    protected final String name;
    protected final String description;
    protected final boolean defaultEnabled;
    protected final int defaultKey;
    protected final boolean defaultHidden;
    protected boolean enabled;
    protected int key;
    protected boolean hidden;

    public Module(String name, boolean enabled) {
        this(name, enabled, false, "");
    }

    public Module(String name, boolean enabled, boolean hidden) {
        this(name, enabled, hidden, "");
    }

    public Module(String name, boolean enabled, boolean hidden, String description) {
        this.name = name;
        this.description = description;
        this.enabled = this.defaultEnabled = enabled;
        this.key = this.defaultKey = 0;
        this.hidden = this.defaultHidden = hidden;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public String formatModule() {
        return String.format(
                "%s%s &r(%s&r)",
                this.key == 0 ? "" : String.format("&l[%s] &r", KeyBindUtil.getKeyName(this.key)),
                this.name,
                this.enabled ? "&a&lON" : "&c&lOFF"
        );
    }

    public String[] getSuffix() {
        return new String[0];
    }

    public void writeConfig(JsonObject object) {
    }

    public void readConfig(JsonObject object) {
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            if (enabled) {
                this.onEnabled();
            } else {
                this.onDisabled();
            }
        }
    }

    public boolean toggle() {
        boolean enabled = !this.enabled;
        this.setEnabled(enabled);
        if (this.enabled == enabled) {
            if (((HUD) Poorcatgirl.moduleManager.modules.get(HUD.class)).toggleSound.getValue()) {
                Poorcatgirl.moduleManager.playSound();
            }

            try {
                if (Poorcatgirl.notificationManager != null) {
                    String action = this.enabled ? "was toggled successfully" : "was untoggled successfully";
                    int color = this.enabled ? 0x00FF00 : 0xFF0000;
                    Poorcatgirl.notificationManager.add(this.getName() + " " + action, color);
                }
            } catch (Exception ignored) {
            }

            return true;
        } else {
            return false;
        }
    }

    public int getKey() {
        return this.key;
    }

    public void setKey(int integer) {
        this.key = integer;
    }

    public boolean isHidden() {
        return this.hidden;
    }

    public void setHidden(boolean boolean1) {
        this.hidden = boolean1;
    }

    public void onEnabled() {
    }

    public void onDisabled() {
    }

    /**
     * 恢复这个模块的默认状态：开关、隐藏、所有设置项。
     * 键位保持不动，避免把 ClickGui 的打开键一起清掉。
     */
    public void resetToDefaults() {
        if (this.enabled) {
            this.enabled = false;
            this.onDisabled();
        }
        this.hidden = this.defaultHidden;
        if (Poorcatgirl.propertyManager != null) {
            ArrayList<Property<?>> list = Poorcatgirl.propertyManager.properties.get(this.getClass());
            if (list != null) {
                for (Property<?> property : list) {
                    try {
                        property.setValue(property.getDefaultValue());
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        if (this.defaultEnabled) {
            this.enabled = true;
            this.onEnabled();
        }
    }

    public void verifyValue(String string) {
    }
}
