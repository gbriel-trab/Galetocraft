package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaFolha;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Historia;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;

/**
 * "A manhã em que o galo não cantou": o Mestre vencido conta a folha dele, uma vez; o Galetário a guarda; e na Noite dos Mestres, depois do
 * fim, o galeto canta e o céu responde. Com a chave desligada, nada disso aparece. {@code GALETO_HISTORIA=mestre,livro,fim,sai,desligada}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class HistoriaCena implements CenaNoJogo {
	private static final Set<String> SO = Set.of(System.getenv().getOrDefault("GALETO_HISTORIA", "").split(","));

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		try {
			parte("desligada", this::desligada);
			parte("mestre", this::mestre);
			parte("livro", this::livro);
			parte("fim", this::fim);
			parte("sai", this::sai);
		} finally {
			Historia.testeVale(null);
		}
	}

	private void parte(String nome, Runnable acao) {
		if (SO.contains("") || SO.contains(nome))
			acao.run();
	}

	// ---------------------------------------------------------------- ajudas

	private void zerar(boolean vale, List<String> plumas, String... contadas) {
		palco.limpar();
		Historia.testeVale(vale);
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, List.copyOf(plumas));
			Historia.testePor(p, List.of(contadas));
		});
		palco.esperar(4);
	}

	private List<String> contadas() {
		return palco.noServidor(Historia::testeContadas);
	}

	private String onde() {
		return palco.noCliente(mc -> mc.screen instanceof TelaFolha t ? t.testeOnde() : "");
	}

	private boolean tem(String botao) {
		return palco.noCliente(mc -> mc.screen instanceof TelaBase t && t.testeToque(botao) != null);
	}

	private void tocar(String botao) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque(botao)));
		palco.esperar(3);
	}

	private boolean abre() {
		return palco.esperarAte(200, () -> "TelaFolha".equals(palco.tela()));
	}

	private void foto(String nome) {
		Ponteiro.telaGrande(palco, () -> {
			palco.contexto.getInput().setCursorPos(2, 2);
			palco.esperar(3);
			palco.foto(nome);
		});
	}

	// ---------------------------------------------------------------- as partes

	private void desligada() {
		zerar(false, List.of());
		palco.bando("taturico:20");
		PlumasCena.trazer(palco, "mare");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "mare"));
		palco.esperar(170);
		palco.conferirIgual("nenhuma", palco.tela(), "desligada: o Mestre vencido não conta nada");
		palco.conferirIgual(List.of(), contadas(), "desligada: e nada fica anotado");
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(1)));
		palco.esperar(5);
		palco.conferir(!tem("folha"), "desligada: não há folha na página da pluma");
		palco.foto("desligada_livro");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void mestre() {
		zerar(true, List.of());
		final UUID aluno = palco.bando("taturico:20", "axococo:20", "pirococo:20").get(0);
		final MestreEntity mare = PlumasCena.trazer(palco, "mare");
		PlumasCena.treinar(palco, aluno, "mare");
		// a façanha depende da sorte da Rinha (se o aluno cai, outro entra): aqui ela é dada, e quem a reconhece é prova da Rinha
		palco.fazerNoServidor(p -> br.galetocraft.captura.NomeDeGuerra.vitoria(p, java.util.Map.of(aluno, br.galetocraft.rinha.Facanha.RAPA_TUDO)));
		palco.conferir(PlumasCena.vencer(palco), "o treino acaba em vitória");
		palco.conferir(palco.esperarAte(400, () -> !palco.noServidor(GerenciadorRinhas::emCena)), "a cena do fim da Rinha acaba");
		palco.conferirIgual("", onde(), "até aí, nenhuma folha");
		palco.conferir(palco.esperarAte(200, () -> "TelaNome".equals(palco.tela())), "a Torcida grita um nome para quem derrubou os três");
		palco.esperar(120);
		palco.conferirIgual("TelaNome", palco.tela(), "o Mestre espera ela decidir");
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(4);
		final List<String> convites = palco.noCliente(mc -> List.of(Textos.s("cadeira.fala.conta.1"), Textos.s("cadeira.fala.conta.2"), Textos.s("cadeira.fala.conta.3")));
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> mare.fala() != null && convites.contains(mare.fala().getString()))), "ele convida para ouvir");
		palco.esperar(6);
		palco.foto("mestre_1_convida");
		palco.conferir(abre(), "e a folha se abre");
		palco.conferirIgual("mare 0 0", onde(), "sem verso nenhum ainda");
		palco.esperar(4);
		palco.foto("mestre_2_nasce");
		palco.conferir(palco.esperarAte(200, () -> onde().startsWith("mare 2")), "os versos chegam um por um");
		palco.foto("mestre_3_dois_versos");
		palco.conferir(palco.esperarAte(200, () -> "mare 4 0".equals(onde())), "até o quarto");
		foto("mestre_4_toda");
		palco.conferirIgual(List.of(), contadas(), "só conta como ouvida quando se fecha");
		tocar("folha");
		palco.conferirIgual("nenhuma", palco.tela(), "um toque a fecha");
		palco.conferirIgual(List.of("mare"), contadas(), "e ela está contada");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "mare"));
		palco.esperar(170);
		palco.conferirIgual("nenhuma", palco.tela(), "vencer o mesmo Mestre de novo não repete a história");

		// quem não quer esperar os versos toca uma vez; a segunda fecha
		zerar(true, List.of());
		palco.bando("taturico:20");
		PlumasCena.trazer(palco, "braseiro");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.conferir(abre(), "outro Mestre, outra folha");
		tocar("folha");
		palco.conferirIgual("braseiro 4 0", onde(), "um toque traz os versos que faltam");
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(4);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc também a fecha");
		palco.conferirIgual(List.of("braseiro"), contadas(), "e vale como ouvida");

		// quem vai embora antes a lê no livro
		zerar(true, List.of());
		palco.bando("taturico:20");
		PlumasCena.trazer(palco, "faisca");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "faisca"));
		palco.esperar(20);
		palco.comando("tp @p 40.5 -60 0.5");
		palco.esperar(170);
		palco.conferirIgual("nenhuma", palco.tela(), "longe do Mestre nenhuma folha se abre");
		palco.conferirIgual(List.of(), contadas(), "e ela continua por contar");
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(Plumas.MESTRES.indexOf("faisca"))));
		palco.esperar(5);
		palco.conferir(tem("folha"), "mas já está no Galetário");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void livro() {
		zerar(true, List.of("mare", "cascalho", "terreiro"));
		palco.bando("taturico:20");
		for (int i = 0; i < Plumas.MESTRES.size(); i++) {
			final int qual = i;
			palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(qual)));
			palco.esperar(5);
			palco.conferirIgual(Set.of("mare", "cascalho", "terreiro").contains(Plumas.MESTRES.get(i)), tem("folha"), "só a pluma pintada tem folha: " + Plumas.MESTRES.get(i));
		}
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(1)));
		palco.esperar(5);
		foto("livro_1_pluma");
		tocar("folha");
		palco.conferirIgual("mare 4 0", onde(), "no Galetário ela já está toda escrita");
		palco.conferir(!tem("antes") && tem("depois"), "a primeira que ela tem: só há outra adiante");
		foto("livro_2_mare");
		tocar("depois");
		palco.conferirIgual("cascalho 4 0", onde(), "a seta passa para a próxima que ela conhece");
		palco.conferir(tem("antes") && tem("depois"), "e há uma de cada lado");
		tocar("depois");
		palco.conferir("terreiro 4 0".equals(onde()) && !tem("depois"), "a última que ela tem");
		tocar("antes");
		palco.conferirIgual("cascalho 4 0", onde(), "e a outra seta volta");
		tocar("folha");
		palco.conferirIgual("TelaGaletario", palco.tela(), "um toque na folha volta para o livro");
		palco.conferirIgual(1, TelaGaletario.testePlumaTocada(), "na mesma pluma");

		zerar(true, Plumas.MESTRES);
		palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.pluma(-1)));
		palco.esperar(5);
		palco.conferir(tem("noite") && !tem("folha"), "com as nove, antes da Noite, o fim ainda não está ali");
		palco.fazerNoServidor(p -> Historia.testePor(p, List.of(Historia.FIM)));
		palco.esperar(5);
		palco.conferir(tem("folha"), "depois de ouvido, está");
		foto("livro_3_convite");
		tocar("folha");
		palco.conferirIgual("final 4 0", onde(), "a primeira metade do fim");
		foto("livro_4_fim_a");
		tocar("folha");
		palco.conferirIgual("final 4 1", onde(), "e a segunda");
		foto("livro_5_fim_b");
		for (int i = Historia.FOLHAS.size() - 2; i >= 0; i--) {
			tocar("antes");
			palco.conferirIgual(Historia.FOLHAS.get(i) + " 4 0", onde(), "de trás para a frente, as oito");
		}
		palco.conferir(!tem("antes"), "e antes da primeira não há nada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- a Noite dos Mestres

	/** Chama os nove já de noite, com as três lutas vencidas, e espera os presentes acabarem. */
	private void noite(String depois) {
		palco.fazerNoServidor(p -> {
			p.removeAttached(NoiteDosMestres.TIPO);
			p.getInventory().clearContent();
		});
		palco.bando(NoiteCena.BANDO);
		palco.comando("time set midnight");
		palco.esperar(3);
		palco.conferir(palco.noServidor(NoiteDosMestres::chamar), "os nove vêm");
		palco.conferir(NoiteCena.ateAFase(palco, "RODA", 400), "e se sentam");
		palco.esperar(20); // o fogo acende
		palco.fazerNoServidor(NoiteDosMestres::testeVencerAsTres);
		palco.conferir(NoiteCena.ateAFase(palco, "PRESENTES", 400), "depois da festa, os presentes");
		palco.esperar(5);
		palco.fazerNoServidor(NoiteDosMestres::testeAcabarAEspera);
		palco.conferir(NoiteCena.ateAFase(palco, depois, 200), "e depois deles: " + depois);
	}

	private GaloEntity corpo(int qual) {
		return palco.noServidor(p -> {
			final GaloEntity[] r = NoiteDosMestres.testeResposta(p);
			return r == null || r[qual] == null || r[qual].isRemoved() ? null : r[qual];
		});
	}

	private void ouvirOFim() {
		palco.conferir(abre(), "a folha do fim se abre");
		palco.conferir(palco.esperarAte(200, () -> "final 4 0".equals(onde())), "a primeira quadra");
		tocar("folha");
		palco.conferir(onde().endsWith(" 1"), "um toque, e vem a segunda: " + onde());
		tocar("folha");
		palco.conferirIgual("final 4 1", onde(), "outro, e ela se completa");
		tocar("folha");
		palco.conferirIgual("nenhuma", palco.tela(), "e se fecha");
	}

	private void fim() {
		zerar(true, Plumas.MESTRES, Plumas.MESTRES.toArray(String[]::new));
		noite("HISTORIA");
		palco.comando("tp @p ~ ~ ~ 0 2");
		palco.esperar(30);
		palco.foto("fim_1_chama");
		ouvirOFim();
		palco.conferir(palco.esperarAte(20, () -> corpo(0) != null), "o primeiro do Bando vem para o lado dela");
		final GaloEntity cantor = corpo(0);
		palco.conferirIgual("taturico", cantor.especie(), "e é ele mesmo");
		palco.conferir(palco.noServidor(p -> cantor.distanceTo(p) < 5 && p.level().noBlockCollision(cantor, cantor.getBoundingBox())), "perto, e fora de qualquer bloco");
		palco.comando("tp @p ~ ~ ~ 0 -4");
		palco.esperar(26);
		palco.foto("fim_2_canta");
		palco.conferir(palco.esperarAte(200, () -> corpo(1) != null), "faz silêncio, e lá do alto vem a resposta");
		final GaloEntity lenda = corpo(1);
		palco.conferir(palco.noServidor(p -> lenda.isVoando()), "voando");
		palco.comando("tp @p ~ ~ ~ 0 -14");
		double perto = 1e9;
		for (int i = 0; i < 8; i++) {
			palco.esperar(18);
			palco.foto("fim_3_ceu_" + i);
			perto = Math.min(perto, palco.noServidor(p -> (double) lenda.distanceTo(p)));
		}
		palco.conferir(perto > 8 && perto < 24, "passa por cima da roda, sem descer até ela: a " + Math.round(perto) + " blocos");
		palco.conferir(NoiteCena.ateAFase(palco, "ADEUS", 200), "e aí eles se despedem");
		palco.conferir(cantor.isRemoved() && lenda.isRemoved(), "os dois corpos da cena saem do mundo");
		palco.conferir(contadas().contains(Historia.FIM), "o fim está contado");
		palco.conferir(palco.esperarAte(500, () -> "".equals(NoiteCena.fase(palco))), "a noite acaba");
		NoiteCena.limpo(palco, "depois da história");

		palco.limpar();
		noite("ADEUS");
		palco.conferirIgual("nenhuma", palco.tela(), "na Noite seguinte a história não se repete");
		palco.fazerNoServidor(NoiteDosMestres::testeDesfazer);
		palco.esperar(5);
	}

	/** Quem não fecha a folha, e quem vai embora no meio da resposta. */
	private void sai() {
		zerar(true, Plumas.MESTRES);
		noite("HISTORIA");
		palco.conferir(abre(), "a folha se abre");
		Relogio.acelerar(palco, 2400);
		palco.conferir(!"HISTORIA".equals(NoiteCena.fase(palco)), "os nove não esperam a noite inteira: " + NoiteCena.fase(palco));
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.esperar(5);
		palco.conferirIgual(List.of(), contadas(), "e a história fica para a próxima Noite");
		palco.fazerNoServidor(NoiteDosMestres::testeDesfazer);
		palco.esperar(5);

		palco.limpar();
		noite("HISTORIA");
		ouvirOFim();
		palco.conferir(palco.esperarAte(200, () -> corpo(1) != null), "a Lenda vem");
		final List<GaloEntity> corpos = Arrays.asList(corpo(0), corpo(1));
		palco.esperar(20);
		palco.comando("tp @p 200 -60 200");
		palco.esperar(8);
		palco.conferir(corpos.stream().allMatch(c -> c == null || c.isRemoved()), "ela vai embora no meio, e nenhum corpo fica para trás");
		palco.comando("tp @p 0.5 -60 0.5");
		NoiteCena.limpo(palco, "indo embora no meio da resposta");
		palco.conferirIgual(List.of(Historia.FIM), contadas(), "o fim ela já ouviu");
	}
}
