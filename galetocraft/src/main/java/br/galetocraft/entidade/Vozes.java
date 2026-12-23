package br.galetocraft.entidade;

import java.util.Map;

import br.galetocraft.registro.ModSons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Cada galo, sua voz (ideia 10): o mesmo cacarejo num tom por espécie. Pequeno canta fino, grandalhão canta grosso. */
public final class Vozes {
	private static final Map<String, Float> TONS = Map.ofEntries(
			Map.entry("pirococo", 1.05f), Map.entry("cocorrego", 0.72f), Map.entry("esporoco", 1.12f), Map.entry("cocorak", 0.60f),
			Map.entry("cocorion", 1.18f), Map.entry("cocorvolt", 0.88f), Map.entry("taturico", 0.98f), Map.entry("axococo", 1.45f),
			Map.entry("vagalo", 1.55f), Map.entry("morcegalo", 1.70f), Map.entry("espinhoco", 1.24f), Map.entry("salambrasa", 1.30f),
			Map.entry("quartzalo", 1.38f), Map.entry("carangoco", 0.92f), Map.entry("faiscoco", 1.50f), Map.entry("libeloco", 1.62f),
			Map.entry("castoroco", 1.02f), Map.entry("mariposoco", 1.34f), Map.entry("renacoco", 1.08f), Map.entry("frankoco", 0.55f),
			Map.entry("cabacoco", 0.68f), Map.entry("sirenoco", 1.42f), Map.entry("quetzalcoco", 0.64f), Map.entry("wukoco", 0.82f));

	private Vozes() {}

	/** O tom da espécie: 1 é o da galinha comum; menos é grosso, mais é fino (o jogo aceita de 0,5 a 2). */
	public static float tom(String especie) {
		return TONS.getOrDefault(especie, 1f);
	}

	/** O galeto canta agora, na voz dele. */
	public static void cantar(GaloEntity galeto) {
		if (galeto != null && galeto.level() instanceof ServerLevel mundo)
			cantar(mundo, galeto, galeto.especie(), 1);
	}

	/** Um canto na voz desta espécie, vindo de alguém. */
	public static void cantar(ServerLevel mundo, Entity deOnde, String especie, float volume) {
		mundo.playSound(null, deOnde.getX(), deOnde.getY(), deOnde.getZ(), ModSons.VOZ, SoundSource.NEUTRAL, volume, tom(especie));
	}
}
