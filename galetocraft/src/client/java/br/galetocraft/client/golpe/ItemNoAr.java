package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.AoSair;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * O item agindo na Rinha: a figura 3D dele salta de quem o usa e faz o gesto dela (o tambor bate, a ampulheta vira, o bumerangue vai e
 * volta) e, se for coisa que se joga, voa até o adversário. Os cubinhos em volta são a receita "item_..." de efeitos_golpes.py.
 */
public final class ItemNoAr {
	/** Quanto dura a festa inteira, o lembrete no meio de um golpe e o voo até o outro galeto, em ticks. */
	private static final int DURA = 30, LEVE = 16, VOA = 11;

	private enum Gesto { GIRA, SACODE, BATE, ENTORNA, VIRA, MOEDA, RODA, BALANCA, MOSTRA, JOGA, VAI_E_VOLTA }

	private static final class Voo {
		final ItemDeRinha item;
		final GaloEntity de, para;
		final boolean leve;
		final ItemStackRenderState figura = new ItemStackRenderState();
		int idade;

		Voo(ItemDeRinha item, GaloEntity de, GaloEntity para, boolean leve) {
			this.item = item;
			this.de = de;
			this.para = para;
			this.leve = leve;
		}

		int dura() {
			return leve ? LEVE : gesto(item) == Gesto.JOGA ? VOA + 3 : gesto(item) == Gesto.VAI_E_VOLTA ? 2 * VOA : DURA;
		}
	}

	private static final List<Voo> NO_AR = new ArrayList<>();
	private static int testeMostrou;

