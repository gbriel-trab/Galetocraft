package br.galetocraft.rasgado;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.mundo.MundoDeVerdade;
import br.galetocraft.rasgado.RasgadoRegras.Jeito;
import br.galetocraft.rasgado.RasgadoRegras.Tesouro;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos.Lingua;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O mapa rasgado: a mesa dos quatro pedaços, o lugar do X em chão de verdade, os tesouros e o que viaja entre o servidor e a tela. */
@ExtendWith(MinecraftLigado.class)
class RasgadoTest {
	private static final int MAR = 63;
	private static final Path RECURSOS = Path.of("build/resources/main");

	private static RandomSource sorte(long s) {
		return RandomSource.create(HashCommon.murmurHash3(s));
	}

	private static Mesa comTodos(long s) {
		Mesa m = Mesa.VAZIA;
		for (int p : new int[] { 2, 0, 3, 1 })
			m = m.ganhar(p, sorte(s + p));
		return m;
	}

	// ---------------------------------------------------------------- a mesa

	@Test
	void oPedacoChegaTortoNumCantoLivre() {
		for (long s = 0; s < 40; s++) {
			Mesa m = Mesa.VAZIA;
			final Set<Integer> cantos = new HashSet<>();
			for (int p = 0; p < Mesa.PEDACOS; p++) {
				assertFalse(m.tem(p));
				m = m.ganhar(p, sorte(s * 10 + p));
				assertTrue(m.tem(p) && m.lugar(p) < Mesa.MOLDURA && m.giro(p) != 0, "fora da moldura e virado");
				cantos.add(m.lugar(p));
				assertEquals(p, m.em(m.lugar(p)));
			}
			assertEquals(4, cantos.size(), "um em cada canto");
			assertEquals(4, m.quantos());
			assertFalse(m.pronta() || m.fechada());
		}
	}

	@Test
	void quemChegaNumLugarOcupadoTroca() {
		final Mesa m = comTodos(3), depois = m.levar(1, m.lugar(2));
		assertEquals(m.lugar(2), depois.lugar(1));
		assertEquals(m.lugar(1), depois.lugar(2), "o outro vai para o lugar dele");
		assertEquals(m.giro(1), depois.giro(1));
		assertEquals(m.giro(2), depois.giro(2), "ninguém gira por ter trocado");
		assertEquals(m.lugar(0), depois.lugar(0));
		assertEquals(m, m.levar(1, m.lugar(1)), "largar no mesmo lugar não muda nada");
	}

	@Test
	void girarQuatroVezesVoltaAoComeco() {
		final Mesa m = comTodos(8);
		Mesa g = m;
		for (int i = 1; i <= 4; i++) {
			g = g.girar(3, 1);
			assertEquals((m.giro(3) + i) % 4, g.giro(3));
		}
		assertEquals(m, g);
		assertEquals(m.girar(3, 3), m.girar(3, -1));
	}

	@Test
	void fechaSoComOsQuatroCertos() {
		Mesa m = comTodos(5);
		for (int p = 0; p < 4; p++) {
			m = m.levar(p, Mesa.MOLDURA + p);
			assertFalse(m.certo(p), "no lugar, mas ainda virado");
			m = m.girar(p, -m.giro(p));
			assertTrue(m.certo(p));
			final Mesa veio = comTodos(5).arrumada(m.arrumacao());
			assertNotNull(veio);
			assertEquals(p == 3, veio.fechada());
		}
		final Mesa fechada = m.fechar();
		assertNull(fechada.arrumada(m.girar(0, 1).arrumacao()), "depois de fechado, o papel é um só");
		final BlockPos canto = new BlockPos(-320, 0, 48);
		assertEquals(Optional.of(canto), fechada.encaixada(canto).encaixe());
	}

	@Test
	void doisNoMesmoLugarNaoVale() {
		final Mesa m = comTodos(1);
		final int junto = m.arrumacao() & ~31 | m.arrumacao() >> 5 & 31;
		assertNull(m.arrumada(junto));
		final Mesa so = Mesa.VAZIA.ganhar(2, sorte(1));
		assertNotNull(so.arrumada(0), "o que ela não tem não ocupa lugar");
		assertEquals(4, so.arrumada(-1 & ~(31 << 10) | 4 << 10).lugar(2), "bits a mais não atrapalham");
		assertFalse(so.arrumada(6 << 10).fechada(), "um pedaço certo não fecha o papel");
	}

	// ---------------------------------------------------------------- o lugar do X

	private static Optional<Rascunho> procurar(Sondagem chao, BlockPos daqui, List<BlockPos> vilas, long semente) {
		return Procura.comecar(chao, ChaoDeVerdade::jeito, daqui, vilas, MAR, semente).join();
	}

