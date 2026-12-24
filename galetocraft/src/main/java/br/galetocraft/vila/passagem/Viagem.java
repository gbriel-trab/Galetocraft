package br.galetocraft.vila.passagem;

import br.galetocraft.comercio.Comercio;
import br.galetocraft.mundo.Dia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O dia de quem está de passagem: chega, arma, vende até o fim da tarde, guarda e segue viagem. Cada jeito de viajar
 * ({@link Mascate}, {@link Regatao}, {@link Feirante}) diz como anda e o que arma; a hora, o pregão e a despedida são de todos.
 */
abstract class Viagem {
	enum Momento { CHEGANDO, ARMANDO, VENDENDO, GUARDANDO, PARTINDO }

	/** Quantas frases há de cada tipo, em ferramentas/idiomas/passagem.json. */
	static final int PREGOES = 4, FRASES = 4;
	/** Some a esta distância de todos; ou bem antes, se ninguém está vendo. */
	private static final double SOME = Passagem.VISTA, SOME_ESCONDIDO = 28;
	/** Ticks acenando antes de dar as costas, e depois de quantos quem está escondido pode sumir mesmo de perto. */
	private static final int ACENA = 70, ESCONDIDO_DE_PERTO = 1200;
	/** Depois de quatro minutos sem achar para onde ir, procura caminho só de vez em quando: espera olharem para outro lado. */
	private static final int SEM_SAIDA = 4800;
	/** Quanto quem vende espera o freguês acabar a conversa depois da hora de ir. */
	private static final int ESPERA_A_CONVERSA = 1200;
	/** Quem está a menos que isto está de prosa, e não ouvindo pregão. */
	private static final double PROSA = 9;

	final ViajanteEntity eu;
	final Parada parada;
	final ServerLevel mundo;
	final RandomSource sorte;
	private Momento momento = Momento.CHEGANDO;
	private int desde, pregaoEm, esperou;
	/** Há quantos ticks ela não acha por onde ir embora. */
	private int perdida;
	private boolean aconselhou;

	Viagem(ViajanteEntity eu, Parada parada) {
		this.eu = eu;
		this.parada = parada;
		this.mundo = parada.mundo;
		this.sorte = eu.getRandom();
	}

	final Momento momento() {
		return momento;
	}

	final void mudar(Momento novo) {
		momento = novo;
		desde = eu.tickCount;
	}

	/** Há quantos ticks este momento começou. */
	final int faz() {
		return eu.tickCount - desde;
	}

	/** Só para o teste automático: faz de conta que este momento começou antes. */
	final void adiantar(int ticks) {
		desde -= ticks;
	}

	final void tick() {
		switch (momento) {
			case CHEGANDO -> chegar();
			case ARMANDO -> armar();
			case VENDENDO -> vender();
			case GUARDANDO -> guardar();
			case PARTINDO -> partir();
		}
	}

	/** Do lugar de onde ela saiu até o lugar em que vai vender. */
	abstract void chegar();

	/** Já no lugar: arma o que trouxe. */
	abstract void armar();

	/** O dia dela acabou: guarda tudo e se apronta. */
	abstract void guardar();

	/**
	 * Mais um pedaço de caminho para longe deste jogador, se o de antes acabou.
	 *
	 * @param perdida há quantos ticks ela não acha nenhum: quanto mais, menos exigente
	 * @return false = desta vez também não achou
	 */
	abstract boolean seguir(Player perto, int perdida);

	/** Põe a pessoa já vendendo, no lugar que {@link Parada} lembra: ninguém estava por perto para vê-la chegar. */
	abstract void jaEsta();

	/** O que mais tem de sair do mundo com ela. */
	abstract void recolher();

	/** O que ela faz enquanto vende, além de vender. */
	void enquantoVende(@Nullable ServerPlayer perto) {}

	/** Ainda há motivo para ficar? */
	boolean fica() {
		return true;
	}

	/** Quantos ticks ela ainda enrola antes de guardar tudo. */
	int demora() {
		return 0;
	}

	/** Qual das frases de um assunto ela diz agora. */
	int qual() {
		return 1 + sorte.nextInt(FRASES);
	}

	/** O que ela diz quando vai embora antes da hora. */
	Component tchau() {
		return uma("passagem.vou.");
	}

	// ---------------------------------------------------------------- vender

	private void vender() {
		final ServerPlayer perto = maisPerto(DadosDaPassagem.get().ouve());
		final boolean ocupada = Comercio.ocupada(eu);
		if (!ocupada && perto != null) // quem atende já olha para o freguês
			eu.getLookControl().setLookAt(perto, 20, 30);
		if (faz() % 160 == 20)
			eu.trabalhar(!ocupada && !eu.trabalhando() && sorte.nextInt(3) > 0);
		if (perto != null && !ocupada && eu.tickCount >= pregaoEm) {
			if (!aconselhou && parada.feira == null && eu.distanceTo(perto) < PROSA)
				aconselhar();
			else
				apregoar();
		}
		enquantoVende(perto);
		if (faz() % 20 != 0 || !acabou() && fica())
			return;
		esperou += 20;
		if (esperou < (ocupada ? ESPERA_A_CONVERSA : demora()))
			return;
		eu.trabalhar(false);
		eu.dizer(tchau());
		Comercio.encerrar(eu);
		mudar(Momento.GUARDANDO);
	}

