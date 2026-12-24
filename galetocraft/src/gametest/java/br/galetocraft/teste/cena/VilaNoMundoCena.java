package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.AcessoMestre;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MUNDO=inteiro: as vilas nascendo com o terreno, em campo, ladeira, mata e beira d'água. O jogo tem de achar a mais perto sem
 * criar terreno, e no lugar em que ele diz tem de haver mesmo a vila. GALETO_VILA=ladeira,agua,mata,cidade escolhe quais visitar.
 * Com GALETO_ESTILO=praia, vai só às daquele estilo (GALETO_VILA=sitio,vila,cidade).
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
		if (estilo != null) { // só as deste estilo, as mais perto do meio do mundo
			for (String tamanho : System.getenv().getOrDefault("GALETO_VILA", "sitio,vila,cidade").split(","))
				visitar(palco, doEstilo(palco, tamanho, estilo), estilo + "_" + tamanho);
			palco.conferirIgual(List.of(), reclamacoes(), "o Minecraft não reclama das vilas no registro do jogo");
			return;
		}
		custo(palco);
		conferirComOJogo(palco);
		nenhumaEsquecida(palco);
		final Map<Vila, double[]> todas = levantar(palco);
		final List<String> pedidas = List.of(System.getenv().getOrDefault("GALETO_VILA", "ladeira,agua,mata,cidade").split(","));
		if (pedidas.contains("ladeira"))
			visitar(palco, melhor(todas, "vila", 0), "ladeira");
		if (pedidas.contains("agua"))
			visitar(palco, melhor(todas, "sitio", 1), "agua");
		if (pedidas.contains("mata"))
			visitar(palco, melhor(todas, "vila", 2), "mata");
		if (pedidas.contains("cidade"))
			visitar(palco, melhor(todas, "cidade", 0), "cidade");
		if (pedidas.contains("mais"))
			visitar(palco, melhor(todas, "vila", 1), "mais");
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

	/** Os avisos e erros desta partida que falam do mod. */
	private static List<String> reclamacoes() {
		try (Stream<String> l = Files.lines(Path.of("logs/latest.log"))) {
			return l.filter(t -> (t.contains("/WARN]") || t.contains("/ERROR]")) && t.contains("galetocraft") && !t.contains("Reference map")).limit(20).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Quanto custa achar a vila mais perto, a frio e com tudo já sabido. */
	private static void custo(Palco palco) {
		for (int[] l : new int[][] { { 0, 0 }, { 9000, 2000 }, { -7000, 12000 } }) {
			final BlockPos daqui = new BlockPos(l[0], 64, l[1]);
			final long[] frio = palco.noServidor(p -> AcessoVilas.medir((ServerLevel) p.level(), daqui, 6000, 1)), quente = palco.noServidor(p -> AcessoVilas.medir((ServerLevel) p.level(), daqui, 6000, 200));
			final Vila v = palco.noServidor(p -> Vilas.maisPerto((ServerLevel) p.level(), daqui, 6000));
			palco.log(String.format(Locale.ROOT, "de %s: %s; a frio %.1f ms, depois %.3f ms", daqui.toShortString(), v == null ? "nenhuma" : v.nome().getString() + " (" + v.tamanho() + ") a " + Math.round(plano(daqui, v.praca())),
					frio[0] / 1e6, quente[100] / 1e6));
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

	/** As vilas de uma região grande, com o quanto o chão sobe e desce em cada uma, e quanto dela cai em água e em mata. */
	private static Map<Vila, double[]> levantar(Palco palco) {
		final Map<Vila, double[]> l = new LinkedHashMap<>();
		for (int x = -4000; x <= 4000; x += 800)
			for (int z = -4000; z <= 4000; z += 800) {
				final BlockPos daqui = new BlockPos(x, 64, z);
				palco.fazerNoServidor(p -> {
					final ServerLevel m = (ServerLevel) p.level();
					final Vila v = Vilas.maisPerto(m, daqui, 3000);
					if (v != null && !l.containsKey(v))
						l.put(v, relevo(m, v));
				});
			}
		palco.log(l.size() + " vilas: " + l.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %s: %.0f de desnível, %.0f%% de água, %.0f%% de mata", e.getKey().tamanho(), e.getKey().praca().toShortString(), e.getValue()[0],
				e.getValue()[1] * 100, e.getValue()[2] * 100)).toList());
		palco.conferir(l.keySet().stream().map(Vila::tamanho).distinct().count() == 3, "há sítio, vila e cidade nesta região");
		return l;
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

	private static Vila melhor(Map<Vila, double[]> todas, String tamanho, int por) {
		return todas.entrySet().stream().filter(e -> e.getKey().tamanho().equals(tamanho)).max(Comparator.comparingDouble(e -> e.getValue()[por])).orElseThrow().getKey();
	}

	private static void visitar(Palco palco, Vila v, String nome) {
		final BlockPos c = v.praca();
		final int raio = v.tamanho().equals("cidade") ? 7 : 5;
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(raio + 3));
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
		final Agua agua = agua(palco, l);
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
		final Agua depois = agua(palco, l);
		palco.log(nome + ": água parada " + agua.parada + " e depois " + depois.parada + "; correndo " + agua.correndo.size() + " e depois " + depois.correndo.size());
		final List<BlockPos> novas = depois.correndo.stream().filter(b -> !agua.correndo.contains(b)).toList();
		if (novas.size() > 12)
			palco.log(nome + ": água nova em " + porPeca(palco, c, novas));
		palco.conferir(novas.size() <= 12, nome + ": a água não escorre pela vila");
		final double alto = v.tamanho().equals("cidade") ? 48 : v.tamanho().equals("vila") ? 34 : 26, longe = alto * 1.25;
		VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.75, alto, longe)), l.ponto(0, 0, -4), nome + "_alto_sul");
		VilaCena.foto(palco, doAr(palco, l.ponto(-longe * 0.75, alto, -longe)), l.ponto(0, 0, 4), nome + "_alto_norte");
		VilaCena.entrada(palco, l, nome + "_chegada");
		VilaCena.daPraca(palco, l, nome + "_praca");
		VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.9, 12, 0)), l.ponto(0, 0, 0), nome + "_lado_leste");
		VilaCena.foto(palco, doAr(palco, l.ponto(-longe * 0.9, 12, 0)), l.ponto(0, 0, 0), nome + "_lado_oeste");
		int i = 0;
		for (AcessoVilas.Casa casa : VilaCena.casas(palco, l).stream().filter(AcessoVilas.Casa::porta).limit(4).toList())
			VilaCena.casa(palco, casa, nome + "_casa_" + i++);
		for (int hora : new int[] { 12600, 14500 }) {
			palco.comando("time set " + hora);
			VilaCena.naPraca(palco, l);
			VilaCena.foto(palco, doAr(palco, l.ponto(longe * 0.75, alto * 0.8, longe)), l.ponto(0, 0, -4), nome + (hora < 13000 ? "_tarde" : "_noite"));
			VilaCena.daPraca(palco, l, nome + "_praca" + (hora < 13000 ? "_tarde" : "_noite"));
		}
		palco.comando("time set 3000");
		if (nome.equals("ladeira"))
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

	private record Agua(int parada, Set<BlockPos> correndo) {}

	/** Água parada e água correndo dentro da vila. */
	private static Agua agua(Palco palco, VilaCena.Lugar l) {
		return palco.noServidor(p -> {
			int parada = 0;
			final Set<BlockPos> correndo = new HashSet<>();
			for (BlockPos b : BlockPos.betweenClosed(l.caixa().minX(), l.caixa().minY(), l.caixa().minZ(), l.caixa().maxX(), l.praca().getY() + 12, l.caixa().maxZ())) {
				final FluidState f = p.level().getFluidState(b);
				if (f.isSource())
					parada++;
				else if (!f.isEmpty())
					correndo.add(b.immutable());
			}
			return new Agua(parada, correndo);
		});
	}

	/** De que peça cada bloco está dentro (ou mais perto), com alguns lugares para ir olhar. */
	private static String porPeca(Palco palco, BlockPos praca, List<BlockPos> onde) {
		return palco.noServidor(p -> {
			final Map<String, List<BlockPos>> m = new TreeMap<>();
			for (BlockPos b : onde) {
				String nome = "";
				double perto = Double.MAX_VALUE;
				for (StructurePiece peca : comeco((ServerLevel) p.level(), praca).getPieces()) {
					final BoundingBox x = peca.getBoundingBox();
					final double d = x.isInside(b) ? 0 : x.getCenter().distSqr(b);
					if (d < perto) {
						perto = d;
						nome = (d == 0 ? "" : "perto de ") + ((PoolElementStructurePiece) peca).getElement();
					}
				}
				m.computeIfAbsent(nome, k -> new ArrayList<>()).add(b);
			}
			final StringBuilder s = new StringBuilder();
			m.forEach((nome, l) -> s.append("\n    ").append(l.size()).append(" em ").append(nome).append(": ").append(l.stream().sorted(Comparator.comparingInt(b -> -b.getY())).limit(4).map(BlockPos::toShortString).toList()));
			return s.toString();
		});
	}
}
