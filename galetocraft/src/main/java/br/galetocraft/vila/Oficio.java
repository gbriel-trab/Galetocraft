package br.galetocraft.vila;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/**
 * O que cada pessoa das vilas faz. Cada ofício tem {@link #corpos} pessoas diferentes, desenhadas em
 * ferramentas/gente_do_povo.py ({@code assets/galetocraft/gente/povo/<id>_<corpo>.geo.json}).
 */
public enum Oficio implements StringRepresentable {
	BODEGA, QUITUTES, RACAO, FERRARIA, RAIZES, ARMARINHO, OLARIA, BARBEARIA, CORDEL, GARIMPO, BOTEQUIM, MASCATE, REGATAO, BENZEDEIRA,
	/** Não vende nada: mora ali. */
	MORADOR(18);

	/** Quem tem banca nas vilas: o mascate e o regatão só passam por elas. */
	public static final List<Oficio> DE_BANCA = Arrays.stream(values()).filter(o -> o != MORADOR && o != MASCATE && o != REGATAO).toList();

	public final int corpos;

	Oficio() {
		this(2);
	}

	Oficio(int corpos) {
		this.corpos = corpos;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}

	/** "Bodega", "Banca de Quitutes"... */
	public MutableComponent nome() {
		return nome("");
	}

	/** Como esta banca se chama na terra de um povo ("Tenda da Trouxinha"); se lá ela não tem outro nome, o de sempre. */
	public MutableComponent nome(String povo) {
		final String dali = "oficio." + id() + "." + povo;
		return Textos.t(Textos.tem(dali) ? dali : "oficio." + id());
	}

	public static Oficio de(String id) {
		for (Oficio o : values())
			if (o.id().equals(id))
				return o;
		return MORADOR;
	}
}
