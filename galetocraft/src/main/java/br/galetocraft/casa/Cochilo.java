package br.galetocraft.casa;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O descanso na rede ({@link RedeBlock}). De noite a pessoa dorme nela como numa cama, mas o lugar de renascer não muda; de dia, senta-se
 * de lado. Um galeto pequeno se ajeita junto: o que está no braço ou ao lado, ou o primeiro pequeno do Bando. Quando a pessoa se levanta,
 * ele volta para onde estava.
 */
public final class Cochilo {
	/**
	 * Medidas com a cabeceira ao norte, a partir do canto do bloco do meio: onde a pessoa se deita (o corpo vai dali 1,52 para o pé), onde se
	 * senta e onde fica o galeto em cada caso.
	 */
	static final Vec3 DEITA = new Vec3(0.5, 0.8, -0.08);
	private static final Vec3 SENTA = new Vec3(0.5, 0.62, 0.2), NO_COLO = new Vec3(0.5, 0.94, 0.86), AO_LADO = new Vec3(0.5, 0.55, 1.2);

	/** @param doBando veio do Bando só para isso (se estava no braço ou ao lado, quem o devolve é {@link ColoEMontaria}) */
	private record Junto(BlockPos meio, UUID galeto, GaloEntity corpo, boolean doBando) {}

	private static final Map<UUID, Junto> JUNTOS = new HashMap<>();

	private Cochilo() {}

