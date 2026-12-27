package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.mestre.NoiteRegras;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.Mote;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O velho do Fim do mundo ({@code galetocraft_dados/velho_do_fim.json}): os galetos dele, o que ele risca no chão a cada revanche e o que
 * pede em cada dia. Vale nos dois lados.
 *
 * @param bando   os quatro que vêm depois do primeiro, que é da espécie que a pessoa escolheu no começo do jogo
 * @param espelho com tantas vitórias o Bando dele passa a ser uma cópia do da pessoa
 * @param escolha a cada tantas vitórias ela escolhe um presente entre três
 * @param riscada com tantas vitórias ele dá a roda riscada
 * @param longe   a quantos blocos do meio da ilha ele se senta: as distâncias, da melhor para a pior
 * @param penas   os presentes de escolher: as penas, uma de cada vez, em volta
 * @param pedidos o desafio de cada dia, pelo nome
 */
public record VelhoRegras(int nivel, int cabem, List<String> bando, List<Mote> motes, int espelho, int escolha, int riscada, List<Integer> longe,
		Map<String, Integer> penas, int comida, int marmitas, Map<String, Pedido> pedidos) {
	public static final VelhoRegras N = ler();

	/**
	 * O que ele pede num dia.
	 *
	 * @param mote     o mote dele, ou null
	 * @param seus     quantos galetos a pessoa leva, e quantos ele manda
	 * @param nivel    o dos galetos dele, em partes do nível médio dos dela
	 * @param rodadas  em quantas é preciso vencer (0 = tanto faz)
	 * @param emPe     nenhum galeto dela pode cair
	 * @param empresta os galetos dela também são dele, no nível da Rinha grande
	 * @param sorteia  é ele quem escolhe os galetos dela
	 * @param mesmo    todos os dela têm de ter um elemento em comum
	 * @param premio   itens do mod, e quantos ({@code prato} = pratos de povos diferentes)
	 */
	public record Pedido(String id, @Nullable Mote mote, int seus, int dele, double nivel, int rodadas, boolean emPe, boolean semAgrado, boolean empresta, boolean sorteia, boolean mesmo,
			Map<String, Integer> premio) {
		/** Este time pode ir? Se não, diz por que ({@code velho.barra.*}). */
		public @Nullable String barra(List<Especie> time) {
			if (time.isEmpty())
				return "ninguem";
			if (mote != null && time.stream().anyMatch(e -> mote.barra(e, null)))
				return "mote";
			return mesmo && emComum(time).isEmpty() ? "elemento" : null;
		}

		/** Além de vencer, cumpriu o pedido? */
		public boolean cumpriu(EventosRinha.Resultado r) {
			return r.venceu() && (rodadas == 0 || r.rodadas() <= rodadas) && (!emPe || r.sobra().vigor().values().stream().allMatch(v -> v > 0));
		}
	}

	/** Os elementos que todos estes galetos têm. */
	public static List<Elemento> emComum(List<Especie> time) {
		return time.isEmpty() ? List.of() : time.getFirst().elementos().stream().filter(x -> time.stream().allMatch(e -> e.elementos().contains(x))).toList();
	}

	private static VelhoRegras ler() {
		try (InputStream in = VelhoRegras.class.getResourceAsStream("/galetocraft_dados/velho_do_fim.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Pedido> l = new LinkedHashMap<>();
			for (JsonElement x : o.getAsJsonArray("desafios")) {
				final JsonObject p = x.getAsJsonObject();
				l.put(p.get("id").getAsString(), new Pedido(p.get("id").getAsString(), p.has("mote") ? mote(p.get("mote")) : null, p.get("seus").getAsInt(), p.get("dele").getAsInt(),
						p.get("nivel").getAsDouble(), p.has("rodadas") ? p.get("rodadas").getAsInt() : 0, sim(p, "em_pe"), sim(p, "sem_agrado"), sim(p, "empresta"), sim(p, "sorteia"),
						sim(p, "mesmo_elemento"), contas(p.getAsJsonObject("premio"))));
			}
			return new VelhoRegras(o.get("nivel").getAsInt(), o.get("cabem").getAsInt(), o.getAsJsonArray("bando").asList().stream().map(JsonElement::getAsString).toList(),
					o.getAsJsonArray("motes").asList().stream().map(VelhoRegras::mote).toList(), o.get("espelho").getAsInt(), o.get("escolha").getAsInt(), o.get("riscada").getAsInt(),
					o.getAsJsonArray("lugar").asList().stream().map(JsonElement::getAsInt).toList(), contas(o.getAsJsonObject("penas")), o.get("comida").getAsInt(), o.get("marmitas").getAsInt(),
					Collections.unmodifiableMap(l));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo velho_do_fim.json", e);
		}
	}

	/** Coisas e quantas, na ordem do arquivo. */
	private static Map<String, Integer> contas(JsonObject o) {
		final Map<String, Integer> m = new LinkedHashMap<>();
		o.entrySet().forEach(e -> m.put(e.getKey(), e.getValue().getAsInt()));
		return Collections.unmodifiableMap(m);
	}

	private static Mote mote(JsonElement e) {
		return Mote.valueOf(e.getAsString().toUpperCase(Locale.ROOT));
	}

	private static boolean sim(JsonObject o, String campo) {
		return o.has(campo) && o.get(campo).getAsBoolean();
	}

	// ---------------------------------------------------------------- a Rinha grande

	/** O que está riscado no chão para quem já venceu tantas vezes: na primeira, nada. */
	public @Nullable Mote riscado(int vitorias) {
		return vitorias <= 0 ? null : motes.get((vitorias - 1) % motes.size());
	}

	/** Contra quem já venceu tantas vezes, o Bando dele é o da própria pessoa? */
	public boolean igual(int vitorias) {
		return vitorias >= espelho;
	}

	/** O Bando dele contra quem começou o jogo com esta espécie. */
	public List<Guardado> time(String comeco, RandomSource rnd) {
		return Stream.concat(Stream.of(comeco), bando.stream().filter(e -> !e.equals(comeco))).limit(cabem).map(e -> galeto(e, nivel, rnd)).toList();
	}

	/** Um galeto dele: os golpes são os que os Mestres dariam. */
	public static Guardado galeto(String especie, int nivel, RandomSource rnd) {
		return NoiteRegras.galeto(especie, nivel, NoiteRegras.get().golpes().getOrDefault(especie, List.of()), rnd);
	}

	// ---------------------------------------------------------------- o pedido do dia

	/** O pedido deste dia: em cada volta saem todos, uma vez cada um, e nunca o mesmo em dois dias seguidos. */
	public Pedido hoje(long semente, long dia) {
		final int n = pedidos.size();
		final long volta = Math.floorDiv(dia, n);
		final List<String> l = embaralhados(semente, volta);
		if (l.getFirst().equals(embaralhados(semente, volta - 1).getLast()))
			Collections.swap(l, 0, 1);
		return pedidos.get(l.get((int) Math.floorMod(dia, n)));
	}

	private List<String> embaralhados(long semente, long volta) {
		final List<String> l = new ArrayList<>(pedidos.keySet());
		Collections.shuffle(l, new Random(semente * 31 + volta * 1_000_003));
		// o último nunca sai do lugar por causa da troca de hoje(): ela só mexe nos dois primeiros
		return l;
	}

	/** Quem luta num dia: os dele e, se ele empresta, os que vão com a pessoa. */
	public record Dia(List<String> dele, List<String> empresta) {}

	/** Os galetos deste pedido neste dia: os mesmos para todo mundo. */
	public Dia galetos(Pedido p, long semente, long dia) {
		final List<Especie> l = new ArrayList<>(StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false)
				.filter(e -> !Regras.lendario(e.raridade()) && NoiteRegras.get().golpes().containsKey(e.id()) && (p.mote() == null || !p.mote().barra(e, null))).toList());
		Collections.shuffle(l, new Random(semente * 17 + dia * 7_919));
		final List<Especie> dele = new ArrayList<>();
		for (Especie e : l) // três elementos diferentes: nenhum galeto da pessoa vence todos sozinho
			if (dele.size() < p.dele() && dele.stream().noneMatch(d -> d.elementos().getFirst() == e.elementos().getFirst()))
				dele.add(e);
		if (!p.empresta())
			return new Dia(ids(dele), List.of());
		l.removeAll(dele);
		final List<Especie> vao = l.subList(0, p.seus());
		return vantagem(vao, dele) >= 0 ? new Dia(ids(dele), ids(vao)) : new Dia(ids(vao), ids(dele)); // o lado melhor é o que ele empresta
	}

	private static List<String> ids(Collection<Especie> l) {
		return l.stream().map(Especie::id).toList();
	}

	/** O quanto o elemento destes ajuda contra aqueles. */
	static double vantagem(Collection<Especie> estes, Collection<Especie> aqueles) {
		double v = 0;
		for (Especie a : estes)
			for (Especie b : aqueles)
				v += maior(a, b) - maior(b, a);
		return v;
	}

	private static double maior(Especie ataca, Especie defende) {
		return ataca.elementos().stream().mapToDouble(x -> Regras.multiplicadorElemental(DadosGaletocraft.get(), x, defende)).max().orElse(1);
	}

	/** O nível dos galetos dele neste pedido, contra um time deste nível médio. */
	public int nivel(Pedido p, int media) {
		return p.empresta() ? (int) Math.round(nivel * p.nivel()) : Math.max(1, (int) Math.round(media * p.nivel()));
	}
}
