package br.galetocraft.meta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.rinha.GerenciadorRinhas;
import org.jspecify.annotations.Nullable;

/**
 * "E agora?": uma coisa para fazer, para ninguém ficar sem saber por onde começar. Lê só o que o jogo já sabe de quem joga.
 * <p>
 * {@link #de} é o próximo passo de quem segue o jogo do começo ao fim: vale o primeiro da lista que ainda não aconteceu. Montar o poleiro
 * e achar uma vila são convites do começo: quem segue em frente sem eles não fica preso neles. A Lenda vem por último, e só enquanto não é
 * de ninguém: num servidor ela pode já ser de outro.
 * <p>
 * Quem quer outra coisa escolhe a {@link Vontade}, e as {@link #ideias} são só daquele jeito.
 */
public enum Proximo {
	/** Escolher o parceiro. */
	INICIAL(null),
	/** Vencer a primeira Rinha. */
	RINHA(Vontade.LUTAR),
	/** Pedir ajuda a um galeto pela primeira vez. */
	AJUDA(Vontade.CUIDAR),
	/** Encher o Bando. */
	BANDO(Vontade.LUTAR),
	/** Montar um poleiro. */
	POLEIRO(Vontade.CUIDAR),
	/** Achar uma vila. */
	VILA(Vontade.PASSEAR),
	/** A primeira pluma. */
	MESTRE(Vontade.LUTAR),
	/** As que faltam. */
	PLUMAS(Vontade.LUTAR),
	/** Chamar os sete. */
	NOITE(Vontade.LUTAR),
	/** Vencer os Donos do Pedaço. */
	DONO(Vontade.LUTAR),
	/** Capturar um de cada, fora a Lenda. */
	GALETARIO(Vontade.PASSEAR),
	/** O alto da escada do galinheiro. */
	ESCADA(Vontade.LUTAR),
	/** O galeto que quase ninguém viu. */
	LENDA(Vontade.LUTAR),
	/** Fez de tudo. */
	FESTA(null),

	// daqui para baixo, só para quem escolhe a vontade: não têm hora certa no jogo
	/** Visitar um povo que ainda não conhece. */
	POVO(Vontade.PASSEAR),
	/** Encher o álbum de fotos. */
	FOTO(Vontade.PASSEAR),
	/** Procurar ninhos: cada lugar do mundo guarda uma coisa. */
	NINHO(Vontade.PASSEAR),
	/** Chocar um ovo, ou abrir o que já está pronto. */
	NINHADA(Vontade.CUIDAR),
	/** Fazer a base crescer. */
	BASE(Vontade.CUIDAR),
	/** Um pedido do quadro da vila. */
	PEDIDO(Vontade.CUIDAR),
	/** Levantar uma construção com a turma. */
	OBRA(Vontade.CUIDAR),
	/** Pisar numa região do mundo que ainda está apagada no Atlas. */
	REGIAO(Vontade.PASSEAR),
	/** Mandar os galetos parados na Caixa viajar. */
	VIAGEM(Vontade.CUIDAR);

	/** O Bando que um Mestre já respeita, e o Bando cheio. */
	public static final int BANDO_DO_MESTRE = GerenciadorRinhas.TAMANHO_EQUIPE_RINHA, BANDO_CHEIO = EquipeTreinador.VAGAS_EQUIPE;
	private static final int PLUMAS_TODAS = 7;
	/** Com esta quantidade de plumas a pessoa já mostrou que segue sem vila e sem poleiro. */
	private static final int SEM_VILA = 3, SEM_POLEIRO = 2;

	private final @Nullable Vontade vontade;

	Proximo(@Nullable Vontade vontade) {
		this.vontade = vontade;
	}

	/** De que jeito é este passo; null = não é de jeito nenhum (escolher o parceiro, a festa do fim). */
	public @Nullable Vontade vontade() {
		return vontade;
	}

	/**
	 * O que o jogo sabe de quem joga.
	 *
	 * @param ajuda   já usou a tecla da ajuda, ou não a quer
	 * @param vila    já pisou numa vila, ou não há nenhuma que dê para achar: ninguém manda procurar o que não existe neste mundo
	 * @param dono    há um Dono do Pedaço que ele ainda não venceu e que já é páreo para o Bando dele
	 * @param faltam  quantas espécies ele ainda não capturou, fora a Lenda
	 * @param recorde o degrau mais alto dele na escada do galinheiro
	 * @param ultimo  o degrau da última fita
	 * @param lenda   já capturou a Lenda
	 * @param extras  o que falta fora da linha do jogo
	 */
	public record Caminho(boolean escolheu, boolean venceu, boolean ajuda, int bando, boolean vila, boolean poleiro, int plumas, boolean noite, boolean dono, int faltam, int recorde,
			int ultimo, boolean lenda, Extras extras) {}

