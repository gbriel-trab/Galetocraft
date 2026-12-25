package br.galetocraft.comercio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.comercio.Loja.Motivo;
import br.galetocraft.comercio.Prateleira.Preco;
import br.galetocraft.comercio.Prateleira.Vaga;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.PovosDeMentira;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** As regras das lojas: preço, desconto, hora, estoque do dia, o que não se vende e o que cada pessoa diz. */
class ComercioTest {
	private static final DadosComercio D = DadosComercio.get();
	private static final PovoDoMundo POVO = PovosDeMentira.povos(1).getFirst();
	/** O comércio como ele fica com o {@link PovosDeMentira povo de mentira}: as regras dos povos valem mesmo sem haver um de verdade. */
	private static final DadosComercio MENTIRA = comUmPovoDeMentira();

	private static DadosComercio comUmPovoDeMentira() {
		try (Reader r = new InputStreamReader(ComercioTest.class.getResourceAsStream("/galetocraft_dados/comercio.json"), StandardCharsets.UTF_8)) {
			return DadosComercio.ler(JsonParser.parseReader(r).getAsJsonObject(), List.of(POVO));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * Uma loja.
	 *
	 * @param terra de quem é a terra em volta: um dos seis estilos, um povo do mundo ou "" (na estrada)
	 * @param povo  de onde é quem vende; "" = a gente de sempre
	 */
	record Uma(Oficio oficio, String terra, String povo, Banca banca) {
		@Override
		public String toString() {
			return oficio.id() + (terra.isEmpty() ? "" : " em " + terra) + (povo.isEmpty() ? "" : " com alguém de " + povo);
		}
	}

	/** Todas as lojas diferentes que pode haver no mundo. */
	static final List<Uma> LOJAS = lojas(D);
	/** E também as do povo de mentira. */
	static final List<Uma> TODAS = Stream.concat(LOJAS.stream(), lojas(MENTIRA).stream()).toList();

	private static List<Uma> lojas(DadosComercio d) {
		final Map<Banca, Uma> l = new LinkedHashMap<>();
		for (Oficio o : d.bancas().keySet())
			for (String terra : com("", d.terras().keySet()))
				for (String povo : com("", d.pratos().keySet()))
					if (o != Oficio.QUITUTES || !d.pratos().containsKey(terra) || terra.equals(povo)) // na terra de um povo, quem cozinha é sempre dele
						l.putIfAbsent(d.banca(o, terra, povo), new Uma(o, terra, povo, d.banca(o, terra, povo)));
		return List.copyOf(l.values());
	}

	private static List<String> com(String um, Set<String> outros) {
		return Stream.concat(Stream.of(um), outros.stream().sorted()).toList();
	}

	static Stream<Mercadoria> vende(Banca b) {
		return Stream.of(b.sempre().stream(), b.giram().stream(), b.daRegiao().values().stream().flatMap(List::stream)).flatMap(s -> s);
	}

	private static Mercadoria uma(String id, int preco) {
		return new Mercadoria(new Lote(id, 1), preco);
	}

	// ---------------------------------------------------------------- o que se vende

	@Test
	void todoOficioTemBancaMenosOMorador() {
		for (Oficio o : Oficio.values())
			assertEquals(o != Oficio.MORADOR, D.banca(o) != null, o.id());
	}

	@Test
	void precoSoEmCincoDegraus() {
		TODAS.forEach(l -> vende(l.banca()).forEach(m -> assertTrue(Set.of(10, 20, 50, 100, 200).contains(m.preco()), l + ": " + m)));
	}

	@Test
	void osPrecosDoCombinado() {
		final Map<String, Integer> preco = new HashMap<>();
		final Map<String, Mercadoria> como = new HashMap<>();
		TODAS.forEach(l -> vende(l.banca()).forEach(m -> {
			preco.put(m.oque().id(), m.preco());
			assertEquals(m, como.computeIfAbsent(m.oque().id(), k -> m), "a mesma coisa sai pelo mesmo tanto e preço em toda loja");
		}));
		for (String comida : List.of("broa_de_fuba", "caldo_de_cana", "cha_de_boldo", "quirera"))
			assertEquals(20, preco.get("galetocraft:" + comida), comida);
		for (String marmita : List.of("angu_reforcado", "pimenta_malagueta", "rapadura"))
			assertEquals(50, preco.get("galetocraft:" + marmita), marmita);
		for (String deGente : List.of("tapioca", "pao_de_queijo", "cuscuz", "coxinha_de_jaca", "abara", "cocada", "prato_de_mentira"))
			assertEquals(10, preco.get("galetocraft:" + deGente), deGente);
		for (String adereco : List.of("guizo", "matraca", "lenco_no_pescoco", "chapeu_de_palha", "botina", "laco_do_ninho"))
			assertTrue(Set.of(50, 100).contains(preco.get("galetocraft:" + adereco)), adereco);
		for (String pena : List.of("molhada", "vento", "chumbo", "pintada", "toca", "sereno"))
			assertEquals(50, preco.get("galetocraft:pena_" + pena), pena);
		assertEquals(100, preco.get("galetocraft:pena_cafune"));
	}

	/** Diamante, esmeralda, ovo de galeto e companhia não saem de banca nenhuma, nem na troca. */
	@Test
	void ninguemVendeOQueNaoSeVende() {
		final Pattern nao = Pattern.compile("minecraft:(diamond.*|emerald.*|netherite.*|ancient_debris|elytra|totem_of_undying|(enchanted_)?golden_apple|nether_star|.*egg|"
				+ "blaze_.*|ender_(pearl|eye)|dragon_.*|beacon|end_crystal)|galetocraft:(pena_captura|pena_mestra|.*_spawn_egg|graos)");
		final List<String> achou = new ArrayList<>();
		TODAS.forEach(l -> Stream.concat(vende(l.banca()).map(Mercadoria::oque), Stream.concat(l.banca().trocas().stream(), l.banca().trocasQueGiram().stream()).map(DadosComercio.Troca::da))
				.filter(x -> nao.matcher(x.id()).matches()).forEach(x -> achou.add(l + ": " + x.id())));
		assertEquals(List.of(), achou);
	}

	/** O que o mundo sem bichos perdeu tem de voltar por alguma banca. */
	@Test
	void oQueOsBichosDavamVoltaPelasBancas() {
		final Set<String> tem = new HashSet<>();
		D.bancas().values().forEach(b -> {
			vende(b).forEach(m -> tem.add(m.oque().id()));
			Stream.concat(b.trocas().stream(), b.trocasQueGiram().stream()).forEach(t -> tem.add(t.da().id()));
		});
		for (String i : List.of("white_wool", "leather", "feather", "string", "honey_bottle", "honeycomb", "milk_bucket", "black_dye", "ink_sac", "glow_ink_sac", "bone",
				"bone_meal", "slime_ball", "gunpowder", "lead", "name_tag", "cobweb", "carrot", "potato", "beetroot_seeds", "bell", "sponge", "rabbit_foot",
				"shulker_shell", "turtle_scute", "ochre_froglight", "verdant_froglight", "pearlescent_froglight", "torchflower_seeds", "pitcher_pod", "globe_banner_pattern",
				"flow_banner_pattern", "experience_bottle", "chainmail_helmet", "chainmail_boots"))
			assertTrue(tem.contains("minecraft:" + i), i);
	}

	@Test
	void nadaApareceDuasVezesNaMesmaPrateleira() {
		TODAS.forEach(l -> {
			final Set<String> ids = new HashSet<>();
			Stream.of(l.banca().sempre(), l.banca().giram(), l.banca().daRegiao().getOrDefault(l.terra(), List.of())).flatMap(List::stream)
					.forEach(m -> assertTrue(ids.add(m.oque().id()), l + ": " + m.oque().id()));
		});
	}

	// ---------------------------------------------------------------- desconto

	@Test
	void descontoNaoSomaEValeOMaior() {
		final Mercadoria guizo = uma("galetocraft:guizo", 100), broa = uma("galetocraft:broa_de_fuba", 20);
		assertEquals(new Preco(100, Motivo.NENHUM), Prateleira.preco(D, guizo, "praia", 0, false, true, 3000));
		assertEquals(new Preco(80, Motivo.TERRA), Prateleira.preco(D, guizo, "serra", 0, false, true, 3000));
		assertEquals(new Preco(100, Motivo.NENHUM), Prateleira.preco(D, guizo, "", 2, false, true, 3000), "dois dias ainda não fazem um freguês");
		assertEquals(new Preco(90, Motivo.FREGUES), Prateleira.preco(D, guizo, "", 3, false, true, 3000));
		assertEquals(new Preco(80, Motivo.TERRA), Prateleira.preco(D, guizo, "serra", 9, false, true, 3000), "10% de freguês não ganha dos 20% da terra");
		assertEquals(new Preco(80, Motivo.FREGUES), Prateleira.preco(D, guizo, "", 10, false, true, 3000));
		assertEquals(new Preco(70, Motivo.OFERTA), Prateleira.preco(D, guizo, "serra", 10, true, true, 3000));
		assertEquals(new Preco(10, Motivo.XEPA), Prateleira.preco(D, broa, "fazenda", 10, true, true, 9000));
		assertEquals(new Preco(14, Motivo.OFERTA), Prateleira.preco(D, broa, "", 0, true, true, 8999), "a xepa só começa às 15h");
		assertEquals(new Preco(20, Motivo.NENHUM), Prateleira.preco(D, broa, "", 0, false, true, 11000), "e acaba às 17h");
		assertEquals(new Preco(100, Motivo.NENHUM), Prateleira.preco(D, guizo, "", 0, false, true, 10000), "guizo não é comida");
	}

	/** De noite não há oferta nem xepa, mas o freguês e a terra continuam valendo: nunca sai mais caro que o preço de sempre. */
	/** Troca custa zero: a tela divide pelo preço cheio para escrever o desconto, e o jogo fechava com erro para o freguês do mascate. */
	@Test
	void soTemDescontoOQueCustaGraos() {
		TODAS.forEach(l -> {
			for (int dia = 0; dia < 30; dia++)
				for (Prateleira.Vaga v : Prateleira.montar(l.banca(), "", 1, dia))
					for (int dias = 0; dias <= 30; dias++) {
						final Preco p = Prateleira.preco(D, v.oque(), "", dias, v.oferta(), true, 9500);
						assertTrue(p.motivo() == Motivo.NENHUM ? p.graos() == v.oque().preco() : p.graos() < v.oque().preco(), l + ", " + dias + " dias de freguês, " + v.oque() + ": " + p);
					}
		});
	}

	@Test
	void pelaJanelaOPrecoEODeSempre() {
		final Mercadoria broa = uma("galetocraft:broa_de_fuba", 20);
		assertEquals(new Preco(20, Motivo.NENHUM), Prateleira.preco(D, broa, "", 0, true, false, 10000));
		assertEquals(new Preco(16, Motivo.TERRA), Prateleira.preco(D, broa, "fazenda", 0, true, false, 20000));
	}

	@Test
	void oQueADaTerraDizSeVendeAli() {
		for (DadosComercio d : List.of(D, MENTIRA))
			d.terras().forEach((terra, l) -> {
				final Set<String> vendidas = new HashSet<>();
				for (Oficio o : Oficio.DE_BANCA) {
					final Banca b = d.banca(o, terra, d.pratos().containsKey(terra) ? terra : "");
					Stream.of(b.sempre(), b.giram(), b.daRegiao().getOrDefault(terra, List.of())).flatMap(List::stream).forEach(m -> vendidas.add(m.oque().id()));
				}
				l.forEach(id -> assertTrue(vendidas.contains(id), "em " + terra + " ninguém vende " + id));
			});
		final Set<String> todas = new HashSet<>(Set.of("sertao", "serra", "fazenda", "rio", "colonia", "praia"));
		Povos.todos().forEach(p -> todas.add(p.id()));
		assertEquals(todas, D.terras().keySet());
	}

	// ---------------------------------------------------------------- hora

	@Test
	void aHoraDeAbrirEFechar() {
		assertTrue(D.banca(Oficio.BODEGA).aberta(1000));
		assertFalse(D.banca(Oficio.BODEGA).aberta(999));
		assertFalse(D.banca(Oficio.BODEGA).aberta(14000));
		assertTrue(D.banca(Oficio.QUITUTES).aberta(23500), "quem faz pão acorda antes do sol");
		assertTrue(D.banca(Oficio.QUITUTES).aberta(0));
		assertFalse(D.banca(Oficio.QUITUTES).aberta(23499));
		assertTrue(D.banca(Oficio.BOTEQUIM).aberta(19999));
		assertFalse(D.banca(Oficio.BOTEQUIM).aberta(20000));
		assertTrue(D.banca(Oficio.MASCATE).aberta(18000), "quem vem da estrada não tem porta");
	}

	/** O preço da comida cai pela metade com a loja aberta: xepa em loja fechada ninguém veria. */
	@Test
	void naXepaQuemVendeComidaEstaAberto() {
		TODAS.forEach(l -> {
			if (vende(l.banca()).anyMatch(m -> MENTIRA.comida().contains(m.oque().id()) || D.comida().contains(m.oque().id())) && l.oficio() != Oficio.BOTEQUIM)
				assertTrue(l.banca().aberta(D.xepaDas()) && l.banca().aberta(D.xepaAs() - 1), l.toString());
		});
	}

	// ---------------------------------------------------------------- estoque do dia

	private static List<String> ids(List<Vaga> l) {
		return l.stream().map(v -> v.oque().oque().id()).toList();
	}

	/** Em cem lojas sorteadas, tudo o que gira volta em até cinco dias. */
	@Test
	void oQueGiraVoltaEmCincoDias() {
		TODAS.forEach(l -> {
			final Banca b = l.banca();
			final List<String> giram = Stream.concat(b.giram().stream().map(Mercadoria::oque), b.trocasQueGiram().stream().map(DadosComercio.Troca::da)).map(Lote::id).toList();
			assertTrue(giram.size() <= Prateleira.DIAS * b.gira(), l + ": " + giram.size() + " coisas não voltam em " + Prateleira.DIAS + " dias");
			for (int loja = 0; loja < 100; loja++) {
				final long semente = Prateleira.semente(loja * 7717L, loja + ",0:" + l.oficio().id());
				for (long dia = 3; dia < 40; dia += 9) {
					final Set<String> vistos = new TreeSet<>();
					for (int i = 0; i < Prateleira.DIAS; i++)
						vistos.addAll(ids(Prateleira.montar(b, "", semente, dia + i)));
					assertTrue(vistos.containsAll(giram), l + ", loja " + loja);
				}
			}
		});
	}

	/** A lousa diz "Só hoje! Amanhã muda.": o que ela aponta não pode estar na prateleira de novo no dia seguinte. */
	@Test
	void oQueESoDeHojeNaoEstaLaAmanha() {
		TODAS.forEach(l -> {
			for (int loja = 0; loja < 20; loja++) {
				final long semente = Prateleira.semente(loja * 7717L, loja + ",0:" + l.oficio().id());
				for (long dia = 0; dia < 40; dia++) {
					final List<String> amanha = ids(Prateleira.montar(l.banca(), "", semente, dia + 1));
					for (Vaga v : Prateleira.montar(l.banca(), "", semente, dia))
						assertTrue(!v.hoje() || !amanha.contains(v.oque().oque().id()), l + ", dia " + dia + ": " + v.oque().oque().id());
				}
			}
		});
	}

	@Test
	void aPrateleiraTemOTamanhoCertoEEIgualParaTodos() {
		final Set<List<String>> diferentes = new HashSet<>();
		TODAS.forEach(l -> {
			final Banca b = l.banca();
			for (long dia = 1; dia < 30; dia++) {
				final long semente = Prateleira.semente(99, "10,20:" + l.oficio().id());
				final List<Vaga> hoje = Prateleira.montar(b, "", semente, dia);
				assertEquals(hoje, Prateleira.montar(b, "", semente, dia), "o mesmo dia dá a mesma prateleira");
				assertEquals(b.sempre().size() + b.trocas().size() + Math.min(b.gira(), b.giram().size() + b.trocasQueGiram().size()), hoje.size(), l.toString());
				assertEquals(b.sempre().isEmpty() ? 0 : 1, hoje.stream().filter(Vaga::oferta).count(), l + ": uma oferta por dia");
				if (l.oficio() == Oficio.BODEGA && l.terra().isEmpty())
					diferentes.add(ids(hoje));
			}
			for (String estilo : l.terra().isEmpty() ? D.terras().keySet() : Set.of(l.terra()))
				assertTrue(Prateleira.montar(b, estilo, 5, 1).size() <= DadosComercio.LUGARES, l + ", em " + estilo + ": a prateleira da tela tem oito vagas");
		});
		assertTrue(diferentes.size() >= Prateleira.DIAS, "a prateleira muda com o dia");
		final Banca b = D.banca(Oficio.BODEGA);
		assertNotEquals(IntStream.range(0, 9).mapToObj(i -> ids(Prateleira.montar(b, "", Prateleira.semente(1, "0,0:bodega"), i))).toList(),
				IntStream.range(0, 9).mapToObj(i -> ids(Prateleira.montar(b, "", Prateleira.semente(1, "900,0:bodega"), i))).toList(), "cada vila tem a sua fila");
	}

	@Test
	void aPenaDaAguaSoSeVendePertoDaAgua() {
		final Banca b = D.banca(Oficio.BODEGA);
		for (String estilo : List.of("sertao", "serra", "fazenda", "rio", "colonia", "praia"))
			assertEquals(Set.of("praia", "rio").contains(estilo), ids(Prateleira.montar(b, estilo, 5, 1)).containsAll(List.of("galetocraft:pena_molhada", "galetocraft:pena_vento")),
					estilo);
	}

	/** Três são as penas dele. A quarta gira, ou é o prato da terra dele. */
	@Test
	void mascateERegataoFazemQuatroTrocas() {
		for (Uma u : TODAS)
			if (u.oficio() == Oficio.MASCATE || u.oficio() == Oficio.REGATAO)
				for (long dia = 0; dia < 20; dia++) {
					final List<Vaga> l = Prateleira.montar(u.banca(), "", 5, dia);
					assertEquals(4, l.size(), u.toString());
					assertTrue(l.stream().allMatch(v -> v.quer().quantos() > 0 && v.oque().preco() == 0), "aqui não entra Grão");
					assertTrue(ids(l).containsAll(List.of("galetocraft:pena_teimosa", "galetocraft:pena_figurinha", "galetocraft:pena_primeira")), u.toString());
					assertEquals(!u.povo().isEmpty(), l.stream().anyMatch(v -> v.oque().oque().item().components().has(DataComponents.FOOD)), u + ": traz o prato da terra dele");
				}
	}

	/** O prato de um povo está nas vilas dele, com quem cozinha longe de lá e com quem veio de lá pela estrada. E em mais lugar nenhum. */
	@Test
	void oPratoVemComOPovoDele() {
		final Set<String> onde = new TreeSet<>();
		for (Uma u : lojas(MENTIRA))
			if (Stream.concat(vende(u.banca()).map(Mercadoria::oque), u.banca().trocas().stream().map(DadosComercio.Troca::da)).anyMatch(l -> l.id().equals("galetocraft:prato_de_mentira")))
				onde.add(u.toString());
		final String dele = POVO.id();
		assertEquals(new TreeSet<>(Set.of("quitutes com alguém de " + dele, "quitutes em " + dele + " com alguém de " + dele, "botequim em " + dele, "mascate com alguém de " + dele,
				"regatao com alguém de " + dele)), onde);
		assertEquals(new Preco(8, Motivo.TERRA), Prateleira.preco(MENTIRA, MENTIRA.pratos().get(dele), dele, 0, false, true, 3000), "na terra dele sai mais barato");
		assertEquals(new Preco(5, Motivo.XEPA), Prateleira.preco(MENTIRA, MENTIRA.pratos().get(dele), "praia", 0, false, true, 9500), "é comida: entra na xepa");
	}

	/** O que o arquivo de um povo diz de uma banca é o que ela tem sempre; o que ele não diz fica como nas outras. */
	@Test
	void aBancaDeUmPovoEADoArquivoDele() {
		assertEquals(List.of("galetocraft:quirera", "galetocraft:racao_de_treino", "minecraft:hay_block", "galetocraft:broa_de_fuba", "galetocraft:rapadura", "minecraft:bamboo"), MENTIRA.banca(Oficio.RACAO, POVO.id(), "").sempre().stream().map(m -> m.oque().id()).toList());
		assertEquals(new Mercadoria(new Lote("minecraft:bamboo", 8), 10), MENTIRA.banca(Oficio.RACAO, POVO.id(), "").sempre().getLast(), "só ele vende: o preço está no arquivo dele");
		assertEquals(D.banca(Oficio.OLARIA), MENTIRA.banca(Oficio.OLARIA, POVO.id(), POVO.id()));
		assertEquals(D.banca(Oficio.RACAO), MENTIRA.banca(Oficio.RACAO, "praia", POVO.id()), "longe da terra dele, quem vende ração vende a mesma de todos");
	}

	/** Come-se até de barriga cheia, e o efeito é o do arquivo, sem fumaça em volta. */
	@Test
	void oPratoFazOQueOArquivoDiz() {
		final Item prato = BuiltInRegistries.ITEM.getValue(Identifier.parse("galetocraft:prato_de_mentira"));
		final FoodProperties comida = prato.components().get(DataComponents.FOOD);
		assertEquals(POVO.prato().fome(), comida.nutrition());
		assertTrue(comida.canAlwaysEat());
		final List<MobEffectInstance> efeitos = ((ApplyStatusEffectsConsumeEffect) prato.components().get(DataComponents.CONSUMABLE).onConsumeEffects().getFirst()).effects();
		assertEquals(List.of(new MobEffectInstance(MobEffects.RESISTANCE, POVO.prato().segundos() * 20, 0, false, false, true)), efeitos);
	}

	// ---------------------------------------------------------------- conserto

	@Test
	void consertoCobraPorQuartoDeDesgaste() {
		final ItemStack picareta = new ItemStack(Items.IRON_PICKAXE); // 250 usos
		assertEquals(0, D.conserto(picareta), "nova não paga");
		for (int[] caso : new int[][] { { 1, 10 }, { 62, 10 }, { 63, 20 }, { 125, 20 }, { 126, 30 }, { 249, 40 } }) {
			picareta.setDamageValue(caso[0]);
			assertEquals(caso[1], D.conserto(picareta), caso[0] + " de desgaste");
		}
		assertEquals(0, D.conserto(new ItemStack(Items.BREAD)));
	}

	/** Quem compra precisa saber o que leva: tudo o que é nosso e está à venda diz para que serve, nas duas línguas, na dica do item. */
	@Test
	void tudoOQueENossoDizParaQueServe() {
		final Set<String> nossos = new TreeSet<>();
		LOJAS.stream().map(Uma::banca).forEach(b -> Stream.of(vende(b).map(Mercadoria::oque), b.trocas().stream().map(DadosComercio.Troca::da), b.trocasQueGiram().stream().map(DadosComercio.Troca::da))
				.flatMap(l -> l).map(Lote::id).filter(id -> id.startsWith("galetocraft:")).forEach(nossos::add));
		assertTrue(nossos.size() > 25, "achou só " + nossos);
		final List<String> calados = new ArrayList<>();
		for (String id : nossos) {
			// os blocos não são registrados aqui: a linha deles sai sempre, de ModBlocos, e só falta ela estar escrita
			final Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null);
			final String dica = (item == null ? "block." + id.replace(':', '.') : item.getDescriptionId()) + ".dica";
			final boolean aparece = item == null || new ItemStack(item).getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL).stream()
					.anyMatch(l -> l.getContents() instanceof TranslatableContents t && t.getKey().equals(dica));
			if (!aparece || Stream.of(Lingua.values()).anyMatch(l -> l.textos().getOrDefault(dica, "").isBlank()))
				calados.add(id);
		}
		assertEquals(List.of(), calados, "ninguém sabe para que serve");
	}

