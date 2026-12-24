package br.galetocraft.desafio;

import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Espantalho: camisa velha remendada, palha saindo das mangas, rosto costurado num saco e chapéu de palha com uma pena. Tem uma placa
 * de madeira no peito, para o nome do dono, e um papelzinho no chapéu quando {@link #BILHETE} está ligado.
 */
public final class EspantalhoBlock extends BlocoAlto implements EntityBlock {
	/** Há bilhete para ler: um papel dobrado aparece espetado no chapéu. Vale para as duas metades (só a de cima muda de desenho). */
	public static final BooleanProperty BILHETE = BooleanProperty.create("bilhete");

	/** O meio da face da placa (virado para o norte, a partir do bloco de baixo). Ela é reta: a letra pode ficar 0,005 na frente. */
	public static final Vec3 PLACA = new Vec3(0.5, 0.95, 0.244);
	/** Espaço livre para escrever na placa, sem pegar a moldura nem os pregos. */
	public static final double PLACA_LARGURA = 0.6, PLACA_ALTURA = 0.25;
	/** O meio do papel dobrado, na frente do chapéu. Ele tem 0,24 de largura e 0,31 de altura. */
	public static final Vec3 PAPEL = new Vec3(0.48, 2.03, 0.22);

	public static EspantalhoBlock ESPANTALHO;

	private static final VoxelShape BAIXO = Shapes.or(box(5, 0, 5, 11, 10, 11), box(4, 10, 5.5, 12, 16, 10.5), box(2.5, 12.2, 3.9, 13.5, 16, 4.7));
	private static final VoxelShape CIMA = Shapes.or(box(4, 0, 5.5, 12, 4.7, 10.5), box(2.5, 0, 3.9, 13.5, 2.2, 4.7), box(-5.5, 0.8, 6, 21.5, 4.8, 10), // corpo, placa e braços
			box(4, 4.7, 4.5, 12, 12.6, 11.5), box(1, 12.6, 1, 15, 13.4, 15), box(4, 13.4, 4, 12, 17.5, 12)); // cabeça e chapéu

	private EspantalhoBlock(Properties propriedades) {
		super(propriedades, BAIXO, CIMA);
		registerDefaultState(defaultBlockState().setValue(BILHETE, false));
	}

	public static void registrar() {
		ESPANTALHO = ModBlocos.registrar("espantalho", EspantalhoBlock::new, propriedades().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.GRASS),
				ModBlocos.comDica("espantalho"));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(BILHETE);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? new EspantalhoMemoria(onde, estado) : null;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof EspantalhoMemoria memoria)
			memoria.doDono(jogador);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer jogador)
			Espantalhos.abrir(jogador, estado.getValue(HALF) == DoubleBlockHalf.LOWER ? onde : onde.below());
		return InteractionResult.SUCCESS;
	}

	/** Espeta ou tira o papel do chapéu ({@code onde} = a metade de baixo). */
	static void bilhete(Level mundo, BlockPos onde, boolean tem) {
		for (BlockPos metade : new BlockPos[] { onde, onde.above() }) {
			final BlockState estado = mundo.getBlockState(metade);
			if (estado.is(ESPANTALHO) && estado.getValue(BILHETE) != tem)
				mundo.setBlock(metade, estado.setValue(BILHETE, tem), UPDATE_CLIENTS);
		}
	}
}