	/**
	 * @param visitou já pisou numa vila de verdade
	 * @param povo    há por perto uma vila de um povo que ele não conhece
	 * @param foto    falta foto no álbum
	 * @param base    a base dele ainda pode crescer
	 * @param casal   ele tem um casal que pode pôr um ovo
	 * @param pronto  há um ovo dele pronto para abrir
	 * @param regiao  há região em que ele nunca pisou
	 * @param viagem  há galeto parado na Caixa e um poleiro à espera de mandar uma turma viajar
	 */
	public record Extras(boolean visitou, boolean povo, boolean foto, boolean base, boolean casal, boolean pronto, boolean regiao, boolean viagem) {
		public static final Extras NENHUM = new Extras(false, false, false, false, false, false, false, false);
	}

	/** O próximo passo de quem segue o jogo do começo ao fim. */
	public static Proximo de(Caminho c) {
		if (!c.escolheu)
			return INICIAL;
		if (estreia(c))
			return RINHA;
		if (!c.ajuda)
			return AJUDA;
		if (c.bando < BANDO_DO_MESTRE)
			return BANDO;
		if (!c.poleiro && c.plumas < SEM_POLEIRO)
			return POLEIRO;
		if (!c.vila && c.plumas < SEM_VILA)
			return VILA;
		if (c.bando < BANDO_CHEIO)
			return BANDO;
		if (c.plumas < PLUMAS_TODAS)
			return pluma(c);
		if (!c.noite)
			return NOITE;
		if (c.dono)
			return DONO;
		if (c.faltam > 0)
			return GALETARIO;
		if (c.recorde < c.ultimo)
			return ESCADA;
		return c.lenda ? FESTA : LENDA;
	}

	/** Ainda não venceu a primeira. Quem junta três só capturando já lutou: não fica preso aqui. */
	private static boolean estreia(Caminho c) {
		return !c.venceu && c.bando < BANDO_DO_MESTRE;
	}

	private static Proximo pluma(Caminho c) {
		return c.plumas == 0 ? MESTRE : PLUMAS;
	}

	/**
	 * O que dá para fazer com esta vontade, do que vem antes no jogo ao que pode esperar. Nunca vazia para quem já tem um galeto.
	 */
	public static List<Proximo> ideias(Caminho c, Vontade v) {
		if (!c.escolheu)
			return List.of(INICIAL);
		final List<Proximo> l = new ArrayList<>();
		switch (v) {
			case LUTAR -> {
				if (estreia(c))
					return List.of(RINHA);
				if (c.bando < BANDO_CHEIO)
					l.add(BANDO);
				if (c.bando < BANDO_DO_MESTRE)
					return l;
				if (c.plumas < PLUMAS_TODAS)
					l.add(pluma(c));
				else if (!c.noite)
					l.add(NOITE);
				if (c.dono)
					l.add(DONO);
				if (c.recorde < c.ultimo)
					l.add(ESCADA);
				if (c.plumas >= PLUMAS_TODAS && c.noite)
					l.add(c.lenda ? NOITE : LENDA); // quem já fez tudo pode chamar os sete de novo
			}
			case PASSEAR -> {
				if (!c.vila)
					l.add(VILA);
				if (c.faltam > 0)
					l.add(GALETARIO);
				if (c.extras.regiao)
					l.add(REGIAO);
				if (c.extras.povo)
					l.add(POVO);
				if (c.extras.visitou && c.extras.foto)
					l.add(FOTO);
				l.add(NINHO);
			}
			case CUIDAR -> {
				if (c.extras.pronto)
					l.add(NINHADA);
				if (!c.ajuda)
					l.add(AJUDA);
				if (!c.poleiro)
					l.add(POLEIRO);
				if (c.poleiro && c.extras.base)
					l.add(BASE);
				if (c.poleiro && c.extras.viagem)
					l.add(VIAGEM);
				if (c.extras.casal && !c.extras.pronto)
					l.add(NINHADA);
				if (c.extras.visitou)
					l.add(PEDIDO);
				if (c.poleiro || l.isEmpty())
					l.add(OBRA);
			}
		}
		return List.copyOf(l);
	}

	/** Só o começo tem ordem certa: daí em diante, cada dia abre com uma ideia diferente. */
	private boolean primeiro() {
		return vontade == Vontade.LUTAR || this == VILA || this == AJUDA || this == POLEIRO;
	}

	/** Em que ideia da lista este dia começa. */
	public static int deHoje(List<Proximo> ideias, long dia) {
		return ideias.getFirst().primeiro() ? 0 : (int) Math.floorMod(dia, (long) ideias.size());
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
