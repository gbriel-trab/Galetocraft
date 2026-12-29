package br.galetocraft.trabalho.area;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Um pedaço de chão marcado com a estaca, e o que se faz nele.
 *
 * @param x0     o canto de menor x e z, e o de maior ({@code x1}, {@code z1}), os dois dentro da área
 * @param y      a altura da estaca: é nela que o chão da área fica
 * @param medida o fundo ou a altura, nas fainas que se medem
 */
public record Area(Faina faina, int x0, int z0, int x1, int z1, int y, int medida) {
	/** O maior lado. */
	public static final int LADO = 32;
	/** Quanto se olha acima da estaca para aplainar, e acima e abaixo dela para achar árvore e roça num terreno torto. */
	private static final int ALTO = 12, TORTO = 8, DEGRAUS = 2;
	/** Quanto o muro desce para encostar no chão torto. */
	static final int ALICERCE = 3;

	public static final Codec<Area> CODEC = RecordCodecBuilder.create(i -> i.group(
			StringRepresentable.fromEnum(Faina::values).fieldOf("faina").forGetter(Area::faina),
			Codec.INT.fieldOf("x0").forGetter(Area::x0),
			Codec.INT.fieldOf("z0").forGetter(Area::z0),
			Codec.INT.fieldOf("x1").forGetter(Area::x1),
			Codec.INT.fieldOf("z1").forGetter(Area::z1),
			Codec.INT.fieldOf("y").forGetter(Area::y),
			Codec.INT.optionalFieldOf("medida", 0).forGetter(Area::medida)).apply(i, Area::new));

	/** Da estaca (que fica de fora, na quina) até o canto apontado. */
	public static Area de(Faina faina, BlockPos estaca, int cantoX, int cantoZ, int medida) {
		final int dx = lado(cantoX - estaca.getX()), dz = lado(cantoZ - estaca.getZ());
		final int ax = estaca.getX() + Integer.signum(dx), az = estaca.getZ() + Integer.signum(dz), bx = estaca.getX() + dx, bz = estaca.getZ() + dz;
		return new Area(faina, Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz), estaca.getY(), Math.clamp(medida, 0, faina.maior()));
	}

	private static int lado(int d) {
		return d == 0 ? 1 : Math.clamp(d, -LADO, LADO);
	}

	/** A roça que uma estaca de antes de haver áreas cuidava: um quadrado em volta dela. */
	public static Area antiga(BlockPos estaca, int raio) {
		return new Area(Faina.ROCA, estaca.getX() - raio, estaca.getZ() - raio, estaca.getX() + raio, estaca.getZ() + raio, estaca.getY(), 0);
	}

	public int largura() {
		return x1 - x0 + 1;
	}

	public int fundo() {
		return z1 - z0 + 1;
	}

	public int chao() {
		return largura() * fundo();
	}

	/** Quantos blocos o muro ou o piso pede, num chão liso. */
	public int blocos() {
		return medida == 0 || largura() < 3 || fundo() < 3 ? chao() * Math.max(1, medida) : (chao() - (largura() - 2) * (fundo() - 2)) * medida;
	}

	/** Tudo o que se olha à procura de serviço. */
	public BoundingBox caixa() {
		return switch (faina) {
			case CAVAR -> new BoundingBox(x0, y - medida, z0, x1, y + ALTO, z1);
			case LENHA -> new BoundingBox(x0, y - TORTO, z0, x1, y + TORTO, z1);
			case ROCA -> new BoundingBox(x0, y - DEGRAUS, z0, x1, y + DEGRAUS, z1);
			case CONSTRUIR -> medida == 0 ? new BoundingBox(x0, y - 1, z0, x1, y - 1, z1) : new BoundingBox(x0, y - ALICERCE, z0, x1, y + medida - 1, z1);
		};
	}

	/** O que se mostra a quem marca: até onde se cava ou se levanta. */
	public BoundingBox aVista() {
		return switch (faina) {
			case CAVAR -> new BoundingBox(x0, y - medida, z0, x1, medida == 0 ? y : y - 1, z1);
			case CONSTRUIR -> medida == 0 ? new BoundingBox(x0, y - 1, z0, x1, y - 1, z1) : new BoundingBox(x0, y, z0, x1, y + medida - 1, z1);
			default -> new BoundingBox(x0, y, z0, x1, y, z1);
		};
	}

	public boolean dentro(BlockPos p) {
		return caixa().isInside(p);
	}

	/** Está na beirada da área, vista de cima? */
	boolean naBeira(int x, int z) {
		return x == x0 || x == x1 || z == z0 || z == z1;
	}

	/** Quantos trabalham nela ao mesmo tempo: a grande chama mais. */
	public int lugares() {
		return 1 + Math.min(2, chao() / 80);
	}
}
