package br.galetocraft.foto;

import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.vila.LugarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A máquina de caixote do fotógrafo da praça, no tripé e com o pano preto: a frente é a lente, virada para o {@link PanoBlock pano}. */
public final class MaquinaBlock extends BlocoDoTerreiro {
	public static MaquinaBlock MAQUINA;
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(box(2, 0, 1, 14, 25, 15));

	private MaquinaBlock(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		MAQUINA = ModBlocos.registrar("maquina_de_retrato", MaquinaBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD));
	}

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
			Estudio.clicou(p, PanoBlock.daMaquina(onde, estado.getValue(FACING)));
		return InteractionResult.SUCCESS;
	}
}
