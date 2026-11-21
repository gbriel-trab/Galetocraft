package br.galetocraft.galo;

import java.util.Arrays;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O que torna cada Cocorídeo único: nível, XP, sexo, IVs e EVs. Fica salvo no mundo com a entidade
 * e, mais tarde, vai junto quando ele for capturado para a equipe do treinador.
 */
public final class Individuo {
	public enum Sexo {
		MACHO("♂"), FEMEA("♀");

		public final String simbolo;

		Sexo(String simbolo) {
			this.simbolo = simbolo;
		}
	}

	/** IVs sorteados por indivíduo: inteiro uniforme 1..40 (regra galeria_ivs). */
	public static final int IV_MIN = 1, IV_MAX = 40;
	/** PROVISÓRIO: o banco não define o nível dos selvagens. Faixa inicial até existir regra de spawn. */
	public static final int NIVEL_SELVAGEM_MIN = 3, NIVEL_SELVAGEM_MAX = 12;

	/** Formato salvo (no mundo e na equipe do treinador). */
	public static final Codec<Individuo> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("nivel").forGetter(Individuo::nivel),
			Codec.LONG.fieldOf("xp").forGetter(Individuo::xp),
			Codec.STRING.optionalFieldOf("sexo", "MACHO").forGetter(ind -> ind.sexo.name()),
			Codec.INT.listOf().optionalFieldOf("ivs", List.of()).forGetter(ind -> Arrays.stream(ind.ivs).boxed().toList()),
			Codec.INT.listOf().optionalFieldOf("evs", List.of()).forGetter(ind -> Arrays.stream(ind.evs).boxed().toList()))
			.apply(i, Individuo::deCodec));

	private static Individuo deCodec(int nivel, long xp, String sexo, List<Integer> ivs, List<Integer> evs) {
		final Individuo ind = new Individuo();
		ind.nivel = Regras.limitarNivel(nivel);
		ind.xp = xp;
		try {
			ind.sexo = Sexo.valueOf(sexo);
		} catch (IllegalArgumentException e) {
			ind.sexo = Sexo.MACHO;
		}
		for (int k = 0; k < Math.min(ind.ivs.length, ivs.size()); k++)
			ind.ivs[k] = ivs.get(k);
		for (int k = 0; k < Math.min(ind.evs.length, evs.size()); k++)
			ind.evs[k] = evs.get(k);
		return ind;
	}

	private int nivel;
	private long xp;
	private Sexo sexo;
	private final int[] ivs = new int[Atributo.values().length];
	private final int[] evs = new int[Atributo.values().length];

	private Individuo() {}

	/** Um Cocorídeo novo da espécie no nível dado (sexo pela espécie, IVs sorteados 1..40). */
	public static Individuo novo(Especie especie, RandomSource rnd, int nivel) {
		final Individuo ind = selvagem(especie, rnd);
		ind.definirNivel(nivel);
		return ind;
	}

	/** Sorteia um Cocorídeo selvagem da espécie. */
	public static Individuo selvagem(Especie especie, RandomSource rnd) {
		final Individuo ind = new Individuo();
		ind.definirNivel(NIVEL_SELVAGEM_MIN + rnd.nextInt(NIVEL_SELVAGEM_MAX - NIVEL_SELVAGEM_MIN + 1));
		ind.sexo = sortearSexo(especie, rnd);
		for (int i = 0; i < ind.ivs.length; i++)
			ind.ivs[i] = IV_MIN + rnd.nextInt(IV_MAX - IV_MIN + 1);
		return ind;
	}

	/** Sexo pela distribuição da espécie (Cocórion/Cocórvolt só machos; Esporocó/Sirenocó só fêmeas). */
	static Sexo sortearSexo(Especie especie, RandomSource rnd) {
		final double p = especie == null ? 0.5 : especie.probabilidadeMacho();
		if (p >= 1.0)
			return Sexo.MACHO;
		if (p <= 0.0)
			return Sexo.FEMEA;
		return rnd.nextDouble() < p ? Sexo.MACHO : Sexo.FEMEA;
	}

	public int nivel() {
		return nivel;
	}

	public long xp() {
		return xp;
	}

	public Sexo sexo() {
		return sexo;
	}

	public int iv(Atributo a) {
		return ivs[a.ordinal()];
	}

	public int ev(Atributo a) {
		return evs[a.ordinal()];
	}

	/** Coloca no nível com a XP mínima dele (T(N)). */
	public void definirNivel(int novoNivel) {
		this.nivel = Regras.limitarNivel(novoNivel);
		this.xp = DadosGaletocraft.get().xpTotal(this.nivel);
	}

	/** Soma XP e sobe quantos níveis couberem. Devolve quantos níveis subiu. */
	public int ganharXp(long quantidade) {
		if (quantidade <= 0 || nivel >= Regras.NIVEL_MAXIMO)
			return 0;
		final int antes = nivel;
		xp += quantidade;
		nivel = Regras.nivelPorXp(DadosGaletocraft.get(), xp);
		return nivel - antes;
	}

	/** Atributo atual pela curva de nível (ver {@link Regras#atributo}). */
	public int atributo(Especie especie, Atributo a) {
		return Regras.atributo(DadosGaletocraft.get(), especie, a, nivel, iv(a), ev(a));
	}

	// ---- salvar no mundo ----

	public void salvar(ValueOutput saida) {
		saida.putInt("nivel", nivel);
		saida.putLong("xp", xp);
		saida.putString("sexo", sexo.name());
		saida.putIntArray("ivs", ivs.clone());
		saida.putIntArray("evs", evs.clone());
	}

	/** Lê o indivíduo; devolve null se não houver dados salvos (galo de antes deste sistema). */
	public static Individuo ler(ValueInput entrada) {
		final int nivel = entrada.getIntOr("nivel", 0);
		if (nivel <= 0)
			return null;
		final Individuo ind = new Individuo();
		ind.nivel = Regras.limitarNivel(nivel);
		ind.xp = entrada.getLongOr("xp", DadosGaletocraft.get().xpTotal(ind.nivel));
		try {
			ind.sexo = Sexo.valueOf(entrada.getStringOr("sexo", "MACHO"));
		} catch (IllegalArgumentException e) {
			ind.sexo = Sexo.MACHO;
		}
		entrada.getIntArray("ivs").ifPresent(v -> System.arraycopy(v, 0, ind.ivs, 0, Math.min(v.length, ind.ivs.length)));
		entrada.getIntArray("evs").ifPresent(v -> System.arraycopy(v, 0, ind.evs, 0, Math.min(v.length, ind.evs.length)));
		return ind;
	}
}
