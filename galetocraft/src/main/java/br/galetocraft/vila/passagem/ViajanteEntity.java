package br.galetocraft.vila.passagem;

import br.galetocraft.registro.ModEntidades;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem está de passagem: o mascate, o regatão e quem vem vender na feira do sino. É gente como a das vilas, com a estrada por
 * casa: chega, arma, vende e segue. O que ela faz fica na {@link Viagem} dela; aqui, só o corpo.
 */
public class ViajanteEntity extends PovoEntity {
	private static final EntityDataAccessor<Byte> JEITO = SynchedEntityData.defineId(ViajanteEntity.class, EntityDataSerializers.BYTE);
	private static final int CANOA = 1, REMANDO = 2, TROUXA = 4, NO_POSTO = 8;
	/** Clicar em qualquer parte do meio da canoa vale: quem vende está sentado na popa. */
	private static final EntityDimensions NA_CANOA = EntityDimensions.fixed(2.2f, 1.7f).withEyeHeight(1.35f);

	public static final EntityType<ViajanteEntity> TIPO = ModEntidades.registrar("viajante",
			EntityType.Builder.<ViajanteEntity>of(ViajanteEntity::new, MobCategory.MISC).sized(PovoEntity.LARGO, PovoEntity.ALTO).ridingOffset(-0.6f).fireImmune().noSave().noLootTable().clientTrackingRange(6));

	/** O dia dela; null = só um retrato, ou acabou de surgir. */
	@Nullable Viagem viagem;

	public ViajanteEntity(EntityType<? extends ViajanteEntity> tipo, Level mundo) {
		super(tipo, mundo);
		setPathfindingMalus(PathType.WATER, -1); // dá a volta no rio em vez de nadar
	}

	static void registrarTipo() {
		FabricDefaultAttributeRegistry.register(TIPO, criarAtributos());
	}

	@Override
	protected PathNavigation createNavigation(Level mundo) {
		return Estrada.navegacao(this, mundo, false);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(JEITO, (byte) 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> dado) {
		super.onSyncedDataUpdated(dado);
		if (JEITO.equals(dado)) {
			noPhysics = naCanoa();
			refreshDimensions();
		}
	}

	private boolean jeito(int marca) {
		return (entityData.get(JEITO) & marca) != 0;
	}

	private void jeito(int marca, boolean sim) {
		final int j = entityData.get(JEITO);
		entityData.set(JEITO, (byte) (sim ? j | marca : j & ~marca));
	}

	// ---------------------------------------------------------------- como ela vai

	/** Sentada na popa da canoa, que é desenhada com ela. */
	public boolean naCanoa() {
		return entityData != null && jeito(CANOA);
	}

	void naCanoa(boolean sim) {
		jeito(CANOA, sim);
		setNoGravity(sim);
	}

	public boolean remando() {
		return jeito(REMANDO);
	}

	void remar(boolean sim) {
		jeito(REMANDO, sim);
	}

	/** Com a barraca enrolada nas costas. */
	public boolean comTrouxa() {
		return jeito(TROUXA);
	}

	void trouxa(boolean sim) {
		jeito(TROUXA, sim);
	}

	/** Atrás do que armou: o corpo fica de frente para o freguês e só a cabeça acompanha quem chega. */
	public boolean noPosto() {
		return jeito(NO_POSTO);
	}

	void noPosto(boolean sim) {
		jeito(NO_POSTO, sim);
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return naCanoa() ? NA_CANOA : super.getDefaultDimensions(pose);
	}

	@Override
	protected void tickHeadTurn(float giro) {
		if (!naCanoa() && !noPosto()) {
			super.tickHeadTurn(giro);
			return;
		}
		yBodyRot = naCanoa() ? getYRot() : Mth.rotLerp(0.3f, yBodyRot, getYRot());
		yHeadRot = getYRot() + Mth.clamp(Mth.wrapDegrees(yHeadRot - getYRot()), -75, 75);
	}

	/** De longe se vê quem vem, e não só o galeto debaixo dele. */
	@Override
	public boolean shouldRenderAtSqrDistance(double longe) {
		return longe < Mth.square(Passagem.VISTA * getViewScale());
	}

	// ---------------------------------------------------------------- a água não molha quem vai de canoa

	@Override
	public boolean isPushedByFluid() {
		return !naCanoa() && super.isPushedByFluid();
	}

	@Override
	protected void doWaterSplashEffect() {
		if (!naCanoa())
			super.doWaterSplashEffect();
	}

	/** Cliente: o remo, que ganha e perde força aos poucos, a esteira que a canoa deixa e os pingos. */
	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() || !naCanoa())
			return;
		remoAntes = remo;
		remo += ((remando() ? 1 : 0) - remo) * 0.15f;
		final Vec3 frente = Vec3.directionFromRotation(0, getYRot()), lado = new Vec3(-frente.z, 0, frente.x);
		final double anda = Math.hypot(getX() - xo, getZ() - zo);
		if (anda > 0.02 && tickCount % 2 == 0)
			for (int s = -1; s <= 1; s += 2) {
				final Vec3 p = position().add(frente.scale(-1.6)).add(lado.scale(s * 0.55));
				level().addParticle(ParticleTypes.FISHING, p.x, getY() + 0.02, p.z, lado.x * s * 0.03, 0.01, lado.z * s * 0.03);
			}
		if (remando() && tickCount % REMADA == REMADA / 2)
			for (int i = 0; i < 5; i++) {
				final Vec3 p = position().add(frente.scale(-0.7 + random.nextGaussian() * 0.15)).add(lado.scale(0.85));
				level().addParticle(ParticleTypes.SPLASH, p.x, getY() + 0.05, p.z, 0, 0.1, 0);
			}
	}

	/** De quantos em quantos ticks o remo entra na água. */
	public static final int REMADA = 30;
	private float remo, remoAntes;

	/** Cliente: com que força ela rema agora, de 0 (parada) a 1. */
	public float remo(float tick) {
		return Mth.lerp(tick, remoAntes, remo);
	}

	// ---------------------------------------------------------------- o que ela faz

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (viagem != null)
			viagem.tick();
	}

	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer s)
			clicar(s);
		return InteractionResult.SUCCESS;
	}

	/** Alguém clicou nela, no que ela armou ou no galeto dela. */
	void clicar(ServerPlayer p) {
		if (viagem == null || viagem.atende(p))
			aoClicar.accept(p, this);
	}

	@Override
	public void onRemoval(Entity.RemovalReason motivo) {
		super.onRemoval(motivo);
		if (viagem != null && !level().isClientSide())
			viagem.saiu(motivo == Entity.RemovalReason.KILLED);
	}
}
