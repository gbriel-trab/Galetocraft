package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Colhe tudo o que está maduro em volta e deixa plantado de novo. */
final class Plantio implements Ordem {
	/** Quantos andares para cima e para baixo a mesma roça sobe e desce. */
	private static final int ANDARES = 2;

	@Override
	public Talento talento() {
		return Talento.PLANTIO;
	}

	/** Os lugares da roça em volta deste, até este raio, do mais perto para o mais longe. */
	static List<BlockPos> emVolta(BlockPos meio, int raio, Predicate<BlockPos> quais) {
		final List<BlockPos> l = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-raio, -ANDARES, -raio), meio.offset(raio, ANDARES, raio)))
			if (quais.test(p))
				l.add(p.immutable());
		l.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(meio)).thenComparing(Comparator.naturalOrder()));
		return l;
	}

	/** O lugar da planta: o próprio alvo ou, se a pessoa olha para a terra dela, em cima. Null = isto não é roça. */
	static @Nullable BlockPos naRoca(BlockGetter mundo, BlockPos alvo) {
		if (Roca.planta(mundo.getBlockState(alvo)) || Roca.madura(mundo, alvo))
			return alvo;
		return Roca.planta(mundo.getBlockState(alvo.above())) ? alvo.above() : null;
	}

	/** Moita e cipó de fruta: a pessoa colhe com um clique, e a planta fica. */
	static boolean seColheComAMao(BlockState s) {
		return s.getBlock() instanceof SweetBerryBushBlock || s.getBlock() instanceof CaveVines;
	}

	/** Isto que a pessoa acabou de tirar daqui estava no ponto? O lugar já está vazio: o que diz é o que sobrou em volta. */
	static boolean eraMadura(BlockGetter mundo, BlockPos p, BlockState s) {
		return switch (s.getBlock()) {
			case CropBlock c -> c.isMaxAge(s);
			case NetherWartBlock v -> s.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
			case CocoaBlock c -> s.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
			case SweetBerryBushBlock m -> s.getValue(SweetBerryBushBlock.AGE) >= SweetBerryBushBlock.MAX_AGE;
			case SugarCaneBlock c -> mundo.getBlockState(p.below()).is(c);
			case CactusBlock c -> mundo.getBlockState(p.below()).is(c);
			case BambooStalkBlock b -> mundo.getBlockState(p.below()).is(b);
			default -> CaveVines.hasGlowBerries(s) || (s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN))
					&& Direction.Plane.HORIZONTAL.stream().anyMatch(d -> mundo.getBlockState(p.relative(d)).getBlock() instanceof StemBlock || mundo.getBlockState(p.relative(d)).getBlock() instanceof AttachedStemBlock);
		};
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		final BlockPos p = naRoca(quem.level(), alvo);
		return p != null && !emVolta(p, Medidas.de("colheita", 1), q -> Roca.madura(quem.level(), q)).isEmpty();
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		final BlockPos p = naRoca(quem.level(), alvo);
		return p == null ? null : colher(quem, galeto, p, Map.of());
	}

	/**
	 * @param quebradas as plantas maduras que a pessoa acabou de quebrar, para ele plantar de novo no lugar
	 */
	static @Nullable Tarefa colher(ServerPlayer quem, Guardado galeto, BlockPos meio, Map<BlockPos, BlockState> quebradas) {
		final List<BlockPos> lugares = emVolta(meio, Medidas.de("colheita", Talentos.nivel(galeto, Talento.PLANTIO)), p -> Roca.madura(quem.level(), p));
		quebradas.forEach((p, s) -> {
			if (Roca.ehSemente(s.getCloneItemStack(quem.level(), p, false)))
				lugares.add(p);
		});
		return lugares.isEmpty() ? null : new Colher(lugares, quebradas);
	}

	/** Ele acabou de plantar isto, no serviço de agora? Quem colhe junto com ele arranca a muda nova sem querer. */
	static boolean acabouDePlantar(@Nullable Tarefa agora, BlockPos p) {
		return agora instanceof Colher c && c.plantou.contains(p);
	}

	private static final class Colher extends Fila {
		private final Map<BlockPos, BlockState> quebradas;
		private final Set<BlockPos> plantou = new HashSet<>();

		Colher(List<BlockPos> lugares, Map<BlockPos, BlockState> quebradas) {
			super(lugares, Talento.PLANTIO);
			this.quebradas = quebradas;
		}

		@Override
		boolean serve(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			return Maos.pode(mundo, quem, p) && (Roca.madura(mundo, p) || quebradas.containsKey(p) && mundo.getBlockState(p).isAir());
		}

		@Override
		boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
			final BlockState quebrada = Roca.madura(mundo, p) ? null : quebradas.get(p);
			final List<ItemStack> deu = quebrada != null ? null : Roca.colher(mundo, quem, p, quem.getMainHandItem(), Companheiro.corpo(quem));
			if (deu != null)
				Companheiro.cair(quem, Vec3.atCenterOf(p), deu);
			else if (quebrada == null || !replantar(quem, mundo, p, quebrada.getCloneItemStack(mundo, p, false)))
				return false;
			plantou.add(p);
			return true;
		}
	}

	/** Planta de novo o que a pessoa quebrou: com uma semente da mochila ou com a que acabou de cair ali. */
	private static boolean replantar(ServerPlayer quem, ServerLevel mundo, BlockPos p, ItemStack semente) {
		if (semear(quem, mundo, p, i -> i.is(semente.getItem())))
			return true;
		final ItemEntity caiu = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2), i -> i.isAlive() && i.getItem().is(semente.getItem())).stream().findFirst().orElse(null);
		if (caiu == null && !quem.hasInfiniteMaterials() || !Roca.plantar(mundo, quem, p, semente))
			return false;
		if (caiu != null) {
			final ItemStack resto = caiu.getItem().copy();
			resto.shrink(1);
			caiu.setItem(resto);
			if (resto.isEmpty())
				caiu.discard();
		}
		return true;
	}

	/** Planta aqui a primeira semente destas que há na mochila, e a gasta. */
	private static boolean semear(ServerPlayer quem, ServerLevel mundo, BlockPos p, Predicate<ItemStack> qual) {
		final ItemStack s = semente(quem.getInventory(), i -> qual.test(i) && serveAqui(mundo, p, i));
		if (s.isEmpty() || !Roca.plantar(mundo, quem, p, s))
			return false;
		s.consume(1, quem);
		return true;
	}

	/** A da mão primeiro; depois, a primeira da mochila. */
	private static ItemStack semente(Inventory mochila, Predicate<ItemStack> qual) {
		if (qual.test(mochila.getSelectedItem()))
			return mochila.getSelectedItem();
		for (int i = 0; i < mochila.getContainerSize(); i++)
			if (qual.test(mochila.getItem(i)))
				return mochila.getItem(i);
		return ItemStack.EMPTY;
	}

	/** O que nasce na terra arada não nasce na areia das almas, e o contrário. */
	private static boolean serveAqui(BlockGetter mundo, BlockPos p, ItemStack i) {
		return Roca.ehSemente(i) && i.getItem() instanceof BlockItem b
				&& b.getBlock() instanceof NetherWartBlock == mundo.getBlockState(p.below()).is(Blocks.SOUL_SAND);
	}

	private static boolean vazia(BlockGetter mundo, BlockPos p) {
		final BlockState terra = mundo.getBlockState(p.below());
		return mundo.getBlockState(p).isAir() && (terra.getBlock() instanceof FarmBlock || terra.is(Blocks.SOUL_SAND));
	}

	/** Terra arada vazia: planta a semente que houver na mochila. */
	static final class Semear implements Ordem {
		@Override
		public Talento talento() {
			return Talento.PLANTIO;
		}

		@Override
		public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
			return vazia(quem.level(), alvo.above()) && !semente(quem.getInventory(), i -> serveAqui(quem.level(), alvo.above(), i)).isEmpty();
		}

		@Override
		public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
			return new Fila(emVolta(alvo.above(), Medidas.de("colheita", Talentos.nivel(galeto, Talento.PLANTIO)), p -> vazia(quem.level(), p)), Talento.PLANTIO) {
				@Override
				boolean serve(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
					return vazia(mundo, onde) && Maos.pode(mundo, p, onde) && !semente(p.getInventory(), i -> serveAqui(mundo, onde, i)).isEmpty();
				}

				@Override
				boolean fazer(ServerPlayer p, ServerLevel mundo, BlockPos onde) {
					return semear(p, mundo, onde, i -> true);
				}
			};
		}
	}
}
