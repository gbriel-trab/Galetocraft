package br.galetocraft.cura;

import java.util.Map;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O Curador: um ninho de palha com cinco ovinhos, um para cada vaga do Bando. Um clique e o Bando inteiro está inteiro; os ovinhos
 * acendem um a um, cada um com a sua nota.
 *
 * <p>O desenho sai de {@code ferramentas/gerar_curador.py}.
 */
public final class CuradorBlock extends BlocoDoTerreiro {
	public static CuradorBlock CURADOR;
	/** Quantos ovinhos estão acesos. */
	public static final IntegerProperty ACESOS = IntegerProperty.create("acesos", 0, EquipeTreinador.VAGAS_EQUIPE);
	/** Tiques entre um ovinho e o outro, e quanto eles ficam todos acesos. */
	private static final int PASSO = 5, FESTA = 50;
	private static final Map<Direction, VoxelShape> FORMA = Shapes.rotateHorizontal(Shapes.or(box(1, 0, 1, 15, 10, 15), box(0, 10, 0, 16, 13, 16), box(2, 13, 13, 14, 22, 15)));
	private static final Map<Direction, VoxelShape> COLISAO = colisao(Shapes.or(box(1, 0, 1, 15, 10, 15), box(0, 10, 0, 16, 13, 16)));

	private CuradorBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(ACESOS, 0));
	}

	public static void registrar() {
		CURADOR = ModBlocos.registrar("curador", CuradorBlock::new,
				propriedades().mapColor(MapColor.WOOD).sound(SoundType.WOOD).lightLevel(e -> e.getValue(ACESOS) * 3 / 2 + (e.getValue(ACESOS) > 0 ? 4 : 0)), ModBlocos.comDica("curador"));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(ACESOS);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA.get(estado.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return COLISAO.get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (quem instanceof ServerPlayer p && mundo instanceof ServerLevel s)
			usar(s, onde, estado, p);
		return InteractionResult.SUCCESS;
	}

	private static void usar(ServerLevel mundo, BlockPos onde, BlockState estado, ServerPlayer p) {
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		Guia.marcar(p, Passo.CURAR);
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("curador.sem_bando").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (!Saude.alguemFerido(p)) {
			p.displayClientMessage(Textos.t("curador.inteiros").withStyle(ChatFormatting.GREEN), true);
			mundo.playSound(null, onde, SoundEvents.CHICKEN_AMBIENT, SoundSource.BLOCKS, 0.7f, 1.3f);
			return;
		}
		Saude.curar(p);
		p.displayClientMessage(Textos.t("curador.pronto").withStyle(ChatFormatting.GREEN), true);
		acender(mundo, onde, estado, 1);
	}

	private static void acender(ServerLevel mundo, BlockPos onde, BlockState estado, int quantos) {
		mundo.setBlock(onde, estado.setValue(ACESOS, quantos), UPDATE_ALL);
		mundo.scheduleTick(onde, CURADOR, quantos < EquipeTreinador.VAGAS_EQUIPE ? PASSO : FESTA);
		// dó, ré, mi, sol, dó
		final float[] notas = { 0.707f, 0.794f, 0.891f, 1.059f, 1.414f };
		mundo.playSound(null, onde, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, notas[quantos - 1]);
		// os ovinhos moram em arco no modelo (ferramentas/gerar_curador.py)
		final int meio = Math.abs(quantos - 3);
		final Vec3 ovo = Vec3.atLowerCornerOf(onde).add(virar(new Vec3((12.6 - 2.3 * (quantos - 1)) / 16, 1.02, (meio == 0 ? 7.6 : meio == 1 ? 6.6 : 4.4) / 16), estado.getValue(FACING)));
		mundo.sendParticles(ParticleTypes.HAPPY_VILLAGER, ovo.x, ovo.y, ovo.z, 3, 0.06, 0.05, 0.06, 0);
		if (quantos == EquipeTreinador.VAGAS_EQUIPE) {
			mundo.playSound(null, onde, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.35f, 1.6f);
			mundo.sendParticles(ParticleTypes.HEART, onde.getX() + 0.5, onde.getY() + 1.5, onde.getZ() + 0.5, 6, 0.4, 0.25, 0.4, 0);
		}
	}

	@Override
	protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
		final int n = estado.getValue(ACESOS);
		if (n >= EquipeTreinador.VAGAS_EQUIPE)
			mundo.setBlock(onde, estado.setValue(ACESOS, 0), UPDATE_ALL);
		else if (n > 0)
			acender(mundo, onde, estado, n + 1);
	}
}
