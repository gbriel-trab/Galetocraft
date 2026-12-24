package br.galetocraft.client.tela;

import java.util.List;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;

/** Abre às cenas de teste (que ficam em outro pacote) o que as telas guardam para si. */
public final class AcessoTelas {
	private AcessoTelas() {}

	private static List<String> especies() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie).map(Especie::id).toList();
	}

	/** O Galetário aberto na pluma deste Mestre (a ordem de Plumas.MESTRES). */
	public static Screen pluma(int qual) {
		PaginaPlumas.mostrar(qual);
		return new TelaGaletario(3);
	}

	/** O mapa grande aberto com este lugar no meio, como o bilhete "Agora" abre. */
	public static Screen mapa(BlockPos onde) {
		return new TelaMapa(onde);
	}

	/** O balão da lição na tela, {esquerda, cabeça, direita, pés}, ou null. */
	public static double[] balao(TelaRinha t) {
		return cantos(t.licoes.balao());
	}

	/** O botão "Já sei jogar", do mesmo jeito. */
	public static double[] jaSei(TelaRinha t) {
		return cantos(t.licoes.jaSei());
	}

	private static double[] cantos(Licoes.Alvo a) {
		return a == null ? null : new double[] { a.x(), a.y(), a.x() + a.w(), a.y() + a.h() };
	}

	/** As espécies em que o desenho não achou a cabeça, e por isso o retrato sairia num quadro qualquer. */
	public static List<String> semRosto() {
		final Minecraft mc = Minecraft.getInstance();
		return especies().stream().filter(id -> {
			final var galo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(id)).create(mc.level, EntitySpawnReason.LOAD);
			return !(mc.getEntityRenderDispatcher().getRenderer(galo) instanceof GaloRenderer<?> desenho)
					|| desenho.rosto((LivingEntityRenderState) mc.getEntityRenderDispatcher().getRenderer(galo).createRenderState(galo, 1)).frente() == 0;
		}).toList();
	}

	/** O retrato de todas as espécies: como nos dois cartões da Rinha, um olhando para o outro, ou como na tela do nome de guerra. */
	public static Screen retratos(boolean nome) {
		return new Screen(Component.empty()) {
			@Override
			public void render(GuiGraphics g, int mx, int my, float tick) {
				super.render(g, mx, my, tick);
				final List<String> todas = especies();
				final int lado = nome ? 50 : 36, colunas = 8, linhas = nome ? 3 : 6;
				for (int i = 0; i < todas.size() * (nome ? 1 : 2); i++) {
					final int x = width / 2 + (i % colunas - colunas / 2) * (lado + 3), y = height / 2 + (int) ((i / colunas - linhas / 2.0) * (lado + 3));
					g.fill(x, y, x + lado, y + lado, 0xFF1A0E07);
					TelaBase.retrato(g, todas.get(nome ? i : i / 2), x, y, x + lado, y + lado, nome ? x + lado / 2 + 16 : i % 2 == 0 ? width + 400 : -400, y + lado / 2 - 10);
				}
			}

			@Override
			public boolean isPauseScreen() {
				return false;
			}
		};
	}
}
