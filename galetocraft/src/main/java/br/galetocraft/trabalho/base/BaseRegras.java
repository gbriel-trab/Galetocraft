package br.galetocraft.trabalho.base;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/** Os números da base, de {@code galetocraft_dados/base.json}, e as contas que saem deles. */
public final class BaseRegras {
	/** O que uma meta conta. */
	public enum Conta implements StringRepresentable {
		BAU, POSTO, MORADOR, SERVICO, COCHO, OBRA, TRABALHOS, PLUMA, RECANTO, REGIAO;

		static final Codec<Conta> CODEC = StringRepresentable.fromEnum(Conta::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** O desenho de 16 x 16 (sprite de interface). */
		public Identifier desenho() {
			return GaletocraftMod.id("trabalho/meta_" + getSerializedName());
		}
	}

	/** @param ou o que também serve no lugar disto */
	public record Meta(Conta conta, int quantos, @Nullable Meta ou) {
		/** "2 postos na base", na língua de quem lê. */
		public Component frase() {
			final Component eu = Textos.t("base.meta." + conta.getSerializedName(), quantos);
			return ou == null ? eu : Textos.t("base.meta.ou", eu, ou.frase());
		}
	}

	/** @param pressa quanto ele soma ao ritmo, em porcento; @param metas o que ele pede de quem está no nível de baixo */
	public record Nivel(int raio, int pressa, List<Meta> metas) {}

	/** O que apressa o trabalho, em porcento: dos recantos, quem está em casa, o dom de um trabalho e o de todos; e cada mimo diferente. */
	record Pressa(int cocho, int dinamo, int dinamoForte, int compadres, int cuidado, int emCasa, int dom, int domDeTudo, int mimo) {}

	/** Uma viagem dos galetos da Caixa: quantos vão, quanto cada um aprende (em serviços) e a chance de contarem de alguém que viram. */
	public record DaViagem(int galetos, int servicos, int pista) {}

	/**
	 * O jeito de trabalhar.
	 *
	 * @param toada     quanto enche a toada até a Pancada de Mestre; @param emenda quantos blocos ela emenda
	 * @param ligeiro   quanto o Ligeiro é mais rápido, em porcento; @param acha de quantos em quantos serviços o Curioso acha algo
	 * @param obraPrima quanto uma obra-prima na base apressa aquele ofício; @param doDia e quanto o galeto do dia é mais rápido, em porcento
	 */
	public record Oficio(int toada, int emenda, int ligeiro, int acha, int obraPrima, int doDia) {}

	record Numeros(Map<String, Integer> segundos, int minerioEmCem, Map<Integer, List<String>> minerios, Map<String, String> toras, int torasPorArvore, int arvoresPorMuda,
			int tralhaEmCem, int aguaDoPesqueiro, int alcanceDaRoca, int sementes, int safra, int crescer, int fornalhas, int alcanceDoDinamo, double dinamoForte, Pressa pressa,
			int carga, int viagem, int cura, int troca, int porcoes, DaViagem jornada, Oficio oficio, List<Nivel> niveis) {}

	static final Numeros N = ler();

	private BaseRegras() {}

	/** Com o dono longe, de quantos em quantos minutos a roça dá outra safra. */
	public static int safra() {
		return N.safra();
	}

	/** Quantas de cada semente (ou muda) a estaca guarda para plantar. */
	public static int sementes() {
		return N.sementes();
	}

	/** Quanto cada mimo diferente perto do poleiro soma ao ritmo da base, em porcento. */
	public static int doMimo() {
		return N.pressa().mimo();
	}

	public static DaViagem jornada() {
		return N.jornada();
	}

	public static Oficio oficio() {
		return N.oficio();
	}

