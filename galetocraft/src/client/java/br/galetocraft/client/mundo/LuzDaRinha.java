package br.galetocraft.client.mundo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.client.AoSair;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os lampiões dos dois estandartes clareiam a Rinha: de noite, na trovoada ou dentro de uma caverna, dá para ver os galetos e a
 * arena. A luz só existe no jogo de quem vê ({@link Claridade}) e dura enquanto a arena estiver montada.
 */
public final class LuzDaRinha {
	/** De quantos em quantos tiques olha. */
	private static final int CONFERE = 5;
	/** Até esta claridade (de 0 a 15) o lugar é escuro: a noite aberta dá 4, a caverna 0 e o dia nublado 12. */
	private static final int ESCURO = 9;
	/** A força da luz e a quantos blocos do chão ela fica, em cima de cada galeto. */
	private static final int FORCA = 14, ALTURA = 3;
	/** Mais longe do que isto, em blocos, ninguém acende. */
	private static final double LONGE = 64;
	/** Os dois lados da mesma arena ficam mais perto do que isto: ou acendem os dois, ou nenhum. */
	private static final double MESMA_ARENA = 16;
	/** Depois do último golpe a arena ainda fica um pouco; passado este tempo, em tiques, a luz se apaga de qualquer jeito. */
	private static final int SOBRA = 600;

	private static final class Acesa {
		final Claridade luz = new Claridade();
		Vec3 onde = Vec3.ZERO;
		long naLuta;
	}

	/** Por galeto (o número dele no mundo). */
	private static final Map<Integer, Acesa> ACESAS = new HashMap<>();
	private static @Nullable ClientLevel mundo;
	private static int tiques;

	private LuzDaRinha() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(LuzDaRinha::tique);
		AoSair.registrar(() -> {
			ACESAS.clear();
			mundo = null;
		});
	}

	private static void tique(Minecraft mc) {
		final ClientLevel m = mc.level;
		if (m != mundo) {
			ACESAS.clear();
			mundo = m;
		}
		if (m == null || mc.player == null || mc.isPaused() || ++tiques % CONFERE != 0)
			return;
		final long hora = m.getGameTime();
		for (Entity e : m.entitiesForRendering())
			if (e instanceof GaloEntity g && g.emRinha() && g.closerThan(mc.player, LONGE) && (ACESAS.containsKey(g.getId()) || escuro(m, g))) {
				final Acesa a = ACESAS.computeIfAbsent(g.getId(), x -> new Acesa());
				a.onde = g.position();
				a.naLuta = hora;
			}
		ACESAS.values().removeIf(a -> {
			final long parado = hora - a.naLuta;
			final boolean fica = parado <= CONFERE || parado < SOBRA && arena(m, a.onde);
			final Map<BlockPos, Integer> quero = new HashMap<>();
			if (fica)
				a.luz.pedir(quero, m, a.onde.add(0, ALTURA, 0), FORCA, Direction.DOWN);
			a.luz.acender(m, quero);
			return !fica;
		});
	}

	/** Quem já está do lado de um aceso acende também: a luz do primeiro não deixa o segundo no escuro. */
	private static boolean escuro(ClientLevel m, GaloEntity g) {
		return m.getMaxLocalRawBrightness(g.blockPosition().above()) <= ESCURO || ACESAS.values().stream().anyMatch(a -> a.onde.closerThan(g.position(), MESMA_ARENA));
	}

	/** O chão, a cerca e os estandartes da arena são peças de enfeite: enquanto houver alguma ali, ela está montada. */
	private static boolean arena(ClientLevel m, Vec3 onde) {
		return !m.getEntitiesOfClass(Display.BlockDisplay.class, AABB.ofSize(onde, 6, 4, 6)).isEmpty();
	}

	/** Só para o teste automático: onde o cliente pôs luz agora. */
	public static List<BlockPos> testeLuzes() {
		return ACESAS.values().stream().flatMap(a -> a.luz.acesas().stream()).toList();
	}
}
