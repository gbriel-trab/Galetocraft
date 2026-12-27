package br.galetocraft.vila;

import java.util.Optional;
import java.util.function.BiConsumer;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.Trio;
import br.galetocraft.registro.ModEntidades;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Gente das vilas e da estrada: quem vende e quem mora. Não leva dano, não é empurrada e não é gravada com o mundo: quem
 * lembra dela é a banca ou a porta que a chamou. O que ela faz durante o dia fica em {@link Vilas}, e o que ela vende, no
 * pacote comercio.
 */
public class PovoEntity extends GenteEntity {
	private static final EntityDataAccessor<String> OFICIO = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> CORPO = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.INT);
	/** {@link Pessoa#cara} */
	private static final EntityDataAccessor<String> CARA = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Byte> ESTADO = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.BYTE);
	/** O que ela está dizendo (vazio = calada). Vai pronto, na língua de cada um: é um Component. */
	private static final EntityDataAccessor<Component> FALA = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.COMPONENT);
	/** O meio da praça da vila do aprendiz: com ele, o computador de cada um sabe que roupa mostrar. Vazio em todos os outros. */
	private static final EntityDataAccessor<Optional<BlockPos>> PRACA = SynchedEntityData.defineId(PovoEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
	private static final int SENTADO = 1, ACENANDO = 2, TRABALHANDO = 4, GESTICULANDO = 8, LANTERNA = 16, CAIDO = 32, SEM_CARGA = 64;
	private static final int TICKS_FALA = 100;
	/** Quanto do tombo passa num tick, no computador de cada um. */
	private static final float TOMBA = 0.22f;

	/** A gente do povo: em cima de um tapete ainda passa por baixo de uma viga a dois blocos do chão. */
	public static final float LARGO = 0.6f, ALTO = 1.9f;
	public static final EntityType<PovoEntity> TIPO = ModEntidades.registrar("povo",
			EntityType.Builder.<PovoEntity>of(PovoEntity::new, MobCategory.MISC).sized(LARGO, ALTO).fireImmune().noSave().noLootTable().clientTrackingRange(6));

	/** O que acontece quando alguém clica numa pessoa: quem cuida é o comércio. */
	public static BiConsumer<ServerPlayer, PovoEntity> aoClicar = (jogador, pessoa) -> {};

	private int falando;
	/** Só no computador de cada um: 0 = em pé, 1 = de cara no chão, neste tick e no de antes. */
	private float tombo, tomboAntes;
	private String estilo = "";
	private @Nullable BlockPos vila;
	/** O dia dela na vila; null = quem cuida dela é outra parte do jogo. */
	@Nullable Rotina rotina;

	public PovoEntity(EntityType<? extends PovoEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	public static void registrar() {
		FabricDefaultAttributeRegistry.register(TIPO, criarAtributos());
	}

	protected static AttributeSupplier.Builder criarAtributos() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24);
	}

	@Override
	protected PathNavigation createNavigation(Level mundo) {
		return PassoDeGente.navegacao(this, mundo);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(OFICIO, Oficio.MORADOR.id());
		b.define(CORPO, 0);
		b.define(CARA, "");
		b.define(ESTADO, (byte) 0);
		b.define(FALA, Component.empty());
		b.define(PRACA, Optional.empty());
	}

	// ---------------------------------------------------------------- quem é

	public Oficio oficio() {
		return Oficio.de(entityData.get(OFICIO));
	}

	/** Qual dos corpos do ofício (0 em diante). */
	public int corpo() {
		return entityData.get(CORPO);
	}

	/** {@link Pessoa#cara} */
	public String cara() {
		return entityData.get(CARA);
	}

	/** De que povo do mundo ela é; vazio = a gente de sempre. */
	public String povo() {
		return Pessoa.povo(cara());
	}

	/** Define quem ela é. O nome é nome de gente ("Dona Zefa") e aparece quando se olha para ela. */
	public void definir(Pessoa quem) {
		entityData.set(OFICIO, quem.oficio().id());
		entityData.set(CORPO, Math.floorMod(quem.corpo(), quem.oficio().corpos));
		entityData.set(CARA, quem.cara());
		setCustomName(quem.nome());
	}

	/** Alguém da gente de sempre. */
	public void definir(Oficio oficio, int corpo, Component nome) {
		definir(new Pessoa(oficio, corpo, "", nome));
	}

	/** A que vila ela pertence: o estilo dela e o meio da praça. */
	public void morar(String estilo, BlockPos vila) {
		this.estilo = estilo;
		this.vila = vila.immutable();
		if (Aprendizes.ehAprendiz(cara()))
			entityData.set(PRACA, Optional.of(this.vila));
	}

	/** {@link #PRACA} */
	public Optional<BlockPos> pracaDoAprendiz() {
		return entityData.get(PRACA);
	}

	/** O estilo da vila dela; vazio = de passagem. Só no servidor. */
	public String estilo() {
		return estilo;
	}

	/** O meio da praça da vila dela; null = de passagem. Só no servidor. */
	public @Nullable BlockPos vila() {
		return vila;
	}

	// ---------------------------------------------------------------- pose e fala

	private boolean estado(int marca) {
		return (entityData.get(ESTADO) & marca) != 0;
	}

	private void estado(int marca, boolean sim) {
		final int e = entityData.get(ESTADO);
		entityData.set(ESTADO, (byte) (sim ? e | marca : e & ~marca));
	}

	/** Sentada num assento de 0,45 bloco (degrau, banco, cadeira): ponha-a no chão, no lugar do assento, já virada para a frente. */
	public void sentar(boolean sim) {
		if (sim) {
			getNavigation().stop();
			setDeltaMovement(Vec3.ZERO);
			yBodyRot = getYRot();
		}
		estado(SENTADO, sim);
	}

	public boolean sentado() {
		return estado(SENTADO);
	}

	public void acenar(boolean sim) {
		estado(ACENANDO, sim);
	}

	public boolean acenando() {
		return estado(ACENANDO);
	}

	/** Mexendo as mãos no balcão. */
	public void trabalhar(boolean sim) {
		estado(TRABALHANDO, sim);
	}

	public boolean trabalhando() {
		return estado(TRABALHANDO);
	}

	/** De prosa: fala com a mão, mesmo sem balão. */
	public void gesticular(boolean sim) {
		estado(GESTICULANDO, sim);
	}

	public boolean gesticulando() {
		return estado(GESTICULANDO);
	}

	/** Leva uma lanterna acesa na mão que estiver livre: a do povo dela ({@link PovoDoMundo#lanterna}). */
	public void deLanterna(boolean sim) {
		estado(LANTERNA, sim);
	}

	public boolean deLanterna() {
		return estado(LANTERNA);
	}

	/** Tropeça e fica de cara no chão; falso = levanta. */
	public void cair(boolean sim) {
		if (sim)
			getNavigation().stop();
		estado(CAIDO, sim);
	}

	public boolean caido() {
		return estado(CAIDO);
	}

	/** Quanto do tombo já foi: 0 = em pé, 1 = de cara no chão. */
	public float tombo(float parcial) {
		return Mth.lerp(parcial, tomboAntes, tombo);
	}

	/** Larga o que levava às costas; falso = pega de volta. */
	public void largarCarga(boolean sim) {
		estado(SEM_CARGA, sim);
	}

	public boolean semCarga() {
		return estado(SEM_CARGA);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			tomboAntes = tombo;
			tombo = Mth.approach(tombo, caido() ? 1 : 0, TOMBA);
		}
	}

	/** Diz algo num balão por cima da cabeça, por cinco segundos. */
	public void dizer(Component o) {
		entityData.set(FALA, o);
		falando = TICKS_FALA;
	}

	/** O que ela está dizendo agora (vazio = calada). */
	public Component fala() {
		return entityData.get(FALA);
	}

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (falando > 0 && --falando == 0)
			entityData.set(FALA, Component.empty());
		if (rotina != null)
			rotina.tick(mundo);
	}

	/** De qualquer jeito que ela suma (entrou em casa, a casa acabou, ninguém mais por perto), o galeto dela vai junto. */
	@Override
	public void onRemoval(Entity.RemovalReason motivo) {
		super.onRemoval(motivo);
		if (rotina != null && rotina.compadre != null)
			rotina.compadre.sumir(false);
	}

	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer s) {
			if (rotina != null)
				rotina.conversar(s);
			if (Trio.clicou(s, this))
				return InteractionResult.SUCCESS;
			if (rotina != null && Quadro.clicou(s, this))
				return InteractionResult.SUCCESS;
			if (rotina instanceof Fotografo f && f.clicou(s))
				return InteractionResult.SUCCESS;
			if (rotina instanceof Aprendiz a)
				Aprendizes.clicar(s, a);
			else
				aoClicar.accept(s, this);
		}
		return InteractionResult.SUCCESS;
	}

	/** Sentada ou passando por uma porta, quem a leva é a {@link Rotina}: um pulo que ficou pela metade não a carrega pelo ar. */
	@Override
	public void travel(Vec3 vontade) {
		if (isNoGravity()) {
			if (!level().isClientSide())
				getMoveControl().setWait();
		} else if (!GaloEntity.quieto(this, vontade))
			super.travel(vontade);
	}

	/** Quem está no criativo também tira do mundo uma pessoa que não quer ali. */
	@Override
	protected boolean atinge(DamageSource fonte) {
		return super.atinge(fonte) || fonte.isCreativePlayer();
	}

	@Override
	protected void tickHeadTurn(float giro) {
		if (sentado()) // só a cabeça acompanha quem chega
			yHeadRot = yBodyRot + Mth.clamp(Mth.wrapDegrees(yHeadRot - yBodyRot), -70, 70);
		else
			super.tickHeadTurn(giro);
	}
}
