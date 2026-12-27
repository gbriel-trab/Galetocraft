package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import br.galetocraft.comercio.NomesDeGente;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import org.jspecify.annotations.Nullable;

/**
 * Quem mora e quem vende numa vila, em fila: cada um que entra fica com o corpo e o nome que os da frente não têm. A fila depende só da
 * vila: atrás da mesma porta está sempre a mesma pessoa.
 * <ul>
 * <li>Na vila de um povo do mundo, 7 em cada 10 são dali e 3 vieram de outro lugar. No sítio e na vila média, quando acabam os corpos
 * dali, vem mais gente de fora: ninguém tem o corpo de outro. Na cidade são tantos que os dali se repetem.</li>
 * <li>Nas dos seis estilos de sempre, metade é a gente de sempre e metade veio do mundo todo.</li>
 * </ul>
 * Esses números estão em vilas.json ("de_fora").
 */
final class Vizinhos {
	/** Quem passeia na praça vem antes das casas, com números negativos: no máximo estes. */
	private static final int DA_PRACA = 8;
	/** O nome da peça diz quantos moram nela: vila/fazenda/casa/2/ipe_0d, vila/colonia/casa/1/marco. */
	private static final Pattern CASA = Pattern.compile("/casa/(\\d+)/");
	/** Quanto pesa um corpo que já tem dono, e um que talvez tenha: numa vila média, das oito últimas bancas só há duas. */
	private static final int TEM_DONO = 4, TALVEZ = 1;

	/** Um corpo que pode entrar na vila. Sem povo, é um dos moradores de sempre. */
	private record Carta(String nome, @Nullable PovoDoMundo povo, PovoDoMundo.@Nullable Corpo corpo, int deSempre) {}

	private static final List<Carta> DE_SEMPRE = IntStream.range(0, Oficio.MORADOR.corpos).mapToObj(i -> new Carta("morador_" + i, null, null, i)).toList();

	/** As vilas já contadas: o mapa pergunta a toda hora por todas as que alguém conhece, e a conta de cada uma dá sempre no mesmo. */
	private static final Map<Vila, Vizinhos> CONTADAS = new HashMap<>();

	private final long semente;
	private final boolean deUmPovo, cidade;
	private final int fase, naPraca;
	/** De que povo do mundo é o aprendiz daqui; null = o jogo não tem povo nenhum. */
	private final @Nullable PovoDoMundo terra;
	/** De onde sai quem é dali, e quem veio de fora. */
	private final List<Carta> dali, deFora;
	/** Quantas vezes cada corpo já saiu, pelo peso. */
	private final Map<String, Integer> usos = new HashMap<>();
	private final Set<String> nomes = new HashSet<>();
	/** Quem vende e não é da gente de sempre: esses têm o corpo do lugar da banca. */
	private final Map<Oficio, Pessoa> vendedores = new EnumMap<>(Oficio.class);
	private final List<Pessoa> moradores = new ArrayList<>();

	static Vizinhos de(Vila vila) {
		if (CONTADAS.size() > 500)
			CONTADAS.clear();
		return CONTADAS.computeIfAbsent(vila, v -> new Vizinhos(v, Povos.todos()));
	}

	Vizinhos(Vila vila, List<PovoDoMundo> povos) {
		semente = Mth.getSeed(vila.praca()) >>> 5;
		final RandomSource sorte = RandomSource.create(semente);
		fase = sorte.nextInt(10);
		final List<PovoDoMundo> daqui = povos.stream().filter(p -> p.id().equals(vila.estilo())).toList();
		deUmPovo = !daqui.isEmpty();
		terra = deUmPovo ? daqui.getFirst() : Aprendizes.povo(povos, semente);
		dali = deUmPovo ? baralho(daqui, false, sorte.nextInt(1000)) : DE_SEMPRE;
		deFora = baralho(povos.stream().filter(p -> !daqui.contains(p)).toList(), deUmPovo, sorte.nextInt(1000));
		for (Oficio o : Oficio.DE_BANCA)
			for (int corpo = 0; corpo < o.corpos; corpo++)
				nomes.add(NomesDeGente.semTratamento(nomeDeSempre(o, corpo)));
		final boolean sitio = vila.tamanho().equals("sitio");
		cidade = vila.tamanho().equals("cidade");
		final int certas = sitio ? 2 : cidade ? Oficio.DE_BANCA.size() : 4;
		naPraca = sitio ? 1 : cidade ? 6 : 4; // fora do sítio, a última é quem fotografa
		for (int i = 0; i < Oficio.DE_BANCA.size(); i++) {
			final Oficio o = Oficio.DE_BANCA.get(i);
			// a comida de um povo é sempre feita por alguém dele
			final Carta c = escolher(!(deUmPovo && o == Oficio.QUITUTES) && veioDeFora(i) ? deFora : deUmPovo ? dali : List.of(), 0, true);
			if (c != null)
				usos.merge(c.nome(), i < certas ? TEM_DONO : sitio ? 0 : TALVEZ, Integer::sum);
			if (c != null && c.povo() != null)
				vendedores.put(o, c.povo().pessoa(o, c.corpo(), semente + i * 7L, nomes));
		}
	}

