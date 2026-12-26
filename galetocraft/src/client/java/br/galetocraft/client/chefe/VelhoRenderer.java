package br.galetocraft.client.chefe;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.chefe.VelhoEntity;
import br.galetocraft.chefe.VelhoRegras;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.rinha.Mote;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Desenha o velho do Fim, as duas pedras dele e a roda riscada na frente, que ficam no lugar mesmo com ele de pé. No manto, cada pessoa vê
 * acesos os retalhos dos povos de que ela já trouxe o prato; na roda, o mote que vale para ela.
 */
public final class VelhoRenderer extends PovoRenderer {
	private static final String QUEM = "chefe/velho_do_fim", PEDRAS = "pedras";
	private static final Identifier RODA = GaletocraftMod.id("textures/entity/chefe/roda_riscada.png");
	/** Quanto o meio da roda fica à frente da pedra dele, em blocos. Ela tem três por três. */
	private static final float A_FRENTE = 2.6f;
	/** O Fim é escuro demais para se ver um pano: sobre ele e as pedras cai ao menos esta luz. */
	private static final int LUZ = 10;

	private static final class Velho extends Estado {
		private List<String> acesos = List.of();
		/** A pedra dele, a partir de onde ele está. */
		private Vec3 pedra = Vec3.ZERO;
		private float frente;
		private int luz;
		/** Os nove pedaços da roda que têm chão embaixo. */
		private final boolean[] chao = new boolean[9];
		private @Nullable Identifier mote;
		private boolean naTela;

		@Override
		protected void ajeitar(Modelo corpo) {
			mostrar(corpo, PEDRAS, false);
			for (PovoDoMundo p : Povos.todos())
				mostrar(corpo, "retalho_" + p.id(), acesos.contains(p.id()));
		}

		private static void mostrar(Modelo corpo, String osso, boolean sim) {
			final ModelPart p = corpo.osso(osso);
			if (p != null)
				p.visible = sim;
		}

		@Override
		public void paraRetrato() {
			super.paraRetrato();
			naTela = true;
		}
	}

	private final Model.Simple pedras;

	public VelhoRenderer(EntityRendererProvider.Context contexto) {
		super(contexto);
		final ModelPart raiz = contexto.bakeLayer(modelo(QUEM).lugar());
		modelo(QUEM).caminhos().forEach((osso, caminho) -> {
			if (caminho.size() == 1)
				raiz.getChild(osso).visible = osso.equals(PEDRAS);
		});
		this.pedras = new Model.Simple(raiz, RenderTypes::entityCutoutNoCull);
	}

	public static void registrarCorpo() {
		registrar(QUEM);
	}

	@Override
	protected String quem(PovoEntity pessoa) {
		return QUEM;
	}

	@Override
	protected int getBlockLightLevel(PovoEntity pessoa, BlockPos onde) {
		return Math.max(LUZ, super.getBlockLightLevel(pessoa, onde));
	}

	@Override
	public Estado createRenderState() {
		return new Velho();
	}

	@Override
	public void extractRenderState(PovoEntity pessoa, Estado estado, float tick) {
		super.extractRenderState(pessoa, estado, tick);
		if (!(estado instanceof Velho e) || !(pessoa instanceof VelhoEntity v))
			return;
		final var eu = Minecraft.getInstance().player;
		final VelhoDoFim.Livro livro = eu == null ? VelhoDoFim.Livro.NOVO : VelhoDoFim.livro(eu);
		final Mote mote = VelhoRegras.N.riscado(livro.vitorias());
		final Vec3 casa = v.casa();
		e.naTela = false;
		e.acesos = livro.pratos();
		e.mote = mote == null ? null : GaletocraftMod.id("textures/gui/sprites/mote/" + mote.id() + ".png");
		e.pedra = casa.subtract(e.x, e.y, e.z);
		e.frente = v.frente();
		final int luz = LevelRenderer.getLightColor(v.level(), BlockPos.containing(casa.x, casa.y + 0.5, casa.z));
		e.luz = LightTexture.pack(Math.max(LUZ, LightTexture.block(luz)), LightTexture.sky(luz));
		for (int i = 0; i < 9; i++) {
			final BlockPos b = BlockPos.containing(v.aPartirDaPedra(A_FRENTE + i / 3 - 1, i % 3 - 1).subtract(0, 0.5, 0));
			e.chao[i] = v.level().getBlockState(b).isFaceSturdy(v.level(), b, Direction.UP);
		}
	}

	@Override
	public void submit(Estado estado, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		super.submit(estado, pose, fila, camera);
		if (!(estado instanceof Velho e) || e.naTela)
			return;
		pose.pushPose();
		pose.translate(e.pedra);
		pose.mulPose(Axis.YP.rotationDegrees(180 - e.frente));
		for (int i = 0; i < 9; i++)
			if (e.chao[i])
				ladrilho(pose, fila, RODA, 1 - i % 3 - 0.5f, 1 - i / 3 - 0.5f, 0.02f, 1, 3);
		if (e.mote != null && e.chao[4])
			ladrilho(pose, fila, e.mote, -0.5f, -0.5f, 0.03f, 1, 1);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.5f, 0);
		fila.submitModel(pedras, Unit.INSTANCE, pose, RenderTypes.entityCutoutNoCull(getTextureLocation(e)), e.luz, OverlayTexture.NO_OVERLAY, -1, null, e.outlineColor, null);
		pose.popPose();
	}

	/** Um quadrado de giz deitado no chão, a partir do meio da roda; o desenho inteiro tem {@code inteiro} blocos de lado. */
	private static void ladrilho(PoseStack pose, SubmitNodeCollector fila, Identifier desenho, float x, float z, float y, float lado, float inteiro) {
		fila.submitCustomGeometry(pose, RenderTypes.text(desenho), (p, v) -> {
			for (float[] c : new float[][] { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 1, 0 } }) {
				final float cx = x + c[0] * lado, cz = z + c[1] * lado;
				v.addVertex(p, cx, y, cz - A_FRENTE).setColor(-1).setUv(cx / inteiro + 0.5f, cz / inteiro + 0.5f).setLight(LightTexture.FULL_BRIGHT);
			}
		});
	}

	@Override
	protected AABB getBoundingBoxForCulling(PovoEntity pessoa) {
		final AABB dele = super.getBoundingBoxForCulling(pessoa);
		return pessoa instanceof VelhoEntity v ? dele.minmax(AABB.ofSize(v.casa(), 9, 2, 9)) : dele;
	}
}
