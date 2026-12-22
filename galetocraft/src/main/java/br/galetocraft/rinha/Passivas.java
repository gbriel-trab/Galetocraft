package br.galetocraft.rinha;

import java.util.List;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;

/**
 * As passivas oficiais de #006 a #018 (banco vigente, {@code passiva_json}), com os números de lá. As de #001 a #005 ficam
 * na {@link Rinha}; as de #019 a #024, em {@link Especiais}.
 */
final class Passivas {
	/** Marca do Morcegalo: sem esquiva e +19% de dano recebido, por 3 ações da equipe dele. */
	static final String PRESA = "Presa Localizada";
	static final double PRESA_DANO = 0.19;
	private static final double BLOQUEIO_CHANCE = 0.2, BLOQUEIO_REDUCAO = 0.3;
	private static final double ESPINHO = 0.05, ESPINHEIRO = 0.06;
	private static final int PULSOS_MAX = 2;

	private Passivas() {}

	private static boolean e(Combatente c, String id) {
		return id.equals(c.id());
	}

	private static boolean elemento(Golpe g, Elemento a, Elemento b) {
		return g.elemento() == a || g.elemento() == b;
	}

	private static boolean magico(Golpe g) {
		return "magico".equals(g.categoria());
	}

	static boolean marcado(Combatente c) {
		return c.marcas.containsKey(PRESA);
	}

	// ------------------------------------------------------------------ entrar e sair

	/** Sonar Predatório e a carga inicial da Indução Incandescente. {@code porTroca}: entrou no meio da rodada. */
	static void aoEntrar(Combatente c, boolean porTroca, MotorSuporte.Contexto ctx) {
		final boolean primeira = !c.jaEntrou;
		c.jaEntrou = true;
		if (e(c, "faiscoco") && primeira)
			c.cargaTermo = true;
		if (e(c, "morcegalo")) {
			final Combatente alvo = ctx.adversario(c);
			if (alvo != null && alvo.vivo()) {
				alvo.marcas.put(PRESA, porTroca ? 4 : 3); // a rodada da troca já gastou a ação da equipe
				ctx.nota(new MotorSuporte.Nota("Sonar Predatório: " + ctx.nome(alvo) + " é a Presa Localizada! Não esquiva e recebe +19% de dano.",
						alvo, MotorSuporte.Visual.DEBUFF));
			}
		}
	}

	static void sairDeCampo(Combatente c) {
		c.reservaCura = 0;
		c.pulsos = 0;
		c.cargaTermo = false;
	}

	/** Código Luminescente (Vagaló): quem entra por troca voluntária leva os sinais de quem saiu. */
	static void sinalizar(int pulsos, Combatente entra, MotorSuporte.Contexto ctx) {
		if (pulsos <= 0)
			return;
		final Modificador m = new Modificador("codigo_luminescente", "Código Luminescente", 2);
		m.pct.put(Atributo.VELOCIDADE, pulsos * 10);
		entra.aplicarMod(m);
		ctx.nota(new MotorSuporte.Nota(MotorSuporte.descrever(ctx.nome(entra), m), entra, MotorSuporte.Visual.BUFF));
		if (pulsos >= PULSOS_MAX) {
			final JsonObject p = new JsonObject();
			p.addProperty("gatilho", "qualquer");
			p.addProperty("fisico", 20);
			p.addProperty("magico", 20);
			p.addProperty("consumo", "acerto");
			p.addProperty("expira_acoes", 2);
			final Protecao prot = new Protecao("codigo_luminescente", "Código Luminescente", p);
			prot.recemCriado = false;
			entra.protecoes.add(prot);
			ctx.nota(new MotorSuporte.Nota(prot.anuncio(ctx.nome(entra)), entra, MotorSuporte.Visual.PROTECAO));
		}
	}

	// ------------------------------------------------------------------ na ação

