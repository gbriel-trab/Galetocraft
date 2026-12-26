package br.galetocraft.entidade;

import java.util.Map;

import br.galetocraft.registro.ModSons;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Cada galo, sua voz (ideia 10): o mesmo cacarejo num tom por espécie. Pequeno canta fino, grandalhão canta grosso.
 * <p>
 * A tabela segue o tamanho e o jeito de cada um. Duas espécies da mesma ala (principal ou secundária) ficam a pelo menos 9%
 * uma da outra: como cada canto varia até 4% para lá e para cá, nem assim elas se confundem (VozesTest confere).
 */
public final class Vozes {
	private static final Map<String, Float> TONS = Map.ofEntries(
			// gigantes: vêm do fundo do peito
			Map.entry("quetzalcoco", 0.52f), Map.entry("frankoco", 0.56f), Map.entry("cocorak", 0.63f), Map.entry("cabacoco", 0.68f),
			Map.entry("cocorrego", 0.73f), Map.entry("wukoco", 0.77f),
			// pesados e mandões
			Map.entry("carangoco", 0.81f), Map.entry("cocorvolt", 0.85f), Map.entry("castoroco", 0.89f), Map.entry("renacoco", 0.93f),
			// de terreiro
			Map.entry("taturico", 0.98f), Map.entry("pirococo", 1.03f), Map.entry("salambrasa", 1.08f), Map.entry("esporoco", 1.13f),
			Map.entry("mariposoco", 1.19f), Map.entry("cocorion", 1.22f), Map.entry("espinhoco", 1.25f), Map.entry("sirenoco", 1.31f),
			// miúdos e espevitados
			Map.entry("quartzalo", 1.38f), Map.entry("axococo", 1.45f), Map.entry("faiscoco", 1.51f), Map.entry("libeloco", 1.59f),
			Map.entry("vagalo", 1.74f), Map.entry("morcegalo", 1.90f));

	/** Até onde se ouve um canto à toa, em blocos. */
	static final double ALCANCE = 16;
	/** Volume de quem chega cantando: passa de 1, então se ouve a 40 blocos (e de perto não fica mais alto). */
	static final float AO_LONGE = 2.5f;

	/** As alturas em que existem a nota e a desafinada do concurso de canto, da mais grossa à mais fina: as mesmas de ferramentas/sons/concurso.py. */
	private static final double[] ALTURAS = { 0.64, 1, 1.5, 2.25 };

	private Vozes() {}

	/** O tom da espécie: 1 é o da galinha comum; menos é grosso, mais é fino (o jogo aceita de 0,5 a 2). */
	public static float tom(String especie) {
		return TONS.getOrDefault(especie, 1f);
	}

	/**
	 * Quantos ticks um galeto espera, no mínimo, entre dois cantos à toa, com tantos por perto (contando ele). Sozinho, uns 8
	 * segundos; com dez, um minuto. O terreiro todo dá mais ou menos um canto a cada 7 segundos, cheio ou vazio: no intervalo
	 * da galinha comum, dez galetos dariam quase dois por segundo.
	 */
	static int intervalo(int galetosPorPerto) {
		return 120 * Math.clamp(galetosPorPerto, 1, 12);
	}

	/** O galeto canta agora, na voz dele. */
	public static void cantar(GaloEntity galeto) {
		if (galeto != null && galeto.level() instanceof ServerLevel mundo)
			cantar(mundo, galeto, galeto.especie(), 1);
	}

	/** O galeto canta para ser ouvido de longe: é como chegam as visitas do amanhecer e do anoitecer. */
	public static void cantarAoLonge(GaloEntity galeto) {
		if (galeto != null && galeto.level() instanceof ServerLevel mundo)
			cantar(mundo, galeto, galeto.especie(), AO_LONGE);
	}

	/**
	 * O canto da manhã ({@code spawn.FilaDeCantos}): só este jogador ouve, do lado em que o galeto está e na altura pedida.
	 *
	 * @param altura de 0 a 1, já com a distância descontada
	 * @param sorte  a mesma para todos os que ouvem este canto: o cacarejo é um só
	 */
	public static void cantarPara(ServerPlayer ouvinte, GaloEntity galeto, double altura, long sorte) {
		ouvinte.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSons.VOZ), SoundSource.NEUTRAL, galeto.getX(), galeto.getY(),
				galeto.getZ(), volume(galeto.distanceTo(ouvinte), altura), tom(galeto.especie()), sorte));
	}

	/** Que volume dar a um som para ele chegar nesta altura a quem está a esta distância: o jogo o baixa aos poucos até zero em 16 blocos × volume. */
	static float volume(double distancia, double altura) {
		final double v = distancia / (ALCANCE * (1 - altura));
		return (float) (v > 1 ? v : altura / (1 - distancia / ALCANCE));
	}

	/** Ele segura uma nota comprida, tantas vezes mais aguda que a voz dele. */
	public static void nota(GaloEntity galeto, double sobe) {
		naAltura(galeto, ModSons.NOTAS, tom(galeto.especie()) * sobe);
	}

	/** A nota racha no meio. */
	public static void desafinar(GaloEntity galeto) {
		naAltura(galeto, ModSons.DESAFINADAS, tom(galeto.especie()));
	}

	/** Mudar o tom de um som muda também a duração dele: por isso cada um existe em várias alturas, e toca o mais perto da que se quer. */
	private static void naAltura(GaloEntity galeto, SoundEvent[] sons, double altura) {
		galeto.level().playSound(null, galeto.getX(), galeto.getEyeY(), galeto.getZ(), sons[maisPerto(altura)], SoundSource.NEUTRAL, 1.4f, (float) tomDoSom(altura));
	}

	private static int maisPerto(double altura) {
		int melhor = 0;
		for (int i = 1; i < ALTURAS.length; i++)
			if (Math.abs(Math.log(altura / ALTURAS[i])) < Math.abs(Math.log(altura / ALTURAS[melhor])))
				melhor = i;
		return melhor;
	}

	/** Em que tom o som mais perto desta altura toca: 1 é como ele foi feito. */
	static double tomDoSom(double altura) {
		return altura / ALTURAS[maisPerto(altura)];
	}

	/** Um canto na voz desta espécie, vindo de alguém. Volume acima de 1 não fica mais alto, só vai mais longe (16 blocos × volume). */
	public static void cantar(ServerLevel mundo, Entity deOnde, String especie, float volume) {
		mundo.playSound(null, deOnde.getX(), deOnde.getY(), deOnde.getZ(), ModSons.VOZ, SoundSource.NEUTRAL, volume, tom(especie));
	}
}
