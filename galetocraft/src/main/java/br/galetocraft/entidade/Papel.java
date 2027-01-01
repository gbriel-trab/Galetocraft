package br.galetocraft.entidade;

/**
 * O que este galeto está fazendo no mundo. Decide quem pode ser desafiado (tecla R), capturado com a Pena e quem conta
 * como visita. Fica sincronizado com o cliente e, nos galetos do mato, salvo com eles.
 */
public enum Papel {
	/** Indomado comum. */
	MATO(true, true),
	/** Indomado que mora no reduto de um jogador (ideia 13): não conta como visita. */
	REDUTO(true, true),
	/** Venceu um jogador e espera a revanche dele (ideia 16). */
	RIVAL(true, true),
	/** Rival que perdeu a revanche: crista baixa, não luta mais e a Pena pega com certeza. */
	RIVAL_VENCIDO(false, true),
	/** Caipira que chegou para a estreia de um jogador (ideia 1): a Pena só vale dentro da Rinha dela. Não é salvo no mundo. */
	ESTREIA(true, false),
	/** Acabou de perder a Rinha e está no chão vendo estrelas: só a Pena de quem venceu ainda o pega, uma vez ({@code rinha.CenaFinal}). */
	TONTO(false, true),
	/** Perdeu ou foi solto e está indo embora para o mato: ninguém luta com ele nem o captura. */
	DESPEDIDA(false, false),
	/** Cópia de um galeto do jogador numa Rinha. */
	EM_CAMPO(false, false),
	/** Cópia que assiste à Rinha do feno, ao lado da torcida (ideia 15). */
	PLATEIA(false, false),
	/** Cópia de um galeto do jogador morando no poleiro (ideia 7). */
	MORADOR(false, false),
	/** Cópia de um galeto grande que o jogador está montando (ideia 9). */
	MONTARIA(false, false),
	/** Cópia que está ao lado de alguém: os galetos do galista, o que desceu do colo, o que traz a Pena nova. */
	COMPANHIA(false, false),
	/** Cópia de um galeto grande que leva o mascate e a carga dele ({@code vila.passagem.Mascate}). */
	CARGUEIRO(false, false),
	/** Chefe com lugar no mundo: o Dono de um pedaço, a casa que anda... Quem ele é diz o que acontece ({@code chefe.ChefeNoMundo}). Não é salvo. */
	CHEFE(true, false),
	/** Um dos doze da revoada, que cruzam o mundo juntos: vale como um do mato, mas quem o leva é a fila ({@code evento.Revoada}). Não é salvo. */
	VIAJANTE(true, true),
	/** Cópia que só cruza o céu numa cena, como a Lenda na Noite dos Mestres: tem luz própria, para se ver no escuro ({@code mestre.Resposta}). */
	NO_CEU(false, false);

	private static final Papel[] TODOS = values(); // values() faz uma lista nova a cada vez, e o papel de cada galeto é perguntado o tempo todo
	private final boolean desafiavel, capturavel;

	Papel(boolean desafiavel, boolean capturavel) {
		this.desafiavel = desafiavel;
		this.capturavel = capturavel;
	}

	/** Dá para lançar um galeto contra ele. */
	public boolean desafiavel() {
		return desafiavel;
	}

	/** Dá para tentar capturar com a Pena. */
	public boolean capturavel() {
		return capturavel;
	}

	/** Rival de um jogador, à espera da revanche ou já de crista baixa. */
	public boolean rival() {
		return this == RIVAL || this == RIVAL_VENCIDO;
	}

	/** Cópia de um galeto de alguém: nunca é salva no mundo. */
	public boolean copia() {
		return this == EM_CAMPO || this == PLATEIA || this == MORADOR || this == MONTARIA || this == COMPANHIA || this == CARGUEIRO || this == NO_CEU;
	}

	static Papel de(int i) {
		return i >= 0 && i < TODOS.length ? TODOS[i] : MATO;
	}
}
