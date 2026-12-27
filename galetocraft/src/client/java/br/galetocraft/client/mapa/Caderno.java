package br.galetocraft.client.mapa;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.mojang.blaze3d.platform.NativeImage;

import br.galetocraft.GaletocraftMod;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.util.Util;
import net.minecraft.util.thread.ConsecutiveExecutor;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

/**
 * O chão que o jogador já viu nesta dimensão: uma {@link Folha} por 256 blocos, cada uma num PNG. Tudo na linha do cliente; só ler
 * e gravar os arquivos é que vão para outra, uma coisa de cada vez e na ordem em que foram pedidas.
 */
final class Caderno {
	/**
	 * Quantas folhas com chão ficam na memória, jogando e com o mapa grande aberto. Cada uma pesa uns 600 KB, metade deles na placa
	 * de vídeo: 14 MB e 130 MB no pior caso, com tudo o que cabe na tela já visitado.
	 */
	static final int JOGANDO = 24, ABERTO = 220;
	private static final int BRANCAS = 1000;
	/** Quantas texturas inteiras nascem por tique: são as mais pesadas, e o mapa grande pede muitas de uma vez. */
	private static final int NOVAS = 4;
	private static final ConsecutiveExecutor DISCO = new ConsecutiveExecutor(Util.ioPool(), "mapa");
	/** Quantos segundos, no máximo, o jogo que está fechando espera pelo disco. */
	private static final int ESPERA = 5;
	/** O disco não aceitou a última folha, e isso já está no registro do jogo: não precisa de um aviso por folha. */
	private static boolean cheio;

	private final Path pasta;
	/** Onde o que veio do disco volta para o jogo: a linha do cliente. */
	private final Executor linha;
	/** Da menos usada para a mais usada. */
	private final Long2ObjectLinkedOpenHashMap<Folha> folhas = new Long2ObjectLinkedOpenHashMap<>();
	private boolean fechado;

	Caderno(Path pasta, Executor linha) {
		this.pasta = pasta;
		this.linha = linha;
	}

	/** Guarda as cores deste pedaço do mundo. Falso enquanto a folha dele ainda vem do disco: tente de novo depois. */
	boolean guardar(int cx, int cz, int[] cores) {
		final Folha f = folha(cx >> 4, cz >> 4);
		if (!f.lendo)
			f.pintar(cx & 15, cz & 15, cores);
		return !f.lendo;
	}

	/** A cor desta coluna do mundo; 0 = nunca vista, ou a folha dela não está na memória. */
	int cor(int x, int z) {
		final Folha f = folhas.get(ChunkPos.asLong(x >> 8, z >> 8));
		return f == null ? 0 : f.cor(x & 255, z & 255);
	}

	/** Esta folha, que vem do disco se é a primeira vez que alguém pede. */
	Folha folha(int fx, int fz) {
		final long onde = ChunkPos.asLong(fx, fz);
		final Folha ja = folhas.getAndMoveToLast(onde);
		if (ja != null)
			return ja;
		final Folha f = new Folha();
		f.lendo = true;
		folhas.putAndMoveToLast(onde, f);
		final Path arquivo = arquivo(onde);
		DISCO.schedule(() -> {
			final NativeImage lida = ler(arquivo);
			linha.execute(() -> {
				if (!fechado)
					f.receber(lida);
				else if (lida != null)
					lida.close();
			});
		});
		return f;
	}

	/** A folha para desenhar, ou null se ali é papel em branco (ou se ela ainda não chegou à placa de vídeo). */
	@Nullable Folha naTela(int fx, int fz) {
		final Folha f = folha(fx, fz);
		f.pedida = true;
		return f.naPlaca() ? f : null;
	}

	/** Uma vez por tique: a placa de vídeo recebe o que mudou nas folhas pedidas, e as que ninguém usa mais saem da memória. */
	void tique(boolean aberto) {
		int novas = 0;
		for (Folha f : folhas.values())
			if (f.naPlaca() || f.pedida && !f.emBranco() && novas++ < NOVAS)
				f.subir();
		enxugar(aberto ? ABERTO : JOGANDO);
	}

