package br.galetocraft.entidade;

import java.util.EnumSet;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.state.AnimationTest;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Galo do Galetocraft: serve para todas as espécies. O id da espécie vem do tipo da entidade (galetocraft:&lt;id&gt;) e
 * escolhe o modelo, a textura e as animações "animation.&lt;id&gt;.&lt;nome&gt;" de
 * geckolib/animations/entity/&lt;id&gt;.animation.json (geradas por ferramentas/animacao/gerar.py).
 * <p>
 * Neutro: passeia, olha os jogadores, dorme à noite e revida quando é atacado.
 *
 * <h2>Animação (no estilo do Cobblemon; ver docs/animacao/ESTUDO_ANIMACAO_COBBLEMON.md)</h2>
 * Três controladores, na ordem em que o GeckoLib os aplica:
 * <ol>
 *   <li><b>movimento</b>: a "pose" do momento, em laço: ground_idle, ground_walk, ground_run, battle_idle ou sleep.
 *       O andar e o correr tocam na velocidade certa para o pé não patinar: a animação foi feita para a velocidade
 *       de passeio/perseguição desta espécie, e aqui ela acelera ou desacelera conforme a velocidade de verdade.
 *       Parado, de vez em quando dispara uma mania (quirk) no controlador de ação, como o Cobblemon faz.</li>
 *   <li><b>piscar</b>: blink a cada 2 a 8 s (às vezes piscada dupla), nunca dormindo nem desmaiado.</li>
 *   <li><b>acao</b> (ADITIVO: soma por cima do que o movimento estiver fazendo, então o galo continua respirando ou
 *       andando por baixo do golpe): cry, physical, special, status, recoil, faint e as manias. Disparado pelo
 *       servidor ({@link #triggerAnim}) e sincronizado com quem está vendo.</li>
 * </ol>
 * O olhar (cabeça e pescoço seguindo o alvo) é somado depois de tudo, no renderer.
 */
public class GaloEntity extends PathfinderMob implements GeoEntity {
	/** Nome do controlador de ações e das animações que ele dispara. */
	public static final String ACAO = "acao";
	public static final String GRITO = "grito", FISICO = "fisico", ESPECIAL = "especial", STATUS = "status",
			DANO = "dano", DESMAIO = "desmaio", CISCAR = "ciscar", SACUDIR = "sacudir", OLHAR = "olhar";
	private static final String[] MANIAS = {CISCAR, SACUDIR, OLHAR};

	/** Modificadores de velocidade dos objetivos (passear e perseguir): o gerador de animação usa os mesmos. */
	public static final double MOD_PASSEIO = 0.8, MOD_PERSEGUIR = 1.2;
	/**
	 * Velocidade real no chão, em blocos/s, para um mob com velocidade s = atributo × modificador: v = K · s².
	 * (Mob.setSpeed também põe zza = s; o LivingEntity acelera s·zza·0,98 por tick com atrito 0,6·0,91.)
	 */
	public static final double K_VELOCIDADE = 20 * 0.98 / (1 - 0.6 * 0.91);
	/** A queda do desmaio (faint, 2 s) precisa de tempo na tela: a morte dura 40 ticks em vez de 20. */
	private static final int TICKS_DESMAIO = 40;

	private static final EntityDataAccessor<Boolean> DORMINDO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BOOLEAN);

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	// servidor: qual ação está tocando, para uma reação menor não cortar uma maior (o dano não corta o desmaio etc.)
	private int acaoAte, prioridadeAcao, ataques;
	// cliente: relógios do piscar e das manias (em ticks de idade do animável)
	private double proximoPiscar = -1, proximaMania = -1;

	public GaloEntity(EntityType<? extends GaloEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	public static AttributeSupplier.Builder criarAtributos(double vida, double velocidade, double dano) {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, vida)
				.add(Attributes.MOVEMENT_SPEED, velocidade)
				.add(Attributes.ATTACK_DAMAGE, dano)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	/** Id da espécie (o caminho do id do tipo). */
	public String especie() {
		return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder dados) {
		super.defineSynchedData(dados);
		dados.define(DORMINDO, false);
	}

	public boolean isDormindo() {
		return this.entityData.get(DORMINDO);
	}

	public void setDormindo(boolean dormindo) {
		this.entityData.set(DORMINDO, dormindo);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, MOD_PERSEGUIR, false));
		this.goalSelector.addGoal(2, new DormirGoal(this));
		this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, MOD_PASSEIO));
		this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0f));
		this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
	}

	// ---- sons (por enquanto, os da galinha) ----
	@Override
	protected SoundEvent getAmbientSound() {
		return isDormindo() ? null : SoundEvents.CHICKEN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource fonte) {
		return SoundEvents.CHICKEN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CHICKEN_DEATH;
	}

	// ---- ações disparadas pelo servidor ----

	/**
	 * Dispara uma ação no controlador aditivo, se nenhuma mais importante estiver tocando.
	 *
	 * @param ticks      quanto a animação dura (para saber quando ela acabou)
	 * @param prioridade desmaio 4 &gt; dano 3 &gt; golpes 2 &gt; canto e status 1
	 */
	protected void acionar(String acao, int ticks, int prioridade) {
		if (level().isClientSide())
			return;

		if (this.tickCount < this.acaoAte && prioridade < this.prioridadeAcao)
			return;

		this.acaoAte = this.tickCount + ticks;
		this.prioridadeAcao = prioridade;
		triggerAnim(ACAO, acao);
	}

	@Override
	public boolean doHurtTarget(ServerLevel mundo, Entity alvo) {
		final boolean acertou = super.doHurtTarget(mundo, alvo);

		// a cada quatro golpes, um especial: variedade na luta (por enquanto o efeito é o mesmo)
		if (acertou) {
			if (++this.ataques % 4 == 0)
				acionar(ESPECIAL, 36, 2);
			else
				acionar(FISICO, 22, 2);
		}

		return acertou;
	}

	@Override
	public void setTarget(LivingEntity alvo) {
		final boolean novo = alvo != null && getTarget() == null;
		super.setTarget(alvo);

		// entrou em combate: exibe-se (status) antes de partir para cima, se nada mais estiver tocando
		if (novo)
			acionar(STATUS, 32, 1);
	}

	@Override
	public void playAmbientSound() {
		super.playAmbientSound();

		// metade das vezes o som vem com o canto inteiro (só parado, acordado e fora de combate)
		if (!level().isClientSide() && !isDormindo() && getTarget() == null && getNavigation().isDone() && getRandom().nextBoolean())
			acionar(GRITO, 40, 1);
	}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float dano) {
		final boolean feriu = super.hurtServer(mundo, fonte, dano);

		if (feriu) {
			setDormindo(false);

			if (isAlive())
				acionar(DANO, 14, 3);
		}

		return feriu;
	}

	@Override
	public void die(DamageSource fonte) {
		super.die(fonte);
		setDormindo(false);
		acionar(DESMAIO, TICKS_DESMAIO, 4);
	}

	/** Igual ao do LivingEntity, mas com tempo para a animação de desmaio (o renderer não gira o corpo de lado). */
	@Override
	protected void tickDeath() {
		++this.deathTime;

		if (this.deathTime >= TICKS_DESMAIO && !level().isClientSide() && !isRemoved()) {
			level().broadcastEntityEvent(this, (byte) 60);
			remove(Entity.RemovalReason.KILLED);
		}
	}

	// ---- GeckoLib ----
	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controladores) {
		final String p = "animation." + especie() + ".";
		final RawAnimation parado = RawAnimation.begin().thenLoop(p + "ground_idle");
		final RawAnimation andando = RawAnimation.begin().thenLoop(p + "ground_walk");
		final RawAnimation correndo = RawAnimation.begin().thenLoop(p + "ground_run");
		final RawAnimation emGuarda = RawAnimation.begin().thenLoop(p + "battle_idle");
		final RawAnimation dormindo = RawAnimation.begin().thenLoop(p + "sleep");

		controladores.add(new AnimationController<GaloEntity>("movimento", 6,
				teste -> movimento(teste, parado, andando, correndo, emGuarda, dormindo)));

		controladores.add(new AnimationController<GaloEntity>("piscar", 0, this::piscar)
				.receiveTriggeredAnimations()
				.triggerableAnim("piscar", RawAnimation.begin().thenPlay(p + "blink")));

		controladores.add(new AnimationController<GaloEntity>(ACAO, 0, teste -> PlayState.STOP)
				.additiveAnimations()
				.triggerableAnim(GRITO, RawAnimation.begin().thenPlay(p + "cry"))
				.triggerableAnim(FISICO, RawAnimation.begin().thenPlay(p + "physical"))
				.triggerableAnim(ESPECIAL, RawAnimation.begin().thenPlay(p + "special"))
				.triggerableAnim(STATUS, RawAnimation.begin().thenPlay(p + "status"))
				.triggerableAnim(DANO, RawAnimation.begin().thenPlay(p + "recoil"))
				.triggerableAnim(DESMAIO, RawAnimation.begin().thenPlayAndHold(p + "faint"))
				.triggerableAnim(CISCAR, RawAnimation.begin().thenPlay(p + "quirk_ciscar"))
				.triggerableAnim(SACUDIR, RawAnimation.begin().thenPlay(p + "quirk_sacudir"))
				.triggerableAnim(OLHAR, RawAnimation.begin().thenPlay(p + "quirk_olhar")));
	}

	/** Escolhe a pose em laço e acerta a velocidade da passada com a velocidade real. */
	private PlayState movimento(AnimationTest<GaloEntity> teste, RawAnimation parado, RawAnimation andando,
			RawAnimation correndo, RawAnimation emGuarda, RawAnimation dormindo) {
		if (isDeadOrDying()) {
			teste.setControllerSpeed(1);
			return teste.setAndContinue(parado);
		}

		if (isDormindo()) {
			teste.setControllerSpeed(1);
			return teste.setAndContinue(dormindo);
		}

		// walkAnimation.speed() = min(distância por tick × 4, 1), já suavizado pelo jogo: × 5 = blocos por segundo
		final float passada = this.walkAnimation.speed(teste.getDataOrDefault(DataTickets.PARTIAL_TICK, 0f));
		final double velocidade = passada * 5.0;
		final double atributo = getAttributeValue(Attributes.MOVEMENT_SPEED);
		final double vAndar = K_VELOCIDADE * atributo * atributo * MOD_PASSEIO * MOD_PASSEIO;
		final double vCorrer = K_VELOCIDADE * atributo * atributo * MOD_PERSEGUIR * MOD_PERSEGUIR;

		if (passada < 0.05f) {
			teste.setControllerSpeed(1);

			if (isAggressive())
				return teste.setAndContinue(emGuarda);

			mania(teste);
			return teste.setAndContinue(parado);
		}

		this.proximaMania = -1;
		final boolean corre = isAggressive() || velocidade > 0.5 * (vAndar + vCorrer);
		final double referencia = corre ? vCorrer : vAndar;
		teste.setControllerSpeed((float) Math.clamp(velocidade / Math.max(referencia, 1e-3), 0.5, 1.8));
		return teste.setAndContinue(corre ? correndo : andando);
	}

	/** Parado e à toa: de 8 a 30 s, uma mania (ciscar, sacudir as penas, olhar em volta), como os quirks do Cobblemon. */
	private void mania(AnimationTest<GaloEntity> teste) {
		final double agora = teste.renderState().getAnimatableAge();

		if (this.proximaMania < 0) {
			this.proximaMania = agora + 160 + getRandom().nextInt(440);
			return;
		}

		final AnimationController<GaloEntity> acao = teste.manager().getAnimationControllers().get(ACAO);

		if (agora >= this.proximaMania && acao != null && !acao.isPlayingTriggeredAnimation()) {
			teste.manager().tryTriggerAnimation(ACAO, MANIAS[getRandom().nextInt(MANIAS.length)]);
			this.proximaMania = agora + 160 + getRandom().nextInt(440);
		}
	}

	/** Pisca a cada 2 a 8 s; uma em cada seis vezes, piscada dupla. */
	private PlayState piscar(AnimationTest<GaloEntity> teste) {
		final double agora = teste.renderState().getAnimatableAge();

		if (teste.controller().isPlayingTriggeredAnimation() && !teste.controller().hasAnimationFinished())
			return PlayState.CONTINUE;

		if (this.proximoPiscar < 0 || isDormindo() || isDeadOrDying()) {
			this.proximoPiscar = agora + 40 + getRandom().nextInt(120);
			return PlayState.STOP;
		}

		if (agora < this.proximoPiscar)
			return PlayState.STOP;

		this.proximoPiscar = agora + (getRandom().nextInt(6) == 0 ? 5 : 40 + getRandom().nextInt(120));
		teste.controller().triggerAnimation("piscar");
		return PlayState.CONTINUE;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.cache;
	}

	/**
	 * À noite, parado e sem alvo, o galo dorme (pose sleep): para de andar e de olhar em volta. Acorda de manhã, ao
	 * levar dano ou quando arruma briga (a perseguição tem prioridade maior e interrompe o sono).
	 */
	static class DormirGoal extends Goal {
		private final GaloEntity galo;

		DormirGoal(GaloEntity galo) {
			this.galo = galo;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return podeDormir() && this.galo.getRandom().nextInt(reducedTickDelay(400)) == 0;
		}

		@Override
		public boolean canContinueToUse() {
			return podeDormir();
		}

		private boolean podeDormir() {
			return this.galo.level().isDarkOutside() && this.galo.getTarget() == null && this.galo.getLastHurtByMob() == null
					&& this.galo.onGround() && !this.galo.isInWater();
		}

		@Override
		public void start() {
			this.galo.getNavigation().stop();
			this.galo.setDormindo(true);
		}

		@Override
		public void stop() {
			this.galo.setDormindo(false);
		}
	}
}
