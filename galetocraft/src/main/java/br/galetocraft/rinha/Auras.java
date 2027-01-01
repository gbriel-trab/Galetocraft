package br.galetocraft.rinha;

import java.util.Set;
import java.util.StringJoiner;

import org.jspecify.annotations.Nullable;

/**
 * O que fica à vista em volta de um galeto enquanto vale: as chamas do Renacocó, as nuvens do Cocórvolt, a ilusão do Corvéu, o estado
 * negativo, a marca que o outro deixou. Vai para o cliente como uma lista curta ("chamas=2;escudo=1"), só quando muda.
 */
final class Auras {
	/** O estouro destas passivas é no outro galeto: quem apanha, quem fica marcado ou quem é espetado. */
	private static final Set<String> NO_OUTRO = Set.of(Passivas.ESPINHOS, Passivas.OPORTUNISTA, "esporoco", "cocorvolt", "cabacoco", "cisnevao", "karakanto");

	private Auras() {}

	static boolean noOutro(Combatente c) {
		return NO_OUTRO.contains(c.especie.passivaId());
	}

	/** @param outro quem está do outro lado da roda */
	static String de(Combatente c, @Nullable Combatente outro, Campo campo) {
		final StringJoiner s = new StringJoiner(";");
		if (!c.vivo())
			return "";
		// o que fizeram com ele
		if (c.estado != null)
			por(s, c.estado.toLowerCase(java.util.Locale.ROOT), 1);
		if (c.escudo > 0)
			por(s, "escudo", 1);
		if (c.preso > 0)
			por(s, "preso", 1);
		if (c.ilusao)
			por(s, "ilusao", 1);
		if (c.encantado)
			por(s, "encantado", 1);
		if (outro != null && outro.tem(Passivas.OPORTUNISTA) && Passivas.ferido(c)) // a mira do Oportunista
			por(s, "presa", 1);
		if (c.marcas.containsKey(Especiais.GEADA))
			por(s, "geada", 1);
		if (c.marcas.containsKey(Especiais.SELO))
			por(s, "selo", 1);
		if (c.marcas.containsKey(Especiais.BRASA))
			por(s, "marca_de_brasa", 1);
		if (c.marcas.containsKey(Especiais.ECO))
			por(s, "eco", 1);
		if (Novatos.naLaca(c))
			por(s, "laca", 1);
		por(s, "chefao", c.coroa);
		// o que é da passiva dele
		switch (c.especie.passivaId()) {
			case Passivas.CASCA_GROSSA -> por(s, "casca", 1);
			case Passivas.ESPINHOS -> por(s, "espinheiro", 1);
			case Passivas.SANGUE_QUENTE -> por(s, "sangue_quente", Passivas.ferido(c) ? 1 : 0);
			case Passivas.PEQUENO_VALENTE -> por(s, "valente", outro != null && Passivas.maisPesado(outro, c) ? 1 : 0);
			case Passivas.CURA_LIGEIRA -> por(s, "gotas", c.hp < c.hpMax ? 1 : 0);
			case Passivas.OSSO_DURO -> por(s, "osso", c.ossoUsado ? 0 : 1);
			case "pirococo" -> por(s, mod(c, "chama_reencarnada") > 0 ? "fenix" : c.renasceu ? "" : "brasas", 1);
			case "cocorion" -> por(s, "danca", c.bonusDanca ? 1 : 0);
			case "cocorrego" -> por(s, "mare", c.mare <= 0 ? 0 : Math.clamp((int) Math.ceil(c.mare * 10.0 / c.hpMax), 1, 3));
			case "cocorvolt" -> por(s, "nuvens", c.nuvens);
			case "wukoco" -> por(s, "bastao", c.bastao);
			case "renacoco" -> por(s, "chamas", c.chamas);
			case "quetzalcoco" -> por(s, "ventos", campo.ativo("ventania") ? 1 + c.ascensao : c.ascensao);
			case "alvorante" -> por(s, "ceu", c.eclipse > 0 ? 3 : c.sol ? 2 : c.lua ? 1 : 0);
			case "kintsugema" -> por(s, "emendas", c.emendas);
			case "alectarion" -> por(s, "coroa", Novatos.coroa(c));
			case "vesperon" -> por(s, "asa", c.asa ? 1 : 0);
			case "frankoco" -> por(s, "remendo", c.remendoUsado ? 1 : 0);
			case "esporoco" -> por(s, "simbiose", outro != null && "Envenenamento".equals(outro.estado) ? 1 : 0);
			case "sirenoco" -> {
				int notas = 0;
				for (char n : c.partitura.toCharArray())
					notas = notas * 4 + (n == 'D' ? 1 : n == 'R' ? 2 : 3);
				por(s, "notas", notas);
			}
			default -> {}
		}
		return s.toString();
	}

	private static void por(StringJoiner s, String nome, int nivel) {
		if (nivel > 0 && !nome.isEmpty())
			s.add(nome + "=" + nivel);
	}

	private static int mod(Combatente c, String fonte) {
		return c.mods.stream().filter(m -> m.fonte.equals(fonte)).mapToInt(m -> m.dano).findFirst().orElse(0);
	}
}
