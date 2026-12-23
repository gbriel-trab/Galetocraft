package br.galetocraft.galista;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * O galista de passagem (ideia 21): chega a pé com dois galetos, grita o desafio, espera a resposta e segue viagem. Nunca
 * corre atrás de ninguém, não leva dano, não empurra e não é salvo no mundo: quando some, os dois galetos somem junto.
 * Aqui mora o que ele faz com o corpo; quando ele vem e o que a Rinha muda ficam em {@link Galistas}.
 */
public class GalistaEntity extends PathfinderMob {
	/** O que ele está fazendo agora. */
	public enum Momento { CHEGANDO, ESPERANDO, RINHA, CONVERSA, BEBENDO, PARTINDO }

	/** Uma frase dele e, se houver, um recado do jogo que sai junto, só para o jogador. */
	record Fala(Component frase, Component recado) {}

	private static final EntityDataAccessor<Integer> APARENCIA = SynchedEntityData.defineId(GalistaEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> BEBENDO = SynchedEntityData.defineId(GalistaEntity.class, EntityDataSerializers.BOOLEAN);
	/** O balão em cima da cabeça. */
	private static final EntityDataAccessor<Optional<Component>> FALA = SynchedEntityData.defineId(GalistaEntity.class, EntityDataSerializers.OPTIONAL_COMPONENT);

	/** Para a esta distância do jogador. */
	private static final double PARA = 4.6;
	/** No meio de outra Rinha do jogador, ele espera do lado de fora da roda. */
	private static final double FORA_DA_RODA = 12;
	/** Até onde ele vai atrás de quem mudou de lugar enquanto ele chegava, contando de onde o jogador estava. */
	private static final double MUDOU_DE_LUGAR = 16;
	/** Grita só para quem pode ouvir. */
	private static final double OUVE = 24;
	/** Some a esta distância de todos, ou bem antes se ninguém está vendo. */
	private static final double SOME = 64, SOME_ESCONDIDO = 24;
	private static final int MAXIMO_CHEGANDO = 1800, MAXIMO_PARTINDO = 1600;
	/** O passo dele, em blocos por segundo: o do galeto mais lento, entre estes dois. */
	private static final double PASSO_MIN = 1.3, PASSO_MAX = 1.9;
	/** Quanto o andar e o correr de um galeto podem acelerar sem as pernas virarem um borrão (como no GaloEntity). */
	private static final double ANDAR_MAX = 1.9, CORRER_MAX = 2.4;
	private static final double ATRIBUTO_PASSO = 0.2;

	private Momento momento = Momento.CHEGANDO;
	/** Tick em que o momento começou. */
	private int desde;
	private UUID jogador;
	/** Onde o jogador estava quando ele foi chamado, e o último lugar para onde ele fez caminho. */
	private Vec3 chamado = Vec3.ZERO, destino = Vec3.ZERO;
	private int ultimaRota;
	private boolean cantou, gritou;
	private int falaAte;
	private final Deque<Fala> falas = new ArrayDeque<>();
	private List<EquipeTreinador.Guardado> time = List.of();
	private final GaloEntity[] companhia = new GaloEntity[TimeGalista.QUANTOS];
	/** Os dois ainda não voltaram da Rinha. */
	private boolean faltaCompanhia;
	private double passo = PASSO_MAX;

	// cliente: o quanto a cabaça já subiu e o quanto ele gesticula, de 0 a 1
	private float gole, goleAntes, gesto, gestoAntes;

	public GalistaEntity(EntityType<? extends GalistaEntity> tipo, Level mundo) {
		super(tipo, mundo);
		setPersistenceRequired(); // não some por estar longe (salvo ele nunca é: o tipo é noSave)
		setPathfindingMalus(PathType.WATER, -1); // dá a volta no rio em vez de nadar
	}

	public static AttributeSupplier.Builder criarAtributos() {
		return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, ATRIBUTO_PASSO)
				.add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	protected PathNavigation createNavigation(Level mundo) {
		final GroundPathNavigation n = new GroundPathNavigation(this, mundo) {
			@Override
			protected void doStuckDetection(Vec3 onde) {
				// o Minecraft soma o tempo do caminho inteiro contra o limite de um passo só, e largava no meio quem vem de longe e devagar
				if (!isDone() && !path.getNextNodePos().equals(timeoutCachedNode))
					timeoutTimer = 0;
				super.doStuckDetection(onde);
			}
		};
		n.getNodeEvaluator().setCanPassDoors(false); // porta é da casa do jogador: ele espera do lado de fora
		n.setRequiredPathLength(96);
		return n;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(APARENCIA, 0);
		b.define(BEBENDO, false);
		b.define(FALA, Optional.empty());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
	}

	// ---------------------------------------------------------------- quem é

	/** Quem ele é e que galetos traz (os mesmos que vão lutar). O nome só aparece para quem olha para ele. */
	public void definir(DadosGalista.Pessoa pessoa, List<EquipeTreinador.Guardado> galetos) {
		entityData.set(APARENCIA, pessoa.aparencia().ordinal());
		setCustomName(Component.literal(pessoa.nome()));
		this.time = List.copyOf(galetos);
		this.passo = PASSO_MAX;
		for (EquipeTreinador.Guardado g : time) {
			final double correr = Animacoes.de(g.especie()).correr();
			if (correr > 0)
				this.passo = Math.clamp(correr * CORRER_MAX, PASSO_MIN, passo);
		}
	}

	public Aparencia aparencia() {
		return Aparencia.de(entityData.get(APARENCIA));
	}

	public String nome() {
		return getCustomName() == null ? "" : getCustomName().getString();
	}

	public List<EquipeTreinador.Guardado> time() {
		return time;
	}

	public Momento momento() {
		return momento;
	}

	/** Ele veio desafiar este jogador. */
	public boolean veioPor(Player p) {
		return p.getUUID().equals(jogador);
	}

	/** O jogador que ele veio desafiar, se ainda está vivo e neste mundo. */
	private ServerPlayer alvo() {
		return jogador != null && level().getPlayerByUUID(jogador) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() ? p : null;
	}

	/** Os galetos que estão no mundo ao lado dele agora. */
	public List<GaloEntity> companhia() {
		return java.util.Arrays.stream(companhia).filter(g -> g != null && !g.isRemoved()).toList();
	}

	// ---------------------------------------------------------------- fala e água

	/** Fala alto: balão em cima da cabeça e chat de quem está por perto. */
	void falar(Component frase) {
		falar(new Fala(frase, null));
	}

	private void falar(Fala f) {
		entityData.set(FALA, Optional.of(f.frase()));
		falaAte = tickCount + tempoDeLer(f.frase());
		for (ServerPlayer p : ((ServerLevel) level()).players())
			if (veioPor(p) || p.distanceToSqr(this) < 32 * 32)
				p.sendSystemMessage(noChat(nome(), f.frase()));
		if (f.recado() != null && alvo() != null)
			alvo().sendSystemMessage(f.recado());
	}

	/** Como a fala dele aparece no chat. */
	static Component noChat(String nome, Component frase) {
		return Textos.t("galista.fala", Component.literal(nome).withStyle(net.minecraft.ChatFormatting.GOLD), frase);
	}

	/** Quanto o balão fica no ar: 2 s e mais um pouco por letra. */
	private static int tempoDeLer(Component frase) {
		return 40 + (int) (frase.getString().length() * 1.3);
	}

	/** O que ele está dizendo agora, ou null. */
	public Component fala() {
		return entityData.get(FALA).orElse(null);
	}

	public boolean bebendo() {
		return entityData.get(BEBENDO);
	}

	/** Cliente: quanto a cabaça já subiu à boca (0 a 1). */
	public float gole(float tick) {
		return Mth.lerp(tick, goleAntes, gole);
	}

	/** Cliente: quanto ele gesticula, falando (0 a 1). */
	public float gesto(float tick) {
		return Mth.lerp(tick, gestoAntes, gesto);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide())
			return;
		goleAntes = gole;
		gestoAntes = gesto;
		gole = Mth.clamp(gole + (bebendo() ? 0.1f : -0.12f), 0, 1);
		gesto = Mth.clamp(gesto + (fala() != null && !bebendo() ? 0.15f : -0.1f), 0, 1);
	}

