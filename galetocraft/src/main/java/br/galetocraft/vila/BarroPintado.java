package br.galetocraft.vila;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;

/**
 * O barro pintado à mão das casas kassena: um bloco só, com muitos desenhos. O cortador de pedra faz qualquer um a partir de barro
 * compactado, e troca um pelo outro; quebrado, ele guarda o seu. A arte e a lista saem de {@code ferramentas/gerar_barro.py}.
 */
public final class BarroPintado extends Block implements ModBlocos.ComDesenhos {
	public enum Desenho implements StringRepresentable {
		DENTES, LOSANGOS, RAIOS, XADREZ, REDE, CUIAS, ASA, PEGADAS, RISCOS, BRANCO, PRETO, VERMELHO, RASCUNHO,
		// de quina a quina: lado a lado fazem triângulo e losango de qualquer tamanho
		PRETO_BAIXO_E, PRETO_BAIXO_D, PRETO_CIMA_E, PRETO_CIMA_D, PRETO_PONTA, PRETO_BICO,
		VERMELHO_BAIXO_E, VERMELHO_BAIXO_D, VERMELHO_CIMA_E, VERMELHO_CIMA_D, VERMELHO_PONTA, VERMELHO_BICO;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Desenho> DESENHO = EnumProperty.create("desenho", Desenho.class);
	public static BarroPintado BARRO;

	private BarroPintado(Properties propriedades) {
		super(propriedades);
		registerDefaultState(stateDefinition.any().setValue(DESENHO, Desenho.DENTES));
	}

	public static void registrar() {
		BARRO = ModBlocos.registrar("barro_pintado", BarroPintado::new, BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(1, 3).sound(SoundType.PACKED_MUD),
				ModBlocos.comDica("barro_pintado").component(DataComponents.BLOCK_STATE, marca(Desenho.DENTES)));
	}

	private static BlockItemStateProperties marca(Desenho desenho) {
		return BlockItemStateProperties.EMPTY.with(DESENHO, desenho);
	}

	private ItemStack item(Desenho desenho) {
		final ItemStack um = new ItemStack(this);
		um.set(DataComponents.BLOCK_STATE, marca(desenho));
		return um;
	}

	@Override
	public List<ItemStack> desenhos() {
		return Arrays.stream(Desenho.values()).map(this::item).toList();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
		b.add(DESENHO);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader mundo, BlockPos onde, BlockState estado, boolean comMemoria) {
		return item(estado.getValue(DESENHO));
	}
}
