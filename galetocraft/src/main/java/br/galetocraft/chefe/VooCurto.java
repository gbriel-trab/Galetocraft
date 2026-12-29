package br.galetocraft.chefe;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Um voo curto, batendo asa: o galeto sai de onde está, passa por cima do que atrapalha (um rio, um barranco) e pousa. O caminho é um arco
 * escolhido antes de ele sair do chão, e só vale se não há bloco nenhum nele; folha não segura ninguém.
 */
public final class VooCurto {
	/** Em blocos por tick: a pressa ao longo do arco. */
	private static final double PRESSA = 0.27;
	/** De quantos blocos o meio do arco sobe, além da linha reta entre os dois pontos: o mais baixo que passar. */
	private static final double[] ALTURAS = { 1.4, 2.5, 4, 6, 9 };
	private static final int BATE_ASA = 9;

	private final GaloEntity g;
	private final Vec3 de, ate;
	private final double alto;
	private final int dura;
	private int tick;

	private VooCurto(GaloEntity g, Vec3 de, Vec3 ate, double alto) {
		this.g = g;
		this.de = de;
		this.ate = ate;
		this.alto = alto;
		double anda = 0;
		for (int i = 1; i <= 16; i++)
			anda += em(de, ate, alto, i / 16.0).distanceTo(em(de, ate, alto, (i - 1) / 16.0));
		this.dura = Math.max(10, Mth.ceil(anda / PRESSA));
	}

	static Vec3 em(Vec3 de, Vec3 ate, double alto, double t) {
		return de.lerp(ate, t).add(0, 4 * alto * t * (1 - t), 0);
	}

	/** Ele levanta voo daqui até ali; null = não há por onde passar, e ele fica no chão. */
	public static @Nullable VooCurto levantar(ServerLevel mundo, GaloEntity g, Vec3 ate) {
		return levantar(mundo, g, ate, ALTURAS);
	}

	/** Ele vai por este arco, ou pelo primeiro destes que passar (em blocos acima da linha reta); null = nenhum passa. */
	public static @Nullable VooCurto levantar(ServerLevel mundo, GaloEntity g, Vec3 ate, double... alturas) {
		final Vec3 de = g.position();
		for (double alto : alturas)
			if (livre(mundo, g, de, ate, alto)) {
				g.getNavigation().stop();
				g.voar(true);
				return new VooCurto(g, de, ate, alto);
			}
		return null;
	}

	private static boolean livre(ServerLevel mundo, GaloEntity g, Vec3 de, Vec3 ate, double alto) {
		final int partes = Math.max(4, Mth.ceil((de.distanceTo(ate) + 2 * alto) / 0.6));
		for (int i = 1; i <= partes; i++)
			if (!cabe(mundo, g.getDimensions(g.getPose()).makeBoundingBox(em(de, ate, alto, i / (double) partes)).deflate(0.05)))
				return false;
		return true;
	}

	private static boolean cabe(ServerLevel mundo, AABB corpo) {
		for (BlockPos p : BlockPos.betweenClosed(corpo)) {
			final BlockState b = mundo.getBlockState(p);
			if (b.isAir() || b.is(BlockTags.LEAVES))
				continue;
			final VoxelShape forma = b.getCollisionShape(mundo, p);
			if (!forma.isEmpty() && forma.toAabbs().stream().anyMatch(c -> c.move(p).intersects(corpo)))
				return false;
		}
		return true;
	}

	/** Mais um tick no ar; é para chamar em todos. Devolve false quando ele pousa. */
	public boolean voar(ServerLevel mundo) {
		final Vec3 onde = em(de, ate, alto, Math.min(1, ++tick / (double) dura));
		g.setPos(onde);
		g.setDeltaMovement(Vec3.ZERO);
		g.resetFallDistance();
		final float giro = Mth.approachDegrees(g.getYRot(), Estrada.giro(de, ate), 20);
		g.setYRot(giro);
		g.setYBodyRot(giro);
		g.setYHeadRot(giro);
		if (tick % BATE_ASA == 1)
			mundo.playSound(null, onde.x, onde.y, onde.z, SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 0.35f, 0.7f + mundo.getRandom().nextFloat() * 0.2f);
		if (tick < dura)
			return true;
		largar();
		return false;
	}

	/** Acabou, ou alguém o interrompeu no ar: volta a pesar. */
	public void largar() {
		g.resetFallDistance();
		if (g.isVoando())
			g.voar(false);
	}
}
