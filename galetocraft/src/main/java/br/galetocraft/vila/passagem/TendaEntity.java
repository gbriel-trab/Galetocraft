package br.galetocraft.vila.passagem;

import br.galetocraft.registro.ModEntidades;
import br.galetocraft.vila.Oficio;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que quem está de passagem armou no chão: a toalha do mascate ou uma barraca da feira. É só um desenho com corpo (o balcão da
 * barraca não se atravessa, e clicar nele vale como clicar em quem vende): não mexe em bloco nenhum, não é salvo e some com a
 * pessoa.
 */
public class TendaEntity extends Entity {
	/** Ticks para armar tudo, peça por peça, e para guardar. */
	public static final int ARMA = 64, GUARDA = 44;
	private static final EntityDataAccessor<String> OFICIO = SynchedEntityData.defineId(TendaEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Boolean> ABERTA = SynchedEntityData.defineId(TendaEntity.class, EntityDataSerializers.BOOLEAN);
	/** O tick do mundo em que ela começou a ser armada ou guardada: todos veem a mesma peça sair na mesma hora. */
	private static final EntityDataAccessor<Long> DESDE = SynchedEntityData.defineId(TendaEntity.class, EntityDataSerializers.LONG);
	private static final EntityDimensions TOALHA = EntityDimensions.fixed(1.5f, 0.6f), BALCAO = EntityDimensions.fixed(1.05f, 0.95f);

	public static final EntityType<TendaEntity> TIPO = ModEntidades.registrar("tenda",
			EntityType.Builder.<TendaEntity>of(TendaEntity::new, MobCategory.MISC).sized(1.05f, 0.95f).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(6));

	/** Servidor: quem vende nela. */
	private @Nullable ViajanteEntity pessoa;

	public TendaEntity(EntityType<? extends TendaEntity> tipo, Level mundo) {
		super(tipo, mundo);
		noPhysics = true;
	}

	/** Só para carregar a classe com as outras. */
	static void registrarTipo() {}

	/**
	 * Arma aqui o que esta pessoa vende.
	 *
	 * @param pronta já estava armada quando alguém chegou
	 */
	static TendaEntity armar(ServerLevel mundo, ViajanteEntity pessoa, Vec3 onde, float giro, boolean pronta) {
		final TendaEntity t = new TendaEntity(TIPO, mundo);
		t.pessoa = pessoa;
		t.entityData.set(OFICIO, pessoa.oficio().id());
		t.entityData.set(ABERTA, true);
		t.entityData.set(DESDE, mundo.getGameTime() - (pronta ? ARMA : 0));
		t.snapTo(onde.x, onde.y, onde.z, giro, 0);
		t.refreshDimensions();
		mundo.addFreshEntity(t);
		return t;
	}

	void guardar() {
		entityData.set(ABERTA, false);
		entityData.set(DESDE, level().getGameTime());
	}

	// ---------------------------------------------------------------- o que ela é

	public Oficio oficio() {
		return Oficio.de(entityData.get(OFICIO));
	}

	/** Uma barraca de feira; senão, a toalha do mascate no chão. */
	public boolean barraca() {
		return oficio() != Oficio.MASCATE;
	}

	public boolean aberta() {
		return entityData.get(ABERTA);
	}

	/** Quanto dela já está de pé, de 0 (nada) a 1 (tudo). */
	public float armada(float tick) {
		final float faz = level().getGameTime() - entityData.get(DESDE) + tick;
		return aberta() ? Mth.clamp(faz / ARMA, 0, 1) : 1 - Mth.clamp(faz / GUARDA, 0, 1);
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return entityData != null && !barraca() ? TOALHA : BALCAO;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> dado) {
		super.onSyncedDataUpdated(dado);
		if (OFICIO.equals(dado))
			refreshDimensions();
	}

	/** O balcão no lugar segura quem anda; a toalha se pula por cima. */
	@Override
	public boolean canBeCollidedWith(@Nullable Entity quem) {
		return barraca() && aberta() && armada(0) > 0.6f && !(quem instanceof ViajanteEntity);
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public InteractionResult interact(Player jogador, InteractionHand mao) {
		if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer p && pessoa != null && !pessoa.isRemoved())
			pessoa.clicar(p);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double longe) {
		return longe < Mth.square(Passagem.VISTA * getViewScale());
	}

	// ---------------------------------------------------------------- a cada tick

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel mundo))
			return;
		if (pessoa == null || pessoa.isRemoved()) {
			discard();
			return;
		}
		final long faz = mundo.getGameTime() - entityData.get(DESDE);
		if (faz < (aberta() ? ARMA : GUARDA) && faz % 9 == 3)
			mundo.playSound(null, getX(), getY(), getZ(), som((int) (faz / 9)), SoundSource.NEUTRAL, 0.5f, 0.9f + random.nextFloat() * 0.3f);
	}

	/** Madeira, pano e lata, cada peça com o som dela. */
	private SoundEvent som(int peca) {
		return switch (peca % 3) {
			case 0 -> barraca() ? SoundEvents.BAMBOO_WOOD_PLACE : SoundEvents.WOOL_PLACE;
			case 1 -> SoundEvents.WOOL_PLACE;
			default -> SoundEvents.LANTERN_PLACE;
		};
	}

	// ---------------------------------------------------------------- nada a tira do lugar

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float quanto) {
		return false;
	}

	@Override
	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(OFICIO, Oficio.BODEGA.id());
		b.define(ABERTA, false);
		b.define(DESDE, 0L);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {}
}
