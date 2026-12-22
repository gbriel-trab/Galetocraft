package br.galetocraft.rinha;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.level.Level;

/**
 * Galinha da Torcida do Terreiro (07/12, pedido do dono: "galinhas de várias cores e tamanhos aleatórios em círculo em
 * volta do combate"). É uma galinha comum com uma cor sorteada, mandada ao cliente, que o desenho usa para tingir a
 * galinha (rinha/GalinhaTorcidaRenderer). O tamanho sorteado vem do atributo de escala. O tipo não é salvo no mundo
 * ({@code noSave}): se o servidor fechar no meio de uma Rinha, nenhuma sobra.
 */
public class GalinhaTorcida extends Chicken {
	private static final EntityDataAccessor<Integer> COR = SynchedEntityData.defineId(GalinhaTorcida.class, EntityDataSerializers.INT);

	public GalinhaTorcida(EntityType<? extends Chicken> tipo, Level mundo) {
		super(tipo, mundo);
		eggTime = Integer.MAX_VALUE; // torcida não bota ovo
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(COR, 0xFFFFFFFF);
	}

	// torcida fica no lugar: não empurra nem é empurrada (40 galinhas coladas empurrando umas às outras derrubavam o
	// servidor ao fechar o mundo no meio da Rinha, 07/12)
	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(net.minecraft.world.entity.Entity outro) {
	}

	/** Cor de tinta da galinha (ARGB; branco = sem tinta). */
	public int cor() {
		return entityData.get(COR);
	}

	public void definirCor(int argb) {
		entityData.set(COR, argb);
	}
}
