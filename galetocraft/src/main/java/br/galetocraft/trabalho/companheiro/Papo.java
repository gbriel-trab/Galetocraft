package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que ele derruba cai no chão, de verdade, no lugar do bloco. Depois de um instante ele cata o que está ao pé dele e, perto da pessoa,
 * joga para ela, uma pilha de cada vez. O que não cabe na mochila dela vai para o alforje; nada se perde se ele é recolhido.
 */
final class Papo {
	/** Quanto o que caiu fica no chão antes de ele catar, e de quanto em quanto tempo ele joga uma pilha (ticks). */
	private static final int NO_CHAO = 14, JOGA = 5;
	/** A que distância do corpo ele cata, e a que distância da pessoa ele joga. */
	private static final double CATA = 1.7, PERTO = 7;
	/** Com tantas pilhas ele para e vai entregar. */
	private static final int CHEIO = 16;

	private final List<ItemEntity> caidos = new ArrayList<>();
	private final Deque<ItemStack> leva = new ArrayDeque<>();
	private int jogaEm;
	private boolean entregando;

	/** Isto saiu daqui: cai no chão. */
	void cair(ServerPlayer quem, Vec3 onde, List<ItemStack> oque) {
		final ServerLevel mundo = quem.level();
		for (ItemStack s : oque) {
			if (s.isEmpty())
				continue;
			final var sorte = mundo.getRandom();
			final ItemEntity i = new ItemEntity(mundo, onde.x, onde.y - 0.15, onde.z, s, (sorte.nextDouble() - 0.5) * 0.12, 0.18, (sorte.nextDouble() - 0.5) * 0.12);
			i.setDefaultPickUpDelay();
			mundo.addFreshEntity(i);
			caidos.add(i);
		}
	}

	/** O mesmo, num pulo até o pé dele: o peixe que sai da água. */
	void pular(ServerPlayer quem, Vec3 deOnde, @Nullable GaloEntity c, List<ItemStack> oque) {
		final Vec3 ate = (c == null ? quem.position() : c.position()).subtract(deOnde);
		for (ItemStack s : oque) {
			final ItemEntity i = new ItemEntity(quem.level(), deOnde.x, deOnde.y, deOnde.z, s, ate.x * 0.09, 0.3 + Math.max(0, ate.y) * 0.1, ate.z * 0.09);
			i.setDefaultPickUpDelay();
			quem.level().addFreshEntity(i);
			caidos.add(i);
		}
	}

	/** Este já estava no chão, e é para ele catar. */
	void catar(ItemEntity i) {
		if (!caidos.contains(i))
			caidos.add(i);
	}

	/** Mais um tick: cata o que está ao pé dele e joga para a pessoa o que ele leva. Devolve quantas pilhas pegou. */
	int viver(ServerPlayer quem, @Nullable GaloEntity c, int agora) {
		caidos.removeIf(i -> !i.isAlive() || i.level() != quem.level());
		int pegou = 0;
		if (c != null)
			for (ItemEntity i : List.copyOf(caidos))
				if (i.tickCount >= NO_CHAO && leva.size() < 2 * CHEIO && i.getBoundingBox().inflate(CATA).intersects(c.getBoundingBox())) {
					final ItemStack s = i.getItem().copy();
					c.take(i, s.getCount()); // o voo do item até ele, para quem vê
					i.discard();
					caidos.remove(i);
					juntar(s);
					pegou++;
				}
		if (leva.isEmpty())
			entregando = false;
		else if (leva.size() >= CHEIO)
			entregando = true;
		if (!leva.isEmpty() && agora >= jogaEm && c != null && c.position().closerThan(quem.position(), PERTO + c.getBbWidth() / 2)) {
			jogaEm = agora + JOGA;
			jogar(quem, c, leva.poll());
		}
		return pegou;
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

	/** Do bico para a pessoa, num arco. Não cabe na mochila: fica no alforje; nem lá: cai ao pé dela. */
	private static void jogar(ServerPlayer quem, GaloEntity c, ItemStack s) {
		if (!cabe(quem, s))
			Alforje.guardar(quem, s);
		if (s.isEmpty())
			return;
		final ServerLevel mundo = quem.level();
		final Vec3 bico = c.position().add(Vec3.directionFromRotation(0, c.yBodyRot).scale(c.getBbWidth() * 0.4)).add(0, c.getBbHeight() * 0.75, 0);
		final Vec3 ate = quem.position().add(0, 0.6, 0).subtract(bico);
		final double plano = Math.hypot(ate.x, ate.z), tempo = 6 + plano * 1.4; // em ticks: de perto, um pulinho; de longe, um arco
		final ItemEntity i = new ItemEntity(mundo, bico.x, bico.y, bico.z, s, ate.x / tempo, ate.y / tempo + 0.02 * tempo, ate.z / tempo);
		i.setPickUpDelay(4);
		i.setTarget(quem.getUUID());
		i.setThrower(quem); // é dela: nenhum galeto volta a catar
		mundo.addFreshEntity(i);
		mundo.playSound(null, bico.x, bico.y, bico.z, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.NEUTRAL, 0.35f, 1.3f + mundo.getRandom().nextFloat() * 0.3f);
	}

	/** Na mochila e no alforje; o que não coube fica na pilha. */
	private static void guardar(ServerPlayer quem, ItemStack s) {
		quem.getInventory().add(s);
		Alforje.guardar(quem, s);
	}

	private static boolean cabe(ServerPlayer quem, ItemStack s) {
		return quem.getInventory().getFreeSlot() >= 0 || quem.getInventory().getSlotWithRemainingSpace(s) >= 0;
	}

	/** Está carregado demais, ou acabou o serviço longe da pessoa: vai até ela antes de continuar. */
	boolean entregando() {
		return entregando;
	}

	boolean leva() {
		return !leva.isEmpty();
	}

	/** O mais perto dos que ainda estão no chão, para ele ir buscar (null = nenhum). */
	@Nullable ItemEntity maisPerto(Vec3 daqui) {
		return caidos.stream().filter(i -> i.isAlive() && i.tickCount >= NO_CHAO).min(Comparator.comparingDouble(i -> i.distanceToSqr(daqui))).orElse(null);
	}

	/** Este ele não alcança: fica onde está. */
	void largar(ItemEntity i) {
		caidos.remove(i);
	}

	int noChao() {
		caidos.removeIf(i -> !i.isAlive());
		return caidos.size();
	}

	/** Ele vai embora agora: o que levava e o que ainda ia catar vão direto para a pessoa. */
	void esvaziar(ServerPlayer quem) {
		for (ItemEntity i : caidos)
			if (i.isAlive() && i.level() == quem.level()) {
				leva.add(i.getItem().copy());
				i.discard();
			}
		caidos.clear();
		for (ItemStack s : leva) {
			guardar(quem, s);
			if (!s.isEmpty())
				quem.drop(s, false);
		}
		leva.clear();
	}
}
