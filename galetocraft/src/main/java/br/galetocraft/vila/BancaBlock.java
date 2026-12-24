package br.galetocraft.vila;

import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O balcão de quem vende. A frente olha para o freguês e a pessoa fica no bloco de trás. Fora de hora ele fica coberto por um
 * pano. A mercadoria passa da altura do bloco: o de cima tem de ficar livre.
 */
public final class BancaBlock extends LugarBlock {
	static BancaBlock BANCA;
	public static final EnumProperty<Oficio> OFICIO = EnumProperty.create("oficio", Oficio.class, o -> o != Oficio.MORADOR);
	public static final BooleanProperty ABERTA = BooleanProperty.create("aberta");
	private static final VoxelShape FORMA = box(0, 0, 0, 16, 15, 16);

	/** Quem cuida do clique numa banca é o comércio. */
	@FunctionalInterface
	public interface Atendimento {
		/**
		 * @param banca  o lugar do balcão, que dá nome à loja
		 * @param estilo o estilo da vila; vazio = a banca está fora de uma vila
		 * @param vila   o meio da praça; null = fora de uma vila
		 * @param pessoa quem está no balcão; null = já se recolheu, e atende pela janela
		 */
		void atender(ServerPlayer jogador, Oficio oficio, int corpo, Component nome, BlockPos banca, String estilo, @Nullable BlockPos vila, @Nullable PovoEntity pessoa);
	}

	public static Atendimento atendimento = (jogador, oficio, corpo, nome, banca, estilo, vila, pessoa) -> {
		if (pessoa != null)
			PovoEntity.aoClicar.accept(jogador, pessoa);
		else
			jogador.displayClientMessage(Textos.t("vila.banca.fechada", oficio.nome(), DadosDaVila.hora(DadosDaVila.horario(oficio).abre())), true);
	};

	BancaBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(OFICIO, Oficio.BODEGA).setValue(ABERTA, false));
	}

	static Properties jeito() {
		return daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD).lightLevel(BancaBlock::luz);
	}

	private static int luz(BlockState estado) {
		return switch (estado.getValue(OFICIO)) {
			case FERRARIA -> estado.getValue(ABERTA) ? 9 : 3;
			case GARIMPO, MASCATE -> estado.getValue(ABERTA) ? 12 : 0;
			case BENZEDEIRA -> estado.getValue(ABERTA) ? 7 : 0;
			default -> 0;
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(OFICIO, ABERTA);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA;
	}

	/** Onde fica quem vende: no bloco de trás. */
	public static BlockPos posto(BlockPos banca, BlockState estado) {
		return banca.relative(estado.getValue(FACING).getOpposite());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof LugarMemoria banca)
			banca.atender(jogador);
		return InteractionResult.SUCCESS;
	}
}
