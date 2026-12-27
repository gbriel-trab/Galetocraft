package br.galetocraft.client.rasgado;

import java.util.function.ToIntFunction;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.desafio.EscadaRenderer;
import br.galetocraft.client.gente.ModeloDeGente;
import br.galetocraft.rasgado.BauMemoria;
import br.galetocraft.registro.EnfeiteMemoria;
import br.galetocraft.registro.EnfeitesDoMapa;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A parte que se mexe de três coisas do mapa rasgado: a tampa do baú, a roda do cata-vento e a marionete com os seus fios. O resto delas é o
 * próprio bloco.
 */
public final class OssoRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, OssoRenderer.Estado> {
	private static final String[] NOMES = { "bau_do_galeto", "cata_vento", "marionete" };
	private static final int BAU = 0, CATA_VENTO = 1, MARIONETE = 2;
	private static final ModeloDeGente[] MODELOS = new ModeloDeGente[NOMES.length];
	/** Quantos graus a tampa se abre, e quantos ticks dura a dança. */
	private static final float ABRE = 108;
	public static final int DANCA = 96;

	public static final class Estado extends BlockEntityRenderState {
		private int qual;
		/** O baú: de 0 a 1, quanto está aberto. O cata-vento: quantos graus a roda já girou. A marionete: a quantos ticks ela dança. */
		private float quanto, hora;
	}

	private static final class Corpo extends Model<Estado> {
		Corpo(ModelPart raiz) {
			super(raiz, RenderTypes::entityCutoutNoCull);
		}

		@Override
		public void setupAnim(Estado e) {
			super.setupAnim(e);
			switch (e.qual) {
				case BAU -> root.getChild("tampa").xRot = -e.quanto * ABRE * Mth.DEG_TO_RAD;
				case CATA_VENTO -> root.getChild("roda").zRot = e.quanto * Mth.DEG_TO_RAD;
				default -> dancar(root.getChild("boneco"), e.quanto, e.hora);
			}
		}

		/** Pula de um lado para o outro, com um braço de cada vez, dá uma volta inteira e para. Sem ninguém puxar os fios, só balança. */
		private static void dancar(ModelPart boneco, float t, float hora) {
			final float forca = t < 0 || t > DANCA ? 0 : Math.min(1, t / 6) * Math.min(1, (DANCA - t) / 12), passo = Mth.sin(t * 0.42f);
			final float gira = Mth.clamp((t - 46) / 26, 0, 1);
			boneco.y -= Math.abs(passo) * 1.7f * forca;
			boneco.zRot = passo * 0.16f * forca + 0.025f * Mth.sin(hora * 0.05f);
			boneco.yRot = forca * 0.5f * Mth.sin(t * 0.21f) + Mth.TWO_PI * gira * gira * (3 - 2 * gira) + 0.09f * Mth.sin(hora * 0.031f);
			for (String lado : new String[] { "d", "e" }) {
				final ModelPart braco = boneco.getChild("braco_" + lado);
				final float sobe = (lado.equals("d") ? 1 : -1) * (0.2f + 0.55f * (lado.equals("d") ? Math.max(0, passo) : Math.max(0, -passo))) * forca;
				braco.zRot = sobe;
				braco.getChild("fio_" + lado).zRot = -sobe; // o fio continua em pé: é ele que puxa
			}
		}
	}

	private final Corpo[] corpos = new Corpo[NOMES.length];
	private final ToIntFunction<T> qual;

	private OssoRenderer(BlockEntityRendererProvider.Context contexto, ToIntFunction<T> qual) {
		this.qual = qual;
		for (int i = 0; i < NOMES.length; i++)
			corpos[i] = new Corpo(contexto.bakeLayer(MODELOS[i].lugar()));
	}

	/** Na inicialização do cliente, antes de os desenhos se montarem. */
	static void registrarModelos() {
		for (int i = 0; i < NOMES.length; i++)
			MODELOS[i] = ModeloDeGente.registrar("enfeite", NOMES[i]);
	}

	static OssoRenderer<BauMemoria> bau(BlockEntityRendererProvider.Context contexto) {
		return new OssoRenderer<>(contexto, b -> BAU);
	}

	static OssoRenderer<EnfeiteMemoria> enfeite(BlockEntityRendererProvider.Context contexto) {
		return new OssoRenderer<>(contexto, e -> e.getBlockState().is(EnfeitesDoMapa.MARIONETE) ? MARIONETE : CATA_VENTO);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(T e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.qual = qual.applyAsInt(e);
		final double agora = e.getLevel() == null ? 0 : e.getLevel().getGameTime() + (double) parcial;
		s.hora = (float) (agora % 24000);
		if (e instanceof BauMemoria b)
			s.quanto = (float) b.tampa(agora);
		else if (e instanceof EnfeiteMemoria m)
			s.quanto = s.qual == CATA_VENTO ? m.volta(parcial) : (float) Math.min(m.faz(agora), DANCA + 1);
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		final Identifier textura = GaletocraftMod.id("textures/entity/enfeite/" + NOMES[e.qual] + ".png");
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(0.5, 0, 0.5);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5, 0);
		fila.submitModel(corpos[e.qual], e, pose, RenderTypes.entityCutoutNoCull(textura), e.lightCoords, OverlayTexture.NO_OVERLAY, 0, e.breakProgress);
		pose.popPose();
	}
}
