package br.galetocraft.vila;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/**
 * O que vale para toda gente do jogo (Mestre, galista, quem vende e quem mora): gente não é bicho. Não leva dano, não é
 * empurrada nem empurra, não vai na guia nem de barco, não atravessa portal e não some por estar longe.
 */
public abstract class GenteEntity extends PathfinderMob {
	protected GenteEntity(EntityType<? extends GenteEntity> tipo, Level mundo) {
		super(tipo, mundo);
		setPersistenceRequired();
	}

	/** O que ainda tira esta pessoa do mundo: só o vazio e o /kill. */
	protected boolean atinge(DamageSource fonte) {
		return fonte.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
	}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float quanto) {
		return atinge(fonte) && super.hurtServer(mundo, fonte, quanto);
	}

	@Override
	public boolean causeFallDamage(double altura, float vezes, DamageSource fonte) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity outro) {}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	/** Um barco que encosta não leva ninguém embora. */
	@Override
	protected boolean canRide(Entity montaria) {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean comPassageiros) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distancia) {
		return false;
	}
}
