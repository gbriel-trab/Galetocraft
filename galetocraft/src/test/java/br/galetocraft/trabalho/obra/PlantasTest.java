package br.galetocraft.trabalho.obra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.vila.ConferirVilasTest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** As plantas são lidas das próprias peças das vilas: aqui se confere que cada uma dá uma casa que se levanta inteira. */
class PlantasTest {
	private static final Path PECAS = Path.of("src/main/resources/data/galetocraft/structure");
	/** Tesouro, coisa que nunca se faz de novo e bloco que não existe para quem joga. */
	private static final Set<Block> NUNCA = Set.of(Blocks.JIGSAW, Blocks.STRUCTURE_BLOCK, Blocks.STRUCTURE_VOID, Blocks.BARRIER, Blocks.LIGHT, Blocks.COMMAND_BLOCK, Blocks.BEDROCK,
			Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.RAW_IRON_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.EMERALD_BLOCK, Blocks.LAPIS_BLOCK, Blocks.REDSTONE_BLOCK,
			Blocks.NETHERITE_BLOCK, Blocks.ANCIENT_DEBRIS, Blocks.GILDED_BLACKSTONE, Blocks.ENCHANTING_TABLE, Blocks.ENDER_CHEST, Blocks.BEACON, Blocks.CONDUIT, Blocks.LODESTONE,
			Blocks.RESPAWN_ANCHOR, Blocks.SPAWNER, Blocks.DRAGON_EGG, Blocks.TNT, Blocks.JUKEBOX, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL);

	@BeforeAll
	static void ligar() {
		ConferirVilasTest.ligarEtiquetas();
	}

	private static void cada(BiConsumer<String, Planta> faz) {
		for (Plantas.Folha f : Plantas.todas())
			for (String v : f.variantes())
				faz.accept(f.id() + " " + v, Plantas.ler(f.id(), v));
	}

	private static List<Path> arquivos(String pasta) throws IOException {
		try (Stream<Path> l = Files.walk(PECAS.resolve(pasta))) {
			return l.filter(p -> p.toString().endsWith(".nbt")).toList();
		}
	}

	/** Toda casa, casa grande e marco de cada vila vira planta sozinha, sem lista escrita à mão; praça, bosque e barraca não. */
	@Test
	void cadaCasaDasVilasEhUmaPlanta() throws IOException {
		final Set<String> casas = new TreeSet<>(), estilos = new TreeSet<>();
		for (Path p : arquivos("vila")) {
			final String estilo = PECAS.resolve("vila").relativize(p).getName(0).toString(), nome = p.getFileName().toString().replace(".nbt", "");
			estilos.add(estilo);
			if (nome.equals("marco") || p.toString().contains("/casa/"))
				casas.add(estilo + "/" + nome.replaceAll("_\\d+[de]?$", ""));
		}
		final Set<String> plantas = new TreeSet<>();
		Plantas.todas().stream().filter(f -> estilos.contains(f.povo())).forEach(f -> plantas.add(f.id()));
		assertTrue(plantas.containsAll(casas), "faltou " + casas.stream().filter(c -> !plantas.contains(c)).toList());
		for (String e : estilos) {
			assertNotNull(Plantas.folha(e + "/marco"), e + " tem marco");
			assertTrue(plantas.stream().filter(p -> p.startsWith(e + "/")).count() >= 4, e + " tem poucas plantas");
		}
		for (String e : List.of("fazenda", "praia", "rio", "colonia", "sertao", "serra"))
			assertTrue(plantas.stream().filter(p -> p.startsWith(e + "/")).count() >= 7, e);
	}

	@Test
	void asOitoDoComecoVemPrimeiro() {
		assertEquals(Set.of("base/abrigo", "base/deposito", "base/oficina", "base/roca", "base/torre", "base/ponte", "base/muro", "base/telheiro"),
				new HashSet<>(Plantas.todas().stream().limit(8).map(Plantas.Folha::id).toList()));
		assertTrue(Plantas.todas().stream().limit(8).allMatch(Plantas.Folha::doComeco));
		assertEquals("base", Plantas.povos().get(0));
	}

