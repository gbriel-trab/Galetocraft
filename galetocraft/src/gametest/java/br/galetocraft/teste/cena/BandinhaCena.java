package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.banda.Batida;
import br.galetocraft.banda.Instrumento;
import br.galetocraft.banda.Regente;
import br.galetocraft.banda.Repertorio;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;

/** A bandinha numa Rinha de verdade: o que ela toca em cada altura da torcida, o fecho, o mudo e o silêncio fora dali. */
public final class BandinhaCena implements CenaNoJogo {
	private Palco palco;
	private final List<Batida> soaram = Collections.synchronizedList(new ArrayList<>());

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		Bandinha.escutar(soaram::add);
		try {
			alturas();
			repertorio();
			mudo();
		} finally {
			Bandinha.escutar(b -> {});
		}
	}

	/** O que soou em tantos ticks, contado por instrumento. */
	private Map<Instrumento, Integer> escutar(int ticks) {
		soaram.clear();
		palco.esperar(ticks);
		final Map<Instrumento, Integer> n = new EnumMap<>(Instrumento.class);
		synchronized (soaram) {
			soaram.forEach(b -> n.merge(b.instrumento(), 1, Integer::sum));
		}
		return n;
	}

	private void torcida(int valor, boolean fio) {
		palco.fazerNoCliente(mc -> Bandinha.ouvir(valor, fio));
		palco.esperar(40); // vira no compasso
	}

	/** Quantas batidas saem em 440 ticks de cada toque, com a torcida cheia. */
	private static int batidas(boolean porUmFio) {
		int n = 0;
		for (Repertorio.Musica m : Repertorio.musicas()) {
			final Regente r = new Regente(m);
			r.ouvir(100, porUmFio);
			for (int i = 0; i < 440; i++)
				n += r.tique().size();
		}
		return n;
	}

	private void alturas() {
		palco.bando("cocorrego:20");
		palco.conferir(escutar(40).isEmpty() && !palco.noCliente(mc -> Bandinha.naRinha()), "fora da Rinha, nada toca");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:18"), "a Rinha abre");
		palco.conferir(palco.noCliente(mc -> Bandinha.naRinha()), "a bandinha está a postos");
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noCliente(mc -> mc.getSituationalMusic() == null), "a música do Minecraft se cala na Rinha");
		final int[] pontos = { 0, 24, 25, 50, 75, 100 };
		final int[] quantos = { 0, 0, 1, 2, 3, 4 };
		for (int i = 0; i < pontos.length; i++) {
			torcida(pontos[i], false);
			final Map<Instrumento, Integer> n = escutar(80);
			palco.conferirIgual(quantos[i], n.size(), "torcida em " + pontos[i] + ": " + palco.noCliente(mc -> Bandinha.regente().nome()) + " " + n);
		}
		palco.foto("cheia");
		// contado no compasso, e não no relógio: com o computador engasgado, a bandinha de verdade perde batidas
		final int calmo = batidas(false), corrido = batidas(true);
		palco.conferir(corrido > calmo, "por um fio a bandinha corre: " + calmo + " batidas viram " + corrido);
		torcida(100, true);
		palco.conferirIgual(4, escutar(80).size(), "e tocam os quatro");
		torcida(30, false);
		final Map<Instrumento, Integer> esfriou = escutar(80);
		palco.conferirIgual(Set.of(Instrumento.ZABUMBA), esfriou.keySet(), "a torcida esfria e os instrumentos saem");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		soaram.clear();
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> !Bandinha.naRinha())), "a frase final acaba e ela se cala");
		palco.conferir(soaram.stream().map(Batida::instrumento).distinct().count() >= 2, "a frase da vitória soou com " + soaram.size() + " batidas");
		palco.conferir(escutar(60).isEmpty(), "depois da Rinha, silêncio");
		palco.conferir(palco.noCliente(mc -> mc.getSituationalMusic() != null), "e a música do Minecraft pode voltar");
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
	}

	/** Cada Rinha tem um toque, nunca o mesmo da anterior. */
	private void repertorio() {
		String antes = "";
		final Set<String> todos = new HashSet<>();
		for (int i = 0; i < 40; i++) {
			final String agora = palco.noCliente(mc -> {
				Bandinha.ouvir(0, false);
				final String n = Bandinha.regente().nome();
				Bandinha.fechar("");
				return n;
			});
			if (agora.equals(antes))
				palco.conferir(false, "repetiu " + agora);
			antes = agora;
			todos.add(agora);
		}
		palco.conferirIgual(5, todos.size(), "em 40 Rinhas tocaram os cinco, sem repetir o anterior: " + todos);
		palco.esperar(60);
	}

	/** O botão da nota, no rodapé da Rinha. */
	private void mudo() {
		palco.limpar();
		palco.bando("cocorrego:20");
		palco.fazerNoCliente(mc -> Opcoes.musica(3));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:18"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		final long fim = System.currentTimeMillis() + 2100;
		while (System.currentTimeMillis() < fim)
			palco.esperar(2);
		palco.foto("botao");
		clicar();
		palco.conferirIgual(0, palco.noCliente(mc -> Opcoes.musica()), "um toque no botão cala a bandinha");
		palco.esperar(3);
		palco.foto("botao_mudo");
		palco.conferirIgual("TelaRinha", palco.tela(), "a Rinha continua");
		clicar();
		palco.conferirIgual(3, palco.noCliente(mc -> Opcoes.musica()), "outro devolve o volume que ela tinha");
		palco.fazerNoCliente(mc -> Opcoes.musica(2));
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		soaram.clear();
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> !Bandinha.naRinha())), "a frase da derrota acaba");
		palco.conferir(!soaram.isEmpty(), "a derrota também tem frase: " + soaram.size() + " batidas");
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
	}

	private void clicar() {
		final double[] onde = palco.noCliente(mc -> {
			final double k = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
			final double[] b = ((TelaRinha) mc.screen).botaoBandinha();
			return new double[] { b[0] * k, b[1] * k };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
	}
}
