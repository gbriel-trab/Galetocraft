package br.galetocraft.registro;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Quando mexeram pela última vez neste enfeite que se mexe: é só para o desenho, e não vai para o disco. */
public final class EnfeiteMemoria extends BlockEntity {
	public static BlockEntityType<EnfeiteMemoria> TIPO;
	private static final float SOPRO = 34;
	private long desde = Long.MIN_VALUE / 2;
	/** A roda do cata-vento: onde está, em graus, onde estava no tick passado e quantos graus a mais por tick um sopro ainda lhe dá. */
	private float volta, antes, sopro;

	public EnfeiteMemoria(BlockPos onde, BlockState estado) {
		super(TIPO, onde, estado);
	}

	@Override
	public boolean triggerEvent(int qual, int valor) {
		desde = level.getGameTime();
		sopro = SOPRO;
		return true;
	}

	/** No cliente, a cada tick: a roda gira com o vento que faz, e mais depressa logo depois de um sopro. */
	void girar() {
		final float vento = level.canSeeSky(worldPosition) ? 1.4f + 7 * level.getRainLevel(1) + 12 * level.getThunderLevel(1) : 0.4f;
		antes = volta;
		volta += vento + sopro;
		sopro *= 0.965f;
		if (volta > 3600) { // sempre em voltas inteiras: a roda não pula
			volta -= 3600;
			antes -= 3600;
		}
	}

	public float volta(float parcial) {
		return antes + (volta - antes) * parcial;
	}

	/** Quantos ticks faz que mexeram nele. */
	public double faz(double agora) {
		return agora - desde;
	}
}
