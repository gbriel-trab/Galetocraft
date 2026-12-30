package br.galetocraft.mato.vida;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Um galeto do mato canta, e o vizinho responde de onde está: às vezes um terceiro também. É assim que se descobre, só de ouvir, que há
 * outro atrás daquele morro.
 */
public final class Conversa {
	/** Um em cada tantos chamados à toa vira conversa; de quão longe se responde; e o silêncio entre uma conversa e outra no mesmo lugar. */
	private static final int CHANCE = 3, SILENCIO = 500;
	private static final double OUVE = 40, LONGE = 64;
	/** Quantos ticks o outro leva para responder: o canto do primeiro já acabou. */
	private static final int ESPERA = 34, ESPERA_MAIS = 26;

	private record Fala(GaloEntity quem, GaloEntity aQuem, long em, int faltam) {}

	private static final List<Fala> FALAS = new ArrayList<>();
	private static final Map<ServerLevel, List<Map.Entry<Vec3, Long>>> CALADOS = new WeakHashMap<>();
	private static int quantas;

	private Conversa() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (FALAS.isEmpty())
				return;
			for (Fala f : List.copyOf(FALAS)) {
				if (!(f.quem().level() instanceof ServerLevel mundo) || !Turma.livre(f.quem()) || f.quem().brincadeira != null)
					FALAS.remove(f);
				else if (mundo.getGameTime() >= f.em()) {
					FALAS.remove(f);
					cantar(mundo, f.quem(), f.aQuem());
					if (f.faltam() > 0)
						responder(mundo, f.quem(), f.aQuem(), f.faltam() - 1);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FALAS.clear();
			CALADOS.clear();
		});
	}

	/** Este ia soltar um chamado à toa. Devolve se, em vez disso, puxou conversa. */
	public static boolean chamou(GaloEntity g) {
		return g.getRandom().nextInt(CHANCE) == 0 && puxar(g);
	}

	/** Ele canta de verdade, e quem está por perto responde. Devolve se alguém vai responder. */
	public static boolean puxar(GaloEntity g) {
		if (!(g.level() instanceof ServerLevel mundo) || !Turma.livre(g) || g.brincadeira != null || !g.getNavigation().isDone() || !mundo.canSeeSky(g.blockPosition().above()))
			return false;
		final long agora = mundo.getGameTime();
		final List<Map.Entry<Vec3, Long>> calados = CALADOS.computeIfAbsent(mundo, k -> new ArrayList<>());
		calados.removeIf(c -> c.getValue() <= agora);
		if (calados.stream().anyMatch(c -> c.getKey().distanceTo(g.position()) < LONGE) || !responder(mundo, g, null, g.getRandom().nextInt(3) == 0 ? 1 : 0))
			return false;
		calados.add(Map.entry(g.position(), agora + SILENCIO));
		cantar(mundo, g, null);
		quantas++;
		return true;
	}

	private static void cantar(ServerLevel mundo, GaloEntity g, GaloEntity aQuem) {
		g.getNavigation().stop();
		if (aQuem != null)
			g.getLookControl().setLookAt(aQuem, 30, 30);
		g.calar(g.getAmbientSoundInterval());
		g.cantar();
	}

	/** Escolhe quem responde a este: um dos vizinhos, menos quem já cantou agora. */
	private static boolean responder(ServerLevel mundo, GaloEntity a, GaloEntity menos, int faltam) {
		final List<GaloEntity> l = mundo.getEntitiesOfClass(GaloEntity.class, a.getBoundingBox().inflate(OUVE, 12, OUVE),
				o -> o != a && o != menos && Turma.livre(o) && o.brincadeira == null && !o.dadosEspecie().primeiraForma() && o.distanceTo(a) > 6);
		if (l.isEmpty())
			return false;
		final RandomSource sorte = mundo.getRandom();
		FALAS.add(new Fala(l.get(sorte.nextInt(l.size())), a, mundo.getGameTime() + ESPERA + sorte.nextInt(ESPERA_MAIS), faltam));
		return true;
	}

	/** Só para as provas: quantas conversas já houve. */
	public static int testeQuantas() {
		return quantas;
	}

	/** Só para as provas: o que impede este de cantar agora. */
	public static String testePorque(GaloEntity g) {
		return "livre " + Turma.livre(g) + ", papel " + g.papel() + ", brinca " + (g.brincadeira != null) + ", parado " + g.getNavigation().isDone() + ", céu " + g.level().canSeeSky(g.blockPosition().above())
				+ ", chegou " + g.chegou() + ", dorme " + g.isDormindo() + ", bravo " + g.bravo() + ", chão " + g.onGround()
				+ ", calados " + CALADOS.getOrDefault(g.level(), List.of()).stream().map(c -> (int) c.getKey().distanceTo(g.position()) + "@" + (c.getValue() - g.level().getGameTime())).toList()
				+ ", vizinhos " + g.level().getEntitiesOfClass(GaloEntity.class, g.getBoundingBox().inflate(OUVE, 12, OUVE), o -> o != g && Turma.livre(o) && o.brincadeira == null).stream().map(o -> o.especie() + "@" + (int) o.distanceTo(g)).toList();
	}

	/** Só para as provas: ninguém falou há pouco. */
	public static void testeSemSilencio() {
		CALADOS.clear();
	}
}
