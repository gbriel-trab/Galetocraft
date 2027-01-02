package br.galetocraft.rinha;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.GestosDoCorpo;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.entidade.GaloEntity;

/**
 * As animações próprias de cada espécie na Rinha: que clipe cada golpe toca e em que tick o impacto dele cai (a barra de
 * vida desce nesse momento). Golpe sem clipe próprio usa o gesto dele ({@link GestosDoCorpo}): a bicada, a esporada, o sopro...
 */
final class ClipesRinha {
	/**
	 * Um clipe do modelo, o tick do impacto e se o galeto avança no alvo enquanto ele toca (golpe de contato) ou fica no lugar. {@code outros}:
	 * os ticks das outras pancadas do golpe de vários acertos, quando o clipe já traz todas; sem eles, o corpo repete o gesto a cada acerto.
	 */
	record Clipe(String nome, int impacto, boolean avanca, int... outros) {
		/** Quantos ticks entre a pancada {@code n} (a primeira é 0) e a de antes, no corpo; 0 se este clipe não tem essa pancada. */
		int vao(int n) {
			return n < 1 || n > outros.length ? 0 : outros[n - 1] - (n == 1 ? impacto : outros[n - 2]);
		}

		Clipe(String nome, int impacto) {
			this(nome, impacto, false);
		}
	}

	/** O golpe da asa caída do Vésperon, logo depois do da espada, e ele de joelhos com a espada cravada. */
	static final Clipe ASA_CAIDA = new Clipe("asa_caida", 22, true);
	static final String DE_JOELHOS = "de_joelhos";

	private ClipesRinha() {}

