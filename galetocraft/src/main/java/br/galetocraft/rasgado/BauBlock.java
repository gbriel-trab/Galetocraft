package br.galetocraft.rasgado;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.LugarBlock;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O baú que um galeto enterrou. Aparece no buraco do X, é de quem o achou e não se quebra. Aberto, entrega o que tinha e some: fica o buraco.
 *
 * <p>O desenho sai de {@code ferramentas/gerar_mapa_rasgado.py}.
 */
public final class BauBlock extends BlocoDoTerreiro implements EntityBlock {
	public static BauBlock BAU;
	/** Quantos ticks a tampa leva para subir, e quanto tempo depois de aberto ele some. */
	public static final int SOBE = 14;
	private static final int SOME = 120;
	private static final VoxelShape FORMA = box(1, 0, 1, 15, 14, 15);
	private static final int[] PENAS = { 0xF8F0DC, 0xE4D8BB, 0xC73A2C, 0xFFC23D };

	private BauBlock(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		BAU = ModBlocos.registrar("bau_do_galeto", BauBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD).lightLevel(e -> 4), ModBlocos.comDica("bau_do_galeto"));
		BauMemoria.TIPO = ModBlocos.memoria("bau_do_galeto", BauMemoria::new, BAU);
		PlayerBlockBreakEvents.BEFORE.register((mundo, quem, onde, estado, memoria) -> {
			if (!(memoria instanceof BauMemoria m) || m.ehDe(quem) || m.entregue())
				return true;
			if (quem instanceof ServerPlayer p)
				deOutro(p, m);
			return false;
		});
	}

	/** O baú que estava ali aparece, com a frente para quem cavou. */
	static void por(ServerPlayer p, BlockPos onde, int tesouro, long semente) {
		final ServerLevel mundo = p.level();
		mundo.setBlockAndUpdate(onde, BAU.defaultBlockState().setValue(FACING, p.getDirection().getOpposite()));
		if (mundo.getBlockEntity(onde) instanceof BauMemoria m)
			m.enterrado(p, tesouro, semente);
		mundo.playSound(null, onde, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1, 0.6f);
		mundo.playSound(null, onde, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.2f);
		mundo.sendParticles(Miudos.ESTRELINHA, onde.getX() + 0.5, onde.getY() + 1.2, onde.getZ() + 0.5, 10, 0.35, 0.15, 0.35, 0);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA;
	}

	/** Está num buraco: o que há embaixo não importa. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new BauMemoria(onde, estado);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p && mundo.getBlockEntity(onde) instanceof BauMemoria m)
			abrir(p, m, onde);
		return InteractionResult.SUCCESS;
	}

	private static void deOutro(ServerPlayer p, BauMemoria m) {
		p.displayClientMessage(Textos.t("rasgado.bau_de", m.dono()).withStyle(ChatFormatting.GOLD), true);
	}

	private static void abrir(ServerPlayer p, BauMemoria m, BlockPos onde) {
		if (m.aberto())
			return;
		if (!m.ehDe(p)) {
			deOutro(p, m);
			return;
		}
		m.abrir();
		final ServerLevel mundo = p.level();
		mundo.playSound(null, onde, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.8f, 0.9f);
		mundo.scheduleTick(onde, BAU, SOBE);
	}

	/** A tampa acabou de subir: o que há nele é da pessoa. Na segunda vez, ele some num punhado de penas. */
	@Override
	protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
		if (!(mundo.getBlockEntity(onde) instanceof BauMemoria m) || !m.aberto())
			return;
		final @Nullable ServerPlayer p = m.entregar(mundo);
		if (p != null) {
			for (int rgb : PENAS)
				mundo.sendParticles(ParticulasRinha.pena(rgb), onde.getX() + 0.5, onde.getY() + 0.9, onde.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.06);
			Rasgado.abriu(p, m.tesouro());
			mundo.scheduleTick(onde, BAU, SOME);
		} else if (m.entregue()) {
			mundo.removeBlock(onde, false);
			mundo.playSound(null, onde, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 0.6f, 0.7f);
			mundo.sendParticles(Miudos.NUVEM, onde.getX() + 0.5, onde.getY() + 0.6, onde.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.02);
		} else
			m.fechar(); // a pessoa saiu do jogo enquanto a tampa subia: ele espera por ela
	}

	/** Quem quebra o próprio baú (no modo criativo) também leva o que há nele. */
	@Override
	public BlockState playerWillDestroy(Level mundo, BlockPos onde, BlockState estado, Player quem) {
		if (quem instanceof ServerPlayer p && mundo.getBlockEntity(onde) instanceof BauMemoria m && m.ehDe(p) && !m.entregue()) {
			m.abrir();
			if (m.entregar(p.level()) != null)
				Rasgado.abriu(p, m.tesouro());
		}
		return super.playerWillDestroy(mundo, onde, estado, quem);
	}

}
