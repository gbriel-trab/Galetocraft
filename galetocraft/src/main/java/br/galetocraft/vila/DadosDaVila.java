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

import com.google.common.collect.Sets;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
	private static final Map<String, Integer> NOMES = new HashMap<>(), OIS = new HashMap<>(), NO_LARGO = new HashMap<>();
	private static final Map<String, List<String>> GALETOS = new HashMap<>();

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
		o.getAsJsonObject("nomes").entrySet().forEach(e -> NOMES.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("oi").entrySet().forEach(e -> OIS.put(e.getKey(), e.getValue().getAsInt()));
		o.getAsJsonObject("galetos").entrySet().forEach(e -> {
			final List<String> l = new ArrayList<>();
			e.getValue().getAsJsonArray().forEach(g -> l.add(g.getAsString()));
			GALETOS.put(e.getKey(), List.copyOf(l));
		});
		final JsonObject horas = o.getAsJsonObject("horas"), comercio = ler("comercio");
		for (Oficio oficio : Oficio.values()) {
			final JsonArray h = horas.getAsJsonArray(horas.has(oficio.id()) ? oficio.id() : "outros");
			final JsonObject loja = comercio == null || !comercio.has("oficios") ? null : comercio.getAsJsonObject("oficios").getAsJsonObject(oficio.id());
			HORAS.put(oficio, loja != null && loja.has("abre") ? new Horario(loja.get("abre").getAsInt(), loja.get("fecha").getAsInt())
					: new Horario(h.get(0).getAsInt(), h.get(1).getAsInt()));
		}
	}

	private DadosDaVila() {}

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

	/** Os estilos que têm nomes de lugar e galetos da terra escritos. */
	static Set<String> estilos() {
		return Sets.intersection(NOMES.keySet(), GALETOS.keySet());
	}

	/** Os galetos da terra de um estilo, os que moram no poleiro da vila. */
	public static List<String> galetos(String estilo) {
		return GALETOS.getOrDefault(estilo, GALETOS.get("fazenda"));
	}

	/** Um dos cumprimentos de rua desta ocasião ("dia", "tarde", "noite", "chuva" ou "rinha"). */
	static Component oi(String quando, RandomSource sorte) {
		return Textos.t("vila.oi." + quando + "." + sorte.nextInt(OIS.get(quando)));
	}

	/** Uma prosa de rua entre dois moradores: o que um diz (0) e o que o outro responde (1). */
	static Component prosa(int qual, int vez) {
		return Textos.t("vila.prosa." + qual + (vez == 0 ? ".a" : ".b"));
	}

	/** Quantos moradores, no mínimo, ficam no meio do largo de dia numa vila deste tamanho. */
	static int noLargo(String tamanho) {
		return NO_LARGO.getOrDefault(tamanho, 0);
	}

	/** O nome de uma vila sai só do lugar dela e da semente do mundo: é o mesmo para todos, sempre. */
	public static Component nome(String estilo, String tamanho, BlockPos praca, long semente) {
		final RandomSource sorte = RandomSource.create(Mth.getSeed(praca.getX(), 0, praca.getZ()) ^ semente);
		final String terra = NOMES.containsKey(estilo) ? estilo : "fazenda";
		sorte.nextInt();
		return Textos.t("vila.nome." + tamanho + "." + sorte.nextInt(NOMES.getOrDefault(tamanho, 1)), Textos.t("vila.lugar." + terra + "." + sorte.nextInt(NOMES.get(terra))));
	}
}
