package poorcatgirl.fv.host.event;

import net.minecraft.util.IChatComponent;

/**
 * Reconstruction stub. Fired when a chat line arrives; {@code type} follows the
 * vanilla chat line type byte (0 = chat, 1 = system, 2 = above hotbar).
 */
public class ChatReceivedEvent {
    private final IChatComponent component;
    private final byte type;

    public ChatReceivedEvent(IChatComponent component, byte type) {
        this.component = component;
        this.type = type;
    }

    public IChatComponent getComponent() {
        return this.component;
    }

    public byte getType() {
        return this.type;
    }
}