	/** O quanto a comida de gente enche está escrito nela, e é o que ela enche mesmo. */
	@Test
	void aComidaDeGenteEncheOQueDiz() {
		for (Item comida : List.of(ModItens.TAPIOCA, ModItens.PAO_DE_QUEIJO, ModItens.CUSCUZ, ModItens.COXINHA_DE_JACA, ModItens.ABARA, ModItens.COCADA)) {
			final String quanto = comida.components().get(DataComponents.FOOD).nutrition() * 100 / FoodConstants.MAX_FOOD + "%%";
			for (Lingua l : Lingua.values())
				assertTrue(l.textos().getOrDefault(comida.getDescriptionId() + ".dica", "").contains(" " + quanto), comida + ", " + l + ": " + quanto);
		}
	}

	// ---------------------------------------------------------------- a mochila

	/** Uma mochila com as 36 vagas cheias de terra, menos a primeira. */
	private static Inventory cheiaMenosUma(ItemStack primeira) {
		final Inventory m = new Inventory(null, new EntityEquipment());
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++)
			m.setItem(i, i == 0 ? primeira : new ItemStack(Items.DIRT, 64));
		return m;
	}

	/** Numa troca, o que o jogador entrega abre lugar para o que ele leva. */
	@Test
	void naTrocaOQueSaiAbreLugarParaOQueEntra() {
		final Lote trigo = new Lote("minecraft:wheat", 64);
		final ItemStack pena = new ItemStack(ModItens.GUIZO);
		assertTrue(Mochila.cabe(cheiaMenosUma(ItemStack.EMPTY), pena, Lote.NADA), "com uma vaga livre");
		assertFalse(Mochila.cabe(cheiaMenosUma(new ItemStack(Items.WHEAT, 64)), pena, Lote.NADA), "na compra nada sai: não cabe");
		assertTrue(Mochila.cabe(cheiaMenosUma(new ItemStack(Items.WHEAT, 64)), pena, trigo), "o trigo sai inteiro e deixa a vaga");
		assertFalse(Mochila.cabe(cheiaMenosUma(new ItemStack(Items.WHEAT, 64)), pena, new Lote("minecraft:wheat", 63)), "sobrou um trigo: a vaga continua ocupada");
		final Inventory duas = cheiaMenosUma(new ItemStack(Items.WHEAT, 40));
		duas.setItem(9, new ItemStack(Items.WHEAT, 40));
		assertTrue(Mochila.cabe(duas, pena, trigo), "a primeira pilha sai inteira, da segunda sobra");
		assertTrue(Mochila.cabe(cheiaMenosUma(new ItemStack(ModItens.GRAOS, 63)), new ItemStack(ModItens.GRAOS), Lote.NADA), "ainda cabe um numa pilha igual");
	}

	// ---------------------------------------------------------------- textos

	private static boolean tem(String chave) {
		return Lingua.PT.textos().containsKey("galetocraft." + chave) && Lingua.EN.textos().containsKey("galetocraft." + chave);
	}

	@Test
	void cadaOficioTemOQueDizer() {
		for (Oficio o : Oficio.values()) {
			assertTrue(Falas.quantas("comercio.fala.oficio." + o.id() + ".") >= 6, o.id());
			final Banca b = D.banca(o);
			if (b == null)
				continue;
			assertTrue(tem("comercio.estreia." + o.id()), "estreia: " + o.id());
			assertTrue(b.semHora() || tem("comercio.fechada." + o.id()), "fechada: " + o.id());
			assertTrue(b.semHora() || tem("comercio.hora." + b.abre()) && tem("comercio.hora." + b.fecha()), "hora: " + o.id());
			if (!b.sempre().isEmpty() || !b.trocas().isEmpty())
				assertTrue(Falas.quantas("comercio.obrigado." + o.id() + ".") >= 2, "obrigado: " + o.id());
		}
		for (String estilo : D.terras().keySet())
			assertTrue(Falas.quantas("comercio.fala.terra." + estilo + ".") >= 4, estilo);
	}

	/** Cada morador tem o que contar da própria vida, e ninguém conta a história do outro. */
	@Test
	void cadaMoradorTemASuaProsa() {
		final Set<String> ditas = new HashSet<>();
		for (int corpo = 0; corpo < Oficio.MORADOR.corpos; corpo++) {
			final String chave = "comercio.fala.gente.morador." + corpo + ".";
			assertTrue(Falas.quantas(chave) >= 3, chave);
			for (int i = 1; i <= Falas.quantas(chave); i++)
				for (Lingua l : Lingua.values())
					assertTrue(ditas.add(l.textos().get("galetocraft." + chave + i)), chave + i);
		}
		assertEquals(0, Falas.quantas("comercio.fala.gente.morador." + Oficio.MORADOR.corpos + "."), "prosa de quem não existe");
	}

	/** As frases são contadas de 1 em diante: um número pulado calaria as seguintes. */
	@Test
	void asFrasesNumeradasNaoPulamNumero() {
		final Pattern numerada = Pattern.compile("galetocraft\\.(comercio\\..*\\.)(\\d+)");
		Lingua.PT.textos().keySet().stream().map(numerada::matcher).filter(Matcher::matches).filter(m -> !m.group(1).matches("comercio\\.(hora|rumo)\\."))
				.forEach(m -> assertTrue(Integer.parseInt(m.group(2)) <= Falas.quantas(m.group(1)), m.group()));
	}

	/** Todo assunto que o código cita tem frase escrita. */
	@Test
	void todoAssuntoDoCodigoTemFrase() throws IOException {
		final String codigo = Files.readString(Path.of("src/main/java/br/galetocraft/comercio/Falas.java")) + Files.readString(Path.of("src/main/java/br/galetocraft/comercio/Comercio.java"));
		final Matcher assunto = Pattern.compile("new Assunto\\((?:mundo\\.isThundering\\(\\) \\? )?\"([a-z_]+)\"(?: : \"([a-z_]+)\")?").matcher(codigo);
		int n = 0;
		for (; assunto.find(); n++)
			for (int i = 1; i <= 2; i++)
				if (assunto.group(i) != null)
					assertTrue(Falas.quantas("comercio.fala." + assunto.group(i) + ".") >= 2, assunto.group(i));
		assertTrue(n > 15, "achou só " + n);
		for (Matcher m = Pattern.compile("\"(comercio\\.[a-z_]+\\.)\"").matcher(codigo); m.find();)
			if (!Set.of("comercio.fala.", "comercio.fechada.", "comercio.estreia.", "comercio.hora.", "comercio.obrigado.").contains(m.group(1)))
				assertTrue(Falas.quantas(m.group(1)) >= 2, m.group(1));
	}

	@Test
	void todaPessoaTemNome() {
		final Set<String> nomes = new HashSet<>();
		for (Oficio o : Oficio.values())
			for (int corpo = 0; corpo < o.corpos; corpo++)
				for (long semente = 0; semente < 40; semente++) {
					final String nome = NomesDeGente.de(o, corpo, semente).getString();
					assertEquals(nome, NomesDeGente.de(o, corpo, semente).getString());
					nomes.add(nome);
				}
		assertTrue(nomes.size() > 60, "só " + nomes.size() + " nomes diferentes");
		assertTrue(NomesDeGente.de(Oficio.BENZEDEIRA, 0, 3).getString().startsWith("Dona "));
		assertTrue(NomesDeGente.de(Oficio.BENZEDEIRA, 1, 3).getString().startsWith("Seu "));
	}

	/** A Rinha nunca paga nem cobra: nada do combate mexe no Papo. */
	@Test
	void aRinhaNaoMexeNoPapo() throws IOException {
		for (String pasta : List.of("rinha", "galista", "mestre", "desafio", "rival", "dados"))
			try (Stream<Path> arquivos = Files.walk(Path.of("src/main/java/br/galetocraft", pasta))) {
				for (Path a : arquivos.filter(a -> a.toString().endsWith(".java")).toList())
					assertFalse(Files.readString(a).contains("Papo."), a.toString());
			}
	}
}
