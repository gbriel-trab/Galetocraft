package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import br.galetocraft.registro.ModSons;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * A Torcida do Terreiro no mundo (03/12; em volta da rinha desde 07/12): galinhas na arquibancada de feno. Ela cresce conforme a torcida enche
 * (quem chegou fica até o fim da Rinha), pula e bate asa com notas musicais quando ganha pontos, faz festa quando
 * enche e solta faíscas de fogos no Embalo. São galinhas comuns sem IA, invulneráveis e silenciosas (os sons vêm
 * daqui), marcadas com {@link #MARCA} e removidas quando a Rinha acaba.
 */
final class Plateia {
	static final String MARCA = "galetocraft_torcida";
	/**
	 * Com a torcida vazia, só 15% dos lugares estão ocupados; ela vai chegando conforme a torcida sobe e, cheia, ocupa
	 * todos (pedido do dono em 07/12: "faça a quantidade ir aumentando conforme a torcida for subindo").
	 */
	static final double FRACAO_MINIMA = 0.15;
	/** Cores de tinta da torcida (ARGB): festivas, e a branca natural; sem azul (paleta Terreiro). */
	private static final int[] CORES = { 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE0402A, 0xFFF08A24, 0xFFF2D03A, 0xFF8BD14A, 0xFF3FA34A,
			0xFFE87AB4, 0xFFB05AD0, 0xFF8A5A34, 0xFF5A4A42, 0xFFF5E6C0 };

	/** Galinhas de torcida em uso agora; as marcadas que não estão aqui (servidor fechou no meio da Rinha) somem. */
	private static final java.util.Set<java.util.UUID> ATIVAS = java.util.concurrent.ConcurrentHashMap.newKeySet();

	static boolean ativa(java.util.UUID id) {
		return ATIVAS.contains(id);
	}

	private final ServerLevel mundo;
	private final List<Mob> galinhas = new ArrayList<>();
	/** Posições do arco (a primeira é a do meio do lado) e o ponto para onde a torcida olha. */
	private final List<Vec3> lugares = new ArrayList<>();
	private final Vec3 centro;
	/** Ticks que faltam do pulo (as galinhas sobem e voltam ao chão, batendo asa). */
	private int pulo, festaTick;
	private boolean emFesta;
	/** A Rinha acabou: nenhuma galinha nova chega (senão ficaria órfã no mundo). */
	private boolean fechada;

	/**
	 * @param centro   o meio da roda (para onde a torcida olha)
	 * @param assentos os lugares em cima dos fardos da arquibancada ({@link ArenaTerreiro#assentos}); a fileira da
	 *                 frente primeiro. As galinhas ficam sem gravidade, sentadas no feno (peças de exibição não seguram).
	 */
	Plateia(ServerLevel mundo, Vec3 centro, List<Vec3> assentos) {
		this.mundo = mundo;
		this.centro = centro;
		lugares.addAll(assentos);
	}

	/** Quantas galinhas para este valor da torcida, nestes lugares (metade com ela vazia, todos com ela cheia). */
	static int quantas(int valor, int lugares) {
		final double f = Math.max(0, Math.min(Torcida.PONTA, valor)) / (double) Torcida.PONTA;
		return (int) Math.round(lugares * (FRACAO_MINIMA + (1 - FRACAO_MINIMA) * f));
	}

	/** Chegam galinhas até ter as deste valor (nunca vão embora no meio da Rinha). */
	void ajustar(int valor) {
		if (fechada)
			return;
		final int alvo = Math.min(quantas(valor, lugares.size()), lugares.size());
		while (galinhas.size() < alvo) {
			final Vec3 v = lugares.get(galinhas.size());
			final GalinhaTorcida g = br.galetocraft.registro.ModEntidades.GALINHA_TORCIDA.create(mundo, EntitySpawnReason.MOB_SUMMONED);
			if (g == null)
				return;
			// cor e tamanho sorteados: de pintinho a galinhona
			final var rnd = mundo.getRandom();
			g.definirCor(CORES[rnd.nextInt(CORES.length)]);
			if (rnd.nextFloat() < 0.2f)
				g.setAge(-24000);
			final var escala = g.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
			if (escala != null)
				escala.setBaseValue(0.65 + rnd.nextDouble() * 0.75);
			g.setNoAi(true);
			g.setNoGravity(true);
			g.setInvulnerable(true);
			g.setSilent(true);
			g.addTag(MARCA);
			ATIVAS.add(g.getUUID());
			final float yaw = (float) (Math.toDegrees(Math.atan2(centro.z - v.z, centro.x - v.x)) - 90.0);
			g.snapTo(v.x, v.y, v.z, yaw, 0);
			g.setYHeadRot(yaw);
			g.setYBodyRot(yaw);
			mundo.addFreshEntity(g);
			mundo.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.3, v.z, 4, 0.2, 0.1, 0.2, 0.01);
			galinhas.add(g);
		}
	}

	/** A torcida ganhou pontos: pulam, batem asa e soltam notas (mais pontos, mais notas). */
	void comemorar(int pontos) {
		pulo = 6;
		final int notas = Math.max(1, Math.min(4, pontos / 8));
		for (Mob g : galinhas) {
			g.setPos(g.getX(), g.getY() + 0.45, g.getZ());
			mundo.sendParticles(ParticleTypes.NOTE, g.getX(), g.getY() + 0.9, g.getZ(), notas, 0.25, 0.15, 0.25, 1.0);
		}
		if (!galinhas.isEmpty())
			mundo.playSound(null, galinhas.get(0).blockPosition(), ModSons.VOZ, SoundSource.NEUTRAL, 1.0f, 1.3f);
	}

	/** Torcida cheia: festa até o Embalo ser usado (corações e notas de vez em quando). */
	void festa(boolean ligada) {
		emFesta = ligada;
		if (ligada) {
			comemorar(20);
			for (Mob g : galinhas)
				mundo.sendParticles(ParticleTypes.HEART, g.getX(), g.getY() + 0.9, g.getZ(), 2, 0.2, 0.2, 0.2, 0);
		}
	}

	/** Embalo: faíscas de fogos de artifício sobre a torcida e um estouro (sem foguete de verdade: não machuca ninguém). */
	void fogos() {
		emFesta = false;
		comemorar(30);
		for (Mob g : galinhas)
			mundo.sendParticles(ParticleTypes.FIREWORK, g.getX(), g.getY() + 2.2, g.getZ(), 18, 0.35, 0.35, 0.35, 0.12);
		if (!galinhas.isEmpty()) {
			final Mob g = galinhas.get(0);
			mundo.playSound(null, g.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.NEUTRAL, 1.2f, 1.0f);
			mundo.playSound(null, g.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.NEUTRAL, 1.0f, 1.0f);
		}
	}

	/** A cada tick do servidor: termina o pulo e mantém a festa. */
	void tick() {
		if (pulo > 0 && --pulo == 0)
			for (int i = 0; i < galinhas.size(); i++) {
				final Mob g = galinhas.get(i);
				final Vec3 v = lugares.get(i);
				g.setPos(v.x, v.y, v.z);
			}
		if (emFesta && ++festaTick % 20 == 0 && !galinhas.isEmpty()) {
			final Mob g = galinhas.get((festaTick / 20) % galinhas.size());
			mundo.sendParticles(ParticleTypes.NOTE, g.getX(), g.getY() + 0.9, g.getZ(), 2, 0.2, 0.1, 0.2, 1.0);
		}
	}

	/** Fim da Rinha: a torcida vai embora. */
	void remover() {
		fechada = true;
		emFesta = false;
		for (Mob g : galinhas) {
			ATIVAS.remove(g.getUUID());
			if (g.isAlive()) {
				mundo.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + 0.3, g.getZ(), 4, 0.2, 0.1, 0.2, 0.01);
				g.discard();
			}
		}
		galinhas.clear();
	}
}
