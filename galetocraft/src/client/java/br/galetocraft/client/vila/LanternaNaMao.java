package br.galetocraft.client.vila;

import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A lanterna pequena, acesa, que a gente das vilas leva na mão livre nas noites de lua cheia: cada povo tem a sua ({@link PovoDoMundo#lanterna}). */
final class LanternaNaMao extends RenderLayer<PovoRenderer.Estado, PovoRenderer.Modelo> {
	/** De um povo para o bloco dele; a gente de sempre (sem povo) leva a lanterna do Minecraft. */
	private static final Map<String, BlockState> LANTERNAS = new HashMap<>();
	/** O tamanho de um bloco inteiro na mão, e o de um que já é pequeno. */
	private static final float INTEIRO = 0.34f, PEQUENO = 0.62f;
	/** Quanto o braço que a leva se levanta. */
	private static final float BRACO = -0.82f;
	/** Quanto do cabo de uma tocha, em blocos, fica abaixo da mão que a segura. */
	private static final double CABO = 0.2;
	/** O tanto que ela clareia quem a leva. */
	static final int LUZ = 11;

	LanternaNaMao(RenderLayerParent<PovoRenderer.Estado, PovoRenderer.Modelo> pai) {
		super(pai);
	}

	/** A que esta pessoa leva agora; null = nenhuma. */
	static @Nullable BlockState de(PovoEntity pessoa) {
		return pessoa.deLanterna() ? LANTERNAS.computeIfAbsent(pessoa.povo(), LanternaNaMao::doPovo) : null;
	}

	private static BlockState doPovo(String id) {
		final PovoDoMundo povo = Povos.de(id);
		if (povo == null)
			return Blocks.LANTERN.defaultBlockState();
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, povo.lanterna(), false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException("A lanterna do povo " + id + " não existe: " + povo.lanterna(), e);
		}
	}

	/** O jeito do braço que a leva: para a frente, balançando pouco com o passo. */
	static void segurar(ModelPart braco, PovoRenderer.Estado e) {
		braco.xRot = BRACO + Mth.cos(e.walkAnimationPos * 0.66f) * 0.12f * e.walkAnimationSpeed;
		braco.yRot = 0;
		braco.zRot = braco.x < 0 ? 0.08f : -0.08f;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, PovoRenderer.Estado e, float giro, float inclina) {
		final ModeloDeGente.Mao mao = getParentModel().livre();
		if (e.lanterna == null || mao == null || e.isInvisible)
			return;
		final double alto = e.lanterna.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y);
		final float tamanho = alto < 1 ? PEQUENO : INTEIRO;
		pose.pushPose();
		getParentModel().translateToHand(e, mao.lado(), pose);
		pose.translate((mao.lado() == HumanoidArm.RIGHT ? -1 : 1) / 16f, (mao.longe() - 0.6f) / 16, 0);
		pose.mulPose(Axis.XP.rotation(-getParentModel().getArm(mao.lado()).xRot)); // fica em pé, por mais que o braço se levante
		// o bloco se desenha de pé e a partir do canto dele; o corpo, de ponta-cabeça
		pose.scale(tamanho, -tamanho, -tamanho);
		pose.translate(-0.5, e.lanterna.getBlock() instanceof BaseTorchBlock ? -CABO : -alto, -0.5); // a tocha vai segura pelo cabo; o resto pende da mão
		fila.submitBlock(pose, e.lanterna, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, e.outlineColor);
		pose.popPose();
	}
}
