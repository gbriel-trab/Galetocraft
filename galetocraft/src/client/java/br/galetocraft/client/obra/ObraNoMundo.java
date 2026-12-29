package br.galetocraft.client.obra;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import br.galetocraft.trabalho.base.Postos;
import br.galetocraft.trabalho.obra.Encaixe;
import br.galetocraft.trabalho.obra.Fase;
import br.galetocraft.trabalho.obra.Planta;
import br.galetocraft.trabalho.obra.Prancheta;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A obra em andamento, no próprio mundo: quatro estacas com corda em volta do terreno, para quem passar saber, e, para quem é dono, o
 * que vem a seguir, meio transparente: as duas próximas camadas.
 */
final class ObraNoMundo {
	/** De quão longe se veem as estacas e o que vem a seguir, e de quantos em quantos ticks se olha o que já foi posto. */
	private static final double SE_VE = 96, DE_PERTO = 40;
	private static final int OLHA = 10;
	private static final int SEGUIR = 0x70FFFFFF;

	/** O que o dono vê de uma obra dele: os blocos das próximas camadas, já montados. */
	private static final class Seguir {
		private final Encaixe casa;
		private List<Integer> faltam = List.of();
		private @Nullable Malha pronta;
		private @Nullable CompletableFuture<Malha> fazendo;

		private Seguir(Encaixe casa) {
			this.casa = casa;
		}
	}

	private static final Map<BlockPos, Seguir> SEGUIR_POR = new HashMap<>();
	private static final Map<BlockPos, List<Cercado.Estaca>> ESTACAS = new HashMap<>();
	private static int tiques;

	private ObraNoMundo() {}

	static void esquecer() {
		SEGUIR_POR.clear();
		ESTACAS.clear();
	}

	/** As pranchetas com obra que se veem daqui. */
	private static List<Prancheta> obras(Minecraft mc) {
		final List<Prancheta> l = new ArrayList<>();
		for (var p : Postos.noCliente())
			if (p instanceof Prancheta o && o.getLevel() == mc.level && o.vista() != null && o.vista().fase().emObra() && o.vista().casa().meio().closerThan(mc.player.position(), SE_VE))
				l.add(o);
		return l;
	}

	static void tique(Minecraft mc) {
		if (mc.level == null || mc.player == null || ++tiques % OLHA != 0)
			return;
		final List<Prancheta> obras = obras(mc);
		final List<BlockPos> onde = obras.stream().map(Prancheta::getBlockPos).toList();
		ESTACAS.keySet().retainAll(onde);
		SEGUIR_POR.keySet().retainAll(onde);
		for (Prancheta p : obras) {
			final Encaixe casa = p.vista().casa();
			ESTACAS.put(p.getBlockPos(), Cercado.estacas(mc.level, casa.caixa(), false));
			if (!p.ehDe(mc.player) || p.vista().fase() != Fase.LEVANTAR || !casa.meio().closerThan(mc.player.position(), DE_PERTO)) {
				SEGUIR_POR.remove(p.getBlockPos());
				continue;
			}
			final Seguir s = SEGUIR_POR.compute(p.getBlockPos(), (k, v) -> v == null || !v.casa.equals(casa) ? new Seguir(casa) : v);
			seguir(mc, s);
		}
	}

	private static void seguir(Minecraft mc, Seguir s) {
		if (s.fazendo != null) {
			if (!s.fazendo.isDone())
				return;
			s.pronta = s.fazendo.join();
			s.fazendo = null;
		}
		final List<Integer> faltam = proximas(mc.level, s.casa);
		if (faltam.equals(s.faltam) || s.pronta != null && s.faltam.containsAll(faltam)) // o que já foi posto some sozinho ao desenhar
			return;
		s.faltam = faltam;
		final Biome bioma = mc.level.getBiome(BlockPos.containing(s.casa.meio())).value();
		s.fazendo = CompletableFuture.supplyAsync(() -> montar(s.casa, faltam, bioma), Util.backgroundExecutor());
	}

	/** Os lugares da planta que ainda faltam na camada mais baixa em que falta algum, e na de cima dela. */
	static List<Integer> proximas(Level mundo, Encaixe casa) {
		final Planta planta = casa.planta();
		final int area = planta.largura() * planta.fundo();
		final List<Integer> l = new ArrayList<>();
		int camada = Integer.MAX_VALUE;
		for (Planta.Passo passo : planta.passos())
			for (int i : passo.lugares()) {
				if (i / area > (camada == Integer.MAX_VALUE ? camada : camada + 1) || Planta.igual(mundo.getBlockState(casa.onde(i)), casa.estado(i)))
					continue;
				camada = Math.min(camada, i / area);
				l.add(i);
			}
		final int ate = camada + 1;
		l.removeIf(i -> i / area > ate);
		return l;
	}

	private static Malha montar(Encaixe casa, List<Integer> faltam, Biome bioma) {
		final int altura = casa.planta().altura();
		final Malha.Mesa m = new Malha.Mesa(casa.emX(), altura, casa.emZ(), bioma);
		for (int i : faltam) {
			final BlockPos p = casa.onde(i).subtract(casa.canto());
			m.por(p.getX(), p.getY(), p.getZ(), casa.estado(i));
		}
		return Malha.de(m, casa.emX(), altura, casa.emZ());
	}

	static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || ESTACAS.isEmpty())
			return;
		SEGUIR_POR.forEach((onde, s) -> {
			if (s.pronta != null) {
				final BlockPos canto = s.casa.canto();
				final int l = s.casa.emX(), f = s.casa.emZ();
				final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
				Fantasma.casa(ctx, s.pronta, canto, SEGUIR, i -> {
					final BlockState ali = mc.level.getBlockState(p.setWithOffset(canto, i % l, i / (l * f), i / l % f));
					return ali.canBeReplaced() || ali.isAir();
				});
			}
		});
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final Tracos t = new Tracos(ctx.matrices().last(), ctx.consumers().getBuffer(RenderTypes.debugQuads()), olhos);
		for (List<Cercado.Estaca> l : ESTACAS.values()) {
			Cercado.estacas(t, l);
			Cercado.cordas(t, l);
		}
	}

	/** Para as cenas de teste: de quantas obras se veem as estacas, e quantos blocos o dono vê que vêm a seguir. */
	static int testeEstacas() {
		return ESTACAS.size();
	}

	static int testeSeguir() {
		return SEGUIR_POR.values().stream().mapToInt(s -> s.faltam.size()).sum();
	}
}
