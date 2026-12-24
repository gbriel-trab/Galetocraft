package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/**
 * O que a marmita e o adereço de cada galeto fazem na luta ({@link ItemDeRinha}). Como as {@link Passivas}, não depende do
 * Minecraft: a Rinha chama cada gancho na hora certa. Só o lado do jogador leva alguma coisa.
 */
final class Agrados {
	private Agrados() {}

	/** Mato, galista, treino e revanche de Mestre. Na Noite, na escada e no espantalho é só galeto contra galeto. */
	static boolean valem(@Nullable Desafio d) {
		return d == null || switch (d.tipo) {
			case TREINO, GALISTA, REVANCHE -> true;
			case NOITE, ESCADA, ESPANTALHO -> false;
		};
	}

	/** Leva isto e ainda não gastou o que ele faz uma vez só por Rinha? */
	private static boolean pronto(Combatente c, ItemDeRinha i) {
		return c.agrado == i && !c.agradoGasto;
	}

	private static void agiu(Combatente c, String chave, MotorSuporte.Visual visual, MotorSuporte.Contexto ctx, Object... args) {
		c.agradoGasto = true;
		ctx.nota(new MotorSuporte.Nota(ctx.t(chave, args), c, visual));
	}

	// ------------------------------------------------------------------ marmita

	/** Na primeira vez em que entra em campo, ele come a marmita que leva. Devolve true se comeu agora. */
	static boolean comer(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado == null || c.agrado.uso != ItemDeRinha.Uso.MARMITA || c.comeu)
			return false;
		c.comeu = true;
		int numero = 0;
		switch (c.agrado) {
			case ANGU_REFORCADO -> {
				numero = Numeros.ANGU_VIGOR;
				final int mais = Math.round(c.hpMax * numero / 100f);
				c.hpMax += mais;
				c.hp += mais;
			}
			case PIMENTA_MALAGUETA -> numero = Numeros.PIMENTA_DANO;
			default -> numero = Numeros.RAPADURA_FOLEGO;
		}
		ctx.nota(new MotorSuporte.Nota(ctx.t("agrado.comeu." + c.agrado.id, ctx.nome(c), numero), c, MotorSuporte.Visual.CURA));
		return true;
	}

	/** Fôlego que ele recupera por rodada (Rapadura). */
	static int folego(Combatente c, int normal) {
		return c.comeu && c.agrado == ItemDeRinha.RAPADURA ? Numeros.RAPADURA_FOLEGO : normal;
	}

	/** Pimenta de quem bate e Chapéu de quem leva: a conta de um ataque inteiro. Só se gastam se ele acertar ({@link #acertou}). */
	static double fatorDano(Lingua lingua, Combatente atk, Combatente def, List<String> notas) {
		double f = 1;
		if (atk.comeu && pronto(atk, ItemDeRinha.PIMENTA_MALAGUETA))
			f *= Passivas.bonus(atk.agrado.nome(lingua), Numeros.PIMENTA_DANO, notas);
		if (pronto(def, ItemDeRinha.CHAPEU_DE_PALHA))
			f *= Passivas.bonus(def.agrado.nome(lingua), Numeros.CHAPEU_DANO, notas);
		return f;
	}

	static void acertou(Combatente atk, Combatente def, MotorSuporte.Contexto ctx) {
		if (atk.comeu && pronto(atk, ItemDeRinha.PIMENTA_MALAGUETA))
			agiu(atk, "agrado.pimenta", MotorSuporte.Visual.BUFF, ctx, ctx.nome(def));
		if (pronto(def, ItemDeRinha.CHAPEU_DE_PALHA))
			agiu(def, "agrado.chapeu", MotorSuporte.Visual.PROTECAO, ctx, ctx.nome(def));
	}

	// ------------------------------------------------------------------ adereço

	/** O Guizo põe este galeto na frente nesta rodada? */
	static boolean guizo(Combatente c, int turno) {
		if (c.agrado != ItemDeRinha.GUIZO)
			return false;
		return switch (MODO_GUIZO) {
			case 1 -> turno == 1;
			case 2 -> c.acoesEmCampo == 0;
			case 3 -> turno <= 3;
			default -> c.hp <= c.hpMax * MODO_GUIZO / 100.0 && (!UMA_VEZ || !c.agradoGasto);
		};
	}
	static final int MODO_GUIZO = Integer.getInteger("guizo", 1);
	static final boolean UMA_VEZ = Boolean.getBoolean("umavez");

	/** O Lenço barra o primeiro estado ruim. A conta de quem já tinha outro estado ou proteção vem antes. */
	static boolean lenco(Combatente c) {
		if (!pronto(c, ItemDeRinha.LENCO_NO_PESCOCO))
			return false;
		c.agradoGasto = true;
		return true;
	}

	/** A Botina passa por cima da primeira armadilha. */
	static boolean pulaArmadilha(Combatente c, String armadilha, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.BOTINA))
			return false;
		agiu(c, "agrado.botina", MotorSuporte.Visual.PROTECAO, ctx, armadilha);
		return true;
	}

	/** Quem calça Botina nunca fica Preso. */
	static boolean naoPrende(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado != ItemDeRinha.BOTINA)
			return false;
		ctx.nota(new MotorSuporte.Nota(ctx.t("agrado.botina.preso", ctx.nome(c)), c, MotorSuporte.Visual.PROTECAO));
		return true;
	}
}
