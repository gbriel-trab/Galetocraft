package br.galetocraft.vila;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Peso;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O que cada {@link Coisa} pede e quanto paga. Os números e os lugares do largo estão em galetocraft_dados/pedidos.json.
 *
 * @param elemento o elemento que resolve (null = não é disso que ela precisa)
 * @param gesto    o trabalho que o galeto faz ali; nos pedidos de {@link Tipo#TRABALHO}, é o que ele tem de saber
 * @param de       o peso mínimo e o máximo, em quilos (0 e 0 = tanto faz)
 * @param vezes    quantas vezes ele repete o gesto até acabar
 */
public record Pedido(Coisa coisa, Tipo tipo, @Nullable Elemento elemento, Talento gesto, double de, double ate, int vezes) {
	/** De que tipo de ajuda se precisa. Os três do dia são sempre de tipos diferentes. */
	public enum Tipo {
		/** Um galeto deste elemento. */
		ELEMENTO,
		/** Um galeto que saiba este trabalho. */
		TRABALHO,
		/** Um galeto deste peso. */
		PESO,
		/** Um galeto pequeno, no braço. */
		COLO,
		/** Qualquer um que cante. */
		CANTO,
		/** Levar uma caixa à vila mais perto. */
		ENCOMENDA;

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		private static Tipo de(String id) {
			return valueOf(id.toUpperCase(Locale.ROOT));
		}
	}

	/** Um lugar do largo, contado do meio dele como se o ladrilho olhasse para o norte, e para onde a coisa olha. */
	record Canto(int x, int z, Direction frente) {}

	/** Quantos aparecem por dia em cada quadro; quantos uma pessoa pega por dia, somando todas as vilas, e quantos guarda. */
	public static final int POR_DIA, PEGA_POR_DIA, GUARDA;
	/** Quanto paga o que pede um galeto de nível 2 no trabalho, e de quanto em quanto tempo (ticks) uma coisa feita volta a ficar por fazer. */
	static final int CAPRICHADO, VOLTA;
	/** Quantas vezes mais entra no sorteio o que nenhum galeto que mora ali sabe fazer. */
	private static final int FALTANDO;
	/** Uma espécie serve para um pedido de peso se de cada galeto dela este tanto cabe no que se pede. */
	private static final double QUASE_TODOS = 0.75;
	/** O papel que pede um filhote de ninho. */
	public static final PedeFilhote.Numeros FILHOTE;
	private static final Map<Coisa, Pedido> TODOS = new EnumMap<>(Coisa.class);
	private static final Map<Tipo, Integer> PAGA = new EnumMap<>(Tipo.class), SORTE = new EnumMap<>(Tipo.class);
	private static final Map<String, List<Canto>> CANTOS = new HashMap<>(), QUADROS = new HashMap<>(), COPAS = new HashMap<>(), PALCOS = new HashMap<>(), BALANCAS = new HashMap<>(),
			ESTUDIOS = new HashMap<>();

	static {
		final JsonObject o;
		try (InputStream in = Pedido.class.getResourceAsStream("/galetocraft_dados/pedidos.json")) {
			o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo pedidos.json", e);
		}
		POR_DIA = o.get("por_dia").getAsInt();
		PEGA_POR_DIA = o.get("pega_por_dia").getAsInt();
		GUARDA = o.get("guarda").getAsInt();
		CAPRICHADO = o.get("caprichado").getAsInt();
		VOLTA = o.get("volta").getAsInt() * 20;
		FALTANDO = o.get("faltando").getAsInt();
		FILHOTE = PedeFilhote.Numeros.ler(o.getAsJsonObject("filhote"));
		o.getAsJsonObject("paga").entrySet().forEach(e -> PAGA.put(Tipo.de(e.getKey()), e.getValue().getAsInt()));
		o.getAsJsonObject("sorte").entrySet().forEach(e -> SORTE.put(Tipo.de(e.getKey()), e.getValue().getAsInt()));
		cantos(o.getAsJsonObject("cantos"), CANTOS);
		cantos(o.getAsJsonObject("quadro"), QUADROS);
		cantos(o.getAsJsonObject("copa"), COPAS);
		cantos(o.getAsJsonObject("palco"), PALCOS);
		cantos(o.getAsJsonObject("balanca"), BALANCAS);
		cantos(o.getAsJsonObject("estudio"), ESTUDIOS);
		for (JsonElement x : o.getAsJsonArray("pedidos")) {
			final JsonObject p = x.getAsJsonObject();
			final Coisa coisa = Coisa.valueOf(p.get("id").getAsString().toUpperCase(Locale.ROOT));
			final JsonArray quilos = p.getAsJsonArray("quilos");
			TODOS.put(coisa, new Pedido(coisa, Tipo.de(p.get("tipo").getAsString()), p.has("elemento") ? Elemento.deNome(p.get("elemento").getAsString()) : null,
					Talento.de(p.get("gesto").getAsString()), quilos == null ? 0 : quilos.get(0).getAsDouble(), quilos == null ? 0 : quilos.get(1).getAsDouble(), p.get("vezes").getAsInt()));
		}
	}

	private static void cantos(JsonObject o, Map<String, List<Canto>> onde) {
		o.entrySet().forEach(e -> {
			final List<Canto> l = new ArrayList<>();
			for (JsonElement x : e.getValue().getAsJsonArray())
				l.add(new Canto(x.getAsJsonArray().get(0).getAsInt(), x.getAsJsonArray().get(1).getAsInt(), Direction.byName(x.getAsJsonArray().get(2).getAsString())));
			onde.put(e.getKey(), List.copyOf(l));
		});
	}

	public static Pedido de(Coisa coisa) {
		return TODOS.get(coisa);
	}

	static Collection<Pedido> todos() {
		return Collections.unmodifiableCollection(TODOS.values());
	}

	/** Onde uma coisa pode ficar no largo de uma vila deste tamanho, e onde o quadro pode ficar, o melhor primeiro. */
	static List<Canto> cantos(String tamanho, boolean doQuadro) {
		return (doQuadro ? QUADROS : CANTOS).getOrDefault(tamanho, List.of());
	}

	/** Onde o caixote do concurso de canto pode ficar, o melhor lugar primeiro. */
	static List<Canto> doPalco(String tamanho) {
		return PALCOS.getOrDefault(tamanho, List.of());
	}

	/** Onde a balança pode ficar: o lugar do estrado, com a coluna ao lado; o melhor primeiro. */
	static List<Canto> daBalanca(String tamanho) {
		return BALANCAS.getOrDefault(tamanho, List.of());
	}

	/** Onde o estúdio do fotógrafo pode ficar: o lugar do tapete, e para onde o pano olha; o melhor primeiro. Nos sítios ele não cabe. */
	static List<Canto> doEstudio(String tamanho) {
		return ESTUDIOS.getOrDefault(tamanho, List.of());
	}

	/** Onde a chave da Copa pode ficar, o melhor lugar primeiro. Só as cidades têm uma. */
	static List<Canto> daCopa(String tamanho) {
		return COPAS.getOrDefault(tamanho, List.of());
	}

	// ---------------------------------------------------------------- quem serve

	/** Um galeto desta espécie dá conta? Aqui só conta o que a espécie sabe sem aprender; quando é de peso, quase todos os dela têm de caber no que se pede. */
	public boolean serve(String especie, int nivel) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e != null && switch (tipo) {
			case ELEMENTO -> e.elementos().contains(elemento);
			case TRABALHO -> Talentos.nivel(especie, gesto) >= nivel;
			case PESO -> Peso.quantos(e, de, ate) >= QUASE_TODOS;
			case COLO -> ColoFichas.braco(especie) != null;
			case CANTO, ENCOMENDA -> true;
		};
	}

	public boolean serve(Guardado g, int nivel) {
		return switch (tipo) {
			case TRABALHO -> Talentos.nivel(g, gesto) >= nivel;
			case PESO -> Peso.cabe(g, de, ate);
			default -> serve(g.especie(), nivel);
		};
	}

	/** Quem vai: o que já está fora com a pessoa, se serve; senão, o primeiro do Bando que serve. Null = ninguém. */
	@Nullable Guardado quemVai(List<Guardado> bando, @Nullable Guardado fora, int nivel) {
		return fora != null && serve(fora, nivel) ? fora : bando.stream().filter(g -> serve(g, nivel)).findFirst().orElse(null);
	}

	public int paga(int nivel) {
		return tipo == Tipo.TRABALHO && nivel > 1 ? CAPRICHADO : PAGA.get(tipo);
	}

	/** Neste lugar, algum galeto comum da terra dá conta disto? O quadro nunca pede o que não vive por perto. */
	static boolean daTerra(Pedido p, int nivel, List<String> daTerra) {
		return daTerra.stream().map(DadosGaletocraft.get()::especie).anyMatch(e -> Regras.caipira(e.raridade()) && p.serve(e.id(), nivel));
	}

	// ---------------------------------------------------------------- os três do dia

	/** Um pedido que pode ir para o quadro. {@code nivel}: de que nível do trabalho se precisa. */
	record Carta(Pedido pedido, int nivel) {}

	/**
	 * O que este quadro pode pedir hoje: só o que um galeto comum da terra dá conta, e nada do que está em {@code fora}.
	 *
	 * @param moram os galetos que moram nesta vila: o que nenhum deles sabe fazer entra mais vezes
	 */
	static List<Carta> cartas(List<String> daTerra, Collection<String> moram, Collection<Coisa> fora, boolean temVizinha) {
		final List<Carta> l = new ArrayList<>();
		for (Pedido p : TODOS.values())
			for (int nivel = 1; nivel <= (p.tipo == Tipo.TRABALHO ? 2 : 1); nivel++) {
				if (fora.contains(p.coisa) || p.tipo == Tipo.ENCOMENDA && !temVizinha || !daTerra(p, nivel, daTerra))
					continue;
				final int precisa = nivel;
				final Carta c = new Carta(p, nivel);
				l.addAll(Collections.nCopies(moram.stream().noneMatch(e -> p.serve(e, precisa)) ? FALTANDO : 1, c));
			}
		return l;
	}

	/** Sorteia os do dia, cada um de um tipo. Com poucas cartas podem sair menos. */
	static List<Carta> sortear(List<Carta> cartas, RandomSource sorte) {
		final List<Carta> dia = new ArrayList<>();
		final List<Tipo> restam = new ArrayList<>(cartas.stream().map(c -> c.pedido.tipo).distinct().sorted().toList());
		while (dia.size() < POR_DIA && !restam.isEmpty()) {
			int n = sorte.nextInt(restam.stream().mapToInt(SORTE::get).sum()), i = 0;
			while ((n -= SORTE.get(restam.get(i))) >= 0)
				i++;
			final Tipo tipo = restam.remove(i);
			final List<Carta> dele = cartas.stream().filter(c -> c.pedido.tipo == tipo).toList();
			dia.add(dele.get(sorte.nextInt(dele.size())));
		}
		return dia;
	}
}
