package br.galetocraft.client.golpe;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import br.galetocraft.dados.Efeitos;

/**
 * Um modelo 3D feito de cubinhos (galetocraft_dados/efeitos_modelos.bin, gerado por ferramentas/efeitos_modelos.py): o bico, a garra, a
 * onda, a chama... Cada cubinho tem um tom de 1 a 5, pintado na hora com a paleta do golpe; 6 e 7 são os tons 3 e 4 transparentes.
 * As faces de cubinhos vizinhos do mesmo tom viram uma só, e as escondidas nem existem.
 */
final class Modelo {
	/** As seis direções das faces, na ordem dos números guardados em {@link Quadro#face}. */
	static final float[][] FACES = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };

	/** Um quadro pronto para desenhar: doze números por face (quatro cantos), a direção e o tom de cada uma. As sólidas vêm antes das transparentes. */
	record Quadro(float[] cantos, byte[] face, byte[] tom, int solidas) {
		int faces() {
			return face.length;
		}
	}

	private static final Map<String, Modelo> TODOS = ler();

	private final byte[][] tons;
	private final int[][] medidas;
	private final int inteiro;
	private final Quadro[] quadros;

	private Modelo(int inteiro, int[][] medidas, byte[][] tons) {
		this.inteiro = inteiro;
		this.medidas = medidas;
		this.tons = tons;
		this.quadros = new Quadro[tons.length];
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

	int quantos() {
		return quadros.length;
	}

	Quadro quadro(int i) {
		if (quadros[i] == null)
			quadros[i] = montar(tons[i], medidas[i], inteiro / 2f);
		return quadros[i];
	}

	private static Map<String, Modelo> ler() {
		final Map<String, Modelo> todos = new LinkedHashMap<>();
		try (InputStream in = Efeitos.class.getResourceAsStream("/galetocraft_dados/efeitos_modelos.bin")) {
			if (in == null)
				throw new IllegalStateException("efeitos_modelos.bin ausente");
			final DataInputStream d = new DataInputStream(new BufferedInputStream(new GZIPInputStream(in)));
			for (int n = d.readUnsignedShort(); n > 0; n--) {
				final String nome = new String(d.readNBytes(d.readUnsignedByte()), java.nio.charset.StandardCharsets.UTF_8);
				final int inteiro = d.readUnsignedByte(), q = d.readUnsignedByte();
				final int[][] medidas = new int[q][];
				final byte[][] tons = new byte[q][];
				for (int i = 0; i < q; i++) {
					medidas[i] = new int[] { d.readUnsignedByte(), d.readUnsignedByte(), d.readUnsignedByte() };
					tons[i] = d.readNBytes(medidas[i][0] * medidas[i][1] * medidas[i][2]);
				}
				todos.put(nome, new Modelo(inteiro, medidas, tons));
			}
		} catch (IOException e) {
			throw new IllegalStateException("erro lendo efeitos_modelos.bin", e);
		}
		return todos;
	}

	/** Junta as faces à vista em retângulos, camada por camada. O tamanho inteiro do modelo vai de −1 a 1. */
	private static Quadro montar(byte[] t, int[] d, float meio) {
		final List<float[]> cantos = new ArrayList<>();
		final List<byte[]> dados = new ArrayList<>();
		int solidas = 0;
		for (int passada = 0; passada < 2; passada++) {
			for (int face = 0; face < 6; face++) {
				final int a = face / 2, u = (a + 1) % 3, v = (a + 2) % 3, lado = face % 2 == 0 ? 1 : -1;
				final byte[] camada = new byte[d[u] * d[v]];
				final int[] p = new int[3];
				for (int k = 0; k < d[a]; k++) {
					boolean tem = false;
					for (int j = 0; j < d[v]; j++)
						for (int i = 0; i < d[u]; i++) {
							p[a] = k;
							p[u] = i;
							p[v] = j;
							final byte tom = t[(p[0] * d[1] + p[1]) * d[2] + p[2]];
							byte mostra = 0;
							if (tom != 0 && tom > 5 == (passada == 1)) {
								final int viz = k + lado;
								p[a] = viz;
								final byte ao = viz < 0 || viz >= d[a] ? 0 : t[(p[0] * d[1] + p[1]) * d[2] + p[2]];
								if (ao == 0 || ao > 5 && tom <= 5)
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
							final float[] c = new float[12];
							final int[][] cantosUv = lado > 0 ? new int[][] { { 0, 0 }, { w, 0 }, { w, h }, { 0, h } } : new int[][] { { 0, 0 }, { 0, h }, { w, h }, { w, 0 } };
							for (int q = 0; q < 4; q++) {
								c[q * 3 + a] = (k + (lado > 0 ? 1 : 0) - d[a] / 2f) / meio;
								c[q * 3 + u] = (i + cantosUv[q][0] - d[u] / 2f) / meio;
								c[q * 3 + v] = (j + cantosUv[q][1] - d[v] / 2f) / meio;
							}
							cantos.add(c);
							dados.add(new byte[] { (byte) face, tom });
						}
				}
			}
			if (passada == 0)
				solidas = cantos.size();
		}
		final float[] tudo = new float[cantos.size() * 12];
		final byte[] faces = new byte[cantos.size()], tomDe = new byte[cantos.size()];
		for (int i = 0; i < tomDe.length; i++) {
			System.arraycopy(cantos.get(i), 0, tudo, i * 12, 12);
			faces[i] = dados.get(i)[0];
			tomDe[i] = dados.get(i)[1];
		}
		return new Quadro(tudo, faces, tomDe, solidas);
	}
}
