package poorcatgirl.events;

import poorcatgirl.event.events.Event;

/**
 * 世界（含手部与手持物）全部绘制完成、HUD 开始绘制之前。
 * <p>
 * {@link Render3DEvent} 在画手之前触发，适合让手保持清晰的后处理；
 * 这个在画手之后触发，适合把手臂和手持物品一起处理掉。
 * 两者都在 HUD 之前，所以准星、血条、聊天框永远是锐的。
 */
public class WorldPostRenderEvent implements Event {
    private final float partialTicks;

    public WorldPostRenderEvent(float partialTicks) {
        this.partialTicks = partialTicks;
    }

    public float getPartialTicks() {
        return this.partialTicks;
    }
}
