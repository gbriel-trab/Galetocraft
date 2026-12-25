package br.galetocraft.client.obra;

import java.util.List;
import java.util.function.IntPredicate;

import br.galetocraft.client.obra.Casas.Casa;
import br.galetocraft.trabalho.obra.Encaixe;
import br.galetocraft.trabalho.obra.Vistoria;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A casa que ainda não existe, meio transparente no lugar para onde se aponta: clara se dá para construir, avermelhada se não dá. */
final class Fantasma {
	/** Blocos meio transparentes que tampam o que está atrás deles: a casa aparece por fora, sem as paredes de dentro. */
	private static final RenderType BLOCOS = RenderType.create("galetocraft_casa_fantasma", RenderSetup.builder(RenderPipelines.TRIPWIRE_BLOCK).useLightmap()
			.withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS, RenderTypes.MOVING_BLOCK_SAMPLER).bufferSize(1 << 20).createRenderSetup());
	private static final int SERVE = 0xB8FFFFFF, NAO_SERVE = 0x90FF6A55, OURO = 0xFFFFC23D, VERMELHO = 0xFFD8452E;
	private static final IntPredicate TUDO = i -> true;

	/** A casa virada que está desenhada agora: virar custa pouco, mas não precisa ser a cada quadro. */
	private static @Nullable Malha virada;
	private static @Nullable Malha deQuem;
	private static Rotation giro = Rotation.NONE;

	private Fantasma() {}

	/** Desenha uma casa meio transparente com o canto neste lugar. */
	static void casa(WorldRenderContext ctx, Malha m, BlockPos canto, int cor, IntPredicate mostra) {
		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		m.deFora(ctx.matrices().last(), ctx.consumers().getBuffer(BLOCOS), (float) (canto.getX() - olhos.x), (float) (canto.getY() - olhos.y), (float) (canto.getZ() - olhos.z), cor, mostra);
	}

	static void desenhar(WorldRenderContext ctx) {
		final Encaixe onde = Encaixar.casa();
		if (onde == null || Minecraft.getInstance().level == null)
			return;
		final Casa c = Casas.pronta(onde.planta().id(), onde.planta().variante());
		if (c == null)
			return;
		if (deQuem != c.malha || giro != onde.giro()) {
			deQuem = c.malha;
			giro = onde.giro();
			virada = c.malha.virada(giro);
		}
		final boolean serve = Encaixar.problema() == null;
		casa(ctx, virada, onde.canto(), serve ? SERVE : NAO_SERVE, TUDO);

		final Vec3 olhos = ctx.worldState().cameraRenderState.pos;
		final PoseStack.Pose pose = ctx.matrices().last();
		final VertexConsumer v = ctx.consumers().getBuffer(RenderTypes.debugQuads());
		final Tracos t = new Tracos(pose, v, olhos);
		beira(t, onde, serve ? OURO : VERMELHO);
		final Vistoria q = Encaixar.vistoria();
		if (q != null)
			q.problemas().forEach((nao, lugares) -> {
				if (nao != Vistoria.Nao.LONGE)
					marcar(t, lugares);
			});
	}

	/** A risca em volta da casa, no chão, e a ponta que diz para que lado ela olha. */
	private static void beira(Tracos t, Encaixe onde, int cor) {
		final BoundingBox c = onde.caixa();
		final double y = c.minY() + 1.02, g = 0.09, x0 = c.minX(), z0 = c.minZ(), x1 = c.maxX() + 1, z1 = c.maxZ() + 1;
		t.caixa(x0 - g, y, z0 - g, x1 + g, y + g, z0, cor, 1);
		t.caixa(x0 - g, y, z1, x1 + g, y + g, z1 + g, cor, 1);
		t.caixa(x0 - g, y, z0, x0, y + g, z1, cor, 1);
		t.caixa(x1, y, z0, x1 + g, y + g, z1, cor, 1);
		final Direction d = onde.frente();
		final Vec3 frente = new Vec3(d.getStepX(), 0, d.getStepZ()), lado = new Vec3(-d.getStepZ(), 0, d.getStepX());
		final double ate = (d.getAxis() == Direction.Axis.X ? c.getXSpan() : c.getZSpan()) / 2.0 + 0.6;
		final float vai = 0.18f * Mth.sin(Minecraft.getInstance().player.tickCount * 0.15f);
		final Vec3 pe = new Vec3((x0 + x1) / 2, y + 0.04, (z0 + z1) / 2).add(frente.scale(ate + vai)), ponta = pe.add(frente.scale(1.1));
		t.chapa(pe.add(lado.scale(0.8)), ponta, ponta, pe.subtract(lado.scale(0.8)), cor);
	}

	private static void marcar(Tracos t, List<BlockPos> lugares) {
		for (BlockPos p : lugares)
			t.caixa(p.getX() - 0.01, p.getY() - 0.01, p.getZ() - 0.01, p.getX() + 1.01, p.getY() + 1.01, p.getZ() + 1.01, 0x78000000 | VERMELHO & 0xFFFFFF, 1);
	}
}
