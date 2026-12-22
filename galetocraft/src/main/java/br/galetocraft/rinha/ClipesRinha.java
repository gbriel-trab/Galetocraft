package br.galetocraft.rinha;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.entidade.GaloEntity;

/**
 * As animações próprias de cada espécie na Rinha: que clipe cada golpe toca e em que tick o impacto dele cai (a barra de
 * vida desce nesse momento). Golpe sem clipe próprio usa a investida (ataque) ou a exibição (suporte), que todas têm.
 */
final class ClipesRinha {
	/** Um clipe do modelo e o tick do impacto. */
	record Clipe(String nome, int impacto) {}

	private ClipesRinha() {}

	/** O clipe próprio da espécie para este golpe, ou null. */
	static Clipe de(String especie, Golpe g) {
		final boolean ataque = Rinha.ofensivo(g);
		return switch (especie) {
			case "esporoco" -> !ataque && protege(g) ? new Clipe(GaloEntity.PROTECAO, 16) : null;
			case "renacoco" -> !ataque && cura(g) ? new Clipe(GaloEntity.CURA, 34) : null;
			case "frankoco" -> "gc020o003".equals(g.id()) ? new Clipe("costura_tectonica", 30) : null;
			case "cabacoco" -> "gc021o005".equals(g.id()) ? new Clipe("veredito_da_porta_fechada", 44) : null;
			// a Sirenocó canta: os golpes de música e todo suporte dela
			case "sirenoco" -> g.id().startsWith("ORIG_") || !ataque && !Combatente.concentracao(g) ? new Clipe(GaloEntity.CANTO, 40) : null;
			case "quetzalcoco" -> "gc023o003".equals(g.id()) || !ataque && invoca(g) ? new Clipe(GaloEntity.TEMPESTADE, 30) : null;
			case "wukoco" -> "gc024o003".equals(g.id()) || "gc024o005".equals(g.id()) ? new Clipe(GaloEntity.BASTAO, 24) : null;
			default -> null;
		};
	}

	private static boolean cura(Golpe g) {
		return "cura".equals(g.categoria()) || algum(g, e -> {
			final String tipo = e.get("tipo").getAsString();
			return tipo.startsWith("cura") || tipo.equals("ressuscita");
		});
	}

	/** Proteção, escudo ou bônus de defesa. */
	private static boolean protege(Golpe g) {
		return algum(g, e -> {
			final String tipo = e.get("tipo").getAsString();
			if (tipo.equals("protecao") || tipo.equals("escudo"))
				return true;
			if (!tipo.equals("mod") || e.has("alvo") && "alvo".equals(e.get("alvo").getAsString()))
				return false;
			if (e.has("recebido") && e.get("recebido").getAsInt() < 0)
				return true;
			if (e.has("atributos"))
				for (String a : e.getAsJsonObject("atributos").keySet())
					if (a.startsWith("DEFESA") && e.getAsJsonObject("atributos").get(a).getAsInt() > 0)
						return true;
			return false;
		});
	}

	private static boolean invoca(Golpe g) {
		return algum(g, e -> "campo".equals(e.get("tipo").getAsString()));
	}

	private static boolean algum(Golpe g, java.util.function.Predicate<JsonObject> teste) {
		final JsonObject s = Suportes.get().efeito(g.id());
		if (s != null)
			for (JsonElement e : s.getAsJsonArray("efeitos"))
				if (teste.test(e.getAsJsonObject()))
					return true;
		return false;
	}
}
