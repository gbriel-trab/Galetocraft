package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;

/**
 * As passivas de #001 a #018 que mexem no golpe, na entrada ou no fim da ação. As de #019 a #024 ficam em
 * {@link Especiais}; o renascimento do Pirococó, na {@link Rinha}. Números da revisão de 22/12/2026
 * (ferramentas/revisao_golpes.py, onde também está o texto que o jogador lê).
 */
final class Passivas {
	/** Marca do Morcegalo: sem esquiva e +25% de dano recebido, por 3 rodadas, para o bando inteiro dele. */
	static final String PRESA = "Presa Localizada";
	static final double PRESA_DANO = 0.25;
	private static final int PRESA_RODADAS = 3;
	private static final double ESPINHO_EM_QUEM_BATE = 0.10, ESPINHO_NA_TROCA = 0.05, ESPINHOS_MAX = 0.25;
	private static final int LUZES_MAX = 3;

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

	/** Dançarino dos Ventos (Cocórion): +25% de esquiva. */
	static int esquiva(Combatente c) {
		return e(c, "cocorion") ? 25 : 0;
	}

	/** Voo de Remanso (Libelocó): suporte pela metade do fôlego. */
	static int custoSuporte(Combatente c, int custo) {
		return e(c, "libeloco") ? (custo + 1) / 2 : custo;
	}

	// ------------------------------------------------------------------ entrar e sair

	/** Sonar Predatório, a primeira luz do Vagaló e a carga inicial da Indução Incandescente. {@code noMeio}: entrou com a rodada em andamento. */
	static void aoEntrar(Combatente c, boolean noMeio, MotorSuporte.Contexto ctx) {
		final boolean primeira = !c.jaEntrou;
		c.jaEntrou = true;
		if (e(c, "faiscoco") && primeira)
			c.cargaTermo = true;
		if (e(c, "vagalo"))
			c.luzes = 1;
		if (e(c, "morcegalo")) {
			final Combatente alvo = ctx.adversario(c);
			if (alvo != null && alvo.vivo()) {
				alvo.marcas.put(PRESA, noMeio ? PRESA_RODADAS + 1 : PRESA_RODADAS); // a rodada em andamento não conta
				ctx.nota(new MotorSuporte.Nota("Sonar Predatório: " + ctx.nome(alvo) + " é a Presa Localizada! Não esquiva e recebe +25% de dano.",
						alvo, MotorSuporte.Visual.DEBUFF));
			}
		}
	}

	static void sairDeCampo(Combatente c) {
		c.reservaCura = c.luzes = 0;
		c.cargaTermo = false;
	}

	/** Código Luminescente (Vagaló): quem entra na troca leva as luzes de quem saiu, por 2 ataques. */
	static void sinalizar(int luzes, Combatente entra, MotorSuporte.Contexto ctx) {
		if (luzes <= 0 || !entra.vivo())
			return;
		final Modificador m = new Modificador("codigo_luminescente", "Código Luminescente");
		m.dano = luzes * 25;
		m.ataques = 2;
		MotorSuporte.darMod(entra, m, ctx);
	}

	// ------------------------------------------------------------------ na ação