	// ---------------------------------------------------------------- o que ele faz (servidor)

	private void mudar(Momento novo) {
		if (momento == Momento.RINHA && novo != Momento.RINHA)
			faltaCompanhia = true;
		momento = novo;
		desde = tickCount;
		trazerCompanhia();
	}

	/** Acabou a Rinha, de qualquer jeito: os dois galetos voltam para o lado dele, assim que a arena se desmonta. */
	private void trazerCompanhia() {
		if (!faltaCompanhia || GerenciadorRinhas.emCenaCom(this))
			return;
		faltaCompanhia = false;
		chamarCompanhia();
	}

	/** Alguém o chamou: vem andando até onde este jogador está. */
	void vir(ServerPlayer p, Path caminho) {
		jogador = p.getUUID();
		chamado = destino = p.position();
		mudar(Momento.CHEGANDO);
		getNavigation().moveTo(caminho, modificador(this, passo));
	}

	/** O caminho até perto de alguém, sem parar em frente a uma porta. null se dali não sai caminho nenhum. */
	Path caminhoAte(Vec3 onde) {
		final Path c = getNavigation().createPath(BlockPos.containing(onde), 4);
		if (c == null)
			return null;
		int fim = c.getNodeCount();
		for (int i = 0; i < 4 && fim > 1 && pertoDePorta(c.getNodePos(fim - 1)); i++)
			fim--;
		if (fim < c.getNodeCount())
			c.truncateNodes(fim);
		return c;
	}

