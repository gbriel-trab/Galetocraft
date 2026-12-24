package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * GALETO_MUNDO=normal: o mapa em chão de verdade (floresta, neve, areia, mangue e mar), de dia e de noite, com todos os galetos
 * em volta. Confere que eles se leem em qualquer chão pelas fotos, e quanto a varredura custa enquanto o mundo chega.
 */
public final class MapaFotosCena implements CenaNoJogo {
	private record Lugar(String nome, ResourceKey<Biome> bioma) {}

	private static final List<Lugar> LUGARES = List.of(new Lugar("floresta", Biomes.DARK_FOREST), new Lugar("neve", Biomes.SNOWY_PLAINS), new Lugar("serra", Biomes.WINDSWEPT_HILLS),
			new Lugar("mangue", Biomes.MANGROVE_SWAMP), new Lugar("praia", Biomes.BEACH));

	private static final List<Especie> ESPECIES = Lists.newArrayList(DadosGaletocraft.get().especies());

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final int longe = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> MapaCena.normal());
		MapaCena.longe(palco, 8);
		palco.comando("gamemode spectator @p");
		MapaCena.conhece(palco, ESPECIES.stream().filter(e -> e.numero() % 5 != 0).map(Especie::id).toArray(String[]::new));
		int de = 0;
		for (Lugar l : LUGARES) {
			final BlockPos onde = achar(l);
			palco.conferir(onde != null, "há " + l.nome() + " neste mundo");
			if (onde == null)
				continue;
			visitar(l, onde, de);
			de += 5;
		}
		palco.semNinguem();
		MapaCena.longe(palco, longe);
		palco.comando("gamemode survival @p");
		palco.comando("time set noon");
	}

	private BlockPos achar(Lugar l) {
		return palco.noServidor(p -> {
			final Pair<BlockPos, Holder<Biome>> dele = ((ServerLevel) p.level()).findClosestBiome3d(b -> b.is(l.bioma()), BlockPos.ZERO.atY(80), 6400, 32, 64);
			return dele == null ? null : dele.getFirst();
		});
	}

	private void visitar(Lugar l, BlockPos onde, int de) {
		MapaCusto.TIQUE.zerar();
		palco.comando("tp @p " + onde.getX() + ".5 120 " + onde.getZ() + ".5 180 20");
		// gerar mundo de verdade pede todo o tempo que sobra do tique: com o relógio bem devagar, sobra
		palco.fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(3));
		final boolean chegou = palco.esperarAte(900, () -> palco.noCliente(mc -> Mapa.chaoEmDia() && Mapa.visto(onde.getX() - 100, onde.getZ() - 100) && Mapa.visto(onde.getX() + 100, onde.getZ() + 100)
				&& Mapa.visto(onde.getX() + 100, onde.getZ() - 100) && Mapa.visto(onde.getX() - 100, onde.getZ() + 100)));
		palco.fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(20));
		palco.conferir(chegou, l.nome() + ": o chão em volta está no mapa");
		palco.log(l.nome() + ": o tique do mapa enquanto o mundo chegava: " + MapaCusto.TIQUE);
		palco.conferir(MapaCusto.TIQUE.quaseSempre() < 2, l.nome() + ": pintar o chão que chega gasta menos de 2 ms por tique");
		palco.comando("tp @p " + onde.getX() + ".5 " + (chao(onde.getX(), onde.getZ()) + 4) + " " + onde.getZ() + ".5 180 10");
		for (int i = 0; i < 12; i++) {
			final double giro = i * 2.4, raio = 10 + 5 * i;
			final int x = onde.getX() + (int) (raio * Math.cos(giro)), z = onde.getZ() + (int) (raio * Math.sin(giro));
			final String especie = ESPECIES.get((de + i) % ESPECIES.size()).id();
			palco.comando("summon galetocraft:" + especie + " " + x + ".5 " + chao(x, z) + " " + z + ".5 {NoAI:1b}");
		}
		palco.esperar(40);
		palco.conferir(palco.noCliente(mc -> Mapa.radar().vistos().size()) >= 10, l.nome() + ": os galetos estão no mapa: " + palco.noCliente(mc -> Mapa.radar().vistos().size()));
		palco.foto(l.nome() + "_dia");
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(40);
		palco.foto(l.nome() + "_grande");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("time set midnight");
		palco.esperar(60);
		palco.foto(l.nome() + "_noite");
		palco.comando("time set noon");
		if (l == LUGARES.getFirst())
			janelas();
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(GaloEntity::discard));
		palco.esperar(20);
	}

	/** Os outros tamanhos de janela: a de 1280 por 720 e a cheia. */
	private void janelas() {
		for (int[] t : new int[][] { { 1280, 720 }, { 1920, 1080 }, { 640, 480 } }) {
			palco.contexto.getInput().resizeWindow(t[0], t[1]);
			palco.esperar(20);
			palco.log("janela de " + t[0] + " por " + t[1] + ": " + palco.noCliente(mc -> Mapinha.zoom() + ", " + Mapinha.alcance() + " blocos, moldura de " + Mapinha.lado()));
			palco.foto("janela_" + t[0]);
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaMapa()));
			palco.esperar(40);
			palco.foto("janela_" + t[0] + "_grande");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(10);
	}

	private int chao(int x, int z) {
		return palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
	}
}