	/** Os corpos destes povos: um de cada povo, depois outro de cada povo... Assim quem chega um depois do outro vem de lugares diferentes. */
	private static List<Carta> baralho(List<PovoDoMundo> povos, boolean eOsDeSempre, int comeco) {
		final List<Carta> l = new ArrayList<>();
		final int n = povos.size() + (eOsDeSempre ? 1 : 0);
		final int voltas = Math.max(eOsDeSempre ? DE_SEMPRE.size() : 0, povos.stream().mapToInt(p -> p.gente().size()).max().orElse(0));
		for (int volta = 0; volta < voltas; volta++)
			for (int i = 0; i < n; i++) {
				final int qual = (comeco + i) % n;
				final PovoDoMundo povo = qual < povos.size() ? povos.get(qual) : null;
				final int corpos = povo == null ? DE_SEMPRE.size() : povo.gente().size(), corpo = (comeco + i * 3 + volta) % corpos;
				if (volta < corpos)
					l.add(povo == null ? DE_SEMPRE.get(corpo) : new Carta(povo.gente().get(corpo).cara(), povo, povo.gente().get(corpo), 0));
			}
		return l;
	}

	/** Os de fora ficam espalhados: em cada dez seguidos há sempre o mesmo tanto. */
	private boolean veioDeFora(int i) {
		final int emDez = DadosDaVila.deFora(deUmPovo ? "vila_de_um_povo" : "vila_de_sempre");
		return (i * emDez + fase) % 10 < emDez;
	}

	/** O corpo menos usado, a partir deste da lista, de quem ainda tem nome só dele para usar; null = não há nenhum. */
	private @Nullable Carta escolher(List<Carta> baralho, int de, boolean soAdulto) {
		Carta melhor = null;
		for (int i = 0; i < baralho.size() && (melhor == null || usos(melhor) > 0); i++) {
			final Carta c = baralho.get((de + i) % baralho.size());
			if (!(soAdulto && c.corpo() != null && c.corpo().crianca()) && (c.povo() == null || c.povo().temNome(c.corpo(), nomes)) && (melhor == null || usos(c) < usos(melhor)))
				melhor = c;
		}
		return melhor;
	}

	private int usos(Carta c) {
		return usos.getOrDefault(c.nome(), 0);
	}

	// ---------------------------------------------------------------- quem vende

	/** @param corpo o que a banca dá à gente de sempre, pelo lugar dela */
	Pessoa vendedor(Oficio oficio, int corpo) {
		final Pessoa p = vendedores.get(oficio);
		return p != null ? p : new Pessoa(oficio, corpo, "", nomeDeSempre(oficio, corpo));
	}

	/** A vila escolhe um ponto da lista de nomes, e dali em diante cada ofício tem o seu. */
	private Component nomeDeSempre(Oficio oficio, int corpo) {
		return NomesDeGente.daLista(oficio, corpo, semente + oficio.ordinal());
	}

	// ---------------------------------------------------------------- quem mora

	/** O número da primeira pessoa deste lugar na fila da vila. */
	static int fila(ServerLevel mundo, BlockPos onde) {
		final StructureStart s = Vilas.comeco(mundo, onde);
		int n = 0;
		if (s != null)
			for (StructurePiece p : s.getPieces())
				if (p instanceof PoolElementStructurePiece e && e.getElement() instanceof SinglePoolElement peca) {
					final Matcher casa = CASA.matcher(peca.getTemplateLocation().getPath());
					if (!casa.find())
						continue;
					if (p.getBoundingBox().isInside(onde))
						return n;
					n += Integer.parseInt(casa.group(1));
				}
		return -DA_PRACA;
	}

	/** O aprendiz daqui (sem povo nenhum no jogo, um morador qualquer). */
	Pessoa aprendiz() {
		return morador(-DA_PRACA);
	}

	Pessoa morador(int fila) {
		final int lugar = Math.max(0, fila + DA_PRACA);
		while (moradores.size() <= lugar)
			moradores.add(entrar(moradores.size() - DA_PRACA));
		return moradores.get(lugar);
	}

	private Pessoa entrar(int fila) {
		final boolean fora = veioDeFora(Oficio.DE_BANCA.size() + DA_PRACA + fila);
		// a gente de sempre gasta os corpos do começo para o fim nas casas, e do fim para o começo na praça
		final int daVez = (int) Math.floorMod(semente + (fila < 0 ? -1 - DA_PRACA - fila : fila), (long) DE_SEMPRE.size());
		final boolean fotografa = naPraca > 1 && fila == naPraca - 1 - DA_PRACA; // criança não cuida do estúdio
		Carta c = escolher(fora ? deFora : dali, dali == DE_SEMPRE && !fora ? daVez : 0, fotografa);
		if (c == null || !(deUmPovo && cidade) && usos(c) >= TEM_DONO) { // antes de alguém ter o corpo de outro, vem mais gente do outro lado
			final Carta outra = escolher(fora ? dali : deFora, fora ? daVez : 0, fotografa);
			if (c == null || outra != null && usos(outra) < usos(c))
				c = outra;
		}
		usos.merge(c.nome(), fila < naPraca - DA_PRACA || fila >= 0 ? TEM_DONO : 0, Integer::sum);
		final Pessoa p = c.povo() == null ? new Pessoa(Oficio.MORADOR, c.deSempre(), "", NomesDeGente.novo(Oficio.MORADOR, c.deSempre(), semente + fila * 7919L, nomes))
				: c.povo().pessoa(Oficio.MORADOR, c.corpo(), semente + (Oficio.DE_BANCA.size() + DA_PRACA + fila) * 7L, nomes);
		// o primeiro da praça é o aprendiz. Quem estaria no lugar dele entrou na conta assim mesmo: as outras portas têm a gente que sempre tiveram
		return fila == -DA_PRACA && terra != null ? Aprendizes.pessoa(terra, semente, nomes) : p;
	}
}
