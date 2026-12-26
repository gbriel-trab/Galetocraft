package br.galetocraft.vila;

import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Uma {@link Coisa} no largo, por fazer ou já feita. Quem a põe e tira é o quadro de pedidos ({@link QuadroMemoria}). */
public final class CoisaBlock extends BlocoDoTerreiro {
	public static CoisaBlock COISA;
	public static final EnumProperty<Coisa> QUAL = EnumProperty.create("coisa", Coisa.class);
	public static final BooleanProperty FEITO = BooleanProperty.create("feito");
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(box(1, 0, 2, 15, 14, 14));

	private CoisaBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(QUAL, Coisa.FORNO).setValue(FEITO, false));
	}

	static void registrar() {
		COISA = ModBlocos.registrar("coisa_da_vila", CoisaBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD)
				.lightLevel(s -> s.getValue(FEITO) && (s.getValue(QUAL) == Coisa.LUMINARIA || s.getValue(QUAL) == Coisa.FORNO) ? 12 : 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(QUAL, FEITO);
	}

	/** Não cai se cavarem embaixo. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p)
			Quadro.clicar(p, onde);
		return InteractionResult.SUCCESS;
	}
}
