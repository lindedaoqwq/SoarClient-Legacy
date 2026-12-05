package me.eldodebug.soar.injection.mixin.mixins.render;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;

/**
 * Vanilla keeps up to 4000 particles per layer, which is far too many for
 * mobile GPUs during explosions, rain or PvP. Once the global budget is
 * reached, new particles are dropped until existing ones expire. Existing
 * particles and the vanilla layer behaviour are otherwise untouched.
 */
@Mixin(EffectRenderer.class)
public class MixinEffectRenderer {

	private static final int MAX_PARTICLES = 512;

	@SuppressWarnings("rawtypes")
	@Shadow
	private List[][] fxLayers;

	@Inject(method = "addEffect", at = @At("HEAD"), cancellable = true)
	private void soar$limitParticles(EntityFX effect, CallbackInfo ci) {

		if (fxLayers == null) {
			return;
		}

		int count = 0;

		for (List[] layer : fxLayers) {
			if (layer == null) {
				continue;
			}

			for (List<?> list : layer) {
				if (list != null) {
					count += list.size();
				}
			}
		}

		if (count >= MAX_PARTICLES) {
			ci.cancel();
		}
	}
}
