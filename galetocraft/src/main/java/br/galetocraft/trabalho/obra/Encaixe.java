package br.galetocraft.trabalho.obra;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * Uma planta posta num lugar do mundo.
 *
 * @param canto o canto de menor x e z, na altura do chão (a camada 0 da planta)
 * @param giro  quanto a casa virou; sem giro, a frente olha para o norte
 */
public record Encaixe(Planta planta, BlockPos canto, Rotation giro) {
	private static final Codec<Planta> PLANTA = RecordCodecBuilder.<Plantas.Qual>create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(Plantas.Qual::id),
			Codec.STRING.optionalFieldOf("variante", "").forGetter(Plantas.Qual::variante)).apply(i, Plantas.Qual::new)).comapFlatMap(q -> {
				final Planta p = Plantas.ler(q.id(), q.variante());
				return p != null ? DataResult.success(p) : DataResult.error(() -> "planta que não existe mais: " + q);
			}, p -> new Plantas.Qual(p.id(), p.variante()));

	static final Codec<Encaixe> CODEC = RecordCodecBuilder.create(i -> i.group(
			PLANTA.fieldOf("planta").forGetter(Encaixe::planta),
			BlockPos.CODEC.fieldOf("canto").forGetter(Encaixe::canto),
			Rotation.CODEC.optionalFieldOf("giro", Rotation.NONE).forGetter(Encaixe::giro)).apply(i, Encaixe::new));

	/** A planta com o meio no chão para onde se aponta: mato, tronco e folha não são chão, e a água é. */
	public static Encaixe em(LevelReader mundo, Planta planta, BlockPos alvo, Rotation giro) {
		BlockPos p = alvo;
		while (p.getY() > mundo.getMinY() && !Canteiro.firme(mundo, p) && mundo.getFluidState(p).isEmpty())
			p = p.below();
		final Encaixe e = new Encaixe(planta, p, giro);
		return new Encaixe(planta, p.offset(-(e.emX() / 2), 0, -(e.emZ() / 2)), giro);
	}

	/** O giro que põe a frente da casa olhando para este lado. */
	public static Rotation giroPara(Direction frente) {
		for (Rotation r : Rotation.values())
			if (r.rotate(Direction.NORTH) == frente)
				return r;
		return Rotation.NONE;
	}

	private boolean deLado() {
		return giro == Rotation.CLOCKWISE_90 || giro == Rotation.COUNTERCLOCKWISE_90;
	}

	/** Quantos blocos ocupa no eixo x do mundo. */
	public int emX() {
		return deLado() ? planta.fundo() : planta.largura();
	}

	/** Quantos blocos ocupa no eixo z do mundo. */
	public int emZ() {
		return deLado() ? planta.largura() : planta.fundo();
	}

	/** Para onde olha a frente da casa. */
	public Direction frente() {
		return giro.rotate(Direction.NORTH);
	}

	/** Onde cai no mundo este lugar da planta ({@link Planta#lugar}). */
	public BlockPos onde(int lugar) {
		final int l = planta.largura(), f = planta.fundo(), x = lugar % l, y = lugar / (l * f), z = lugar / l % f;
		return switch (giro) {
			case CLOCKWISE_90 -> canto.offset(f - 1 - z, y, x);
			case CLOCKWISE_180 -> canto.offset(l - 1 - x, y, f - 1 - z);
			case COUNTERCLOCKWISE_90 -> canto.offset(z, y, l - 1 - x);
			default -> canto.offset(x, y, z);
		};
	}

	/** O bloco deste lugar, já virado para o lado certo; null = tanto faz. */
	public BlockState estado(int lugar) {
		final BlockState s = planta.estado(lugar);
		return s == null ? null : s.rotate(giro);
	}

	public BoundingBox caixa() {
		return new BoundingBox(canto.getX(), canto.getY(), canto.getZ(), canto.getX() + emX() - 1, canto.getY() + planta.altura() - 1, canto.getZ() + emZ() - 1);
	}

	/** O meio da casa, no chão. */
	public Vec3 meio() {
		return new Vec3(canto.getX() + emX() / 2.0, canto.getY() + 1, canto.getZ() + emZ() / 2.0);
	}
}
