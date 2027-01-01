package br.galetocraft.trabalho;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * O que um galeto derruba cai no chão, de verdade, no lugar do bloco; depois de um instante ele cata o que está ao pé dele e fica com
 * aquilo no papo até entregar. É um por corpo.
 */
public final class Cata {
	/** Quanto o que caiu fica no chão antes de ele catar (ticks), e a que distância do corpo ele cata. */
	private static final int NO_CHAO = 14;
	private static final double CATA = 1.7;
	/** Com tantas pilhas no papo ele não cata mais nada. */
	private static final int CABE = 32;

	private final List<ItemEntity> caidos = new ArrayList<>();
	private final Deque<ItemStack> leva = new ArrayDeque<>();

	/** Isto saiu daqui e cai no chão, para o lado de quem bicou (null = cai ali mesmo). */
	public void cair(ServerLevel mundo, Vec3 onde, @Nullable Vec3 para, List<ItemStack> oque) {
		final var sorte = mundo.getRandom();
		final Vec3 d = para == null ? Vec3.ZERO : para.subtract(onde).multiply(1, 0, 1), rumo = d.lengthSqr() < 0.01 ? Vec3.ZERO : d.normalize().scale(0.1);
		for (ItemStack s : oque)
			if (!s.isEmpty())
				soltar(mundo, onde.add(0, -0.15, 0), rumo.add((sorte.nextDouble() - 0.5) * 0.08, 0.18, (sorte.nextDouble() - 0.5) * 0.08), s);
	}

	/** O mesmo, num pulo de um lugar a outro: o peixe que sai da água. */
	public void pular(ServerLevel mundo, Vec3 deOnde, Vec3 ate, List<ItemStack> oque) {
		final Vec3 d = ate.subtract(deOnde);
		for (ItemStack s : oque)
			if (!s.isEmpty())
				soltar(mundo, deOnde, new Vec3(d.x * 0.09, 0.3 + Math.max(0, d.y) * 0.1, d.z * 0.09), s);
	}

	private void soltar(ServerLevel mundo, Vec3 onde, Vec3 vai, ItemStack s) {
		final ItemEntity i = new ItemEntity(mundo, onde.x, onde.y, onde.z, s, vai.x, vai.y, vai.z);
		i.setDefaultPickUpDelay();
		mundo.addFreshEntity(i);
		caidos.add(i);
	}

	/** Este já estava no chão, e é para ele catar. */
	public void catar(ItemEntity i) {
		if (!caidos.contains(i))
			caidos.add(i);
	}

	/** Mais um tick: cata o que está ao pé dele. Devolve quantas pilhas pegou. */
	public int recolher(Level mundo, @Nullable GaloEntity c) {
		caidos.removeIf(i -> !i.isAlive() || i.level() != mundo);
		int pegou = 0;
		if (c != null)
			for (ItemEntity i : List.copyOf(caidos))
				if (i.tickCount >= NO_CHAO && leva.size() < CABE && i.getBoundingBox().inflate(CATA).intersects(c.getBoundingBox())) {
					puxar(c, i);
					pegou++;
				}
		return pegou;
	}

	/** Este vem voando até ele: está num canto em que o corpo dele não entra. */
	public void puxar(GaloEntity c, ItemEntity i) {
		if (i.isAlive()) {
			final ItemStack s = i.getItem().copy();
			c.take(i, s.getCount()); // o voo do item até ele, para quem vê
			i.discard();
			juntar(s);
		}
		caidos.remove(i);
	}

	private void juntar(ItemStack s) {
		for (ItemStack m : leva)
			if (ItemStack.isSameItemSameComponents(m, s)) {
				final int cabe = Math.min(s.getCount(), m.getMaxStackSize() - m.getCount());
				m.grow(cabe);
				s.shrink(cabe);
			}
		if (!s.isEmpty())
			leva.add(s);
	}

	/** A próxima pilha do papo, tirada dele (null = vazio). */
	public @Nullable ItemStack tirar() {
		return leva.poll();
	}

	/** Isto não coube: volta para o papo. */
	public void devolver(ItemStack s) {
		juntar(s);
	}

	/** O que mais há no papo, para se ver em cima da cabeça dele (vazio = nada). */
	public ItemStack topo() {
		return leva.stream().max(Comparator.comparingInt(ItemStack::getCount)).orElse(ItemStack.EMPTY);
	}

	/** Quantas pilhas ele leva. */
	public int pilhas() {
		return leva.size();
	}

	/** Quantos itens ele leva. */
	public int quantos() {
		return leva.stream().mapToInt(ItemStack::getCount).sum();
	}

	/** O mais perto dos que ainda estão no chão, para ele ir buscar (null = nenhum). */
	public @Nullable ItemEntity maisPerto(Vec3 daqui) {
		return caidos.stream().filter(i -> i.isAlive() && i.tickCount >= NO_CHAO).min(Comparator.comparingDouble(i -> i.distanceToSqr(daqui))).orElse(null);
	}

	public int noChao() {
		caidos.removeIf(i -> !i.isAlive());
		return caidos.size();
	}

	/** Ele vai embora, e o que ainda está no chão fica lá: só o que levava. */
	public List<ItemStack> soltar() {
		caidos.clear();
		final List<ItemStack> tudo = List.copyOf(leva);
		leva.clear();
		return tudo;
	}

	/** Ele vai embora agora: tudo o que levava e o que ainda ia catar, de uma vez. */
	public List<ItemStack> esvaziar(Level mundo) {
		for (ItemEntity i : caidos)
			if (i.isAlive() && i.level() == mundo) {
				leva.add(i.getItem().copy());
				i.discard();
			}
		return soltar();
	}
}
