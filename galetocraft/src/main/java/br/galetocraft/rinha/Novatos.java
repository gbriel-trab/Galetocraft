package br.galetocraft.rinha;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import com.google.gson.JsonObject;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * As passivas de #025 a #032 e do #041, e a parte dos golpes exclusivos que mexe com elas: o peso que o Garnaparte olha, a laca do
 * Karakanto, o céu do Alvorante, os elos do Esporacus, as emendas do Kintsugema, a Geada do Cisnevão, a ilusão do Corvéu, a Adaptação do
 * Alectarion e a asa do Vésperon. Como {@link Especiais}, não depende do Minecraft: a Rinha chama cada gancho na hora certa. Os textos que o jogador lê estão em ferramentas/revisao_golpes.py.
 */
final class Novatos {
	static final int ELOS = 3, EMENDAS_MAX = 5;
	/** Adaptação: quantas vezes por elemento, e quanto cada uma tira do dano, em %. */
	static final int ADAPTACOES = 2, ADAPTACAO = 25;
	/** Laca Venenosa: a chance de envenenar quem bate e a Agilidade que o Envenenado perde com o Karakanto em campo. */
	static final double LACA_CHANCE = 0.25, LACA_VELOCIDADE = 0.25;
	/** Em %: o Eclipse Total, a Geada (nos dois sentidos) e o ataque que vem depois da ilusão. */
	private static final int ECLIPSE = 100, GEADA = 25, DEPOIS_DA_ILUSAO = 50;
	/** Asa Caída: a parte do que a espada tirou que a asa acordada tira de novo. */
	static final double ASA = 0.5;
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

