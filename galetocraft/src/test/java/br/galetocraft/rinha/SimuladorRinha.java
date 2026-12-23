package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;

import net.minecraft.util.RandomSource;

/**
 * Milhares de Rinhas com o motor de verdade (a Rinha de ensaio, sem mundo nem tela), para medir o equilíbrio entre as
 * espécies e quanto cada golpe vale. Não é teste: roda pelo terminal com ferramentas/simular_rinha.sh.
 * <ul>
 * <li>{@code especies [n]}: 1 contra 1 entre todas, com o kit automático; vitórias, rodadas e lutas de um golpe só;</li>
 * <li>{@code indomado [n]}: o jogador contra cada indomado com a IA do jogo (hábitos): vitórias do jogador e rodadas;</li>
 * <li>{@code mestre [n]}: um bando sorteado contra o trio de cada Mestre, com e sem a troca por desvantagem;</li>
 * <li>{@code golpes [n]}: quanto muda a chance de vitória se a primeira ação for o golpe (1 contra 1);</li>
 * <li>{@code bando [n]}: o mesmo em 3 contra 3 (trocas, armadilhas e curas da reserva);</li>
 * <li>{@code compadres [n]}: quanto o golpe que um compadre ensina muda a chance de vitória de cada espécie, ao lado do que
 *     ela já consegue sozinha com um Mestre;</li>
 * <li>{@code facanhas [n]}: de quantas em quantas vitórias sai cada façanha que vale nome de guerra.</li>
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

	/** Dano esperado do golpe agora, com as regras que mais pesam (condições, clima, acertos, bônus). */
	static double dano(Rinha r, Combatente atk, Combatente def, Golpe g) {
		if (!Rinha.ofensivo(g))
			return 0;
		final JsonObject regras = Suportes.get().ataque(g.id());
		final boolean fisico = "fisico".equals(g.categoria());
		final boolean corpo = regras != null && regras.has("usa_defesa"), atravessa = regras != null && regras.has("ignora_protecao");
		final int a = atk.atrEfetivo(corpo ? Atributo.DEFESA_FISICA : fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO);
		final int df = def.atrEfetivo(Atributo.DEFESA_FISICA, atravessa), dm = def.atrEfetivo(Atributo.DEFESA_MAGICA, atravessa);
		double d = regras != null && regras.has("defesa_fraca") ? Math.min(df, dm) : fisico ? df : dm;
		if (regras != null && regras.has("ignora_defesa_se")) {
			final JsonObject i = regras.getAsJsonObject("ignora_defesa_se");
			if (!i.has("se") || MotorSuporte.condicao(i.getAsJsonObject("se"), atk, def, r.campo))
				d *= 1 - i.get("fracao").getAsDouble();
		}
		final DadosGaletocraft dados = DadosGaletocraft.get();
		atk.folegoGasto = atk.custo(g);
		double v = Regras.danoElemental(Regras.danoBasico(MotorSuporte.poder(g, atk), a, (int) d,
				Regras.fatorNivel(dados, atk.individuo.nivel())), Regras.multiplicadorElemental(dados, g.elemento(), def.especie));
		v *= 1 + r.campo.bonusDano(g.elemento());
		v *= 1 + MotorSuporte.danoExtra(g, atk, def, r.campo) / 100.0;
		if (regras != null && regras.has("vigor_perdido"))
			v *= 1 + regras.get("vigor_perdido").getAsDouble() / 100 * (1 - atk.hp / (double) atk.hpMax);
		v *= (1 + atk.danoCausado(fisico) / 100.0) * (1 + def.danoRecebido(fisico, atravessa) / 100.0);
		if ("Queimadura".equals(atk.estado))
			v *= 1 - Regras.QUEIMADURA_DANO;
		double acertos = 1;
		if (regras != null && regras.has("sequencia")) {
			acertos = 0;
			double p = 1;
			for (JsonElement s : regras.getAsJsonArray("sequencia"))
				acertos += p *= s.getAsDouble();
		} else if (regras != null && regras.has("acertos"))
			acertos = 1 + (regras.get("acertos").getAsInt() - 1) * (regras.has("fracao_segundo") ? regras.get("fracao_segundo").getAsDouble() : 1);
		else if (regras != null && regras.has("acertos_se")
				&& MotorSuporte.condicao(regras.getAsJsonObject("acertos_se").getAsJsonObject("se"), atk, def, r.campo))
			acertos = 1 + (regras.getAsJsonObject("acertos_se").has("fracao_segundo") ? regras.getAsJsonObject("acertos_se").get("fracao_segundo").getAsDouble() : 1);
		return v * acertos;
	}

	/** O golpe de mais dano que dá para pagar; se algum já derruba, o mais barato deles. Sem fôlego, Concentração. */
	static Golpe melhor(Rinha r, Combatente atk, Combatente def) {
		Golpe m = null, conc = null;
		double mv = 0;
		for (Golpe g : atk.golpes) {
			if (Combatente.concentracao(g))
				conc = g;
			if (!Rinha.ofensivo(g) || !atk.podeUsar(g) || r.motivo(g, atk) != null)
				continue;
			final double v = dano(r, atk, def, g);
			final boolean derruba = v >= def.hp, mDerruba = m != null && mv >= def.hp;
			if (m == null || derruba && (!mDerruba || custo(g) < custo(m)) || !derruba && !mDerruba && v > mv) {
				m = g;
				mv = v;
			}
		}
		return m != null ? m : conc;
	}

	private static int custo(Golpe g) {
		return g.energia() == null ? 0 : g.energia();
	}

	/** Joga até o fim. {@code primeiro}: o golpe da primeira ação do galeto da frente (null = o melhor). */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida) {
		return lutar(r, primeiro, medida, false);
	}

	/** O jogador do ensaio também se cura quando está mal (a medida das façanhas; as de equilíbrio só atacam). */
	private static final ThreadLocal<Boolean> CURA = ThreadLocal.withInitial(() -> false);

	/** Com {@code ia}, o adversário escolhe com a IA do jogo. */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida, boolean ia) {
		if (!ia)
			r.escolhaAdv = x -> melhor(x, x.adv, x.meu());
		Golpe abre = primeiro;
		int espera = 0;
		final boolean comCura = CURA.get();
		while (r.venceu == null && r.turno() < 60) {
			if (r.trocaObrigatoria()) {
				r.acao(new RedeRinha.Acao("troca", reserva(r), 0, 0, 0));
				continue;
			}
			final Combatente m = r.meu();
			Golpe g = melhor(r, m, r.adv);
			if (comCura && m.hp <= m.hpMax * 0.35)
				for (Golpe c : m.golpes)
					if (Rinha.curaQuemUsa(c) && m.podeUsar(c) && r.motivo(c, m) == null && !c.id().equals(m.ultimoGolpe))
						g = c;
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

	private static int reserva(Rinha r) {
		int melhor = -1;
		for (int i = 0; i < r.meus.size(); i++)
			if (r.meus.get(i) != r.meu() && r.meus.get(i).vivo() && (melhor < 0 || r.meus.get(i).hp > r.meus.get(melhor).hp))
				melhor = i;
		return melhor;
	}

	private static List<Especie> especies() {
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
	 * Noite dos sete (cartão 23): três contra o trio de cada Mestre. Primeiro um bando sorteado, depois o de quem viu o trio e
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
				if ("concentracao".equals(it.id()))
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
			case "indomado" -> medirIndomado(n);
			case "mestre" -> medirMestres(n);
			case "noite" -> medirNoite(n);
			case "golpes" -> medirGolpes(n, false);
			case "bando" -> medirGolpes(n, true);
			case "facanhas" -> medirFacanhas(n);
			case "compadres" -> medirCompadres(n);
			default -> throw new IllegalArgumentException(a[0]);
		}
	}
}
