package br.galetocraft.rinha;

import java.util.List;
import java.util.Locale;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Passivas de #019 a #024 e os golpes exclusivos que mexem com elas (marcas, partitura, bastão). Como o
 * {@link MotorSuporte}, não depende do Minecraft: a Rinha chama cada gancho na hora certa. Números da revisão de
 * 22/12/2026 (ferramentas/revisao_golpes.py). As marcas "por 2 rodadas" contam 3 com a rodada em que nascem.
 */
final class Especiais {
	/** Marcas que um golpe deixa no adversário (saem com ele de campo). Aqui e nos dados o nome é só o id: na tela, use {@link #marca}. */
	static final String BRASA = "Brasa Regeneradora", ECO = "Eco Submerso", SELO = "Selo da Cabana", GEADA = "Geada";
	private static final int DUAS_RODADAS = 3;
	private static final double SELO_CURA = 0.5, SELO_PERDA = 0.05, REGENERACAO = 0.05;
	static final int ASCENSAO_MAX = 2, BASTAO_MAX = 2;
	/** Quanto o bastão do Wukocó dá de dano físico por tamanho, em %. */
	static final int BASTAO_DANO = 25;
	/** Quanto o vento do Quetzalcocó tira de um golpe super eficaz, em %. */
	private static final int DESVIO = 50;

	private Especiais() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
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

