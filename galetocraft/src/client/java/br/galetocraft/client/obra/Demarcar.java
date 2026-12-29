package br.galetocraft.client.obra;

import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.AreaNaTela;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.base.Estaca;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Marcar a área de uma estaca no próprio mundo: a pessoa aponta o outro canto, a roda do mouse diz o fundo ou a altura, e um clique
 * marca. Shift e clique desistem.
 */
public final class Demarcar {
	/** Até onde se aponta. */
	private static final double ALCANCE = 48;

	private static @Nullable BlockPos estaca;
	private static Faina faina = Faina.ROCA;
	private static int medida;
	private static @Nullable Area area;

	private Demarcar() {}

	static void registrar() {
		ClientTickEvents.START_CLIENT_TICK.register(Demarcar::cliques);
		ClientTickEvents.END_CLIENT_TICK.register(Demarcar::apontar);
		AoSair.registrar(Demarcar::cancelar);
	}

	/** Escolhido o que se vai fazer: a tela fecha e as cordas seguem a mira. */
	public static void comecar(BlockPos daEstaca, Faina oque) {
		Encaixar.cancelar();
		estaca = daEstaca;
		faina = oque;
		medida = oque.comeca();
		area = null;
	}

	public static void cancelar() {
		estaca = null;
		area = null;
	}

	public static boolean demarcando() {
		return estaca != null;
	}

	/** A área para onde se aponta agora, ou null. */
	public static @Nullable Area area() {
		return estaca == null ? null : area;
	}

	static @Nullable BlockPos estaca() {
		return estaca;
	}

	/** Os cliques são daqui antes de o Minecraft os ver. */
	private static void cliques(Minecraft mc) {
		if (estaca == null || mc.player == null)
			return;
		if (mc.screen instanceof PauseScreen || mc.player.isDeadOrDying() || mc.player.isSpectator()) {
			cancelar();
			return;
		}
		if (mc.screen != null)
			return;
		while (GaletocraftClient.TECLA_LANCAR.consumeClick())
			mudar(mc.player.isShiftKeyDown() ? -1 : 1);
		final boolean clicou = gastar(mc.options.keyAttack) | gastar(mc.options.keyUse);
		gastar(mc.options.keyPickItem);
		if (!clicou)
			return;
		if (mc.player.isShiftKeyDown()) {
			cancelar();
			tocar(mc, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.8f);
		} else if (area != null) {
			final BlockPos e = estaca;
			// o canto que não encosta na estaca
			final int x = area.x0() > e.getX() ? area.x1() : area.x0(), z = area.z0() > e.getZ() ? area.z1() : area.z0();
			ClientPlayNetworking.send(new AreaNaTela.Marcar(e, faina, x, z, medida));
			cancelar();
		}
	}

	private static boolean gastar(KeyMapping tecla) {
		boolean clicou = false;
		while (tecla.consumeClick())
			clicou = true;
		tecla.setDown(false);
		return clicou;
	}

	private static void tocar(Minecraft mc, SoundEvent som, float tom) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(som, tom, 0.6f));
	}

	/** Mais fundo, ou mais alto. */
	public static void mudar(int quanto) {
		final int nova = Math.clamp(medida + quanto, 0, faina.maior());
		if (nova == medida)
			return;
		medida = nova;
		tocar(Minecraft.getInstance(), SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.2f + 0.03f * nova);
	}

	/** A roda do mouse muda o fundo ou a altura. Devolve se a roda foi usada aqui. */
	public static boolean roda(double quanto) {
		final Minecraft mc = Minecraft.getInstance();
		if (estaca == null || mc.screen != null || mc.player == null || !faina.acaba() || quanto == 0)
			return false;
		mudar(quanto > 0 ? 1 : -1);
		return true;
	}

	private static void apontar(Minecraft mc) {
		final LocalPlayer eu = mc.player;
		if (estaca == null || eu == null || mc.level == null)
			return;
		if (!eu.position().closerThan(Vec3.atCenterOf(estaca), AreaNaTela.LONGE) || mc.level.hasChunkAt(estaca) && !(mc.level.getBlockEntity(estaca) instanceof Estaca)) {
			cancelar();
			return;
		}
		if (mc.screen != null)
			return;
		final Vec3 p = mira(eu);
		area = Area.de(faina, estaca, Mth.floor(p.x), Mth.floor(p.z), medida);
	}

	/** Para onde se aponta: o chão da mira (árvore e capim não tapam a vista) ou, olhando por cima de tudo, onde o olhar encontraria o chão da estaca. */
	private static Vec3 mira(LocalPlayer eu) {
		final Vec3 olhos = eu.getEyePosition(), olhar = eu.getLookAngle();
		final BlockPos chao = BlockGetter.traverseBlocks(olhos, olhos.add(olhar.scale(ALCANCE)), eu.level(), (mundo, p) -> {
			final BlockState s = mundo.getBlockState(p);
			return s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || mundo.clipWithInteractionOverride(olhos, olhos.add(olhar.scale(ALCANCE)), p, s.getCollisionShape(mundo, p), s) == null ? null : p.immutable();
		}, mundo -> null);
		if (chao != null)
			return chao.getCenter();
		final double desce = estaca.getY() - olhos.y;
		final double ate = Math.abs(olhar.y) > 1e-3 && desce / olhar.y > 0 ? Math.min(ALCANCE, desce / olhar.y) : ALCANCE;
		return olhos.add(olhar.scale(ate));
	}
}