	/** O Alvorante entra sempre com a Lua no céu; o Corvéu, só na primeira vez na Rinha, com uma ilusão no lugar dele; o Vésperon ferido, com a asa acordada. */
	static void aoEntrar(Combatente c, MotorSuporte.Contexto ctx) {
		olharAsa(c, ctx);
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
		c.emendaDupla = c.sol = c.lua = c.eclipseDuplo = c.ilusao = c.sofreuEstado = c.asa = false;
		c.adaptado.clear();
		c.estadosVencidos.clear();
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

	// ------------------------------------------------------------------ a asa do Vésperon

	/** Abaixo da metade do Vigor a escuridão toma a asa. A Rinha pergunta toda vez que ele pode ter se ferido. */
	static void olharAsa(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "vesperon") && !c.asa && c.vivo() && 2 * c.hp < c.hpMax)
			acordarAsa(c, ctx);
	}

	private static void acordarAsa(Combatente c, MotorSuporte.Contexto ctx) {
		c.asa = c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.asa", ctx.nome(c)), c, MotorSuporte.Visual.BUFF));
	}

	/** Uivo da Véspera: a asa acorda na hora, mesmo sem ele estar ferido. */
	static void uivar(Combatente c, MotorSuporte.Contexto ctx) {
		if (e(c, "vesperon") && !c.asa)
			acordarAsa(c, ctx);
		else
			ctx.nota(new MotorSuporte.Nota(ctx.t(c.asa ? "motor.asa_ja_acordada" : "motor.sem_asa", ctx.nome(c)), c, MotorSuporte.Visual.FALHA));
	}

	/** O golpe que o derrubaria com a asa dormindo o deixa de joelhos: uma vez por Rinha. */
	static boolean ajoelha(Combatente c) {
		return e(c, "vesperon") && !c.asa && !c.ajoelhou;
	}

	// ------------------------------------------------------------------ a Adaptação do Alectarion

	/** O elemento que a coroa aprende neste golpe; null se ele é Neutro ou não tem elemento. */
	private static @Nullable Elemento ensina(Golpe g) {
		return g.elemento() == Elemento.NEUTRO ? null : g.elemento();
	}

	/** Quantas vezes ele já se adaptou ao elemento deste golpe. */
	private static int adaptacoes(Combatente c, Golpe g) {
		final Elemento e = ensina(g);
		return e == null ? 0 : c.adaptado.getOrDefault(e, 0);
	}

	/** Quanto do dano deste golpe ainda chega em quem se adapta. */
	static double chega(Golpe g, Combatente def) {
		return 1 - ADAPTACAO * adaptacoes(def, g) / 100.0;
	}

	private static void adaptar(Combatente c, Elemento e, MotorSuporte.Contexto ctx) {
		final int vezes = c.adaptado.merge(e, 1, Integer::sum);
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.adaptou", ctx.nome(c), e.nome(ctx.lingua()), ADAPTACAO * vezes), c, MotorSuporte.Visual.PROTECAO));
	}

	/** Os elementos do adversário a que ele ainda pode se adaptar. */
	private static List<Elemento> porAprender(Combatente c, @Nullable Combatente outro) {
		return !e(c, "alectarion") || outro == null ? List.of()
				: outro.especie.elementos().stream().filter(e -> e != Elemento.NEUTRO && c.adaptado.getOrDefault(e, 0) < ADAPTACOES).toList();
	}

	static boolean podeAdaptar(Combatente c, @Nullable Combatente outro) {
		return !porAprender(c, outro).isEmpty();
	}

	/** Já se adaptou a algum elemento deste adversário. */
	static boolean adaptadoA(Combatente c, Combatente outro) {
		return outro.especie.elementos().stream().anyMatch(c.adaptado::containsKey);
	}

	/** Véu de Penas: uma adaptação a cada elemento do adversário, sem apanhar. */
	static void veuDePenas(Combatente c, @Nullable Combatente outro, MotorSuporte.Contexto ctx) {
		final List<Elemento> novos = porAprender(c, outro);
		if (novos.isEmpty())
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.nada_a_aprender", ctx.nome(c)), c, MotorSuporte.Visual.FALHA));
		novos.forEach(e -> adaptar(c, e, ctx));
	}

	/** O golpe como sai agora: a Oitava Volta troca Terra pelo elemento já aprendido que machuca mais o adversário. */
	static Golpe comoSai(Golpe g, Combatente atk, @Nullable Combatente def) {
		final JsonObject r = Suportes.get().ataque(g.id());
		if (r == null || !r.has("melhor_elemento") || def == null || atk.adaptado.isEmpty())
			return g;
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Elemento melhor = atk.adaptado.keySet().stream().max(Comparator.comparingDouble(e -> Regras.multiplicadorElemental(d, e, def.especie))).orElseThrow();
		return Regras.multiplicadorElemental(d, melhor, def.especie) > Regras.multiplicadorElemental(d, g.elemento(), def.especie) ? g.comElemento(melhor) : g;
	}

	/** O estado negativo já fez o que faz nele uma vez: no fim desta rodada ele se livra. */
	static void sofreuEstado(Combatente c) {
		c.sofreuEstado |= e(c, "alectarion");
	}

	/** O estado passou, de um jeito ou de outro: daqui em diante aquele não pega mais. */
	static void venceuEstado(Combatente c) {
		if (e(c, "alectarion") && c.estado != null)
			c.estadosVencidos.add(c.estado);
		c.sofreuEstado = false;
	}

	static boolean imune(Combatente c, String estado) {
		return c.estadosVencidos.contains(estado);
	}

	/** Um estado que ele já venceu tentou pegar de novo. */
	static boolean barrouEstado(Combatente c, String estado, MotorSuporte.Contexto ctx) {
		if (!imune(c, estado))
			return false;
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.estado_vencido", ctx.nome(c), Nomes.estado(ctx.lingua(), estado)), c, MotorSuporte.Visual.PROTECAO));
		return true;
	}

	/** Fim da rodada: o estado que ele já sofreu passa. */
	static void fimDaRodada(Combatente c, MotorSuporte.Contexto ctx) {
		if (!c.sofreuEstado || c.estado == null || !c.vivo())
			return;
		final String qual = c.estado;
		c.limparEstado();
		avisarVencido(c, qual, ctx);
	}

	static void avisarVencido(Combatente c, String estado, MotorSuporte.Contexto ctx) {
		if (!imune(c, estado))
			return;
		c.passivaAgiu = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.venceu_estado", ctx.nome(c), Nomes.estado(ctx.lingua(), estado)), c, MotorSuporte.Visual.CURA));
	}

	/** As pedras acesas da coroa: dois bits por elemento, na ordem de {@link Elemento}. */
	static int coroa(Combatente c) {
		return c.adaptado.entrySet().stream().mapToInt(a -> a.getValue() << 2 * a.getKey().ordinal()).sum();
	}

	// ------------------------------------------------------------------ no golpe

	/** Multiplicador das passivas num acerto. */
	static double fatorDano(Lingua lingua, Golpe g, Combatente atk, Combatente def, List<String> notas) {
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
		if (adaptacoes(def, g) > 0)
			f *= Passivas.doDono(def, def.especie.passiva(lingua), -ADAPTACAO * adaptacoes(def, g), notas);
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
		// Adaptação: a coroa aprende o elemento da pancada, que entrou antes da redução
		if (e(def, "alectarion") && ensina(g) != null && adaptacoes(def, g) < ADAPTACOES)
			adaptar(def, ensina(g), ctx);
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
		if (c.asa)
			l.add(Textos.em(lingua, "motor.ativo.asa"));
		else if (c.ajoelhou)
			l.add(Textos.em(lingua, "motor.ativo.ja_ajoelhou"));
		if (livre(c))
			l.add(Textos.em(lingua, "motor.ativo.livre"));
		else if (c.elos > 0)
			l.add(Textos.em(lingua, "motor.ativo.elos", passiva, c.elos, ELOS));
		if (c.emendas > 0)
			l.add(Textos.em(lingua, "motor.ativo.emendas", passiva, c.emendas, c.emendas * 10));
		if (c.emendaDupla)
			l.add(Textos.em(lingua, "motor.ativo.emenda_dupla"));
		c.adaptado.forEach((e, vezes) -> l.add(Textos.em(lingua, "motor.ativo.adaptado", e.nome(lingua), ADAPTACAO * vezes)));
		if (!c.estadosVencidos.isEmpty())
			l.add(Textos.em(lingua, "motor.ativo.estados_vencidos", c.estadosVencidos.stream().map(e -> Nomes.estado(lingua, e)).collect(Collectors.joining(", "))));
	}
}
