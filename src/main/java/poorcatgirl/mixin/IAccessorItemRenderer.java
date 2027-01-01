package poorcatgirl.mixin;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 第一人称渲染器的三个私有字段。
 * <p>
 * 辉光的遮罩要「再画一次手」，就必须知道这一帧真正在画的是哪个物品栈，
 * 以及举起 / 放下的进度（换物品时手会沉下去）。
 * 这三个在 1.8.9 都没有公开读取方法。
 */
@SideOnly(Side.CLIENT)
@Mixin({ItemRenderer.class})
public interface IAccessorItemRenderer {
    @Accessor("itemToRender")
    ItemStack getItemToRenderStack();

    @Accessor("equippedProgress")
    float getEquippedProgressValue();

    @Accessor("prevEquippedProgress")
    float getPrevEquippedProgressValue();
}
