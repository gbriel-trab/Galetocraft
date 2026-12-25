package br.galetocraft.client.trabalho;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import br.galetocraft.casa.Colo;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.mundo.Claridade;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.companheiro.Medidas;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Quem é de Fogo ou de Energia clareia o escuro em volta de si quando anda com alguém. A luz só existe no jogo de quem vê ({@link Claridade}). */
final class LuzDoGaleto {
	/** De quantos em quantos tiques olha; com quanta claridade do céu (0 a 15) ainda é escuro; e de que distância alguém vê, em blocos. */
	private static final int CONFERE = 5, ESCURO = 7;
	private static final double LONGE = 48;
	/** A luz só muda de lugar quando ele anda isto: cada mudança redesenha o pedaço de mundo em volta. */
	private static final double PASSO = 1.5;

	private static final Claridade LUZ = new Claridade();
	/** Onde está a luz de cada um, pelo número dele no mundo. */
	private static final Map<Integer, Vec3> ONDE = new HashMap<>();
	private static @Nullable ClientLevel mundo;
	private static int tiques;

	private LuzDoGaleto() {}

	static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(LuzDoGaleto::tique);
		AoSair.registrar(() -> mundo = null);
	}

	/** Onde há luz de companheiro agora. Para as cenas de teste. */
	static Set<BlockPos> acesas() {
		return LUZ.acesas();
	}

	private static void tique(Minecraft mc) {
		final ClientLevel m = mc.level;
		if (m != mundo) {
			LUZ.acesas().clear();
			ONDE.clear();
			mundo = m;
		}
		if (m == null || mc.player == null || mc.isPaused() || ++tiques % CONFERE != 0)
			return;
		final Map<BlockPos, Integer> quero = new HashMap<>();
		final Set<Integer> vistos = new HashSet<>();
		for (Entity e : m.entitiesForRendering()) {
			final int forca = forca(e);
			if (forca == 0 || !e.closerThan(mc.player, LONGE) || m.getBrightness(LightLayer.SKY, e.blockPosition()) - m.getSkyDarken() > ESCURO)
				continue;
			vistos.add(e.getId());
			final Vec3 aqui = e.position().add(0, Math.min(1.2, e.getBbHeight() * 0.6), 0);
			final Vec3 onde = ONDE.merge(e.getId(), aqui, (antes, novo) -> antes.closerThan(novo, PASSO) ? antes : novo);
			LUZ.pedir(quero, m, onde, forca, Direction.UP);
		}
		ONDE.keySet().retainAll(vistos);
		if (!quero.isEmpty() || !LUZ.acesas().isEmpty())
			LUZ.acender(m, quero);
	}

	/** A força da luz desta criatura, ou da que esta pessoa leva no braço (0 = não clareia). */
	private static int forca(Entity e) {
		final String especie = e instanceof GaloEntity g && (g.ajudante() || g.papel() == Papel.MONTARIA) ? g.especie() : e instanceof Player p && Colo.de(p) != null ? Colo.de(p).especie() : "";
		final int fogo = Talentos.nivel(especie, Talento.FOGO), energia = Talentos.nivel(especie, Talento.ENERGIA);
		return Math.max(fogo == 0 ? 0 : Medidas.de("fogo", fogo), energia == 0 ? 0 : Medidas.de("energia", energia));
	}
}
