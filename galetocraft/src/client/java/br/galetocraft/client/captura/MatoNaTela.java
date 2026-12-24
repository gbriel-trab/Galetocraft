package br.galetocraft.client.captura;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CafeCoado;
import br.galetocraft.captura.CoisasDoMato;
import br.galetocraft.captura.QuireraGoal;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mundo.PenasDouradas;
import com.google.common.collect.Ordering;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** O que as coisas do mato mostram: os grãos da quirera no chão, as penas que o Apito solta e quanto falta do Café Coado. */
public final class MatoNaTela {
	private static final Identifier MILHO = GaletocraftMod.id("textures/misc/milho.png");
	/** Quantos grãos caem, e o tamanho de cada um em blocos. */
	private static final int GRAOS = 30;
	private static final float GRAO = 1 / 16f;

	/** Um punhado no chão: onde cada grão parou, e desde quando estão ali ou sendo comidos. */
	private static final class Punhado {
		final Vec3 onde;
		final List<Vec3> graos = new ArrayList<>();
		int idade;
		boolean comendo;

		Punhado(ClientLevel mundo, Vec3 onde) {
			this.onde = onde;
			for (int i = 0; i < GRAOS; i++) {
				final double volta = i * 2.39996, longe = 0.11 * Math.sqrt(i + 0.6) * (0.85 + 0.3 * Mth.frac(i * 0.618f));
				final Vec3 g = onde.add(Math.cos(volta) * longe, 0, Math.sin(volta) * longe);
				// cada grão acha o próprio chão: na beira de um degrau ele cai
				final BlockHitResult chao = mundo.clip(new ClipContext(g.add(0, 0.6, 0), g.subtract(0, 1.4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
				if (chao.getType() == HitResult.Type.BLOCK && chao.getDirection() == Direction.UP)
					this.graos.add(chao.getLocation());
			}
		}
	}

	private static final List<Punhado> PUNHADOS = new ArrayList<>();

	private MatoNaTela() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(CoisasDoMato.Milho.TIPO, (m, ctx) -> milho(ctx.client().level, m));
		ClientPlayNetworking.registerGlobalReceiver(CoisasDoMato.Apito.TIPO, (a, ctx) -> {
			PenasDouradas.apontar(a.onde());
			Mapa.destacar(a.galeto(), a.noMapa());
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level != null && !mc.isPaused())
				PUNHADOS.removeIf(p -> ++p.idade > (p.comendo ? QuireraGoal.COME : QuireraGoal.ESPERA));
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(MatoNaTela::desenhar);
		HudElementRegistry.attachElementAfter(VanillaHudElements.STATUS_EFFECTS, GaletocraftMod.id("tempo_do_cafe"), MatoNaTela::tempoDoCafe);
		AoSair.registrar(PUNHADOS::clear);
	}

	/** Quantos grãos ainda se veem no chão. Para as cenas de teste. */
	public static int graos() {
		return PUNHADOS.stream().mapToInt(MatoNaTela::sobram).sum();
	}

	private static void milho(ClientLevel mundo, CoisasDoMato.Milho m) {
		Punhado p = PUNHADOS.stream().filter(x -> x.onde.distanceToSqr(m.onde()) < 0.01).findFirst().orElse(null);
		if (p == null)
			PUNHADOS.add(p = new Punhado(mundo, m.onde()));
		p.comendo = m.comendo();
		p.idade = 0;
	}

	/** Comidos um a um; se ninguém vem, somem nos últimos dois segundos. */
	private static int sobram(Punhado p) {
		final float parte = p.comendo ? 1 - (float) p.idade / QuireraGoal.COME : Math.min(1, (QuireraGoal.ESPERA - p.idade) / 40f);
		return Mth.ceil(p.graos.size() * parte);
	}

	private static void desenhar(WorldRenderContext ctx) {
		final ClientLevel mundo = Minecraft.getInstance().level;
		if (PUNHADOS.isEmpty() || mundo == null)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos;
		for (Punhado p : PUNHADOS) {
			final int luz = LevelRenderer.getLightColor(mundo, BlockPos.containing(p.onde.add(0, 0.1, 0))), sobram = sobram(p);
			ctx.commandQueue().submitCustomGeometry(ctx.matrices(), RenderTypes.entityCutoutNoCull(MILHO), (pose, v) -> {
				for (int i = 0; i < sobram; i++)
					grao(pose, v, p.graos.get(i).subtract(camera), i, luz);
			});
		}
	}

	/** Um grão: uma caixinha virada para qualquer lado. A textura tem um grão por coluna de 4 pixels: em cima o topo, embaixo o lado. */
	private static void grao(PoseStack.Pose pose, VertexConsumer v, Vec3 onde, int i, int luz) {
		final float volta = i * 1.7f, c = Mth.cos(volta) * GRAO * 0.7f, s = Mth.sin(volta) * GRAO * 0.7f, alto = GRAO * 0.75f, u = i % 4 / 4f;
		final float[][] q = { { -c + s, -s - c }, { c + s, s - c }, { c - s, s + c }, { -c - s, -s + c } };
		final float x = (float) onde.x, y = (float) onde.y, z = (float) onde.z;
		for (int k = 0; k < 4; k++)
			ponta(pose, v, x + q[k][0], y + alto, z + q[k][1], u + (k == 1 || k == 2 ? 0.25f : 0), k < 2 ? 0 : 0.5f, luz, 0, 1, 0);
		for (int lado = 0; lado < 4; lado++) {
			final float[] a = q[lado], b = q[(lado + 1) % 4];
			final float nx = (a[0] + b[0]) / GRAO, nz = (a[1] + b[1]) / GRAO;
			ponta(pose, v, x + a[0], y, z + a[1], u, 1, luz, nx, 0, nz);
			ponta(pose, v, x + b[0], y, z + b[1], u + 0.25f, 1, luz, nx, 0, nz);
			ponta(pose, v, x + b[0], y + alto, z + b[1], u + 0.25f, 0.5f, luz, nx, 0, nz);
			ponta(pose, v, x + a[0], y + alto, z + a[1], u, 0.5f, luz, nx, 0, nz);
		}
	}

	private static void ponta(PoseStack.Pose pose, VertexConsumer v, float x, float y, float z, float tu, float tv, int luz, float nx, float ny, float nz) {
		v.addVertex(pose, x, y, z).setColor(-1).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, nx, ny, nz);
	}

	/** O Minecraft só mostra o desenho do efeito: embaixo do café, quanto falta. */
	private static void tempoDoCafe(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.screen != null && mc.screen.showsActiveEffects())
			return;
		int x = g.guiWidth();
		// os efeitos bons entram nesta ordem, da direita para a esquerda, de 25 em 25
		for (MobEffectInstance e : Ordering.natural().reverse().sortedCopy(mc.player.getActiveEffects())) {
			if (!e.showIcon() || !e.getEffect().value().isBeneficial())
				continue;
			x -= 25;
			if (e.is(CafeCoado.EFEITO)) {
				final int s = Mth.ceil(e.getDuration() / mc.level.tickRateManager().tickrate());
				final String falta = s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
				final int larga = mc.font.width(falta);
				g.drawString(mc.font, falta, Math.min(x + 12 - larga / 2, g.guiWidth() - larga - 1), 26, 0xFFFFF1D0);
			}
		}
	}
}
