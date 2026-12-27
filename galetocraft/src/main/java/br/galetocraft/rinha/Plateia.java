package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.registro.ModSons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * A Torcida do Terreiro no mundo (03/12; em volta da rinha desde 07/12): galinhas na arquibancada de feno. Ela cresce conforme a torcida enche
 * (quem chegou fica até o fim da Rinha), pula e bate asa com notas musicais quando ganha pontos, faz festa quando
 * enche e solta faíscas de fogos no Embalo. São galinhas comuns sem IA, invulneráveis e silenciosas (os sons vêm
 * daqui), marcadas com {@link #MARCA} e removidas quando a arena se desmonta. Junto da torcida do jogador assistem os galetos
 * do Bando que ficaram de fora (ideia 15): são cópias ({@link Papel#PLATEIA}), que pulam com ela e cantam na vitória.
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
	/** Os do Bando que vieram assistir, o lugar de cada um e o andamento do coro da vitória (−1 = ninguém está cantando). */
	private final List<GaloEntity> bando = new ArrayList<>();
	private final List<Vec3> lugaresDoBando = new ArrayList<>();
	private int coro = -1;
	/** Ticks entre a entrada de um e de outro no coro. */
	private static final int COMPASSO = 9;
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

	/** O tamanho do corpo deste galeto, para a arena achar um lugar em que ele caiba. */
	static EntityDimensions corpo(EquipeTreinador.Guardado g) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(g.especie())).getDimensions();
	}

	/** Os galetos do Bando que ficaram de fora chegam aos lugares que a arena guardou para eles (null = não coube). */
	void receber(List<EquipeTreinador.Guardado> galetos, List<Vec3> lugaresDeles) {
		for (int i = 0; i < galetos.size(); i++) {
			final Vec3 v = lugaresDeles.get(i);
			final EquipeTreinador.Guardado g = galetos.get(i);
			final GaloEntity e = v == null ? null : GaloEntity.porCopia(mundo, g.especie(), g.individuo(), Papel.PLATEIA, v, giroPara(v));
			if (e == null)
				continue;
			e.setNoAi(true);
			e.setNoGravity(true);
			e.setInvulnerable(true);
			mundo.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 0.5, v.z, 8, 0.3, 0.3, 0.3, 0.01);
			bando.add(e);
			lugaresDoBando.add(v);
		}
	}

	/** De frente para o meio da roda. */
	private float giroPara(Vec3 lugar) {
		return (float) (Math.toDegrees(Math.atan2(centro.z - lugar.z, centro.x - lugar.x)) - 90.0);
	}

	/** É uma das galinhas ou um dos galetos que assistem aqui? */
	boolean tem(net.minecraft.world.entity.Entity e) {
		return galinhas.contains(e) || bando.contains(e);
	}

	/**
	 * Um amigo quer sentar: devolve o lugar mais perto de {@code perto} entre estes, com a galinha que estava ali saindo da
	 * frente, ou null se não há nenhum.
	 */
	Vec3 ceder(Vec3 perto, List<Vec3> servem) {
		final Vec3 v = lugares.stream().filter(servem::contains).min(java.util.Comparator.comparingDouble(l -> l.distanceToSqr(perto))).orElse(null);
		if (v == null)
			return null;
		final int i = lugares.indexOf(v);
		lugares.remove(i);
		if (i < galinhas.size())
			dispensar(galinhas.remove(i));
		return v;
	}

	/** O amigo levantou: o lugar volta a servir para as galinhas que ainda vão chegar. */
	void devolver(Vec3 lugar) {
		lugares.add(lugar);
	}

	private void dispensar(Mob g) {
		ATIVAS.remove(g.getUUID());
		if (g.isAlive()) {
			mundo.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + 0.3, g.getZ(), 4, 0.2, 0.1, 0.2, 0.01);
			g.discard();
		}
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
			final float yaw = giroPara(v);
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
		for (int i = 0; i < bando.size(); i++) {
			final Vec3 v = lugaresDoBando.get(i);
			bando.get(i).setPos(v.x, v.y + 0.45, v.z);
			mundo.sendParticles(ParticleTypes.NOTE, v.x, v.y + bando.get(i).getBbHeight() + 0.5, v.z, notas, 0.3, 0.15, 0.3, 1.0);
		}
		if (!galinhas.isEmpty())
			mundo.playSound(null, galinhas.get(0).blockPosition(), ModSons.VOZ, SoundSource.NEUTRAL, 1.0f, 1.3f);
	}

	/** Vitória: os do Bando respondem ao canto do vencedor, um depois do outro, cada um na sua voz. */
	void cantar() {
		coro = 0;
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

	/** Os amigos que vieram sentar deste lado (null na torcida do adversário). Vai com ela para a cena do fim. */
	Arquibancada arquibancada;

	/** A cada tick do servidor: termina o pulo e mantém a festa. */
	void tick() {
		if (arquibancada != null)
			arquibancada.tick();
		if (pulo > 0 && --pulo == 0) {
			for (int i = 0; i < galinhas.size(); i++)
				galinhas.get(i).setPos(lugares.get(i));
			for (int i = 0; i < bando.size(); i++)
				bando.get(i).setPos(lugaresDoBando.get(i));
		}
		if (coro >= 0 && ++coro % COMPASSO == 0) {
			final int vez = coro / COMPASSO - 1;
			if (vez >= bando.size())
				coro = -1;
			else
				bando.get(vez).cantar();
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
		if (arquibancada != null)
			arquibancada.remover();
		galinhas.forEach(this::dispensar);
		galinhas.clear();
		for (GaloEntity g : bando)
			if (g.isAlive()) {
				mundo.sendParticles(ParticleTypes.POOF, g.getX(), g.getY(0.5), g.getZ(), 10, g.getBbWidth() / 3, g.getBbHeight() / 3, g.getBbWidth() / 3, 0.02);
				g.discard();
			}
		bando.clear();
	}
}
