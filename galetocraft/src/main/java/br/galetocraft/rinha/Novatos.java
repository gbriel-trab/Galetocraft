package br.galetocraft.rinha;

import java.util.List;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * As passivas de #025 a #031 e a parte dos golpes exclusivos que mexe com elas: o peso que o Garnaparte olha, a laca do Karakanto, o
 * céu do Alvorante, os elos do Esporacus, as emendas do Kintsugema, a Geada do Cisnevão e a ilusão do Corvéu. Como {@link Especiais},
 * não depende do Minecraft: a Rinha chama cada gancho na hora certa. Os textos que o jogador lê estão em ferramentas/revisao_golpes.py.
 */
final class Novatos {
	static final int ELOS = 3, EMENDAS_MAX = 5;
	/** Laca Venenosa: a chance de envenenar quem bate e a Agilidade que o Envenenado perde com o Karakanto em campo. */
	static final double LACA_CHANCE = 0.25, LACA_VELOCIDADE = 0.25;
	/** Em %: o Eclipse Total, a Geada (nos dois sentidos) e o ataque que vem depois da ilusão. */
	private static final int ECLIPSE = 100, GEADA = 25, DEPOIS_DA_ILUSAO = 50;
	/** O fôlego que o Alvorante recupera quando o Sol e a Lua se encontram. */
	private static final int FOLEGO_DO_ECLIPSE = 40;