	/** Cada galeto adulto tem a sua estátua, no fim do livro e na ordem do Galetário: um corpo só, encostado no pedestal. */
	@Test
	void cadaGaletoTemUmaEstatua() {
		final List<String> todos = DadosGaletocraft.get().adultas().stream().map(br.galetocraft.dados.Especie::id).toList();
		assertEquals(todos, Plantas.todas().stream().map(Plantas.Folha::deQuem).filter(java.util.Objects::nonNull).toList());
		assertEquals(Plantas.ESTATUA, Plantas.povos().getLast());
		assertEquals(todos.size(), Livro.todas(Plantas.ESTATUA));
		assertEquals(Plantas.todas().stream().filter(f -> !f.doComeco()).count() - todos.size(), Livro.todas(null), "a conta das casas não leva as estátuas");
		for (String e : todos) {
			final Planta p = Plantas.ler(Plantas.estatua(e), "");
			final Set<BlockPos> corpo = new HashSet<>();
			for (int i = p.largura() * p.fundo(); i < p.lugares(); i++) // da laje do pedestal para cima
				if (p.estado(i) != null && !p.estado(i).isAir())
					corpo.add(p.onde(i));
			assertTrue(p.altura() >= 14 && p.altura() <= 30, e + " tem " + p.altura() + " de altura");
			assertTrue(corpo.size() >= 400 && corpo.size() <= 1400, e + " tem " + corpo.size() + " blocos");
			final java.util.ArrayDeque<BlockPos> fila = new java.util.ArrayDeque<>(corpo.stream().filter(b -> b.getY() == 1).toList());
			final Set<BlockPos> ligados = new HashSet<>(fila);
			while (!fila.isEmpty()) {
				final BlockPos b = fila.poll();
				for (BlockPos v : BlockPos.betweenClosed(b.offset(-1, -1, -1), b.offset(1, 1, 1))) // pela beira ou pela quina também é encostar
					if (corpo.contains(v) && ligados.add(v.immutable()))
						fila.add(v.immutable());
			}
			assertEquals(corpo.size(), ligados.size(), e + " tem blocos soltos no ar");
		}
	}

	@Test
	void daPecaDizDeQuePlantaEla() {
		assertEquals(new Plantas.Qual("praia/rede", "2e"), Plantas.daPeca("vila/praia/casa/1/rede_2e"));
		assertEquals(new Plantas.Qual("praia/mercado", "3"), Plantas.daPeca("vila/praia/casa/2/mercado_3"));
		assertEquals(new Plantas.Qual("fazenda/marco", ""), Plantas.daPeca("vila/fazenda/marco"));
		assertEquals(new Plantas.Qual("serra/marco", ""), Plantas.daPeca("vila/serra/casa/1/marco"));
		assertEquals(new Plantas.Qual("estepe/ger", ""), Plantas.daPeca("planta/estepe/ger"));
		assertEquals(new Plantas.Qual("base/torre", ""), Plantas.daPeca("planta/torre"));
		for (String nao : List.of("vila/praia/bosque_1", "vila/praia/terreiro_0", "vila/praia/banca/1/feira", "vila/praia/sitio/rua_0", "cha/coreto", "vila/praia/porteira"))
			assertNull(Plantas.daPeca(nao), nao);
	}

