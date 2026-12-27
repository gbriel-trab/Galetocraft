package br.galetocraft.client.foto;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.foto.Revelar.Corte;
import br.galetocraft.client.foto.Revelar.Imagem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/** Os desenhos de textures/gui/foto lidos do jogo, na primeira vez que alguém precisa de cada um. */
final class Arquivos implements Revelar.Acervo {
	private final Map<String, Imagem> lidas = new ConcurrentHashMap<>();
	private @Nullable Map<String, Map<String, Corte>> cortes;

	private static InputStream abrir(String nome) throws IOException {
		return Minecraft.getInstance().getResourceManager().open(GaletocraftMod.id("textures/gui/foto/" + nome));
	}

	@Override
	public Imagem imagem(String nome) {
		return lidas.computeIfAbsent(nome, n -> {
			try (InputStream in = abrir(n + ".png"); NativeImage i = NativeImage.read(in)) {
				final int[] cor = new int[i.getWidth() * i.getHeight()];
				for (int k = 0; k < cor.length; k++)
					cor[k] = i.getPixel(k % i.getWidth(), k / i.getWidth());
				return new Imagem(i.getWidth(), i.getHeight(), cor);
			} catch (IOException e) {
				throw new UncheckedIOException(n, e);
			}
		});
	}

	@Override
	public synchronized @Nullable Corte corte(String grupo, String nome) {
		if (cortes == null)
			try (Reader r = new InputStreamReader(abrir("figuras.json"), StandardCharsets.UTF_8)) {
				cortes = cortes(r);
			} catch (IOException e) {
				throw new UncheckedIOException("figuras.json", e);
			}
		return cortes.getOrDefault(grupo, Map.of()).get(nome);
	}

	/** Onde está cada figura: por espécie, e nos grupos "gente" e "enfeites" (o que ferramentas/gerar_fotos.py grava). */
	static Map<String, Map<String, Corte>> cortes(Reader json) {
		final JsonObject o = JsonParser.parseReader(json).getAsJsonObject();
		final Map<String, Map<String, Corte>> m = new HashMap<>();
		o.getAsJsonObject("galetos").entrySet().forEach(e -> m.put(e.getKey(), grupo(e.getValue())));
		for (String g : new String[] { "gente", "enfeites" })
			m.put(g, grupo(o.get(g)));
		return m;
	}

	private static Map<String, Corte> grupo(JsonElement e) {
		final Map<String, Corte> m = new HashMap<>();
		e.getAsJsonObject().entrySet().forEach(f -> {
			final JsonArray a = f.getValue().getAsJsonArray();
			m.put(f.getKey(), new Corte(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt(), a.get(5).getAsInt()));
		});
		return m;
	}
}
