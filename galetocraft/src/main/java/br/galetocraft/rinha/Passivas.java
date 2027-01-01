package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * As oito passivas simples, divididas entre os Caipiras, os Raçudos e as primeiras formas (uma ideia e uma frase cada), e as passivas só
 * deles de #001 a #006. As de #019 a #024 ficam em {@link Especiais}; as de #026 a #032, em {@link Novatos}; o renascimento do Pirococó,
 * na {@link Rinha}. Quem tem qual está em ferramentas/revisao_golpes.py, com o texto que o jogador lê; os números vieram do torneio de
 * todos contra todos (BALANCEAMENTO.md).
 */
final class Passivas {
	/** As divididas. As dos Campeões, Encantados e Lendas têm o id da própria espécie. */
	static final String CASCA_GROSSA = "casca_grossa", ESPINHOS = "espinhos", SANGUE_QUENTE = "sangue_quente", PEQUENO_VALENTE = "pequeno_valente",
			OPORTUNISTA = "oportunista", BICADA_DUPLA = "bicada_dupla", CURA_LIGEIRA = "cura_ligeira", OSSO_DURO = "osso_duro";

	/** Em %: o que a casca segura, o que os espinhos tiram de quem bate e o que a cura ligeira devolve por rodada. */
	private static final int CASCA = 50, ESPINHO = 10, CURA = 5;
	/** Em %: o dano a mais de quem está ferido, de quem encara um mais pesado e de quem pega o outro já ferido. */
	private static final int SANGUE = 50, TOPETE = 25, OPORTUNO = 50;
	/** Em %: a chance de a Bicada Dupla bater de novo, com metade do dano. */
	private static final int BIS = 50;

	/** Maré de Refluxo (Cocórrego): quanto do dano que ele leva volta no próximo ataque, em %. */
	private static final int REFLUXO = 25;
	/** Simbiose Venenosa (Esporocó): a chance de um ataque de Planta envenenar e o que ela recupera quando o veneno fere, em %. */
	private static final int ESPORO = 25;
	static final int SIMBIOSE = 10;
	/** Fúria do Deserto (Cocórak): o Vigor que cada ataque físico custa e o dano a mais, em %. */
	static final int FURIA_CUSTO = 5, FURIA_DANO = 50;
	/** Senhor da Tempestade (Cocórvolt): de quantas nuvens o raio precisa e quanto Vigor ele tira, em %. */
	static final int NUVENS = 2;
	private static final int RAIO = 10;

	private Passivas() {}

	private static boolean magico(Golpe g) {
		return "magico".equals(g.categoria());
	}

	/** Dançarino dos Ventos (Cocórion): +25% de esquiva. */
	static int esquiva(Combatente c) {
		return c.tem("cocorion") ? 25 : 0;
	}

	/** Bicada Dupla: este ataque bate mais uma vez? */
	static boolean bisa(Combatente atk, double sorte) {
		if (!atk.tem(BICADA_DUPLA) || sorte >= BIS / 100.0)
			return false;
		atk.passivaAgiu = true;
		return true;
	}

	static void sairDeCampo(Combatente c) {
		c.mare = c.nuvens = 0;
		c.bonusDanca = false;
	}

	// ------------------------------------------------------------------ na ação

	/** Multiplicador das passivas num acerto; gasta o passo do Cocórion no primeiro. */
	static double fatorDano(Lingua lingua, Golpe g, Combatente atk, Combatente def, int acerto, List<String> notas) {
		double f = 1;
		if (atk.tem(SANGUE_QUENTE) && ferido(atk))
			f *= doDono(atk, atk.especie.passiva(lingua), SANGUE, notas);
		if (atk.tem(PEQUENO_VALENTE) && maisPesado(def, atk))
			f *= doDono(atk, atk.especie.passiva(lingua), TOPETE, notas);
		if (atk.tem(OPORTUNISTA) && ferido(def))
			f *= doDono(atk, atk.especie.passiva(lingua), OPORTUNO, notas);
		if (atk.bonusDanca && acerto == 0) {
			f *= doDono(atk, atk.especie.passiva(lingua), 50, notas);
			atk.bonusDanca = false;
		}
		// quem leva
		if (def.tem(CASCA_GROSSA) && !magico(g))
			f *= doDono(def, def.especie.passiva(lingua), -CASCA, notas);
		return f;
	}

	/** Abaixo da metade do Vigor: o Sangue Quente ferve, e o Oportunista aproveita. */
	static boolean ferido(Combatente c) {
		return c.hp < c.hpMax * 0.5;
	}

	/** Pequeno Valente: compara o peso das espécies. */
	static boolean maisPesado(Combatente este, Combatente que) {
		return este.especie.pesoKg() > que.especie.pesoKg();
	}

	/** Um bônus que é da passiva deste galeto: entra na conta e avisa a tela de que ela agiu. */
	static double doDono(Combatente dono, String nome, int pct, List<String> notas) {
		dono.passivaAgiu = true;
		return bonus(nome, pct, notas);
	}

