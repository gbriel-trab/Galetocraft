package br.galetocraft.vila;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import org.jspecify.annotations.Nullable;

/**
 * Um lugar que o gerador de vilas anotou perto de um capacho ou ladrilho, contado a partir dele como se ele olhasse para o
 * norte: "ponto" (onde se fica de pé), "quintal" (o mesmo, mas só se chega lá pelos fundos), "porta" (a célula de fora da
 * porta dos fundos), "banco", "luz", "fogo" (a chaminé) e "sino".
 *
 * @param lado para onde olha quem senta, ou para fora da porta
 */
public record Marca(String tipo, int x, int y, int z, @Nullable Direction lado) {
	static final Codec<Marca> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("tipo").forGetter(Marca::tipo),
			Codec.INT.fieldOf("x").forGetter(Marca::x), Codec.INT.fieldOf("y").forGetter(Marca::y), Codec.INT.fieldOf("z").forGetter(Marca::z),
			Direction.CODEC.optionalFieldOf("lado").forGetter(m -> Optional.ofNullable(m.lado())))
			.apply(i, (tipo, x, y, z, lado) -> new Marca(tipo, x, y, z, lado.orElse(null))));

	/** Um lugar já no mundo. */
	public record Lugar(String tipo, BlockPos onde, @Nullable Direction lado) {}

	/** Onde esta marca fica, com o dono dela em {@code dono} olhando para {@code frente}. */
	Lugar noMundo(BlockPos dono, Direction frente) {
		final Rotation giro = switch (frente) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
		return new Lugar(tipo, dono.offset(new BlockPos(x, y, z).rotate(giro)), lado == null ? null : giro.rotate(lado));
	}
}
