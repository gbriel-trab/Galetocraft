package br.galetocraft.casa;

import java.util.List;

import br.galetocraft.registro.BlocoAlto;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poleiro: um mourão com três varas em alturas bem diferentes. A baixa e a do meio saem para lados opostos; a mais alta fica no
 * centro, na forquilha, com as pontas pintadas: é a disputada.
 *
 * <p>As varas são deitadas de um lado ao outro (eixo x com o poleiro virado para o norte), e o galeto pousado olha para a frente do
 * bloco. Num lugar de {@link #VARAS} cabe um galeto de até 1 de largura e 1,3 de altura sem atravessar os outros. As duas de baixo
 * passam do bloco: quem pousa nelas fica com o meio do corpo no bloco vizinho.
 */
public final class PoleiroBlock extends BlocoAlto {
	/** Onde ficam os pés do galeto em cada vara: 0 = baixa, 1 = do meio, 2 = a mais alta (virado para o norte, a partir do bloco de baixo). */
	public static final List<Vec3> VARAS = List.of(new Vec3(-0.2, 0.375, 0.71875), new Vec3(1.2, 0.875, 0.28125), new Vec3(0.5, 2, 0.5));

	public static PoleiroBlock POLEIRO;

	private static final VoxelShape BAIXO = Shapes.or(box(6, 0, 6, 10, 16, 10), box(-9.5, 3, 10, 11.5, 6, 13), box(4.5, 11, 3, 25.5, 14, 6), box(0.5, 0, 1, 5.5, 2.4, 6));
	private static final VoxelShape CIMA = Shapes.or(box(6, 0, 6, 10, 9, 10), box(6.5, 8, 4.4, 9.5, 11.5, 11.6), box(6.5, 11.5, 2.6, 9.5, 15, 13.4), box(-2, 12, 6, 18, 16, 10));

	private PoleiroBlock(Properties propriedades) {
		super(propriedades, BAIXO, CIMA);
	}

	public static void registrar() {
		POLEIRO = ModBlocos.registrar("poleiro", PoleiroBlock::new, propriedades().mapColor(MapColor.WOOD).sound(SoundType.WOOD));
	}

	/** O lugar no mundo onde pousa quem está na vara (0 a 2). Para olhar para a frente: {@code estado.getValue(FACING).toYRot()}. */
	public static Vec3 pouso(BlockPos blocoDeBaixo, BlockState estado, int vara) {
		return Vec3.atLowerCornerOf(blocoDeBaixo).add(virar(VARAS.get(vara), estado.getValue(FACING)));
	}
}