	/** De cada bloco se sabe o preço, escrito ou pelo que ele é; e nenhum bloco do mod entra sem alguém ter decidido o dele. */
	@Test
	void todoBlocoDeTodaPlantaTemCusto() throws IOException {
		final Set<String> sem = new TreeSet<>();
		cada((nome, p) -> {
			for (int i = 0; i < p.lugares(); i++)
				if (p.estado(i) != null && !p.estado(i).isAir() && Custos.sabido(p.estado(i)) == null)
					sem.add(p.estado(i).getBlock().getDescriptionId() + " em " + p.id());
		});
		for (String pasta : List.of("vila", "planta"))
			for (Path f : arquivos(pasta)) {
				if (Plantas.daPeca(PECAS.relativize(f).toString().replace(".nbt", "")) == null)
					continue;
				try (InputStream in = Files.newInputStream(f)) {
					for (var b : NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()).getListOrEmpty("palette")) {
						final Identifier id = Identifier.parse(((CompoundTag) b).getStringOr("Name", ""));
						if (id.getNamespace().equals("galetocraft") && !Custos.testeConhece(id, pasta.equals("vila")))
							sem.add(id + " em " + f.getFileName());
					}
				}
			}
		assertEquals(Set.of(), sem, "escreva o preço em obra.json");
	}

	/** Da vila não vem tesouro, encaixe, água que corre, lavoura pronta nem o que há dentro dos baús. */
	@Test
	void aPlantaTemSoOQueDeve() {
		final Set<String> demais = new TreeSet<>();
		cada((nome, p) -> {
			assertTrue(p.largura() <= 32 && p.fundo() <= 32 && p.altura() <= 48, nome + " grande demais");
			for (int i = 0; i < p.lugares(); i++) {
				final BlockState s = p.estado(i);
				if (s == null)
					continue;
				if (NUNCA.contains(s.getBlock()) || s.getBlock() instanceof LiquidBlock && !s.getFluidState().isSource()
						|| s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT)
								&& !s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT))
					demais.add(s + " em " + nome);
				if (p.memoria(i) != null && !(s.getBlock() instanceof AbstractBannerBlock) && !(s.getBlock() instanceof SignBlock))
					demais.add("memória de " + s + " em " + nome);
				if (p.memoria(i) != null && (p.memoria(i).contains("Items") || p.memoria(i).contains("LootTable")))
					demais.add("coisas dentro de " + s + " em " + nome);
			}
			for (int c = 0; c < p.largura() * p.fundo(); c++)
				if (p.chao(c) != Planta.Chao.NADA)
					assertTrue(p.estado(c) != null && !p.estado(c).isAir(), nome + ": buraco no chão");
		});
		assertEquals(Set.of(), demais);
	}

	/** Refaz a obra bloco por bloco: nada entra duas vezes, nada fica de fora e nada é posto sem ter onde se apoiar. */
	@Test
	void aOrdemNaoDeixaNadaSemApoio() {
		cada((nome, p) -> {
			final Maquete m = new Maquete(p.largura(), p.altura(), p.fundo());
			final Set<Integer> postos = new HashSet<>();
			for (int c = 0; c < p.largura() * p.fundo(); c++)
				if (p.chao(c) == Planta.Chao.TERRA || p.chao(c) == Planta.Chao.PEDRA) {
					por(m, p, c);
					postos.add(c);
				}
			final List<String> ruins = new ArrayList<>();
			boolean agua = false;
			for (Planta.Passo passo : p.passos()) {
				final BlockState s = p.estado(passo.lugar());
				if (!Planta.fica(m, p.onde(passo.lugar()), s))
					ruins.add(s + " em " + p.onde(passo.lugar()));
				agua |= s.getBlock() instanceof LiquidBlock;
				if (agua && s.is(BlockTags.PLANKS))
					ruins.add("tábua depois da água");
				for (int l : passo.lugares()) {
					assertTrue(postos.add(l), nome + ": duas vezes em " + p.onde(l));
					por(m, p, l);
				}
			}
			assertEquals(List.of(), ruins, nome);
			assertEquals(0, p.soltos(), nome);
			for (int i = 0; i < p.lugares(); i++)
				if (p.estado(i) != null && !p.estado(i).isAir())
					assertTrue(postos.contains(i), nome + ": faltou " + p.estado(i) + " em " + p.onde(i));
		});
	}

	private static void por(Maquete m, Planta p, int lugar) {
		final BlockPos o = p.onde(lugar);
		m.por(o.getX(), o.getY(), o.getZ(), p.estado(lugar));
	}

	/** De baixo para cima: o que não espera por ninguém nunca vem depois de uma camada mais alta. */
	@Test
	void sobeDeBaixoParaCima() {
		cada((nome, p) -> {
			int alto = 0;
			for (Planta.Passo passo : p.passos()) {
				final int y = p.onde(passo.lugar()).getY();
				if (p.estado(passo.lugar()).is(BlockTags.PLANKS))
					assertTrue(y >= alto, nome + ": voltou para a camada " + y + " depois da " + alto);
				if (y > alto && p.estado(passo.lugar()).is(BlockTags.PLANKS))
					alto = y;
			}
		});
	}

	@Test
	void asDoComecoSaoPequenasEBaratas() {
		for (Plantas.Folha f : Plantas.todas())
			if (f.doComeco()) {
				final Planta p = Plantas.ler(f.id(), "");
				int tudo = 0;
				for (Material m : Material.values())
					tudo += p.custo(m);
				assertTrue(p.passos().size() <= 330 && tudo <= 750 * Custos.UM, f.id() + ": " + p.passos().size() + " passos e " + tudo / Custos.UM + " materiais");
			}
	}
}
