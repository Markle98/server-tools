package me.server.servertools.mixin;

import me.server.servertools.portal.PortalLock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Portal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Antes de que una entidad empiece a usar un portal, comprueba si está bloqueado en su dimensión. */
@Mixin(Entity.class)
public abstract class EntityPortalMixin {
	@Inject(method = "setAsInsidePortal", at = @At("HEAD"), cancellable = true)
	private void serverTools$blockPortal(Portal portal, BlockPos pos, CallbackInfo ci) {
		if (PortalLock.isBlocked((Entity) (Object) this, portal)) {
			ci.cancel();
		}
	}
}
