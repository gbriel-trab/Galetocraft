package br.galetocraft.vila;

import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A tábua pendurada na entrada, com o nome da vila dos dois lados. Tem três blocos de largura. */
public final class PlacaBlock extends BlocoDoTerreiro implements EntityBlock {
	public static PlacaBlock PLACA;
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(box(0, 0, 7, 16, 14, 9));

	private PlacaBlock(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		PLACA = ModBlocos.registrar("placa_da_vila", PlacaBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.HANGING_SIGN));
		PlacaMemoria.TIPO = ModBlocos.memoria("placa_da_vila", PlacaMemoria::new, PLACA);
	}

	/** Fica pendurada. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new PlacaMemoria(onde, estado);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo instanceof ServerLevel && tipo == PlacaMemoria.TIPO ? (m, onde, e, memoria) -> ((PlacaMemoria) memoria).tick((ServerLevel) m) : null;
	}
}
