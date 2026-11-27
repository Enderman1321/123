package com.example.myvisuals.mixin;

import com.example.myvisuals.Config;
import com.example.myvisuals.MyVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class PlayerSkinMixin {

	@Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
	private void myvisuals$customCape(CallbackInfoReturnable<SkinTextures> cir) {
		Config cfg = Config.get();
		if (!cfg.capeEnabled) return;
		// tylko lokalny gracz (peleryna widoczna tylko u Ciebie)
		if ((Object) this != MinecraftClient.getInstance().player) return;

		SkinTextures original = cir.getReturnValue();
		var cape = MyVisualsClient.capeTexture(cfg.capeStyle);
		cir.setReturnValue(new SkinTextures(
				original.texture(),
				original.textureUrl(),
				cape,
				cape,
				original.model(),
				original.secure()
		));
	}
}
