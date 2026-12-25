package br.galetocraft.jogador;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Pena que renasce (cartão 29): quem perdeu a Pena dorme e, de manhã, o primeiro do bando aparece ao lado da cama, canta e
 * deixa outra. O nível não se perde porque mora no jogador ({@link PenaDoJogador}). A visita tem hora para acabar e, seja
 * qual for o fim (o dono pegou, foi para longe, saiu do mundo), a Pena termina com ele.
 */
public final class PenaQueVolta {
	/** Em ticks depois de acordar: o galeto chega (a tela já clareou), canta, larga a Pena e some. */
	private static final int CHEGA = 12, CANTA = 24, LARGA = 56, SOME = 150;
	/** A Pena no chão espera o dono, parado ali perto, até aqui; depois vai para a mochila dele. */
	private static final int DESISTE = 1200;
	/** O dono a mais blocos que isto do lugar onde acordou foi embora. */
	private static final double LONGE = 14;

	private static final Map<UUID, Visita> VISITAS = new HashMap<>();

	private static final class Visita {
		int tique;
		ServerLevel mundo;
		Vec3 lugar;
		EquipeTreinador.Guardado guardado;
		GaloEntity galo;
		ItemEntity pena;
		/** A Pena já saiu do chão e está com o dono. */
		boolean entregue;
	}

	private PenaQueVolta() {}

