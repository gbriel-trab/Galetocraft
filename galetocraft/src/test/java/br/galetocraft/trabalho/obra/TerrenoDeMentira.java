package br.galetocraft.trabalho.obra;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.IntBinaryOperator;

import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Um mundo de mentira sem fim, com o chão na altura que se quiser, e um baú sem fundo ao lado. */
final class TerrenoDeMentira extends Maquete implements Terreno {
	static final int CHAO = 70;

	final Map<BlockPos, BlockState> blocos = new HashMap<>();
	final Map<Item, Integer> bau = new HashMap<>();
	/** O que o mato deu quando foi limpo. */
	final List<BlockState> doMato = new ArrayList<>();
	/** Onde alguém está parado, e onde o dono não pode mexer. */
	final Set<BlockPos> gente = new HashSet<>(), proibido = new HashSet<>();
	private final List<Runnable> noAr = new ArrayList<>();
	private final IntBinaryOperator altura;
	/** Com ele, cada bloco voa por um tempo qualquer; sem ele, chega na hora. */
	@Nullable Random voo;
	boolean cheio, seca;
	int postos;

	TerrenoDeMentira(IntBinaryOperator altura) {
		super(0, 0, 0);
		this.altura = altura;
	}

	TerrenoDeMentira() {
		this((x, z) -> CHAO);
	}

	@Override
	public BlockState getBlockState(BlockPos p) {
		final BlockState s = blocos.get(p);
		if (s != null)
			return s;
		final int topo = altura.applyAsInt(p.getX(), p.getZ());
		return (p.getY() > topo ? Blocks.AIR : p.getY() == topo ? Blocks.GRASS_BLOCK : p.getY() > topo - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
	}

	void set(BlockPos p, Block b) {
		blocos.put(p.immutable(), b.defaultBlockState());
	}

	/** Dá ao baú exatamente isto de cada material, no que cada um tem de mais simples. */
	void encher(int[] decimos) {
		for (Material m : Material.values()) {
			int falta = decimos[m.ordinal()];
			for (Custos.Troco t : Custos.troco(m))
				if (Custos.valor(new ItemStack(t.oque())) != null) {
					bau.merge(t.oque(), falta / t.decimos(), Integer::sum);
					falta %= t.decimos();
				}
			if (falta > 0) // meio vidro não existe solto: vai um inteiro
				bau.merge(Custos.troco(m).getFirst().oque(), 1, Integer::sum);
		}
	}

	/** Pousa o que estiver no ar; com {@code todos}, até o que acabou de sair. */
	void passar(boolean todos) {
		for (Runnable r : List.copyOf(noAr))
			if (todos || voo == null || voo.nextInt(3) == 0) {
				noAr.remove(r);
				r.run();
			}
	}

	/** O pedaço de mundo se fechou com blocos no ar: eles somem. */
	void fechar() {
		noAr.clear();
	}

	int voando() {
		return noAr.size();
	}

	// ---------------------------------------------------------------- Terreno

	@Override
	public Maquete mundo() {
		return this;
	}

	@Override
	public boolean pode(BlockPos p) {
		return !proibido.contains(p);
	}

	@Override
	public boolean vago(BlockPos p, BlockState s) {
		return !gente.contains(p) || s.getCollisionShape(this, p).isEmpty();
	}

	@Override
	public void por(BlockPos p, BlockState s, @Nullable CompoundTag memoria) {
		blocos.put(p.immutable(), s);
		postos++;
	}

	@Override
	public boolean limpar(BlockPos p) {
		final BlockState s = getBlockState(p);
		assertTrue(Natureza.natural(s), "quebrou o que alguém pôs: " + s);
		doMato.add(s);
		set(p, Blocks.AIR);
		return true;
	}

	@Override
	public void tirar(BlockPos[] onde, BlockState fica) {
		for (BlockPos p : onde)
			blocos.put(p.immutable(), fica);
	}

	@Override
	public boolean guardaCoisa(BlockPos p) {
		return false;
	}

	@Override
	public void lancar(BlockPos p, BlockState s, boolean volta, Runnable chegou) {
		if (voo == null || volta)
			chegou.run();
		else
			noAr.add(chegou);
	}

	@Override
	public ItemStack gastar(Material m, int decimos) {
		Item melhor = null;
		int vez = Custos.NADA;
		for (var e : bau.entrySet()) {
			final ItemStack um = new ItemStack(e.getKey());
			if (e.getValue() > 0 && Custos.valor(um) != null && Custos.valor(um).material() == m && Custos.vez(um) < vez) {
				melhor = e.getKey();
				vez = Custos.vez(um);
			}
		}
		if (melhor == null)
			return ItemStack.EMPTY;
		final int n = Math.min(bau.get(melhor), Math.ceilDiv(decimos, Custos.valor(new ItemStack(melhor)).decimos()));
		bau.merge(melhor, -n, Integer::sum);
		return new ItemStack(melhor, n);
	}

	@Override
	public void guardar(ItemStack oque) {
		bau.merge(oque.getItem(), oque.getCount(), Integer::sum);
	}

	@Override
	public boolean cheio() {
		return cheio;
	}

	@Override
	public int[] estoque() {
		final int[] n = new int[Material.values().length];
		bau.forEach((i, quantos) -> {
			final Custos.Valor v = Custos.valor(new ItemStack(i));
			if (v != null)
				n[v.material().ordinal()] += v.decimos() * quantos;
		});
		return n;
	}

	/** O estoque, mais o meio vidro que voltou como vidraça: ela não constrói nada, mas também não se perdeu. */
	int[] tudo() {
		final int[] n = estoque();
		n[Material.VIDRO.ordinal()] += 5 * bau.getOrDefault(Items.GLASS_PANE, 0);
		return n;
	}

	@Override
	public boolean aguaSeca() {
		return seca;
	}
}
