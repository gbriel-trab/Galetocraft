package br.galetocraft.trabalho;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * As mãos de quem trabalha: um galeto quebra e põe blocos sempre em nome do dono. O que o dono não pode mexer (o começo do mundo
 * num servidor, o terreno que outro mod guarda, o modo aventura), o galeto também não pode.
 */
public final class Maos {
	/** A ferramenta que o galeto faz de conta que tem, pelo nível do talento: o de nível 1 tira ferro, o de nível 2 tira diamante. */
	private static final List<ItemStack> PICARETAS = List.of(ItemStack.EMPTY, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.IRON_PICKAXE),
			new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.NETHERITE_PICKAXE));

	private static boolean trabalhando;

	private Maos() {}

	/** Quem está quebrando este bloco agora é um galeto, em nome da pessoa, e não ela? Quem ouve a quebra de blocos pergunta aqui. */
	public static boolean trabalhando() {
		return trabalhando;
	}

	/** Pergunta a quem guarda o lugar se este bloco pode ser quebrado. */
	static boolean deixam(ServerLevel mundo, ServerPlayer quem, BlockPos p, BlockState estado, @Nullable BlockEntity memoria) {
		trabalhando = true;
		try {
			if (PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(mundo, quem, p, estado, memoria))
				return true;
			PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(mundo, quem, p, estado, memoria);
			return false;
		} finally {
			trabalhando = false;
		}
	}

	/** Conta a quem ouve que este bloco foi quebrado. */
	static void quebrou(ServerLevel mundo, ServerPlayer quem, BlockPos p, BlockState estado, @Nullable BlockEntity memoria) {
		trabalhando = true;
		try {
			PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(mundo, quem, p, estado, memoria);
		} finally {
			trabalhando = false;
		}
	}

	/** Quem responde pelo que o galeto faz: o dono, se está neste mundo; senão, alguém de mentira com a identidade dele. */
	public static ServerPlayer porQuem(ServerLevel mundo, UUID dono, String nome) {
		return mundo.getPlayerByUUID(dono) instanceof ServerPlayer p ? p : FakePlayer.get(mundo, new GameProfile(dono, "[" + nome + "]"));
	}

	/** O bico deste galeto vale por qual picareta. */
	public static ItemStack picareta(int nivelDoTalento) {
		return PICARETAS.get(Math.clamp(nivelDoTalento, 0, PICARETAS.size() - 1));
	}

	/** Dá para o dono mexer neste lugar? */
	public static boolean pode(ServerLevel mundo, ServerPlayer quem, BlockPos p) {
		return mundo.isLoaded(p) && mundo.isInWorldBounds(p) && mundo.mayInteract(quem, p)
				&& !quem.blockActionRestricted(mundo, p, quem.gameMode.getGameModeForPlayer());
	}

	/** É coisa que nenhum galeto quebra: rocha-mãe, baú, bancada com coisa dentro e tudo o que tem memória. */
	public static boolean intocavel(ServerLevel mundo, BlockPos p, BlockState estado) {
		return estado.isAir() || estado.getDestroySpeed(mundo, p) < 0 || estado.hasBlockEntity();
	}

	/**
	 * Quebra este bloco e devolve o que ele dá com esta ferramenta (pode ser nada). Null = não quebrou, porque não pode ou porque é
	 * {@link #intocavel}. A experiência do minério cai ali mesmo.
	 */
	public static @Nullable List<ItemStack> quebrar(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack ferramenta, @Nullable Entity galeto) {
		return tirar(mundo, quem, p, ferramenta, galeto, true);
	}

	/** O mesmo que {@link #quebrar}, sem o som nem a poeira: a árvore que tomba leva este bloco com ela. */
	static @Nullable List<ItemStack> levar(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack ferramenta, @Nullable Entity galeto) {
		return tirar(mundo, quem, p, ferramenta, galeto, false);
	}

	private static @Nullable List<ItemStack> tirar(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack ferramenta, @Nullable Entity galeto, boolean aVista) {
		final BlockState estado = mundo.getBlockState(p);
		if (intocavel(mundo, p, estado) || !pode(mundo, quem, p))
			return null;
		final BlockEntity memoria = mundo.getBlockEntity(p);
		if (memoria instanceof Container || !deixam(mundo, quem, p, estado, memoria))
			return null;
		final boolean serve = !estado.requiresCorrectToolForDrops() || ferramenta.isCorrectToolForDrops(estado);
		final List<ItemStack> caiu = serve ? Block.getDrops(estado, mundo, p, memoria, quem, ferramenta) : List.of();
		if (!(aVista ? mundo.destroyBlock(p, false, galeto == null ? quem : galeto) : mundo.setBlock(p, estado.getFluidState().createLegacyBlock(), Block.UPDATE_ALL)))
			return null;
		if (serve)
			estado.spawnAfterBreak(mundo, p, ferramenta, true);
		quebrou(mundo, quem, p, estado, memoria);
		return caiu;
	}

	/** Põe este bloco aqui, se o lugar está livre (ar, água, mato baixo), ele fica de pé e ninguém está dentro. Não cobra o material. */
	public static boolean por(ServerLevel mundo, ServerPlayer quem, BlockPos p, BlockState estado) {
		final BlockState antes = mundo.getBlockState(p);
		if (!antes.canBeReplaced() || !pode(mundo, quem, p) || !estado.canSurvive(mundo, p) || !mundo.isUnobstructed(estado, p, CollisionContext.empty()))
			return false;
		if (!mundo.setBlock(p, estado, Block.UPDATE_ALL))
			return false;
		final var som = estado.getSoundType();
		mundo.playSound(null, p, som.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, (som.getVolume() + 1) / 2, som.getPitch() * 0.8f);
		mundo.gameEvent(GameEvent.BLOCK_PLACE, p, GameEvent.Context.of(quem, estado));
		return true;
	}
}
