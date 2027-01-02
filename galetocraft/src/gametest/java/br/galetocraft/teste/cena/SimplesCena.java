package br.galetocraft.teste.cena;

import java.util.function.Function;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.tela.TelaEspecie;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaGolpes;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.rinha.AcessoRinha;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** O jeito simples, que é como o jogo vem: fichas em estrelas, fôlego em tracinhos, "mais ›" para ver os números e a Torcida que embala sozinha. */
public final class SimplesCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.bando("pirococo:24", "taturico:12", "cisneve:9");
		palco.esperar(5);
		palco.conferir(!palco.noCliente(mc -> Opcoes.detalhes()), "o jogo vem no jeito simples");
		ficha();
		palco.fazerNoCliente(mc -> Opcoes.detalhes(false));
		rinha();
		palco.fazerNoCliente(mc -> Opcoes.detalhes(false));
	}

	private void abrir(String nome, Function<Minecraft, Screen> qual) {
		palco.fazerNoCliente(mc -> mc.setScreen(qual.apply(mc)));
		palco.esperar(6);
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto(nome);
		});
	}

	private void ficha() {
		abrir("ficha_simples", mc -> new TelaGaleto(null, EquipeTreinador.de(mc.player).todos().getFirst()));
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeDetalhes()));
		palco.conferir(palco.noCliente(mc -> Opcoes.detalhes()), "\"mais ›\" mostra os números");
		palco.foto("ficha_numeros");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeDetalhes()));
		palco.conferir(!palco.noCliente(mc -> Opcoes.detalhes()), "\"menos ›\" volta às estrelas");

		abrir("especie_simples", mc -> new TelaEspecie(null, DadosGaletocraft.get().especie("pirococo")));
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEspecie) mc.screen).testeDetalhes()));
		palco.conferir(palco.noCliente(mc -> Opcoes.detalhes()), "na espécie, \"mais ›\" também mostra");
		palco.foto("especie_numeros");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEspecie) mc.screen).testeDetalhes()));
		palco.conferir(!palco.noCliente(mc -> Opcoes.detalhes()), "e volta");
		palco.conferirIgual(Descobertas.Conhecimento.DESCONHECIDA, palco.noCliente(mc -> Descobertas.de(mc.player).conhecimento("sirenoco")), "o Sirenocó ninguém viu ainda");
		abrir("especie_nova", mc -> new TelaEspecie(null, DadosGaletocraft.get().especie("sirenoco")));
		abrir("golpes_simples", mc -> new TelaGolpes(null, EquipeTreinador.de(mc.player).todos().getFirst()));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private boolean embalo() {
		return palco.noCliente(mc -> ((TelaRinha) mc.screen).testeEmbalo());
	}

	private int valor() {
		return palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("torcida").get("valor").getAsInt());
	}

	/** Torcida cheia no fim da rodada: o golpe seguinte já sai embalado; quem quer guardar desliga com o E, e ela fica cheia. */
	private void rinha() {
		palco.conferir(LutaDeTeste.contraIndomado(palco, "renacoco:20"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.esperar(45);
		final double[] g0 = palco.noCliente(mc -> ((TelaRinha) mc.screen).testeLugar("golpe0"));
		Ponteiro.mover(palco, g0);
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("golpes_na_rinha");
		});
		palco.esperar(6);
		palco.foto("golpes_na_janela_pequena");
		palco.conferir(!embalo(), "sem a Torcida cheia, nada de Embalo");
		palco.fazerNoServidor(p -> AcessoRinha.soCom(p, "G002")); // um golpe de ataque: o de apoio não gasta o Embalo
		vigorCheio();
		palco.fazerNoServidor(p -> AcessoRinha.torcida(p, 100));
		palco.esperar(4);
		LutaDeTeste.acelerar(palco, true);
		golpe();
		palco.conferirIgual(100, valor(), "encher no meio da vez não gasta");
		palco.conferir(embalo(), "Torcida cheia: o próximo golpe já vem embalado");
		palco.foto("embalo_sozinho");
		vigorCheio();
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_E);
		palco.esperar(3);
		palco.conferir(!embalo(), "o E desliga, para guardar");
		golpe();
		palco.conferirIgual(100, valor(), "guardada, a Torcida continua cheia");
		palco.conferir(embalo(), "e na vez seguinte ela oferece de novo");
		vigorCheio();
		golpe();
		palco.conferir(valor() < 100, "embalado, o golpe gasta a Torcida: ficou " + valor());
		palco.conferir(!embalo(), "e o Embalo apaga");
	}

	private void vigorCheio() {
		palco.fazerNoServidor(p -> {
			AcessoRinha.descansarSeus(p);
			AcessoRinha.adversarioAguenta(p);
		});
	}

	private void golpe() {
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_1);
		palco.esperar(3);
		palco.conferir(LutaDeTeste.suaVez(palco), "a rodada passa");
	}
}
