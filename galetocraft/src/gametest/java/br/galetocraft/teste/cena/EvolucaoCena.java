package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.golpe.Evoluindo;
import br.galetocraft.client.tela.EvolucaoNaTela;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaRoda;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.teste.mixin.ChatAcesso;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Evolução: o começo mostra as oito primeiras formas; no nível 20 o jogo avisa uma vez e nenhuma tela se abre; o botão "Evoluir" fecha a tela
 * e ele evolui no mundo, sem perder nada, com ele guardado, ao lado ou na Caixa; o pedido feito no fim de uma Rinha espera a vez e nunca se
 * perde; quem sai no meio volta com ele adulto; e quem não está pronto não evolui nem com pacote mentiroso.
 * GALETO_PARTE: "comeco", "todas" (as oito, com fotos) ou "fila"; vazio roda tudo.
 */
public final class EvolucaoCena implements CenaNoJogo {
	private static final String PARTE = System.getenv().getOrDefault("GALETO_PARTE", "");
	private Palco palco;
	private UUID id;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (PARTE.isEmpty() || PARTE.equals("comeco")) {
			comeco();
			aviso();
			roda();
			aoLado();
			botoes();
			mentiras();
		}
		if (PARTE.isEmpty() || PARTE.equals("fila")) {
			festa();
			doisDeUmaVez();
			caixa();
			interrompida();
			apertado();
		}
		if (PARTE.isEmpty() || PARTE.equals("todas"))
			todas();
	}

	private Guardado galeto(UUID id) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(id));
	}

	private String especie(UUID id) {
		return galeto(id).especie();
	}

	/** Quantas vezes o chat traz este trecho. */
	private long noChat(String trecho) {
		return palco.noCliente(mc -> ((ChatAcesso) mc.gui.getChat()).galetocraft$linhas().stream().filter(m -> m.content().getString().contains(trecho)).count());
	}

	private void limparChat() {
		palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
	}

	private void pedir(UUID qual) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Evolucao.Evoluir(qual)));
	}

	private void subir(UUID id, int ate) {
		palco.fazerNoServidor(p -> XpBando.dar(p, id, DadosGaletocraft.get().xpTotal(ate) - EquipeTreinador.de(p).achar(id).individuo().xp()));
	}

	/** O corpo de quem está evoluindo agora, visto pelo jogo da pessoa: "espécie penas". */
	private int penas() {
		final Integer corpo = palco.noServidor(p -> Evolucao.testeCorpo(p) == null ? null : Evolucao.testeCorpo(p).getId());
		return corpo == null ? 0 : palco.noCliente(mc -> mc.level.getEntity(corpo) instanceof GaloEntity g ? Evoluindo.testePenas(g) : 0);
	}

	private boolean corre() {
		return palco.noServidor(p -> Evolucao.testeCorpo(p) != null);
	}

	/** A cena de agora acaba, e ninguém fica solto. */
	private void acabar() {
		palco.conferir(palco.esperarAte(400, () -> !corre()), "a cena acaba");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.esperar(6);
	}

	private void lugar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0.5 -60 0.5 0 8");
		palco.esperar(6);
	}

	// ----------------------------------------------------------------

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
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new EscolhaInicial.Escolher("pirococo")));
		palco.esperar(4);
		palco.conferirIgual(0, palco.noServidor(p -> EquipeTreinador.de(p).total()), "o adulto não se escolhe");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new EscolhaInicial.Escolher("cinerim")));
		palco.esperar(4);
		palco.conferirIgual("cinerim 1", palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().especie() + " " + EquipeTreinador.de(p).equipe().getFirst().individuo().nivel()), "começa pequeno, no nível 1");
		palco.conferirIgual(20, palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().individuo().pressa()), "e aprende em dobro até o 20");
		palco.fazerNoServidor(br.galetocraft.estreia.Estreia::dispensar);
	}

	private void aviso() {
		lugar();
		limparChat();
		id = palco.bando("cinerim:19", "taturico:30").getFirst();
		palco.esperar(30);
		palco.conferirIgual(0L, noChat("pronto para evoluir"), "no 19 ninguém diz nada");
		subir(id, 20);
		palco.conferirIgual(20, galeto(id).individuo().nivel(), "chegou ao 20");
		palco.conferir(palco.esperarAte(40, () -> noChat("pronto para evoluir") == 1), "no 20 o jogo avisa");
		palco.esperar(30);
		palco.conferirIgual("nenhuma", palco.tela(), "e nenhuma tela se abre sozinha");
		palco.foto("2_aviso");
		palco.conferirIgual("cinerim", especie(id), "sem o pedido, ele continua pequeno");
		subir(id, 21);
		palco.esperar(40);
		palco.conferirIgual(1L, noChat("pronto para evoluir"), "e no nível seguinte não insiste");
	}

	/** Pela roda (segurar R), com ele guardado: a tela fecha, ele pula na frente da pessoa e evolui ali. */
	private void roda() {
		lugar();
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(id, g -> g.comMemoria(g.memoria().comApelido("Faísca")))));
		palco.esperar(3);
		final Guardado antes = galeto(id);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaRoda(false)));
		palco.esperar(8);
		palco.foto("3_roda");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaRoda) mc.screen).testeToque("evoluir")));
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("nenhuma")), "o botão fecha a tela");
		palco.conferir(palco.esperarAte(20, this::corre), "e a evolução começa no mundo");
		palco.conferir(palco.esperarAte(80, () -> penas() > 20), "as penas fecham em volta dele");
		palco.conferirIgual("cinerim", especie(id), "antes do estouro ele ainda é o pequeno");
		palco.conferir(palco.esperarAte(200, () -> especie(id).equals("pirococo")), "no estouro ele vira o Pirococó");
		final Guardado depois = galeto(id);
		palco.conferirIgual(antes.individuo().nivel() + " " + antes.individuo().xp() + " " + antes.individuo().sexo() + " " + antes.memoria().apelido(),
				depois.individuo().nivel() + " " + depois.individuo().xp() + " " + depois.individuo().sexo() + " " + depois.memoria().apelido(), "o mesmo de antes em tudo");
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> EvolucaoNaTela.testeFaixa() != null && EvolucaoNaTela.testeFaixa().para().equals("pirococo"))), "a faixa conta em quem ele virou");
		palco.esperar(12);
		palco.foto("3_faixa");
		palco.conferir(palco.esperarAte(200, () -> !corre()), "a cena acaba");
		palco.conferirIgual("pirococo", palco.noServidor(p -> ColoEMontaria.corpo(p) == null ? "ninguém" : ColoEMontaria.corpo(p).especie()), "e o adulto fica andando com a pessoa");
		palco.comando("tp @p 12.5 -60 0.5 0 8");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null && ColoEMontaria.corpo(p).distanceTo(p) < 6)), "ele acompanha quem anda");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.esperar(20);
		palco.conferirIgual(0, palco.noServidor(p -> Palco.galetos(p).size()), "e volta para a pena como qualquer outro");
	}

	/** Com ele já solto: é aquele mesmo que evolui, e nunca há dois. */
	private void aoLado() {
		lugar();
		id = palco.bando("marulino:22").getFirst();
		palco.esperar(4);
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).achar(id)));
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null)), "o Marulino anda ao lado");
		palco.esperar(20);
		pedir(id);
		palco.conferir(palco.esperarAte(20, this::corre), "começa com ele solto");
		palco.esperar(3);
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "um corpo só");
		pedir(id);
		palco.esperar(3);
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "pedir de novo não começa outra");
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).achar(id)));
		palco.esperar(6);
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "nem soltá-lo faz outro corpo");
		palco.conferir(palco.esperarAte(200, () -> especie(id).equals("cocorrego")), "vira o Cocórrego");
		palco.conferir(palco.esperarAte(200, () -> !corre()), "a cena acaba");
		palco.conferirIgual("1 cocorrego", palco.noServidor(p -> Palco.galetos(p).size() + " " + (ColoEMontaria.corpo(p) == null ? "ninguém" : ColoEMontaria.corpo(p).especie())), "e segue ao lado, um só");
		acabar();
	}

	private void botoes() {
		id = palco.bando("corvino:33", "marulino:12", "taturico:5").getFirst();
		palco.esperar(20);
		palco.foto("4_time");
		palco.esperarAte(200, () -> palco.noCliente(mc -> EvolucaoNaTela.testeFaixa() == null)); // a faixa de quem acabou de evoluir ainda passa: a conta dos traços é só da tela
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
		pedir(novo);
		pedir(UUID.randomUUID());
		pedir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(1).id()));
		palco.esperar(10);
		palco.conferirIgual("trovim false", especie(novo) + " " + corre(), "no 19 não evolui nem com pacote mentiroso");
	}

	// ----------------------------------------------------------------

	/** O defeito que prendia a evolução: ele chega ao 20 no fim da Rinha, e o pedido cai no meio da festa. */
	private void festa() {
		palco.comando("gamemode survival @p");
		limparChat();
		id = palco.bando("cinerim:19", "taturico:30").getFirst();
		palco.fazerNoServidor(p -> XpBando.dar(p, id, DadosGaletocraft.get().xpTotal(20) - 1 - EquipeTreinador.de(p).achar(id).individuo().xp()));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "esporacus:3"), "a Rinha abre");
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(palco.esperarAte(200, () -> galeto(id).individuo().nivel() >= 20), "a vitória leva ao 20");
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena), "a festa ainda corre");
		pedir(id);
		palco.esperar(4);
		palco.conferirIgual("cinerim", especie(id), "na festa ele espera");
		palco.conferir(palco.esperarAte(700, () -> !palco.noServidor(GerenciadorRinhas::emCena)), "a festa acaba");
		palco.conferir(palco.esperarAte(30, this::corre), "e a evolução pedida começa sozinha");
		palco.conferir(palco.esperarAte(200, () -> especie(id).equals("pirococo")), "ele evolui");
		palco.conferirIgual(1L, noChat("pronto para evoluir"), "o aviso veio uma vez, depois da festa");
		acabar();
		palco.comando("gamemode creative @p");
		palco.limpar();
	}

	private void doisDeUmaVez() {
		lugar();
		final List<UUID> dois = palco.bando("dunico:20", "ventisco:20");
		palco.esperar(4);
		pedir(dois.get(0));
		pedir(dois.get(1));
		palco.conferir(palco.esperarAte(700, () -> !especie(dois.get(0)).equals("dunico") && !especie(dois.get(1)).equals("ventisco")), "dois pedidos seguidos: um depois do outro");
		palco.conferirIgual("cocorak cocorion", especie(dois.get(0)) + " " + especie(dois.get(1)), "cada um no seu");
		palco.conferir(palco.esperarAte(400, () -> !corre()), "a cena acaba");
		palco.esperar(10);
		palco.conferirIgual(1, palco.noServidor(p -> Palco.galetos(p).size()), "o primeiro ficou ao lado; o segundo voltou para a pena");
		palco.fazerNoServidor(ColoEMontaria::recolher);
	}

	private void caixa() {
		lugar();
		id = palco.bando("taturico:5", "cisneve:25").get(1);
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).guardarNoPlantel(id)));
		palco.esperar(4);
		pedir(id);
		palco.conferir(palco.esperarAte(220, () -> especie(id).equals("cisnevao")), "da Caixa também evolui");
		palco.conferir(palco.esperarAte(200, () -> !corre()), "a cena acaba");
		palco.esperar(6);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).reservas().stream().anyMatch(g -> g.id().equals(id)) && Palco.galetos(p).isEmpty()), "e volta para a Caixa");
	}

	/** Sair de perto, morrer ou começar uma Rinha no meio: ele evolui do mesmo jeito. */
	private void interrompida() {
		lugar();
		id = palco.bando("oleana:20").getFirst();
		palco.esperar(4);
		pedir(id);
		palco.conferir(palco.esperarAte(60, () -> penas() > 4), "começou");
		palco.comando("tp @p 200.5 -60 0.5 0 8");
		palco.conferir(palco.esperarAte(40, () -> especie(id).equals("esporoco")), "longe da cena, ele já é o adulto");
		palco.esperar(20);
		palco.conferirIgual("false 0", corre() + " " + palco.noServidor(p -> Palco.galetos(p).size()), "e não sobra corpo nenhum");
		lugar();
		id = palco.bando("trovim:20").getFirst();
		palco.esperar(4);
		pedir(id);
		palco.conferir(palco.esperarAte(60, () -> penas() > 4), "começou outra");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "esporacus:3"), "uma Rinha abre no meio");
		palco.conferirIgual("cocorvolt", especie(id), "e ele já entra adulto");
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.emCampo(p) != null && GerenciadorRinhas.emCampo(p).meu().especie().equals("cocorvolt")), "é o adulto que luta");
		LutaDeTeste.ateOFim(palco, true);
		LutaDeTeste.pularFesta(palco);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
	}

	/** Num corredor de um bloco, sem lugar para o adulto na frente: ainda assim ele evolui. */
	private void apertado() {
		palco.comando("fill 28 -60 -2 32 -57 2 minecraft:stone");
		palco.comando("fill 30 -60 0 30 -59 0 minecraft:air");
		palco.comando("tp @p 30.5 -60 0.5 0 8");
		palco.esperar(6);
		id = palco.bando("oleana:20").getFirst();
		palco.esperar(4);
		pedir(id);
		palco.conferir(palco.esperarAte(220, () -> especie(id).equals("esporoco")), "num buraco apertado também evolui");
		palco.conferir(palco.esperarAte(200, () -> !corre()), "e a cena acaba");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("fill 28 -60 -2 32 -57 2 minecraft:air");
	}

	// ----------------------------------------------------------------

	/** As oito, em fotos: acendendo, o casulo, o estouro, crescendo e pronto. */
	private void todas() {
		palco.comando("time set 14000");
		for (Especie e : palco.noServidor(p -> EscolhaInicial.iniciais())) {
			lugar();
			final UUID este = palco.bando(e.id() + ":20").getFirst();
			palco.esperar(6);
			limparChat();
			pedir(este);
			palco.conferir(palco.esperarAte(20, this::corre), e.id() + ": começa");
			final String nome = "5_" + e.formaAdulta() + "_";
			palco.esperarAte(60, () -> penas() > 8);
			palco.foto(nome + "a_acende");
			palco.esperarAte(60, () -> penas() > 40);
			palco.foto(nome + "b_casulo");
			palco.conferir(palco.esperarAte(200, () -> !especie(este).equals(e.id())), e.id() + ": estoura");
			palco.esperar(2);
			palco.foto(nome + "c_estouro");
			palco.esperar(6);
			palco.foto(nome + "d_cresce");
			palco.esperar(26);
			palco.foto(nome + "e_pronto");
			palco.conferirIgual(e.formaAdulta(), especie(este), e.id() + " virou quem devia");
			acabar();
		}
		palco.comando("time set day");
	}
}
