package br.galetocraft.client.golpe;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.GZIPInputStream;
import java.util.zip.Inflater;

import br.galetocraft.dados.Efeitos;
import org.jspecify.annotations.Nullable;

/**
 * Um desenho 3D feito de cubinhos. Há dois jeitos: as coisas (o bico, a garra, a folha; efeitos_modelos.bin, de
 * ferramentas/efeitos_modelos.py) e os filmes (a explosão que nasce branca, esfria e vira fumaça; efeitos_filmes.bin, de
 * ferramentas/efeitos_filmes.py), em que cada quadro é outro desenho inteiro. Cada cubinho tem um tom: de 1 a 5, a paleta do golpe;
 * 6 e 7, os tons 3 e 4 transparentes; de 8 a 12, a segunda paleta (a fumaça do fogo); 13 e 14, os tons 3 e 4 dela, transparentes.
 * As faces de cubinhos vizinhos do mesmo tom viram uma só, e as escondidas nem existem.
 */
final class Modelo {
	/** Quantos cubinhos dos filmes cabem no tamanho inteiro de uma peça: assim todos têm cubinhos do mesmo tamanho. */
	static final int INTEIRO = 48;
	/** Os passos em que uma coisa se desmancha, de inteira a quase nada. */
	static final int GASTOS = 5;

	/**
	 * Um quadro pronto para desenhar. Cada face são seis números: a camada, o canto, o tamanho e o tom; elas vêm juntas por passada
	 * (primeiro as sólidas) e por direção (+x, −x, +y, −y, +z, −z), e {@code de} diz onde cada grupo começa.
	 */
	record Quadro(byte[] faces, int[] de, int[] medidas, float cubinho) {}

	private static final Map<String, Modelo> TODOS = ler();

	private final int inteiro, quantos;
	/** Nasce do chão: o zero fica embaixo, e não no meio. */
	final boolean chao;
	private final int[][] medidas;
	private byte @Nullable [][] tons;
	/** Só nos filmes: os tons de todos os quadros, comprimidos, e abertos enquanto houver memória sobrando. */
	private final byte @Nullable [] fechado;
	private SoftReference<byte[][]> aberto = new SoftReference<>(null);
	/** [versão leve][gasto][quadro] */
	private final @Nullable Quadro[][][] prontos;

	private Modelo(int inteiro, boolean chao, int[][] medidas, byte @Nullable [][] tons, byte @Nullable [] fechado) {
		this.inteiro = inteiro;
		this.chao = chao;
		this.quantos = medidas.length;
		this.medidas = medidas;
		this.tons = tons;
		this.fechado = fechado;
		this.prontos = new Quadro[2][GASTOS][quantos];
	}

	static Modelo de(String nome) {
		final Modelo m = TODOS.get(nome);
		if (m == null)
			throw new IllegalArgumentException("modelo de efeito que não existe: " + nome);
		return m;
	}

	static boolean existe(String nome) {
		return TODOS.containsKey(nome);
	}

	static Iterable<String> nomes() {
		return TODOS.keySet();
	}

	/** Deixa os filmes prontos antes da primeira Rinha, sem segurar o jogo. */
	static void preparar() {
		final Thread t = new Thread(() -> {
			for (Modelo m : TODOS.values())
				if (m.filme())
					for (int q = 0; q < m.quantos; q++)
						m.quadro(q, 0, false);
		}, "Galetocraft: efeitos dos golpes");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		t.start();
	}

	boolean filme() {
		return fechado != null;
	}

	int quantos() {
		return quantos;
	}

	/** A medida do desenho neste eixo, em partes do tamanho inteiro (que vai de −1 a 1). */
	float medida(int eixo) {
		return medidas[0][eixo] * 2f / inteiro;
	}

