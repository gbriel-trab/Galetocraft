package br.galetocraft.ninho;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.registro.ModSons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * O ovo responde: no último minuto do choco ele pia, cada vez mais vezes, e a mãe, se está ao lado, chama de volta. Só com "pio" em
 * ninho.json: sem um som escolhido, o ovo fica quieto e nada disto é registrado.
 */
final class Pio {
	/** O último minuto; o intervalo mais curto e o mais comprido entre dois pios; e quanto a mãe demora a responder. Tudo em ticks. */
	static final int COMECA = 1200, JUNTO = 20, ESPACADO = 200, RESPONDE = 16;
	private static final int CONFERE = 4;

	/** Quando cada ovo pia de novo, e quando a mãe dele responde. */
	private static final Map<UUID, Long> PIA = new HashMap<>(), CHAMA = new HashMap<>();
	private static SoundEvent som;

	private Pio() {}

	static void registrar() {
		if (!NinhoRegras.N.pio())
			return;
		som = ModSons.registrar("ninho.pio");
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % CONFERE == 0)
				ouvir(s);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			PIA.clear();
			CHAMA.clear();
		});
	}

	/** De um pio até o próximo, com tanto por chocar: começa espaçado e vai se juntando. 0 = ainda não pia, ou já está pronto. */
	static int intervalo(long restam) {
		return restam <= 0 || restam > COMECA ? 0 : Math.clamp(restam / 6, JUNTO, ESPACADO);
	}

	private static void ouvir(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers())
			for (Ovo o : Ninhada.de(p)) {
				final GlobalPos onde = o.onde().orElse(null);
				final ServerLevel mundo = onde == null ? null : s.getLevel(onde.dimension());
				final long agora = mundo == null ? 0 : Ninhada.agora(mundo);
				final int daqui = mundo == null || !mundo.hasChunkAt(onde.pos()) ? 0 : intervalo(o.restam(agora));
				if (daqui == 0) {
					PIA.remove(o.id());
					CHAMA.remove(o.id());
					continue;
				}
				if (agora >= PIA.getOrDefault(o.id(), 0L)) {
					PIA.put(o.id(), agora + daqui);
					CHAMA.put(o.id(), agora + RESPONDE);
					mundo.playSound(null, onde.pos(), som, SoundSource.NEUTRAL, 0.7f, 0.95f + mundo.getRandom().nextFloat() * 0.1f);
				}
				final GaloEntity mae = Choca.mae(o.id());
				if (agora >= CHAMA.getOrDefault(o.id(), Long.MAX_VALUE)) {
					CHAMA.remove(o.id());
					if (mae != null && !mae.isRemoved())
						mundo.playSound(null, mae.blockPosition(), Vozes.som(mae.especie(), Vozes.Som.CHAMADO), SoundSource.NEUTRAL, 0.5f, Vozes.tom(mae.especie(), Vozes.Som.CHAMADO));
				}
			}
	}
}
