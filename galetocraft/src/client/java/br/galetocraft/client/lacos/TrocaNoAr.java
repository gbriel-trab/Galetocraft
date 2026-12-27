package br.galetocraft.client.lacos;

import com.mojang.blaze3d.vertex.PoseStack;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.tela.TelaTroca;
import br.galetocraft.lacos.Troca;
import br.galetocraft.lacos.Troca.Fase;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A troca vista de fora da tela (ideia 28): os dois cartões no ar entre os jogadores, o meu à esquerda e o do outro à
 * direita, a dica do que falta e, no aperto de mão, os dois trocando de lado. É só o retrato do que o servidor mandou.
 */
public final class TrocaNoAr {
	/** Tamanho de um ponto do cartão, em blocos. */
	private static final float PONTO = 0.0094f;
	/** Ticks da cena depois da troca: os cartões cruzam e ficam um pouco no lugar novo. */
	private static final int CRUZA = 24, FICA = 60;
	private static Troca.Estado estado;
	private static int idade;

	private TrocaNoAr() {}

	public static void registrar() {
		WorldRenderEvents.BEFORE_ENTITIES.register(TrocaNoAr::desenhar);
	}

	public static Troca.Estado estado() {
		return estado != null && estado.fase() == Fase.ESCOLHENDO ? estado : null;
	}

	/** Há cartões no ar agora? */
	public static boolean noAr() {
		return estado != null;
	}

	public static void receber(Troca.Estado novo) {
		final Minecraft mc = Minecraft.getInstance();
		idade = 0;
		estado = novo.fase() == Fase.ACABOU ? null : novo;
		if (novo.fase() != Fase.ESCOLHENDO) {
			if (mc.screen instanceof TelaTroca)
				mc.setScreen(null);
		} else if (novo.abrir() && (mc.screen == null || mc.screen instanceof TelaTroca)) {
			mc.setScreen(new TelaTroca());
		}
	}

	public static void esquecer() {
		estado = null;
	}

	/** A cada tick: a dica em cima da barra e o fim da cena. */
	public static void tick(Minecraft mc) {
		if (estado == null || mc.player == null)
			return;
		idade++;
		if (estado.fase() == Fase.TROCOU) {
			if (idade > CRUZA + FICA)
				estado = null;
			return;
		}
		// a dica fica enquanto a conversa dura; no começo dá lugar ao aviso que o servidor acabou de mandar
		if (mc.screen == null && idade > 30 && idade % 20 == 0)
			mc.gui.setOverlayMessage(Component.empty().append(estado.minha().isEmpty() ? Textos.t("troca.falta_voce", estado.nome())
					: estado.dele().isEmpty() ? Textos.t("troca.espere", estado.nome()) : Textos.t("troca.agachem", estado.nome())).withStyle(ChatFormatting.GOLD), false);
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		final Troca.Estado e = estado;
		if (e == null || mc.player == null || mc.level == null || mc.screen instanceof TelaTroca)
			return;
		final Entity outro = mc.level.getEntity(e.outro());
		if (outro == null)
			return;
		final CameraRenderState camera = ctx.worldState().cameraRenderState;
		final float tick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		// entre os dois, na altura dos olhos, e nunca em cima da câmera
		final Vec3 eu = mc.player.getEyePosition(tick), rumoTodo = outro.getEyePosition(tick).subtract(eu).multiply(1, 0, 1);
		if (rumoTodo.lengthSqr() < 0.01)
			return;
		final Vec3 rumo = rumoTodo.normalize(), lado = new Vec3(-rumo.z, 0, rumo.x);
		final double longe = Math.max(1.9, rumoTodo.length() / 2);
		final double t = idade + tick;
		final double cruza = e.fase() == Fase.TROCOU ? Mth.smoothstep(Math.min(1, t / CRUZA)) : 0;
		final double some = e.fase() == Fase.TROCOU ? Math.clamp((CRUZA + FICA - t) / 10, 0, 1) : 1;
		final double balanco = 0.025 * Math.sin((mc.player.tickCount + tick) * 0.08);
		for (int i = 0; i < 2; i++) {
			final boolean meu = i == 0;
			// na troca, o meu passa por cima e o dele por baixo
			final double x = (meu ? -1 : 1) * (1 - 2 * cruza) * 0.98, y = balanco * (meu ? 1 : -1) + Math.sin(Math.PI * cruza) * (meu ? 0.25 : -0.35);
			// um pouco acima dos olhos: o pé do cartão não cobre a frase em cima da barra
			final Vec3 la = eu.add(rumo.scale(longe + (meu ? 0 : 0.05))).add(lado.scale(x)).add(0, y + 0.3, 0).subtract(camera.pos);
			cartao(ctx, mc, camera, la, (meu ? e.minha() : e.dele()).orElse(null), e, some);
		}
	}

	private static void cartao(WorldRenderContext ctx, Minecraft mc, CameraRenderState camera, Vec3 onde, Guardado g, Troca.Estado e, double tamanho) {
		if (tamanho <= 0.02)
			return;
		final PoseStack pose = ctx.matrices();
		final float k = PONTO * (float) tamanho;
		pose.pushPose();
		pose.translate(onde.x, onde.y, onde.z);
		pose.mulPose(camera.orientation);
		pose.scale(k, -k, k);
		pose.translate(-CartaoDaTroca.L / 2f, -CartaoDaTroca.A / 2f, 0);
		CartaoDaTroca.desenhar(Pincel.noAr(pose, ctx.commandQueue()), mc.font, 0, 0, g, e.minha().isPresent() && e.dele().isPresent());
		pose.popPose();
	}
}
