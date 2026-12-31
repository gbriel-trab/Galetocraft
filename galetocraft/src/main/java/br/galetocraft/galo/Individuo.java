package br.galetocraft.galo;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O que torna cada Cocorídeo único: nível, XP, sexo, Sangue e Têmpera. Fica salvo no mundo com a entidade
 * e vai junto quando ele é capturado para a equipe do treinador.
 * <ul>
 * <li><b>Sangue</b> (genética): o que o galeto herda da linhagem, sorteado ao nascer (1..40 por atributo) e passado
 * aos filhotes na reprodução. "Galo de sangue bom", como diz o criador.</li>
 * <li><b>Têmpera</b> (treino): o que ele ganha treinando e lutando. Como o aço, o galo ganha têmpera na lida e na Rinha.</li>
 * </ul>
 * Mundos salvos antes de 21/11 usavam as chaves "ivs"/"evs"; elas ainda são lidas.
 */
public final class Individuo {
	public enum Sexo {
		MACHO("♂"), FEMEA("♀");

		public final String simbolo;

		Sexo(String simbolo) {
			this.simbolo = simbolo;
		}

		/** "Macho", "Fêmea", na língua de quem lê. */
		public String nome(Lingua l) {
			return Textos.em(l, "sexo." + name().toLowerCase(Locale.ROOT));
		}
	}

	/** Sangue sorteado por indivíduo: inteiro uniforme 1..40 (regra galeria_ivs do banco). */
	public static final int SANGUE_MIN = 1, SANGUE_MAX = 40;
	/** Só para quem ainda não tem nível nenhum (o do mato sai de {@code spawn/NiveisDoMato}). */
	public static final int NIVEL_SELVAGEM_MIN = 3, NIVEL_SELVAGEM_MAX = 12;

