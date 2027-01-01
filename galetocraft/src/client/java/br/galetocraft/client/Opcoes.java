package br.galetocraft.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mundo.CantoRaro;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

/**
 * Escolhas de som e de mapa que ficam no computador do jogador (config/galetocraft_opcoes.json). O volume vale para todo som do mod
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

	/** Os tamanhos do mapinha, em pontos da tela: há uma moldura desenhada para cada um. */
	private static final int[] LADOS = {64, 80, 96};
	/** Os outros mods de mapa mais usados. */
	private static final List<String> MAPAS = List.of("xaerominimap", "xaerominimapfair", "journeymap", "voxelmap");

	private static final Path ARQUIVO = FabricLoader.getInstance().getConfigDir().resolve("galetocraft_opcoes.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Opcoes atual;

	/** Volume das vozes e da música (0 a 3). O normal vem baixo. */
	private int vozes = 1, musica = 2, musicaAntes = 2;
	/** Renacocó, Frankocó, Sirenocó e Wukocó avisam quando chegam. */
	private boolean cantoRaro = true;
	/** Ao lado da mira aparece o serviço que a tecla da ajuda pede ali. */
	private boolean dicaDaMira = true;

	/** As fichas mostram todos os números, em vez de estrelas e palavras. */
	private boolean detalhes;
	/** Quantas peças um golpe solta. */
	private Golpes golpes = Golpes.AUTO;
	/** O guia mostra no canto da tela a coisa da vez. */
	private boolean guia = true;
	/** O time aparece na tela do jogo, embaixo do mapinha. Ao lado da mochila, ele está sempre. */
	private boolean time = true;
	/** As telas deslizam, os botões acendem aos poucos e as paisagens têm vida. Desligado, tudo aparece pronto e parado. */
	private boolean movimento = true;
	/** O mapinha aparece no canto da tela? Quem já joga com outro mod de mapa começa com ele desligado, para não ter dois. */
	private boolean mapinha = MAPAS.stream().noneMatch(FabricLoader.getInstance()::isModLoaded);
	/** Em que canto ele fica, de que tamanho (índice de {@link #LADOS}), a que distância (0 perto a 2 longe). */
	private Canto mapinhaCanto = Canto.CIMA_ESQUERDA;
	private int mapinhaTamanho = 1, mapinhaDistancia = 1;
	/** O mapinha vira com o jogador em vez de deixar o norte em cima; e mostra as coordenadas embaixo. */
	private boolean mapinhaGira, mapinhaCoordenadas;
	/** O que aparece nos dois mapas: um bit por {@link br.galetocraft.client.mapa.Filtro}. */
	private int mapaMostra = -1;

	private Opcoes() {}

	/** Os efeitos dos golpes: com poucas peças, para computador fraco; com todas; ou com todas até o jogo começar a engasgar. */
	public enum Golpes { LEVES, AUTO, CHEIOS }

	/** Os cantos do mapinha. Embaixo, à esquerda, mora a conversa. */
	public enum Canto { CIMA_ESQUERDA, CIMA_DIREITA, BAIXO_DIREITA }

	private static Opcoes de() {
		if (atual == null) {
			try {
				atual = Files.exists(ARQUIVO) ? GSON.fromJson(Files.readString(ARQUIVO), Opcoes.class) : null;
			} catch (IOException | JsonParseException e) {
				GaletocraftMod.LOGGER.warn("Opções ilegíveis em {}: voltam ao normal", ARQUIVO, e);
			}
			if (atual == null)
				atual = new Opcoes();
			atual.vozes = Math.clamp(atual.vozes, 0, NIVEIS - 1);
			atual.musica = Math.clamp(atual.musica, 0, NIVEIS - 1);
			atual.musicaAntes = Math.clamp(atual.musicaAntes, 1, NIVEIS - 1);
			atual.mapinhaTamanho = Math.clamp(atual.mapinhaTamanho, 0, LADOS.length - 1);
			atual.mapinhaDistancia = Math.clamp(atual.mapinhaDistancia, 0, 2);
			if (atual.golpes == null)
				atual.golpes = Golpes.AUTO;
			if (atual.mapinhaCanto == null)
				atual.mapinhaCanto = Canto.CIMA_ESQUERDA;
		}
		return atual;
	}

	private static void salvar() {
		try {
			Files.writeString(ARQUIVO, GSON.toJson(de()));
		} catch (IOException e) {
			GaletocraftMod.LOGGER.warn("Não deu para salvar as opções em {}", ARQUIVO, e);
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

	public static boolean dicaDaMira() {
		return de().dicaDaMira;
	}

	public static void dicaDaMira(boolean liga) {
		de().dicaDaMira = liga;
		salvar();
	}

	public static Golpes golpes() {
		return de().golpes;
	}

	public static void golpes(Golpes como) {
		de().golpes = como;
		salvar();
	}

	public static boolean detalhes() {
		return de().detalhes;
	}

	public static void detalhes(boolean mostra) {
		de().detalhes = mostra;
		salvar();
	}

	public static boolean movimento() {
		return de().movimento;
	}

	public static void movimento(boolean liga) {
		de().movimento = liga;
		salvar();
	}

	public static boolean time() {
		return de().time;
	}

	public static void time(boolean aparece) {
		de().time = aparece;
		salvar();
	}

	public static boolean guia() {
		return de().guia;
	}

	public static void guia(boolean aparece) {
		de().guia = aparece;
		salvar();
	}

	public static boolean mapinha() {
		return de().mapinha;
	}

	public static void mapinha(boolean liga) {
		de().mapinha = liga;
		salvar();
	}

	public static Canto mapinhaCanto() {
		return de().mapinhaCanto;
	}

	public static void mapinhaCanto(Canto canto) {
		de().mapinhaCanto = canto;
		salvar();
	}

	/** O lado da moldura, em pontos da tela. */
	public static int mapinhaLado() {
		return LADOS[de().mapinhaTamanho];
	}

	/** 0 = pequeno, 1 = médio, 2 = grande. */
	public static int mapinhaTamanho() {
		return de().mapinhaTamanho;
	}

	public static void mapinhaTamanho(int qual) {
		de().mapinhaTamanho = Math.clamp(qual, 0, LADOS.length - 1);
		salvar();
	}

	/** 0 = perto, 1 = médio, 2 = longe. */
	public static int mapinhaDistancia() {
		return de().mapinhaDistancia;
	}

	/** A distância seguinte, dando a volta. */
	public static void mudarDistancia() {
		de().mapinhaDistancia = (de().mapinhaDistancia + 1) % 3;
		salvar();
	}

	public static boolean mapinhaGira() {
		return de().mapinhaGira;
	}

	public static void mapinhaGira(boolean liga) {
		de().mapinhaGira = liga;
		salvar();
	}

	public static boolean mapinhaCoordenadas() {
		return de().mapinhaCoordenadas;
	}

	public static void mapinhaCoordenadas(boolean liga) {
		de().mapinhaCoordenadas = liga;
		salvar();
	}

	public static int mapaMostra() {
		return de().mapaMostra;
	}

	public static void mapaMostra(int filtros) {
		de().mapaMostra = filtros;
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
