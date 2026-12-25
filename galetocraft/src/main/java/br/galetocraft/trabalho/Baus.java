package br.galetocraft.trabalho;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.LockCode;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** Os baús em volta de um lugar: guardar neles e tirar deles, como quem arruma a casa (junta com o que já tem igual). */
public final class Baus {
	private Baus() {}

	/** É lugar de guardar coisa (baú, barril, caixa) e não uma máquina? Baú de tesouro que ninguém abriu não conta. */
	public static boolean serve(@Nullable BlockEntity b) {
		return (b instanceof ChestBlockEntity || b instanceof BarrelBlockEntity || b instanceof ShulkerBoxBlockEntity)
				&& !(b instanceof RandomizableContainer r && r.getLootTable() != null);
	}

	/** Os baús até {@code raio} blocos para os lados e {@code altura} para cima e para baixo, do mais perto para o mais longe. */
	public static List<BlockPos> perto(ServerLevel mundo, BlockPos centro, int raio, int altura) {
		return achar(mundo, centro, raio, altura, Baus::serve);
	}

	/** Onde estão os blocos com memória destes, já carregados, do mais perto para o mais longe. */
	public static List<BlockPos> achar(ServerLevel mundo, BlockPos centro, int raio, int altura, Predicate<BlockEntity> quais) {
		final List<BlockPos> achados = new ArrayList<>();
		for (int cx = SectionPos.blockToSectionCoord(centro.getX() - raio); cx <= SectionPos.blockToSectionCoord(centro.getX() + raio); cx++)
			for (int cz = SectionPos.blockToSectionCoord(centro.getZ() - raio); cz <= SectionPos.blockToSectionCoord(centro.getZ() + raio); cz++) {
				final LevelChunk pedaco = mundo.getChunkSource().getChunkNow(cx, cz);
				if (pedaco == null)
					continue;
				for (BlockEntity b : pedaco.getBlockEntities().values()) {
					final BlockPos p = b.getBlockPos();
					if (Math.abs(p.getX() - centro.getX()) <= raio && Math.abs(p.getZ() - centro.getZ()) <= raio && Math.abs(p.getY() - centro.getY()) <= altura
							&& !b.isRemoved() && quais.test(b))
						achados.add(p);
				}
			}
		achados.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(centro)).thenComparing(Comparator.naturalOrder()));
		return achados;
	}

	/** O que há dentro (um baú duplo é um só), ou null se o baú não está mais lá. */
	private static Container dentro(ServerLevel mundo, BlockPos p) {
		return mundo.isLoaded(p) && mundo.getBlockEntity(p) instanceof BlockEntity b && serve(b) ? HopperBlockEntity.getContainerAt(mundo, p) : null;
	}

	/**
	 * Guarda isto: primeiro onde já há igual e, se {@code soOndeTem} é falso, no primeiro lugar vazio. Devolve o que não coube
	 * (vazio = coube tudo). A pilha recebida não muda.
	 */
	public static ItemStack guardar(ServerLevel mundo, List<BlockPos> baus, ItemStack oque, boolean soOndeTem) {
		final ItemStack resto = oque.copy();
		for (int volta = 0; volta < (soOndeTem ? 1 : 2) && !resto.isEmpty(); volta++)
			for (BlockPos p : baus) {
				final Container c = dentro(mundo, p);
				if (c == null || volta == 0 && !tem(c, resto))
					continue;
				guardar(c, resto);
				if (resto.isEmpty())
					break;
			}
		return resto;
	}

	/** Para que baú esta pilha iria primeiro ({@link #guardar}), ou null se não cabe nem um em nenhum. */
	public static @Nullable BlockPos ondeCabe(ServerLevel mundo, List<BlockPos> baus, ItemStack oque) {
		for (int volta = 0; volta < 2; volta++)
			for (BlockPos p : baus) {
				final Container c = dentro(mundo, p);
				if (c == null || volta == 0 && !tem(c, oque))
					continue;
				for (int i = 0; i < c.getContainerSize(); i++)
					if (c.canPlaceItem(i, oque) && (c.getItem(i).isEmpty() || ItemStack.isSameItemSameComponents(c.getItem(i), oque)
							&& c.getItem(i).getCount() < Math.min(c.getMaxStackSize(oque), oque.getMaxStackSize())))
						return p;
			}
		return null;
	}

	private static boolean tem(Container c, ItemStack igual) {
		return c.hasAnyMatching(i -> ItemStack.isSameItemSameComponents(i, igual));
	}

	/** Junta esta pilha ao que há neste baú ou caixa; o que não cabe fica nela. */
	public static void guardar(Container c, ItemStack resto) {
		final int antes = resto.getCount();
		for (int i = 0; i < c.getContainerSize() && !resto.isEmpty(); i++) {
			final ItemStack ali = c.getItem(i);
			if (!ali.isEmpty() && ItemStack.isSameItemSameComponents(ali, resto) && c.canPlaceItem(i, resto)) {
				final int cabe = Math.min(resto.getCount(), Math.min(c.getMaxStackSize(ali), ali.getMaxStackSize()) - ali.getCount());
				if (cabe > 0) {
					ali.grow(cabe);
					resto.shrink(cabe);
				}
			}
		}
		for (int i = 0; i < c.getContainerSize() && !resto.isEmpty(); i++)
			if (c.getItem(i).isEmpty() && c.canPlaceItem(i, resto))
				c.setItem(i, resto.split(Math.min(c.getMaxStackSize(resto), resto.getMaxStackSize())));
		if (resto.getCount() != antes)
			c.setChanged();
	}

	/** Olha cada pilha de cada baú, sem mexer em nada. */
	public static void olhar(ServerLevel mundo, List<BlockPos> baus, Consumer<ItemStack> quem) {
		for (Container c : semRepetir(mundo, baus))
			for (int i = 0; i < c.getContainerSize(); i++)
				if (!c.getItem(i).isEmpty())
					quem.accept(c.getItem(i));
	}

	/** Quantos destes há ao todo. */
	public static int contar(ServerLevel mundo, List<BlockPos> baus, Predicate<ItemStack> quais) {
		int n = 0;
		for (Container c : semRepetir(mundo, baus))
			for (int i = 0; i < c.getContainerSize(); i++)
				if (quais.test(c.getItem(i)))
					n += c.getItem(i).getCount();
		return n;
	}

	/** Tira até {@code quantos} destes e devolve as pilhas tiradas. */
	public static List<ItemStack> tirar(ServerLevel mundo, List<BlockPos> baus, Predicate<ItemStack> quais, int quantos) {
		final List<ItemStack> tirei = new ArrayList<>();
		int falta = quantos;
		for (Container c : semRepetir(mundo, baus))
			for (int i = 0; i < c.getContainerSize() && falta > 0; i++)
				if (!c.getItem(i).isEmpty() && quais.test(c.getItem(i))) {
					final ItemStack s = c.removeItem(i, falta);
					falta -= s.getCount();
					tirei.add(s);
					c.setChanged();
				}
		return tirei;
	}

	/** Cada baú uma vez: as duas metades de um baú duplo dão o mesmo conteúdo. */
	private static List<Container> semRepetir(ServerLevel mundo, List<BlockPos> baus) {
		final List<Container> l = new ArrayList<>();
		final List<BlockPos> vistos = new ArrayList<>();
		for (BlockPos p : baus) {
			final Container c = dentro(mundo, p);
			if (c == null || vistos.contains(p))
				continue;
			l.add(c);
			vistos.add(p);
			final var estado = mundo.getBlockState(p);
			if (estado.getBlock() instanceof net.minecraft.world.level.block.ChestBlock
					&& estado.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE)
				vistos.add(p.relative(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(estado)));
		}
		return l;
	}
}
