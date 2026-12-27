package br.galetocraft.rinha;

import java.util.List;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * As passivas de #025 a #029 e a parte dos golpes exclusivos que mexe com elas: os fios do Karakanto, a hora do Alvorante, os
 * elos do Esporacus, as emendas do Kintsugema e o peso que o Garnaparte olha. Como {@link Especiais}, não depende do Minecraft:
 * a Rinha chama cada gancho na hora certa. Os textos que o jogador lê estão em ferramentas/revisao_golpes.py.
 */
final class Novatos {
	static final int FIOS = 3, ELOS = 3, EMENDAS_MAX = 5;

	/** Em que ponto do dia o Alvorante está: a Alvorada bate mais, o Eclipse apanha menos. */
	enum Hora {
		ALVORADA, ECLIPSE;

		Hora outra() {
			return this == ALVORADA ? ECLIPSE : ALVORADA;
		}

		/** O nome na língua de quem lê. */
		String nome(Lingua lingua) {
			return Textos.em(lingua, "motor.hora." + name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	private Novatos() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
	}

	private static @Nullable JsonObject regra(Golpe g, String chave) {
		final JsonObject r = Suportes.get().ataque(g.id());
		return r != null && r.has(chave) && r.get(chave).isJsonObject() ? r.getAsJsonObject(chave) : null;
	}

	// ------------------------------------------------------------------ entrar, sair e virar a rodada

	/** O Alvorante entra sempre na Alvorada. {@code noMeio}: entrou com a rodada em andamento, que por isso não conta. */
	static void aoEntrar(Combatente c, boolean noMeio, MotorSuporte.Contexto ctx) {
		if (!e(c, "alvorante"))
			return;
		c.hora = Hora.ALVORADA;
		c.horaNova = noMeio;
		contar(c, ctx);
	}

	static void sairDeCampo(Combatente c) {
		c.fios = c.horaParada = c.elos = c.emendas = 0;
		c.hora = null;
		c.horaNova = c.emendaDupla = false;
	}

	/** Alvorada e Eclipse: a cada rodada a hora vira, menos na rodada em que ele entrou e enquanto o Sol está parado. */
	static void virarRodada(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.hora == null || !c.vivo())
			return;
		if (c.horaNova)
			c.horaNova = false;
		else if (c.horaParada > 0)
			c.horaParada--;
		else {
			c.hora = c.hora.outra();
			contar(c, ctx);
		}
	}

