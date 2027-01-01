package br.galetocraft.client.trabalho;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A obra-prima nascendo no chão, na frente do galeto: cada batida achata a peça, e ela volta um pouco maior. Pronta, pula para a cabeça dele. */
public final class PecaNascendo {
	/** O tamanho antes da primeira batida e depois da última, em blocos; e quantos ticks ela leva para crescer a cada uma. */
	private static final float COMECA = 0.14f, ACABA = 0.66f, CRESCE = 5;

	private static final class Peca {
		private final ObraPrima.Nasce qual;
		private final ItemStackRenderState item = new ItemStackRenderState();
		private int idade;

		private Peca(ObraPrima.Nasce qual) {
			this.qual = qual;
		}
	}

	private static final List<Peca> NASCENDO = new ArrayList<>();

	private PecaNascendo() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(ObraPrima.Nasce.TIPO, (n, ctx) -> comecar(ctx.client(), n));
		ClientTickEvents.END_CLIENT_TICK.register(PecaNascendo::tique);
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(NASCENDO::clear));
		WorldRenderEvents.BEFORE_ENTITIES.register(PecaNascendo::desenhar);
	}

	private static void comecar(Minecraft mc, ObraPrima.Nasce n) {
		if (mc.level == null || !ObraPrima.todas().containsKey(n.oficio()))
			return;
		NASCENDO.removeIf(p -> p.qual.de() == n.de());
		final Peca p = new Peca(n);
		mc.getItemModelResolver().updateForTopItem(p.item, new ItemStack(ObraPrima.todas().get(n.oficio())), ItemDisplayContext.NONE, mc.level, null, 0);
		NASCENDO.add(p);
	}

	private static void tique(Minecraft mc) {
		if (mc.level != null && !mc.isPaused())
			NASCENDO.removeIf(p -> ++p.idade >= ObraPrima.PRONTA || !(mc.level.getEntity(p.qual.de()) instanceof GaloEntity));
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (NASCENDO.isEmpty() || mc.level == null)
			return;
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final float parcial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		final PoseStack pose = ctx.matrices();
		for (Peca p : NASCENDO) {
			final float desde = p.idade + parcial - ObraPrima.BATE;
			if (desde < 0)
				continue;
			final int batida = Math.min(ObraPrima.BATIDAS - 1, (int) (desde / ObraPrima.CADA));
			final float passou = Math.min(1, (desde - batida * ObraPrima.CADA) / CRESCE), tam = Mth.lerp((batida + Mth.sin(passou * Mth.HALF_PI)) / ObraPrima.BATIDAS, COMECA, ACABA);
			final float achata = 1 - 0.38f * Mth.sin(passou * Mth.PI) * (1 - passou), vira = 9 * (1 - passou) * (batida % 2 == 0 ? 1 : -1);
			pose.pushPose();
			pose.translate(p.qual.onde().x - olhos.x, p.qual.onde().y - olhos.y, p.qual.onde().z - olhos.z);
			pose.mulPose(Axis.YP.rotationDegrees(180 - p.qual.giro() + vira));
			pose.mulPose(Axis.ZP.rotationDegrees(0.5f * vira));
			pose.scale(tam * (2 - achata), tam * achata, tam * (2 - achata));
			pose.translate(0, 0.5f, 0);
			p.item.submit(pose, ctx.commandQueue(), LevelRenderer.getLightColor(mc.level, BlockPos.containing(p.qual.onde().add(0, 0.3, 0))), OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}

	/** Para o teste automático: quantas estão nascendo à vista. */
	public static int testeNascendo() {
		return NASCENDO.size();
	}
}
