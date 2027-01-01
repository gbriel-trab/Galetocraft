package br.galetocraft.trabalho.base;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.jogador.Recados;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.Dia;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Jeito;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.BaseRegras.Conta;
import br.galetocraft.trabalho.base.BaseRegras.Meta;
import br.galetocraft.trabalho.obraprima.ObraPrimaBlock;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A turma de uma base: os moradores de um poleiro e os postos do dono em volta dele. De tempos em tempos ela manda cada um para onde
 * rende mais; quem sobra carrega, cuida ou fica à toa. Nada aqui depende do corpo de ninguém ({@code casa.Lida} é só o teatro), nem de
 * o dono estar no jogo.
 */
public final class Turma {
	/** De quanto em quanto tempo refaz a escala, olha as cargas e anota os serviços na memória de cada galeto, em ticks. */
	private static final int ESCALA = 100, OLHA = 5, MIMOS = 10, ANOTA = 1200;
	/** Os dons de recanto que não são de um trabalho: todos trabalham de noite, o que se aprende vale o dobro, e os ovos chocam mais depressa. */
	private static final String NOITE = "noite", XP = "xp", NINHO = "ninho";
	/** Quantos blocos acima e abaixo do poleiro ainda são da base. */
	private static final int ALTURA = 16;
	/** O posto que parou há menos tempo que isto ainda segura quem trabalha nele. */
	private static final int PACIENCIA = 200;
	/** O que caiu há menos tempo que isto pode ter acabado de sair da mão de alguém; e quanto quem carrega espera quando não há nada. */
	private static final int NO_CHAO = 200, NADA_A_LEVAR = 40;
	/** Quanto o que está no chão espera que o corpo de quem vem buscar chegue até ele. */
	private static final int ESPERA_CORPO = 200;
	/** A base só cresce com o dono por perto, para ele ver a festa. */
	private static final double FESTA = 48;

