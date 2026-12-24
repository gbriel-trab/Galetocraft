package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MUNDO=inteiro: as vilas nascendo com o terreno, em campo, ladeira, mata e beira d'água. O jogo tem de achar a mais perto sem
 * criar terreno, e no lugar em que ele diz tem de haver mesmo a vila. GALETO_VILA=ladeira,agua,mata,cidade escolhe quais visitar.
 * Com GALETO_ESTILO=praia, vai só às daquele estilo: sitio, vila e cidade são as mais perto do meio do mundo.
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
			conferirComOJogo(palco);
		}
		Map<Vila, double[]> todas = null;
		for (String qual : System.getenv().getOrDefault("GALETO_VILA", estilo == null ? "ladeira,agua,mata,cidade" : "sitio,vila,cidade").split(",")) {
			final Vila v;
			if (estilo != null && List.of("sitio", "vila", "cidade").contains(qual))
				v = doEstilo(palco, qual, estilo);
			else {
				if (todas == null)
					todas = levantar(palco, estilo);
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

	/** As vilas de uma região grande (todas, ou as de um estilo), com o quanto o chão sobe e desce em cada uma, e quanto dela cai em água e em mata. */
	private static Map<Vila, double[]> levantar(Palco palco, String estilo) {
		final Map<Vila, double[]> l = new LinkedHashMap<>();
		for (int x = -4000; x <= 4000; x += 800)
			for (int z = -4000; z <= 4000; z += 800) {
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
		return todas.entrySet().stream().filter(e -> e.getKey().tamanho().equals(tamanho)).max(Comparator.comparingDouble(e -> e.getValue()[por])).orElseThrow(() -> new AssertionError("não há " + tamanho + " na região")).getKey();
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
		final VilaCena.Lugar l = palco.noServidor(p -> { // por baixo dela pode haver outra construção de peças do Minecraft
			final Registry<Structure> todas = p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE);
			final StructureStart s = ((ServerLevel) p.level()).structureManager().startsForStructure(new ChunkPos(c), t -> todas.wrapAsHolder(t).is(VILAS)).getFirst();
			final BoundingBox b = s.getBoundingBox();
			return new VilaCena.Lugar(v.tamanho(), c, b, ((PoolElementStructurePiece) s.getPieces().getFirst()).getRotation());
		});
		palco.conferirIgual(0, palco.noServidor(p -> EstruturasCena.marcas((ServerLevel) p.level(), new ChunkPos(c), raio)), nome + ": blocos de montagem esquecidos");
		final int[] agua = agua(palco, l);
		VilaCena.naPraca(palco, l);
		palco.conferirIgual(List.of(), VilaCena.malPostos(palco, l), nome + ": ninguém mal posto ao chegar");
		VilaCena.tudoSeAlcanca(palco, l);
		Relogio.acelerar(palco, 600);
		palco.conferirIgual(List.of(), VilaCena.malPostos(palco, l), nome + ": ninguém mal posto meio minuto depois");
		palco.conferirIgual(List.of(), VilaCena.umNoOutro(palco), nome + ": ninguém no lugar de outro");
		final int[] depois = agua(palco, l);
		palco.log(nome + ": água parada " + agua[0] + " e depois " + depois[0] + "; correndo " + agua[1] + " e depois " + depois[1]);
		palco.conferir(depois[1] <= agua[1] + 12, nome + ": a água não escorre pela vila");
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

	/** Água parada e água correndo dentro da vila. */
	private static int[] agua(Palco palco, VilaCena.Lugar l) {
		return palco.noServidor(p -> {
			final int[] n = new int[2];
			for (BlockPos b : BlockPos.betweenClosed(l.caixa().minX(), l.caixa().minY(), l.caixa().minZ(), l.caixa().maxX(), l.praca().getY() + 12, l.caixa().maxZ())) {
				final FluidState f = p.level().getFluidState(b);
				if (!f.isEmpty())
					n[f.isSource() ? 0 : 1]++;
			}
			return n;
		});
	}
}
