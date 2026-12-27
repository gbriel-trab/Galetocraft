package br.galetocraft.desafio;

import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Escada do galinheiro: a tábua com dez travessas, encostada num mourão, que leva até a casinha caiada onde brilha o ovo dourado.
 *
 * <p>A tábua sobe da frente para trás. Cada travessa vai de x = 0,125 a x = 0,875 (0,75 de largura) e tem 0,0625 de altura; a tábua,
 * atrás dela, só tem 0,5 de largura: nas pontas dá para amarrar uma fita.
 */
public final class EscadaBlock extends BlocoAlto implements EntityBlock {
	public static final int TRAVESSAS = 10;
	/** De quantos em quantos blocos vem uma travessa, na altura. */
	public static final double ENTRE_TRAVESSAS = 0.125;
	/** Quanto a tábua e as travessas deitam para trás, em graus. */
	public static final float INCLINACAO = 18.8f;

	public static EscadaBlock ESCADA;

	private static final VoxelShape BAIXO = Shapes.or(box(6, 0, 10, 10, 16, 14), // mourão
			box(2, 0, 0.1, 14, 4, 3.5), box(2, 4, 1.5, 14, 8, 4.8), box(2, 8, 2.8, 14, 12, 6.2), box(2, 12, 4.2, 14, 16, 7.5)); // tábua, de quatro em quatro
	private static final VoxelShape CIMA = Shapes.or(box(6, 0, 10, 10, 4, 14), box(2, 0, 5.5, 14, 4, 8.9), box(2.5, 4, 6.9, 13.5, 5, 15.7), // ponta da tábua e assoalho
			box(3, 5, 8.6, 13, 10, 15.2), box(0.6, 9.8, 6.2, 15.4, 12, 15.9), box(2.9, 12, 6.2, 13.1, 14, 15.9), box(5.4, 14, 6.2, 10.6, 16, 15.9)); // casinha e telhado

	private EscadaBlock(Properties propriedades) {
		super(propriedades, BAIXO, CIMA);
	}

	public static void registrar() {
		ESCADA = ModBlocos.registrar("escada_galinheiro", EscadaBlock::new, propriedades().mapColor(MapColor.WOOD).sound(SoundType.WOOD),
				ModBlocos.comDica("escada_galinheiro"));
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? new EscadaMemoria(onde, estado) : null;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (quem instanceof ServerPlayer jogador && mundo.getBlockEntity(onde) instanceof EscadaMemoria memoria)
			memoria.doDono(jogador);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer jogador)
			Escada.abrir(jogador, estado.getValue(HALF) == DoubleBlockHalf.LOWER ? onde : onde.below());
		return InteractionResult.SUCCESS;
	}

	/**
	 * O meio da face da frente da travessa {@code n}, de 1 (junto do chão) a 10 (na porta da casinha), virada para o norte e a partir do
	 * bloco de baixo. Alturas: 0,106, 0,231, 0,356... até 1,231.
	 */
	public static Vec3 travessa(int n) {
		return new Vec3(0.5, ENTRE_TRAVESSAS * n - 0.019, 0.0046 + 0.0425 * n);
	}
}
