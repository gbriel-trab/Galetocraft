package br.galetocraft.client.evento;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.tela.TelaTrio;
import br.galetocraft.evento.Trio;
import br.galetocraft.evento.TrioRegras;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O que caiu do saco furado: montinhos de grão no chão, da porteira da vila até o esconderijo do Trio, só para quem foi atrás deles. Não é item nem
 * bloco, e não aparece no mapa: a graça é seguir com os olhos.
 */
public final class TrioNaTela {
	private static final Identifier GRAO = GaletocraftMod.id("textures/misc/grao.png");
	/** Até onde se veem, em blocos, e quantos por tick procuram o próprio chão: o terreno muda, e os de longe ainda não chegaram. */
	private static final double VISTA = 56;
	private static final int OLHA = 6;
	/** Quantos grãos tem cada montinho, até onde se espalham e o tamanho de um deles, em blocos. */
	private static final int GRAOS = 14;
	private static final double ESPALHA = 0.46;
	private static final float TAMANHO = 1.4f / 16;

	/** Um punhado que caiu: por onde a linha passa e onde cada grão parou. */
	private static final class Monte {
		final Vec3 onde;
		final int qual;
		List<Vec3> graos = List.of();
		int luz;

		Monte(Vec3 onde, int qual) {
			this.onde = onde;
			this.qual = qual;
		}

		/** Cada grão acha o próprio chão; dentro da água não fica nenhum. */
		void assentar(ClientLevel mundo) {
			final List<Vec3> l = new ArrayList<>();
			for (int i = 0; i < GRAOS; i++) {
				final double volta = qual * 1.7 + i * 2.39996, longe = ESPALHA * Math.sqrt((i + 0.4) / GRAOS) * (0.7 + 0.6 * Mth.frac((qual + i) * 0.618f));
				final Vec3 g = onde.add(Math.cos(volta) * longe, 0, Math.sin(volta) * longe);
				final BlockHitResult chao = mundo.clip(new ClipContext(g.add(0, 2.6, 0), g.subtract(0, 3.4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, Minecraft.getInstance().player));
				if (chao.getType() == HitResult.Type.BLOCK && chao.getDirection() == Direction.UP && !chao.isInside() && mundo.getFluidState(chao.getBlockPos()).isEmpty())
					l.add(chao.getLocation().add(0, neve(mundo, chao), 0));
			}
			graos = l;
			luz = LevelRenderer.getLightColor(mundo, BlockPos.containing(onde.add(0, l.isEmpty() ? 0.2 : l.getFirst().y - onde.y + 0.2, 0)));
		}

		/** Uma camada fina de neve não segura ninguém, mas o grão fica em cima dela. */
		private static double neve(ClientLevel mundo, BlockHitResult chao) {
			final BlockPos cima = BlockPos.containing(chao.getLocation().add(0, 0.01, 0));
			final double alto = mundo.getBlockState(cima).is(net.minecraft.world.level.block.Blocks.SNOW) ? mundo.getBlockState(cima).getShape(mundo, cima).max(Direction.Axis.Y) : 0;
			return Math.max(0, cima.getY() + alto - chao.getLocation().y);
		}
	}

	private static final List<Monte> MONTES = new ArrayList<>();
	private static int cor, vez;
	/** O plano que espera a hora de aparecer: quem está com outra tela aberta termina primeiro. */
	private static Trio.Contar plano;

