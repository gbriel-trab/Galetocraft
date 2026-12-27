package br.galetocraft.comercio;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.comercio.DadosComercio.Troca;
import br.galetocraft.comercio.Loja.Motivo;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

/**
 * O que está na prateleira de uma loja num dia e por quanto. O sorteio sai do mundo, da loja e do dia: é o mesmo para todo
 * mundo e não precisa ser guardado. O que gira anda numa fila embaralhada, e por isso volta em até {@link #DIAS} dias.
 */
final class Prateleira {
	static final int DIAS = 5;

	/**
	 * Uma vaga da prateleira.
	 *
	 * @param quer   o que se dá em troca ({@link Lote#NADA} = custa Grãos)
	 * @param hoje   só hoje: amanhã gira
	 * @param oferta é a oferta do dia
	 */
	record Vaga(Mercadoria oque, Lote quer, boolean hoje, boolean oferta) {}

	record Preco(int graos, Motivo motivo) {}

	private Prateleira() {}

	/** A semente de uma loja num mundo: a mesma loja tem sempre a mesma fila. */
	static long semente(long mundo, String loja) {
		return mundo * 31 + loja.hashCode() * 0x9E3779B97F4A7C15L;
	}

	static List<Vaga> montar(Banca b, String estilo, long semente, long dia) {
		final List<Vaga> l = new ArrayList<>();
		b.sempre().forEach(m -> l.add(new Vaga(m, Lote.NADA, false, false)));
		b.daRegiao().getOrDefault(estilo, List.of()).forEach(m -> l.add(new Vaga(m, Lote.NADA, false, false)));
		deHoje(b.giram(), b.gira(), semente, dia).forEach(m -> l.add(new Vaga(m, Lote.NADA, true, false)));
		final RandomSource sorte = RandomSource.create(semente + dia * 7919);
		if (!l.isEmpty()) {
			final int i = sorte.nextInt(l.size());
			l.set(i, new Vaga(l.get(i).oque(), Lote.NADA, l.get(i).hoje(), true));
		}
		b.trocas().forEach(t -> l.add(troca(t, false, sorte)));
		deHoje(b.trocasQueGiram(), b.gira(), semente, dia).forEach(t -> l.add(troca(t, true, sorte)));
		return l;
	}

	private static Vaga troca(Troca t, boolean hoje, RandomSource sorte) {
		return new Vaga(new Mercadoria(t.da(), 0), t.quer().get(sorte.nextInt(t.quer().size())), hoje, false);
	}

	/** As {@code quantas} deste dia: a lista embaralhada uma vez por loja, e cada dia começa onde o anterior parou. O que saiu hoje não volta amanhã. */
	private static <T> List<T> deHoje(List<T> todas, int quantas, long semente, long dia) {
		if (todas.size() <= quantas)
			return todas;
		final List<T> fila = Util.toShuffledList(todas.stream(), RandomSource.create(semente));
		final int de = (int) Math.floorMod(dia * quantas, (long) fila.size());
		final List<T> l = new ArrayList<>();
		for (int i = 0; i < quantas; i++)
			l.add(fila.get((de + i) % fila.size()));
		return l;
	}

	/**
	 * O preço de hoje. Os descontos não somam: vale o maior. Empatando, vale o que é da pessoa.
	 *
	 * @param aberta com a loja fechada não há oferta nem xepa
	 */
	static Preco preco(DadosComercio d, Mercadoria m, String estilo, int dias, boolean oferta, boolean aberta, long hora) {
		if (m.preco() == 0) // na troca não corre Grão: não há de que dar desconto, nem ao freguês
			return new Preco(0, Motivo.NENHUM);
		int desconto = 0;
		Motivo motivo = Motivo.NENHUM;
		if (d.terras().getOrDefault(estilo, Set.of()).contains(m.oque().id())) {
			desconto = d.daTerra();
			motivo = Motivo.TERRA;
		}
		if (d.doFregues(dias) > 0 && d.doFregues(dias) >= desconto) {
			desconto = d.doFregues(dias);
			motivo = Motivo.FREGUES;
		}
		if (aberta && oferta && d.ofertaDoDia() >= desconto) {
			desconto = d.ofertaDoDia();
			motivo = Motivo.OFERTA;
		}
		if (aberta && hora >= d.xepaDas() && hora < d.xepaAs() && d.comida().contains(m.oque().id()) && d.xepa() >= desconto) {
			desconto = d.xepa();
			motivo = Motivo.XEPA;
		}
		return new Preco(m.preco() * (100 - desconto) / 100, motivo);
	}
}
