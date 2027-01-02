package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Map;

import br.galetocraft.client.tela.TelaAlas;
import br.galetocraft.client.tela.TelaCaderneta;
import br.galetocraft.client.tela.TelaCartela;
import br.galetocraft.client.tela.TelaEstandarte;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaPrancheta;
import br.galetocraft.client.tela.TelaRecados;
import br.galetocraft.desafio.Escada;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.meta.Caderneta;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** As orelhas do Galetário: cada uma abre a sua página, as fitas de cima voltam para o livro, em janela pequena e grande. */
public final class OrelhasCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12");
		palco.fazerNoServidor(p -> { // quem começa ainda não tem os recados: aqui, já passou do começo
			Escada.testePor(p, 0, 3);
			List.of(Caderneta.Meta.values()).subList(0, 6).forEach(m -> Caderneta.marcar(p, m)); // com seis cumpridas, todas as metas grandes estão à vista
			Guia.testePassos(p, List.of(Passo.values()));
			Recados.guardar(p, Recados.Assunto.values()[0], Component.literal("Um recado de teste"), null);
		});
		for (int[] janela : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
			palco.contexto.getInput().resizeWindow(janela[0], janela[1]);
			palco.esperar(5);
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(1)));
			palco.esperar(5);
			palco.foto("livro_" + janela[0]);
			metas(palco);
			abre(palco, 0, TelaRecados.class);
			for (Map.Entry<String, Class<? extends Screen>> pagina : List.<Map.Entry<String, Class<? extends Screen>>>of(Map.entry("cartelas", TelaCartela.class), Map.entry("alas", TelaAlas.class),
					Map.entry("escada", TelaEstandarte.class))) { // as três moram dentro das metas
				metas(palco);
				Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("grande_" + pagina.getKey())));
				palco.conferir(palco.noCliente(mc -> pagina.getValue().isInstance(mc.screen)), "a meta " + pagina.getKey() + " abre a página dela");
			}
			palco.foto("pagina_" + janela[0]);
			abre(palco, 1, TelaMapa.class);
			palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
			palco.esperar(2);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaEstandarte), "Esc no mapa volta para a página do livro");
			clicar(palco, livro(palco)[0] - 8, livro(palco)[1] + 24 + 8 + 26 + 10);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaPrancheta), "a orelha do outro lado abre o Livro de Plantas");
			palco.esperar(40);
			palco.foto("plantas_" + janela[0]);
			palco.contexto.getInput().pressKey(InputConstants.KEY_ESCAPE);
			palco.esperar(2);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaEstandarte), "Esc no Livro de Plantas volta para a página do livro");
			clicar(palco, livro(palco)[0] - 8, livro(palco)[1] + 24 + 8 + 10);
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaCaderneta), "a orelha Voltar leva da página do estandarte às metas");
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("grande_plumas")));
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaGaletario t && t.testeAba() == 3), "as plumas também se abrem pelas metas");
			metas(palco);
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaCaderneta) mc.screen).testeToque("fita1")));
			palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaGaletario t && t.testeAba() == 1), "e a fita das espécies volta para o livro");
		}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	/** A fita das metas é a última do alto, em qualquer página do livro. */
	private static void metas(Palco palco) {
		clicar(palco, livro(palco)[0] + 380 - 24, livro(palco)[1] + 10);
		palco.conferir(palco.noCliente(mc -> mc.screen instanceof TelaCaderneta), "a fita das metas abre as metas, e abriu " + palco.tela());
	}

	/** O canto do livro (380×240, no meio da tela). */
	private static double[] livro(Palco palco) {
		return palco.noCliente(mc -> new double[] { (mc.screen.width - 380) / 2, (mc.screen.height - Math.min(mc.screen.height - 12, 240)) / 2 });
	}

	private static void abre(Palco palco, int orelha, Class<? extends Screen> tela) {
		final double[] l = livro(palco);
		clicar(palco, l[0] + 380 + 9, l[1] + 24 + 8 + 26 * orelha + 10);
		palco.conferir(palco.noCliente(mc -> tela.isInstance(mc.screen)), "a orelha " + orelha + " abre " + tela.getSimpleName());
	}

	private static void clicar(Palco palco, double x, double y) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * e, y * e);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
	}
}