	/** Passou da hora, ou o dia virou enquanto ela estava aqui. */
	final boolean acabou() {
		return hora(mundo) >= DadosDaPassagem.get().horaDeIr() || Dia.hoje(mundo) != parada.dia;
	}

	static int hora(ServerLevel mundo) {
		return (int) Math.floorMod(mundo.getDayTime(), 24000L);
	}

	/** Grita o que vende. O próximo demora um pouco. */
	final void apregoar() {
		final DadosDaPassagem.Faixa f = DadosDaPassagem.get().pregao();
		pregaoEm = eu.tickCount + f.de() + sorte.nextInt(f.ate() - f.de() + 1);
		eu.dizer(Textos.t("passagem.pregao." + parada.oficio.id() + "." + (1 + sorte.nextInt(PREGOES))));
	}

	/** Uma vez por visita, conta a quem parou para olhar como se chama uma feira. */
	private void aconselhar() {
		aconselhou = true;
		calar(DadosDaPassagem.get().pregao().de());
		eu.dizer(Textos.t("passagem.conselho." + parada.oficio.id()));
	}

	/** O próximo pregão só daqui a estes ticks. */
	final void calar(int ticks) {
		pregaoEm = eu.tickCount + ticks;
	}

	/** Uma das frases deste assunto e deste ofício; na feira, do assunto só. */
	final Component uma(String assunto) {
		return Textos.t(assunto + (parada.feira != null ? "feira" : parada.oficio.id()) + "." + qual());
	}

	/** Um clique nela: abre a loja se já dá para vender. */
	boolean atende(ServerPlayer p) {
		if (momento == Momento.VENDENDO)
			return true;
		if (eu.fala().getString().isEmpty())
			eu.dizer(Textos.t(momento == Momento.CHEGANDO || momento == Momento.ARMANDO ? "passagem.calma." + qual() : "passagem.ja_guardei"));
		return false;
	}

	// ---------------------------------------------------------------- seguir viagem

	private void partir() {
		final int t = faz();
		if (t < ACENA) { // primeiro o adeus, de frente para quem fica; depois a estrada
			final ServerPlayer p = maisPerto(SOME);
			if (t == 1) {
				eu.acenar(true);
				eu.dizer(uma("passagem.adeus."));
			}
			if (p != null) {
				eu.getLookControl().setLookAt(p, 30, 30);
				despedir(p);
			}
			if (p != null || t < 20)
				return;
		}
		if (eu.acenando())
			eu.acenar(false);
		andando();
		if (t % 10 != 5)
			return;
		final Player perto = mundo.getNearestPlayer(eu.getX(), eu.getY(), eu.getZ(), SOME, e -> !e.isSpectator());
		if (perto == null || !Estrada.avistado(mundo, eu.getEyePosition(), SOME) && (eu.distanceTo(perto) > SOME_ESCONDIDO || t > ESCONDIDO_DE_PERTO))
			sumir();
		else if (perdida < SEM_SAIDA || t % 200 == 5)
			perdida = seguir(perto, perdida) ? 0 : perdida + 10;
	}

	/** Enquanto acena para este jogador. */
	void despedir(ServerPlayer p) {}

	/** A cada tick de estrada, na ida: os sons e o remo. */
	void andando() {}

	/** Sai do mundo de vez, com o que é dela. */
	final void sumir() {
		parada.foi = true;
		eu.discard();
	}

	/**
	 * Ela saiu do mundo, de qualquer jeito: o que é dela vai junto. Se foi só porque não havia ninguém por perto, a {@link Parada}
	 * lembra.
	 *
	 * @param tirada alguém no criativo a mandou embora: hoje não volta
	 */
	final void saiu(boolean tirada) {
		if (parada.pessoa == eu)
			parada.pessoa = null;
		if (tirada || parada.lugar == null || momento == Momento.GUARDANDO || momento == Momento.PARTINDO)
			parada.foi = true;
		recolher();
	}

	// ---------------------------------------------------------------- ajudas

	final @Nullable ServerPlayer maisPerto(double raio) {
		return mundo.getNearestPlayer(eu.getX(), eu.getY(), eu.getZ(), raio, e -> !e.isSpectator()) instanceof ServerPlayer p ? p : null;
	}

	/** Vira o corpo inteiro para este lado. */
	final void virar(float giro) {
		eu.setYRot(giro);
		eu.setYBodyRot(giro);
		eu.setYHeadRot(giro);
	}

	/** Dá os últimos passos até este ponto, sem depender de caminho: devolve true quando chegou. */
	static boolean encostar(PathfinderMob quem, Vec3 onde, double passo) {
		final Vec3 falta = onde.subtract(quem.position());
		final double longe = falta.horizontalDistance();
		if (longe < 0.12) {
			quem.getNavigation().stop();
			return true;
		}
		quem.getNavigation().stop();
		quem.getMoveControl().setWantedPosition(onde.x, onde.y, onde.z, Estrada.modificador(quem, Math.min(passo, 0.6 + longe * 2)));
		return false;
	}
}
