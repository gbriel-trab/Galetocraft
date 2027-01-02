package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.chefe.InsoneRegras;
import br.galetocraft.chefe.MutiraoRegras;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.CopaRegras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos;

import net.minecraft.util.RandomSource;

/**
 * Milhares de Rinhas com o motor de verdade (a Rinha de ensaio, sem mundo nem tela), para medir o equilíbrio entre as
 * espécies e quanto cada golpe vale. Não é teste: roda pelo terminal com ferramentas/simular_rinha.sh.
 * <ul>
 * <li>{@code especies [n]}: 1 contra 1 entre todas, com o kit automático; vitórias, rodadas e lutas de um golpe só;</li>
 * <li>{@code elementos [n]}: quanto vale cada elemento: todas as espécies, uma vez com cada um dos oito, contra o elenco de hoje;</li>
 * <li>{@code indomado [n]}: o jogador contra cada indomado com a IA do jogo (hábitos): vitórias do jogador e rodadas;</li>
 * <li>{@code mestre [n]}: um bando sorteado contra o trio de cada Mestre, com e sem a troca por desvantagem;</li>
 * <li>{@code golpes [n]}: quanto muda a chance de vitória se a primeira ação for o golpe (1 contra 1);</li>
 * <li>{@code bando [n]}: o mesmo em 3 contra 3 (trocas, armadilhas e curas da reserva);</li>
 * <li>{@code compadres [n]}: quanto o golpe que um compadre ensina muda a chance de vitória de cada espécie, ao lado do que
 *     ela já consegue sozinha com um Mestre;</li>
 * <li>{@code escada [n]}: a chance de um time razoável vencer o trio de cada degrau da escada do galinheiro;</li>
 * <li>{@code facanhas [n]}: de quantas em quantas vitórias sai cada façanha que vale nome de guerra;</li>
 * <li>{@code itens [n]}: quantos pontos de vitória cada comida, marmita e adereço dá contra adversário do mesmo nível;</li>
 * <li>{@code sangue [n]}: quanto o Sangue de quem cria no ninho pesa contra um do mato;</li>
 * <li>{@code chefes [n]}: a Lenda, os Donos, a casa e os donos das ruínas, com um bando comum e com um escolhido.</li>
 * </ul>
 */
final class SimuladorRinha {
	static final int NIVEL = Integer.getInteger("nivel", 50);

	private SimuladorRinha() {}

	// ------------------------------------------------------------------ quem luta

	static List<Golpe> kit(Especie e, int nivel) {
		return Aprendizado.get().equipados(e.numero(), nivel);
	}

	static Combatente galeto(Especie e, int nivel, RandomSource rnd, Golpe extra) {
		return new Combatente(e, Individuo.novo(e, rnd, nivel), null, extra);
	}

	/** O golpe que um bom jogador daria agora (a mesma conta de quem comanda o lado de lá: {@link Comandante}). */
	static Golpe melhor(Rinha r, Combatente atk, Combatente def) {
		return Comandante.melhor(r, atk, def);
	}