	/** @param gasto de 0 (inteiro) a {@link #GASTOS} − 1 (só uns cubinhos); @param leve cubinhos com o dobro do tamanho, para quem precisa de menos */
	Quadro quadro(int i, int gasto, boolean leve) {
		final int l = leve && filme() ? 1 : 0;
		final Quadro ja = prontos[l][gasto][i];
		if (ja != null)
			return ja;
		synchronized (this) {
			if (prontos[l][gasto][i] == null) {
				byte[] t = tons()[i];
				int[] d = medidas[i];
				if (l == 1) {
					t = metade(t, d);
					d = new int[] { (d[0] + 1) / 2, (d[1] + 1) / 2, (d[2] + 1) / 2 };
				}
				if (gasto > 0)
					t = gastar(t, d, gasto / (float) GASTOS);
				prontos[l][gasto][i] = montar(t, d, 2f / inteiro * (l + 1));
			}
			return prontos[l][gasto][i];
		}
	}

	private byte[][] tons() {
		if (tons != null)
			return tons;
		byte[][] t = aberto.get();
		if (t == null) {
			final int cada = medidas[0][0] * medidas[0][1] * medidas[0][2];
			t = new byte[quantos][cada];
			final Inflater abre = new Inflater();
			abre.setInput(fechado);
			try {
				for (byte[] q : t)
					for (int foi = 0; foi < cada;) {
						final int n = abre.inflate(q, foi, cada - foi);
						if (n == 0)
							throw new IllegalStateException("efeitos_filmes.bin cortado");
						foi += n;
					}
			} catch (DataFormatException e) {
				throw new IllegalStateException("erro lendo efeitos_filmes.bin", e);
			} finally {
				abre.end();
			}
			aberto = new SoftReference<>(t);
		}
		return t;
	}

	// ------------------------------------------------------------------ ler

	private static Map<String, Modelo> ler() {
		final Map<String, Modelo> todos = new LinkedHashMap<>();
		try (InputStream in = abrir("efeitos_modelos.bin")) {
			final DataInputStream d = new DataInputStream(new BufferedInputStream(new GZIPInputStream(in)));
			for (int n = d.readUnsignedShort(); n > 0; n--) {
				final String nome = new String(d.readNBytes(d.readUnsignedByte()), StandardCharsets.UTF_8);
				final int inteiro = d.readUnsignedByte(), q = d.readUnsignedByte();
				final int[][] medidas = new int[q][];
				final byte[][] tons = new byte[q][];
				for (int i = 0; i < q; i++) {
					medidas[i] = new int[] { d.readUnsignedByte(), d.readUnsignedByte(), d.readUnsignedByte() };
					tons[i] = d.readNBytes(medidas[i][0] * medidas[i][1] * medidas[i][2]);
				}
				todos.put(nome, new Modelo(inteiro, false, medidas, tons, null));
			}
		} catch (IOException e) {
			throw new IllegalStateException("erro lendo efeitos_modelos.bin", e);
		}
		try (InputStream in = abrir("efeitos_filmes.bin")) {
			final DataInputStream d = new DataInputStream(new BufferedInputStream(in));
			for (int n = d.readUnsignedShort(); n > 0; n--) {
				final String nome = new String(d.readNBytes(d.readUnsignedByte()), StandardCharsets.UTF_8);
				final int[][] medidas = new int[d.readUnsignedByte()][];
				final boolean chao = d.readBoolean();
				Arrays.fill(medidas, new int[] { d.readUnsignedByte(), d.readUnsignedByte(), d.readUnsignedByte() });
				todos.put(nome, new Modelo(INTEIRO, chao, medidas, null, d.readNBytes(d.readInt())));
			}
		} catch (IOException e) {
			throw new IllegalStateException("erro lendo efeitos_filmes.bin", e);
		}
		return todos;
	}

	private static InputStream abrir(String qual) {
		final InputStream in = Efeitos.class.getResourceAsStream("/galetocraft_dados/" + qual);
		if (in == null)
			throw new IllegalStateException(qual + " ausente");
		return in;
	}

	// ------------------------------------------------------------------ preparar

	private static boolean transparente(int tom) {
		return tom == 6 || tom == 7 || tom >= 13;
	}

