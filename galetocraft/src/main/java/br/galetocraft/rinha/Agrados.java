package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Regras;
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

	/** No mato vale sempre; numa Rinha marcada, depende de qual ({@link Desafio.Tipo#comAgrados}) e de quem a marcou. */
	static boolean valem(@Nullable Desafio d) {
		return d == null || d.agrados;
	}

	/** Quantas vezes o que ele leva ainda age nesta Rinha: 0 = já fez a sua parte. Angu, Rapadura e Botina valem até o fim. */
	static int restam(Combatente c) {
		return switch (c.agrado) {
			case GUIZO -> Numeros.GUIZO_ATAQUES - c.agradoUsos;
			case PIMENTA_MALAGUETA, CHAPEU_DE_PALHA, LENCO_NO_PESCOCO, MATRACA -> 1 - c.agradoUsos;
			case null, default -> 1;
		};
	}

	/** O que ainda se vê nele: a marmita some quando é comida, e o adereço cai quando já fez a sua parte. */
	static @Nullable ItemDeRinha aVista(Combatente c) {
		return c.agrado == null || c.comeu || restam(c) <= 0 ? null : c.agrado;
	}

	private static boolean pronto(Combatente c, ItemDeRinha i) {
		return c.agrado == i && restam(c) > 0;
	}

	/** Uma linha na narração, com o item espalhando migalhas em quem o leva. */
	private static void narrar(Combatente c, MotorSuporte.Contexto ctx, String chave, Object... args) {
		ctx.nota(new MotorSuporte.Nota(ctx.t(chave, args), c, MotorSuporte.Visual.AGRADO, c.agrado.id));
	}

	// ------------------------------------------------------------------ marmita

	/** Na primeira vez em que entra em campo, ele come a marmita que leva. Devolve true se comeu agora. */
	static boolean comer(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado == null || c.agrado.uso != ItemDeRinha.Uso.MARMITA || c.comeu)
			return false;
		c.comeu = true;
		final int numero = switch (c.agrado) {
			case ANGU_REFORCADO -> Numeros.ANGU_VIGOR;
			case PIMENTA_MALAGUETA -> Numeros.PIMENTA_DANO;
			default -> Numeros.RAPADURA_FOLEGO;
		};
		if (c.agrado == ItemDeRinha.ANGU_REFORCADO) {
			final int mais = Math.round(c.hpMax * numero / 100f);
			c.hpMax += mais;
			c.hp += mais;
		}
		narrar(c, ctx, "agrado.comeu." + c.agrado.id, ctx.nome(c), numero);
		return true;
	}

	/** Fôlego que ele recupera por rodada (Rapadura). */
	static int folego(Combatente c, int normal) {
		return c.comeu && c.agrado == ItemDeRinha.RAPADURA ? Numeros.RAPADURA_FOLEGO : normal;
	}

	// ------------------------------------------------------------------ um ataque inteiro

	/** Pimenta de quem bate e Chapéu de quem leva. Só se gastam se o ataque acertar ({@link #acertou}). */
	static double fatorDano(Lingua lingua, Combatente atk, Combatente def, List<String> notas) {
		double f = 1;
		if (atk.comeu && pronto(atk, ItemDeRinha.PIMENTA_MALAGUETA))
			f *= Passivas.bonus(atk.agrado.nome(lingua), Numeros.PIMENTA_DANO, notas);
		if (pronto(def, ItemDeRinha.CHAPEU_DE_PALHA))
			f *= Passivas.bonus(def.agrado.nome(lingua), Numeros.CHAPEU_DANO, notas);
		return f;
	}

	/** O ataque acabou: o Guizo conta mesmo se errar; a Pimenta e o Chapéu, só se acertou. */
	static void atacou(Combatente atk, Combatente def, boolean acertou, MotorSuporte.Contexto ctx) {
		if (guizo(atk))
			atk.agradoUsos++;
		if (acertou && atk.comeu && pronto(atk, ItemDeRinha.PIMENTA_MALAGUETA)) {
			atk.agradoUsos++;
			narrar(atk, ctx, "agrado.pimenta", ctx.nome(def));
		}
		if (acertou && pronto(def, ItemDeRinha.CHAPEU_DE_PALHA)) {
			def.agradoUsos++;
			narrar(def, ctx, "agrado.chapeu", ctx.nome(def));
		}
	}

	// ------------------------------------------------------------------ adereço

	/** Com o Guizo tocando, este ataque passa na frente. */
	static boolean guizo(Combatente c) {
		return pronto(c, ItemDeRinha.GUIZO);
	}

	static void tocou(Combatente c, MotorSuporte.Contexto ctx) {
		narrar(c, ctx, "agrado.guizo");
	}

	/** O Lenço barra o primeiro estado ruim. Quem já tinha outro estado ou outra proteção não gasta. */
	static boolean lenco(Combatente c, String protegeu, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.LENCO_NO_PESCOCO))
			return false;
		c.agradoUsos++;
		narrar(c, ctx, protegeu, c.agrado.nome(ctx.lingua()), ctx.nome(c));
		return true;
	}

	/** % a mais (ou a menos) num atributo: Agilidade com a Botina e com a Caneleira, ataque e defesa com o Laço do Ninho. */
	static int bonus(Combatente c, Atributo a) {
		return switch (c.agrado) {
			case BOTINA -> a == Atributo.VELOCIDADE ? Numeros.BOTINA_AGILIDADE : 0;
			case CANELEIRA -> a == Atributo.VELOCIDADE ? Numeros.CANELEIRA_AGILIDADE : 0;
			case LACO_DO_NINHO -> a != Atributo.VELOCIDADE && a != Atributo.HP && Regras.caipira(c.especie.raridade()) ? Numeros.LACO_FORCA : 0;
			case null, default -> 0;
		};
	}

	/** Quem calça Botina passa por cima de armadilha... */
	static boolean pulaArmadilha(Combatente c, String armadilha, MotorSuporte.Contexto ctx) {
		if (c.agrado != ItemDeRinha.BOTINA)
			return false;
		narrar(c, ctx, "agrado.botina", armadilha);
		return true;
	}

	/** ...e nunca fica Preso. */
	static boolean naoPrende(Combatente c, MotorSuporte.Contexto ctx) {
		if (c.agrado != ItemDeRinha.BOTINA)
			return false;
		narrar(c, ctx, "agrado.botina.preso", ctx.nome(c));
		return true;
	}

	/**
	 * A Matraca de quem entrou chama a Torcida, se ela ainda não está cheia. Uma por lado: a primeira que toca gasta as outras.
	 * Devolve quantos pontos ela põe (0 = não tocou).
	 */
	static int matraca(Combatente c, List<Combatente> lado, int torcida, MotorSuporte.Contexto ctx) {
		if (!pronto(c, ItemDeRinha.MATRACA) || torcida >= Torcida.PONTA)
			return 0;
		lado.stream().filter(x -> x.agrado == ItemDeRinha.MATRACA).forEach(x -> x.agradoUsos++);
		narrar(c, ctx, "agrado.matraca");
		return Math.min(Numeros.MATRACA_TORCIDA, Torcida.PONTA - torcida);
	}
}
