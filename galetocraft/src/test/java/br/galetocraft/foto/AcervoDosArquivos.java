package br.galetocraft.foto;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import br.galetocraft.client.foto.Revelar;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

/** Os desenhos das fotos lidos direto da pasta, sem o jogo. */
public final class AcervoDosArquivos implements Revelar.Acervo {
	public static final Path PASTA = Path.of("src/main/resources/assets/galetocraft/textures/gui/foto");
	private final Map<String, Revelar.Imagem> lidas = new HashMap<>();
	private final JsonObject figuras;

	public AcervoDosArquivos() {
		try {
			figuras = JsonParser.parseString(Files.readString(PASTA.resolve("figuras.json"))).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public Revelar.Imagem imagem(String nome) {
		return lidas.computeIfAbsent(nome, n -> {
			try {
				final BufferedImage i = ImageIO.read(new File(PASTA.toFile(), n + ".png"));
				return new Revelar.Imagem(i.getWidth(), i.getHeight(), i.getRGB(0, 0, i.getWidth(), i.getHeight(), null, 0, i.getWidth()));
			} catch (IOException e) {
				throw new UncheckedIOException(n, e);
			}
		});
	}

	@Override
	public Revelar.@Nullable Corte corte(String grupo, String nome) {
		final JsonObject g = figuras.has(grupo) ? figuras.getAsJsonObject(grupo) : figuras.getAsJsonObject("galetos").getAsJsonObject(grupo);
		if (g == null || !g.has(nome))
			return null;
		final JsonArray a = g.getAsJsonArray(nome);
		return new Revelar.Corte(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsInt());
	}
}
