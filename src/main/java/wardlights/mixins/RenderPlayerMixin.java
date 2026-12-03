package wardlights.mixins;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wardlights.client.render.HipLanternLayer;

/** Every player renderer gets the hip lantern layer. */
@Mixin(RenderPlayer.class)
public abstract class RenderPlayerMixin {
	@Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/RenderManager;Z)V", at = @At("RETURN"), remap = false)
	private void wardlights$addHipLantern(RenderManager manager, boolean smallArms, CallbackInfo ci) {
		RenderPlayer self = (RenderPlayer) (Object) this;
		self.addLayer(new HipLanternLayer(self));
	}
}
