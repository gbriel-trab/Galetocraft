package br.galetocraft.captura;

import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Vassoura Atrás da Porta: pendurada na parede de cabeça para baixo, nenhuma visita do mato chega a 32 blocos dela. Quem já
 * está por ali fica. O desenho sai de ferramentas/arte_do_mato.py.
 */
public final class VassouraBlock extends BlocoDoTerreiro {
	private static final int LONGE = ContaDaPena.numero("vassoura", "blocos");
	private static final Map<Direction, VoxelShape> FORMA = Shapes.rotateHorizontal(Shapes.or(box(6, 0, 12, 10, 10, 16), box(3, 10, 11, 13, 16, 16)));

	public static final VassouraBlock BLOCO = ModBlocos.registrar("vassoura", VassouraBlock::new,
			BlockBehaviour.Properties.of().strength(0.4f).sound(SoundType.GRASS).noCollision().noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY),
			new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(
					Component.translatable("block.galetocraft.vassoura.dica").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
					Component.translatable("block.galetocraft.vassoura.como").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))))));
	/** O próprio Minecraft guarda onde estão as vassouras, como guarda as camas: achar uma por perto não custa nada. */
	private static final PoiType PONTO = PointOfInterestHelper.register(GaletocraftMod.id("vassoura"), 0, 1, BLOCO);

	private VassouraBlock(BlockBehaviour.Properties propriedades) {
		super(propriedades);
	}

	static void carregar() {}

	/** Tem uma vassoura na parede perto demais daqui para uma visita chegar. */
	public static boolean espanta(ServerLevel mundo, BlockPos onde) {
		return mundo.getPoiManager().getInRange(t -> t.value() == PONTO, onde, LONGE, PoiManager.Occupancy.ANY).findAny().isPresent();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		final BlockState estado = super.getStateForPlacement(onde);
		for (Direction lado : onde.getNearestLookingDirections())
			if (lado.getAxis().isHorizontal() && estado.setValue(FACING, lado.getOpposite()).canSurvive(onde.getLevel(), onde.getClickedPos()))
				return estado.setValue(FACING, lado.getOpposite());
		return null;
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		final Direction frente = estado.getValue(FACING);
		final BlockPos parede = onde.relative(frente.getOpposite());
		return mundo.getBlockState(parede).isFaceSturdy(mundo, parede, frente);
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado,
			BlockPos posDoVizinho, BlockState vizinho, RandomSource sorte) {
		return lado == estado.getValue(FACING).getOpposite() && !estado.canSurvive(mundo, onde) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(estado, mundo, agenda, onde, lado, posDoVizinho, vizinho, sorte);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA.get(estado.getValue(FACING));
	}

	@Override
	protected boolean isPathfindable(BlockState estado, PathComputationType tipo) {
		return true;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (quem instanceof ServerPlayer p)
			p.displayClientMessage(Textos.t("vassoura.posta", LONGE).withStyle(ChatFormatting.GOLD), true);
	}
}
