package br.galetocraft.client.itens;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.AoSair;
import br.galetocraft.itens.RedeDeDescanso;
import br.galetocraft.registro.ModItens;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A Rede de Descanso armada no mundo por uns segundos: os paus fincam, a rede abre e balança, e as notas do Curador tocam uma a uma. */
public final class RedeArmada {
	private static final int DURA = 80, ABRE = 8, GUARDA = 8, NOTA = 6;
	private static final float TAMANHO = 2.3f;
	/** Dó, ré, mi, sol, dó. */
	private static final float[] NOTAS = { 0.707f, 0.794f, 0.891f, 1.059f, 1.414f };

	private static final class Armada {
		final Vec3 onde;
		final float giro;
		int idade;

		Armada(Vec3 onde, float giro) {
			this.onde = onde;
			this.giro = giro;
		}
	}

	private static final List<Armada> ARMADAS = new ArrayList<>();

	private RedeArmada() {}

	static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(RedeDeDescanso.Armou.TIPO, (a, ctx) -> ARMADAS.add(new Armada(a.onde(), a.giro())));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.isPaused())
				return;
			ARMADAS.removeIf(a -> ++a.idade > DURA);
			for (Armada a : ARMADAS)
				if (a.idade > ABRE && (a.idade - ABRE) % NOTA == 0 && (a.idade - ABRE) / NOTA <= NOTAS.length)
					mc.level.playLocalSound(a.onde.x, a.onde.y, a.onde.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, NOTAS[(a.idade - ABRE) / NOTA - 1], false);
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(RedeArmada::desenhar);
		AoSair.registrar(ARMADAS::clear);
	}

	/** Quantas estão armadas agora. Para as provas. */
	public static int testeArmadas() {
		return ARMADAS.size();
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (ARMADAS.isEmpty() || mc.level == null)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos;
		final float parte = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		final ItemStackRenderState item = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(item, new ItemStack(ModItens.REDE_DE_DESCANSO), ItemDisplayContext.NONE, mc.level, null, 0);
		for (Armada a : ARMADAS) {
			final float t = a.idade + parte, abre = Math.min(1, t / ABRE), some = Math.clamp((DURA - t) / GUARDA, 0, 1);
			final float f = (abre >= 1 ? 1 : Mth.sin(abre * Mth.PI * 0.64f) / Mth.sin(Mth.PI * 0.64f)) * some;
			if (f < 0.02f)
				continue;
			final PoseStack pose = ctx.matrices();
			pose.pushPose();
			pose.translate(a.onde.x - camera.x, a.onde.y - camera.y, a.onde.z - camera.z);
			pose.mulPose(Axis.YP.rotationDegrees(-a.giro));
			// balança como rede: devagar, e cada vez menos
			pose.mulPose(Axis.XP.rotationDegrees(9 * Mth.sin(t * 0.22f) * (1 - t / DURA)));
			pose.scale(TAMANHO * f, TAMANHO * Math.min(f, 1.05f), TAMANHO * f);
			pose.translate(0, 0.5, 0);
			item.submit(pose, ctx.commandQueue(), LevelRenderer.getLightColor(mc.level, BlockPos.containing(a.onde.add(0, 0.6, 0))), OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