	public static void registrar() {
		EntitySleepEvents.STOP_SLEEPING.register((quem, cama) -> {
			if (quem instanceof ServerPlayer j && dormiuANoite(j) && !temPena(j))
				VISITAS.compute(j.getUUID(), (id, v) -> {
					if (v != null && !v.entregue)
						return v;
					if (v != null)
						sumir(v);
					return new Visita();
				});
		});
		ServerTickEvents.END_SERVER_TICK.register(servidor -> VISITAS.entrySet().removeIf(v -> {
			final ServerPlayer j = servidor.getPlayerList().getPlayer(v.getKey());
			// morto, a visita espera ele voltar
			return j == null || j.isAlive() && andar(j, v.getValue());
		}));
		// saiu ou o mundo vai fechar: a Pena entra na mochila antes de o jogador ser salvo
		ServerPlayerEvents.LEAVE.register(PenaQueVolta::encerrar);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> quemEsta(s).forEach(PenaQueVolta::encerrar));
	}

	/** Os jogadores que estão no servidor. Um que nem chegou a abrir (porta ocupada, por exemplo) para sem ter a lista deles. */
	public static List<ServerPlayer> quemEsta(MinecraftServer s) {
		return s.getPlayerList() == null ? List.of() : List.copyOf(s.getPlayerList().getPlayers());
	}

	/** Tem uma Pena consigo: nas mãos, na mochila, no baú do Fim ou presa no cursor do inventário aberto. */
	public static boolean temPena(ServerPlayer j) {
		return j.getInventory().contains((ItemStack i) -> i.is(ModItens.PENA_CAPTURA))
				|| j.getEnderChestInventory().hasAnyMatching(i -> i.is(ModItens.PENA_CAPTURA))
				|| j.containerMenu.getCarried().is(ModItens.PENA_CAPTURA);
	}

	/**
	 * Está acordando de uma noite dormida: o jogo acabou de pular para a manhã (hora 0) ou o dia clareou com ele na cama.
	 * Levantar antes não vale. Com o relógio do mundo parado, vale o tempo de sono.
	 */
	private static boolean dormiuANoite(ServerPlayer j) {
		final long hora = j.level().getDayTime() % 24000;
		return hora == 0 || j.isSleepingLongEnough() && (hora >= 23000 || !j.level().getGameRules().get(GameRules.ADVANCE_TIME));
	}

	/** Um tick da visita. Devolve true quando ela acabou. */
	private static boolean andar(ServerPlayer j, Visita v) {
		v.tique++;
		if (v.tique < CHEGA)
			return false;
		if (v.tique == CHEGA && !chegar(j, v) || j.level() != v.mundo || j.position().distanceToSqr(v.lugar) > LONGE * LONGE
				|| v.tique == LARGA && temPena(j) || v.tique >= DESISTE) {
			fim(j, v);
			return true;
		}
		// saiu do chão: o dono pegou, ou algo a destruiu e ele ganha outra na hora
		if (v.pena != null && v.pena.isRemoved() && !v.entregue)
			entregar(j, v);
		if (v.entregue && v.galo.isRemoved())
			return true;
		if (v.tique == CANTA) {
			if (!v.galo.tocar(GaloEntity.CANTO))
				v.galo.tocar(GaloEntity.CANTAR);
			Vozes.cantar(v.galo);
		} else if (v.tique == LARGA)
			largar(j, v);
		else if (v.tique == SOME)
			sumir(v);
		return false;
	}

	/** O primeiro do bando aparece ao lado da cama. False se não há bando ou lugar: a Pena vai direto para a mochila. */
	private static boolean chegar(ServerPlayer j, Visita v) {
		v.mundo = j.level();
		v.lugar = j.position();
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(j).equipe();
		if (bando.isEmpty() || temPena(j))
			return false;
		v.guardado = bando.get(0);
		ColoEMontaria.deixou(j, v.guardado.id()); // já estava fora com ele: vai buscar a Pena
		final Vec3 onde = aoLado(j, BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(v.guardado.especie())));
		if (onde == null)
			return false;
		final float giro = (float) Math.toDegrees(Mth.atan2(onde.x - j.getX(), j.getZ() - onde.z));
		v.galo = GaloEntity.porCopia(v.mundo, v.guardado.especie(), v.guardado.individuo(), Papel.COMPANHIA, onde, giro);
		if (v.galo == null)
			return false;
		// veio só deixar a Pena: não passeia, não dorme, não briga
		v.galo.setInvulnerable(true);
		v.galo.removeAllGoals(o -> !(o instanceof LookAtPlayerGoal));
		fumaca(v);
		return true;
	}

	/**
	 * Um lugar no chão onde a espécie cabe, à vista do jogador e fora da cama. Prefere a dois passos dele, na frente dos
	 * olhos e sem a cama tapando os pés. Null se não há (cama apertada).
	 */
	private static Vec3 aoLado(ServerPlayer j, EntityType<?> tipo) {
		final float meia = tipo.getWidth() / 2;
		final BlockPos pe = j.blockPosition();
		final Vec3 olhar = Vec3.directionFromRotation(0, j.getYRot());
		return BlockPos.betweenClosedStream(pe.offset(-3, -1, -3), pe.offset(3, 1, 3))
				.filter(p -> !j.level().getBlockState(p).is(BlockTags.BEDS) && !j.level().getBlockState(p.below()).is(BlockTags.BEDS))
				.map(p -> DismountHelper.findSafeDismountLocation(tipo, j.level(), p.immutable(), true))
				.filter(Objects::nonNull)
				.filter(p -> p.subtract(j.position()).horizontalDistance() > 0.8 + meia
						&& !tipo.getDimensions().makeBoundingBox(p).intersects(j.getBoundingBox()) && aVista(j, p.add(0, tipo.getHeight() * 0.7, 0)))
				.min(Comparator.comparingDouble(p -> {
					final Vec3 ate = p.subtract(j.position()).multiply(1, 0, 1);
					return Math.abs(ate.length() - 2 - meia) + Math.abs(p.y - j.getY()) + 1.5 * (1 - ate.normalize().dot(olhar))
							+ (aVista(j, p.add(0, 0.1, 0)) ? 0 : 1);
				})).orElse(null);
	}

	private static boolean aVista(ServerPlayer j, Vec3 ponto) {
		return j.level().clip(new ClipContext(j.getEyePosition(), ponto, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, j))
				.getType() == HitResult.Type.MISS;
	}

	/** A Pena voa do bico até um passo à frente do jogador. Só ele pega. */
	private static void largar(ServerPlayer j, Visita v) {
		final Vec3 ateODono = j.position().subtract(v.galo.position()).multiply(1, 0, 1).normalize();
		final Vec3 bico = v.galo.position().add(ateODono.scale(v.galo.getBbWidth() / 2)).add(0, v.galo.getBbHeight() * 0.6, 0);
		final Vec3 falta = j.position().subtract(ateODono.scale(1.2)).subtract(bico);
		v.pena = new ItemEntity(v.mundo, bico.x, bico.y, bico.z, new ItemStack(ModItens.PENA_CAPTURA), falta.x * 0.1, 0.12, falta.z * 0.1);
		v.pena.setTarget(j.getUUID());
		v.pena.setPickUpDelay(30);
		v.pena.setUnlimitedLifetime();
		v.mundo.addFreshEntity(v.pena);
		v.mundo.playSound(null, bico.x, bico.y, bico.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 1.4f);
		Recados.avisar(j, Recados.Assunto.PENA, Textos.t("pena_volta.deixou", Apelidos.nome(v.guardado)), ChatFormatting.GOLD, true, null);
	}

	private static void sumir(Visita v) {
		if (v.galo == null || v.galo.isRemoved())
			return;
		fumaca(v);
		v.galo.discard();
	}

	private static void fumaca(Visita v) {
		v.mundo.sendParticles(ParticleTypes.POOF, v.galo.getX(), v.galo.getY(0.4), v.galo.getZ(), 12, v.galo.getBbWidth() / 3,
				v.galo.getBbHeight() / 4, v.galo.getBbWidth() / 3, 0.02);
	}

	private static void encerrar(ServerPlayer j) {
		final Visita v = VISITAS.remove(j.getUUID());
		if (v != null)
			fim(j, v);
	}

	/** Acaba a visita sem perder a Pena. */
	private static void fim(ServerPlayer j, Visita v) {
		sumir(v);
		if (v.pena != null)
			v.pena.discard();
		if (!v.entregue)
			entregar(j, v);
	}

	/** Se a Pena não ficou com o dono, vai para a mochila dele; cheia, cai aos pés dele e só ele pega. */
	private static void entregar(ServerPlayer j, Visita v) {
		v.entregue = true;
		if (temPena(j))
			return;
		final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);
		// no criativo a mochila cheia engole o item: por isso a vaga é conferida antes
		if (j.getInventory().getFreeSlot() < 0 || !j.getInventory().add(pena)) {
			final ItemEntity noChao = j.drop(pena, false);
			if (noChao != null) {
				noChao.setTarget(j.getUUID());
				noChao.setUnlimitedLifetime();
			}
		}
		j.level().playSound(null, j.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
		if (v.pena == null)
			Recados.avisar(j, Recados.Assunto.PENA, Textos.t("pena_volta.mochila"), ChatFormatting.GOLD, true, null);
		else // o recado de que um galeto a deixou já está guardado
			j.displayClientMessage(Textos.t("pena_volta.mochila").withStyle(ChatFormatting.GOLD), true);
	}
}
