package br.galetocraft.client.obra;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Postos;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * As áreas marcadas, no próprio mundo. Enquanto se cava ou se levanta o muro, estacas com corda e bandeirinhas em volta; na roça e no
 * mato, que não acabam, só uma bandeira em cada canto. Ao marcar, a caixa inteira do que vai ser feito.
 */
final class AreaNoMundo {
	private static final double SE_VE = 80;
	private static final int OLHA = 10;
	private static final float GROSSURA = 3;

	/** O que se desenha de uma área: a caixa dela, as estacas já no chão e a cor. */
	private record Marca(Area area, boolean corda, List<Cercado.Estaca> estacas) {}

	private static final Map<BlockPos, Marca> MARCAS = new HashMap<>();
	private static @Nullable Marca nova;
	private static int tiques;

	private AreaNoMundo() {}

	static void esquecer() {
		MARCAS.clear();
		nova = null;
	}

	static void tique(Minecraft mc) {
		if (mc.level == null || mc.player == null)
			return;
		tiques++;
		final Area a = Demarcar.area();
		if (a == null)
			nova = null;
		else {
			if (nova == null || !nova.area.equals(a) || tiques % OLHA == 0)
				nova = marca(mc, a, true);
			aVista(a);
		}
		if (tiques % OLHA != 0)
			return;
		final List<BlockPos> tem = new ArrayList<>();
		for (var p : Postos.noCliente())
			if (p instanceof Estaca e && e.getLevel() == mc.level && e.area() != null && !e.pronta() && !e.getBlockPos().equals(Demarcar.estaca())
					&& e.getBlockPos().closerToCenterThan(mc.player.position(), SE_VE)) {
				tem.add(e.getBlockPos());
				MARCAS.put(e.getBlockPos(), marca(mc, e.area(), e.area().faina().acaba()));
			}
		MARCAS.keySet().retainAll(tem);
	}

	private static Marca marca(Minecraft mc, Area a, boolean corda) {
		return new Marca(a, corda, Cercado.estacas(mc.level, chao(a), corda));
	}

	/** As estacas ficam no chão da área, e não no fundo do buraco nem no alto do muro. */
	private static BoundingBox chao(Area a) {
		return new BoundingBox(a.x0(), a.y(), a.z0(), a.x1(), a.y(), a.z1());
	}

	/** A caixa do que vai ser cavado ou levantado, visível mesmo por baixo da terra. */
	private static void aVista(Area a) {
		final BoundingBox c = a.aVista();
		final int cor = a.faina().cor() & 0xFFFFFF;
		final AABB caixa = AABB.of(c);
		if (a.faina() == Faina.CONSTRUIR && a.medida() > 0) { // o muro é oco
			final double x0 = caixa.minX, x1 = caixa.maxX, z0 = caixa.minZ, z1 = caixa.maxZ, y0 = caixa.minY, y1 = caixa.maxY;
			for (AABB lado : List.of(new AABB(x0, y0, z0, x1, y1, z0 + 1), new AABB(x0, y0, z1 - 1, x1, y1, z1), new AABB(x0, y0, z0 + 1, x0 + 1, y1, z1 - 1), new AABB(x1 - 1, y0, z0 + 1, x1, y1, z1 - 1)))
				if (lado.getXsize() > 0 && lado.getZsize() > 0)
					Gizmos.cuboid(lado, GizmoStyle.fill(0x48000000 | cor));
		} else
			Gizmos.cuboid(caixa.inflate(0.01), GizmoStyle.fill((a.faina().acaba() ? 0x38000000 : 0x28000000) | cor));
		Gizmos.cuboid(caixa.inflate(0.02), GizmoStyle.stroke(0xFF000000 | cor, GROSSURA)).setAlwaysOnTop();
	}

	static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || MARCAS.isEmpty() && nova == null)
			return;
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final Tracos t = new Tracos(ctx.matrices().last(), ctx.consumers().getBuffer(RenderTypes.debugQuads()), olhos);
		final double tempo = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Marca m : MARCAS.values())
			desenhar(t, m, tempo);
		if (nova != null)
			desenhar(t, nova, tempo);
	}

	private static void desenhar(Tracos t, Marca m, double tempo) {
		final int cor = m.area.faina().cor();
		Cercado.estacas(t, m.estacas);
		if (m.corda) {
			Cercado.cordas(t, m.estacas);
			Cercado.bandeirinhas(t, m.estacas, cor, tempo);
		} else
			Cercado.bandeiras(t, m.estacas, cor, tempo);
	}

	/** Para as cenas de teste: de quantas áreas se veem as estacas. */
	static int testeMarcas() {
		return MARCAS.size();
	}
}
