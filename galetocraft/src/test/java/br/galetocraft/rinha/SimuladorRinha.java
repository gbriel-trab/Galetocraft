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
 * <li>{@code bando [n]}: o mesmo em 3 contra 3 (trocas, armadilhas e curas da reserva).</li>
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

	/** Com {@code ia}, o adversário escolhe com a IA do jogo. */
	static boolean lutar(Rinha r, Golpe primeiro, int[] medida, boolean ia) {
		if (!ia)
			r.escolhaAdv = x -> melhor(x, x.adv, x.meu());
		Golpe abre = primeiro;
		int espera = 0;
		while (r.venceu == null && r.turno() < 60) {
			if (r.trocaObrigatoria()) {
				r.acao(new RedeRinha.Acao("troca", reserva(r), 0, 0, 0));
				continue;
			}
			final Combatente m = r.meu();
			Golpe g = melhor(r, m, r.adv);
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
			case "golpes" -> medirGolpes(n, false);
			case "bando" -> medirGolpes(n, true);
			default -> throw new IllegalArgumentException(a[0]);
		}
	}
}
