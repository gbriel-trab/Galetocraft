package br.galetocraft.rinha;

import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jspecify.annotations.Nullable;

/**
 * Um galeto que luta como chefe. O Vigor dele vale o de vários, a barra tem riscos, e a cada risco a luta muda: nenhum golpe
 * passa de um risco, então ninguém resolve um chefe de uma vez só. As contas em porcentagem (Chamusca, Veneno, curas) saem
 * sempre do Vigor de um galeto ({@link Combatente#vigorDeUm}).
 * <p>
 * Cada chefe escreve nos ganchos só o que é dele, e nenhum truque é escondido: a linha do {@link #aviso} diz na tela o que vale
 * agora. Os ganchos rodam dentro da rodada, na ordem dela, e contam o que aconteceu com {@link Rinha#narrar}. Quem está fora
 * deste pacote pega o chefe pronto em {@link Chefes}.
 */
public abstract class Chefe {
	/** Quantos galetos vale o Vigor dele. */
	final double vigor;
	/** Onde ficam os riscos, em partes do Vigor inteiro, do maior para o menor (2/3 e 1/3 = três partes). */
	final double[] riscos;
	/** Quantas vezes maior ele é desenhado. */
	float tamanho = 1;
	/** A coroa que se vê nele: 1 de bronze, 2 de prata, 3 de ouro (0 = nenhuma). */
	int coroa;
	/** Quanto por cento os golpes dele machucam a mais. */
	int teimosia;
	/** O nome dele, já na língua do jogador (null = o da espécie). */
	@Nullable String nome;
	/** O Vigor que ele divide com outras Rinhas (null = é só desta). */
	@Nullable Poco poco;

	/** O galeto que é o chefe: o primeiro do lado de lá ou, em lutas seguidas, o último. */
	Combatente quem;
	/** Quantos riscos já passaram (0 = a primeira parte da luta). */
	int parte;
	/** Viradas de rodada até ele voltar a agir. */
	private int parado;
	/** O Vigor dele quando a vez de agora começou (para saber quanto sair do poço). */
	private int vigorAntes;

	Chefe(double vigor, double... riscos) {
		this.vigor = vigor;
		this.riscos = riscos;
	}

	/** O que o jogador precisa saber agora, para a plaquinha debaixo do cartão. {@code cuidado}: a hora é de se segurar. */
	record Aviso(String texto, boolean cuidado) {}

	/**
	 * Vigor de que várias Rinhas tiram ao mesmo tempo (o Mutirão, o galo que não dorme). É contado em galetos, e não em pontos,
	 * porque cada pessoa luta no nível do seu Bando.
	 */
	public interface Poco {
		/** Quantos galetos de Vigor ainda há, e quantos havia no começo (pode crescer, se chega mais gente). */
		double resta();

		double inteiro();

		void tirar(double galetos);
	}

	// ------------------------------------------------------------------ o que cada chefe escreve

	/** O campo está pronto, e ninguém entrou nele ainda. */
	void aoArmar(Rinha r) {}

	/** Os dois já entraram em campo, e a primeira rodada vai começar. */
	void aoComecar(Rinha r) {}

	/** O Vigor dele parou num risco, e a parte seguinte (1, 2...) começa agora, no fim da rodada. */
	void aoMudar(Rinha r, int parte) {}

	/** A rodada virou. */
	void aoVirarRodada(Rinha r) {}

	/** O golpe que ele escolhe, ou null para jogar como qualquer galeto. */
	@Nullable Golpe escolher(Rinha r) {
		return null;
	}

	/** Este ataque não entra nele? Quem devolve true já contou o que aconteceu com quem bateu. */
	boolean barra(Rinha r, Combatente quemBate) {
		return false;
	}

	/** Um galeto do jogador entrou em Embalo. */
	void aoEmbalar(Rinha r) {}

	/** Por que ele não age nesta rodada: a frase que entra no lugar do golpe dele. */
	String porQueNaoAge(Rinha r) {
		return r.t("chefe.parado", r.nomeDele());
	}

	/** O que vale agora (null = nada a dizer). */
	@Nullable Aviso aviso(Rinha r) {
		return null;
	}

	// ------------------------------------------------------------------ o que a Rinha chama

	/** Antes de todos entrarem: o Vigor cresce e o primeiro risco vale. */
	final void preparar(Rinha r) {
		quem = r.seguidas ? r.advs.getLast() : r.adv;
		quem.comVigorDe(poco != null ? poco.inteiro() : vigor);
		quem.nomeProprio = nome;
		quem.tamanho = tamanho;
		quem.coroa = coroa;
		marcarRisco();
		if (poco != null)
			quem.hp = emPontos(poco.resta());
	}

	private void marcarRisco() {
		quem.risco = parte < riscos.length ? (int) Math.ceil(quem.hpMax * riscos[parte] - 1e-9) : 0;
	}

	/** Ele fica sem agir nas próximas rodadas (a de agora já acabou). */
	final void parar(int rodadas) {
		parado = Math.max(parado, rodadas + 1);
	}

	/** Ele age nesta rodada? */
	boolean age() {
		return parado == 0;
	}

	/** Quem está em campo do lado de lá passa esta rodada sem agir? */
	boolean quieto(Rinha r) {
		return r.adv == quem && !age();
	}

	/** Fim da rodada: se o Vigor dele parou num risco, a luta muda. */
	final void olharRisco(Rinha r) {
		if (r.adv != quem || !quem.vivo() || !quem.noRisco())
			return;
		parte++;
		marcarRisco();
		aoMudar(r, parte);
	}

	final void virarRodada(Rinha r) {
		if (parado > 0)
			parado--;
		aoVirarRodada(r);
	}

	// ---- o poço

	private int emPontos(double galetos) {
		return galetos < 1e-6 ? 0 : (int) Math.max(1, Math.min(quem.hpMax, Math.round(galetos * quem.vigorDeUm())));
	}

	/** Antes de cada vez: o Vigor dele é o que os outros deixaram. Devolve false se já não sobrou nenhum. */
	final boolean abrir() {
		if (poco == null)
			return true;
		if (Math.abs(poco.inteiro() - quem.vezes) > 1e-6)
			quem.comVigorDe(poco.inteiro());
		quem.hp = vigorAntes = emPontos(poco.resta());
		return quem.vivo();
	}

	/** Depois de cada vez: o que ele perdeu (ou recuperou) aqui vale para todos. */
	final void fechar() {
		if (poco == null || quem.hp == vigorAntes)
			return;
		poco.tirar(quem.vivo() ? (vigorAntes - quem.hp) / quem.vigorDeUm() : poco.resta());
		vigorAntes = quem.hp;
	}

	/** Alguém de fora mexeu no Vigor dele desde a última vez? */
	final boolean mudouLaFora() {
		return poco != null && emPontos(poco.resta()) != quem.hp;
	}

	// ---- a tela

	/** Os riscos que ainda valem e o aviso, para o cartão dele. */
	final JsonObject json(Rinha r) {
		final JsonObject j = new JsonObject();
		final JsonArray l = new JsonArray();
		if (r.adv == quem)
			for (int i = parte; i < riscos.length; i++)
				l.add(riscos[i]);
		j.add("riscos", l);
		final Aviso a = aviso(r);
		if (a != null) {
			j.addProperty("aviso", Textos.maiuscula(a.texto()));
			j.addProperty("cuidado", a.cuidado());
		}
		return j;
	}
}
