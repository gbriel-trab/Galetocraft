package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;

/**
 * Passivas e efeitos próprios dos golpes originais de #019 a #024, com os números das fichas (o #024 é proposta
 * provisória). Como o {@link MotorSuporte}, não depende do Minecraft: a Rinha chama cada gancho na hora certa.
 * As durações "2 turnos próprios" contam rodadas: 3 com a rodada em que o efeito nasce.
 */
final class Especiais {
	/** Marcas que um golpe deixa no adversário (saem com ele de campo). */
	static final String BRASA = "Brasa Regeneradora", ECO = "Eco Submerso", SELO = "Selo da Cabana";
	private static final int DUAS_RODADAS = 3;
	/** Selo Antissutura (Frankocó): a próxima cura de quem está marcado rende 40% menos. */
	static final String ANTISSUTURA = "Selo Antissutura";
	private static final double ANTISSUTURA_CURA = 0.6;
	private static final double SELO_CURA = 0.55, SELO_PERDA = 0.035, REGENERACAO = 0.09;

	private Especiais() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
	}

	private static boolean magico(Golpe g) {
		return "magico".equals(g.categoria());
	}

	// ------------------------------------------------------------------ atributos

	/** Multiplicador da passiva num atributo (Frankocó, Sirenocó, Quetzalcocó). */
	static double fatorAtributo(Combatente c, Atributo a) {
		return switch (c.id()) {
			// Instinto de Reconstrução: cada limiar de Vigor liga um bônus, e desliga se ele se recuperar
			case "frankoco" -> {
				final double v = c.hp / (double) Math.max(1, c.hpMax);
				yield a == Atributo.DEFESA_FISICA && v <= 0.75 || a == Atributo.ATAQUE_FISICO && v <= 0.5
						|| a == Atributo.DEFESA_MAGICA && v <= 0.25 ? 1.15 : 1;
			}
			// Carapaça Reativa (#007): +10% de Defesa Física sempre
			case "taturico" -> a == Atributo.DEFESA_FISICA ? 1.1 : 1;
			// Partitura das Marés: duas notas diferentes numa melodia ainda aberta
			case "sirenoco" -> a == Atributo.ATAQUE_MAGICO && c.partitura.chars().distinct().count() >= 2 ? 1.1 : 1;
			// Ascensão do Nexo (+50% por uso) e Soberania dos Ventos Eternos (+50% na Ventania) somam entre si
			case "quetzalcoco" -> a == Atributo.ATAQUE_MAGICO
					? 1 + 0.5 * c.ascensao + (c.campo != null && c.campo.ativo("ventania") ? 0.5 : 0)
					: a == Atributo.VELOCIDADE ? 1 + 0.5 * c.ascensao : 1;
			default -> 1;
		};
	}

	/** Bônus do clima ou santuário no golpe: na Ventania, os golpes de Planta do Quetzalcocó não enfraquecem. */
	static double bonusCampo(Combatente atk, Golpe g, String campo, double bonus) {
		return bonus < 0 && "ventania".equals(campo) && g.elemento() == Elemento.PLANTA && e(atk, "quetzalcoco") ? 0 : bonus;
	}

	/** Três Chamas da Vida: a cura aplicada pelo Renacocó é 20% maior nele e 30% maior nos aliados. */
	static double fatorCura(Combatente usuario, Combatente quem) {
		return usuario == null || !e(usuario, "renacoco") ? 1 : usuario == quem ? 1.2 : 1.3;
	}

	/** Selo da Cabana: quem está marcado recebe 45% menos de qualquer cura; Selo Antissutura: 40% menos na próxima. */
	static int curaRecebida(Combatente c, int quanto) {
		final double f = (c.marcas.containsKey(SELO) ? SELO_CURA : 1) * (c.marcas.containsKey(ANTISSUTURA) ? ANTISSUTURA_CURA : 1);
		return f == 1 ? quanto : (int) Math.ceil(quanto * f);
	}

	// ------------------------------------------------------------------ no golpe

	/** Fração da defesa do alvo que o primeiro acerto ignora (Cataclismo Celeste na Ventania, Crescendo Oceânico). */
	static double ignoraDefesa(Golpe g, Combatente atk, Combatente def, Campo campo) {
		double f = 0;
		final var regras = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (regras != null && regras.has("ignora_defesa_se")) {
			final var r = regras.getAsJsonObject("ignora_defesa_se");
			if (MotorSuporte.condicao(r.getAsJsonObject("se"), atk, def, campo))
				f = r.get("fracao").getAsDouble();
		}
		return magico(g) && atk.crescendo > 0 && atk.grandeFinale != 1 ? Math.max(f, 0.2) : f;
	}

	/** Bônus de dano (%) em todos os acertos: o Bastão que Cresce do Wukocó. */
	static int bonusDeDano(Golpe g, Combatente atk, List<String> notas) {
		if (atk.bastao <= 0 || !"fisico".equals(g.categoria()))
			return 0;
		notas.add("Bastão +" + atk.bastao * 5 + "%");
		return atk.bastao * 5;
	}

	/** Bônus de dano (%) só do primeiro acerto da ação, que gasta as marcas e as melodias usadas. */
	static int bonusPrimeiroAcerto(Golpe g, Combatente atk, Combatente def, boolean defCercado, List<String> notas) {
		int b = 0;
		if ("gc020o005".equals(g.id()) && atk.atingidoDesdeAcao) {
			b += 20;
			notas.add("Memória dos Impactos +20%");
		}
		if ("gc021o005".equals(g.id()) && defCercado && def.marcas.containsKey(SELO)) {
			b += 20;
			notas.add("Selo da Cabana +20%");
		}
		if (e(atk, "sirenoco") && magico(g)) {
			if (g.elemento() == Elemento.AR && def.marcas.remove(ECO) != null) {
				atk.usouEco = true;
				b += 12;
				notas.add("Eco Submerso +12%");
			}
			// o Grande Finale entra no lugar do Crescendo, sem somar
			if (atk.grandeFinale == 1) {
				atk.grandeFinale = 2;
				atk.crescendo = 0;
				atk.finaleNaAcao = true;
				b += 40;
				notas.add("Grande Finale +40%");
			} else if (atk.crescendo > 0) {
				atk.crescendo = 0;
				b += 30;
				notas.add("Crescendo +30%");
			}
		}
		return b;
	}

	/** Depois de uma ação que acertou (uma vez por ação, com o alvo de pé ou não). */
	static void aposAcertar(Golpe g, Combatente atk, Combatente def, boolean defCercado, MotorSuporte.Contexto ctx) {
		final boolean fisico = "fisico".equals(g.categoria());
		// Brasa Regeneradora: outro golpe físico gasta a marca e cura; as Três Caudas marcam
		if (e(atk, "renacoco") && fisico) {
			if ("gc019o004".equals(g.id())) {
				if (def.vivo()) {
					def.marcas.put(BRASA, DUAS_RODADAS);
					ctx.nota(new MotorSuporte.Nota(ctx.nome(def) + " ficou com a " + BRASA + "!", def, MotorSuporte.Visual.DEBUFF));
				}
			} else if (def.marcas.remove(BRASA) != null) {
				final int c = atk.curar((int) Math.ceil(atk.hpMax * 0.1 * fatorCura(atk, atk)));
				ctx.nota(new MotorSuporte.Nota(BRASA + ": " + ctx.nome(atk) + " recuperou " + c + " de " + Nomes.VIGOR + "!", atk,
						MotorSuporte.Visual.CURA));
			}
		}
		if (e(atk, "wukoco") && fisico && atk.bastao < 4) {
			atk.bastao++;
			ctx.nota(new MotorSuporte.Nota("O bastão de " + ctx.nome(atk) + " cresceu: +" + atk.bastao * 5 + "% de dano físico!", atk,
					MotorSuporte.Visual.BUFF));
		}
		if (atk.finaleNaAcao) {
			atk.finaleNaAcao = false;
			MotorSuporte.ganhar(atk, 15, ctx);
		}
		switch (g.id()) {
			// Circuito Travado: quanto mais ferido o Frankocó, mais caro o próximo ataque do adversário
			case "gc020o004" -> {
				if (def.vivo()) {
					final double v = atk.hp / (double) Math.max(1, atk.hpMax);
					travar(def, v <= 0.25 ? 25 : v <= 0.5 ? 20 : v <= 0.75 ? 15 : 10, "Circuito Travado", ctx);
				}
			}
			case "gc020o005" -> {
				if (atk.atingidoDesdeAcao)
					blindar(atk, 0.1, DUAS_RODADAS, g.nome(), ctx);
			}
			case "gc021o003" -> {
				if (def.vivo()) {
					def.marcas.put(SELO, 2);
					ctx.nota(new MotorSuporte.Nota(ctx.nome(def) + " recebeu o " + SELO + "!", def, MotorSuporte.Visual.DEBUFF));
				}
			}
			case "gc021o005" -> {
				if (defCercado && def.marcas.remove(SELO) != null && def.vivo() && ctx.sorteio() < 0.25)
					ctx.darEstado(def, "Tontura");
			}
			case "ORIG_ARPEJO" -> {
				if (def.vivo()) {
					def.marcas.put(ECO, DUAS_RODADAS);
					ctx.nota(new MotorSuporte.Nota(ctx.nome(def) + " ficou com o " + ECO + "!", def, MotorSuporte.Visual.DEBUFF));
				}
			}
			case "ORIG_CONTRAPONTO" -> {
				if (def.vivo()) {
					final Modificador m = new Modificador(g.id(), g.nome(), 2);
					m.pct.put(Atributo.ATAQUE_MAGICO, atk.usouEco ? -15 : -12);
					ctx.nota(def.aplicarMod(m) ? new MotorSuporte.Nota(MotorSuporte.descrever(ctx.nome(def), m), def, MotorSuporte.Visual.DEBUFF)
							: new MotorSuporte.Nota(ctx.nome(def) + " ignorou a redução!", def, MotorSuporte.Visual.PROTECAO));
				}
			}
			default -> {
			}
		}
		atk.usouEco = false;
	}

	/** O próximo golpe ofensivo do alvo gasta mais fôlego (não acumula: fica o maior). */
	private static void travar(Combatente alvo, int quanto, String nome, MotorSuporte.Contexto ctx) {
		alvo.custoExtra = Math.max(alvo.custoExtra, quanto);
		alvo.custoExtraRodadas = DUAS_RODADAS;
		ctx.nota(new MotorSuporte.Nota(nome + ": o próximo ataque de " + ctx.nome(alvo) + " gasta +" + alvo.custoExtra + " de fôlego!", alvo,
				MotorSuporte.Visual.DEBUFF));
	}

	/** Escudo que absorve dano direto. Não soma: fica o maior. */
	static void blindar(Combatente c, double fracao, int rodadas, String nome, MotorSuporte.Contexto ctx) {
		final int novo = (int) Math.ceil(c.hpMax * fracao);
		if (novo < c.escudo)
			return;
		c.escudo = novo;
		c.escudoRodadas = rodadas;
		ctx.nota(new MotorSuporte.Nota(nome + ": " + ctx.nome(c) + " ganhou um escudo de " + novo + "!", c, MotorSuporte.Visual.PROTECAO));
	}

	/** Último Remendo (Frankocó): uma vez por Rinha, ao sobreviver a um ataque com 25% do Vigor ou menos. */
	static void aoSobreviver(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "frankoco") && !c.remendoUsado && c.vivo() && c.hp <= c.hpMax * 0.25) {
			c.remendoUsado = true;
			blindar(c, 0.14, 0, "Último Remendo", ctx);
		}
	}

	// ------------------------------------------------------------------ Partitura das Marés (Sirenocó)

	/** Fim de uma ação válida da Sirenocó: a nota do golpe entra na partitura; a terceira resolve a melodia. */
	static void nota(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (!e(atk, "sirenoco") || !atk.vivo())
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
				atk.crescendo = DUAS_RODADAS;
				ctx.nota(new MotorSuporte.Nota("Crescendo Oceânico! O próximo golpe mágico de " + ctx.nome(atk) + " causa +30%.", atk,
						MotorSuporte.Visual.BUFF));
			}
			case "RDM" -> {
				if (def != null && def.vivo()) {
					ctx.nota(new MotorSuporte.Nota("Contracanto Abissal!", atk, MotorSuporte.Visual.BUFF));
					MotorSuporte.ganhar(def, -25, ctx);
					travar(def, 10, "Contracanto Abissal", ctx);
				}
			}
			case "MDR" -> {
				final Modificador m = new Modificador("REFRAO", "Refrão da Bruma", 2);
				m.recebido = -30;
				m.recemCriado = true;
				atk.aplicarMod(m);
				ctx.nota(new MotorSuporte.Nota("Refrão da Bruma! " + MotorSuporte.descrever(ctx.nome(atk), m), atk, MotorSuporte.Visual.PROTECAO));
			}
			default -> {
				ctx.nota(new MotorSuporte.Nota("As notas não formaram uma melodia.", atk, MotorSuporte.Visual.FALHA));
				return;
			}
		}
		// Ária da Maré Eterna que fecha uma melodia: escudo maior e mais fôlego
		if ("ORIG_ARIA".equals(g.id())) {
			blindar(atk, 0.25, DUAS_RODADAS, g.nome(), ctx);
			MotorSuporte.ganhar(atk, 10, ctx);
		}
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

	/** Vigor que a passiva do Renacocó devolve no fim da rodada em campo. */
	static int regeneracao(Combatente c) {
		return e(c, "renacoco") && c.vivo() && c.hp < c.hpMax ? c.curar((int) Math.ceil(c.hpMax * REGENERACAO)) : 0;
	}

	/** Vigor que o Selo da Cabana tira no fim da rodada. */
	static int perdaDoSelo(Combatente c) {
		if (!c.vivo() || !c.marcas.containsKey(SELO))
			return 0;
		final int perda = Math.min(c.hp, (int) Math.ceil(c.hpMax * SELO_PERDA));
		c.hp -= perda;
		return perda;
	}

	/** Conta uma rodada nas marcas, no escudo, no custo extra e no Crescendo. */
	static void contarRodada(Combatente c) {
		c.marcas.replaceAll((k, n) -> n - 1);
		c.marcas.values().removeIf(n -> n <= 0);
		if (c.escudoRodadas > 0 && --c.escudoRodadas == 0)
			c.escudo = 0;
		if (c.custoExtraRodadas > 0 && --c.custoExtraRodadas == 0)
			c.custoExtra = 0;
		if (c.crescendo > 0)
			c.crescendo--;
	}

	/** Saiu de campo: tudo isto se perde (o que vale uma vez por Rinha continua gasto). */
	static void sairDeCampo(Combatente c) {
		c.marcas.clear();
		c.escudo = c.escudoRodadas = c.custoExtra = c.custoExtraRodadas = 0;
		c.partitura = "";
		c.melodias.clear();
		c.crescendo = c.grandeFinale = c.ascensao = c.bastao = 0;
		c.usouEco = c.finaleNaAcao = false;
	}

	/** Linhas para a lista de efeitos ativos da tela. */
	static void efeitosAtivos(Combatente c, List<String> l) {
		if (c.escudo > 0)
			l.add("Escudo: " + c.escudo);
		if (c.custoExtra > 0)
			l.add("Próximo ataque: +" + c.custoExtra + " de fôlego");
		c.marcas.forEach((nome, n) -> l.add(nome + " · " + n + (n == 1 ? " rodada" : " rodadas")));
		if (!c.partitura.isEmpty())
			l.add("Partitura: " + texto(c.partitura));
		if (c.grandeFinale == 1)
			l.add("Grande Finale pronto: +40%");
		else if (c.crescendo > 0)
			l.add("Crescendo: próximo golpe mágico +30%");
		if (c.ascensao > 0)
			l.add("Ascensão do Nexo ×" + c.ascensao);
		if (c.bastao > 0)
			l.add("Bastão: +" + c.bastao * 5 + "% de dano físico");
	}
}
