package br.galetocraft.trabalho.base;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * O que há dentro de um posto (ou do cocho), com a bolsa do jogador embaixo. Quem trabalha ali, a barrinha e o motivo de estar parado
 * a tela lê do próprio bloco, que já conta isso para quem está perto.
 */
public final class PostoMenu extends AbstractContainerMenu {
	/** O canto de cada parte da tela, em pontos: os nove espaços, a amostra e a bolsa. */
	public static final int CAIXA_X = 107, CAIXA_Y = 30, AMOSTRA_X = 81, AMOSTRA_Y = 48, BOLSA_X = 8, BOLSA_Y = 111;
	/** O botão de ligar e desligar o posto. */
	public static final int LIGAR = 0;

	static ExtendedScreenHandlerType<PostoMenu, Abertura> tipo;

	/** Para o cliente dizer que tela abre com ele. */
	public static MenuType<PostoMenu> tipo() {
		return tipo;
	}

	/** O que a tela precisa saber para nascer igual à do servidor. */
	public record Abertura(BlockPos onde, int espacos, boolean amostra) {
		static final StreamCodec<RegistryFriendlyByteBuf, Abertura> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abertura::onde,
				ByteBufCodecs.VAR_INT, Abertura::espacos, ByteBufCodecs.BOOL, Abertura::amostra, Abertura::new);

		static Abertura de(BlockEntity b) {
			return new Abertura(b.getBlockPos(), b instanceof Caixa c ? c.getContainerSize() : 0, pedeAmostra(b));
		}
	}

	public final BlockPos onde;
	public final int espacos;
	public final boolean amostra;
	private final Player jogador;

	/** No servidor. */
	PostoMenu(int id, Inventory bolsa, BlockEntity bloco) {
		this(id, bolsa, Abertura.de(bloco), bloco instanceof Caixa c ? c : new SimpleContainer(0),
				bloco instanceof PostoComCaixa p ? p.lugarDaAmostra() : new SimpleContainer(1));
	}

	/** No cliente: os espaços são de mentira, e o servidor manda o que há neles. */
	PostoMenu(int id, Inventory bolsa, Abertura a) {
		this(id, bolsa, a, new SimpleContainer(Math.clamp(a.espacos(), 0, Caixa.ESPACOS)), new SimpleContainer(1));
	}

	private PostoMenu(int id, Inventory bolsa, Abertura a, Container caixa, Container amostra) {
		super(tipo, id);
		this.onde = a.onde();
		this.espacos = caixa.getContainerSize();
		this.amostra = a.amostra();
		this.jogador = bolsa.player;
		for (int i = 0; i < espacos; i++)
			addSlot(new Slot(caixa, i, CAIXA_X + i % 3 * 18, CAIXA_Y + i / 3 * 18) {
				@Override
				public boolean mayPlace(ItemStack oque) {
					return bloco() instanceof Caixa c && c.entra(oque);
				}
			});
		if (a.amostra())
			addSlot(new Slot(amostra, 0, AMOSTRA_X, AMOSTRA_Y) {
				@Override
				public boolean mayPlace(ItemStack oque) {
					return bloco() instanceof PostoDaBase p && p.serveDeAmostra(oque);
				}

				@Override
				public int getMaxStackSize() {
					return 1;
				}
			});
		addStandardInventorySlots(bolsa, BOLSA_X, BOLSA_Y);
	}

	private static boolean pedeAmostra(BlockEntity b) {
		return b instanceof Pedreira || b instanceof Toco;
	}

	/** O bloco desta tela (null = sumiu, ou o cliente ainda não o recebeu). */
	public BlockEntity bloco() {
		return jogador.level().getBlockEntity(onde);
	}

	@Override
	public boolean stillValid(Player quem) {
		return bloco() instanceof BlockEntity b && (b instanceof PostoDaBase || b instanceof Caixa) && Container.stillValidBlockEntity(b, quem);
	}

	/** Só o dono liga e desliga. */
	@Override
	public boolean clickMenuButton(Player quem, int qual) {
		if (qual != LIGAR || !(bloco() instanceof PostoMemoria p) || !p.ehDe(quem) || !(quem.level() instanceof ServerLevel mundo))
			return false;
		p.ligar(mundo, !p.ligado());
		return true;
	}

	/** O clique com Shift: do posto para a bolsa; da bolsa, a amostra primeiro, se falta, e depois o que o posto aceita. */
	@Override
	public ItemStack quickMoveStack(Player quem, int qual) {
		final Slot de = slots.get(qual);
		if (!de.hasItem())
			return ItemStack.EMPTY;
		final int meus = espacos + (amostra ? 1 : 0);
		final ItemStack pilha = de.getItem(), era = pilha.copy();
		if (qual < meus ? !moveItemStackTo(pilha, meus, slots.size(), true)
				: !(amostra && moveItemStackTo(pilha, espacos, meus, false)) && !(bloco() instanceof Caixa c && c.entra(pilha) && moveItemStackTo(pilha, 0, espacos, false)))
			return ItemStack.EMPTY;
		if (pilha.isEmpty())
			de.setByPlayer(ItemStack.EMPTY);
		else
			de.setChanged();
		de.onTake(quem, pilha);
		return era;
	}
}
