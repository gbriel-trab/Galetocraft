package br.galetocraft.casa;

import net.minecraft.server.level.ServerLevel;

/**
 * Uma cena curta entre os moradores que estão à toa: a festa da volta do dono ({@link Saudade}) e o arrasta-pé ({@link Danca}).
 * Ela pega emprestado quem quiser ({@link PoleiroVida#aToa}, {@link PoleiroVida#emprestar}), move cada um como quiser e devolve
 * no fim ({@link PoleiroVida#devolver}). Se anoitece, se começa uma Rinha por perto ou se todos vão embora, o poleiro toma todos
 * de volta e avisa.
 */
interface Folia {
	/** A cada tick em que há gente perto do poleiro: ela começa, continua ou acaba. */
	void tick(ServerLevel mundo, PoleiroVida terreiro, long agora);

	/** O poleiro já tomou todos de volta: esqueça quem estava com ela. */
	void interromper();
}
