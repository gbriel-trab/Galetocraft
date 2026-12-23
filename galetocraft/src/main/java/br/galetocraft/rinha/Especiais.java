package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;

/**
 * Passivas de #019 a #024 e os golpes exclusivos que mexem com elas (marcas, partitura, bastão). Como o
 * {@link MotorSuporte}, não depende do Minecraft: a Rinha chama cada gancho na hora certa. Números da revisão de
 * 22/12/2026 (ferramentas/revisao_golpes.py). As marcas "por 2 rodadas" contam 3 com a rodada em que nascem.
 */
final class Especiais {
	/** Marcas que um golpe deixa no adversário (saem com ele de campo). */
	static final String BRASA = "Brasa Regeneradora", ECO = "Eco Submerso", SELO = "Selo da Cabana";
	private static final int DUAS_RODADAS = 3;
	private static final double SELO_CURA = 0.5, SELO_PERDA = 0.05, REGENERACAO = 0.05;
	static final int ASCENSAO_MAX = 2, BASTAO_MAX = 5;

	private Especiais() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
	}

	private static boolean magico(Golpe g) {
		return "magico".equals(g.categoria());
	}

	// ------------------------------------------------------------------ atributos, clima e cura

	/** Ascensão do Nexo (Quetzalcocó): +50% de Ataque Mágico e de Agilidade por uso. */
	static double fatorAtributo(Combatente c, Atributo a) {
		return c.ascensao > 0 && (a == Atributo.ATAQUE_MAGICO || a == Atributo.VELOCIDADE) ? 1 + 0.5 * c.ascensao : 1;
	}

	/** Bônus do clima ou santuário no golpe: na Ventania, os golpes de Planta do Quetzalcocó não enfraquecem. */
	static double bonusCampo(Combatente atk, Golpe g, String campo, double bonus) {
		return bonus < 0 && "ventania".equals(campo) && g.elemento() == Elemento.PLANTA && e(atk, "quetzalcoco") ? 0 : bonus;
	}

	/** Três Chamas da Vida: as curas que o Renacocó aplica rendem +25%. */
	static double fatorCura(Combatente usuario) {
		return usuario != null && e(usuario, "renacoco") ? 1.25 : 1;
	}

	/** Selo da Cabana: quem está marcado recupera só metade. */
	static int curaRecebida(Combatente c, int quanto) {
		return c.marcas.containsKey(SELO) ? (int) Math.ceil(quanto * SELO_CURA) : quanto;
	}

	// ------------------------------------------------------------------ no golpe

	/** Multiplicador das passivas de quem bate, igual em todos os acertos. */
	static double fatorDano(Golpe g, Combatente atk, Campo campo, List<String> notas) {
		double f = 1;
		if (atk.bastao > 0 && !magico(g))
			f *= Passivas.bonus("Bastão", atk.bastao * ("gc024o005".equals(g.id()) ? 20 : 10), notas); // Queda da Montanha: em dobro
		if (e(atk, "frankoco") && atk.hp < atk.hpMax * 0.5)
			f *= Passivas.bonus("Instinto de Reconstrução", 25, notas);
		if (e(atk, "quetzalcoco") && magico(g) && campo.ativo("ventania"))
			f *= Passivas.bonus("Soberania dos Ventos", 10, notas);
		return f;
	}

	/** Bônus só do primeiro acerto da Sirenocó, que gasta o Eco Submerso e a melodia pronta. */
	static double fatorPrimeiroAcerto(Golpe g, Combatente atk, Combatente def, List<String> notas) {
		if (!e(atk, "sirenoco") || !magico(g))
			return 1;
		double f = 1;
		if (g.elemento() == Elemento.AR && def.marcas.remove(ECO) != null) {
			atk.usouEco = true;
			f *= Passivas.bonus(ECO, 25, notas);
		}
		// o Grande Finale entra no lugar do Crescendo, sem somar
		if (atk.grandeFinale == 1) {
			atk.grandeFinale = 2;
			f *= Passivas.bonus("Grande Finale", 50, notas);
			atk.crescendo = false;
		} else if (atk.crescendo) {
			f *= Passivas.bonus("Crescendo Oceânico", 25, notas);
			atk.crescendo = false;
		}
		return f;
	}

	/** Depois de uma ação que acertou (uma vez por ação, com o alvo de pé ou não). */
	static void aposAcertar(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		final boolean fisico = "fisico".equals(g.categoria());
		// Brasa Regeneradora: outro golpe físico gasta a marca e cura
		if (e(atk, "renacoco") && fisico && !"gc019o004".equals(g.id()) && def.marcas.remove(BRASA) != null) {
			final int c = atk.curar((int) Math.ceil(atk.hpMax * 0.1 * fatorCura(atk) - 1e-9));
			ctx.nota(new MotorSuporte.Nota(BRASA + ": " + ctx.nome(atk) + " recuperou " + c + " de " + Nomes.VIGOR + "!", atk,
					MotorSuporte.Visual.CURA));
		}
		if (e(atk, "wukoco") && fisico && atk.bastao < BASTAO_MAX && atk.vivo()) {
			atk.bastao++;
			ctx.nota(new MotorSuporte.Nota("O bastão de " + ctx.nome(atk) + " cresceu: +" + atk.bastao * 10 + "% de dano físico!", atk,
					MotorSuporte.Visual.BUFF));
		}
		switch (g.id()) {
			case "gc019o004" -> marcar(def, BRASA, ctx);
			// o Selo é da passiva do Cabacocó: quem só aprendeu o Sussurro do Assoalho não o deixa
			case "gc021o003" -> {
				if (e(atk, "cabacoco"))
					marcar(def, SELO, ctx);
			}
			case "ORIG_ARPEJO" -> marcar(def, ECO, ctx);
			// Curto Galvânico: com o Frankocó ferido, encarece mais
			case "gc020o004" -> {
				if (def.vivo()) {
					final Modificador m = new Modificador(g.id(), g.nome());
					m.custo = atk.hp < atk.hpMax * 0.5 ? 20 : 10;
					m.ataques = 1;
					MotorSuporte.darMod(def, m, ctx);
				}
			}
			case "gc020o005" -> {
				if (atk.atingidoDesdeAcao && atk.vivo())
					blindar(atk, 0.1, 0, g.nome(), ctx);
			}
			case "ORIG_CONTRAPONTO" -> {
				if (def.vivo()) {
					final Modificador m = new Modificador(g.id(), g.nome());
					m.dano = atk.usouEco ? -50 : -25;
					m.ataques = 1;
					MotorSuporte.darMod(def, m, ctx);
				}
			}
			default -> {
			}
		}
		atk.usouEco = false;
	}

	private static void marcar(Combatente def, String marca, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		def.marcas.put(marca, DUAS_RODADAS);
		ctx.nota(new MotorSuporte.Nota(ctx.nome(def) + " ficou com " + (BRASA.equals(marca) ? "a " : "o ") + marca + "!", def, MotorSuporte.Visual.DEBUFF));
	}

	/** Escudo que absorve dano direto ({@code rodadas} 0 = até quebrar). Não soma: fica o maior. */
	static void blindar(Combatente c, double fracao, int rodadas, String nome, MotorSuporte.Contexto ctx) {
		final int novo = (int) Math.ceil(c.hpMax * fracao - 1e-9);
		if (novo < c.escudo || !c.vivo())
			return;
		c.escudo = novo;
		c.escudoRodadas = rodadas > 0 ? rodadas + 1 : 0; // a rodada em que nasceu não conta
		ctx.nota(new MotorSuporte.Nota(nome + ": " + ctx.nome(c) + " ganhou um escudo de " + novo + "!", c, MotorSuporte.Visual.PROTECAO));
	}

	/** Último Remendo (Frankocó): uma vez por Rinha, ao sobreviver a um ataque com 25% do Vigor ou menos. */
	static void aoSobreviver(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "frankoco") && !c.remendoUsado && c.vivo() && c.hp <= c.hpMax * 0.25) {
			c.remendoUsado = true;
			blindar(c, 0.1, 0, "Último Remendo", ctx);
		}
	}

	// ------------------------------------------------------------------ Partitura das Marés (Sirenocó)

	/** Fim de uma ação válida da Sirenocó: a nota do golpe entra na partitura; a terceira resolve a melodia. */
	static void nota(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (!e(atk, "sirenoco") || !atk.vivo() || !ctx.emCampo(atk))
			return;
		final boolean suporte = !Rinha.ofensivo(g);
		final char nota = suporte ? 'M' : magico(g) && g.elemento() == Elemento.AGUA ? 'D' : magico(g) && g.elemento() == Elemento.AR ? 'R' : 0;
		if (nota == 0)
			return;
		atk.partitura += nota;
		atk.ganharEnergia(5);
		ctx.nota(new MotorSuporte.Nota("♪ " + nomeNota(nota) + "! Partitura: " + texto(atk.partitura), atk, MotorSuporte.Visual.ENERGIA));
		if (atk.partitura.length() < 3)
			return;
		final String melodia = atk.partitura;
		atk.partitura = "";
		switch (melodia) {
			case "DRM" -> {
				atk.crescendo = true;
				ctx.nota(new MotorSuporte.Nota("Crescendo Oceânico! O próximo golpe mágico de " + ctx.nome(atk) + " causa +25%.", atk,
						MotorSuporte.Visual.BUFF));
			}
			case "RDM" -> {
				if (def != null && def.vivo()) {
					ctx.nota(new MotorSuporte.Nota("Contracanto Abissal!", atk, MotorSuporte.Visual.BUFF));
					MotorSuporte.ganhar(def, -20, ctx);
				}
			}
			case "MDR" -> {
				ctx.nota(new MotorSuporte.Nota("Refrão da Bruma!", atk, MotorSuporte.Visual.PROTECAO));
				final Modificador m = new Modificador("REFRAO", "Refrão da Bruma");
				m.recebido = -25;
				m.recebidos = 2;
				MotorSuporte.darMod(atk, m, ctx);
			}
			default -> {
				ctx.nota(new MotorSuporte.Nota("As notas não formaram uma melodia.", atk, MotorSuporte.Visual.FALHA));
				return;
			}
		}
		// Ária da Maré Eterna que fecha uma melodia: o escudo dobra
		if ("ORIG_ARIA".equals(g.id()))
			blindar(atk, 0.5, 2, g.nome(), ctx);
		atk.melodias.add(melodia);
		if (atk.melodias.size() >= 2 && atk.grandeFinale == 0) {
			atk.grandeFinale = 1;
			ctx.nota(new MotorSuporte.Nota("Grande Finale preparado!", atk, MotorSuporte.Visual.BUFF));
		}
	}

	private static String nomeNota(char n) {
		return n == 'D' ? "Dó" : n == 'R' ? "Ré" : "Mi";
	}

	private static String texto(String partitura) {
		return String.join("-", partitura.chars().mapToObj(n -> nomeNota((char) n)).toList());
	}

	// ------------------------------------------------------------------ entrada e fim de rodada

	/** Soberania dos Ventos Eternos: na primeira entrada na Rinha, uma Ventania sem fim (até outro clima chegar). */
	static void aoEntrar(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "quetzalcoco") || c.ventaniaInvocada)
			return;
		c.ventaniaInvocada = true;
		ctx.campo().invocar("ventania", Campo.SEM_FIM);
		ctx.nota(new MotorSuporte.Nota("Soberania dos Ventos Eternos! Uma ventania sem fim varre a Rinha!", c, MotorSuporte.Visual.CAMPO,
				"ventania"));
	}

	/**
	 * Vigor que a passiva do Renacocó devolve no fim da rodada em campo: uma chama por rodada, 3 por Rinha. Sem o limite, a
	 * luta longa dos níveis baixos (só golpes grátis) virava 95 a 99% de vitórias.
	 */
	static int regeneracao(Combatente c) {
		if (!e(c, "renacoco") || !c.vivo() || c.hp >= c.hpMax || c.chamas == 0)
			return 0;
		c.chamas--;
		return c.curar((int) Math.ceil(c.hpMax * REGENERACAO - 1e-9));
	}

	/** Vigor que o Selo da Cabana tira no fim da rodada. */
	static int perdaDoSelo(Combatente c) {
		if (!c.vivo() || !c.marcas.containsKey(SELO))
			return 0;
		final int perda = Math.min(c.hp, (int) Math.ceil(c.hpMax * SELO_PERDA - 1e-9));
		c.hp -= perda;
		return perda;
	}

	/** Conta uma rodada nas marcas e no escudo. */
	static void contarRodada(Combatente c) {
		c.marcas.replaceAll((k, n) -> n - 1);
		c.marcas.values().removeIf(n -> n <= 0);
		if (c.escudoRodadas > 0 && --c.escudoRodadas == 0)
			c.escudo = 0;
	}

	/** Saiu de campo: tudo isto se perde (o que vale uma vez por Rinha continua gasto). */
	static void sairDeCampo(Combatente c) {
		c.partitura = "";
		c.melodias.clear();
		c.grandeFinale = c.ascensao = c.bastao = 0;
		c.crescendo = c.usouEco = false;
	}

	/** Linhas para a lista de efeitos ativos da tela. */
	static void efeitosAtivos(Combatente c, List<String> l) {
		if (e(c, "renacoco"))
			l.add("Três Chamas da Vida: " + (c.chamas == 0 ? "todas apagadas"
					: c.chamas + (c.chamas == 1 ? " chama acesa" : " chamas acesas") + " (ferido, recupera 5% do " + Nomes.VIGOR + " por rodada)"));
		if (c.escudo > 0)
			l.add("Escudo: " + c.escudo);
		c.marcas.forEach((nome, n) -> l.add(nome + " · " + n + (n == 1 ? " rodada" : " rodadas")));
		if (!c.partitura.isEmpty())
			l.add("Partitura: " + texto(c.partitura));
		if (c.grandeFinale == 1)
			l.add("Grande Finale pronto: +50%");
		else if (c.crescendo)
			l.add("Crescendo Oceânico: próximo golpe mágico +25%");
		if (c.ascensao > 0)
			l.add("Ascensão do Nexo: +" + c.ascensao * 50 + "% de Ataque Mágico e Agilidade");
		if (c.bastao > 0)
			l.add("Bastão: +" + c.bastao * 10 + "% de dano físico");
	}
}
