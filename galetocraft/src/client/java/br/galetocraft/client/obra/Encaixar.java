package br.galetocraft.client.obra;

import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.obra.Casas.Casa;
import br.galetocraft.trabalho.obra.Custos;
import br.galetocraft.trabalho.obra.Encaixe;
import br.galetocraft.trabalho.obra.ObraNaTela;
import br.galetocraft.trabalho.obra.Prancheta;
import br.galetocraft.trabalho.obra.Vistoria;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Encaixar uma casa no terreno: ela aparece meio transparente para onde a pessoa olha. A tecla de lançar (ou a roda do mouse com Shift)
 * vira a casa, um clique manda construir e Shift com clique desiste. Enquanto dura, os cliques não quebram nem põem bloco nenhum.
 */
public final class Encaixar {
	/** Até onde se aponta, quanto se pode andar para longe da prancheta, e de quantos em quantos ticks o mesmo lugar é visto de novo. */
	private static final int ALCANCE = 48, LONGE = Custos.LONGE + 16, CONFERE = 10;
	/** Quantos ticks se espera o servidor, e quantos a recusa dele fica escrita. */
	private static final int ESPERA = 60, FICA = 80;

	private static @Nullable BlockPos prancheta;
	private static String planta = "", variante = "";
	private static Rotation giro = Rotation.NONE;
	private static @Nullable Encaixe casa;
	private static @Nullable Vistoria vistoria;
	/** Por que o servidor não deixou, e até quando isso fica escrito. */
	private static Vistoria.@Nullable Nao recusa;
	private static int tiques, espera, recusada;

	private Encaixar() {}

	static void registrar() {
		ClientTickEvents.START_CLIENT_TICK.register(Encaixar::cliques);
		ClientTickEvents.END_CLIENT_TICK.register(Encaixar::apontar);
		AoSair.registrar(Encaixar::cancelar);
	}

	/** A tela fecha e a casa aparece no terreno, com a frente para quem olha. */
	public static void comecar(BlockPos daPrancheta, String id, String cor) {
		cancelar();
		Demarcar.cancelar();
		prancheta = daPrancheta;
		planta = id;
		variante = cor;
		giro = Encaixe.giroPara(Minecraft.getInstance().player.getDirection().getOpposite());
	}

	public static void cancelar() {
		prancheta = null;
		casa = null;
		vistoria = null;
		recusa = null;
		espera = 0;
	}

	public static boolean encaixando() {
		return prancheta != null;
	}

	/** A casa no lugar para onde se aponta agora, ou null se ainda não se apontou para lugar nenhum. */
	public static @Nullable Encaixe casa() {
		return prancheta == null ? null : casa;
	}

	public static String planta() {
		return planta;
	}

	static @Nullable Vistoria vistoria() {
		return vistoria;
	}

	/** Por que não dá para construir aqui, ou null se dá. */
	public static Vistoria.@Nullable Nao problema() {
		final Vistoria.Nao p = vistoria == null ? null : vistoria.primeiro();
		return p != null ? p : tiques < recusada ? recusa : null;
	}

	/** Quantos blocos de pedra o chão torto vai pedir. */
	public static int alicerce() {
		return vistoria == null || !vistoria.serve() ? 0 : vistoria.pedras();
	}

	/** Os cliques e a tecla de virar são daqui antes de o Minecraft os ver. */
	private static void cliques(Minecraft mc) {
		if (prancheta == null || mc.player == null)
			return;
		if (mc.screen instanceof PauseScreen || mc.player.isDeadOrDying() || mc.player.isSpectator()) {
			cancelar();
			return;
		}
		if (mc.screen != null)
			return;
		while (GaletocraftClient.TECLA_LANCAR.consumeClick())
			virar(mc.player.isShiftKeyDown() ? -1 : 1);
		final boolean clicou = gastar(mc.options.keyAttack) | gastar(mc.options.keyUse);
		gastar(mc.options.keyPickItem);
		if (!clicou)
			return;
		if (mc.player.isShiftKeyDown()) {
			cancelar();
			tocar(mc, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.8f);
		} else
			construir(mc);
	}

	private static boolean gastar(KeyMapping tecla) {
		boolean clicou = false;
		while (tecla.consumeClick())
			clicou = true;
		tecla.setDown(false);
		return clicou;
	}

	private static void construir(Minecraft mc) {
		if (casa == null || vistoria == null || espera > 0)
			return;
		if (!vistoria.serve()) {
			tocar(mc, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.5f);
			return;
		}
		espera = ESPERA;
		ClientPlayNetworking.send(new ObraNaTela.Pedido(prancheta, ObraNaTela.Acao.COMECAR, java.util.Optional.of(ObraNaTela.Lugar.de(casa))));
	}

	/** O servidor respondeu: a obra começou, ou há uma coisa que só ele sabe. */
	static void respondeu(ObraNaTela.Resposta r) {
		if (!r.onde().equals(prancheta))
			return;
		espera = 0;
		if (r.nao().isEmpty()) {
			cancelar();
			return;
		}
		recusa = r.nao().get();
		recusada = tiques + FICA;
		tocar(Minecraft.getInstance(), SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.5f);
	}

	private static void tocar(Minecraft mc, SoundEvent som, float tom) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(som, tom, 0.6f));
	}

	/** Vira a casa um quarto de volta para um lado ou para o outro. */
	public static void virar(int passos) {
		giro = giro.getRotated(passos > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90);
		vistoria = null;
		tocar(Minecraft.getInstance(), SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.4f);
	}

	/** A roda do mouse com Shift vira a casa. Devolve se a roda foi usada aqui. */
	public static boolean roda(double quanto) {
		final Minecraft mc = Minecraft.getInstance();
		if (prancheta == null || mc.screen != null || mc.player == null || !mc.player.isShiftKeyDown() || quanto == 0)
			return false;
		virar(quanto > 0 ? 1 : -1);
		return true;
	}

	private static void apontar(Minecraft mc) {
		tiques++;
		espera = Math.max(0, espera - 1);
		final LocalPlayer eu = mc.player;
		if (prancheta == null || eu == null || mc.level == null)
			return;
		if (!eu.position().closerThan(Vec3.atCenterOf(prancheta), LONGE) || mc.level.hasChunkAt(prancheta) && !(mc.level.getBlockEntity(prancheta) instanceof Prancheta)) {
			cancelar();
			return;
		}
		final Casa c = Casas.pronta(planta, variante);
		if (c == null || mc.screen != null)
			return;
		if (eu.pick(ALCANCE, 1, true) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) {
			final Encaixe nova = Encaixe.em(mc.level, c.planta, h.getBlockPos(), giro);
			if (vistoria == null || tiques % CONFERE == 0 || casa == null || !nova.canto().equals(casa.canto()) || nova.giro() != casa.giro()) {
				casa = nova;
				vistoria = Vistoria.de(mc.level, prancheta, nova);
			}
		}
	}
}
