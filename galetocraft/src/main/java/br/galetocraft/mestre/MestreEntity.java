package br.galetocraft.mestre;

import br.galetocraft.efeito.Miudos;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.SeguirViagemGoal;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.GenteEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um Mestre Elemental no mundo (acervo oficial v1.1, 10/11/2026). Chega tocando o berrante, acampa por três dias do jogo
 * (ideia 20) e segue viagem: senta no banco de tronco, olha o fogo, estica as pernas por perto e, com um clique, abre o
 * treino. Não leva dano, não é empurrado e não some do nada. A classe (Instrutor 65%, Veterano 25%, Mestre 10%) é sorteada
 * quando ele chega. Visual provisório: o banco ainda não tem arte aprovada dos Mestres.
 * <p>
 * O acampamento é desenhado junto com ele ({@link #campo}): não há bloco nem outra entidade que possa ficar para trás.
 */
public class MestreEntity extends GenteEntity {
	private static final EntityDataAccessor<String> SLUG = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> CLASSE = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Optional<BlockPos>> FOGUEIRA = SynchedEntityData.defineId(MestreEntity.class,
			EntityDataSerializers.OPTIONAL_BLOCK_POS);
	/** Lado do banco (0 a 3) e, daí para cima, as peças que couberam. */
	private static final EntityDataAccessor<Integer> CAMPO = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> ESTADO = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.BYTE);
	/** O que ele está dizendo na cadeira ({@link Prosa}); vazio = calado. */
	private static final EntityDataAccessor<String> FALA = SynchedEntityData.defineId(MestreEntity.class, EntityDataSerializers.STRING);
	private static final int SENTADO = 1, APAGADA = 2, RECOLHIDO = 4, TOCANDO = 8, ACENANDO = 16, FORA = 32, OFERECENDO = 64;
	/** Até onde ele deixa o acampamento para sentar numa cadeira ou na roda dos Mestres. */
	static final double VAI_ATE = 128;

	/** Quanto dura o toque do berrante na chegada, e o adeus antes de pegar a estrada (com e sem acampamento). */
	private static final int TICKS_BERRANTE = 90, TICKS_BERRANTE_BAIXINHO = 55, TICKS_FALA = 80, TICKS_ADEUS = 60, TICKS_ADEUS_CONVIDADO = 25;
	/** Some, no mais tardar, depois de andar este tanto. */
	private static final int TICKS_ESTRADA = 200;
	/** Daqui em diante ninguém está mais falando com ele. */
	static final double ALCANCE_DA_CONVERSA = 12;

	/** Quem desenha a fumaça (o lado do cliente liga isto na partida). */
	public static Consumer<MestreEntity> fumaca = m -> {};

	private final Set<UUID> conversa = new HashSet<>(), alunos = new HashSet<>();
	/** Tempo do mundo em que chegou; -1 = Mestre de mundo antigo, que ainda não começou a contar. */
	private long chegada = -1;
	private boolean convidado;
	private Consumer<ServerPlayer> aoClicar;
	private int tocando, falando, responder, indo = -1;
	/** A cadeira em que ele veio sentar (ideia 22; nulo = não veio por cadeira nenhuma). */
	private BlockPos cadeira;
	/** A casa em que ele mora, quando é lá que está (nulo = na estrada, numa cadeira ou na Noite dos Mestres). */
	private @Nullable Casa casa;

	/**
	 * A casa de um Mestre no mundo (terra.CasasDosMestres).
	 *
	 * @param assento  os pés dele, sentado
	 * @param giro     para onde ele olha, sentado
	 * @param terreiro o meio do terreiro da frente, no chão
	 * @param paraCasa do terreiro para a casa, no plano e de tamanho 1
	 */
	public record Casa(Vec3 assento, float giro, Vec3 terreiro, Vec3 paraCasa) {}

	/** Sem ninguém a esta distância, a casa fica vazia; quando alguém chega, ele já está lá. */
	private static final double SOZINHO = 80;

	public MestreEntity(EntityType<? extends MestreEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	public static AttributeSupplier.Builder criarAtributos() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, PASSO)
				.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	private static final double PASSO = 0.3;

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(SLUG, "terreiro");
		b.define(CLASSE, 0);
		b.define(FOGUEIRA, Optional.empty());
		b.define(CAMPO, 0);
		b.define(ESTADO, (byte) 0);
		b.define(FALA, "");
	}

	// ---------------------------------------------------------------- quem é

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
		if (dados() != null) {
			setCustomName(Mestres.nome(slug));
			setCustomNameVisible(true);
		}
	}

	private boolean estado(int marca) {
		return (entityData.get(ESTADO) & marca) != 0;
	}

	private void estado(int marca, boolean sim) {
		final int e = entityData.get(ESTADO);
		entityData.set(ESTADO, (byte) (sim ? e | marca : e & ~marca));
	}

	/** Sentado: o corpo fica virado para onde ele sentou e só a cabeça acompanha quem chega. */
	public boolean sentado() {
		return estado(SENTADO);
	}

	/**
	 * Senta ou levanta. O assento fica 0,45 bloco acima dos pés dele (a altura do tronco do acampamento e de uma cadeira):
	 * ponha-o no chão, no lugar do assento, já virado para a frente.
	 */
	public void sentar(boolean sim) {
		if (sim) {
			getNavigation().stop();
			setDeltaMovement(Vec3.ZERO);
			yBodyRot = getYRot();
		}
		estado(SENTADO, sim);
	}

	/** Está tocando o berrante? */
	public boolean tocando() {
		return estado(TOCANDO);
	}

	/** Começa ou para de acenar, sem ir embora. */
	public void acenar(boolean sim) {
		estado(ACENANDO, sim);
	}

	/** Está dando adeus? */
	public boolean acenando() {
		return estado(ACENANDO);
	}

	/** Estende o que segura, com as duas mãos, para quem está na frente ver; vazio = baixa os braços. */
	void oferecer(ItemStack item) {
		setItemSlot(EquipmentSlot.MAINHAND, item);
		setDropChance(EquipmentSlot.MAINHAND, 0);
		estado(OFERECENDO, !item.isEmpty());
	}

	public boolean oferecendo() {
		return estado(OFERECENDO);
	}

	// ---------------------------------------------------------------- o acampamento

	/** Onde ele acampa, mesmo quando as peças estão recolhidas (treino, partida). Nulo = sem acampamento. */
	public Acampamento.Campo campo() {
		final int c = entityData.get(CAMPO);
		return entityData.get(FOGUEIRA).map(p -> new Acampamento.Campo(p, c & 3, c >> 2)).orElse(null);
	}

	/** O acampamento que se vê agora; some durante o treino, porque a arena ocupa o lugar. */
	public Acampamento.Campo campoAVista() {
		return estado(RECOLHIDO) ? null : campo();
	}

	public boolean fogoAceso() {
		return campoAVista() != null && !estado(APAGADA);
	}

	private void acampar(Acampamento.Campo c) {
		entityData.set(FOGUEIRA, Optional.of(c.fogueira()));
		entityData.set(CAMPO, c.lado() | c.pecas() << 2);
		estado(APAGADA, false);
	}

	/** Chegou agora: começa a contar os dias, acende a fogueira (se couber) e toca o berrante. */
	void chegar(Acampamento.Campo c) {
		chegada = level().getGameTime();
		if (c != null) {
			acampar(c);
			noAssento(c);
			sentar(true);
		}
		tocar(TICKS_BERRANTE);
	}

	private void tocar(int ticks) {
		tocando = ticks;
		estado(TOCANDO, true);
		setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOAT_HORN));
		setDropChance(EquipmentSlot.MAINHAND, 0);
		startUsingItem(InteractionHand.MAIN_HAND);
	}

	private void noAssento(Acampamento.Campo c) {
		stopRiding();
		final Vec3 p = c.assento();
		snapTo(p.x, p.y, p.z, Mth.wrapDegrees(c.giro() + 180), 0);
		yHeadRot = yBodyRot = getYRot();
	}

	private void guardarBerrante() {
		tocando = 0;
		estado(TOCANDO, false);
		stopUsingItem();
		setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
	}

	/** Quantos ticks do mundo faltam para ele ir embora; negativo se ainda não começou a contar. */
	public long falta() {
		return chegada < 0 ? -1 : Math.max(0, chegada + Acampamento.regras().estadia() - level().getGameTime());
	}

	/** Só para o teste automático: muda a hora em que ele chegou (-1 = Mestre de mundo antigo, sem data nem fogueira). */
	public void testeChegou(long quando) {
		chegada = quando;
		if (quando < 0)
			entityData.set(FOGUEIRA, Optional.empty());
	}

	// ---------------------------------------------------------------- convidado

	/**
	 * Posto num lugar por outra parte do jogo ({@link Mestres#convidar}): não acampa, não conta dias, não vai embora sozinho e
	 * não é salvo com o mundo. Quem convidou manda embora com {@link #irEmbora}.
	 */
	public boolean convidado() {
		return convidado;
	}

	void tornarConvidado() {
		convidado = true;
	}

	/** O que acontece quando alguém clica neste Mestre, no lugar da conversa de sempre (nulo = a conversa). Não é salvo. */
	public void aoClicar(Consumer<ServerPlayer> acao) {
		aoClicar = acao;
	}

	// ---------------------------------------------------------------- na cadeira

	/** Vem sentar nesta cadeira e fica até de manhã; o clique é da cadeira. Só para um convidado. */
	void visitar(BlockPos onde, BiConsumer<ServerPlayer, MestreEntity> clique) {
		cadeira = onde.immutable();
		aoClicar = p -> clique.accept(p, this);
	}

	/** A cadeira em que ele veio sentar, ou nulo. */
	public BlockPos cadeira() {
		return cadeira;
	}

	/** Está em casa: fica sentado no lugar dele e ensina quem vier. Só para um convidado. */
	public void morar(Casa onde) {
		casa = onde;
		ajeitar();
	}

	/** A casa em que ele está, ou nulo. */
	public @Nullable Casa casa() {
		return casa;
	}

	private void ajeitar() {
		snapTo(casa.assento.x, casa.assento.y, casa.assento.z, Mth.wrapDegrees(casa.giro), 0);
		yHeadRot = yBodyRot = getYRot();
		// tiraram o banco: ele espera em pé
		sentar(!level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty());
	}

	/** O berrante da visita: curto, só para quem está em casa. */
	void tocarBaixinho() {
		tocar(TICKS_BERRANTE_BAIXINHO);
	}

	/** O que ele está dizendo agora, para o balão (nulo = calado). */
	public Component fala() {
		final String f = entityData.get(FALA);
		return f.isEmpty() ? null : Prosa.texto(f);
	}

	void dizer(Prosa o) {
		entityData.set(FALA, o.sortear(getRandom()));
		falando = TICKS_FALA;
	}

	/** Levantar no lugar o deixaria com as pernas dentro do assento: dá um passo à frente, se houver onde pisar. */
	private void sairDaCadeira() {
		final Vec3 frente = Vec3.directionFromRotation(0, getYRot());
		for (double passo : new double[] { 0.95, 0.7 }) {
			final Vec3 d = frente.scale(passo);
			if (level().noCollision(this, getBoundingBox().move(d.x, 0.05, d.z))) {
				snapTo(getX() + d.x, getY(), getZ() + d.z, getYRot(), 0);
				return;
			}
		}
	}

	/** Tiraram a cadeira, amanheceu ou os Mestres se juntaram aqui perto: despede-se e vai. */
	private void conferirCadeira(ServerLevel mundo, boolean ocupado) {
		final boolean temCadeira = mundo.getBlockState(cadeira).getBlock() instanceof CadeiraBlock c && c.mestre.equals(slug());
		final boolean roda = NoiteDosMestres.perto(mundo, position(), Cadeiras.VAI_PARA_A_RODA);
		if (temCadeira && mundo.getBlockEntity(cadeira) instanceof CadeiraMemoria c && c.visita != this) {
			// tiraram a cadeira e puseram de novo no mesmo lugar, talvez virada: ele se ajeita nela
			c.visita = this;
			estado(SENTADO, false);
		}
		if (ocupado || GerenciadorRinhas.emCenaCom(this) || temCadeira && Cadeiras.noite(mundo) && !roda)
			return;
		if (roda && mundo.getBlockEntity(cadeira) instanceof CadeiraMemoria c)
			c.naRoda = true;
		dizer(roda ? Prosa.RODA : Prosa.ADEUS);
		irEmbora();
	}

	// ---------------------------------------------------------------- um lugar de cada vez

	/** Está numa cadeira ou na roda dos Mestres: o acampamento fica aceso, mas sem ninguém. */
	public boolean fora() {
		return estado(FORA);
	}

	private boolean emOutroLugar(ServerLevel mundo) {
		return !mundo.getEntitiesOfClass(MestreEntity.class, getBoundingBox().inflate(VAI_ATE), m -> m.convidado && m.slug().equals(slug())).isEmpty();
	}

	@Override
	public boolean isInvisible() {
		return fora() || super.isInvisible();
	}

	@Override
	public boolean isPickable() {
		return !fora() && super.isPickable();
	}

	@Override
	public boolean shouldBeSaved() {
		return !convidado && super.shouldBeSaved();
	}

	// ---------------------------------------------------------------- conversa, treino e partida

	/** Alguém está com a tela dele aberta ou treinando com ele: nessa hora ele não vai embora. */
	public boolean ocupado() {
		conversa.removeIf(id -> !(level().getPlayerByUUID(id) instanceof Player p) || !p.isAlive()
				|| p.distanceToSqr(this) > ALCANCE_DA_CONVERSA * ALCANCE_DA_CONVERSA);
		alunos.removeIf(id -> !(level().getPlayerByUUID(id) instanceof ServerPlayer p) || !GerenciadorRinhas.emRinha(p));
		return !conversa.isEmpty() || !alunos.isEmpty();
	}

	/** Está treinando com outra pessoa? */
	boolean treinandoComOutro(ServerPlayer p) {
		ocupado();
		return alunos.stream().anyMatch(id -> !id.equals(p.getUUID()));
	}

	void conversar(ServerPlayer p, boolean abriu) {
		if (abriu)
			conversa.add(p.getUUID());
		else
			conversa.remove(p.getUUID());
	}

	/** O treino começou: a arena toma o lugar do acampamento até acabar. */
	void treinar(ServerPlayer p) {
		if (tocando > 0)
			guardarBerrante();
		conversa.remove(p.getUUID());
		alunos.add(p.getUUID());
		estado(SENTADO, false);
		estado(RECOLHIDO, true);
	}

	/** Já se despediu e está de saída. */
	public boolean indoEmbora() {
		return indo >= 0;
	}

	/** Despede-se de quem está perto, apaga o fogo, segue viagem andando e some. */
	public void irEmbora() {
		if (indo >= 0 || !(level() instanceof ServerLevel mundo))
			return;
		if (tocando > 0)
			guardarBerrante();
		indo = 0;
		if (cadeira != null && sentado())
			sairDaCadeira();
		sentar(false);
		estado(ACENANDO, true);
		if (fogoAceso()) {
			final Vec3 f = campo().fogo();
			estado(APAGADA, true);
			mundo.playSound(null, f.x, f.y, f.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.7f, 1.1f);
			mundo.sendParticles(Miudos.FUMACA, f.x, f.y + 0.6, f.z, 12, 0.2, 0.3, 0.2, 0.01);
		}
		if (!convidado)
			for (ServerPlayer p : mundo.players())
				if (p.distanceToSqr(this) < 48 * 48)
					p.displayClientMessage(Textos.t("mestres.adeus", Mestres.nome(slug())).withStyle(ChatFormatting.GOLD), false);
	}

	/** A arena de uma Rinha está montada em cima do acampamento? (ela fica de pé ainda um pouco depois do fim do treino) */
	private boolean arenaEmCima() {
		final Acampamento.Campo c = campo();
		return c != null && !level().getEntitiesOfClass(Display.class, c.caixa(), e -> e.getTags().contains("galetocraft_arena")).isEmpty();
	}

	/** Uma vez por segundo, no fim do tick do servidor: os dias passaram? */
	void conferirEstadia(ServerLevel mundo) {
		final boolean ocupado = ocupado(), anda = mundo.isPositionEntityTicking(blockPosition());
		if (indo < 0)
			estado(RECOLHIDO, !alunos.isEmpty() || arenaEmCima());
		else if (!anda)
			discard(); // já se despediu e ficou longe de todo mundo: não há quem o veja partir
		if (cadeira != null && indo < 0)
			conferirCadeira(mundo, ocupado);
		if (casa != null && !ocupado && !GerenciadorRinhas.emCenaCom(this) && (mundo.getNearestPlayer(this, SOZINHO) == null || NoiteDosMestres.perto(mundo, position(), Cadeiras.VAI_PARA_A_RODA)))
			discard();
		if (!convidado)
			estado(FORA, indo < 0 && !ocupado && emOutroLugar(mundo));
		if (convidado || indo >= 0 || ocupado || fora())
			return;
		final long agora = mundo.getGameTime();
		if (chegada < 0) {
			if (mundo.getNearestPlayer(this, Acampamento.regras().comecaA()) == null)
				return;
			// Mestre de mundo antigo: acende a fogueira onde está e passa a contar os dias
			chegada = agora;
			final Acampamento.Campo c = Acampamento.procurar(mundo, blockPosition().getX(), blockPosition().getZ(), 6, getRandom());
			if (c != null && Math.abs(c.fogueira().getY() - getY()) < 4)
				acampar(c);
		} else if (Acampamento.acabou(chegada, agora)) {
			if (anda)
				irEmbora();
			else
				discard();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (tocando > 0 && --tocando == 0)
			guardarBerrante();
		if (falando > 0 && --falando == 0)
			entityData.set(FALA, "");
		if (responder > 0 && --responder == 0 && sentado())
			dizer(Prosa.RESPOSTA);
		final int adeus = campo() == null ? TICKS_ADEUS_CONVIDADO : TICKS_ADEUS;
		if (indo >= 0 && indo < adeus && ++indo == adeus) {
			estado(ACENANDO, false);
			if (campoAVista() != null) {
				final Vec3 f = campo().fogo();
				estado(RECOLHIDO, true);
				mundo.sendParticles(Miudos.NUVEM, f.x, f.y + 0.4, f.z, 40, 1.4, 0.3, 1.4, 0.02);
				mundo.playSound(null, f.x, f.y, f.z, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0f, 0.8f);
			}
		}
	}

	private boolean naEstrada() {
		return indo >= (campo() == null ? TICKS_ADEUS_CONVIDADO : TICKS_ADEUS);
	}

	// ---------------------------------------------------------------- o que ele faz

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SeguirViagemGoal(this, 0.9, TICKS_ESTRADA, this::naEstrada));
		goalSelector.addGoal(2, new AssistirGoal());
		goalSelector.addGoal(3, new AcamparGoal());
		goalSelector.addGoal(3, new CadeiraGoal());
		goalSelector.addGoal(3, new CasaGoal());
		goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0f, 1.0f));
		goalSelector.addGoal(5, new RandomLookAroundGoal(this));
	}

	/** Sentado, só a cabeça vira. */
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
				if (!sentado()) {
					super.clientTick();
					return;
				}
				yBodyRot = getYRot();
				yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, getMaxHeadYRot());
			}
		};
	}

	/** No treino, ele acompanha a briga com os olhos. */
	private final class AssistirGoal extends Goal {
		private Entity briga;
		private int procurar;

		AssistirGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return !alunos.isEmpty();
		}

		@Override
		public void tick() {
			if (--procurar <= 0) {
				procurar = 20;
				final List<GaloEntity> l = level().getEntitiesOfClass(GaloEntity.class, getBoundingBox().inflate(14), GaloEntity::emRinha);
				briga = l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
			}
			if (briga != null)
				getLookControl().setLookAt(briga);
		}
	}

	/** A vida no acampamento: senta, olha o fogo, repara em quem chega, estica as pernas e volta para o banco. */
	private final class AcamparGoal extends Goal {
		private static final int SENTA = 0, ANDA = 1, PARA = 2, VOLTA = 3;
		private int fazendo, resta, olhar;
		private Player perto;

		AcamparGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return campo() != null && tocando == 0 && indo < 0 && alunos.isEmpty() && !estado(RECOLHIDO);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			voltar();
		}

		@Override
		public void stop() {
			sentar(false);
			getNavigation().stop();
		}

		private double ateOBanco() {
			return campo().assento().distanceTo(position());
		}

		private void voltar() {
			fazendo = VOLTA;
			resta = 240;
			estado(SENTADO, false);
		}

		private void sentarNoBanco() {
			fazendo = SENTA;
			resta = 500 + getRandom().nextInt(900);
			noAssento(campo());
			sentar(true);
		}

		@Override
		public void tick() {
			resta--;
			if (--olhar <= 0) {
				olhar = 20;
				perto = level().getNearestPlayer(MestreEntity.this, 9);
				if (campo() != null)
					conferirLugar();
			}
			// ficou sem acampamento (construíram em cima e não há outro canto): o jogo só troca de tarefa no tick seguinte
			if (campo() == null)
				return;
			final boolean falando = !conversa.isEmpty();
			switch (fazendo) {
				case SENTA -> {
					if (ateOBanco() > 1.2)
						voltar();
					else if (resta <= 0 && !falando && perto == null)
						andar();
					// ora o fogo, ora quem chegou
					else if (perto != null && (falando || (resta / 90) % 3 != 0))
						getLookControl().setLookAt(perto);
					else
						getLookControl().setLookAt(campo().fogo().add(0, 0.5, 0));
				}
				case ANDA -> {
					if (resta <= 0 || getNavigation().isDone() || falando || perto != null && perto.distanceToSqr(MestreEntity.this) < 9)
						parar();
				}
				case PARA -> {
					if (perto != null)
						getLookControl().setLookAt(perto);
					if (resta <= 0 && !falando) {
						if (getRandom().nextInt(3) == 0)
							andar();
						else
							voltar();
					}
				}
				default -> {
					if (ateOBanco() < 1.3)
						sentarNoBanco();
					else if (resta <= 0)
						reaparecer();
					else if (getNavigation().isDone()) {
						final Vec3 a = campo().assento();
						// sem caminho até o banco: não insiste, reaparece lá
						if (!getNavigation().moveTo(a.x, a.y, a.z, 1.0))
							resta = Math.min(resta, 40);
					}
				}
			}
		}

		private void andar() {
			final List<Vec3> l = Acampamento.passeios(campo());
			final Vec3 p = l.get(getRandom().nextInt(l.size()));
			estado(SENTADO, false);
			if (getNavigation().moveTo(p.x, p.y, p.z, 0.65)) {
				fazendo = ANDA;
				resta = 160;
			} else
				parar();
		}

		private void parar() {
			getNavigation().stop();
			fazendo = PARA;
			resta = 60 + getRandom().nextInt(80);
		}

		private void reaparecer() {
			if (level() instanceof ServerLevel mundo)
				mundo.sendParticles(Miudos.NUVEM, getX(), getY() + 1, getZ(), 12, 0.3, 0.6, 0.3, 0.02);
			sentarNoBanco();
		}

		/** Alguém cavou ou construiu no acampamento: ele se ajeita por perto, ou fica sem fogueira. */
		private void conferirLugar() {
			final Acampamento.Campo c = campo();
			if (!(level() instanceof ServerLevel mundo) || (tickCount & 63) >= 20 || Acampamento.serve(mundo, c))
				return;
			final Acampamento.Campo novo = Acampamento.procurar(mundo, c.fogueira().getX(), c.fogueira().getZ(), 8, getRandom());
			if (novo != null && Math.abs(novo.fogueira().getY() - c.fogueira().getY()) < 6) {
				acampar(novo);
				voltar();
			} else {
				entityData.set(FOGUEIRA, Optional.empty());
				sentar(false);
			}
		}
	}

	/** Em casa: sentado no lugar dele, repara em quem chega. Depois de um treino, volta para lá. */
	private final class CasaGoal extends Goal {
		private static final int DEMORA = 160;
		private int resta, olhar;
		private Player perto;

		CasaGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return casa != null && indo < 0 && alunos.isEmpty() && !GerenciadorRinhas.emCenaCom(MestreEntity.this);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			resta = DEMORA;
		}

		@Override
		public void stop() {
			sentar(false);
			getNavigation().stop();
		}

		@Override
		public void tick() {
			if (casa.assento.distanceTo(position()) > 0.4) {
				estado(SENTADO, false);
				if (casa.assento.distanceTo(position()) < 1.6 || --resta <= 0) {
					if (resta <= 0 && level() instanceof ServerLevel mundo)
						mundo.sendParticles(Miudos.NUVEM, getX(), getY() + 1, getZ(), 12, 0.3, 0.6, 0.3, 0.02);
					getNavigation().stop();
					ajeitar();
				} else if (getNavigation().isDone() && !getNavigation().moveTo(casa.assento.x, casa.assento.y, casa.assento.z, 0.9))
					resta = Math.min(resta, 20); // sem caminho: não insiste, reaparece lá
				return;
			}
			resta = DEMORA;
			if (--olhar <= 0) {
				olhar = 20;
				perto = level().getNearestPlayer(MestreEntity.this, 14);
			}
			if (perto != null)
				getLookControl().setLookAt(perto);
			else
				getLookControl().setLookAt(casa.terreiro.add(0, 1, 0));
		}
	}

	/** A visita: vem andando até a cadeira, senta, olha quem chega e puxa conversa, nem que seja com o ar. */
	private final class CadeiraGoal extends Goal {
		private static final int DEMORA = 200;
		private boolean chegou;
		private int resta, olhar, conversa;
		private Entity atencao;

		CadeiraGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return cadeira != null && tocando == 0 && indo < 0 && alunos.isEmpty() && !GerenciadorRinhas.emCenaCom(MestreEntity.this)
					&& level().getBlockEntity(cadeira) instanceof CadeiraMemoria;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			resta = DEMORA;
			conversa = 60;
		}

		@Override
		public void stop() {
			sentar(false);
			getNavigation().stop();
		}

		@Override
		public void tick() {
			if (!(level().getBlockEntity(cadeira) instanceof CadeiraMemoria c))
				return;
			final Vec3 pes = Cadeiras.aosPes(c);
			if (sentado() && pes.distanceTo(position()) < 0.3) {
				prosear();
				return;
			}
			estado(SENTADO, false);
			final boolean ocupada = AssentoEntity.em(level(), cadeira) != null;
			if (pes.distanceTo(position()) < 1.6 || --resta <= 0) {
				if (!ocupada)
					sentarNela(c, pes);
			} else if (getNavigation().isDone()) {
				final BlockPos p = cadeira.relative(Cadeiras.frente(c));
				// sem caminho até ela: não insiste, reaparece lá
				if (!getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.8))
					resta = Math.min(resta, 20);
			}
		}

		private void sentarNela(CadeiraMemoria c, Vec3 pes) {
			if (resta <= 0 && level() instanceof ServerLevel mundo)
				mundo.sendParticles(Miudos.NUVEM, getX(), getY() + 1, getZ(), 12, 0.3, 0.6, 0.3, 0.02);
			resta = DEMORA;
			getNavigation().stop();
			snapTo(pes.x, pes.y, pes.z, Mth.wrapDegrees(Cadeiras.frente(c).toYRot()), 0);
			yHeadRot = yBodyRot = getYRot();
			sentar(true);
			playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6f, 0.9f);
			if (!chegou)
				dizer(Prosa.CHEGOU);
			chegou = true;
		}

		/** De vez em quando solta uma frase; se há outro Mestre sentado por perto, ele responde. */
		private void prosear() {
			if (--olhar <= 0) {
				olhar = 20;
				final Player perto = level().getNearestPlayer(MestreEntity.this, 9);
				atencao = perto != null ? perto : vizinho();
			}
			if (atencao != null)
				getLookControl().setLookAt(atencao);
			if (--conversa > 0 || !MestreEntity.this.conversa.isEmpty())
				return;
			conversa = 420 + getRandom().nextInt(500);
			if (falando > 0 || level().getNearestPlayer(MestreEntity.this, 20) == null)
				return;
			dizer(Prosa.CONVERSA);
			final MestreEntity outro = vizinho();
			if (outro != null)
				outro.responder = TICKS_FALA + 10;
		}

		private MestreEntity vizinho() {
			final List<MestreEntity> l = level().getEntitiesOfClass(MestreEntity.class, getBoundingBox().inflate(7), m -> m != MestreEntity.this && m.cadeira != null && m.sentado());
			return l.isEmpty() ? null : l.get(getRandom().nextInt(l.size()));
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide())
			fumaca.accept(this);
	}

	// ---------------------------------------------------------------- com os outros

	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (jogador instanceof ServerPlayer sp && mao == InteractionHand.MAIN_HAND) {
			if (indo >= 0)
				sp.displayClientMessage(Textos.t("mestres.de_saida", Mestres.nome(slug())).withStyle(ChatFormatting.GRAY), true);
			else if (treinandoComOutro(sp))
				sp.displayClientMessage(Textos.t("mestres.ocupado", Mestres.nome(slug())).withStyle(ChatFormatting.GRAY), true);
			else if (aoClicar != null)
				aoClicar.accept(sp);
			else
				Mestres.abrir(sp, this);
		}
		return InteractionResult.SUCCESS;
	}

	/** Com o acampamento, dá para ver de mais longe do que só a pessoa. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distancia) {
		return campoAVista() != null && distancia < 128 * 128 || super.shouldRenderAtSqrDistance(distancia);
	}

	// ---------------------------------------------------------------- salvo com o mundo

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {
		super.addAdditionalSaveData(saida);
		saida.putString("mestre", slug());
		saida.putInt("classe", classe());
		saida.putLong("chegada", chegada);
		entityData.get(FOGUEIRA).ifPresent(p -> {
			saida.store("fogueira", BlockPos.CODEC, p);
			saida.putInt("campo", entityData.get(CAMPO));
		});
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {
		super.readAdditionalSaveData(entrada);
		definir(entrada.getStringOr("mestre", "terreiro"), entrada.getIntOr("classe", 0));
		// nos mundos antigos o Mestre não andava: a velocidade salva era zero
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(PASSO);
		setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		chegada = Math.min(entrada.getLongOr("chegada", -1), level().getGameTime());
		entityData.set(FOGUEIRA, entrada.read("fogueira", BlockPos.CODEC));
		entityData.set(CAMPO, entrada.getIntOr("campo", 0));
	}
}
