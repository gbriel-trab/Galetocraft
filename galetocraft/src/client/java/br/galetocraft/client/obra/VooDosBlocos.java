package br.galetocraft.client.obra;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.trabalho.obra.ObraNaTela;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os blocos que voam da mão de quem constrói até o lugar deles, num arco curto, e pousam com o som e a poeira de cada um. */
final class VooDosBlocos {
	/** Quantos ticks dura o voo (o mesmo que o servidor espera para pôr o bloco), e quantos cabem no ar. */
	private static final int DURA = 8, CABEM = 120;

	private static final class Voo {
		private final Vec3 de, ate;
		private final BlockPos alvo;
		private final BlockState bloco;
		private final boolean volta;
		private final float giro;
		/** Baú, cama, água: o que não tem um bloco parado para mostrar voa como o item dele. */
		private final @Nullable ItemStackRenderState item;
		private int idade;

		private Voo(ObraNaTela.Voo v, @Nullable ItemStackRenderState item, float giro) {
			alvo = v.alvo();
			bloco = v.bloco();
			volta = v.volta();
			final Vec3 lugar = Vec3.atCenterOf(alvo);
			de = volta ? lugar : v.mao();
			ate = volta ? v.mao() : lugar;
			this.item = item;
			this.giro = giro;
		}
	}

	private static final List<Voo> NO_AR = new ArrayList<>();
	private static final RandomSource ACASO = RandomSource.create();

	private VooDosBlocos() {}

	static void esquecer() {
		NO_AR.clear();
	}

	static int noAr() {
		return NO_AR.size();
	}

	static void lancar(ObraNaTela.Voo v) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || NO_AR.size() >= CABEM)
			return;
		final Voo voo = new Voo(v, item(mc, v.bloco()), 90 * (1 + ACASO.nextInt(3)));
		NO_AR.add(voo);
		if (voo.volta)
			batida(mc.level, voo, false);
	}

	private static @Nullable ItemStackRenderState item(Minecraft mc, BlockState s) {
		if (s.getRenderShape() == RenderShape.MODEL && mc.getBlockRenderer().getBlockModel(s).collectParts(RandomSource.create(0)).stream().anyMatch(VooDosBlocos::temLado))
			return null;
		final ItemStack i = s.getFluidState().isEmpty() ? new ItemStack(s.getBlock()) : new ItemStack(s.getFluidState().getType().getBucket());
		final ItemStackRenderState r = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(r, i, ItemDisplayContext.FIXED, mc.level, null, 0);
		return r;
	}

	private static boolean temLado(BlockModelPart p) {
		if (!p.getQuads(null).isEmpty())
			return true;
		for (Direction d : Direction.values())
			if (!p.getQuads(d).isEmpty())
				return true;
		return false;
	}

	static void tique(Minecraft mc) {
		if (mc.level == null || mc.isPaused())
			return;
		NO_AR.removeIf(v -> {
			if (++v.idade < DURA)
				return false;
			if (!v.volta)
				batida(mc.level, v, true);
			return true;
		});
	}

	/** O som e a poeira de um bloco que pousa, ou de um que sai do lugar. */
	private static void batida(ClientLevel mundo, Voo v, boolean pousa) {
		final SoundType som = v.bloco.getSoundType();
		mundo.playLocalSound(v.alvo, pousa ? som.getPlaceSound() : som.getBreakSound(), SoundSource.BLOCKS, (som.getVolume() + 1) / 3, som.getPitch() * (0.75f + 0.1f * ACASO.nextFloat()), false);
		if (v.bloco.getRenderShape() == RenderShape.INVISIBLE)
			return;
		for (int i = 0; i < (pousa ? 5 : 8); i++) {
			final double a = ACASO.nextDouble() * Math.PI * 2;
			mundo.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, v.bloco), v.alvo.getX() + 0.5 + Math.cos(a) * 0.5, v.alvo.getY() + (pousa ? 0.1 : ACASO.nextDouble()),
					v.alvo.getZ() + 0.5 + Math.sin(a) * 0.5, Math.cos(a) * 0.05, 0.02, Math.sin(a) * 0.05);
		}
	}

	static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (NO_AR.isEmpty() || mc.level == null)
			return;
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final float parcial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		final PoseStack pose = ctx.matrices();
		for (Voo v : NO_AR) {
			final float t = Math.min(1, (v.idade + parcial) / DURA), andou = v.volta ? t : 1 - (1 - t) * (1 - t); // chega macio
			final Vec3 onde = v.de.lerp(v.ate, andou).add(0, Math.sin(Math.PI * t) * Math.min(2.2, 0.5 + 0.18 * v.de.distanceTo(v.ate)), 0);
			final float tamanho = Mth.lerp(v.volta ? 1 - t : t, 0.35f, 0.98f), volta = v.volta ? t : 1 - t;
			pose.pushPose();
			pose.translate(onde.x - olhos.x, onde.y - olhos.y, onde.z - olhos.z);
			pose.mulPose(Axis.YP.rotationDegrees(v.giro * volta));
			pose.mulPose(Axis.XP.rotationDegrees(35 * volta));
			pose.scale(tamanho, tamanho, tamanho);
			final BlockPos aqui = BlockPos.containing(onde);
			if (v.item != null) {
				v.item.submit(pose, ctx.commandQueue(), LevelRenderer.getLightColor(mc.level, aqui), OverlayTexture.NO_OVERLAY, 0);
			} else {
				pose.translate(-0.5f, -0.5f, -0.5f);
				final MovingBlockRenderState m = new MovingBlockRenderState();
				m.randomSeedPos = v.alvo;
				m.blockPos = aqui;
				m.blockState = v.bloco;
				m.biome = mc.level.getBiome(aqui);
				m.level = mc.level;
				ctx.commandQueue().submitMovingBlock(pose, m);
			}
			pose.popPose();
		}
	}
}