	static double bonus(String nome, int pct, List<String> notas) {
		notas.add(nome + (pct > 0 ? " +" : " −") + Math.abs(pct) + "%");
		return 1 + pct / 100.0;
	}

	/** Maré de Refluxo: o dano que o Cocórrego guardou sai inteiro neste acerto. */
	static int soltarMare(Lingua lingua, Combatente atk, List<String> notas) {
		final int solta = atk.mare;
		if (solta > 0) {
			atk.mare = 0;
			atk.passivaAgiu = true;
			notas.add(atk.especie.passiva(lingua) + " +" + solta);
		}
		return solta;
	}

	/** Osso Duro: segura, uma vez por Rinha, o golpe que o derrubaria. */
	static boolean aguentaFirme(Combatente c) {
		if (!c.tem(OSSO_DURO) || c.ossoUsado)
			return false;
		c.ossoUsado = c.passivaAgiu = true;
		return true;
	}

	/** Depois de um ataque com dano: o que a passiva de quem bateu faz ({@code acertos} com dano). O adversário pode cair no raio. */
	static void aposAtacar(Golpe g, Combatente atk, Combatente def, int acertos, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		// Simbiose Venenosa: a pancada de Planta às vezes envenena
		if (atk.tem("esporoco") && g.elemento() == Elemento.PLANTA && def.estado == null && ctx.sorteio() < ESPORO / 100.0)
			atk.passivaAgiu |= ctx.darEstado(def, "Envenenamento");
		// Senhor da Tempestade: cada acerto Elétrico junta uma nuvem, e a segunda solta o raio
		if (atk.tem("cocorvolt") && g.elemento() == Elemento.ELETRICO) {
			atk.nuvens += acertos;
			if (atk.nuvens < NUVENS) {
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.nuvem", ctx.nome(atk)), atk, MotorSuporte.Visual.BUFF));
				return;
			}
			atk.nuvens = 0;
			atk.passivaAgiu = true;
			final int perda = def.aguenta((int) Math.ceil(def.vigorDeUm() * RAIO / 100.0 - 1e-9));
			def.hp -= perda;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.raio", ctx.nome(def), perda), def, MotorSuporte.Visual.ARMADILHA));
			ctx.darEstado(def, "Paralisia");
		}
	}

	/** Depois de um ataque com dano, se o alvo sobreviveu: o que a passiva de quem levou faz. O atacante pode cair nos espinhos. */
	static void aposReceber(Golpe g, Combatente atk, Combatente def, int dano, MotorSuporte.Contexto ctx) {
		if (!def.vivo())
			return;
		def.ultimoTipoRecebido = g.categoria();
		// Maré de Refluxo: um quarto da pancada fica guardado na maré
		if (def.tem("cocorrego") && dano > 0) {
			def.mare += (int) Math.ceil(dano * REFLUXO / 100.0 - 1e-9);
			def.passivaAgiu = true;
			ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.mare", ctx.nome(def), def.mare), def, MotorSuporte.Visual.BUFF));
		}
		// Espinhos: o golpe físico fere quem bateu
		if (def.tem(ESPINHOS) && !magico(g)) {
			final int perda = atk.aguenta((int) Math.ceil(atk.vigorDeUm() * ESPINHO / 100.0 - 1e-9));
			if (perda > 0) {
				def.passivaAgiu = true;
				atk.hp -= perda;
				ctx.nota(new MotorSuporte.Nota(ctx.t("motor.passiva.espetou", def.especie.passiva(ctx.lingua()), ctx.nome(atk), perda), atk, MotorSuporte.Visual.ARMADILHA));
			}
		}
	}

	/** Cura Ligeira: o Vigor que volta no fim da rodada em campo. */
	static int curaDaRodada(Combatente c) {
		if (!c.tem(CURA_LIGEIRA) || !c.vivo() || c.hp >= c.hpMax)
			return 0;
		final int cura = c.curar((int) Math.ceil(c.vigorDeUm() * CURA / 100.0 - 1e-9));
		c.passivaAgiu |= cura > 0;
		return cura;
	}

	// ------------------------------------------------------------------ tela

	static void efeitosAtivos(Lingua lingua, Combatente c, List<String> l) {
		final String passiva = c.especie.passiva(lingua);
		if (c.bonusDanca)
			l.add(Textos.em(lingua, "motor.ativo.danca", passiva));
		if (c.mare > 0)
			l.add(Textos.em(lingua, "motor.ativo.mare", passiva, c.mare));
		if (c.nuvens > 0)
			l.add(Textos.em(lingua, "motor.ativo.nuvem", passiva));
		if (c.tem(SANGUE_QUENTE) && ferido(c))
			l.add(Textos.em(lingua, "motor.ativo.sangue", passiva, SANGUE));
	}
}
