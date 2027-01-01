package br.galetocraft.regiao;

import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.trabalho.base.Turma;

/** O marco do recanto: a pedra com um vaso em cima. Põe-se num canto da base, e o que há em volta diz que região aquele canto é. */
public final class MarcoBlock extends BlocoDoTerreiro implements EntityBlock {
	/** Quantas estrelas estão acesas na pedra. */
	public static final IntegerProperty ESTRELAS = IntegerProperty.create("estrelas", 0, Recanto.ESTRELAS);
	/** Mais longe que isto o pedido de ninguém é aceito (a tela fecha antes). */
	private static final double LONGE = 8;
	private static final VoxelShape DESENHO = Shapes.box(3 / 16.0, 0, 3 / 16.0, 13 / 16.0, 15 / 16.0, 13 / 16.0);
	private static final Map<Direction, VoxelShape> COLISAO = colisao(DESENHO);

	public static MarcoBlock MARCO;
	/** Abre a tela do marco: quem sabe abrir telas é o cliente, que se apresenta aqui. */
	public static Consumer<BlockPos> abrir = p -> {};

	/** Cliente → servidor: o dono escolhe a região que quer montar neste marco ("" = a que ele achar parecida). */
	public record Escolher(BlockPos onde, String regiao) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("marco_escolher"));
		static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Escolher::onde, ByteBufCodecs.stringUtf8(32), Escolher::regiao, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	private MarcoBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(ESTRELAS, 0));
	}

	public static void registrar() {
		MARCO = ModBlocos.registrar("marco", MarcoBlock::new, propriedades().sound(SoundType.STONE).mapColor(MapColor.STONE).lightLevel(s -> s.getValue(ESTRELAS) * 4), ModBlocos.comDica("marco"));
		MarcoMemoria.registrar(MARCO);
		Recanto.registrar();
		Andancas.registrar();
		PayloadTypeRegistry.playC2S().register(Escolher.TIPO, Escolher.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Escolher.TIPO, (p, ctx) -> escolher(ctx.player(), p));
	}

	/** Confere e faz. Devolve se o pedido valeu. */
	public static boolean escolher(Player jogador, Escolher p) {
		if (!jogador.position().closerThan(Vec3.atCenterOf(p.onde), LONGE) || !(jogador.level().getBlockEntity(p.onde) instanceof MarcoMemoria m) || !m.ehDe(jogador))
			return false;
		m.escolher(p.regiao);
		return true;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(ESTRELAS);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return DESENHO;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return COLISAO.get(estado.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new MarcoMemoria(onde, estado);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return (m, onde, s, b) -> {
			if (!(b instanceof MarcoMemoria marco))
				return;
			if (m instanceof ServerLevel servidor)
				marco.tick(servidor);
			else
				MarcoMemoria.ar.accept(marco);
		};
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (mundo instanceof ServerLevel servidor && quem instanceof Player p && servidor.getBlockEntity(onde) instanceof MarcoMemoria m) {
			m.tomarPosse(p);
			m.contar(servidor);
			Turma.notar(servidor, p.getUUID(), onde);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult alvo) {
		if (mundo.isClientSide())
			abrir.accept(onde);
		else if (mundo.getBlockEntity(onde) instanceof MarcoMemoria m && m.dono() == null)
			m.tomarPosse(quem); // posto por comando, sem dono: é de quem mexer primeiro
		return InteractionResult.SUCCESS;
	}
}