	/** O mesmo desenho com cubinhos de dois por dois: em cada um, o tom que mais aparece. */
	private static byte[] metade(byte[] t, int[] d) {
		final int nx = (d[0] + 1) / 2, ny = (d[1] + 1) / 2, nz = (d[2] + 1) / 2;
		final byte[] m = new byte[nx * ny * nz];
		final int[] conta = new int[15];
		for (int x = 0; x < nx; x++)
			for (int y = 0; y < ny; y++)
				for (int z = 0; z < nz; z++) {
					Arrays.fill(conta, 0);
					int cheios = 0, melhor = 0;
					for (int k = 0; k < 8; k++) {
						final int i = x * 2 + (k & 1), j = y * 2 + (k >> 1 & 1), l = z * 2 + (k >> 2);
						if (i >= d[0] || j >= d[1] || l >= d[2])
							continue;
						final byte tom = t[(i * d[1] + j) * d[2] + l];
						if (tom != 0) {
							cheios++;
							if (++conta[tom] > conta[melhor] || melhor == 0)
								melhor = tom;
						}
					}
					m[(x * ny + y) * nz + z] = (byte) (cheios >= 2 ? melhor : 0);
				}
		return m;
	}

	/** Tira cubinhos em manchas, como o que se desfaz no ar. */
	private static byte[] gastar(byte[] t, int[] d, float quanto) {
		final byte[] m = t.clone();
		int i = 0;
		for (int x = 0; x < d[0]; x++)
			for (int y = 0; y < d[1]; y++)
				for (int z = 0; z < d[2]; z++, i++)
					if (m[i] != 0 && 0.65f * acaso(x / 3, y / 3, z / 3) + 0.35f * acaso(x, y, z) < quanto * 1.02f)
						m[i] = 0;
		return m;
	}

	/** Um número de 0 a 1 que é sempre o mesmo para o mesmo lugar. */
	static float acaso(int x, int y, int z) {
		int h = x * 374761393 + y * 668265263 + z * 1440662683;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 65536f;
	}

	/** Junta as faces à vista em retângulos, camada por camada. */
	private static Quadro montar(byte[] t, int[] d, float cubinho) {
		byte[] saida = new byte[6 * 1024];
		int n = 0;
		final int[] de = new int[13], p = new int[3];
		for (int passada = 0; passada < 2; passada++)
			for (int face = 0; face < 6; face++) {
				de[passada * 6 + face] = n;
				final int a = face / 2, u = (a + 1) % 3, v = (a + 2) % 3, lado = face % 2 == 0 ? 1 : -1;
				final byte[] camada = new byte[d[u] * d[v]];
				for (int k = 0; k < d[a]; k++) {
					boolean tem = false;
					for (int j = 0; j < d[v]; j++)
						for (int i = 0; i < d[u]; i++) {
							p[a] = k;
							p[u] = i;
							p[v] = j;
							final byte tom = t[(p[0] * d[1] + p[1]) * d[2] + p[2]];
							byte mostra = 0;
							if (tom != 0 && transparente(tom) == (passada == 1)) {
								final int viz = k + lado;
								p[a] = viz;
								final byte ao = viz < 0 || viz >= d[a] ? 0 : t[(p[0] * d[1] + p[1]) * d[2] + p[2]];
								if (ao == 0 || transparente(ao) && !transparente(tom))
									mostra = tom;
							}
							camada[j * d[u] + i] = mostra;
							tem |= mostra != 0;
						}
					if (!tem)
						continue;
					for (int j = 0; j < d[v]; j++)
						for (int i = 0; i < d[u]; i++) {
							final byte tom = camada[j * d[u] + i];
							if (tom == 0)
								continue;
							int w = 1, h = 1;
							while (i + w < d[u] && camada[j * d[u] + i + w] == tom)
								w++;
							cresce: while (j + h < d[v]) {
								for (int x = 0; x < w; x++)
									if (camada[(j + h) * d[u] + i + x] != tom)
										break cresce;
								h++;
							}
							for (int y = 0; y < h; y++)
								Arrays.fill(camada, (j + y) * d[u] + i, (j + y) * d[u] + i + w, (byte) 0);
							if (n + 6 > saida.length)
								saida = Arrays.copyOf(saida, saida.length * 2);
							saida[n] = (byte) (k + (lado > 0 ? 1 : 0));
							saida[n + 1] = (byte) i;
							saida[n + 2] = (byte) j;
							saida[n + 3] = (byte) w;
							saida[n + 4] = (byte) h;
							saida[n + 5] = tom;
							n += 6;
						}
				}
			}
		de[12] = n;
		return new Quadro(Arrays.copyOf(saida, n), de, d, cubinho);
	}
}
