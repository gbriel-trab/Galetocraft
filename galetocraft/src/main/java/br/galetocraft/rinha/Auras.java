package br.galetocraft.rinha;

import java.util.Set;
import java.util.StringJoiner;

import org.jspecify.annotations.Nullable;

/**
 * O que fica à vista em volta de um galeto enquanto vale: as luzes do Vagaló, as chamas do Renacocó, a ilusão do Corvéu, o estado
 * negativo, a marca que o outro deixou. Vai para o cliente como uma lista curta ("luzes=2;escudo=1"), só quando muda.
 */
final class Auras {
	/** O estouro destas passivas é no outro galeto: quem apanha, quem fica marcado ou quem é espetado. */
	private static final Set<String> NO_OUTRO = Set.of("morcegalo", "espinhoco", "salambrasa", "esporoco", "cabacoco", "cisnevao", "karakanto", "carangoco", "cocorvolt");

	private Auras() {}

	static boolean noOutro(Combatente c) {
		return NO_OUTRO.contains(c.id());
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
		if (c.marcas.containsKey(Passivas.PRESA))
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
		por(s, "pincas", mod(c, "pincas_de_sedimento", true) / 10);
		por(s, "luzes", Math.max(c.luzes, mod(c, "codigo_luminescente", false) / 25));
		// o que é da passiva dele
		switch (c.id()) {
			case "pirococo" -> por(s, mod(c, "chama_reencarnada", false) > 0 ? "fenix" : c.renasceu ? "" : "brasas", 1);
			case "cocorion" -> por(s, "danca", c.bonusDanca ? 1 : 0);
			case "axococo" -> por(s, "branquias", c.reservaCura <= 0 ? 0 : Math.clamp((int) Math.ceil(c.reservaCura * 10.0 / c.hpMax), 1, 3));
			case "castoroco" -> por(s, "barragem", c.ultimoTipoRecebido == null ? 0 : "magico".equals(c.ultimoTipoRecebido) ? 2 : 1);
			case "faiscoco" -> por(s, "carga", c.cargaTermo ? 1 : 0);
			case "wukoco" -> por(s, "bastao", c.bastao);
			case "renacoco" -> por(s, "chamas", c.chamas);
			case "quetzalcoco" -> por(s, "ventos", campo.ativo("ventania") ? 1 + c.ascensao : c.ascensao);
			case "alvorante" -> por(s, "ceu", c.eclipse > 0 ? 3 : c.sol ? 2 : c.lua ? 1 : 0);
			case "kintsugema" -> por(s, "emendas", c.emendas);
			case "esporacus" -> por(s, "elos", 1 + Novatos.ELOS - c.elos); // os que ainda o prendem, mais um: 1 é solto de todo
			case "alectarion" -> por(s, "coroa", Novatos.coroa(c));
			case "vesperon" -> por(s, "asa", c.asa ? 1 : 0);
			case "frankoco" -> por(s, "remendo", c.hp < c.hpMax * 0.5 ? 1 : 0);
			case "garnaparte" -> por(s, "imperador", outro == null ? 0 : Novatos.contraOPeso(c, outro) / 25);
			case "mariposoco" -> por(s, "escamas", outro != null && ("Queimadura".equals(outro.estado) || "Envenenamento".equals(outro.estado)) ? 1 : 0);
			case "cocorvolt" -> por(s, "tempestade", outro != null && "Paralisia".equals(outro.estado) ? 1 : 0);
			case "esporoco" -> por(s, "simbiose", outro != null && "Envenenamento".equals(outro.estado) ? 1 : 0);
			case "salambrasa" -> por(s, "pele_de_brasa", 1);
			case "quartzalo" -> por(s, "quartzo", 1);
			case "espinhoco" -> por(s, "espinheiro", 1);
			case "sirenoco" -> {
				int notas = 0;
				for (char n : c.partitura.toCharArray())
					notas = notas * 4 + (n == 'D' ? 1 : n == 'R' ? 2 : 3);
				por(s, "notas", notas);
				por(s, "melodia", c.grandeFinale == 1 ? 2 : c.crescendo ? 1 : 0);
			}
			default -> {}
		}
		return s.toString();
	}

	private static void por(StringJoiner s, String nome, int nivel) {
		if (nivel > 0 && !nome.isEmpty())
			s.add(nome + "=" + nivel);
	}

	private static int mod(Combatente c, String fonte, boolean recebido) {
		return c.mods.stream().filter(m -> m.fonte.equals(fonte)).mapToInt(m -> recebido ? m.recebido : m.dano).findFirst().orElse(0);
	}
}
