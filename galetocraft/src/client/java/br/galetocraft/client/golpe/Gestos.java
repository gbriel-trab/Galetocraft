package br.galetocraft.client.golpe;

import java.util.Set;

import br.galetocraft.dados.Efeitos.Gesto;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O vocabulário das receitas (ferramentas/efeitos_golpes.py). Cada gesto acontece numa hora: o preparo e o caminho são marcados
 * quando o golpe começa e terminam na batida; o resto acontece quando ele bate. Medidas em "portes" (o tamanho de quem leva).
 */
final class Gestos {
	/** O que acontece antes da batida: o preparo de quem bate e o caminho até quem leva. */
	static final Set<String> ANTES = Set.of("carga", "orbe", "circulo", "aura", "rastro", "arma", "mira", "ceu", "notas",
			"atira", "sopro", "feixe", "chicote", "corre", "brota", "cai", "aneis", "rajada", "golpe", "tornado", "bando");
	/** O que acontece na batida e depois dela. */
	static final Set<String> DEPOIS = Set.of("estrela", "corte", "garra", "espalha", "anel", "estouro", "racha", "picos", "coluna", "gira", "prende", "raio", "arcos",
			"gruda", "nuvem", "chove", "selo", "ondula", "suga", "escudo", "setas", "cura", "orbita", "armadilha", "arena", "banho", "acende", "abre");

	private static final Vec3 CIMA = new Vec3(0, 1, 0);
	/** Quantos ticks um escudo fica fechado em cima dele antes de descer e deixar o galeto aparecer. */
	private static final int FECHADO = 10;

	private Gestos() {}

	private static String tinta(Cena c, Gesto g) {
		return g.opcoes().getOrDefault("p", c.receita.paleta());
	}

	private static String miudo(Cena c, Gesto g) {
		return g.opcoes().getOrDefault("m", c.receita.miudo());
	}

	/** Em quem este gesto acontece: "em:eu" ou "em:ele". */
	private static GaloEntity em(Cena c, Gesto g, GaloEntity padrao) {
		final String q = g.opcoes().get("em");
		return q == null ? padrao : q.equals("eu") ? c.eu : c.ele;
	}

	/** Pedra, areia, barro e madeira têm a luz do lugar; o resto brilha. */
	private static Peca natural(Peca t, String paleta) {
		return Set.of("terra", "areia", "lodo", "madeira", "cinza", "porcelana").contains(paleta) ? t.apagada() : t;
	}

	/** Um miúdo do jeito que ele se move: pedra cai, folha balança, brasa sobe. */
	private static Peca solto(Cena c, String qual, String paleta, Vec3 onde, Vec3 v, double tam) {
		final Peca t = natural(c.pinta(qual, paleta, onde), paleta).anda(v);
		final Vec3 gira = c.qualquer();
		switch (qual) {
			case "pedra", "rebite", "caquinho", "cristal", "barro" -> t.tam(tam, tam * 0.7).vive(16 + c.rnd.nextInt(10)).peso(1.5, 0.96).solida().tomba(gira, c.sorte(0, 6), c.sorte(0.2, 0.5)).quadro(c.rnd.nextInt(2));
			case "gota" -> t.tam(tam, tam * 0.6).vive(12 + c.rnd.nextInt(8)).peso(1.3, 0.96).tomba(gira, 0, 0.12);
			case "folha", "petala", "pena", "confete" -> t.tam(tam, tam * 0.8).vive(22 + c.rnd.nextInt(14)).peso(0.28, 0.9).tomba(gira, c.sorte(0, 6), c.sorte(0.1, 0.26)).quadro(c.rnd.nextInt(2));
			case "brasa", "polen", "sombrinha", "coracao" -> t.tam(tam, tam * 0.3).vive(16 + c.rnd.nextInt(12)).peso(-0.16, 0.9).laco(3).tomba(gira, c.sorte(0, 6), 0.2);
			case "areia" -> t.tam(tam, tam * 0.7).vive(14 + c.rnd.nextInt(10)).peso(0.35, 0.92).tomba(gira, c.sorte(0, 6), 0.2);
			case "risco", "espinho" -> t.tam(tam, tam * 0.7).vive(7 + c.rnd.nextInt(4)).peso(0, 0.86).eixo(v);
			case "faisca" -> t.tam(tam, tam * 0.4).vive(6 + c.rnd.nextInt(5)).peso(0.1, 0.84).laco(2).tomba(gira, c.sorte(0, 6), 0.4);
			case "nota" -> t.tam(tam, tam).vive(18 + c.rnd.nextInt(8)).peso(-0.1, 0.9).quadro(c.rnd.nextInt(2)).olha().rolo(c.sorte(0, 6), 0);
			case "bolha" -> t.tam(tam * 0.6, tam).vive(14 + c.rnd.nextInt(10)).peso(-0.22, 0.9);
			case "fumaca" -> t.tam(tam, tam * 1.8).vive(14 + c.rnd.nextInt(8)).peso(-0.06, 0.88).beiras(2, 8).tomba(gira, c.sorte(0, 6), 0.06).quadro(c.rnd.nextInt(3));
			default -> t.tam(tam, tam * 0.5).vive(12 + c.rnd.nextInt(8)).peso(0.02, 0.9).tomba(gira, c.sorte(0, 6), 0.16).laco(4);
		}
		return t;
	}

	private static double fino(Cena c, GaloEntity g) {
		return 0.05 + 0.05 * c.corpo(g);
	}

	// ------------------------------------------------------------------ antes da batida

