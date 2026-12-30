package br.galetocraft.client.banda;

import java.util.List;
import java.util.function.Consumer;

import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.banda.Batida;
import br.galetocraft.banda.Regente;
import br.galetocraft.banda.Repertorio;
import br.galetocraft.client.AoSair;
import br.galetocraft.rinha.Torcida;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Bandinha da Torcida (ideia 17): a música da Rinha, tocada com os sons do bloco musical, que cresce com a torcida do
 * jogador. Quem sabe o que tocar é o {@link Regente}; aqui ela ouve a Rinha, escolhe o toque (nunca o mesmo duas vezes
 * seguidas) e solta os sons no computador de quem luta e de quem assiste do feno. O volume é o da tela ♪.
 */
public final class Bandinha {
	/** Dois tiques com menos do que isto entre eles: o jogo engasgou e está correndo atrás do tempo. */
	private static final long ENGASGO_NS = 12_000_000;

	private static Regente regente;
	private static Repertorio.Musica ultima;
	private static long tiqueAnterior;
	private static boolean jaTocouNoEngasgo;
	/** Os testes escutam aqui: a máquina deles não tem placa de som. */
	private static Consumer<Batida> ouvinte = b -> {};

	private Bandinha() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(Bandinha::tique);
		AoSair.registrar(() -> regente = null);
	}

	/** O estado da Rinha que acabou de chegar do servidor. */
	public static void ouvir(JsonObject estado) {
		if (estado.get("aberta").getAsBoolean()) {
			final JsonObject meu = estado.getAsJsonObject("meu");
			ouvir(estado.getAsJsonObject("torcida").get("valor").getAsInt(),
					porUmFio(meu.get("hp").getAsDouble(), meu.get("hpMax").getAsDouble()));
		} else
			fechar(estado.has("fim") ? estado.get("fim").getAsString() : "");
	}

	public static boolean porUmFio(double vigor, double maximo) {
		return vigor > 0 && vigor <= maximo * Torcida.FRACAO_BRAVURA;
	}

	/** A torcida está assim. A primeira notícia de uma Rinha escolhe o toque dela. */
	public static void ouvir(int torcida, boolean porUmFio) {
		if (regente == null || fechando) {
			final List<Repertorio.Musica> m = Repertorio.musicas().stream().filter(x -> x != ultima).toList();
			ultima = m.get((int) (Math.random() * m.size()));
			regente = new Regente(ultima);
			fechando = false;
		}
		regente.ouvir(torcida, porUmFio);
	}

	private static boolean fechando;

	/** A Rinha acabou deste jeito (nome de EventosRinha.Fim). */
	public static void fechar(String fim) {
		if (regente == null)
			return;
		fechando = true;
		regente.fechar(switch (fim) {
			case "VITORIA", "CAPTURA" -> Regente.Fecho.VITORIA;
			case "DERROTA" -> Regente.Fecho.DERROTA;
			default -> Regente.Fecho.SECO;
		});
	}

	/** A pessoa pulou a festa: o fecho não toca até o fim. Se outra Rinha já começou, é dela que a bandinha cuida. */
	public static void calar() {
		if (fechando)
			regente = null;
	}

	/** Há Rinha com bandinha agora? A música do Minecraft se cala. */
	public static boolean naRinha() {
		return regente != null;
	}

	/** A luta ainda corre? Na festa do fim a bandinha toca, mas a luta já acabou. */
	public static boolean lutando() {
		return regente != null && !fechando;
	}

	/** O que ela está tocando (null fora da Rinha). */
	public static Regente regente() {
		return regente;
	}

	public static void escutar(Consumer<Batida> quem) {
		ouvinte = quem;
	}

	private static void tique(Minecraft mc) {
		if (regente == null || mc.isPaused())
			return;
		final long agora = System.nanoTime();
		final boolean engasgo = agora - tiqueAnterior < ENGASGO_NS;
		tiqueAnterior = agora;
		if (!engasgo)
			jaTocouNoEngasgo = false;
		final List<Batida> soam = regente.tique();
		// o compasso segue o relógio: num engasgo, as batidas atrasadas não saem todas juntas
		if (!soam.isEmpty() && !jaTocouNoEngasgo) {
			jaTocouNoEngasgo = true;
			soam.forEach(b -> tocar(mc, b));
		}
		if (regente.acabou())
			regente = null;
	}

	private static void tocar(Minecraft mc, Batida b) {
		mc.getSoundManager().play(new SimpleSoundInstance(GaletocraftMod.id(b.som()), SoundSource.RECORDS, b.volume(), b.tom(),
				SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, b.lado(), 0, -1, true));
		ouvinte.accept(b);
	}
}
