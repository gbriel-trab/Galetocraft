package br.galetocraft.captura;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jspecify.annotations.Nullable;

/**
 * De quem este galeto é filho: os pais, os avós, o padrinho e a quem ele puxou. Quem veio do mato não tem ({@link #DO_MATO}).
 *
 * @param arvore   {@link Assinatura}s: a mãe, o pai, os pais da mãe (ela e ele) e os pais do pai; "" = veio do mato
 * @param padrinho quem ensinou o primeiro golpe sem ser pai nem mãe, ou ""
 * @param puxou    o atributo que a pessoa escolheu antes de o ovo abrir ({@link Atributo#ordinal}), ou −1
 * @param daMae    esse atributo veio da mãe, e não do pai
 */
public record Linhagem(List<String> arvore, String padrinho, int puxou, boolean daMae) {
	public static final Linhagem DO_MATO = new Linhagem(List.of(), "", -1, false);
	private static final int PARENTES = 6;

	public static final Codec<Linhagem> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("arvore", List.of()).forGetter(Linhagem::arvore),
			Codec.STRING.optionalFieldOf("padrinho", "").forGetter(Linhagem::padrinho),
			Codec.INT.optionalFieldOf("puxou", -1).forGetter(Linhagem::puxou),
			Codec.BOOL.optionalFieldOf("da_mae", false).forGetter(Linhagem::daMae))
			.apply(i, Linhagem::new));

	/** A de quem nasce destes dois. */
	public static Linhagem de(Guardado mae, Guardado pai, String padrinho, int puxou, boolean daMae) {
		return new Linhagem(List.of(Assinatura.de(mae), Assinatura.de(pai), mae.linhagem().mae(), mae.linhagem().pai(), pai.linhagem().mae(), pai.linhagem().pai()),
				padrinho, puxou, daMae);
	}

	public boolean doNinho() {
		return !mae().isEmpty();
	}

	/** Conhece pelo menos um dos avós: já é a terceira geração. */
	public boolean temAvos() {
		return doNinho() && arvore.stream().skip(2).anyMatch(a -> !a.isEmpty());
	}

	/** Um lugar da árvore, na ordem de {@link #arvore}; "" se ninguém está anotado ali. */
	public String parente(int i) {
		return i < Math.min(PARENTES, arvore.size()) ? arvore.get(i) : "";
	}

	public String mae() {
		return parente(0);
	}

	public String pai() {
		return parente(1);
	}

	public @Nullable Atributo atributo() {
		return puxou >= 0 && puxou < Atributo.values().length ? Atributo.values()[puxou] : null;
	}
}
