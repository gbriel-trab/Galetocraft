package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A Torcida do Terreiro no mundo (03/12): galinhas em arco atrás da rinha. Ela cresce conforme a torcida enche
 * (quem chegou fica até o fim da Rinha), pula e bate asa com notas musicais quando ganha pontos, faz festa quando
 * enche e solta faíscas de fogos no Embalo. São galinhas comuns sem IA, invulneráveis e silenciosas (os sons vêm
 * daqui), marcadas com {@link #MARCA} e removidas quando a Rinha acaba.
 */
final class Plateia {
	static final String MARCA = "galetocraft_torcida";
	/** Galinhas com a torcida vazia e cheia. */
	static final int MINIMO = 2, MAXIMO = 8;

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

	/**
	 * @param jogador onde o galista está (a câmera)
	 * @param meu     o galeto do lado desta torcida
	 * @param outro   o galeto do outro lado
	 * @param arcoTodo contra indomado a torcida do jogador ocupa o arco inteiro; no treino, cada uma fica do lado do seu galeto
	 */
	Plateia(ServerLevel mundo, Vec3 jogador, Vec3 meu, Vec3 outro, boolean arcoTodo) {
		this.mundo = mundo;
		this.centro = meu.lerp(outro, 0.5);
		Vec3 f = new Vec3(centro.x - jogador.x, 0, centro.z - jogador.z);
		f = f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
		final Vec3 p = new Vec3(-f.z, 0, f.x);
		final double ladoMeu = Math.signum(p.dot(meu.subtract(centro))) == 0 ? 1 : Math.signum(p.dot(meu.subtract(centro)));
		for (int k = 0; k < MAXIMO; k++) {
			// duas fileiras atrás da luta; no arco todo, alternando os lados a partir do meio
			final double lateral = arcoTodo ? (k % 2 == 0 ? 1 : -1) * (0.5 + 0.9 * (k / 2)) : ladoMeu * (0.8 + 0.85 * k);
			final double fundo = 3.6 + (k % 2) * 0.9 + Math.abs(lateral) * 0.15;
			final Vec3 v = centro.add(f.scale(fundo)).add(p.scale(lateral));
			final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(v.x), (int) Math.floor(v.z));
			if (Math.abs(y - centro.y) <= 3)
				lugares.add(new Vec3(v.x, y, v.z));
		}
	}

	/** Quantas galinhas para este valor da torcida (2 vazia, 8 cheia). */
	static int quantas(int valor) {
		return MINIMO + (int) Math.round((MAXIMO - MINIMO) * Math.max(0, Math.min(Torcida.PONTA, valor)) / (double) Torcida.PONTA);
	}

	/** Chegam galinhas até ter as deste valor (nunca vão embora no meio da Rinha). */
	void ajustar(int valor) {
		final int alvo = Math.min(quantas(valor), lugares.size());
		while (galinhas.size() < alvo) {
			final Vec3 v = lugares.get(galinhas.size());
			final Mob g = (Mob) EntityType.CHICKEN.create(mundo, EntitySpawnReason.MOB_SUMMONED);
			if (g == null)
				return;
			g.setNoAi(true);
			g.setInvulnerable(true);
			g.setSilent(true);
			g.setPersistenceRequired();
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
			mundo.playSound(null, galinhas.get(0).blockPosition(), SoundEvents.CHICKEN_AMBIENT, SoundSource.NEUTRAL, 1.0f, 1.3f);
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
