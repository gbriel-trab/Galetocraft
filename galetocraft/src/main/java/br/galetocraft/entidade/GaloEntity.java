package br.galetocraft.entidade;

import br.galetocraft.efeito.Miudos;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.casa.Montaria;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.ninho.Anilha;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.spawn.Lugares;
import br.galetocraft.spawn.NiveisDoMato;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.LoopType;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.animation.state.AnimationTest;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Um galeto: serve para todas as espécies. O id vem do tipo da entidade (galetocraft:&lt;id&gt;) e escolhe o modelo, a
 * textura e as animações "animation.&lt;id&gt;.&lt;clipe&gt;".
 * <p>
 * Comportamento: manso; passeia, olha os jogadores, dorme à noite e, se um jogador bate nele, foge sem se machucar
 * ({@link FugirGoal}). As espécies que voam ({@link Animacoes.Ficha#voa}) também dão voos curtos.
 * <p>
 * Cada galo é um {@link Individuo} (nível, sexo, Sangue) da espécie do banco vigente ({@link DadosGaletocraft}).
 * Os dados dele (status, Sangue, golpes) só aparecem para o treinador depois de capturado, na tela da Equipe.
 *
 * <h2>Animação</h2>
 * Todos os clipes de um galeto ficam em geckolib/animations/entity/&lt;id&gt;.animation.json, feitos por
 * ferramentas/animacao/mestre a partir do esqueleto dele. Quatro controladores, na ordem em que o GeckoLib os aplica:
 * <ol>
 *   <li><b>movimento</b>: a pose do momento, em laço: idle, virar, walk, trote, corrida, briga, dormir, voo, dança. O andar e o
 *       correr tocam na velocidade do chão, para o pé não patinar ({@link Animacoes.Ficha#andar}).</li>
 *   <li><b>piscar</b>: a cada 2 a 8 s, nunca dormindo nem desmaiado.</li>
 *   <li><b>acao</b>: um gesto de corpo inteiro, uma vez: os golpes, a dor, a esquiva, o desmaio, o trabalho, ciscar, a entrada
 *       em cena e os que só uma espécie tem. Substitui o movimento enquanto toca.</li>
 *   <li><b>vida</b> (ADITIVO: soma por cima do que estiver tocando): canto curto, bocejo, olhar em volta e as versões somadas da
 *       dor e do ataque, para o galo continuar andando enquanto apanha ou bate.</li>
 * </ol>
 * No desenho (GaloRenderer), a passagem de um movimento para o outro é amaciada (client.movimento.Maciez) e o olhar (cabeça e
 * pescoço seguindo o alvo) é somado depois de tudo.
 */
public class GaloEntity extends PathfinderMob implements GeoEntity, ContainerUser {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private Individuo individuo;
	/** Está numa Rinha agora (parado, invulnerável, não pode ser capturado no mundo). */
	private boolean emRinha;

	/** Pose do momento, sincronizada: {@link #NORMAL}, {@link #DORMINDO}, {@link #VOANDO}, {@link #DESMAIADO}, {@link #LEVANTANDO}, {@link #ASSUSTADO} ou {@link #DEITADO}. */
	private static final EntityDataAccessor<Byte> SITUACAO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	private static final byte NORMAL = 0, DORMINDO = 1, VOANDO = 2, DESMAIADO = 3, LEVANTANDO = 4, ASSUSTADO = 5, DEITADO = 6, EM_CINZAS = 7, RENASCENDO = 8;
	/** Tick em que a situação de agora começou (nos dois lados). */
	private int situacaoDesde;

	/** O que ele está fazendo no mundo ({@link Papel}), sincronizado. */
	private static final EntityDataAccessor<Byte> PAPEL = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);

	/** Quem é este chefe ("dono:vagalo"); vazio em quem não é um. */
	private static final EntityDataAccessor<String> CHEFE = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.STRING);
	/** A casa que anda, sentada feito casa: {@link FeitoCasa}. */
	private static final EntityDataAccessor<Byte> CASA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** O nível dele, para o cliente mostrar a quem mira nele (0 = ainda não chegou). Acompanha o indivíduo a cada tick. */
	private static final EntityDataAccessor<Integer> NIVEL = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.INT);
	/** A anilha que ele tem no pé: 0 = nenhuma; senão, o lugar dela em {@link Anilha} mais um. */
	private static final EntityDataAccessor<Byte> ANILHA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** O arrasta-pé, sincronizado: {@link #SEM_DANCA}, {@link #DANCA_ABRE} (quem abre o passo) ou {@link #DANCA_PAR} (o espelho dele). */
	private static final EntityDataAccessor<Byte> VESTE = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** O que o enfeita e não é da Rinha, somado: a purpurina e a sela. */
	private static final EntityDataAccessor<Byte> ENFEITES = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	private static final int COM_PURPURINA = 1, COM_SELA = 2;
	private static final EntityDataAccessor<Byte> DANCA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	public static final byte SEM_DANCA = 0, DANCA_ABRE = 1, DANCA_PAR = 2;
	/** O que ele leva em cima da cabeça enquanto trabalha, sincronizado (vazio = nada). */
	private static final EntityDataAccessor<ItemStack> CARGA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.ITEM_STACK);
	/** O ofício em que ele está, sincronizado: o lugar dele em {@link Talento} mais um (0 = nenhum), se já é mestre nisso e se é o galeto do dia. */
	private static final EntityDataAccessor<Byte> OFICIO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	private static final int QUAL_OFICIO = 15, E_MESTRE = 16, DO_DIA = 32;
	/** O que ele quer dizer a quem olha, num balão em cima da cabeça: 0 = nada ({@link #pedir}). */
	private static final EntityDataAccessor<Byte> PEDE = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** Como ele anda quando tem o que fazer, sincronizado: {@link #AJUDA} = é o companheiro de alguém e anda ao lado da pessoa; {@link #COM_PRESSA} = está correndo. */
	private static final EntityDataAccessor<Byte> AO_LADO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** Quer briga com quem passar ({@link br.galetocraft.mato.Bravos}). Todos veem: a mira avisa e o corpo fica corado. */
	private static final EntityDataAccessor<Boolean> BRAVO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BOOLEAN);
	private static final byte AJUDA = 1, COM_PRESSA = 2;
	/** O nome que ele ganhou no mato ({@link br.galetocraft.mato.Famosos}), guardado como em {@link br.galetocraft.captura.Apelidos}; vazio = nenhum. */
	private static final EntityDataAccessor<String> APELIDO = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.STRING);
	/** Sincronizado: está numa briga com outro galeto ({@link #BRIGANDO}), ou acabou de sair de uma e ainda está {@link #CANSADO cansado}. */
	private static final EntityDataAccessor<Byte> BRIGA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	private static final byte BRIGANDO = 1, CANSADO = 2;
	/** Uma volta da dança (6 s), igual em todas as espécies, e a passagem de um clipe para o outro dentro do GeckoLib, em ticks: nenhuma, porque quem emenda é o desenho (client.movimento.Maciez). */
	public static final int COMPASSO = 120, PASSAGEM = 0;

	/** Modificadores de velocidade dos objetivos: o passeio de cada espécie sai de {@link #modPasseio()}. */
	public static final double MOD_PASSEIO = 0.8, MOD_PERSEGUIR = 1.2;
	/**
	 * Velocidade real no chão, em blocos/s, para um mob com velocidade s = atributo × modificador: v = K · s².
	 * (Mob.setSpeed também põe zza = s; o LivingEntity acelera s·zza·0,98 por tick com atrito 0,6·0,91.)
	 */
	public static final double K_VELOCIDADE = 20 * 0.98 / (1 - 0.6 * 0.91);
	/** Em quantas vezes o ritmo do clipe ele passeia, e até quantas os passos aceleram: acima disso as pernas viram um borrão. */
	private static final double PASSEIO = 1.2, PASSO_MAX = 1.9;
	/** A queda do desmaio (2 s) precisa de tempo na tela: a morte dura 40 ticks em vez de 20. */
	private static final int TICKS_DESMAIO = 40;
	/** As estrelas aparecem quando a cabeça chega ao chão; as penas voam enquanto ele se sacode (ticks do desmaio e do levantar). */
	private static final int ESTRELAS_EM = 26, ESTRELAS = 4, SACODE_DE = 34, SACODE_ATE = 54;

	// servidor: qual ação está tocando, para uma reação menor não cortar uma maior (o canto não corta o golpe)
	private int acaoAte, prioridadeAcao;
	/** Quanto dura a corrida para o mato, no máximo, e a distância de todos em que ele já pode sumir. */
	private static final int TICKS_DESPEDIDA = 200;
	private static final double LONGE_PARA_SUMIR = 24;
	/** Servidor: tick em que quem está indo embora some, longe ou não (0 = não está indo). */
	private int emboraEm;
	/** Servidor: tick em que a cura do Renacocó faz efeito (0 = nenhuma). */
	private int curaEm;
	// cliente: relógios do piscar, das manias e da nuvem do Wukocó (em ticks de idade do animável)
	private double proximoPiscar = -1, proximaMania = -1, paradoDesde = -1;

	/** O cliente também precisa saber que o galeto está numa Rinha, para trocar a parada pela "briga". */
	private static final EntityDataAccessor<Boolean> EM_RINHA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Byte> TURMA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.BYTE);
	/** As pedras acesas da coroa do Alectarion na Rinha: dois bits por elemento (0 apagada, 1 fraca, 2 forte), na ordem de Elemento. */
	private static final EntityDataAccessor<Integer> COROA = SynchedEntityData.defineId(GaloEntity.class, EntityDataSerializers.INT);

	public GaloEntity(EntityType<? extends GaloEntity> tipo, Level mundo) {
		super(tipo, mundo);
		if (nada()) { // para quem é do mar, a água é caminho como outro qualquer
			setPathfindingMalus(PathType.WATER, 0);
			setPathfindingMalus(PathType.WATER_BORDER, 0);
		}
	}

	/** A altura em que ele é desenhado agora, em blocos: maior que a caixa em quem tem a asa erguida por cima dela. */
	public float alturaDoDesenho() {
		return br.galetocraft.registro.ModEntidades.alturaDoDesenho(getType()) * getBbHeight() / getType().getHeight();
	}

	/** É do mar: nada de verdade ({@link Nado}) em vez de boiar como os bichos de terra. */
	public boolean nada() {
		return Nado.sabe(especie());
	}

	/** Está nadando agora. */
	public boolean nadando() {
		return Nado.nadando(this);
	}

	/** Os de terra dão pulinhos para boiar; quem nada só faz isso se afundou além da linha dele. */
	@Override
	public double getFluidJumpThreshold() {
		return nada() ? Nado.linha(this) + 0.3 : super.getFluidJumpThreshold();
	}

	@Override
	public boolean canBreatheUnderwater() {
		return nada() || super.canBreatheUnderwater();
	}

	@Override
	protected PathNavigation createNavigation(Level mundo) {
		return new Caminho(this, mundo);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder dados) {
		super.defineSynchedData(dados);
		dados.define(EM_RINHA, false);
		dados.define(COROA, 0);
		dados.define(SITUACAO, NORMAL);
		dados.define(PAPEL, (byte) Papel.MATO.ordinal());
		dados.define(CHEFE, "");
		dados.define(CASA, (byte) 0);
		dados.define(NIVEL, 0);
		dados.define(ANILHA, (byte) 0);
		dados.define(VESTE, (byte) 0);
		dados.define(ENFEITES, (byte) 0);
		dados.define(DANCA, SEM_DANCA);
		dados.define(CARGA, ItemStack.EMPTY);
		dados.define(OFICIO, (byte) 0);
		dados.define(PEDE, (byte) 0);
		dados.define(AO_LADO, (byte) 0);
		dados.define(BRAVO, false);
		dados.define(APELIDO, "");
		dados.define(BRIGA, (byte) 0);
		dados.define(TURMA, (byte) 1);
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
			individuo = level() instanceof ServerLevelAccessor && dadosEspecie() != null
					? Individuo.novo(dadosEspecie(), getRandom(), NiveisDoMato.sortear(dadosEspecie(), getRandom(), level(), blockPosition()))
					: Individuo.selvagem(dadosEspecie(), getRandom());
		return individuo;
	}

	/** De quantos do mato é a turma que entra na briga com ele, contando com ele (1 = anda sozinho). O cliente também sabe. */
	public int naTurma() {
		return entityData.get(TURMA);
	}

	/** O nível que este computador conhece: no cliente, o que o servidor mandou (0 = ainda nada). */
	public int nivelVisto() {
		return entityData.get(NIVEL);
	}

	public boolean emRinha() {
		return emRinha || entityData.get(EM_RINHA);
	}

	/** Mora num poleiro: manso, não empurra, não entra em nada, não se fere (quem cuida dele é o poleiro). */
	private boolean morador() {
		return papel() == Papel.MORADOR;
	}

	/**
	 * Parado no chão e sem ir a lugar nenhum? Então só de vez em quando se confere se ele ainda tem chão: cair sem sair do lugar, a cada
	 * tick, era metade do que uma vila cheia pesava. Quem é empurrado, anda ou pula deixa de estar quieto na mesma hora.
	 */
	public static boolean quieto(LivingEntity quem, Vec3 vontade) {
		final Vec3 v = quem.getDeltaMovement();
		return !quem.level().isClientSide() && quem.onGround() && !quem.isInLiquid() && vontade.lengthSqr() < 1e-7 && v.horizontalDistanceSqr() < 1e-6 && v.y <= 0
				&& (quem.tickCount + quem.getId()) % 8 != 0;
	}

	@Override
	public void travel(Vec3 vontade) {
		if (morador() && quieto(this, vontade))
			return;
		super.travel(vontade);
		if (!level().isClientSide() && nada() && isInWater() && !isVehicle())
			Nado.boiar(this, vontade);
	}

	/** Servidor: o poleiro está mandando nele agora, e os objetivos dele esperam. */
	private boolean guiado;

	public void guiar(boolean valor) {
		this.guiado = valor;
	}

	public boolean guiado() {
		return this.guiado;
	}

	/** Anda ao lado de alguém para ajudar (servidor): não empurra ninguém, não estraga a roça e deixa a ferramenta passar por ele. */
	public void ajudar(boolean correndo) {
		entityData.set(AO_LADO, correndo ? (byte) (AJUDA | COM_PRESSA) : AJUDA);
	}

	public boolean ajudante() {
		return (entityData.get(AO_LADO) & AJUDA) != 0;
	}

	/** Vai correndo aonde tem de ir, em vez de andar (servidor). */
	public void correr(boolean sim) {
		final byte a = entityData.get(AO_LADO);
		entityData.set(AO_LADO, (byte) (sim ? a | COM_PRESSA : a & ~COM_PRESSA));
	}

	/** Cliente: a mão de quem joga aqui está livre para pegar o companheiro? Com uma ferramenta nela, a mira passa por ele. */
	public static java.util.function.BooleanSupplier maoLivre = () -> true;

	/** O companheiro nunca fica no caminho: nem da ferramenta de quem trabalha ao lado, nem de uma flecha. */
	@Override
	public boolean isPickable() {
		return super.isPickable() && (!ajudante() || level().isClientSide() && maoLivre.getAsBoolean());
	}

	/** Entra na dança ou sai dela (servidor). Quem abre e o par têm clipes espelhados; os dois seguem o relógio do mundo. */
	public void dancar(byte qual) {
		entityData.set(DANCA, qual);
	}

	public byte danca() {
		return entityData.get(DANCA);
	}

	/** É hora de entrar na dança? A passagem da pose de parado termina bem no começo da volta. */
	public static boolean viradaDoCompasso(long hora) {
		return Math.floorMod(hora + PASSAGEM, COMPASSO) == 0;
	}

	/** Neste tick ele está no meio da voltinha (quem abre roda nas batidas 8 e 9; o par, nas 10 e 11)? Parar aí o faria desvirar. */
	public static boolean naVoltinha(long hora, boolean par) {
		final int t = Math.floorMod(hora, COMPASSO), de = par ? 100 : 80;
		return t >= de + 2 && t < de + 19;
	}

	/** O que ele está fazendo no mundo. */
	public Papel papel() {
		return Papel.de(entityData.get(PAPEL));
	}

	public void definirPapel(Papel novo) {
		entityData.set(PAPEL, (byte) novo.ordinal());
		if (novo == Papel.CARGUEIRO)
			this.navigation = br.galetocraft.vila.Estrada.navegacao(this, level(), true);
	}

	/** Que chefe ele é, para {@code chefe.ChefesNoMundo}; vazio se não é nenhum. */
	public String chefe() {
		return entityData.get(CHEFE);
	}

	public void definirChefe(String quem) {
		entityData.set(CHEFE, quem);
	}

	/** Dá para lançar um galeto contra ele agora. */
	public boolean desafiavel() {
		return papel().desafiavel() && disponivel() && !this.preso;
	}

	/** Dá para tentar capturá-lo com a Pena agora: de pé ou, para quem acabou de vencê-lo, tonto no chão. */
	public boolean capturavel() {
		return papel().capturavel() && (disponivel() || papel() == Papel.TONTO && isAlive());
	}

	/** Vivo, de pé e fora da Rinha. */
	private boolean disponivel() {
		return isAlive() && !emRinha() && !isDesmaiado() && !isLevantando();
	}

	/** Preso no feixe da Pena de alguém: o servidor manda ({@code captura.Tentativas}) e quem vê acompanha ({@code FeixeDaPena}). */
	private boolean preso;

	public boolean preso() {
		return this.preso;
	}

	/** O feixe da Pena o segura onde ele está, até no ar: não anda, não cai, não apanha, não some e ninguém mais mexe com ele. */
	public void prender(boolean valor) {
		this.preso = valor;
		getNavigation().stop();
		setDeltaMovement(Vec3.ZERO);
		if (valor && !isDesmaiado()) { // o canto ou o gesto que ele fazia fica pela metade
			stopTriggeredAnim(CONTROLADOR_ACAO, null);
			stopTriggeredAnim(CONTROLADOR_VIDA, null);
			this.acaoAte = this.tickCount;
		}
	}

	@Override
	protected boolean isImmobile() {
		return this.preso || super.isImmobile();
	}

	/** Os clipes de animação da espécie. */
	public Animacoes.Ficha clipes() {
		return Animacoes.de(especie());
	}

	public boolean isDormindo() {
		return entityData.get(SITUACAO) == DORMINDO;
	}

	/** O Cabacocó que se faz de cabana: de pé, ou sentado feito casa, com a luz da janela e dos lampiões acesa ou apagada. */
	public enum FeitoCasa { NAO, ACESA, APAGADA }

	public FeitoCasa feitoCasa() {
		return FeitoCasa.values()[entityData.get(CASA)];
	}

	public void sentarFeitoCasa(FeitoCasa como) {
		entityData.set(CASA, (byte) como.ordinal());
	}

	public boolean isVoando() {
		return entityData.get(SITUACAO) == VOANDO;
	}

	/** Bate asa e deixa de pesar, ou pousa: quem o leva pelo ar é quem chamou ({@link br.galetocraft.chefe.VooCurto}). */
	public void voar(boolean voa) {
		situacao(voa ? VOANDO : NORMAL);
	}

	public boolean isDesmaiado() {
		return entityData.get(SITUACAO) == DESMAIADO || entityData.get(SITUACAO) == EM_CINZAS;
	}

	/** Está saindo do desmaio: levanta e sacode as penas ({@link #levantar}). */
	public boolean isLevantando() {
		return entityData.get(SITUACAO) == LEVANTANDO || entityData.get(SITUACAO) == RENASCENDO;
	}

	/** Deitado de barriga no chão, de olho aberto: descansa, mas não dorme. */
	public boolean isDeitado() {
		return entityData.get(SITUACAO) == DEITADO;
	}

	/** Um jogador acabou de bater nele: está correndo para longe ({@link #assustar}). */
	public boolean isAssustado() {
		return entityData.get(SITUACAO) == ASSUSTADO;
	}

	private void situacao(byte nova) {
		entityData.set(SITUACAO, nova);
	}

	/** Há quantos ticks ele está do jeito que está (caído, levantando, dormindo...). */
	public int ticksNaSituacao() {
		return this.tickCount - this.situacaoDesde;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> dado) {
		super.onSyncedDataUpdated(dado);
		if (SITUACAO.equals(dado))
			this.situacaoDesde = this.tickCount;
		if (PAPEL.equals(dado)) {
			refreshDimensions(); // a montaria conta com a altura de quem está em cima
			cederLugar();
		}
		if (CARGA.equals(dado) && level().isClientSide()) {
			this.cargaDeAntes = this.cargaVista;
			this.cargaVista = levando();
			this.cargaDesde = this.tickCount > 0 ? this.tickCount : -100; // quem já chega carregado não faz a cena
		}
		if (OFICIO.equals(dado) && level().isClientSide()) {
			final byte agora = (byte) (entityData.get(OFICIO) & QUAL_OFICIO);
			if (agora != this.oficioVisto) {
				this.oficioAntes = this.oficioVisto == 0 ? null : Talento.values()[Math.min(this.oficioVisto, Talento.values().length) - 1];
				this.oficioVisto = agora;
				this.oficioDesde = this.tickCount > 0 ? this.tickCount : -100;
			}
		}
		if (VESTE.equals(dado) && level().isClientSide()) {
			this.vestiaAntes = this.vestia;
			this.vestia = vestindo();
			this.vestiuDesde = this.tickCount > 0 ? this.tickCount : -100;
		}
		if (AO_LADO.equals(dado))
			cederLugar();
	}

	/** Dá para pôr um bloco onde está um morador ou um companheiro: ele é que sai. */
	private void cederLugar() {
		this.blocksBuilding = !ajudante() && !morador() && papel() != Papel.COMPANHIA;
	}

	/** Dorme ou acorda agora (o objetivo de dormir faz isso sozinho à noite). */
	public void setDormindo(boolean dormindo) {
		if (dormindo || isDormindo())
			situacao(dormindo ? DORMINDO : NORMAL);
	}

	/** Deita ou se levanta: quem faz isso é só quem manda no corpo dele (o teimoso da estrada, a rede). */
	public void setDeitado(boolean deitado) {
		if (deitado || isDeitado())
			situacao(deitado ? DEITADO : NORMAL);
	}

	/** Abre o bico num bocejo comprido, em pé ou deitado. */
	public void bocejar() {
		tocar(BOCEJAR);
	}

	/** Entra ou sai da Rinha: fica parado e invulnerável enquanto durar. */
	public void definirEmRinha(boolean valor) {
		this.emRinha = valor;
		entityData.set(EM_RINHA, valor);
		acenderCoroa(0);
		situacao(NORMAL);
		setNoAi(valor);
		setInvulnerable(valor);
		getNavigation().stop();
	}

	/** Acende na coroa do Alectarion as pedras dos elementos a que ele se adaptou; 0 apaga todas. */
	public void acenderCoroa(int pedras) {
		entityData.set(COROA, pedras);
	}

	public int coroa() {
		return entityData.get(COROA);
	}

	/** Fim da Rinha: sai da pose de briga, mas continua parado, a salvo e fora do alcance dos outros até a cena acabar. */
	public void descansar() {
		entityData.set(EM_RINHA, false);
	}

	/** Vira a cópia temporária de um galeto da equipe, para a Rinha. */
	public void tornarDoTreinador(Individuo ind) {
		tornarCopia(ind, Papel.EM_CAMPO);
	}

	/** Vira a cópia de um galeto de alguém, com o indivíduo dele: não é salva no mundo e some com a Rinha, o poleiro... */
	public void tornarCopia(Individuo ind, Papel papel) {
		this.individuo = ind;
		definirPapel(papel);
	}

	/**
	 * Põe no mundo a cópia de um galeto de alguém. Ela não é salva: quem a criou guarda a referência (ou o UUID) e a
	 * apaga quando não precisar mais.
	 *
	 * @param giro para onde olha, em graus (yaw)
	 * @return null se a espécie não existe ou se ali não é um pedaço carregado do mundo
	 */
	public static GaloEntity porCopia(ServerLevel mundo, String especie, Individuo ind, Papel papel, Vec3 onde, float giro) {
		final GaloEntity g = criarCopia(mundo, especie, ind, papel);
		if (g == null)
			return null;
		g.snapTo(onde.x, onde.y, onde.z, giro, 0);
		g.setYHeadRot(giro);
		g.setYBodyRot(giro);
		return mundo.addFreshEntity(g) ? g : null;
	}

	/** A cópia de um galeto da equipe de alguém, com o que ele leva à vista. */
	public static GaloEntity porCopia(ServerLevel mundo, br.galetocraft.captura.EquipeTreinador.Guardado quem, Papel papel, Vec3 onde, float giro) {
		final GaloEntity g = porCopia(mundo, quem.especie(), quem.individuo(), papel, onde, giro);
		if (g != null)
			g.vestir(quem.leva());
		return g;
	}

	/** Uma cópia ainda fora do mundo: para quem precisa achar um lugar para ela antes (null se a espécie não existe). */
	public static GaloEntity criarCopia(ServerLevel mundo, String especie, Individuo ind, Papel papel) {
		final Identifier id = br.galetocraft.GaletocraftMod.id(especie);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)
				|| !(BuiltInRegistries.ENTITY_TYPE.getValue(id).create(mundo, EntitySpawnReason.MOB_SUMMONED) instanceof GaloEntity g))
			return null;
		g.tornarCopia(ind.copia(), papel);
		return g;
	}

	/** Cópias não somem por estarem longe do jogador: quem as criou é que as apaga. */
	@Override
	public boolean requiresCustomPersistence() {
		return temporario() || papel() == Papel.REDUTO || this.preso || super.requiresCustomPersistence();
	}

	/**
	 * Vai embora para o mato: corre para longe de quem está perto e some. Daqui em diante ninguém o desafia nem o captura.
	 * Vale para o indomado que perdeu a Rinha, o que foi solto, a visita antiga...
	 */
	public void irEmbora() {
		if (level().isClientSide() || this.preso || papel() == Papel.DESPEDIDA && this.emboraEm > 0)
			return;
		definirPapel(Papel.DESPEDIDA);
		setDormindo(false);
		clearHome(); // quem tinha lugar marcado (o atrevido da estreia) não daria um passo
		getNavigation().stop();
		this.emboraEm = this.tickCount + TICKS_DESPEDIDA;
	}

	/**
	 * O jogo apaga aos poucos quem está a mais de 32 blocos de todo mundo, à vista ou não: o mato se esvaziava sozinho com a pessoa
	 * parada. Aqui ele só some depois de sair das contas dela ({@link br.galetocraft.spawn.Visitas#PERTO}).
	 */
	@Override
	public boolean removeWhenFarAway(double longe) {
		return longe > br.galetocraft.spawn.Visitas.PERTO * br.galetocraft.spawn.Visitas.PERTO;
	}

	/** Servidor: quem o soltou, enquanto ele se despede sem pressa (null = não é o caso). */
	Player soltoPor;

	/** De volta ao mato: canta para quem o soltou, anda para longe, para, olha para trás e some ({@link AdeusGoal}). */
	public void despedirDe(Player dono) {
		irEmbora();
		setInvulnerable(true);
		setShiftKeyDown(true); // vai de mansinho: quem olha vê ele andar, não correr
		this.soltoPor = dono;
		this.emboraEm = this.tickCount + AdeusGoal.LIMITE + 40;
	}

	/** Servidor: acabou de chegar de visita e ainda não sossegou (null = não é o caso). */
	ChegarGoal.Chegada chegada;

	/**
	 * Acabou de chegar de visita: canta (se for de manhã, à noitinha ou raro), anda um pouco e para para ciscar.
	 *
	 * @param rumo para onde anda (null = fica por ali)
	 */
	public void chegar(Vec3 rumo, boolean cantando) {
		this.chegada = new ChegarGoal.Chegada(rumo, cantando);
		this.ambientSoundTime = -getAmbientSoundInterval();
	}

	/** Já andou o que tinha de andar e sossegou? */
	public boolean chegou() {
		return this.chegada == null;
	}

	/** Para onde está, já chegado. */
	public void sossegar() {
		this.chegada = null;
		getNavigation().stop();
	}

	/**
	 * Estava no voo curto, ou caindo dele por causa de um susto: desce agora até o chão (ou a água) embaixo dele. Parado no ar,
	 * a Rinha seria lá em cima.
	 */
	public void pousar() {
		if (!isVoando() && (!isAssustado() || onGround() || isPassenger()))
			return;
		situacao(NORMAL);
		setDeltaMovement(Vec3.ZERO);
		final HitResult chao = level().clip(new ClipContext(position(), position().subtract(0, 24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
		if (chao.getType() != HitResult.Type.MISS)
			setPos(chao.getLocation());
	}

	/** Troca o indivíduo de um galeto do mato (o da estreia, o do reduto, o solto pelo jogador). */
	public void definirIndividuo(Individuo ind) {
		this.individuo = ind;
	}

	/** Está bravo: avança em quem chegar perto. */
	public boolean bravo() {
		return entityData.get(BRAVO);
	}

	/** Fica bravo, ou amansa. */
	public void embravecer(boolean sim) {
		if (sim == bravo())
			return;
		entityData.set(BRAVO, sim);
		if (sim) {
			setDormindo(false);
			br.galetocraft.mato.Bravos.medir(this);
		}
	}

	/** O nome que ele ganhou no mato, ou "". */
	public String apelidoDoMato() {
		return entityData.get(APELIDO);
	}

	public void apelidarNoMato(String apelido) {
		entityData.set(APELIDO, apelido);
		br.galetocraft.mato.Famosos.lembrar(this, apelido);
	}

	/** Está brigando com outro galeto agora. */
	public boolean brigando() {
		return (entityData.get(BRIGA) & BRIGANDO) != 0;
	}

	/** Entra na briga, ou sai dela. */
	public void brigando(boolean sim) {
		final byte b = entityData.get(BRIGA);
		entityData.set(BRIGA, (byte) (sim ? b | BRIGANDO : b & ~BRIGANDO));
		setAggressive(sim);
	}

	/** Acabou de brigar e ainda não descansou. */
	public boolean cansado() {
		return (entityData.get(BRIGA) & CANSADO) != 0;
	}

	/** Servidor: a partir de que tick ele aceita outra briga, com quanto Vigor entraria numa Rinha agora (%) e até quando isso vale. */
	public int briguentoEm;
	private int folego = 100, descansaEm;

	/** Apanhou de outro galeto: por estes ticks, entra numa Rinha com este tanto de Vigor (%). */
	public void cansar(int vigor, int ticks) {
		this.folego = Math.min(this.folego, vigor);
		this.descansaEm = this.tickCount + ticks;
		entityData.set(BRIGA, (byte) (entityData.get(BRIGA) | CANSADO));
	}

	/** Com quanto Vigor ele entraria numa Rinha agora, em %. */
	public int folego() {
		return this.folego;
	}

	private void tomarFolego() {
		if (this.folego >= 100 || this.tickCount < this.descansaEm)
			return;
		this.folego = 100;
		entityData.set(BRIGA, (byte) (entityData.get(BRIGA) & ~CANSADO));
	}

	/** O grito de quem encara alguém. */
	public void encarar() {
		makeSound(getHurtSound(level().damageSources().generic()));
	}

	/** Selvagem = não pertence a treinador nenhum. */
	public boolean selvagem() {
		return !papel().copia();
	}

	/** Só existe enquanto quem o criou cuida dele: não é salvo, não embarca e não muda de dimensão (viraria um segundo galeto). */
	private boolean temporario() {
		return papel().copia() || papel() == Papel.ESTREIA || papel() == Papel.CHEFE || papel() == Papel.VIAJANTE;
	}

	@Override
	public boolean shouldBeSaved() {
		return !temporario() && super.shouldBeSaved();
	}

	/** O Minecraft grava quem está num barco ou carrinho sem perguntar nada a {@link #shouldBeSaved}. */
	@Override
	public boolean saveAsPassenger(ValueOutput saida) {
		return !temporario() && super.saveAsPassenger(saida);
	}

	/** Mudar de dimensão é criar outro igual do outro lado: quem não pode ser salvo some em vez disso, e o de verdade volta ao Bando. */
	@Override
	public Entity teleport(TeleportTransition para) {
		if (!temporario() || para.newLevel() == level())
			return super.teleport(para);
		ejectPassengers();
		discard();
		return null;
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor mundo, DifficultyInstance dificuldade,
			EntitySpawnReason motivo, SpawnGroupData dados) {
		final boolean nasceAgora = individuo == null;
		if (individuo == null && dadosEspecie() != null)
			individuo = Individuo.novo(dadosEspecie(), getRandom(), NiveisDoMato.sortear(dadosEspecie(), getRandom(), mundo, blockPosition()));
		if (nasceAgora && individuo != null)
			individuo.sortearPenaDourada(getRandom(), mundo instanceof ServerLevel m ? br.galetocraft.mundo.LuaCheia.penaDourada(m) : br.galetocraft.mundo.PenaDourada.N.umEm());
		return super.finalizeSpawn(mundo, dificuldade, motivo, dados);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {
		super.addAdditionalSaveData(saida);
		individuo().salvar(saida.child("galeto"));
		if (papel() != Papel.MATO)
			saida.putString("papel", papel().name());
		if (this.emRinha)
			saida.putBoolean("em_rinha", true);
		if (bravo())
			saida.putBoolean("bravo", true);
		if (!apelidoDoMato().isEmpty())
			saida.putString("apelido", apelidoDoMato());
		if (this.turma != null && papel() == Papel.MATO)
			saida.putString("turma", this.turma.toString());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {
		super.readAdditionalSaveData(entrada);
		entrada.child("galeto").map(Individuo::ler).ifPresent(ind -> this.individuo = ind);
		final String papel = entrada.getStringOr("papel", "");
		for (Papel p : Papel.values())
			if (p.name().equals(papel) && !p.copia())
				definirPapel(p == Papel.TONTO ? Papel.DESPEDIDA : p); // a cena do fim não continua: ele só vai embora
		if (this.individuo != null) {
			final int nivel = NiveisDoMato.noMundo(dadosEspecie(), this.individuo.nivel(), papel());
			if (nivel != this.individuo.nivel())
				this.individuo.definirNivel(nivel);
		}
		entityData.set(BRAVO, entrada.getBooleanOr("bravo", false));
		if (this.individuo != null)
			apelidarNoMato(entrada.getStringOr("apelido", ""));
		try {
			this.turma = entrada.getString("turma").map(java.util.UUID::fromString).orElse(null);
		} catch (IllegalArgumentException e) {
			this.turma = null;
		}
		// foi guardado no meio de uma Rinha que não continua: volta a se mexer (senão ficaria parado e invulnerável para sempre)
		if (entrada.getBooleanOr("em_rinha", false)) {
			setNoAi(false);
			setInvulnerable(false);
		}
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(0, new IrEmboraGoal(this));
		this.goalSelector.addGoal(0, new AdeusGoal(this));
		this.goalSelector.addGoal(0, new br.galetocraft.rival.CristaBaixaGoal(this));
		this.goalSelector.addGoal(0, new br.galetocraft.casa.PoleiroGoal(this));
		this.goalSelector.addGoal(0, new FazerDeCasaGoal(this));
		this.goalSelector.addGoal(1, new FugirGoal(this));
		this.goalSelector.addGoal(1, new br.galetocraft.captura.QuireraGoal(this));
		this.goalSelector.addGoal(2, new br.galetocraft.mato.BravoGoal(this));
		this.goalSelector.addGoal(2, new DormirGoal(this));
		this.goalSelector.addGoal(3, new ChegarGoal(this));
		this.goalSelector.addGoal(3, new br.galetocraft.captura.CismaGoal(this));
		this.goalSelector.addGoal(3, new br.galetocraft.mato.vida.AtrasDaMaeGoal(this));
		if (clipes().voa())
			this.goalSelector.addGoal(3, new VoarGoal(this));
		// quem tem um lugar para guardar (o rival) volta quando sai dele; os outros não têm e este objetivo não faz nada
		this.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, modPasseio()));
		this.goalSelector.addGoal(4, new br.galetocraft.mato.vida.PassearGoal(this, modPasseio()));
		br.galetocraft.mato.vida.Turma.ensinar(this, this.goalSelector);
		this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0f));
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
	}

	/**
	 * O passeio de cada espécie é calmo, no ritmo das pernas dela: o "walk" toca a {@link #PASSEIO}×. Nunca passa de
	 * {@link #MOD_PASSEIO}.
	 */
	public double modPasseio() {
		final double natural = clipes().andar();
		final double atributo = getAttributeValue(Attributes.MOVEMENT_SPEED);
		if (natural <= 0 || atributo <= 0)
			return MOD_PASSEIO;
		return Math.clamp(Math.sqrt(natural * PASSEIO / K_VELOCIDADE) / atributo, 0.4, MOD_PASSEIO);
	}

	/** Quantos ticks ele leva para andar um bloco no passeio dele: a perna curta anda bem mais devagar que a comprida. */
	public double ticksPorBloco() {
		final double s = modPasseio() * getAttributeValue(Attributes.MOVEMENT_SPEED);
		return 20 / (K_VELOCIDADE * s * s);
	}

	/** O mais depressa que as pernas de uma espécie acompanham o chão, correndo, em blocos por segundo; 0 = ela vai pelo ar. */
	public static double pernas(String especie) {
		return Animacoes.de(especie).correr() * PASSEIO;
	}

	/** O modificador que o faz andar a esta velocidade, em blocos por segundo. */
	public double modPara(double blocosPorSegundo) {
		return Math.sqrt(blocosPorSegundo / K_VELOCIDADE) / getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	// ---- sons: a voz da espécie (Vozes) ----
	@Override
	protected SoundEvent getAmbientSound() {
		return isDormindo() || feitoCasa() != FeitoCasa.NAO || papel() == Papel.RIVAL_VENCIDO ? null : Vozes.som(especie(), this.abreOBico ? Vozes.Som.CANTO : Vozes.Som.CHAMADO);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource fonte) {
		return Vozes.som(especie(), Vozes.Som.DOR);
	}

	@Override
	protected SoundEvent getDeathSound() {
		return Vozes.som(especie(), Vozes.Som.QUEDA);
	}

	/** Com mais galetos por perto, cada um canta menos: o terreiro cheio não vira barulheira ({@link Vozes#intervalo}). */
	@Override
	public int getAmbientSoundInterval() {
		// quem mora no terreiro está ali o dia inteiro: canta metade do que canta uma visita
		return (morador() ? 2 : 1) * Vozes.intervalo(level().getEntitiesOfClass(GaloEntity.class, getBoundingBox().inflate(Vozes.ALCANCE), GaloEntity::isAlive).size());
	}

	@Override
	public float getVoicePitch() {
		return Vozes.tom(especie(), Vozes.Som.CHAMADO) * (0.96f + getRandom().nextFloat() * 0.08f);
	}

	// ---- ações disparadas pelo servidor ----
	/** Controlador dos clipes de corpo inteiro e controlador dos complementos aditivos. */
	public static final String CONTROLADOR_ACAO = "acao", CONTROLADOR_VIDA = "vida";
	/** Tranco de dor ao apanhar (1 s), o do golpe em cheio (1,5 s: vai para trás e quase cai) e o ataque curto do mundo (1 s). */
	public static final String ACAO_DOR = "dor", DOR_FORTE = "dor_forte", ACAO_ATAQUE = "ataque";
	/** Entrada em cena e clipes próprios de algumas espécies (ver {@link Animacoes}). */
	public static final String APRESENTACAO = "apresentacao", CANTO = "canto", CURA = "cura", TEMPESTADE = "tempestade",
			BASTAO = "bastao", PROTECAO = "protecao", VITORIA = "vitoria", ESQUIVA = "esquiva";
	/** Os que somam por cima do que ele estiver fazendo, andando ou parado, e os de corpo inteiro, que toda espécie tem. */
	public static final String CANTAR = "cantar", DOR_SOMADA = "dor_somado", ATAQUE_SOMADO = "ataque_somado", BOCEJAR = "bocejar", NOTA = "nota", DESAFINA = "desafina",
			EXIBIR = "exibir", DESMAIO = "desmaio", LEVANTAR = "levantar";
	/** No lugar do tombo e da levantada, o da fênix: vira um monte de cinza com um ovo de brasa, que racha e solta ele de novo. */
	public static final String CINZAS = "cinzas", RENASCER = "renascer";
	private static final String[] MANIAS = {"ciscar", "sacudir", "olhar"};
	/** Clipes que somam por cima da pose de baixo; todos os outros que a espécie tem, fora os laços, são de corpo inteiro. */
	private static final Set<String> SOMAM = Set.of(CANTAR, DOR_SOMADA, ATAQUE_SOMADO, BOCEJAR, NOTA, DESAFINA, "olhar");
	private static final Set<String> LACOS = Set.of("idle", "solo", "virar", "walk", "trote", "corrida", "briga", "dormir", "deitado", "esvoacar", Nado.CLIPE, "dancar", "dancar_par", "piscar");
	/** Gestos de quem está à toa ou no serviço: se ele sai andando no meio, o gesto acaba ali, para os pés não escorregarem. */
	private static final Set<String> LARGA_SE_ANDAR = Stream.concat(Stream.of("ciscar", "sacudir", EXIBIR, APRESENTACAO, VITORIA, CANTO, CURA, TEMPESTADE, BASTAO),
			Arrays.stream(Talento.values()).map(GaloEntity::gesto)).collect(java.util.stream.Collectors.toUnmodifiableSet());

	/** Em que controlador o clipe toca. */
	private static String controlador(String clipe) {
		return SOMAM.contains(clipe) ? CONTROLADOR_VIDA : CONTROLADOR_ACAO;
	}

	/** Toca por cima de tudo, de corpo inteiro: não é laço (o "voo" de quem vive no ar é um) nem soma. */
	public static boolean deCorpoInteiro(Animacoes.Ficha ficha, String clipe) {
		return !SOMAM.contains(clipe) && !LACOS.contains(clipe) && !(clipe.equals("voo") && ficha.voa());
	}

	/** Toca um clipe agora, se a espécie tiver (servidor → quem está vendo). Devolve false se ela não tem. */
	public boolean tocar(String clipe) {
		if (level().isClientSide() || !clipes().tem(clipe))
			return false;
		triggerAnim(controlador(clipe), clipe);
		this.gesto = clipe;
		this.gestoContaAte = level().getGameTime() + clipes().ticks(clipe) + DEPOIS_DO_GESTO;
		return true;
	}

	/** Servidor: o último clipe que tocou, e até quando ele ainda conta: um pouco depois do fim, para quem fotografa não perder o momento por um triz. */
	private static final int DEPOIS_DO_GESTO = 14;
	private String gesto = "";
	private long gestoContaAte;

	/** Servidor: o gesto que ele está fazendo, ou acabou de fazer ("cantar", "trabalho_obra"); vazio = nenhum. */
	public String gesto() {
		return level().getGameTime() < this.gestoContaAte ? this.gesto : "";
	}

	/** O clipe do gesto de cada trabalho, em {@code <id>.animation.json}: "trabalho_obra", "trabalho_mina"... */
	private static String gesto(Talento t) {
		return "trabalho_" + t.id();
	}

	/** Servidor: o corpo dele enquanto trabalha (a toada, o jeito, de que é mestre). */
	private br.galetocraft.trabalho.@Nullable Labuta labuta;

	public br.galetocraft.trabalho.Labuta labuta() {
		if (this.labuta == null)
			this.labuta = new br.galetocraft.trabalho.Labuta(this);
		return this.labuta;
	}

	/** O ofício em que ele está agora: o chapéu que se vê nele (null = nenhum). */
	public @Nullable Talento oficio() {
		final int qual = (entityData.get(OFICIO) & QUAL_OFICIO) - 1;
		return qual < 0 || qual >= Talento.values().length ? null : Talento.values()[qual];
	}

	/** Já é mestre no ofício em que está? */
	public boolean mestreNoOficio() {
		return (entityData.get(OFICIO) & E_MESTRE) != 0;
	}

	/** É o galeto do dia da base dele? */
	public boolean doDia() {
		return (entityData.get(OFICIO) & DO_DIA) != 0;
	}

	public void oficio(@Nullable Talento qual, boolean mestre) {
		entityData.set(OFICIO, (byte) (entityData.get(OFICIO) & DO_DIA | (qual == null ? 0 : qual.ordinal() + 1 | (mestre ? E_MESTRE : 0))));
	}

	public void estrela(boolean sim) {
		entityData.set(OFICIO, (byte) (entityData.get(OFICIO) & ~DO_DIA | (sim ? DO_DIA : 0)));
	}

	/** Cliente: o que se via na cabeça dele antes da última troca, e quando ela foi. */
	private byte oficioVisto;
	private @Nullable Talento oficioAntes;
	private int oficioDesde = -100;

	public @Nullable Talento oficioAntes() {
		return this.oficioAntes;
	}

	public float oficioHa(float parcial) {
		return this.tickCount + parcial - this.oficioDesde;
	}

	/** O recado em cima dele: {@link #PEDE_NADA}, {@link #PEDE_MOSTRAR} (fez uma coisa e quer mostrar) ou por que parou, a partir de {@link #PEDE_PARADO}. */
	public static final int PEDE_NADA = 0, PEDE_MOSTRAR = 1, PEDE_PARADO = 2;

	public void pedir(int oque) {
		entityData.set(PEDE, (byte) oque);
	}

	public int pede() {
		return entityData.get(PEDE);
	}

	/** Um golpe de trabalho, uma vez: martela, bica o tronco, cava, semeia… Quem não tem o gesto daquele trabalho cisca. */
	public void trabalhar(Talento t) {
		labuta().vestir(t);
		if (!tocar(gesto(t)))
			tocar("ciscar");
	}

	/** Mostra no corpo o que ele leva para a Rinha (null = nada). É só o desenho: quem sabe o que ele leva é a equipe. */
	public void vestir(br.galetocraft.itens.@Nullable ItemDeRinha oque) {
		entityData.set(VESTE, (byte) (oque == null ? 0 : oque.ordinal() + 1));
	}

	/** O que se vê no corpo dele, ou null. */
	public br.galetocraft.itens.@Nullable ItemDeRinha vestindo() {
		final int qual = entityData.get(VESTE) - 1;
		return qual < 0 || qual >= br.galetocraft.itens.ItemDeRinha.values().length ? null : br.galetocraft.itens.ItemDeRinha.values()[qual];
	}

	/** Cliente: o que ele vestia antes da última troca, e quando ela foi. */
	private br.galetocraft.itens.@Nullable ItemDeRinha vestiaAntes, vestia;
	private int vestiuDesde = -100;

	public br.galetocraft.itens.@Nullable ItemDeRinha vestiaAntes() {
		return this.vestiaAntes;
	}

	public float vestiuHa(float parcial) {
		return this.tickCount + parcial - this.vestiuDesde;
	}

	/** Leva isto em cima da cabeça, à vista de todos (vazio = nada). É só o desenho: quem mandou é que guarda o item. */
	public void levar(ItemStack oque) {
		levar(oque, 1);
	}

	/** O mesmo, numa pilha desta altura: quem leva muito leva alto. */
	public void levar(ItemStack oque, int pilha) {
		if (oque.isEmpty() != levando().isEmpty() || !oque.isEmpty() && (levando().getCount() != Mth.clamp(pilha, 1, PILHA) || !ItemStack.isSameItemSameComponents(oque, levando())))
			entityData.set(CARGA, oque.isEmpty() ? ItemStack.EMPTY : oque.copyWithCount(Mth.clamp(pilha, 1, PILHA)));
	}

	/** A pilha mais alta que se vê em cima de um galeto, e quantos itens cada andar dela representa. */
	public static final int PILHA = 4;
	private static final int ANDAR = 12;

	/** De que altura é a pilha de quem leva tantos itens. */
	public static int pilha(int itens) {
		return Mth.clamp((itens + ANDAR - 1) / ANDAR, 1, PILHA);
	}

	/** O que ele leva em cima da cabeça (vazio = nada). */
	public ItemStack levando() {
		return entityData.get(CARGA);
	}

	/** Cliente: o que ele tinha na cabeça antes da última troca, e quando ela foi: o item pula do bico para o alto e, ao guardar, cai para a frente. */
	private ItemStack cargaDeAntes = ItemStack.EMPTY, cargaVista = ItemStack.EMPTY;
	private int cargaDesde = -100;

	/** O que ele acabou de tirar da cabeça (vazio = nada). */
	public ItemStack levavaAntes() {
		return this.cargaDeAntes;
	}

	/** Há quantos ticks a carga mudou. */
	public float cargaHa(float parcial) {
		return this.tickCount + parcial - this.cargaDesde;
	}

	/** Servidor: o baú que ele tem aberto agora (null = nenhum). Se ele some, o baú fecha sozinho. */
	private @Nullable BlockPos bau;

	/** Abre a tampa deste baú (e fecha a do outro, se havia); null só fecha. Nada muda de lugar aqui. */
	public void abrir(@Nullable BlockPos qual) {
		if (Objects.equals(qual, this.bau))
			return;
		final BlockPos era = this.bau;
		this.bau = qual;
		if (era != null && level().getBlockEntity(era) instanceof Container c)
			c.stopOpen(this);
		if (qual != null && level().getBlockEntity(qual) instanceof Container c)
			c.startOpen(this);
	}

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter conta, BlockPos onde) {
		return onde.equals(this.bau);
	}

	@Override
	public double getContainerInteractionRange() {
		return 4;
	}

	/**
	 * Toca um clipe se nenhum mais importante estiver tocando.
	 *
	 * @param prioridade desmaio 4 &gt; dor 3 &gt; golpes 2 &gt; canto, exibição e afins 1
	 */
	public boolean acionar(String clipe, int prioridade) {
		if (this.tickCount < this.acaoAte && prioridade < this.prioridadeAcao || !tocar(clipe))
			return false;
		this.acaoAte = this.tickCount + clipes().ticks(clipe);
		this.prioridadeAcao = prioridade;
		return true;
	}

	/** Quanto dura este clipe dele, em ticks. */
	public int duracao(String clipe) {
		return clipes().ticks(clipe);
	}

	/** As cores das penas dele. */
	public java.util.List<Integer> penas() {
		return clipes().penas();
	}

	/** O id da turma com que ele vive no mato: o do chefe dela ({@link br.galetocraft.mato.vida.Turma}); null = sozinho. */
	private java.util.@Nullable UUID turma;
	/** Servidor: no poleiro, a mãe que este filhote segue pelo terreiro ({@link br.galetocraft.mato.vida.AtrasDaMaeGoal}); null = anda sozinho. */
	private @Nullable GaloEntity mae;

	public @Nullable GaloEntity mae() {
		return this.mae;
	}

	public void seguir(@Nullable GaloEntity qual) {
		this.mae = qual;
	}

	/** Servidor: a brincadeira ou a peitada em que ele está agora com outro (os objetivos da turma cuidam dela). */
	public @Nullable Object brincadeira;
	/** Servidor: até quando a vontade de ciscar de quem viu outro ciscando dura. */
	public int vontadeDeCiscarAte;

	/** O que ele está fazendo agora, pelo nome de cada objetivo (para os testes). */
	public java.util.List<String> objetivos() {
		return this.goalSelector.getAvailableGoals().stream().filter(net.minecraft.world.entity.ai.goal.WrappedGoal::isRunning).map(g -> g.getGoal().getClass().getSimpleName()).toList();
	}

	public java.util.@Nullable UUID turma() {
		return this.turma;
	}

	public void entrarNaTurma(java.util.@Nullable UUID qual) {
		this.turma = qual;
	}

	/** Está no meio de um clipe disparado pelo servidor. */
	public boolean ocupado() {
		return this.tickCount < this.acaoAte;
	}

	/** Parado de verdade (sem empurrão nem passo): só assim um clipe de corpo inteiro não arrasta os pés. */
	boolean paradoNoLugar() {
		return this.walkAnimation.speed() < 0.12f && !isVoando();
	}

	/** Venceu: a comemoração da espécie, se ela tiver uma; senão, a exibição que todas têm. */
	public void comemorarVitoria() {
		if (!tocar(VITORIA))
			tocar(EXIBIR);
	}

	/** Rinha: cai desmaiado (fica no chão até sair de cena) ou se levanta. */
	public void desmaiar(boolean caiu) {
		if (caiu) {
			situacao(DESMAIADO);
			sentarFeitoCasa(FeitoCasa.NAO);
			tocar(DESMAIO);
		} else if (isDesmaiado()) {
			situacao(NORMAL);
			stopTriggeredAnim(CONTROLADOR_ACAO, DESMAIO);
		}
	}

	/** Rinha: em vez de tombar, vira cinza, e fica assim até {@link #levantar}. Devolve false se a espécie não sabe fazer isso. */
	public boolean virarCinzas() {
		if (!clipes().tem(CINZAS) || !clipes().tem(RENASCER))
			return false;
		situacao(EM_CINZAS);
		return tocar(CINZAS);
	}

	/** Quem está caído levanta e sacode as penas. Devolve quantos ticks isso leva (0 se ele não estava caído). */
	public int levantar() {
		if (level().isClientSide() || !isDesmaiado())
			return 0;
		final boolean renasce = entityData.get(SITUACAO) == EM_CINZAS;
		if (!tocar(renasce ? RENASCER : LEVANTAR)) {
			desmaiar(false);
			return 0;
		}
		situacao(renasce ? RENASCENDO : LEVANTANDO);
		return clipes().ticks(renasce ? RENASCER : LEVANTAR);
	}

	/** Canta agora: o canto da espécie, se ela tem um só dela, ou o canto curto de todas, com a voz. Devolve quanto dura, em ticks. */
	public int cantar() {
		final String clipe = clipes().tem(CANTO) ? CANTO : CANTAR;
		tocar(clipe);
		Vozes.cantar(this);
		return clipes().ticks(clipe);
	}

	/** Para e canta virado para esta pessoa, sem a voz: quem chama cuida do som (o canto da manhã, {@code spawn.FilaDeCantos}). */
	public void abrirOBico(Player para) {
		getNavigation().stop();
		if (para != null)
			getLookControl().setLookAt(para);
		acionar(clipes().tem(CANTO) ? CANTO : CANTAR, 1);
	}

	/** O anel no pé dele, ou null. */
	public @Nullable Anilha anilha() {
		final byte qual = entityData.get(ANILHA);
		return qual == 0 ? null : Anilha.values()[qual - 1];
	}

	/** Não canta à toa por pelo menos estes ticks: está esperando a vez. */
	public void calar(int ticks) {
		this.ambientSoundTime = Math.min(this.ambientSoundTime, -ticks);
	}

	@Override
	public void tick() {
		super.tick();
		if (montaria())
			this.deitaNado = Mth.clamp(this.deitaNado + (nadando() ? 0.1f : -0.1f), 0, 1);
		if (level().isClientSide()) {
			efeitosDaQueda();
			if (comPurpurina())
				brilhar();
			if (feitoCasa() == FeitoCasa.ACESA && getRandom().nextInt(14) == 0)
				fumegar();
			if (this.tickCount % 10 == 0 && "polvoco".equals(especie()))
				esconder();
		} else {
			entityData.set(NIVEL, individuo().nivel());
			if (this.tickCount % 20 == 1)
				entityData.set(TURMA, (byte) br.galetocraft.spawn.TurmasDoMato.tamanho(this));
			tomarFolego();
			if (this.labuta != null)
				this.labuta.tick();
			final Anilha anel = Anilha.de(individuo().anilha());
			entityData.set(ANILHA, (byte) (anel == null ? 0 : anel.ordinal() + 1));
			entityData.set(ENFEITES, (byte) ((individuo().purpurina() ? COM_PURPURINA : 0) | (montaria() && getControllingPassenger() instanceof Player p && br.galetocraft.itens.Uteis.temSela(p) ? COM_SELA : 0)));
			if (isLevantando() && ticksNaSituacao() >= clipes().ticks(entityData.get(SITUACAO) == RENASCENDO ? RENASCER : LEVANTAR) || isAssustado() && this.tickCount - this.sustoDesde >= TICKS_SUSTO)
				situacao(NORMAL);
		}
		if (level() instanceof ServerLevel mundo && individuo != null && individuo.penaDourada())
			soltarPenas(mundo);
	}

	/** Servidor: tick em que ele solta as penas de quem entrou em campo (0 = nenhum). */
	private int penasEm;

	/** Daqui a estes ticks ele solta as penas de quem entra em campo, se tiver a marca e ainda estiver na Rinha. */
	public void penasEm(int ticks) {
		this.penasEm = this.tickCount + ticks;
	}

	/** Servidor: o rastro de quem tem a pena dourada (null até o primeiro passo dele). */
	private br.galetocraft.mundo.PenaDourada.Rastro rastro;

	/** Andando, cai uma pena dourada atrás dele; de vez em quando, se alguém vai montado. Parado, na Rinha ou de carona, nenhuma. */
	private void soltarPenas(ServerLevel mundo) {
		if (this.penasEm > 0 && this.tickCount >= this.penasEm) {
			this.penasEm = 0;
			if (emRinha())
				br.galetocraft.mundo.PenaDourada.entrarEmCampo(this);
		}
		if (this.rastro == null)
			this.rastro = new br.galetocraft.mundo.PenaDourada.Rastro();
		final Vec3 rumo = this.rastro.andou(position(), isVehicle(), getRandom());
		if (rumo != null && !emRinha() && !isPassenger())
			br.galetocraft.mundo.PenaDourada.cair(mundo, position().subtract(rumo.scale(getBbWidth() * 0.5)).add(0, getBbHeight() * 0.45, 0));
	}

	/** Tomou banho de Purpurina? */
	public boolean comPurpurina() {
		return (entityData.get(ENFEITES) & COM_PURPURINA) != 0;
	}

	/** Leva alguém que tem a Sela de Corrida? */
	public boolean selado() {
		return (entityData.get(ENFEITES) & COM_SELA) != 0;
	}

	/** Cliente: cubinhos da cor de um dos elementos dele, por onde ele anda; parado, só um de vez em quando. */
	private void brilhar() {
		final double andou = position().distanceTo(new Vec3(xOld, yOld, zOld));
		if (this.soDesenho || isInvisible())
			return;
		final var els = dadosEspecie().elementos();
		final double l = getBbWidth() * 0.6;
		for (double quantos = 0.05 + Math.min(andou, 0.6) * 9; quantos > getRandom().nextDouble(); quantos--) {
			final int qual = els.isEmpty() ? 8 : els.get(getRandom().nextInt(els.size())).ordinal();
			level().addParticle(Miudos.PURPURINA, getX() + (getRandom().nextDouble() * 2 - 1) * l, getY(0.1 + 0.7 * getRandom().nextDouble()), getZ() + (getRandom().nextDouble() * 2 - 1) * l, qual, 0, 0);
		}
	}

	/** Cliente: a fumaça da chaminé da casa que anda, que se vê de longe. A chaminé fica atrás, à direita dela. */
	private void fumegar() {
		final Vec3 frente = Vec3.directionFromRotation(0, this.yBodyRot);
		final double s = getScale() * 0.4;
		level().addAlwaysVisibleParticle(Miudos.FUMACA, true, getX() - (frente.x + frente.z) * s,
				getY() + getBbHeight() * 0.95, getZ() + (frente.x - frente.z) * s, 0, 0.06, 0);
	}

	/** Cliente: as estrelas em volta da cabeça de quem caiu e as penas que voam de quem se sacode. */
	private void efeitosDaQueda() {
		final int t = ticksNaSituacao();
		if (entityData.get(SITUACAO) == DESMAIADO && t == ESTRELAS_EM && !isDeadOrDying())
			for (int i = 0; i < ESTRELAS; i++)
				level().addParticle(ParticulasRinha.ESTRELA_TONTA, getX(), getY(), getZ(), getId(), (double) i / ESTRELAS, 0);
		if (entityData.get(SITUACAO) != LEVANTANDO || t < SACODE_DE || t >= SACODE_ATE || t % 2 != 0)
			return;
		final var cores = clipes().penas();
		for (int i = 0; i < 1 + getBbWidth(); i++) {
			final double angulo = getRandom().nextDouble() * Math.PI * 2, x = Math.cos(angulo), z = Math.sin(angulo);
			level().addParticle(ParticulasRinha.pena(cores.get(getRandom().nextInt(cores.size()))),
					getX() + x * getBbWidth() * 0.45, getY(0.35 + 0.35 * getRandom().nextDouble()), getZ() + z * getBbWidth() * 0.45,
					x * 0.14, 0.12 + 0.1 * getRandom().nextDouble(), z * 0.14);
		}
	}

	// ---- montaria (ideia 9): as contas estão em casa/Montaria ----
	/** Está deitado nadando, de cabeça para a frente: quem monta já vê por cima dela. */
	public boolean deitadoNaAgua() {
		return this.deitaNado > 0.5f;
	}

	/** Cliente: quanto o passo dele sobe e desce o assento agora, em blocos (medido pelo desenho). */
	public float balanco;
	/** Quanto ele já se deitou para nadar com alguém em cima, de 0 a 1: o assento desce junto com as costas. */
	private float deitaNado;
	/** Cliente: o que o desenho lembra deste corpo de um quadro para o outro (client.movimento.Maciez). */
	public @Nullable Object noDesenho;
	/** Cliente: blocos por segundo no chão, sem o teto da animação de andar. */
	private float ritmo;
	/** Cliente: é só um desenho (debaixo do braço de alguém, num retrato): não cisca, não pousa a nuvem nem faz a apresentação dele. */
	public boolean soDesenho;

	/** Um dos grandes, com alguém nas costas ou à espera de quem monta. */
	public boolean montaria() {
		return papel() == Papel.MONTARIA || papel() == Papel.CARGUEIRO;
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		final EntityDimensions dele = super.getDefaultDimensions(pose);
		return this.entityData != null && montaria() ? Montaria.tamanho(especie(), dele) : dele;
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return montaria() && getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity quem, EntityDimensions tamanho, float escala) {
		return montaria() ? Montaria.assento(especie(), getYRot(), (float) Mth.smoothstep(this.deitaNado)) : super.getPassengerAttachmentPoint(quem, tamanho, escala);
	}

	/** Parado com alguém na sela, o Minecraft não vira o corpo de bicho nenhum: o cargueiro vira aos poucos para onde o mandam. */
	@Override
	protected void tickHeadTurn(float giro) {
		super.tickHeadTurn(giro);
		if (papel() == Papel.CARGUEIRO && isVehicle())
			this.yBodyRot = Mth.rotLerp(0.3f, this.yBodyRot, getYRot());
	}

	@Override
	protected void tickRidden(Player jogador, Vec3 rumo) {
		super.tickRidden(jogador, rumo);
		setRot(jogador.getYRot(), jogador.getXRot() * 0.5f);
		this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
		if (isLocalInstanceAuthoritative())
			Montaria.conduzir(this, jogador);
	}

	@Override
	protected Vec3 getRiddenInput(Player jogador, Vec3 rumo) {
		return Montaria.rumo(jogador);
	}

	@Override
	protected float getRiddenSpeed(Player jogador) {
		return Montaria.velocidade(especie()) * (br.galetocraft.itens.Uteis.temSela(jogador) ? 1 + br.galetocraft.itens.Numeros.SELA_CORRIDA / 100f : 1);
	}

	@Override
	protected void updateWalkAnimation(float distancia) {
		super.updateWalkAnimation(distancia);
		this.ritmo += (distancia * 20 - this.ritmo) * 0.4f;
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity quem) {
		return montaria() ? Montaria.descer(this, quem) : super.getDismountLocationForPassenger(quem);
	}

	@Override
	public boolean causeFallDamage(double altura, float peso, DamageSource fonte) {
		if (!montaria())
			return !isAssustado() && super.causeFallDamage(altura, peso, fonte); // o tombo de quem levou um susto também é culpa de quem bateu
		propagateFallToPassengers(Montaria.queda(altura), peso, fonte);
		return false;
	}

	/** Sem barra de vida no lugar da fome: a cópia não se machuca. */
	@Override
	public boolean showVehicleHealth() {
		return !montaria() && super.showVehicleHealth();
	}

	/**
	 * Cópia não atravessa portal (do outro lado ela viraria um galeto do mato); quem monta desce e atravessa a pé. Só o servidor
	 * manda descer: se o computador de quem monta descesse sozinho, para o servidor ele continuaria montado e preso ali.
	 */
	@Override
	public void setAsInsidePortal(Portal portal, BlockPos onde) {
		if (papel().copia()) {
			if (!level().isClientSide())
				ejectPassengers();
		} else
			super.setAsInsidePortal(portal, onde);
	}

	/** O Minecraft guarda a montaria junto de quem sai do mundo montado: a cópia não. */
	@Override
	public boolean hasExactlyOnePlayerPassenger() {
		return !papel().copia() && super.hasExactlyOnePlayerPassenger();
	}

	/** Clicar no galeto que desceu do braço ou na montaria. */
	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (papel() == Papel.CARGUEIRO) { // falar com ele é falar com o mascate
			if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer p)
				br.galetocraft.vila.passagem.Passagem.clicouNoCargueiro(p, this);
			return InteractionResult.SUCCESS;
		}
		if (papel() == Papel.CHEFE) {
			if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer p && !p.isSpectator())
				br.galetocraft.chefe.ChefesNoMundo.tocar(p, this);
			return InteractionResult.SUCCESS;
		}
		if (mao == InteractionHand.MAIN_HAND && (montaria() || papel() == Papel.COMPANHIA) && jogador instanceof ServerPlayer p && ColoEMontaria.clicouNoGaleto(p, this))
			return InteractionResult.SUCCESS_SERVER;
		return super.mobInteract(jogador, mao);
	}

	/** Com alguém nas costas: o andar ou a corrida no ritmo do chão, até onde as pernas dão conta; quem tem nuvem vai nela. */
	private PlayState montado(AnimationTest<GaloEntity> teste, Animacoes.Ficha ficha, Lacos lacos) {
		this.proximaMania = -1;
		this.paradoDesde = -1;
		if (this.ritmo < 0.3f)
			return teste.setAndContinue(lacos.parado());
		if (lacos.solo() != null)
			return teste.setAndContinue(lacos.voando());
		final ColoFichas.Sela sela = ColoFichas.sela(especie());
		this.noPasso = ficha.passo(this.ritmo, this.noPasso);
		final double natural = ficha.natural(this.noPasso);
		teste.setControllerSpeed((float) Math.clamp(natural <= 0 ? 1 : this.ritmo / natural, 0.5, sela == null || this.noPasso < 2 ? PASSO_MAX : sela.passo()));
		return teste.setAndContinue(lacos.passo(this.noPasso));
	}

	/** Quem assiste do feno, quem mora no poleiro, quem leva a carga do mascate, quem ajuda alguém e o chefe no lugar dele: não empurra nem é empurrado. */
	@Override
	public boolean isPushable() {
		return !firme() && !this.preso && super.isPushable();
	}

	/** Nem explosão nem correnteza tiram o chefe do lugar. */
	@Override
	public void push(double x, double y, double z) {
		if (papel() != Papel.CHEFE)
			super.push(x, y, z);
	}

	@Override
	public boolean isPushedByFluid() {
		return papel() != Papel.CHEFE && super.isPushedByFluid();
	}

	private boolean firme() {
		return papel() == Papel.PLATEIA || papel() == Papel.CARGUEIRO || papel() == Papel.CHEFE || morador() || ajudante();
	}

	@Override
	protected void pushEntities() {
		if (!firme())
			super.pushEntities();
	}

	/** Cópia de galeto não pisoteia a terra arada de ninguém quando pula (a montaria leva o peso de quem está em cima), nem quem só está de passagem, nem um chefe. */
	@Override
	protected void checkFallDamage(double queda, boolean noChao, BlockState chao, BlockPos onde) {
		if (papel().copia() && papel() != Papel.MONTARIA || papel() == Papel.VIAJANTE || papel() == Papel.CHEFE)
			resetFallDistance();
		super.checkFallDamage(queda, noChao, chao, onde);
	}

	/** O morador só desce um degrau de cada vez: não pula em buraco e sempre sabe voltar. */
	@Override
	public int getMaxFallDistance() {
		return morador() ? 1 : super.getMaxFallDistance();
	}

	/**
	 * Na beira de um buraco mais fundo que um degrau o morador anda rente a ela, como quem se agacha: quem é largo cortava a quina
	 * do poço e caía dentro.
	 */
	@Override
	protected Vec3 maybeBackOffFromEdge(Vec3 passo, MoverType quem) {
		if (!morador() || quem != MoverType.SELF || !onGround() || passo.y > 0 || passo.x == 0 && passo.z == 0 || !cairia(passo.x, passo.z))
			return super.maybeBackOffFromEdge(passo, quem);
		return !cairia(passo.x, 0) ? new Vec3(passo.x, passo.y, 0) : !cairia(0, passo.z) ? new Vec3(0, passo.y, passo.z) : new Vec3(0, passo.y, 0);
	}

	/** Um passo assim o deixaria sem chão nenhum até um degrau abaixo dos pés? */
	private boolean cairia(double x, double z) {
		final AABB c = getBoundingBox();
		return level().noCollision(this, new AABB(c.minX + 1e-7 + x, c.minY - 1.1, c.minZ + 1e-7 + z, c.maxX - 1e-7 + x, c.minY, c.maxZ - 1e-7 + z));
	}

	/**
	 * Barco e carrinho só levam galeto do mato: as cópias ficam. E os que ficam firmes também não passam por portal nem aceitam laço:
	 * o do mascate sumiria lá dentro com a carga, ou não seguiria viagem.
	 */
	@Override
	protected boolean canRide(Entity em) {
		return !temporario() && super.canRide(em);
	}

	@Override
	public boolean canUsePortal(boolean comPassageiros) {
		return !firme() && super.canUsePortal(comPassageiros);
	}

	@Override
	public boolean canBeLeashed() {
		return !firme() && super.canBeLeashed();
	}

	/** Quem some de vez (capturado ou de volta ao mato) deixa cair o laço em que estava: o Minecraft só faz isso com quem morre. */
	@Override
	public void remove(Entity.RemovalReason porque) {
		if (porque == Entity.RemovalReason.DISCARDED && !level().isClientSide())
			dropLeash();
		super.remove(porque);
	}

	@Override
	public void playAmbientSound() {
		if (this.preso)
			return;
		// no mato, às vezes ele puxa conversa com o vizinho
		if (papel() == Papel.MATO && aToa() && br.galetocraft.mato.vida.Conversa.chamou(this))
			return;
		// metade das vezes ele canta de corpo inteiro (só parado, acordado e sossegado); nas outras, só chama
		this.abreOBico = !level().isClientSide() && aToa() && getRandom().nextBoolean();
		super.playAmbientSound();
		if (this.abreOBico && !acionar(CANTO, 1))
			acionar(CANTAR, 1);
	}

	/** O som à toa de agora é o canto inteiro, e não um chamado. */
	private boolean abreOBico;

	/** Acordado, parado no chão, sem susto e fora da Rinha (o rival de crista baixa não está à toa: está quieto). */
	private boolean aToa() {
		return !this.preso && !emRinha() && feitoCasa() == FeitoCasa.NAO && danca() == SEM_DANCA && papel() != Papel.RIVAL_VENCIDO && !isDormindo() && !isDeitado() && !isDesmaiado() && !isLevantando() && !isAssustado() && getNavigation().isDone() && paradoNoLugar();
	}

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (papel() == Papel.DESPEDIDA && !emRinha()) {
			// quem foi salvo no meio da corrida recomeça a contar
			if (this.emboraEm == 0)
				this.emboraEm = this.tickCount + TICKS_DESPEDIDA;
			final Player perto = mundo.getNearestPlayer(this, LONGE_PARA_SUMIR);
			if (perto == null || this.tickCount >= this.emboraEm) {
				if (perto != null)
					mundo.sendParticles(Miudos.NUVEM, getX(), getY(0.5), getZ(), 10, 0.3, 0.4, 0.3, 0.02);
				discard();
				return;
			}
		}
		br.galetocraft.rival.Rivais.tick(this, mundo);
		br.galetocraft.lacos.Redutos.tick(this, mundo);
		if (this.curaEm > 0 && this.tickCount >= this.curaEm) {
			this.curaEm = 0;
			heal(getMaxHealth() * 0.2f);
			mundo.sendParticles(Miudos.BRILHO, getX(), getY(0.6), getZ(), 14, 0.5, 0.6, 0.5, 0);
		}
		if (this.tickCount % 100 == 0)
			br.galetocraft.captura.Cisma.arejar(this);
		if (this.tickCount % 40 == 0 && bravo())
			br.galetocraft.mato.Bravos.amansar(this, mundo);
		if (this.tickCount % 40 != 0 || !aToa())
			return;
		// Renacocó ferido e sossegado: cura-se com a chama (recupera 20% da vida quando ela sobe, a 1,7 s)
		if (getHealth() < getMaxHealth() && clipes().tem(CURA) && getRandom().nextInt(4) == 0 && acionar(CURA, 1))
			this.curaEm = this.tickCount + 34;
		// Quetzalcocó debaixo de tempestade: chama os ventos
		else if (mundo.isThundering() && clipes().tem(TEMPESTADE) && getRandom().nextInt(6) == 0)
			acionar(TEMPESTADE, 1);
	}

	/** Quanto dura a corrida de um susto, no máximo, e por quanto tempo um grito só vale para vários golpes juntos (ticks). */
	private static final int TICKS_SUSTO = 120, UM_GRITO = 8;
	/** Servidor: quando foi o último susto, onde, por causa de quem... */
	private int sustoDesde = -TICKS_SUSTO;
	Vec3 assustadoEm;
	Entity fogeDe;
	/** ... e para onde ele volta depois (null = fica por lá; só o rival de crista baixa espera a Pena num lugar só). */
	Vec3 voltaPara;

	/** Com o susto, quem guarda um lugar (rival, estreia) corre para além dele; passado o susto, ele volta sozinho. */
	@Override
	public boolean isWithinHome(BlockPos onde) {
		return isAssustado() || super.isWithinHome(onde);
	}

	@Override
	public boolean isWithinHome(Vec3 onde) {
		return isAssustado() || super.isWithinHome(onde);
	}

	/** Está fugindo ou voltando da fuga para o lugar onde esperava. */
	public boolean foraDoLugar() {
		return isAssustado() || this.voltaPara != null;
	}

	/** Um jogador bateu nele fora da Rinha, ou a Pena dele falhou: não se machuca, grita, solta umas penas e corre ({@link FugirGoal}). De novo, corre de novo. */
	public void assustar(ServerLevel mundo, Entity quem) {
		final boolean grita = this.tickCount - this.sustoDesde >= UM_GRITO;
		this.sustoDesde = this.tickCount;
		this.assustadoEm = position();
		this.fogeDe = quem;
		getNavigation().stop();
		resetFallDistance();
		if (papel() == Papel.DESPEDIDA) { // já estava de saída: só aperta o passo
			this.soltoPor = null;
			setShiftKeyDown(false);
		} else {
			if (papel() == Papel.RIVAL_VENCIDO && this.voltaPara == null)
				this.voltaPara = position();
			situacao(ASSUSTADO);
		}
		if (!grita)
			return;
		br.galetocraft.mato.vida.Turma.debandar(this, quem);
		makeSound(getHurtSound(mundo.damageSources().generic()));
		acionar(DOR_SOMADA, 3);
		final var cores = clipes().penas();
		for (int i = 0; i < 6 + 3 * getBbWidth(); i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), getX(), getY(0.6), getZ(), 1, getBbWidth() * 0.35, getBbHeight() * 0.2, getBbWidth() * 0.35, 0.08);
	}

	/** Alguém da turma dele levou um susto: ele corre junto, sem grito e sem perder pena. */
	public void assustarJunto(Entity quem) {
		this.sustoDesde = this.assustadoEm == null ? this.tickCount - UM_GRITO : this.tickCount;
		this.assustadoEm = position();
		this.fogeDe = quem;
		getNavigation().stop();
		situacao(ASSUSTADO);
	}

	void sossegarDoSusto() {
		if (isAssustado())
			situacao(NORMAL);
	}

	/**
	 * Fora da Rinha, o que vem de um jogador assusta e não tira vida; o resto do mundo machuca como sempre. Só o bravo encara: ele
	 * se cansa até desistir ({@link br.galetocraft.mato.Bravos#espantado}).
	 */
	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float dano) {
		if (this.preso && !fonte.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
			return false;
		if (selvagem() && fonte.getEntity() instanceof Player quem && !fonte.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (bravo() && papel() == Papel.MATO && disponivel())
				return apanhar(mundo, fonte, dano, quem);
			if (disponivel() && papel() != Papel.CHEFE) { // chefe nem pisca
				assustar(mundo, quem);
				br.galetocraft.mato.Despojos.perdeUmaPena(this, quem);
			}
			return false;
		}
		final boolean feriu = super.hurtServer(mundo, fonte, dano);
		if (feriu) {
			setDormindo(false);
			if (isAlive())
				acionar(DOR_SOMADA, 3);
		}
		return feriu;
	}

	/** O bravo aguenta tantas pancadas quantas o nível dele deixa. A última não o mata: ele larga o que tem e foge. */
	private boolean apanhar(ServerLevel mundo, DamageSource fonte, float dano, Player quem) {
		final float antes = getHealth(), sobra = this.invulnerableTime > 10 ? this.lastHurt : 0;
		if (dano - sobra >= antes) {
			br.galetocraft.mato.Bravos.espantado(mundo, this, quem);
			assustar(mundo, quem);
			return true;
		}
		final boolean feriu = super.hurtServer(mundo, fonte, dano);
		if (feriu)
			acionar(DOR_SOMADA, 3);
		return feriu;
	}

	/** O veneno de uma poção tira a vida aos poucos, e aí o jogo já não sabe quem a jogou: num galeto ele não pega. */
	@Override
	public boolean canBeAffected(MobEffectInstance efeito) {
		return !efeito.is(MobEffects.POISON) && !efeito.is(MobEffects.WITHER) && super.canBeAffected(efeito);
	}

	/** Poção ruim jogada por um jogador assusta como uma pancada. */
	@Override
	public boolean addEffect(MobEffectInstance efeito, @Nullable Entity quem) {
		if (quem instanceof Player && efeito.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && selvagem() && papel() != Papel.CHEFE && disponivel()
				&& level() instanceof ServerLevel mundo)
			assustar(mundo, quem);
		return super.addEffect(efeito, quem);
	}

	@Override
	public void die(DamageSource fonte) {
		super.die(fonte);
		if (!level().isClientSide())
			desmaiar(true);
	}

	/** Igual ao do LivingEntity, mas com tempo para a animação de desmaio (o desenho não gira o corpo de lado). */
	@Override
	protected void tickDeath() {
		++this.deathTime;
		if (this.deathTime >= TICKS_DESMAIO && !level().isClientSide() && !isRemoved()) {
			level().broadcastEntityEvent(this, (byte) 60);
			remove(Entity.RemovalReason.KILLED);
		}
	}

	/** Voando, a gravidade não puxa (o {@link VoarGoal} dá o movimento). Preso no feixe da Pena, também não. */
	@Override
	protected double getDefaultGravity() {
		return isVoando() || this.preso ? 0 : super.getDefaultGravity();
	}

	/** O rival aparece até onde o nome sobre a cabeça dele alcança (64 blocos), por menor que seja o galeto. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distancia) {
		return papel().rival() ? distancia < 64 * 64 : super.shouldRenderAtSqrDistance(distancia);
	}

	/** Cliente: em que tick de vida a crista começou a baixar (−1 = está em pé). */
	private int cristaDesde = -1;

	/** Cliente: quanto a crista do rival vencido já baixou, de 0 a 1 (leva 1 segundo, macio no começo e no fim). */
	public float cristaBaixa(float parcial) {
		if (papel() != Papel.RIVAL_VENCIDO || emRinha()) {
			this.cristaDesde = -1;
			return 0;
		}
		if (this.cristaDesde < 0)
			this.cristaDesde = this.tickCount;
		return (float) net.minecraft.util.Mth.smoothstep(Math.clamp((this.tickCount - this.cristaDesde + parcial) / 20f, 0f, 1f));
	}

	// ---- GeckoLib ----
	/** Os laços da espécie, montados uma vez (o que ela não tem cai no mais parecido). */
	private record Lacos(RawAnimation parado, RawAnimation solo, RawAnimation virando, RawAnimation andando, RawAnimation trotando, RawAnimation correndo, RawAnimation briga,
			RawAnimation dormindo, RawAnimation deitado, RawAnimation voando, RawAnimation nadando, RawAnimation dancaAbre, RawAnimation dancaPar) {
		RawAnimation passo(int qual) {
			return qual == 0 ? andando : qual == 1 ? trotando : correndo;
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controladores) {
		final Animacoes.Ficha ficha = clipes();
		final Lacos lacos = new Lacos(laco("idle"), ficha.tem("solo") ? laco("solo") : null, laco("virar"), laco("walk"), laco("trote"), laco("corrida"),
				laco("briga"), laco("dormir"),
				laco("deitado"), laco(ficha.voa() ? "voo" : "esvoacar"), ficha.tem(Nado.CLIPE) ? laco(Nado.CLIPE) : null, laco("dancar"), laco("dancar_par"));

		// nenhum controlador faz a passagem de uma pose para a outra: quem amacia tudo, de uma vez, é o desenho (client.movimento.Maciez)
		controladores.add(new AnimationController<GaloEntity>("movimento", 0, teste -> movimento(teste, ficha, lacos)));

		if (ficha.tem("piscar"))
			controladores.add(new AnimationController<GaloEntity>("piscar", 0, this::piscar)
					.receiveTriggeredAnimations()
					.triggerableAnim("piscar", umaVez("piscar")));

		final AnimationController<GaloEntity> acao = new AnimationController<GaloEntity>(CONTROLADOR_ACAO, 0, this::acao),
				vida = new AnimationController<GaloEntity>(CONTROLADOR_VIDA, 0, teste -> PlayState.STOP).additiveAnimations();
		for (String clipe : ficha.clipes().keySet())
			if (SOMAM.contains(clipe))
				vida.triggerableAnim(clipe, umaVez(clipe));
			else if (deCorpoInteiro(ficha, clipe))
				acao.triggerableAnim(clipe, clipe.equals(DESMAIO) || clipe.equals(CINZAS) ? RawAnimation.begin().thenPlayAndHold(nomeClipe(clipe)) : umaVez(clipe));
		controladores.add(acao);
		controladores.add(vida);
	}

	/** Levantou-se do desmaio: solta a pose caída (o GeckoLib prende para sempre um clipe que termina parado no fim). */
	private PlayState acao(AnimationTest<GaloEntity> teste) {
		if (!isDesmaiado() && !isDeadOrDying() && (teste.controller().isTriggeredAnimation(DESMAIO) || teste.controller().isTriggeredAnimation(CINZAS)))
			teste.controller().reset();
		return PlayState.STOP;
	}

	private String nomeClipe(String clipe) {
		return "animation." + especie() + "." + clipe;
	}

	private RawAnimation laco(String clipe) {
		return RawAnimation.begin().thenLoop(nomeClipe(clipe));
	}

	/** Uma vez só, mesmo que o arquivo marque o clipe como laço (a proteção da Esporocó). */
	private RawAnimation umaVez(String clipe) {
		return RawAnimation.begin().then(nomeClipe(clipe), LoopType.PLAY_ONCE);
	}

	/** Cliente: a pele que o Polvocó pôs no meio de um disfarce ("alga" ou "coral"); null = está com a dele. */
	private @Nullable String disfarce, escolhida;

	public @Nullable String disfarce() {
		if (this.escolhida != null)
			return this.disfarce;
		final int ha = this.tickCount - this.trocouEm;
		return ha < 10 && ha / 2 % 2 == 0 ? this.corDeAntes : this.fundo;
	}

	/** A que distância ele se vê descoberto, em blocos. */
	private static final double DESCOBERTO = 6;
	/** Cliente: a cor do lugar em que o Polvocó do mato está escondido (null = a dele), a de antes dela e quando trocou. */
	private @Nullable String fundo, corDeAntes;
	private int trocouEm = -99;

	/** No mato, o Polvocó toma a cor da alga ou do coral que há por perto; quando alguém chega, ele pisca e volta a ser roxo. */
	private void esconder() {
		final String quer = papel() != Papel.MATO || emRinha() || level().getNearestPlayer(this, DESCOBERTO) != null ? null : corDoFundo();
		if (java.util.Objects.equals(quer, this.fundo))
			return;
		this.corDeAntes = this.fundo;
		this.fundo = quer;
		this.trocouEm = this.tickCount;
	}

	private @Nullable String corDoFundo() {
		for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-2, -5, -2), blockPosition().offset(2, 1, 2))) {
			final BlockState b = level().getBlockState(p);
			if (b.is(Blocks.KELP) || b.is(Blocks.KELP_PLANT) || b.is(Blocks.SEAGRASS) || b.is(Blocks.TALL_SEAGRASS))
				return "alga";
			if (b.is(net.minecraft.tags.BlockTags.CORALS) || b.is(net.minecraft.tags.BlockTags.CORAL_BLOCKS))
				return "coral";
		}
		return null;
	}

	/** Ao se camuflar, e na entrada em que finge ser pedra, a pele do Polvocó pisca de uma cor para a outra até acertar, e volta do mesmo jeito. */
	private void disfarcar(AnimationTest<GaloEntity> teste) {
		if (!"polvoco".equals(especie()))
			return;
		final AnimationController<GaloEntity> acao = teste.manager().getAnimationControllers().get(CONTROLADOR_ACAO);
		final String clipe = acao != null && acao.isPlayingTriggeredAnimation() ? clipeDe(acao) : "";
		final double de = clipe.equals("camuflagem") ? 0.38 : clipe.equals(APRESENTACAO) ? -1 : 99, ate = clipe.equals("camuflagem") ? 2.36 : 1.72;
		final double t = de > 9 ? 0 : acao.getCurrentAnimationTime(), pisca = Math.min(t - de, ate - t);
		if (pisca < 0) {
			this.disfarce = this.escolhida = null;
			return;
		}
		if (this.escolhida == null)
			this.escolhida = level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.WARM_OCEAN) || getRandom().nextBoolean() ? "coral" : "alga";
		final int qual = pisca > 0.2 ? 0 : (int) (pisca * 22) % 3;
		this.disfarce = qual == 0 ? this.escolhida : qual == 1 ? "coral".equals(this.escolhida) ? "alga" : "coral" : null;
	}

	/** Escolhe a pose em laço e acerta a velocidade da passada com a velocidade real. */
	private PlayState movimento(AnimationTest<GaloEntity> teste, Animacoes.Ficha ficha, Lacos lacos) {
		teste.setControllerSpeed(1);
		disfarcar(teste);
		if (isDeadOrDying() || isDesmaiado() || isLevantando())
			return teste.setAndContinue(lacos.solo() != null ? lacos.solo() : lacos.parado());
		if (feitoCasa() != FeitoCasa.NAO)
			return teste.setAndContinue(lacos.dormindo());
		if (emRinha())
			return teste.setAndContinue(lacos.briga());
		if (isDormindo())
			return teste.setAndContinue(lacos.dormindo());
		if (isDeitado())
			return teste.setAndContinue(lacos.deitado());
		if (isVoando())
			return teste.setAndContinue(lacos.voando());
		if (lacos.nadando() != null && nadando())
			return nadando(teste, lacos);
		if (montaria() && isVehicle())
			return montado(teste, ficha, lacos);
		if (danca() != SEM_DANCA)
			return dancando(teste, danca() == DANCA_PAR ? lacos.dancaPar() : lacos.dancaAbre());

		// walkAnimation.speed() = min(distância por tick × 4, 1), já suavizado pelo jogo: × 5 = blocos por segundo
		final float passada = this.walkAnimation.speed(teste.getDataOrDefault(DataTickets.PARTIAL_TICK, 0f));
		if (passada < 0.05f) {
			this.noPasso = 0;
			// virou o corpo sem sair do lugar: marca passo, em vez de rodar como estátua no prato
			if (ficha.andar() > 0 && Math.abs(Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO)) > 1.5f && !teste.manager().getAnimationControllers().get(CONTROLADOR_ACAO).isPlayingTriggeredAnimation())
				this.viraAte = this.tickCount + 5;
			if (this.tickCount < this.viraAte && !isPassenger())
				return teste.setAndContinue(lacos.virando());
			if (isAggressive())
				return teste.setAndContinue(lacos.briga());
			return teste.setAndContinue(parado(teste, lacos));
		}

		this.proximaMania = -1;
		this.paradoDesde = -1;
		final double velocidade = passada * 5.0;
		if (velocidade > 0.8)
			largarGesto(teste);
		// o chão manda: anda, trota ou corre conforme a velocidade. Quem vai pelo ar se deita para a frente quando tem pressa
		this.noPasso = ficha.andar() > 0 ? ficha.passo(velocidade, this.noPasso) : (isAggressive() || isAssustado() || papel() == Papel.DESPEDIDA && !isShiftKeyDown() || (entityData.get(AO_LADO) & COM_PRESSA) != 0) ? 2 : 0;
		final double natural = ficha.natural(this.noPasso);
		if (natural > 0)
			teste.setControllerSpeed((float) Math.clamp(velocidade / natural, 0.5, PASSO_MAX));
		return teste.setAndContinue(lacos.passo(this.noPasso));
	}

	/** Parado ele só se mantém à tona, devagar; quanto mais depressa vai, mais forte rema. */
	private PlayState nadando(AnimationTest<GaloEntity> teste, Lacos lacos) {
		final double velocidade = this.walkAnimation.speed(teste.getDataOrDefault(DataTickets.PARTIAL_TICK, 0f)) * 5.0;
		this.noPasso = 0;
		this.proximaMania = -1;
		this.paradoDesde = -1;
		if (velocidade > 0.8)
			largarGesto(teste);
		teste.setControllerSpeed((float) Math.min(0.5 + velocidade * 0.35, PASSO_MAX));
		return teste.setAndContinue(lacos.nadando());
	}

	/** Cliente: andando (0), trotando (1) ou correndo (2), e até quando ele marca passo por ter virado o corpo parado. */
	private int noPasso, viraAte;

	/** Saiu andando no meio de um gesto de quem está parado: o gesto acaba ali. */
	private static void largarGesto(AnimationTest<GaloEntity> teste) {
		final AnimationController<GaloEntity> acao = teste.manager().getAnimationControllers().get(CONTROLADOR_ACAO);
		if (acao != null && acao.isPlayingTriggeredAnimation() && LARGA_SE_ANDAR.contains(clipeDe(acao)))
			teste.manager().stopTriggeredAnimation(CONTROLADOR_ACAO);
	}

	/** O nome curto do clipe que está neste controlador ("golpe_bico"); vazio = nenhum. */
	private static String clipeDe(AnimationController<GaloEntity> controlador) {
		if (controlador.getCurrentRawAnimation() == null)
			return "";
		final String nome = controlador.getCurrentRawAnimation().getAnimationStages().getFirst().animationName();
		return nome.substring(nome.lastIndexOf('.') + 1);
	}

	/** Cliente: o clipe da dança acabou de entrar e ainda está no começo dele, não no ponto do relógio. */
	private boolean entrouNaDanca;

	/**
	 * O arrasta-pé no compasso do mundo: o ponto da volta sai do relógio do jogo, igual para todos os galetos e para todos os
	 * jogadores. O clipe corre sozinho e a velocidade dele corrige aos poucos o que o relógio andou diferente.
	 */
	private PlayState dancando(AnimationTest<GaloEntity> teste, RawAnimation clipe) {
		final AnimationController<GaloEntity> controlador = teste.controller();
		final double volta = COMPASSO / 20.0, hora = (Math.floorMod(level().getGameTime(), COMPASSO) + teste.getDataOrDefault(DataTickets.PARTIAL_TICK, 0f)) / 20;
		if (!clipe.equals(controlador.getCurrentRawAnimation())) {
			this.entrouNaDanca = true;
			return teste.setAndContinue(clipe);
		}
		if (!controlador.isTransitioning()) {
			double falta = hora - controlador.getCurrentAnimationTime();
			falta -= volta * Math.round(falta / volta);
			if (this.entrouNaDanca || Math.abs(falta) > 0.25) {
				// quem entra na roda já entra no passo dos outros; dali em diante a velocidade cuida do resto
				this.entrouNaDanca = false;
				controlador.setAnimationTime(Math.min(hora, volta - 0.01));
			} else
				teste.setControllerSpeed((float) Math.clamp(1 + falta * 2, 0.7, 1.3));
		}
		return PlayState.CONTINUE;
	}

	/** Parado: as manias de vez em quando; o Wukocó fica 4 a 8 s no chão e depois sobe na nuvem. */
	private RawAnimation parado(AnimationTest<GaloEntity> teste, Lacos lacos) {
		final double agora = teste.renderState().getAnimatableAge();
		if (this.paradoDesde < 0 || this.paradoDesde > agora)
			this.paradoDesde = agora;
		if (noGesto(teste)) {
			// no meio de um serviço os pés ficam no chão, e nenhuma mania de corpo inteiro passa por cima do gesto
			this.paradoDesde = agora;
			this.proximaMania = -1;
			this.gestoAte = agora;
		}
		final boolean noChao = lacos.solo() != null && !this.soDesenho && agora - this.paradoDesde < 80 + (getId() % 5) * 20;
		mania(teste, agora, noChao);
		return noChao ? lacos.solo() : lacos.parado();
	}

	/** Cliente: a última hora em que foi visto no meio de um gesto de trabalho. */
	private double gestoAte = -100;

	/** Quanto o gesto de trabalho manda na cabeça agora (0 a 1): enquanto bica, ele não vira o pescoço para olhar. */
	public float atento(double agora) {
		return (float) Math.clamp(1 - (agora - this.gestoAte) / 5, 0, 1);
	}

	private static boolean noGesto(AnimationTest<GaloEntity> teste) {
		final AnimationController<GaloEntity> acao = teste.manager().getAnimationControllers().get(CONTROLADOR_ACAO);
		return acao != null && acao.isPlayingTriggeredAnimation() && clipeDe(acao).startsWith("trabalho_");
	}

	/**
	 * Parado e à toa: de 8 a 30 s, uma mania (ciscar, sacudir as penas, olhar em volta), como os quirks do Cobblemon.
	 * Uma em cada oito vezes é a apresentação dele; o Wukocó, ainda no chão, gira o bastão.
	 */
	private void mania(AnimationTest<GaloEntity> teste, double agora, boolean noChao) {
		if (papel() == Papel.RIVAL_VENCIDO || this.preso)
			return;
		if (this.proximaMania < 0 || this.proximaMania > agora + 700) {
			this.proximaMania = agora + (noChao && getRandom().nextInt(3) == 0 ? 30 : 160 + getRandom().nextInt(440));
			return;
		}
		if (agora < this.proximaMania)
			return;
		final var controladores = teste.manager().getAnimationControllers();
		final AnimationController<GaloEntity> acao = controladores.get(CONTROLADOR_ACAO), vida = controladores.get(CONTROLADOR_VIDA);
		if (acao == null || vida == null || acao.isPlayingTriggeredAnimation() || vida.isPlayingTriggeredAnimation())
			return;
		final Animacoes.Ficha ficha = clipes();
		if (noChao && ficha.tem(BASTAO))
			teste.manager().tryTriggerAnimation(CONTROLADOR_ACAO, BASTAO);
		else if (!noChao && !this.soDesenho && ficha.tem(APRESENTACAO) && getRandom().nextInt(8) == 0) // girando ou saltando, o rosto sairia do retrato
			teste.manager().tryTriggerAnimation(CONTROLADOR_ACAO, APRESENTACAO);
		else {
			String mania = MANIAS[getRandom().nextInt(MANIAS.length)];
			if (!ficha.tem(mania) || this.soDesenho && mania.equals("ciscar"))
				mania = "olhar"; // quem flutua ou é só um desenho não cisca
			teste.manager().tryTriggerAnimation(controlador(mania), mania);
		}
		this.proximaMania = agora + 160 + getRandom().nextInt(440);
	}

	/** Pisca a cada 2 a 8 s; uma em cada seis vezes, piscada dupla. Quem está caído, deitado ou se levantando abre e fecha os olhos no próprio clipe. */
	private PlayState piscar(AnimationTest<GaloEntity> teste) {
		final double agora = teste.renderState().getAnimatableAge();

		if (teste.controller().isPlayingTriggeredAnimation() && !teste.controller().hasAnimationFinished())
			return PlayState.CONTINUE;

		if (this.proximoPiscar < 0 || this.proximoPiscar > agora + 200 || isDormindo() || isDeitado() || feitoCasa() != FeitoCasa.NAO || isDeadOrDying() || isDesmaiado() || isLevantando()) {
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

	/** Corre para longe do jogador mais próximo enquanto está indo embora ({@link #irEmbora}). */
	static class IrEmboraGoal extends Goal {
		private final GaloEntity galo;

		IrEmboraGoal(GaloEntity galo) {
			this.galo = galo;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return this.galo.papel() == Papel.DESPEDIDA && this.galo.soltoPor == null;
		}

		@Override
		public void tick() {
			if (!this.galo.getNavigation().isDone())
				return;
			final Player perto = this.galo.level().getNearestPlayer(this.galo, 32);
			final Vec3 de = perto != null ? perto.position() : this.galo.position();
			final Vec3 para = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(this.galo, 16, 7, de);
			if (para != null)
				this.galo.getNavigation().moveTo(para.x, para.y, para.z, MOD_PERSEGUIR);
		}

		@Override
		public void stop() {
			this.galo.getNavigation().stop();
		}
	}

	/** Sentado feito casa ({@link FeitoCasa}), ele não anda, não olha e nem se mexe. */
	static class FazerDeCasaGoal extends Goal {
		private final GaloEntity galo;

		FazerDeCasaGoal(GaloEntity galo) {
			this.galo = galo;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return this.galo.feitoCasa() != FeitoCasa.NAO;
		}

		@Override
		public void start() {
			this.galo.getNavigation().stop();
			this.galo.setYHeadRot(this.galo.getYRot());
			this.galo.setYBodyRot(this.galo.getYRot());
			this.galo.setXRot(0);
		}
	}

	/**
	 * À noite, parado e sossegado, o galo dorme: para de andar e de olhar em volta. Acorda de manhã, ao levar dano ou
	 * quando leva um susto (a fuga tem prioridade maior e interrompe o sono). Quem é da noite (habitat noturno)
	 * dorme de dia.
	 */
	static class DormirGoal extends Goal {
		private final GaloEntity galo;
		private final boolean noturno;

		DormirGoal(GaloEntity galo) {
			this.galo = galo;
			this.noturno = br.galetocraft.spawn.HabitatGaletos.noturno(galo.especie());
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
			final Level mundo = this.galo.level();
			// o rival passa a noite acordado, à espera; o morador dorme quando o poleiro manda; ninguém dorme brigando nem com a terra invadida
			return !this.galo.bravo() && this.galo.brincadeira == null && !br.galetocraft.terra.Terras.emGuarda(this.galo) && !this.galo.morador() && this.galo.papel() != Papel.DESPEDIDA && !this.galo.papel().rival()
					&& (this.galo.papel() != Papel.CHEFE || br.galetocraft.chefe.ChefesNoMundo.dorme(this.galo)) && this.galo.chegada == null && mundo.dimensionType().hasSkyLight() && (this.noturno ? mundo.isBrightOutside() : mundo.isDarkOutside())
					&& !this.galo.isAssustado() && this.galo.onGround() && !this.galo.isInWater();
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

	/**
	 * Voo curto das espécies com o clipe "voo" (Sirenocó, Quetzalcocó e Wukocó na nuvem): sobe 2 a 4 blocos, atravessa
	 * 8 a 16 blocos e pousa devagar. Só de vez em quando, sossegado e acordado; não leva dano de queda.
	 */
	static class VoarGoal extends Goal {
		private static final int DURACAO = 160, POUSO = 120;
		private final GaloEntity galo;
		private Vec3 destino = Vec3.ZERO;
		private int ticks;

		VoarGoal(GaloEntity galo) {
			this.galo = galo;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			// o morador não voa: iria parar no telhado
			if (this.galo.morador() || this.galo.montaria() || !this.galo.aToa() || !(this.galo.onGround() || this.galo.isInWater()) || this.galo.tickCount < this.galo.acaoAte
					|| this.galo.getRandom().nextInt(reducedTickDelay(700)) != 0)
				return false;
			final double angulo = this.galo.getRandom().nextDouble() * Math.PI * 2, longe = 8 + this.galo.getRandom().nextInt(9);
			this.destino = this.galo.position().add(Math.cos(angulo) * longe, 2 + this.galo.getRandom().nextInt(3), Math.sin(angulo) * longe);
			if (!this.galo.isWithinHome(this.destino))
				return false; // o rival não voa para longe do lugar dele
			// precisa de céu livre em cima: não sai voando debaixo de um teto
			return this.galo.level().noCollision(this.galo, this.galo.getBoundingBox().expandTowards(0, this.destino.y - this.galo.getY(), 0));
		}

		@Override
		public boolean canContinueToUse() {
			return this.galo.isVoando() && this.galo.isAlive() && this.ticks < DURACAO + POUSO;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			this.galo.getNavigation().stop();
			this.galo.situacao(VOANDO);
		}

		@Override
		public void tick() {
			this.ticks++;
			this.galo.resetFallDistance();
			final Vec3 falta = this.destino.subtract(this.galo.position());
			final double noPlano = Math.sqrt(falta.x * falta.x + falta.z * falta.z);
			final boolean pousando = this.ticks > DURACAO || noPlano < 1.2 || this.ticks > 10 && this.galo.horizontalCollision;
			if (pousando && this.ticks <= DURACAO)
				this.ticks = DURACAO + 1;
			if (pousando && (this.galo.onGround() || this.galo.isInWater())) {
				this.galo.situacao(NORMAL);
				return;
			}
			final double v = pousando ? 0.05 : Math.min(0.22, 0.02 * this.ticks);
			final Vec3 rumo = noPlano < 0.01 ? Vec3.ZERO : new Vec3(falta.x / noPlano * v, 0, falta.z / noPlano * v);
			final double sobe = pousando ? -0.14 : Math.clamp(falta.y * 0.12, -0.12, 0.16);
			this.galo.setDeltaMovement(this.galo.getDeltaMovement().scale(0.6).add(new Vec3(rumo.x, sobe, rumo.z).scale(0.4)));
			if (rumo != Vec3.ZERO) {
				final float yaw = (float) (Math.toDegrees(Math.atan2(rumo.z, rumo.x)) - 90);
				this.galo.setYRot(net.minecraft.util.Mth.approachDegrees(this.galo.getYRot(), yaw, 8));
				this.galo.setYBodyRot(this.galo.getYRot());
				this.galo.setYHeadRot(this.galo.getYRot());
			}
		}

		@Override
		public void stop() {
			this.galo.resetFallDistance();
			if (this.galo.isVoando())
				this.galo.situacao(NORMAL);
		}
	}
}
