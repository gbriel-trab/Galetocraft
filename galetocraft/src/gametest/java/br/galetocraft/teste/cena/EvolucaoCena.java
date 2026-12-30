package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaEvolucao;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.rinha.XpBando;

/**
 * Evolução: o começo mostra as oito primeiras formas; ao chegar ao nível 20 a pergunta sobe sozinha; "agora não" espera o nível seguinte;
 * o "sim" troca o pequeno pelo grande sem perder nada, também com ele andando ao lado; os botões do Bando e da página; e quem não está
 * pronto não evolui nem com pacote mentiroso.
 */
public final class EvolucaoCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		comeco();
		pergunta();
		sim();
		botoes();
		mentiras();
		todas();
	}

	private Guardado galeto(UUID id) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(id));
	}

	private void comeco() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaInicial()));
		palco.esperar(12);
		palco.foto("1_comeco");
		palco.fazerNoCliente(mc -> ((TelaInicial) mc.screen).escolher("cinerim"));
		palco.esperar(2);
		palco.foto("1_comeco_cinerim");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, false)));
		palco.esperar(4);
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new EscolhaInicial.Escolher("pirococo")));
		palco.esperar(4);
		palco.conferirIgual(0, palco.noServidor(p -> EquipeTreinador.de(p).total()), "o adulto não se escolhe");
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new EscolhaInicial.Escolher("cinerim")));
		palco.esperar(4);
		palco.conferirIgual("cinerim 1", palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().especie() + " " + EquipeTreinador.de(p).equipe().getFirst().individuo().nivel()), "começa pequeno, no nível 1");
		palco.conferirIgual(20, palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().individuo().pressa()), "e aprende em dobro até o 20");
		palco.fazerNoServidor(br.galetocraft.estreia.Estreia::dispensar);
	}

	private boolean abriu(int limite) {
		return palco.esperarAte(limite, () -> palco.tela().equals("TelaEvolucao"));
	}

	private void subir(UUID id, int ate) {
		palco.fazerNoServidor(p -> XpBando.dar(p, id, (DadosGaletocraft.get().xpTotal(ate) - EquipeTreinador.de(p).achar(id).individuo().xp())));
	}

	private void clicar(String botao) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEvolucao) mc.screen).testeToque(botao)));
		palco.esperar(4);
	}

	private UUID id;

	private void pergunta() {
		id = palco.bando("cinerim:19", "taturico:30").getFirst();
		palco.esperar(40);
		palco.conferirIgual("nenhuma", palco.tela(), "no 19 ninguém pergunta nada");
		subir(id, 20);
		palco.conferirIgual(20, galeto(id).individuo().nivel(), "chegou ao 20");
		palco.conferir(abriu(60), "no 20 a pergunta sobe sozinha");
		palco.esperar(10);
		palco.foto("2_pergunta");
		palco.conferirIgual("cinerim", galeto(id).especie(), "sem resposta, ele continua pequeno");
		clicar("depois");
		palco.conferirIgual("nenhuma", palco.tela(), "agora não: fecha");
		palco.esperar(60);
		palco.conferirIgual("nenhuma", palco.tela(), "e não insiste no mesmo nível");
		subir(id, 21);
		palco.conferir(abriu(60), "no nível seguinte pergunta de novo");
		palco.conferirIgual("cinerim", galeto(id).especie(), "e ele ainda é o Cinerim");
	}

	private void sim() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).achar(id)));
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null)), "o Cinerim anda ao lado");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(id, g -> g.comMemoria(g.memoria().comApelido("Faísca")))));
		final Guardado antes = galeto(id);
		palco.esperar(3);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEvolucao(null, EquipeTreinador.de(mc.player).achar(id))));
		palco.esperar(3);
		clicar("evoluir");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> mc.screen instanceof TelaEvolucao t && !t.testeFase().equals("pergunta"))), "o sim começa a cena");
		final Guardado depois = galeto(id);
		palco.conferirIgual("pirococo", depois.especie(), "é um Pirococó");
		palco.conferirIgual(antes.individuo().nivel() + " " + antes.individuo().xp() + " " + antes.individuo().sexo() + " " + antes.memoria().apelido(),
				depois.individuo().nivel() + " " + depois.individuo().xp() + " " + depois.individuo().sexo() + " " + depois.memoria().apelido(), "o mesmo de antes em tudo");
		for (int ms : new int[] { 500, 1500, 2400, 3100, 3450, 3800, 4700 }) {
			palco.fazerNoCliente(mc -> ((TelaEvolucao) mc.screen).testeInstante(ms));
			palco.esperar(1);
			palco.foto("3_cena_" + ms);
		}
		clicar("fim");
		palco.conferirIgual("nenhuma", palco.tela(), "o fim da cena fecha a tela");
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null && ColoEMontaria.corpo(p).especie().equals("pirococo"))), "ao lado, agora anda o Pirococó");
		palco.esperar(20);
		palco.foto("3_ao_lado");
		palco.fazerNoServidor(ColoEMontaria::recolher);
	}

	private void botoes() {
		id = palco.bando("corvino:33", "marulino:12", "taturico:5").getFirst();
		palco.conferir(abriu(60), "quem já está acima do 20 também é perguntado");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(8);
		palco.foto("4_bando");
		palco.conferir(palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeToque("evoluir") != null), "o botão de evoluir de quem está pronto");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeToque("galeto1")));
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> ((TelaEquipe) mc.screen).testeToque("evoluir") == null && ((TelaEquipe) mc.screen).testeToque("golpes") != null), "e não no que ainda é pequeno");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(mc.screen, EquipeTreinador.de(mc.player).achar(id))));
		palco.esperar(8);
		palco.foto("4_pagina");
		palco.conferir(palco.noCliente(mc -> ((TelaGaleto) mc.screen).testeFita("evoluir") != null), "e na página dele");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, EquipeTreinador.de(mc.player).equipe().get(1))));
		palco.esperar(8);
		palco.foto("4_pagina_pequeno");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void mentiras() {
		final UUID novo = palco.bando("trovim:19", "cocorvolt:60").getFirst();
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Evolucao.Evoluir(novo)));
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Evolucao.Evoluir(UUID.randomUUID())));
		palco.esperar(6);
		palco.conferirIgual("trovim", galeto(novo).especie(), "no 19 não evolui nem com pacote mentiroso");
	}

	/** As oito, no instante em que o grande aparece. */
	private void todas() {
		for (Especie e : palco.noServidor(p -> EscolhaInicial.iniciais())) {
			final UUID este = palco.bando(e.id() + ":20").getFirst();
			palco.conferir(abriu(60), e.id() + ": pergunta");
			clicar("evoluir");
			palco.esperarAte(40, () -> palco.noCliente(mc -> mc.screen instanceof TelaEvolucao t && !t.testeFase().equals("pergunta")));
			palco.fazerNoCliente(mc -> ((TelaEvolucao) mc.screen).testeInstante(5200));
			palco.esperar(2);
			palco.foto("5_" + e.formaAdulta());
			palco.conferirIgual(e.formaAdulta(), galeto(este).especie(), e.id() + " virou quem devia");
			clicar("fim");
		}
	}
}
