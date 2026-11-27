package com.example.myvisuals;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.random.Random;

public enum KillEffect {
	TOTEM("Totem burst"),
	SOUL("Soul rise"),
	LIGHTNING("Lightning"),
	EXPLOSION("Explosion"),
	FIREWORK_RING("Firework ring");

	public final String displayName;

	KillEffect(String displayName) {
		this.displayName = displayName;
	}

	public static KillEffect byName(String name) {
		try {
			return valueOf(name);
		} catch (Exception e) {
			return TOTEM;
		}
	}

	public KillEffect next() {
		KillEffect[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	public void play(ClientWorld world, double x, double y, double z) {
		Random r = world.getRandom();
		switch (this) {
			case TOTEM -> {
				for (int i = 0; i < 40; i++) {
					world.addParticle(ParticleTypes.TOTEM_OF_UNDYING, x, y + 1.0, z,
							(r.nextDouble() - 0.5) * 0.8, r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 0.8);
				}
				world.playSound(x, y, z, SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 0.4f, 1.2f, false);
			}
			case SOUL -> {
				for (int i = 0; i < 30; i++) {
					world.addParticle(ParticleTypes.SOUL, x + (r.nextDouble() - 0.5) * 0.6, y + r.nextDouble() * 0.5,
							z + (r.nextDouble() - 0.5) * 0.6, 0, 0.08 + r.nextDouble() * 0.1, 0);
				}
				for (int i = 0; i < 20; i++) {
					world.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.2, z,
							(r.nextDouble() - 0.5) * 0.2, 0.15 + r.nextDouble() * 0.15, (r.nextDouble() - 0.5) * 0.2);
				}
				world.playSound(x, y, z, SoundEvents.PARTICLE_SOUL_ESCAPE.value(), SoundCategory.PLAYERS, 1.0f, 1.0f, false);
			}
			case LIGHTNING -> {
				for (int i = 0; i < 40; i++) {
					world.addParticle(ParticleTypes.ELECTRIC_SPARK, x + (r.nextDouble() - 0.5) * 0.4, y + i * 0.15,
							z + (r.nextDouble() - 0.5) * 0.4, 0, 0, 0);
				}
				world.addParticle(ParticleTypes.FLASH, x, y + 1.0, z, 0, 0, 0);
				world.playSound(x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.6f, 1.0f, false);
			}
			case EXPLOSION -> {
				world.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.0, z, 0, 0, 0);
				world.playSound(x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.0f, false);
			}
			case FIREWORK_RING -> {
				for (int i = 0; i < 36; i++) {
					double a = Math.toRadians(i * 10);
					world.addParticle(ParticleTypes.END_ROD, x, y + 1.0, z, Math.cos(a) * 0.25, 0.02, Math.sin(a) * 0.25);
				}
				world.playSound(x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS, 0.8f, 1.0f, false);
			}
		}
	}
}