	/** Doze pessoas em doze lugares de dois mundos: o X no anel, em chão seco e quase plano, no miolo de um pedaço. */
	@Test
	void oXisFicaNumLugarBom() {
		int achou = 0, comPista = 0;
		for (long mundo : new long[] { 2026, 77 }) {
			final Sondagem chao = ChaoDeVerdade.com(mundo);
			final RandomSource s = sorte(mundo);
			for (int i = 0; i < 6; i++) {
				final BlockPos daqui = new BlockPos(s.nextInt(16000) - 8000, 70, s.nextInt(16000) - 8000);
				final long semente = s.nextLong();
				final Rascunho r = procurar(chao, daqui, List.of(), semente).orElse(null);
				if (r == null)
					continue;
				achou++;
				final BlockPos xis = r.xisNoMundo();
				final double longe = Math.hypot(xis.getX() - daqui.getX(), xis.getZ() - daqui.getZ());
				assertTrue(longe >= 200 && longe <= 600, "a " + longe);
				assertEquals(daqui, r.origem());
				assertTrue(r.canto().getX() % 16 == 0 && r.canto().getZ() % 16 == 0);
				for (int v : new int[] { r.xis().getX(), r.xis().getZ() })
					assertTrue(Math.abs(v - 64) >= 12 && Math.abs(v - 64) <= 44, "nem no rasgo nem na beira: " + v);
				assertFalse(molhado(r, r.xis().getX(), r.xis().getZ()), "chão seco");
				assertTrue(r.inteiro() && r.tesouro() == 0);
				assertEquals(new TreeSet<>(List.of(0, 1, 2, 3)), new TreeSet<>(IntStream.range(0, 4).map(q -> r.ordem() >> 2 * q & 3).boxed().toList()), "cada pedaço uma vez");
				if (!r.liso())
					comPista++;
				if (i == 0) { // a mesma sorte dá o mesmo papel
					final Rascunho outro = procurar(chao, daqui, List.of(), semente).orElseThrow();
					assertEquals(r.canto(), outro.canto());
					assertEquals(r.xis(), outro.xis());
					assertEquals(r.ordem(), outro.ordem());
					assertArrayEquals(r.desenho(), outro.desenho());
				}
			}
		}
		assertTrue(achou >= 11, "achou " + achou);
		assertTrue(comPista >= achou - 1, "com o que reconhecer: " + comPista + " de " + achou);
	}

	private static boolean molhado(Rascunho r, int x, int z) {
		final int i = z * Rascunho.LADO + x;
		return (r.agua()[i >> 3] >> (i & 7) & 1) != 0;
	}

	/** O papel mostra o chão que o jogo vai fazer ali: a altura e a água batem com as do gerador, ponto por ponto. */
	@Test
	void oPapelMostraOChaoDeVerdade() {
		final MundoDeVerdade mundo = new MundoDeVerdade(2026);
		final Rascunho r = procurar(ChaoDeVerdade.com(2026), new BlockPos(500, 70, -900), List.of(), 9).orElseThrow();
		final RandomSource s = sorte(4);
		for (int i = 0; i < 24; i++) {
			final int x = s.nextInt(Rascunho.ALTURAS) * 2, z = s.nextInt(Rascunho.ALTURAS) * 2, mx = r.canto().getX() + x, mz = r.canto().getZ() + z;
			final int chao = ChaoDeVerdade.altura(2026, mx, mz, false), flor = ChaoDeVerdade.altura(2026, mx, mz, true);
			assertEquals(Math.clamp(chao - MAR, -64, 127), r.altura()[z / 2 * Rascunho.ALTURAS + x / 2], "altura em " + mx + " " + mz);
			assertEquals(flor > chao, molhado(r, x, z), "água em " + mx + " " + mz);
		}
		for (int i = 0; i < 40; i++) {
			final int x = s.nextInt(Rascunho.JEITOS), z = s.nextInt(Rascunho.JEITOS);
			final String bioma = mundo.bioma(r.canto().getX() + x * 4 + 2, r.canto().getZ() + z * 4 + 2);
			assertEquals(RasgadoRegras.N.jeito(l -> l.contains(bioma)), Jeito.values()[r.jeito()[z * Rascunho.JEITOS + x]], bioma);
		}
	}

