package br.galetocraft.vila;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.common.collect.Sets;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** Os números das vilas (galetocraft_dados/vilas.json), a hora de cada ofício e o nome de cada lugar. */
public final class DadosDaVila {
	/** Ticks do dia. Quem fecha antes de abrir atravessa a meia-noite do relógio do jogo (as 6h da manhã). */
	public record Horario(int abre, int fecha) {
		public boolean aberto(int hora) {
			return fecha - abre >= 24000 || (abre < fecha ? hora >= abre && hora < fecha : hora >= abre || hora < fecha);
		}
	}

	static final double APARECEM, SOMEM, OI, MESTRE_LONGE;
	static final int NO_MAXIMO, OI_DE_NOVO, PROSAS;
	/** Ticks entre dois cumprimentos ao mesmo jogador, venham de quem vierem. */
	static final int OI_POR_JOGADOR = 160;
	private static final Map<Oficio, Horario> HORAS = new EnumMap<>(Oficio.class);
	private static final Map<String, Integer> NOMES = new HashMap<>(), OIS = new HashMap<>(), NO_LARGO = new HashMap<>(), DE_FORA = new HashMap<>();
	private static final Map<String, List<String>> GALETOS = new HashMap<>();
	private static final Map<String, Integer> GALETOS_NO_LARGO = new HashMap<>(), GALETOS_NOS_FUNDOS = new HashMap<>();
	/** De cada tantos galetos de uma vila, um não é Caipira. */
	static final int RAROS;
	/** De cada tantos moradores, um tem um galeto que anda com ele. */
	static final int COMPADRES;
	private static final Map<Oficio, Parceria> PARCEIROS = new EnumMap<>(Oficio.class);

	/**
	 * O galeto que ajuda na banca de um ofício.
	 *
	 * @param galetos  um destes
	 * @param trabalho o que ele faz ao lado do balcão
	 * @param leva     o que tem em cima da cabeça enquanto a banca está aberta (vazio = nada)
	 */
	record Parceria(List<String> galetos, Talento trabalho, List<Identifier> leva) {}

	static final List<String> APELIDOS;
	/** Quanto tempo um galeto fica no mesmo serviço (em ticks), e até que distância do poleiro dele. */
	static final int SERVICO_MIN, SERVICO_MAX;
	public static final double SERVICO_ATE;
	/** Quando os galetos começam a acender os lampiões do largo e quando acende o que faltar; e o mesmo para apagar, de manhã. */
	static final Horario ACENDEM, APAGAM;
	static final List<Identifier> CARGAS;

