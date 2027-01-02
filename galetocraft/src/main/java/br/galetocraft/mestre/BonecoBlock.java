package br.galetocraft.mestre;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Boneco de barro de um Mestre, para enfeitar a casa. São nove e não têm receita: um deles é sempre um dos presentes da Noite dos
 * Mestres ({@link Presentes}). O desenho sai do corpo de cada Mestre (ferramentas/gerar_bonecos.py).
 */
public final class BonecoBlock extends BlocoDoTerreiro {
	private static final Map<String, BonecoBlock> BONECOS = new LinkedHashMap<>();
	/** O prato redondo e o corpo. */
	private static final VoxelShape FORMA = Shapes.or(box(2, 0, 2, 14, 1, 14), box(4, 1, 5, 12, 15, 11));
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(FORMA);

	private BonecoBlock(Properties propriedades) {
		super(propriedades);
	}

	public static void registrar() {
		for (String mestre : Plumas.MESTRES)
			BONECOS.put(mestre, ModBlocos.registrar(id(mestre), BonecoBlock::new, propriedades().strength(0.6f, 1).mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.DECORATED_POT)));
	}

	/** O nome do bloco e do item do boneco deste Mestre. */
	static String id(String mestre) {
		return "boneco_" + mestre;
	}

	/** Os nove bonecos, pelo Mestre, na ordem das plumas. */
	public static Map<String, BonecoBlock> bonecos() {
		return Collections.unmodifiableMap(BONECOS);
	}

	/** Boneco também fica em cima de cerca, muro ou móvel: basta apoio no meio. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return canSupportCenter(mundo, onde.below(), Direction.UP) || super.canSurvive(estado, mundo, onde);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}
}
