package br.galetocraft.vila;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Ponto;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quem faz o quê entre os galetos de um poleiro de vila. Cada um recebe um serviço que a espécie dele sabe fazer, fica nele um ou dois
 * minutos e troca; ninguém repete o do vizinho, e a vila prefere o trabalho que menos gente está fazendo. De vez em quando um tira folga
 * e passeia. Os gestos e os passos são da mesma {@link br.galetocraft.casa.Lida} das bases dos jogadores.
 */
public final class LidaDaVila {
	/** De quanto em quanto se olha se alguém precisa de serviço, e de quanto em quanto se procuram lugares novos (o mundo chega aos poucos). */
	private static final int OLHA = 20, JUNTA = 300;
	/** Por quanto tempo um galeto deixa de tentar um lugar a que não chegou. */
	private static final int NAO_CHEGA = 6000;
	/** Um em cada tantos pega folga em vez de um serviço novo, se pelo menos metade está trabalhando. */
	private static final int FOLGA = 5;
	private static final String MARCA = "lida_";

	/** @param ponto null = folga */
	private record Servico(@Nullable PontoDaVila ponto, long ate) {}

	private final PoleiroMemoria casa;
	private final Map<BlockPos, PontoDaVila> pontos = new LinkedHashMap<>();
	private final Map<UUID, Servico> servicos = new HashMap<>();
	private final Map<UUID, Talento> antes = new HashMap<>();
	private final Map<UUID, Map<BlockPos, Long>> longe = new HashMap<>();
	private final Lampioes lampioes;
	private final Procura procura = new Procura();
	private boolean ligada;
	private long junta;

	public LidaDaVila(PoleiroMemoria casa) {
		this.casa = casa;
		this.lampioes = new Lampioes(casa);
	}

	// ---------------------------------------------------------------- a cada tick

	public void tick(ServerLevel mundo) {
		final long agora = mundo.getGameTime();
		if (Math.floorMod(agora + casa.getBlockPos().hashCode(), OLHA) != 0)
			return;
		if (!ligada) {
			ligada = true;
			casa.lida().pontos(this::ponto, lampioes::tem);
		}
		final List<GaloEntity> corpos = casa.corpos();
		if (corpos.isEmpty() || casa.vila() == null) {
			largar(mundo);
			return;
		}
		if (agora >= junta || junta - agora > JUNTA) {
			junta = agora + JUNTA;
			juntar(mundo);
		}
		final int hora = Povo.hora(mundo);
		if (casa.doLargo())
			lampioes.tick(mundo, corpos, hora);
		distribuir(mundo, corpos, hora, agora);
	}

	/** Ninguém no mundo: todo serviço acaba. */
	private void largar(ServerLevel mundo) {
		servicos.values().stream().map(Servico::ponto).filter(Objects::nonNull).forEach(p -> p.acabou(mundo));
		servicos.clear();
		lampioes.largar();
	}

	/** O que este morador faz agora (null = nada). */
	@Nullable Ponto ponto(UUID quem) {
		if (!casa.daVila() || !(casa.getLevel() instanceof ServerLevel mundo))
			return casa.turma().postoDe(quem);
		final Ponto luz = lampioes.daVez(quem);
		final Servico s = servicos.get(quem);
		return luz != null ? luz : s == null ? null : s.ponto;
	}

	// ---------------------------------------------------------------- os lugares

	/** Os poleiros da mesma vila, com o que cada um está fazendo. */
	private Stream<LidaDaVila> daVila(ServerLevel mundo) {
		final BlockPos praca = casa.vila().praca();
		return Moradores.poleiros(mundo).filter(p -> p.daVila() && p.vila() != null && p.vila().praca().equals(praca)).map(PoleiroMemoria::lidaDaVila);
	}

	private Stream<LugarMemoria> casas(ServerLevel mundo) {
		final BlockPos praca = casa.vila().praca();
		return Povo.casas(mundo).filter(c -> c.vila() != null && c.vila().praca().equals(praca));
	}

	/** Os lugares de trabalho que o desenho da vila marcou perto daqui. Na vila de um mundo antigo, que não tem as marcas, procura-se pelos blocos. */
	private void juntar(ServerLevel mundo) {
		final Vec3 aqui = Vec3.atCenterOf(casa.getBlockPos());
		final Set<BlockPos> valem = new HashSet<>();
		casas(mundo).flatMap(c -> c.lugares().stream()).filter(l -> l.tipo().startsWith(MARCA) && l.lado() != null && Vec3.atCenterOf(l.onde()).closerThan(aqui, DadosDaVila.SERVICO_ATE)).forEach(l -> {
			final Talento t = Talento.de(l.tipo().substring(MARCA.length()));
			if (t != null && valem.add(l.onde()))
				pontos.computeIfAbsent(l.onde(), p -> new PontoDaVila(this, t, p, l.lado()));
		});
		if (valem.isEmpty())
			procura.mais(mundo, casa).forEach(a -> pontos.computeIfAbsent(a.onde(), p -> new PontoDaVila(this, a.talento(), p, a.lado())));
		else
			pontos.keySet().retainAll(valem);
	}

	/** O serviço deste tipo mais perto daqui, com alguém nele ou não. */
	@Nullable PontoDaVila maisPerto(ServerLevel mundo, Talento t, BlockPos daqui, double ate) {
		return pontos.values().stream().filter(p -> p.talento() == t && p.onde().closerThan(daqui, ate) && p.serve(mundo, Povo.DIA / 4))
				.min(Comparator.comparingDouble(p -> p.onde().distSqr(daqui))).orElse(null);
	}

