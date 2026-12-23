package br.galetocraft.casa;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A última vez que o dono esteve perto do poleiro dele, no relógio do mundo e no de verdade. Fica salva no jogador.
 *
 * @param hora      o relógio do mundo (dia × 24000 + hora): anda com a cama e com o /time, e pode voltar atrás
 * @param vividos   quantos ticks o mundo já viveu: nunca volta
 * @param deVerdade o relógio do computador, em milésimos de segundo
 * @param devidos   dias longe que ainda não viraram festa: ele passou por perto, mas ainda não chegou
 */
record UltimaVez(long hora, long vividos, long deVerdade, int devidos) {
	static final Codec<UltimaVez> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("hora").forGetter(UltimaVez::hora),
			Codec.LONG.fieldOf("vividos").forGetter(UltimaVez::vividos),
			Codec.LONG.fieldOf("de_verdade").forGetter(UltimaVez::deVerdade),
			Codec.INT.optionalFieldOf("devidos", 0).forGetter(UltimaVez::devidos)).apply(i, UltimaVez::new));

	private static final long DIA = 24000, HORA = DIA / 24, HORA_DE_VERDADE = 3_600_000;
	/** Menos que isto sem ser visto não é sair de casa: quem dorme do lado do poleiro pula a noite sem ter ido a lugar nenhum. */
	private static final long NEM_SAIU = 1200;

	/**
	 * Quantos dias ele passou longe, pelo relógio que contar mais. Um dia é uma data que virou, com umas horas de distância: quem saiu
	 * antes da meia-noite e voltou logo depois não passou um dia fora. Relógio que andou para trás não conta nada.
	 */
	int diasLonge(long horaAgora, long vividosAgora, long deVerdadeAgora, ZoneId fuso) {
		final Saudade.Numeros n = Saudade.N;
		long dias = 0;
		if (vividosAgora - vividos >= NEM_SAIU) {
			dias = (vividosAgora - vividos) / DIA;
			if (horaAgora - hora >= n.horasDoJogo() * HORA)
				dias = Math.max(dias, Math.floorDiv(horaAgora, DIA) - Math.floorDiv(hora, DIA));
		}
		if (deVerdadeAgora - deVerdade >= n.horasDeVerdade() * HORA_DE_VERDADE)
			dias = Math.max(dias, ChronoUnit.DAYS.between(Instant.ofEpochMilli(deVerdade).atZone(fuso).toLocalDate(), Instant.ofEpochMilli(deVerdadeAgora).atZone(fuso).toLocalDate()));
		return (int) Math.clamp(dias, 0, 1_000_000);
	}

	/** Ele está perto agora. A festa que ele ainda não teve continua devida, ou cresce. */
	UltimaVez agora(long horaAgora, long vividosAgora, long deVerdadeAgora, ZoneId fuso) {
		return new UltimaVez(horaAgora, vividosAgora, deVerdadeAgora, Math.max(devidos, diasLonge(horaAgora, vividosAgora, deVerdadeAgora, fuso)));
	}

	UltimaVez comDevidos(int dias) {
		return new UltimaVez(hora, vividos, deVerdade, dias);
	}
}
