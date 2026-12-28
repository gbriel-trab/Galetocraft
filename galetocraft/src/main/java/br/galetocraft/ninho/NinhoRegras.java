package br.galetocraft.ninho;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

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
	public record Numeros(int ovos, int milho, Map<String, Integer> minutos, int calor, int raio, int raioDoGaleto, int puxa, int penaDourada) {}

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
					calor.get("raio_do_galeto").getAsInt(), o.get("puxa").getAsInt(), o.get("pena_dourada").getAsInt());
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
	 * Que espécie sai do ovo, sem sorteio: a da mãe; se a do pai só tem machos, a dele, que de outro jeito nunca nasceria. Quando o
	 * jogo tiver evolução, é aqui que o ovo passa a dar a primeira forma da linha.
	 */
	public static Especie nasce(Especie mae, Especie pai) {
		return pai.probabilidadeMacho() >= 1 ? pai : mae;
	}

	// ---------------------------------------------------------------- o choco

	/** Quantos ticks o ovo desta espécie demora, com o ninho frio. */
	public static int demora(Especie e) {
		return N.minutos().getOrDefault(e.raridade(), 30) * TICKS_POR_MINUTO;
	}

	/** Quanto demora para esta pessoa: quem está no criativo não espera. */
	public static int demora(Especie e, Player quem) {
		return quem.hasInfiniteMaterials() ? CRIATIVO : demora(e);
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

	/**
	 * Quem sai deste ovo. O atributo que a pessoa escolheu vem certo do pai ou da mãe; cada um dos outros cinco puxa a um dos dois
	 * ou é sorteado como no mato.
	 */
	public static Guardado filhote(Ovo ovo, RandomSource rnd) {
		final Individuo mae = ovo.mae().individuo(), pai = ovo.pai().individuo();
		final int[] sangue = new int[Atributo.values().length];
		for (Atributo a : Atributo.values())
			sangue[a.ordinal()] = a.ordinal() == ovo.puxou() ? (ovo.daMae() ? mae : pai).sangue(a)
					: rnd.nextInt(100) < N.puxa() ? (rnd.nextBoolean() ? mae : pai).sangue(a) : Individuo.sortearSangue(rnd);
		final Individuo ind = Individuo.doOvo(DadosGaletocraft.get().especie(ovo.especie()), sangue, rnd);
		if (mae.penaDourada() || pai.penaDourada())
			ind.definirPenaDourada(rnd.nextInt(100) < N.penaDourada());
		else
			ind.sortearPenaDourada(rnd, br.galetocraft.mundo.PenaDourada.N.umEm());
		final Guardado g = new Guardado(ovo.id(), ovo.especie(), ind, Memoria.NOVA)
				.comLinhagem(Linhagem.de(ovo.mae(), ovo.pai(), ovo.padrinho() ? ovo.quemEnsina() : "", ovo.puxou(), ovo.daMae()));
		return ovo.golpe().isEmpty() ? g : Compadres.aprendeu(g, ovo.quemEnsina(), ovo.golpe());
	}

	/** Como ele vai nascer, só para saber o que ainda pode aprender: nível 1, sem Sangue nenhum decidido. */
	public static Guardado aluno(Ovo ovo) {
		return new Guardado(ovo.id(), ovo.especie(), Individuo.doOvo(DadosGaletocraft.get().especie(ovo.especie()), new int[Atributo.values().length], RandomSource.create(0)));
	}
}