	/** Memória das Brânquias (Axococó): no começo da ação, cura com o dano que guardou (até 8% do Vigor; 10% na Chuva). */
	static void inicioDaAcao(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.reservaCura <= 0)
			return;
		final int teto = (int) Math.ceil(c.hpMax * (ctx.campo().ativo("chuva") ? 0.1 : 0.08));
		final int cura = c.curar(Math.min(c.reservaCura, teto));
		c.reservaCura = 0;
		if (cura > 0)
			ctx.nota(new MotorSuporte.Nota("Memória das Brânquias: " + ctx.nome(c) + " recuperou " + cura + " de " + Nomes.VIGOR + "!", c,
					MotorSuporte.Visual.CURA));
	}

	/** Fim de uma ação executada: os pulsos do Vagaló e o fôlego do Libelocó. */
	static void fimDaAcao(Golpe g, Combatente c, MotorSuporte.Contexto ctx) {
		if (!c.vivo())
			return;
		if (e(c, "vagalo") && c.pulsos < PULSOS_MAX)
			c.pulsos++;
		// Voo de Remanso: suporte que custa 25 ou mais devolve 8
		if (e(c, "libeloco") && !Rinha.ofensivo(g) && !Combatente.concentracao(g) && g.energia() != null && g.energia() >= 25)
			MotorSuporte.ganhar(c, 8, ctx);
	}

	/** Multiplicador das passivas num acerto; gasta a Carga Termoelétrica do Faíscocó no primeiro. */
	static double fatorDano(Golpe g, Combatente atk, Combatente def, int acerto, List<String> notas) {
		double f = 1;
		if (e(atk, "quartzalo") && magico(g) && elemento(g, Elemento.TERRA, Elemento.ELETRICO)) {
			f *= 1.08;
			notas.add("Quartzo +8%");
		}
		if (e(atk, "cocorvolt") && "Paralisia".equals(def.estado)) {
			f *= 1.3;
			notas.add("Senhor da Tempestade +30%");
		}
		if (atk.cargaTermo && acerto == 0 && termo(g)) {
			f *= 1.3;
			atk.cargaTermo = false;
			atk.ganharEnergia(10);
			notas.add("Carga Termoelétrica +30%");
		}
		if (marcado(def)) {
			f *= 1 + PRESA_DANO;
			notas.add("Presa Localizada +19%");
		}
		return f;
	}

	private static boolean termo(Golpe g) {
		return magico(g) && elemento(g, Elemento.FOGO, Elemento.ELETRICO);
	}

	/** Carapaça Reativa (Taturico): uma tentativa por rodada, 20% de chance de bloquear 30% de um ataque físico. */
	static double bloqueio(Combatente def, boolean fisico, Protecao protecao, MotorSuporte.Contexto ctx) {
		if (!fisico || !e(def, "taturico") || def.tentouBloqueio || protecao != null && "guarda_do_tatu".equals(protecao.fonte))
			return 0;
		def.tentouBloqueio = true;
		return ctx.sorteio() < BLOQUEIO_CHANCE ? BLOQUEIO_REDUCAO : 0;
	}

	/** Pinças de Sedimento (Carangocó): 40% de chance de −10% de Defesa Física até o alvo sair de campo. Devolve true se pegou. */
	static boolean pincas(Golpe g, Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (!e(atk, "carangoco") || !"fisico".equals(g.categoria()) || !def.vivo()
				|| def.mods.stream().anyMatch(m -> m.fonte.equals("pincas_de_sedimento")) || ctx.sorteio() >= 0.4)
			return false;
		final Modificador m = new Modificador("pincas_de_sedimento", "Pinças de Sedimento", 0);
		m.pct.put(Atributo.DEFESA_FISICA, -10);
		if (!def.aplicarMod(m))
			return false;
		ctx.nota(new MotorSuporte.Nota("Pinças de Sedimento! " + MotorSuporte.descrever(ctx.nome(def), m), def, MotorSuporte.Visual.DEBUFF));
		return true;
	}

	/** Vale mesmo se o ataque errou: o Faíscocó recarrega se começou a ação sem carga. */
	static void fimDoAtaque(Golpe g, Combatente atk, boolean comecouSemCarga, MotorSuporte.Contexto ctx) {
		if (e(atk, "faiscoco") && atk.vivo() && comecouSemCarga && termo(g))
			carregar(atk, ctx);
	}

	private static void carregar(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.cargaTermo)
			return;
		c.cargaTermo = true;
		ctx.nota(new MotorSuporte.Nota("Indução Incandescente: " + ctx.nome(c) + " ganhou uma Carga Termoelétrica!", c, MotorSuporte.Visual.BUFF));
	}

	/**
	 * Depois de um ataque com dano: o que a passiva de quem bateu faz ({@code acertos} com dano, {@code estadoAntes} = o
	 * estado do alvo no começo da ação).
	 */
	static void aposAtacar(Golpe g, Combatente atk, Combatente def, int acertos, String estadoAntes, MotorSuporte.Contexto ctx) {
		// Senhor da Tempestade: os dois golpes elétricos acertaram o mesmo alvo
		if (e(atk, "cocorvolt") && g.elemento() == Elemento.ELETRICO && acertos >= 2 && def.vivo() && def.estado == null)
			ctx.darEstado(def, "Paralisia");
		// Escamas de Brasa: Fogo mágico em envenenado, ou Planta mágica em chamuscado
		if (e(atk, "mariposoco") && atk.vivo() && magico(g) && ("Envenenamento".equals(estadoAntes) && g.elemento() == Elemento.FOGO
				|| "Queimadura".equals(estadoAntes) && g.elemento() == Elemento.PLANTA))
			MotorSuporte.ganhar(atk, 12, ctx);
	}

	/** Depois de um ataque com dano, se o alvo sobreviveu: o que a passiva de quem levou faz. O atacante pode cair nos espinhos. */
	static void aposReceber(Golpe g, Combatente atk, Combatente def, int acertos, int dano, MotorSuporte.Contexto ctx) {
		if (!def.vivo() || acertos <= 0)
			return;
		if (e(def, "axococo"))
			def.reservaCura += (int) Math.ceil(dano * (ctx.campo().ativo("chuva") ? 0.35 : 0.25));
		if (e(def, "faiscoco"))
			carregar(def, ctx);
		// Barragem Reforçada: depois de um ataque mágico, +17% de Defesa Mágica por 2 ações próprias (não renova enquanto dura)
		if (e(def, "castoroco") && magico(g) && def.mods.stream().noneMatch(m -> m.fonte.equals("barragem_reforcada"))) {
			final Modificador m = new Modificador("barragem_reforcada", "Barragem Reforçada", 2);
			m.pct.put(Atributo.DEFESA_MAGICA, 17);
			def.aplicarMod(m);
			ctx.nota(new MotorSuporte.Nota("Barragem Reforçada! " + MotorSuporte.descrever(ctx.nome(def), m), def, MotorSuporte.Visual.BUFF));
		}
		// Pele de Brasa: cada acerto tem 20% de chance de chamuscar quem bateu
		if (e(def, "salambrasa"))
			for (int i = 0; i < acertos && atk.vivo() && atk.estado == null; i++)
				if (ctx.sorteio() < 0.2)
					ctx.darEstado(atk, "Queimadura");
		// Espinheiro Territorial: cada acerto físico fere quem bateu e deixa mais espinhos para quem entrar por troca
		if (e(def, "espinhoco") && "fisico".equals(g.categoria())) {
			final int perda = Math.min(atk.hp, acertos * (int) Math.ceil(atk.hpMax * ESPINHO));
			if (perda > 0) {
				atk.hp -= perda;
				ctx.nota(new MotorSuporte.Nota("Espinheiro Territorial: " + ctx.nome(atk) + " se espetou e perdeu " + perda + " de " + Nomes.VIGOR + "!",
						atk, MotorSuporte.Visual.ARMADILHA));
			}
			ctx.acumularArmadilha(def, "espinheiro_territorial", "Espinheiro Territorial", ESPINHEIRO * acertos);
		}
	}

	// ------------------------------------------------------------------ rodada e tela

	static void contarRodada(Combatente c) {
		c.tentouBloqueio = false;
	}

	static void efeitosAtivos(Combatente c, List<String> l) {
		if (c.cargaTermo)
			l.add("Carga Termoelétrica: próximo golpe mágico +30%");
		if (c.pulsos > 0)
			l.add("Código Luminescente: " + c.pulsos + (c.pulsos == 1 ? " pulso" : " pulsos"));
		if (c.reservaCura > 0)
			l.add("Memória das Brânquias: cura na próxima ação");
	}
}