	/** Joga até o fim. {@code primeiro}: o golpe da primeira ação do galeto da frente (null = o melhor). */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida) {
		return lutar(r, primeiro, medida, false);
	}

	/** O jogador do ensaio também se cura quando está mal (a medida das façanhas; as de equilíbrio só atacam). */
	private static final ThreadLocal<Boolean> CURA = ThreadLocal.withInitial(() -> false);

	/** Contra a casa: o jogador do ensaio olha a janela, e não bate com a porta fechada? */
	private static final ThreadLocal<Boolean> LE_A_JANELA = ThreadLocal.withInitial(() -> true);

	/** O jogador do ensaio às vezes dá um golpe qualquer em vez do melhor: a sorte dele (null = nunca, nas medidas de equilíbrio). */
	private static final ThreadLocal<RandomSource> DESCUIDO = new ThreadLocal<>();
	private static final double CHANCE_DE_DESCUIDO = 0.3;

	/** Com {@code ia}, o adversário escolhe com a IA do jogo. */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida, boolean ia) {
		return lutar(r, primeiro, medida, ia, 60);
	}

	/** Passou de {@code limite} rodadas, conta como derrota. */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida, boolean ia, int limite) {
		if (!ia)
			r.escolhaAdv = x -> melhor(x, x.adv, x.meu());
		Golpe abre = primeiro;
		int espera = 0;
		final boolean comCura = CURA.get();
		while (r.venceu == null && r.turno() < limite) {
			if (trocaOuCome(r))
				continue;
			final Combatente m = r.meu();
			Golpe g = melhor(r, m, r.adv);
			if (comCura && m.hp <= m.hpMax * 0.35)
				for (Golpe c : m.golpes)
					if (Rinha.curaQuemUsa(c) && m.podeUsar(c) && r.motivo(c, m) == null && !c.id().equals(m.ultimoGolpe))
						g = c;
			if (r.chefe instanceof Chefes.Casa && LE_A_JANELA.get() && !r.chefe.age())
				g = m.golpes.stream().filter(c -> m.hp <= m.hpMax * 0.7 && Rinha.curaQuemUsa(c) && m.podeUsar(c) && r.motivo(c, m) == null && !c.id().equals(m.ultimoGolpe)).findFirst()
						.orElseGet(() -> m.golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow());
			if (DESCUIDO.get() != null && DESCUIDO.get().nextDouble() < CHANCE_DE_DESCUIDO) {
				final List<Golpe> da = m.golpes.stream().filter(x -> Rinha.ofensivo(x) && m.podeUsar(x) && r.motivo(x, m) == null).toList();
				if (!da.isEmpty())
					g = da.get(DESCUIDO.get().nextInt(da.size()));
			}
			if (abre != null && m == r.meus.get(0)) {
				if (m.podeUsar(abre) && r.motivo(abre, m) == null) {
					g = abre;
					abre = null;
				} else if (++espera > 4)
					abre = null;
			}
			r.acao(new RedeRinha.Acao("golpe", m.golpes.indexOf(g), 1, reserva(r), -1));
		}
		medida[0] += r.turno();
		return Boolean.TRUE.equals(r.venceu);
	}

	/** Antes do golpe: põe outro no lugar de quem caiu, ou come. Devolve se fez uma das duas coisas. */
	private static boolean trocaOuCome(Rinha r) {
		if (r.trocaObrigatoria()) {
			r.acao(new RedeRinha.Acao("troca", reserva(r), 0, 0, 0));
			return true;
		}
		final int melhor = r.trocaDeGraca() ? quemRecebe(r) : -1;
		if (melhor >= 0) {
			r.acao(new RedeRinha.Acao("troca", melhor, 0, 0, 0));
			return true;
		}
		final ItemDeRinha come = r.despensa.isEmpty() ? null : comeAgora(r);
		if (come != null)
			r.acao(new RedeRinha.Acao("item", come.ordinal(), 0, come.noBanco() ? quemRecebe(r, come) : 0, -1));
		return come != null;
	}

	/**
	 * A comida que um bom jogador daria agora, ou null: Broa com o Vigor na metade, Caldo se com o Fôlego cheio ele bateria mais
	 * forte, Chá contra o estado ruim. Nunca na hora em que um golpe já derruba.
	 */
	private static ItemDeRinha comeAgora(Rinha r) {
		final Combatente m = r.meu();
		final double agora = Comandante.dano(r, m, r.adv, melhor(r, m, r.adv));
		if (agora >= r.adv.hp)
			return null;
		for (ItemDeRinha c : r.despensa.keySet())
			if (r.comidaBloqueada(c) == null && switch (c) {
				case BROA_DE_FUBA -> m.hp * 2 <= m.hpMax;
				case CALDO_DE_CANA -> {
					final int antes = m.energia;
					m.energia = Regras.ENERGIA_MAX;
					final double cheio = Comandante.dano(r, m, r.adv, melhor(r, m, r.adv));
					m.energia = antes;
					yield cheio >= agora * 1.1;
				}
				case GENGIBRE -> {
					m.gengibre = true;
					final double deGraca = Comandante.dano(r, m, r.adv, melhor(r, m, r.adv));
					m.gengibre = false;
					yield deGraca >= agora * 1.1;
				}
				case SAIS_DE_CHEIRO -> true;
				case SOPA_DE_PEDRA -> {
					final Combatente ferido = r.meus.get(quemRecebe(r, c));
					yield ferido.hp * 2 <= ferido.hpMax;
				}
				// depois de um golpe de suporte, ou de um ataque bem mais fraco do que ele poderia dar
				case DISCO_RISCADO -> r.adv.golpes.stream().filter(g -> g.id().equals(r.adv.ultimoGolpe)).findFirst()
						.map(g -> Comandante.dano(r, r.adv, m, g) < 0.5 * Comandante.dano(r, r.adv, m, melhor(r, r.adv, m))).orElse(false);
				case LIMAO_EM_CONSERVA -> r.adv.mods.stream().mapToInt(x -> x.dano - x.recebido + x.esquiva + x.precisao + x.pct.values().stream().mapToInt(Integer::intValue).sum()).sum() > 0;
				case QUEBRA_QUEIXO -> r.adv.golpes.stream().anyMatch(g -> !Rinha.ofensivo(g) && !Combatente.concentracao(g) && g.id().equals(r.adv.ultimoGolpe));
				case TINTA_DE_LULA -> Comandante.dano(r, r.adv, m, melhor(r, r.adv, m)) >= 0.3 * m.hpMax;
				default -> m.estado != null;
			})
				return c;
		return null;
	}

	/** Dos que caíram, o de Vigor maior; dos feridos do banco, o que mais precisa. */
	private static int quemRecebe(Rinha r, ItemDeRinha item) {
		int quem = -1;
		for (int i = 0; i < r.meus.size(); i++) {
			final Combatente c = r.meus.get(i);
			if (c == r.meu() || c.vivo() == (item == ItemDeRinha.SAIS_DE_CHEIRO))
				continue;
			if (quem < 0 || (c.vivo() ? c.hpMax - c.hp > r.meus.get(quem).hpMax - r.meus.get(quem).hp : c.hpMax > r.meus.get(quem).hpMax))
				quem = i;
		}
		return Math.max(0, quem);
	}

	/** Chegou mais um, e a troca é de graça: quem do banco tem mais vantagem de elemento sobre ele do que quem está em campo; −1 = ninguém. */
	private static int quemRecebe(Rinha r) {
		int melhor = -1;
		double nota = r.vantagemDe(r.meu());
		for (int i = 0; i < r.meus.size(); i++)
			if (r.meus.get(i).vivo() && r.meus.get(i).hp > r.meus.get(i).hpMax * 0.25 && r.vantagemDe(r.meus.get(i)) > nota) {
				melhor = i;
				nota = r.vantagemDe(r.meus.get(i));
			}
		return melhor;
	}

	private static int reserva(Rinha r) {
		int melhor = -1;
		for (int i = 0; i < r.meus.size(); i++)
			if (r.meus.get(i) != r.meu() && r.meus.get(i).vivo() && (melhor < 0 || r.meus.get(i).hp > r.meus.get(melhor).hp))
				melhor = i;
		return melhor;
	}

	/** As adultas; com -Dformas=todas, também as primeiras formas, que são mais fracas de propósito e desmanchariam a média de todo mundo. */
	static List<Especie> especies() {
		if (!"todas".equals(System.getProperty("formas")))
			return DadosGaletocraft.get().adultas();
		final List<Especie> l = new ArrayList<>();
		for (int i = 1; i <= DadosGaletocraft.get().totalEspecies(); i++)
			l.add(DadosGaletocraft.get().especie(i));
		return l;
	}

	// ------------------------------------------------------------------ medidas

	static void medirEspecies(int n) {
		final List<Especie> es = especies();
		final double[][] v = new double[es.size()][es.size()];
		final double[] rodadas = new double[es.size()], relampago = new double[es.size()];
		final int so = Integer.getInteger("especie", 0); // mede uma espécie só contra todas
		IntStream.range(0, es.size()).filter(i -> so == 0 || i == so - 1).parallel().forEach(i -> {
			for (int j = 0; j < es.size(); j++) {
				int ganhou = 0;
				final RandomSource rnd = RandomSource.create(1000L * i + j);
				for (int k = 0; k < n; k++) {
					final int[] med = new int[1];
					final Rinha r = new Rinha(List.of(galeto(es.get(i), NIVEL, rnd, null)), List.of(galeto(es.get(j), NIVEL, rnd, null)), rnd, 0, false);
					if (lutar(r, null, med))
						ganhou++;
					rodadas[i] += med[0];
					if (med[0] <= 1)
						relampago[i]++;
				}
				v[i][j] = 100.0 * ganhou / n;
			}
		});
		System.out.println("espécie        | vitórias | rodadas | 1 rodada só | piores | melhores");
		for (int i = 0; i < es.size(); i++) {
			final int ii = i;
			if (so != 0 && i != so - 1)
				continue;
			double soma = 0;
			for (int j = 0; j < es.size(); j++)
				if (j != i)
					soma += v[i][j];
			final List<Integer> ord = IntStream.range(0, es.size()).filter(j -> j != ii).boxed().sorted(Comparator.comparingDouble(j -> v[ii][j])).toList();
			System.out.printf(Locale.ROOT, "%-14s | %5.1f | %4.2f | %4.0f%% | %s | %s%n", es.get(i).nome(), soma / (es.size() - 1),
					rodadas[i] / (n * es.size()), 100 * relampago[i] / (n * es.size()),
					ord.subList(0, 3).stream().map(j -> es.get(j).nome() + " " + Math.round(v[ii][j])).toList(),
					ord.subList(ord.size() - 3, ord.size()).stream().map(j -> es.get(j).nome() + " " + Math.round(v[ii][j])).toList());
		}
	}

	// ------------------------------------------------------------------ o torneio

	/** A mesma espécie sem passiva nenhuma: o motor não reconhece o nome dela. */
	private static Especie semPassiva(Especie e) {
		return new Especie(e.numero(), e.id(), e.nome(), e.raridade(), e.elementos(), e.atributosNivel50(), e.pesoKg(), "nenhuma", e.passiva(), e.alaPrincipal(),
				e.alaSecundaria(), e.probabilidadeMacho(), e.passivaDescricao(), e.habito(), e.formaAdulta());
	}

	/** Para experimentar antes de mudar a ficha: {@code -Dficha="alectarion:90/40/120/105/140/55;cocorak::osso_duro"} (atributos na ordem de {@link Atributo}, passiva). */
	private static Especie emProva(Especie e) {
		for (String f : System.getProperty("ficha", "").split(";")) {
			final String[] p = f.split(":");
			if (!p[0].equals(e.id()))
				continue;
			final EnumMap<Atributo, Integer> a = new EnumMap<>(e.atributosNivel50());
			if (!p[1].isEmpty())
				for (int i = 0; i < 6; i++)
					a.put(Atributo.values()[i], Integer.valueOf(p[1].split("/")[i]));
			return new Especie(e.numero(), e.id(), e.nome(), e.raridade(), e.elementos(), a, e.pesoKg(), p.length > 2 ? p[2] : e.passivaId(), e.passiva(), e.alaPrincipal(),
					e.alaSecundaria(), e.probabilidadeMacho(), e.passivaDescricao(), e.habito(), e.formaAdulta());
		}
		return e;
	}

	/**
	 * O torneio: todos contra todos, as primeiras formas também, de cinco jeitos. Sai uma linha por espécie, com ponto e vírgula:
	 * {@code duelo} (1 contra 1, os dois sempre com o golpe de maior efeito), {@code sem} (o mesmo duelo, ele sem a passiva),
	 * {@code abre} (ele abre com o golpe do kit que mais rende), {@code mato} (ele é o do mato, com o hábito dele), {@code bando}
	 * (3 contra 3, com dois sorteados), as rodadas do duelo e o duelo contra cada raridade. {@code quem}: só estas espécies, contra todas.
	 */
	static void medirTorneio(int n, List<String> quem) {
		final List<Especie> es = new ArrayList<>();
		for (int i = 1; i <= DadosGaletocraft.get().totalEspecies(); i++)
			es.add(emProva(DadosGaletocraft.get().especie(i)));
		final List<String> raridades = es.stream().map(Especie::raridade).distinct().toList();
		System.out.println("nivel;numero;id;raridade;duelo;sem;abre;golpe;mato;bando;rodadas;" + String.join(";", raridades) + ";piores;melhores");
		es.parallelStream().filter(e -> quem.isEmpty() || quem.contains(e.id())).map(e -> {
			final double[] contra = new double[es.size()], rod = new double[1];
			final double duelo = contraTodos(e, null, es, n, contra, rod), sem = contraTodos(semPassiva(e), null, es, n, null, null);
			double abre = duelo;
			String golpe = "-";
			for (Golpe g : kit(e, NIVEL)) {
				final double t = contraTodos(e, g, es, Math.max(4, n / 3), null, null);
				if (t > abre) {
					abre = t;
					golpe = g.nome();
				}
			}
			int mato = 0, bando = 0;
			final RandomSource rnd = RandomSource.create(900L + e.numero());
			for (Especie o : es)
				for (int k = 0; k < n; k++) {
					mato += lutar(new Rinha(List.of(galeto(o, NIVEL, rnd, null)), List.of(galeto(e, NIVEL, rnd, null)), rnd, 0, false), null, new int[1], true) ? 0 : 1;
					final List<Combatente> meus = new ArrayList<>(List.of(galeto(e, NIVEL, rnd, null))), deles = new ArrayList<>(List.of(galeto(o, NIVEL, rnd, null)));
					for (int q = 0; q < 2; q++) {
						meus.add(galeto(es.get(rnd.nextInt(es.size())), NIVEL, rnd, null));
						deles.add(galeto(es.get(rnd.nextInt(es.size())), NIVEL, rnd, null));
					}
					bando += lutar(new Rinha(meus, deles, rnd, 0, true), null, new int[1]) ? 1 : 0;
				}
			final StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%d;%d;%s;%s;%.1f;%.1f;%.1f;%s;%.1f;%.1f;%.2f", NIVEL, e.numero(), e.id(), e.raridade(), duelo, sem, abre, golpe,
					100.0 * mato / (n * es.size()), 100.0 * bando / (n * es.size()), rod[0]));
			for (String r : raridades)
				sb.append(String.format(Locale.ROOT, ";%.1f", IntStream.range(0, es.size()).filter(j -> es.get(j) != e && es.get(j).raridade().equals(r)).mapToDouble(j -> contra[j]).average().orElse(0)));
			final List<Integer> ord = IntStream.range(0, es.size()).filter(j -> es.get(j) != e).boxed().sorted(Comparator.comparingDouble(j -> contra[j])).toList();
			for (List<Integer> l : List.of(ord.subList(0, 4), ord.subList(ord.size() - 4, ord.size())))
				sb.append(';').append(String.join(", ", l.stream().map(j -> es.get(j).id() + " " + Math.round(contra[j])).toList()));
			return sb.toString();
		}).forEach(System.out::println);
	}

	/** Em %: quantas lutas este vence contra todos os outros. {@code contra} e {@code rodadas}, se vierem, ficam com o resultado de cada um e a duração. */
	private static double contraTodos(Especie e, Golpe abre, List<Especie> es, int n, double[] contra, double[] rodadas) {
		double soma = 0;
		for (int j = 0; j < es.size(); j++) {
			if (es.get(j).numero() == e.numero())
				continue;
			final RandomSource rnd = RandomSource.create(1000L * e.numero() + j);
			int ganhou = 0;
			for (int k = 0; k < n; k++) {
				final int[] med = new int[1];
				final Combatente eu = galeto(e, NIVEL, rnd, null);
				final Golpe g = abre == null ? null : eu.golpes.stream().filter(x -> x.id().equals(abre.id())).findFirst().orElse(null);
				ganhou += lutar(new Rinha(List.of(eu), List.of(galeto(es.get(j), NIVEL, rnd, null)), rnd, 0, false), g, med) ? 1 : 0;
				if (rodadas != null)
					rodadas[0] += med[0] / (double) (n * (es.size() - 1));
			}
			if (contra != null)
				contra[j] = 100.0 * ganhou / n;
			soma += 100.0 * ganhou / n;
		}
		return soma / (es.size() - 1);
	}

	/** Em %: quantos duelos esta espécie vence, neste nível, contra cada uma das outras, os dois sempre com o golpe de maior efeito. */
	static double duelos(String id, int nivel, int n) {
		final Especie e = DadosGaletocraft.get().especie(id);
		final List<Especie> outras = IntStream.rangeClosed(1, DadosGaletocraft.get().totalEspecies()).filter(i -> i != e.numero()).mapToObj(DadosGaletocraft.get()::especie).toList();
		return outras.parallelStream().mapToInt(o -> {
			final RandomSource rnd = RandomSource.create(1000L * e.numero() + o.numero());
			int ganhou = 0;
			for (int k = 0; k < n; k++)
				ganhou += lutar(new Rinha(List.of(galeto(e, nivel, rnd, null)), List.of(galeto(o, nivel, rnd, null)), rnd, 0, false), null, new int[1]) ? 1 : 0;
			return ganhou;
		}).sum() * 100.0 / (n * outras.size());
	}

	/** Esta espécie como se fosse só deste elemento, ela e os golpes dela. */
	private static Combatente comElemento(Especie e, Elemento el, RandomSource rnd) {
		final Especie outra = new Especie(e.numero(), e.id(), e.nome(), e.raridade(), List.of(el), e.atributosNivel50(), e.pesoKg(), e.passivaId(), e.passiva(), e.alaPrincipal(),
				e.alaSecundaria(), e.probabilidadeMacho(), e.passivaDescricao(), e.habito(), e.formaAdulta());
		final Combatente c = galeto(outra, NIVEL, rnd, null);
		c.golpes.replaceAll(g -> g.elemento() == null || g.elemento() == Elemento.NEUTRO ? g : new Golpe(g.especie(), g.grupo(), g.posicao(), g.id(), g.nome(), el, g.categoria(),
				g.poder(), g.energia(), g.efeito(), g.descricao(), g.estado(), g.chanceEstado(), g.efeitoNucleo()));
		return c;
	}

	/**
	 * Quanto vale cada elemento contra o elenco de hoje: o mesmo galeto, com os mesmos golpes, veste um elemento de cada vez. O que
	 * muda de uma linha para a outra é só a matriz (e o clima, que os golpes dele não ajudam mais).
	 */
	static void medirElementos(int n) {
		final List<Especie> es = especies();
		System.out.println("elemento   | vitórias | rodadas");
		for (Elemento el : Elemento.OITO) {
			final int[][] r = IntStream.range(0, es.size()).parallel().mapToObj(i -> {
				final int[] v = new int[2];
				for (int j = 0; j < es.size(); j++) {
					final RandomSource rnd = RandomSource.create(1000L * i + j);
					for (int k = 0; i != j && k < n; k++) {
						final int[] med = new int[1];
						v[0] += lutar(new Rinha(List.of(comElemento(es.get(i), el, rnd)), List.of(galeto(es.get(j), NIVEL, rnd, null)), rnd, 0, false), null, med) ? 1 : 0;
						v[1] += med[0];
					}
				}
				return v;
			}).toArray(int[][]::new);
			final double lutas = n * es.size() * (es.size() - 1.0);
			System.out.printf(Locale.ROOT, "%-10s | %5.1f | %4.2f%n", el.nome, 100 * java.util.Arrays.stream(r).mapToInt(v -> v[0]).sum() / lutas,
					java.util.Arrays.stream(r).mapToInt(v -> v[1]).sum() / lutas);
		}
	}

	/** O jogador (a política de sempre) contra o indomado com a IA do jogo: quantas vezes o jogador vence cada espécie. */
	static void medirIndomado(int n) {
		final List<Especie> es = especies();
		final double[] v = new double[es.size()], rodadas = new double[es.size()];
		IntStream.range(0, es.size()).parallel().forEach(j -> {
			final RandomSource rnd = RandomSource.create(500L + j);
			for (Especie minha : es)
				for (int k = 0; k < n; k++) {
					final int[] med = new int[1];
					final Rinha r = new Rinha(List.of(galeto(minha, NIVEL, rnd, null)), List.of(galeto(es.get(j), NIVEL, rnd, null)), rnd, 0, false);
					v[j] += lutar(r, null, med, true) ? 1 : 0;
					rodadas[j] += med[0];
				}
		});
		System.out.println("indomado       | jogador vence | rodadas");
		final double t = n * es.size();
		for (int j = 0; j < es.size(); j++)
			System.out.printf(Locale.ROOT, "%-14s | %5.1f | %4.2f%n", es.get(j).nome(), 100 * v[j] / t, rodadas[j] / t);
		System.out.printf(Locale.ROOT, "%-14s | %5.1f | %4.2f%n", "média", 100 * java.util.Arrays.stream(v).sum() / t / es.size(),
				java.util.Arrays.stream(rodadas).sum() / t / es.size());
	}

	/** Treino 3 × 3: um bando sorteado contra o trio de cada Mestre, com e sem a troca por desvantagem. */
	static void medirMestres(int n) {
		final List<Especie> es = especies();
		System.out.println("mestre           | jogador vence sem troca | com troca | trocas por treino");
		Aprendizado.get().mestres().parallelStream().map(m -> {
			final List<Especie> time = m.parceiros().isEmpty() ? es : m.parceiros().stream().map(DadosGaletocraft.get()::especie).toList();
			final int[] ganhou = new int[2], trocas = new int[1];
			for (int modo = 0; modo < 2; modo++) {
				final RandomSource rnd = RandomSource.create(31);
				for (int k = 0; k < n; k++) {
					final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
					for (int q = 0; q < 3; q++)
						meus.add(galeto(es.get(rnd.nextInt(es.size())), NIVEL, rnd, null));
					for (Especie e : br.galetocraft.mestre.Mestres.trio(m, time, es, rnd))
						deles.add(galeto(e, NIVEL, rnd, null));
					final Rinha r = new Rinha(meus, deles, RandomSource.create(k), 0, true);
					if (modo == 0)
						r.trocasDoMestre = Rinha.TROCAS_DO_MESTRE;
					ganhou[modo] += lutar(r, null, new int[1], true) ? 1 : 0;
					trocas[0] += modo == 0 ? 0 : r.trocasDoMestre;
				}
			}
			return String.format(Locale.ROOT, "%-16s | %5.1f | %5.1f | %4.2f", m.nome(), 100.0 * ganhou[0] / n, 100.0 * ganhou[1] / n, trocas[0] / (double) n);
		}).forEachOrdered(System.out::println);
	}

	/**
	 * Noite dos Mestres (cartão 23): três contra o trio de cada Mestre. Primeiro um bando sorteado, depois o de quem viu o trio e
	 * escolheu os três melhores entre {@code PLANTEL} galetos. Os dois só atacam; quem joga bem ainda troca, protege e se cura.
	 */
	static void medirNoite(int n) {
		final List<Especie> es = especies();
		final br.galetocraft.mestre.NoiteRegras regras = br.galetocraft.mestre.NoiteRegras.get();
		System.out.println("mestre e trio                                      | bando sorteado | time escolhido | rodadas");
		final double[] soma = new double[2];
		final List<Map.Entry<String, List<String>>> trios = new ArrayList<>();
		new TreeMap<>(regras.trios()).forEach((m, l) -> l.forEach(t -> trios.add(Map.entry(m, t))));
		trios.parallelStream().map(t -> {
			final int[] ganhou = new int[2], medida = new int[1];
			for (int modo = 0; modo < 2; modo++) {
				final RandomSource rnd = RandomSource.create(23);
				for (int k = 0; k < n; k++) {
					final List<Combatente> deles = t.getValue().stream().map(e -> regras.galeto(e, rnd)).map(g -> new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo(), null)).toList();
					final List<Especie> tenho = new ArrayList<>();
					for (int q = 0; q < (modo == 0 ? 3 : PLANTEL); q++)
						tenho.add(es.get(rnd.nextInt(es.size())));
					if (modo == 1)
						tenho.sort(Comparator.comparingDouble(e -> -vantagem(e, deles)));
					final List<Combatente> meus = new ArrayList<>(tenho.subList(0, 3).stream().map(e -> galeto(e, regras.nivel(), rnd, null)).toList());
					final Rinha r = new Rinha(meus, new ArrayList<>(deles), RandomSource.create(k), 0, true);
					r.comandante = Comandante.DA_NOITE;
					ganhou[modo] += lutar(r, null, medida, true) ? 1 : 0;
				}
			}
			synchronized (soma) {
				soma[0] += 100.0 * ganhou[0] / n / trios.size();
				soma[1] += 100.0 * ganhou[1] / n / trios.size();
			}
			return String.format(Locale.ROOT, "%-10s %-39s | %5.1f | %5.1f | %4.1f", t.getKey(), String.join(" ", t.getValue()), 100.0 * ganhou[0] / n, 100.0 * ganhou[1] / n, medida[0] / 2.0 / n);
		}).forEachOrdered(System.out::println);
		System.out.printf(Locale.ROOT, "média %.1f | %.1f     três seguidas, mais ou menos: %.1f | %.1f%n", soma[0], soma[1], Math.pow(soma[0] / 100, 3) * 100, Math.pow(soma[1] / 100, 3) * 100);
	}

	/** Um chefe para medir: quem ele é, em que nível, com que ajudante, sob que mote, e em que níveis o jogador chega. */
	private record Medido(String nome, int nivel, java.util.function.Function<RandomSource, List<Combatente>> deles, Mote mote, java.util.function.Supplier<Chefe> chefe, int... meus) {}

	private static java.util.function.Function<RandomSource, List<Combatente>> soEle(String especie, int nivel) {
		return rnd -> List.of(galeto(DadosGaletocraft.get().especie(especie), nivel, rnd, null));
	}

	/**
	 * Os chefes contra três do jogador: um bando comum (dois Caipiras e um mais raro) e os três melhores de {@code PLANTEL} para
	 * aquele chefe. O jogador do ensaio só ataca com o melhor golpe: quem troca, protege e se cura na hora certa vence mais.
	 */
	static void medirChefes(int n, List<String> so) {
		final List<Medido> todos = new ArrayList<>(List.of(
				new Medido("lenda", 80, soEle("quetzalcoco", 80), null, Chefes.Lenda::new, 60, 70, 80, 90, 100),
				new Medido("rei", 80, soEle("wukoco", 80), null, Chefes.Rei::new, 60, 70, 80, 90, 100),
				new Medido("nidharok", 80, soEle("nidharok", 80), null, Chefes.Abismo::new, 60, 70, 80, 90, 100),
				new Medido("casa", NIVEL, soEle("cabacoco", NIVEL), null, Chefes::casa, NIVEL),
				new Medido("casa sem ler", NIVEL, soEle("cabacoco", NIVEL), null, Chefes::casa, NIVEL)));
		for (DonosRegras.Dono d : DonosRegras.N.donos().values())
			todos.add(new Medido("dono " + d.especie(), d.nivel(), rnd -> d.time(rnd).stream().map(g -> new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo(), null)).toList(),
					d.mote(), () -> Chefes.dono(d.nome(), d.vigor()), IntStream.of(d.nivel() - 10, d.nivel(), d.nivel() + 10).filter(x -> x <= 100).toArray()));
		for (br.galetocraft.chefe.ChefoesRegras.Grau g : br.galetocraft.chefe.ChefoesRegras.N.graus()) {
			final List<Especie> podem = java.util.stream.StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(e -> !e.primeiraForma() && g.raridades().contains(e.raridade())).toList();
			todos.add(new Medido("chefao " + g.id(), g.nivel(), rnd -> List.of(galeto(podem.get(rnd.nextInt(podem.size())), g.nivel(), rnd, null)), null,
					() -> Chefes.chefao("chefão", g.vigor(), g.naRinha(), 1), Math.max(5, g.nivel() - 5), g.nivel(), g.nivel() + 5));
		}
		System.out.println("chefe              nível dele e do bando | bando comum | escolhido | e com comida | rodadas");
		todos.stream().filter(m -> so.isEmpty() || so.stream().anyMatch(m.nome()::startsWith)).forEach(m -> {
			for (int nivel : m.meus()) {
				final double[] v = new double[3], rodadas = new double[1];
				for (int modo = 0; modo < 3; modo++) {
					final int como = modo;
					final int[][] lutas = IntStream.range(0, n).parallel().mapToObj(k -> {
						LE_A_JANELA.set(!m.nome().endsWith("sem ler"));
						final RandomSource rnd = RandomSource.create(77_003L * k + 5);
						final List<Combatente> deles = new ArrayList<>(m.deles().apply(rnd));
						final List<Combatente> meus = new ArrayList<>(bandoContra(deles, como > 0, rnd).stream().map(e -> galeto(e, nivel, rnd, null)).toList());
						final Rinha r = new Rinha(meus, deles, rnd, 0, m.mote() != null, Textos.Lingua.PT, m.mote(), m.chefe().get());
						if (m.mote() != null)
							r.comandante = new Comandante(0.3, 0, 0);
						if (como == 2)
							for (ItemDeRinha c : List.of(ItemDeRinha.BROA_DE_FUBA, ItemDeRinha.CALDO_DE_CANA, ItemDeRinha.CHA_DE_BOLDO))
								r.despensa.put(c, 1);
						final int[] medida = new int[1];
						return new int[] { lutar(r, null, medida, true, 300) ? 1 : 0, medida[0] };
					}).toArray(int[][]::new);
					for (int[] l : lutas) {
						v[modo] += 100.0 * l[0] / n;
						rodadas[0] += l[1] / 3.0 / n;
					}
				}
				System.out.printf(Locale.ROOT, "%-18s %3d contra %3d       | %5.1f       | %5.1f     | %5.1f        | %4.1f%n", m.nome(), m.nivel(), nivel, v[0], v[1], v[2], rodadas[0]);
			}
		});
	}

	/**
	 * Uma ruína inteira: quatro moradores, um em cada luta, e o dono, com o Vigor que sobrou da luta de antes e duas comidas no máximo. Antes
	 * de cada uma há dois moradores para escolher: o bando comum pega qualquer um, o escolhido pega o melhor para ele.
	 *
	 * @param moram o nível dos moradores, em partes do nível do bando
	 * @param manda o do dono
	 * @param vigor o do dono, em galetos
	 */
	static void medirRuina(int n, double moram, double manda, double vigor, List<String> so) {
		System.out.printf(Locale.ROOT, "bando no %d: moradores no %d, dono no %d com Vigor %.1f%n", NIVEL, no(moram), no(manda), vigor);
		System.out.println("dono        | bando comum sem comer, comendo | escolhido sem comer, comendo | chegam ao dono (comum sem comer) | rodadas");
		final List<Especie> gente = especies().stream().filter(e -> List.of("Comum", "Raro").contains(e.raridade())).toList();
		for (String dono : List.of("cocorak", "esporoco", "cocorrego", "cocorion")) {
			if (!so.isEmpty() && !so.contains(dono))
				continue;
			final double[] v = new double[4], chega = new double[4], rodadas = new double[4];
			for (int modo = 0; modo < 4; modo++) {
				final boolean escolhe = modo >= 2, come = modo % 2 == 1;
				final int[][] visitas = IntStream.range(0, n).parallel().mapToObj(k -> visita(dono, gente, moram, manda, vigor, escolhe, come, RandomSource.create(91_003L * k + 7))).toArray(int[][]::new);
				for (int[] l : visitas) {
					v[modo] += 100.0 * l[0] / n;
					chega[modo] += 100.0 * l[1] / n;
					rodadas[modo] += (double) l[2] / n;
				}
			}
			System.out.printf(Locale.ROOT, "%-11s | %5.1f %5.1f | %5.1f %5.1f | %5.1f | %4.1f%n", dono, v[0], v[1], v[2], v[3], chega[0], rodadas[0]);
		}
	}

	/**
	 * O Mutirão: de 1 a 4 pessoas ao mesmo tempo contra o mesmo teimoso, cada uma com o seu bando, a cada rodada uma jogada de cada uma. O
	 * Embalo de uma dá +20 de Torcida às outras, e quem ficou sem galeto grita uma vez do feno para uma delas.
	 *
	 * @param vigor quantos galetos de Vigor cada pessoa põe na barra (0 = o de cada teimoso, em mutirao.json)
	 * @param atraso rodadas entre a chegada de uma pessoa e a da seguinte (0 = chegam juntas)
	 */
	static void medirMutirao(int n, double vigor, int atraso, List<String> so) {
		System.out.printf(Locale.ROOT, "todos no nível %d, uma pessoa a cada %d rodadas%n", NIVEL, atraso);
		System.out.println("teimoso     | 1 pessoa: comum escolhido comendo | 2 | 3 | 4 | rodadas de cada um (comum, 1 a 4)");
		final double[][] media = new double[4][3];
		final List<String> todos = MutiraoRegras.N.teimosos().keySet().stream().filter(e -> so.isEmpty() || so.contains(e)).toList();
		for (String teimoso : todos) {
			final StringBuilder linha = new StringBuilder(String.format(Locale.ROOT, "%-11s", teimoso)), fim = new StringBuilder(" |");
			for (int gente = 1; gente <= 4; gente++) {
				final int g = gente;
				linha.append(" |");
				for (int modo = 0; modo < 3; modo++) {
					final int como = modo;
					final int[][] l = IntStream.range(0, n).parallel().mapToObj(k -> mutirao(vigor > 0 ? new MutiraoRegras.Teimoso(teimoso, vigor) : MutiraoRegras.N.teimoso(teimoso), g, atraso, como > 0, como == 2, RandomSource.create(55_001L * k + 3))).toArray(int[][]::new);
					final double v = java.util.Arrays.stream(l).mapToInt(x -> x[0]).sum() * 100.0 / n;
					media[g - 1][modo] += v / todos.size();
					linha.append(String.format(Locale.ROOT, " %5.1f", v));
					if (modo == 0)
						fim.append(String.format(Locale.ROOT, " %4.1f", java.util.Arrays.stream(l).mapToInt(x -> x[1]).sum() / (double) (n * g)));
				}
			}
			System.out.println(linha.append(fim));
		}
		final StringBuilder m = new StringBuilder("média      ");
		for (double[] x : media)
			m.append(String.format(Locale.ROOT, " | %5.1f %5.1f %5.1f", x[0], x[1], x[2]));
		System.out.println(m);
	}

	/** {venceram, a soma das rodadas de cada um}. */
	private static int[] mutirao(MutiraoRegras.Teimoso teimoso, int gente, int atraso, boolean escolhe, boolean come, RandomSource rnd) {
		final MutiraoRegras.Barra barra = new MutiraoRegras.Barra();
		final List<Rinha> juntas = new ArrayList<>();
		final java.util.Set<Rinha> gritou = new java.util.HashSet<>();
		for (int rodada = 0; rodada < 400; rodada++) {
			if (juntas.size() < gente && rodada == juntas.size() * atraso || atraso == 0 && rodada == 0)
				do {
					barra.entra(MutiraoRegras.N.vigor(teimoso, NIVEL));
					final Combatente ele = galeto(DadosGaletocraft.get().especie(teimoso.especie()), NIVEL, rnd, null);
					final List<Combatente> meus = new ArrayList<>(bandoContra(List.of(ele), escolhe, rnd).stream().map(e -> galeto(e, NIVEL, rnd, null)).toList());
					final Chefe chefe = new Chefe(1) {
						@Override
						void aoEmbalar(Rinha r) {
							juntas.stream().filter(o -> o != r && o.venceu == null).forEach(o -> torcer(o, MutiraoRegras.N.torcida()));
						}
					};
					chefe.poco = barra;
					chefe.teimosia = Integer.getInteger("teimosia", MutiraoRegras.N.teimosia());
					final Rinha r = new Rinha(meus, new ArrayList<>(List.of(ele)), rnd, 0, true, Textos.Lingua.PT, null, chefe);
					r.comandante = new Comandante(0.3, 0, 0);
					if (come)
						for (ItemDeRinha c : List.of(ItemDeRinha.BROA_DE_FUBA, ItemDeRinha.CALDO_DE_CANA, ItemDeRinha.CHA_DE_BOLDO))
							r.despensa.put(c, 1);
					juntas.add(r);
				} while (atraso == 0 && juntas.size() < gente);
			for (Rinha r : juntas) {
				final int antes = r.turno();
				while (r.venceu == null && r.turno() == antes)
					if (!trocaOuCome(r))
						r.acao(new RedeRinha.Acao("golpe", r.meu().golpes.indexOf(melhor(r, r.meu(), r.adv)), 1, reserva(r), -1));
				if (Boolean.TRUE.equals(r.venceu))
					return new int[] { 1, juntas.stream().mapToInt(Rinha::turno).sum() };
				if (r.venceu != null && gritou.add(r))
					juntas.stream().filter(o -> o.venceu == null).findFirst().ifPresent(o -> torcer(o, Torcida.GRITO));
			}
			if (juntas.stream().allMatch(r -> r.venceu != null))
				break; // caíram todos os que estavam lá: ele cochila, e quem chegar depois já o encontra descansado
		}
		return new int[] { 0, juntas.stream().mapToInt(Rinha::turno).sum() };
	}

	/**
	 * O galo que não dorme: quanto uma pessoa cansa dele em cada Rinha, quantas ela precisa e como fica quando várias vêm, uma Rinha de cada vez.
	 * O que se tira não volta, e quem perde pode lutar de novo.
	 */
	static void medirInsone(int n) {
		final int teima = Integer.getInteger("teimosia", InsoneRegras.N.teimosia());
		System.out.printf(Locale.ROOT, "nível %d, Vigor %.0f (%.0f por pessoa a partir da terceira), teimosia %d%n", NIVEL, InsoneRegras.N.vigor(), InsoneRegras.N.porPessoa(), teima);
		for (int gente = 1; gente <= 4; gente++)
			for (int modo = 0; modo < 3; modo++) {
				final int g = gente, como = modo;
				final double[][] l = IntStream.range(0, n).parallel().mapToObj(k -> insone(g, teima, como > 0, como == 2, RandomSource.create(9000 + k))).toArray(double[][]::new);
				System.out.printf(Locale.ROOT, "%d pessoa(s) %-9s | Rinhas de cada uma %4.1f (de %.0f a %.0f) | rodadas em cada Rinha %4.1f (a maior %.0f) | por Rinha: barra cheia %.2f, no fim %.2f galetos%n", g,
						como == 0 ? "comum" : como == 1 ? "escolhido" : "comendo", media(l, 0) / g, menor(l, 0) / g, maior(l, 0) / g, media(l, 1) / media(l, 0), maior(l, 2), media(l, 3), media(l, 4));
			}
	}

	private static double media(double[][] l, int i) {
		return java.util.Arrays.stream(l).mapToDouble(x -> x[i]).average().orElse(0);
	}

	private static double menor(double[][] l, int i) {
		return java.util.Arrays.stream(l).mapToDouble(x -> x[i]).min().orElse(0);
	}

	private static double maior(double[][] l, int i) {
		return java.util.Arrays.stream(l).mapToDouble(x -> x[i]).max().orElse(0);
	}

	/** {Rinhas de todos, rodadas de todos, a Rinha mais longa, quanto saiu na primeira, quanto saiu na penúltima}. */
	private static double[] insone(int gente, int teimosia, boolean escolhe, boolean come, RandomSource rnd) {
		final double[] tirado = { 0 };
		final java.util.Set<Integer> lutaram = new java.util.HashSet<>();
		final Chefe.Poco barra = new Chefe.Poco() {
			@Override
			public double resta() {
				return Math.max(0, inteiro() - tirado[0]);
			}

			@Override
			public double inteiro() {
				return InsoneRegras.N.inteiro(lutaram.size());
			}

			@Override
			public void tirar(double galetos) {
				tirado[0] = Math.max(0, tirado[0] + galetos);
			}
		};
		double rodadas = 0, longa = 0, primeira = 0, ultima = 0;
		int rinhas = 0;
		while ((barra.resta() > 1e-6 || rinhas < gente) && rinhas < 200) {
			lutaram.add(rinhas % gente);
			final double antes = barra.resta();
			final Combatente ele = galeto(DadosGaletocraft.get().especie(InsoneRegras.N.especie()), NIVEL, rnd, null);
			final List<Combatente> meus = new ArrayList<>(bandoContra(List.of(ele), escolhe, rnd).stream().map(e -> galeto(e, NIVEL, rnd, null)).toList());
			final Chefe chefe = new Chefe(1) {};
			chefe.poco = barra;
			chefe.teimosia = teimosia;
			final Rinha r = new Rinha(meus, new ArrayList<>(List.of(ele)), rnd, 0, true, Textos.Lingua.PT, null, chefe);
			r.comandante = new Comandante(0.3, 0, 0);
			if (come)
				for (ItemDeRinha c : List.of(ItemDeRinha.BROA_DE_FUBA, ItemDeRinha.CALDO_DE_CANA, ItemDeRinha.CHA_DE_BOLDO))
					r.despensa.put(c, 1);
			while (r.venceu == null && r.turno() < 400)
				if (!trocaOuCome(r))
					r.acao(new RedeRinha.Acao("golpe", r.meu().golpes.indexOf(melhor(r, r.meu(), r.adv)), 1, reserva(r), -1));
			rinhas++;
			rodadas += r.turno();
			longa = Math.max(longa, r.turno());
			final double saiu = antes - barra.resta();
			if (rinhas == 1)
				primeira = saiu;
			if (barra.resta() > 1e-6)
				ultima = saiu;
		}
		return new double[] { rinhas, rodadas, longa, primeira, ultima };
	}

	private static void torcer(Rinha r, int pontos) {
		r.empurrar(pontos, "de fora");
		r.animarPeloGrito();
	}

	private static int no(double parte) {
		return Math.max(1, (int) Math.round(NIVEL * parte));
	}

	/** {venceu, chegou ao dono, rodadas}. As cinco lutas são uma Rinha só, como no jogo, e quem atende se escolhe antes da primeira. */
	private static int[] visita(String dono, List<Especie> gente, double moram, double manda, double vigor, boolean escolhe, boolean come, RandomSource rnd) {
		final Combatente ele = galeto(DadosGaletocraft.get().especie(dono), no(manda), rnd, null);
		final List<Combatente> meus = new ArrayList<>(bandoContra(List.of(ele), escolhe, rnd).stream().map(e -> galeto(e, NIVEL, rnd, null)).toList()), deles = new ArrayList<>();
		final List<Especie> hoje = new ArrayList<>(gente);
		java.util.Collections.shuffle(hoje, new java.util.Random(rnd.nextLong()));
		for (int luta = 0; luta < 4; luta++) {
			final Combatente um = galeto(hoje.get(2 * luta), no(moram), rnd, null), outro = galeto(hoje.get(2 * luta + 1), no(moram), rnd, null);
			deles.add(escolhe && meus.stream().mapToDouble(m -> vantagem(m.especie, List.of(outro)) - vantagem(m.especie, List.of(um))).sum() > 0 ? outro : um);
		}
		deles.add(ele);
		final Rinha r = new Rinha(meus, deles, rnd, 0, true, Textos.Lingua.PT, null, Chefes.daRuina(vigor), true);
		if (come)
			for (ItemDeRinha c : List.of(ItemDeRinha.BROA_DE_FUBA, ItemDeRinha.CALDO_DE_CANA, ItemDeRinha.CHA_DE_BOLDO))
				r.despensa.put(c, 1);
		final int[] medida = new int[1];
		final boolean venceu = lutar(r, null, medida, true, 1500);
		return new int[] { venceu ? 1 : 0, deles.subList(0, 4).stream().noneMatch(Combatente::vivo) ? 1 : 0, medida[0] };
	}

	/**
	 * O velho do Fim: a Rinha grande, de cinco contra cinco, em cada nível e sob cada mote, e o pedido de cada dia. No pedido, o time é o
	 * que a regra deixa levar, e só conta a vitória que cumpre o pedido.
	 *
	 * @param so "rinha", "motes" ou o nome de um pedido (vazio = tudo)
	 */
	static void medirVelho(int n, List<String> so) {
		final br.galetocraft.chefe.VelhoRegras v = br.galetocraft.chefe.VelhoRegras.N;
		final List<String> comecos = List.of("pirococo", "cocorrego", "esporoco", "cocorak", "cocorion", "cocorvolt");
		System.out.println("a Rinha grande          | bando comum | escolhido | rodadas (comum)");
		for (int nivel : new int[] { 70, 80, 90, 100 })
			for (int k = -1; k < v.motes().size(); k++) {
				final Mote mote = k < 0 ? null : v.motes().get(k);
				if (!so.isEmpty() && !(k < 0 ? so.contains("rinha") : so.contains("motes") && nivel >= 90))
					continue;
				final double[] da = new double[3];
				for (int modo = 0; modo < 2; modo++) {
					final boolean escolhe = modo == 1;
					final int[][] l = IntStream.range(0, n).parallel().mapToObj(i -> {
						final RandomSource rnd = RandomSource.create(51_007L * i + 3);
						final List<Combatente> deles = combatentes(v.time(comecos.get(i % 6), rnd));
						final List<Combatente> meus = new ArrayList<>(bandoContra(deles, escolhe, v.cabem(), v.cabem(), rnd).stream().map(e -> galeto(e, nivel, rnd, null)).toList());
						final Rinha r = new Rinha(meus, deles, rnd, 0, true, Textos.Lingua.PT, mote, null);
						r.comandante = Comandante.MESTRE;
						final int[] medida = new int[1];
						return new int[] { lutar(r, null, medida, true, 300) ? 1 : 0, medida[0] };
					}).toArray(int[][]::new);
					for (int[] x : l) {
						da[modo] += 100.0 * x[0] / n;
						da[2] += modo == 0 ? (double) x[1] / n : 0;
					}
				}
				System.out.printf(Locale.ROOT, "no %3d, %-15s | %5.1f       | %5.1f     | %4.1f%n", nivel, mote == null ? "sem mote" : mote.id(), da[0], da[1], da[2]);
			}
		System.out.println("o pedido do dia, no " + NIVEL + "  | bando comum | escolhido | venceu sem cumprir (comum) | rodadas (comum)");
		for (br.galetocraft.chefe.VelhoRegras.Pedido p : v.pedidos().values()) {
			if (!so.isEmpty() && !so.contains(p.id()) && !so.contains("pedidos"))
				continue;
			final double[] da = new double[4];
			for (int modo = 0; modo < 2; modo++) {
				final boolean escolhe = modo == 1;
				final int[][] l = IntStream.range(0, n).parallel().mapToObj(i -> pedido(v, p, i, escolhe)).toArray(int[][]::new);
				for (int[] x : l) {
					da[modo] += 100.0 * x[0] / n;
					if (modo == 0) {
						da[2] += 100.0 * (x[1] - x[0]) / n;
						da[3] += (double) x[2] / n;
					}
				}
			}
			System.out.printf(Locale.ROOT, "%-24s| %5.1f       | %5.1f     | %5.1f                      | %4.1f%n", p.id(), da[0], da[1], da[2], da[3]);
		}
	}

	/** {cumpriu, venceu, rodadas} de um pedido num dia qualquer. */
	private static int[] pedido(br.galetocraft.chefe.VelhoRegras v, br.galetocraft.chefe.VelhoRegras.Pedido p, int dia, boolean escolhe) {
		final RandomSource rnd = RandomSource.create(61_001L * dia + 11);
		final br.galetocraft.chefe.VelhoRegras.Dia g = v.galetos(p, 99, dia);
		final int dele = v.nivel(p, NIVEL);
		final List<Combatente> deles = combatentes(g.dele().stream().map(e -> br.galetocraft.chefe.VelhoRegras.galeto(e, dele, rnd)).toList());
		List<Combatente> meus;
		if (p.empresta())
			meus = combatentes(g.empresta().stream().map(e -> br.galetocraft.chefe.VelhoRegras.galeto(e, dele, rnd)).toList());
		else {
			// o Plantel de quem luta: a regra do dia corta quem não pode, e o sorteio tira a escolha
			List<Especie> tenho = new ArrayList<>();
			final List<Especie> caipiras = especies().stream().filter(e -> "Comum".equals(e.raridade())).toList();
			final List<Especie> raros = especies().stream().filter(e -> !"Comum".equals(e.raridade()) && !Regras.lendario(e.raridade())).toList();
			for (int q = 0; q < PLANTEL; q++) {
				final List<Especie> de = q % 3 == 0 && p.mote() != Mote.CAIPIRA ? raros : caipiras;
				tenho.add(de.get(rnd.nextInt(de.size())));
			}
			if (p.mesmo()) {
				final java.util.Map<br.galetocraft.dados.Elemento, List<Especie>> por = new java.util.HashMap<>();
				tenho.forEach(e -> e.elementos().forEach(x -> por.computeIfAbsent(x, k -> new ArrayList<>()).add(e)));
				final Comparator<List<Especie>> melhor = Comparator.comparingInt((List<Especie> l) -> Math.min(p.seus(), l.size()));
				tenho = por.values().stream().max(escolhe ? melhor.thenComparingDouble(l -> l.stream().mapToDouble(e -> vantagem(e, deles)).average().orElse(0)) : melhor).orElseThrow();
			}
			if (escolhe && !p.sorteia())
				tenho.sort(Comparator.comparingDouble(e -> -vantagem(e, deles)));
			meus = new ArrayList<>(tenho.stream().limit(p.seus()).map(e -> galeto(e, NIVEL, rnd, null)).toList());
		}
		final Rinha r = new Rinha(meus, deles, rnd, 0, true, Textos.Lingua.PT, p.mote(), null);
		r.comandante = Comandante.MESTRE;
		final int[] medida = new int[1];
		final boolean venceu = lutar(r, null, medida, true, 300);
		final boolean cumpriu = venceu && (p.rodadas() == 0 || medida[0] <= p.rodadas()) && (!p.emPe() || meus.stream().allMatch(Combatente::vivo));
		return new int[] { cumpriu ? 1 : 0, venceu ? 1 : 0, medida[0] };
	}

	/**
	 * A Copa dos Espantalhos: três lutas seguidas, cada uma com o seu mote, contra gente das vilas. "Comum" leva os mesmos três o tempo todo;
	 * "escolhido" olha quem vem e escolhe entre dez.
	 */
	static void medirCopa(int n) {
		final CopaRegras c = CopaRegras.N;
		final List<String> estilos = List.of("estepe", "nilo", "edo", "amanha", "kassena", "andes", "fazenda", "serra");
		System.out.println("a Copa, no " + NIVEL + "  | taça  | quartas | semi  | final | rodadas por luta | uma luta por conta (ms)");
		for (int modo = 0; modo < 2; modo++) {
			final boolean escolhe = modo == 1;
			final double[][] l = IntStream.range(0, n).parallel().mapToObj(i -> {
				final java.util.Random sorte = new java.util.Random(77_003L * i + 5);
				final RandomSource rnd = RandomSource.create(sorte.nextLong());
				final List<List<br.galetocraft.captura.EquipeTreinador.Guardado>> eles = br.galetocraft.vila.Competidores.chamar(estilos.get(i % estilos.size()), 7, sorte).stream()
						.map(x -> br.galetocraft.desafio.CopaRegras.time(x.galetos(), sorte)).toList();
				final List<Integer> ordem = new ArrayList<>(IntStream.range(0, 7).boxed().toList());
				java.util.Collections.shuffle(ordem, sorte);
				final List<Mote> motes = c.sortearMotes(sorte);
				final List<Especie> tenho = plantel(PLANTEL, rnd), comuns = List.of(tenho.get(0), tenho.get(1), tenho.get(2));
				final double[] x = new double[9]; // venceu cada fase, lutou cada fase, rodadas, tempo e quantas por conta
				int[] vivos = ordem.stream().mapToInt(o -> o).toArray(); // o 0 é o primeiro contra quem se luta; os outros se enfrentam dois a dois
				for (int fase = 0; fase < 3; fase++) {
					final int f = fase;
					final List<Combatente> deles = combatentes(CopaRegras.noNivel(eles.get(vivos[0]), NIVEL));
					final List<Especie> vao = new ArrayList<>(escolhe ? tenho : comuns);
					if (escolhe)
						vao.sort(Comparator.comparingDouble(e -> -vantagem(e, deles)));
					final Rinha r = new Rinha(new ArrayList<>(vao.stream().limit(3).map(e -> galeto(e, NIVEL, rnd, null)).toList()), deles, rnd, 0, true, Textos.Lingua.PT, motes.get(fase), null);
					r.comandante = c.fases().get(fase);
					final int[] medida = new int[1];
					x[3 + fase]++;
					final boolean venceu = lutar(r, null, medida, true, 300);
					x[6] += medida[0];
					if (!venceu)
						break;
					x[fase]++;
					final int[] antes = vivos;
					vivos = IntStream.range(0, (antes.length - 1) / 2).map(k -> {
						final int a = antes[1 + 2 * k], b = antes[2 + 2 * k];
						final long t = System.nanoTime();
						final boolean ganhou = Disputa.vence(CopaRegras.noNivel(eles.get(a), NIVEL), CopaRegras.noNivel(eles.get(b), NIVEL), motes.get(f), rnd);
						x[7] += (System.nanoTime() - t) / 1e6;
						x[8]++;
						return ganhou ? a : b;
					}).toArray();
				}
				return x;
			}).toArray(double[][]::new);
			final double[] s = new double[9];
			for (double[] x : l)
				for (int k = 0; k < 9; k++)
					s[k] += x[k];
			System.out.printf(Locale.ROOT, "bando %-10s | %5.1f | %5.1f   | %5.1f | %5.1f | %4.1f             | %4.1f%n", escolhe ? "escolhido" : "comum", 100 * s[2] / n, 100 * s[0] / s[3], 100 * s[1] / s[4],
					100 * s[2] / s[5], s[6] / (s[3] + s[4] + s[5]), s[7] / s[8]);
		}
	}

	/** O Trio do Papo Furado, um plano de cada vez e sem plano nenhum: a graça é perder com estilo, então quem luta ganha quase sempre. */
	static void medirTrio(int n, List<String> so) {
		System.out.println("o Trio, no " + NIVEL + "     | bando comum | escolhido | rodadas (comum)");
		for (int k = -1; k < Plano.values().length; k++) {
			final Plano plano = k < 0 ? null : Plano.values()[k];
			if (!so.isEmpty() && !so.contains(plano == null ? "sem" : plano.id()))
				continue;
			final double[] da = new double[3];
			for (int modo = 0; modo < 2; modo++) {
				final boolean escolhe = modo == 1;
				final int[][] l = IntStream.range(0, n).parallel().mapToObj(i -> {
					final RandomSource rnd = RandomSource.create(88_001L * i + 13);
					final List<Especie> eles = br.galetocraft.evento.TrioRegras.N.galetos().stream().map(DadosGaletocraft.get()::especie).toList();
					final List<Especie> meus = plano == Plano.FANTASIA ? plantel(3, rnd) : bandoContra(eles.stream().map(e -> galeto(e, NIVEL, rnd, null)).toList(), escolhe, 3, 3, rnd);
					final List<Combatente> deles = combatentes(br.galetocraft.evento.TrioRegras.N.time(plano, meus, NIVEL, rnd));
					final Rinha r = new Rinha(new ArrayList<>(meus.stream().map(e -> galeto(e, NIVEL, rnd, null)).toList()), deles, rnd, 0, true, Textos.Lingua.PT, plano == null ? null : plano.mote(),
							plano == null ? null : plano.chefe());
					r.comandante = br.galetocraft.evento.TrioRegras.N.comandante();
					final int[] medida = new int[1];
					return new int[] { lutar(r, null, medida, true, 300) ? 1 : 0, medida[0] };
				}).toArray(int[][]::new);
				for (int[] x : l) {
					da[modo] += 100.0 * x[0] / n;
					da[2] += modo == 0 ? (double) x[1] / n : 0;
				}
			}
			System.out.printf(Locale.ROOT, "%-18s | %5.1f       | %5.1f     | %4.1f%n", plano == null ? "sem plano" : plano.id(), da[0], da[1], da[2]);
		}
	}

	/** Um Plantel como o de quem joga: a cada três galetos, um mais raro que Caipira. */
	private static List<Especie> plantel(int quantos, RandomSource rnd) {
		final List<Especie> caipiras = especies().stream().filter(e -> "Comum".equals(e.raridade())).toList();
		final List<Especie> raros = especies().stream().filter(e -> !"Comum".equals(e.raridade()) && !Regras.lendario(e.raridade())).toList();
		final List<Especie> tenho = new ArrayList<>();
		for (int q = 0; q < quantos; q++) {
			final List<Especie> de = q % 3 == 0 ? raros : caipiras;
			tenho.add(de.get(rnd.nextInt(de.size())));
		}
		return tenho;
	}

	private static List<Combatente> combatentes(List<br.galetocraft.captura.EquipeTreinador.Guardado> l) {
		return new ArrayList<>(l.stream().map(g -> new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo(), null)).toList());
	}

	/** Dois Caipiras e um mais raro ou, se {@code escolhido}, os três melhores contra o primeiro destes, de um Plantel com a mesma mistura. */
	private static List<Especie> bandoContra(List<Combatente> deles, boolean escolhido, RandomSource rnd) {
		return bandoContra(deles, escolhido, 3, 1, rnd);
	}

	/** O mesmo com {@code quantos} galetos, escolhidos contra os {@code olha} primeiros. */
	private static List<Especie> bandoContra(List<Combatente> deles, boolean escolhido, int quantos, int olha, RandomSource rnd) {
		final List<Especie> tenho = plantel(escolhido ? PLANTEL : quantos, rnd);
		if (escolhido)
			tenho.sort(Comparator.comparingDouble(e -> -vantagem(e, deles.subList(0, Math.min(olha, deles.size())))));
		return tenho.subList(0, quantos);
	}

	/** Quantos galetos tem para escolher quem se preparou. */
	private static final int PLANTEL = 10;

	/** O quanto esta espécie bate forte neste time e quanto apanha dele. */
	private static double vantagem(Especie e, List<Combatente> deles) {
		double v = 0;
		for (Combatente d : deles) {
			v += e.elementos().stream().mapToDouble(x -> Regras.multiplicadorElemental(DadosGaletocraft.get(), x, d.especie)).max().orElse(1);
			v -= d.especie.elementos().stream().mapToDouble(x -> Regras.multiplicadorElemental(DadosGaletocraft.get(), x, e)).max().orElse(1);
		}
		return v;
	}

	/** Onde uma façanha é medida: um galeto contra um indomado, o bando contra um indomado e o bando contra um Mestre. */
	enum Lugar {
		SOZINHO("um contra o indomado"), BANDO("três contra o indomado"), MESTRE("três contra o Mestre");

		final String nome;

		Lugar(String nome) {
			this.nome = nome;
		}
	}

	/** Vitórias, vitórias com alguma façanha, quantas vezes cada uma aconteceu e quantas vezes ela seria o nome gritado. */
	record Facanhas(int vitorias, int comNome, int[] vezes, int[] escolhida) {}

	/** Joga n Rinhas neste lugar e conta as façanhas. O indomado nasce de 3 níveis abaixo a 1 acima, como no jogo. */
	static Facanhas facanhas(Lugar lugar, int nivel, int n, long semente) {
		CURA.set(true);
		final List<Especie> es = especies();
		final RandomSource rnd = RandomSource.create(semente);
		final int[] vezes = new int[Facanha.values().length], escolhida = new int[vezes.length];
		int vitorias = 0, comNome = 0;
		for (int k = 0; k < n; k++) {
			final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
			for (int q = 0; q < (lugar == Lugar.SOZINHO ? 1 : 3); q++)
				meus.add(galeto(es.get(rnd.nextInt(es.size())), Math.max(1, nivel - (q == 0 ? 0 : rnd.nextInt(6))), rnd, null));
			if (lugar == Lugar.MESTRE) {
				final List<Aprendizado.Mestre> mestres = Aprendizado.get().mestres();
				final Aprendizado.Mestre m = mestres.get(rnd.nextInt(mestres.size()));
				final List<Especie> time = m.parceiros().isEmpty() ? es : m.parceiros().stream().map(DadosGaletocraft.get()::especie).toList();
				for (Especie e : br.galetocraft.mestre.Mestres.trio(m, time, es, rnd))
					deles.add(galeto(e, nivel, rnd, null));
			} else
				deles.add(galeto(es.get(rnd.nextInt(es.size())), Math.clamp(nivel - 3 + rnd.nextInt(5), 1, 100), rnd, null));
			final Rinha r = new Rinha(meus, deles, rnd, rnd.nextInt(10) * 10, lugar == Lugar.MESTRE);
			if (lugar == Lugar.MESTRE)
				r.comandante = Comandante.MESTRE;
			if (!lutar(r, null, new int[1], true))
				continue;
			vitorias++;
			final java.util.EnumSet<Facanha> todas = java.util.EnumSet.noneOf(Facanha.class);
			for (Combatente c : meus)
				todas.addAll(r.feitos.de(c, meus, c == r.meu(), false));
			todas.forEach(f -> vezes[f.ordinal()]++);
			if (!todas.isEmpty()) {
				comNome++;
				escolhida[todas.iterator().next().ordinal()]++;
			}
		}
		CURA.set(false);
		return new Facanhas(vitorias, comNome, vezes, escolhida);
	}

	/**
	 * A chance de vencer o trio deste degrau da escada: um time razoável (um dos seis iniciais e dois do mato, todos no mesmo
	 * nível) nas mãos de quem acerta o golpe na maioria das vezes, mas não sempre, contra quem comanda ali.
	 */
	static double vitoriasNaEscada(int degrau, int nivel, int n) {
		return vitoriasNaEscada(degrau, new int[] { nivel, nivel, nivel }, nivel, n);
	}

	/** O mesmo com um time de níveis diferentes, contra o trio no nível que a escada dá para ele. */
	static double vitoriasNaEscada(int degrau, int[] niveis, int n) {
		final Especie qualquer = especies().get(0);
		return vitoriasNaEscada(degrau, niveis, br.galetocraft.desafio.TrioDaEscada.nivel(IntStream.of(niveis).mapToObj(nivel -> new br.galetocraft.captura.EquipeTreinador.Guardado(
				java.util.UUID.randomUUID(), qualquer.id(), Individuo.novo(qualquer, RandomSource.create(1), nivel))).toList()), n);
	}

	private static double vitoriasNaEscada(int degrau, int[] niveis, int nivelDeles, int n) {
		final List<Especie> es = especies(), doMato = es.stream().filter(e -> List.of("Comum", "Raro", "Épico").contains(e.raridade())).toList();
		final RandomSource rnd = RandomSource.create(1000L * degrau + niveis[0]);
		int venceu = 0;
		for (int k = 0; k < n; k++) {
			final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
			final List<Especie> time = new ArrayList<>(List.of(es.get(rnd.nextInt(6))));
			while (time.size() < 3) {
				final Especie e = doMato.get(rnd.nextInt(doMato.size()));
				if (!time.contains(e))
					time.add(e);
			}
			for (int i = 0; i < time.size(); i++)
				meus.add(galeto(time.get(i), niveis[i], rnd, null));
			br.galetocraft.desafio.TrioDaEscada.sortear(degrau, nivelDeles, rnd)
					.forEach(g -> deles.add(new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo(), null)));
			final Rinha r = new Rinha(meus, deles, RandomSource.create(k), 0, true);
			r.comandante = br.galetocraft.desafio.TrioDaEscada.comandante(degrau);
			DESCUIDO.set(rnd);
			venceu += lutar(r, null, new int[1], true) ? 1 : 0;
			DESCUIDO.remove();
		}
		return venceu / (double) n;
	}

	static void medirEscada(int n) {
		System.out.println("degrau | nível 8 | nível 15 | nível 30 | nível 50");
		IntStream.of(1, 2, 4, 5, 7, 8, 10, 11, 13, 15, 16, 18, 20, 25, 30, 40).parallel()
				.mapToObj(d -> String.format(Locale.ROOT, "%6d | %7.1f | %8.1f | %8.1f | %8.1f", d, 100 * vitoriasNaEscada(d, 8, n),
						100 * vitoriasNaEscada(d, 15, n), 100 * vitoriasNaEscada(d, 30, n), 100 * vitoriasNaEscada(d, 50, n)))
				.toList().forEach(System.out::println);
		System.out.println("time no degrau 30 | vence");
		for (int[] t : new int[][] { { 20, 20, 20 }, { 58, 1, 1 }, { 30, 20, 10 }, { 40, 10, 10 }, { 25, 20, 15 } }) {
			System.out.printf(Locale.ROOT, "%s | %.1f | só pela média seria %.1f%n", java.util.Arrays.toString(t), 100 * vitoriasNaEscada(30, t, n),
					100 * vitoriasNaEscada(30, t, (int) Math.round(IntStream.of(t).average().getAsDouble()), n));
		}
	}

	/** O que o jogador leva nesta medida: o agrado de cada galeto e a comida da mochila (uma de cada). */
	private record Cesta(String nome, ItemDeRinha agrado, List<ItemDeRinha> comidas) {
		Cesta(ItemDeRinha i) {
			this(i.id, i.agrado() ? i : null, i.agrado() ? List.of() : List.of(i));
		}
	}

	/**
	 * Quanto cada item muda a vitória, um contra um no mato e três contra três com um Mestre, sempre no mesmo nível. A Torcida
	 * passa de uma Rinha para a outra, como no jogo, e o Embalo sai assim que ela enche. Com {@code so}, só estes itens.
	 */
	static void medirItens(int n, List<String> so) {
		final List<Cesta> cestas = new ArrayList<>(List.of(new Cesta("nada", null, List.of())));
		for (ItemDeRinha i : ItemDeRinha.values())
			if (so.isEmpty() || so.contains(i.id))
				cestas.add(new Cesta(i));
		if (so.isEmpty())
			cestas.add(new Cesta("angu, broa e chá", ItemDeRinha.ANGU_REFORCADO, List.of(ItemDeRinha.CHA_DE_BOLDO, ItemDeRinha.BROA_DE_FUBA)));
		final int[] niveis = Integer.getInteger("nivel") == null ? new int[] { 12, 25, 50 } : new int[] { NIVEL };
		System.out.println("pontos de vitória a mais   | " + String.join(" | ", IntStream.range(0, niveis.length * 2)
				.mapToObj(i -> (i < niveis.length ? "mato " : "Mestre ") + niveis[i % niveis.length]).toList()));
		final double[] base = new double[niveis.length * 2];
		for (Cesta c : cestas) {
			final StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%-26s", c.nome()));
			for (int i = 0; i < base.length; i++) {
				final double v = vitorias(c, i >= niveis.length, niveis[i % niveis.length], n);
				if (c.nome().equals("nada"))
					base[i] = v;
				sb.append(String.format(Locale.ROOT, " | %5.1f (%+5.1f)", v, v - base[i]));
			}
			System.out.println(sb);
		}
	}

	/** Um Caipira contra cada uma das outras espécies (menos a Lenda), no mesmo nível, com e sem o Laço do Ninho: vitórias em 100. */
	static void medirLaco(int n) {
		final List<Especie> caipiras = especies().stream().filter(e -> Regras.caipira(e.raridade())).toList();
		final List<Especie> outros = especies().stream().filter(e -> !Regras.lendario(e.raridade())).toList();
		for (int nivel : Integer.getInteger("nivel") == null ? new int[] { 12, 25, 50, 80 } : new int[] { NIVEL }) {
			final double[] v = new double[2];
			for (int modo = 0; modo < 2; modo++) {
				final ItemDeRinha leva = modo == 0 ? null : ItemDeRinha.LACO_DO_NINHO;
				v[modo] = 100.0 * IntStream.range(0, caipiras.size() * outros.size()).parallel().map(i -> {
					int venceu = 0;
					for (int k = 0; k < n; k++) {
						final RandomSource rnd = RandomSource.create(31_013L * i + k);
						if (caipiras.get(i / outros.size()).id().equals(outros.get(i % outros.size()).id()))
							continue; // contra ele mesmo não conta
						final Combatente c = galeto(caipiras.get(i / outros.size()), nivel, rnd, null);
						c.agrado = leva;
						venceu += lutar(new Rinha(new ArrayList<>(List.of(c)), new ArrayList<>(List.of(galeto(outros.get(i % outros.size()), nivel, rnd, null))), rnd, 0, false), null, new int[1]) ? 1 : 0;
					}
					return venceu;
				}).sum() / (caipiras.size() * (outros.size() - 1) * n);
			}
			System.out.printf(Locale.ROOT, "nível %3d: Caipira contra os outros %5.1f | com o Laço %5.1f%n", nivel, v[0], v[1]);
		}
	}

	/** Este galeto com a soma de Sangue pedida, espalhada quase por igual (0 = sorteada como no mato). */
	private static Combatente comSangue(Especie e, int nivel, int soma, RandomSource rnd) {
		if (soma == 0)
			return galeto(e, nivel, rnd, null);
		final int[] s = new int[Atributo.values().length];
		for (int i = 0; i < s.length; i++)
			s[i] = soma / s.length + (i < soma % s.length ? 1 : 0);
		for (int k = 0; k < 12; k++) { // tira de um e põe no outro
			final int a = rnd.nextInt(s.length), b = rnd.nextInt(s.length), q = Math.min(rnd.nextInt(4), Math.min(s[a] - Individuo.SANGUE_MIN, Individuo.SANGUE_MAX - s[b]));
			s[a] -= q;
			s[b] += q;
		}
		final Individuo ele = Individuo.doOvo(s, Individuo.Sexo.FEMEA);
		ele.definirNivel(nivel);
		return new Combatente(e, ele, null, null);
	}

	/**
	 * Quanto o Sangue de quem cria pesa na Rinha: a soma dos seis (de 240) contra um do mato, da mesma espécie e contra todas; quantos níveis
	 * a mais o do mato precisa ter; e se ele ainda perde para quem tem o elemento certo.
	 */
	static void medirSangue(int n) {
		final List<Especie> es = especies();
		System.out.println("Sangue | mesma espécie | contra todas | do mato com +5 níveis | com +10 | com +15 | contra o elemento que o vence");
		for (int soma : new int[] { 0, 167, 200, 230, 240 }) {
			final double[] v = new double[6];
			for (int modo = 0; modo < v.length; modo++) {
				final int m = modo, mais = m >= 2 && m <= 4 ? 5 * (m - 1) : 0;
				final int[] r = IntStream.range(0, es.size() * es.size()).parallel().mapToObj(par -> {
					final Especie eu = es.get(par / es.size()), ele = es.get(par % es.size());
					final boolean serve = m == 1 ? eu != ele : m == 5 ? Regras.multiplicadorElemental(DadosGaletocraft.get(), ele.elementos().getFirst(), eu) > 1 : eu == ele;
					final int[] c = new int[2];
					for (int k = 0; serve && k < (m == 1 || m == 5 ? n : n * es.size()); k++) {
						final RandomSource rnd = RandomSource.create(900_001L * par + k);
						c[0] += lutar(new Rinha(List.of(comSangue(eu, NIVEL, soma, rnd)), List.of(galeto(ele, NIVEL + mais, rnd, null)), rnd, 0, false), null, new int[1]) ? 1 : 0;
						c[1]++;
					}
					return c;
				}).reduce(new int[2], (a, b) -> new int[] { a[0] + b[0], a[1] + b[1] });
				v[modo] = 100.0 * r[0] / Math.max(1, r[1]);
			}
			System.out.printf(Locale.ROOT, "%6s | %5.1f | %5.1f | %5.1f | %5.1f | %5.1f | %5.1f%n", soma == 0 ? "mato" : soma, v[0], v[1], v[2], v[3], v[4], v[5]);
		}
	}

	private static double vitorias(Cesta cesta, boolean mestre, int nivel, int n) {
		final List<Especie> es = especies();
		final List<Aprendizado.Mestre> mestres = Aprendizado.get().mestres();
		final int grupos = mestre ? mestres.size() : es.size(), cada = mestre ? n * es.size() / grupos : n;
		return 100.0 * IntStream.range(0, grupos).parallel().map(j -> {
			int venceu = 0, torcida = 0;
			for (int k = 0; k < cada; k++) {
				final RandomSource rnd = RandomSource.create(600_011L * j + k);
				final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
				for (int q = 0; q < (mestre ? 3 : 1); q++)
					meus.add(galeto(es.get(mestre ? rnd.nextInt(es.size()) : k % es.size()), nivel, rnd, null));
				if (mestre) {
					final Aprendizado.Mestre m = mestres.get(j);
					final List<Especie> time = m.parceiros().isEmpty() ? es : m.parceiros().stream().map(DadosGaletocraft.get()::especie).toList();
					for (Especie e : br.galetocraft.mestre.Mestres.trio(m, time, es, rnd))
						deles.add(galeto(e, nivel, rnd, null));
				} else
					deles.add(galeto(es.get(j), nivel, rnd, null));
				meus.forEach(c -> c.agrado = cesta.agrado());
				final Rinha r = new Rinha(meus, deles, rnd, torcida, mestre);
				cesta.comidas().forEach(c -> r.despensa.put(c, 1));
				if (mestre)
					r.comandante = Comandante.MESTRE;
				venceu += lutar(r, null, new int[1], true) ? 1 : 0;
				torcida = r.torcida(true).valor();
			}
			return venceu;
		}).sum() / (cada * grupos);
	}

	static void medirFacanhas(int n) {
		for (int nivel : new int[] { 12, 25, 50 }) {
			final Map<Lugar, Facanhas> m = new java.util.EnumMap<>(Lugar.class);
			java.util.Arrays.stream(Lugar.values()).parallel().map(l -> Map.entry(l, facanhas(l, nivel, n, 91L + nivel)))
					.toList().forEach(e -> m.put(e.getKey(), e.getValue()));
			System.out.println("nível " + nivel + ", % das vitórias     | " + String.join(" | ", m.keySet().stream().map(l -> l.nome).toList()));
			for (Facanha f : Facanha.values()) {
				final StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%-24s", f.id()));
				m.forEach((l, x) -> sb.append(String.format(Locale.ROOT, " | %5.1f (gritada %5.1f)", 100.0 * x.vezes()[f.ordinal()] / x.vitorias(),
						100.0 * x.escolhida()[f.ordinal()] / x.vitorias())));
				System.out.println(sb);
			}
			final StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%-24s", "alguma"));
			m.forEach((l, x) -> sb.append(String.format(Locale.ROOT, " | %5.1f (%d vitórias)", 100.0 * x.comNome() / x.vitorias(), x.vitorias())));
			System.out.println(sb);
		}
	}

	/** Um golpe da grade: quanto muda a vitória (em pontos) se a primeira ação for ele. */
	static void medirGolpes(int n, boolean bando) {
		final List<Especie> es = especies();
		final Map<String, String> linhas = new TreeMap<>();
		es.parallelStream().forEach(e -> {
			final List<Aprendizado.Item> itens = new ArrayList<>(Aprendizado.get().porNivel(e.numero()));
			itens.addAll(Aprendizado.get().porMestre(e.numero()));
			final double base = taxa(e, null, es, n * 3, bando);
			for (Aprendizado.Item it : itens) {
				if ("concentracao".equals(it.id()) || Boolean.getBoolean("apoios") && it.poder() != null) // -Dapoios=true: só os de apoio
					continue;
				final Golpe g = Aprendizado.golpe(e.numero(), it);
				final double t = taxa(e, g, es, n, bando);
				synchronized (linhas) {
					linhas.put(String.format("%02d %s", e.numero(), it.id()), String.format(Locale.ROOT, "%s;%s;%s;%s;%s;%s;%.1f;%.1f;%+.1f",
							e.nome(), it.id(), it.nome(), it.categoria(), it.poder() == null ? "-" : it.poder(), it.energia(), base, t, t - base));
				}
			}
		});
		System.out.println("especie;id;golpe;categoria;poder;folego;base;com;delta");
		linhas.values().forEach(System.out::println);
	}

	private static double taxa(Especie e, Golpe g, List<Especie> es, int n, boolean bando) {
		int ganhou = 0, total = 0;
		final RandomSource rnd = RandomSource.create(77L * e.numero());
		for (Especie o : es)
			for (int k = 0; k < n; k++) {
				final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
				meus.add(galeto(e, NIVEL, rnd, g));
				deles.add(galeto(o, NIVEL, rnd, null));
				if (bando)
					for (int q = 0; q < 2; q++) {
						meus.add(galeto(es.get(rnd.nextInt(es.size())), NIVEL, rnd, null));
						deles.add(galeto(es.get(rnd.nextInt(es.size())), NIVEL, rnd, null));
					}
				final Rinha r = new Rinha(meus, deles, rnd, 0, bando);
				Golpe abre = null;
				if (g != null)
					for (Golpe x : meus.get(0).golpes)
						if (x.id().equals(g.id()))
							abre = x;
				total++;
				if (lutar(r, abre, new int[1]))
					ganhou++;
			}
		return 100.0 * ganhou / total;
	}

	// ------------------------------------------------------------------ compadres de espiga

	/** Um golpe a mais no kit: quanto ele rende e de onde veio. */
	private record Ganho(Aprendizado.Item golpe, boolean deCompadre, double taxa) {}

	/**
	 * Para cada espécie, põe no kit cada golpe que um compadre pode ensinar e cada golpe que ela já aprende sozinha, no lugar
	 * do que menos faz falta. Peneira todos com poucas lutas e mede de novo, com n por adversário, os que mais mudaram.
	 */
	static void medirCompadres(int n) {
		final List<Especie> es = especies();
		final int classe = Integer.getInteger("classe", 2); // força máxima do golpe de compadre (Aprendizado.complexidade)
		System.out.println("espécie        | sem nada | melhor de Mestre | melhor de compadre (golpe, poder, vitórias)");
		es.parallelStream().map(e -> {
			final Aprendizado ap = Aprendizado.get();
			final List<String> sozinha = new ArrayList<>(ap.sabe(e.numero(), NIVEL, List.of()).stream().map(Aprendizado.Item::id).toList());
			final List<Ganho> peneira = new ArrayList<>();
			for (Aprendizado.Item i : ap.todos(br.galetocraft.texto.Textos.Lingua.PT)) {
				final Aprendizado.Item item = ap.item(i.id());
				final boolean deMestre = ap.porMestre(e.numero()).stream().anyMatch(m -> m.id().equals(i.id()));
				if (sozinha.contains(i.id()) || !deMestre && (item == null || item.exclusivo() || Aprendizado.complexidade(item) > classe))
					continue;
				peneira.add(new Ganho(item, !deMestre, comGolpe(e, item, es, Math.max(4, n / 8), 5)));
			}
			final double base = comGolpe(e, null, es, n, 9);
			final List<List<Ganho>> finais = new ArrayList<>();
			for (boolean compadre : new boolean[] { false, true })
				finais.add(peneira.stream().filter(g -> g.deCompadre() == compadre).sorted(Comparator.comparingDouble(Ganho::taxa).reversed()).limit(8)
						.map(g -> new Ganho(g.golpe(), compadre, comGolpe(e, g.golpe(), es, n, 9))).sorted(Comparator.comparingDouble(Ganho::taxa).reversed()).toList());
			final StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%-14s | %5.1f", e.nome(), base));
			for (List<Ganho> l : finais) {
				sb.append(" | ");
				for (Ganho g : l.subList(0, Math.min(l == finais.get(0) ? 2 : 5, l.size())))
					sb.append(String.format(Locale.ROOT, "%s %s%s %+.1f; ", g.golpe().nome(), g.golpe().elemento() == null ? "-" : g.golpe().elemento().nome,
								g.golpe().poder() == null ? "" : " " + g.golpe().poder(), g.taxa() - base));
			}
			return sb.toString();
		}).toList().forEach(System.out::println);
	}

	/** Vitórias da espécie contra todas com este golpe no kit (null = o kit de sempre). */
	private static double comGolpe(Especie e, Aprendizado.Item golpe, List<Especie> es, int n, long semente) {
		final List<Golpe> kit = new ArrayList<>(kit(e, NIVEL).stream().filter(g -> !Combatente.concentracao(g)).toList());
		final boolean ataque = golpe != null && golpe.poder() != null && golpe.poder() > 0;
		if (golpe != null && kit.size() >= Individuo.VAGAS_GOLPES) {
			// sai o suporte, se entra suporte; senão, o ataque mais fraco
			final Golpe sai = kit.stream().min(Comparator.comparingDouble(g -> !Rinha.ofensivo(g) ? ataque ? 1000 : 0
					: g.poder() * (e.elementos().contains(g.elemento()) ? 1.2 : 1))).orElseThrow();
			kit.remove(sai);
		}
		final List<String> ids = new ArrayList<>(kit.stream().map(Golpe::id).toList());
		if (golpe != null)
			ids.add(golpe.id());
		int ganhou = 0;
		final RandomSource rnd = RandomSource.create(semente * e.numero());
		for (Especie o : es)
			for (int k = 0; k < n; k++) {
				final Individuo ind = Individuo.novo(e, rnd, NIVEL);
				if (golpe != null)
					ind.aprenderComCompadre(golpe.id(), "");
				ind.escolherGolpes(ids);
				final Combatente meu = new Combatente(e, ind, null, null);
				final Golpe abre = golpe == null || ataque ? null : meu.golpes.stream().filter(g -> g.id().equals(golpe.id())).findFirst().orElse(null);
				ganhou += lutar(new Rinha(List.of(meu), List.of(galeto(o, NIVEL, rnd, null)), rnd, 0, false), abre, new int[1], true) ? 1 : 0;
			}
		return 100.0 * ganhou / (n * es.size());
	}

	/** Liga os registros do Minecraft (partículas, sons): o motor cita alguns ao narrar, mesmo sem mundo. */
	static void ligarRegistros() {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
	}

	public static void main(String[] a) {
		ligarRegistros();
		final int n = a.length > 1 ? Integer.parseInt(a[1]) : 100;
		switch (a.length > 0 ? a[0] : "especies") {
			case "especies" -> medirEspecies(n);
			case "torneio" -> medirTorneio(n, List.of(a).subList(Math.min(2, a.length), a.length));
			case "elementos" -> medirElementos(n);
			case "indomado" -> medirIndomado(n);
			case "mestre" -> medirMestres(n);
			case "noite" -> medirNoite(n);
			case "golpes" -> medirGolpes(n, false);
			case "bando" -> medirGolpes(n, true);
			case "escada" -> medirEscada(n);
			case "facanhas" -> medirFacanhas(n);
			case "compadres" -> medirCompadres(n);
			case "laco" -> medirLaco(n);
			case "sangue" -> medirSangue(n);
			case "ruina" -> medirRuina(n, Double.parseDouble(System.getProperty("moram", "0.8")), Double.parseDouble(System.getProperty("manda", "0.9")), Double.parseDouble(System.getProperty("vigor", "3")), List.of(a).subList(Math.min(2, a.length), a.length));
			case "mutirao" -> medirMutirao(n, Double.parseDouble(System.getProperty("vigor", "0")), Integer.getInteger("atraso", 0),
					List.of(a).subList(Math.min(2, a.length), a.length));
			case "insone" -> medirInsone(n);
			case "copa" -> medirCopa(n);
			case "trio" -> medirTrio(n, List.of(a).subList(Math.min(2, a.length), a.length));
			case "velho" -> medirVelho(n, List.of(a).subList(Math.min(2, a.length), a.length));
			case "chefes" -> medirChefes(n, List.of(a).subList(Math.min(2, a.length), a.length));
			case "itens" -> medirItens(n, List.of(a).subList(Math.min(2, a.length), a.length));
			default -> throw new IllegalArgumentException(a[0]);
		}
	}
}
