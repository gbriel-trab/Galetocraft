package br.galetocraft.regiao;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.biome.Biome;

import br.galetocraft.texto.Textos;

/**
 * As regiões do mundo (galetocraft_dados/regioes.json): biomas parecidos juntos, com os galetos dali. É por elas que o mato se
 * separa (quem está de passagem vem da mesma região ou da vizinha), que o Atlas do livro se divide e que a base ganha recantos.
 */
public final class Regioes {
	/**
	 * Uma das três estrelas do recanto: tantos blocos destes em volta do marco.
	 *
	 * @param icone  o item que mostra o pedido na tela
	 * @param blocos "#grupo" ou "bloco"
	 */
	public record Pedido(String nome, String icone, int quantos, List<String> blocos) {}

	/** Uma coisa que se traz de lá. */
	public record Lembranca(String item, int quantos) {
		public ItemStack pilha(int vezes) {
			return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)), quantos * vezes);
		}
	}

	/**
	 * @param dom     o que a base ganha com o recanto completo: o nome de um trabalho, "ninho", "presente", "xp", "noite" ou "tudo"
	 * @param casa    quem o Atlas mostra só nesta região, embora ande por mais de uma
	 * @param traz    o que os galetos que viajam para lá trazem
	 * @param pedidos as três estrelas
	 */
	public record Regiao(String id, int cor, List<String> biomas, List<String> vizinhas, String dom, List<String> casa, List<Lembranca> traz, List<Pedido> pedidos) {
		public MutableComponent nome() {
			return Textos.t("regiao." + id);
		}
	}

	private record Dados(double vizinho, double passantes, double racudo, List<Regiao> regioes) {}

	private static final Dados D = ler();
	private static final Map<String, Regiao> POR_BIOMA = new HashMap<>(), POR_ID = new LinkedHashMap<>();

	static {
		for (Regiao r : D.regioes()) {
			POR_ID.put(r.id(), r);
			for (String b : r.biomas())
				if (POR_BIOMA.put(b, r) != null)
					throw new IllegalStateException(b + " está em duas regiões");
		}
	}

	private Regioes() {}

	/** Todas, na ordem do Atlas. */
	public static List<Regiao> todas() {
		return D.regioes();
	}

	public static @Nullable Regiao de(String id) {
		return POR_ID.get(id);
	}

	/** A região deste bioma ("minecraft:plains"), ou null se ele é de outro mod. */
	public static @Nullable Regiao doBioma(String bioma) {
		return POR_BIOMA.get(bioma);
	}

	public static @Nullable Regiao daqui(Holder<Biome> bioma) {
		return bioma.unwrapKey().map(k -> POR_BIOMA.get(k.identifier().toString())).orElse(null);
	}

	/** As regiões de quem mora nestes biomas. Um "#grupo" não diz qual é: quem anda por muitas tem a dele em "casa". */
	public static Set<Regiao> deQuemMora(String especie, List<String> biomas) {
		final Set<Regiao> l = new LinkedHashSet<>();
		for (Regiao r : D.regioes())
			if (r.casa().contains(especie))
				l.add(r);
		if (l.isEmpty())
			for (String b : biomas)
				if (POR_BIOMA.containsKey(b))
					l.add(POR_BIOMA.get(b));
		return l;
	}

	/**
	 * Quanto vale, no sorteio de quem está de passagem nesta região, alguém destas regiões: 1 se é dela, um pouco se é da vizinha,
	 * 0 se é de longe. Num bioma de outro mod (região null), todos valem igual.
	 */
	public static double passagem(@Nullable Regiao aqui, Set<Regiao> dele) {
		return aqui == null || dele.contains(aqui) ? 1 : dele.stream().anyMatch(r -> aqui.vizinhas().contains(r.id())) ? D.vizinho() : 0;
	}

	/** De quantos Caipiras que chegariam a um bioma onde algum mora, quantos são de passagem (0 a 1). */
	public static double passantes() {
		return D.passantes();
	}

	/** Quanto da frequência dele vale o Raçudo que só está de passagem. */
	public static double racudoDePassagem() {
		return D.racudo();
	}

	private static List<String> lista(JsonArray a) {
		return a.asList().stream().map(JsonElement::getAsString).toList();
	}

	private static Dados ler() {
		try (InputStream in = Regioes.class.getResourceAsStream("/galetocraft_dados/regioes.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final List<Regiao> l = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("regioes")) {
				final JsonObject r = e.getAsJsonObject();
				final List<Pedido> pedidos = new ArrayList<>();
				for (JsonElement x : r.getAsJsonArray("pedidos")) {
					final JsonObject p = x.getAsJsonObject();
					pedidos.add(new Pedido(p.get("nome").getAsString(), p.get("icone").getAsString(), p.get("quantos").getAsInt(), lista(p.getAsJsonArray("blocos"))));
				}
				l.add(new Regiao(r.get("id").getAsString(), Integer.parseInt(r.get("cor").getAsString(), 16), lista(r.getAsJsonArray("biomas")), lista(r.getAsJsonArray("vizinhas")),
						r.get("dom").getAsString(), lista(r.getAsJsonArray("casa")),
						lista(r.getAsJsonArray("traz")).stream().map(s -> new Lembranca(s.split(" ")[1], Integer.parseInt(s.split(" ")[0]))).toList(), List.copyOf(pedidos)));
			}
			return new Dados(o.get("vizinho_em_cem").getAsInt() / 100.0, o.get("passantes_em_cem").getAsInt() / 100.0, o.get("racudo_de_passagem_em_cem").getAsInt() / 100.0, List.copyOf(l));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo regioes.json", e);
		}
	}
}
