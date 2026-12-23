package br.galetocraft.client.mundo;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import br.galetocraft.mundo.PenaDourada;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Penas douradas que mostram um lugar sem texto nem seta: por alguns segundos, uma de cada vez, elas nascem na frente do
 * jogador, fora do meio da vista, e vão embora na direção certa. Qualquer parte do cliente pode usar: {@link #apontar}.
 */
public final class PenasDouradas {
	/** Quanto dura um aviso (5 segundos) e de quantos em quantos ticks sai uma pena. */
	public static final int DURACAO = 100, INTERVALO = 5;
	/** Velocidade da pena, em blocos por tick, e a distância da vista em que ela nasce. */
	private static final double VOO = 0.24, NA_FRENTE = 2.4;
	/** Do meio da vista para o lado, no mínimo e no máximo: a pena nunca tapa a mira. */
	private static final double LADO_MIN = 0.8, LADO_MAX = 1.7;

	private record Aviso(ClientLevel mundo, Vec3 alvo, long acaba) {}

	private static final List<Aviso> AVISOS = new ArrayList<>();
	/** De que lado da vista saiu a última pena: elas se alternam. */
	private static boolean direita;

	private PenasDouradas() {}

	public static void registrar() {
		ParticleFactoryRegistry.getInstance().register(PenaDourada.TIPO, PenaDouradaParticle.Fabrica::new);
		ClientTickEvents.END_CLIENT_TICK.register(PenasDouradas::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> AVISOS.clear());
	}

	/** Por 5 segundos, penas douradas voam de perto do jogador para este lugar. */
	public static void apontar(Vec3 alvo) {
		final ClientLevel mundo = Minecraft.getInstance().level;
		if (mundo != null)
			AVISOS.add(new Aviso(mundo, alvo, mundo.getGameTime() + DURACAO));
	}

	private static void tick(Minecraft mc) {
		if (AVISOS.isEmpty() || mc.isPaused())
			return;
		final LocalPlayer eu = mc.player;
		for (Iterator<Aviso> i = AVISOS.iterator(); i.hasNext();) {
			final Aviso a = i.next();
			if (eu == null || a.mundo() != mc.level || a.mundo().getGameTime() >= a.acaba()) {
				i.remove();
				continue;
			}
			if ((a.acaba() - a.mundo().getGameTime()) % INTERVALO == 0)
				soltar(mc, eu, a.alvo());
		}
	}

	private static void soltar(Minecraft mc, LocalPlayer eu, Vec3 alvo) {
		final RandomSource sorte = eu.getRandom();
		direita = !direita;
		final Vec3 olho = eu.getEyePosition(), frente = eu.getViewVector(1);
		final Vec3 lado = Vec3.directionFromRotation(0, eu.getYRot() + (direita ? 90 : -90));
		final double desvio = LADO_MIN + sorte.nextDouble() * (LADO_MAX - LADO_MIN);
		final Vec3 de = olho.add(frente.scale(NA_FRENTE)).add(lado.scale(desvio)).add(0, sorte.nextDouble() * 0.9 - 0.55, 0);
		final Vec3 falta = alvo.subtract(de);
		if (falta.lengthSqr() < 4)
			return;
		final Vec3 rumo = falta.normalize().scale(VOO + sorte.nextDouble() * 0.08);
		mc.particleEngine.createParticle(PenaDourada.TIPO, de.x, de.y, de.z, rumo.x, rumo.y, rumo.z);
	}
}
