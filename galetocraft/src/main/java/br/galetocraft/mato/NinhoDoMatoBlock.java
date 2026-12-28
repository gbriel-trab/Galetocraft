package br.galetocraft.mato;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.ModBlocos;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O ninho que um galeto do mato deixou escondido: nasce com o mundo, na superfície, nas cavernas, no Nether e no Fim. Cheio, dá o
 * que o lugar tem ({@link Achados}), clicando ou quebrando; depois fica vazio. O desenho sai de ferramentas/arte_do_mato.py.
 */
public final class NinhoDoMatoBlock extends Block {
	/** Ainda ninguém mexeu nele. */
	public static final BooleanProperty CHEIO = BooleanProperty.create("cheio");
	private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 6, 15);

	public static final NinhoDoMatoBlock BLOCO = ModBlocos.registrar("ninho_do_mato", NinhoDoMatoBlock::new, BlockBehaviour.Properties.of().strength(0.4f)
			.sound(SoundType.GRASS).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY), ModBlocos.comDica("ninho_do_mato"));
	/** O Minecraft guarda onde estão os cheios, como guarda as camas: o companheiro fareja sem custo nenhum. */
	private static PoiType ponto;

	private NinhoDoMatoBlock(BlockBehaviour.Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(CHEIO, true));
	}

	static void registrar() {
		ponto = PointOfInterestHelper.register(GaletocraftMod.id("ninho_do_mato"), 0, 1, Set.of(BLOCO.defaultBlockState()));
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.VEGETAL_DECORATION, onde("ninho_da_superficie"));
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_DECORATION, onde("ninho_da_caverna"));
		BiomeModifications.addFeature(BiomeSelectors.foundInTheNether(), GenerationStep.Decoration.UNDERGROUND_DECORATION, onde("ninho_do_nether"));
		BiomeModifications.addFeature(BiomeSelectors.foundInTheEnd(), GenerationStep.Decoration.VEGETAL_DECORATION, onde("ninho_do_fim"));
	}

	static PoiType ponto() {
		return ponto;
	}

	private static ResourceKey<PlacedFeature> onde(String nome) {
		return ResourceKey.create(Registries.PLACED_FEATURE, GaletocraftMod.id(nome));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		estados.add(CHEIO);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos pos, CollisionContext quem) {
		return FORMA;
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos pos) {
		return mundo.getBlockState(pos.below()).isFaceSturdy(mundo, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess ticks, BlockPos pos, Direction lado, BlockPos vizinho,
			BlockState doVizinho, RandomSource sorte) {
		return lado == Direction.DOWN && !canSurvive(estado, mundo, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(estado, mundo, ticks, pos, lado, vizinho, doVizinho, sorte);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos pos, Player quem, BlockHitResult mira) {
		if (!estado.getValue(CHEIO))
			return InteractionResult.PASS;
		if (mundo instanceof ServerLevel servidor && quem instanceof ServerPlayer p) {
			mundo.setBlock(pos, estado.setValue(CHEIO, false), Block.UPDATE_ALL);
			for (ItemStack i : Achados.noNinho(Achados.lugar(servidor, pos), mundo.getRandom()))
				popResource(mundo, pos, i);
			esvaziou(servidor, pos, p);
		}
		return InteractionResult.SUCCESS;
	}

	private static void esvaziou(ServerLevel mundo, BlockPos pos, ServerPlayer p) {
		mundo.playSound(null, pos, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 0.8f, 1.1f);
		ExperienceOrb.award(mundo, pos.getCenter(), 1 + mundo.getRandom().nextInt(3));
		Achados.mexeu(p, pos);
	}

	@Override
	public void playerDestroy(Level mundo, Player quem, BlockPos pos, BlockState estado, @Nullable BlockEntity memoria, ItemStack comQue) {
		super.playerDestroy(mundo, quem, pos, estado, memoria, comQue);
		if (estado.getValue(CHEIO) && quem instanceof ServerPlayer p)
			esvaziou((ServerLevel) mundo, pos, p);
	}

	/** Cai o que o ninho tem, e a palha dele. */
	@Override
	protected List<ItemStack> getDrops(BlockState estado, LootParams.Builder como) {
		final List<ItemStack> cai = new ArrayList<>(List.of(new ItemStack(Items.WHEAT)));
		if (estado.getValue(CHEIO)) {
			final BlockPos pos = BlockPos.containing(como.getParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN));
			cai.addAll(Achados.noNinho(Achados.lugar(como.getLevel(), pos), como.getLevel().getRandom()));
		}
		return cai;
	}
}