	static void comecar(Cena c, Gesto g) {
		final String p = tinta(c, g), m = miudo(c, g);
		final int T = c.bate, agora = c.t;
		final double k = g.numero("t", 1), u = c.porte() * k, meu = c.corpo(c.eu) * k;
		switch (g.nome()) {
			// ---- preparo
			case "carga" -> { // o elemento se junta num ponto do corpo
				final String onde = g.coisa(0, "bico");
				c.caminho(Math.max(agora, T - 16), T - 3, i -> {
					final Vec3 alvo = c.ponto(c.eu, onde);
					for (int n = c.quantos(2); n > 0; n--) {
						final Vec3 longe = c.qualquer().scale(0.75 * meu), daqui = alvo.add(longe);
						final Vec3 giro = longe.cross(CIMA).scale(0.35);
						c.pinta(m, p, daqui).tam(fino(c, c.eu) * 0.7, fino(c, c.eu)).vive(7).laco(3).beiras(2, 1).guia((t, idade) -> {
							final double f = Math.min(1, idade / 7.0);
							t.vai(c.ponto(c.eu, onde).add(longe.add(giro.scale(f)).scale(1 - f * f)));
						});
					}
				});
				if (T - agora >= 6)
					c.pinta("clarao", p, c.ponto(c.eu, onde)).tam(0.05 * meu, 0.3 * meu).vive(Math.min(14, T - agora - 2)).espera(Math.max(0, T - agora - 16)).quadro(1).beiras(0, 2)
							.guia((t, idade) -> t.vai(c.ponto(c.eu, onde))).tomba(c.qualquer(), 0, 0.25);
			}
			case "orbe" -> { // uma bola de força que cresce num ponto
				final String onde = g.coisa(0, "alto"), coisa = g.coisa(1, "clarao");
				final Peca t = c.pinta(coisa, p, c.ponto(c.eu, onde)).tam(0.1 * meu, 0.5 * meu).vive(Math.max(3, T - agora)).beiras(3, 1).rolo(0, RODAM.contains(coisa) ? 0.12 : 0)
						.guia((x, idade) -> x.vai(c.ponto(c.eu, onde)));
				if (coisa.equals("clarao"))
					t.quadro(0);
				else
					t.laco(4);
				if (DE_CARA.contains(coisa))
					t.olha();
			}
			case "circulo" -> { // o círculo do terreiro no chão
				final GaloEntity quem = em(c, g, c.eu);
				final double r = Math.max(quem.getBbWidth(), 0.7) * 1.25 * k;
				c.pinta("circulo", p, c.pes(quem)).tam(r * 0.3, r).vive(Math.max(8, T - agora) + 8).beiras(4, 6).laco(5).deitada(0, 0.05).guia((t, idade) -> t.vai(c.pes(quem)));
				c.caminho(agora + 2, T, i -> {
					if (i % 2 == 0)
						c.pinta(m, p, c.pes(quem).add(c.roda(c.sorte(0, 6.3), r, 0.05))).tam(fino(c, quem), 0.02).vive(12).anda(new Vec3(0, 0.05, 0)).laco(3);
				});
			}
			case "aura" -> { // sobe em volta de quem bate
				final String coisa = g.coisa(0, m);
				c.caminho(Math.max(agora, T - 16), T, i -> {
					for (int n = c.quantos(1.6); n > 0; n--) {
						final double r = c.eu.getBbWidth() * 0.62;
						final Vec3 onde = c.pes(c.eu).add(c.roda(c.sorte(0, 6.3), r, c.sorte(0, 0.3)));
						c.pinta(coisa, p, onde).tam((coisa.equals(m) ? 0.11 : 0.24) * meu, 0.04).vive(12).anda(new Vec3(0, 0.05 + 0.03 * meu, 0)).laco(3);
					}
				});
			}
			case "rastro" -> // a corrida deixa um rastro
				c.caminho(Math.max(agora, T - 9), T + 2, i -> {
					final Vec3 tras = c.rumo().scale(-1);
					for (int n = c.quantos(2); n > 0; n--) {
						final Vec3 onde = c.meio(c.eu).add(c.lado().scale(c.sorte(-0.4, 0.4) * c.eu.getBbWidth())).add(0, c.sorte(-0.4, 0.35) * c.altura(c.eu), 0).add(tras.scale(0.3 * meu));
						solto(c, m, p, onde, tras.scale(c.sorte(0.05, 0.16)), fino(c, c.eu));
						c.pinta("risco", p, onde.add(tras.scale(0.3))).tam(0.2 * meu, 0.32 * meu).vive(6).eixo(tras).anda(tras.scale(0.12));
					}
					if (i % 2 == 0)
						c.pinta("fumaca", g.opcoes().containsKey("p") ? p : "cinza", c.pes(c.eu)).tam(0.12 * meu, 0.26 * meu).vive(10).anda(tras.scale(0.05)).beiras(1, 6).tomba(c.qualquer(), 0, 0.1).apagada();
				});
			case "arma" -> { // a coisa aparece por cima dele, cresce e some na hora de bater
				final String coisa = g.coisa(0, "lanca");
				c.pinta(coisa, p, c.ponto(c.eu, "alto")).tam(0.2 * meu, 0.62 * meu).vive(Math.max(3, T - 4 - agora)).beiras(3, 1).eixo(CIMA).rolo(0, 0.22)
						.guia((t, idade) -> t.vai(c.ponto(c.eu, "alto").add(0, 0.25 * meu + 0.05 * Math.sin(idade * 0.5), 0)));
				c.daqui(2, () -> brilhos(c, "estrelinha", p, c.ponto(c.eu, "alto").add(0, 0.25 * meu, 0), 5, 0.5 * meu));
			}
			case "mira" -> { // a sombra no chão avisa de onde vem
				final double r = 0.95 * u;
				c.pinta("aro", p, c.pes(c.ele)).tam(r * 1.7, r * 0.75).vive(Math.max(4, T - agora)).beiras(0, 1).deitada(0, 0.08).guia((t, idade) -> t.vai(c.pes(c.ele)));
				c.pinta("aro", g.opcoes().getOrDefault("sombra", p), c.pes(c.ele)).tam(r * 0.9, r * 0.35).vive(Math.max(4, T - agora)).beiras(0, 1).deitada(0, -0.12).guia((t, idade) -> t.vai(c.pes(c.ele)));
			}
			case "ceu" -> { // sol, lua ou nuvem por cima da luta
				final GaloEntity quem = em(c, g, c.ele);
				final double alto = c.altura(quem) + 1.6 * c.corpo(quem) + 0.4;
				final String coisa = g.coisa(0, "sol");
				if (coisa.equals("fumaca")) { // nuvem: vários tufos juntos
					for (int j = 0; j < 7; j++) {
						final Vec3 l = c.lado().scale((j - 3) * 0.3 * c.corpo(quem) * k).add(c.rumo().scale(c.sorte(-0.35, 0.35) * c.corpo(quem) * k));
						final double y = c.sorte(-0.1, 0.12) * k;
						c.pinta(coisa, p, c.pes(quem).add(0, alto, 0)).tam(0.2 * meu, (0.52 - 0.06 * Math.abs(j - 3)) * c.corpo(quem) * k).vive(Math.max(6, T - agora) + 14).beiras(6, 6).quadro(j % 3).tomba(CIMA, j, 0.03)
								.guia((t, idade) -> t.vai(c.pes(quem).add(l).add(0, alto + y, 0)));
					}
					return;
				}
				final Peca astro = (DE_CARA.contains(coisa) ? c.pinta(coisa, p, c.pes(quem).add(0, alto, 0)).olha() : c.pinta(coisa, p, c.pes(quem).add(0, alto, 0)).rolo(0, 0.08));
				if (coisa.equals("lua")) // a lua não pisca: ou é a crescente ou é o eclipse ("eclipse:sim")
					astro.quadro(g.opcoes().containsKey("eclipse") ? 0 : 1);
				else
					astro.laco(5);
				astro.tam(0.2 * meu, 0.95 * c.corpo(quem) * k).vive(Math.max(6, T - agora) + 14).beiras(6, 6)
						.guia((t, idade) -> t.vai(c.pes(quem).add(0, alto - 0.5 * Math.exp(-idade * 0.3), 0)));
			}
			case "notas" ->
				c.caminho(Math.max(agora, T - 14), T, i -> {
					if (i % 2 == 0)
						solto(c, "nota", p, c.ponto(c.eu, "bico"), c.rumo().scale(0.06).add(c.lado().scale(c.sorte(-0.06, 0.06))).add(0, 0.05, 0), 0.13 * Math.max(0.8, meu));
				});

			// ---- caminho
			case "atira" -> { // uma coisa voa de um até o outro
				final String coisa = g.coisa(0, m);
				final int n = (int) g.numero("n", 1);
				final double arco = g.numero("arco", 0.25);
				for (int j = 0; j < n; j++) {
					final int atraso = j * (int) g.numero("passo", 2), voo = Math.max(3, Math.min(T - agora, (int) g.numero("voo", 7)));
					final double abre = n == 1 ? 0 : (j - (n - 1) / 2.0) * 0.35;
					c.caminho(T - voo + atraso, T - voo + atraso + 1, i -> projetil(c, g, coisa, p, m, voo, arco, abre, (FININHAS.contains(coisa) ? 0.44 : 0.34) * u));
				}
			}
			case "rajada" -> { // muitas de uma vez, cada uma no seu caminho
				final String coisa = g.coisa(0, m);
				final int n = c.quantos(g.numero("n", 8));
				final int voo = Math.max(3, Math.min(T - agora, 6));
				c.caminho(Math.max(agora, T - voo - 4), T - voo + 4, i -> {
					for (int j = 0; j < n; j++)
						if (j * 8 / n == i)
							projetil(c, g, coisa, p, null, voo, c.sorte(-0.15, 0.5), c.sorte(-0.8, 0.8), (FININHAS.contains(coisa) ? 0.3 : 0.24) * u);
				});
			}
			case "sopro" -> { // um cone que sai do bico
				final String coisa = g.coisa(0, "labareda");
				c.caminho(Math.max(agora, T - 12), T + 3, i -> {
					final Vec3 b = c.ponto(c.eu, "bico"), ate = c.meio(c.ele).subtract(b);
					final int voo = 7;
					for (int n = c.quantos(1.6); n > 0; n--) {
						final Vec3 v = ate.scale(1.0 / voo).add(c.qualquer().scale(0.055 * u));
						final Peca nova = c.pinta(coisa, p, b).tam(0.08 * u, 0.36 * u).vive(voo + 2).anda(v).laco(2).beiras(0, 3);
						if (coisa.equals("redemoinho"))
							nova.eixo(v).rolo(c.sorte(0, 6), 0.5);
						else if (coisa.equals("labareda"))
							nova.eixo(v.normalize().add(0, 0.7, 0)).rolo(c.sorte(0, 6), 0.1);
						else
							nova.tomba(c.qualquer(), c.sorte(0, 6), 0.12);
					}
					solto(c, m, p, b, ate.scale(0.16).add(c.qualquer().scale(0.07)), fino(c, c.eu));
				});
			}
			case "feixe" -> { // uma linha acesa liga os dois
				final String coisa = g.coisa(0, "jato");
				final double grosso = 0.2 * u, torto = g.numero("torto", 0);
				final String de = g.coisa(1, "bico");
				c.caminho(T - 3, T + (int) g.numero("dura", 5), i -> {
					if (i % 2 == 0)
						corrente(c, coisa, p, c.ponto(c.eu, de), c.meio(c.ele), grosso, torto * u, Math.min(1, (i + 1) / 3.0), 3, i);
				});
			}
			case "chicote" -> { // a linha desce de cima e estala no alvo
				final String coisa = g.coisa(0, "cipo");
				final int n = 9;
				c.caminho(T - 7, T + 3, i -> {
					final double f = Math.min(1, (i + 1) / 7.0);
					final Vec3 a = c.ponto(c.eu, g.coisa(1, "peito")), b = c.meio(c.ele), d = b.subtract(a);
					final Vec3 ponta = a.add(d.scale(f)).add(0, (1 - f) * 1.5 * u + 0.2 * u * Math.sin(f * Math.PI), 0).add(c.lado().scale(Math.sin(f * Math.PI * 1.5) * 0.7 * u)), alca = a.add(d.scale(0.5 * f)).add(0, 0.7 * u, 0).subtract(c.lado().scale(0.4 * u * (1 - f)));
					Vec3 antes = a;
					for (int j = 1; j <= n; j++) {
						final double s = (double) j / n;
						final Vec3 q = a.scale((1 - s) * (1 - s)).add(alca.scale(2 * s * (1 - s))).add(ponta.scale(s * s));
						c.pinta(coisa, p, antes.lerp(q, 0.5)).tam(Math.max(antes.distanceTo(q) * 0.62, 0.16 * u * (1.15 - 0.5 * s))).vive(2).beiras(0, 0).eixo(q.subtract(antes)).quadro(0);
						antes = q;
					}
					if (i > 3)
						solto(c, m, p, ponta, c.qualquer().scale(0.08), fino(c, c.ele));
				});
			}
			case "corre" -> { // uma parede vem pelo chão
				final String coisa = g.coisa(0, "onda");
				final int largura = (int) g.numero("n", 3), leva = Math.max(3, Math.min(T - agora, 11));
				final double alto = 0.55 * u;
				for (int j = 0; j < largura; j++) {
					final double lado = (j - (largura - 1) / 2.0) * alto * 1.5;
					c.caminho(T - leva, T - leva + 1, i -> {
						final Vec3 a = c.pes(c.eu).add(c.rumo().scale(0.4 * meu)), b = c.pes(c.ele).add(c.rumo().scale(0.5 * u)), l = c.lado().scale(lado);
						(coisa.equals("onda") ? c.pinta(coisa, p, a).encara(c.rumo()) : c.pinta(coisa, p, a).eixo(CIMA).rolo(c.sorte(0, 6), coisa.equals("labareda") ? 0 : 0.1)).tam(alto * 0.4, alto).vive(leva + 5).beiras(2, 4).laco(2).guia((t, idade) -> {
							final double f = Math.min(1.15, (double) idade / leva);
							t.vai(a.lerp(b, f).add(l.scale(0.35 + 0.65 * Math.min(1, f))).add(0, t.tamanho(0) * 0.92, 0));
						});
					});
				}
				c.caminho(T - leva, T + 1, i -> {
					final double f = Math.min(1, (double) i / leva);
					final Vec3 onde = c.pes(c.eu).lerp(c.pes(c.ele), f);
					for (int n = c.quantos(3); n > 0; n--)
						solto(c, m, p, onde.add(c.lado().scale(c.sorte(-0.9, 0.9) * u)), c.rumo().scale(0.05).add(0, c.sorte(0.05, 0.2), 0), fino(c, c.ele) * 1.1);
				});
			}
			case "brota" -> { // vão brotando pelo chão até chegar
				final String coisa = g.coisa(0, "pico");
				final int n = 5, leva = Math.max(3, Math.min(T - agora, 10));
				for (int j = 0; j < n; j++) {
					final double f = (j + 1.0) / (n + 1);
					final int andar = j;
					c.caminho(T - leva + (int) (f * leva), T - leva + (int) (f * leva) + 1, i -> {
						final Vec3 onde = c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.75 * f).add(c.lado().scale(c.sorte(-0.2, 0.2) * u));
						if (coisa.equals("racha"))
							c.pinta(coisa, p, onde.add(0, 0.02 + 0.002 * andar, 0)).tam((0.4 + 0.3 * f) * u).vive(18).beiras(0, 7).deitada(andar * 1.7, 0).guia((t, idade) -> t.quadro(Math.min(2, idade)));
						else
							fincado(c, coisa, p, onde, (0.25 + 0.2 * f) * u, 14, 0);
						solto(c, m, p, onde.add(0, 0.1, 0), new Vec3(0, 0.16, 0), fino(c, c.ele) * 1.2);
					});
				}
			}
			case "cai" -> { // cai do céu em cima dele
				final String coisa = g.coisa(0, "pedra_grande");
				final int n = (int) g.numero("n", 1), leva = Math.max(3, Math.min(T - agora, 7));
				c.deCima = true;
				for (int j = 0; j < n; j++) {
					final int atraso = j * 2;
					final Vec3 desvio = n == 1 ? Vec3.ZERO : c.roda(j * 2.4, 0.5 * u, 0);
					c.caminho(T - leva + atraso, T - leva + atraso + 1, i -> {
						final double cima = 4.2 * u + 1.5, t0 = (n == 1 ? 0.62 : 0.4) * u;
						final boolean gira = g.opcoes().containsKey("gira");
						final Peca t = c.pinta(coisa, p, c.meio(c.ele)).tam(t0 * 0.8, t0).vive(leva + 6).beiras(0, 5).guia((x, idade) -> {
							final double f = Math.min(1, (double) idade / leva);
							x.vai(c.pes(c.ele).add(desvio).add(0, c.altura(c.ele) * 0.85 + 0.4 * t0 + cima * (1 - f * f), 0));
						});
						if (gira)
							t.tomba(c.qualquer(), 0, 0.35);
						else
							t.eixo(new Vec3(0, -1, 0));
					});
					c.caminho(T - leva + atraso, T + atraso, i -> {
						final double f = Math.min(1, (double) i / leva);
						c.pinta(m, p, c.pes(c.ele).add(desvio).add(c.sorte(-0.2, 0.2) * u, c.altura(c.ele) * 0.9 + (4.2 * u + 1.5) * (1 - f * f) + 0.4 * u, c.sorte(-0.2, 0.2) * u)).tam(fino(c, c.ele) * 1.2, 0.02).vive(9).laco(3);
					});
				}
			}
			case "aneis" -> // o som vai em ondas
				c.caminho(Math.max(agora, T - 10), T, i -> {
					if (i % 3 != 0)
						return;
					final Vec3 a = c.ponto(c.eu, "bico");
					final int leva = 7;
					c.pinta(g.coisa(0, "aro"), p, a).tam(0.12 * u, 0.62 * u).vive(leva).beiras(0, 2).eixo(c.meio(c.ele).subtract(a).normalize().add(c.paraCamera(a).scale(0.55))).guia((t, idade) -> t.vai(a.lerp(c.meio(c.ele), (double) idade / leva)));
				});
			case "golpe" -> arma(c, g, p, u);
			case "tornado" -> {
				final int leva = Math.max(4, Math.min(T - agora, 12)), andares = 5;
				for (int j = 0; j < andares; j++) {
					final double f0 = (double) j / (andares - 1), r = (0.3 + 0.62 * f0) * u;
					c.caminho(T - leva, T - leva + 1, i -> c.pinta("redemoinho", p, c.pes(c.eu)).tam(r * 0.4, r).vive(leva + 12).beiras(3, 5).laco(1).deitada(f0 * 2, -0.35).guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / leva), b = idade * 0.7 + f0 * 2;
						t.vai(c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.85 * f).add(Math.cos(b) * 0.12 * u * f0, 0.08 + f0 * 1.7 * u, Math.sin(b) * 0.12 * u * f0));
					}));
				}
				c.caminho(T - leva, T + 8, i -> {
					final double f = Math.min(1, (double) i / leva), a = i * 1.1;
					solto(c, m, p, c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.85 * f).add(c.roda(a, 0.55 * u, c.sorte(0.1, 1.5) * u)), new Vec3(-Math.sin(a), 0.4, Math.cos(a)).scale(0.14), fino(c, c.ele) * 1.2);
				});
			}
			case "bando" -> { // aves de luz passam por cima dele e atravessam o outro
				final String coisa = g.coisa(0, "corvo");
				final int n = (int) g.numero("n", 3), leva = Math.max(4, Math.min(T - agora, 9));
				for (int j = 0; j < n; j++) {
					final double lado = n == 1 ? 0 : (j - (n - 1) / 2.0) * 0.8, alto = 0.3 + 0.35 * (j % 2);
					c.caminho(T - leva + j % 3, T - leva + j % 3 + 1, i -> {
						final Vec3 a = c.alto(c.eu).subtract(c.rumo().scale(1.2 * meu)).add(c.lado().scale(lado * 1.6 * u)).add(0, alto * u, 0);
						final Vec3 b = c.meio(c.ele).add(c.lado().scale(lado * 0.25 * u)), d = b.subtract(a);
						c.pinta(coisa, p, a).tam((n == 1 ? 1.0 : 0.42) * u).vive(leva + 5).beiras(2, 4).laco(2).guia((t, idade) -> {
							final double f = (double) idade / leva, curva = -0.5 * u * Math.sin(Math.min(1, f) * Math.PI);
							t.eixo(d.add(0, -1.5 * u * Math.cos(Math.min(1, f) * Math.PI), 0));
							t.vai(a.add(d.scale(f)).add(0, curva, 0));
							if (idade > 0 && idade < leva && idade % 2 == 0)
								solto(c, m, p, a.add(d.scale(f)), Vec3.ZERO, fino(c, c.ele));
						});
					});
				}
			}
			default -> {}
		}
	}

	/** Uma coisa voando até o alvo. Com {@code rastro}, vai soltando miúdos. */
	private static void projetil(Cena c, Gesto g, String coisa, String p, String rastro, int voo, double arco, double abre, double tam) {
		final double u = c.porte();
		final String de = g.opcoes().getOrDefault("de", "bico");
		final Vec3 a = c.ponto(c.eu, de).add(c.lado().scale(de.equals("bico") ? 0 : abre * 0.5 * u));
		final boolean gira = g.opcoes().containsKey("gira"), mole = Set.of("clarao", "bolha", "brasa", "polen", "faisca", "floco", "flor", "bola").contains(coisa);
		final Peca t = natural(c.pinta(coisa, p, a), p).tam(tam * 0.7, tam).vive(voo + 1).beiras(1, 1).laco(2);
		if (gira || mole)
			t.tomba(c.qualquer(), 0, 0.4);
		if (coisa.equals("clarao"))
			t.quadro(0);
		t.guia((x, idade) -> {
			final double f = Math.min(1, (double) idade / voo);
			final Vec3 b = c.encosta().add(c.rumo().scale(0.2 * u)).add(c.lado().scale(abre * 0.35 * u));
			final Vec3 onde = a.lerp(b, f).add(c.lado().scale(abre * u * Math.sin(f * Math.PI) * 0.8)).add(0, arco * u * 2 * Math.sin(f * Math.PI), 0);
			if (!gira && !mole)
				x.eixo(b.subtract(a).add(c.lado().scale(abre * u * Math.cos(f * Math.PI) * 2.2)).add(0, arco * u * 6 * Math.cos(f * Math.PI), 0));
			x.vai(onde);
			if (rastro != null && idade > 0)
				for (int n = c.quantos(1.5); n > 0; n--)
					solto(c, rastro, p, onde.add(c.qualquer().scale(0.08 * u)), c.qualquer().scale(0.02), fino(c, c.ele) * 0.9);
		});
	}

	/** Um bico, uma garra ou um martelo de luz que bate no alvo, no caminho que o jeito manda. */
	private static void arma(Cena c, Gesto g, String p, double u) {
		final String coisa = g.coisa(0, "bico"), jeito = g.coisa(1, "estoca");
		final int T = c.bate, leva = Math.max(2, Math.min(T - c.t, jeito.equals("pisa") ? 8 : 6)), sobra = 7;
		final double tam = 0.78 * u, vira = g.numero("lado", 0);
		c.deCima |= jeito.equals("pisa");
		c.caminho(T - leva, T - leva + 1, i -> {
			final Vec3 d = c.rumo(), s = c.lado();
			if (jeito.equals("aperta") && coisa.equals("mandibula")) {
				for (int m : new int[] { -1, 1 })
					c.pinta(coisa, p, c.meio(c.ele)).tam(tam * 1.05).vive(leva + sobra).beiras(2, 3).eixo(new Vec3(0, -m, 0)).guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / leva);
						t.vai(c.meio(c.ele).subtract(d.scale(0.25 * u)).add(0, m * (0.5 + 1.3 * (1 - f * f * f)) * u, 0));
					});
				return;
			}
			final Peca t = c.pinta(coisa, p, c.meio(c.ele)).tam(tam).vive(leva + sobra).beiras(2, 3).costas(CIMA, d);
			t.guia((x, idade) -> {
				x.quadro(idade >= leva ? 9 : idade >= leva - 2 ? 1 : 0); // o bico, a pinça e a tesoura fecham na hora de bater
				final double f = Math.min(1, (double) idade / leva), e = f * f * f, volta = Math.max(0, idade - leva) * 0.05;
				final Vec3 m = c.meio(c.ele), pele = m.subtract(d.scale(c.fundo(c.ele)));
				switch (jeito) {
					case "desce" -> { // de cima para baixo, como quem usa um martelo
						final double a = Math.toRadians(115 - 145 * e);
						final Vec3 ei = d.scale(Math.cos(a)).add(0, Math.sin(a), 0).add(s.scale(vira * 0.5 * (1 - e)));
						x.eixo(ei);
						x.vai(pele.subtract(d.scale(0.95 * u)).add(0, 0.62 * u, 0).add(ei.normalize().scale(0.85 * u)));
					}
					case "varre" -> { // de um lado para o outro
						final double a = Math.toRadians((vira < 0 ? -1 : 1) * (100 - 150 * e));
						final Vec3 ei = d.scale(Math.cos(a)).add(s.scale(Math.sin(a))).add(0, 0.18, 0);
						x.eixo(ei);
						x.vai(pele.subtract(d.scale(0.8 * u)).add(ei.normalize().scale(0.75 * u)));
					}
					case "sobe" -> { // de baixo para cima
						x.eixo(CIMA.add(d.scale(0.35)));
						x.vai(pele.subtract(d.scale(0.12 * u)).add(0, (-1.0 + 1.35 * e) * u, 0));
					}
					case "pisa" -> { // despenca em cima dele
						x.eixo(new Vec3(0, -1, 0).add(d.scale(0.2)));
						x.vai(m.add(0, 0.5 * c.altura(c.ele) + (0.42 + 2.6 * (1 - e)) * u, 0).subtract(d.scale(0.15 * u)));
					}
					default -> { // vai reto, para na hora de bater e recua um dedo
						final Vec3 ei = d.add(0, -0.12 + g.numero("alto", 0), 0).add(s.scale(vira * 0.4));
						x.eixo(ei);
						x.vai(pele.subtract(ei.normalize().scale((0.45 + 1.7 * (1 - e) + volta) * u)));
					}
				}
			});
		});
	}

	/** Pedaços emendados entre dois pontos. {@code quanto}: até onde a linha já chegou (0 a 1). */
	private static void corrente(Cena c, String coisa, String p, Vec3 a, Vec3 b, double grosso, double torto, double quanto, int vive, int vez) {
		final Vec3 d = b.subtract(a).scale(quanto);
		final double longe = d.length();
		final int n = Math.max(1, (int) Math.round(longe / (grosso * 2)));
		final Vec3 lado = d.lengthSqr() < 1e-6 ? CIMA : d.normalize().cross(CIMA).lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : d.normalize().cross(CIMA).normalize(), cima = lado.cross(d.normalize());
		Vec3 antes = a;
		for (int j = 1; j <= n; j++) {
			final double f = (double) j / n;
			Vec3 q = a.add(d.scale(f));
			if (torto > 0 && j < n)
				q = q.add(lado.scale(c.sorte(-1, 1) * torto)).add(cima.scale(c.sorte(-1, 1) * torto));
			final Vec3 passo = q.subtract(antes);
			c.pinta(coisa, p, antes.lerp(q, 0.5)).tam(Math.max(grosso, passo.length() * 0.52)).vive(vive).beiras(0, 0).eixo(passo).quadro((j + vez) % 4);
			antes = q;
		}
	}

	/** Uma coisa que sai do chão, espera e volta. */
	private static void fincado(Cena c, String coisa, String p, Vec3 onde, double tam, int vive, int atraso) {
		final Peca t = c.pinta(coisa, p, onde).tam(tam).vive(vive).espera(atraso).beiras(0, 2).eixo(CIMA.add(c.qualquer().scale(0.14))).rolo(c.sorte(0, 6), 0);
		t.guia((x, idade) -> {
			x.quadro(Math.min(2, idade));
			final double some = Mth.clamp((idade - vive + 5) / 5.0, 0, 1);
			x.vai(onde.add(0, tam * (0.96 - 1.6 * some), 0));
		});
	}

	private static void brilhos(Cena c, String qual, String p, Vec3 onde, int n, double longe) {
		for (int j = c.quantos(n); j > 0; j--)
			c.pinta(qual, p, onde.add(c.qualquer().scale(c.sorte(0.2, 1) * longe))).tam(0.03, 0.11 + 0.03 * longe).vive(8 + c.rnd.nextInt(6)).espera(c.rnd.nextInt(5)).beiras(3, 4).laco(3);
	}

	// ------------------------------------------------------------------ na batida

	static void bater(Cena c, Gesto g) {
		final String p = tinta(c, g), m = miudo(c, g);
		final double k = g.numero("t", 1), u = c.porte() * k;
		final int agora = c.t;
		switch (g.nome()) {
			case "estrela" -> { // o estalo da pancada
				final GaloEntity quem = em(c, g, c.ele);
				estalo(c, p, quem == c.ele && c.eu != c.ele ? c.encosta() : c.meio(quem), u);
			}
			case "corte" -> { // o fio corre em arco em volta dele
				final int n = (int) g.numero("n", 1);
				final double ang = g.numero("ang", 25) + (c.batidas % 2 == 0 ? 180 : 0);
				for (int j = 0; j < n; j++)
					c.lamina(p, 0.98 * u, ang + (n == 2 ? j * 112 : j * 137), 0, 0.42).espera(j * 2);
			}
			case "garra" -> { // três fios juntos
				final double ang = g.numero("ang", -52) * (c.batidas % 2 == 0 ? -1 : 1), r = Math.toRadians(ang + 90);
				for (int j = -1; j <= 1; j++) {
					final Peca fio = c.lamina(p, 0.9 * u, ang, 0, 0.24).espera(Math.abs(j));
					final Vec3 desvio = c.lado().scale(Math.cos(r)).add(0, Math.sin(r), 0).scale(0.3 * u * j);
					fio.guia((t, idade) -> t.vai(c.meio(c.ele).add(desvio)));
				}
			}
			case "espalha" -> { // voa miúdo para todo lado
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final Vec3 onde = c.meio(quem);
				for (int j = c.quantos(g.numero("n", 12)); j > 0; j--) {
					final Vec3 v = c.qualquer().add(c.rumo().scale(quem == c.ele && c.eu != c.ele ? 0.45 : 0)).add(0, 0.35, 0).scale(c.sorte(0.09, 0.2) * (0.7 + 0.3 * u));
					solto(c, coisa, p, onde.add(v.normalize().scale(0.55 * c.corpo(quem))), v, fino(c, quem) * c.sorte(1.15, 1.85) * g.numero("t", 1));
				}
			}
			case "anel" -> { // a onda de choque
				final GaloEntity quem = em(c, g, c.ele);
				if (g.coisa(0, "chao").equals("chao"))
					c.pinta("anel", p, c.pes(quem).add(0, 0.03, 0)).tam(0.4 * u, 1.7 * u).vive(9).beiras(0, 2).deitada(0, 0);
				else
					c.pinta("anel", p, c.meio(quem)).tam(0.3 * u, 1.3 * u).vive(9).beiras(0, 3).eixo(c.paraCamera(c.meio(quem)).add(c.rumo().scale(-0.5)));
			}
			case "estouro" -> { // clarão, fumaça e pedaços
				final Vec3 onde = c.meio(c.ele);
				c.pinta("clarao", p, onde).tam(0.5 * u, 1.2 * u).vive(7).beiras(0, 3).tomba(c.qualquer(), 0, 0.1);
				lascas(c, p, onde, 7, 1.1 * u);
				final String nuvem = g.coisa(0, "fumaca"), cor = g.opcoes().getOrDefault("fumo", p);
				for (int j = c.quantos(8); j > 0; j--) {
					final Vec3 v = c.qualquer().scale(0.1 * u);
					c.pinta(nuvem, cor, onde.add(v.scale(2))).tam(0.2 * u, 0.42 * u).vive(12 + c.rnd.nextInt(7)).espera(c.rnd.nextInt(3)).anda(v.scale(1.5)).peso(-0.05, 0.82).tomba(nuvem.equals("labareda") ? CIMA : c.qualquer(), c.sorte(0, 6), 0.1).beiras(0, 8).laco(3);
				}
			}
			case "racha" -> { // o chão abre e as pedras pulam
				final GaloEntity quem = em(c, g, c.ele);
				c.pinta("racha", p, c.pes(quem).add(0, 0.02, 0)).tam(1.35 * u).vive(28).beiras(0, 0).deitada(c.sorte(0, 6), 0).guia((t, idade) -> {
					t.quadro(Math.min(2, idade));
					t.vai(c.pes(quem).add(0, 0.09 * u - 0.022 * u * Math.max(0, idade - 16), 0)); // no fim, o chão assenta
				});
				for (int j = c.quantos(9); j > 0; j--) {
					final double a = c.sorte(0, 6.3);
					solto(c, g.coisa(0, "pedra"), g.opcoes().getOrDefault("pedra", p), c.pes(quem).add(c.roda(a, c.sorte(0.3, 1) * u, 0.05)), c.roda(a, 0.05, c.sorte(0.16, 0.34)), fino(c, quem) * c.sorte(0.9, 1.7));
				}
			}
			case "picos" -> { // brotam em volta dele
				final String coisa = g.coisa(0, "pico");
				final int n = (int) g.numero("n", 6);
				for (int j = 0; j < n; j++)
					fincado(c, coisa, p, c.pes(c.ele).add(c.roda(j * 6.283 / n + 0.4, (j % 2 == 0 ? 0.62 : 0.9) * u, 0)), (j % 2 == 0 ? 0.46 : 0.34) * u, 18 + j % 3 * 2, j % 3);
			}
			case "coluna" -> { // sobe do chão até acima da cabeça
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, "coluna");
				final double r = 0.46 * u;
				final int n = Math.max(3, (int) Math.round((c.altura(quem) * 1.5 + 0.6 * u) / (2 * r)));
				for (int j = 0; j < n; j++) {
					final int andar = j;
					c.pinta(coisa, p, c.pes(quem)).tam(r).vive(13 - j).espera(j).beiras(1, 4).laco(1).eixo(CIMA).rolo(j * 0.7, 0.25).guia((t, idade) -> t.vai(c.pes(quem).add(0, r * (2 * andar + 1) * 0.97, 0)));
				}
				for (int j = c.quantos(12); j > 0; j--) {
					final double a = c.sorte(0, 6.3);
					solto(c, m, p, c.pes(quem).add(c.roda(a, 0.4 * u, 0.1)), c.roda(a, 0.05, c.sorte(0.2, 0.42)), fino(c, quem) * 1.2);
				}
			}
			case "gira" -> { // um redemoinho em volta
				final GaloEntity quem = em(c, g, c.ele);
				final int dura = (int) g.numero("dura", 16);
				for (int j = 0; j < 3; j++) {
					final double f0 = j / 2.0, r = (0.95 - 0.12 * j) * u;
					c.pinta("redemoinho", p, c.pes(quem)).tam(r * 0.6, r).vive(dura + 2).espera(j).beiras(2, 5).laco(1).deitada(f0 * 2, -0.3)
							.guia((t, idade) -> t.vai(c.pes(quem).add(0, 0.06 + (f0 * 0.75 + 0.02 * idade) * c.altura(quem), 0)));
				}
				c.durante(agora, agora + dura - 3, i -> {
					for (int j = c.quantos(1.6); j > 0; j--)
						volta(c, quem, m, p, c.sorte(0, 6.3), 0.85 * u, c.sorte(0.05, 0.9), 10, 0.42);
				});
			}
			case "prende" -> { // laços que se fecham em volta do corpo
				final String coisa = g.coisa(0, "corrente");
				final GaloEntity quem = em(c, g, c.ele);
				final int laços = (int) g.numero("n", 2), dura = (int) g.numero("dura", 24), pedacos = 10;
				for (int l = 0; l < laços; l++) {
					final double alto = (l + 1.0) / (laços + 1), r1 = Math.max(0.42 * u, quem.getBbWidth() * 0.62), sentido = l % 2 == 0 ? 1 : -1;
					for (int j = 0; j < pedacos; j++) {
						final double a0 = j * 6.283 / pedacos;
						c.pinta(coisa, p, c.meio(quem)).tam(r1 * 0.36).vive(dura).espera(l * 2).beiras(1, 4).laco(3).guia((t, idade) -> {
							final double f = Math.min(1, idade / 5.0), r = r1 * (2.2 - 1.2 * f * (2 - f)), a = a0 + sentido * 0.5 * (1 - f) * 3;
							t.eixo(Set.of("labareda", "pico").contains(coisa) ? CIMA : new Vec3(-Math.sin(a), 0, Math.cos(a)));
							t.vai(c.pes(quem).add(c.roda(a, r, alto * c.altura(quem))));
						});
					}
				}
			}
			case "raio" -> { // desce do céu
				final int n = (int) g.numero("n", 1);
				for (int j = 0; j < n; j++) {
					final Vec3 desvio = n == 1 ? Vec3.ZERO : c.roda(j * 2.1, 0.7 * u, 0);
					final int atraso = j * 3;
					c.durante(agora + atraso, agora + atraso + 6, i -> {
						if (i % 2 == 0)
							corrente(c, "raio", p, c.pes(c.ele).add(desvio).add(0, 5 * Math.max(1, u), 0), c.pes(c.ele).add(desvio), 0.3 * u, 0.16 * u, 1, 2, i);
					});
					c.daqui(atraso, () -> c.pinta("anel", p, c.pes(c.ele).add(desvio).add(0, 0.03, 0)).tam(0.2 * u, 1.1 * u).vive(7).beiras(0, 2).deitada(0, 0));
				}
			}
			case "arcos" -> { // faíscas correm pelo corpo
				final GaloEntity quem = em(c, g, c.ele);
				final int dura = (int) g.numero("dura", 14);
				c.durante(agora, agora + dura, i -> {
					if (i % 2 != 0)
						return;
					for (int j = c.quantos(1.4); j > 0; j--) {
						final Vec3 a = c.meio(quem).add(c.qualquer().multiply(0.5 * u, 0.45 * c.altura(quem), 0.5 * u));
						corrente(c, "raio", p, a, a.add(c.qualquer().scale(0.55 * u)), 0.12 * u, 0.06 * u, 1, 2, i);
					}
				});
			}
			case "gruda" -> { // fica no corpo dele mais um pouco: queima, pinga, floresce
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final int dura = (int) g.numero("dura", 20);
				c.durante(agora, agora + dura, i -> {
					for (int j = c.quantos(1); j > 0; j--) {
						final Vec3 onde = c.pes(quem).add(c.roda(c.sorte(0, 6.3), 0.5 * Math.max(quem.getBbWidth(), 0.5), c.sorte(0.1, 0.9) * c.altura(quem)));
						if (coisa.equals("labareda"))
							c.pinta(coisa, p, onde).tam(0.34 * u, 0.16 * u).vive(9).laco(2).anda(new Vec3(0, 0.03, 0)).beiras(2, 3).eixo(CIMA).rolo(c.sorte(0, 6), 0);
						else
							solto(c, coisa, p, onde, new Vec3(0, 0.01, 0), fino(c, quem) * 1.4);
					}
				});
			}
			case "nuvem" -> { // fica no ar em volta
				final GaloEntity quem = em(c, g, c.ele);
				for (int j = c.quantos(10); j > 0; j--)
					c.pinta("fumaca", p, c.meio(quem).add(c.qualquer().multiply(0.8 * u, 0.4 * u, 0.8 * u))).tam(0.18 * u, 0.42 * u).vive(22 + c.rnd.nextInt(12)).espera(c.rnd.nextInt(6)).anda(c.qualquer().scale(0.012))
							.tomba(c.qualquer(), c.sorte(0, 6), c.sorte(0.02, 0.07)).beiras(4, 12).quadro(c.rnd.nextInt(3));
			}
			case "chove" -> {
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final double grande = MIUDO_GRANDE.contains(coisa) ? 0.3 * u : fino(c, quem) * 1.7;
				c.durante(agora, agora + (int) g.numero("dura", 14), i -> {
					for (int j = c.quantos(g.numero("n", 1.6)); j > 0; j--) {
						final Vec3 onde = c.pes(quem).add(c.roda(c.sorte(0, 6.3), Math.sqrt(c.rnd.nextDouble()) * 1.1 * u, c.altura(quem) + 1.8 * u));
						natural(c.pinta(coisa, p, onde), p).tam(grande).vive(9).anda(new Vec3(0, -0.24 * (0.7 + 0.5 * u), 0)).peso(0.4, 1).eixo(new Vec3(0, -1, 0)).beiras(1, 2);
					}
				});
			}
			case "selo" -> { // um desenho carimba no ar, na frente dele
				final GaloEntity quem = em(c, g, c.ele);
				final double cima = g.numero("alto", 0.5);
				final int dura = (int) g.numero("dura", 16);
				final boolean incha = g.coisa(0, "pata").equals("bolha"); // a bolha enche; o carimbo chega grande e assenta
				c.pinta(g.coisa(0, "pata"), p, c.meio(quem)).olha().tam((incha ? 0.15 : 1.35) * u, (incha ? 0.6 : 0.72) * u).vive(dura).beiras(0, 5).laco(g.opcoes().containsKey("laco") ? 4 : 0)
						.guia((t, idade) -> t.vai(quem.position().add(0, cima * c.altura(quem) + 0.012 * idade, 0).subtract(c.rumo().scale(0.15 * u))));
			}
			case "abre" -> // um desenho nasce no meio e cresce: flor, asa, olho
{ // a flor abre debaixo dele e o envolve; a ave de luz sobe; o clarão estoura
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, "flor");
				final int dura = (int) g.numero("dura", 14);
				if (coisa.equals("flor"))
					c.pinta(coisa, p, c.pes(quem)).tam(0.5 * u, 1.5 * u).vive(dura + 8).beiras(0, 6).eixo(CIMA).rolo(0, g.numero("roda", 0.03)).guia((t, idade) -> {
						t.quadro(idade / 3);
						t.vai(c.pes(quem).add(0, 0.42 * t.tamanho(0), 0));
					});
				else if (coisa.equals("clarao"))
					c.pinta(coisa, p, c.meio(quem)).tam(0.25 * u, 1.05 * u).vive(dura).beiras(0, 4).tomba(c.qualquer(), 0, 0.1);
				else
					c.pinta(coisa, p, c.meio(quem)).tam(0.4 * u, 1.2 * u).vive(dura + 6).beiras(2, 6).laco(2).eixo(CIMA).costas(CIMA, c.rumo().scale(-1))
							.guia((t, idade) -> t.vai(c.meio(quem).add(0, 0.09 * idade * u, 0)));
			}
			case "ondula" -> {
				final GaloEntity quem = em(c, g, c.ele);
				for (int j = 0; j < 3; j++)
					c.pinta("aro", p, c.pes(quem).add(0, 0.02 + j * 0.01, 0)).tam(0.2 * u, 1.3 * u).vive(12).espera(j * 4).beiras(0, 5).deitada(0, 0);
			}

			// ---- o que fica para quem bateu
			case "suga" -> { // a força volta do outro para ele
				final String coisa = g.coisa(0, m);
				final boolean paraMim = !g.coisa(1, "eu").equals("ele");
				final GaloEntity de = paraMim ? c.ele : c.eu, para = paraMim ? c.eu : c.ele;
				final int n = c.quantos(g.numero("n", 9));
				for (int j = 0; j < n; j++) {
					final double curva = c.sorte(-0.8, 0.8), sobe = c.sorte(0.3, 1.1);
					final int voo = 11 + c.rnd.nextInt(5), espera = 3 + j;
					c.daqui(espera, () -> {
						final Vec3 a = c.meio(de).add(c.qualquer().scale(0.3 * u));
						c.pinta(coisa, p, a).tam(fino(c, c.eu) * 1.5, fino(c, c.eu) * 0.8).vive(voo).beiras(2, 1).laco(3).guia((t, idade) -> {
							final double f = Math.min(1, (double) idade / voo), e = f * f * (3 - 2 * f);
							t.vai(a.lerp(c.meio(para), e).add(c.lado().scale(curva * u * Math.sin(f * Math.PI))).add(0, sobe * u * Math.sin(f * Math.PI), 0));
						});
					});
				}
				c.daqui(16, () -> c.pinta("clarao", p, c.meio(para)).tam(0.2 * c.corpo(para), 0.7 * c.corpo(para)).vive(6).beiras(0, 4).tomba(c.qualquer(), 0, 0.1));
			}
			case "escudo" -> { // escamas em volta: fecham grandes, e logo descem e viram uma roda baixa, para ele aparecer inteiro
				final GaloEntity quem = em(c, g, c.eu);
				final int n = (int) g.numero("n", 6), dura = (int) g.numero("dura", 30);
				final double r = Math.max(quem.getBbWidth() * 0.8, 0.55) * (0.6 + 0.4 * k);
				for (int fila = 0; fila < 2; fila++)
					for (int j = 0; j < n; j++) {
						final double a0 = (j + fila * 0.5) * 6.283 / n, y = fila == 0 ? 0.32 : 0.72;
						final int espera = j / 2 + fila * 2;
						c.pinta(g.coisa(0, "placa"), p, c.meio(quem)).tam(0.2 * c.corpo(quem) * 1.35).vive(dura).espera(espera).beiras(2, 7).assenta(0.45, FECHADO, 7).laco(3).guia((t, idade) -> {
							final double s = Math.clamp((idade - FECHADO) / 7.0, 0, 1), desce = s * s * (3 - 2 * s);
							final double a = a0 + idade * 0.035 + 0.05 * Math.max(0, idade - FECHADO), f = 1 + 0.7 * Math.exp(-idade * 0.5) + 0.3 * desce;
							t.encara(new Vec3(Math.cos(a), 0.15 + 0.35 * desce, Math.sin(a)));
							t.vai(c.pes(quem).add(c.roda(a, r * f, (y + (0.13 - y) * desce) * c.altura(quem))));
						});
					}
				c.daqui(5, () -> c.pinta("aro", p, c.meio(quem)).tam(0.8 * r, 1.9 * r).vive(9).beiras(0, 4));
			}
			case "setas" -> { // sobe ou desce: ficou mais forte, ficou mais fraco
				final GaloEntity quem = em(c, g, c.eu);
				final boolean sobe = !g.coisa(0, "sobe").equals("desce");
				for (int j = c.quantos(7); j > 0; j--) {
					final double y = sobe ? c.sorte(0, 0.35) : c.sorte(0.75, 1.2);
					c.pinta("seta", p, c.pes(quem).add(c.roda(j * 0.9 + c.sorte(0, 0.4), quem.getBbWidth() * 0.62 + 0.12, y * c.altura(quem)))).tam(0.09 + 0.05 * c.corpo(quem)).vive(15).espera(j * 2).beiras(2, 5)
							.eixo(sobe ? CIMA : CIMA.scale(-1)).rolo(j, 0.18).anda(new Vec3(0, (sobe ? 0.055 : -0.045) * (0.6 + 0.4 * c.altura(quem)), 0));
				}
			}
			case "cura" -> { // corações e brilhos subindo
				final GaloEntity quem = em(c, g, c.eu);
				c.durante(agora, agora + 16, i -> {
					for (int j = c.quantos(0.8); j > 0; j--)
						c.pinta(i % 4 == 0 ? "coracao" : m, p, c.pes(quem).add(c.roda(i * 0.8, quem.getBbWidth() * 0.6 + 0.1, 0.08 + c.sorte(0, 0.5) * c.altura(quem)))).tam(0.08 + 0.05 * c.corpo(quem), 0.05).vive(16).beiras(2, 5)
								.laco(4).olha().anda(new Vec3(0, 0.05, 0));
				});
				c.pinta("aro", p, c.pes(quem).add(0, 0.03, 0)).tam(0.3, 1.1 * c.corpo(quem)).vive(10).beiras(0, 4).deitada(0, 0);
			}
			case "orbita" -> { // coisas que dão voltas em torno dele
				final GaloEntity quem = em(c, g, c.eu);
				final String coisa = g.coisa(0, m);
				final int n = (int) g.numero("n", 5), dura = (int) g.numero("dura", 26);
				final double tam = (MIUDOS.contains(coisa) ? 0.14 : 0.27) * c.corpo(quem) * k, r = quem.getBbWidth() * 0.75 + 0.25;
				for (int j = 0; j < n; j++) {
					final double a0 = j * 6.283 / n;
					final Peca t = natural(c.pinta(coisa, p, c.meio(quem)), p).tam(tam * 0.5, tam).vive(dura).beiras(3, 5).laco(4);
					if (g.opcoes().containsKey("gira"))
						t.tomba(c.qualquer(), a0, 0.3);
					else
						t.rolo(a0, 0.16);
					t.guia((x, idade) -> x.vai(c.pes(quem).add(c.roda(a0 + idade * 0.2, r * Math.min(1, 0.4 + idade * 0.1), (0.3 + 0.35 * Math.sin(idade * 0.12 + a0) + 0.2) * c.altura(quem)))));
				}
			}
			case "armadilha" -> { // joga no chão do outro lado, e fica ali um instante
				final String coisa = g.coisa(0, m);
				final int n = (int) g.numero("n", 5);
				final GaloEntity onde = em(c, g, c.ele);
				final double tam = (MIUDOS.contains(coisa) ? 0.22 : 0.36) * c.corpo(onde) * k;
				final Vec3 a = c.meio(c.eu);
				for (int j = 0; j < n; j++) {
					final Vec3 b = c.pes(onde).add(c.roda(j * 6.283 / n + 0.3, 0.95 * c.corpo(onde) + 0.2, 0));
					final int voo = 10;
					final boolean chata = Set.of("redemoinho", "racha").contains(coisa); // estas ficam deitadas no chão
					final Peca nova = natural(c.pinta(coisa, p, a), p).tam(tam * 0.7, chata ? tam * 1.5 : tam).vive(voo + 26).espera(j).beiras(1, 8).laco(coisa.equals("racha") ? 14 : 3);
					if (chata)
						nova.deitada(j, coisa.equals("racha") ? 0 : -0.3);
					else
						nova.eixo(CIMA).rolo(j * 1.3, 0);
					nova.guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / voo);
						t.vai(a.lerp(b, f).add(0, 1.3 * Math.sin(f * Math.PI) + (chata ? 0.03 : tam * 0.8 * f), 0));
						if (idade == voo) {
							c.pinta("anel", p, b.add(0, 0.02, 0)).tam(0.1, tam * 2.2).vive(7).beiras(0, 3).deitada(0, 0);
							solto(c, m, p, b.add(0, 0.1, 0), new Vec3(0, 0.12, 0), 0.09);
						}
					});
				}
			}
			case "arena" -> { // o clima ou o santuário toma o terreiro inteiro
				final Vec3 centro = c.pes(c.eu).lerp(c.pes(c.ele), c.eu == c.ele ? 0 : 0.5);
				if (!g.opcoes().containsKey("leve"))
					c.pinta("anel", p, centro.add(0, 0.05, 0)).tam(0.6, 6.5).vive(16).beiras(0, 6).deitada(0, 0);
				final String coisa = g.coisa(0, m);
				final String jeito = g.coisa(1, "cai");
				c.durante(agora, agora + (int) g.numero("dura", 34), i -> {
					final double cada = g.numero("n", 5);
					for (int j = cada >= 1 ? c.quantos(cada) : c.rnd.nextDouble() < cada ? 1 : 0; j > 0; j--) {
						final Vec3 onde = centro.add(c.roda(c.sorte(0, 6.3), Math.sqrt(c.rnd.nextDouble()) * 5, 0));
						switch (jeito) {
							case "sobe" -> solto(c, coisa, p, onde.add(0, 0.1, 0), new Vec3(0, c.sorte(0.05, 0.12), 0), 0.1).vive(26);
							case "vento" -> solto(c, coisa, p, onde.add(0, c.sorte(0.2, 3), 0), c.rumo().scale(0.38).add(0, c.sorte(-0.02, 0.03), 0), coisa.equals("risco") ? 0.3 : 0.12).vive(14);
							default -> c.pinta(coisa, p, onde.add(0, 4.5, 0)).tam(0.13).vive(16).laco(4).rolo(c.sorte(0, 6), 0.05).anda(new Vec3(0, -0.3, 0)).beiras(1, 2);
						}
					}
				});
			}
			case "banho" -> { // um aro passa pelo corpo e leva embora o que estava ruim
				final GaloEntity quem = em(c, g, c.eu);
				final boolean desce = g.coisa(0, "sobe").equals("desce");
				final double r = quem.getBbWidth() * 0.8 + 0.15;
				for (int j = 0; j < 2; j++)
					c.pinta("aro", p, c.pes(quem)).tam(r).vive(16).espera(j * 5).beiras(2, 4).deitada(0, 0.1).guia((t, idade) -> {
						final double f = idade / 16.0;
						t.vai(c.pes(quem).add(0, (desce ? 1 - f : f) * c.altura(quem) * 1.1, 0));
						if (idade % 2 == 0)
							solto(c, m, p, c.pes(quem).add(c.roda(idade * 1.3, r, (desce ? 1 - f : f) * c.altura(quem))), Vec3.ZERO, fino(c, quem) * 1.2);
					});
			}
			case "acende" -> { // ele brilha
				final GaloEntity quem = em(c, g, c.eu);
				final String coisa = g.coisa(0, "labareda");
				c.durante(agora, agora + (int) g.numero("dura", 18), i -> {
					for (int j = c.quantos(1.2); j > 0; j--)
						c.pinta(coisa, p, c.pes(quem).add(c.roda(c.sorte(0, 6.3), quem.getBbWidth() * 0.6, c.sorte(0.05, 0.4) * c.altura(quem)))).tam(0.26 * c.corpo(quem) * k, 0.08).vive(11).beiras(2, 3).laco(2).rolo(c.sorte(0, 6), 0.05).anda(new Vec3(0, 0.06, 0));
				});
			}
			default -> {}
		}
	}

	/** O que roda parado no ar; o resto (galo, olho, coração) fica de pé. */
	/** O que tem cara: fica virado para quem vê, balançando. */
	private static final Set<String> DE_CARA = Set.of("olho", "galo", "coracao", "espelho", "lua", "sol", "carta", "vela", "sino", "tranca", "porta", "punho", "concha", "engrenagem", "ima", "nota");
	/** Coisas compridas e finas: voando, precisam de mais tamanho para se ver. */
	private static final Set<String> FININHAS = Set.of("pluma", "pena", "petala", "folha", "espinho", "risco", "faisca", "gota", "polen", "nota", "floco", "areia", "corte", "espora", "bico", "lanca");
	private static final Set<String> RODAM = Set.of("clarao", "bola", "engrenagem", "circulo", "aro", "redemoinho", "estrelinha");
	private static final Set<String> MIUDOS = Set.of("brasa", "gota", "folha", "petala", "espinho", "polen", "pedra", "areia", "cristal", "risco", "pena", "faisca", "floco", "nota", "estrelinha",
			"coracao", "seta", "barro", "rebite", "confete", "caquinho", "sombrinha"), MIUDO_GRANDE = Set.of("lanca", "pico", "pedra_grande", "bolha", "corvo", "carta", "pata", "espora");

	/** Um miúdo que dá voltas em torno dele. */
	private static void volta(Cena c, GaloEntity quem, String m, String p, double a0, double raio, double y, int vive, double passo) {
		natural(c.pinta(m, p, c.meio(quem)), p).tam(fino(c, quem) * 1.3, fino(c, quem) * 0.6).vive(vive).laco(3).beiras(2, 3)
				.guia((t, idade) -> t.vai(c.pes(quem).add(c.roda(a0 + idade * passo, raio, y * c.altura(quem) + 0.03 * idade))));
	}

	/** O estalo da pancada: um ouriço de luz que estoura e lascas que voam para todo lado. */
	private static void estalo(Cena c, String p, Vec3 onde, double u) {
		c.pinta("estrela", p, onde).tam(0.5 * u, 1.05 * u).vive(8).beiras(0, 5).quadro(0).tomba(c.qualquer(), c.sorte(0, 6), 0.08);
		c.pinta("estrela", p, onde).tam(0.7 * u, 1.55 * u).vive(6).beiras(0, 3).quadro(1).tomba(c.qualquer(), c.sorte(0, 6), 0.05);
		lascas(c, p, onde, 9, 1.15 * u);
	}

	/** Lascas compridas que saem do meio e afinam no ar. */
	private static void lascas(Cena c, String p, Vec3 onde, int n, double u) {
		for (int j = c.quantos(n); j > 0; j--) {
			final Vec3 v = c.qualquer().add(c.eu == c.ele ? Vec3.ZERO : c.rumo().scale(-0.25)).normalize();
			c.pinta("lasca", p, onde.add(v.scale(0.35 * u))).tam(0.34 * u, 0.2 * u).vive(6 + c.rnd.nextInt(4)).beiras(0, 5).eixo(v).anda(v.scale(0.2 * u)).peso(0, 0.8);
		}
	}

	/** Passou do lado: o vento do golpe segue e a poeira sobe. */
	static void passar(Cena c) {
		final double u = c.porte();
		for (int j = c.quantos(6); j > 0; j--)
			c.pinta("risco", "ar", c.meio(c.ele).add(c.lado().scale(c.sorte(-0.5, 0.5) * u)).add(0, c.sorte(-0.4, 0.4) * u, 0)).tam(0.25 * u, 0.4 * u).vive(8).eixo(c.rumo()).anda(c.rumo().scale(0.2)).beiras(1, 4);
		for (int j = c.quantos(5); j > 0; j--)
			c.pinta("fumaca", "neutro", c.pes(c.ele).add(c.roda(j * 1.3, 0.4 * u, 0.08))).tam(0.1 * u, 0.22 * u).vive(12).anda(c.roda(j * 1.3, 0.04, 0.01)).beiras(1, 8).quadro(j % 3).tomba(CIMA, j, 0.1);
	}

	/** Machucou em dobro: uma estrela de ouro por cima e a onda no chão. */
	static void emCheio(Cena c) {
		final double u = c.porte();
		c.pinta("estrela", "ouro", c.encosta()).tam(0.5 * u, 1.35 * u).vive(10).beiras(0, 5).tomba(c.qualquer(), 0, 0.06);
		lascas(c, "ouro", c.encosta(), 12, 1.35 * u);
		c.pinta("anel", "ouro", c.pes(c.ele).add(0, 0.04, 0)).tam(0.4 * u, 2.1 * u).vive(11).beiras(0, 3).deitada(0, 0);
		for (int j = c.quantos(8); j > 0; j--)
			solto(c, "estrelinha", "ouro", c.meio(c.ele), c.qualquer().add(0, 0.5, 0).scale(0.16), 0.1 + 0.04 * u);
	}
}