	static {
		final JsonObject o = ler("vilas");
		if (o == null)
			throw new IllegalStateException("Falta galetocraft_dados/vilas.json");
		APARECEM = o.get("aparecem_a").getAsDouble();
		SOMEM = o.get("somem_a").getAsDouble();
		NO_MAXIMO = o.get("no_maximo").getAsInt();
		OI = o.get("oi_a").getAsDouble();
		OI_DE_NOVO = o.get("oi_de_novo").getAsInt();
		MESTRE_LONGE = o.get("mestre_longe").getAsDouble();
		PROSAS = o.get("prosas").getAsInt();
		o.getAsJsonObject("no_largo").entrySet().forEach(e -> NO_LARGO.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("de_fora").entrySet().forEach(e -> DE_FORA.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("nomes").entrySet().forEach(e -> NOMES.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("oi").entrySet().forEach(e -> OIS.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("galetos").entrySet().forEach(e -> {
			final List<String> l = new ArrayList<>();
			e.getValue().getAsJsonArray().forEach(g -> l.add(g.getAsString()));
			GALETOS.put(e.getKey(), List.copyOf(l));
		});
		o.getAsJsonObject("galetos_no_largo").entrySet().forEach(e -> GALETOS_NO_LARGO.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("galetos_nos_fundos").entrySet().forEach(e -> GALETOS_NOS_FUNDOS.put(e.getKey(), e.getValue().getAsInt()));
		RAROS = o.get("raros").getAsInt();
		COMPADRES = o.get("compadres").getAsInt();
		o.getAsJsonObject("parceiros").entrySet().forEach(e -> {
			final JsonObject p = e.getValue().getAsJsonObject();
			PARCEIROS.put(Oficio.de(e.getKey()), new Parceria(textos(p.getAsJsonArray("galetos")), Talento.de(p.get("trabalho").getAsString()),
					p.has("leva") ? textos(p.getAsJsonArray("leva")).stream().map(Identifier::parse).toList() : List.of()));
		});
		APELIDOS = textos(o.getAsJsonArray("apelidos"));
		SERVICO_MIN = o.getAsJsonArray("servico").get(0).getAsInt() * 20;
		SERVICO_MAX = o.getAsJsonArray("servico").get(1).getAsInt() * 20;
		SERVICO_ATE = o.get("servico_ate").getAsDouble();
		ACENDEM = horario(o.getAsJsonArray("lampioes"));
		APAGAM = horario(o.getAsJsonArray("lampioes_apagam"));
		CARGAS = textos(o.getAsJsonArray("cargas")).stream().map(Identifier::parse).toList();
		final JsonObject horas = o.getAsJsonObject("horas"), comercio = ler("comercio");
		for (Oficio oficio : Oficio.values()) {
			final JsonArray h = horas.getAsJsonArray(horas.has(oficio.id()) ? oficio.id() : "outros");
			final JsonObject loja = comercio == null || !comercio.has("oficios") ? null : comercio.getAsJsonObject("oficios").getAsJsonObject(oficio.id());
			HORAS.put(oficio, loja != null && loja.has("abre") ? new Horario(loja.get("abre").getAsInt(), loja.get("fecha").getAsInt())
					: new Horario(h.get(0).getAsInt(), h.get(1).getAsInt()));
		}
	}

	private DadosDaVila() {}

	private static List<String> textos(JsonArray l) {
		return l.asList().stream().map(JsonElement::getAsString).toList();
	}

	/** Quem ajuda na banca deste ofício (null = ninguém: ela trabalha sozinha). */
	static @Nullable Parceria parceria(Oficio oficio) {
		return PARCEIROS.get(oficio);
	}

	private static Horario horario(JsonArray h) {
		return new Horario(h.get(0).getAsInt(), h.get(1).getAsInt());
	}

	private static @Nullable JsonObject ler(String nome) {
		try (InputStream in = DadosDaVila.class.getResourceAsStream("/galetocraft_dados/" + nome + ".json")) {
			return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo " + nome + ".json", e);
		}
	}

	/** A que horas este ofício atende. */
	public static Horario horario(Oficio oficio) {
		return HORAS.get(oficio);
	}

	/** "5h30": a hora do relógio de uma hora do jogo. */
	public static Component hora(int tick) {
		final int minutos = Math.floorMod(tick * 60 / 1000 + 6 * 60, 24 * 60);
		return minutos % 60 == 0 ? Textos.t("vila.hora", minutos / 60) : Textos.t("vila.hora.e", minutos / 60, String.format("%02d", minutos % 60));
	}

	/** Os estilos que têm nomes de lugar e galetos da terra escritos: os seis de sempre e os dos povos do mundo. */
	public static Set<String> estilos() {
		return Sets.union(Sets.intersection(NOMES.keySet(), GALETOS.keySet()), Povos.todos().stream().map(PovoDoMundo::id).collect(Collectors.toSet()));
	}

	/** De cada 10 pessoas, quantas vieram de outro lugar: na "vila_de_um_povo", na "vila_de_sempre" ou na "estrada". */
	public static int deFora(String onde) {
		return DE_FORA.get(onde);
	}

	/** Os galetos da terra de um estilo, os que moram no poleiro da vila. */
	public static List<String> galetos(String estilo) {
		final PovoDoMundo povo = Povos.de(estilo);
		return povo != null ? povo.galetos() : GALETOS.getOrDefault(estilo, GALETOS.get("fazenda"));
	}

	/**
	 * Quantos galetos moram num poleiro de vila.
	 *
	 * @param desenhados o que o gerador escreveu nele: há terreiro com dois poleiros pequenos, que dividem a conta
	 */
	public static int galetos(String tamanho, boolean noLargo, int desenhados) {
		return Math.max(desenhados, noLargo ? GALETOS_NO_LARGO.getOrDefault(tamanho, 0) : Mth.positiveCeilDiv(GALETOS_NOS_FUNDOS.getOrDefault(tamanho, 0) * Math.min(2, desenhados), 2));
	}

	/**
	 * Um dos cumprimentos de rua desta ocasião ("dia", "tarde", "noite", "chuva" ou "rinha"). Quem é de um povo do mundo cumprimenta na língua
	 * dele, a qualquer hora; a chuva e a Rinha são assunto de todos.
	 */
	static Component oi(String povo, String quando, RandomSource sorte) {
		final String dele = "povo." + povo + ".oi.";
		final int quantos = Set.of("dia", "tarde", "noite").contains(quando) ? Textos.quantos(dele + "%d", 1) : 0;
		return Textos.t(quantos > 0 ? dele + (1 + sorte.nextInt(quantos)) : "vila.oi." + quando + "." + sorte.nextInt(OIS.get(quando)));
	}

	/** Uma prosa sobre um galeto dali: o nome dele entra na primeira fala. */
	static String prosaDeGaleto(RandomSource sorte) {
		return "vila.prosa.galeto." + (1 + sorte.nextInt(Textos.quantos("vila.prosa.galeto.%d.a", 1)));
	}

	/** Uma prosa de rua entre dois moradores: o que um diz termina em ".a", e o que o outro responde, em ".b". Na vila de um povo do mundo, quase sempre é da vida dali. */
	static String prosa(String estilo, RandomSource sorte) {
		final String dali = "povo." + estilo + ".prosa.";
		final int quantas = Textos.quantos(dali + "%d.a", 1);
		return quantas > 0 && sorte.nextInt(4) > 0 ? dali + (1 + sorte.nextInt(quantas)) : "vila.prosa." + sorte.nextInt(PROSAS);
	}

	/** Quantos moradores, no mínimo, ficam no meio do largo de dia numa vila deste tamanho. */
	static int noLargo(String tamanho) {
		return NO_LARGO.getOrDefault(tamanho, 0);
	}

	/** O nome de uma vila sai só do lugar dela e da semente do mundo: é o mesmo para todos, sempre. */
	public static Component nome(String estilo, String tamanho, BlockPos praca, long semente) {
		final RandomSource sorte = RandomSource.create(Mth.getSeed(praca.getX(), 0, praca.getZ()) ^ semente);
		final String doPovo = "vila.nome." + estilo + "." + tamanho + ".", lugarDoPovo = "vila.lugar." + estilo + ".";
		final int moldes = Textos.quantos(doPovo + "%d", 0);
		sorte.nextInt();
		if (moldes > 0)
			return Textos.t(doPovo + sorte.nextInt(moldes), Textos.t(lugarDoPovo + sorte.nextInt(Math.max(1, Textos.quantos(lugarDoPovo + "%d", 0)))));
		final String terra = NOMES.containsKey(estilo) ? estilo : "fazenda";
		return Textos.t("vila.nome." + tamanho + "." + sorte.nextInt(NOMES.getOrDefault(tamanho, 1)), Textos.t("vila.lugar." + terra + "." + sorte.nextInt(NOMES.get(terra))));
	}
}
