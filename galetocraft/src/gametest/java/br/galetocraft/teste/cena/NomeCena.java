package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Memoria;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.captura.NomeDeGuerra.Escolha;
import br.galetocraft.client.tela.TelaEquipe;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.Facanha;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Nome de guerra: a Torcida grita, a tábua espera a hora e abre, o jogador aceita, escreve ou recusa, o servidor não acredita
 * em pacote mentiroso, a oferta não se perde, e o nome aparece na entrada da Rinha, no cartão e na ficha.
 */
public final class NomeCena implements CenaNoJogo {
	/** O lugar do botão "Escrever outro" na tábua. */
	private static final int ESCREVER = 2;

	private Palco palco;
	private List<UUID> ids;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		ids = palco.bando("taturico:12", "espinhoco:20", "quetzalcoco:70", "vagalo:15", "frankoco:30", "axococo:9");
		palco.fazerNoServidor(p -> p.setAttached(br.galetocraft.jogador.PenaDoJogador.TIPO, 0L));
		sexo(0, Individuo.Sexo.MACHO);
		sexo(1, Individuo.Sexo.FEMEA);
		aceitar();
		escrever();
		recusarEPerder();
		soProntos();
		aCaraDele();
		mentiras();
		rinha();
		ficha();
	}

	private void sexo(int i, Individuo.Sexo sexo) {
		palco.fazerNoServidor(p -> {
			final EquipeTreinador.Guardado g = EquipeTreinador.de(p).achar(ids.get(i));
			Individuo novo = g.individuo();
			while (novo.sexo() != sexo)
				novo = Palco.galeto(g.especie() + ":" + g.individuo().nivel(), p.getRandom()).individuo();
			final Individuo este = novo;
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe().stream().map(x -> x.id().equals(g.id()) ? trocado(x, este) : x).toList(),
					eq.reservas().stream().map(x -> x.id().equals(g.id()) ? trocado(x, este) : x).toList(), true, true));
		});
	}

	private static EquipeTreinador.Guardado trocado(EquipeTreinador.Guardado g, Individuo i) {
		return new EquipeTreinador.Guardado(g.id(), g.especie(), i, g.memoria());
	}

	private Memoria memoria(int i) {
		return palco.noServidor(p -> EquipeTreinador.de(p).achar(ids.get(i)).memoria());
	}

	private int ofertas() {
		return palco.noServidor(p -> NomeDeGuerra.ofertas(p).size());
	}

	/** Uma Rinha acabou em vitória e este galeto fez isto. */
	private void gritar(int i, Facanha f) {
		palco.fazerNoServidor(p -> {
			NomeDeGuerra.vitoria(p, Map.of(ids.get(i), f));
			acabouUmaRinha(p);
		});
	}

	private static void acabouUmaRinha(net.minecraft.server.level.ServerPlayer p) {
		EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(p, null, EventosRinha.Fim.VITORIA, List.of(), List.of(), 10, null, 5));
	}

	private boolean abriu(int limite) {
		return palco.esperarAte(limite, () -> palco.tela().equals("TelaNome"));
	}

	/** Leva o mouse ao botão i da tábua. */
	private void apontar(int i) {
		final int[] m = palco.noCliente(mc -> {
			final int[] b = ((TelaNome) mc.screen).meioDoBotao(i);
			return new int[] { b[0] * mc.getWindow().getGuiScale(), b[1] * mc.getWindow().getGuiScale() };
		});
		palco.contexto.getInput().setCursorPos(m[0], m[1]);
		palco.esperar(2);
	}

	private void clicar(int i) {
		apontar(i);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(2);
		palco.contexto.getInput().setCursorPos(0, 0);
		palco.esperar(4);
	}

	private void aceitar() {
		// a cena final do fim da Rinha vem antes; e quem já abriu outra tela não é interrompido
		gritar(0, Facanha.TEIMOSO);
		palco.conferirIgual(1, ofertas(), "a Torcida gritou um nome");
		palco.esperar(60);
		palco.conferirIgual("nenhuma", palco.tela(), "três segundos depois, o jogador ainda está solto");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEquipe()));
		palco.esperar(140);
		palco.conferirIgual("TelaEquipe", palco.tela(), "não atropela a tela que o jogador abriu");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.contexto.getInput().holdKey(o -> o.keyUp);
		palco.esperar(30);
		palco.conferirIgual("nenhuma", palco.tela(), "andando, também não");
		palco.contexto.getInput().releaseKey(o -> o.keyUp);
		palco.conferir(abriu(30), "parado e sem tela, a tábua sobe");
		palco.esperar(12);
		palco.foto("1_teimoso");
		palco.conferirIgual(4, palco.noCliente(mc -> ((TelaNome) mc.screen).quantosBotoes()), "o da Torcida, o que tem a cara dele, escrever outro, sem nome");
		for (int i = 0; i < 4; i++) {
			apontar(i);
			palco.foto("1_dica_" + i);
		}
		palco.comando("advancement revoke @p everything"); // a cena da caderneta, no mesmo mundo, marca todas
		clicar(0);
		palco.conferirIgual("nenhuma", palco.tela(), "aceitar fecha a tábua");
		palco.conferir(palco.noCliente(mc -> !mc.options.hideGui), "a barra e o chat voltam");
		palco.conferirIgual("#teimoso", memoria(0).apelido(), "o nome ficou com ele");
		palco.conferir(Ponteiro.feita(palco, br.galetocraft.meta.Caderneta.Meta.APELIDO), "a caderneta marca o nome de guerra");
		palco.conferirIgual(0, ofertas(), "nada mais a responder");
		palco.foto("1_pegou");
		// uma vez por galeto na vida
		gritar(0, Facanha.SABONETE);
		palco.conferirIgual(0, ofertas(), "quem já tem nome não recebe outro");
	}

	private void escrever() {
		gritar(1, Facanha.ENGOMADINHO);
		palco.conferir(abriu(200), "o segundo galeto também ganha o dele");
		palco.esperar(12);
		palco.foto("2_engomadinha");
		clicar(ESCREVER);
		palco.foto("2_caixa_vazia");
		palco.contexto.getInput().pressKey(257);
		palco.esperar(2);
		palco.conferirIgual("TelaNome", palco.tela(), "Enter sem escrever nada não manda nada");
		palco.contexto.getInput().typeChars("a Rainha do Milho Verde e do Terreiro");
		palco.esperar(2);
		palco.conferirIgual(Apelidos.TAMANHO, palco.noCliente(mc -> ((TelaNome) mc.screen).caixa().getValue().length()), "a caixa para em 20 letras");
		palco.foto("2_caixa_cheia");
		// Esc volta às respostas; o que foi escrito fica
		palco.contexto.getInput().pressKey(256);
		palco.esperar(2);
		palco.conferirIgual("TelaNome", palco.tela(), "Esc na caixa volta às respostas");
		clicar(ESCREVER);
		palco.fazerNoCliente(mc -> ((TelaNome) mc.screen).caixa().setValue(""));
		palco.contexto.getInput().typeChars("a Rainha do Milho");
		palco.esperar(3);
		palco.foto("2_caixa");
		palco.contexto.getInput().pressKey(257);
		palco.esperar(5);
		palco.conferirIgual("Rainha do Milho", memoria(1).apelido(), "o nome escrito, sem repetir o artigo");
		palco.conferirIgual("Espinhocó, a Rainha do Milho", palco.noServidor(p -> Apelidos.nome(br.galetocraft.texto.Textos.Lingua.PT, EquipeTreinador.de(p).achar(ids.get(1)))), "nome completo");
	}

	private void recusarEPerder() {
		// Esc decide depois: volta na próxima Rinha
		gritar(2, Facanha.VOLTA_POR_CIMA);
		palco.conferir(abriu(200), "nome comprido");
		palco.esperar(12);
		palco.foto("3_quetzalcoco");
		palco.contexto.getInput().pressKey(256);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		palco.conferirIgual(1, ofertas(), "e a oferta continua guardada");
		palco.esperar(200);
		palco.conferirIgual("nenhuma", palco.tela(), "sem insistir");
		// morrer e voltar não perde a oferta
		palco.comando("kill @p");
		palco.esperar(25);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(20);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferirIgual(1, ofertas(), "nem depois de morrer");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		// outra Rinha começa antes da hora: a tábua espera a segunda acabar
		palco.fazerNoServidor(NomeCena::acabouUmaRinha);
		final UUID alvo = RinhaNoPalco.indomado(palco, "axococo:5", 0.5, 6.5);
		palco.conferir(RinhaNoPalco.lancar(palco, alvo), "outra Rinha logo em seguida");
		palco.esperar(160);
		palco.conferirIgual("TelaRinha", palco.tela(), "no meio da Rinha, nada de tábua");
		RinhaNoPalco.vez(palco);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("nenhuma")), "fugiu");
		palco.conferir(abriu(200), "a Torcida grita de novo depois da Rinha");
		palco.esperar(8);
		clicar(3);
		palco.conferir(memoria(2).nomeOferecido() && memoria(2).apelido().isEmpty(), "recusar deixa sem nome");
		gritar(2, Facanha.SABONETE);
		palco.conferirIgual(0, ofertas(), "e a Torcida não oferece outro");
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, alvo).discard());
	}

	private void soProntos() {
		palco.comando("gamerule galetocraft:so_nomes_prontos true");
		gritar(3, Facanha.PE_DE_RAIO);
		palco.conferir(abriu(200), "num mundo só de nomes prontos, a Torcida também grita");
		palco.esperar(12);
		palco.foto("4_so_prontos");
		palco.conferirIgual(3, palco.noCliente(mc -> ((TelaNome) mc.screen).quantosBotoes()), "sem o botão de escrever");
		responder(3, Escolha.ESCREVER.ordinal(), "Fulano");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
		palco.conferir(memoria(3).apelido().isEmpty() && !memoria(3).nomeOferecido(), "pacote com nome escrito é recusado");
		palco.foto("4_recusado");
		palco.conferir(abriu(60), "e a oferta volta");
		palco.esperar(8);
		clicar(0);
		palco.conferirIgual("#pe_de_raio", memoria(3).apelido(), "o pronto vale");
		palco.comando("gamerule galetocraft:so_nomes_prontos false");
	}

	/** O segundo botão: um apelido que combina com a espécie, em vez do que a Torcida gritou. */
	private void aCaraDele() {
		gritar(5, Facanha.SABONETE);
		palco.conferir(abriu(200), "a Torcida grita para o Axococó");
		palco.esperar(12);
		palco.foto("4_a_cara_dele");
		responder(5, Escolha.DA_ESPECIE.ordinal(), "Vulcão");
		palco.conferir(memoria(5).apelido().isEmpty() && !memoria(5).nomeOferecido(), "Vulcão é do Pirococó: para o Axococó não vale");
		palco.esperarAte(100, () -> palco.tela().equals("TelaNome"));
		palco.esperar(8);
		clicar(1);
		final String ficou = memoria(5).apelido();
		palco.conferir(Apelidos.daEspecie(br.galetocraft.texto.Textos.Lingua.PT, "axococo").contains(ficou), "ele ficou com um dos nomes do Axococó: " + ficou);
		palco.conferirIgual(0, ofertas(), "e a Torcida já não pergunta");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(5), g -> g.comMemoria(Memoria.NOVA))));
	}

	private void responder(int i, int escolha, String texto) {
		final UUID id = i < 0 ? UUID.randomUUID() : ids.get(i);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new NomeDeGuerra.Resposta(id, escolha, texto)));
		palco.esperar(3);
	}

	private void mentiras() {
		responder(4, Escolha.ESCREVER.ordinal(), "Sem Convite");
		palco.conferir(memoria(4).apelido().isEmpty() && !memoria(4).nomeOferecido(), "galeto sem oferta não ganha nome");
		palco.fazerNoServidor(p -> NomeDeGuerra.vitoria(p, Map.of(ids.get(4), Facanha.RAPA_TUDO, ids.get(5), Facanha.TEIMOSO)));
		palco.conferir(ofertas() == 1 && palco.noServidor(p -> NomeDeGuerra.ofertas(p).get(0).galeto().equals(ids.get(4))), "duas façanhas na mesma Rinha: só a mais rara");
		responder(-1, Escolha.ACEITAR.ordinal(), "");
		responder(4, 7, "");
		responder(4, -1, "");
		responder(4, Escolha.ESCREVER.ordinal(), "§ # \n\u200b ");
		palco.conferir(ofertas() == 1 && memoria(4).apelido().isEmpty(), "escolha inventada, galeto dos outros e nome vazio não mudam nada");
		// a cada resposta recusada a Torcida pergunta de novo, quando o jogador sossega: a tábua fecha aqui, e não no meio da próxima conta
		abriu(200);
		palco.fazerNoCliente(mc -> {
			br.galetocraft.client.tela.TelaNome.ouvir(null);
			mc.setScreen(null);
		});
		responder(4, Escolha.ESCREVER.ordinal(), "§l#teimoso\n§r  Zé   Bonito");
		palco.conferirIgual("lteimoso r Zé Bonito", memoria(4).apelido(), "código de cor e cerquilha saem do nome, e a quebra de linha vira espaço");
		// o galeto foi embora antes da resposta
		palco.fazerNoServidor(p -> {
			NomeDeGuerra.vitoria(p, Map.of(ids.get(5), Facanha.TEIMOSO));
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe().stream().filter(g -> !g.id().equals(ids.get(5))).toList(),
					eq.reservas().stream().filter(g -> !g.id().equals(ids.get(5))).toList(), true, true));
			acabouUmaRinha(p);
		});
		palco.esperar(180);
		palco.conferirIgual("nenhuma", palco.tela(), "galeto que foi embora não abre a tábua");
		palco.conferirIgual(0, ofertas(), "e a oferta dele some");
	}

	/** A entrada com o nome completo, o cartão e a faixa da abertura. */
	private void rinha() {
		final UUID alvo = RinhaNoPalco.indomado(palco, "axococo:9", 0.5, 6.5);
		palco.conferir(RinhaNoPalco.lancar(palco, alvo), "Rinha com quem tem nome");
		palco.esperar(8);
		palco.foto("5_abertura");
		RinhaNoPalco.vez(palco);
		palco.esperar(45);
		palco.foto("5_entrada");
		final String log = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().get("log").toString());
		palco.conferir(log.contains("Taturico, o Teimoso, entra no terreiro!") || log.contains("Taturico the Stubborn struts into the yard!"), "anunciado com o nome completo: " + log);
		palco.conferirIgual("Taturico", palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("meu").get("nome").getAsString()), "no resto da luta, o nome curto");
		// trocar: o segundo também é anunciado; de volta, o primeiro já não é
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
		palco.esperar(8);
		RinhaNoPalco.vez(palco);
		palco.foto("5_troca");
		final String depois = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().get("log").toString());
		palco.conferir(depois.contains("Rainha do Milho"), "quem entra depois também é anunciado: " + depois);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.esperarAte(60, () -> palco.tela().equals("nenhuma"));
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, alvo).discard());
	}

	/** A ficha: nome completo e a linha de história, com o que se sabe de cada um. */
	private void ficha() {
		palco.fazerNoServidor(p -> {
			final Memoria[] m = { new Memoria("#teimoso", true, false, true, "minecraft:savanna", 2, 12, 9, ""),
					new Memoria("Rainha do Milho", true, true, false, "minecraft:old_growth_spruce_taiga", 114, 1, 1, "Maria_do_Terreiro1"),
					Memoria.NOVA, new Memoria("#pe_de_raio", true, false, false, "", 0, 0, 0, ""),
					new Memoria("#duro_na_queda", true, false, false, "outromod:mato_sem_nome", 30, 40, 0, "Zeca") };
			EquipeTreinador eq = EquipeTreinador.de(p);
			for (int i = 0; i < m.length; i++) {
				final Memoria nova = m[i];
				eq = eq.mudar(ids.get(i), g -> g.comMemoria(nova));
			}
			EquipeTreinador.gravar(p, eq);
		});
		palco.esperar(5);
		for (int i = 0; i < 5; i++) {
			final UUID id = ids.get(i);
			palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(id))));
			palco.esperar(6);
			palco.foto("6_ficha_" + i);
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
