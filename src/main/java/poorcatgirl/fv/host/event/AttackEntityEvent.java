package poorcatgirl.fv.host.event;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Reconstruction stub. Fired when the local player attacks an entity.
 */
public class AttackEntityEvent {
    private final EntityPlayer player;
    private final Entity target;

    public AttackEntityEvent(EntityPlayer player, Entity target) {
        this.player = player;
        this.target = target;
    }

    public EntityPlayer getPlayer() {
        return this.player;
    }

    public Entity getTarget() {
        return this.target;
    }
}
