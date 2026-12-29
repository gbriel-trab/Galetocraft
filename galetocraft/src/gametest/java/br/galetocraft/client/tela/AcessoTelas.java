package br.galetocraft.client.tela;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaloRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.meta.Caminhos.Pergunta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Caminhos.Resposta;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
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

	/** O compadre volta a apontar o próximo passo do jogo, e nada do que o servidor achou vale mais. */
	public static void compadreEsquece() {
		Compadre.esquecer();
		Achados.testeEsquecer();
	}

	/** Como se o servidor tivesse achado isto a tantos blocos daqui; {@code nome} só vale para as vilas. */
	public static void compadreSabe(Que que, String especie, String terra, String quem, String nome, int dx, int dz) {
		final LocalPlayer eu = Minecraft.getInstance().player;
		Achados.testeResponder(eu, new Resposta(new Pergunta(que, especie), Optional.of(eu.blockPosition().offset(dx, 0, dz)), terra, quem, Component.literal(nome)));
	}

	/** O que o servidor respondeu ("" = ainda procura, "não há" = não há), como a página o vê. */
	public static String compadreAchou(Que que, String especie) {
		final Resposta r = Achados.sobre(Minecraft.getInstance().player, que, especie, x -> false);
		return r == null ? "" : r.onde().isEmpty() ? "não há" : r.quem() + "|" + r.terra() + "|" + r.nome().getString() + "|" + r.onde().get().toShortString();
	}

	/** O balão da lição na tela, {esquerda, cabeça, direita, pés}, ou null. */
	public static double[] balao(TelaRinha t) {
		return cantos(t.licoes.balao());
	}

	/** A câmera da Rinha volta aos olhos do treinador, e é assim que a próxima começa. */
	public static void camaraDoComeco(TelaRinha t) {
		CamaraDaRinha.testeVoltar();
		t.testeCinema();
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
