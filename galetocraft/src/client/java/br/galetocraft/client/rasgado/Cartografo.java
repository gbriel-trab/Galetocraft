package br.galetocraft.client.rasgado;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Desenha à tinta, em papel velho, a folha do mapa rasgado: o contorno da água, as matas, os morros e o X, com o chão de verdade daquele lugar.
 * Só faz contas: recebe números e devolve as cores, para se poder olhar o desenho fora do jogo.
 */
public final class Cartografo {
	/** Um ponto do desenho é um bloco do mundo; em volta, a beira do papel. */
	public static final int LADO = 128, BEIRA = 8, FOLHA = LADO + 2 * BEIRA;
	/** Cada carimbo mora numa casa deste tamanho, em pé na beira de baixo dela. */
	private static final int CASA = 16;

	/** Na ordem da folha de carimbos (ferramentas/gerar_mapa_rasgado.py). */
	enum Sinal {
		ARVORE(7, 8), ARVOREZINHA(5, 5), PINHEIRO(7, 9), PINHEIRINHO(5, 7), PINHEIRO_NEVADO(7, 9), SELVA(9, 8), SAVANA(9, 7), CACTO(7, 8), JUNCO(7, 6), FLOR(3, 4),
		COGUMELO(7, 6), MORRO(12, 4), MONTANHA(14, 10), MONTANHA_NEVADA(14, 10), DUNA(10, 3), ONDA(9, 2), BARRANCO(11, 7), PEDRA(7, 4), CASA(9, 8), XIS(11, 11);

		final int l, a;

		Sinal(int l, int a) {
			this.l = l;
			this.a = a;
		}
	}

	private static final int PAPEL = 0xE6D2A3, PAPEL_VELHO = 0xCFAF76, TINTA = 0x4A2C18, TINTA_FRACA = 0x8A6238, AGUA = 0x86B3BC, TRACO_DA_AGUA = 0x4C7E92;
	/** A tinta lavada de cada jeito de chão, na ordem de Jeito. */
	private static final int[] LAVADO = { 0xE6D2A3, 0xCBC887, 0xA9B674, 0x93B768, 0x9DB391, 0xD6BE6C, 0xF0DCA0, 0xE0A06A, 0xFBF3DF, 0x9DA271, 0xF2E0AC, 0xC4B69A, 0xDCC58E, 0xC9ABA6 };
	private static final double[] FORCA = { 0, .45, .55, .6, .55, .5, .6, .55, .8, .6, .6, .6, .5, .55 };

	/**
	 * @param altura a altura do chão acima do mar, de dois em dois blocos (64 por 64)
	 * @param agua   um bit por bloco: ali é água
	 * @param jeito  o jeito do chão, de quatro em quatro blocos (32 por 32)
	 * @param casa   onde há uma vila na folha, ou null
	 */
	public record Chao(byte[] altura, byte[] agua, byte[] jeito, int xisX, int xisZ, int @org.jspecify.annotations.Nullable [] casa, long semente) {}

	private final Chao chao;
	private final int[] sinais, norte;
	private final int larguraDosSinais;
	private final int[] cor = new int[FOLHA * FOLHA];
	private final boolean[] agua = new boolean[LADO * LADO];
	private final float[] altura = new float[LADO * LADO];
	/** Até a beira da água, em pontos: quem está na água conta até a terra, e quem está na terra, até a água. */
	private final int[] ateABeira = new int[LADO * LADO];
	/** Por onde passa a trilha: nenhum carimbo cobre. */
	private final boolean[] caminho = new boolean[LADO * LADO];
	private final Random sorte;

	private Cartografo(Chao chao, int[] sinais, int larguraDosSinais, int[] norte) {
		this.chao = chao;
		this.sinais = sinais;
		this.larguraDosSinais = larguraDosSinais;
		this.norte = norte;
		sorte = new Random(chao.semente * 0x9E3779B97F4A7C15L + 77);
	}

