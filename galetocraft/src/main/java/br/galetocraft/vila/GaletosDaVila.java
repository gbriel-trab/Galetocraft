package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Quem são os galetos que moram numa vila. São sempre os mesmos, porque saem do lugar do poleiro: primeiro os da terra; depois, quem
 * sabe fazer o que ainda ninguém dali faz; por fim um ou outro mais raro. Lenda não mora em vila.
 */
public final class GaletosDaVila {
	/** O que uma vila quer ver feito, na ordem em que faz falta. De cada linha, basta um que saiba. */
	private static final List<Set<Talento>> FAZ_FALTA = List.of(EnumSet.of(Talento.FOGO, Talento.ENERGIA), EnumSet.of(Talento.REGA), EnumSet.of(Talento.PLANTIO),
			EnumSet.of(Talento.CARGA), EnumSet.of(Talento.OBRA, Talento.LENHA), EnumSet.of(Talento.MINA), EnumSet.of(Talento.PESCA), EnumSet.of(Talento.CUIDADO));
	/** Mais alto que isto não passa debaixo dos toldos e das janelas de cima. */
	private static final double ALTO = 3;
	private static final int NIVEL_MIN = 5, NIVEL_MAX = 16;

	private GaletosDaVila() {}

	/**
	 * Completa a casa até {@code quantos}, sem trocar ninguém que já mora nela, e dá um apelido a quem ainda não tem.
	 *
	 * @param semente    a do lugar do poleiro
	 * @param primeiros  quantos moravam ali antes de as vilas terem mais gente: esses continuam os mesmos em todo mundo já aberto
	 * @param quantos    quantos moram agora
	 * @param daTerra    as espécies daquele lugar
	 * @param doLargo    é o poleiro do largo? Os do outro começam a lista de apelidos noutro ponto
	 */
	public static List<Guardado> completar(List<Guardado> jaMoram, long semente, int primeiros, int quantos, List<String> daTerra, boolean doLargo) {
		final List<Guardado> l = new ArrayList<>(jaMoram);
		if (l.isEmpty()) {
			final RandomSource sorte = RandomSource.create(semente);
			final List<String> especies = new ArrayList<>(daTerra);
			Util.shuffle(especies, sorte);
			for (int i = 0; i < primeiros; i++)
				l.add(novo(DadosGaletocraft.get().especie(especies.get(i % especies.size())), sorte));
		}
		final RandomSource sorte = RandomSource.create(semente ^ 0x5EED_0F_6A11L);
		final int raros = quantos / DadosDaVila.RAROS + (sorte.nextInt(DadosDaVila.RAROS) < quantos % DadosDaVila.RAROS ? 1 : 0);
		while (l.size() < quantos) {
			final boolean raro = quantos - l.size() <= raros - l.stream().filter(g -> !caipira(especie(g))).count();
			l.add(novo(escolher(l, daTerra, raro, sorte), sorte));
		}
		batizar(l, semente, doLargo ? 0 : DadosDaVila.APELIDOS.size() / 2);
		return List.copyOf(l);
	}

	private static Guardado novo(Especie e, RandomSource sorte) {
		return new Guardado(new UUID(sorte.nextLong(), sorte.nextLong()), e.id(), Individuo.novo(e, sorte, sorte.nextIntBetweenInclusive(NIVEL_MIN, NIVEL_MAX)));
	}

	private static @Nullable Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	private static boolean caipira(@Nullable Especie e) {
		return e != null && Regras.caipira(e.raridade());
	}

	/** O próximo a vir morar aqui: quem sabe o que falta, de preferência alguém da terra. */
	private static Especie escolher(List<Guardado> moram, List<String> daTerra, boolean raro, RandomSource sorte) {
		final Set<Talento> sabem = new HashSet<>();
		moram.forEach(g -> sabem.addAll(Talentos.de(g.especie()).keySet()));
		final Set<Talento> falta = FAZ_FALTA.stream().filter(f -> f.stream().noneMatch(sabem::contains)).findFirst().orElse(Set.of());
		final Predicate<Especie> sabe = e -> falta.stream().anyMatch(t -> Talentos.nivel(e.id(), t) > 0), serve = e -> caipira(e) != raro && cabe(e);
		final List<Especie> dali = daTerra.stream().map(DadosGaletocraft.get()::especie).filter(serve).toList();
		final List<Especie> todas = StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(serve).toList();
		for (List<Especie> entre : List.of(dali.stream().filter(sabe).toList(), todas.stream().filter(sabe).toList(), dali, todas))
			if (!entre.isEmpty())
				return menosVista(entre, moram, sorte);
		return DadosGaletocraft.get().especie(daTerra.getFirst());
	}

	private static boolean cabe(Especie e) {
		return !Regras.lendario(e.raridade()) && BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(e.id())).getHeight() <= ALTO;
	}

	/** Entre estas, uma das que têm menos gente aqui. */
	private static Especie menosVista(List<Especie> entre, List<Guardado> moram, RandomSource sorte) {
		final long menos = entre.stream().mapToLong(e -> quantos(e, moram)).min().orElse(0);
		final List<Especie> l = entre.stream().filter(e -> quantos(e, moram) == menos).toList();
		return l.get(sorte.nextInt(l.size()));
	}

	private static long quantos(Especie e, List<Guardado> moram) {
		return moram.stream().filter(g -> g.especie().equals(e.id())).count();
	}

	/** Cada um com o seu apelido: dois da mesma espécie nunca têm o mesmo. */
	private static void batizar(List<Guardado> l, long semente, int pula) {
		final List<String> nomes = new ArrayList<>(DadosDaVila.APELIDOS);
		Util.shuffle(nomes, RandomSource.create(semente * 31 + 7));
		for (int i = 0, n = pula; i < l.size(); i++) {
			final Guardado g = l.get(i);
			if (!g.memoria().apelido().isEmpty())
				continue;
			for (int volta = 0; volta < nomes.size() && tem(l, g.especie(), nomes.get(n % nomes.size())); volta++)
				n++;
			l.set(i, g.comMemoria(g.memoria().comApelido("#" + nomes.get(n++ % nomes.size()))));
		}
	}

	private static boolean tem(List<Guardado> l, String especie, String apelido) {
		return l.stream().anyMatch(g -> g.especie().equals(especie) && g.memoria().apelido().equals("#" + apelido));
	}

	/** Como a gente dali chama cada galeto dos poleiros da vila: "o Teimoso". */
	static List<Component> nomes(ServerLevel mundo, @Nullable Vila vila) {
		return vila == null ? List.of() : Moradores.poleiros(mundo).filter(p -> p.daVila() && p.vila() != null && p.vila().praca().equals(vila.praca())).flatMap(p -> p.retratos().stream())
				.filter(g -> !g.memoria().apelido().isEmpty()).map(g -> Compadre.comArtigo(g.individuo(), g.memoria().apelido())).toList();
	}

	/** O lugar do poleiro decide quem mora nele. */
	public static long semente(net.minecraft.core.BlockPos poleiro) {
		return Mth.getSeed(poleiro);
	}
}
