package com.example.myvisuals.mixin;

import com.example.myvisuals.LocalPlayerFlag;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PlayerEntityRenderState.class)
public class PlayerRenderStateMixin implements LocalPlayerFlag {
	@Unique
	private boolean myvisuals$local;

	@Override
	public boolean myvisuals$isLocal() {
		return myvisuals$local;
	}

	@Override
	public void myvisuals$setLocal(boolean local) {
		this.myvisuals$local = local;
	}
}
