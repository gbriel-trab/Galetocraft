package br.galetocraft.corrida;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.phys.Vec3;

/**
 * O relógio de uma volta. Não olha as horas: conta os passos do galeto, um por tique do computador de quem monta, e na passagem por uma
 * porteira calcula em que ponto do passo a linha ficou para trás. Assim uma internet ruim ou um mundo pesado não tira nem dá tempo a ninguém.
 */
final class Cronometro {
	/** As porteiras na ordem de passar: a 2, a 3, … e a largada de novo. */
	private final List<Porteira> ordem;
	private final List<Integer> passagens = new ArrayList<>();
	private final Vec3 largada;
	private final Rastro.Caneta caneta;
	private Vec3 aqui;
	private int passos, desdeAUltima;

	Cronometro(List<Porteira> daPista, Vec3 onde, float giro) {
		ordem = new ArrayList<>(daPista.subList(1, daPista.size()));
		ordem.add(daPista.getFirst());
		largada = daPista.getFirst().meio();
		caneta = new Rastro.Caneta(onde.subtract(largada), giro);
		aqui = onde;
	}

	/** Mais um passo, que terminou aqui. Devolve true se ele passou pela porteira da vez. */
	boolean passo(Vec3 la, float giro) {
		if (acabou())
			return false;
		final double parte = daVez().cruza(aqui, la);
		aqui = la;
		passos++;
		desdeAUltima++;
		caneta.passo(la.subtract(largada), giro);
		if (parte < 0)
			return false;
		passagens.add((int) Math.round((passos - 1 + parte) * Volta.DO_PASSO));
		desdeAUltima = 0;
		return true;
	}

	/** A próxima porteira. */
	Porteira daVez() {
		return ordem.get(Math.min(passagens.size(), ordem.size() - 1));
	}

	/** Onde terminou o último passo. */
	Vec3 aqui() {
		return aqui;
	}

	boolean acabou() {
		return passagens.size() == ordem.size();
	}

	List<Integer> passagens() {
		return List.copyOf(passagens);
	}

	/** O tempo da última porteira, em centésimos. */
	int tempo() {
		return passagens.isEmpty() ? 0 : passagens.getLast();
	}

	/** Há quantos passos ele não passa por uma porteira. */
	int desdeAUltima() {
		return desdeAUltima;
	}

	byte[] rastro() {
		return caneta.fechar();
	}
}
