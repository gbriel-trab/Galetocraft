package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.client.tela.TelaCompadres;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaGolpes;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.meta.Caderneta.Meta;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Compadres de espiga: da ficha à espiga partida, o golpe novo na lista, o antigo que sai e os pedidos que não valem. */
public final class CompadresCena implements CenaNoJogo {
	private Palco palco;
	private List<UUID> ids;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		ids = palco.bando("taturico:20", "vagalo:20", "pirococo:24", "cocorrego:18", "axococo:9");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(0), g -> g.comMemoria(g.memoria().comApelido("#teimoso")))));
		palco.esperar(5);
		palco.conferir(!Ponteiro.feita(palco, Meta.COMPADRES), "a meta começa vazia");
		primeira();
		listaDeGolpes();
		denovo();
		pedidosFalsos();
		sozinho();
		grandeEIngles();
		palco.limpar();
	}

	private Guardado galeto(int i) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(ids.get(i)));
	}

	private String compadre(int i) {
		return galeto(i).individuo().golpeDeCompadre();
	}

	private void ficha(int i) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(ids.get(i)))));
		palco.esperar(3);
	}

	private void abrir(int i) {
		ficha(i);
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeFita("compadres")));
	}

	/** Clica na linha n da lista: a da esquerda (0) ou a da direita (1). */
	private void linha(int lado, int n) {
		final int[] t = Ponteiro.tela(palco);
		final int x = (t[0] - 404) / 2, y = (t[1] - 226) / 2 + 5 + 12 + 88 + 6 + 12 + n * 13 + 6;
		Ponteiro.clicar(palco, lado == 0 ? x + 90 : x + 300, y);
	}

	private double[] botao() {
		return palco.noCliente(mc -> ((TelaCompadres) mc.screen).testeSegurar());
	}

	private int partiu() {
		return palco.noCliente(mc -> mc.screen instanceof TelaCompadres t ? t.testePartiu() : -2);
	}

	private void primeira() {
		ficha(0);
		palco.foto("ficha");
		abrir(0);
		palco.conferirIgual("TelaCompadres", palco.tela(), "a fita Compadre abre a tela");
		palco.foto("quem");
		palco.fazerNoCliente(mc -> ((TelaCompadres) mc.screen).escolher(ids.get(1)));
		palco.esperar(3);
		Ponteiro.segurar(palco, 30, botao());
		palco.conferirIgual("", compadre(0), "sem escolher os golpes, segurar não faz nada");
		linha(0, 1);
		linha(1, 0);
		palco.foto("escolhidos");
		Ponteiro.segurar(palco, 10, botao());
		palco.esperar(5);
		palco.conferirIgual("", compadre(0), "soltar antes de encher não vale");
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(17);
		palco.foto("segurando");
		palco.esperarAte(40, () -> partiu() >= 4);
		palco.contexto.getInput().releaseMouse(0);
		palco.foto("partiu");
		palco.conferir(!compadre(0).isEmpty() && !compadre(1).isEmpty(), "cada um aprendeu um golpe: " + compadre(0) + " e " + compadre(1));
		palco.esperarAte(40, () -> partiu() >= 24);
		palco.foto("comendo");
		palco.esperarAte(60, () -> partiu() >= 50);
		palco.foto("aprenderam");
		palco.conferir(Ponteiro.feita(palco, Meta.COMPADRES), "meta da caderneta");
		palco.contexto.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
		palco.conferirIgual("TelaGaleto", palco.tela(), "Esc volta à ficha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void listaDeGolpes() {
		final String novo = compadre(1);
		ficha(1);
		palco.fazerNoCliente(mc -> ((TelaGaleto) mc.screen).abrirGolpes());
		palco.esperar(2);
		palco.fazerNoCliente(mc -> {
			final TelaGolpes t = (TelaGolpes) mc.screen;
			if (!t.escolha().contains(novo)) {
				if (t.escolha().size() >= 4)
					t.alternar(t.escolha().get(3));
				t.alternar(novo);
			}
			t.guardar();
		});
		palco.esperar(5);
		final var g = galeto(1);
		palco.conferir(Aprendizado.get().equipados(DadosGaletocraft.get().especie(g.especie()).numero(), g.individuo()).stream().anyMatch(x -> x.id().equals(novo)),
				"o golpe do compadre vai para a Rinha");
		// passa o mouse nas vagas da esquerda até achar a do compadre
		final int[] t = Ponteiro.tela(palco);
		final int livroY = (t[1] - Math.min(t[1] - 12, 240)) / 2;
		Ponteiro.mover(palco, t[0] / 2.0 - 90, livroY + 24 + 7 + 12 + 4 * 24 + 10);
		palco.foto("golpes");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		ficha(1);
		palco.foto("ficha_depois");
	}

	private void denovo() {
		final String antigo = compadre(0);
		abrir(0);
		palco.fazerNoCliente(mc -> ((TelaCompadres) mc.screen).escolher(ids.get(3)));
		palco.esperar(3);
		linha(0, 0);
		linha(1, 1);
		palco.foto("troca_o_antigo");
		Ponteiro.segurar(palco, 30, botao());
		palco.esperarAte(40, () -> !compadre(0).equals(antigo));
		palco.conferir(!compadre(0).equals(antigo) && !compadre(3).isEmpty(), "dividir de novo troca " + antigo + " por " + compadre(0));
		palco.conferir(EquiparGolpes.validos(DadosGaletocraft.get().especie("taturico"), galeto(0).individuo(), List.of(antigo)).isEmpty(), "o antigo saiu da lista dele");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void pedidosFalsos() {
		final String a = compadre(0), c = compadre(2);
		for (Compadres.Dividir d : List.of(new Compadres.Dividir(ids.get(0), ids.get(2), "concentracao", "concentracao"),
				new Compadres.Dividir(ids.get(0), ids.get(0), a, a), new Compadres.Dividir(ids.get(0), UUID.randomUUID(), a, a),
				new Compadres.Dividir(ids.get(0), ids.get(2), a, "nao_existe")))
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(d));
		palco.esperar(5);
		palco.conferir(a.equals(compadre(0)) && c.equals(compadre(2)), "pedido inventado não muda nada");
		// o outro vai para o Plantel com a tela aberta: a tela volta a perguntar com quem
		abrir(0);
		palco.fazerNoCliente(mc -> ((TelaCompadres) mc.screen).escolher(ids.get(2)));
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).sem(ids.get(2))));
		palco.esperar(5);
		palco.conferirIgual("TelaCompadres", palco.tela(), "o compadre sumiu do Bando: a tela continua de pé");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).sem(ids.get(0))));
		palco.esperar(5);
		palco.conferir(!"TelaCompadres".equals(palco.tela()), "o próprio galeto sumiu: a tela fecha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void sozinho() {
		ids = palco.bando("cocorak:15");
		palco.esperar(4);
		abrir(0);
		palco.foto("sozinho");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void grandeEIngles() {
		ids = palco.bando("quetzalcoco:50", "wukoco:50", "cabacoco:40", "sirenoco:30", "frankoco:30");
		palco.esperar(4);
		Ponteiro.telaGrande(palco, () -> {
			abrir(0);
			palco.fazerNoCliente(mc -> ((TelaCompadres) mc.screen).escolher(ids.get(1)));
			palco.esperar(3);
			linha(0, 2);
			palco.foto("grande");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		});
		Ponteiro.emIngles(palco, p -> {
			abrir(2);
			palco.fazerNoCliente(mc -> ((TelaCompadres) mc.screen).escolher(ids.get(3)));
			palco.esperar(3);
			linha(1, 0);
			palco.foto("ingles");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		});
	}
}
