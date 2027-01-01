package br.galetocraft.rinha;

import java.util.List;
import java.util.Locale;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * Passivas de #019 a #024 e os golpes exclusivos que mexem com elas (marcas, partitura, bastão). Como o
 * {@link MotorSuporte}, não depende do Minecraft: a Rinha chama cada gancho na hora certa. Números da revisão de
 * 22/12/2026 (ferramentas/revisao_golpes.py). As marcas "por 2 rodadas" contam 3 com a rodada em que nascem.
 */
final class Especiais {
	/** Marcas que um golpe deixa no adversário (saem com ele de campo). Aqui e nos dados o nome é só o id: na tela, use {@link #marca}. */
	static final String BRASA = "Brasa Regeneradora", ECO = "Eco Submerso", SELO = "Selo da Cabana", GEADA = "Geada";
	private static final int DUAS_RODADAS = 3;
	private static final double SELO_CURA = 0.5, SELO_PERDA = 0.05;
	/** Em %: o que cada chama do Renacocó devolve, e o que o Frankocó recupera ao se reconstruir. */
	private static final int CHAMA = 10, RECONSTRUCAO = 25;
	static final int ASCENSAO_MAX = 2, BASTAO_MAX = 2;
	/** Quanto o bastão do Wukocó dá de dano físico por tamanho, em %. */
	static final int BASTAO_DANO = 25;
	/** Quanto o vento do Quetzalcocó tira de um golpe super eficaz, em %. */
	private static final int DESVIO = 50;

	private Especiais() {}

	private static boolean e(Combatente c, String passiva) {
		return c.tem(passiva);
	}

	private static boolean magico(Golpe g) {
		return "magico".equals(g.categoria());
	}

	/** Nome da marca na língua de quem lê. */
	static String marca(Lingua lingua, String marca) {
		return Textos.em(lingua, "motor.marca." + chave(marca));
	}

	/** "Selo da Cabana" → "selo_da_cabana". */
	private static String chave(String marca) {
		return marca.toLowerCase(Locale.ROOT).replace(' ', '_');
	}

	// ------------------------------------------------------------------ atributos, clima e cura

	/** Ascensão (Quetzalcocó): +50% de Ataque Mágico e de Agilidade por uso. */
	static double fatorAtributo(Combatente c, Atributo a) {
		return c.ascensao > 0 && (a == Atributo.ATAQUE_MAGICO || a == Atributo.VELOCIDADE) ? 1 + 0.5 * c.ascensao : 1;
	}

	/** Bônus do clima ou santuário no golpe: na Ventania, os golpes de Planta do Quetzalcocó não enfraquecem. */
	static double bonusCampo(Combatente atk, Golpe g, String campo, double bonus) {
		return bonus < 0 && "ventania".equals(campo) && g.elemento() == Elemento.PLANTA && e(atk, "quetzalcoco") ? 0 : bonus;
	}

	/** Selo da Cabana: quem está marcado recupera só metade. Asa Caída: com ela acordada, o Vésperon não recupera nada. */
	static int curaRecebida(Combatente c, int quanto) {
		return c.asa ? 0 : c.marcas.containsKey(SELO) ? (int) Math.ceil(quanto * SELO_CURA) : quanto;
	}

	// ------------------------------------------------------------------ no golpe

	/** Soberania dos Ventos Eternos: na Ventania, o vento desvia metade do golpe super eficaz contra o Quetzalcocó. */
	static double desvio(Combatente def, double eficacia, Campo campo) {
		return eficacia >= 2 && desvia(def, campo) ? 1 - DESVIO / 100.0 : 1;
	}

	private static boolean desvia(Combatente c, Campo campo) {
		return e(c, "quetzalcoco") && campo.ativo("ventania");
	}