	private boolean pertoDePorta(BlockPos aqui) {
		for (BlockPos b : BlockPos.betweenClosed(aqui.offset(-2, -1, -2), aqui.offset(2, 1, 2)))
			if (level().getBlockState(b).is(BlockTags.DOORS) || level().getBlockState(b).is(BlockTags.FENCE_GATES))
				return true;
		return false;
	}

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (falaAte > 0 && tickCount >= falaAte) {
			falaAte = 0;
			entityData.set(FALA, Optional.empty());
		}
		final ServerPlayer p = alvo();
		if (p == null && momento != Momento.RINHA && momento != Momento.PARTINDO)
			partir();
		switch (momento) {
			case CHEGANDO -> chegar(p);
			case ESPERANDO -> esperar(p);
			case RINHA -> {
				// quem avisa o fim é a Rinha; se o aviso nunca vier, ele não fica plantado ali
				if (p != null && GerenciadorRinhas.emRinha(p))
					desde = tickCount;
				else if (tickCount - desde > 200)
					partir();
			}
			case CONVERSA -> dizer(p);
			case BEBENDO -> beber(mundo);
			case PARTINDO -> ir(mundo);
		}
		if (!isRemoved() && momento != Momento.RINHA) {
			trazerCompanhia();
			acompanhar(p);
		}
	}

	private void chegar(ServerPlayer p) {
		final double longe = distanceTo(p);
		if (!cantou && longe < 22) {
			cantou = true; // o galeto dele canta na estrada: dá tempo de olhar para trás
			companhia().stream().findFirst().ifPresent(g -> Vozes.cantar((ServerLevel) level(), g, g.especie(), 1.6f));
		}
		if (GerenciadorRinhas.emRinha(p) && longe < FORA_DA_RODA || longe <= PARA && hasLineOfSight(p) && !pertoDePorta(blockPosition()) || tickCount - desde > MAXIMO_CHEGANDO) {
			parar();
			return;
		}
		final boolean parado = getNavigation().isDone();
		final boolean mudouDeLugar = p.position().distanceToSqr(destino) > 3 * 3 && p.position().distanceToSqr(chamado) < MUDOU_DE_LUGAR * MUDOU_DE_LUGAR;
		if (mudouDeLugar && tickCount - ultimaRota > (parado ? 10 : 40)) {
			ultimaRota = tickCount;
			destino = p.position();
			getNavigation().moveTo(caminhoAte(destino), modificador(this, passo));
		} else if (parado)
			parar();
	}

	/** Chegou, ou não dá para ir mais: daqui ele não sai atrás de ninguém. */
	void parar() {
		getNavigation().stop();
		mudar(Momento.ESPERANDO);
	}

	private void esperar(ServerPlayer p) {
		final double longe = distanceTo(p);
		if (longe < OUVE)
			getLookControl().setLookAt(p, 30, 30);
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			desde = tickCount; // ele não grita nem se cansa enquanto o jogador está ocupado com outra Rinha
		else if (!gritou && longe < OUVE && tickCount - desde > 8)
			gritar();
		else if (tickCount - desde > DadosGalista.get().espera()) {
			if (longe < OUVE)
				falar(Textos.t("galista.cansou." + (1 + getRandom().nextInt(Galistas.CANSOU))));
			mudar(Momento.BEBENDO);
		}
	}

	/** Grita o desafio, e o galeto de quem ele falou canta junto. */
	private void gritar() {
		gritou = true;
		desde = tickCount;
		final int i = getRandom().nextInt(time.size());
		falar(Textos.t("galista.desafio." + (1 + getRandom().nextInt(Galistas.DESAFIOS)), DadosGaletocraft.get().especie(time.get(i).especie()).nome()));
		if (companhia[i] != null) {
			Vozes.cantar(companhia[i]);
			companhia[i].tocar(GaloEntity.CANTAR);
		}
	}

	/** O jogador veio falar com ele: a espera recomeça. */
	void ouvir() {
		if (momento == Momento.CHEGANDO)
			parar();
		gritou = true;
		if (momento == Momento.ESPERANDO)
			desde = tickCount;
	}

	/** Ouviu um não: molha a goela e segue viagem. */
	void recusado() {
		falar(Textos.t("galista.recusa." + (1 + getRandom().nextInt(Galistas.RECUSAS))));
		mudar(Momento.BEBENDO);
	}

	private void beber(ServerLevel mundo) {
		final int t = tickCount - desde;
		if (t == 50) {
			calar(); // ninguém fala de boca cheia
			entityData.set(BEBENDO, true);
		} else if (t == 114)
			entityData.set(BEBENDO, false);
		else if (t > 130)
			partir();
		if (t > 60 && t < 112 && t % 9 == 0)
			mundo.playSound(null, getX(), getEyeY(), getZ(), SoundEvents.GENERIC_DRINK.value(), getSoundSource(), 0.5f, 0.9f + getRandom().nextFloat() * 0.15f);
	}

	/** A Rinha começou: os dois galetos saem de cena (quem luta são os da Rinha). */
	void lutar() {
		calar();
		getNavigation().stop();
		entityData.set(BEBENDO, false);
		recolherCompanhia();
		mudar(Momento.RINHA);
	}

	/** Depois da Rinha: ele diz o que tem a dizer e vai embora. */
	void conversar(Fala... oQue) {
		falas.clear();
		falas.addAll(List.of(oQue));
		mudar(Momento.CONVERSA);
	}

	/** Uma frase de cada vez, sem atropelar o balão; depois da última, a estrada. */
	private void dizer(ServerPlayer p) {
		getLookControl().setLookAt(p, 30, 30);
		if (fala() != null || tickCount - desde < 10)
			return;
		if (!falas.isEmpty())
			falar(falas.poll());
		else if (!faltaCompanhia) // não vai embora sem eles
			partir();
	}

	/** Só para o teste automático: faz de conta que ele já está neste momento há mais tempo. */
	public void testeAdiantar(int ticks) {
		desde -= ticks;
	}

	private void calar() {
		falaAte = 0;
		falas.clear();
		entityData.set(FALA, Optional.empty());
	}

	/** Segue viagem, para longe de quem está por perto, até sumir. */
	void partir() {
		entityData.set(BEBENDO, false);
		getNavigation().stop();
		mudar(Momento.PARTINDO);
	}

	private void ir(ServerLevel mundo) {
		final int t = tickCount - desde;
		if (t % 10 != 5)
			return;
		final Player perto = mundo.getNearestPlayer(getX(), getY(), getZ(), SOME, e -> !e.isSpectator());
		if (perto == null || distanceTo(perto) > SOME_ESCONDIDO && !Galistas.avistado(mundo, getEyePosition(), SOME)) {
			sumir(false);
		} else if (t > MAXIMO_PARTINDO) {
			sumir(true);
		} else if (getNavigation().isDone()) {
			// um rumo por vez: para o lado oposto ao jogador, abrindo o leque a cada tentativa que não dá
			final Vec3 foge = position().subtract(perto.position());
			final double leque = Math.PI * Math.min(1.8, 0.5 + t / 100.0);
			final double rumo = Math.atan2(foge.z, foge.x) + (getRandom().nextDouble() - 0.5) * leque, quanto = 24 + getRandom().nextDouble() * 20;
			final int x = Mth.floor(getX() + Math.cos(rumo) * quanto), z = Mth.floor(getZ() + Math.sin(rumo) * quanto);
			if (!mundo.isPositionEntityTicking(new BlockPos(x, getBlockY(), z)))
				return;
			final Path c = getNavigation().createPath(new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), 2);
			if (c != null && c.getEndNode() != null && Vec3.atBottomCenterOf(c.getEndNode().asBlockPos()).distanceTo(perto.position()) > distanceTo(perto) + 4)
				getNavigation().moveTo(c, modificador(this, passo));
		}
	}

	/** Vai embora de vez, com os galetos. Fumaça só se alguém pode estar olhando. */
	void sumir(boolean fumaca) {
		if (fumaca) {
			((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 16, 0.3, 0.6, 0.3, 0.02);
			recolherCompanhia();
		}
		discard();
	}

	// ---------------------------------------------------------------- os dois galetos

	/** O modificador que faz um bicho andar a esta velocidade (blocos por segundo): ver {@link GaloEntity#K_VELOCIDADE}. */
	private static double modificador(PathfinderMob quem, double velocidade) {
		return Math.sqrt(velocidade / GaloEntity.K_VELOCIDADE) / quem.getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	/** Põe no mundo as cópias dos dois galetos, atrás dele. */
	void chamarCompanhia() {
		for (int i = 0; i < companhia.length && i < time.size(); i++)
			if (companhia[i] == null || companhia[i].isRemoved()) {
				final Vec3 onde = livre(vaga(i, tickCount == 0));
				final GaloEntity g = GaloEntity.porCopia((ServerLevel) level(), time.get(i).especie(), time.get(i).individuo(), Papel.COMPANHIA, onde, getYRot());
				companhia[i] = g;
				if (g == null)
					continue;
				g.removeAllGoals(o -> !(o instanceof FloatGoal)); // quem manda neles é ele
				g.setInvulnerable(true);
				if (tickCount > 0)
					((ServerLevel) level()).sendParticles(ParticleTypes.POOF, onde.x, onde.y + 0.5, onde.z, 10, 0.3, 0.4, 0.3, 0.02);
			}
	}

	/** Tira os dois do mundo com uma fumacinha. */
	private void recolherCompanhia() {
		for (GaloEntity g : companhia()) {
			((ServerLevel) level()).sendParticles(ParticleTypes.POOF, g.getX(), g.getY(0.5), g.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
			g.discard();
		}
	}

	/** O lugar do galeto i: na estrada, atrás; parado, um de cada lado, um passo à frente para o jogador ver os dois. */
	private Vec3 vaga(int i, boolean naEstrada) {
		final double corpo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(time.get(i).especie())).getWidth();
		final double lado = (0.5 + corpo * 0.7) * (i == 0 ? 1 : -1), tras = naEstrada ? 0.8 + corpo * 0.5 + i * 0.4 : -0.35;
		final double giro = Math.toRadians(naEstrada ? getYRot() : yBodyRot);
		return position().add(-Math.cos(giro) * lado + Math.sin(giro) * tras, 0, -Math.sin(giro) * lado - Math.cos(giro) * tras);
	}

	/** Este lugar, ou o dele mesmo se ali tem parede ou buraco. */
	private Vec3 livre(Vec3 onde) {
		final BlockPos b = BlockPos.containing(onde);
		return level().getBlockState(b).getCollisionShape(level(), b).isEmpty() && !level().getBlockState(b.below()).getCollisionShape(level(), b.below()).isEmpty() ? onde : position();
	}

	/** Na estrada os dois vão atrás dele, no passo dele; parado, cada um fica de um lado, olhando o jogador. */
	private void acompanhar(ServerPlayer p) {
		final boolean naEstrada = !getNavigation().isDone();
		for (int i = 0; i < companhia.length; i++) {
			final GaloEntity g = companhia[i];
			if (g == null || g.isRemoved())
				continue;
			final Vec3 vaga = vaga(i, naEstrada);
			final double dx = vaga.x - g.getX(), dz = vaga.z - g.getZ(), longe = Math.sqrt(dx * dx + dz * dz);
			final double andar = Animacoes.de(g.especie()).andar() * ANDAR_MAX;
			if (longe > 12 || Math.abs(g.getY() - getY()) > 8) {
				final Vec3 aqui = livre(vaga);
				g.teleportTo(aqui.x, aqui.y, aqui.z);
				continue;
			}
			// quanto mais atrás, mais depressa; perto do lugar, devagar
			final double velocidade = naEstrada || longe > 2.5 || andar <= 0 ? passo * Math.clamp(0.6 + longe * 0.5, 0.8, 1.5) : Math.min(passo, andar);
			final boolean anda = longe > (naEstrada ? 0.1 : 0.35);
			g.setAggressive(anda && andar > 0 && velocidade > andar * 1.05); // passo largo: a animação de corrida
			if (!anda) {
				g.getNavigation().stop();
				if (p != null && distanceTo(p) < OUVE)
					g.getLookControl().setLookAt(p, 30, 30);
			} else if (longe < 2.5 && Math.abs(g.getY() - getY()) < 0.6) {
				g.getNavigation().stop();
				g.getMoveControl().setWantedPosition(vaga.x, vaga.y, vaga.z, modificador(g, velocidade));
			} else if ((tickCount + i * 5) % 10 == 0)
				g.getNavigation().moveTo(vaga.x, vaga.y, vaga.z, modificador(g, velocidade));
		}
	}

	@Override
	public void onRemoval(Entity.RemovalReason motivo) {
		super.onRemoval(motivo);
		if (!level().isClientSide())
			Galistas.sumiu(this);
	}

	// ---------------------------------------------------------------- gente não é bicho

	@Override
	public InteractionResult interact(Player quem, InteractionHand mao) {
		if (quem instanceof ServerPlayer p && mao == InteractionHand.MAIN_HAND)
			Galistas.clicar(p, this);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float quanto) {
		return fonte.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(mundo, fonte, quanto); // só o vazio e o /kill
	}

	@Override
	public boolean causeFallDamage(double altura, float vezes, DamageSource fonte) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity outro) {}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected boolean canRide(Entity montaria) {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean comPassageiros) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distancia) {
		return false;
	}
}
