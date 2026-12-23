package br.galetocraft.galista;

import java.util.Locale;

/**
 * As quatro aparências do galista de passagem: textures/entity/galista/&lt;id&gt;.png, feitas por
 * ferramentas/gerar_skins_galistas.py. PROVISÓRIAS: o dono ainda vai aprovar.
 */
public enum Aparencia {
	/** Senhor de bigode grisalho, chapéu e colete de couro. */
	VAQUEIRO,
	/** Moço de barba curta, chapéu de palha e calça dobrada. */
	FEIRANTE,
	/** Mulher de cabelo cacheado preso, chapéu de couro e alforje. */
	TROPEIRA,
	/** Senhora de coque branco, chapéu de palha e saia comprida. */
	MADRINHA;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	static Aparencia de(int i) {
		return i >= 0 && i < values().length ? values()[i] : VAQUEIRO;
	}
}