	/** Multiplicador das passivas que não mudam de um acerto para o outro. */
	static double fatorDano(Lingua lingua, Golpe g, Combatente atk, Combatente def, double eficacia, Campo campo, List<String> notas) {
		double f = 1;
		if (atk.bastao > 0 && !magico(g))
			f *= Passivas.doDono(atk, Textos.em(lingua, "motor.nota.bastao"), atk.bastao * BASTAO_DANO, notas);
		if (e(atk, "quetzalcoco") && magico(g) && campo.ativo("ventania"))
			f *= Passivas.doDono(atk, Textos.em(lingua, "motor.nota.ventos"), 10, notas);
		if (desvio(def, eficacia, campo) < 1)
			f *= Passivas.doDono(def, Textos.em(lingua, "motor.nota.ventos"), -DESVIO, notas);
		return f;
	}

	/** Bônus só do primeiro acerto da Sirenocó, que gasta o Eco Submerso. */
	static double fatorPrimeiroAcerto(Lingua lingua, Golpe g, Combatente atk, Combatente def, List<String> notas) {
		if (!e(atk, "sirenoco") || !magico(g))
			return 1;
		if (g.elemento() != Elemento.AR || def.marcas.remove(ECO) == null)
			return 1;
		atk.usouEco = true;
		return Passivas.bonus(marca(lingua, ECO), 25, notas);
	}

