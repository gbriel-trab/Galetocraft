package br.galetocraft.desafio;

import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Onde cabe a roda de uma Rinha marcada. Os galetos nascem no topo do terreno: perto de casa eles iriam parar no telhado, e na
 * mata, no alto de um tronco. A roda abre para o lado livre mais perto do adversário (a escada, o espantalho, o Mestre...).
 */
public final class Roda {
	/** Onde ficam os dois galetos, para a frente e para a direita do jogador, como em {@link GerenciadorRinhas#iniciar}. */
	private static final double[][] GALETOS = { { 2.4, -3.2 }, { 5.4, -3.6 } };
	/** Onde fica a pessoa que comanda o outro lado, atrás do galeto dela. */
	private static final double[] PESSOA = { 7.8, -4 };
	/** Desnível em que a luta ainda se vê bem, e o máximo que a arena aceita (ArenaTerreiro.chao). */
	private static final double BOM = 1.1, MAXIMO = 2.2;
	/** O meio da roda e até onde ela precisa de chão limpo (o feno, em volta, se ajeita sozinho). */
	private static final double FRENTE = 3.9, LADO = -3.4, RAIO = 4.5;
	/** Mais perto que isto de outra Rinha, as duas arenas se atropelam. */
	private static final double OUTRA_RINHA = 18;

	private Roda() {}

	/** O jogador pode começar uma Rinha neste bloco agora? Se não pode, ele lê o porquê e volta null; se pode, volta para onde a roda abre. */
	static Vec3 abrir(ServerPlayer jogador, BlockPos bloco) {
		return abrir(jogador, Vec3.atBottomCenterOf(bloco), false);
	}

	/** O mesmo, com a roda para o lado deste ponto. */
	static Vec3 abrir(ServerPlayer jogador, Vec3 para, boolean comPessoa) {
		for (ServerPlayer outro : jogador.level().players())
			if (outro != jogador && GerenciadorRinhas.emRinha(outro) && outro.distanceToSqr(jogador) < OUTRA_RINHA * OUTRA_RINHA) {
				avisar(jogador, Textos.t("desafio.outra_rinha", outro.getName()));
				return null;
			}
		final Vec3 lugar = lugar(jogador, para, comPessoa);
		if (lugar == null)
			avisar(jogador, Textos.t("desafio.sem_espaco"));
		return lugar;
	}

	static void avisar(ServerPlayer jogador, Component texto) {
		jogador.displayClientMessage(texto.copy().withStyle(ChatFormatting.GOLD), true);
	}

	/**
	 * Do adversário para os lados, a direção em que a roda melhor fica no chão e sem parede no meio, para passar a
	 * {@link br.galetocraft.rinha.Desafio#em}. Null se não há nenhuma.
	 *
	 * @param comPessoa alguém comanda o outro lado e precisa de lugar para ficar em pé
	 */
	public static Vec3 lugar(ServerPlayer jogador, Vec3 adversario, boolean comPessoa) {
		final Vec3 pe = jogador.position(), ate = adversario.subtract(pe).multiply(1, 0, 1);
		final double reto = ate.lengthSqr() < 0.01 ? Math.toRadians(jogador.getYRot() + 90) : Math.atan2(ate.z, ate.x);
		Vec3 melhor = null;
		double nota = Double.MAX_VALUE;
		for (int passo = 0; passo <= 24; passo++) {
			final double giro = Math.toRadians((passo % 2 == 0 ? -1 : 1) * ((passo + 1) / 2) * 15);
			final Vec3 rumo = new Vec3(Math.cos(reto + giro), 0, Math.sin(reto + giro));
			final int tropecos = tropecos(jogador.level(), pe, rumo, comPessoa);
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

	/** O meio da roda de quem está com o pé aqui, virado para este rumo (no plano e de tamanho 1). */
	public static Vec3 meio(Vec3 pe, Vec3 rumo) {
		return pe.add(rumo.scale(FRENTE)).add(new Vec3(-rumo.z, 0, rumo.x).scale(LADO));
	}

	/** Onde a pessoa fica para a roda abrir com o meio aqui, virada para este rumo: o contrário de {@link #meio}. */
	public static Vec3 beira(Vec3 meio, Vec3 rumo) {
		return meio.subtract(rumo.scale(FRENTE)).subtract(new Vec3(-rumo.z, 0, rumo.x).scale(LADO));
	}

	/**
	 * Quantas colunas da roda não são chão seco na altura do pé de quem luta (um galeto na ladeira ou na água vale por muitas); −1 se alguém
	 * não teria onde pisar.
	 *
	 * @param pe    onde a pessoa fica; a altura é a do chão dela
	 * @param rumo  para onde ela olha, no plano e de tamanho 1
	 */
	public static int tropecos(ServerLevel mundo, Vec3 pe, Vec3 rumo, boolean comPessoa) {
		final Vec3 lado = new Vec3(-rumo.z, 0, rumo.x);
		int n = 0;
		if (comPessoa && Math.abs(degrau(mundo, pe.y, pe.add(rumo.scale(PESSOA[0])).add(lado.scale(PESSOA[1])))) > MAXIMO)
			return -1;
		for (double[] g : GALETOS) {
			if (molhado(mundo, pe.add(rumo.scale(g[0])).add(lado.scale(g[1]))))
				n += 30;
			for (double t = 0.25; t <= 1; t += 0.25) { // o galeto e o caminho dos olhos até ele
				final double d = Math.abs(degrau(mundo, pe.y, pe.add(rumo.scale(g[0] * t)).add(lado.scale(g[1] * t))));
				if (d > MAXIMO)
					return -1;
				if (d > BOM)
					n += 30;
			}
		}
		final Vec3 meio = meio(pe, rumo);
		for (double x = -RAIO; x <= RAIO; x++)
			for (double z = -RAIO; z <= RAIO; z++)
				if (x * x + z * z <= RAIO * RAIO && (Math.abs(degrau(mundo, pe.y, meio.add(x, 0, z))) > 0.6 || molhado(mundo, meio.add(x, 0, z))))
					n++;
		return n;
	}

	/** Quanto o chão deste ponto está acima do pé de quem luta. */
	private static double degrau(ServerLevel mundo, double pe, Vec3 p) {
		return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z)) - pe;
	}

	/** O alto deste ponto é água? A roda prefere o chão seco, mas a aceita quando é o que há. */
	private static boolean molhado(ServerLevel mundo, Vec3 p) {
		return !mundo.getFluidState(mundo.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p)).below()).isEmpty();
	}
}
