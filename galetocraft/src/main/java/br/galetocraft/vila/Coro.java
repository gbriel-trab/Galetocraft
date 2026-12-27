package br.galetocraft.vila;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.casa.Moradores;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.EventosRinha;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Os galetos das vilas que vão cantar daqui a pouco, um depois do outro. Quem vence uma Rinha no largo é festejado assim. */
final class Coro {
	/** Até onde a vitória é vista do largo. */
	private static final double LARGO = 24, FESTA = 40;

	private static final Map<GaloEntity, Long> VAO = new HashMap<>();

	private Coro() {}

	static void registrar() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> VAO.clear());
		ServerTickEvents.END_WORLD_TICK.register(mundo -> {
			if (!VAO.isEmpty())
				VAO.entrySet().removeIf(e -> cantou(mundo, e.getKey(), e.getValue()));
		});
		EventosRinha.TERMINOU.register(r -> {
			if (r.venceu())
				festejar(r.jogador().level(), r.jogador().position());
		});
	}

	private static boolean cantou(ServerLevel mundo, GaloEntity g, long quando) {
		if (g.isRemoved())
			return true;
		if (g.level() != mundo || mundo.getGameTime() < quando)
			return false;
		if (!g.isDormindo())
			g.cantar();
		return true;
	}

	/** Este galeto canta daqui a este tanto de ticks. */
	static void canta(GaloEntity g, int daqui) {
		VAO.put(g, g.level().getGameTime() + daqui);
	}

	/** Alguém venceu uma Rinha aqui. Se é no largo de uma vila, os galetos dela cantam e quem estava olhando acena. */
	static void festejar(ServerLevel mundo, Vec3 onde) {
		final Vila vila = Povo.casas(mundo).filter(c -> c.ehAPraca() && c.vila() != null && Vec3.atCenterOf(c.getBlockPos()).closerThan(onde, LARGO)).map(LugarMemoria::vila).findFirst().orElse(null);
		if (vila == null)
			return;
		final RandomSource sorte = mundo.getRandom();
		Moradores.poleiros(mundo).filter(p -> p.daVila() && p.vila() != null && p.vila().praca().equals(vila.praca())).flatMap(p -> p.corpos().stream()).filter(g -> g.position().closerThan(onde, FESTA)).forEach(g -> canta(g, 20 + sorte.nextInt(80)));
		for (PovoEntity p : Povo.acordados(mundo))
			if (p.rotina != null && p.position().closerThan(onde, FESTA)) {
				p.rotina.acenar(60 + sorte.nextInt(40));
				if (p.rotina.compadre != null && p.rotina.compadre.corpo() != null)
					canta(p.rotina.compadre.corpo(), 20 + sorte.nextInt(80));
			}
	}
}
