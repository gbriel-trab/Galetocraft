package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.AcessoMestre;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MUNDO=inteiro: as vilas nascendo com o terreno, em campo, ladeira, mata e beira d'água. O jogo tem de achar a mais perto sem
 * criar terreno, e no lugar em que ele diz tem de haver mesmo a vila. GALETO_VILA=ladeira,agua,mata,cidade escolhe quais visitar (custo só mede a busca);
 * caminhos passa por muitas, sem fotos, e conta a quantas portas se chega a pé.
 * Com GALETO_ESTILO=praia, vai só às daquele estilo: sitio, vila e cidade são as mais perto do meio do mundo; neve, a mais perto
 * em terra onde neva; e o nome de um bioma (desert, badlands), a mais perto que tem a praça nele.
 */
public final class VilaNoMundoCena implements CenaNoJogo {
	private static final TagKey<Structure> VILAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", "vilas"));

	@Override
	public void rodar(Palco palco) {
		if (!palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures()))
			throw new AssertionError("esta cena pede GALETO_MUNDO=inteiro");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 3000", "weather clear", "tp @p 0 200 0");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
		final String estilo = System.getenv("GALETO_ESTILO");
		if (estilo == null) {
			custo(palco);
			if ("custo".equals(System.getenv("GALETO_VILA")))
				return;
			conferirComOJogo(palco);
			nenhumaEsquecida(palco);
		}
		Map<Vila, double[]> todas = null;
		for (String qual : System.getenv().getOrDefault("GALETO_VILA", estilo == null ? "ladeira,agua,mata,cidade" : "sitio,vila,cidade").split(",")) {
			final Vila v;
			if (estilo != null && List.of("sitio", "vila", "cidade").contains(qual))
				v = doEstilo(palco, qual, estilo);
			else if (estilo != null && qual.equals("neve"))
				v = emTerra(palco, estilo, "na neve", VilaNoMundoCena::neva);
			else if (estilo != null && palco.noServidor(p -> p.level().registryAccess().lookupOrThrow(Registries.BIOME).containsKey(Identifier.withDefaultNamespace(qual))))
				v = emTerra(palco, estilo, "em " + qual, (m, ela) -> bioma(m, ela).is(Identifier.withDefaultNamespace(qual)));
			else {
				if (todas == null) {
					todas = levantar(palco, estilo);
					if (estilo == null)
						ninguemEmCima(palco, todas.keySet());
				}
				if (qual.equals("caminhos")) {
					caminhos(palco, todas.keySet());
					continue;
				}
				v = switch (qual) {
					case "ladeira" -> melhor(todas, "vila", 0);
					case "agua" -> melhor(todas, "sitio", 1);
					case "mata" -> melhor(todas, "vila", 2);
					case "cidade" -> melhor(todas, "cidade", 0);
					case "mais" -> melhor(todas, "vila", 1);
					default -> throw new AssertionError("não conheço o lugar " + qual);
				};
			}
			visitar(palco, v, estilo == null ? qual : estilo + "_" + qual);
		}
		palco.conferirIgual(List.of(), reclamacoes(), "o Minecraft não reclama das vilas no registro do jogo");
	}

	/** A vila deste tamanho e deste estilo mais perto do meio do mundo, pela busca do Minecraft. */
	private static Vila doEstilo(Palco palco, String tamanho, String estilo) {
		return palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final Holder<Structure> ela = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", tamanho + "_" + estilo)));
			final Pair<BlockPos, Holder<Structure>> onde = m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(ela), BlockPos.ZERO, 40, false);
			final Vila v = onde == null ? null : Vilas.maisPerto(m, onde.getFirst(), 400);
			if (v == null || !v.estilo().equals(estilo) || !v.tamanho().equals(tamanho))
				throw new AssertionError("não achei " + tamanho + " de " + estilo + ": " + onde + ", " + v);
			palco.log(tamanho + " de " + estilo + " mais perto: " + v.praca().toShortString());
			return v;
		});
	}

	/** A vila deste estilo mais perto do meio do mundo que fica numa terra que serve. */
	private static Vila emTerra(Palco palco, String estilo, String onde, BiPredicate<ServerLevel, Vila> serve) {
		for (int anel = 0; anel <= 16; anel++)
			for (int x = -anel; x <= anel; x++)
				for (int z = -anel; z <= anel; z += Math.abs(x) == anel ? 1 : Math.max(1, 2 * anel)) {
					final BlockPos daqui = new BlockPos(x * 768, 64, z * 768);
					final Vila v = palco.noServidor(p -> Vilas.maisPerto((ServerLevel) p.level(), daqui, 900));
					if (v != null && v.estilo().equals(estilo) && palco.noServidor(p -> serve.test((ServerLevel) p.level(), v))) {
						palco.log(onde + ": " + v.tamanho() + " em " + v.praca().toShortString());
						return v;
					}
				}
		throw new AssertionError("não achei " + estilo + " " + onde);
	}

	private static Holder<Biome> bioma(ServerLevel m, Vila v) {
		final BlockPos c = v.praca();
		return m.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(c.getX() >> 2, c.getY() >> 2, c.getZ() >> 2, m.getChunkSource().randomState().sampler());
	}

	private static boolean neva(ServerLevel m, Vila v) {
		return bioma(m, v).value().coldEnoughToSnow(v.praca(), m.getSeaLevel());
	}

	/**
	 * O capim que o mundo semeia ao nascer, e a flor que a vila traz, estão onde pegam: nada em pé na pedra da rua. (A azaleia não conta: há vila
	 * que a põe em vaso de pedra, e o mundo não a semeia por cima da terra.) E de que é o chão de fora da calçada, para o registro.
	 */
	private static void oMato(Palco palco, BlockPos praca, String nome) {
		final Map<String, Integer> chao = new TreeMap<>();
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final Set<String> r = new TreeSet<>();
			for (StructurePiece peca : comeco(m, praca).getPieces()) {
				final BoundingBox b = peca.getBoundingBox();
				for (BlockPos q : BlockPos.betweenClosed(b.minX(), 0, b.minZ(), b.maxX(), 0, b.maxZ())) {
					final BlockPos topo = m.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, q);
					for (int y = topo.getY(); y >= Math.max(b.minY(), topo.getY() - 40); y--) {
						final BlockState e = m.getBlockState(topo.atY(y));
						if (e.getBlock() instanceof VegetationBlock && !(e.getBlock() instanceof AzaleaBlock) && !e.canSurvive(m, topo.atY(y)))
							r.add(e.getBlock().getDescriptionId() + " sobre " + m.getBlockState(topo.atY(y - 1)).getBlock().getDescriptionId() + " em " + topo.atY(y).toShortString());
						if (e.is(BlockTags.DIRT) || e.is(BlockTags.SAND) || e.is(BlockTags.TERRACOTTA)) {
							chao.merge(BuiltInRegistries.BLOCK.getKey(e.getBlock()).getPath(), 1, Integer::sum);
							break;
						}
					}
				}
			}
			return r.stream().limit(8).toList();
		}), nome + ": nenhuma planta em pé onde não pega");
		palco.log(nome + ": o chão de fora da calçada é " + chao);
	}

	/** O povo varre: com o mundo recém-nascido e depois de uma nevasca, a neve está nos quintais e nas copas, e a calçada segue limpa. */
	private static void neve(Palco palco, BlockPos praca, String nome) {
		for (boolean nevasca : new boolean[] { false, true }) {
			final int[] n = palco.noServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final int[] r = new int[3]; // na calçada, no resto da vila, colunas de calçada
				m.setRainLevel(nevasca ? 1 : 0);
				for (StructurePiece peca : comeco(m, praca).getPieces()) {
					final BoundingBox b = peca.getBoundingBox();
					for (BlockPos q : BlockPos.betweenClosed(b.minX(), 0, b.minZ(), b.maxX(), 0, b.maxZ())) {
						if (nevasca)
							for (int i = 0; i < 3; i++)
								m.tickPrecipitation(q);
						final BlockPos topo = m.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, q);
						final boolean comNeve = m.getBlockState(topo).is(Blocks.SNOW), calcada = AcessoVilas.calcada(m, topo);
						r[calcada ? 0 : 1] += comNeve ? 1 : 0;
						r[2] += calcada ? 1 : 0;
					}
				}
				m.setRainLevel(0);
				return r;
			});
			palco.log(nome + (nevasca ? ": depois da nevasca, " : ": o mundo nasceu com ") + n[1] + " lugares com neve, " + n[0] + " deles na calçada (de " + n[2] + ")");
			palco.conferir(n[0] == 0 && n[1] > 100 && n[2] > 200, nome + ": a neve fica nos quintais e nas copas, e a calçada " + (nevasca ? "segue limpa na nevasca" : "nasce varrida"));
		}
	}

	/** Os avisos e erros desta partida que falam do mod. Voz que ainda não foi feita não conta: quem não tem a sua cacareja a de sempre. */
	private static List<String> reclamacoes() {
		try (Stream<String> l = Files.lines(Path.of("logs/latest.log"))) {
			return l.filter(t -> (t.contains("/WARN]") || t.contains("/ERROR]")) && t.contains("galetocraft") && !t.contains("Reference map")
					&& !t.contains("Missing sound for event: galetocraft:voz.")).limit(20).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Quanto custa achar a vila mais perto, a frio e com tudo já sabido. */
	private static void custo(Palco palco) {
		for (int[] l : new int[][] { { 0, 0 }, { 9000, 2000 }, { -7000, 12000 } }) {
			final BlockPos daqui = new BlockPos(l[0], 64, l[1]);
			final long relogio = System.nanoTime();
			final long[] frio = palco.noServidor(p -> AcessoVilas.medir((ServerLevel) p.level(), daqui, 6000, 1));
			final double esperou = (System.nanoTime() - relogio) / 1e6;
			final long[] quente = palco.noServidor(p -> AcessoVilas.medir((ServerLevel) p.level(), daqui, 6000, 200));
			final Vila v = palco.noServidor(p -> Vilas.maisPerto((ServerLevel) p.level(), daqui, 6000));
			palco.log(String.format(Locale.ROOT, "de %s: %s; a frio %.1f ms de trabalho (%.1f no relógio), depois %.3f ms", daqui.toShortString(),
					v == null ? "nenhuma" : v.nome().getString() + " (" + v.tamanho() + ") a " + Math.round(plano(daqui, v.praca())), frio[0] / 1e6, esperou, quente[100] / 1e6));
			palco.conferir(frio[0] < 250_000_000, "a primeira vez não trava o jogo: menos de 250 ms (" + frio[0] / 1_000_000 + ")");
			palco.conferir(quente[100] < 1_000_000, "com tudo sabido, achar a vila custa menos de 1 ms");
		}
	}

	private static double plano(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	/** O /locate do Minecraft faz a mesma conta, devagar: a resposta tem de ser a mesma. */
	private static void conferirComOJogo(Palco palco) {
		for (int[] l : new int[][] { { 0, 0 }, { 3000, -2000 }, { -4000, 5000 } }) {
			final BlockPos daqui = new BlockPos(l[0], 64, l[1]);
			palco.fazerNoServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final HolderSet<Structure> nossas = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(VILAS);
				final long antes = System.nanoTime();
				final Pair<BlockPos, Holder<Structure>> dele = m.getChunkSource().getGenerator().findNearestMapStructure(m, nossas, daqui, 12, false);
				final double ms = (System.nanoTime() - antes) / 1e6;
				final Vila v = Vilas.maisPerto(m, daqui, 20000);
				palco.log(String.format(Locale.ROOT, "o /locate de %s: %s em %.0f ms; nós: %s", daqui.toShortString(), dele == null ? "nada" : dele.getSecond().getRegisteredName() + " " + dele.getFirst().toShortString(), ms, v));
				// ele olha anel por anel e fica com o primeiro que acha em cada conjunto; o nosso nunca pode estar mais longe
				palco.conferir(dele != null && v != null && plano(daqui, v.praca()) <= plano(daqui, dele.getFirst()) + 70, "a nossa busca acha a vila que o /locate acha, ou uma mais perto");
			});
		}
	}

	/** Cada tipo de vila que o /locate acha, a nossa busca também sabe, e no mesmo lugar: as de faixa estreita, como a praia, são as fáceis de perder. */
	private static void nenhumaEsquecida(Palco palco) {
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final List<String> faltam = new ArrayList<>();
			for (Holder<Structure> qual : m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(VILAS))
				for (BlockPos daqui : List.of(BlockPos.ZERO, new BlockPos(9000, 64, -7000))) {
					final Pair<BlockPos, Holder<Structure>> dele = m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(qual), daqui, 8, false);
					final Vila v = dele == null ? null : Vilas.maisPerto(m, dele.getFirst(), 60);
					palco.log(qual.getRegisteredName() + " perto de " + daqui.toShortString() + ": " + (dele == null ? "nenhuma" : dele.getFirst().toShortString()) + "; nós: " + v);
					if (dele != null && (v == null || !qual.is(GaletocraftMod.id(v.tamanho() + "_" + v.estilo()))))
						faltam.add(qual.getRegisteredName() + " em " + dele.getFirst().toShortString());
				}
			return faltam;
		}), "a nossa busca sabe de todas as vilas que o /locate acha");
	}

	/**
	 * As vilas de uma região grande (todas, ou as de um estilo, que são poucas e se procuram mais longe), com o quanto o chão sobe e desce em
	 * cada uma, e quanto dela cai em água e em mata.
	 */
	private static Map<Vila, double[]> levantar(Palco palco, String estilo) {
		final Map<Vila, double[]> l = new LinkedHashMap<>();
		final int longe = estilo == null ? 4000 : 12000;
		for (int x = -longe; x <= longe; x += 800)
			for (int z = -longe; z <= longe; z += 800) {
				final BlockPos daqui = new BlockPos(x, 64, z);
				palco.fazerNoServidor(p -> {
					final ServerLevel m = (ServerLevel) p.level();
					final Vila v = Vilas.maisPerto(m, daqui, 3000);
					if (v != null && !l.containsKey(v) && (estilo == null || v.estilo().equals(estilo)))
						l.put(v, relevo(m, v));
				});
			}
		palco.log(l.size() + " vilas: " + l.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %s: %.0f de desnível, %.0f%% de água, %.0f%% de mata", e.getKey().tamanho(), e.getKey().praca().toShortString(), e.getValue()[0],
				e.getValue()[1] * 100, e.getValue()[2] * 100)).toList());
		if (estilo == null)
			palco.conferir(l.keySet().stream().map(Vila::tamanho).distinct().count() == 3, "há sítio, vila e cidade nesta região");
		return l;
	}

	/** Nem maravilha, nem terra, nem casa de Mestre nasce em cima de uma vila: o meio de cada uma fica para lá de onde a vila chega. */
	private static void ninguemEmCima(Palco palco, Set<Vila> vilas) {
		int olhadas = 0;
		final List<String> emCima = new ArrayList<>();
		for (Vila v : vilas)
			olhadas += palco.noServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final var estado = m.getChunkSource().getGeneratorState();
				final int alcance = (v.tamanho().equals("cidade") ? 104 : 80) + 12;
				int n = 0;
				for (String conjunto : List.of("maravilhas", "terras", "casas_dos_mestres")) {
					final var c = m.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(GaletocraftMod.id(conjunto));
					for (int x = (v.praca().getX() - alcance) >> 4; x <= (v.praca().getX() + alcance) >> 4; x++)
						for (int z = (v.praca().getZ() - alcance) >> 4; z <= (v.praca().getZ() + alcance) >> 4; z++) {
							final ChunkPos pedaco = new ChunkPos(x, z);
							if (Math.abs(pedaco.getMiddleBlockX() - v.praca().getX()) > alcance || Math.abs(pedaco.getMiddleBlockZ() - v.praca().getZ()) > alcance || !c.placement().isStructureChunk(estado, x, z))
								continue;
							n++;
							for (var s : c.structures())
								if (m.structureManager().checkStructurePresence(pedaco, s.structure().value(), c.placement(), false) != StructureCheckResult.START_NOT_PRESENT)
									emCima.add(s.structure().getRegisteredName() + " em " + pedaco + ", na " + v.tamanho() + " de " + v.praca().toShortString());
						}
				}
				return n;
			});
		palco.log(olhadas + " lugares sorteados em cima de " + vilas.size() + " vilas");
		palco.conferirIgual(List.of(), emCima, "nenhuma maravilha, terra ou casa de Mestre em cima de uma vila");
	}

	private static double[] relevo(ServerLevel m, Vila v) {
		final int raio = v.tamanho().equals("cidade") ? 72 : v.tamanho().equals("vila") ? 48 : 32;
		int baixo = 999, alto = -999, agua = 0, mata = 0, n = 0;
		final var fonte = m.getChunkSource();
		for (int x = -raio; x <= raio; x += raio / 4)
			for (int z = -raio; z <= raio; z += raio / 4) {
				final int px = v.praca().getX() + x, pz = v.praca().getZ() + z;
				final int topo = fonte.getGenerator().getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, m, fonte.randomState());
				final int fundo = fonte.getGenerator().getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, m, fonte.randomState());
				baixo = Math.min(baixo, topo);
				alto = Math.max(alto, topo);
				agua += topo > fundo ? 1 : 0;
				mata += fonte.getGenerator().getBiomeSource().getNoiseBiome(px >> 2, topo >> 2, pz >> 2, fonte.randomState().sampler()).is(BiomeTags.IS_FOREST) ? 1 : 0;
				n++;
			}
		return new double[] { alto - baixo, agua / (double) n, mata / (double) n };
	}

	/** Em muitas vilas, quantas portas e bancas se alcançam a pé da praça; e, das outras, quanto se teria de subir de uma vez para chegar lá. */
	private static void caminhos(Palco palco, Set<Vila> todas) {
		final long ate = System.nanoTime() + 600_000_000_000L;
		final int[] soma = new int[3];
		VilaCena.desenharLonge(palco, 5);
		for (Vila v : todas.stream().sorted(Comparator.comparingDouble(v -> v.praca().distSqr(BlockPos.ZERO))).toList()) {
			if (System.nanoTime() > ate)
				break;
			final BlockPos c = v.praca();
			final int raio = v.tamanho().equals("cidade") ? 7 : v.tamanho().equals("vila") ? 5 : 4;
			palco.comando("tp @p " + c.getX() + " " + (c.getY() + 60) + " " + c.getZ() + " 0 -90"); // de olho no céu, que se desenha depressa
			palco.servidor.runOnServer(s -> s.getPlayerList().setViewDistance(raio + 1));
			palco.carregar(c.getX() - raio * 16, c.getZ() - raio * 16, c.getX() + raio * 16, c.getZ() + raio * 16);
			palco.log(palco.noServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final BoundingBox caixa = comeco(m, c).getBoundingBox(), ande = caixa.inflatedBy(6, 40, 6);
				final List<BlockPos> alvos = AcessoVilas.casas(m, caixa).stream().filter(k -> k.oficio() != null || k.porta()).map(AcessoVilas.Casa::posto).toList();
				final List<BlockPos> longe = faltam(m, c, ande, alvos, APe.Jeito.GENTE);
				final Map<BlockPos, Integer> degrau = new LinkedHashMap<>();
				for (int sobe : new int[] { 2, 3, 4, 6, 9, 14 })
					if (degrau.size() < longe.size()) {
						final List<BlockPos> ainda = faltam(m, c, ande, longe, APe.Jeito.GENTE.sobe(sobe));
						longe.stream().filter(b -> !ainda.contains(b)).forEach(b -> degrau.putIfAbsent(b, sobe));
					}
				soma[0]++;
				soma[1] += alvos.size();
				soma[2] += longe.size();
				return String.format(Locale.ROOT, "caminhos %s de %s em %s: o terreno sobe e desce %s; %d portas e bancas, sem caminho %d %s", v.tamanho(), v.estilo(), c.toShortString(), desnivel(m, c, 48), alvos.size(),
						longe.size(), longe.stream().map(b -> b.toShortString() + " subindo " + degrau.getOrDefault(b, 99)).toList());
			}));
		}
		palco.servidor.runOnServer(s -> s.getPlayerList().setViewDistance(10));
		palco.log(soma[0] + " vilas, " + soma[1] + " portas e bancas: " + soma[2] + " sem caminho a pé da praça");
		palco.conferir(soma[0] >= 10 && soma[2] * 100 <= soma[1], "de cada cem portas e bancas, no máximo uma fica sem caminho a pé: " + soma[2] + " de " + soma[1] + ", em " + soma[0] + " vilas");
	}

	private static List<BlockPos> faltam(ServerLevel m, BlockPos praca, BoundingBox ate, List<BlockPos> alvos, APe.Jeito jeito) {
		final var chega = APe.alcance(m, praca, ate, jeito);
		return alvos.stream().filter(a -> !chega.contains(a)).toList();
	}

	/** Quanto o terreno sobe e desce da praça até a esta distância dela, antes de a vila ajeitá-lo. */
	private static String desnivel(ServerLevel m, BlockPos praca, int longe) {
		final var fonte = m.getChunkSource();
		int baixo = 999, alto = -999;
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++) {
				final int y = fonte.getGenerator().getBaseHeight(praca.getX() + x * longe, praca.getZ() + z * longe, Heightmap.Types.WORLD_SURFACE_WG, m, fonte.randomState());
				baixo = Math.min(baixo, y);
				alto = Math.max(alto, y);
			}
		return "+" + (alto - praca.getY()) + (baixo - praca.getY());
	}

	private static Vila melhor(Map<Vila, double[]> todas, String tamanho, int por) {
		return todas.entrySet().stream().filter(e -> e.getKey().tamanho().equals(tamanho)).max(Comparator.comparingDouble(e -> e.getValue()[por])).orElseThrow(() -> new AssertionError("não há " + tamanho + " na região")).getKey();
	}

	private static void visitar(Palco palco, Vila v, String nome) {
		final BlockPos c = v.praca();
		final int raio = v.tamanho().equals("cidade") ? 7 : 5;
		VilaCena.desenharLonge(palco, raio + 2);
		palco.comando("tp @p " + c.getX() + " " + (c.getY() + 60) + " " + c.getZ());
		final long antes = System.nanoTime();
		palco.carregar(c.getX() - raio * 16, c.getZ() - raio * 16, c.getX() + raio * 16, c.getZ() + raio * 16);
		palco.chegar();
		palco.log(String.format(Locale.ROOT, "%s: %s %s em %s, %.1f s até o terreno ficar pronto", nome, v.tamanho(), v.nome().getString(), c.toShortString(), (System.nanoTime() - antes) / 1e9));
		final Vila la = palco.noServidor(p -> Vilas.daqui((ServerLevel) p.level(), c));
		palco.conferirIgual(v, la, nome + ": a vila está mesmo onde a busca disse");
		if (la == null)
			return;
		final VilaCena.Lugar l = palco.noServidor(p -> {
			final StructureStart s = comeco((ServerLevel) p.level(), c);
			return new VilaCena.Lugar(v.tamanho(), c, s.getBoundingBox(), ((PoolElementStructurePiece) s.getPieces().getFirst()).getRotation());
		});
		palco.conferirIgual(0, palco.noServidor(p -> EstruturasCena.marcas((ServerLevel) p.level(), new ChunkPos(c), raio)), nome + ": blocos de montagem esquecidos");
		asRuas(palco, c, nome);
		oMato(palco, c, nome);
		if (palco.noServidor(p -> neva((ServerLevel) p.level(), v)))
			neve(palco, c, nome);
		final Set<BlockPos> agua = correndo(palco, l);
		final int[] mato = mato(palco, c);
		palco.conferirIgual(0, mato[0], nome + ": lava dentro da vila ou na beira dela");
		palco.log(nome + ": " + mato[1] + " folhas de árvores do Minecraft por cima da vila");
		palco.conferir(mato[1] <= 120, nome + ": nenhuma árvore do Minecraft nasceu dentro da vila");
		VilaCena.naPraca(palco, l);
		palco.conferirIgual(List.of(), VilaCena.malPostos(palco, l), nome + ": ninguém mal posto ao chegar");
		VilaCena.tudoSeAlcanca(palco, l);
		Relogio.acelerar(palco, 600);
		palco.conferirIgual(List.of(), VilaCena.malPostos(palco, l), nome + ": ninguém mal posto meio minuto depois");
		palco.conferirIgual(List.of(), VilaCena.umNoOutro(palco), nome + ": ninguém no lugar de outro");
		aguaNova(palco, l, agua, nome);
		final double alto = v.tamanho().equals("cidade") ? 48 : v.tamanho().equals("vila") ? 34 : 26, longe = alto * 1.25;
		VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.75, alto, longe)), l.ponto(0, 0, -4), nome + "_alto_sul");
		VilaCena.foto(palco, doAr(palco, l.ponto(-longe * 0.75, alto, -longe)), l.ponto(0, 0, 4), nome + "_alto_norte");
		VilaCena.entrada(palco, l, nome + "_chegada");
		VilaCena.daPraca(palco, l, nome + "_praca");
		VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.9, 12, 0)), l.ponto(0, 0, 0), nome + "_lado_leste");
		VilaCena.foto(palco, doAr(palco, l.ponto(-longe * 0.9, 12, 0)), l.ponto(0, 0, 0), nome + "_lado_oeste");
		int i = 0;
		for (AcessoVilas.Casa casa : VilaCena.casas(palco, l).stream().filter(AcessoVilas.Casa::porta).limit(6).toList())
			VilaCena.deFrente(palco, casa, nome + "_casa_" + i++);
		for (int hora : new int[] { 12600, 14500 }) {
			palco.comando("time set " + hora);
			VilaCena.naPraca(palco, l);
			VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.75, alto * 0.8, longe)), l.ponto(0, 0, -4), nome + (hora < 13000 ? "_tarde" : "_noite"));
			VilaCena.daPraca(palco, l, nome + "_praca" + (hora < 13000 ? "_tarde" : "_noite"));
		}
		palco.comando("time set 3000");
		if (nome.endsWith("ladeira"))
			semMestrePerto(palco, l);
	}

	/** Na ladeira, o ponto do desenho pode cair dentro do morro ou da copa de uma árvore: a câmera sobe até o ar livre. */
	private static Vec3 doAr(Palco palco, Vec3 onde) {
		return palco.noServidor(p -> {
			int topo = 0;
			for (int x = -3; x <= 3; x += 3)
				for (int z = -3; z <= 3; z += 3)
					topo = Math.max(topo, p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(onde.x) + x, Mth.floor(onde.z) + z));
			return new Vec3(onde.x, Math.max(onde.y, topo + 4), onde.z);
		});
	}

	/** O Mestre de passagem acampa no mato, longe das bancas: com o jogador parado na praça, nenhum lugar sorteado cai na vila. */
	private static void semMestrePerto(Palco palco, VilaCena.Lugar l) {
		final List<BlockPos> bancas = VilaCena.casas(palco, l).stream().filter(c -> c.oficio() != null).map(AcessoVilas.Casa::onde).toList();
		final List<Double> longe = palco.noServidor(p -> {
			final List<Double> d = new ArrayList<>();
			for (int i = 0; i < 400; i++) { // à volta do jogador, como no jogo, e mais longe, para a prova não ser só de lugares recusados
				final double giro = i * 0.7, perto = 12 + i % 9 * 11;
				final BlockPos onde = AcessoMestre.acamparia((ServerLevel) p.level(), Mth.floor(p.getX() + Math.cos(giro) * perto), Mth.floor(p.getZ() + Math.sin(giro) * perto));
				if (onde != null)
					d.add(bancas.stream().mapToDouble(b -> Math.sqrt(b.distSqr(onde))).min().orElse(999));
			}
			return d;
		});
		palco.log("acampamentos sorteados da praça: " + longe.size() + ", o mais perto de uma banca a " + longe.stream().mapToDouble(x -> x).min().orElse(-1) + " blocos");
		palco.conferir(!bancas.isEmpty() && !longe.isEmpty() && longe.stream().allMatch(x -> x >= 48), "nenhum Mestre acampa a menos de 48 blocos de uma banca");
	}

	/** A lava e as folhas que não são das nossas peças. As nossas não secam; as das árvores que o Minecraft planta, sim. */
	private static int[] mato(Palco palco, BlockPos praca) {
		return palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final int[] n = new int[2];
			for (StructurePiece peca : comeco(m, praca).getPieces()) {
				final BoundingBox b = peca.getBoundingBox();
				for (BlockPos q : BlockPos.betweenClosed(b.minX() - 2, b.minY(), b.minZ() - 2, b.maxX() + 2, b.maxY(), b.maxZ() + 2)) {
					final BlockState e = m.getBlockState(q);
					if (e.getFluidState().is(FluidTags.LAVA))
						n[0]++;
					if (e.getBlock() instanceof LeavesBlock && !e.getValue(LeavesBlock.PERSISTENT) && b.isInside(q))
						n[1]++;
				}
			}
			return n;
		});
	}

	/** A vila que nasceu com a praça aqui. Por baixo dela pode haver outra construção de peças do Minecraft. */
	private static StructureStart comeco(ServerLevel m, BlockPos praca) {
		final Registry<Structure> todas = m.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return m.structureManager().startsForStructure(new ChunkPos(praca), t -> todas.wrapAsHolder(t).is(VILAS)).getFirst();
	}

	/** A água que corre na caixa da vila e um pouco em volta. */
	private static Set<BlockPos> correndo(Palco palco, VilaCena.Lugar l) {
		return palco.noServidor(p -> {
			final Set<BlockPos> r = new HashSet<>();
			for (BlockPos b : BlockPos.betweenClosed(l.caixa().minX(), l.caixa().minY() - 12, l.caixa().minZ(), l.caixa().maxX(), l.praca().getY() + 24, l.caixa().maxZ())) {
				final FluidState f = p.level().getFluidState(b);
				if (!f.isEmpty() && !f.isSource())
					r.add(b.immutable());
			}
			return r;
		});
	}

	/** Uma cachoeira do mato ao lado é do mundo; água nova numa casa, na praça ou na rua é vazamento, e o registro diz de que nascente ela saiu. */
	private static void aguaNova(Palco palco, VilaCena.Lugar l, Set<BlockPos> antes, String nome) {
		final Map<String, List<BlockPos>> onde = new TreeMap<>();
		final List<BlockPos> fora = new ArrayList<>();
		final Set<BlockPos> depois = correndo(palco, l);
		palco.fazerNoServidor(p -> {
			final AcessoVilas.Terreno vila = AcessoVilas.terreno((ServerLevel) p.level(), comeco((ServerLevel) p.level(), l.praca()));
			for (BlockPos b : depois)
				if (!antes.contains(b)) {
					final String peca = vila.peca(b);
					if (peca == null)
						fora.add(b);
					else
						onde.computeIfAbsent(peca, k -> new ArrayList<>()).add(b);
				}
			for (List<BlockPos> novas : List.copyOf(onde.values()))
				for (BlockPos b : novas)
					for (Direction d : Direction.values())
						if (d != Direction.DOWN && p.level().getFluidState(b.relative(d)).isSource())
							onde.computeIfAbsent("(nascente em " + (vila.peca(b.relative(d)) == null ? "lugar do mato" : vila.peca(b.relative(d))) + ")", k -> new ArrayList<>()).add(b.relative(d));
		});
		palco.log(nome + ": água correndo antes " + antes.size() + ", depois " + depois.size() + ", nova fora das peças " + fora.size());
		onde.forEach((peca, b) -> palco.log("    água nova: " + b.size() + " em " + peca + ": " + b.stream().limit(5).map(BlockPos::toShortString).toList()));
		palco.conferir(onde.entrySet().stream().filter(e -> !e.getKey().startsWith("(")).mapToInt(e -> e.getValue().size()).sum() <= 12, nome + ": a água não escorre pela vila");
		if (fora.size() > 40) {
			final BlockPos b = fora.stream().max(Comparator.comparingInt(BlockPos::getY)).orElseThrow();
			VilaCena.foto(palco, doAr(palco, b.getCenter().add(12, 9, 12)), b.getCenter(), nome + "_agua_do_mato");
		}
	}

	/** Cada rua está na altura que a conta deu, de ponta a ponta: chão firme embaixo, dois blocos livres em cima e um degrau onde ela sobe. */
	private static void asRuas(Palco palco, BlockPos praca, String nome) {
		final List<String> ruins = new ArrayList<>();
		final List<AcessoVilas.Rua> ruas = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final List<AcessoVilas.Rua> l = AcessoVilas.terreno(m, comeco(m, praca)).ruas();
			for (AcessoVilas.Rua r : l)
				for (int t = 0; t < r.passos().length; t++)
					for (int x = 3; x <= 5; x++) {
						final BlockPos pe = r.lugar(x, t);
						final boolean degrau = m.getBlockState(pe).getBlock() instanceof StairBlock, sobe = t > 0 && r.passos()[t - 1] > r.passos()[t] || t + 1 < r.passos().length && r.passos()[t + 1] > r.passos()[t];
						if (m.getBlockState(pe.below()).getCollisionShape(m, pe.below()).isEmpty() && !m.getFluidState(pe).isEmpty())
							continue; // por cima d'água ela passa na altura da água
						if (m.getBlockState(pe.below()).getCollisionShape(m, pe.below()).isEmpty() || !degrau && !m.getBlockState(pe).getCollisionShape(m, pe).isEmpty() || !m.getBlockState(pe.above()).getCollisionShape(m, pe.above()).isEmpty())
							ruins.add(r.nome() + " passo " + t + " em " + pe.toShortString() + ": " + m.getBlockState(pe.below()) + " / " + m.getBlockState(pe));
						else if (degrau && !sobe)
							ruins.add(r.nome() + " passo " + t + " em " + pe.toShortString() + ": degrau à toa");
					}
			return l;
		});
		for (AcessoVilas.Rua r : ruas)
			palco.log(nome + ": " + r.nome() + " de " + r.lugar(4, 0).toShortString() + ": " + Arrays.toString(r.passos()));
		palco.conferirIgual(List.of(), ruins, nome + ": as ruas se andam de ponta a ponta");
		final double custo = palco.noServidor(p -> AcessoVilas.custoDasRuas((ServerLevel) p.level(), comeco((ServerLevel) p.level(), praca), true));
		final double depois = palco.noServidor(p -> AcessoVilas.custoDasRuas((ServerLevel) p.level(), comeco((ServerLevel) p.level(), praca), false));
		palco.log(String.format(Locale.ROOT, "%s: a altura das %d ruas leva %.1f ms da primeira vez e %.2f ms em cada uma das outras", nome, ruas.size(), custo, depois));
		palco.conferir(custo < 200 * ruas.size() && depois < 5, nome + ": a conta das ruas não pesa no mundo que nasce");
		final AcessoVilas.Rua ingreme = ruas.stream().max(Comparator.comparingInt(AcessoVilas.Rua::degraus)).orElseThrow();
		if (ingreme.degraus() > 1) {
			final int fim = ingreme.passos().length - 1;
			VilaCena.foto(palco, doAr(palco, ingreme.lugar(4, fim).getCenter().add(0, 6, 0).add(ingreme.lugar(4, fim).getCenter().subtract(ingreme.lugar(4, fim / 2).getCenter()).normalize().scale(7))), ingreme.lugar(4, fim / 2).getCenter(), nome + "_ladeira_de_baixo");
			VilaCena.foto(palco, doAr(palco, ingreme.lugar(16, fim / 2).getCenter().add(0, 9, 0)), ingreme.lugar(4, fim / 2).getCenter(), nome + "_ladeira_de_lado");
		}
	}
}