	private ItemNoAr() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level != null && !mc.isPaused())
				NO_AR.removeIf(v -> ++v.idade > v.dura() || v.de.isRemoved());
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(ItemNoAr::desenhar);
		AoSair.registrar(NO_AR::clear);
	}

	/** Quantas figuras já saltaram desde que o jogo abriu. Para as provas. */
	public static int testeMostrou() {
		return testeMostrou;
	}

	private static Gesto gesto(ItemDeRinha i) {
		return switch (i) {
			case GUIZO, MATRACA, CUIA, CAIXINHA_DE_MUSICA -> Gesto.SACODE;
			case TAIKO -> Gesto.BATE;
			case CANTIL, CHIFRE_DE_BANQUETE, CALDO_DE_CANA, CHA_DE_BOLDO, SAIS_DE_CHEIRO, SOPA_DE_PEDRA -> Gesto.ENTORNA;
			case AMPULHETA -> Gesto.VIRA;
			case MOEDA_DE_DUAS_CARAS -> Gesto.MOEDA;
			case CATAVENTO, PEDRA_DE_AMOLAR -> Gesto.RODA;
			case GONGO, ANCORA, PIPA -> Gesto.BALANCA;
			case ESPELHO_DE_OBSIDIANA, LUNETA, OCULOS_DE_AVIADOR, MASCARA_DE_BAILE, ANTOLHOS -> Gesto.MOSTRA;
			case BOMBINHAS, DOMINO, DISCO_RISCADO, LIMAO_EM_CONSERVA, QUEBRA_QUEIXO, TINTA_DE_LULA -> Gesto.JOGA;
			case BUMERANGUE -> Gesto.VAI_E_VOLTA;
			default -> Gesto.GIRA;
		};
	}

	/** Em quantos ticks o item chega em quem ele acerta; zero para o que age em quem o leva. */
	static int chega(ItemDeRinha i, boolean leve) {
		return !leve && (gesto(i) == Gesto.JOGA || gesto(i) == Gesto.VAI_E_VOLTA) ? VOA : 0;
	}

	static void mostrar(ItemDeRinha item, GaloEntity de, GaloEntity para, boolean leve) {
		// um lembrete por vez em cada galeto: dois acertos seguidos não empilham a mesma figura
		NO_AR.removeIf(v -> v.leve && v.item == item && v.de == de);
		final Voo v = new Voo(item, de, para, leve);
		final Minecraft mc = Minecraft.getInstance();
		mc.getItemModelResolver().updateForTopItem(v.figura, new ItemStack(item.item()), ItemDisplayContext.NONE, mc.level, null, 0);
		NO_AR.add(v);
		testeMostrou++;
	}

	/** De zero a um passando um pouco do ponto, como tudo que salta. */
	private static float salta(float f) {
		return f >= 1 ? 1 : Mth.sin(f * Mth.PI * 0.64f) / Mth.sin(Mth.PI * 0.64f);
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (NO_AR.isEmpty() || mc.level == null)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos;
		final float parte = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Voo v : NO_AR) {
			final float t = v.idade + parte, fim = v.dura(), f = Math.min(1, t / fim);
			final Gesto g = gesto(v.item);
			final boolean voa = !v.leve && (g == Gesto.JOGA || g == Gesto.VAI_E_VOLTA);
			final double corpo = Mth.clamp(Math.max(v.de.getBbWidth() * 0.85, v.de.alturaDoDesenho() * 0.62), 0.6, 2);
			double tam = corpo * (v.leve ? 0.55 : voa ? 0.75 : 0.95) * salta(Math.min(1, t / (v.leve ? 4 : 6)));
			if (!voa)
				tam *= Math.clamp((fim - t) / 5, 0, 1);
			if (tam < 0.02)
				continue;
			final Vec3 base = v.de.getPosition(parte), alto = base.add(0, v.de.alturaDoDesenho() + corpo * (v.leve ? 0.35 : 0.6), 0);
			Vec3 la = alto.add(0, corpo * (v.leve ? 0.15 : 0.3) * salta(Math.min(1, t / 8)) + 0.03 * Math.sin(t * 0.3), 0);
			if (voa) {
				final Vec3 alvo = v.para.getPosition(parte).add(0, v.para.alturaDoDesenho() * 0.6, 0);
				final double ida = Math.min(1, t / VOA), k = g == Gesto.JOGA ? ida : t <= VOA ? ida : 1 - Mth.smoothstep(Math.min(1, (t - VOA) / VOA));
				// o bumerangue faz a curva de um lado na ida e do outro na volta; o resto vai em arco
				final Vec3 rumo = alvo.subtract(la), lado = new Vec3(-rumo.z, 0, rumo.x).normalize();
				final double curva = Math.sin(Math.PI * k);
				la = la.add(rumo.scale(k)).add(0, g == Gesto.JOGA ? curva * 0.9 : curva * 0.2, 0).add(lado.scale(g == Gesto.JOGA ? 0 : curva * 1.1 * (t <= VOA ? 1 : -1)));
				if (g == Gesto.JOGA && t > VOA)
					tam *= Math.max(0.01, 1 - (t - VOA) / 3);
			}
			final PoseStack pose = ctx.matrices();
			pose.pushPose();
			pose.translate(la.x - camera.x, la.y - camera.y, la.z - camera.z);
			// a frente da figura olha para quem está vendo
			final float deFrente = (float) Math.toDegrees(Math.atan2(camera.x - la.x, camera.z - la.z));
			float estica = 1;
			final float s = Mth.sin(t * 1.5f) * (1 - f);
			switch (v.leve && g != Gesto.MOSTRA ? Gesto.GIRA : g) {
				case GIRA -> pose.mulPose(Axis.YP.rotationDegrees(deFrente + 28 + 360 * (1 - (float) Math.pow(1 - f, 2.4))));
				case SACODE -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 24));
					pose.mulPose(Axis.ZP.rotationDegrees(24 * s));
				}
				case BATE -> { // três pancadas
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 20));
					estica = 1 + 0.22f * Math.max(0, Mth.sin(f * 3 * Mth.TWO_PI)) * (1 - 0.5f * f);
				}
				case ENTORNA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 20));
					pose.mulPose(Axis.ZP.rotationDegrees(-75 * Mth.sin(Mth.PI * Math.clamp((f - 0.15f) / 0.75f, 0, 1))));
				}
				case VIRA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 25));
					pose.mulPose(Axis.ZP.rotationDegrees(180 * (float) Mth.smoothstep(Math.clamp((f - 0.25f) / 0.45f, 0, 1))));
				}
				case MOEDA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 15));
					pose.mulPose(Axis.XP.rotationDegrees(900 * (1 - (float) Math.pow(1 - f, 2)) + 180));
				}
				case RODA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + (v.item == ItemDeRinha.PEDRA_DE_AMOLAR ? 70 : 10)));
					pose.mulPose((v.item == ItemDeRinha.PEDRA_DE_AMOLAR ? Axis.XP : Axis.ZP).rotationDegrees(1080 * (1 - (float) Math.pow(1 - f, 2.2))));
				}
				case BALANCA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 18));
					pose.mulPose(Axis.ZP.rotationDegrees(26 * Mth.sin(t * 0.55f) * (1 - f)));
				}
				case MOSTRA -> pose.mulPose(Axis.YP.rotationDegrees(deFrente + 60 * (float) Math.pow(1 - Math.min(1, f * 2), 2) + 12));
				case JOGA -> {
					pose.mulPose(Axis.YP.rotationDegrees(deFrente + 20));
					pose.mulPose((v.item == ItemDeRinha.DISCO_RISCADO ? Axis.YP : Axis.ZP).rotationDegrees(-30 * t));
				}
				case VAI_E_VOLTA -> {
					pose.mulPose(Axis.XP.rotationDegrees(-70));
					pose.mulPose(Axis.ZP.rotationDegrees(62 * t));
				}
			}
			pose.scale((float) tam * estica, (float) tam * (2 - estica), (float) tam * estica);
			v.figura.submit(pose, ctx.commandQueue(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
