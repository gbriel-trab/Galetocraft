package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Arruma a mochila e o alforje num baú: vai só o que já existe nele. A barra de baixo e as mãos ficam como estão. */
final class Carga implements Ordem {
	@Override
	public Talento talento() {
		return Talento.CARGA;
	}

	@Override
	public boolean serve(Player quem, BlockPos alvo, Direction face, ItemStack naMao) {
		return Baus.serve(quem.level().getBlockEntity(alvo));
	}

	@Override
	public @Nullable Tarefa comecar(ServerPlayer quem, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
		if (!Maos.pode(quem.level(), quem, alvo))
			return null;
		final Guardar g = new Guardar(quem, galeto, alvo);
		if (g.falta.isEmpty()) {
			Companheiro.avisar(quem, "companheiro.nada_igual");
			return null;
		}
		return g;
	}

	private static final class Guardar implements Tarefa {
		/** De onde tirar: o alforje ou a mochila, e o espaço. */
		private record Pilha(Container onde, int espaco) {}

		private final BlockPos bau;
		private final Deque<Pilha> falta = new ArrayDeque<>();
		private final int leva = Medidas.um("ticks.guardar");
		private double conta;
		private int feitos;

		Guardar(ServerPlayer quem, Guardado galeto, BlockPos bau) {
			this.bau = bau;
			final Container alforje = Alforje.aberto(quem, galeto);
			for (int i = 0; i < alforje.getContainerSize(); i++)
				por(quem, alforje, i);
			for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++)
				por(quem, quem.getInventory(), i);
		}

		private void por(ServerPlayer quem, Container c, int i) {
			final ItemStack s = c.getItem(i);
			if (!s.isEmpty() && Baus.contar(quem.level(), List.of(bau), b -> ItemStack.isSameItemSameComponents(b, s)) > 0)
				falta.add(new Pilha(c, i));
		}

		@Override
		public boolean andar(ServerPlayer quem, double ritmo) {
			final ServerLevel mundo = quem.level();
			conta += ritmo;
			while (conta >= leva && !falta.isEmpty()) {
				final Pilha p = falta.poll();
				final ItemStack antes = p.onde.getItem(p.espaco);
				if (antes.isEmpty())
					continue;
				final ItemStack resto = Baus.guardar(mundo, List.of(bau), antes, true);
				if (resto.getCount() == antes.getCount())
					continue;
				p.onde.setItem(p.espaco, resto);
				p.onde.setChanged();
				mundo.playSound(null, bau, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.7f, 0.9f + mundo.getRandom().nextFloat() * 0.2f);
				feitos++;
				conta = Math.min(conta - leva, leva);
				break;
			}
			return !falta.isEmpty();
		}

		@Override
		public Vec3 foco() {
			return Vec3.atCenterOf(bau);
		}

		@Override
		public int feitos() {
			return feitos;
		}

		@Override
		public int total() {
			return feitos + falta.size();
		}

		@Override
		public DeNovo deNovo(BlockPos alvo) {
			return alvo.equals(bau) ? DeNovo.MESMO : DeNovo.OUTRO;
		}
	}

	/** Puxa o que caiu no chão por perto. O que alguém jogou fora de propósito fica onde está. Devolve quantas pilhas pegou. */
	static int puxar(ServerPlayer quem, Vec3 onde, @Nullable GaloEntity corpo, int nivel) {
		if (quem.hasInfiniteMaterials())
			return 0;
		int pegou = 0;
		for (ItemEntity i : quem.level().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(onde, 0, 0, 0).inflate(Medidas.de("carga", nivel)), i -> i.isAlive() && !i.hasPickUpDelay() && !(i.getOwner() instanceof Player))) {
			final ItemStack s = i.getItem();
			final int antes = s.getCount();
			final ItemStack resto = s.copy();
			Entrega.guardar(quem, resto);
			if (resto.getCount() == antes)
				continue;
			(corpo == null ? quem : corpo).take(i, antes - resto.getCount()); // é o voo do item até ele, para quem vê
			if (resto.isEmpty())
				i.discard();
			else
				i.setItem(resto);
			pegou++;
		}
		return pegou;
	}
}
