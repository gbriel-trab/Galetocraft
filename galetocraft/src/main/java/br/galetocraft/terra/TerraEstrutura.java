package br.galetocraft.terra;

import java.util.Optional;

import br.galetocraft.GaletocraftMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** O meio de uma terra: um terreiro redondo de pedra com a estátua gigante da espécie que manda ali. Quem manda é a mesma conta de {@link Terras}. */
public final class TerraEstrutura extends Structure {
	public static final MapCodec<TerraEstrutura> CODEC = simpleCodec(TerraEstrutura::new);
	static final Identifier TERREIRO = GaletocraftMod.id("terra/terreiro");

	private TerraEstrutura(StructureSettings ajustes) {
		super(ajustes);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
		final Terras.Terra t = !Solta.porComando(c) && Terras.pertoDeVila(c.registryAccess(), c.seed(), c.chunkPos()) ? null : Terras.nasceria(c.chunkGenerator(), c.randomState(), c.heightAccessor(), c.seed(), c.chunkPos());
		if (t == null)
			return Optional.empty();
		final BlockPos meio = t.centro();
		return Optional.of(new GenerationStub(meio, b -> {
			b.addPiece(PecaSolta.noMeio(c.structureTemplateManager(), TERREIRO, Rotation.NONE, false, meio));
			b.addPiece(PecaSolta.noMeio(c.structureTemplateManager(), GaletocraftMod.id("planta/estatua/" + t.especie()), Rotation.NONE, true, meio.above(2)));
		}));
	}

	@Override
	public StructureType<?> type() {
		return Tipos.TERRA;
	}
}
