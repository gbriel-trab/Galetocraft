package br.galetocraft.trabalho.base;

import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Jeito;
import br.galetocraft.trabalho.Toada;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** O que o Curioso acha enquanto trabalha: uma coisinha de vez em quando. */
public final class Achadinho {
	private static final ResourceKey<LootTable> TABELA = ResourceKey.create(Registries.LOOT_TABLE, GaletocraftMod.id("trabalho/achadinho"));

	private Achadinho() {}

	/** Em algum destes serviços ele achou alguma coisa? */
	public static boolean achou(UUID galeto, int servicos, RandomSource sorte) {
		return Jeito.de(galeto) == Jeito.CURIOSO && sorte.nextDouble() < servicos / (double) Toada.acha();
	}

	public static List<ItemStack> oque(ServerLevel mundo, BlockPos onde) {
		return mundo.getServer().reloadableRegistries().getLootTable(TABELA)
				.getRandomItems(new LootParams.Builder(mundo).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(onde)).create(LootContextParamSets.COMMAND));
	}

	/** Ele espia, e a coisinha pula do lado dele. */
	public static void mostrar(ServerLevel mundo, GaloEntity c, ItemStack oque) {
		c.tocar(Jeito.CURIOSO.mania);
		final ItemEntity e = new ItemEntity(mundo, c.getX(), c.getY(0.8), c.getZ(), oque);
		final Vec3 lado = Vec3.directionFromRotation(0, c.getYRot() + 60);
		e.setDeltaMovement(lado.x * 0.1, 0.26, lado.z * 0.1);
		e.setPickUpDelay(20);
		mundo.addFreshEntity(e);
		mundo.playSound(null, c.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7f, 1.4f);
	}
}
