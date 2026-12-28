package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mato.AcessoMato;
import br.galetocraft.mato.Bravos;
import br.galetocraft.spawn.Visitas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * O mundo de verdade (GALETO_MUNDO=normal): quantos ninhos nascem e onde, e quem aparece na caverna, no Nether e no Fim.
 * GALETO_PARTE=nether,fim roda só algumas partes.
 */
public final class SobrevivenciaMundoCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PARTE", "").split(",")).filter(s -> !s.isEmpty()).toList();
	private static final int RAIO = 80;
	private Palco palco;

	private boolean quer(String parte) {
		return SO.isEmpty() || SO.contains(parte);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamemode survival @p");
		palco.comando("gamerule spawn_mobs true"); // o mundo de teste nasce sem
		palco.comando("difficulty normal");
		palco.comando("effect give @p resistance infinite 5 true");
		palco.comando("effect give @p fire_resistance infinite 1 true");
		palco.bando("cocorrego:20");
		if (quer("superficie"))
			superficie();
		if (quer("caverna"))
			caverna();
		if (quer("nether"))
			nether();
		if (quer("fim"))
			fim();
	}

	private void ir(String mundo, int x, int y, int z) {
		palco.comando("execute in minecraft:" + mundo + " run forceload add " + (x - RAIO) + " " + (z - RAIO) + " " + (x + RAIO) + " " + (z + RAIO));
		palco.comando("gamemode spectator @p");
		palco.comando("execute in minecraft:" + mundo + " run tp @p " + x + " " + y + " " + z);
		palco.chegar();
		palco.carregar(x - RAIO, z - RAIO, x + RAIO, z + RAIO);
		palco.esperar(60); // o Minecraft só anota os pontos (os ninhos) uns ticks depois de o terreno ficar pronto
	}

	private void sair(String mundo) {
		palco.comando("execute in minecraft:" + mundo + " run forceload remove all");
	}

	private Map<String, Integer> contar() {
		return palco.noServidor(p -> AcessoMato.ninhos(p, RAIO));
	}

	/** Ao lado deste ninho, no chão, olhando para ele; false se não há onde ficar de pé. */
	private boolean aoLado(BlockPos ninho) {
		final BlockPos pe = palco.noServidor(p -> {
			for (int longe = 3; longe >= 1; longe--)
				for (Direction d : Direction.Plane.HORIZONTAL) {
					final BlockPos b = ninho.relative(d, longe);
					if (p.level().getBlockState(b).isAir() && p.level().getBlockState(b.above()).isAir() && p.level().getBlockState(b.below()).isFaceSturdy(p.level(), b.below(), Direction.UP))
						return b;
				}
			return null;
		});
		if (pe == null)
			return false;
		palco.comando("gamemode survival @p");
		AjudaNoPalco.em(palco, Vec3.atBottomCenterOf(pe), ninho.getCenter());
		return true;
	}

	/** Vai até o primeiro ninho que serve e fotografa. */
	private boolean verUm(String foto, java.util.function.BiPredicate<ServerLevel, BlockPos> qual) {
		final List<BlockPos> l = palco.noServidor(p -> AcessoMato.achar(p, RAIO).stream().filter(b -> qual.test((ServerLevel) p.level(), b))
				.sorted(Comparator.comparingDouble(b -> b.distSqr(p.blockPosition()))).toList());
		for (BlockPos b : l)
			if (aoLado(b)) {
				palco.chegar();
				palco.esperar(30);
				palco.foto(foto);
				palco.log(foto + ": ninho em " + b.toShortString());
				return true;
			}
		return false;
	}

	/** Fica ali estes minutos e conta quem chegou. */
	private void quemVem(String foto, String onde, int minutos, int minimo) {
		final Map<String, Integer> quem = new TreeMap<>();
		final java.util.Set<java.util.UUID> vistos = new java.util.HashSet<>();
		final int[] bravos = { 0 }, comuns = { 0 };
		final boolean[] tirou = { false };
		for (int parte = 0; parte < minutos * 6; parte++) {
			Relogio.acelerar(palco, 200);
			palco.fazerNoServidor(p -> {
				p.setHealth(20);
				p.getFoodData().setFoodLevel(20);
				for (GaloEntity g : Palco.galetos(p))
					if (g.getTags().contains(Visitas.MARCA) && vistos.add(g.getUUID())) {
						quem.merge(g.especie(), 1, Integer::sum);
						if (Bravos.deBriga(DadosGaletocraft.get().especie(g.especie())))
							comuns[0]++;
						if (g.bravo())
							bravos[0]++;
					}
			});
			final boolean aVista = palco.noServidor(p -> Palco.galetos(p).stream().anyMatch(g -> g.distanceTo(p) < 14 && p.hasLineOfSight(g)));
			if (aVista && !tirou[0]) {
				palco.fazerNoServidor(p -> Palco.galetos(p).stream().filter(g -> g.distanceTo(p) < 14 && p.hasLineOfSight(g)).findFirst()
						.ifPresent(g -> {
							p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
							p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
						}));
				palco.esperar(4);
				palco.foto(foto);
				tirou[0] = true;
			}
		}
		palco.log(onde + ", " + minutos + " minutos: " + quem + ", bravos " + bravos[0] + " de " + comuns[0] + " comuns");
		palco.conferir(vistos.size() >= minimo, onde + " tem quem apareça: " + quem);
	}

	private void superficie() {
		int total = 0;
		final Map<String, Integer> soma = new TreeMap<>();
		final int[][] lugares = { { 0, 0 }, { 900, 0 }, { 0, 1200 }, { -1400, -700 } };
		boolean foto = false, fundo = false;
		for (int[] l : lugares) {
			ir("overworld", l[0], 150, l[1]);
			final Map<String, Integer> aqui = contar();
			palco.log("ninhos em volta de " + l[0] + " " + l[1] + " (" + (2 * RAIO + 1) + " blocos de lado): " + aqui);
			aqui.forEach((k, v) -> soma.merge(k, v, Integer::sum));
			total += aqui.values().stream().mapToInt(i -> i).sum();
			if (!foto)
				foto = verUm("1_ninho_na_superficie", (m, b) -> m.canSeeSky(b));
			if (!fundo)
				fundo = verUm("1_ninho_na_caverna", (m, b) -> b.getY() < 40);
			sair("overworld");
		}
		palco.log("por área de 161×161 blocos: " + soma + ", " + total + " em " + lugares.length + " áreas");
		palco.conferir(foto, "há ninho a céu aberto");
		palco.conferir(fundo, "há ninho na caverna");
	}

	private void caverna() {
		ir("overworld", 0, 150, 0);
		palco.conferir(verUm("2_caverna", (m, b) -> b.getY() < 0), "há ninho no fundo");
		palco.comando("effect give @p night_vision infinite 0 true");
		quemVem("2_caverna_quem", "no fundo da caverna", 6, 2);
		palco.comando("effect clear @p night_vision");
		sair("overworld");
	}

	private void nether() {
		ir("the_nether", 0, 120, 0);
		palco.log("ninhos no Nether: " + contar());
		palco.conferir(!contar().isEmpty(), "o Nether tem ninho");
		palco.conferir(verUm("3_nether", (m, b) -> true), "dá para chegar a um ninho do Nether");
		quemVem("3_nether_quem", "no Nether", 6, 3);
		sair("the_nether");
	}

	private void fim() {
		ir("the_end", 1300, 100, 0);
		palco.log("ninhos no Fim: " + contar());
		palco.conferir(!contar().isEmpty(), "o Fim tem ninho");
		palco.conferir(verUm("4_fim", (m, b) -> true), "dá para chegar a um ninho do Fim");
		quemVem("4_fim_quem", "no Fim", 6, 3);
		sair("the_end");
	}
}
