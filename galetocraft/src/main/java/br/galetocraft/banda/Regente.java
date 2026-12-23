package br.galetocraft.banda;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Quem conta o tempo da bandinha numa Rinha (ideia 17): a cada tique do jogo diz o que soa. Instrumento entra e sai só na
 * cabeça do compasso, e o andamento também só muda ali, para ninguém tropeçar; o fecho espera a cabeça do tempo. Não
 * conhece o Minecraft: quem toca é o client/banda/Bandinha.
 */
public final class Regente {
	public enum Fecho {
		VITORIA, DERROTA,
		/** A Rinha parou sem vencedor: um toque de zabumba e silêncio. */
		SECO
	}

	private final Repertorio.Musica musica;
	private Toque toque;
	private final Set<Instrumento> tocando = EnumSet.noneOf(Instrumento.class);

	private int torcida;
	private boolean porUmFio, depressa;
	private Fecho pedido;
	private boolean fechando, acabou;
	/** Compasso e passo da próxima batida, o compasso em que o pífano entrou e os tiques que faltam até ela. */
	private int compasso, passo, entradaDoPifano, espera;

	public Regente(Repertorio.Musica musica) {
		this.musica = musica;
		this.toque = musica.toque();
	}

	public String nome() {
		return musica.toque().nome();
	}

	/** A Torcida do jogador agora, e se o galeto dele está por um fio. */
	public void ouvir(int torcida, boolean porUmFio) {
		this.torcida = torcida;
		this.porUmFio = porUmFio;
	}

	/** A Rinha acabou: a bandinha fecha a música deste jeito e para. */
	public void fechar(Fecho como) {
		if (pedido == null)
			pedido = como;
	}

	public Set<Instrumento> tocando() {
		return Set.copyOf(tocando);
	}

	public boolean acabou() {
		return acabou;
	}

	/** Um tique do jogo: o que soa agora (quase sempre, nada). */
	public List<Batida> tique() {
		if (acabou)
			return List.of();
		if (espera > 0) {
			espera--;
			return List.of();
		}
		final int porTempo = toque.passos(false).length;
		if (pedido != null && !fechando && (tocando.isEmpty() || passo % porTempo == 0)) {
			if (pedido == Fecho.SECO)
				return parar(true);
			fechando = true;
			toque = pedido == Fecho.VITORIA ? musica.vitoria() : musica.derrota();
			tocando.addAll(EnumSet.allOf(Instrumento.class));
			compasso = passo = entradaDoPifano = 0;
			depressa = false;
		}
		if (passo == 0) {
			if (fechando && compasso >= toque.compassos(Instrumento.ZABUMBA))
				return parar(false);
			if (!fechando) {
				final boolean tocava = !tocando.isEmpty();
				arrumar();
				if (tocando.isEmpty())
					return tocava ? pancada() : List.of();
			}
		}
		final List<Batida> soam = new ArrayList<>();
		for (Instrumento i : tocando)
			soam.addAll(toque.batidas(i, i == Instrumento.PIFANO ? compasso - entradaDoPifano : compasso, passo));
		espera = toque.passos(depressa)[passo % toque.passos(depressa).length] - 1;
		if (++passo == toque.compasso()) {
			passo = 0;
			compasso++;
		}
		return soam;
	}

	/** Cabeça do compasso: quem entra, quem sai e o andamento. */
	private void arrumar() {
		for (Instrumento i : Instrumento.values())
			if (torcida < i.torcida)
				tocando.remove(i);
			else if (tocando.add(i) && i == Instrumento.PIFANO)
				entradaDoPifano = compasso; // a melodia começa sempre do começo
		if (tocando.isEmpty())
			compasso = 0;
		depressa = porUmFio;
	}

	/** A última batida de quem sai: fecha o compasso que ficou no ar. */
	private List<Batida> pancada() {
		return musica.toque().batidas(Instrumento.ZABUMBA, 0, 0);
	}

	private List<Batida> parar(boolean comToque) {
		final boolean tocava = !tocando.isEmpty();
		acabou = true;
		tocando.clear();
		return comToque && tocava ? pancada() : List.of();
	}
}
