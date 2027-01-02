package br.galetocraft.client.golpe;

import java.util.Set;

import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Efeitos.Gesto;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O vocabulário das receitas (ferramentas/efeitos_golpes.py). Cada gesto acontece numa hora: o preparo e o caminho são marcados
 * quando o golpe começa e terminam na batida; o resto acontece quando ele bate. Medidas em "portes" (o tamanho de quem leva).
 */
final class Gestos {
	/** O que acontece antes da batida: o preparo de quem bate e o caminho até quem leva. */
	static final Set<String> ANTES = Set.of("carga", "orbe", "circulo", "aura", "rastro", "arma", "mira", "ceu", "notas",
			"atira", "sopro", "feixe", "chicote", "corre", "brota", "cai", "aneis", "rajada", "golpe", "tornado", "bando", "palco", "lamina", "varredura");
	/** O que acontece na batida e depois dela. */
	static final Set<String> DEPOIS = Set.of("estrela", "corte", "garra", "espalha", "anel", "estouro", "racha", "picos", "coluna", "gira", "prende", "raio", "arcos",
			"gruda", "nuvem", "chove", "selo", "ondula", "suga", "escudo", "setas", "cura", "orbita", "armadilha", "arena", "banho", "acende", "abre");

	private static final Vec3 CIMA = new Vec3(0, 1, 0);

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
		return q == null ? padrao : q.equals("eu") || q.equals("arma") ? c.eu : c.ele;
	}

	/** Pedra, areia, barro e madeira têm a luz do lugar; o resto brilha. */
	private static Peca natural(Peca t, String paleta) {
		return Set.of("terra", "areia", "lodo", "madeira", "cinza", "porcelana").contains(paleta) ? t.apagada() : t;
	}

	/** Um miúdo do jeito que ele se move: pedra cai, folha balança, brasa sobe. */
	static Peca solto(Cena c, String qual, String paleta, Vec3 onde, Vec3 v, double tam) {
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
		final double k = g.numero("t", 1), u = c.cabe(c.porte() * k, c.ele), meu = c.cabe(c.corpo(c.eu) * k, c.eu);
		switch (g.nome()) {
			// ---- preparo
			case "palco" -> Palco.abre(c, p, (int) g.numero("dura", T - agora + 14)); // o mundo escurece em volta dos golpes grandes
			case "lamina" -> { // o fio da arma (ou a ponta da asa) deixa a luz dele no ar do começo ao fim do golpe
				final String qual = g.coisa(0, "arma");
				final int ate = T + (int) g.numero("dura", 12);
				risca(c, p, agora, ate, 0.085 * k, 0.17, qual);
				if (qual.equals("arma"))
					risca(c, p, agora, ate, 0.07 * k, 0.17, "arma_meio");
			}
			case "carga" -> { // o elemento se junta num ponto do corpo e vai atrás dele, no gesto do galeto
				final String onde = g.coisa(0, "bico");
				final int dura = Math.max(3, T - agora);
				junta(c, p, onde, 0.62 * meu, dura);
				risca(c, p, Math.max(agora, T - 13), T + 2, 0.06, 0.1, "asa_e", "asa_d");
				final Peca nucleo = c.filme(Cena.daMateria("bola", p), p, c.ponto(c.eu, onde), 0.3 * meu).tam(0.05 * meu, 0.3 * meu).vive(dura).laco(1);
				nucleo.eixo(CIMA).guia((t, idade) -> t.vai(c.ponto(c.eu, onde).add(0, -0.08 * meu, 0)));
				c.caminho(Math.max(agora, T - 14), T - 3, i -> {
					for (int n = c.quantos(1); n > 0; n--) { // o que há em volta é puxado do chão
						final Vec3 longe = c.roda(c.sorte(0, 6.3), c.sorte(0.7, 1.2) * meu, 0);
						final double sobe = c.sorte(-0.1, 0.2) * meu;
						c.pinta(m, p, c.pes(c.eu).add(longe)).tam(fino(c, c.eu), fino(c, c.eu) * 0.6).vive(8).laco(3).beiras(2, 1).guia((t, idade) -> {
							final double f = Math.min(1, idade / 8.0), e = f * f;
							final Vec3 a = c.pes(c.eu).add(longe.scale(1 - 0.3 * f)).add(0, sobe * f, 0);
							t.vai(a.lerp(c.ponto(c.eu, onde), e));
						});
					}
				});
			}
			case "orbe" -> { // uma bola de força que cresce num ponto
				final String onde = g.coisa(0, "alto"), coisa = g.coisa(1, "clarao");
				final int dura = Math.max(3, T - agora);
				junta(c, p, onde, 0.8 * meu, dura);
				if (coisa.equals("clarao"))
					c.filme(Cena.daMateria("bola", p), p, c.ponto(c.eu, onde), 0.6 * meu).tam(0.12 * meu, 0.62 * meu).vive(dura).laco(1).eixo(CIMA).guia((x, idade) -> x.vai(c.ponto(c.eu, onde)));
				else {
					final Peca t = c.pinta(coisa, p, c.ponto(c.eu, onde)).tam(0.12 * meu, 0.52 * meu).vive(dura).beiras(3, 1).cubinhos(5, 0).rolo(0, RODAM.contains(coisa) ? 0.12 : 0).laco(4)
							.guia((x, idade) -> x.vai(c.ponto(c.eu, onde)));
					if (DE_CARA.contains(coisa))
						t.olha();
				}
			}
			case "circulo" -> { // o círculo do terreiro no chão
				final GaloEntity quem = em(c, g, c.eu);
				final double r = Math.max(quem.getBbWidth(), 0.7) * 1.25 * k;
				c.pinta("circulo", p, c.pes(quem)).tam(r * 0.3, r).vive(Math.max(8, T - agora) + 8).beiras(4, 6).laco(5).deitada(0, 0.05).guia((t, idade) -> t.vai(c.pes(quem)));
				Luz.acende(c, p, 2, c.pes(quem).add(0, 0.3, 0), r * 1.1, 0.9, Math.max(8, T - agora) + 8).sobe(5).firme().segue(() -> c.pes(quem).add(0, 0.3, 0));
				c.caminho(agora + 2, T, i -> {
					if (i % 2 == 0)
						c.pinta(m, p, c.pes(quem).add(c.roda(c.sorte(0, 6.3), r, 0.05))).tam(fino(c, quem), 0.02).vive(12).anda(new Vec3(0, 0.05, 0)).laco(3);
				});
			}
			case "aura" -> { // a matéria do golpe sobe em volta de quem bate
				final String coisa = g.coisa(0, m);
				final int comeca = Math.max(agora, T - 17);
				c.caminho(comeca, comeca + 1, i -> {
					envolve(c, c.eu, p, T - comeca + 4, k);
					Chao.cacos(c, c.pes(c.eu), 5, 0.6 * meu, 0.7);
				});
				if (!coisa.equals(m) && !coisa.equals("labareda") && !coisa.equals("fumaca"))
					c.caminho(comeca, T, i -> {
						for (int n = c.quantos(1); n > 0; n--)
							c.pinta(coisa, p, c.pes(c.eu).add(c.roda(c.sorte(0, 6.3), c.eu.getBbWidth() * 0.7, c.sorte(0, 0.4)))).tam(0.2 * meu, 0.06).vive(13).anda(new Vec3(0, 0.05 + 0.03 * meu, 0)).laco(3).cubinhos(2, 5);
					});
				else if (coisa.equals("fumaca"))
					c.caminho(comeca + 2, comeca + 3, i -> fumo(c, p, c.pes(c.eu).add(0, 0.2, 0), 0.7 * meu, 24, Vec3.ZERO));
			}
			case "rastro" -> { // a corrida: o arranque levanta o chão, e o corpo inteiro deixa o elemento por onde passa
				final int sai = Math.max(agora, T - 9);
				c.caminho(sai, sai + 1, i -> {
					final Vec3 tras = c.rumo().scale(-1);
					final Peca po = c.filme("neutro_onda", g.opcoes().containsKey("p") ? p : "neutro", c.pes(c.eu), 0.72 * meu).encara(tras).apagada();
					if (!g.opcoes().containsKey("p"))
						Chao.daCorDoChao(po, c.mundo, c.pes(c.eu));
					Chao.cacos(c, c.pes(c.eu), 8, 0.4 * meu, 0.9);
					EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> Pontas.onde(c.eu, "peito"), 0.17 * meu, T - sai + 2, 9, 0.12));
				});
				c.caminho(sai, T + 2, i -> {
					final Vec3 tras = c.rumo().scale(-1);
					for (int n = c.quantos(1.5); n > 0; n--) {
						final Vec3 onde = c.meio(c.eu).add(c.lado().scale(c.sorte(-0.6, 0.6) * c.eu.getBbWidth())).add(0, c.sorte(-0.4, 0.45) * c.altura(c.eu), 0).add(tras.scale(0.3 * meu));
						solto(c, m, p, onde, tras.scale(c.sorte(0.05, 0.16)), fino(c, c.eu));
						c.pinta("risco", p, onde.add(tras.scale(0.3))).tam(0.2 * meu, 0.34 * meu).forma(0.5, 1.15, 0.5).vive(6).eixo(tras).anda(tras.scale(0.12));
					}
				});
			}
			case "arma" -> { // a coisa aparece por cima dele, cresce e some na hora de bater
				final String coisa = g.coisa(0, "lanca");
				c.pinta(coisa, p, c.ponto(c.eu, "alto")).tam(0.5 * meu, 0.66 * meu).vive(Math.max(3, T - 4 - agora)).beiras(0, 0).cubinhos(6, 3).eixo(CIMA).rolo(0, 0.22)
						.guia((t, idade) -> t.vai(c.ponto(c.eu, "alto").add(0, 0.25 * meu + 0.05 * Math.sin(idade * 0.5), 0)));
				junta(c, p, "alto", 0.7 * meu, Math.max(3, T - 5 - agora));
				c.daqui(2, () -> brilhos(c, "estrelinha", p, c.ponto(c.eu, "alto").add(0, 0.25 * meu, 0), 5, 0.5 * meu));
			}
			case "mira" -> { // a sombra no chão avisa de onde vem
				final double r = 0.95 * u;
				final int dura = Math.max(4, T - agora);
				c.pinta("aro", p, c.pes(c.ele)).tam(r * 1.9, r * 0.75).vive(dura).beiras(0, 1).deitada(0, 0.08).guia((t, idade) -> t.vai(c.pes(c.ele)));
				c.pinta("aro", g.opcoes().getOrDefault("sombra", p), c.pes(c.ele)).tam(r * 0.9, r * 0.35).vive(dura).beiras(0, 1).deitada(0, -0.12).guia((t, idade) -> t.vai(c.pes(c.ele)));
				Luz.acende(c, p, 2, c.pes(c.ele).add(0, 0.1, 0), r, 0.9, dura).sobe(dura - 1).segue(() -> c.pes(c.ele).add(0, 0.1, 0));
				c.caminho(Math.max(agora, T - 10), T, i -> { // o chão já treme antes de abrir
					if (i % 3 == 0)
						Chao.cacos(c, c.pes(c.ele), 3, r * 0.7, 0.5);
				});
			}
			case "ceu" -> { // sol, lua ou nuvem por cima da luta
				final GaloEntity quem = em(c, g, c.ele);
				final double alto = c.altura(quem) + 1.6 * c.corpo(quem) + 0.4;
				final String coisa = g.coisa(0, "sol");
				final int dura = Math.max(6, T - agora) + 14;
				c.noCeu = () -> c.pes(quem).add(0, alto, 0);
				if (coisa.equals("fumaca")) { // nuvem: uns tufos grandes juntos, que rolam
					for (int j = 0; j < 3; j++) {
						final Vec3 l = c.lado().scale((j - 1) * 0.75 * c.corpo(quem) * k).add(c.rumo().scale((j % 2 - 0.5) * 0.4 * c.corpo(quem) * k));
						final double y = (j % 2) * 0.22 * k;
						c.filme("nuvem_solta", p, c.pes(quem).add(0, alto, 0), (0.95 - 0.12 * Math.abs(j - 1)) * c.corpo(quem) * k).vive(dura + 6).espera(j * 2).rolo(j * 2, 0.02).guia((t, idade) -> t.vai(c.pes(quem).add(l).add(0, alto + y, 0)));
					}
					return;
				}
				Luz.acende(c, p, 3, c.pes(quem).add(0, alto, 0), 1.5 * c.corpo(quem) * k, 1.1, dura).sobe(8).firme().soNoAr().segue(() -> c.pes(quem).add(0, alto, 0));
				Luz.acende(c, p, 2, c.pes(quem).add(0, 0.2, 0), 1.6 * c.corpo(quem) * k, 0.9, dura).sobe(8).firme().segue(() -> c.pes(quem).add(0, 0.2, 0));
				final Peca astro = (DE_CARA.contains(coisa) ? c.pinta(coisa, p, c.pes(quem).add(0, alto, 0)).olha() : c.pinta(coisa, p, c.pes(quem).add(0, alto, 0)).rolo(0, 0.08));
				if (coisa.equals("lua")) // a lua não pisca: ou é a crescente ou é o eclipse ("eclipse:sim")
					astro.quadro(g.opcoes().containsKey("eclipse") ? 0 : 1);
				else
					astro.laco(5);
				astro.tam(0.2 * meu, 0.95 * c.corpo(quem) * k).vive(dura).beiras(6, 0).cubinhos(5, 7)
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
			case "sopro" -> { // o elemento sai do bico num cone e engole quem leva
				final String coisa = g.coisa(0, "labareda");
				final int sai = Math.max(agora, T - 8), dura = T - sai + 6;
				final String materia = coisa.equals("redemoinho") ? "ar_sopro" : Cena.daMateria("sopro", p);
				c.caminho(sai, sai + 1, i -> {
					final double cubo = 0.052 * Math.max(0.75, u);
					EfeitosDosGolpes.solta(new Peca(c.mundo, materia, p, c.ponto(c.eu, "bico"))).tam(cubo * 24).vive(dura).beiras(0, 0).laco(1).cubinhos(0, 5).guia((t, idade) -> {
						final Vec3 b = c.ponto(c.eu, "bico"), d = c.meio(c.ele).subtract(b);
						t.vai(b);
						t.eixo(d);
						t.forma(1, Math.min(1, (idade + 1) / 6.0) * (d.length() + 0.35 * u) / (56 * cubo), 1);
					});
					Luz.acende(c, p, 2, c.ponto(c.eu, "bico"), 1.1 * u, 0.9, dura).firme().segue(() -> c.ponto(c.eu, "bico"));
				});
				c.caminho(sai + 5, T + 5, i -> {
					final Vec3 b = c.ponto(c.eu, "bico"), v = c.meio(c.ele).subtract(b);
					for (int n = c.quantos(1.4); n > 0; n--)
						solto(c, m, p, b.add(v.scale(c.sorte(0.3, 1))).add(c.qualquer().scale(0.3 * u)), v.scale(0.06).add(c.qualquer().scale(0.06)), fino(c, c.ele));
				});
			}
			case "feixe" -> { // uma linha acesa liga os dois
				final String coisa = g.coisa(0, "jato"), de = g.coisa(1, "bico");
				final int dura = 3 + (int) g.numero("dura", 5) + 4;
				final double torto = g.numero("torto", 0);
				final String filme = coisa.equals("raio") && torto > 0.03 ? "eletrico_feixe" : Cena.daMateria("feixe", p);
				junta(c, p, de, 0.5 * meu, Math.max(2, T - 3 - agora));
				c.caminho(T - 3, T - 2, i -> {
					EfeitosDosGolpes.solta(new Feixe(c.mundo, filme, p, () -> c.ponto(c.eu, de), () -> c.meio(c.ele), 0.95 * u, 3)).calma(c.calmo).vive(dura).beiras(1, 0);
					Luz.acende(c, p, 3, c.ponto(c.eu, de), 0.8 * u, 1, dura).firme().soNoAr().segue(() -> c.ponto(c.eu, de));
					Luz.acende(c, p, 2, c.meio(c.ele), 1.5 * u, 1, dura).sobe(3).firme().segue(() -> c.meio(c.ele));
				});
				c.caminho(T, T + dura - 5, i -> {
					for (int n = c.quantos(2); n > 0; n--)
						solto(c, m, p, c.encosta(), c.qualquer().add(c.rumo().scale(-0.8)).scale(c.sorte(0.08, 0.2)), fino(c, c.ele));
				});
			}
			case "chicote" -> { // a linha sai da cauda (ou do peito), sobe, desce e estala no alvo
				final String de = g.coisa(1, "peito");
				final double grosso = 0.085 * u;
				final Cordao.Caminho linha = t -> {
					final double f = Math.min(1, t / 7), solta = Math.max(0, t - 8) / 6;
					final Vec3 a = c.ponto(c.eu, de), b = c.meio(c.ele), d = b.subtract(a), l = c.lado();
					final Vec3 ponta = a.add(d.scale(f)).add(0, (1 - f) * 1.7 * u + 0.25 * u * Math.sin(f * Math.PI) - 0.9 * u * solta, 0).add(l.scale(Math.sin(f * Math.PI * 1.5) * 0.7 * u));
					final Vec3 alca = a.add(d.scale(0.5 * f)).add(0, (0.9 - 1.1 * f * f) * u, 0).subtract(l.scale(0.45 * u * (1 - f) + 0.25 * u * Math.sin(t * 1.3)));
					return s -> a.scale((1 - s) * (1 - s)).add(alca.scale(2 * s * (1 - s))).add(ponta.scale(s * s));
				};
				c.caminho(T - 7, T - 6, i -> {
					EfeitosDosGolpes.solta(new Cordao(c.mundo, p, grosso, Set.of("cipo", "raiz").contains(g.coisa(0, "cipo")), linha)).tam(1).vive(14).beiras(2, 5);
					final int nasceu = c.t;
					EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> linha.agora(c.t - nasceu + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)).apply(1), 0.11 * u, 9, 8, 0.1));
				});
			}
			case "corre" -> { // uma parede vem pelo chão, cresce e quebra em cima dele
				final String coisa = g.coisa(0, "onda");
				final double n = g.numero("n", 3), larga = (0.72 + 0.2 * n) * u;
				final int leva = Math.max(3, Math.min(T - agora, (int) g.numero("leva", 10)));
				c.caminho(T - leva, T - leva + 1, i -> {
					final Vec3 a = c.pes(c.eu).add(c.rumo().scale(0.7 * meu)), b = c.pes(c.ele).subtract(c.rumo().scale(0.35 * larga));
					final String filme = coisa.equals("redemoinho") ? "ar_coluna" : Cena.daMateria("onda", p);
					natural(c.filme(filme, p, a, larga), p).vive(leva + 9).encara(c.rumo()).guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / leva);
						t.vai(a.lerp(b, f * (0.4 + 0.6 * f)));
					});
					if (acende(p))
						Luz.acende(c, p, 2, a, 1.2 * larga, 0.9, leva + 8).firme().segue(() -> {
							final double f = Mth.clamp((c.t - T + leva) / (double) leva, 0, 1);
							return a.lerp(b, f * (0.4 + 0.6 * f)).add(0, 0.5 * u, 0);
						});
				});
				c.caminho(T - leva, T + 1, i -> {
					final double f = Math.min(1, (double) i / leva);
					final Vec3 onde = c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.85 * f);
					Chao.cacos(c, onde, 3, 0.7 * larga, 0.8);
					for (int j = c.quantos(2.4); j > 0; j--)
						solto(c, m, p, onde.add(c.lado().scale(c.sorte(-0.8, 0.8) * larga)), c.rumo().scale(0.05).add(0, c.sorte(0.08, 0.24), 0), fino(c, c.ele) * 1.1);
					if (i % 4 == 2)
						Chao.marca(c, familia(p), p, onde, 0.6 * larga, 34);
				});
			}
			case "brota" -> { // vão brotando pelo chão, cada um maior, até chegar
				final String coisa = g.coisa(0, "pico");
				final int n = 5, leva = Math.max(3, Math.min(T - agora, (int) g.numero("leva", 10)));
				for (int j = 0; j < n; j++) {
					final double f = (j + 1.0) / (n + 1);
					final int andar = j;
					c.caminho(T - leva + (int) (f * leva), T - leva + (int) (f * leva) + 1, i -> {
						final Vec3 onde = c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.75 * f).add(c.lado().scale(c.sorte(-0.2, 0.2) * u));
						if (coisa.equals("racha"))
							c.pinta(coisa, p, onde.add(0, 0.02 + 0.002 * andar, 0)).tam((0.4 + 0.3 * f) * u).vive(18).beiras(0, 0).cubinhos(0, 7).deitada(andar * 1.7, 0).guia((t, idade) -> t.quadro(Math.min(2, idade)));
						else if (coisa.equals("flor"))
							c.pinta(coisa, p, onde).tam((0.3 + 0.3 * f) * u).vive(18).beiras(1, 0).cubinhos(0, 6).eixo(CIMA).rolo(j(andar), 0.05).guia((t, idade) -> {
								t.quadro(idade / 2);
								t.vai(onde.add(0, 0.42 * t.tamanho(0), 0));
							});
						else
							broto(c, p, onde, (0.42 + 0.26 * f) * u, 0);
						Chao.cacos(c, onde, 5, 0.3 * u, 0.9);
						Chao.pula(c, onde, 0.8, 0.2);
						solto(c, m, p, onde.add(0, 0.1, 0), new Vec3(0, 0.16, 0), fino(c, c.ele) * 1.2);
					});
				}
			}
			case "aporta" -> { // um navio sobe do chão atrás dele, de velas cheias, balança e vai embora
				final int vem = Math.max(agora, T - (int) g.numero("cedo", 20)), dura = (int) g.numero("dura", 44);
				c.caminho(vem, vem + 1, i -> {
					final double t0 = 1.35 * meu;
					final Vec3 cima = c.rumo().cross(CIMA);
					c.pinta(g.coisa(0, "navio"), p, c.pes(c.eu)).tam(t0).vive(dura).beiras(0, 0).cubinhos(5, 12).costas(cima, cima).guia((t, idade) -> {
						final double f = Math.min(1, idade / 14.0), sobe = 1 - (1 - f) * (1 - f) * (1 - 2.4 * f); // passa um pouco da conta e assenta
						t.vai(c.pes(c.eu).subtract(c.rumo().scale(0.95 * t0)).add(0, t0 * (-1.1 + 1.95 * sobe), 0));
						t.eixo(CIMA.add(c.lado().scale(0.1 * Math.sin(idade * 0.2))).add(c.rumo().scale(0.16 * Math.cos(idade * 0.16) - 0.3 * (1 - f))));
					});
				});
				c.caminho(vem, vem + 16, i -> {
					for (int j = c.quantos(3); j > 0; j--)
						solto(c, m, p, c.pes(c.eu).subtract(c.rumo().scale(c.sorte(0.2, 2.2) * meu)).add(c.lado().scale(c.sorte(-0.8, 0.8) * meu)), new Vec3(0, c.sorte(0.16, 0.4), 0), fino(c, c.eu) * 1.3);
				});
			}
			case "cai" -> { // cai do céu em cima dele
				final String coisa = g.coisa(0, "pedra_grande");
				final int n = (int) g.numero("n", 1), leva = Math.max(3, Math.min(T - agora, 7));
				c.deCima = true;
				for (int j = 0; j < n; j++) {
					final int atraso = j * 2;
					final Vec3 desvio = n == 1 ? Vec3.ZERO : c.roda(j * 2.4, 0.5 * u, 0);
					c.caminho(T - leva + atraso, T - leva + atraso + 1, i -> {
						final double cima = 4.6 * u + 2, t0 = (n == 1 ? 0.66 : 0.42) * u;
						final boolean gira = g.opcoes().containsKey("gira");
						final Peca t = natural(c.pinta(coisa, p, c.meio(c.ele)), p).tam(t0).vive(leva + 5).beiras(0, 0).cubinhos(2, 4).guia((x, idade) -> {
							final double f = Math.min(1, (double) idade / leva);
							x.vai(c.pes(c.ele).add(desvio).add(0, c.altura(c.ele) * 0.85 + 0.4 * t0 + cima * (1 - f * f), 0));
						});
						if (gira)
							t.tomba(c.qualquer(), 0, 0.35);
						else
							t.eixo(new Vec3(0, -1, 0));
						EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> t.morta() ? null : t.onde(parcial()).add(0, 0.4 * t0, 0), 0.3 * t0, leva + 1, 6, 0.05));
						if (acende(p))
							Luz.acende(c, p, 2, c.alto(c.ele), 1.2 * t0 + 0.5, 0.9, leva + 3).firme().segue(() -> new Vec3(t.x, t.y, t.z));
					});
				}
			}
			case "aneis" -> // o som vai em ondas
				c.caminho(Math.max(agora, T - 10), T, i -> {
					if (i % 4 != 0)
						return;
					final int leva = 7;
					final Vec3 a = c.ponto(c.eu, "bico");
					c.filme("som_bola", p, a, 0.72 * u).tam(0.3 * u, 1.1 * u).vive(leva + 1).laco(1).cubinhos(1, 3).guia((t, idade) -> {
						t.eixo(c.meio(c.ele).subtract(a));
						t.vai(a.lerp(c.encosta(), (double) idade / leva));
					});
					Luz.acende(c, p, 3, a, 0.5 * u, 0.7, 6).soNoAr();
				});
			case "golpe" -> arma(c, g, p, u);
			case "tornado" -> {
				final int leva = Math.max(4, Math.min(T - agora, 12));
				c.caminho(T - leva, T - leva + 1, i -> {
					final Vec3 a = c.pes(c.eu).add(c.rumo().scale(0.5 * meu));
					natural(c.filme("ar_coluna", p, a, Math.max(1.35 * u, 0.9 * c.altura(c.ele))), p).vive(leva + 13).guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / leva), b = idade * 0.6;
						t.vai(a.lerp(c.pes(c.ele), f * (0.5 + 0.5 * f)).add(Math.cos(b) * 0.1 * u, 0, Math.sin(b) * 0.1 * u));
					});
					if (acende(p))
						Luz.acende(c, p, 2, a, 1.6 * u, 0.8, leva + 10).firme().segue(() -> a.lerp(c.pes(c.ele), Mth.clamp((c.t - T + leva) / (double) leva, 0, 1)).add(0, 0.6 * u, 0));
				});
				c.caminho(T - leva, T + 8, i -> {
					final double f = Math.min(1, (double) i / leva), a = i * 1.1;
					final Vec3 pe = c.pes(c.eu).lerp(c.pes(c.ele), 0.15 + 0.85 * f);
					Chao.cacos(c, pe, 3, 0.6 * u, 1.2);
					solto(c, m, p, pe.add(c.roda(a, 0.55 * u, c.sorte(0.1, 1.5) * u)), new Vec3(-Math.sin(a), 0.4, Math.cos(a)).scale(0.14), fino(c, c.ele) * 1.2);
				});
			}
			case "bando" -> { // aves de luz passam por cima dele e atravessam o outro
				final String coisa = g.coisa(0, "corvo");
				final int n = (int) g.numero("n", 3), leva = Math.max(4, Math.min(T - agora, (int) g.numero("leva", 9)));
				for (int j = 0; j < n; j++) {
					final double lado = n == 1 ? 0 : (j - (n - 1) / 2.0) * 0.8, alto = 0.3 + 0.35 * (j % 2);
					final boolean primeira = j == 0;
					c.caminho(T - leva + j % 3, T - leva + j % 3 + 1, i -> {
						final double w = c.cabe(u, c.ele); // uma ave só nasce pequena em cima dele e abre as asas até o outro; o bando vem de trás
						final Vec3 a = c.alto(c.eu).subtract(c.rumo().scale((n == 1 ? 0.2 : 1.2) * meu)).add(c.lado().scale(lado * 1.6 * w)).add(0, alto * w, 0);
						final Vec3 b = c.meio(c.ele).add(c.lado().scale(lado * 0.25 * w)), d = b.subtract(a);
						final Peca ave = c.pinta(coisa, p, a).tam((n == 1 ? 0.3 : 0.46) * w, (n == 1 ? 1.05 : 0.46) * w).vive(leva + 6).beiras(0, 0).cubinhos(3, 5).laco(2);
						ave.guia((t, idade) -> {
							final double f = (double) idade / leva, curva = (n == 1 ? 0.55 : -0.5) * w * Math.sin(Math.min(1, f) * Math.PI);
							t.eixo(d.add(0, (n == 1 ? 1.6 : -1.5) * w * Math.cos(Math.min(1, f) * Math.PI), 0));
							t.vai(a.add(d.scale(f)).add(0, curva, 0));
							if (idade > 0 && idade < leva && idade % 2 == 0)
								solto(c, m, p, a.add(d.scale(f)), Vec3.ZERO, fino(c, c.ele));
						});
						if (n > 1)
							EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> ave.morta() ? null : ave.onde(parcial()).subtract(c.rumo().scale(0.2 * w)), 0.07 * w, leva + 2, 6, 0.05));
						for (int ponta = -1; n == 1 && ponta <= 1; ponta += 2) { // cada ponta de asa risca o ar
							final double qual = ponta * 0.6;
							EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> ave.morta() ? null : ave.onde(parcial()).add(c.lado().scale(qual * ave.tamanho(parcial()))).subtract(c.rumo().scale(0.2 * w)), 0.09 * w, leva + 3, 7, 0.05));
						}
						if (n == 1 || primeira)
							Luz.acende(c, p, 2, a, (n == 1 ? 1.4 : 0.8) * w, 1, leva + 4).firme().segue(() -> new Vec3(ave.x, ave.y, ave.z));
					});
				}
			}
			case "varredura" -> varrer(c, p, m, T - (int) g.numero("cedo", 0), (int) g.numero("dura", 26), (int) g.numero("espera", 8), 1.6 * Math.max(0.9, u), 0.9 * u);
			default -> {}
		}
	}

	/** Quantos lugares explodem na fila, quantos ticks de um para o outro, e para que lado a cabeça precisa estar virada (radianos) para o jorro chegar à ponta. */
	private static final int NA_FILA = 7, CADA = 2;
	private static final double VIRADA = 0.7;

	/**
	 * O jorro sai da boca e anda com ela: varre o terreiro de um lado ao outro, e o chão por onde passou racha e fica em brasa. Ele já acabou, e quem
	 * soprou já olha para outro lado, quando a fila inteira explode, um lugar depois do outro. Não para quando o golpe acerta: são várias pancadas.
	 */
	private static void varrer(Cena c, String p, String m, int sai, int dura, int espera, double meia, double u) {
		final Vec3[] pontas = new Vec3[2];
		final java.util.function.Supplier<Vec3> alcanca = () -> {
			final Vec3 b = Pontas.onde(c.eu, "bico"), nuca = Pontas.onde(c.eu, "cabeca"), d = b == null || nuca == null ? null : b.subtract(nuca);
			final double f = d == null ? 1 - 2 * Mth.clamp((c.t - sai) / (double) dura, 0, 1) : Mth.clamp(Math.atan2(d.dot(c.lado()), Math.max(0.05, d.dot(c.rumo()))) / VIRADA, -1, 1);
			return c.pes(c.ele).add(c.lado().scale(f * meia));
		};
		final int acaba = sai + dura, explode = acaba + espera;
		c.durante(sai, sai + 1, i -> {
			EfeitosDosGolpes.solta(new Feixe(c.mundo, Cena.daMateria("feixe", p), p, () -> c.ponto(c.eu, "bico"), alcanca, 1.15 * u, 3)).calma(c.calmo).vive(dura).beiras(1, 0);
			Luz.acende(c, p, 3, c.ponto(c.eu, "bico"), 1.3 * u, 1.1, dura).firme().soNoAr().segue(() -> c.ponto(c.eu, "bico"));
			Luz.acende(c, p, 2, alcanca.get(), 1.9 * u, 1.1, dura + 4).firme().segue(alcanca);
		});
		c.durante(sai + 2, acaba - 1, i -> {
			final Vec3 onde = alcanca.get();
			if (pontas[0] == null)
				pontas[0] = onde;
			pontas[1] = onde;
			Chao.cacos(c, onde, 3, 0.45 * u, 1.2);
			if (i % 3 == 0) {
				natural(c.filme(Cena.daMateria("batida", p), p, onde.add(0, 0.2 * u, 0), 0.8 * u), p).eixo(CIMA.add(c.qualquer().scale(0.3)));
				c.pinta("racha", p, onde.add(0, 0.02 + 0.002 * (i % 8), 0)).tam(0.75 * u).vive(explode + NA_FILA * CADA - c.t).beiras(1, 0).cubinhos(0, 6).deitada(c.sorte(0, 6), 0).guia((t, idade) -> t.quadro(Math.min(2, idade)));
				EfeitosDosGolpes.tremer(0.35f);
			}
			for (int n = c.quantos(2.5); n > 0; n--)
				solto(c, m, p, onde.add(c.qualquer().scale(0.25 * u)).add(0, 0.15, 0), c.qualquer().scale(0.07).add(0, c.sorte(0.1, 0.3), 0), fino(c, c.ele) * 1.3);
		});
		for (int j = 0; j < NA_FILA; j++) {
			final double f = j / (NA_FILA - 1.0);
			final int vez = j;
			c.durante(explode + j * CADA, explode + j * CADA + 1, i -> {
				if (pontas[0] == null)
					return;
				// o maior é o do meio, embaixo de quem leva; os outros ficam um para a frente, um para trás
				final Vec3 onde = pontas[0].lerp(pontas[1], f).add(c.rumo().scale((vez % 2 == 0 ? 0.16 : -0.16) * u));
				final double grande = (0.85 + 0.6 * Math.sin(f * Math.PI)) * u;
				natural(c.filme(Cena.daMateria("coluna", p), p, onde, 1.15 * grande), p).rolo(c.sorte(0, 6), 0);
				natural(c.filme(Cena.daMateria("batida", p), p, onde.add(0, 0.35 * grande, 0), 1.05 * grande), p).eixo(CIMA.add(c.qualquer().scale(0.3)));
				Luz.acende(c, p, 2, onde.add(0, 0.5 * u, 0), 2 * grande, 1.2, 13).sobe(2);
				Chao.pula(c, onde, 0.6 + grande, 0.36);
				Chao.cacos(c, onde, 9, 0.5 * grande, 1.4);
				Chao.marca(c, familia(p), p, onde, 0.9 * grande, 70);
				for (int n = c.quantos(7); n > 0; n--)
					solto(c, m, p, onde, c.qualquer().add(0, 0.7, 0).scale(c.sorte(0.12, 0.3)), fino(c, c.ele) * 1.5);
				if (vez % 3 == 0) {
					c.sons("bate", onde);
					fumo(c, "cinza", onde.add(0, 0.8 * grande, 0), 0.7 * grande, 26, new Vec3(0, 0.05, 0));
				}
				EfeitosDosGolpes.tremer(0.8f);
			});
		}
	}

	/** Uma coisa voando até o alvo, com o rastro do elemento atrás. {@code miudos}: o que ela vai soltando; null nas rajadas. */
	private static void projetil(Cena c, Gesto g, String coisa, String p, String miudos, int voo, double arco, double abre, double tam) {
		final double u = c.cabe(c.porte(), c.ele);
		final String de = g.opcoes().getOrDefault("de", "bico");
		final Vec3 a = c.ponto(c.eu, de).add(c.lado().scale(de.equals("bico") ? 0 : abre * 0.5 * u));
		final boolean gira = g.opcoes().containsKey("gira"), forca = miudos != null && DE_FORCA.contains(coisa);
		final Peca t = forca ? c.filme(Cena.daMateria("bola", p), p, a, 1.75 * tam).vive(voo + 1).laco(1) : natural(c.pinta(coisa, p, a), p).tam(tam * 0.7, tam).vive(voo + 1).beiras(1, 0).laco(2);
		if (gira)
			t.tomba(c.qualquer(), 0, 0.4);
		t.guia((x, idade) -> {
			final double f = Math.min(1, (double) idade / voo);
			final Vec3 b = c.encosta().add(c.rumo().scale(0.2 * u)).add(c.lado().scale(abre * 0.35 * u));
			final Vec3 onde = a.lerp(b, f).add(c.lado().scale(abre * u * Math.sin(f * Math.PI) * 0.8)).add(0, arco * u * 2 * Math.sin(f * Math.PI), 0);
			if (!gira)
				x.eixo(b.subtract(a).add(c.lado().scale(abre * u * Math.cos(f * Math.PI) * 2.2)).add(0, arco * u * 6 * Math.cos(f * Math.PI), 0));
			x.vai(onde);
			if (miudos != null && idade > 0)
				for (int n = c.quantos(1.5); n > 0; n--)
					solto(c, miudos, p, onde.add(c.qualquer().scale(0.08 * u)), c.qualquer().scale(0.02), fino(c, c.ele) * 0.9);
		});
		EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> t.morta() ? null : t.onde(parcial()), miudos == null ? 0.05 + 0.03 * u : (forca ? 0.5 : 0.32) * tam, voo + 1, miudos == null ? 5 : 8, 0.05));
		if (miudos != null && acende(p))
			Luz.acende(c, p, 2, a, 0.6 * u + tam, 0.9, voo + 2).firme().segue(() -> new Vec3(t.x, t.y, t.z));
	}

	/** Um bico, uma garra ou um martelo de luz que bate no alvo, no caminho que o jeito manda. */
	private static void arma(Cena c, Gesto g, String p, double livre) {
		final String coisa = g.coisa(0, "bico"), jeito = g.coisa(1, "estoca");
		final int T = c.bate, leva = Math.max(2, Math.min(T - c.t, jeito.equals("pisa") ? 8 : 6)), sobra = 7;
		final double vira = g.numero("lado", 0);
		c.deCima |= jeito.equals("pisa");
		risca(c, p, Math.max(c.t, T - 9), T + 4, 0.085, 0.13, membro(coisa));
		c.caminho(T - leva, T - leva + 1, i -> {
			final double u = c.cabe(livre, c.ele), tam = 0.78 * u; // só agora: a câmera da Rinha chega perto enquanto o golpe se prepara
			final Vec3 d = c.rumo(), s = c.lado();
			if (jeito.equals("aperta") && coisa.equals("mandibula")) {
				for (int m : new int[] { -1, 1 })
					natural(c.pinta(coisa, p, c.meio(c.ele)), p).tam(tam * 1.05).vive(leva + sobra).beiras(0, 0).cubinhos(3, 5).eixo(new Vec3(0, -m, 0)).guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / leva);
						t.vai(c.meio(c.ele).subtract(d.scale(0.25 * u)).add(0, m * (0.5 + 1.3 * (1 - f * f * f)) * u, 0));
					});
				return;
			}
			final Peca t = c.pinta(coisa, p, c.meio(c.ele)).tam(tam).vive(leva + sobra).beiras(0, 0).cubinhos(3, 5).costas(CIMA, d);
			EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> t.morta() ? null : t.onde(parcial()).add(t.eixo(parcial()).scale(0.72 * tam)), 0.13 * u, leva + 1, 7, 0.08));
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

	/** A parte do corpo que faz este gesto, para ela mesma riscar o ar. */
	private static String[] membro(String coisa) {
		return switch (coisa) {
			case "asa", "palma", "punho", "pluma", "porta", "placa", "ima" -> new String[] { "asa_e", "asa_d" };
			case "pata", "espora" -> new String[] { "pe_e", "pe_d" };
			case "cauda", "tronco", "raiz" -> new String[] { "cauda" };
			case "bico", "mandibula", "tesoura", "flor" -> new String[] { "bico" };
			default -> new String[] { "arma", "asa_d" }; // quem não tem arma na mão bate com a asa
		};
	}

	/** O corpo do galeto deixa o elemento por onde passa depressa: a asa que varre, o pé que sobe, o bico que desce. */
	static void risca(Cena c, String p, int de, int ate, double grosso, double depressa, String... pontas) {
		final boolean[] achou = { false };
		// no primeiro tick do golpe ainda não se sabe onde está a arma dele: ela só é medida quando o galeto é desenhado
		c.caminho(de, Math.min(de + 5, ate), i -> {
			if (achou[0])
				return;
			boolean arma = false;
			for (String q : pontas) {
				if (q.equals("asa_d") && arma || Pontas.onde(c.eu, q) == null)
					continue;
				achou[0] = true;
				arma |= q.equals("arma");
				EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> Pontas.onde(c.eu, q), grosso * c.corpo(c.eu), ate - de - i, 9, depressa));
			}
		});
	}

	/** Uma coluna pequena do elemento, que sai do chão e se desfaz: pico de pedra, cristal, labareda, touceira. */
	private static void broto(Cena c, String p, Vec3 onde, double tam, int atraso) {
		natural(c.filme(Cena.daMateria("coluna", p), p, onde, tam), p).espera(atraso).eixo(CIMA.add(c.qualquer().scale(0.16))).rolo(c.sorte(0, 6), 0);
	}

	/** O elemento sobe em volta do corpo dele e clareia o chão. */
	static Peca envolve(Cena c, GaloEntity g, String p, int dura, double k) {
		if (acende(p))
			Luz.acende(c, p, 2, c.pes(g).add(0, 0.3, 0), 1.5 * c.corpo(g) * k, 0.8, dura).sobe(4).firme().segue(() -> c.pes(g).add(0, 0.3, 0));
		return natural(c.veste(g, Cena.daMateria("aura", p), p, 13, k), p).vive(dura).laco(1).cubinhos(4, 5);
	}

	/** Riscos de força que correm em espiral para um ponto do corpo, e a luz que cresce ali. */
	private static void junta(Cena c, String p, String onde, double raio, int dura) {
		c.filme("junta", p, c.ponto(c.eu, onde), raio * 1.2).tam(raio * 1.35, raio * 0.85).vive(dura).laco(1).cubinhos(2, 2).tomba(CIMA, 0, 0.1).guia((t, idade) -> t.vai(c.ponto(c.eu, onde)));
		if (dura >= 4)
			Luz.acende(c, p, 3, c.ponto(c.eu, onde), raio * 1.5, 1, dura + 1).sobe(dura).segue(() -> c.ponto(c.eu, onde));
	}

	/** Um tufo de fumaça que rola e se desfaz. */
	private static void fumo(Cena c, String p, Vec3 onde, double tam, int dura, Vec3 anda) {
		c.filme("nuvem_solta", p, onde, tam).vive(dura).anda(anda).peso(-0.03, 0.9).rolo(c.sorte(0, 6), 0.02);
	}

	private static double j(int andar) {
		return andar * 1.7;
	}

	static float parcial() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	/** Uma cor desta paleta, de 0 (sombra) a 4 (brilho). */
	static int cor(String paleta, int tom) {
		return Efeitos.get().paleta(paleta)[tom];
	}

	static String familia(String paleta) {
		return Efeitos.get().familia(paleta);
	}

	/** Se isto dá luz: pedra, folha, barro e madeira não dão. */
	static boolean acende(String paleta) {
		return !Set.of("terra", "areia", "lodo", "madeira", "cinza", "porcelana", "planta").contains(paleta);
	}

	private static void brilhos(Cena c, String qual, String p, Vec3 onde, int n, double longe) {
		for (int j = c.quantos(n); j > 0; j--)
			c.pinta(qual, p, onde.add(c.qualquer().scale(c.sorte(0.2, 1) * longe))).tam(0.03, 0.11 + 0.03 * longe).vive(8 + c.rnd.nextInt(6)).espera(c.rnd.nextInt(5)).beiras(3, 4).laco(3);
	}

	// ------------------------------------------------------------------ na batida

	static void bater(Cena c, Gesto g) {
		final String p = tinta(c, g), m = miudo(c, g);
		final double k = g.numero("t", 1), u = c.cabe(c.porte() * k, c.ele);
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
					c.fio(Cena.daMateria("corte", p), p, 1.28 * u, ang + (n == 2 ? j * 112 : j * 137)).espera(j * 2);
			}
			case "garra" -> // três rasgos juntos
				c.fio("garra", p, 1.2 * u, g.numero("ang", -52) * (c.batidas % 2 == 0 ? -1 : 1));
			case "espalha" -> { // voa miúdo para todo lado; "v" é até onde (0.5 = a metade)
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final Vec3 onde = c.meio(quem);
				for (int j = c.quantos(g.numero("n", 12)); j > 0; j--) {
					final Vec3 v = c.qualquer().add(c.rumo().scale(quem == c.ele && c.eu != c.ele ? 0.45 : 0)).add(0, 0.35, 0).scale(c.sorte(0.09, 0.2) * (0.7 + 0.3 * u) * g.numero("v", 1));
					solto(c, coisa, p, onde.add(v.normalize().scale(0.55 * c.corpo(quem) * g.numero("v", 1))), v, fino(c, quem) * c.sorte(1.15, 1.85) * g.numero("t", 1));
				}
			}
			case "anel" -> { // a onda de choque
				final GaloEntity quem = em(c, g, c.ele);
				if (g.coisa(0, "chao").equals("chao")) {
					Chao.onda(c, p, c.pes(quem), 2 * u, 0.5 * Math.min(1.3, u), 13);
					Chao.pula(c, c.pes(quem), 1 + 1.3 * u, 0.26);
				} else
					c.filme("som_batida", p, c.meio(quem), 1.1 * u);
			}
			case "estouro" -> { // o elemento explode, com a fumaça dele
				final Vec3 onde = c.meio(c.ele);
				natural(c.filme(Cena.daMateria("batida", p), p, onde, 1.45 * u), p).eixo(CIMA.add(c.qualquer().scale(0.35))).rolo(c.sorte(0, 6), 0);
				final String cor = g.opcoes().getOrDefault("fumo", p);
				if (g.opcoes().containsKey("fumo") || acende(p) && !Set.of("gelo", "agua", "luz").contains(familia(p)))
					fumo(c, cor.equals(p) ? "cinza" : cor, onde.add(0, 0.4 * u, 0), 0.7 * u, 22, new Vec3(0, 0.05, 0));
				for (int j = c.quantos(8); j > 0; j--)
					solto(c, m, p, onde, c.qualquer().add(0, 0.4, 0).scale(c.sorte(0.12, 0.26)), fino(c, c.ele) * c.sorte(1, 1.7));
				Chao.cacos(c, c.pes(c.ele), 8, 0.6 * u, 1);
				Chao.marca(c, familia(p), p, c.pes(c.ele), 1.1 * u, 70);
			}
			case "racha" -> { // o chão abre e as pedras pulam
				final GaloEntity quem = em(c, g, c.ele);
				c.pinta("racha", p, c.pes(quem).add(0, 0.02, 0)).tam(1.35 * u).vive(34).beiras(0, 0).cubinhos(0, 10).deitada(c.sorte(0, 6), 0).guia((t, idade) -> {
					t.quadro(Math.min(2, idade));
					t.vai(c.pes(quem).add(0, 0.09 * u - 0.022 * u * Math.max(0, idade - 20), 0)); // no fim, o chão assenta
				});
				Chao.pula(c, c.pes(quem), 1.2 + 1.5 * u, 0.42);
				Chao.cacos(c, c.pes(quem), 18, 0.9 * u, 1.25);
				for (int j = c.quantos(9); j > 0; j--) {
					final double a = c.sorte(0, 6.3);
					solto(c, g.coisa(0, "pedra"), g.opcoes().getOrDefault("pedra", p), c.pes(quem).add(c.roda(a, c.sorte(0.3, 1) * u, 0.05)), c.roda(a, 0.05, c.sorte(0.16, 0.34)), fino(c, quem) * c.sorte(0.9, 1.7));
				}
			}
			case "picos" -> { // brotam em volta dele
				final String coisa = g.coisa(0, "pico");
				final int n = (int) g.numero("n", 6);
				final GaloEntity quem = em(c, g, c.ele);
				final double longe = g.numero("longe", 1); // em roda larga eles emolduram o que está no meio, em vez de cobrir
				for (int j = 0; j < n; j++) {
					final Vec3 onde = c.pes(quem).add(c.roda(j * 6.283 / n + 0.4, (j % 2 == 0 ? 0.75 : 1.05) * longe * u, 0));
					if (Set.of("pico", "raiz", "cristal", "labareda").contains(coisa))
						broto(c, p, onde, (j % 2 == 0 ? 0.68 : 0.52) * u, j % 3);
					else
						natural(c.pinta(coisa, p, onde), p).tam((j % 2 == 0 ? 0.46 : 0.36) * u).vive(20).espera(j % 3).beiras(2, 0).cubinhos(0, 6).eixo(CIMA.add(c.qualquer().scale(0.14))).guia((t, idade) -> t.vai(onde.add(0, t.tamanho(0) * 0.95, 0)));
				}
				Chao.pula(c, c.pes(quem), 0.9 + u, 0.3);
				Chao.cacos(c, c.pes(quem), 14, u, 1.1);
			}
			case "coluna" -> { // sobe do chão até acima da cabeça
				final GaloEntity quem = em(c, g, c.ele);
				final double alta = Math.max(c.altura(quem) * 1.45 + 0.5 * u, 1.7 * u);
				natural(c.filme(Cena.daMateria("coluna", p), p, c.pes(quem), alta / 2), p).rolo(c.sorte(0, 6), 0).guia((t, idade) -> t.vai(c.pes(quem)));
				if (acende(p))
					Luz.acende(c, p, 2, c.meio(quem), 2 * u, 1.1, 16).sobe(3).segue(() -> c.meio(quem));
				Chao.pula(c, c.pes(quem), 0.8 + u, 0.34);
				Chao.marca(c, familia(p), p, c.pes(quem), 1.2 * u, 70);
				Chao.cacos(c, c.pes(quem), 10, 0.6 * u, 1.2);
				for (int j = c.quantos(9); j > 0; j--) {
					final double a = c.sorte(0, 6.3);
					solto(c, m, p, c.pes(quem).add(c.roda(a, 0.4 * u, 0.1)), c.roda(a, 0.06, c.sorte(0.2, 0.44)), fino(c, quem) * 1.2);
				}
			}
			case "gira" -> { // um redemoinho em volta
				final GaloEntity quem = em(c, g, c.ele);
				final int dura = (int) g.numero("dura", 16);
				natural(g.coisa(0, "").equals("vento") || familia(p).equals("ar") || familia(p).equals("neutro") ? c.filme("ar_coluna", p, c.pes(quem), Math.max(0.62 * c.altura(quem), u)).vive(dura + 6) : c.veste(quem, Cena.daMateria("aura", p), p, 11, 1.25 * k).vive(dura + 2).laco(1).cubinhos(4, 5), p)
						.guia((t, idade) -> t.vai(c.pes(quem)));
				if (acende(p))
					Luz.acende(c, p, 2, c.meio(quem), 1.6 * u, 0.8, dura + 2).sobe(3).firme().segue(() -> c.meio(quem));
				c.durante(agora, agora + dura - 3, i -> {
					for (int j = c.quantos(1.6); j > 0; j--)
						volta(c, quem, m, p, c.sorte(0, 6.3), 0.85 * u, c.sorte(0.05, 0.9), 10, 0.42);
				});
			}
			case "prende" -> { // laços que se fecham em volta do corpo
				final String coisa = g.coisa(0, "corrente");
				final GaloEntity quem = em(c, g, c.ele);
				final int laços = (int) g.numero("n", 2), dura = (int) g.numero("dura", 24), pedacos = 13;
				if (!Set.of("corrente", "anel", "tranca").contains(coisa)) { // corda, cipó, água, luz: sobem rodando e apertam
					final Peca t = natural(c.veste(quem, familia(p).equals("planta") ? "cipoal" : "laco", p, 13, 1.02), p).vive(dura + 2);
					if (coisa.equals("labareda"))
						envolve(c, quem, p, dura, 1);
					t.quadro(-1);
					return;
				}
				for (int l = 0; l < laços; l++) {
					final double alto = (l + 1.0) / (laços + 1), r1 = Math.max(0.42 * u, quem.getBbWidth() * 0.62), sentido = l % 2 == 0 ? 1 : -1;
					for (int j = 0; j < pedacos; j++) {
						final double a0 = j * 6.283 / pedacos;
						c.pinta(coisa, p, c.meio(quem)).tam(r1 * 0.28).vive(dura).espera(l * 2).beiras(1, 4).laco(3).guia((t, idade) -> {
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
					final Vec3 desvio = n == 1 ? Vec3.ZERO : c.roda(j * 2.1, 0.8 * u, 0);
					final boolean ecos = j > 0; // o primeiro raio é o golpe; os outros, menores, vêm atrás
					c.daqui(j * 3, () -> {
						final Vec3 onde = c.pes(c.ele).add(desvio);
						c.filme("eletrico_coluna", p, onde, Math.max(1.9 * u, 0.9 * c.altura(c.ele) + 0.9) * (ecos ? 0.74 : 1)).rolo(c.sorte(0, 6), 0);
						Luz.acende(c, p, 3, onde.add(0, 0.6, 0), 2.2 * u, 1.3, 9).sobe(1);
						Chao.pula(c, onde, 0.7 + 0.8 * u, 0.3);
						Chao.cacos(c, onde, 7, 0.4 * u, 1.2);
						Chao.marca(c, "eletrico", p, onde, 0.9 * u, 40);
					});
				}
			}
			case "arcos" -> { // faíscas correm pelo corpo
				final GaloEntity quem = em(c, g, c.ele);
				final int dura = (int) g.numero("dura", 14);
				c.veste(quem, "eletrico_aura", p, 13, 1.02).vive(dura + 3).laco(1).cubinhos(0, 3);
				Luz.acende(c, p, 2, c.meio(quem), 1.2 * u, 0.7, dura + 3).sobe(1).firme().segue(() -> c.meio(quem));
			}
			case "gruda" -> { // fica no corpo dele mais um pouco: queima, pinga, floresce
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final int dura = (int) g.numero("dura", 20);
				if (coisa.equals("labareda"))
					Luz.acende(c, p, 2, c.meio(quem), 1.3 * u, 0.7, dura + 8).firme().segue(() -> c.meio(quem));
				c.durante(agora, agora + dura, i -> {
					for (int j = c.quantos(1); j > 0; j--) {
						final Vec3 onde = c.pes(quem).add(c.roda(c.sorte(0, 6.3), 0.5 * Math.max(quem.getBbWidth(), 0.5), c.sorte(0.1, 0.9) * c.altura(quem)));
						if (coisa.equals("labareda")) {
							if (i % 2 == 0) {
								final Vec3 preso = onde.subtract(c.pes(quem));
								c.filme("flama", p, onde, c.sorte(0.5, 0.8) * u).rolo(c.sorte(0, 6), 0).guia((t, idade) -> t.vai(c.pes(quem).add(preso)));
							}
						}
						else
							solto(c, coisa, p, onde, new Vec3(0, 0.01, 0), fino(c, quem) * 1.4);
					}
				});
			}
			case "nuvem" -> { // rola baixo em volta dos pés, com um fiapo de cada lado: quem está dentro continua à vista
				final GaloEntity quem = em(c, g, c.ele);
				final double tam = Math.min(0.42 * u, 0.26 * c.altura(quem) * k), r = quem.getBbWidth() * 0.55 + 0.3 * tam, comeca = c.sorte(0, 6.3);
				for (int j = 0; j < 5; j++) {
					final Vec3 v = c.roda(comeca + j * 2 * Math.PI / 5, r, 0);
					fumo(c, p, c.pes(quem).add(v).add(0, 0.5 * tam, 0), (0.85 + 0.12 * (j % 3)) * tam, 24 + 3 * (j % 3), v.normalize().scale(0.035));
				}
				for (int lado = -1; lado <= 1; lado += 2)
					fumo(c, p, c.pes(quem).add(c.lado().scale(lado * 1.3 * r)).add(0, 0.5 * c.altura(quem), 0), 0.5 * tam, 26, c.lado().scale(lado * 0.01).add(0, 0.03, 0));
			}
			case "chove" -> {
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, m);
				final double grande = MIUDO_GRANDE.contains(coisa) ? 0.3 * u : fino(c, quem) * 1.7;
				c.durante(agora, agora + (int) g.numero("dura", 14), i -> {
					for (int j = c.quantos(g.numero("n", 1.6)); j > 0; j--) {
						final Vec3 onde = c.pes(quem).add(c.roda(c.sorte(0, 6.3), Math.sqrt(c.rnd.nextDouble()) * 1.1 * u, c.altura(quem) + 1.8 * u));
						final Peca gota = natural(c.pinta(coisa, p, onde), p).tam(grande).vive(30).anda(new Vec3(0, -0.24 * (0.7 + 0.5 * u), 0)).peso(0.4, 1).eixo(new Vec3(0, -1, 0)).beiras(1, 0);
						final int cai = Math.max(2, (int) ((c.altura(quem) + 1.8 * u) / (0.34 * (0.7 + 0.5 * u)))) - 1;
						c.daqui(cai, () -> { // chega no chão e respinga
							gota.acabar();
							c.filme("pingo", p, new Vec3(gota.x, c.pes(quem).y, gota.z), Math.max(0.5, 2.6 * grande));
						});
					}
				});
			}
			case "selo" -> { // um desenho carimba no ar, na frente dele
				final GaloEntity quem = em(c, g, c.ele);
				final double cima = g.numero("alto", 0.5);
				final int dura = (int) g.numero("dura", 16);
				final boolean incha = g.coisa(0, "pata").equals("bolha"); // a bolha enche; o carimbo chega grande e assenta
				Luz.acende(c, p, 3, c.meio(quem), 1.1 * u, 0.9, dura).segue(() -> c.meio(quem));
				c.pinta(g.coisa(0, "pata"), p, c.meio(quem)).olha().tam((incha ? 0.15 : 1.35) * u, (incha ? 0.6 : 0.72) * u).vive(dura).beiras(0, 0).cubinhos(3, 6).laco(g.opcoes().containsKey("laco") ? 4 : 0)
						.guia((t, idade) -> t.vai(quem.position().add(0, cima * c.altura(quem) + 0.012 * idade, 0).subtract(c.rumo().scale(0.15 * u))));
			}
			case "abre" -> // um desenho nasce no meio e cresce: flor, asa, olho
{ // a flor abre debaixo dele e o envolve; a ave de luz sobe; o clarão estoura
				final GaloEntity quem = em(c, g, c.ele);
				final String coisa = g.coisa(0, "flor");
				final int dura = (int) g.numero("dura", 14);
				Luz.acende(c, p, 3, c.meio(quem), 1.9 * u, 1, dura + 8).sobe(6).segue(() -> c.meio(quem));
				if (coisa.equals("flor"))
					c.pinta(coisa, p, c.pes(quem)).tam(0.5 * u, 1.5 * u).vive(dura + 8).beiras(0, 0).cubinhos(0, 8).eixo(CIMA).rolo(0, g.numero("roda", 0.03)).guia((t, idade) -> {
						t.quadro(idade / 3);
						t.vai(c.pes(quem).add(0, 0.42 * t.tamanho(0), 0));
					});
				else if (coisa.equals("clarao"))
					c.filme("luz_batida", p, c.meio(quem), 1.35 * u).vive(dura + 4);
				else
					c.pinta(coisa, p, c.meio(quem)).tam(0.4 * u, 1.2 * u).vive(dura + 6).beiras(0, 0).cubinhos(3, 8).laco(2).eixo(CIMA).costas(CIMA, c.rumo().scale(-1))
							.guia((t, idade) -> t.vai(c.meio(quem).add(0, 0.09 * idade * u, 0)));
			}
			case "ondula" -> {
				final GaloEntity quem = em(c, g, c.ele);
				for (int j = 0; j < 3; j++)
					{
						final double raio = (1.1 + 0.35 * j) * u;
						c.daqui(j * 4, () -> Chao.onda(c, p, c.pes(quem), raio, 0.24, 14));
					}
			}

			// ---- o que fica para quem bateu
			case "suga" -> { // a força volta do outro para ele
				final String coisa = g.coisa(0, m);
				final boolean paraMim = !g.coisa(1, "eu").equals("ele");
				final GaloEntity de = paraMim ? c.ele : c.eu, para = paraMim ? c.eu : c.ele;
				final String engole = g.opcoes().get("para"); // "para:bico": vai direto para a boca aberta dele
				final int n = c.quantos(g.numero("n", 9));
				for (int j = 0; j < n; j++) {
					final double curva = c.sorte(-0.8, 0.8), sobe = c.sorte(0.3, 1.1);
					final int voo = 11 + c.rnd.nextInt(5), espera = 3 + j;
					c.daqui(espera, () -> {
						final Vec3 a = c.meio(de).add(c.qualquer().scale(0.3 * u));
						final Peca vem = c.pinta(coisa, p, a).tam(fino(c, c.eu) * 1.6, fino(c, c.eu) * 0.9).vive(voo).beiras(2, 1).laco(3).guia((t, idade) -> {
							final double f = Math.min(1, (double) idade / voo), e = f * f * (3 - 2 * f);
							t.vai(a.lerp(engole == null ? c.meio(para) : c.ponto(para, engole), e).add(c.lado().scale(curva * u * Math.sin(f * Math.PI))).add(0, sobe * u * Math.sin(f * Math.PI), 0));
						});
						EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> vem.morta() ? null : vem.onde(parcial()), 0.055 + 0.02 * u, voo, 6, 0.02));
					});
				}
				if (engole != null)
					return;
				c.daqui(14, () -> {
					c.veste(para, "cura", p, 14, 1.05).vive(14);
					Luz.acende(c, p, 3, c.meio(para), 1.4 * c.corpo(para), 0.9, 12).segue(() -> c.meio(para));
				});
			}
			case "escudo" -> { // escamas em volta: fecham grandes, e logo descem e viram uma roda baixa, para ele aparecer inteiro
				final GaloEntity quem = em(c, g, c.eu);
				final int dura = (int) g.numero("dura", 30);
				final double r = Math.max(quem.getBbWidth() * 0.8, 0.55) * (0.6 + 0.4 * k);
				// a redoma: placas que fecham de baixo para cima, o brilho que corre por elas e o fim em cacos
				c.veste(quem, "escudo", p, 17.5, 1.18 * (0.7 + 0.3 * k)).vive(Math.max(20, dura));
				Luz.acende(c, p, 3, c.meio(quem), 1.5 * c.corpo(quem), 0.9, 16).sobe(6).segue(() -> c.meio(quem));
				final String coisa = g.coisa(0, "placa");
				if (!coisa.equals("placa")) // a coisa da receita (concha, espelho, vela) dá uma volta baixa em torno dele
					for (int j = 0; j < 4; j++) {
						final double a0 = j * 6.283 / 4;
						natural(c.pinta(coisa, p, c.meio(quem)), p).tam(0.24 * c.corpo(quem)).vive(dura).espera(4 + j).beiras(0, 0).cubinhos(4, 6).laco(3).guia((t, idade) -> {
							final double a = a0 + idade * 0.09;
							t.encara(new Vec3(Math.cos(a), 0.15, Math.sin(a)));
							t.vai(c.pes(quem).add(c.roda(a, 1.35 * r, 0.22 * c.altura(quem))));
						});
					}
			}
			case "setas" -> { // sobe ou desce: ficou mais forte, ficou mais fraco
				final GaloEntity quem = em(c, g, c.eu);
				final boolean sobe = !g.coisa(0, "sobe").equals("desce");
				final Peca t = c.veste(quem, "forca", p, 14, 1.12).vive(20);
				if (!sobe) // de cabeça para baixo, do alto para o chão
					t.eixo(new Vec3(0, -1, 0)).guia((x, idade) -> x.vai(c.pes(quem).add(0, 1.15 * Math.max(0.75, c.altura(quem)), 0)));
				Luz.acende(c, p, sobe ? 3 : 2, c.pes(quem).add(0, 0.4, 0), 1.3 * c.corpo(quem), sobe ? 0.9 : 0.5, 18).sobe(4).segue(() -> c.pes(quem).add(0, 0.4, 0));
			}
			case "cura" -> { // corações e brilhos subindo
				final GaloEntity quem = em(c, g, c.eu);
				c.durante(agora, agora + 16, i -> {
					for (int j = c.quantos(0.8); j > 0; j--)
						c.pinta(i % 4 == 0 ? "coracao" : m, p, c.pes(quem).add(c.roda(i * 0.8, quem.getBbWidth() * 0.6 + 0.1, 0.08 + c.sorte(0, 0.5) * c.altura(quem)))).tam(0.08 + 0.05 * c.corpo(quem), 0.05).vive(16).beiras(2, 5)
								.laco(4).olha().anda(new Vec3(0, 0.05, 0));
				});
				c.veste(quem, "cura", p, 14, 1.1).vive(24);
				Luz.acende(c, p, 3, c.pes(quem).add(0, 0.4, 0), 1.6 * c.corpo(quem), 0.9, 24).sobe(6).segue(() -> c.pes(quem).add(0, 0.4, 0));
				Chao.marca(c, "planta", p, c.pes(quem), 0.9 * c.corpo(quem), 44);
			}
			case "orbita" -> { // coisas que dão voltas em torno dele
				final GaloEntity quem = em(c, g, c.eu);
				final String coisa = g.coisa(0, m);
				final int n = (int) g.numero("n", 5), dura = (int) g.numero("dura", 26);
				final double tam = (MIUDOS.contains(coisa) ? 0.14 : 0.27) * c.corpo(quem) * k, r = quem.getBbWidth() * 0.75 + 0.25;
				for (int j = 0; j < n; j++) {
					final double a0 = j * 6.283 / n;
					final Peca t = natural(c.pinta(coisa, p, c.meio(quem)), p).tam(tam * 0.6, tam).vive(dura).beiras(2, 0).cubinhos(2, 6).laco(4);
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
					final Peca nova = natural(c.pinta(coisa, p, a), p).tam(tam * 0.7, chata ? tam * 1.5 : tam).vive(voo + 30).espera(j).beiras(1, 0).cubinhos(0, 9).laco(coisa.equals("racha") ? 14 : 3);
					EfeitosDosGolpes.solta(new Rastro(c.mundo, p, () -> nova.morta() ? null : nova.onde(parcial()), 0.07 * c.corpo(onde), voo + 1 + j, 7, 0.05));
					if (chata)
						nova.deitada(j, coisa.equals("racha") ? 0 : -0.3);
					else
						nova.eixo(CIMA).rolo(j * 1.3, 0);
					nova.guia((t, idade) -> {
						final double f = Math.min(1, (double) idade / voo);
						t.vai(a.lerp(b, f).add(0, 1.3 * Math.sin(f * Math.PI) + (chata ? 0.03 : tam * 0.8 * f), 0));
						if (idade == voo) {
							Chao.onda(c, p, b, tam * 2.4, 0.22, 9);
							Chao.cacos(c, b, 4, 0.2, 0.8);
							Chao.marca(c, familia(p), p, b, tam * 1.7, 50);
							solto(c, m, p, b.add(0, 0.1, 0), new Vec3(0, 0.12, 0), 0.09);
						}
					});
				}
			}
			case "arena" -> { // o clima ou o santuário toma o terreiro inteiro
				final Vec3 centro = c.pes(c.eu).lerp(c.pes(c.ele), c.eu == c.ele ? 0 : 0.5);
				if (!g.opcoes().containsKey("leve"))
				{ // uma onda varre o terreiro inteiro e o chão muda de cara
					Chao.onda(c, p, centro, 6.4, 0.55, 20);
					Chao.pula(c, centro, 5.2, 0.24);
					if (!g.opcoes().containsKey("limpa"))
						Chao.marca(c, familia(p), p, centro, 3.4, 70);
					Luz.acende(c, p, 2, centro.add(0, 0.6, 0), 4.6, 0.8, 34).sobe(7);
				}
				final String coisa = g.coisa(0, m);
				final String jeito = g.coisa(1, "cai");
				c.durante(agora, agora + (int) g.numero("dura", 34), i -> {
					final double cada = g.numero("n", 5);
					for (int j = cada >= 1 ? c.quantos(cada) : c.rnd.nextDouble() < cada ? 1 : 0; j > 0; j--) {
						final Vec3 onde = centro.add(c.roda(c.sorte(0, 6.3), Math.sqrt(c.rnd.nextDouble()) * 5, 0));
						switch (jeito) {
							case "sobe" -> solto(c, coisa, p, onde.add(0, 0.1, 0), new Vec3(0, c.sorte(0.05, 0.12), 0), 0.1).vive(26);
							case "vento" -> solto(c, coisa, p, onde.add(0, c.sorte(0.2, 3), 0), c.rumo().scale(0.38).add(0, c.sorte(-0.02, 0.03), 0), coisa.equals("risco") ? 0.17 : 0.12).vive(14);
							default -> c.pinta(coisa, p, onde.add(0, 4.5, 0)).tam(0.13).vive(16).laco(4).rolo(c.sorte(0, 6), 0.05).anda(new Vec3(0, -0.3, 0)).beiras(1, 2);
						}
					}
				});
			}
			case "banho" -> { // um aro passa pelo corpo e leva embora o que estava ruim
				final GaloEntity quem = em(c, g, c.eu);
				final boolean desce = g.coisa(0, "sobe").equals("desce");
				final double r = quem.getBbWidth() * 0.8 + 0.15;
				c.veste(quem, "luz_aura", p, 13, 1.05).vive(24).laco(1).cubinhos(3, 6);
				Luz.acende(c, p, 3, c.meio(quem), 1.4 * c.corpo(quem), 0.9, 22).sobe(5).segue(() -> c.meio(quem));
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
				final int dura = (int) g.numero("dura", 18);
				envolve(c, quem, p, dura + 6, k);
				c.durante(agora, agora + dura, i -> {
					for (int j = c.quantos(0.8); j > 0; j--)
						solto(c, m, p, c.pes(quem).add(c.roda(c.sorte(0, 6.3), quem.getBbWidth() * 0.6, c.sorte(0.05, 0.5) * c.altura(quem))), new Vec3(0, 0.07, 0), fino(c, quem) * 1.2);
				});
			}
			default -> {}
		}
	}

	/** O que tem cara: fica virado para quem vê, balançando. */
	private static final Set<String> DE_CARA = Set.of("olho", "galo", "coracao", "espelho", "lua", "sol", "carta", "vela", "sino", "tranca", "porta", "punho", "concha", "engrenagem", "ima", "nota");
	/** Coisas compridas e finas: voando, precisam de mais tamanho para se ver. */
	private static final Set<String> FININHAS = Set.of("pluma", "pena", "petala", "folha", "espinho", "risco", "faisca", "gota", "polen", "nota", "floco", "areia", "corte", "espora", "bico", "lanca");
	/** O que é só força, sem forma própria: voa como a bola do elemento. */
	private static final Set<String> DE_FORCA = Set.of("clarao", "bola", "brasa", "faisca", "gota", "bolha", "polen", "sombrinha", "floco", "estrelinha", "labareda", "raio", "jato");
	/** O que roda parado no ar; o resto (galo, olho, coração) fica de pé. */
	private static final Set<String> RODAM = Set.of("clarao", "bola", "engrenagem", "circulo", "aro", "redemoinho", "estrelinha");
	private static final Set<String> MIUDOS = Set.of("brasa", "gota", "folha", "petala", "espinho", "polen", "pedra", "areia", "cristal", "risco", "pena", "faisca", "floco", "nota", "estrelinha",
			"coracao", "seta", "barro", "rebite", "confete", "caquinho", "sombrinha"), MIUDO_GRANDE = Set.of("lanca", "pico", "pedra_grande", "bolha", "corvo", "carta", "pata", "espora");

	/** Um miúdo que dá voltas em torno dele. */
	private static void volta(Cena c, GaloEntity quem, String m, String p, double a0, double raio, double y, int vive, double passo) {
		natural(c.pinta(m, p, c.meio(quem)), p).tam(fino(c, quem) * 1.3, fino(c, quem) * 0.6).vive(vive).laco(3).beiras(2, 3)
				.guia((t, idade) -> t.vai(c.pes(quem).add(c.roda(a0 + idade * passo, raio, y * c.altura(quem) + 0.03 * idade))));
	}

	/** O estalo da pancada: a estrela do elemento e as lascas que voam para todo lado. */
	private static void estalo(Cena c, String p, Vec3 onde, double u) {
		final boolean tem = c.receita.gestos().stream().anyMatch(g -> g.nome().equals("estouro") || g.nome().equals("coluna"));
		final Vec3 d = c.eu == c.ele ? CIMA : c.rumo().scale(-1).add(0, 0.35, 0);
		natural(c.filme(tem ? "neutro_batida" : Cena.daMateria("batida", p), p, onde, (tem ? 0.95 : 1.15) * u), p).eixo(d.add(c.qualquer().scale(0.25))).rolo(c.sorte(0, 6), 0);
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
		final double u = c.cabe(c.porte(), c.ele);
		c.filme("ar_onda", "ar", c.pes(c.ele).add(0, 0.1, 0).subtract(c.rumo().scale(0.4 * u)), 0.95 * u).encara(c.rumo());
		Chao.daCorDoChao(c.filme("neutro_onda", "neutro", c.pes(c.ele), 0.7 * u).encara(c.rumo()).apagada(), c.mundo, c.pes(c.ele));
		Chao.cacos(c, c.pes(c.ele), 4, 0.4 * u, 0.7);
	}

	/** Machucou em dobro: uma estrela de ouro por cima e a onda no chão. */
	static void emCheio(Cena c) {
		final double u = c.cabe(c.porte(), c.ele);
		c.filme("luz_batida", "ouro", c.encosta(), 1.05 * u); // ela marca a pancada; a cor que fica é a do golpe
		lascas(c, "ouro", c.encosta(), 12, 1.35 * u);
		Chao.onda(c, "ouro", c.pes(c.ele), 2.5 * u, 0.5 * Math.min(1.3, u), 14);
		Chao.pula(c, c.pes(c.ele), 1.4 + 1.6 * u, 0.36);
		for (int j = c.quantos(8); j > 0; j--)
			solto(c, "estrelinha", "ouro", c.meio(c.ele), c.qualquer().add(0, 0.5, 0).scale(0.16), 0.1 + 0.04 * u);
	}
}
