package br.galetocraft.entidade;

/** Abre às cenas de teste (que ficam em outro pacote) o que o galeto guarda para si. */
public final class AcessoGaleto {
	/** Volume de quem chega cantando. */
	public static final float AO_LONGE = Vozes.AO_LONGE;

	private AcessoGaleto() {}

	/** Acabou de chegar de visita e ainda não sossegou. */
	public static boolean chegando(GaloEntity g) {
		return g.chegada != null;
	}

	/** Chegou cantando (só enquanto ainda está chegando). */
	public static boolean cantando(GaloEntity g) {
		return g.chegada != null && g.chegada.cantando();
	}
}
