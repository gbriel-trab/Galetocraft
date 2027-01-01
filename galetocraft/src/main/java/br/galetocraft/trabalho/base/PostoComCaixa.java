package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.trabalho.Baus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Um posto que dá alguma coisa: o que sai do trabalho fica nos nove espaços dele até alguém levar. O que não cabe espera do lado, sem
 * se perder, e enquanto houver isso o posto está cheio e para.
 */
public abstract class PostoComCaixa extends PostoDaBase implements Caixa {
	private final SimpleContainer caixa = new SimpleContainer(ESPACOS);
	private final SimpleContainer amostra = new SimpleContainer(1) {
		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public void setChanged() {
			super.setChanged();
			trocouAmostra();
		}
	};
	private final List<ItemStack> sobra = new ArrayList<>();
	/** A base tem quem carregue: o que se fez numa ausência já está nos baús quando alguém volta. */
	private boolean levam;
	private List<BlockPos> baus = List.of();

	protected PostoComCaixa(BlockEntityType<?> tipo, BlockPos onde, BlockState estado) {
		super(tipo, onde, estado);
	}

	/** O que falta para haver serviço, além de lugar para guardar o que ele dá. */
	protected abstract @Nullable Parado falta(ServerLevel mundo);

	@Override
	protected final @Nullable Parado impede(ServerLevel mundo) {
		return coube(mundo) ? falta(mundo) : Parado.CHEIO;
	}

	// ---------------------------------------------------------------- o que ele dá

	/** Guarda o que o serviço deu, sem perder nada. False se encheu. */
	protected final boolean guardar(ServerLevel mundo, List<ItemStack> deu) {
		deu.stream().filter(i -> !i.isEmpty()).forEach(sobra::add);
		setChanged();
		return coube(mundo);
	}

	/** Uma porção grande da mesma coisa, em pilhas do tamanho certo. */
	protected static List<ItemStack> pilhas(ItemStack oque, int quantos) {
		final List<ItemStack> l = new ArrayList<>();
		for (int falta = quantos; falta > 0; falta -= oque.getMaxStackSize())
			l.add(oque.copyWithCount(Math.min(falta, oque.getMaxStackSize())));
		return l;
	}

	private boolean coube(ServerLevel mundo) {
		if (sobra.isEmpty())
			return true;
		final List<BlockPos> onde = devendo() && !baus.isEmpty() ? baus : encostados(mundo);
		if (!onde.isEmpty())
			sobra.replaceAll(i -> Baus.guardar(mundo, onde, i, false));
		sobra.forEach(i -> Baus.guardar(caixa, i));
		sobra.removeIf(ItemStack::isEmpty);
		return sobra.isEmpty();
	}

	/** Os baús em que ele mesmo põe o que não lhe cabe, sem precisar de quem carregue. */
	protected List<BlockPos> encostados(ServerLevel mundo) {
		return List.of();
	}

	@Override
	protected void voltou(ServerLevel mundo, long ticks) {
		baus = levam && base() != null && mundo.getBlockEntity(base()) instanceof PoleiroMemoria p ? p.turma().baus(mundo) : List.of();
	}

	/** Na base deste posto há alguém que leva as coisas para os baús? */
	final void levam(boolean sim) {
		if (levam == sim)
			return;
		levam = sim;
		setChanged();
	}

	/** O que mais enche o posto e pode ir embora, com a quantidade que há (vazio = nada). */
	final ItemStack paraLevar() {
		ItemStack mais = ItemStack.EMPTY;
		int quantos = 0;
		for (ItemStack i : caixa.items)
			if (!i.isEmpty() && sobram(i) > quantos) {
				mais = i;
				quantos = sobram(i);
			}
		return mais.isEmpty() ? mais : mais.copyWithCount(quantos);
	}

	/**
	 * Manda embora até {@code quantos} destes: {@code guarda} recebe a pilha e devolve o que não coube, que volta para cá. Diz quantos
	 * foram.
	 */
	final int mandar(ItemStack igual, int quantos, UnaryOperator<ItemStack> guarda) {
		final int vai = Math.min(Math.min(quantos, igual.getMaxStackSize()), sobram(igual));
		int falta = vai;
		for (int i = 0; i < caixa.getContainerSize() && falta > 0; i++)
			if (ItemStack.isSameItemSameComponents(caixa.getItem(i), igual))
				falta -= caixa.removeItem(i, falta).getCount();
		if (vai <= falta)
			return 0;
		final ItemStack volta = guarda.apply(igual.copyWithCount(vai - falta));
		final int foram = vai - falta - volta.getCount();
		Baus.guardar(caixa, volta); // o lugar de onde saiu ainda está livre
		setChanged();
		return foram;
	}

	// ---------------------------------------------------------------- a caixa

	@Override
	public final SimpleContainer caixa() {
		return caixa;
	}

	@Override
	public boolean entra(ItemStack oque) {
		return false;
	}

	@Override
	public int sobram(ItemStack oque) {
		return caixa.items.stream().filter(i -> ItemStack.isSameItemSameComponents(i, oque)).mapToInt(ItemStack::getCount).sum();
	}

	final SimpleContainer lugarDaAmostra() {
		return amostra;
	}

	/** O que o dono pôs para dizer o que quer daqui (vazio = nada). Não se gasta. */
	public final ItemStack amostra() {
		return amostra.getItem(0);
	}

	private void trocouAmostra() {
		setChanged();
		mudou();
	}

	/** O que há dentro cai com o bloco (os nove espaços, o próprio Minecraft já solta). */
	@Override
	public void preRemoveSideEffects(BlockPos onde, BlockState estado) {
		super.preRemoveSideEffects(onde, estado);
		if (level == null)
			return;
		Containers.dropContents(level, onde, amostra);
		sobra.forEach(i -> Containers.dropItemStack(level, onde.getX(), onde.getY(), onde.getZ(), i));
		sobra.clear();
	}

	@Override
	protected void paraVer(ValueOutput saida) {
		super.paraVer(saida);
		guardarAmostra(saida);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		caixa.items.clear();
		ContainerHelper.loadAllItems(entrada, caixa.items);
		amostra.items.set(0, entrada.read("amostra", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		sobra.clear();
		entrada.read("sobra", ItemStack.CODEC.listOf()).ifPresent(sobra::addAll);
		levam = entrada.getBooleanOr("levam", false);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		ContainerHelper.saveAllItems(saida, caixa.items, false);
		guardarAmostra(saida);
		if (!sobra.isEmpty())
			saida.store("sobra", ItemStack.CODEC.listOf(), sobra);
		if (levam)
			saida.putBoolean("levam", true);
	}

	private void guardarAmostra(ValueOutput saida) {
		if (!amostra().isEmpty())
			saida.store("amostra", ItemStack.CODEC, amostra());
	}
}
