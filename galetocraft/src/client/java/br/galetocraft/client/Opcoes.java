package br.galetocraft.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mundo.CantoRaro;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

/**
 * Escolhas de som que ficam no computador do jogador (config/galetocraft_opcoes.json). O volume vale para todo som do mod
 * (namespace "galetocraft"), pelo nome dele em sounds.json:
 * <ul>
 * <li>{@code banda.*}: a bandinha da Torcida ({@link #musica});</li>
 * <li>{@code canto_raro.*}: o canto de quem é raro ({@link #cantoRaro}): segue as vozes, um pouco por cima delas, para não se
 * perder no meio do terreiro;</li>
 * <li>os outros: as vozes dos galetos ({@link #vozes}).</li>
 * </ul>
 * Quem toca um som do mod não precisa cuidar do volume: SoundEngineMixin aplica o daqui.
 */
public final class Opcoes {
	/** 0 mudo, 1 baixo, 2 médio, 3 alto. */
	private static final float[] VOLUME = {0, 0.35f, 0.65f, 1};
	public static final int NIVEIS = VOLUME.length;

	private static final Path ARQUIVO = FabricLoader.getInstance().getConfigDir().resolve("galetocraft_opcoes.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Opcoes atual;

	/** Volume das vozes e da música (0 a 3). O normal vem baixo. */
	private int vozes = 1, musica = 2, musicaAntes = 2;
	/** Renacocó, Frankocó, Sirenocó e Wukocó avisam quando chegam. */
	private boolean cantoRaro = true;

	private Opcoes() {}

	private static Opcoes de() {
		if (atual == null) {
			try {
				atual = Files.exists(ARQUIVO) ? GSON.fromJson(Files.readString(ARQUIVO), Opcoes.class) : null;
			} catch (IOException | JsonParseException e) {
				GaletocraftMod.LOGGER.warn("Opções de som ilegíveis em {}: voltam ao normal", ARQUIVO, e);
			}
			if (atual == null)
				atual = new Opcoes();
			atual.vozes = Math.clamp(atual.vozes, 0, NIVEIS - 1);
			atual.musica = Math.clamp(atual.musica, 0, NIVEIS - 1);
			atual.musicaAntes = Math.clamp(atual.musicaAntes, 1, NIVEIS - 1);
		}
		return atual;
	}

	private static void salvar() {
		try {
			Files.writeString(ARQUIVO, GSON.toJson(de()));
		} catch (IOException e) {
			GaletocraftMod.LOGGER.warn("Não deu para salvar as opções de som em {}", ARQUIVO, e);
		}
	}

	public static int vozes() {
		return de().vozes;
	}

	public static void vozes(int nivel) {
		de().vozes = Math.clamp(nivel, 0, NIVEIS - 1);
		salvar();
	}

	public static int musica() {
		return de().musica;
	}

	public static void musica(int nivel) {
		de().musica = Math.clamp(nivel, 0, NIVEIS - 1);
		salvar();
	}

	/** O botão de mudo da Rinha: cala a bandinha ou devolve o volume que ela tinha. */
	public static void calarOuTocarMusica() {
		final int antes = de().musica;
		musica(antes > 0 ? 0 : de().musicaAntes);
		if (antes > 0)
			de().musicaAntes = antes;
		salvar();
	}

	public static boolean cantoRaro() {
		return de().cantoRaro;
	}

	public static void cantoRaro(boolean liga) {
		de().cantoRaro = liga;
		salvar();
	}

	/** Quanto do volume este som mantém (1 = todo; som de fora do mod não muda). */
	public static float volume(Identifier som) {
		if (som == null || !GaletocraftMod.MOD_ID.equals(som.getNamespace()))
			return 1;
		if (som.getPath().startsWith("banda."))
			return VOLUME[musica()];
		final float voz = VOLUME[vozes()];
		if (som.getPath().startsWith(CantoRaro.PREFIXO))
			return cantoRaro() && voz > 0 ? 0.4f + 0.6f * voz : 0;
		return voz;
	}
}