	/** Formato salvo (no mundo e na equipe do treinador). */
	public static final Codec<Individuo> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("nivel").forGetter(Individuo::nivel),
			Codec.LONG.fieldOf("xp").forGetter(Individuo::xp),
			Codec.STRING.optionalFieldOf("sexo", "MACHO").forGetter(ind -> ind.sexo.name()),
			Codec.INT.listOf().optionalFieldOf("sangue", List.of()).forGetter(ind -> Arrays.stream(ind.sangue).boxed().toList()),
			Codec.INT.listOf().optionalFieldOf("tempera", List.of()).forGetter(ind -> Arrays.stream(ind.tempera).boxed().toList()),
			// chaves antigas (antes de 21/11): só leitura, nunca gravadas de novo
			Codec.INT.listOf().optionalFieldOf("ivs", List.of()).forGetter(ind -> List.of()),
			Codec.INT.listOf().optionalFieldOf("evs", List.of()).forGetter(ind -> List.of()),
			Codec.STRING.listOf().optionalFieldOf("golpes", List.of()).forGetter(Individuo::golpesEscolhidos),
			Codec.STRING.listOf().optionalFieldOf("mestre", List.of()).forGetter(Individuo::golpesDeMestre),
			Codec.STRING.optionalFieldOf("compadre", "").forGetter(Individuo::golpeDeCompadre),
			Codec.STRING.optionalFieldOf("compadre_de", "").forGetter(Individuo::quemEnsinou),
			Codec.BOOL.optionalFieldOf("pena_dourada", false).forGetter(Individuo::penaDourada),
			Codec.STRING.optionalFieldOf("anilha", "").forGetter(Individuo::anilha),
			Codec.INT.optionalFieldOf("pressa", 0).forGetter(Individuo::pressa),
			Codec.BOOL.optionalFieldOf("purpurina", false).forGetter(Individuo::purpurina))
			.apply(i, Individuo::deCodec));

	private static Individuo deCodec(int nivel, long xp, String sexo, List<Integer> sangue, List<Integer> tempera,
			List<Integer> ivsAntigos, List<Integer> evsAntigos, List<String> golpes, List<String> mestre, String compadre, String compadreDe,
			boolean penaDourada, String anilha, int pressa, boolean purpurina) {
		final Individuo ind = new Individuo();
		ind.penaDourada = penaDourada;
		ind.anilha = anilha;
		ind.pressa = pressa;
		ind.purpurina = purpurina;
		ind.compadre = compadre;
		ind.compadreDe = compadreDe;
		ind.escolherGolpes(golpes);
		mestre.forEach(ind::aprenderComMestre);
		ind.nivel = Regras.limitarNivel(nivel);
		ind.xp = xp;
		try {
			ind.sexo = Sexo.valueOf(sexo);
		} catch (IllegalArgumentException e) {
			ind.sexo = Sexo.MACHO;
		}
		copiar(sangue.isEmpty() ? ivsAntigos : sangue, ind.sangue);
		copiar(tempera.isEmpty() ? evsAntigos : tempera, ind.tempera);
		return ind;
	}

	private static void copiar(List<Integer> origem, int[] destino) {
		for (int k = 0; k < Math.min(destino.length, origem.size()); k++)
			destino[k] = origem.get(k);
	}

	private int nivel;
	private long xp;
	private Sexo sexo;
	private final int[] sangue = new int[Atributo.values().length];
	private final int[] tempera = new int[Atributo.values().length];
	/** Golpes que o jogador escolheu levar para a Rinha (ids, sem a Concentração, que é fixa). Vazio = automático. */
	private final java.util.ArrayList<String> golpes = new java.util.ArrayList<>();
	/** Golpes aprendidos em treino com um Mestre Elemental (ficam para sempre com este indivíduo). */
	private final java.util.ArrayList<String> mestre = new java.util.ArrayList<>();
	/** O golpe que um compadre ensinou (ideia 12); vazio = nenhum. Só cabe um. */
	private String compadre = "";
	/** Quem ensinou esse golpe, do jeito que {@code lacos.Compadres} escreve e lê (espécie, sexo e nome de guerra). */
	private String compadreDe = "";
	/** Solta penas douradas ao andar ({@code mundo.PenaDourada}). É só bonito: a força é a mesma. */
	private boolean penaDourada;
	/** O anel que ele tem no pé ({@code ninho.Anilha}), ou "". */
	private String anilha = "";
	/** Até que nível ele ganha XP em dobro, por ter nascido no ninho (0 = nunca). */
	private int pressa;
	/** Tomou banho de Purpurina: deixa cubinhos da cor do elemento por onde anda. Também é só bonito. */
	private boolean purpurina;

	private Individuo() {}

	/** Uma cópia igual e independente (níveis e golpes mudados nela não mexem neste). */
	public Individuo copia() {
		final Individuo c = new Individuo();
		c.nivel = nivel;
		c.xp = xp;
		c.sexo = sexo;
		System.arraycopy(sangue, 0, c.sangue, 0, sangue.length);
		System.arraycopy(tempera, 0, c.tempera, 0, tempera.length);
		c.golpes.addAll(golpes);
		c.mestre.addAll(mestre);
		c.compadre = compadre;
		c.compadreDe = compadreDe;
		c.penaDourada = penaDourada;
		c.anilha = anilha;
		c.pressa = pressa;
		c.purpurina = purpurina;
		return c;
	}

	/** Um Cocorídeo novo da espécie no nível dado (sexo pela espécie, Sangue sorteado 1..40). */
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
		for (int i = 0; i < ind.sangue.length; i++)
			ind.sangue[i] = sortearSangue(rnd);
		return ind;
	}

	/** Quem sai do ovo: no nível 1, com o Sangue e o sexo que o ninho decidiu ({@code ninho.NinhoRegras}). */
	public static Individuo doOvo(int[] sangue, Sexo sexo) {
		final Individuo ind = new Individuo();
		ind.definirNivel(1);
		ind.sexo = sexo;
		for (int i = 0; i < ind.sangue.length; i++)
			ind.sangue[i] = Math.clamp(sangue[i], SANGUE_MIN, SANGUE_MAX);
		return ind;
	}

	/** O Sangue de um atributo de quem nasce no mato. */
	public static int sortearSangue(RandomSource rnd) {
		return SANGUE_MIN + rnd.nextInt(SANGUE_MAX - SANGUE_MIN + 1);
	}

	/** Sorteia o Sangue mais uma vez e fica com o maior de cada atributo (média de 27 em vez de 20). */
	public void melhorarSangue(RandomSource rnd) {
		for (int i = 0; i < sangue.length; i++)
			sangue[i] = Math.max(sangue[i], sortearSangue(rnd));
	}

	/** Sexo pela distribuição da espécie (Cocórion/Cocórvolt só machos; Esporocó/Sirenocó só fêmeas). */
	public static Sexo sortearSexo(Especie especie, RandomSource rnd) {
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

	/** Sangue do atributo: a genética que veio dos pais (1..40). */
	public int sangue(Atributo a) {
		return sangue[a.ordinal()];
	}

	/** Têmpera do atributo: o que foi ganho treinando e lutando. */
	public int tempera(Atributo a) {
		return tempera[a.ordinal()];
	}

	/** Cada galeto derrotado dá 10 de Têmpera; cada atributo guarda até 100 (soma 5 ao valor da ficha). */
	public static final int TEMPERA_POR_VITORIA = 10, TEMPERA_MAXIMA = 100;

	/** Soma Têmpera num atributo, até o máximo. Devolve quanto entrou. */
	public int ganharTempera(Atributo a, int quanto) {
		final int antes = tempera[a.ordinal()];
		tempera[a.ordinal()] = Math.max(antes, Math.min(TEMPERA_MAXIMA, antes + Math.max(0, quanto)));
		return tempera[a.ordinal()] - antes;
	}

	/** Golpes escolhidos para a Rinha (vazio = o jogo monta o kit). */
	public List<String> golpesEscolhidos() {
		return List.copyOf(golpes);
	}

	/** Troca os golpes escolhidos (até {@link #VAGAS_GOLPES}, sem repetir). */
	public void escolherGolpes(List<String> ids) {
		golpes.clear();
		for (String id : ids)
			if (id != null && !id.isBlank() && !golpes.contains(id) && golpes.size() < VAGAS_GOLPES)
				golpes.add(id);
	}

	/** Golpes que este galeto aprendeu com Mestres Elementais. */
	public List<String> golpesDeMestre() {
		return List.copyOf(mestre);
	}

	/** Registra um golpe aprendido em treino com Mestre (sem repetir). */
	public void aprenderComMestre(String id) {
		if (id != null && !id.isBlank() && !mestre.contains(id))
			mestre.add(id);
	}

	/** O golpe que um compadre ensinou, ou "". */
	public String golpeDeCompadre() {
		return compadre;
	}

	/** Quem ensinou o golpe de compadre, ou "" (para ler: {@code lacos.Compadres.quemEnsinou}). */
	public String quemEnsinou() {
		return compadreDe;
	}

	/** Guarda o golpe do compadre e quem ensinou, no lugar do que houvesse. */
	public void aprenderComCompadre(String id, String quem) {
		compadre = id == null ? "" : id;
		compadreDe = quem == null ? "" : quem;
	}

	/** É um dos raros que soltam penas douradas ao andar? */
	public boolean penaDourada() {
		return penaDourada;
	}

	public void definirPenaDourada(boolean valor) {
		penaDourada = valor;
	}

	/** Deixa cubinhos coloridos por onde anda? */
	public boolean purpurina() {
		return purpurina;
	}

	/** Uma Purpurina liga o brilho; outra desliga. */
	public void porPurpurina() {
		this.purpurina = !purpurina;
	}

	/** O anel que ele tem no pé, ou "". */
	public String anilha() {
		return anilha;
	}

	/** Até que nível a XP dele vale em dobro (0 = nunca). */
	public int pressa() {
		return pressa;
	}

	/** O que ele traz do ninho: o anel da mãe ou do pai e até que nível aprende depressa. */
	public void trazerDoNinho(String anel, int ateONivel) {
		anilha = anel;
		pressa = ateONivel;
	}

	/** Só para o galeto que nasce no mato: um em cada {@code umEm} vem com a pena dourada. */
	public void sortearPenaDourada(RandomSource rnd, int umEm) {
		penaDourada = rnd.nextInt(umEm) == 0;
	}

	/** Quantos golpes o galeto leva para a Rinha, além da Concentração (fixa). */
	public static final int VAGAS_GOLPES = 4;

	/** Coloca no nível com a XP mínima dele (T(N)). */
	public void definirNivel(int novoNivel) {
		this.nivel = Regras.limitarNivel(novoNivel);
		this.xp = DadosGaletocraft.get().xpTotal(this.nivel);
	}

	/** Tira toda a Têmpera de um atributo. Devolve quanto havia. */
	public int tirarTempera(Atributo a) {
		final int havia = tempera[a.ordinal()];
		tempera[a.ordinal()] = 0;
		return havia;
	}

	/** Quanto a mais ele leva desta XP por aprender depressa: o dobro, até chegar ao nível da {@link #pressa()}. */
	public long aMais(long quantidade) {
		if (nivel >= pressa || quantidade <= 0)
			return 0;
		return Math.min(quantidade, Math.max(0, Math.ceilDiv(DadosGaletocraft.get().xpTotal(pressa) - xp, 2L)));
	}

	/** Soma XP e sobe quantos níveis couberem. Devolve quantos níveis subiu. */
	public int ganharXp(long quantidade) {
		if (quantidade <= 0 || nivel >= Regras.NIVEL_MAXIMO)
			return 0;
		final int antes = nivel;
		xp += quantidade + aMais(quantidade);
		nivel = Regras.nivelPorXp(DadosGaletocraft.get(), xp);
		return nivel - antes;
	}

	/** Atributo atual pela curva de nível (ver {@link Regras#atributo}). */
	public int atributo(Especie especie, Atributo a) {
		return Regras.atributo(DadosGaletocraft.get(), especie, a, nivel, sangue(a), tempera(a));
	}

	// ---- salvar no mundo ----

	public void salvar(ValueOutput saida) {
		saida.putInt("nivel", nivel);
		saida.putLong("xp", xp);
		saida.putString("sexo", sexo.name());
		saida.putIntArray("sangue", sangue.clone());
		saida.putIntArray("tempera", tempera.clone());
		if (!golpes.isEmpty())
			saida.putString("golpes", String.join(",", golpes));
		if (!mestre.isEmpty())
			saida.putString("mestre", String.join(",", mestre));
		if (!compadre.isEmpty())
			saida.putString("compadre", compadre);
		if (!compadreDe.isEmpty())
			saida.putString("compadre_de", compadreDe);
		if (penaDourada)
			saida.putBoolean("pena_dourada", true);
		if (!anilha.isEmpty())
			saida.putString("anilha", anilha);
		if (pressa > 0)
			saida.putInt("pressa", pressa);
		if (purpurina)
			saida.putBoolean("purpurina", true);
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
		entrada.getIntArray("sangue").or(() -> entrada.getIntArray("ivs"))
				.ifPresent(v -> System.arraycopy(v, 0, ind.sangue, 0, Math.min(v.length, ind.sangue.length)));
		entrada.getIntArray("tempera").or(() -> entrada.getIntArray("evs"))
				.ifPresent(v -> System.arraycopy(v, 0, ind.tempera, 0, Math.min(v.length, ind.tempera.length)));
		final String golpes = entrada.getStringOr("golpes", "");
		if (!golpes.isEmpty())
			ind.escolherGolpes(List.of(golpes.split(",")));
		final String mestre = entrada.getStringOr("mestre", "");
		if (!mestre.isEmpty())
			List.of(mestre.split(",")).forEach(ind::aprenderComMestre);
		ind.compadre = entrada.getStringOr("compadre", "");
		ind.compadreDe = entrada.getStringOr("compadre_de", "");
		ind.penaDourada = entrada.getBooleanOr("pena_dourada", false);
		ind.anilha = entrada.getStringOr("anilha", "");
		ind.pressa = entrada.getIntOr("pressa", 0);
		ind.purpurina = entrada.getBooleanOr("purpurina", false);
		return ind;
	}
}
