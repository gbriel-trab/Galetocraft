package br.galetocraft.vila;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O capacho de uma porta: é ele que chama quem mora na casa. A porta fica logo atrás. */
public final class CapachoBlock extends LugarBlock {
	static CapachoBlock CAPACHO;
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(box(1, 0, 3, 15, 1, 13));

	CapachoBlock(Properties propriedades) {
		super(propriedades);
	}

	/** Não é "sólido" como os outros enfeites: quem procura caminho até aqui tem de parar em cima dele, e não acima. */
	static Properties jeito() {
		return daVila(Properties.of()).noOcclusion().pushReaction(PushReaction.BLOCK).mapColor(MapColor.WOOD).sound(SoundType.WOOL);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	/**
	 * Sem colisão. Ele não cobre a célula inteira: quem pisasse fora da beirada ainda estaria na célula dele e abaixo do alto dele, e o
	 * Minecraft faz pular quem anda assim. Com uma viga na frente da porta, a pessoa pulava para sempre no mesmo lugar.
	 */
	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return Shapes.empty();
	}

	@Override
	protected boolean isPathfindable(BlockState estado, PathComputationType tipo) {
		return tipo == PathComputationType.LAND;
	}
}
