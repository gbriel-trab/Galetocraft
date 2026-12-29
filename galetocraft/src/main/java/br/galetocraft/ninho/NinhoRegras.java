package br.galetocraft.ninho;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.lacos.Compadres;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** As contas do ninho de choco: quem cruza com quem, o que nasce, quanto demora e o que o filhote herda. Sem mundo e sem jogador. */
public final class NinhoRegras {
	private static final int TICKS_POR_MINUTO = 1200, CRIATIVO = 200;

	/** Os números de galetocraft_dados/ninho.json. */
	public record Numeros(int ovos, int milho, Map<String, Integer> minutos, int calor, int raio, int raioDoGaleto, int puxa, int penaDourada, int gemas, int pressa,
			int achado, int sangueDoAchado, int sangueDoMestre, boolean pio, int atrasDaMae) {}

	/** Por que estes dois não fazem ninho. */
	public enum Recusa { SEXO, LENDA, ALA }

	public static final Numeros N = ler();

	private NinhoRegras() {}

	private static Numeros ler() {
		try (InputStream in = NinhoRegras.class.getResourceAsStream("/galetocraft_dados/ninho.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), calor = o.getAsJsonObject("calor");
			final Map<String, Integer> minutos = new TreeMap<>();
			o.getAsJsonObject("minutos").entrySet().forEach(e -> minutos.put(e.getKey(), e.getValue().getAsInt()));
			return new Numeros(o.get("ovos_no_maximo").getAsInt(), o.get("milho").getAsInt(), Map.copyOf(minutos), calor.get("vezes").getAsInt(), calor.get("raio").getAsInt(),
					calor.get("raio_do_galeto").getAsInt(), o.get("puxa").getAsInt(), o.get("pena_dourada").getAsInt(), o.get("duas_gemas").getAsInt(), o.get("pressa").getAsInt(),
				o.getAsJsonObject("achado").get("em_100").getAsInt(), o.getAsJsonObject("achado").get("sangue").getAsInt(),
					o.get("sangue_do_mestre").getAsInt(), o.get("pio").getAsBoolean(), o.get("atras_da_mae").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo ninho.json", e);
		}
	}

	// ---------------------------------------------------------------- o casal

	private static Set<String> alas(Especie e) {
		final Set<String> alas = new HashSet<>();
		if (e.alaPrincipal() != null)
			alas.add(e.alaPrincipal());
		if (e.alaSecundaria() != null)
			alas.add(e.alaSecundaria());
		return alas;
	}

	/** Lenda não faz ninho: só há uma. */
	public static boolean fazNinho(Especie e) {
		return !Regras.lendario(e.raridade()) && !alas(e).isEmpty();
	}

	/** Duas espécies com uma ala em comum combinam. */
	public static boolean combinam(Especie a, Especie b) {
		final Set<String> alas = alas(a);
		alas.retainAll(alas(b));
		return !alas.isEmpty();
	}

	/** O que impede estes dois de fazer ninho (null = nada). */
	public static @Nullable Recusa recusa(Guardado mae, Guardado pai) {
		final Especie dela = especie(mae), dele = especie(pai);
		if (mae.individuo().sexo() != Sexo.FEMEA || pai.individuo().sexo() != Sexo.MACHO)
			return Recusa.SEXO;
		if (dela == null || dele == null || !fazNinho(dela) || !fazNinho(dele))
			return Recusa.LENDA;
		return combinam(dela, dele) ? null : Recusa.ALA;
	}

	private static @Nullable Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	/**
	 * Que espécie sai do ovo, sem sorteio: a da mãe; se a do pai só tem machos, a dele, que de outro jeito nunca nasceria. Do ovo sai
	 * sempre a primeira forma da linha: o adulto vem depois, evoluindo.
	 */
	public static Especie nasce(Especie mae, Especie pai) {
		return DadosGaletocraft.get().primeiraFormaDe(pai.probabilidadeMacho() >= 1 ? pai : mae);
	}

	private static boolean temMacho(Especie e) {
		return e.probabilidadeMacho() > 0;
	}

	private static boolean temFemea(Especie e) {
		return e.probabilidadeMacho() < 1;
	}

	/** Com quem esta espécie faz ninho, na ordem do Galetário. Duas que só têm machos, ou só fêmeas, não se arranjam. */
	public static List<Especie> pares(Especie e) {
		return fazNinho(e) ? StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false)
				.filter(o -> fazNinho(o) && combinam(e, o) && (temFemea(e) && temMacho(o) || temMacho(e) && temFemea(o))).toList() : List.of();
	}

	// ---------------------------------------------------------------- o choco

	/** Quantos ticks o ovo desta espécie demora, com o ninho frio. Conta a raridade da família: o ovo de um Encantado continua demorando o que demorava, mesmo saindo dele um Raçudo. */
	public static int demora(Especie e) {
		return N.minutos().getOrDefault(DadosGaletocraft.get().raridadeDaFamilia(e), 30) * TICKS_POR_MINUTO;
	}

	/** Quanto demora para esta pessoa: quem está no criativo não espera. */
	public static int demora(Especie e, Player quem) {
		return quem.hasInfiniteMaterials() ? CRIATIVO : demora(e);
	}

	/** Ainda é filhotinho: saiu do ovo há tão pouco tempo que anda atrás da mãe ({@code hoje} é o dia do mundo). */
	public static boolean filhotinho(Guardado g, long hoje) {
		final long dias = hoje - g.memoria().dia();
		return !g.linhagem().pais().isEmpty() && g.memoria().dia() >= 0 && dias >= 0 && dias <= N.atrasDaMae();
	}

	/** Galeto de Fogo esquenta o ninho; a mãe de Fogo esquenta sempre o dela. */
	public static boolean esquenta(Especie e) {
		return e.elementos().contains(Elemento.FOGO);
	}

	/** Quanto falta de verdade para um ovo a que falta tanto com o ninho frio, e o contrário. */
	public static long comCalor(long falta, boolean quente) {
		return quente ? -Math.floorDiv(-falta, N.calor()) : falta;
	}

	public static long semCalor(long falta, boolean quente) {
		return quente ? falta * N.calor() : falta;
	}

	// ---------------------------------------------------------------- o filhote

	/** O menor Sangue com que este atributo pode sair deste casal: o do mais fraco dos dois. */
	public static int piso(Guardado mae, Guardado pai, Atributo a) {
		return Math.min(mae.individuo().sangue(a), pai.individuo().sangue(a));
	}

	/** Até que nível o filhote destes dois aprende em dobro: a metade do nível do mais fraco. */
	public static int pressa(int nivelDaMae, int nivelDoPai) {
		return Math.min(N.pressa(), Math.min(nivelDaMae, nivelDoPai) / 2);
	}

	/**
	 * O Sangue de quem sai deste ovo. O que a pessoa escolheu vem certo do pai ou da mãe; cada um dos outros puxa a um dos dois ou é
	 * sorteado como no mato, mas nunca sai abaixo do mais fraco deles. Num ovo achado, sem pais, um atributo qualquer vem forte.
	 */
	private static int[] sangue(Ovo ovo, RandomSource rnd) {
		final int[] sangue = new int[Atributo.values().length];
		for (Atributo a : Atributo.values())
			sangue[a.ordinal()] = Individuo.sortearSangue(rnd);
		if (ovo.semPais()) {
			sangue[rnd.nextInt(sangue.length)] = N.sangueDoAchado() + rnd.nextInt(Individuo.SANGUE_MAX - N.sangueDoAchado() + 1);
			return sangue;
		}
		final Guardado mae = ovo.mae().get(), pai = ovo.pai().get();
		for (Atributo a : Atributo.values())
			sangue[a.ordinal()] = rnd.nextInt(100) < N.puxa() ? (rnd.nextBoolean() ? mae : pai).individuo().sangue(a) : Math.max(sangue[a.ordinal()], piso(mae, pai, a));
		for (Linhagem.Puxou certo : ovo.certos())
			sangue[certo.atributo()] = (certo.daMae() ? mae : pai).individuo().sangue(certo.qual());
		return sangue;
	}

	/**
	 * Quem sai deste ovo: um filhote, ou dois. O que a pessoa escolheu vale para os dois; o resto é de cada um.
	 *
	 * @param pressa até que nível eles aprendem em dobro ({@link #pressa})
	 */
	static List<Guardado> filhotes(Ovo ovo, Segredo segredo, int pressa, RandomSource rnd) {
		final List<Guardado> nasceram = new ArrayList<>();
		final Linhagem linhagem = new Linhagem(ovo.semPais() ? List.of() : Linhagem.arvore(ovo.mae().get(), ovo.pai().get()),
				Stream.of(ovo.mae(), ovo.pai()).flatMap(Optional::stream).map(Guardado::id).toList(), ovo.padrinho() ? ovo.quemEnsina() : "", ovo.certos(), Optional.empty(),
				ovo.origem(), ovo.presente(), ovo.familia());
		for (Segredo.Gema gema : segredo.gemas()) {
			final boolean primeiro = nasceram.isEmpty();
			final Individuo ind = Individuo.doOvo(sangue(ovo, rnd), gema.sexo());
			ind.definirPenaDourada(gema.penaDourada());
			ind.trazerDoNinho(primeiro ? ovo.anilha().qual() : "", pressa); // o anel é um só: fica com quem sai primeiro
			final Guardado g = new Guardado(primeiro ? ovo.id() : UUID.randomUUID(), ovo.especie(), ind, Memoria.NOVA).comLinhagem(linhagem);
			nasceram.add(ovo.golpe().isEmpty() ? g : Compadres.aprendeu(g, ovo.quemEnsina(), ovo.golpe()));
		}
		if (nasceram.size() == 2)
			return List.of(gemeo(nasceram.get(0), nasceram.get(1)), gemeo(nasceram.get(1), nasceram.get(0)));
		return List.copyOf(nasceram);
	}

	private static Guardado gemeo(Guardado este, Guardado outro) {
		return este.comLinhagem(este.linhagem().comGemeo(outro.id(), Assinatura.de(outro)));
	}

	/** Como ele vai nascer, só para saber o que ainda pode aprender: nível 1, sem Sangue nenhum decidido. */
	public static Guardado aluno(Ovo ovo) {
		return new Guardado(ovo.id(), ovo.especie(), Individuo.doOvo(new int[Atributo.values().length], Sexo.FEMEA));
	}
}
