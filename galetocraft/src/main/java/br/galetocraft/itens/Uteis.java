package br.galetocraft.itens;

import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** O que ajuda a pessoa só de estar com ela: o Ímã de Ferradura e a Sela de Corrida no bolso, o Paraquedas de Plumas na mão. */
public final class Uteis {
	/** O paraquedas só abre a esta altura do chão, em blocos: num pulinho ele fica quieto. */
	private static final int ABRE_A = 3;
	/** De quantos em quantos ticks se olha o bolso de cada pessoa. */
	private static final int CADA = 2;

	private Uteis() {}

	public static void registrar() {
		RedeDeDescanso.registrar();
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (!p.isAlive() || p.isSpectator())
					continue;
				if (paraquedasNaMao(p))
					p.resetFallDistance();
				if ((s.getTickCount() + p.getId()) % CADA == 0 && !p.isSecondaryUseActive() && noBolso(p, ModItens.IMA))
					puxar(p);
			}
		});
	}

	/** Está em algum lugar da mochila (ou na outra mão)? */
	public static boolean noBolso(Player p, Item qual) {
		return p.getInventory().contains(i -> i.is(qual));
	}

	public static boolean temSela(Player p) {
		return noBolso(p, ModItens.SELA);
	}

	// ---------------------------------------------------------------- o ímã

	/** O que está solto no chão vem até a pessoa. O que alguém jogou fora fica onde está, e o que não cabe na mochila também. */
	private static void puxar(ServerPlayer p) {
		final double longe = Numeros.IMA_BLOCOS;
		for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(longe), e -> e.isAlive() && !e.hasPickUpDelay() && !(e.getOwner() instanceof Player) && !Premios.deOutro(e, p))) {
			if (p.getInventory().getFreeSlot() < 0 && p.getInventory().getSlotWithRemainingSpace(e.getItem()) < 0)
				continue;
			final Vec3 ate = p.position().add(0, 0.6, 0).subtract(e.position());
			final double d = ate.length();
			if (d > longe || d < 0.3)
				continue;
			// quanto mais perto, mais depressa: chega num pulo só, e um degrau não o segura
			e.setDeltaMovement(ate.scale((0.2 + 0.35 * (1 - d / longe)) / d).add(0, e.onGround() ? 0.16 : 0.03, 0));
			e.hurtMarked = true;
			if (p.getRandom().nextInt(4) == 0)
				p.level().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE)), e.getX(), e.getY() + 0.25, e.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
		}
	}

	// ---------------------------------------------------------------- o paraquedas

	public static boolean paraquedasNaMao(Player p) {
		return p.getMainHandItem().is(ModItens.PARAQUEDAS) || p.getOffhandItem().is(ModItens.PARAQUEDAS);
	}

	/**
	 * Ele deve estar aberto agora? Vale nos dois lados e para quem se vê de longe.
	 *
	 * @param estava já estava aberto: uma vez aberto, só fecha no chão
	 */
	public static boolean aberto(Player p, boolean estava) {
		if (!paraquedasNaMao(p) || p.onGround() || p.isSpectator() || p.isPassenger() || p.isInWater() || p.isInLava() || p.isFallFlying() || p.onClimbable() || p.getAbilities().flying)
			return false;
		if (estava)
			return true;
		if (p.getY() >= p.yOld)
			return false;
		final BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int i = 1; i <= ABRE_A; i++)
			if (p.level().getBlockState(q.set(p.getBlockX(), p.getBlockY() - i, p.getBlockZ())).blocksMotion())
				return false;
		return true;
	}

	/** A velocidade de quem desce de paraquedas: freia macio e nunca passa da descida certa. */
	public static Vec3 descendo(Vec3 anda) {
		// entre um freio e outro o Minecraft puxa 0,08 para baixo e segura 2% no ar: a conta já desconta os dois
		final double freio = 0.45, sobra = (1 - freio) * 0.98, certa = (0.08 * sobra - Numeros.PARAQUEDAS_DESCE / 20.0 * (1 - sobra)) / freio;
		return anda.y >= certa ? anda : new Vec3(anda.x, anda.y + (certa - anda.y) * freio, anda.z);
	}
}
