package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.rinha.Mote;
import net.minecraft.util.RandomSource;

/**
 * Os dois motes que cada Mestre oferece em cada noite e o time que ele leva sob um mote. O sorteio sai do mundo, da noite e do
 * Mestre: todo mundo vê os mesmos dois.
 */
public final class Motes {
	/** Quantos motes o Mestre oferece por noite. */
	public static final int POR_NOITE = 2;
	/**
	 * Na chuva que não passa, o Cocórrego recupera Vigor toda rodada: dois deles, em nível baixo, se curam mais do que se batem
	 * e a luta não acaba. Sob esse mote o Mestre leva a Sirenocó no lugar do dele.
	 */
	private static final String BEBE_DA_CHUVA = "cocorrego", NO_LUGAR_DELE = "sirenoco";

	private Motes() {}

	private static Random dado(long semente, String mestre, long volta) {
		return new Random((semente * 31 + mestre.hashCode()) * 1_000_003L + volta * 7919L);
	}

	/**
	 * Os dois motes desta noite. A cada cinco noites o Mestre passa por todos, sem repetir. Os dois que dizem quem pode entrar
	 * nunca caem juntos: assim sempre há um mote que qualquer Bando cumpre.
	 */
	public static List<Mote> daNoite(long semente, String mestre, long noite) {
		final List<Mote> l = new ArrayList<>(List.of(Mote.values()));
		final int noites = l.size() / POR_NOITE;
		Collections.shuffle(l, dado(semente, mestre, Math.floorDiv(noite, noites)));
		for (int i = 0; i < l.size(); i += POR_NOITE)
			if (l.get(i).deEntrada() && l.get(i + 1).deEntrada())
				Collections.swap(l, i, (i + POR_NOITE) % l.size());
		final int i = Math.floorMod(noite, noites) * POR_NOITE;
		return List.of(l.get(i), l.get(i + 1));
	}

	/** O elemento do mote do elemento: o do Mestre. O Mestre Terreiro, que não tem um, muda a cada noite. */
	public static Elemento elemento(long semente, Aprendizado.Mestre mestre, long noite) {
		final Elemento dele = mestre.elementoBase();
		if (dele != null && dele != Elemento.NEUTRO)
			return dele;
		final List<Elemento> l = List.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR, Elemento.ELETRICO);
		return l.get(dado(semente, "elemento", noite).nextInt(l.size()));
	}

	/**
	 * O time do Mestre: o trio do treino e, sob um mote de quem pode entrar, só quem ele também deixa. Se faltam parceiros dele
	 * que sirvam, vem quem tem o elemento dele e, por último, qualquer um que o mote aceite.
	 */
	static List<Especie> time(Aprendizado.Mestre m, Mote mote, Elemento elemento, int quantos, List<Especie> doTime, List<Especie> todas, RandomSource rnd) {
		if (mote == Mote.CHUVA) {
			final Especie outra = todas.stream().filter(e -> NO_LUGAR_DELE.equals(e.id())).findFirst().orElseThrow();
			doTime = doTime.stream().map(e -> BEBE_DA_CHUVA.equals(e.id()) ? outra : e).distinct().toList();
			todas = todas.stream().filter(e -> !BEBE_DA_CHUVA.equals(e.id())).toList();
		}
		if (mote == null || !mote.deEntrada())
			return Mestres.trio(m, doTime, todas, rnd).stream().limit(quantos).toList();
		final List<Especie> time = new ArrayList<>();
		final Elemento dele = m.elementoBase();
		for (List<Especie> de : List.of(doTime, todas.stream().filter(e -> dele != null && e.elementos().contains(dele)).toList(), todas)) {
			final List<Especie> servem = de.stream().filter(e -> !mote.barra(e, elemento) && !time.contains(e)).collect(Collectors.toCollection(ArrayList::new));
			while (time.size() < quantos && !servem.isEmpty())
				time.add(servem.remove(rnd.nextInt(servem.size())));
		}
		return time;
	}
}
