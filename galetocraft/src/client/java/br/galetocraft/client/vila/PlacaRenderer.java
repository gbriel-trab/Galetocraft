package br.galetocraft.client.vila;

import java.util.List;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PlacaMemoria;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** As letras da placa da entrada, nos dois lados da tábua: o nome da vila e, embaixo, miúdo e um de cada vez, o de quem já a ajudou. A tábua é o próprio bloco. */
public final class PlacaRenderer implements BlockEntityRenderer<PlacaMemoria, PlacaRenderer.Estado> {
	/** O espaço das letras, em blocos: a tábua tem 46 por 14 pixels, com moldura. */
	private static final float LARGURA = 2.42f, ALTURA = 0.58f, MEIO = 7f / 16, FACE = 1.05f / 16;
	private static final int TINTA = 0xFFFFF1D6, SOMBRA_TINTA = 0xFFE8B84A;
	/** O nome de quem ajudou: o tamanho dele perto do da vila, e quantos ticks fica até dar a vez ao seguinte. */
	private static final float MIUDO = 0.6f;
	private static final int TINTA_MIUDA = 0xFF5A2A12;
	private static final int VEZ = 60;

	public static final class Estado extends BlockEntityRenderState {
		List<FormattedCharSequence> linhas = List.of();
		@Nullable FormattedCharSequence ajudou;
		float giro, escala;
	}

	private final Font letra;

	public PlacaRenderer(BlockEntityRendererProvider.Context contexto) {
		letra = contexto.font();
	}

	static void registrar() {
		BlockEntityRenderers.register(PlacaMemoria.tipo(), PlacaRenderer::new);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(PlacaMemoria placa, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(placa, s, parcial, camera, rachadura);
		s.giro = -placa.getBlockState().getValue(BlocoDoTerreiro.FACING).toYRot();
		if (placa.nome() == null) {
			s.linhas = List.of();
			return;
		}
		final List<String> ajudaram = placa.ajudaram();
		s.ajudou = ajudaram.isEmpty() || placa.getLevel() == null ? null
				: Component.literal("★ " + ajudaram.get((int) (placa.getLevel().getGameTime() / VEZ % ajudaram.size()))).getVisualOrderText();
		final String nome = placa.nome().getString();
		final int corte = metade(nome);
		final List<String> l = corte < 0 ? List.of(Textos.s("vila.placa"), nome) : List.of(nome.substring(0, corte), nome.substring(corte + 1));
		s.linhas = l.stream().map(t -> Component.literal(t).getVisualOrderText()).toList();
		s.escala = Math.min(LARGURA / l.stream().mapToInt(letra::width).max().orElse(1), ALTURA / alto(l.size(), s.ajudou != null));
		if (s.ajudou != null)
			s.escala = Math.min(s.escala, LARGURA / (letra.width(s.ajudou) * MIUDO));
	}

	/** A altura de tudo o que está escrito, em pontos de letra. */
	private static float alto(int linhas, boolean comNome) {
		return linhas * 10 - 2 + (comNome ? 2 + 8 * MIUDO : 0);
	}

	/** Nome comprido vai em duas linhas: o espaço mais perto do meio, ou −1 se ele cabe numa só. */
	private static int metade(String nome) {
		if (nome.length() <= 13)
			return -1;
		int melhor = -1;
		for (int i = nome.indexOf(' '); i >= 0; i = nome.indexOf(' ', i + 1))
			if (melhor < 0 || Math.abs(i - nome.length() / 2) < Math.abs(melhor - nome.length() / 2))
				melhor = i;
		return melhor;
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.linhas.isEmpty())
			return;
		for (int lado = 0; lado < 2; lado++) {
			pose.pushPose();
			pose.translate(0.5, MEIO, 0.5);
			pose.mulPose(Axis.YP.rotationDegrees(e.giro + lado * 180));
			pose.translate(0, 0, FACE + 0.002f);
			pose.scale(e.escala, -e.escala, e.escala);
			final float alto = -alto(e.linhas.size(), e.ajudou != null) / 2;
			for (int i = 0; i < e.linhas.size(); i++)
				fila.submitText(pose, -letra.width(e.linhas.get(i)) / 2f, i * 10 + alto, e.linhas.get(i), false, Font.DisplayMode.POLYGON_OFFSET, e.lightCoords,
						i == 0 && e.linhas.size() > 1 ? SOMBRA_TINTA : TINTA, 0, 0);
			if (e.ajudou != null) {
				pose.translate(0, e.linhas.size() * 10 + alto, 0);
				pose.scale(MIUDO, MIUDO, 1);
				fila.submitText(pose, -letra.width(e.ajudou) / 2f, 0, e.ajudou, false, Font.DisplayMode.POLYGON_OFFSET, e.lightCoords, TINTA_MIUDA, 0, 0);
			}
			pose.popPose();
		}
	}

	@Override
	public int getViewDistance() {
		return 48;
	}
}
