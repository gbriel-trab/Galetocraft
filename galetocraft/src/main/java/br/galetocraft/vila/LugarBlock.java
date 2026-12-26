package br.galetocraft.vila;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Os blocos da vila que têm gente: a banca, o capacho de uma porta e o ladrilho de uma praça. Duros como obsidiana e sem item
 * para quem quebra: a vila é de quem mora nela.
 */
public abstract class LugarBlock extends BlocoDoTerreiro implements EntityBlock {
	protected LugarBlock(Properties propriedades) {
		super(propriedades);
	}

	/** Também para os blocos de outras partes do jogo que só as vilas têm. */
	public static Properties daVila(Properties p) {
		return p.strength(50, 1200).noLootTable();
	}

	static void registrar() {
		BancaBlock.BANCA = ModBlocos.registrar("banca", BancaBlock::new, BancaBlock.jeito());
		CapachoBlock.CAPACHO = ModBlocos.registrar("capacho", CapachoBlock::new, CapachoBlock.jeito());
		LadrilhoBlock.LADRILHO = ModBlocos.registrar("ladrilho", LadrilhoBlock::new, LadrilhoBlock.jeito());
		LugarMemoria.TIPO = ModBlocos.memoria("lugar_da_vila", LugarMemoria::new, BancaBlock.BANCA, CapachoBlock.CAPACHO, LadrilhoBlock.LADRILHO);
	}

	/** Não cai se cavarem embaixo. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new LugarMemoria(onde, estado);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo instanceof ServerLevel && tipo == LugarMemoria.TIPO ? (m, onde, e, memoria) -> ((LugarMemoria) memoria).tick((ServerLevel) m) : null;
	}
}
