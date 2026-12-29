package br.galetocraft.captura;

import br.galetocraft.efeito.Miudos;
import java.util.EnumSet;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tem quirera no chão para ele: vem, até dormindo ou cismado, e come por uns 10 segundos. Quando acaba, não está mais de birra
 * com ninguém. Um susto o tira dali, mas ele volta.
 */
public final class QuireraGoal extends Goal {
	/** O milho, quem o jogou e até que tique do mundo vale a pena vir. */
	private record Refeicao(Vec3 onde, UUID quem, long ate) {}

	private static final AttachmentType<Refeicao> REFEICAO = AttachmentRegistry.create(GaletocraftMod.id("refeicao"));
	/** O dia ({@link Dia}) em que ele comeu. */
	private static final AttachmentType<Long> COMEU = AttachmentRegistry.create(GaletocraftMod.id("comeu_quirera"), b -> b.persistent(Codec.LONG));

	/** Quanto ele leva comendo, em tiques, e por quanto tempo o milho o espera. */
	public static final int COME = 20 * ContaDaPena.numero("quirera", "segundos"), ESPERA = 1200;
	private static final double PRESSA = 1.35;
	/** De quanto em quanto tempo ele dá uma bicada. */
	private static final int BICADA = 9;

	private final GaloEntity galo;
	private int comendo, parado;

	public QuireraGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Quirera: {} {}", REFEICAO, COMEU);
	}

	/** Ainda não comeu hoje, nem está comendo. */
	static boolean comFome(GaloEntity g) {
		return !comendo(g) && g.getAttachedOrElse(COMEU, 0L) != Dia.hoje((ServerLevel) g.level());
	}

	/** Está vindo comer, ou comendo: não é hora de ir embora. */
	public static boolean comendo(GaloEntity g) {
		return g.hasAttached(REFEICAO);
	}

	static void chamar(GaloEntity g, Vec3 onde, ServerPlayer quem) {
		g.setAttached(REFEICAO, new Refeicao(onde, quem.getUUID(), g.level().getGameTime() + ESPERA));
		CoisasDoMato.Milho.mostrar(g, onde, false);
	}

	@Override
	public boolean canUse() {
		final Refeicao r = this.galo.getAttached(REFEICAO);
		if (r == null)
			return false;
		if (this.galo.level().getGameTime() <= r.ate() && this.galo.capturavel())
			return !this.galo.isAssustado() && !this.galo.preso();
		this.galo.removeAttached(REFEICAO);
		return false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.comendo = this.parado = 0;
		this.galo.sossegar();
	}

	@Override
	public void tick() {
		final Refeicao r = this.galo.getAttached(REFEICAO);
		if (r == null)
			return;
		this.galo.getLookControl().setLookAt(r.onde().x, r.onde().y, r.onde().z, 30, 60);
		if (this.comendo == 0) {
			// o bico alcança; ou alguma coisa não o deixa chegar mais perto
			final double falta = r.onde().subtract(this.galo.position()).horizontalDistance() - this.galo.getBbWidth() / 2;
			if (falta > 0.55 && (this.parado < 60 || falta > 3)) {
				if (this.galo.getNavigation().isDone()) {
					this.galo.getNavigation().moveTo(r.onde().x, r.onde().y, r.onde().z, this.galo.modPasseio() * PRESSA);
					this.parado += 5;
				}
				return;
			}
			this.galo.getNavigation().stop();
			CoisasDoMato.Milho.mostrar(this.galo, r.onde(), true);
		}
		if (this.comendo % Math.max(20, this.galo.clipes().ticks("ciscar")) == 0)
			this.galo.tocar("ciscar");
		if (++this.comendo % BICADA == 0)
			bicar(r.onde());
		if (this.comendo >= COME)
			satisfeito(r);
	}

	private void bicar(Vec3 onde) {
		final ServerLevel mundo = (ServerLevel) this.galo.level();
		mundo.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItens.QUIRERA)), onde.x, onde.y + 0.1, onde.z, 3, 0.15, 0.02, 0.15, 0.05);
		mundo.playSound(null, onde.x, onde.y, onde.z, SoundEvents.PARROT_EAT, SoundSource.NEUTRAL, 0.5f, 1.1f + 0.05f * (this.comendo / BICADA % 3));
	}

	private void satisfeito(Refeicao r) {
		final ServerLevel mundo = (ServerLevel) this.galo.level();
		this.galo.removeAttached(REFEICAO);
		this.galo.setAttached(COMEU, Dia.hoje(mundo));
		this.galo.embravecer(false); // de barriga cheia, passa a braveza
		Cisma.esquecer(this.galo);
		this.galo.tocar(GaloEntity.CANTAR);
		Vozes.festejar(this.galo);
		mundo.sendParticles(Miudos.CORACAO, this.galo.getX(), this.galo.getBoundingBox().maxY + 0.2, this.galo.getZ(), 4, 0.25, 0.15, 0.25, 0);
		if (mundo.getPlayerByUUID(r.quem()) instanceof ServerPlayer p)
			p.displayClientMessage(Textos.t("quirera.comeu", this.galo.dadosEspecie().nome(), ContaDaPena.TENTATIVAS).withStyle(ChatFormatting.GREEN), true);
	}
}
