package br.galetocraft.client.rasgado;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rasgado.Rasgado;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O X do mapa rasgado, no chão de verdade: dois riscos de unha e uma pena fincada no meio. Só quem tem o papel o vê. */
public final class XisNaTela {
	private static final Identifier RISCOS = GaletocraftMod.id("textures/misc/rasgado_xis.png"), PENA = GaletocraftMod.id("textures/misc/rasgado_pena.png");
	/** Meio lado dos riscos, em blocos: num chão liso eles passam um pouco do bloco. */
	private static final float LARGO = 0.95f, ESTREITO = 0.48f;
	/** Até esta distância o X acompanha quem chega, sempre de frente (de lado, um X no chão parece uma cruz); daí em diante fica como está. */
	private static final double DE_LONGE = 7;
	private static final float PENA_L = 0.32f, PENA_A = 1.02f;

	/** Em cima de que bloco, a que altura e de que tamanho se desenha agora. */
	private static @Nullable BlockPos onde;
	private static float alto, meio, giro;

	private XisNaTela() {}

	static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null)
				onde = null;
			else if (!mc.isPaused())
				olhar(mc.level, Rasgado.cova(mc.player), mc.player.position());
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(XisNaTela::desenhar);
	}

	private static void olhar(ClientLevel mundo, @Nullable BlockPos cova, Vec3 quem) {
		if (cova == null) {
			onde = null;
			return;
		}
		if (!cova.equals(onde) || mundo.getGameTime() % 10 == 0) {
			final BlockState cima = mundo.getBlockState(cova.above());
			alto = 1.012f + (cima.is(Blocks.SNOW) ? cima.getValue(SnowLayerBlock.LAYERS) / 8f : 0);
			boolean liso = true;
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					final BlockPos b = cova.offset(dx, 0, dz);
					liso &= mundo.getBlockState(b).isCollisionShapeFullBlock(mundo, b) && mundo.getBlockState(b.above()).getCollisionShape(mundo, b.above()).isEmpty();
				}
			meio = liso ? LARGO : ESTREITO;
		}
		final Vec3 daqui = quem.subtract(Vec3.atCenterOf(cova));
		if (meio == ESTREITO) // girado, ele passaria da beira do bloco
			giro = 0;
		else if (!cova.equals(onde) || daqui.horizontalDistance() > DE_LONGE)
			giro = (float) Math.atan2(daqui.x, daqui.z);
		onde = cova;
		// um brilho de vez em quando, para quem está a trinta passos dele
		if (mundo.random.nextInt(14) == 0)
			mundo.addParticle(ParticleTypes.WAX_ON, cova.getX() + 0.5 + mundo.random.nextGaussian() * 0.18, cova.getY() + 1.5 + mundo.random.nextFloat() * 0.6, cova.getZ() + 0.5 + mundo.random.nextGaussian() * 0.18, 0, 0.01, 0);
	}

	/** Só para as provas: o X está desenhado ali? */
	public static @Nullable BlockPos testeOnde() {
		return onde;
	}

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		final ClientLevel mundo = mc.level;
		final BlockPos b = onde;
		if (b == null || mundo == null)
			return;
		final Vec3 camera = ctx.worldState().cameraRenderState.pos, p = Vec3.atLowerCornerOf(b).add(0.5, alto, 0.5).subtract(camera);
		final int luz = LevelRenderer.getLightColor(mundo, b.above());
		final float x = (float) p.x, y = (float) p.y, z = (float) p.z, l = meio;
		ctx.commandQueue().submitCustomGeometry(ctx.matrices(), RenderTypes.entityCutoutNoCull(RISCOS), (pose, v) -> {
			final float c = l * Mth.cos(giro), s = l * Mth.sin(giro);
			ponta(pose, v, x - c - s, y, z + s - c, 0, 0, luz);
			ponta(pose, v, x - c + s, y, z + s + c, 0, 1, luz);
			ponta(pose, v, x + c + s, y, z - s + c, 1, 1, luz);
			ponta(pose, v, x + c - s, y, z - s - c, 1, 0, luz);
		});
		final float vento = 0.05f * Mth.sin((mundo.getGameTime() % 24000 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * 0.09f);
		ctx.commandQueue().submitCustomGeometry(ctx.matrices(), RenderTypes.entityCutoutNoCull(PENA), (pose, v) -> {
			for (int lado = 0; lado < 2; lado++) { // duas folhas cruzadas, enterradas um dedo, com a ponta ao vento
				final float dx = lado == 0 ? PENA_L : 0, dz = lado == 0 ? 0 : PENA_L, topo = y - 0.08f + PENA_A;
				ponta(pose, v, x - dx, topo, z - dz + vento, 0, 0, luz);
				ponta(pose, v, x - dx, y - 0.08f, z - dz, 0, 1, luz);
				ponta(pose, v, x + dx, y - 0.08f, z + dz, 1, 1, luz);
				ponta(pose, v, x + dx, topo, z + dz + vento, 1, 0, luz);
			}
		});
	}

	private static void ponta(PoseStack.Pose pose, VertexConsumer v, float x, float y, float z, float tu, float tv, int luz) {
		v.addVertex(pose, x, y, z).setColor(-1).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, 0, 1, 0);
	}
}
