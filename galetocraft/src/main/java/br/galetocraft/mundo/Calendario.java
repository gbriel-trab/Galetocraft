package br.galetocraft.mundo;

import br.galetocraft.registro.ModRegras;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * O calendário dos eventos do mundo: uma data de cada vez. A cada {@value #CICLO} dias vem um de cada, sempre em dias diferentes, e
 * sobram dias livres, em que quem trabalha sozinho (o Mutirão, o galo que não dorme) pode chegar. É só conta: o dia do mundo
 * ({@link Dia}) e a semente dizem tudo, então qualquer parte do jogo pergunta o que vem amanhã sem que ninguém precise guardar nada.
 * <p>
 * A lua cheia não entra aqui: quem a marca é o céu do Minecraft ({@link LuaCheia}).
 */
public final class Calendario {
	/** @param noCiclo em que dia do ciclo ele cai */
	public enum Evento {
		/** Três trapalhões levam o que há no celeiro de uma vila. */
		TRIO(0),
		/** O largo de toda vila vira palco. */
		CANTO(1),
		/** Doze galetos de uma espécie cruzam o mundo. */
		REVOADA(3);

		private final int noCiclo;

		Evento(int noCiclo) {
			this.noCiclo = noCiclo;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int CICLO = 5;
	/** Nos primeiros dias a pessoa ainda está achando o Bando dela: o calendário começa neste dia do mundo. */
	public static final int COMECA = 4;
	/** Os dias do ciclo em que nenhum evento cai, nem os que ainda vão entrar. */
	private static final List<Integer> LIVRES = List.of(2, 4);

	private Calendario() {}

	// ---------------------------------------------------------------- as contas

	private static int noCiclo(long dia, long semente) {
		return (int) Math.floorMod(dia + Math.floorMod(semente >>> 7, (long) CICLO), (long) CICLO);
	}

	/** O que há neste dia; null = nada. */
	public static @Nullable Evento de(long dia, long semente) {
		final int aqui = noCiclo(dia, semente);
		for (Evento e : Evento.values())
			if (dia >= COMECA && e.noCiclo == aqui)
				return e;
		return null;
	}

	/** Neste dia não cai evento nenhum. */
	public static boolean livre(long dia, long semente) {
		return dia < COMECA || LIVRES.contains(noCiclo(dia, semente));
	}

	/** Quantas vezes o ciclo já deu a volta neste dia: o mesmo número para o dia inteiro, e outro na próxima vez do mesmo evento. */
	public static long vez(long dia, long semente) {
		return Math.floorDiv(dia + Math.floorMod(semente >>> 7, (long) CICLO), (long) CICLO);
	}

	/**
	 * De quem é a vez, entre {@code n}: passa por todos, numa ordem que é deste mundo, antes de repetir alguém. A volta seguinte vem noutra
	 * ordem e nunca começa por quem acabou a anterior.
	 *
	 * @param nome o que está sendo sorteado, para dois rodízios do mesmo mundo não andarem juntos
	 */
	public static int rodizio(long vez, long semente, String nome, int n) {
		if (n <= 2) // entre dois, um e depois o outro
			return n < 2 ? 0 : (int) Math.floorMod(vez + semente + nome.hashCode(), 2L);
		final long volta = Math.floorDiv(vez, (long) n);
		final int onde = (int) Math.floorMod(vez, (long) n);
		final List<Integer> ordem = ordem(volta, semente, nome, n);
		if (onde < 2 && ordem.getFirst().equals(ordem(volta - 1, semente, nome, n).getLast())) // a emenda das duas voltas repetiria
			return ordem.get(1 - onde);
		return ordem.get(onde);
	}

	private static List<Integer> ordem(long volta, long semente, String nome, int n) {
		final List<Integer> l = new ArrayList<>();
		for (int i = 0; i < n; i++)
			l.add(i);
		java.util.Collections.shuffle(l, new Random(semente * 31 + volta * 1_000_003L + nome.hashCode()));
		return l;
	}

	/** Quantos dias faltam para a próxima vez deste evento, a partir deste dia (0 = é nele). */
	public static int faltam(long dia, long semente, Evento e) {
		int n = 0;
		while (n < COMECA + CICLO && de(dia + n, semente) != e) // em uma volta inteira passam todos
			n++;
		return n;
	}

	// ---------------------------------------------------------------- neste mundo

	/** Os eventos valem neste mundo? */
	public static boolean ligado(ServerLevel mundo) {
		return mundo.getGameRules().get(ModRegras.EVENTOS);
	}

	/** O evento de hoje, ou null. */
	public static @Nullable Evento hoje(ServerLevel mundo) {
		return em(mundo, 0);
	}

	/** O de amanhã, ou null: é o que a vila conta na véspera. */
	public static @Nullable Evento amanha(ServerLevel mundo) {
		return em(mundo, 1);
	}

	private static @Nullable Evento em(ServerLevel mundo, int daqui) {
		return ligado(mundo) ? de(Dia.hoje(mundo) + daqui, mundo.getSeed()) : null;
	}

	/** Hoje não há evento marcado: quem tem calendário próprio pode chegar. Com os eventos desligados, todo dia é livre. */
	public static boolean livre(ServerLevel mundo) {
		return !ligado(mundo) || livre(Dia.hoje(mundo), mundo.getSeed());
	}

	/** {@link #vez(long, long)} do dia que está a tantos dias de hoje. */
	public static long vez(ServerLevel mundo, int daqui) {
		return vez(Dia.hoje(mundo) + daqui, mundo.getSeed());
	}
}
