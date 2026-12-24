package br.galetocraft.client.mapa;

import java.util.BitSet;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Uma folha do mapa: 256 por 256 blocos, um pixel por bloco, com as versões menores (a metade e a quarta parte) que o mapa visto
 * de longe usa. A imagem mora fora da memória do Java e a textura, na placa de vídeo: quem larga a folha tem de fechá-la.
 */
final class Folha {
	static final int LADO = 256, NIVEIS = 3;
	private static final int PEDACOS = LADO / 16;
	/** Um pedaço de cada tamanho, para mandar à placa de vídeo só o que mudou. */
	private static final NativeImage[] RASCUNHO = new NativeImage[NIVEIS];

	/** Ainda está vindo do disco: até lá ninguém escreve nela. */
	boolean lendo;
	/** Tem coisa que o disco não tem. */
	boolean suja;
	/** Alguém já a desenhou: ela merece uma textura. */
	boolean pedida;
	/** Quando a textura ficou pronta: no mapa grande a folha aparece aos poucos. */
	long nasceu;
	/** As cores (0 = nunca visto). Null = papel em branco. */
	private @Nullable NativeImage tinta;
	/** Os pedaços que mudaram e a textura ainda não tem (z * 16 + x). */
	private final BitSet mexidos = new BitSet(PEDACOS * PEDACOS);
	private @Nullable GpuTexture textura;
	private final GpuTextureView[] vistas = new GpuTextureView[NIVEIS];

	void receber(@Nullable NativeImage lida) {
		lendo = false;
		tinta = lida;
	}

	boolean emBranco() {
		return tinta == null;
	}

	boolean visto(int px, int pz) {
		return tinta != null && tinta.getPixel(px, pz) != 0;
	}

	/** Guarda as 256 cores do pedaço (px, pz) da folha, de 0 a 15; cor 0 não apaga o que já se viu ali. */
	void pintar(int px, int pz, int[] cores) {
		if (tinta == null)
			tinta = new NativeImage(LADO, LADO, true);
		boolean mudou = false;
		for (int i = 0; i < cores.length; i++) {
			final int x = px << 4 | i & 15, z = pz << 4 | i >> 4;
			if (cores[i] != 0 && tinta.getPixel(x, z) != cores[i]) {
				tinta.setPixel(x, z, cores[i]);
				mudou = true;
			}
		}
		if (mudou) {
			suja = true;
			mexidos.set(pz * PEDACOS + px);
		}
	}

	/** Uma cópia para gravar em outra linha; quem recebe fecha. */
	NativeImage copia() {
		final NativeImage c = new NativeImage(LADO, LADO, false);
		c.copyFrom(tinta);
		return c;
	}

	boolean naPlaca() {
		return textura != null;
	}

	/** A textura neste tamanho (0 = inteira, 1 = metade, 2 = quarta parte). Só depois de {@link #subir}. */
	GpuTextureView vista(int nivel) {
		return vistas[nivel];
	}

	/** Deixa a textura igual às cores: na primeira vez vai a folha inteira; depois, só os pedaços que mudaram. Fora do desenho. */
	void subir() {
		if (tinta == null || textura != null && mexidos.isEmpty())
			return;
		final CommandEncoder envio = RenderSystem.getDevice().createCommandEncoder();
		if (textura == null) {
			criar();
			final NativeImage metade = metade(tinta), quarto = metade(metade);
			try (metade; quarto) {
				envio.writeToTexture(textura, tinta, 0, 0, 0, 0, LADO, LADO, 0, 0);
				envio.writeToTexture(textura, metade, 1, 0, 0, 0, LADO / 2, LADO / 2, 0, 0);
				envio.writeToTexture(textura, quarto, 2, 0, 0, 0, LADO / 4, LADO / 4, 0, 0);
			}
		} else {
			for (int i = mexidos.nextSetBit(0); i >= 0; i = mexidos.nextSetBit(i + 1))
				subir(envio, i % PEDACOS, i / PEDACOS);
		}
		mexidos.clear();
	}

	private void subir(CommandEncoder envio, int px, int pz) {
		if (RASCUNHO[0] == null)
			for (int n = 0; n < NIVEIS; n++)
				RASCUNHO[n] = new NativeImage(16 >> n, 16 >> n, true);
		tinta.copyRect(RASCUNHO[0], px << 4, pz << 4, 0, 0, 16, 16, false, false);
		for (int n = 0; n < NIVEIS; n++) {
			final int lado = 16 >> n;
			if (n > 0)
				reduzir(RASCUNHO[n - 1], RASCUNHO[n]);
			envio.writeToTexture(textura, RASCUNHO[n], n, 0, px * lado, pz * lado, lado, lado, 0, 0);
		}
	}

	private void criar() {
		nasceu = Util.getMillis();
		final GpuDevice placa = RenderSystem.getDevice();
		textura = placa.createTexture("folha do mapa", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, LADO, LADO, 1, NIVEIS);
		for (int n = 0; n < NIVEIS; n++)
			vistas[n] = placa.createTextureView(textura, n, 1);
	}

	private static NativeImage metade(NativeImage de) {
		final NativeImage para = new NativeImage(de.getWidth() / 2, de.getHeight() / 2, false);
		reduzir(de, para);
		return para;
	}

	private static void reduzir(NativeImage de, NativeImage para) {
		for (int z = 0; z < para.getHeight(); z++)
			for (int x = 0; x < para.getWidth(); x++)
				para.setPixel(x, z, media(de.getPixel(2 * x, 2 * z), de.getPixel(2 * x + 1, 2 * z), de.getPixel(2 * x, 2 * z + 1), de.getPixel(2 * x + 1, 2 * z + 1)));
	}

	/** A média das que foram vistas (0 = nunca vista, e não soma nada); 0 se nenhuma das quatro foi. */
	private static int media(int a, int b, int c, int d) {
		final int vistas = Integer.signum(a & 1 << 24) + Integer.signum(b & 1 << 24) + Integer.signum(c & 1 << 24) + Integer.signum(d & 1 << 24);
		if (vistas == 0)
			return 0;
		int cor = 0xFF;
		for (int s = 16; s >= 0; s -= 8)
			cor = cor << 8 | ((a >> s & 255) + (b >> s & 255) + (c >> s & 255) + (d >> s & 255)) / vistas;
		return cor;
	}

	/** Sai da placa de vídeo; as cores ficam. */
	void descer() {
		if (textura == null)
			return;
		for (int n = 0; n < NIVEIS; n++) {
			vistas[n].close();
			vistas[n] = null;
		}
		textura.close();
		textura = null;
	}

	void fechar() {
		descer();
		if (tinta != null)
			tinta.close();
		tinta = null;
	}
}
