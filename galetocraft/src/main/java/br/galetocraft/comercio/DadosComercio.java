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
import java.util.TreeSet;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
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
 * @param dosPovos povo do mundo → as bancas que nas vilas dele têm outras coisas
 * @param pratos  povo do mundo → a comida que só se acha com ele
 */
public record DadosComercio(int boasVindas, int punhado, int compraPorDia, int historia, int historiasPorConversa, int noticia, int consertoPorQuarto,
		Map<Integer, Integer> porcoes, int daTerra, NavigableMap<Integer, Integer> fregues, int ofertaDoDia, int xepa, int xepaDas, int xepaAs, Set<String> comida,
		Map<String, Set<String>> terras, Map<Oficio, Banca> bancas, Map<String, Map<Oficio, Banca>> dosPovos, Map<String, Mercadoria> pratos) {
	/** Quantas coisas cabem na prateleira da tela. */
	static final int LUGARES = 8;
	/** Quantos pratos o viajante dá de cada vez pelo que ele pede. */
	private static final int PRATOS_NA_TROCA = 2;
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
		public static Lote ler(String texto) {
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
	 * @param peloPrato o que quem viaja pede por dois pratos da terra dele, conforme o dia
	 */
	public record Banca(int abre, int fecha, boolean conserta, boolean ouveHistorias, List<String> servicos, List<Mercadoria> sempre,
			Map<String, List<Mercadoria>> daRegiao, int gira, List<Mercadoria> giram, List<Mercadoria> compra, List<Troca> trocas, List<Troca> trocasQueGiram,
			List<Lote> peloPrato) {
		/** Está sempre aberto (quem vem de longe não tem porta). */
		public boolean semHora() {
			return fecha - abre >= 24000;
		}

		public boolean aberta(long hora) {
			return semHora() || (abre < fecha ? hora >= abre && hora < fecha : hora >= abre || hora < fecha);
		}

		/** A mesma banca, com outras coisas na prateleira. O que passa a estar sempre ali não gira mais. */
		private Banca com(List<Mercadoria> sempre, int gira, List<Troca> trocas) {
			final Set<String> fixas = sempre.stream().map(m -> m.oque().id()).collect(Collectors.toSet());
			return new Banca(abre, fecha, conserta, ouveHistorias, servicos, sempre, daRegiao, gira, gira == 0 ? List.of() : giram.stream().filter(m -> !fixas.contains(m.oque().id())).toList(),
					compra, trocas, gira == 0 ? List.of() : trocasQueGiram, peloPrato);
		}
	}

	/** O que as listas pedem e o jogo não tem. */
	private static final Set<String> FALTAM = new TreeSet<>();
	private static final DadosComercio D = ler();

	/** Na primeira vez lê tudo: os itens e os blocos do mod já têm de existir, ou ficam fora da prateleira. */
	public static DadosComercio get() {
		return D;
	}

	/** Só para as provas. */
	public static Set<String> testeFaltam() {
		return FALTAM;
	}

	/** O que este ofício vende e compra; null para quem só mora ali. */
	public Banca banca(Oficio o) {
		return bancas.get(o);
	}

	/**
	 * A banca desta pessoa neste lugar. Quem cozinha longe da terra dela traz o prato de lá no lugar de uma das coisas que giram, e quem
	 * viaja o dá em troca de outra coisa.
	 *
	 * @param terra de que povo é a loja: o da vila ou, na estrada, o de quem vende
	 * @param povo  de que povo é quem vende (vazio = a gente de sempre)
	 */
	public Banca banca(Oficio o, String terra, String povo) {
		final Banca b = dosPovos.getOrDefault(terra, Map.of()).getOrDefault(o, bancas.get(o));
		final Mercadoria prato = pratos.get(povo);
		if (b == null || prato == null)
			return b;
		if (!b.peloPrato().isEmpty())
			return b.com(b.sempre(), b.gira() - 1, junta(new Troca(new Lote(prato.oque().id(), PRATOS_NA_TROCA), b.peloPrato()), b.trocas()));
		return o == Oficio.QUITUTES && !povo.equals(terra) ? b.com(junta(prato, b.sempre()), b.gira() - 1, b.trocas()) : b;
	}

	private static <T> List<T> junta(T primeira, List<T> outras) {
		return Stream.concat(Stream.of(primeira), outras.stream()).toList();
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
			return ler(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), Povos.todos());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo comercio.json", e);
		}
	}

	static DadosComercio ler(JsonObject o, List<PovoDoMundo> povos) {
		final JsonObject descontos = o.getAsJsonObject("descontos"), xepa = o.getAsJsonObject("xepa");
		final Map<String, Set<String>> terras = new HashMap<>();
		o.getAsJsonObject("da_terra").entrySet().forEach(e -> terras.put(e.getKey(), nomes(textos(e.getValue().getAsJsonArray()))));
		final Map<Oficio, Banca> bancas = new EnumMap<>(Oficio.class);
		o.getAsJsonObject("oficios").entrySet().forEach(e -> {
			final Oficio oficio = Oficio.de(e.getKey());
			if (oficio == Oficio.MORADOR)
				throw new IllegalArgumentException("não existe o ofício \"" + e.getKey() + "\"");
			bancas.put(oficio, banca(e.getValue().getAsJsonObject()));
		});
		final Set<String> comida = nomes(textos(xepa.getAsJsonArray("comida")));
		final Map<String, Mercadoria> precos = new HashMap<>(), pratos = new HashMap<>();
		bancas.values().stream().flatMap(b -> Stream.concat(Stream.of(b.sempre(), b.giram()), b.daRegiao().values().stream())).flatMap(List::stream)
				.forEach(m -> precos.putIfAbsent(m.oque().id(), m));
		for (PovoDoMundo povo : povos) {
			final Mercadoria prato = new Mercadoria(conferir(Lote.ler("1 " + GaletocraftMod.id(povo.prato().id()))), o.get("prato_de_povo").getAsInt());
			pratos.put(povo.id(), prato);
			precos.put(prato.oque().id(), prato);
			comida.add(prato.oque().id());
		}
		final Map<String, Map<Oficio, Banca>> dosPovos = new HashMap<>();
		for (PovoDoMundo povo : povos)
			try {
				terras.put(povo.id(), nomes(povo.daTerra()));
				final Map<Oficio, Banca> dele = new EnumMap<>(Oficio.class);
				povo.bancas().forEach((oficio, sempre) -> {
					final Banca b = bancas.get(oficio);
					final List<Mercadoria> l = sempre.stream().flatMap(e -> aVenda(e, precos).stream()).toList();
					dele.put(oficio, b.com(l, Math.min(b.gira(), LUGARES - l.size()), b.trocas()));
				});
				dosPovos.put(povo.id(), dele);
			} catch (RuntimeException e) {
				GaletocraftMod.LOGGER.error("O que o povo \"{}\" vende está errado: as lojas dele ficam como as outras", povo.id(), e);
			}
		return new DadosComercio(o.get("boas_vindas").getAsInt(), o.get("punhado").getAsInt(), o.get("compra_por_dia").getAsInt(), o.get("historia").getAsInt(),
				o.get("historias_por_conversa").getAsInt(), o.get("noticia").getAsInt(), o.get("conserto_por_quarto").getAsInt(), numeros(o.getAsJsonObject("porcoes_por_dia")),
				descontos.get("da_terra").getAsInt(), numeros(descontos.getAsJsonObject("fregues")), descontos.get("oferta_do_dia").getAsInt(),
				descontos.get("xepa").getAsInt(), xepa.get("das").getAsInt(), xepa.get("as").getAsInt(), comida, terras, bancas, dosPovos, pratos);
	}

	/** Uma linha da banca de um povo: o nome de algo que outra banca já vende, pelo mesmo tanto e preço ("galetocraft:buuz"), ou {"8 bamboo": 10}, se é só dele. */
	private static List<Mercadoria> aVenda(JsonElement e, Map<String, Mercadoria> precos) {
		if (e.isJsonObject())
			return precos(e.getAsJsonObject());
		final Mercadoria m = precos.get(Identifier.parse(e.getAsString()).toString());
		if (m == null)
			throw new IllegalArgumentException("ninguém vende \"" + e.getAsString() + "\": falta o preço");
		return List.of(m);
	}

	private static Banca banca(JsonObject o) {
		final Map<String, List<Mercadoria>> daRegiao = new LinkedHashMap<>();
		if (o.has("da_regiao"))
			o.getAsJsonObject("da_regiao").entrySet().forEach(e -> daRegiao.put(e.getKey(), precos(e.getValue().getAsJsonObject())));
		final List<String> servicos = o.has("servicos") ? o.getAsJsonArray("servicos").asList().stream().map(JsonElement::getAsString).toList() : List.of();
		return new Banca(o.get("abre").getAsInt(), o.get("fecha").getAsInt(), sim(o, "conserta"), sim(o, "historias"), servicos, precos(o.getAsJsonObject("sempre")), daRegiao,
				o.has("gira") ? o.get("gira").getAsInt() : 2, precos(o.getAsJsonObject("giram")), precos(o.getAsJsonObject("compra")), trocas(o.getAsJsonObject("trocas")),
				trocas(o.getAsJsonObject("trocas_que_giram")), o.has("pelo_prato") ? lotes(o.getAsJsonArray("pelo_prato")) : List.of());
	}

	private static boolean sim(JsonObject o, String campo) {
		return o.has(campo) && o.get(campo).getAsBoolean();
	}

	private static NavigableMap<Integer, Integer> numeros(JsonObject o) {
		final NavigableMap<Integer, Integer> m = new TreeMap<>();
		o.entrySet().forEach(e -> m.put(Integer.parseInt(e.getKey()), e.getValue().getAsInt()));
		return m;
	}

	private static List<String> textos(JsonArray l) {
		return l.asList().stream().map(JsonElement::getAsString).toList();
	}

	private static Set<String> nomes(List<String> l) {
		final Set<String> s = new HashSet<>();
		l.forEach(e -> s.add(conferir(Lote.ler("1 " + e)).id()));
		return s;
	}

	private static List<Lote> lotes(JsonArray l) {
		return textos(l).stream().map(q -> conferir(Lote.ler(q))).toList();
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
					l.add(new Troca(da, lotes(e.getValue().getAsJsonArray())));
			});
		return List.copyOf(l);
	}

	/** Nome errado do Minecraft é erro de escrita. Item nosso que ainda não existe fica fora da prateleira, com um aviso. */
	private static Lote conferir(Lote l) {
		if (!l.existe()) {
			if (!l.id().startsWith(GaletocraftMod.MOD_ID + ":"))
				throw new IllegalArgumentException("não existe \"" + l.id() + "\"");
			FALTAM.add(l.id());
			GaletocraftMod.LOGGER.warn("comercio.json: {} ainda não existe e fica fora da prateleira", l.id());
		}
		return l;
	}
}