	/** Passou do teto: saem as menos usadas. Papel em branco não pesa, mas a lista também não cresce para sempre. */
	private void enxugar(int teto) {
		int cheias = naMemoria(), brancas = folhas.size() - cheias;
		final ObjectIterator<Long2ObjectMap.Entry<Folha>> i = folhas.long2ObjectEntrySet().fastIterator();
		while ((cheias > teto || brancas > BRANCAS) && i.hasNext()) {
			final Long2ObjectMap.Entry<Folha> e = i.next();
			final Folha f = e.getValue();
			if (f.lendo || (f.emBranco() ? brancas <= BRANCAS : cheias <= teto))
				continue;
			if (f.emBranco())
				brancas--;
			else
				cheias--;
			salvar(e.getLongKey(), f);
			f.fechar();
			i.remove();
		}
	}

	/** Quantas folhas com chão estão na memória. */
	int naMemoria() {
		int n = 0;
		for (Folha f : folhas.values())
			if (!f.emBranco())
				n++;
		return n;
	}

	/** Grava as folhas mexidas: de tempos em tempos, ao trocar de dimensão, ao sair do mundo e ao fechar o jogo. */
	void salvar() {
		folhas.long2ObjectEntrySet().fastForEach(e -> salvar(e.getLongKey(), e.getValue()));
	}

	private void salvar(long onde, Folha f) {
		if (!f.suja)
			return;
		f.suja = false;
		final NativeImage copia = f.copia();
		final Path arquivo = arquivo(onde);
		DISCO.schedule(() -> {
			if (!gravar(copia, arquivo))
				linha.execute(() -> f.suja = true); // fica para a próxima vez
		});
	}

	void fechar() {
		salvar();
		folhas.values().forEach(Folha::fechar);
		folhas.clear();
		fechado = true;
	}

	/** Espera o disco acabar o que já foi pedido: quando o jogo fecha, o que ainda está na fila se perde. */
	static void esperarDisco() {
		final CompletableFuture<Void> fim = new CompletableFuture<>();
		DISCO.schedule(() -> fim.complete(null));
		try {
			fim.get(ESPERA, TimeUnit.SECONDS);
		} catch (InterruptedException | ExecutionException | TimeoutException e) {
			GaletocraftMod.LOGGER.warn("Nem todo o chão do mapa chegou ao disco", e);
		}
	}

	private Path arquivo(long onde) {
		return pasta.resolve(ChunkPos.getX(onde) + "_" + ChunkPos.getZ(onde) + ".png");
	}

	private static @Nullable NativeImage ler(Path arquivo) {
		if (!Files.isRegularFile(arquivo))
			return null;
		try (InputStream entrada = Files.newInputStream(arquivo)) {
			final NativeImage lida = NativeImage.read(entrada);
			if (lida.getWidth() == Folha.LADO && lida.getHeight() == Folha.LADO)
				return lida;
			lida.close();
		} catch (IOException e) {
			GaletocraftMod.LOGGER.warn("Folha do mapa ilegível: começa de novo em branco ({})", arquivo, e);
		}
		return null;
	}

	/** Primeiro num arquivo ao lado: se a luz acabar no meio, a folha antiga continua inteira. Devolve se deu certo. */
	private static boolean gravar(NativeImage copia, Path arquivo) {
		try (copia) {
			Files.createDirectories(arquivo.getParent());
			final Path novo = arquivo.resolveSibling(arquivo.getFileName() + ".novo");
			copia.writeToFile(novo);
			Files.move(novo, arquivo, StandardCopyOption.REPLACE_EXISTING);
			cheio = false;
		} catch (IOException e) {
			if (!cheio)
				GaletocraftMod.LOGGER.warn("Não deu para guardar a folha do mapa {}: tento de novo daqui a pouco", arquivo, e);
			cheio = true;
		}
		return !cheio;
	}
}