	/** O que ele faz neste golpe: o clipe só dele, se tiver um; senão, o gesto do golpe. */
	static Clipe toca(String especie, Golpe g) {
		final Clipe dele = de(especie, g);
		if (dele != null)
			return dele;
		final String gesto = GestosDoCorpo.de(especie, g.id(), Rinha.ofensivo(g));
		return new Clipe(gesto, GestosDoCorpo.bate(gesto), GestosDoCorpo.avanca(gesto));
	}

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
			// o raio desce em volta dele e sai para a frente
			case "cocorvolt" -> "julgamento_dos_raios".equals(g.id()) ? new Clipe("trovoada", 30) : null;
			// arma o banquinho, sobe e canta de cima dele
			case "garnaparte" -> "gc025o004".equals(g.id()) ? new Clipe("poleiro", 44) : null;
			case "karakanto" -> switch (g.id()) {
				case "gc026o003" -> new Clipe("ferrao", 17, true);
				case "gc026o004" -> new Clipe("marionete", 34);
				default -> null;
			};
			case "alvorante" -> switch (g.id()) {
				case "gc027o003" -> new Clipe("esgrima", 42, true);
				case "gc027o005" -> new Clipe("voo", 38);
				default -> null;
			};
			case "esporacus" -> switch (g.id()) {
				case "gc028o003" -> new Clipe("espora", 17, true);
				case "gc028o005" -> new Clipe("espeto", 48, true);
				default -> null;
			};
			case "kintsugema" -> switch (g.id()) {
				case "gc029o004" -> new Clipe("guarda", 34);
				case "gc029o005" -> new Clipe("mare", 25);
				default -> null;
			};
			// o diamante do peito carrega e o cisne de gelo sai dele; no voo ele sobe e pousa
			case "cisnevao" -> switch (g.id()) {
				case "gc030o003" -> new Clipe("voo", 38);
				case "gc030o005" -> new Clipe("aurora", 64);
				default -> null;
			};
			// os três corvos que avisam, o voo e os nove em volta do eclipse
			case "corveu" -> switch (g.id()) {
				case "gc031o003" -> new Clipe("pressagio", 34);
				case "gc031o004" -> new Clipe("voo", 38);
				case "gc031o005" -> new Clipe("revoada", 62);
				default -> null;
			};
			// a coroa roda e cada pedra acende na vez dela; na Oitava Volta, a lâmina desce com o brilho aceso
			case "alectarion" -> switch (g.id()) {
				case "gc032o004" -> new Clipe("adaptacao", 60);
				case "gc032o005" -> new Clipe("oitava_volta", 73);
				default -> null;
			};
			// a asa-espada: a estocada, a volta inteira com a asa caída desabando, o uivo de joelhos e as três quedas
			case "vesperon" -> switch (g.id()) {
				case "gc041o003" -> new Clipe("estocada", 23, true);
				case "bote_no_breu" -> new Clipe("ceifa", 45, true);
				case "gc041o004" -> new Clipe("uivo", 61);
				case "gc041o005" -> new Clipe("salto", 22, true, 40, 69);
				default -> null;
			};
			// a turma do mar: o casco que gira, o polvo que vira alga e coral, o baiacu que incha, a martelada, o salto de barriga...
			case "tartugalo" -> "gc042o003".equals(g.id()) ? new Clipe("giro_do_casco", 24, true) : null;
			case "polvoco" -> "gc043o003".equals(g.id()) ? new Clipe("camuflagem", 48) : null;
			case "baiaco" -> "gc044o003".equals(g.id()) ? new Clipe("inflar", 16) : null;
			case "martelion" -> "gc045o003".equals(g.id()) ? new Clipe("golpe_martelo", 27, true) : null;
			case "morsgard" -> "gc046o003".equals(g.id()) ? new Clipe("impacto_glacial", 36) : null;
			case "medusiria" -> "gc047o003".equals(g.id()) ? new Clipe("danca_voltaica", 40) : null;
			case "abissolume" -> "gc048o003".equals(g.id()) ? new Clipe("mordida_abissal", 35, true) : null;
			case "glacibala" -> "gc049o005".equals(g.id()) ? new Clipe("mare_glacial", 50) : null;
			case "orcarrasco" -> switch (g.id()) {
				case "gc050o003" -> new Clipe("execucao", 30, true);
				case "gc050o005" -> new Clipe("erupcao_de_vapor", 40);
				default -> null;
			};
			// a mandíbula que engole a luz, as três batidas de asa e a queda, o jorro que varre o terreiro, a asa-guilhotina e a cauda-foice
			case "nidharok" -> switch (g.id()) {
				case "gc051o003" -> new Clipe("devorador_de_trevas", 45, true);
				case "gc051o004" -> new Clipe("queda_do_abismo", 58, true);
				case "gc051o005" -> new Clipe("ruina_abissal", 42, false, 54, 80);
				case "luz_apagada" -> new Clipe("guilhotina", 28, true);
				case "bote_no_breu" -> new Clipe("foice", 57, true);
				default -> null;
			};
			// a pinça que agarra e bate duas vezes, a ordem que chama o navio, e a onda que o ergue e desaba
			case "abissario" -> switch (g.id()) {
				case "gc052o003" -> new Clipe("pinca", 23, true, 47);
				case "gc052o004" -> new Clipe("abordagem", 44);
				case "gc052o005" -> new Clipe("mare_abissal", 66, true);
				default -> null;
			};
			// o casulo que choca e vira fênix, a fornalha do peito, o gancho de magma, o sol do meio-dia, o estalo de asa e as penas em leque
			case "pirococo" -> switch (g.id()) {
				case "ave_fenix" -> new Clipe("fenix", 68);
				case "G009" -> new Clipe("fornalha", 48);
				case "G010" -> new Clipe("magma", 43);
				case "G011" -> new Clipe("meio_dia", 41);
				case "cococombustao" -> new Clipe("estalo", 29);
				case "penas_de_brasa" -> new Clipe("penas", 9, false, 22, 40);
				default -> null;
			};
			// as primeiras formas: o truque que cada uma aprendeu a fazer, num golpe do comecinho e num dos fortes
			case "cinerim" -> "G007".equals(g.id()) || "G010".equals(g.id()) ? new Clipe("primeira_chama", 33) : null;
			case "marulino" -> "G017".equals(g.id()) || "G022".equals(g.id()) ? new Clipe("onda", 40) : null;
			case "oleana" -> "G035".equals(g.id()) || "G040".equals(g.id()) ? new Clipe("polen", 39) : null;
			case "dunico" -> "G053".equals(g.id()) || "G046".equals(g.id()) ? new Clipe("espiral_de_areia", 33) : null;
			case "ventisco" -> "G058".equals(g.id()) || "G060".equals(g.id()) ? new Clipe("corte_de_vento", 36) : null;
			case "trovim" -> "G077".equals(g.id()) || "G080".equals(g.id()) ? new Clipe("arco_eletrico", 28) : null;
			case "cisneve" -> "sopro_polar".equals(g.id()) || "avalanche".equals(g.id()) ? new Clipe("cisne_de_gelo", 40) : null;
			case "corvino" -> "ruido_branco".equals(g.id()) || "luz_apagada".equals(g.id()) ? new Clipe("eclipse", 34) : null;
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
