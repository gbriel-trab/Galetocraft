package br.galetocraft.comercio;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.vila.Oficio;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O que cada ofício vende, compra e a que horas abre (galetocraft_dados/comercio.json). É lido na abertura do jogo: um nome de
 * item errado aparece ali, e não no meio da partida.
 *
 * @param porcoes quantas vezes por dia cada um compra a mesma coisa, pelo preço cheio
 * @param fregues dias diferentes de negócio → desconto
 * @param comida  o que entra na xepa
 * @param terras  estilo de vila → o que ela faz
 */
public record DadosComercio(int boasVindas, int punhado, int compraPorDia, int historia, int historiasPorConversa, int noticia, int consertoPorQuarto,
		Map<Integer, Integer> porcoes, int daTerra, NavigableMap<Integer, Integer> fregues, int ofertaDoDia, int xepa, int xepaDas, int xepaAs, Set<String> comida,
		Map<String, Set<String>> terras, Map<Oficio, Banca> bancas) {
	private static final String QUADRO = "quadro:";

	/**
	 * Um tanto de uma coisa.
	 *
	 * @param id "minecraft:torch", "#minecraft:small_flowers" (qualquer um da etiqueta), "quadro:galiformes" (o retrato de uma ala)
	 *           ou, nas prateleiras de quem não vende item, o nome do serviço
	 */
	public record Lote(String id, int quantos) {
		public static final Lote NADA = new Lote("", 0);
		static final StreamCodec<ByteBuf, Lote> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Lote::id, ByteBufCodecs.VAR_INT, Lote::quantos, Lote::new);

		/** "16 torch", "8 #small_flowers", "1 galetocraft:guizo" ou "1 quadro:galiformes". */
		static Lote ler(String texto) {
			final String[] p = texto.trim().split(" ");
			final int quantos = Integer.parseInt(p[0]);
			if (p.length != 2 || quantos < 1)
				throw new IllegalArgumentException("\"" + texto + "\" precisa ser a quantidade e o nome do item");
			final boolean etiqueta = p[1].startsWith("#");
			return new Lote(p[1].startsWith(QUADRO) ? p[1] : etiqueta ? "#" + Identifier.parse(p[1].substring(1)) : Identifier.parse(p[1]).toString(), quantos);
		}

		/** O item, ou AIR se ele não existe (ou se o lote não é de um item só). */
		public Item item() {
			return id.startsWith(QUADRO) ? Items.PAINTING : id.startsWith("#") || id.isEmpty() ? Items.AIR : BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		}

		private boolean existe() {
			if (id.startsWith(QUADRO))
				return QuadrosDasAlas.alas().stream().anyMatch(a -> id.equals(QUADRO + a.slug()));
			return id.startsWith("#") || BuiltInRegistries.ITEM.containsKey(Identifier.parse(id));
		}

		/** O que se entrega ou se mostra. De uma etiqueta não sai nada: ela só serve para comprar. */
		public ItemStack pilha(RegistryAccess registros) {
			final ItemStack p = id.startsWith(QUADRO) ? QuadrosDasAlas.item(registros, id.substring(QUADRO.length())).orElse(ItemStack.EMPTY) : new ItemStack(item());
			return p.isEmpty() ? p : p.copyWithCount(quantos);
		}

		/** Este item serve para completar o lote? */
		public boolean serve(ItemStack p) {
			return id.startsWith("#") ? p.is(TagKey.create(Registries.ITEM, Identifier.parse(id.substring(1)))) : !p.isEmpty() && p.is(item());
		}
	}

	/** Um lote e o preço dele: o cheio, no que se vende; o que se paga, no que se compra. */
	public record Mercadoria(Lote oque, int preco) {
		static final StreamCodec<ByteBuf, Mercadoria> CODEC = StreamCodec.composite(Lote.CODEC, Mercadoria::oque, ByteBufCodecs.VAR_INT, Mercadoria::preco,
				Mercadoria::new);
	}

	/** Uma coisa por outra. O que ele pede é um destes, conforme o dia. */
	public record Troca(Lote da, List<Lote> quer) {}

	/**
	 * Um ofício.
	 *
	 * @param abre  e {@code fecha}: ticks do dia; quem fecha antes de abrir atravessa a meia-noite
	 * @param gira  quantas coisas de {@code giram} (ou de {@code trocasQueGiram}) aparecem por dia
	 */
	public record Banca(int abre, int fecha, boolean conserta, boolean ouveHistorias, List<String> servicos, List<Mercadoria> sempre,
			Map<String, List<Mercadoria>> daRegiao, int gira, List<Mercadoria> giram, List<Mercadoria> compra, List<Troca> trocas, List<Troca> trocasQueGiram) {
		/** Está sempre aberto (quem vem de longe não tem porta). */
		public boolean semHora() {
			return fecha - abre >= 24000;
		}

		public boolean aberta(long hora) {
			return semHora() || (abre < fecha ? hora >= abre && hora < fecha : hora >= abre || hora < fecha);
		}
	}

	private static final DadosComercio D = ler();

	public static DadosComercio get() {
		return D;
	}

	/** O que este ofício vende e compra; null para quem só mora ali. */
	public Banca banca(Oficio o) {
		return bancas.get(o);
	}

	/** Quantas vezes por dia cada um compra uma coisa deste preço. */
	public int porcoes(int preco) {
		return porcoes.getOrDefault(preco, 1);
	}

	/** O desconto de quem já fez negócio ali em tantos dias. */
	public int doFregues(int dias) {
		final Map.Entry<Integer, Integer> e = fregues.floorEntry(dias);
		return e == null ? 0 : e.getValue();
	}

	/** Quanto a Ferraria cobra por esta ferramenta: por quarto de desgaste, começado ou inteiro. 0 = não há o que consertar. */
	public int conserto(ItemStack pilha) {
		return pilha.isDamaged() ? Math.ceilDiv(pilha.getDamageValue() * 4, pilha.getMaxDamage()) * consertoPorQuarto : 0;
	}

	private static DadosComercio ler() {
		try (InputStream in = DadosComercio.class.getResourceAsStream("/galetocraft_dados/comercio.json")) {
			return ler(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo comercio.json", e);
		}
	}

	private static DadosComercio ler(JsonObject o) {
		final JsonObject descontos = o.getAsJsonObject("descontos"), xepa = o.getAsJsonObject("xepa");
		final Map<String, Set<String>> terras = new HashMap<>();
		o.getAsJsonObject("da_terra").entrySet().forEach(e -> terras.put(e.getKey(), nomes(e.getValue().getAsJsonArray())));
		final Map<Oficio, Banca> bancas = new EnumMap<>(Oficio.class);
		o.getAsJsonObject("oficios").entrySet().forEach(e -> {
			final Oficio oficio = Oficio.de(e.getKey());
			if (oficio == Oficio.MORADOR)
				throw new IllegalArgumentException("não existe o ofício \"" + e.getKey() + "\"");
			bancas.put(oficio, banca(e.getValue().getAsJsonObject()));
		});
		return new DadosComercio(o.get("boas_vindas").getAsInt(), o.get("punhado").getAsInt(), o.get("compra_por_dia").getAsInt(), o.get("historia").getAsInt(),
				o.get("historias_por_conversa").getAsInt(), o.get("noticia").getAsInt(), o.get("conserto_por_quarto").getAsInt(), numeros(o.getAsJsonObject("porcoes_por_dia")),
				descontos.get("da_terra").getAsInt(), numeros(descontos.getAsJsonObject("fregues")), descontos.get("oferta_do_dia").getAsInt(),
				descontos.get("xepa").getAsInt(), xepa.get("das").getAsInt(), xepa.get("as").getAsInt(), nomes(xepa.getAsJsonArray("comida")), terras, bancas);
	}

	private static Banca banca(JsonObject o) {
		final Map<String, List<Mercadoria>> daRegiao = new LinkedHashMap<>();
		if (o.has("da_regiao"))
			o.getAsJsonObject("da_regiao").entrySet().forEach(e -> daRegiao.put(e.getKey(), precos(e.getValue().getAsJsonObject())));
		final List<String> servicos = o.has("servicos") ? o.getAsJsonArray("servicos").asList().stream().map(JsonElement::getAsString).toList() : List.of();
		return new Banca(o.get("abre").getAsInt(), o.get("fecha").getAsInt(), sim(o, "conserta"), sim(o, "historias"), servicos, precos(o.getAsJsonObject("sempre")), daRegiao,
				o.has("gira") ? o.get("gira").getAsInt() : 2, precos(o.getAsJsonObject("giram")), precos(o.getAsJsonObject("compra")), trocas(o.getAsJsonObject("trocas")),
				trocas(o.getAsJsonObject("trocas_que_giram")));
	}

	private static boolean sim(JsonObject o, String campo) {
		return o.has(campo) && o.get(campo).getAsBoolean();
	}

	private static NavigableMap<Integer, Integer> numeros(JsonObject o) {
		final NavigableMap<Integer, Integer> m = new TreeMap<>();
		o.entrySet().forEach(e -> m.put(Integer.parseInt(e.getKey()), e.getValue().getAsInt()));
		return m;
	}

	private static Set<String> nomes(JsonArray l) {
		final Set<String> s = new HashSet<>();
		l.forEach(e -> s.add(conferir(Lote.ler("1 " + e.getAsString())).id()));
		return s;
	}

	private static List<Mercadoria> precos(JsonObject o) {
		final List<Mercadoria> l = new ArrayList<>();
		if (o != null)
			o.entrySet().forEach(e -> {
				final Lote lote = conferir(Lote.ler(e.getKey()));
				if (lote.existe())
					l.add(new Mercadoria(lote, e.getValue().getAsInt()));
			});
		return List.copyOf(l);
	}

	private static List<Troca> trocas(JsonObject o) {
		final List<Troca> l = new ArrayList<>();
		if (o != null)
			o.entrySet().forEach(e -> {
				final Lote da = conferir(Lote.ler(e.getKey()));
				if (da.existe())
					l.add(new Troca(da, e.getValue().getAsJsonArray().asList().stream().map(q -> conferir(Lote.ler(q.getAsString()))).toList()));
			});
		return List.copyOf(l);
	}

	/** Nome errado do Minecraft é erro de escrita. Item nosso que ainda não existe fica fora da prateleira, com um aviso. */
	private static Lote conferir(Lote l) {
		if (!l.existe()) {
			if (!l.id().startsWith(GaletocraftMod.MOD_ID + ":"))
				throw new IllegalArgumentException("não existe \"" + l.id() + "\"");
			GaletocraftMod.LOGGER.warn("comercio.json: {} ainda não existe e fica fora da prateleira", l.id());
		}
		return l;
	}
}
