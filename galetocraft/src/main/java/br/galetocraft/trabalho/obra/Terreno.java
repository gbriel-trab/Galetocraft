package br.galetocraft.trabalho.obra;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** O mundo e os baús, como uma obra mexe neles: no jogo, os de verdade, em nome do dono; nas regras, uns de mentira. */
interface Terreno {
	LevelReader mundo();

	/** O dono pode mexer aqui, e este pedaço do mundo está aberto? */
	boolean pode(BlockPos p);

	/** Cabe este bloco aqui, sem prender ninguém dentro? */
	boolean vago(BlockPos p, BlockState s);

	/** Põe o bloco exatamente assim, sem mexer nos vizinhos. */
	void por(BlockPos p, BlockState s, @Nullable CompoundTag memoria);

	/** Tira o que o mato pôs aqui; o que isso der vai para os baús. False = não deu. */
	boolean limpar(BlockPos p);

	/** Tira o que a obra pôs nestes lugares. Não cai nada: o material volta pela conta. */
	void tirar(BlockPos[] onde, BlockState fica);

	/** Alguém guardou alguma coisa dentro do que está aqui? */
	boolean guardaCoisa(BlockPos p);

	/** Joga este bloco para lá (ou de lá para cá, se {@code volta}); {@code chegou} roda quando ele pousa. */
	void lancar(BlockPos p, BlockState s, boolean volta, Runnable chegou);

	/** Tira dos baús coisas deste material até valerem tanto, ou o que der de uma pilha só (vazio = não há mais). */
	ItemStack gastar(Material m, int decimos);

	/** Põe nos baús. O que não couber espera por um lugar ({@link #cheio}). */
	void guardar(ItemStack oque);

	/** Ainda há alguma coisa esperando um lugar nos baús? */
	boolean cheio();

	/** Quanto há de cada material nos baús, em décimos. */
	int[] estoque();

	/** Aqui a água seca, como no Nether? */
	boolean aguaSeca();
}