	/** O nível da melhor base de cada jogador: cada um abre mais uma vaga no poleiro. */
	static final AttachmentType<Integer> NIVEL = AttachmentRegistry.create(GaletocraftMod.id("nivel_da_base"),
			b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));
	/** Em que trabalha agora cada galeto deste jogador ("pedreira", "carga"), para a ficha dele. */
	private static final AttachmentType<Map<UUID, String>> ONDE = AttachmentRegistry.create(GaletocraftMod.id("trabalha_em"),
			b -> b.syncWith(ByteBufCodecs.fromCodec(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING)), AttachmentSyncPredicate.targetOnly()));
	/** No mundo principal: a base de quem quebrou o poleiro, à espera do próximo que ele puser. */
	static final AttachmentType<Map<UUID, Base>> GUARDADAS = AttachmentRegistry.create(GaletocraftMod.id("bases_guardadas"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Base.CODEC)));

	/** Uma carga a caminho: de um posto ou do chão até um baú. As coisas só mudam de lugar na chegada. */
	public record Viagem(@Nullable PostoComCaixa posto, @Nullable ItemEntity solto, @Nullable BlockPos origem, ItemStack oque, BlockPos bau, long saiu, long chega) {
		/** O meio do lugar onde a carga está. */
		public Vec3 deOnde() {
			return solto != null ? solto.position().add(0, 0.2, 0) : (origem != null ? origem : posto.getBlockPos()).getCenter();
		}
	}

	/** Quem carrega ou cuida: quanto rende e quando olha de novo se há o que fazer. */
	private static final class Livre {
		final Guardado quem;
		double ritmo;
		long proxima;
		@Nullable Viagem viagem;

		Livre(Guardado quem) {
			this.quem = quem;
		}
	}

	private final PoleiroMemoria casa;
	private List<PostoMemoria> postos = List.of();
	private List<BlockPos> baus = List.of();
	private List<Cocho> cochos = List.of();
	private final RecantosDaBase recantos = new RecantosDaBase();
	private final MimosDaBase mimos = new MimosDaBase();
	private final Map<PostoMemoria, Long> serviu = new HashMap<>();
	private Map<UUID, Livre> carregam = Map.of(), cuidam = Map.of();
	/** Os ofícios de que há uma obra-prima na base. */
	private final Set<Talento> obrasPrimas = EnumSet.noneOf(Talento.class);
	/** O que cada um fez desde a última vez que o dono foi avisado. */
	private final Map<UUID, Map<Talento, Integer>> feitos = new HashMap<>();
	/** Refazer a escala já, sem esperar a vez. */
	private boolean pressa = true;

	public Turma(PoleiroMemoria casa) {
		this.casa = casa;
	}

	/** Só carregar a classe já registra o que ela salva: sem isto antes de o mundo abrir, o que estava salvo se perde. */
	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Base: {} {} {}", NIVEL, ONDE, GUARDADAS);
		BaseNaTela.registrar();
		Expediente.registrar();
	}

	/** O nível da melhor base que este jogador já teve. */
	public static int nivel(Player jogador) {
		return jogador.getAttachedOrElse(NIVEL, 1);
	}

	/** Em que este galeto trabalha agora ("pedreira", "carga"), ou null se não trabalha em nada. */
	public static @Nullable String onde(Player jogador, UUID galeto) {
		return jogador.getAttachedOrElse(ONDE, Map.of()).get(galeto);
	}

	// ---------------------------------------------------------------- a base

	/** Este lugar está dentro da base? Ela é um quadrado em volta do poleiro. */
	public boolean alcanca(BlockPos p) {
		final BlockPos aqui = casa.getBlockPos();
		return Math.max(Math.abs(p.getX() - aqui.getX()), Math.abs(p.getZ() - aqui.getZ())) <= casa.base().raio() && Math.abs(p.getY() - aqui.getY()) <= ALTURA;
	}

	/** Algum pedaço desta caixa está dentro da base? */
	public boolean alcanca(BoundingBox caixa) {
		final BlockPos aqui = casa.getBlockPos();
		final int raio = casa.base().raio();
		return caixa.intersects(new BoundingBox(aqui.getX() - raio, aqui.getY() - ALTURA, aqui.getZ() - raio, aqui.getX() + raio, aqui.getY() + ALTURA, aqui.getZ() + raio));
	}

	/** Os postos desta base, do mais perto do poleiro para o mais longe. */
	public List<PostoMemoria> postos() {
		return postos;
	}

	/** Os recantos desta base. */
	public RecantosDaBase recantos() {
		return recantos;
	}

	/** Os mimos em volta do poleiro. */
	public MimosDaBase mimos() {
		return mimos;
	}

	/** Os baús da base agora. Os que ficam mais perto do poleiro de outra pessoa são dela. */
	public List<BlockPos> baus(ServerLevel mundo) {
		final List<PoleiroMemoria> dosOutros = Moradores.poleiros(mundo).filter(o -> !o.daVila() && o.dono() != null && !o.dono().equals(casa.dono())).toList();
		return Baus.perto(mundo, casa.getBlockPos(), casa.base().raio(), ALTURA).stream()
				.filter(b -> dosOutros.stream().noneMatch(o -> o.getBlockPos().distSqr(b) < casa.getBlockPos().distSqr(b))).toList();
	}

	private @Nullable ServerPlayer dono(ServerLevel mundo) {
		return mundo.getServer().getPlayerList().getPlayer(casa.dono());
	}

	/** Todos trabalham sempre onde não há noite; no resto, só quem vara a noite trabalha nela. Com o dom da noite, a base inteira. */
	private boolean acordado(ServerLevel mundo, Guardado g) {
		return PoleiroRegras.hora(mundo) == PoleiroRegras.Hora.DIA || varaANoite(g.id(), g.especie());
	}

	/** Nesta base, este galeto passa a noite trabalhando? */
	public boolean varaANoite(UUID galeto, String especie) {
		return Talentos.varaANoite(especie) || Jeito.de(galeto) == Jeito.CORUJAO || recantos.dom(NOITE);
	}

	/** Este é o galeto do dia do dono? */
	public boolean doDia(UUID galeto) {
		return casa.getLevel() instanceof ServerLevel mundo && casa.dono() != null && Expediente.doDia(dono(mundo), galeto);
	}

	/** O que só vale para este galeto neste trabalho, em porcento: o recanto dele, a estrela do dia, a obra-prima do ofício e o Comilão que já comeu. */
	private int soDele(Guardado g, Talento t) {
		return recantos.pressa(g.especie(), t) + (doDia(g.id()) ? BaseRegras.oficio().doDia() : 0) + (obrasPrimas.contains(t) ? BaseRegras.oficio().obraPrima() : 0)
				+ (comilao(g) ? BaseRegras.N.pressa().cocho() : 0);
	}

	private boolean comilao(Guardado g) {
		return Jeito.de(g) == Jeito.COMILAO && casa.getLevel() instanceof ServerLevel mundo && casa.base().comeu() == Dia.hoje(mundo);
	}

	/** O ritmo deste morador neste trabalho, com o que os recantos somam a ele. */
	private double ritmo(Guardado g, Talento t) {
		return Talentos.ritmo(g, t) * (100 + soDele(g, t)) / 100;
	}

	/** A cada tick do servidor, com o poleiro carregado. */
	public void tick(ServerLevel mundo) {
		if (casa.dono() == null || casa.daVila())
			return;
		final long agora = mundo.getGameTime(), vez = agora + casa.getBlockPos().hashCode();
		if ((vez % ESCALA == 0 || pressa) && inteira(mundo)) {
			pressa = false;
			escalar(mundo, agora);
		}
		if (vez % MIMOS == 0)
			mimos.olhar(mundo, casa.getBlockPos());
		if (vez % OLHA == 0) {
			carregar(mundo, agora);
			cuidar(mundo, agora);
		}
		if (vez % ANOTA == 0) {
			anotar(mundo);
			if (recantos.dom(NINHO) && dono(mundo) instanceof ServerPlayer d)
				Ninhada.adiantar(d, mundo, this::alcanca, ANOTA * BaseRegras.N.pressa().dom() / 100);
		}
	}

	/** A base inteira está carregada? Com um pedaço fechado ninguém muda de lugar: o posto de lá ainda conta com quem trabalha nele. */
	private boolean inteira(ServerLevel mundo) {
		final BlockPos aqui = casa.getBlockPos();
		final int raio = casa.base().raio();
		return mundo.hasChunksAt(aqui.offset(-raio, 0, -raio), aqui.offset(raio, 0, raio));
	}

	/** Os postos deste dono ao alcance; o que também está ao alcance de outro poleiro dele é do mais perto. */
	private void achar(ServerLevel mundo) {
		final BlockPos aqui = casa.getBlockPos();
		final List<PoleiroMemoria> outros = Moradores.poleiros(mundo).filter(o -> o != casa && casa.dono().equals(o.dono())).toList();
		final List<PostoMemoria> meus = new ArrayList<>();
		for (PostoMemoria p : Postos.perto(mundo, aqui, BaseRegras.raio(BaseRegras.nivelMaximo()), ALTURA, casa.dono()))
			if (alcanca(p.getBlockPos()) && outros.stream().noneMatch(o -> o.turma().alcanca(p.getBlockPos()) && maisPerto(o.getBlockPos(), aqui, p.getBlockPos()))) {
				meus.add(p);
			} else if (aqui.equals(p.base())) {
				p.escalar(mundo, List.of());
				p.daBase(null);
			}
		postos = meus;
		serviu.keySet().retainAll(meus);
		baus = baus(mundo);
		cochos = Baus.achar(mundo, aqui, casa.base().raio(), ALTURA, b -> b instanceof Cocho c && casa.dono().equals(c.dono())).stream()
				.map(p -> (Cocho) mundo.getBlockEntity(p)).filter(Objects::nonNull).toList();
		recantos.achar(mundo, casa, ALTURA, mundo.getGameTime());
		obrasPrimas.clear();
		Baus.achar(mundo, aqui, casa.base().raio(), ALTURA, b -> b instanceof ObraPrimaBlock.Memoria).forEach(p -> obrasPrimas.add(((ObraPrimaBlock.Memoria) mundo.getBlockEntity(p)).oficio()));
	}

	static boolean maisPerto(BlockPos este, BlockPos aquele, BlockPos p) {
		final int d = Double.compare(este.distSqr(p), aquele.distSqr(p));
		return d < 0 || d == 0 && este.compareTo(aquele) < 0;
	}

	// ---------------------------------------------------------------- a escala

	private void escalar(ServerLevel mundo, long agora) {
		herdar(mundo);
		achar(mundo);
		final long hoje = Dia.hoje(mundo);
		comer(mundo, hoje);
		for (PostoMemoria p : postos)
			if (p.temServico(mundo))
				serviu.put(p, agora);

		final Map<UUID, PostoMemoria> estava = new HashMap<>();
		postos.forEach(p -> p.turma().forEach(e -> estava.put(e.galeto(), p)));
		final Map<PostoMemoria, List<Guardado>> nova = new LinkedHashMap<>();
		postos.forEach(p -> nova.put(p, new ArrayList<>()));
		final List<Guardado> livres = new ArrayList<>(casa.retratos());

		// quem o dono prendeu num posto fica nele, com ou sem serviço
		livres.removeIf(g -> {
			final BlockPos onde = casa.base().fixos().get(g.id());
			final PostoMemoria p = onde == null ? null : postos.stream().filter(q -> q.getBlockPos().equals(onde)).findFirst().orElse(null);
			return p != null && Talentos.nivel(g, p.talento()) > 0 && nova.get(p).size() < p.lugares() && nova.get(p).add(g);
		});
		// primeiro o que o dono quer hoje; depois quem está acordado; de noite, os que dormem guardam os postos que sobraram
		final Talento foco = Talento.de(casa.base().foco());
		if (foco != null)
			distribuir(mundo, livres, g -> acordado(mundo, g), p -> p.talento() == foco, nova, estava, agora);
		distribuir(mundo, livres, g -> acordado(mundo, g), p -> true, nova, estava, agora);
		distribuir(mundo, livres, g -> true, p -> true, nova, estava, agora);

		final Map<UUID, Livre> levam = new LinkedHashMap<>(), olham = new LinkedHashMap<>();
		for (Guardado g : livres) {
			final int carga = Talentos.nivel(g, Talento.CARGA), cuidado = Talentos.nivel(g, Talento.CUIDADO);
			final PostoMemoria antes = estava.get(g.id());
			if (postos.isEmpty())
				break; // sem posto nenhum ainda não é uma base: eles só passeiam
			if (carga > 0 && carga >= cuidado && !baus.isEmpty())
				levam.put(g.id(), carregam.containsKey(g.id()) ? carregam.get(g.id()) : new Livre(g));
			else if (cuidado > 0)
				olham.put(g.id(), cuidam.containsKey(g.id()) ? cuidam.get(g.id()) : new Livre(g));
			else if (antes != null && antes.ligado() && nova.get(antes).size() < antes.lugares())
				nova.get(antes).add(g); // sem nada melhor para fazer, espera serviço onde estava
		}
		carregam = levam;
		cuidam = olham;

		final var pressas = BaseRegras.N.pressa();
		final int deTodos = BaseRegras.nivel(casa.base().nivel()).pressa() + (casa.base().comeu() == hoje ? pressas.cocho() : 0)
				+ (olham.values().stream().anyMatch(l -> acordado(mundo, l.quem)) ? pressas.cuidado() : 0) + mimos.pressa();
		final boolean semNoite = mundo.dimensionType().hasFixedTime();
		nova.forEach((p, quem) -> {
			final int daqui = deTodos + doDinamo(p);
			if (p instanceof PostoComCaixa c)
				c.levam(!levam.isEmpty());
			p.daBase(casa.getBlockPos());
			p.escalar(mundo, quem.stream().map(g -> new PostoMemoria.Escalado(g.id(), g.especie(), Talentos.nivel(g, p.talento()),
					ritmo(g, p.talento()) * (100 + daqui + (comCompadre(g, p.talento(), nova) ? pressas.compadres() : 0)) / 100,
					semNoite || varaANoite(g.id(), g.especie()))).toList());
		});
		levam.values().forEach(l -> l.ritmo = ritmo(l.quem, Talento.CARGA) * (100 + deTodos) / 100);
		olham.values().forEach(l -> l.ritmo = ritmo(l.quem, Talento.CUIDADO) * (100 + deTodos) / 100);

		final ServerPlayer dono = dono(mundo);
		if (dono != null) {
			postos.forEach(p -> p.levarFeitos().forEach((id, n) -> fez(id, p.talento(), n, p.ticksPorServico() / 20)));
			publicar(dono);
			fecharODia(mundo, dono);
		}
		crescer(mundo, dono);
	}

	/** Os lugares que ainda têm vaga e serviço, para estes: cada um onde a soma de todos rende mais. */
	private void distribuir(ServerLevel mundo, List<Guardado> livres, Predicate<Guardado> quais, Predicate<PostoMemoria> onde, Map<PostoMemoria, List<Guardado>> nova,
			Map<UUID, PostoMemoria> estava, long agora) {
		final List<PostoMemoria> vagas = new ArrayList<>();
		nova.forEach((p, quem) -> {
			if (onde.test(p) && p.ligado() && agora - serviu.getOrDefault(p, -PACIENCIA - 1L) < PACIENCIA)
				for (int i = quem.size(); i < p.lugares(); i++)
					vagas.add(p);
		});
		final List<Guardado> gente = livres.stream().filter(quais).toList();
		if (gente.isEmpty() || vagas.isEmpty())
			return;
		final double[][] ritmo = new double[gente.size()][vagas.size()];
		final int[] atual = new int[gente.size()];
		final boolean[] tomado = new boolean[vagas.size()];
		Arrays.fill(atual, -1);
		for (int i = 0; i < gente.size(); i++)
			for (int j = 0; j < vagas.size(); j++) {
				ritmo[i][j] = ritmo(gente.get(i), vagas.get(j).talento());
				if (atual[i] < 0 && !tomado[j] && estava.get(gente.get(i).id()) == vagas.get(j)) {
					atual[i] = j;
					tomado[j] = true;
				}
			}
		final int[] vai = Escala.distribuir(ritmo, atual, BaseRegras.N.troca() / 100.0);
		for (int i = 0; i < vai.length; i++)
			if (vai[i] >= 0) {
				nova.get(vagas.get(vai[i])).add(gente.get(i));
				livres.remove(gente.get(i));
			}
	}

	/** Dois compadres no mesmo trabalho se animam. */
	private static boolean comCompadre(Guardado g, Talento trabalho, Map<PostoMemoria, List<Guardado>> todos) {
		return todos.entrySet().stream().filter(e -> e.getKey().talento() == trabalho).flatMap(e -> e.getValue().stream())
				.anyMatch(o -> o != g && Compadres.saoCompadres(g, o));
	}

	/** Algum morador sabe este trabalho? */
	public boolean alguemSabe(Talento t) {
		return casa.retratos().stream().anyMatch(g -> Talentos.nivel(g, t) > 0);
	}

	/** O dono pôs alguma coisa da base aqui: a base que alcança este lugar nota já, sem esperar a vez. */
	public static void notar(ServerLevel mundo, @Nullable UUID dono, BlockPos onde) {
		if (dono != null)
			Moradores.poleiros(mundo).filter(p -> dono.equals(p.dono()) && p.turma().alcanca(onde)).forEach(p -> p.turma().refazer());
	}

	/** Refaz a escala no próximo tick: mudou alguma coisa que o dono está olhando. */
	public void refazer() {
		pressa = true;
	}

	/**
	 * Prende este morador neste posto, ou o solta (null). Vale se o galeto mora aqui, se o posto é desta base e se ele sabe o trabalho.
	 * Quem estava preso ali dá o lugar.
	 */
	public boolean prender(UUID galeto, @Nullable PostoMemoria posto) {
		final Guardado g = casa.retratos().stream().filter(r -> r.id().equals(galeto)).findFirst().orElse(null);
		if (g == null || posto != null && (!alcanca(posto.getBlockPos()) || Talentos.nivel(g, posto.talento()) == 0))
			return false;
		Base b = casa.base();
		if (posto != null) {
			final List<UUID> ali = b.fixos().entrySet().stream().filter(e -> e.getValue().equals(posto.getBlockPos()) && !e.getKey().equals(galeto)).map(Map.Entry::getKey).toList();
			for (int i = 0; i <= ali.size() - posto.lugares(); i++)
				b = b.comFixo(ali.get(i), null);
		}
		casa.base(b.comFixo(galeto, posto == null ? null : posto.getBlockPos()));
		refazer();
		return true;
	}

	/**
	 * O dono chegou a um posto dele com um galeto no braço: se ele sabe o trabalho, fica preso ali (e passa a morar no poleiro, se ainda
	 * não morava). False = nada feito, com o motivo em cima da barra; ou ele já está preso ali, e o clique é para abrir o posto.
	 */
	static boolean apresentar(ServerPlayer jogador, PostoMemoria posto, UUID galeto) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Guardado g = EquipeTreinador.de(jogador).achar(galeto);
		final PoleiroMemoria casa = Moradores.poleiros(mundo).filter(p -> p.ehDe(jogador) && p.turma().alcanca(posto.getBlockPos()))
				.min(Comparator.comparingDouble(p -> p.getBlockPos().distSqr(posto.getBlockPos()))).orElse(null);
		if (g == null || casa == null || !posto.ehDe(jogador) || posto.getBlockPos().equals(casa.base().fixos().get(galeto)))
			return false;
		final boolean sabe = Talentos.nivel(g, posto.talento()) > 0;
		if (sabe && casa.retratos().stream().noneMatch(r -> r.id().equals(galeto)))
			Moradores.mudar(jogador, casa, galeto, true);
		final boolean foi = sabe && casa.turma().prender(galeto, posto);
		jogador.displayClientMessage(Textos.t(foi ? "posto.assumiu" : sabe ? "poleiro.cheio" : "posto.nao_sabe", Apelidos.nome(g)), true);
		if (foi)
			mundo.playSound(null, posto.getBlockPos(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1);
		return foi;
	}

	// ---------------------------------------------------------------- o cocho

	/** Uma vez por dia, já de manhã, cada morador come uma porção, se há para todos no mesmo cocho. */
	private void comer(ServerLevel mundo, long hoje) {
		final int bocas = casa.retratos().size();
		if (bocas > 0 && casa.base().comeu() != hoje && (PoleiroRegras.hora(mundo) == PoleiroRegras.Hora.DIA || mundo.dimensionType().hasFixedTime()))
			cochos.stream().filter(c -> c.comer(bocas)).findFirst().ifPresent(c -> {
				casa.base(casa.base().comComida(hoje));
				casa.servir(c.getBlockPos(), mundo.getGameTime());
			});
		cochos.forEach(c -> c.contar(mundo, bocas, casa.base().comeu() == hoje));
	}

	// ---------------------------------------------------------------- quem carrega

	private void carregar(ServerLevel mundo, long agora) {
		for (Livre l : carregam.values()) {
			if (l.viagem != null && agora >= l.viagem.chega && !(l.viagem.solto != null && agora < l.viagem.saiu + ESPERA_CORPO && casa.lida().aCaminho(l.viagem))) {
				if (entregar(mundo, l.viagem) > 0)
					fez(l.quem.id(), Talento.CARGA, 1, BaseRegras.N.viagem());
				l.viagem = null;
				l.proxima = 0;
			}
			if (l.viagem != null || agora < l.proxima || l.ritmo <= 0)
				continue;
			l.viagem = acordado(mundo, l.quem) ? escolher(mundo, agora, (long) Math.max(OLHA, 20 * BaseRegras.N.viagem() / l.ritmo)) : null;
			l.proxima = agora + NADA_A_LEVAR;
		}
	}

	/** O que levar agora: primeiro o que está no chão, que some se ninguém pega, e depois o posto mais cheio e, sem nada disso, o que está num baú e tem outro com a moldura certa. Null = nada, ou os baús estão cheios. */
	private @Nullable Viagem escolher(ServerLevel mundo, long agora, long demora) {
		final BlockPos aqui = casa.getBlockPos();
		final int raio = casa.base().raio();
		final List<Viagem> indo = carregam.values().stream().map(l -> l.viagem).filter(Objects::nonNull).toList();
		for (ItemEntity e : mundo.getEntitiesOfClass(ItemEntity.class, new AABB(aqui).inflate(raio, ALTURA / 2.0, raio),
				e -> e.onGround() && !e.isInWater() && e.getAge() > NO_CHAO && indo.stream().noneMatch(v -> v.solto == e))) {
			final BlockPos bau = Baus.ondeCabe(mundo, baus, e.getItem());
			if (bau != null)
				return new Viagem(null, e, null, e.getItem().copyWithCount(Math.min(e.getItem().getCount(), BaseRegras.N.carga())), bau, agora, agora + demora);
		}
		Viagem melhor = null;
		int mais = 0;
		for (PostoMemoria p : postos) {
			if (!(p instanceof PostoComCaixa c))
				continue;
			final ItemStack oque = c.paraLevar();
			final int sobra = oque.getCount() - (int) indo.stream().filter(v -> v.posto == c).count() * BaseRegras.N.carga();
			if (sobra <= mais)
				continue;
			final BlockPos bau = Baus.ondeCabe(mundo, baus, oque);
			if (bau == null)
				continue;
			mais = sobra;
			melhor = new Viagem(c, null, null, oque.copyWithCount(Math.min(sobra, BaseRegras.N.carga())), bau, agora, agora + demora);
		}
		if (melhor != null)
			return melhor;
		final Baus.ForaDoLugar f = Baus.arrumar(mundo, baus, p -> indo.stream().noneMatch(v -> p.equals(v.origem)));
		return f == null ? null : new Viagem(null, null, f.onde(), f.oque().copyWithCount(Math.min(f.oque().getCount(), BaseRegras.N.carga())), f.certo(), agora, agora + demora);
	}

	/** Chegou: as coisas saem de onde estavam e entram no baú, e o que não couber fica onde estava. Diz quantas foram. */
	private int entregar(ServerLevel mundo, Viagem v) {
		if (v.posto != null)
			return v.posto.isRemoved() ? 0 : v.posto.mandar(v.oque, v.oque.getCount(), i -> Baus.guardar(mundo, baus, i, false));
		if (v.origem != null) {
			int foram = 0;
			for (ItemStack s : Baus.tirar(mundo, List.of(v.origem), i -> ItemStack.isSameItemSameComponents(i, v.oque), v.oque.getCount())) {
				final ItemStack fica = Baus.guardar(mundo, List.of(v.bau), s, false);
				foram += s.getCount() - fica.getCount();
				Baus.guardar(mundo, List.of(v.origem), fica, false); // o lugar de onde saiu ainda está livre
			}
			return foram;
		}
		if (!v.solto.isAlive() || !ItemStack.isSameItemSameComponents(v.solto.getItem(), v.oque))
			return 0;
		final ItemStack fica = v.solto.getItem().copy(), vai = fica.split(v.oque.getCount());
		final int foram = vai.getCount(), volta = Baus.guardar(mundo, baus, vai, false).getCount();
		if (fica.getCount() + volta == 0)
			v.solto.discard();
		else
			v.solto.setItem(v.oque.copyWithCount(fica.getCount() + volta));
		return foram - volta;
	}

	// ---------------------------------------------------------------- quem cuida

	/** De tempos em tempos quem cuida cura um pouquinho cada jogador ferido que está na base. */
	private void cuidar(ServerLevel mundo, long agora) {
		for (Livre l : cuidam.values()) {
			if (agora < l.proxima || l.ritmo <= 0 || !acordado(mundo, l.quem))
				continue;
			if (l.proxima > 0) {
				for (ServerPlayer p : mundo.players())
					if (p.isAlive() && !p.isSpectator() && p.getHealth() < p.getMaxHealth() && alcanca(p.blockPosition())) {
						p.heal(1);
						mundo.sendParticles(Miudos.CORACAO, p.getX(), p.getY(1), p.getZ(), 1, 0.2, 0.1, 0.2, 0);
					}
				fez(l.quem.id(), Talento.CUIDADO, 1, BaseRegras.N.cura());
			}
			l.proxima = agora + (long) (20 * BaseRegras.N.cura() / l.ritmo);
		}
	}

	// ---------------------------------------------------------------- os serviços de cada um

	/** @param segundos quanto cada um destes serviços leva */
	private void fez(UUID galeto, Talento trabalho, int quantos, double segundos) {
		feitos.computeIfAbsent(galeto, id -> new HashMap<>()).merge(trabalho, quantos, Integer::sum);
		if (!(casa.getLevel() instanceof ServerLevel mundo))
			return;
		if (dono(mundo) instanceof ServerPlayer d)
			Expediente.somar(d, galeto, trabalho, quantos, segundos);
		if (Achadinho.achou(galeto, quantos, mundo.getRandom())) {
			final GaloEntity c = casa.lida().corpoDe(galeto);
			for (ItemStack s : Achadinho.oque(mundo, casa.getBlockPos()))
				if (c != null)
					Achadinho.mostrar(mundo, c, s);
				else
					Baus.guardar(mundo, baus, s, false);
		}
		casa.base(casa.base().comServicos(trabalho, quantos));
	}

	/** Anoiteceu: o cartão do dia, e a festa de quem mais suou. */
	private void fecharODia(ServerLevel mundo, ServerPlayer dono) {
		final Guardado g = alcanca(dono.blockPosition()) ? Expediente.fechar(dono, mundo) : null;
		if (g != null) {
			casa.lida().festejar(mundo, g.id());
			refazer();
		}
	}

	/** Leva o que cada um fez para a memória dele, no Bando ou no Plantel do dono. Quem fez bastante sobe um nível no trabalho. */
	public void anotar(ServerLevel mundo) {
		final ServerPlayer dono = casa.dono() == null || feitos.isEmpty() ? null : dono(mundo);
		if (dono == null)
			return;
		EquipeTreinador equipe = EquipeTreinador.de(dono);
		final List<Runnable> avisos = new ArrayList<>();
		for (var de : feitos.entrySet())
			for (var t : de.getValue().entrySet()) {
				final Guardado antes = equipe.achar(de.getKey());
				if (antes == null)
					break; // foi embora com outro dono
				equipe = equipe.mudar(antes.id(), g -> g.comMemoria(g.memoria().comServicos(t.getKey(), t.getValue())));
				final Guardado agora = equipe.achar(antes.id());
				if (Talentos.nivel(agora, t.getKey()) > Talentos.nivel(antes, t.getKey()))
					avisos.add(() -> Recados.avisar(dono, Recados.Assunto.BASE, Textos.t("base.aprendeu", Apelidos.nome(agora), t.getKey().nome(),
							Talentos.nivel(agora, t.getKey())), ChatFormatting.GOLD, false, casa.getBlockPos()));
			}
		final Map<UUID, Integer> servicos = new HashMap<>();
		feitos.forEach((quem, fez) -> servicos.put(quem, fez.values().stream().mapToInt(Integer::intValue).sum()));
		feitos.clear();
		EquipeTreinador.gravar(dono, equipe);
		XpBando.trabalhou(dono, servicos, recantos.dom(XP) ? 2 : 1);
		avisos.forEach(Runnable::run);
	}

	/** Conta à ficha de cada morador em que ele trabalha agora. */
	private void publicar(ServerPlayer dono) {
		final Map<UUID, String> antes = dono.getAttachedOrElse(ONDE, Map.of()), agora = new TreeMap<>(antes);
		agora.keySet().removeIf(id -> casa.retratos().stream().anyMatch(g -> g.id().equals(id)) || EquipeTreinador.de(dono).achar(id) == null);
		postos.forEach(p -> p.turma().forEach(e -> agora.put(e.galeto(), PostosDaBase.nome(p))));
		carregam.keySet().forEach(id -> agora.put(id, Talento.CARGA.id()));
		cuidam.keySet().forEach(id -> agora.put(id, Talento.CUIDADO.id()));
		if (!agora.equals(antes))
			dono.setAttached(ONDE, Map.copyOf(agora));
		if (casa.base().nivel() > nivel(dono))
			dono.setAttached(NIVEL, casa.base().nivel());
	}

	// ---------------------------------------------------------------- o nível da base

	/** Quanto a base já tem do que esta meta conta. */
	int conta(ServerLevel mundo, Conta qual) {
		return switch (qual) {
			case BAU -> baus.size();
			case POSTO -> postos.size();
			case MORADOR -> casa.retratos().size();
			case SERVICO -> casa.base().servicos();
			case COCHO -> (int) cochos.stream().filter(Cocho::cheio).count();
			case OBRA -> casa.base().obras();
			case TRABALHOS -> casa.base().trabalhos().size();
			case PLUMA -> dono(mundo) == null ? 0 : Plumas.quantas(dono(mundo));
			case RECANTO -> recantos.completos();
			case REGIAO -> dono(mundo) == null ? 0 : Andancas.regioes(dono(mundo)).size();
		};
	}

	boolean cumprida(ServerLevel mundo, Meta m) {
		return casa.base().feitas().contains(m.conta()) || conta(mundo, m.conta()) >= m.quantos() || m.ou() != null && cumprida(mundo, m.ou());
	}

	private void crescer(ServerLevel mundo, @Nullable ServerPlayer dono) {
		final List<Meta> metas = BaseRegras.metas(casa.base().nivel());
		for (Meta m : metas)
			if (cumprida(mundo, m))
				casa.base(casa.base().comMeta(m.conta()));
		if (metas.isEmpty() || dono == null || dono.level() != mundo || !dono.position().closerThan(casa.getBlockPos().getCenter(), FESTA)
				|| !metas.stream().allMatch(m -> casa.base().feitas().contains(m.conta())))
			return;
		casa.base(casa.base().subiu());
		publicar(dono);
		casa.festejar(mundo);
		Recados.avisar(dono, Recados.Assunto.BASE, Textos.t("base.subiu", casa.base().nivel(), casa.base().raio()), ChatFormatting.GOLD, false, casa.getBlockPos());
		refazer();
	}

	/** Uma obra da prancheta ficou pronta neste lugar: conta para a base do dono que a alcança (a do poleiro mais perto). */
	public static void obraPronta(ServerLevel mundo, BlockPos lugar, UUID dono) {
		Moradores.poleiros(mundo).filter(p -> dono.equals(p.dono()) && p.turma().alcanca(lugar)).min(Comparator.comparingDouble(p -> p.getBlockPos().distSqr(lugar)))
				.ifPresent(p -> p.base(p.base().comObra()));
	}

	/** Quebraram o poleiro: o que a base conquistou espera o próximo poleiro do dono. */
	public void guardar(ServerLevel mundo) {
		anotar(mundo);
		final Base b = casa.base();
		if (casa.dono() == null || b.servicos() == 0 && b.nivel() == 1)
			return;
		final Map<UUID, Base> todas = new HashMap<>(mundo.getServer().overworld().getAttachedOrElse(GUARDADAS, Map.of()));
		final Base antiga = todas.get(casa.dono());
		if (antiga == null || melhor(b, antiga))
			todas.put(casa.dono(), new Base(b.nivel(), b.servicos(), b.trabalhos(), b.obras(), b.feitas(), b.comeu(), Map.of(), b.foco(), b.nome()));
		mundo.getServer().overworld().setAttached(GUARDADAS, Map.copyOf(todas));
	}

	/** Há uma base guardada deste dono, melhor que esta? Então é aqui que ela continua. */
	private void herdar(ServerLevel mundo) {
		final Map<UUID, Base> todas = mundo.getServer().overworld().getAttachedOrElse(GUARDADAS, Map.of());
		final Base guardada = todas.get(casa.dono());
		if (guardada == null || !melhor(guardada, casa.base()))
			return;
		casa.base(guardada);
		final Map<UUID, Base> resto = new HashMap<>(todas);
		resto.remove(casa.dono());
		mundo.getServer().overworld().setAttached(GUARDADAS, Map.copyOf(resto));
	}

	private static boolean melhor(Base esta, Base aquela) {
		return esta.nivel() != aquela.nivel() ? esta.nivel() > aquela.nivel() : esta.servicos() > aquela.servicos();
	}

	// ---------------------------------------------------------------- para o corpo de cada um e para as telas

	/** O que a aba Base mostra agora. */
	BaseNaTela.Estado estado(ServerLevel mundo) {
		final Map<UUID, String> livres = new HashMap<>();
		carregam.keySet().forEach(id -> livres.put(id, Talento.CARGA.id()));
		cuidam.keySet().forEach(id -> livres.put(id, Talento.CUIDADO.id()));
		return new BaseNaTela.Estado(casa.getBlockPos(), casa.base().nivel(),
				BaseRegras.metas(casa.base().nivel()).stream().map(m -> new BaseNaTela.Alvo(conta(mundo, m.conta()), m.ou() == null ? 0 : conta(mundo, m.ou().conta()), cumprida(mundo, m))).toList(),
				postos.stream().filter(p -> !p.isRemoved()).map(p -> p.linha(casa.base().fixos().entrySet().stream().filter(e -> e.getValue().equals(p.getBlockPos())).map(Map.Entry::getKey).toList(), animo(mundo, p)))
						.toList(), livres, casa.base().foco(), recantos.valem().stream().map(v -> new BaseNaTela.Recantinho(v.onde(), v.regiao().id(), v.estrelas())).toList(),
				mimos.tem().stream().map(Mimo::id).toList());
	}

	/** Tudo o que apressa quem trabalha neste posto agora, em porcento: a tela mostra de onde vem cada pedaço. */
	public Map<String, Integer> animo(ServerLevel mundo, PostoMemoria p) {
		final Map<String, Integer> m = new LinkedHashMap<>();
		final var n = BaseRegras.N.pressa();
		final Guardado g = p.turma().isEmpty() ? null : casa.retratos().stream().filter(r -> r.id().equals(p.turma().getFirst().galeto())).findFirst().orElse(null);
		if (g == null)
			return m;
		m.put("nivel", BaseRegras.nivel(casa.base().nivel()).pressa());
		m.put("cocho", casa.base().comeu() == Dia.hoje(mundo) ? n.cocho() : 0);
		m.put("cuidado", cuidam.values().stream().anyMatch(l -> acordado(mundo, l.quem)) ? n.cuidado() : 0);
		m.put("mimos", mimos.pressa());
		m.put("dinamo", doDinamo(p));
		m.put("compadres", postos.stream().filter(o -> o.talento() == p.talento()).flatMap(o -> o.turma().stream())
				.anyMatch(o -> !o.galeto().equals(g.id()) && casa.retratos().stream().anyMatch(r -> r.id().equals(o.galeto()) && Compadres.saoCompadres(g, r))) ? n.compadres() : 0);
		m.put("em_casa", recantos.de(g.especie()) != null ? n.emCasa() : 0);
		m.put("do_dia", doDia(g.id()) ? BaseRegras.oficio().doDia() : 0);
		m.put("obra_prima", obrasPrimas.contains(p.talento()) ? BaseRegras.oficio().obraPrima() : 0);
		m.put("jeito", (comilao(g) ? n.cocho() : 0) + (Jeito.de(g) == Jeito.LIGEIRO ? BaseRegras.oficio().ligeiro() : 0));
		m.put("dom", (recantos.dom(p.talento().id()) ? n.dom() : 0) + (recantos.dom("tudo") ? n.domDeTudo() : 0));
		m.values().removeIf(v -> v == 0);
		return m;
	}

	/** Quanto o melhor dínamo ao alcance apressa este posto. */
	private int doDinamo(PostoMemoria p) {
		return postos.stream().mapToInt(d -> d != p && d instanceof Dinamo q ? q.pressa(p.getBlockPos()) : 0).max().orElse(0);
	}

	/** O dono quer este trabalho primeiro; se já era ele, volta a não ter preferência. */
	boolean focar(Talento qual) {
		casa.base(casa.base().comFoco(qual.id().equals(casa.base().foco()) ? "" : qual.id()));
		refazer();
		return true;
	}

	/** O posto deste morador agora (null = nenhum). */
	public @Nullable PostoMemoria postoDe(UUID galeto) {
		return postos.stream().filter(p -> !p.isRemoved() && p.turma().stream().anyMatch(e -> e.galeto().equals(galeto))).findFirst().orElse(null);
	}

	/** Este morador é dos que carregam? */
	public boolean carrega(UUID galeto) {
		return carregam.containsKey(galeto);
	}

	/** A carga que este morador leva agora (null = nenhuma). */
	public @Nullable Viagem viagem(UUID galeto) {
		return carregam.containsKey(galeto) ? carregam.get(galeto).viagem : null;
	}

	/** Este morador é dos que cuidam? */
	public boolean cuida(UUID galeto) {
		return cuidam.containsKey(galeto);
	}
}
