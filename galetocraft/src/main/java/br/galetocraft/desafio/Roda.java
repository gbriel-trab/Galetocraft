package br.galetocraft.desafio;

import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Onde cabe a roda da Rinha de um bloco. A escada e o espantalho costumam ficar encostados na casa: a roda abre para o lado livre
 * mais perto do bloco, em vez de subir no telhado.
 */
final class Roda {
	/** Onde ficam os dois galetos, para a frente e para a direita do jogador, como em {@link GerenciadorRinhas#iniciar}. */
	private static final double[][] GALETOS = { { 2.4, -3.2 }, { 5.4, -3.6 } };
	/** O meio da roda e até onde ela precisa de chão limpo (o feno, em volta, se ajeita sozinho). */
	private static final double FRENTE = 3.9, LADO = -3.4, RAIO = 4.5;
	/** Mais perto que isto de outra Rinha, as duas arenas se atropelam. */
	private static final double OUTRA_RINHA = 18;

	private Roda() {}

	/** O jogador pode começar uma Rinha neste bloco agora? Se não pode, ele lê o porquê e volta null; se pode, volta para onde a roda abre. */
	static Vec3 abrir(ServerPlayer jogador, BlockPos bloco) {
		for (ServerPlayer outro : jogador.level().players())
			if (outro != jogador && GerenciadorRinhas.emRinha(outro) && outro.distanceToSqr(jogador) < OUTRA_RINHA * OUTRA_RINHA) {
				avisar(jogador, Textos.t("desafio.outra_rinha", outro.getName()));
				return null;
			}
		final Vec3 lugar = lugar(jogador, bloco);
		if (lugar == null)
			avisar(jogador, Textos.t("desafio.sem_espaco"));
		return lugar;
	}

	static void avisar(ServerPlayer jogador, Component texto) {
		jogador.displayClientMessage(texto.copy().withStyle(ChatFormatting.GOLD), true);
	}

	/** Do bloco para os lados, a primeira direção em que a roda fica no chão e sem parede no meio. Null se não há nenhuma. */
	static Vec3 lugar(ServerPlayer jogador, BlockPos bloco) {
		final Vec3 pe = jogador.position(), ate = Vec3.atBottomCenterOf(bloco).subtract(pe).multiply(1, 0, 1);
		final double reto = ate.lengthSqr() < 0.01 ? Math.toRadians(jogador.getYRot() + 90) : Math.atan2(ate.z, ate.x);
		Vec3 melhor = null;
		double nota = Double.MAX_VALUE;
		for (int passo = 0; passo <= 24; passo++) {
			final double giro = Math.toRadians((passo % 2 == 0 ? -1 : 1) * ((passo + 1) / 2) * 15);
			final Vec3 rumo = new Vec3(Math.cos(reto + giro), 0, Math.sin(reto + giro));
			final int tropecos = tropecos(jogador, pe, rumo);
			if (tropecos < 0)
				continue;
			final double n = tropecos + Math.abs(giro) * 0.8;
			if (n < nota) {
				nota = n;
				melhor = pe.add(rumo.scale(5));
			}
		}
		return melhor;
	}

	/** Quantas colunas da roda não estão na altura do pé do jogador; −1 se um galeto não teria onde pisar. */
	private static int tropecos(ServerPlayer jogador, Vec3 pe, Vec3 rumo) {
		final Vec3 lado = new Vec3(-rumo.z, 0, rumo.x);
		for (double[] g : GALETOS)
			for (double t = 0.25; t <= 1; t += 0.25) // o galeto e o caminho dos olhos até ele
				if (Math.abs(degrau(jogador, pe.add(rumo.scale(g[0] * t)).add(lado.scale(g[1] * t)))) > 1.1)
					return -1;
		final Vec3 meio = pe.add(rumo.scale(FRENTE)).add(lado.scale(LADO));
		int n = 0;
		for (double x = -RAIO; x <= RAIO; x++)
			for (double z = -RAIO; z <= RAIO; z++)
				if (x * x + z * z <= RAIO * RAIO && Math.abs(degrau(jogador, meio.add(x, 0, z))) > 0.6)
					n++;
		return n;
	}

	/** Quanto o chão deste ponto está acima do pé do jogador. */
	private static double degrau(ServerPlayer jogador, Vec3 p) {
		return jogador.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z)) - jogador.getY();
	}
}
