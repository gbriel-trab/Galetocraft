package br.galetocraft.trabalho.base;

import java.util.UUID;

import br.galetocraft.trabalho.Baus;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * O cocho: comida para os moradores da base. Uma vez por dia cada um come uma porção, e a base inteira trabalha melhor até o outro dia.
 * Vazio, não acontece nada de ruim. Quem conta as bocas é a {@link Turma}.
 */
public final class Cocho extends BlockEntity implements Caixa, ExtendedScreenHandlerFactory<PostoMenu.Abertura> {
	private final SimpleContainer caixa = new SimpleContainer(ESPACOS);
	private @Nullable UUID dono;
	/** Quantos comem daqui e se já comeram hoje, para a tela. */
	private int bocas;
	private boolean comeram;

	public Cocho(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("cocho"), onde, estado);
	}

	public @Nullable UUID dono() {
		return dono;
	}

	void tomarPosse(Player jogador) {
		dono = jogador.getUUID();
		setChanged();
	}

	public int porcoes() {
		return caixa.items.stream().mapToInt(ItemStack::getCount).sum();
	}

	/** Cheio aos olhos: é o que a meta da base pede. */
	public boolean cheio() {
		return porcoes() >= BaseRegras.N.porcoes();
	}

	public int bocas() {
		return bocas;
	}

	public boolean comeram() {
		return comeram;
	}

	/** Cada um come uma porção, se há para todos. False se não há: ninguém come antes dos outros. */
	boolean comer(int quantos) {
		if (porcoes() < quantos)
			return false;
		int falta = quantos;
		for (int i = 0; i < caixa.getContainerSize() && falta > 0; i++)
			falta -= caixa.removeItem(i, falta).getCount();
		setChanged();
		return true;
	}

	void contar(ServerLevel mundo, int quantos, boolean comeramHoje) {
		if (quantos == bocas && comeramHoje == comeram)
			return;
		bocas = quantos;
		comeram = comeramHoje;
		mundo.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Despeja aqui o que couber desta pilha. */
	void servir(ItemStack comida) {
		Baus.guardar(this, comida);
	}

	/** O desenho acompanha a comida: vazio, um fundinho, meio e cheio. */
	@Override
	public void setChanged() {
		super.setChanged();
		if (!(level instanceof ServerLevel mundo) || isRemoved())
			return;
		final int n = porcoes(), fase = n == 0 ? 0 : cheio() ? 3 : n * 4 >= BaseRegras.N.porcoes() ? 2 : 1;
		if (getBlockState().getValue(PostoBlock.FASE) != fase)
			mundo.setBlock(worldPosition, getBlockState().setValue(PostoBlock.FASE, fase), Block.UPDATE_CLIENTS);
	}

	// ---------------------------------------------------------------- a caixa e a tela

	@Override
	public SimpleContainer caixa() {
		return caixa;
	}

	@Override
	public boolean entra(ItemStack oque) {
		return oque.is(PostosDaBase.COMIDA);
	}

	/** Comida que entrou no cocho é dos galetos: funil e carregador não a tiram. */
	@Override
	public int sobram(ItemStack oque) {
		return 0;
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory bolsa, Player jogador) {
		return new PostoMenu(id, bolsa, this);
	}

	@Override
	public PostoMenu.Abertura getScreenOpeningData(ServerPlayer jogador) {
		return PostoMenu.Abertura.de(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = new CompoundTag();
		t.putInt("bocas", bocas);
		t.putBoolean("comeram", comeram);
		return t;
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		caixa.items.clear();
		ContainerHelper.loadAllItems(entrada, caixa.items);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		bocas = entrada.getIntOr("bocas", 0);
		comeram = entrada.getBooleanOr("comeram", false);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		ContainerHelper.saveAllItems(saida, caixa.items, false);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
	}
}