	@Test
	void oXisNaoCaiNaVila() {
		final Sondagem chao = ChaoDeVerdade.com(77);
		final BlockPos daqui = new BlockPos(100, 70, 100);
		int noPapel = 0;
		for (long s = 0; s < 4; s++) {
			final Rascunho livre = procurar(chao, daqui, List.of(), s).orElseThrow();
			final BlockPos vila = livre.xisNoMundo().offset(6, 70, -4); // uma vila bem onde ele cairia
			final Rascunho r = procurar(chao, daqui, List.of(vila), s).orElseThrow();
			final BlockPos xis = r.xisNoMundo();
			assertTrue(Math.hypot(xis.getX() - vila.getX(), xis.getZ() - vila.getZ()) >= 100, "longe do largo");
			if (r.casa().isPresent()) {
				noPapel++;
				assertEquals(vila.atY(0), r.canto().offset(r.casa().get()), "a casinha está onde a vila está");
				assertFalse(r.liso(), "a casinha já é o que reconhecer");
			}
		}
		System.out.println("Vila no papel em " + noPapel + " de 4");
	}

	// ---------------------------------------------------------------- os tesouros

	private static Holder<Biome> bioma(String id) {
		return MundoDeVerdade.REGISTROS.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.parse(id)));
	}

	@Test
	void oTesouroEUmQueFaltaEVemDeLonge() {
		final List<Tesouro> todos = RasgadoRegras.N.tesouros();
		for (int falta = 0; falta < todos.size(); falta++) {
			final Achados quase = new Achados(255 & ~(1 << falta), 7, 0, 0, 0);
			for (int s = 0; s < 20; s++)
				assertEquals(falta, Rasgado.tesouro(quase, bioma("minecraft:plains"), sorte(s)));
			// mesmo na terra dele, se é o único que falta
			assertEquals(falta, Rasgado.tesouro(quase, bioma(todos.get(falta).perto().getFirst()), sorte(1)));
		}
		final Set<Integer> saiu = new TreeSet<>();
		for (int s = 0; s < 300; s++) {
			final int t = Rasgado.tesouro(Achados.NENHUM, bioma("minecraft:desert"), sorte(s));
			assertNotEquals("barco_de_papiro", todos.get(t).id(), "no deserto não sai o do Egito");
			saiu.add(t);
		}
		assertEquals(todos.size() - 1, saiu.size(), "os outros sete saem");
		final Achados cheio = new Achados(255, 9, 0, 0, 0);
		assertTrue(IntStream.range(0, 200).map(s -> Rasgado.tesouro(cheio, bioma("minecraft:plains"), sorte(s))).distinct().count() > 5, "com os oito, qualquer um repete");
	}

	@Test
	void cadaTesouroTemTudo() throws Exception {
		final List<Tesouro> todos = RasgadoRegras.N.tesouros();
		assertEquals(8, todos.size());
		assertEquals(8, todos.stream().map(Tesouro::id).distinct().count());
		assertEquals(8, todos.stream().map(Tesouro::trofeu).distinct().count());
		assertEquals(8, todos.stream().map(Tesouro::galeto).distinct().count(), "cada um enterrado por uma espécie");
		final List<String> falta = new ArrayList<>();
		for (Tesouro t : todos) {
			for (String a : new String[] { "assets/galetocraft/blockstates/%s.json", "assets/galetocraft/items/%s.json", "data/galetocraft/loot_table/blocks/%s.json" })
				if (!Files.exists(RECURSOS.resolve(a.formatted(t.id()))))
					falta.add(a.formatted(t.id()));
			if (Files.exists(RECURSOS.resolve("data/galetocraft/recipe/" + t.id() + ".json")))
				falta.add(t.id() + " tem receita: ele só vem do baú");
			if (!Files.exists(RECURSOS.resolve("assets/galetocraft/textures/item/estandarte/" + t.trofeu() + ".png")) || !Trofeus.TODOS.contains(t.trofeu()))
				falta.add(t.trofeu());
			if (DadosGaletocraft.get().especie(t.galeto()) == null)
				falta.add(t.galeto());
			for (String b : t.perto())
				bioma(b);
			for (Lingua l : Lingua.values())
				for (String c : new String[] { "block.galetocraft." + t.id(), "block.galetocraft." + t.id() + ".dica", "block.galetocraft." + t.id() + ".como", "galetocraft.rasgado.bilhete." + t.id(),
						"galetocraft.rasgado.bau.de." + t.id(), "galetocraft.estandarte.desenho." + t.trofeu(), "galetocraft.estandarte.como." + t.trofeu() })
					if (!l.textos().containsKey(c))
						falta.add(l + " " + c);
		}
		assertTrue(falta.isEmpty(), "" + falta);
	}

	/** Todo bioma do jogo em que alguém anda tem um desenho; e todo nome escrito no json existe. */
	@Test
	void todoBiomaTemUmJeito() throws Exception {
		final var j = JsonParser.parseString(Files.readString(RECURSOS.resolve("galetocraft_dados/rasgado.json"))).getAsJsonObject().getAsJsonObject("jeitos");
		final Set<String> vistos = new HashSet<>();
		j.entrySet().forEach(e -> e.getValue().getAsJsonArray().forEach(b -> {
			if (!b.getAsString().startsWith("#")) {
				bioma(b.getAsString());
				assertTrue(vistos.add(b.getAsString()), b.getAsString() + " em dois");
			}
		}));
		final Set<Jeito> usados = new HashSet<>();
		MundoDeVerdade.REGISTROS.lookupOrThrow(Registries.BIOME).listElements().forEach(b -> usados.add(ChaoDeVerdade.jeito(b)));
		assertEquals(Set.of(Jeito.values()).size() - 1, usados.size(), "todos menos o papel em branco: " + usados);
	}

	// ---------------------------------------------------------------- o disco e a rede

	private static <T> T doDisco(Codec<T> codec, T v) {
		return codec.parse(NbtOps.INSTANCE, codec.encodeStart(NbtOps.INSTANCE, v).getOrThrow()).getOrThrow();
	}

	private static <T> T daRede(StreamCodec<ByteBuf, T> codec, T v) {
		final ByteBuf ida = Unpooled.buffer();
		codec.encode(ida, v);
		final byte[] antes = ByteBufUtil.getBytes(ida);
		final T veio = codec.decode(ida);
		assertEquals(0, ida.readableBytes(), "leu tudo");
		final ByteBuf volta = Unpooled.buffer();
		codec.encode(volta, veio);
		assertArrayEquals(antes, ByteBufUtil.getBytes(volta));
		return veio;
	}

	@Test
	void oPapelGuardaTudoEViajaSemODono() {
		final Rascunho r = procurar(ChaoDeVerdade.com(77), new BlockPos(-300, 70, 900), List.of(), 3).orElseThrow().com(5);
		final Rascunho disco = doDisco(Rascunho.CODEC, r);
		assertEquals(r.canto(), disco.canto());
		assertEquals(r.xis(), disco.xis());
		assertEquals(5, disco.tesouro());
		assertEquals(r.ordem(), disco.ordem());
		assertEquals(r.liso(), disco.liso());
		assertArrayEquals(r.desenho(), disco.desenho());
		final Rascunho tela = daRede(Rascunho.REDE, r);
		assertArrayEquals(r.desenho(), tela.desenho());
		assertEquals(r.xis(), tela.xis());
		assertEquals(r.origem(), tela.origem());
		assertEquals(BlockPos.ZERO, tela.canto(), "a tela não sabe onde é");
		assertEquals(0, tela.tesouro(), "nem o que há no baú");
		final ByteBuf b = Unpooled.buffer();
		Rascunho.REDE.encode(b, r);
		assertTrue(b.readableBytes() < 8192, b.readableBytes() + " bytes: o limite de um dado que viaja é 16.384");
		assertFalse(new Rascunho(1, BlockPos.ZERO, BlockPos.ZERO, BlockPos.ZERO, Optional.empty(), new byte[3], 0, 0, false).inteiro(), "papel estragado não vale");
	}

	@Test
	void aMesaEOsAchadosVoltamIguais() {
		for (Mesa m : List.of(Mesa.VAZIA, comTodos(2), comTodos(2).fechar(), comTodos(4).encaixada(new BlockPos(-1600, 0, 320)))) {
			assertEquals(m, doDisco(Mesa.CODEC, m));
			assertEquals(m, daRede(Mesa.REDE, m));
		}
		final Achados a = new Achados(0b10100001, 6, 12, 9, 11);
		assertEquals(a, doDisco(Achados.CODEC, a));
		assertEquals(new Achados(a.quais(), a.quantos(), 0, 0, 0), daRede(Achados.REDE, a));
		assertEquals(Achados.NENHUM, Achados.CODEC.parse(NbtOps.INSTANCE, new net.minecraft.nbt.CompoundTag()).getOrThrow(), "quem nunca achou nada");
		assertTrue(Achados.NENHUM.com(7).tem(7) && !Achados.NENHUM.com(7).tem(0));
	}

	@Test
	void osRecadosViajam() {
		assertEquals(new Rasgado.Abrir(-1), daRede(Rasgado.Abrir.CODEC, new Rasgado.Abrir(-1)));
		assertEquals(new Rasgado.Achou(7, true), daRede(Rasgado.Achou.CODEC, new Rasgado.Achou(7, true)));
		assertEquals(new Rasgado.Arrumar(0xFFFFF), daRede(Rasgado.Arrumar.CODEC, new Rasgado.Arrumar(0xFFFFF)));
		assertEquals(new Rasgado.Soltar(-29000, 512, 24), daRede(Rasgado.Soltar.CODEC, new Rasgado.Soltar(-29000, 512, 24)));
		assertEquals(new Rasgado.Largar(), daRede(Rasgado.Largar.CODEC, new Rasgado.Largar()));
	}
}