	/** A folha inteira, FOLHA por FOLHA, em ARGB. */
	public static int[] desenhar(Chao chao, int[] sinais, int larguraDosSinais, int[] norte) {
		final Cartografo c = new Cartografo(chao, sinais, larguraDosSinais, norte);
		c.ler();
		c.papel();
		c.lavar();
		c.relevo();
		c.costa();
		c.trilha();
		final List<Carimbo> l = c.escolher();
		l.sort(Comparator.comparingInt(Carimbo::y));
		l.forEach(c::carimbar);
		c.carimbar(new Carimbo(Sinal.XIS, chao.xisX, chao.xisZ + 6));
		c.moldura();
		return c.cor;
	}

	private void ler() {
		for (int z = 0; z < LADO; z++)
			for (int x = 0; x < LADO; x++) {
				final int i = z * LADO + x;
				agua[i] = (chao.agua[i >> 3] >> (i & 7) & 1) != 0;
				altura[i] = suave(x, z);
			}
		final int longe = 9999;
		for (int i = 0; i < agua.length; i++)
			ateABeira[i] = longe;
		for (int z = 0; z < LADO; z++)
			for (int x = 0; x < LADO; x++)
				for (int[] d : VIZINHOS)
					if (dentro(x + d[0], z + d[1]) && agua[z * LADO + x] != agua[(z + d[1]) * LADO + x + d[0]])
						ateABeira[z * LADO + x] = 0;
		for (int volta = 0; volta < 2; volta++)
			for (int k = 0; k < agua.length; k++) {
				final int i = volta == 0 ? k : agua.length - 1 - k, x = i % LADO, z = i / LADO, s = volta == 0 ? -1 : 1;
				for (int[] d : new int[][] { { s, 0, 3 }, { 0, s, 3 }, { s, s, 4 }, { -s, s, 4 } })
					if (dentro(x + d[0], z + d[1]))
						ateABeira[i] = Math.min(ateABeira[i], ateABeira[(z + d[1]) * LADO + x + d[0]] + d[2]);
			}
		for (int i = 0; i < agua.length; i++)
			ateABeira[i] /= 3;
	}

	private static final int[][] VIZINHOS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	private static boolean dentro(int x, int z) {
		return x >= 0 && x < LADO && z >= 0 && z < LADO;
	}

	/** A altura entre uma amostra e as vizinhas. */
	private float suave(int x, int z) {
		final float fx = Math.clamp(x / 2f, 0, 63), fz = Math.clamp(z / 2f, 0, 63);
		final int x0 = (int) fx, z0 = (int) fz, x1 = Math.min(63, x0 + 1), z1 = Math.min(63, z0 + 1);
		final float tx = fx - x0, tz = fz - z0;
		return (chao.altura[z0 * 64 + x0] * (1 - tx) + chao.altura[z0 * 64 + x1] * tx) * (1 - tz) + (chao.altura[z1 * 64 + x0] * (1 - tx) + chao.altura[z1 * 64 + x1] * tx) * tz;
	}

	// ---- as cores