	/** Três Chamas da Vida: as curas que o Renacocó aplica rendem +25%. */
	static double fatorCura(Combatente usuario) {
		return usuario != null && e(usuario, "renacoco") ? 1.25 : 1;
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
		if (e(atk, "frankoco") && atk.hp < atk.hpMax * 0.5)
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), 25, notas);
		if (e(atk, "quetzalcoco") && magico(g) && campo.ativo("ventania"))
			f *= Passivas.doDono(atk, Textos.em(lingua, "motor.nota.ventos"), 10, notas);
		if (desvio(def, eficacia, campo) < 1)
			f *= Passivas.doDono(def, Textos.em(lingua, "motor.nota.ventos"), -DESVIO, notas);
		return f;
	}

	/** Bônus só do primeiro acerto da Sirenocó, que gasta o Eco Submerso e a melodia pronta. */
	static double fatorPrimeiroAcerto(Lingua lingua, Golpe g, Combatente atk, Combatente def, List<String> notas) {
		if (!e(atk, "sirenoco") || !magico(g))
			return 1;
		double f = 1;
		if (g.elemento() == Elemento.AR && def.marcas.remove(ECO) != null) {
			atk.usouEco = true;
			f *= Passivas.bonus(marca(lingua, ECO), 25, notas);
		}
		// o Grande Finale entra no lugar do Crescendo, sem somar
		if (atk.grandeFinale == 1) {
			atk.grandeFinale = 2;
			f *= Passivas.doDono(atk, Textos.em(lingua, "motor.nota.finale"), 50, notas);
			atk.crescendo = false;
		} else if (atk.crescendo) {
			f *= Passivas.doDono(atk, Textos.em(lingua, "motor.nota.crescendo"), 25, notas);
			atk.crescendo = false;
		}
		return f;
	}

	/** Depois de uma ação que acertou (uma vez por ação, com o alvo de pé ou não). */
	static void aposAcertar(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		final boolean fisico = "fisico".equals(g.categoria());
		// Brasa Regeneradora: outro golpe físico gasta a marca e cura
		if (e(atk, "renacoco") && fisico && !"gc019o004".equals(g.id()) && def.marcas.remove(BRASA) != null) {
			final int c = atk.curar((int) Math.ceil(atk.vigorDeUm() * 0.1 * fatorCura(atk) - 1e-9));
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.recuperou_vigor_por", marca(ctx.lingua(), BRASA), ctx.nome(atk), c), atk,
					MotorSuporte.Visual.CURA));
		}
		if (fisico)
			crescerBastao(atk, "gc024o003".equals(g.id()) ? 2 : 1, ctx); // Giro do Bastão Dourado: dois tamanhos de uma vez
		switch (g.id()) {
			case "gc019o004" -> marcar(def, BRASA, ctx);
			// o Selo é da passiva do Cabacocó: quem só aprendeu o Sussurro do Assoalho não o deixa
			case "gc021o003" -> {
				if (e(atk, "cabacoco")) {
					atk.passivaAgiu = def.vivo();
					marcar(def, SELO, ctx);
				}
			}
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

	/** Geada (Cisnevão): só anuncia em quem ainda não estava com ela; nos outros, o prazo recomeça. */
	static void gear(Combatente def, MotorSuporte.Contexto ctx) {
		if (def.marcas.containsKey(GEADA))
			def.marcas.put(GEADA, DUAS_RODADAS);
		else
			marcar(def, GEADA, ctx);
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

	/** Último Remendo (Frankocó): uma vez por Rinha, ao sobreviver a um ataque com 25% do Vigor ou menos. */
	static void aoSobreviver(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "frankoco") && !c.remendoUsado && c.vivo() && c.hp <= c.hpMax * 0.25) {
			c.remendoUsado = true;
			c.passivaAgiu = true;
			blindar(c, 0.1, 0, ctx.t("motor.passiva.remendo"), ctx);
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
		atk.passivaAgiu = true;
		atk.ganharEnergia(5);
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.nota", nomeNota(ctx.lingua(), nota), partitura(ctx.lingua(), atk)), atk,
				MotorSuporte.Visual.ENERGIA));
		if (atk.partitura.length() < 3)
			return;
		final String melodia = atk.partitura;
		atk.partitura = "";
		switch (melodia) {
			case "DRM" -> {
				atk.crescendo = true;
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.crescendo", ctx.nome(atk)), atk, MotorSuporte.Visual.BUFF));
			}
			case "RDM" -> {
				if (def != null && def.vivo()) {
					ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.contracanto"), atk, MotorSuporte.Visual.BUFF));
					MotorSuporte.ganhar(def, -20, ctx);
				}
			}
			case "MDR" -> {
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.refrao"), atk, MotorSuporte.Visual.PROTECAO));
				final Modificador m = new Modificador("REFRAO", ctx.t("motor.musica.refrao.nome"));
				m.recebido = -25;
				m.recebidos = 2;
				MotorSuporte.darMod(atk, m, ctx);
			}
			default -> {
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.nenhuma"), atk, MotorSuporte.Visual.FALHA));
				return;
			}
		}
		// Ária da Maré Eterna que fecha uma melodia: o escudo dobra
		if ("ORIG_ARIA".equals(g.id()))
			blindar(atk, 0.5, 2, g.nome(ctx.lingua()), ctx);
		atk.melodias.add(melodia);
		if (atk.melodias.size() >= 2 && atk.grandeFinale == 0) {
			atk.grandeFinale = 1;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.musica.finale"), atk, MotorSuporte.Visual.BUFF));
		}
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
	 * Vigor que a passiva do Renacocó devolve no fim da rodada em campo: uma chama por rodada, 3 por Rinha. Sem o limite, a
	 * luta longa dos níveis baixos (só golpes grátis) virava 95 a 99% de vitórias.
	 */
	static int regeneracao(Combatente c) {
		if (!e(c, "renacoco") || !c.vivo() || c.hp >= c.hpMax || c.chamas == 0)
			return 0;
		c.chamas--;
		c.passivaAgiu = true;
		return c.curar((int) Math.ceil(c.vigorDeUm() * REGENERACAO - 1e-9));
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
		c.melodias.clear();
		c.grandeFinale = c.ascensao = c.bastao = 0;
		c.crescendo = c.usouEco = c.seGabou = false;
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
		if (c.grandeFinale == 1)
			l.add(Textos.em(lingua, "motor.ativo.finale"));
		else if (c.crescendo)
			l.add(Textos.em(lingua, "motor.ativo.crescendo"));
		if (c.ascensao > 0)
			l.add(Textos.em(lingua, "motor.ativo.ascensao", Textos.dado(lingua, "golpe.gc023o005", "Ascensão"), c.ascensao * 50));
		if (c.bastao > 0)
			l.add(Textos.em(lingua, "motor.ativo.bastao", c.bastao * BASTAO_DANO));
	}
}
