package br.galetocraft.trabalho;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.LockCode;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Os baús em volta de um lugar: guardar neles e tirar deles, como quem arruma a casa (junta com o que já tem igual). */
public final class Baus {
	/** Quantas vezes se passa por todos os baús para guardar uma coisa ({@link #vez}). */
	private static final int VOLTAS = 5;
	/** As famílias (tags/item/familia), da mais miúda para a maior: peixe também é comida, mas um peixe na moldura quer dizer peixe. */
	static final List<String> FAMILIAS = List.of("penas", "peixe", "roca", "minerios", "madeira", "terra", "pedras", "comida");
	private static final List<TagKey<Item>> TAGS = FAMILIAS.stream().map(f -> TagKey.create(Registries.ITEM, GaletocraftMod.id("familia/" + f))).toList();

	private Baus() {}

	/** É lugar de guardar coisa (baú, barril, caixa) e não uma máquina? Baú de tesouro que ninguém abriu não conta. */
	public static boolean serve(@Nullable BlockEntity b) {
		return (b instanceof ChestBlockEntity || b instanceof BarrelBlockEntity || b instanceof ShulkerBoxBlockEntity)
				&& !(b instanceof RandomizableContainer r && r.getLootTable() != null);
	}

	/** Os baús até {@code raio} blocos para os lados e {@code altura} para cima e para baixo, do mais perto para o mais longe. */
	public static List<BlockPos> perto(ServerLevel mundo, BlockPos centro, int raio, int altura) {
		final Map<BlockPos, ItemStack> etiquetas = etiquetas(mundo, new AABB(centro).inflate(raio + 2, altura + 2, raio + 2));
		return achar(mundo, centro, raio, altura, Baus::serve).stream().filter(p -> !(etiqueta(mundo, etiquetas, p) instanceof ItemStack s && s.isEmpty())).toList();
	}

	// ---------------------------------------------------------------- a moldura no baú

	/** As molduras desta área, pelo bloco em que estão penduradas. Duas no mesmo baú: vale a que tem alguma coisa dentro. */
	private static Map<BlockPos, ItemStack> etiquetas(ServerLevel mundo, AABB area) {
		final Map<BlockPos, ItemStack> l = new HashMap<>();
		for (ItemFrame m : mundo.getEntitiesOfClass(ItemFrame.class, area))
			l.merge(m.getPos().relative(m.getDirection().getOpposite()), m.getItem(), (a, b) -> a.isEmpty() ? b : a);
		return l;
	}

	/** O que há na moldura deste baú, de qualquer um dos dois lados de um baú duplo: null = não tem moldura; vazio = ninguém mexe nele. */
	private static @Nullable ItemStack etiqueta(ServerLevel mundo, Map<BlockPos, ItemStack> etiquetas, BlockPos p) {
		final ItemStack aqui = etiquetas.get(p);
		final BlockPos par = aqui != null && !aqui.isEmpty() || etiquetas.isEmpty() ? null : outroLado(mundo, p);
		final ItemStack la = par == null ? null : etiquetas.get(par);
		return la == null ? aqui : la;
	}

	/** A família mais miúda em que isto entra (null = nenhuma). */
	private static @Nullable TagKey<Item> familia(ItemStack oque) {
		for (TagKey<Item> t : TAGS)
			if (oque.is(t))
				return t;
		return null;
	}

	/** Quanto o baú com esta moldura quer isto: 0 = é o mesmo item ou a mesma família; 1 = a família dele também aceita (peixe no baú da comida); 2 = não é dali. */
	public static int quer(ItemStack etiqueta, ItemStack oque) {
		final TagKey<Item> dela = familia(etiqueta);
		return ItemStack.isSameItem(etiqueta, oque) || dela != null && dela == familia(oque) ? 0 : dela != null && oque.is(dela) ? 1 : 2;
	}

	/** Em que volta este baú recebe isto: o da moldura certa, o da moldura que aceita, o que já tem igual, um sem moldura e, se não houver outro, o de outra coisa. */
	private static int vez(@Nullable ItemStack etiqueta, Container c, ItemStack oque) {
		if (etiqueta == null)
			return tem(c, oque) ? 2 : 3;
		final int quer = quer(etiqueta, oque);
		return quer == 2 ? 4 : quer;
	}

