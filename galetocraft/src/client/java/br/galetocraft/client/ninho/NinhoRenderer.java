package br.galetocraft.client.ninho;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaNinho;
import br.galetocraft.ninho.Choca;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.NinhoDeChocoBlock;
import br.galetocraft.ninho.NinhoMemoria;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O ovo no ninho de choco, com as cores da casca da espécie. Pronto, ele balança de vez em quando; abrindo, treme e racha. */
public final class NinhoRenderer implements BlockEntityRenderer<NinhoMemoria, NinhoRenderer.Estado> {
	private static final Identifier CASCA = textura("ovo"), PINTAS = textura("ovo_pintas"), RACHA = textura("ovo_racha");
	/** Onde o ovo pousa na palha, em blocos. */
	private static final float PALHA = 3 / 16f;
	/** De quanto em quanto tempo o ovo pronto balança, e por quanto tempo, em ticks. */
	private static final int VEZ = 50, BALANCA = 16;

	/** As duas cores de cada casca (ferramentas/gerar_ninho.py). */
	private record Cores(int casca, int pintas) {}

	private static final Map<String, Cores> CORES = ler();

	public static final class Estado extends BlockEntityRenderState {
		private @Nullable Cores cores;
		/** Quanto ele está tombado agora, em graus, e o quanto já rachou, de 0 a 1. */
		private float tomba, racha;
	}

	private final ModelPart ovo;

	private NinhoRenderer(BlockEntityRendererProvider.Context contexto) {
		// as mesmas caixas de gerar_ninho.py, com a ponta para cima: aqui o y cresce para baixo
		final MeshDefinition malha = new MeshDefinition();
		malha.getRoot().addOrReplaceChild("ovo", CubeListBuilder.create().texOffs(0, 11).addBox(-2, -1, -2, 4, 1, 4).texOffs(0, 0).addBox(-3, -6, -3, 6, 5, 6)
				.texOffs(0, 16).addBox(-2.5f, -8, -2.5f, 5, 2, 5).texOffs(0, 23).addBox(-1.5f, -9, -1.5f, 3, 1, 3), PartPose.ZERO);
		ovo = LayerDefinition.create(malha, 32, 32).bakeRoot();
	}

	/** O lado do cliente do ninho: o desenho e a tela. */
	public static void registrar() {
		BlockEntityRenderers.register(NinhoMemoria.tipo(), NinhoRenderer::new);
		BlockRenderLayerMap.putBlock(NinhoDeChocoBlock.BLOCO, ChunkSectionLayer.CUTOUT);
		ClientPlayNetworking.registerGlobalReceiver(Ninhada.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaNinho(pacote.onde()));
		});
	}

	private static Identifier textura(String nome) {
		return GaletocraftMod.id("textures/entity/" + nome + ".png");
	}

	private static Map<String, Cores> ler() {
		try (InputStream in = NinhoRenderer.class.getResourceAsStream("/galetocraft_dados/ovo_cores.json")) {
			final Map<String, Cores> m = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().asMap()
					.forEach((e, c) -> m.put(e, new Cores(cor(c.getAsJsonArray().get(0).getAsString()), cor(c.getAsJsonArray().get(1).getAsString()))));
			return Map.copyOf(m);
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo ovo_cores.json", e);
		}
	}

	private static int cor(String hex) {
		return 0xFF000000 | Integer.parseInt(hex, 16);
	}

	/** Tem as cores deste ovo? Para o teste automático. */
	public static boolean testeCores(String especie) {
		return CORES.containsKey(especie);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(NinhoMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		final NinhoMemoria.Visto v = e.ovo();
		s.cores = CORES.get(v.especie());
		s.tomba = s.racha = 0;
		if (v.vazio() || e.getLevel() == null)
			return;
		final long agora = Ninhada.agora(e.getLevel());
		if (v.abrindo() > 0) {
			s.racha = Math.clamp((agora - v.abrindo() + parcial) / Choca.ABRE, 0, 1);
			s.tomba = Mth.sin((agora % 1000 + parcial) * 1.9f) * (5 + 11 * s.racha);
		} else if (agora >= v.pronto()) {
			final float t = Math.floorMod(agora + e.getBlockPos().hashCode(), VEZ) + parcial;
			s.tomba = t > BALANCA ? 0 : Mth.sin(t * 1.4f) * 11 * (1 - t / BALANCA);
		}
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.cores == null)
			return;
		pose.pushPose();
		pose.translate(0.5f, PALHA, 0.5f);
		pose.scale(1.15f, -1.15f, -1.15f);
		pose.mulPose(Axis.YP.rotationDegrees(28));
		pose.mulPose(Axis.ZP.rotationDegrees(7 + e.tomba));
		pintar(e, pose, fila, CASCA, e.cores.casca);
		pintar(e, pose, fila, PINTAS, e.cores.pintas);
		if (e.racha > 0.25f)
			pintar(e, pose, fila, RACHA, -1);
		pose.popPose();
	}

	private void pintar(Estado e, PoseStack pose, SubmitNodeCollector fila, Identifier qual, int cor) {
		fila.submitModelPart(ovo, pose, RenderTypes.entityCutoutNoCull(qual), e.lightCoords, OverlayTexture.NO_OVERLAY, null, false, false, cor, e.breakProgress, 0);
	}
}
