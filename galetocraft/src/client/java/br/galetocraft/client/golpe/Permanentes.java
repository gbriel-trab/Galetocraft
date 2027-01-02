package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.dados.Efeitos;
import br.galetocraft.dados.Elemento;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * O que fica à vista em volta de um galeto enquanto vale: as chamas que sobram ao Renacocó, a nuvem do Cocórvolt, a
 * chamusca, a marca que o outro deixou. Quem conta é o servidor (br.galetocraft.rinha.Auras); aqui cada conta ganha um desenho
 * pequeno, perto do corpo, que dá para ler sem abrir nada: três chamas são três chamas.
 */
final class Permanentes {
	/** Em quantos ticks o que acabou se desfaz. */
	private static final int SOME = 9;
	/** Estes são contas: quando a conta sobe, chega mais um; quando desce, o último se quebra. */
	private static final Set<String> CONTA = Set.of("chamas", "emendas", "bastao", "mare", "osso", "ventos");
	private static final Efeitos.Receita NADA = new Efeitos.Receita("neutro", "estrelinha", 1, List.of(), List.of(), false);
	private static final double VOLTA = Math.PI * 2;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);
	private static final Map<Integer, Permanentes> DE_QUEM = new HashMap<>();

	private final GaloEntity g;
	private GaloEntity outro;
	private final Cena c;
	private final Map<String, Integer> nivel = new HashMap<>();
	/** De cada nome, as peças de cada lugar da conta. */
	private final Map<String, List<List<Peca>>> pecas = new HashMap<>();
	private int t;

	private Permanentes(ClientLevel mundo, GaloEntity g, GaloEntity outro) {
		this.g = g;
		this.outro = outro;
		this.c = new Cena(mundo, NADA, "fica", g, outro, 0);
	}

	static boolean tem(GaloEntity g) {
		return DE_QUEM.containsKey(g.getId());
	}

	static void limpar() {
		DE_QUEM.clear();
	}

	/** Para as provas: o que está à vista em volta deste galeto. */
	static Map<String, Integer> teste(GaloEntity g) {
		final Permanentes p = DE_QUEM.get(g.getId());
		return p == null ? Map.of() : Map.copyOf(p.nivel);
	}

	static int quantos() {
		return DE_QUEM.size();
	}

	static void receber(ClientLevel mundo, GaloEntity g, GaloEntity outro, String aura) {
		final Map<String, Integer> novo = new HashMap<>();
		for (String s : aura.split(";")) {
			final int igual = s.indexOf('=');
			if (igual > 0)
				novo.put(s.substring(0, igual), Integer.parseInt(s.substring(igual + 1)));
		}
		Permanentes p = DE_QUEM.get(g.getId());
		if (p != null && (p.g != g || p.c.mundo != mundo)) {
			p.mudar(Map.of());
			p = null;
		}
		if (p == null) {
			if (novo.isEmpty())
				return;
			DE_QUEM.put(g.getId(), p = new Permanentes(mundo, g, outro));
		}
		p.outro = outro;
		p.mudar(novo);
		if (novo.isEmpty())
			DE_QUEM.remove(g.getId());
	}

	static void tick(ClientLevel mundo) {
		DE_QUEM.values().removeIf(p -> {
			if (p.c.mundo == mundo && p.g.isAlive() && !p.g.isRemoved())
				return false;
			p.mudar(Map.of());
			return true;
		});
		DE_QUEM.values().forEach(Permanentes::respirar);
	}

	// ------------------------------------------------------------------ o que mudou

	private void mudar(Map<String, Integer> novo) {
		final Set<String> todos = new HashSet<>(nivel.keySet());
		todos.addAll(novo.keySet());
		for (String nome : todos) {
			final int antes = nivel.getOrDefault(nome, 0), agora = novo.getOrDefault(nome, 0);
			if (antes == agora)
				continue;
			final List<List<Peca>> l = pecas.computeIfAbsent(nome, n -> new ArrayList<>());
			if (!CONTA.contains(nome)) {
				l.forEach(Permanentes::some);
				l.clear();
				if (agora > 0)
					l.add(monta(nome, 0, agora));
			} else {
				while (l.size() > agora)
					quebra(l.remove(l.size() - 1));
				while (l.size() < agora) {
					final List<Peca> veio = monta(nome, l.size(), agora);
					l.add(veio);
					if (!veio.isEmpty())
						chega(veio.getFirst());
				}
			}
			if (l.isEmpty())
				pecas.remove(nome);
		}
		nivel.clear();
		nivel.putAll(novo);
	}

	private static void some(List<Peca> l) {
		l.forEach(p -> p.some(SOME));
	}

	/** Chegou mais um: um brilho onde ele aparece. */
	private void chega(Peca p) {
		for (int j = c.quantos(5); j > 0; j--)
			EfeitosDosGolpes.solta(new Peca(c.mundo, "estrelinha", "ouro", onde(p))).cores(p.tons()).tam(0.07, 0.02).vive(9 + c.rnd.nextInt(5)).laco(3).anda(c.qualquer().scale(0.07)).peso(0, 0.86);
	}

	/** Um a menos: ele se parte em cacos da cor dele. */
	private void quebra(List<Peca> l) {
		if (!l.isEmpty())
			for (int j = c.quantos(9); j > 0; j--) {
				final Vec3 v = c.qualquer().add(0, 0.7, 0).scale(c.sorte(0.06, 0.14));
				EfeitosDosGolpes.solta(new Peca(c.mundo, "caquinho", "ouro", onde(l.get(c.rnd.nextInt(l.size()))))).cores(l.getFirst().tons()).tam(0.09, 0.06).vive(16 + c.rnd.nextInt(8)).anda(v).peso(1.3, 0.96).solida()
						.tomba(c.qualquer(), c.sorte(0, 6), c.sorte(0.2, 0.5));
			}
		l.forEach(p -> p.some(4));
	}

	private Vec3 onde(Peca p) {
		return p.x == 0 && p.y == 0 && p.z == 0 ? c.meio(g) : new Vec3(p.x, p.y, p.z);
	}

	// ------------------------------------------------------------------ os desenhos

	/** Metade da largura do corpo dele, com uma folga. */
	private double raio() {
		return Math.max(g.getBbWidth() * 0.62, 0.36) + 0.14;
	}

	private Vec3 frente() {
		return Vec3.directionFromRotation(0, g.yBodyRot);
	}

	private Vec3 lado() {
		final Vec3 f = frente();
		return new Vec3(-f.z, 0, f.x);
	}

	private Vec3 cabeca() {
		final Vec3 v = Pontas.onde(g, "cabeca");
		return v != null ? v : g.position().add(0, g.alturaDoDesenho() * 0.95, 0);
	}

	/** Uma coisa que dá voltas nele: a distância em corpos, a altura de 0 (pés) a 1 (crista) e a pressa. */
	private Peca gira(String coisa, String paleta, double tam, double a0, double longe, double alto, double pressa) {
		return c.pinta(coisa, paleta, c.meio(g)).tam(tam).laco(4).rolo(a0, 0.06).fica()
				.guia((x, idade) -> {
					final double a = a0 + idade * pressa;
					x.vai(c.pes(g).add(c.roda(a, raio() * longe, alto * c.altura(g) + 0.05 * Math.sin(idade * 0.09 + a0 * 2))));
				});
	}

	/** Fica parada num ponto do corpo, que se mexe com ele. */
	private Peca parada(String coisa, String paleta, double tam, java.util.function.IntFunction<Vec3> onde) {
		return c.pinta(coisa, paleta, onde.apply(0)).tam(tam).laco(4).fica().guia((x, idade) -> x.vai(onde.apply(idade)));
	}

	private Peca risca(Peca p, String paleta, double grosso, int dura) {
		return EfeitosDosGolpes.solta(new Rastro(c.mundo, paleta, () -> p.morta() ? null : p.onde(Gestos.parcial()), grosso, 100_000, dura, 0.015)).fica();
	}

	private Peca luz(String paleta, double alcance, double forca, java.util.function.Supplier<Vec3> onde) {
		return Luz.acende(c, paleta, 2, onde.get(), alcance, forca, 100).sobe(8).firme().segue(onde).fica();
	}

	private Peca noChao(String coisa, String paleta, double r, double gira) {
		return c.pinta(coisa, paleta, c.pes(g)).tam(r).laco(5).fica().deitada(0, gira).guia((x, idade) -> x.vai(c.pes(g)));
	}

	/** As peças do lugar {@code i} (de 0 em diante) desta conta. */
	private List<Peca> monta(String nome, int i, int n) {
		final double k = c.corpo(g);
		final List<Peca> l = new ArrayList<>();
		switch (nome) {
			// ---- o que fizeram com ele
			case "queimadura" -> { // o fogo pegou nele: três línguas que não apagam, uma nas costas e uma de cada lado
				l.add(luz("fogo", 1.5 * k, 0.8, () -> c.meio(g)));
				acesa(l, 0.26 * k, Math.PI, 0.45, 0.86);
				acesa(l, 0.2 * k, 1.35, 0.98, 0.34);
				acesa(l, 0.2 * k, -1.35, 0.98, 0.34);
			}
			case "paralisia" -> { // dois fiapos de raio que não largam dele
				for (int j = 0; j < 2; j++) {
					final Peca p = gira("faisca", "eletrico", 0.1 * k, j * Math.PI, 1.08, 0.3 + 0.35 * j, j == 0 ? 0.16 : -0.13);
					l.add(p);
					l.add(risca(p, "eletrico", 0.04 * k, 8));
				}
				l.add(luz("eletrico", 1.2 * k, 0.45, () -> c.meio(g)));
			}
			case "brasas" -> {
				for (int j = 0; j < 4; j++)
					l.add(gira("brasa", "fogo", 0.1 * k, j * VOLTA / 4, 1.1, 0.16 + 0.3 * (j % 2), 0.05));
				l.add(luz("fogo", 1.1 * k, 0.5, () -> c.pes(g).add(0, 0.3, 0)));
			}
			case "tontura" -> {
				for (int j = 0; j < 4; j++) {
					final double a0 = j * VOLTA / 4;
					l.add(parada("estrelinha", "ouro", 0.16 * k, idade -> cabeca().add(c.roda(a0 + idade * 0.17, 0.4 * k, 0.36 * k + 0.05 * Math.sin(idade * 0.2 + a0)))));
				}
			}
			case "afogamento" -> l.add(parada("bolha", "agua", 0.46 * k, idade -> cabeca().add(0, 0.03 * Math.sin(idade * 0.12), 0)).opaco(0.55));
			case "congelamento" -> {
				for (int j = 0; j < 6; j++) {
					final double a = j * VOLTA / 6 + 0.4, tam = (j % 2 == 0 ? 0.3 : 0.2) * k;
					l.add(parada("cristal", "gelo", tam, idade -> c.pes(g).add(c.roda(a, raio() * 0.95, tam * 0.7))).laco(0).eixo(CIMA.add(c.roda(a, 0.5, 0))));
				}
			}
			case "escudo" -> {
				for (int j = 0; j < 5; j++) {
					final double a0 = j * VOLTA / 5;
					l.add(gira("placa", "sangue_frio", 0.17 * k, a0, 1.25, 0.24, 0.05).guia((x, idade) -> {
						final double a = a0 + idade * 0.05;
						x.encara(new Vec3(Math.cos(a), 0.12, Math.sin(a)));
						x.vai(c.pes(g).add(c.roda(a, 1.25 * raio(), 0.24 * c.altura(g))));
					}));
				}
			}
			case "preso" -> corrente(l, "corrente", "sangue_frio", 0.3, 1.02, 0);
			case "ilusao" -> { // uma roda de penas de sombra em pé: por trás dela não se sabe onde ele está
				for (int j = 0; j < 7; j++) {
					final double a0 = j * VOLTA / 7;
					l.add(gira("pluma", "escuridao", 0.3 * k, a0, 1.3, 0.42, -0.035).laco(0).guia((x, idade) -> {
						final double a = a0 - idade * 0.035;
						x.eixo(CIMA.add(c.roda(a, 0.35, 0)));
						x.vai(c.pes(g).add(c.roda(a, 1.3 * raio(), 0.36 * c.altura(g) + 0.07 * Math.sin(idade * 0.08 + a0 * 3))));
					}));
				}
			}
			case "presa" -> { // a mira no chão e o olho que não perde ele de vista
				l.add(noChao("aro", "fogo", raio() * 1.35, 0.04));
				l.add(parada("olho", "fogo", 0.17 * k, idade -> cabeca().add(0, 0.5 * k + 0.04 * Math.sin(idade * 0.1), 0)).olha());
			}
			case "geada" -> {
				l.add(noChao("aro", "gelo", raio() * 1.2, -0.02));
				for (int j = 0; j < 4; j++)
					l.add(gira("floco", "gelo", 0.13 * k, j * VOLTA / 4, 1.15, 0.35 + 0.3 * (j % 2), 0.05));
			}
			case "selo" -> {
				l.add(noChao("circulo", "escuridao", raio() * 1.3, 0.02));
				for (int j = 0; j < 3; j++)
					l.add(gira("tranca", "escuridao", 0.15 * k, j * VOLTA / 3, 1.2, 0.5, -0.03).olha());
			}
			case "marca_de_brasa" -> {
				for (int j = 0; j < 3; j++) {
					final Peca p = gira("brasa", "fogo", 0.12 * k, j * VOLTA / 3, 1.05, 0.3, 0.07);
					l.add(p);
					l.add(risca(p, "fogo", 0.05 * k, 11));
				}
				l.add(luz("fogo", 1.1 * k, 0.5, () -> c.meio(g)));
			}
			case "eco" -> {
				l.add(noChao("aro", "agua", raio() * 1.15, 0.03));
				l.add(gira("nota", "agua", 0.13 * k, 0, 1.15, 0.6, 0.05).olha());
				l.add(gira("nota", "agua", 0.13 * k, Math.PI, 1.15, 0.6, 0.05).olha());
			}
			case "laca" -> {
				l.add(noChao("aro", "veneno", raio() * 0.95, 0.02));
				l.add(noChao("aro", "rosa", raio() * 1.15, -0.02));
			}
			case "chefao" -> { // a coroa por cima da crista, a roda no chão e umas estrelinhas
				final String cor = n == 1 ? "cobre" : n == 2 ? "neutro" : "ouro";
				final java.util.function.IntFunction<Vec3> alto = idade -> cabeca().add(0, (0.42 + 0.03 * Math.sin(idade * 0.08)) * k, 0);
				l.add(parada("coroa_de_chefe", cor, 0.4 * k, alto).laco(0).eixo(CIMA).rolo(0, 0.025));
				l.add(noChao("aro", cor, raio() * 1.3, 0.02));
				for (int j = 0; j < 1 + n; j++)
					l.add(gira("estrelinha", cor, 0.09 * k, j * VOLTA / (1 + n), 1.2, 0.35 + 0.3 * (j % 2), 0.03));
				l.add(luz(cor, (0.8 + 0.2 * n) * k, 0.5, () -> alto.apply(0)));
			}
			// ---- o que é da passiva dele
			case "fenix" -> {
				for (int j = 0; j < 8; j++)
					l.add(gira("labareda", "fogo", (j % 2 == 0 ? 0.24 : 0.17) * k, j * VOLTA / 8, 1.0, 0.12, 0.05).rolo(j, 0));
				l.add(luz("fogo", 1.6 * k, 0.9, () -> c.meio(g)));
			}
			case "danca" -> {
				for (int j = 0; j < 3; j++) {
					final Peca p = gira("pena", "ar", 0.14 * k, j * VOLTA / 3, 1.1, 0.3 + 0.22 * j, 0.2);
					l.add(p);
					l.add(risca(p, "ar", 0.05 * k, 9));
				}
			}
			case "mare" -> { // a água que ele guardou, subindo em volta dele
				final Peca p = gira("gota", "agua", (0.15 + 0.03 * i) * k, i * VOLTA / 3, 1.1, 0.3 + 0.2 * i, 0.06);
				l.add(p);
				l.add(risca(p, "agua", 0.06 * k, 12));
			}
			case "nuvens" -> { // a nuvem parada em cima dele, esperando o raio
				for (int j = 0; j < 3; j++) {
					final double x0 = (j - 1) * 0.3 * k;
					final int vez = j;
					l.add(parada("fumaca", "cinza", (j == 1 ? 0.34 : 0.25) * k, idade -> c.pes(g).add(lado().scale(x0)).add(0, 1.42 * c.altura(g) + (vez == 1 ? 0.1 : 0) * k + 0.03 * Math.sin(idade * 0.09 + vez), 0)));
				}
				l.add(luz("eletrico", 1.1 * k, 0.5, () -> c.alto(g)));
			}
			case "bastao" -> { // um aro de ouro no bastão para cada vez que ele cresceu
				l.add(c.pinta("aro", "ouro", c.meio(g)).tam((0.2 + 0.1 * i) * k).laco(4).fica().deitada(0, 0.12).guia((x, idade) -> x.vai(c.ponto(g, "arma").add(0, (0.1 - 0.2 * i) * k, 0))));
				l.add(gira("estrelinha", "ouro", 0.12 * k, i * Math.PI, 1.2, 0.5, 0.09));
				if (i == 1)
					l.add(luz("ouro", 1.3 * k, 0.6, () -> c.meio(g)));
			}
			case "chamas" -> { // as que sobram, em leque atrás da crista
				l.add(parada("labareda", "fogo", 0.19 * k, idade -> c.pes(g).add(lado().scale((i - 1) * 0.42 * k)).add(frente().scale(-0.3 * k)).add(0, 1.18 * c.altura(g) + (i == 1 ? 0.14 : 0) * k + 0.03 * Math.sin(idade * 0.13 + i * 2), 0)).laco(3).rolo(i, 0));
				if (i == 0)
					l.add(luz("fogo", 1.1 * k, 0.5, () -> c.alto(g)));
			}
			case "ventos" -> {
				final double a0 = i * 2.1;
				for (int j = 0; j < 2; j++) {
					final Peca p = gira("risco", "ar", 0.12 * k, a0 + j * Math.PI, 1.15 + 0.18 * i, 0.2 + 0.28 * i, 0.14);
					l.add(p);
					l.add(risca(p, i == 1 ? "planta" : "ar", 0.05 * k, 12));
				}
			}
			case "ceu" -> { // a lua, o sol ou os dois juntos, por cima da crista
				final String cor = n == 2 ? "ouro" : n == 1 ? "porcelana" : "escuridao";
				final java.util.function.IntFunction<Vec3> alto = idade -> c.pes(g).add(frente().scale(-0.25 * k)).add(0, 1.3 * c.altura(g) + 0.2 * k + 0.04 * Math.sin(idade * 0.07), 0);
				final Peca p = parada(n == 2 ? "sol" : "lua", cor, (n == 3 ? 0.36 : 0.27) * k, alto).olha();
				if (n != 2)
					p.quadro(n == 3 ? 0 : 1);
				l.add(p);
				l.add(luz(n == 3 ? "ouro" : cor, (n == 3 ? 1.6 : 1) * k, 0.6, () -> alto.apply(0)));
				if (n == 3)
					l.add(noChao("circulo", "ouro", raio() * 1.4, 0.03));
			}
			case "emendas" -> l.add(gira("caco", i % 2 == 0 ? "ouro" : "porcelana", 0.15 * k, i * VOLTA / 5, 1.15, 0.3 + 0.12 * i, 0.04));
			case "sangue_quente" -> { // abaixo da metade, ele ferve: o fogo anda em volta dele
				l.add(luz("fogo", 1.4 * k, 0.7, () -> c.meio(g)));
				for (int j = 0; j < 6; j++)
					acesa(l, (j % 2 == 0 ? 0.24 : 0.17) * k, j * VOLTA / 6 + 0.3, 1.02, j % 2 == 0 ? 0.08 : 0.2);
			}
			case "casca" -> { // três placas de pedra coladas nas costas e nos lados
				for (int j = 0; j < 3; j++) {
					final double a = Math.PI + (j - 1) * 1.15;
					l.add(parada("placa", "terra", (j == 1 ? 0.24 : 0.19) * k, idade -> c.pes(g).add(frente().yRot((float) a).scale(raio() * 1.08)).add(0, (0.3 + 0.01 * Math.sin(idade * 0.08)) * c.altura(g), 0)).laco(0)
							.guia((x, idade) -> {
								final Vec3 fora = frente().yRot((float) a);
								x.encara(fora.add(0, 0.25, 0));
								x.vai(c.pes(g).add(fora.scale(raio() * 1.08)).add(0, 0.32 * c.altura(g), 0));
							}));
				}
			}
			case "osso" -> // o coração de sobra: quebra na hora em que ele aguenta
				l.add(parada("coracao", "porcelana", 0.17 * k, idade -> c.pes(g).add(frente().scale(-0.3 * k)).add(0, 1.2 * c.altura(g) + 0.04 * Math.sin(idade * 0.11), 0)).olha());
			case "coroa" -> { // uma pedra de cada elemento que ele já aprendeu, em arco sobre a crista
				final List<Integer> quais = new ArrayList<>();
				for (int e = 0; e < Elemento.values().length; e++)
					if ((n >> 2 * e & 3) > 0)
						quais.add(e);
				for (int j = 0; j < quais.size(); j++) {
					final int e = quais.get(j), quanto = n >> 2 * e & 3;
					final double a = (j - (quais.size() - 1) / 2.0) * 0.5;
					l.add(parada("cristal", Elemento.values()[e].name().toLowerCase(java.util.Locale.ROOT), (0.09 + 0.045 * quanto) * k,
							idade -> cabeca().add(lado().scale(Math.sin(a) * 0.55 * k)).add(0, Math.cos(a) * 0.55 * k + 0.02 * Math.sin(idade * 0.1 + e), 0)).laco(0).eixo(CIMA));
				}
			}
			case "valente" -> { // duas estrelas nos ombros: o outro é maior, e ele gosta
				for (int j = 0; j < 2; j++) {
					final int vez = j;
					l.add(parada("estrelinha", "ouro", 0.17 * k, idade -> c.pes(g).add(lado().scale((vez == 0 ? -1 : 1) * 0.55 * k)).add(0, 0.95 * c.altura(g) + 0.04 * Math.sin(idade * 0.1 + vez), 0)).olha());
				}
			}
			case "asa" -> { // a escuridão tomou a asa caída: ela clareia de roxo, e o gelo da véspera nasce em volta dos pés dele
				l.add(luz("escuridao", 1.3 * k, 0.7, () -> c.ponto(g, "asa_e")));
				for (int j = 0; j < 3; j++) {
					final Peca p = gira("sombrinha", "escuridao", 0.17 * k, j * VOLTA / 3, 1.12, 0.35 + 0.25 * j, 0.11);
					l.add(p);
					l.add(risca(p, "escuridao", 0.08 * k, 12));
				}
				for (int j = 0; j < 5; j++) {
					final double a = j * VOLTA / 5 + 0.3, tam = (j % 2 == 0 ? 0.28 : 0.19) * k;
					l.add(parada("pico", "gelo", tam, idade -> c.pes(g).add(c.roda(a, raio() * 1.25, tam * 0.5))).laco(0).eixo(CIMA.add(c.roda(a, 0.45, 0))));
				}
			}
			case "espinheiro" -> {
				final boolean cristal = g.especie().equals("quartzalo"); // os dele são de quartzo
				for (int j = 0; j < 7; j++) {
					final double a = j * VOLTA / 7;
					l.add(parada(cristal ? "cristal" : "espinho", cristal ? "cristal" : "planta", 0.14 * k, idade -> c.pes(g).add(c.roda(a, raio() * 1.15, 0.09 * k))).laco(0).eixo(CIMA.add(c.roda(a, 0.55, 0))));
				}
			}
			case "notas" -> { // a partitura dele, na ordem em que tocou
				final List<String> cores = new ArrayList<>();
				for (int v = n; v > 0; v /= 4)
					cores.addFirst(v % 4 == 1 ? "agua" : v % 4 == 2 ? "ar" : "ouro");
				for (int j = 0; j < cores.size(); j++) {
					final double x0 = j - (cores.size() - 1) / 2.0;
					final int vez = j;
					l.add(parada("nota", cores.get(j), 0.16 * k, idade -> c.pes(g).add(lado().scale(x0 * 0.36 * k)).add(0, 1.22 * c.altura(g) + 0.06 * Math.sin(idade * 0.14 + vez), 0)).olha());
				}
			}
			case "encantado" -> {
				for (int j = 0; j < 3; j++) // uma pauta: três linhas em volta dele, e as notas correndo por cima
					l.add(noChao("aro", "som", raio() * (1.05 + 0.2 * j), j == 1 ? -0.03 : 0.03));
				for (int j = 0; j < 4; j++)
					l.add(gira("nota", j % 2 == 0 ? "agua" : "ouro", 0.14 * k, j * VOLTA / 4, 1.2, 0.35 + 0.25 * (j % 2), 0.09).olha());
			}
			default -> {}
		}
		return l;
	}

	/** Uma volta de elos em torno dele, nesta altura (0 a 1). */
	private void corrente(List<Peca> l, String coisa, String paleta, double alto, double longe, double pressa) {
		final int n = 13;
		for (int j = 0; j < n; j++) {
			final double a0 = j * VOLTA / n;
			l.add(c.pinta(coisa, paleta, c.meio(g)).tam(raio() * longe * 3.2 / n).fica().guia((x, idade) -> {
				final double a = a0 + idade * pressa;
				x.eixo(new Vec3(-Math.sin(a), 0, Math.cos(a)));
				x.vai(c.pes(g).add(c.roda(a, raio() * longe, alto * c.altura(g))));
			}));
		}
	}

	// ------------------------------------------------------------------ o que ele solta de tempos em tempos

	private void respirar() {
		if (EfeitosDosGolpes.leves() && ++pulo % 3 != 0)
			return;
		t++;
		nivel.forEach((nome, n) -> {
			switch (nome) {
				case "queimadura" -> {
					if (t % 3 == 0)
						chama(0.75);
					solta(5, "brasa", "fogo", 0.09);
				}
				case "envenenamento" -> {
					solta(3, "bolha", "veneno", 0.13);
					solta(5, "gota", "veneno", 0.11);
				}
				case "afogamento" -> {
					solta(4, "bolha", "agua", 0.1);
					solta(6, "gota", "agua", 0.1);
				}
				case "paralisia" -> choque(16, 9);
				case "congelamento" -> solta(6, "floco", "gelo", 0.08);
				case "geada" -> solta(8, "floco", "gelo", 0.07);
				case "ilusao" -> solta(7, "pena", "escuridao", 0.09);
				case "selo" -> solta(9, "sombrinha", "escuridao", 0.08);
				case "laca" -> {
					solta(6, "gota", "veneno", 0.09);
					if (t % 40 == 1)
						Chao.marca(c, "veneno", "veneno", c.pes(g), raio() * 1.1, 46);
				}
				case "fenix" -> {
					if (t % 4 == 0)
						Gestos.solto(c, "brasa", "fogo", c.ponto(g, t % 8 == 0 ? "asa_e" : "asa_d"), new Vec3(0, 0.05, 0), 0.1);
					solta(5, "brasa", "fogo", 0.09);
				}
				case "brasas" -> solta(6, "brasa", "fogo", 0.08);
				case "remendo" -> {
					choque(34, 6);
					solta(9, "faisca", "eletrico", 0.08);
				}
				case "nuvens" -> {
					if (t % 6 == 0)
						Gestos.solto(c, "faisca", "eletrico", c.alto(g).add(c.qualquer().scale(0.35 * c.corpo(g))), new Vec3(0, -0.05, 0), 0.09);
				}
				case "gotas" -> { // a ferida fechando sozinha
					solta(14, "coracao", "rosa", 0.09);
					solta(10, "gota", "agua", 0.07);
				}
				case "simbiose" -> { // o veneno do outro vem para ele
					if (t % 7 == 0) {
						final Vec3 a = c.meio(outro).add(c.qualquer().scale(0.3));
						final double curva = c.sorte(-0.6, 0.6);
						c.pinta("polen", "veneno", a).tam(0.11, 0.07).vive(18).laco(3).guia((x, idade) -> {
							final double f = Math.min(1, idade / 18.0);
							x.vai(a.lerp(c.meio(g), f * f * (3 - 2 * f)).add(c.lado().scale(curva * Math.sin(f * Math.PI))).add(0, 0.6 * Math.sin(f * Math.PI), 0));
						});
					}
				}
				case "asa" -> { // a fumaça sai da asa, e não do corpo todo
					Gestos.solto(c, "sombrinha", "escuridao", c.ponto(g, "asa_e").lerp(c.meio(g).add(0, 0.35 * c.altura(g), 0), c.sorte(0, 0.7)), new Vec3(c.sorte(-0.02, 0.02), 0.08, c.sorte(-0.02, 0.02)), 0.2 * c.corpo(g));
					solta(12, "floco", "gelo", 0.07);
				}
				case "ventos" -> solta(Math.max(4, 9 - 2 * n), "pluma", "ar", 0.07);
				case "sangue_quente" -> {
					if (t % 5 == 0)
						chama(0.4);
					solta(4, "brasa", "fogo", 0.09);
				}
				default -> {}
			}
		});
	}

	private int pulo;

	/** Uma língua de fogo que não apaga, presa a este lado dele (0 = de frente, PI = nas costas). */
	private void acesa(List<Peca> l, double tam, double lado, double longe, double alto) {
		l.add(parada("labareda", "fogo", tam, idade -> c.pes(g).add(frente().yRot((float) lado).scale(raio() * longe)).add(0, alto * c.altura(g) + 0.02 * Math.sin(idade * 0.2 + lado * 3), 0)).laco(3).rolo(lado * 2, 0));
	}

	/** Uma chama nasce presa no corpo dele, dos pés até esta altura (0 a 1). */
	private void chama(double ate) {
		final Vec3 preso = c.roda(c.sorte(0, 6.3), 0.9 * raio(), c.sorte(0.05, ate) * c.altura(g));
		c.filme("flama", "fogo", c.pes(g).add(preso), c.sorte(0.55, 0.85) * c.corpo(g)).rolo(c.sorte(0, 6), 0).guia((x, idade) -> x.vai(c.pes(g).add(preso)));
	}

	/** De tantos em tantos ticks, uma coisinha sai do corpo dele. */
	private void solta(int cada, String qual, String paleta, double tam) {
		if (t % cada != 0)
			return;
		final Vec3 onde = c.pes(g).add(c.roda(c.sorte(0, 6.3), 0.55 * Math.max(g.getBbWidth(), 0.5), c.sorte(0.08, 0.85) * c.altura(g)));
		Gestos.solto(c, qual, paleta, onde, new Vec3(0, 0.01, 0), tam * (0.6 + 0.4 * c.corpo(g)));
	}

	/** De tantos em tantos ticks, a eletricidade corre pelo corpo por um instante. */
	private void choque(int cada, int dura) {
		if (t % cada == 1)
			c.veste(g, "eletrico_aura", "eletrico", 13, 1.02).vive(dura).laco(1).cubinhos(0, 3);
		if (t % 7 == 0)
			Gestos.solto(c, "faisca", "eletrico", c.meio(g).add(c.qualquer().scale(0.5 * c.corpo(g))), c.qualquer().scale(0.08), 0.08);
	}
}