	/** Uma coisa no baú errado: está num sem moldura, e há um com a moldura dela e com lugar. */
	public record ForaDoLugar(BlockPos onde, ItemStack oque, BlockPos certo) {}

	/** A primeira coisa por arrumar nestes baús, ou null se está tudo no lugar (ou ninguém pôs moldura nenhuma). */
	public static @Nullable ForaDoLugar arrumar(ServerLevel mundo, List<BlockPos> baus, Predicate<BlockPos> deixa) {
		final Map<BlockPos, ItemStack> etiquetas = baus.isEmpty() ? Map.of() : etiquetas(mundo, emVolta(baus));
		final List<BlockPos> certos = etiquetas.isEmpty() ? List.of() : baus.stream().filter(p -> etiqueta(mundo, etiquetas, p) != null).toList();
		if (certos.isEmpty())
			return null;
		for (BlockPos p : baus) {
			final Container c = certos.contains(p) || !deixa.test(p) ? null : dentro(mundo, p);
			for (int i = 0; c != null && i < c.getContainerSize(); i++) {
				final ItemStack s = c.getItem(i);
				for (int quer = 0; quer < 2 && !s.isEmpty(); quer++)
					for (BlockPos certo : certos)
						if (quer(etiqueta(mundo, etiquetas, certo), s) == quer && cabe(dentro(mundo, certo), s))
							return new ForaDoLugar(p, s, certo);
			}
		}
		return null;
	}

	private static AABB emVolta(List<BlockPos> baus) {
		AABB a = new AABB(baus.getFirst());
		for (BlockPos p : baus)
			a = a.minmax(new AABB(p));
		return a.inflate(2);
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
	 * Guarda isto: primeiro no baú com a moldura certa, depois onde já há igual e, se {@code soOndeTem} é falso, no primeiro lugar vazio. Devolve o que não coube
	 * (vazio = coube tudo). A pilha recebida não muda.
	 */
	public static ItemStack guardar(ServerLevel mundo, List<BlockPos> baus, ItemStack oque, boolean soOndeTem) {
		final ItemStack resto = oque.copy();
		final Map<BlockPos, ItemStack> etiquetas = baus.size() < 2 ? Map.of() : etiquetas(mundo, emVolta(baus)); // um só: foi a pessoa que escolheu
		for (int volta = 0; volta < VOLTAS && !resto.isEmpty(); volta++)
			for (BlockPos p : baus) {
				final Container c = dentro(mundo, p);
				if (c == null || vez(etiqueta(mundo, etiquetas, p), c, resto) != volta || soOndeTem && !tem(c, resto))
					continue;
				guardar(c, resto);
				if (resto.isEmpty())
					break;
			}
		return resto;
	}

	/** Para que baú esta pilha iria primeiro ({@link #guardar}), ou null se não cabe nem um em nenhum. */
	public static @Nullable BlockPos ondeCabe(ServerLevel mundo, List<BlockPos> baus, ItemStack oque) {
		final Map<BlockPos, ItemStack> etiquetas = baus.size() < 2 ? Map.of() : etiquetas(mundo, emVolta(baus));
		for (int volta = 0; volta < VOLTAS; volta++)
			for (BlockPos p : baus) {
				final Container c = dentro(mundo, p);
				if (c != null && vez(etiqueta(mundo, etiquetas, p), c, oque) == volta && cabe(c, oque))
					return p;
			}
		return null;
	}

	private static boolean cabe(@Nullable Container c, ItemStack oque) {
		for (int i = 0; c != null && i < c.getContainerSize(); i++)
			if (c.canPlaceItem(i, oque) && (c.getItem(i).isEmpty() || ItemStack.isSameItemSameComponents(c.getItem(i), oque)
					&& c.getItem(i).getCount() < Math.min(c.getMaxStackSize(oque), oque.getMaxStackSize())))
				return true;
		return false;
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
			if (outroLado(mundo, p) instanceof BlockPos par)
				vistos.add(par);
		}
		return l;
	}

	/** A outra metade de um baú duplo (null = não é um). */
	private static @Nullable BlockPos outroLado(ServerLevel mundo, BlockPos p) {
		final BlockState estado = mundo.getBlockState(p);
		return estado.getBlock() instanceof ChestBlock && estado.getValue(ChestBlock.TYPE) != ChestType.SINGLE ? p.relative(ChestBlock.getConnectedDirection(estado)) : null;
	}
}