	private Novatos() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
	}

	private static @Nullable JsonObject regra(Golpe g, String chave) {
		final JsonObject r = Suportes.get().ataque(g.id());
		return r != null && r.has(chave) && r.get(chave).isJsonObject() ? r.getAsJsonObject(chave) : null;
	}

	// ------------------------------------------------------------------ entrar e sair

	/** O Alvorante entra sempre com a Lua no céu; o Corvéu, só na primeira vez na Rinha, com uma ilusão no lugar dele. */
	static void aoEntrar(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "alvorante") && c.vivo()) {
			c.lua = c.passivaAgiu = true;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.lua", ctx.nome(c)), c, MotorSuporte.Visual.BUFF));
		}
		if (!e(c, "corveu") || c.estreouIlusao || !c.vivo())
			return;
		c.estreouIlusao = c.passivaAgiu = true;
		criarIlusao(c, ctx);
	}

	static void sairDeCampo(Combatente c) {
		c.elos = c.emendas = c.eclipse = 0;
		c.emendaDupla = c.sol = c.lua = c.eclipseDuplo = c.ilusao = false;
	}

	// ------------------------------------------------------------------ a laca do Karakanto

	/** Está Envenenado com o Karakanto em campo do outro lado: perde Agilidade. */
	static boolean naLaca(Combatente c) {
		if (!"Envenenamento".equals(c.estado) || c.campo == null || c.campo.arena == null)
			return false;
		final Combatente outro = c.campo.arena.adversario(c);
		return outro != null && outro.vivo() && e(outro, "karakanto");
	}

	// ------------------------------------------------------------------ o céu do Alvorante

	/** Sol Parado: o Eclipse Total de agora, ou o próximo, vale por 2 ataques. */
	static void eclipseDuplo(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "alvorante")) {
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.sem_ceu", ctx.nome(c)), c, MotorSuporte.Visual.FALHA));
			return;
		}
		if (c.eclipse > 0)
			c.eclipse = 2;
		else
			c.eclipseDuplo = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.eclipse_duplo", ctx.nome(c)), c, MotorSuporte.Visual.BUFF));
	}

	/**
	 * Fim de um ataque do Alvorante, acerte ou não. O que veio do Eclipse gasta uma vez dele, menos se derrubou o adversário; fora do
	 * Eclipse, o físico que acerta acende o Sol e o mágico chama a Lua. O encontro dos dois devolve fôlego.
	 */
	static void fimDoAtaque(Golpe g, Combatente atk, Combatente def, boolean noEclipse, boolean acertou, MotorSuporte.Contexto ctx) {
		if (!e(atk, "alvorante"))
			return;
		if (noEclipse) {
			atk.passivaAgiu = true;
			if (!def.vivo()) {
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.eclipse_continua"), atk, MotorSuporte.Visual.BUFF));
				return;
			}
			if (--atk.eclipse > 0)
				return;
			atk.sol = atk.lua = false;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.ceu_limpo"), atk, MotorSuporte.Visual.DEBUFF));
			return;
		}
		if (!acertou || !atk.vivo())
			return;
		final boolean fisico = "fisico".equals(g.categoria());
		if (fisico ? atk.sol : atk.lua)
			return;
		if (fisico)
			atk.sol = true;
		else
			atk.lua = true;
		atk.passivaAgiu = true;
		if (atk.sol && atk.lua) {
			atk.eclipse = atk.eclipseDuplo ? 2 : 1;
			atk.eclipseDuplo = false;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.eclipse", ctx.nome(atk)), atk, MotorSuporte.Visual.BUFF));
			MotorSuporte.ganhar(atk, FOLEGO_DO_ECLIPSE, ctx);
		} else
			ctx.nota(new MotorSuporte.Nota(ctx.t(fisico ? "motor.passiva.sol" : "motor.passiva.lua", ctx.nome(atk)), atk, MotorSuporte.Visual.BUFF));
	}

	// ------------------------------------------------------------------ a ilusão do Corvéu

	/** Põe uma ilusão no lugar deste galeto: o próximo golpe acerta nela. Só existe uma por vez. */
	static void criarIlusao(Combatente c, MotorSuporte.Contexto ctx) {
		if (!c.ilusao && e(c, "corveu"))
			c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t(c.ilusao ? "motor.ilusao.ja_tem" : "motor.ilusao.criou", ctx.nome(c)), c,
				c.ilusao ? MotorSuporte.Visual.FALHA : MotorSuporte.Visual.PROTECAO));
		c.ilusao = true;
	}

	/** O golpe acertou na ilusão, que se desfaz. O Corvéu aproveita: o próximo ataque dele causa +50% de dano. */
	static void desfazerIlusao(Combatente c, MotorSuporte.Contexto ctx) {
		c.ilusao = false;
		if (!e(c, "corveu"))
			return;
		c.passivaAgiu = true;
		final Modificador m = new Modificador("ilusao_de_penas", c.especie.passiva(ctx.lingua()));
		m.dano = DEPOIS_DA_ILUSAO;
		m.ataques = 1;
		MotorSuporte.darMod(c, m, ctx);
	}

	// ------------------------------------------------------------------ no golpe

	/** Multiplicador das passivas num acerto. */
	static double fatorDano(Lingua lingua, Combatente atk, Combatente def, List<String> notas) {
		double f = 1;
		final int peso = e(atk, "garnaparte") ? contraOPeso(atk, def) : 0;
		if (peso > 0)
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), peso, notas);
		if (atk.eclipse > 0)
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), ECLIPSE, notas);
		if (livre(atk))
			f *= Passivas.doDono(atk, atk.especie.passiva(lingua), 25, notas);
		if (atk.marcas.containsKey(Especiais.GEADA))
			f *= Passivas.bonus(Especiais.marca(lingua, Especiais.GEADA), -GEADA, notas);
		// quem leva
		if (def.marcas.containsKey(Especiais.GEADA))
			f *= Passivas.bonus(Especiais.marca(lingua, Especiais.GEADA), GEADA, notas);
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
		// Zero Absoluto (Cisnevão): todo golpe mágico deixa Geada; quem já está com ela só tem o prazo renovado
		if (e(atk, "cisnevao") && "magico".equals(g.categoria()) && def.vivo()) {
			atk.passivaAgiu = true;
			Especiais.gear(def, ctx);
		}
	}

	/** Depois de um ataque com dano, se o alvo sobreviveu. */
	static void aposReceber(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		partirElo(def, ctx);
		// Laca Venenosa: a pancada pode sair envenenada
		if (e(def, "karakanto") && "fisico".equals(g.categoria()) && atk.vivo() && atk.estado == null && ctx.sorteio() < LACA_CHANCE)
			def.passivaAgiu |= ctx.darEstado(atk, "Envenenamento");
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
		if (c.eclipse > 0)
			l.add(passiva + " · " + Textos.em(lingua, c.eclipse == 1 ? "motor.dura.ataque" : "motor.dura.ataques", c.eclipse));
		else if (c.sol || c.lua)
			l.add(Textos.em(lingua, c.sol ? "motor.ativo.sol" : "motor.ativo.lua"));
		if (c.eclipseDuplo)
			l.add(Textos.em(lingua, "motor.ativo.eclipse_duplo"));
		if (c.ilusao)
			l.add(Textos.em(lingua, "motor.ativo.ilusao"));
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
