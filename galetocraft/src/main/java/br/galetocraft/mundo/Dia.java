package br.galetocraft.mundo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;

/**
 * Que dia é hoje, para o que acontece "uma vez por dia". O calendário do Minecraft não serve sozinho: com o relógio parado ele
 * nunca vira, e quem usa {@code /time set day} para pular a noite volta sempre ao mesmo dia. Aqui o dia vira quando o calendário
 * muda (dormir também conta) ou quando passa um dia inteiro de jogo, e o número nunca se repete.
 */
public final class Dia {
	private static final long TICKS = 24000;

	/** O número de hoje, em que dia o calendário estava e em que tick do jogo o dia virou. */
	record Conta(long hoje, long calendario, long virou) {
		static final Codec<Conta> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("hoje").forGetter(Conta::hoje),
				Codec.LONG.fieldOf("calendario").forGetter(Conta::calendario),
				Codec.LONG.fieldOf("virou").forGetter(Conta::virou)).apply(i, Conta::new));

		/** A conta neste momento: esta mesma, ou a do dia seguinte. */
		Conta em(long calendarioAgora, long tick) {
			return calendarioAgora == calendario && tick - virou < TICKS ? this : new Conta(hoje + 1, calendarioAgora, tick);
		}
	}

	/** No mundo principal. */
	private static final AttachmentType<Conta> CONTA = AttachmentRegistry.create(GaletocraftMod.id("dia"), b -> b.persistent(Conta.CODEC));

	private Dia() {}

	/** Antes de o mundo abrir, ou o Fabric joga fora a {@link #CONTA} salva. A conta anda mesmo se ninguém perguntar: há quem espere dois dias. */
	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 100 == 0)
				hoje(s.overworld());
		});
	}

	/** O número de hoje. Só serve para comparar com outro que ele deu: igual = ainda é o mesmo dia. */
	public static long hoje(ServerLevel mundo) {
		final ServerLevel principal = mundo.getServer().overworld();
		final long calendario = Math.floorDiv(principal.getDayTime(), TICKS), tick = principal.getGameTime();
		final Conta antes = principal.getAttached(CONTA);
		final Conta agora = antes == null ? new Conta(1, calendario, tick) : antes.em(calendario, tick);
		if (agora != antes)
			principal.setAttached(CONTA, agora);
		return agora.hoje();
	}
}
