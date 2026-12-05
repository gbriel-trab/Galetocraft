package br.galetocraft.entidade;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Galo genérico do Galetocraft: serve para todas as espécies que (por enquanto) só têm modelo, animações e atributos
 * próprios. O id da espécie vem do tipo da entidade (galetocraft:&lt;id&gt;) e escolhe as animações
 * "animation.&lt;id&gt;.idle" e "animation.&lt;id&gt;.walk" em geckolib/animations/entity/&lt;id&gt;.animation.json
 * (geradas por ferramentas/exportar_especie.py).
 * <p>
 * Comportamento: neutro, passeia e olha os jogadores, revida quando é atacado.
 * <p>
 * Cada galo é um {@link Individuo} (nível, sexo, Sangue) da espécie do banco vigente ({@link DadosGaletocraft}).
 * Os dados dele (status, Sangue, golpes) só aparecem para o treinador depois de capturado, na tela da Equipe.
 */
public class GaloEntity extends PathfinderMob implements GeoEntity {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private Individuo individuo;
	/** Está numa Rinha agora (parado, invulnerável, não pode ser capturado no mundo). */
	private boolean emRinha;
	/** Galeto de um treinador posto em campo na Rinha: só existe durante o combate e nunca é salvo no mundo. */
	private boolean doTreinador;