	private TrioNaTela() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Trio.Rastro.TIPO, (r, ctx) -> receber(r));
		ClientPlayNetworking.registerGlobalReceiver(Trio.Pedido.TIPO, (p, ctx) -> ctx.client().setScreen(TelaConversa.celeiro(p)));
		ClientPlayNetworking.registerGlobalReceiver(Trio.Contar.TIPO, (c, ctx) -> plano = c);
		ClientTickEvents.END_CLIENT_TICK.register(TrioNaTela::tick);
		WorldRenderEvents.BEFORE_ENTITIES.register(TrioNaTela::desenhar);
		AoSair.registrar(() -> {
			MONTES.clear();
			plano = null;
		});
	}

	private static void receber(Trio.Rastro r) {
		MONTES.clear();
		cor = 0xFF000000 | r.cor();
		double falta = 0;
		for (int i = 1; i < r.pontos().size(); i++) {
			final Vec3 a = Vec3.atBottomCenterOf(r.pontos().get(i - 1)), b = Vec3.atBottomCenterOf(r.pontos().get(i));
			final double longe = a.distanceTo(b);
			for (; falta < longe; falta += TrioRegras.N.grao())
				MONTES.add(new Monte(a.lerp(b, falta / longe), MONTES.size()));
			falta -= longe;
		}
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.isPaused())
			return;
		if (plano != null && TelaTrio.mostrar(plano))
			plano = null;
		if (MONTES.isEmpty() || mc.level.dimension() != Level.OVERWORLD)
			return;
		// os de perto se assentam de novo de tempos em tempos: alguém pode ter mexido no chão
		for (int i = 0, olhou = 0; i < MONTES.size() && olhou < OLHA; i++) {
			final Monte m = MONTES.get(vez = (vez + 1) % MONTES.size());
			if (perto(m, mc.player.position()) && mc.level.isLoaded(BlockPos.containing(m.onde))) {
				m.assentar(mc.level);
				olhou++;
			}
		}
	}

	private static boolean perto(Monte m, Vec3 daqui) {
		return m.onde.distanceToSqr(daqui) < VISTA * VISTA;
	}

	private static void desenhar(WorldRenderContext ctx) {
		final ClientLevel mundo = Minecraft.getInstance().level;
		if (MONTES.isEmpty() || mundo == null || mundo.dimension() != Level.OVERWORLD)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos;
		ctx.commandQueue().submitCustomGeometry(ctx.matrices(), RenderTypes.entityCutoutNoCull(GRAO), (pose, v) -> {
			for (Monte m : MONTES)
				if (perto(m, camera))
					for (int i = 0; i < m.graos.size(); i++)
						grao(pose, v, m.graos.get(i).subtract(camera), m.qual * GRAOS + i, m.luz);
		});
	}

	/** Um grão deitado: uma caixinha virada para qualquer lado. A textura tem um por coluna de 4 pixels: em cima o topo, embaixo o lado. Vista do avesso, a face sai escura. */
	private static void grao(PoseStack.Pose pose, VertexConsumer v, Vec3 onde, int i, int luz) {
		final float t = TAMANHO * (0.8f + 0.4f * Mth.frac(i * 0.37f)), volta = i * 1.7f, c = Mth.cos(volta) * t * 0.7f, s = Mth.sin(volta) * t * 0.7f, alto = t * 0.6f, u = i % 4 / 4f;
		final float[][] q = { { -c + s, -s - c }, { c + s, s - c }, { c - s, s + c }, { -c - s, -s + c } };
		final float x = (float) onde.x, y = (float) onde.y, z = (float) onde.z;
		for (int k = 3; k >= 0; k--)
			ponta(pose, v, x + q[k][0], y + alto, z + q[k][1], u + (k == 1 || k == 2 ? 0.25f : 0), k < 2 ? 0 : 0.5f, luz, 0, 1, 0);
		for (int lado = 0; lado < 4; lado++) {
			final float[] a = q[lado], b = q[(lado + 1) % 4];
			final float nx = (a[0] + b[0]) / t, nz = (a[1] + b[1]) / t;
			ponta(pose, v, x + a[0], y + alto, z + a[1], u, 0.5f, luz, nx, 0, nz);
			ponta(pose, v, x + b[0], y + alto, z + b[1], u + 0.25f, 0.5f, luz, nx, 0, nz);
			ponta(pose, v, x + b[0], y, z + b[1], u + 0.25f, 1, luz, nx, 0, nz);
			ponta(pose, v, x + a[0], y, z + a[1], u, 1, luz, nx, 0, nz);
		}
	}

	private static void ponta(PoseStack.Pose pose, VertexConsumer v, float x, float y, float z, float tu, float tv, int luz, float nx, float ny, float nz) {
		v.addVertex(pose, x, y, z).setColor(cor).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, nx, ny, nz);
	}

	// ---------------------------------------------------------------- para as provas

	/** Quantos montinhos a até tantos blocos de quem joga ainda não acharam o chão. */
	public static int testeNoAr(double raio) {
		final Vec3 daqui = Minecraft.getInstance().player.position();
		return (int) MONTES.stream().filter(m -> m.onde.closerThan(daqui, raio) && m.graos.isEmpty()).count();
	}

	/** Quantos montinhos há, e quantos já acharam o chão. */
	public static int[] testeMontes() {
		return new int[] { MONTES.size(), (int) MONTES.stream().filter(m -> !m.graos.isEmpty()).count() };
	}
}
