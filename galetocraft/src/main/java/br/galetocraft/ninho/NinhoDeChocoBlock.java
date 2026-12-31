package br.galetocraft.ninho;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.registro.ModItens;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O ninho de choco: um caixote de feira com palha, onde um casal põe o ovo. O ovo é da pessoa ({@link Ninhada}), e não do bloco:
 * quebrar o ninho não o perde. O desenho sai de ferramentas/gerar_ninho.py; o ovo quem desenha é o cliente.
 */
public final class NinhoDeChocoBlock extends Block implements EntityBlock {
	/** O que serve para ver o ovo contra a luz. */
	private static final TagKey<Item> CONTRALUZ = TagKey.create(Registries.ITEM, GaletocraftMod.id("contraluz"));
	private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 7, 15);

	// depois da forma: o jogo a pergunta assim que o bloco nasce
	public static final NinhoDeChocoBlock BLOCO = ModBlocos.registrar("ninho_de_choco", NinhoDeChocoBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
			.strength(0.8f).sound(SoundType.WOOD).noOcclusion().ignitedByLava().pushReaction(PushReaction.BLOCK), ModBlocos.comDica("ninho_de_choco"));

	private NinhoDeChocoBlock(BlockBehaviour.Properties propriedades) {
		super(propriedades);
	}

	public static void registrar() {
		NinhoMemoria.registrar(BLOCO);
		Anilha.registrar();
		OvoItem.registrar();
		Surpresas.registrar();
		Pio.registrar();
		Ninhada.registrar();
		Familias.registrar();
		Choca.registrar();
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA;
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return mundo.getBlockState(onde.below()).isFaceSturdy(mundo, onde.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess ticks, BlockPos onde, Direction lado, BlockPos doVizinho, BlockState vizinho,
			RandomSource sorte) {
		return lado == Direction.DOWN && !canSurvive(estado, mundo, onde) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(estado, mundo, ticks, onde, lado, doVizinho, vizinho, sorte);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new NinhoMemoria(onde, estado);
	}

	/** Quem põe o ninho é o dono dele. Se ele tem um ovo guardado, o ovo já vai para lá. */
	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof NinhoMemoria ninho) {
			ninho.tomarPosse(jogador);
			Ninhada.acomodar(jogador, ninho);
		}
	}

	/** Com um ovo na mão, ele vai para a palha; com uma lanterna, no escuro, vê-se dentro do que está lá. */
	@Override
	protected InteractionResult useItemOn(ItemStack pilha, BlockState estado, Level mundo, BlockPos onde, Player quem, InteractionHand mao, BlockHitResult mira) {
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof NinhoMemoria ninho) {
			if (pilha.is(OvoItem.ITEM)) {
				Ninhada.porDaMao(jogador, ninho, pilha);
				return InteractionResult.SUCCESS;
			}
			if (pilha.is(ModItens.BOLSA_QUENTE)) {
				Ninhada.esquentar(jogador, ninho, pilha);
				return InteractionResult.SUCCESS;
			}
			if (pilha.is(CONTRALUZ) && Ninhada.contraluz(jogador, ninho))
				return InteractionResult.SUCCESS;
		}
		return super.useItemOn(pilha, estado, mundo, onde, quem, mao, mira);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof NinhoMemoria ninho)
			Ninhada.tocar(jogador, ninho);
		return InteractionResult.SUCCESS;
	}
}