	private static void contar(Combatente c, MotorSuporte.Contexto ctx) {
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva." + c.hora.name().toLowerCase(java.util.Locale.ROOT), ctx.nome(c)), c,
				c.hora == Hora.ALVORADA ? MotorSuporte.Visual.BUFF : MotorSuporte.Visual.PROTECAO));
	}

	// ------------------------------------------------------------------ no golpe

	/** Multiplicador das passivas num acerto. */
	static double fatorDano(Lingua lingua, Combatente atk, Combatente def, List<String> notas) {
		double f = 1;
		final int peso = e(atk, "garnaparte") ? contraOPeso(atk, def) : 0;
		if (peso > 0)
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), peso, notas);
		if (atk.hora == Hora.ALVORADA)
			f *= Passivas.doDono(atk, atk.hora.nome(lingua), 25, notas);
		if (livre(atk))
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), 25, notas);
		// quem leva
		if (def.hora == Hora.ECLIPSE)
			f *= Passivas.doDono(def, def.hora.nome(lingua), -25, notas);
		if (def.emendas > 0)
			f *= Passivas.doDono(def, def.especie.passiva(lingua), -10 * def.emendas, notas);
		return f;
	}

	/** Complexo de Imperador: +25% em espécies mais pesadas que a dele, +50% nas que pesam o dobro ou mais. */
	static int contraOPeso(Combatente atk, Combatente def) {
		final double meu = atk.especie.pesoKg(), dele = def.especie.pesoKg();
		return dele >= 2 * meu ? 50 : dele > meu ? 25 : 0;
	}

	/** Já partiu os três elos: bate mais e nada o prende. */
	static boolean livre(Combatente c) {
		return e(c, "esporacus") && c.elos >= ELOS;
	}

	/**
	 * Dano extra em % dos golpes que contam aliados (Avante, Meu Bando! e Espeto da Fuga) ou emendas (Maré de Ouro), decidido no
	 * começo da ação. {@code time}: o bando inteiro de quem bate, ele incluído.
	 */
	static int extra(Golpe g, Combatente atk, List<Combatente> time) {
		final JsonObject aliados = regra(g, "por_aliado"), emendas = regra(g, "gasta_emendas");
		int extra = 0;
		if (aliados != null) {
			final boolean dePe = "de_pe".equals(aliados.get("quais").getAsString());
			final int quantos = (int) time.stream().filter(c -> c != atk && c.vivo() == dePe).count();
			extra += Math.min(aliados.get("teto").getAsInt(), quantos * aliados.get("pct").getAsInt());
		}
		if (emendas != null)
			extra += Math.min(emendas.get("teto").getAsInt(), atk.emendas * emendas.get("pct").getAsInt());
		return extra;
	}

	/** Depois de uma ação que acertou (uma vez por ação, com o alvo de pé ou não). */
	static void aposAcertar(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (regra(g, "gasta_emendas") != null && atk.emendas > 0) {
			atk.emendas = 0;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.gastou_emendas", ctx.nome(atk)), atk, MotorSuporte.Visual.DEBUFF));
		}
		partirElo(atk, ctx);
		if (!e(atk, "karakanto") || !atk.vivo() || !def.vivo())
			return;
		final JsonObject r = Suportes.get().ataque(g.id());
		def.fios += r != null && r.has("fios") ? r.get("fios").getAsInt() : 1;
		atk.passivaAgiu = true;
		if (def.fios < FIOS) {
			ctx.nota(new MotorSuporte.Nota(ctx.t(def.fios == 1 ? "motor.passiva.fio" : "motor.passiva.fios", ctx.nome(def), def.fios), def,
					MotorSuporte.Visual.DEBUFF));
			return;
		}
		// o terceiro fio fecha a teia: o próximo golpe do adversário enrosca nela
		def.fios = 0;
		final JsonObject teia = new JsonObject();
		teia.addProperty("fisico", 50);
		teia.addProperty("magico", 50);
		teia.addProperty("devolve", 0.5);
		atk.protecoes.removeIf(p -> p.fonte.equals("fios_invisiveis"));
		atk.protecoes.add(new Protecao("fios_invisiveis", atk.especie.passiva(ctx.lingua()), teia));
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.teia", ctx.nome(def)), atk, MotorSuporte.Visual.PROTECAO));
	}

	/** Depois de um ataque com dano, se o alvo sobreviveu. */
	static void aposReceber(Combatente def, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		partirElo(def, ctx);
		if (!e(def, "kintsugema") || def.emendas >= EMENDAS_MAX)
			return;
		def.emendas = Math.min(EMENDAS_MAX, def.emendas + (def.emendaDupla ? 2 : 1));
		def.emendaDupla = false;
		def.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t(def.emendas == 1 ? "motor.passiva.emenda" : "motor.passiva.emendas", ctx.nome(def), def.emendas * 10, def.emendas),
				def, MotorSuporte.Visual.PROTECAO));
	}

	/** Elos Partidos: cada golpe que o Esporacus dá ou aguenta parte um; no terceiro, está livre (e se solta, se estava Preso). */
	private static void partirElo(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "esporacus") || !c.vivo() || c.elos >= ELOS)
			return;
		c.elos++;
		c.passivaAgiu = true;
		if (livre(c)) {
			c.preso = 0;
			c.presoNovo = false;
		}
		ctx.nota(new MotorSuporte.Nota(ctx.t(livre(c) ? "motor.passiva.livre" : "motor.passiva.elo", ctx.nome(c), ELOS - c.elos), c, MotorSuporte.Visual.BUFF));
	}

	// ------------------------------------------------------------------ tela

	static void efeitosAtivos(Lingua lingua, Combatente c, List<String> l) {
		final String passiva = c.especie.passiva(lingua);
		if (c.fios > 0)
			l.add(Textos.em(lingua, "motor.ativo.fios", c.fios, FIOS));
		if (c.hora != null) {
			final String hora = Textos.em(lingua, "motor.ativo." + c.hora.name().toLowerCase(java.util.Locale.ROOT));
			l.add(c.horaParada > 0 ? hora + " · " + Modificador.porRodadas(lingua, c.horaParada) : hora);
		}
		if (livre(c))
			l.add(Textos.em(lingua, "motor.ativo.livre"));
		else if (c.elos > 0)
			l.add(Textos.em(lingua, "motor.ativo.elos", passiva, c.elos, ELOS));
		if (c.emendas > 0)
			l.add(Textos.em(lingua, "motor.ativo.emendas", passiva, c.emendas, c.emendas * 10));
		if (c.emendaDupla)
			l.add(Textos.em(lingua, "motor.ativo.emenda_dupla"));
	}
}
