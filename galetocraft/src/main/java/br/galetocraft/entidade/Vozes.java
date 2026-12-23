package br.galetocraft.entidade;

import java.util.Map;

import br.galetocraft.registro.ModSons;
import net.minecraft.server.level.ServerLevel;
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

	/** Um canto na voz desta espécie, vindo de alguém. Volume acima de 1 não fica mais alto, só vai mais longe (16 blocos × volume). */
	public static void cantar(ServerLevel mundo, Entity deOnde, String especie, float volume) {
		mundo.playSound(null, deOnde.getX(), deOnde.getY(), deOnde.getZ(), ModSons.VOZ, SoundSource.NEUTRAL, volume, tom(especie));
	}
}
