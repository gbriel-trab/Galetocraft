package br.galetocraft.trabalho.base;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.trabalho.obra.Prancheta;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Os postos da base e o cocho: blocos, memórias e a tela que quase todos dividem (a da prancheta é outra). */
public final class PostosDaBase {
	/** O que o cocho aceita, e as pedras que a pedreira sabe fazer brotar. */
	public static final TagKey<Item> COMIDA = TagKey.create(Registries.ITEM, GaletocraftMod.id("comida_de_galeto")),
			PEDRAS = TagKey.create(Registries.ITEM, GaletocraftMod.id("amostra_da_pedreira"));

	public static PostoBlock PEDREIRA, TOCO, ESTACA, BICA, FOLE, DINAMO, PESQUEIRO, COCHO, PRANCHETA;

	private static final Map<String, BlockEntityType<?>> MEMORIAS = new HashMap<>();

	private PostosDaBase() {}

	public static void registrar() {
		PEDREIRA = posto("pedreira", PostoBlock.ComFase::new, Pedreira::new, forma(0, 0, 1, 16, 14, 15), PostoBlock.madeira(SoundType.STONE).mapColor(MapColor.STONE));
		TOCO = posto("toco", PostoBlock.ComFase::new, Toco::new, forma(1, 0, 1, 15, 9, 15), PostoBlock.madeira(SoundType.WOOD));
		ESTACA = posto("estaca", PostoBlock::new, Estaca::new, forma(4, 0, 4, 12, 16, 12), PostoBlock.madeira(SoundType.WOOD));
		BICA = posto("bica", PostoBlock.ComLuz::new, Bica::new, forma(2, 0, 1, 14, 14, 15), PostoBlock.madeira(SoundType.BAMBOO_WOOD).mapColor(MapColor.PLANT));
		FOLE = posto("fole", PostoBlock.ComLuz::new, Fole::new, forma(1, 0, 1, 15, 12, 15), PostoBlock.madeira(SoundType.WOOD).lightLevel(s -> s.getValue(PostoBlock.ACESO) ? 9 : 0));
		DINAMO = posto("dinamo", PostoBlock.ComLuz::new, Dinamo::new, forma(1, 0, 2, 15, 16, 14),
				PostoBlock.madeira(SoundType.COPPER).mapColor(MapColor.COLOR_ORANGE).lightLevel(s -> s.getValue(PostoBlock.ACESO) ? 7 : 0));
		PESQUEIRO = posto("pesqueiro", PostoBlock::new, Pesqueiro::new, forma(1, 0, 1, 15, 10, 15), PostoBlock.madeira(SoundType.WOOD));
		COCHO = posto("cocho", PostoBlock.ComFase::new, Cocho::new, forma(0, 0, 3, 16, 9, 13), PostoBlock.madeira(SoundType.WOOD));
		PRANCHETA = posto("prancheta", PostoBlock::new, Prancheta::new, forma(1, 0, 2, 15, 15, 14), PostoBlock.madeira(SoundType.WOOD));
		PostoMenu.tipo = Registry.register(BuiltInRegistries.MENU, GaletocraftMod.id("posto"), new ExtendedScreenHandlerType<>(PostoMenu::new, PostoMenu.Abertura.CODEC));
	}

	@FunctionalInterface
	private interface Fabrica {
		PostoBlock fazer(BlockBehaviour.Properties propriedades, VoxelShape desenho, FabricBlockEntityTypeBuilder.Factory<?> memoria);
	}

	private static <T extends BlockEntity> PostoBlock posto(String nome, Fabrica bloco, FabricBlockEntityTypeBuilder.Factory<T> memoria, VoxelShape desenho,
			BlockBehaviour.Properties propriedades) {
		final PostoBlock b = ModBlocos.registrar(nome, p -> bloco.fazer(p, desenho, memoria), propriedades, ModBlocos.comDica(nome));
		MEMORIAS.put(nome, ModBlocos.memoria(nome, memoria, b));
		return b;
	}

	/** Uma caixa em pontos de 1/16 de bloco, com o bloco virado para o norte. */
	private static VoxelShape forma(double x1, double y1, double z1, double x2, double y2, double z2) {
		return Shapes.box(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16);
	}

	public static BlockEntityType<?> memoria(String nome) {
		return MEMORIAS.get(nome);
	}

	/** O nome de um posto nos textos e nos dados: o do bloco dele. */
	static String nome(PostoMemoria posto) {
		return BuiltInRegistries.BLOCK.getKey(posto.getBlockState().getBlock()).getPath();
	}

	/** Todos os blocos, na ordem em que aparecem para o jogador. */
	public static List<Block> todos() {
		return List.of(PEDREIRA, TOCO, ESTACA, BICA, FOLE, DINAMO, PESQUEIRO, COCHO, PRANCHETA);
	}
}
