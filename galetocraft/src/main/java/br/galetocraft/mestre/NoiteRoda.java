package br.galetocraft.mestre;

import java.util.Optional;
import java.util.function.Consumer;

import br.galetocraft.registro.ModEntidades;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * O cenário da Noite dos Mestres: o fogo, as nove cadeiras, os lampiões, o palanque e o balão de quem está falando. É uma
 * entidade só, que não é salva com o mundo e que o cliente desenha: não há bloco nenhum para ficar para trás. A luz também é
 * só do cliente ({@code client.mestre.NoiteLuz}).
 */
public final class NoiteRoda extends Entity {
	public static final EntityType<NoiteRoda> TIPO = ModEntidades.registrar("noite_dos_mestres",
			EntityType.Builder.<NoiteRoda>of(NoiteRoda::new, MobCategory.MISC).sized(0.5f, 0.5f).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10));

	private static final EntityDataAccessor<BlockPos> CENTRO = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Float> GIRO = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> CHAO_CADEIRAS = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CHAO_PALANQUE = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.INT);
	/** Uma marca por cadeira já posta no lugar e, acima delas, {@link #ACESO} e {@link #NA_ARENA}. */
	private static final EntityDataAccessor<Integer> ESTADO = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> QUEM_FALA = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Optional<Component>> FALA = SynchedEntityData.defineId(NoiteRoda.class, EntityDataSerializers.OPTIONAL_COMPONENT);
	private static final int ACESO = 1 << 14, NA_ARENA = 1 << 15;

	/** O que o cliente faz a cada tick (luz e fumaça) e quando a roda some; o lado do cliente liga isto na partida. */
	public static Consumer<NoiteRoda> noCliente = r -> {}, sumiu = r -> {};

	private int calaEm;

	public NoiteRoda(EntityType<? extends NoiteRoda> tipo, Level mundo) {
		super(tipo, mundo);
		noPhysics = true;
		setNoGravity(true);
	}

	public static void registrar() {}

	static NoiteRoda montar(ServerLevel mundo, NoiteLugar l) {
		final NoiteRoda r = new NoiteRoda(TIPO, mundo);
		r.entityData.set(CENTRO, l.centro());
		r.entityData.set(GIRO, l.giro());
		r.entityData.set(CHAO_CADEIRAS, l.chaoDasCadeiras());
		r.entityData.set(CHAO_PALANQUE, l.chaoDoPalanque());
		r.setPos(l.meio());
		mundo.addFreshEntity(r);
		return r;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		b.define(CENTRO, BlockPos.ZERO);
		b.define(GIRO, 0f);
		b.define(CHAO_CADEIRAS, 0);
		b.define(CHAO_PALANQUE, 0);
		b.define(ESTADO, 0);
		b.define(QUEM_FALA, 0);
		b.define(FALA, Optional.empty());
	}

	public NoiteLugar lugar() {
		return new NoiteLugar(entityData.get(CENTRO), entityData.get(GIRO), entityData.get(CHAO_CADEIRAS), entityData.get(CHAO_PALANQUE));
	}

	private boolean estado(int marca) {
		return (entityData.get(ESTADO) & marca) != 0;
	}

	private void estado(int marca, boolean sim) {
		final int e = entityData.get(ESTADO);
		entityData.set(ESTADO, sim ? e | marca : e & ~marca);
	}

	/** A cadeira {@code i} já está no lugar? */
	public boolean cadeira(int i) {
		return estado(1 << i);
	}

	void cadeira(int i, boolean posta) {
		estado(1 << i, posta);
	}

	public boolean aceso() {
		return estado(ACESO);
	}

	void acender(boolean sim) {
		estado(ACESO, sim);
	}

	/** Hora da luta: as cadeiras sobem no palanque e o fogo dá lugar à arena. */
	public boolean naArena() {
		return estado(NA_ARENA);
	}

	void naArena(boolean sim) {
		estado(NA_ARENA, sim);
	}

	/** Alguém fala num balão, que cada um lê na sua língua. */
	void falar(Entity quem, Component fala, int ticks) {
		entityData.set(QUEM_FALA, quem.getId());
		entityData.set(FALA, Optional.of(fala));
		calaEm = tickCount + ticks;
	}

	/** O que está sendo dito agora (nulo = ninguém fala). */
	public Component fala() {
		return entityData.get(FALA).orElse(null);
	}

	public Entity quemFala() {
		return level().getEntity(entityData.get(QUEM_FALA));
	}

	@Override
	public void tick() {
		if (level().isClientSide())
			noCliente.accept(this);
		else if (calaEm > 0 && tickCount >= calaEm) {
			calaEm = 0;
			entityData.set(FALA, Optional.empty());
		}
	}

	@Override
	public void onClientRemoval() {
		super.onClientRemoval();
		sumiu.accept(this);
	}

	/** Tudo o que ela desenha, para saber se está à vista. */
	public AABB caixa() {
		return new AABB(entityData.get(CENTRO)).inflate(13, 6, 13);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distancia) {
		return distancia < 128 * 128;
	}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float qtd) {
		return false;
	}

	@Override
	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {}
}