	/** Um outro serviço deste tipo, qualquer um que não seja do lado. */
	@Nullable PontoDaVila outro(ServerLevel mundo, Talento t, PontoDaVila este, double ate) {
		final List<PontoDaVila> l = pontos.values().stream().filter(p -> p != este && p.talento() == t && p.onde().closerThan(este.onde(), ate) && !p.onde().closerThan(este.onde(), 5)
				&& p.serve(mundo, Povo.DIA / 4)).toList();
		return l.isEmpty() ? null : l.get(mundo.getRandom().nextInt(l.size()));
	}

	/** O balcão de um destes ofícios mais perto daqui (null = não há nenhum a esta distância). */
	@Nullable Vec3 banca(ServerLevel mundo, BlockPos daqui, double ate, Oficio... quais) {
		return casas(mundo).filter(c -> c.oficio() != null && List.of(quais).contains(c.oficio()) && c.getBlockPos().closerThan(daqui, ate))
				.map(LugarMemoria::getBlockPos).min(Comparator.comparingDouble(p -> p.distSqr(daqui))).map(Vec3::atBottomCenterOf).orElse(null);
	}

	/** Não há caminho a pé dali até lá: ele esquece este lugar por uns minutos. */
	void naoChega(UUID quem, PontoDaVila onde) {
		longe.computeIfAbsent(quem, q -> new HashMap<>()).put(onde.onde(), casa.getLevel().getGameTime() + NAO_CHEGA);
		final Servico s = servicos.get(quem);
		if (s != null && s.ponto == onde)
			servicos.remove(quem);
	}

	private boolean naoChegou(UUID quem, PontoDaVila onde, long agora) {
		final Long ate = longe.getOrDefault(quem, Map.of()).get(onde.onde());
		return ate != null && agora < ate && ate - agora <= NAO_CHEGA;
	}

	// ---------------------------------------------------------------- quem faz o quê

	private void distribuir(ServerLevel mundo, List<GaloEntity> corpos, int hora, long agora) {
		servicos.keySet().removeIf(id -> corpos.stream().map(casa::quemE).noneMatch(g -> g != null && g.id().equals(id)));
		boolean deu = false;
		for (GaloEntity c : corpos) {
			final Guardado g = casa.quemE(c);
			if (g == null)
				continue;
			final Servico s = servicos.get(g.id());
			// quem dorme de noite larga até o serviço que se faz no escuro: outro pode precisar do lugar
			final boolean acordado = PontoDaVila.deDia(hora) || Talentos.varaANoite(g.especie());
			if (s != null && agora < s.ate && (s.ponto == null || acordado && s.ponto.serve(mundo, hora)))
				continue;
			if (s != null && s.ponto != null) {
				s.ponto.acabou(mundo);
				antes.put(g.id(), s.ponto.talento());
			}
			servicos.remove(g.id());
			// um de cada vez: quem ganha um serviço sai a procurar caminho
			if (deu || !acordado)
				continue;
			deu = true;
			servicos.put(g.id(), escolher(mundo, c, g, corpos.size(), hora, agora));
		}
	}

	private Servico escolher(ServerLevel mundo, GaloEntity c, Guardado g, int moram, int hora, long agora) {
		final RandomSource sorte = mundo.getRandom();
		final List<PontoDaVila> comGente = daVila(mundo).flatMap(l -> l.servicos.values().stream()).map(Servico::ponto).filter(Objects::nonNull).toList();
		final long trabalham = servicos.values().stream().filter(s -> s.ponto != null).count();
		if (trabalham * 2 >= moram && sorte.nextInt(FOLGA) == 0)
			return new Servico(null, agora + 300 + sorte.nextInt(400));
		final Map<Talento, Long> fazem = comGente.stream().collect(Collectors.groupingBy(PontoDaVila::talento, Collectors.counting()));
		final Set<BlockPos> ocupados = comGente.stream().map(PontoDaVila::onde).collect(Collectors.toSet());
		// os do largo trabalham em volta dele, onde todo mundo passa; os outros, em volta do terreiro deles
		final BlockPos meio = casa.doLargo() ? casa.vila().praca() : casa.getBlockPos();
		PontoDaVila melhor = null;
		double nota = 0;
		for (PontoDaVila p : pontos.values()) {
			final int nivel = Talentos.nivel(g, p.talento());
			if (nivel == 0 || ocupados.contains(p.onde()) || naoChegou(g.id(), p, agora) || !p.serve(mundo, hora))
				continue;
			final double n = 1.5 * nivel - 9 * fazem.getOrDefault(p.talento(), 0L) - 0.22 * Math.sqrt(p.onde().distSqr(meio)) - 0.1 * Math.sqrt(p.onde().distSqr(c.blockPosition()))
					- (p.talento() == antes.get(g.id()) ? 5 : 0) + 4 * sorte.nextDouble();
			if (melhor == null || n > nota) {
				melhor = p;
				nota = n;
			}
		}
		return melhor == null ? new Servico(null, agora + 200)
				: new Servico(melhor, agora + DadosDaVila.SERVICO_MIN + sorte.nextInt(DadosDaVila.SERVICO_MAX - DadosDaVila.SERVICO_MIN + 1));
	}

	// ---------------------------------------------------------------- o que se diz dele

	/** O que ele está fazendo, para quem clica nele: "cuida da horta". */
	public Component faz(Guardado quem, GaloEntity corpo) {
		if (corpo.isDormindo())
			return Textos.t("vila.faz.dormindo");
		final Ponto p = ponto(quem.id());
		return Textos.t("vila.faz." + (p == null ? "folga" : p instanceof Lampioes.Lampiao l ? l.acender() ? "acende" : "apaga" : p.talento().id()));
	}

	/** Os lugares de trabalho que ela conhece. */
	List<PontoDaVila> pontos() {
		return List.copyOf(pontos.values());
	}
}