	private static int misturar(int a, int b, double k) {
		int r = 0;
		for (int s = 16; s >= 0; s -= 8)
			r = r << 8 | (int) Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k);
		return r;
	}

	private void tinta(int x, int z, int rgb, double k) {
		if (x < 0 || z < 0 || x >= FOLHA || z >= FOLHA)
			return;
		final int i = z * FOLHA + x;
		cor[i] = 0xFF000000 | misturar(cor[i], rgb, k);
	}

	/** Um número de 0 a 1 que muda devagar de um ponto para o outro. */
	private double nuvem(double x, double z, double tamanho, int qual) {
		x /= tamanho;
		z /= tamanho;
		final int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		final double tx = curva(x - x0), tz = curva(z - z0);
		return (grao(x0, z0, qual) * (1 - tx) + grao(x0 + 1, z0, qual) * tx) * (1 - tz) + (grao(x0, z0 + 1, qual) * (1 - tx) + grao(x0 + 1, z0 + 1, qual) * tx) * tz;
	}

	private static double curva(double t) {
		return t * t * (3 - 2 * t);
	}

	private double grao(int x, int z, int qual) {
		long h = chao.semente * 31 + qual;
		h = (h ^ x * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27 ^ z * 0x94D049BB133111EBL) * 0x9E3779B97F4A7C15L;
		return (h >>> 40) / (double) (1 << 24);
	}

	private void papel() {
		final double mx = 30 + sorte.nextInt(84), mz = 30 + sorte.nextInt(84), raio = 13 + sorte.nextInt(6);
		for (int z = 0; z < FOLHA; z++)
			for (int x = 0; x < FOLHA; x++) {
				final double beira = Math.min(Math.min(x, z), Math.min(FOLHA - 1 - x, FOLHA - 1 - z));
				double velho = 0.55 * nuvem(x, z, 34, 1) + 0.25 * nuvem(x, z, 11, 2) + 0.12 * grao(x, z, 3) + 0.45 * Math.max(0, 1 - beira / 13);
				// a marca de uma xícara esquecida em cima do papel
				final double anel = Math.abs(Math.hypot(x - mx, z - mz) - raio);
				if (anel < 1.6 && nuvem(x, z, 9, 4) > 0.35)
					velho += 0.32 * (1.6 - anel) / 1.6;
				cor[z * FOLHA + x] = 0xFF000000 | misturar(PAPEL, PAPEL_VELHO, Math.min(1, velho));
			}
	}

	private int jeito(int x, int z) {
		return chao.jeito[Math.clamp(z / 4, 0, 31) * 32 + Math.clamp(x / 4, 0, 31)];
	}

	/** O jeito do chão com a divisa torta: o gerador muda de bioma em quadrados de quatro blocos, e a mão de quem pinta, não. */
	private int jeitoTorto(int x, int z) {
		return jeito((int) (x + 7 * (nuvem(x, z, 7, 5) - 0.5)), (int) (z + 7 * (nuvem(x, z, 7, 6) - 0.5)));
	}

	private void lavar() {
		for (int z = 0; z < LADO; z++)
			for (int x = 0; x < LADO; x++) {
				final int i = z * LADO + x;
				final double mancha = 0.75 + 0.5 * nuvem(x, z, 12, 7);
				if (agua[i])
					tinta(x + BEIRA, z + BEIRA, AGUA, Math.min(0.95, (0.62 + 0.33 * Math.max(0, 1 - ateABeira[i] / 11.0)) * mancha));
				else {
					final int j = jeitoTorto(x, z);
					tinta(x + BEIRA, z + BEIRA, LAVADO[j], Math.min(1, FORCA[j] * mancha));
				}
			}
	}

	/** Risquinhos onde a encosta desce para longe da luz, que vem do noroeste, e uma linha fina a cada doze blocos de altura. */
	private void relevo() {
		for (int z = 1; z < LADO - 1; z++)
			for (int x = 1; x < LADO - 1; x++) {
				final int i = z * LADO + x;
				if (agua[i])
					continue;
				final double dx = (altura[i + 1] - altura[i - 1]) / 2, dz = (altura[i + LADO] - altura[i - LADO]) / 2, sombra = -(dx + dz);
				if (sombra > 0.55 && (x + 2 * z) % (sombra > 1.5 ? 3 : 5) < 1)
					tinta(x + BEIRA, z + BEIRA, TINTA_FRACA, Math.min(0.85, 0.45 + sombra / 8));
				else if (sombra < -0.7)
					tinta(x + BEIRA, z + BEIRA, 0xFBF0D0, 0.3);
				final int andar = Math.floorDiv((int) altura[i], 12);
				if (andar > 0 && (andar != Math.floorDiv((int) altura[i + 1], 12) || andar != Math.floorDiv((int) altura[i + LADO], 12)))
					tinta(x + BEIRA, z + BEIRA, TINTA_FRACA, 0.42);
			}
	}

	/** A linha da água, escura, e duas mais claras que a acompanham mar adentro. */
	private void costa() {
		for (int z = 0; z < LADO; z++)
			for (int x = 0; x < LADO; x++) {
				final int i = z * LADO + x, d = ateABeira[i];
				if (!agua[i])
					continue;
				if (d == 0)
					tinta(x + BEIRA, z + BEIRA, TINTA, 0.9);
				else if (d == 3 || d == 6)
					tinta(x + BEIRA, z + BEIRA, TRACO_DA_AGUA, d == 3 ? 0.6 : 0.3);
			}
	}

	// ---- os carimbos

	/** @param y a linha do chão dele */
	private record Carimbo(Sinal sinal, int x, int y) {}

	private void carimbar(Carimbo c) {
		final int x0 = c.x - CASA / 2 + BEIRA, y0 = c.y - CASA + BEIRA;
		for (int y = 0; y < CASA; y++)
			for (int x = 0; x < CASA; x++) {
				final int p = sinais[y * larguraDosSinais + c.sinal.ordinal() * CASA + x];
				if (p >>> 24 > 127)
					tinta(x0 + x, y0 + y, p & 0xFFFFFF, 1);
			}
	}

	private boolean cabe(List<Carimbo> l, Sinal s, int x, int y, int folga) {
		if (x - s.l / 2 < 2 || x + s.l / 2 > LADO - 3 || y - s.a < 2 || y > LADO - 2)
			return false;
		if (Math.abs(x - chao.xisX) < s.l / 2 + 8 && y > chao.xisZ - 7 && y - s.a < chao.xisZ + 7)
			return false;
		if (x > LADO - 22 && y - s.a < 18) // a rosa dos ventos
			return false;
		for (int a = -s.l / 2; a <= s.l / 2; a++)
			for (int b = 0; b < Math.min(4, s.a); b++)
				if (agua[(y - 1 - b) * LADO + x + a] != (s == Sinal.ONDA))
					return false;
		for (int a = -s.l / 2 - 1; a <= s.l / 2 + 1; a++)
			for (int b = -1; b <= s.a; b++)
				if (dentro(x + a, y - 1 - b) && caminho[(y - 1 - b) * LADO + x + a])
					return false;
		for (Carimbo o : l)
			if (Math.abs(o.x - x) < (o.sinal.l + s.l) / 2 + folga && y - s.a < o.y + folga && o.y - o.sinal.a < y + folga)
				return false;
		return true;
	}

	private List<Carimbo> escolher() {
		final List<Carimbo> l = new ArrayList<>();
		if (chao.casa != null) {
			final int x = chao.casa[0], z = chao.casa[1];
			for (int[] d : new int[][] { { 0, 0 }, { -10, 3 }, { 9, 5 } })
				if (x + d[0] > 6 && x + d[0] < LADO - 6 && z + d[1] > 9 && z + d[1] < LADO - 2)
					l.add(new Carimbo(Sinal.CASA, x + d[0], z + d[1]));
		}
		// os altos primeiro: em cada pedaço do papel, o ponto mais alto
		for (int volta = 0; volta < 2; volta++)
			for (int qz = 0; qz < 8; qz++)
				for (int qx = 0; qx < 8; qx++) {
					int melhor = -1;
					float soma = 0;
					for (int z = qz * 16; z < qz * 16 + 16; z++)
						for (int x = qx * 16; x < qx * 16 + 16; x++) {
							final int i = z * LADO + x;
							soma += altura[i];
							if (!agua[i] && (melhor < 0 || altura[i] > altura[melhor]))
								melhor = i;
						}
					if (melhor < 0)
						continue;
					final float h = altura[melhor];
					final int j = jeito(melhor % LADO, melhor / LADO);
					final boolean alto = h > 42, morro = h > 14 && h - soma / 256 > 3.5;
					if (volta == 0 ? !alto : alto || !morro)
						continue;
					final Sinal s = volta == 1 ? j == 7 ? Sinal.BARRANCO : Sinal.MORRO : h > 62 || j == 8 ? Sinal.MONTANHA_NEVADA : j == 7 ? Sinal.BARRANCO : Sinal.MONTANHA;
					final int x = Math.clamp(melhor % LADO, 9, LADO - 10), y = Math.clamp(melhor / LADO + 5, 12, LADO - 3);
					if (cabe(l, s, x, y, 1))
						l.add(new Carimbo(s, x, y));
				}
		// depois as árvores e as ondas, espalhadas como quem não mede
		for (int gz = 0; gz < LADO / 6 + 1; gz++)
			for (int gx = 0; gx < LADO / 6 + 1; gx++) {
				final int x = gx * 6 + sorte.nextInt(6), y = gz * 6 + sorte.nextInt(6) + 3;
				if (!dentro(x, y - 1))
					continue;
				final double n = sorte.nextDouble();
				if (agua[(y - 1) * LADO + x]) {
					if (n < 0.16 && ateABeira[(y - 1) * LADO + x] > 7 && cabe(l, Sinal.ONDA, x, y, 6))
						l.add(new Carimbo(Sinal.ONDA, x, y));
					continue;
				}
				final Sinal s = planta(jeitoTorto(x, y - 1), n);
				if (s != null && cabe(l, s, x, y, s == Sinal.DUNA ? 5 : s.a > 5 ? -1 : 1))
					l.add(new Carimbo(s, x, y));
			}
		return l;
	}

	/** O que nasce neste jeito de chão; quanto mais mata, mais carimbos. */
	private static @org.jspecify.annotations.Nullable Sinal planta(int jeito, double n) {
		return switch (jeito) {
			case 1 -> n < .035 ? Sinal.ARVORE : n < .08 ? Sinal.ARVOREZINHA : n < .12 ? Sinal.FLOR : null;
			case 2 -> n < .55 ? Sinal.ARVORE : n < .85 ? Sinal.ARVOREZINHA : null;
			case 3 -> n < .6 ? Sinal.SELVA : n < .85 ? Sinal.ARVOREZINHA : null;
			case 4 -> n < .5 ? Sinal.PINHEIRO : n < .85 ? Sinal.PINHEIRINHO : null;
			case 5 -> n < .16 ? Sinal.SAVANA : n < .2 ? Sinal.PEDRA : null;
			case 6 -> n < .1 ? Sinal.CACTO : n < .26 ? Sinal.DUNA : null;
			case 7 -> n < .12 ? Sinal.BARRANCO : n < .18 ? Sinal.CACTO : null;
			case 8 -> n < .16 ? Sinal.PINHEIRO_NEVADO : n < .22 ? Sinal.PEDRA : null;
			case 9 -> n < .22 ? Sinal.JUNCO : n < .5 ? Sinal.ARVOREZINHA : null;
			case 11 -> n < .3 ? Sinal.PEDRA : null;
			case 12 -> n < .4 ? Sinal.FLOR : n < .55 ? Sinal.ARVOREZINHA : null;
			case 13 -> n < .3 ? Sinal.COGUMELO : null;
			default -> null;
		};
	}

	// ---- o caminho até o X

	/** Tracinhos vermelhos da beira do papel mais fácil de alcançar até o X, sem pisar na água. Numa ilha, não há. */
	private void trilha() {
		final int n = LADO / 4, fim = Math.clamp(chao.xisZ / 4, 0, n - 1) * n + Math.clamp(chao.xisX / 4, 0, n - 1);
		final double[] custo = new double[n * n];
		final int[] veio = new int[n * n];
		Arrays.fill(custo, 1e9);
		Arrays.fill(veio, -1);
		custo[fim] = 0;
		final java.util.PriorityQueue<double[]> fila = new java.util.PriorityQueue<>(Comparator.comparingDouble(a -> a[0]));
		fila.add(new double[] { 0, fim });
		int saida = -1;
		while (!fila.isEmpty()) {
			final double[] a = fila.poll();
			final int i = (int) a[1], x = i % n, z = i / n;
			if (a[0] > custo[i])
				continue;
			if ((x == 0 || z == 0 || x == n - 1 || z == n - 1) && Math.hypot(x - fim % n, z - fim / n) > 9) {
				saida = i;
				break;
			}
			for (int dz = -1; dz <= 1; dz++)
				for (int dx = -1; dx <= 1; dx++) {
					final int vx = x + dx, vz = z + dz;
					if (dx == 0 && dz == 0 || vx < 0 || vz < 0 || vx >= n || vz >= n || molhado(vx, vz))
						continue;
					final int v = vz * n + vx;
					final double sobe = Math.abs(altura[(vz * 4 + 2) * LADO + vx * 4 + 2] - altura[(z * 4 + 2) * LADO + x * 4 + 2]);
					final double c = a[0] + Math.hypot(dx, dz) * (1 + 2.4 * nuvem(vx, vz, 5, 8)) + sobe * 0.5;
					if (c < custo[v]) {
						custo[v] = c;
						veio[v] = i;
						fila.add(new double[] { c, v });
					}
				}
		}
		if (saida < 0)
			return;
		final List<double[]> p = new ArrayList<>();
		for (int i = saida; i >= 0; i = veio[i])
			p.add(new double[] { i % n * 4 + 2, i / n * 4 + 2 });
		for (int volta = 0; volta < 3; volta++) // quem anda não faz quina
			for (int i = 1; i < p.size() - 1; i++)
				for (int e = 0; e < 2; e++)
					p.get(i)[e] = (p.get(i - 1)[e] + 2 * p.get(i)[e] + p.get(i + 1)[e]) / 4;
		double andou = 0;
		for (int i = 1; i < p.size(); i++) {
			final double[] a = p.get(i - 1), b = p.get(i);
			final double passo = Math.hypot(b[0] - a[0], b[1] - a[1]);
			for (double t = 0; t < passo; t += 0.5) {
				final double x = a[0] + (b[0] - a[0]) * t / passo, z = a[1] + (b[1] - a[1]) * t / passo;
				if (dentro((int) x, (int) z))
					caminho[(int) z * LADO + (int) x] = true;
				if ((andou + t) % 7 < 4 && Math.hypot(x - chao.xisX, z - chao.xisZ) > 9) {
					tinta((int) x + BEIRA, (int) z + BEIRA, 0xA83A26, 0.9);
					tinta((int) x + BEIRA, (int) z + BEIRA + 1, 0xA83A26, 0.6);
					tinta((int) x + BEIRA + 1, (int) z + BEIRA, 0xA83A26, 0.6);
				}
			}
			andou += passo;
		}
	}

	private boolean molhado(int cx, int cz) {
		for (int z = 0; z < 4; z++)
			for (int x = 0; x < 4; x++)
				if (agua[(cz * 4 + z) * LADO + cx * 4 + x])
					return true;
		return false;
	}

	// ---- a moldura

	private void moldura() {
		final int a = 3, b = FOLHA - 4;
		for (int k = a; k <= b; k++) {
			for (int[] q : new int[][] { { k, a }, { k, b }, { a, k }, { b, k } })
				tinta(q[0], q[1], TINTA, 0.85);
			if (k >= a + 3 && k <= b - 3)
				for (int[] q : new int[][] { { k, a + 3 }, { k, b - 3 }, { a + 3, k }, { b - 3, k } })
					tinta(q[0], q[1], TINTA, 0.7);
			// a régua da beira: um trecho escuro e um claro, de oito em oito blocos
			if (Math.floorDiv(k - BEIRA, 8) % 2 == 0 && k >= BEIRA && k < BEIRA + LADO)
				for (int e = 1; e <= 2; e++)
					for (int[] q : new int[][] { { k, a + e }, { k, b - e }, { a + e, k }, { b - e, k } })
						tinta(q[0], q[1], TINTA, 0.72);
		}
		final int rx = BEIRA + LADO - 18, rz = BEIRA + 5;
		for (int z = -2; z < 14; z++)
			for (int x = -2; x < 15; x++)
				if (Math.hypot(x - 6, z - 5.5) < 9)
					tinta(rx + x, rz + z, PAPEL, 0.75);
		for (int z = 0; z < 12; z++)
			for (int x = 0; x < 13; x++) {
				final int p = norte[z * 13 + x];
				if (p >>> 24 > 127)
					tinta(rx + x, rz + z, p & 0xFFFFFF, 1);
			}
	}
}
