package br.galetocraft.mestre;

import br.galetocraft.dados.Aprendizado;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Um Mestre Elemental no mundo (acervo oficial v1.1, 10/11/2026): fica no lugar, olha quem chega e, com um clique,
 * abre o treino. Não leva dano, não é empurrado e não some. A classe (Instrutor 65%, Veterano 25%, Mestre 10%) é
 * sorteada quando ele surge. Visual provisório: o banco ainda não tem arte aprovada dos Mestres.
 */
public class MestreEntity extends PathfinderMob {
	private static final EntityDataAccessor<String> SLUG = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> CLASSE = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.INT);
	public static final String[] CLASSES = br.galetocraft.dados.Aprendizado.CLASSES_MESTRE;

	public MestreEntity(EntityType<? extends MestreEntity> tipo, Level mundo) {
		super(tipo, mundo);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder criarAtributos() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(SLUG, "terreiro");
		b.define(CLASSE, 0);
	}

	public String slug() {
		return entityData.get(SLUG);
	}

	public int classe() {
		return entityData.get(CLASSE);
	}

	public Aprendizado.Mestre dados() {
		return Aprendizado.get().mestre(slug());
	}

	/** Define quem é o Mestre e a classe dele; o nome aparece sobre a cabeça. */
	public void definir(String slug, int classe) {
		entityData.set(SLUG, slug);
		entityData.set(CLASSE, Math.max(0, Math.min(2, classe)));
		final Aprendizado.Mestre m = dados();
		if (m != null) {
			setCustomName(Component.literal(m.nome()));
			setCustomNameVisible(true);
		}
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0f, 1.0f));
		goalSelector.addGoal(2, new RandomLookAroundGoal(this));
	}

	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (jogador instanceof ServerPlayer sp && mao == InteractionHand.MAIN_HAND)
			Mestres.abrir(sp, this);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float qtd) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity outro) {
	}

	@Override
	public boolean removeWhenFarAway(double distancia) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {
		super.addAdditionalSaveData(saida);
		saida.putString("mestre", slug());
		saida.putInt("classe", classe());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {
		super.readAdditionalSaveData(entrada);
		definir(entrada.getStringOr("mestre", "terreiro"), entrada.getIntOr("classe", 0));
	}
}
