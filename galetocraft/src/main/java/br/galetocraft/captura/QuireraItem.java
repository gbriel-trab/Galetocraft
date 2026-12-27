package br.galetocraft.captura;

import java.util.Comparator;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.rival.Rivais;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Quirera: jogada no chão, o galeto do mato mais perto vem comer ({@link QuireraGoal}) e perde a cisma. Sem ninguém que possa
 * vir, ela não se gasta.
 */
public final class QuireraItem extends ItemDoTerreiro {
	private static final int BLOCOS = ContaDaPena.numero("quirera", "blocos");
	/** Quantos dos mais perto olhar, para não procurar caminho para o mato inteiro. */
	private static final int OLHA = 6;

	public QuireraItem(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		return !(jogador instanceof ServerPlayer p) || jogar(p, jogador.getItemInHand(mao)) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	private static boolean jogar(ServerPlayer jogador, ItemStack pilha) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Vec3 chao = chao(mundo, jogador);
		if (chao == null)
			return nao(jogador, "quirera.no_chao");
		final List<GaloEntity> perto = mundo.getEntitiesOfClass(GaloEntity.class, AABB.ofSize(chao, 2 * BLOCOS, 2 * BLOCOS, 2 * BLOCOS),
				g -> g.desafiavel() && g.capturavel() && (!g.papel().rival() || Rivais.ehRival(g, jogador)) && g.distanceToSqr(chao) <= BLOCOS * BLOCOS);
		final GaloEntity quem = perto.stream().filter(QuireraGoal::comFome).sorted(Comparator.comparingDouble(g -> g.distanceToSqr(chao))).limit(OLHA)
				.filter(g -> alcanca(g, chao)).findFirst().orElse(null);
		if (quem == null)
			return nao(jogador, perto.isEmpty() || perto.stream().anyMatch(QuireraGoal::comFome) ? "quirera.ninguem" : "quirera.ja_comeram");
		mundo.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, pilha.copyWithCount(1)), chao.x, chao.y + 0.2, chao.z, 14, 0.25, 0.05, 0.25, 0.04);
		mundo.playSound(null, chao.x, chao.y, chao.z, SoundEvents.CROP_PLANTED, SoundSource.PLAYERS, 1, 1.2f);
		pilha.consume(1, jogador);
		QuireraGoal.chamar(quem, chao, jogador);
		jogador.displayClientMessage(Textos.t("quirera.vem", quem.dadosEspecie().nome()).withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	private static boolean nao(ServerPlayer jogador, String porque) {
		jogador.displayClientMessage(Textos.t(porque).withStyle(ChatFormatting.GOLD), true);
		return false;
	}

	/** O chão para onde ele olha; de lado na parede ou olhando para o nada, o chão logo embaixo. */
	private static @Nullable Vec3 chao(ServerLevel mundo, ServerPlayer jogador) {
		final BlockHitResult mira = getPlayerPOVHitResult(mundo, jogador, ClipContext.Fluid.NONE);
		if (mira.getType() == HitResult.Type.BLOCK && mira.getDirection() == Direction.UP)
			return seco(mundo, mira.getLocation());
		final Vec3 ponto = mira.getLocation().add(mira.getType() == HitResult.Type.BLOCK ? mira.getDirection().getUnitVec3().scale(0.4) : Vec3.ZERO);
		final BlockHitResult embaixo = mundo.clip(new ClipContext(ponto, ponto.subtract(0, 6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, jogador));
		return embaixo.getType() == HitResult.Type.BLOCK && embaixo.getDirection() == Direction.UP ? seco(mundo, embaixo.getLocation()) : null;
	}

	private static @Nullable Vec3 seco(ServerLevel mundo, Vec3 onde) {
		return mundo.getFluidState(BlockPos.containing(onde.add(0, 0.1, 0))).isEmpty() ? onde : null;
	}

	private static boolean alcanca(GaloEntity g, Vec3 chao) {
		if (g.distanceToSqr(chao) < 4)
			return true;
		final Path caminho = g.getNavigation().createPath(BlockPos.containing(chao.add(0, 0.1, 0)), 1);
		return caminho != null && caminho.canReach();
	}
}