	/** Depois de uma ação que acertou (uma vez por ação, com o alvo de pé ou não). */
	static void aposAcertar(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		final boolean fisico = "fisico".equals(g.categoria());
		// Brasa Regeneradora: outro golpe físico gasta a marca e cura
		if (e(atk, "renacoco") && fisico && !"gc019o004".equals(g.id()) && def.marcas.remove(BRASA) != null) {
			final int c = atk.curar((int) Math.ceil(atk.vigorDeUm() * 0.1 - 1e-9));
			if (c > 0)
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.recuperou_vigor_por", marca(ctx.lingua(), BRASA), ctx.nome(atk), c), atk,
						MotorSuporte.Visual.CURA));
		}
		if (fisico)
			crescerBastao(atk, "gc024o003".equals(g.id()) ? 2 : 1, ctx); // Giro do Bastão Dourado: dois tamanhos de uma vez
		// Maldição do Lar Faminto: o ataque de Escuridão do Cabacocó deixa o Selo, menos o Veredito, que o gasta
		if (e(atk, "cabacoco") && g.elemento() == Elemento.ESCURIDAO && !"gc021o005".equals(g.id()) && def.vivo()) {
			atk.passivaAgiu = true;
			renovar(def, SELO, ctx);
		}
		switch (g.id()) {
			case "gc019o004" -> marcar(def, BRASA, ctx);
			case "ORIG_ARPEJO" -> marcar(def, ECO, ctx);
			// Curto Galvânico: com o Frankocó ferido, encarece mais
			case "gc020o004" -> {
				if (def.vivo()) {
					final Modificador m = new Modificador(g.id(), g.nome(ctx.lingua()));
					m.custo = atk.hp < atk.hpMax * 0.5 ? 20 : 10;
					m.ataques = 1;
					MotorSuporte.darMod(def, m, ctx);
				}
			}
			case "gc020o005" -> {
				if (atk.atingidoDesdeAcao && atk.vivo())
					blindar(atk, 0.1, 0, g.nome(ctx.lingua()), ctx);
			}
			case "ORIG_CONTRAPONTO" -> {
				if (def.vivo()) {
					final Modificador m = new Modificador(g.id(), g.nome(ctx.lingua()));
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

	/** Bastão Indomável (Wukocó): o bastão cresce, até o tamanho máximo. */
	private static void crescerBastao(Combatente c, int tamanhos, MotorSuporte.Contexto ctx) {
		if (!e(c, "wukoco") || !c.vivo() || c.bastao >= BASTAO_MAX)
			return;
		c.bastao = Math.min(BASTAO_MAX, c.bastao + tamanhos);
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t(c.bastao == BASTAO_MAX ? "motor.passiva.bastao.maximo" : "motor.passiva.bastao", ctx.nome(c), c.bastao * BASTAO_DANO), c,
				MotorSuporte.Visual.BUFF));
	}

	/** Bastão Indomável: nenhum estado negativo pega no Wukocó, e cada tentativa faz o bastão crescer. Devolve true se ele barrou este. */
	static boolean barrouEstado(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "wukoco"))
			return false;
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.indomavel", ctx.nome(c)), c, MotorSuporte.Visual.PROTECAO));
		crescerBastao(c, 1, ctx);
		return true;
	}

	private static void marcar(Combatente def, String marca, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		def.marcas.put(marca, DUAS_RODADAS);
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.marcou." + chave(marca), ctx.nome(def)), def, MotorSuporte.Visual.DEBUFF));
	}

	/** A marca que volta a cada golpe (a Geada do Cisnevão e o Selo do Cabacocó): só anuncia em quem ainda não a tinha; nos outros, o prazo recomeça. */
	static void renovar(Combatente def, String marca, MotorSuporte.Contexto ctx) {
		if (def.marcas.containsKey(marca))
			def.marcas.put(marca, DUAS_RODADAS);
		else
			marcar(def, marca, ctx);
	}

	/** Escudo que absorve dano direto ({@code rodadas} 0 = até quebrar). Não soma: fica o maior. */
	static void blindar(Combatente c, double fracao, int rodadas, String nome, MotorSuporte.Contexto ctx) {
		final int novo = (int) Math.ceil(c.vigorDeUm() * fracao - 1e-9);
		if (novo < c.escudo || !c.vivo())
			return;
		c.escudo = novo;
		c.escudoRodadas = rodadas > 0 ? rodadas + 1 : 0; // a rodada em que nasceu não conta
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.escudo", nome, ctx.nome(c), novo), c, MotorSuporte.Visual.PROTECAO));
	}

	/** Instinto de Reconstrução (Frankocó): uma vez por Rinha, ao sobreviver a um ataque abaixo da metade do Vigor, ele se costura. */
	static void aoSobreviver(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "frankoco") || c.remendoUsado || !c.vivo() || c.hp >= c.hpMax * 0.5 || c.nadaCura()) // com a cura cortada, ele guarda a costura
			return;
		c.remendoUsado = c.passivaAgiu = true;
		final int cura = c.curar((int) Math.ceil(c.vigorDeUm() * RECONSTRUCAO / 100.0 - 1e-9));
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.recuperou_vigor_por", c.especie.passiva(ctx.lingua()), ctx.nome(c), cura), c, MotorSuporte.Visual.CURA));
	}

	// ------------------------------------------------------------------ Partitura das Marés (Sirenocó)

	/**
	 * Fim de uma ação válida da Sirenocó: Água mágica, Ar mágico e suporte são as três notas. Com as três, em qualquer ordem, a melodia
	 * encanta o adversário, que perde a próxima vez.
	 */
	static void nota(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (!e(atk, "sirenoco") || !atk.vivo() || !ctx.emCampo(atk))
			return;
		final boolean suporte = !Rinha.ofensivo(g);
		final char nota = suporte ? 'M' : magico(g) && g.elemento() == Elemento.AGUA ? 'D' : magico(g) && g.elemento() == Elemento.AR ? 'R' : 0;
		if (nota == 0 || atk.partitura.indexOf(nota) >= 0)
			return;
		atk.partitura += nota;
		atk.passivaAgiu = true;
		if (atk.partitura.length() < 3) {
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.nota", nomeNota(ctx.lingua(), nota), partitura(ctx.lingua(), atk)), atk, MotorSuporte.Visual.ENERGIA));
			return;
		}
		atk.partitura = "";
		// Ária da Maré Eterna que fecha a melodia: o escudo dobra
		if ("ORIG_ARIA".equals(g.id()))
			blindar(atk, 0.5, 2, g.nome(ctx.lingua()), ctx);
		if (def == null || !def.vivo())
			return;
		def.encantado = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.encantou", ctx.nome(def)), def, MotorSuporte.Visual.DEBUFF));
	}

	private static String nomeNota(Lingua lingua, char n) {
		return Textos.em(lingua, n == 'D' ? "motor.musica.do" : n == 'R' ? "motor.musica.re" : "motor.musica.mi");
	}

	/** "Dó-Ré-Mi" */
	private static String partitura(Lingua lingua, Combatente c) {
		return String.join("-", c.partitura.chars().mapToObj(n -> nomeNota(lingua, (char) n)).toList());
	}

	// ------------------------------------------------------------------ entrada e fim de rodada

	/** Soberania dos Ventos Eternos: na primeira entrada na Rinha, uma Ventania sem fim (até outro clima chegar). */
	static void aoEntrar(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "quetzalcoco") || c.ventaniaInvocada)
			return;
		c.ventaniaInvocada = true;
		c.passivaAgiu = true;
		if (ctx.campo().barrado("ventania")) {
			ctx.nota(new MotorSuporte.Nota(ctx.t("mote.chuva.nao_passa"), c, MotorSuporte.Visual.FALHA));
			return;
		}
		ctx.campo().invocar("ventania", Campo.SEM_FIM);
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.ventania", c.especie.passiva(ctx.lingua())), c, MotorSuporte.Visual.CAMPO, "ventania"));
	}

	/**
	 * Três Chamas da Vida: no fim da rodada em campo, o Renacocó queima uma das três chamas da Rinha no mais ferido do Bando (ele ou alguém
	 * da reserva). Só vale a pena em quem já perdeu o que uma chama devolve. Devolve quem ela aquece, ou null.
	 */
	static @Nullable Combatente quemAquece(Combatente c, List<Combatente> bando) {
		if (!e(c, "renacoco") || !c.vivo() || c.chamas == 0)
			return null;
		return bando.stream().filter(x -> x.vivo() && !x.nadaCura() && x.hp <= x.hpMax - x.vigorDeUm() * CHAMA / 100.0).min(java.util.Comparator.comparingDouble(x -> x.hp / (double) x.hpMax)).orElse(null);
	}

	/** Gasta a chama; devolve o Vigor que voltou. */
	static int aquecer(Combatente c, Combatente quem) {
		c.chamas--;
		c.passivaAgiu = true;
		return quem.curar((int) Math.ceil(quem.vigorDeUm() * CHAMA / 100.0 - 1e-9));
	}

	/** Vigor que o Selo da Cabana tira no fim da rodada. */
	static int perdaDoSelo(Combatente c) {
		if (!c.vivo() || !c.marcas.containsKey(SELO))
			return 0;
		final int perda = c.aguenta((int) Math.ceil(c.vigorDeUm() * SELO_PERDA - 1e-9));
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
		c.ascensao = c.bastao = 0;
		c.usouEco = c.seGabou = false;
	}

	/** O que o clima de agora dá a ele, para a mesma lista: some da tela quando o clima muda. */
	static List<String> efeitosDoClima(Lingua lingua, Combatente c, Campo campo) {
		return desvia(c, campo) ? List.of(Textos.em(lingua, "motor.ativo.ventos", DESVIO)) : List.of();
	}

	/** Linhas para a lista de efeitos ativos da tela. */
	static void efeitosAtivos(Lingua lingua, Combatente c, List<String> l) {
		if (e(c, "renacoco"))
			l.add(Textos.em(lingua, c.chamas == 0 ? "motor.ativo.chamas.nenhuma" : c.chamas == 1 ? "motor.ativo.chama" : "motor.ativo.chamas",
					c.especie.passiva(lingua), c.chamas));
		if (c.escudo > 0)
			l.add(Textos.em(lingua, "motor.ativo.escudo", c.escudo));
		c.marcas.forEach((marca, n) -> l.add(marca(lingua, marca) + " · " + Modificador.porRodadas(lingua, n)));
		if (!c.partitura.isEmpty())
			l.add(Textos.em(lingua, "motor.ativo.partitura", partitura(lingua, c)));
		if (c.encantado)
			l.add(Textos.em(lingua, "motor.ativo.encantado"));
		if (c.ascensao > 0)
			l.add(Textos.em(lingua, "motor.ativo.ascensao", Textos.dado(lingua, "golpe.gc023o005", "Ascensão"), c.ascensao * 50));
		if (c.bastao > 0)
			l.add(Textos.em(lingua, "motor.ativo.bastao", c.bastao * BASTAO_DANO));
	}
}
