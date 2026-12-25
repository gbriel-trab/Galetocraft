package br.galetocraft.trabalho;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/** A roça vista por quem trabalha nela: o que já está no ponto, colher deixando replantado, plantar, regar e fazer crescer. */
public final class Roca {
	private Roca() {}

	/** Está no ponto de colher: planta de idade cheia, fruta na moita ou no cipó, abóbora ou melancia no pé, cana, cacto e bambu acima do primeiro gomo. */
	public static boolean madura(BlockGetter mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		return switch (s.getBlock()) {
			case CropBlock c -> c.isMaxAge(s);
			case NetherWartBlock v -> s.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
			case CocoaBlock c -> s.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
			case SweetBerryBushBlock m -> s.getValue(SweetBerryBushBlock.AGE) >= SweetBerryBushBlock.MAX_AGE;
			case SugarCaneBlock c -> segundoGomo(mundo, p, s);
			case CactusBlock c -> segundoGomo(mundo, p, s);
			case BambooStalkBlock b -> segundoGomo(mundo, p, s);
			default -> CaveVines.hasGlowBerries(s) || (s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN)) && noPe(mundo, p);
		};
	}

	/** É o gomo logo acima do pé: tirando deste para cima, a planta cresce de novo. */
	private static boolean segundoGomo(BlockGetter mundo, BlockPos p, BlockState s) {
		return mundo.getBlockState(p.below()).is(s.getBlock()) && !mundo.getBlockState(p.below(2)).is(s.getBlock());
	}

	/** Há um pé de abóbora ou de melancia segurando esta fruta. */
	private static boolean noPe(BlockGetter mundo, BlockPos p) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			final BlockState s = mundo.getBlockState(p.relative(d));
			if (s.getBlock() instanceof AttachedStemBlock && s.getValue(AttachedStemBlock.FACING) == d.getOpposite())
				return true;
		}
		return false;
	}

	/**
	 * Colhe o que está {@link #madura} e deixa a planta começando de novo, com uma semente tirada do que deu. Devolve a colheita, ou
	 * null se não era hora ou se o dono não pode mexer ali.
	 */
	public static @Nullable List<ItemStack> colher(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack ferramenta, @Nullable Entity galeto) {
		if (!madura(mundo, p) || !Maos.pode(mundo, quem, p))
			return null;
		final BlockState s = mundo.getBlockState(p);
		final Block b = s.getBlock();
		if (b instanceof SugarCaneBlock || b instanceof CactusBlock || b instanceof BambooStalkBlock) {
			BlockPos topo = p;
			while (mundo.getBlockState(topo.above()).is(b))
				topo = topo.above();
			final List<ItemStack> tudo = new ArrayList<>();
			for (; topo.getY() >= p.getY(); topo = topo.below()) {
				final List<ItemStack> um = Maos.quebrar(mundo, quem, topo, ferramenta, galeto);
				if (um == null)
					break;
				tudo.addAll(um);
			}
			return tudo.isEmpty() ? null : tudo;
		}
		if (s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN))
			return Maos.quebrar(mundo, quem, p, ferramenta, galeto);
		if (b instanceof SweetBerryBushBlock)
			return daMoita(mundo, p, s, s.setValue(SweetBerryBushBlock.AGE, 1), BuiltInLootTables.HARVEST_SWEET_BERRY_BUSH, quem);
		if (CaveVines.hasGlowBerries(s))
			return daMoita(mundo, p, s, s.setValue(CaveVines.BERRIES, false), BuiltInLootTables.HARVEST_CAVE_VINE, quem);
		if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(mundo, quem, p, s, null)) {
			PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(mundo, quem, p, s, null);
			return null;
		}
		final List<ItemStack> deu = new ArrayList<>(Block.getDrops(s, mundo, p, null, quem, ferramenta));
		final BlockState muda = switch (b) {
			case CropBlock c -> c.getStateForAge(0);
			case NetherWartBlock v -> s.setValue(NetherWartBlock.AGE, 0);
			default -> s.setValue(CocoaBlock.AGE, 0);
		};
		final ItemStack semente = s.getCloneItemStack(mundo, p, false);
		for (ItemStack i : deu)
			if (i.is(semente.getItem())) {
				i.shrink(1);
				break;
			}
		deu.removeIf(ItemStack::isEmpty);
		mundo.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(s));
		mundo.setBlock(p, muda, Block.UPDATE_ALL);
		PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(mundo, quem, p, s, null);
		return deu;
	}

	private static List<ItemStack> daMoita(ServerLevel mundo, BlockPos p, BlockState s, BlockState depois, ResourceKey<LootTable> tabela, ServerPlayer quem) {
		final List<ItemStack> deu = mundo.getServer().reloadableRegistries().getLootTable(tabela).getRandomItems(new LootParams.Builder(mundo)
				.withParameter(LootContextParams.BLOCK_STATE, s).withOptionalParameter(LootContextParams.INTERACTING_ENTITY, quem).create(LootContextParamSets.BLOCK_INTERACT));
		mundo.playSound(null, p, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8f + mundo.getRandom().nextFloat() * 0.4f);
		mundo.setBlock(p, depois, Block.UPDATE_ALL);
		return deu;
	}

	/** Dá para plantar isto? */
	public static boolean ehSemente(ItemStack i) {
		return i.getItem() instanceof BlockItem b && (b.getBlock() instanceof CropBlock || b.getBlock() instanceof StemBlock || b.getBlock() instanceof NetherWartBlock);
	}

	/** Planta uma destas aqui, se a terra serve e o lugar está vazio. Quem chama gasta a semente. */
	public static boolean plantar(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack semente) {
		if (!ehSemente(semente) || !mundo.getBlockState(p).isAir() || !Maos.pode(mundo, quem, p))
			return false;
		final BlockState muda = ((BlockItem) semente.getItem()).getBlock().defaultBlockState();
		if (!muda.canSurvive(mundo, p) || !mundo.setBlock(p, muda, Block.UPDATE_ALL))
			return false;
		mundo.playSound(null, p, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8f, 1);
		return true;
	}

	/** Molha esta terra arada. False se não é terra arada ou se já estava bem molhada. */
	public static boolean regar(ServerLevel mundo, BlockPos terra) {
		final BlockState s = mundo.getBlockState(terra);
		return s.getBlock() instanceof FarmBlock && s.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE
				&& mundo.setBlock(terra, s.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
	}

	/** É planta de roça ou de pomar, crescida ou não. */
	public static boolean planta(BlockState s) {
		return s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof NetherWartBlock
				|| s.getBlock() instanceof CocoaBlock || s.getBlock() instanceof SweetBerryBushBlock || s.getBlock() instanceof SugarCaneBlock || s.getBlock() instanceof CactusBlock
				|| s.getBlock() instanceof BambooStalkBlock || s.getBlock() instanceof SaplingBlock || s.getBlock() instanceof CaveVines;
	}

	/** É planta que ainda cresce sozinha, e por isso cresce mais depressa com ajuda. */
	public static boolean cresce(BlockState s) {
		return s.isRandomlyTicking() && planta(s);
	}

	/** Dá a esta planta mais uma vez de crescer, como as que o jogo já dá de tempos em tempos. */
	public static void ajudarACrescer(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		if (cresce(s))
			s.randomTick(mundo, p, mundo.getRandom());
	}
}