	private static Numeros ler() {
		try (InputStream in = BaseRegras.class.getResourceAsStream("/galetocraft_dados/base.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Integer> segundos = new HashMap<>();
			o.getAsJsonObject("segundos_por_servico").entrySet().forEach(e -> segundos.put(e.getKey(), e.getValue().getAsInt()));
			final Map<Integer, List<String>> minerios = new HashMap<>();
			o.getAsJsonObject("minerios").entrySet().forEach(e -> minerios.put(Integer.parseInt(e.getKey()),
					e.getValue().getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()));
			final Map<String, String> toras = new HashMap<>();
			o.getAsJsonObject("toras").entrySet().forEach(e -> toras.put(e.getKey(), e.getValue().getAsString()));
			final JsonObject p = o.getAsJsonObject("pressa_em_cem"), v = o.getAsJsonObject("viagem"), q = o.getAsJsonObject("oficio");
			final List<Nivel> niveis = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("niveis")) {
				final JsonObject n = e.getAsJsonObject();
				niveis.add(new Nivel(n.get("raio").getAsInt(), n.get("pressa").getAsInt(), n.getAsJsonArray("metas").asList().stream().map(m -> meta(m.getAsJsonObject())).toList()));
			}
			return new Numeros(Map.copyOf(segundos), o.get("minerio_em_cem").getAsInt(), Map.copyOf(minerios), Map.copyOf(toras), o.get("toras_por_arvore").getAsInt(),
					o.get("arvores_por_muda").getAsInt(), o.get("tralha_em_cem").getAsInt(), o.get("agua_do_pesqueiro").getAsInt(), o.get("alcance_da_roca").getAsInt(),
					o.get("sementes_guardadas").getAsInt(), o.get("safra_em_minutos").getAsInt(), o.get("crescer_em_cem").getAsInt(), o.get("fornalhas_por_fole").getAsInt(),
					o.get("alcance_do_dinamo").getAsInt(), o.get("dinamo_forte").getAsDouble(),
					new Pressa(p.get("cocho").getAsInt(), p.get("dinamo").getAsInt(), p.get("dinamo_forte").getAsInt(), p.get("compadres").getAsInt(), p.get("cuidado").getAsInt(),
							p.get("em_casa").getAsInt(), p.get("dom").getAsInt(), p.get("dom_de_tudo").getAsInt(), p.get("mimo").getAsInt()),
					o.get("carga_por_viagem").getAsInt(), o.get("segundos_por_viagem").getAsInt(), o.get("cura_em_segundos").getAsInt(), o.get("troca_em_cem").getAsInt(),
					o.get("porcoes_do_cocho").getAsInt(), new DaViagem(v.get("galetos").getAsInt(), v.get("servicos").getAsInt(), v.get("pista_em_cem").getAsInt()),
					new Oficio(q.get("toada").getAsInt(), q.get("emenda").getAsInt(), q.get("ligeiro").getAsInt(), q.get("acha").getAsInt(), q.get("obra_prima").getAsInt(), q.get("do_dia").getAsInt()),
					List.copyOf(niveis));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo base.json", e);
		}
	}

	private static Meta meta(JsonObject o) {
		final String conta = o.keySet().stream().filter(k -> !"ou".equals(k)).findFirst().orElseThrow();
		return new Meta(Conta.valueOf(conta.toUpperCase(Locale.ROOT)), o.get(conta).getAsInt(), o.has("ou") ? meta(o.getAsJsonObject("ou")) : null);
	}

	// ---------------------------------------------------------------- níveis

	public static int nivelMaximo() {
		return N.niveis().size();
	}

	/** O que o nível dá (1 = o do começo). */
	public static Nivel nivel(int qual) {
		return N.niveis().get(Math.clamp(qual, 1, nivelMaximo()) - 1);
	}

	/** Até onde a base alcança, em blocos para cada lado do poleiro. */
	public static int raio(int nivel) {
		return nivel(nivel).raio();
	}

	/** O que falta para o nível seguinte (vazio = já está no último). */
	public static List<Meta> metas(int nivel) {
		return nivel >= nivelMaximo() ? List.of() : nivel(nivel + 1).metas();
	}

	/** Quantas vagas a mais o nível abre no poleiro. */
	public static int vagas(int nivel) {
		return Math.clamp(nivel, 1, nivelMaximo()) - 1;
	}

	// ---------------------------------------------------------------- o que os postos dão

	/** Quantos ticks um galeto de ritmo 1 leva num serviço deste posto. */
	static int ticks(String posto) {
		return 20 * N.segundos().get(posto);
	}

	/** O minério que vem junto com esta pedra, ou null se não veio nenhum (quase sempre). */
	static @Nullable Item minerio(int nivelDoTalento, RandomSource sorte) {
		if (sorte.nextInt(100) >= N.minerioEmCem())
			return null;
		final List<String> podem = new ArrayList<>();
		for (int n = 1; n <= nivelDoTalento; n++)
			podem.addAll(N.minerios().getOrDefault(n, List.of()));
		return podem.isEmpty() ? null : item(podem.get(sorte.nextInt(podem.size())));
	}

	/** A tora da árvore que nasce desta muda (também das de outros mods, pelo nome), ou null se não é muda de árvore. */
	static @Nullable Item tora(Item muda) {
		final Identifier id = BuiltInRegistries.ITEM.getKey(muda);
		final String daqui = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? N.toras().get(id.getPath()) : null;
		final Identifier tora = daqui != null ? Identifier.withDefaultNamespace(daqui) : id.withPath(p -> p.replaceFirst("_sapling$", "_log"));
		return tora.equals(id) ? null : BuiltInRegistries.ITEM.getOptional(tora).orElse(null);
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
	}
}
