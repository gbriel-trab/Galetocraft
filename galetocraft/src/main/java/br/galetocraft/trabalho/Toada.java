package br.galetocraft.trabalho;

import br.galetocraft.trabalho.base.BaseRegras;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * A toada do trabalho, como nas cantigas de mutirão: todos batem no mesmo compasso, metade num tempo e metade no contratempo, e quanto mais
 * gente trabalha junto mais depressa ela enche. Cheia, a batida seguinte é uma Pancada de Mestre. Aqui estão só as contas e a melodia; quem
 * está em que ponto é com a {@link Labuta} de cada corpo.
 */
public final class Toada {
	/** De uma batida a outra (ticks): o compasso do mundo inteiro. */
	public static final int COMPASSO = Bicada.ENTRE;
	/** A melodia, em passos da escala de cinco notas (-1 = pausa). Depois de uma volta cantada vem uma volta calada. */
	private static final int[] MELODIA = { 0, 2, 4, 2, 5, 4, 2, -1, 0, 2, 4, 5, 7, 5, 4, -1 };
	private static final int[] PENTATONICA = { 0, 2, 4, 7, 9, 12, 14, 16 };

	private Toada() {}

	/** Os pares batem no tempo, os ímpares no contratempo: um começa o gesto quando o outro acerta. */
	public static boolean vez(long agora, int quem) {
		return Math.floorMod(agora + ((quem & 1) == 1 ? COMPASSO / 2 : 0), COMPASSO) == 0;
	}

	/**
	 * Quanto esta batida enche a toada.
	 *
	 * @param junto  há outro galeto trabalhando por perto
	 * @param pessoa há alguém batendo ali, com a ferramenta na mão
	 * @param amigo  um dos que estão perto é um Amigão
	 */
	public static int enche(Jeito jeito, boolean junto, boolean pessoa, boolean amigo) {
		return (1 + (junto ? 1 : 0) + (pessoa ? 2 : 0) + (amigo ? 1 : 0)) * (jeito == Jeito.CANTADOR ? 2 : 1);
	}

	/** Quantas vale uma toada cheia. */
	public static int cheia() {
		return BaseRegras.oficio().toada();
	}

	/** Quantos blocos a Pancada de Mestre emenda. */
	public static int emenda() {
		return BaseRegras.oficio().emenda();
	}

	public static int emenda(Jeito jeito) {
		return emenda() + (jeito == Jeito.CAPRICHOSO ? 1 : 0);
	}

	/** Quanto o Ligeiro é mais rápido, em porcento. */
	static int ligeiro() {
		return BaseRegras.oficio().ligeiro();
	}

	/** De quantos em quantos serviços o Curioso acha uma coisinha. */
	public static int acha() {
		return BaseRegras.oficio().acha();
	}

	/** O tom da nota deste tempo (0 = agora é pausa). */
	public static float nota(long agora) {
		final int passo = (int) Math.floorMod(agora / COMPASSO, 2L * MELODIA.length);
		return passo >= MELODIA.length || MELODIA[passo] < 0 ? 0 : (float) Math.pow(2, (PENTATONICA[MELODIA[passo]] - 7) / 12.0);
	}

	/** O instrumento de cada ofício, todos do próprio Minecraft. */
	public static Holder<SoundEvent> instrumento(Talento t) {
		return switch (t) {
			case OBRA -> SoundEvents.NOTE_BLOCK_XYLOPHONE;
			case LENHA -> SoundEvents.NOTE_BLOCK_BASS;
			case MINA -> SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE;
			case PLANTIO -> SoundEvents.NOTE_BLOCK_FLUTE;
			case REGA -> SoundEvents.NOTE_BLOCK_HARP;
			case FOGO -> SoundEvents.NOTE_BLOCK_GUITAR;
			case ENERGIA -> SoundEvents.NOTE_BLOCK_PLING;
			case CARGA -> SoundEvents.NOTE_BLOCK_COW_BELL;
			case PESCA -> SoundEvents.NOTE_BLOCK_BANJO;
			case CUIDADO -> SoundEvents.NOTE_BLOCK_BELL;
		};
	}
}