	static void registrar() {
		EntitySleepEvents.ALLOW_BED.register((quem, onde, estado, cama) -> RedeBlock.eMeio(estado) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		EntitySleepEvents.MODIFY_SLEEPING_DIRECTION.register((quem, onde, lado) -> rede(quem.level(), onde) ? cabeceira(quem.level(), onde) : lado);
		EntitySleepEvents.SET_BED_OCCUPATION_STATE.register((quem, onde, estado, ocupada) -> RedeBlock.eMeio(estado));
		EntitySleepEvents.ALLOW_SETTING_SPAWN.register((quem, onde) -> !rede(quem.level(), onde));
		EntitySleepEvents.MODIFY_WAKE_UP_POSITION.register((quem, onde, estado, daCama) -> RedeBlock.eMeio(estado) ? levantar(quem, onde, estado.getValue(RedeBlock.FACING)) : daCama);
		ServerTickEvents.END_SERVER_TICK.register(s -> JUNTOS.entrySet().removeIf(e -> !continua(s, e.getKey(), e.getValue())));
		ServerPlayerEvents.LEAVE.register(p -> {
			final Junto j = JUNTOS.remove(p.getUUID());
			if (j != null)
				j.corpo.discard();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> JUNTOS.clear());
	}

	private static boolean rede(Level mundo, BlockPos meio) {
		return RedeBlock.eMeio(mundo.getBlockState(meio));
	}

	private static Direction cabeceira(Level mundo, BlockPos meio) {
		return mundo.getBlockState(meio).getValue(RedeBlock.FACING);
	}

	private static Vec3 ponto(BlockPos meio, Vec3 medida, Direction cabeceira) {
		return Vec3.atLowerCornerOf(meio).add(BlocoDoTerreiro.virar(medida, cabeceira));
	}

	/** Onde fica quem dorme nesta rede: no meio do pano, e não na ponta, como na cama (null = isto não é uma rede). */
	public static @Nullable Vec3 deitado(Level mundo, BlockPos meio) {
		return rede(mundo, meio) ? ponto(meio, DEITA, cabeceira(mundo, meio)) : null;
	}

	/** Um lugar de pé ao lado da rede, de preferência junto do meio (null = nenhum livre). */
	private static @Nullable Vec3 levantar(LivingEntity quem, BlockPos meio, Direction cabeceira) {
		for (int longe : new int[] { 0, 1, -1 })
			for (Direction lado : new Direction[] { cabeceira.getClockWise(), cabeceira.getCounterClockWise() }) {
				final Vec3 p = DismountHelper.findSafeDismountLocation(quem.getType(), quem.level(), meio.relative(cabeceira, longe).relative(lado), true);
				if (p != null)
					return p;
			}
		return null;
	}

	// ---------------------------------------------------------------- deitar e sentar

	/** Clique na rede: de noite deita, de dia senta. Quem já está sentado nela, de noite, se deita. */
	static void usar(ServerLevel mundo, BlockPos meio, ServerPlayer p) {
		if (!rede(mundo, meio) || p.isSpectator() || p.isSleeping() || GerenciadorRinhas.emRinha(p))
			return;
		final boolean noite = mundo.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, meio).canSleep(mundo);
		if (p.isPassenger()) {
			if (!noite || !sentado(p, meio))
				return;
			p.stopRiding();
		}
		if (AssentoEntity.em(mundo, meio) != null || mundo.players().stream().anyMatch(o -> dorme(o, meio))) {
			p.displayClientMessage(Textos.t("rede.ocupada").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Direction cabeceira = cabeceira(mundo, meio);
		if (noite)
			p.startSleepInBed(meio).ifLeft(problema -> {
				if (problema.message() != null)
					p.displayClientMessage(problema.message(), true);
			});
		else {
			// as pernas ficam para o lado de onde a pessoa veio
			final Direction lado = p.position().subtract(Vec3.atCenterOf(meio)).dot(cabeceira.getClockWise().getUnitVec3()) >= 0 ? cabeceira.getClockWise() : cabeceira.getCounterClockWise();
			AssentoEntity.sentar(mundo, ponto(meio, SENTA, cabeceira), lado.toYRot(), p);
		}
		if (dorme(p, meio) || sentado(p, meio))
			chamar(mundo, p, meio, cabeceira);
	}

	private static boolean dorme(LivingEntity quem, BlockPos meio) {
		return quem.isSleeping() && quem.getSleepingPos().filter(meio::equals).isPresent();
	}

	private static boolean sentado(ServerPlayer p, BlockPos meio) {
		return p.getVehicle() instanceof AssentoEntity a && a.blockPosition().equals(meio);
	}

	// ---------------------------------------------------------------- o galeto junto

	private static boolean pequeno(Guardado g) {
		return ColoFichas.braco(g.especie()) != null;
	}

	private static void chamar(ServerLevel mundo, ServerPlayer p, BlockPos meio, Direction cabeceira) {
		soltar(p.getUUID());
		final Guardado fora = ColoEMontaria.guardadoFora(p);
		final boolean eleMesmo = fora != null && pequeno(fora);
		final Guardado g = eleMesmo ? fora : Escolhido.time(p).stream().filter(Cochilo::pequeno).findFirst().orElse(null);
		if (g == null || GerenciadorRinhas.emCena(p))
			return;
		final boolean deitada = p.isSleeping();
		final GaloEntity c = GaloEntity.porCopia(mundo, g.especie(), g.individuo(), Papel.COMPANHIA, ponto(meio, deitada ? NO_COLO : AO_LADO, cabeceira),
				deitada ? cabeceira.toYRot() : p.getYRot());
		if (c == null)
			return;
		c.setInvulnerable(true);
		c.guiar(true);
		c.prender(true);
		c.setDormindo(true);
		if (eleMesmo)
			ColoEMontaria.foiSeDeitar(p);
		else
			PoleiroVida.sopro(mundo, c);
		JUNTOS.put(p.getUUID(), new Junto(meio, g.id(), c, !eleMesmo));
	}

	/** Está deitado na rede com esta pessoa? {@link ColoEMontaria} espera ele se levantar para pô-lo de volta no braço ou no chão. */
	static boolean deitou(ServerPlayer p) {
		return JUNTOS.containsKey(p.getUUID());
	}

	private static boolean continua(MinecraftServer s, UUID dono, Junto j) {
		final ServerPlayer p = s.getPlayerList().getPlayer(dono);
		final boolean fica = p != null && !j.corpo.isRemoved() && p.level() == j.corpo.level() && (dorme(p, j.meio) || sentado(p, j.meio)) && !GerenciadorRinhas.emRinha(p)
				&& !(j.doBando && j.galeto.equals(ColoEMontaria.quemEstaFora(p)))
				&& (s.getTickCount() % 20 != 0 || EquipeTreinador.de(p).equipe().stream().anyMatch(g -> g.id().equals(j.galeto)));
		if (!fica && !j.corpo.isRemoved()) {
			if (j.doBando)
				PoleiroVida.sopro((ServerLevel) j.corpo.level(), j.corpo);
			j.corpo.discard();
		}
		return fica;
	}

	private static void soltar(UUID dono) {
		final Junto j = JUNTOS.remove(dono);
		if (j != null)
			j.corpo.discard();
	}

	/** Só para o teste automático: o galeto que está na rede com esta pessoa (null = nenhum). */
	public static @Nullable GaloEntity testeJunto(ServerPlayer p) {
		final Junto j = JUNTOS.get(p.getUUID());
		return j == null ? null : j.corpo;
	}
}
