package honeydusk.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// the stack an arrow gives back when picked up; 1.20.1 keeps it to the arrow
@Mixin(AbstractArrow.class)
public interface ArrowPickupAccess {
    @Invoker("getPickupItem") ItemStack honeydusk$pickupItem();
}
