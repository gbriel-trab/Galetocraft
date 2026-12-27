package br.galetocraft.teste.cena;

import java.util.Map;
import java.util.TreeMap;

/**
 * De que é feito o tempo do servidor: enquanto o serviço corre, olha a cada milésimo onde a linha dele está e conta quantas vezes cada
 * parte do mod aparece. Só para procurar o que pesa: a medida é feita sem isto.
 */
final class Amostra implements AutoCloseable {
	private final Map<String, Integer> dentro = new TreeMap<>(), ponta = new TreeMap<>(), doJogo = new TreeMap<>();
	private final Thread olheiro;
	private volatile boolean fim;
	private int vezes;

	Amostra(Thread servidor) {
		olheiro = new Thread(() -> {
			while (!fim) {
				olhar(servidor.getStackTrace());
				try {
					Thread.sleep(1);
				} catch (InterruptedException e) {
					return;
				}
			}
		}, "amostra");
		olheiro.setDaemon(true);
		olheiro.start();
	}

	private void olhar(StackTraceElement[] pilha) {
		if (java.util.Arrays.stream(pilha).noneMatch(q -> q.getMethodName().equals("tickServer")))
			return;
		vezes++;
		final var vistos = new java.util.HashSet<String>();
		boolean primeira = true;
		for (StackTraceElement q : pilha) {
			final String classe = q.getClassName().substring(q.getClassName().lastIndexOf('.') + 1);
			if (q.getClassName().startsWith("net.minecraft") && vistos.add(classe + "." + q.getMethodName()))
				doJogo.merge(classe + "." + q.getMethodName(), 1, Integer::sum);
			if (!q.getClassName().startsWith("br.galetocraft") || q.getClassName().contains(".teste."))
				continue;
			final String nome = classe + "." + q.getMethodName();
			if (vistos.add(nome))
				dentro.merge(nome, 1, Integer::sum);
			if (primeira)
				ponta.merge(nome, 1, Integer::sum);
			primeira = false;
		}
		if (primeira)
			ponta.merge("só o Minecraft", 1, Integer::sum);
	}

	@Override
	public void close() {
		fim = true;
		try {
			olheiro.join();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private String maiores(Map<String, Integer> de, int quantos) {
		return de.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(quantos)
				.map(e -> e.getKey() + " " + 100 * e.getValue() / Math.max(1, vezes) + "%").toList().toString();
	}

	@Override
	public String toString() {
		return vezes + " olhadas; passa por: " + maiores(dentro, 28) + "; está em: " + maiores(ponta, 12) + "; no jogo: " + maiores(doJogo, 90);
	}
}