	/** O cliente também precisa saber que o galeto está numa Rinha, para trocar a parada pela "briga". */
	private static final EntityDataAccessor<Boolean> EM_RINHA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BOOLEAN);

	public GaloEntity(EntityType<? extends GaloEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder dados) {
		super.defineSynchedData(dados);
		dados.define(EM_RINHA, false);
	}

	public static AttributeSupplier.Builder criarAtributos(double vida, double velocidade, double dano) {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, vida)
				.add(Attributes.MOVEMENT_SPEED, velocidade)
				.add(Attributes.ATTACK_DAMAGE, dano)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	/** Id da espécie (o caminho do id do tipo: "esporoco", "cocorak"...). */
	public String especie() {
		return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
	}

	/** Ficha da espécie no banco vigente (null só se faltar a espécie nos dados exportados). */
	public Especie dadosEspecie() {
		return DadosGaletocraft.get().especie(especie());
	}

	/** Nível, sexo e Sangue deste galo (sorteados na primeira vez, depois lidos do mundo salvo). */
	public Individuo individuo() {
		if (individuo == null)
			individuo = level() instanceof ServerLevelAccessor servidor && dadosEspecie() != null
					? Individuo.novo(dadosEspecie(), getRandom(), nivelPeloTreinadorProximo(servidor))
					: Individuo.selvagem(dadosEspecie(), getRandom());
		return individuo;
	}

	public boolean emRinha() {
		return emRinha || entityData.get(EM_RINHA);
	}

	public boolean doTreinador() {
		return doTreinador;
	}

	/** Entra ou sai da Rinha: fica parado e invulnerável enquanto durar. */
	public void definirEmRinha(boolean valor) {
		this.emRinha = valor;
		entityData.set(EM_RINHA, valor);
		setNoAi(valor);
		setInvulnerable(valor);
		getNavigation().stop();
	}

	/** Usa o indivíduo de um galeto da equipe (é uma cópia temporária para a Rinha). */
	public void tornarDoTreinador(Individuo ind) {
		this.individuo = ind;
		this.doTreinador = true;
	}

	/** Selvagem = não pertence a treinador nenhum. */
	public boolean selvagem() {
		return !doTreinador;
	}

	@Override
	public boolean shouldBeSaved() {
		return !doTreinador && super.shouldBeSaved();
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor mundo, DifficultyInstance dificuldade,
			EntitySpawnReason motivo, SpawnGroupData dados) {
		if (individuo == null && dadosEspecie() != null)
			individuo = Individuo.novo(dadosEspecie(), getRandom(), nivelPeloTreinadorProximo(mundo));
		return super.finalizeSpawn(mundo, dificuldade, motivo, dados);
	}

	/**
	 * Selvagens nascem perto do nível de quem está por perto (equilíbrio 21/11): de 3 abaixo a 1 acima do galeto mais
	 * forte da equipe do jogador mais próximo (até 96 blocos). Sem ninguém por perto: nível 1 a 5.
	 */
	private int nivelPeloTreinadorProximo(ServerLevelAccessor mundo) {
		final Player p = mundo.getNearestPlayer(this, 96);
		int maior = 0;
		if (p != null)
			for (br.galetocraft.captura.EquipeTreinador.Guardado g : br.galetocraft.captura.EquipeTreinador.de(p).equipe())
				maior = Math.max(maior, g.individuo().nivel());
		if (maior <= 0)
			return 1 + getRandom().nextInt(5);
		return Math.max(1, Math.min(100, maior - 3 + getRandom().nextInt(5)));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {
		super.addAdditionalSaveData(saida);
		individuo().salvar(saida.child("galeto"));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {
		super.readAdditionalSaveData(entrada);
		entrada.child("galeto").map(Individuo::ler).ifPresent(ind -> this.individuo = ind);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0f));
		this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
	}

	// ---- sons (por enquanto, os da galinha) ----
	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.CHICKEN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource fonte) {
		return SoundEvents.CHICKEN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CHICKEN_DEATH;
	}

	// ---- GeckoLib: animações da espécie ----
	/** Controlador das animações disparadas pelo servidor (Rinha): {@link #ACAO_DOR}. */
	public static final String CONTROLADOR_ACAO = "acao";
	/** Tranco de dor ao apanhar (1,25 s; estudo 3 do Cobblemon, recoil). */
	public static final String ACAO_DOR = "dor";
	/**
	 * Golpe da espécie (1,25 s; o corte cai em ~0,55 s). Só as espécies que já têm a animação "ataque" no arquivo de
	 * animações a tocam (as outras seguem só com a investida): {@link #ESPECIES_COM_ATAQUE}.
	 */
	public static final String ACAO_ATAQUE = "ataque";
	/**
	 * Cocórion (27/11/2026): avança com um corte em X das duas penas-lâmina. Cocórvolt (05/12/2026): o raio da ficha
	 * em arco de asa a asa por cima do chapéu, e a descarga da ponta da asa esticada no adversário (só toca quando a
	 * espécie for registrada em ModEntidades).
	 */
	public static final java.util.Set<String> ESPECIES_COM_ATAQUE = java.util.Set.of("cocorion", "cocorvolt");

	/** Investida da Rinha com o golpe (1,7 s; o corte cai em 1,0 s, a chegada ao alvo): "ataque_investida". */
	public static final String ACAO_INVESTIDA = "ataque_investida";
	/**
	 * Espécies que correm com a animação própria "corrida" quando perseguem um alvo (Cocórion, 27/11/2026: corrida ninja,
	 * braços esticados para trás). As outras correm com o "walk".
	 */
	public static final java.util.Set<String> ESPECIES_COM_CORRIDA = java.util.Set.of("cocorion");

	/** Toca o golpe da espécie, se ela tiver um (servidor → todos os clientes). */
	public void golpear() {
		if (ESPECIES_COM_ATAQUE.contains(especie()))
			triggerAnim(CONTROLADOR_ACAO, ACAO_ATAQUE);
	}

	/** Toca a investida com golpe da espécie (Rinha), se ela tiver uma. */
	public void investirComGolpe() {
		if (ESPECIES_COM_ATAQUE.contains(especie()))
			triggerAnim(CONTROLADOR_ACAO, ACAO_INVESTIDA);
	}

	@Override
	public boolean doHurtTarget(net.minecraft.server.level.ServerLevel mundo, net.minecraft.world.entity.Entity alvo) {
		golpear();
		return super.doHurtTarget(mundo, alvo);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controladores) {
		final String id = especie();
		final RawAnimation parado = RawAnimation.begin().thenLoop("animation." + id + ".idle");
		final RawAnimation andando = RawAnimation.begin().thenLoop("animation." + id + ".walk");
		// na Rinha, a parada de briga (laço de 2 s, mais intensa, corpo para a frente)
		final RawAnimation briga = RawAnimation.begin().thenLoop("animation." + id + ".briga");

		// correndo atrás de um alvo (agressivo, sincronizado pelo Minecraft): a corrida própria da espécie, se tiver
		final RawAnimation correndo = ESPECIES_COM_CORRIDA.contains(id) ? RawAnimation.begin().thenLoop("animation." + id + ".corrida") : andando;

		// 5 ticks de transição entre parado, andando e briga (o Cobblemon usa 5 a 10)
		controladores.add(new AnimationController<GaloEntity>("movimento", 5,
				teste -> teste.setAndContinue(teste.isMoving() ? (isAggressive() ? correndo : andando) : emRinha() ? briga : parado)));
		// ações por cima do movimento: só tocam quando o servidor manda (triggerAnim)
		// transição 0 (05/12/2026): com transição > 0 o GeckoLib 5 põe, DEPOIS da ação, um trecho que leva os ossos dela
		// de volta à pose de modelagem (asas abertas em T), por cima do movimento — no fim do golpe do Cocórvolt a asa
		// fazia um V por cima do chapéu e o raio reaparecia apagado. O golpe e a dor já começam na pose da briga.
		controladores.add(new AnimationController<GaloEntity>(CONTROLADOR_ACAO, 0, teste -> PlayState.STOP)
				.triggerableAnim(ACAO_DOR, RawAnimation.begin().thenPlay("animation." + id + ".dor"))
				.triggerableAnim(ACAO_ATAQUE, RawAnimation.begin().thenPlay("animation." + id + ".ataque"))
				.triggerableAnim(ACAO_INVESTIDA, RawAnimation.begin().thenPlay("animation." + id + ".ataque_investida")));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}
}
