package br.galetocraft.terra;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Uma construção solta no mapa: uma peça só, virada para qualquer lado, em chão plano, longe de toda vila e do meio de uma terra ({@link Terras}). */
public final class Solta extends Structure {
	public static final MapCodec<Solta> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Identifier.CODEC.fieldOf("peca").forGetter(s -> s.peca),
			Codec.INT.optionalFieldOf("abaixo", 0).forGetter(s -> s.abaixo), Codec.INT.optionalFieldOf("ladeira", 7).forGetter(s -> s.ladeira),
			Codec.BOOL.optionalFieldOf("na_agua", false).forGetter(s -> s.naAgua)).apply(i, Solta::new));

	private final Identifier peca;
	/** Quantas camadas da peça ficam embaixo do chão, e a maior diferença de altura que o terreno pode ter. */
	private final int abaixo, ladeira;
	private final boolean naAgua;

	private Solta(StructureSettings ajustes, Identifier peca, int abaixo, int ladeira, boolean naAgua) {
		super(ajustes);
		this.peca = peca;
		this.abaixo = abaixo;
		this.ladeira = ladeira;
		this.naAgua = naAgua;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
		final Rotation giro = Rotation.getRandom(c.random());
		final Vec3i tam = c.structureTemplateManager().getOrCreate(this.peca).getSize(giro);
		if (!porComando(c) && (Terras.pertoDeVila(c.registryAccess(), c.seed(), c.chunkPos()) || Terras.pertoDoMeio(c.registryAccess(), c.seed(), c.chunkPos())
				|| CasasDosMestres.daqui(this.peca) != null && Terras.pertoDe(Maravilhas.CONJUNTO, c.registryAccess(), c.seed(), c.chunkPos(), 4)))
			return Optional.empty();
		final int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ();
		final BlockPos chao = Chao.achar(c.chunkGenerator(), c.heightAccessor(), c.randomState(), x, z, Math.min(tam.getX(), tam.getZ()) / 2, this.ladeira, this.naAgua);
		if (chao == null)
			return Optional.empty();
		return Optional.of(new GenerationStub(chao, b -> b.addPiece(PecaSolta.noMeio(c.structureTemplateManager(), this.peca, giro, false, chao.below(this.abaixo)))));
	}

	/** Posta à mão, com {@code /place}: quem escolhe o lugar é a pessoa, e a distância das outras não conta. O comando aceita qualquer bioma; o mundo, nunca o vazio. */
	static boolean porComando(GenerationContext c) {
		return c.validBiome().test(c.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_VOID));
	}

	@Override
	public StructureType<?> type() {
		return Tipos.SOLTA;
	}
}