	/** Memória das Brânquias (Axococó): no começo da ação, recupera a parte guardada do dano que levou. */
	static void inicioDaAcao(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.reservaCura <= 0)
			return;
		final int cura = c.curar(c.reservaCura);
		c.reservaCura = 0;
		if (cura > 0)
			ctx.nota(new MotorSuporte.Nota("Memória das Brânquias: " + ctx.nome(c) + " recuperou " + cura + " de " + Nomes.VIGOR + "!", c,
					MotorSuporte.Visual.CURA));
	}

	/** Fim de uma ação executada, ainda em campo: o Vagaló acende mais uma luz. */
	static void fimDaAcao(Combatente c, MotorSuporte.Contexto ctx) {
		if (!e(c, "vagalo") || !c.vivo() || !ctx.emCampo(c) || c.luzes >= LUZES_MAX)
			return;
		c.luzes++;
		ctx.nota(new MotorSuporte.Nota(ctx.nome(c) + " acendeu a " + c.luzes + "ª luz: +" + c.luzes * 25 + "% de dano!", c,
				MotorSuporte.Visual.BUFF));
	}

	/** Multiplicador das passivas num acerto; gasta a Carga Termoelétrica do Faíscocó e o passo do Cocórion no primeiro. */
	static double fatorDano(Golpe g, Combatente atk, Combatente def, int acerto, List<String> notas) {
		final boolean magico = magico(g);
		double f = 1;
		if (e(atk, "quartzalo") && magico && elemento(g, Elemento.TERRA, Elemento.ELETRICO))
			f *= bonus("Quartzo", 25, notas);
		if (e(atk, "cocorvolt") && "Paralisia".equals(def.estado))
			f *= bonus("Senhor da Tempestade", 25, notas);
		if (e(atk, "mariposoco") && magico && ("Queimadura".equals(def.estado) || "Envenenamento".equals(def.estado)))
			f *= bonus("Escamas de Brasa", 50, notas);
		if (atk.luzes > 0)
			f *= bonus("Luzes", atk.luzes * 25, notas);
		if (atk.cargaTermo && acerto == 0 && termo(g)) {
			f *= bonus("Carga Termoelétrica", 50, notas);
			atk.cargaTermo = false;
			atk.ganharEnergia(10);
		}
		if (atk.bonusDanca && acerto == 0) {
			f *= bonus("Dançarino dos Ventos", 50, notas);
			atk.bonusDanca = false;
		}
		if (marcado(def))
			f *= bonus(PRESA, 25, notas);
		// quem leva
		if (e(def, "cocorrego"))
			f *= bonus("Maré de Refluxo", -10, notas);
		if (e(def, "taturico") && !magico)
			f *= bonus("Carapaça Reativa", -25, notas);
		if (e(def, "castoroco") && g.categoria().equals(def.ultimoTipoRecebido))
			f *= bonus("Barragem Reforçada", -25, notas);
		return f;
	}

	static double bonus(String nome, int pct, List<String> notas) {
		notas.add(nome + (pct > 0 ? " +" : " −") + Math.abs(pct) + "%");
		return 1 + pct / 100.0;
	}

	private static boolean termo(Golpe g) {
		return magico(g) && elemento(g, Elemento.FOGO, Elemento.ELETRICO);
	}

	/** Pinças de Sedimento (Carangocó): cada ataque físico que acerta deixa +10% de dano físico recebido, até +50%. */
	private static void pincas(Combatente def, MotorSuporte.Contexto ctx) {
		final int antes = def.mods.stream().filter(m -> m.fonte.equals("pincas_de_sedimento")).mapToInt(m -> m.recebido).findFirst().orElse(0);
		if (antes >= 50)
			return;
		final Modificador m = new Modificador("pincas_de_sedimento", "Pinças de Sedimento");
		m.recebido = antes + 10;
		m.recebidoCategoria = "fisico";
		MotorSuporte.darMod(def, m, ctx);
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

	/** Depois de um ataque com dano: o que a passiva de quem bateu faz ({@code acertos} com dano). */
	static void aposAtacar(Golpe g, Combatente atk, Combatente def, int acertos, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		// Senhor da Tempestade: os dois golpes elétricos acertaram o mesmo alvo
		if (e(atk, "cocorvolt") && g.elemento() == Elemento.ELETRICO && acertos >= 2 && def.estado == null)
			ctx.darEstado(def, "Paralisia");
		if (e(atk, "carangoco") && !magico(g))
			pincas(def, ctx);
	}

	/** Depois de um ataque com dano, se o alvo sobreviveu: o que a passiva de quem levou faz. O atacante pode cair nos espinhos. */
	static void aposReceber(Golpe g, Combatente atk, Combatente def, int dano, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		def.ultimoTipoRecebido = g.categoria();
		if (e(def, "axococo"))
			def.reservaCura += (int) Math.ceil(dano * (ctx.campo().ativo("chuva") ? 0.5 : 0.25));
		if (e(def, "faiscoco"))
			carregar(def, ctx);
		// Maré de Refluxo: aguentou o golpe, recupera fôlego
		if (e(def, "cocorrego"))
			MotorSuporte.ganhar(def, 10, ctx);
		// Pele de Brasa: 25% de chance de chamuscar quem bateu
		if (e(def, "salambrasa") && atk.vivo() && atk.estado == null && ctx.sorteio() < 0.25)
			ctx.darEstado(atk, "Queimadura");
		// Espinheiro Territorial: golpe físico fere quem bateu e deixa mais um espinho para quem entrar por troca
		if (e(def, "espinhoco") && !magico(g)) {
			final int perda = Math.min(atk.hp, (int) Math.ceil(atk.hpMax * ESPINHO_EM_QUEM_BATE - 1e-9));
			if (perda > 0) {
				atk.hp -= perda;
				ctx.nota(new MotorSuporte.Nota("Espinheiro Territorial: " + ctx.nome(atk) + " se espetou e perdeu " + perda + " de " + Nomes.VIGOR + "!",
						atk, MotorSuporte.Visual.ARMADILHA));
			}
			ctx.acumularArmadilha(def, "espinheiro_territorial", "Espinheiro Territorial", ESPINHO_NA_TROCA, ESPINHOS_MAX);
		}
	}

	// ------------------------------------------------------------------ tela

	static void efeitosAtivos(Combatente c, List<String> l) {
		if (c.cargaTermo)
			l.add("Carga Termoelétrica: próximo golpe mágico de Fogo ou Elétrico +50%");
		if (c.luzes > 0)
			l.add("Código Luminescente: " + c.luzes + (c.luzes == 1 ? " luz" : " luzes") + " (+" + c.luzes * 25 + "% de dano)");
		if (c.reservaCura > 0)
			l.add("Memória das Brânquias: recupera " + c.reservaCura + " na próxima ação");
		if (c.bonusDanca)
			l.add("Dançarino dos Ventos: próximo ataque +50%");
		if (e(c, "castoroco") && c.ultimoTipoRecebido != null)
			l.add("Barragem Reforçada: −25% de dano " + ("fisico".equals(c.ultimoTipoRecebido) ? "físico" : "mágico"));
	}
}
