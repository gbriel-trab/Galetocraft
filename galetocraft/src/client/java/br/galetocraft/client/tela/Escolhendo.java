package br.galetocraft.client.tela;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.AoSair;
import br.galetocraft.rinha.RedeRinha;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Trocar de escolhido sem abrir nada: as setas de cima e de baixo do teclado, ou a roda do mouse com a tecla de lançar apertada. A mesma
 * tecla, num toque, solta ou guarda o escolhido; segurada, abre a {@link TelaRoda}, com tudo o que se pode fazer com ele.
 */
public final class Escolhendo {
	public static final KeyMapping ANTES = tecla("antes", InputConstants.KEY_UP), DEPOIS = tecla("depois", InputConstants.KEY_DOWN);
	/** Quantos tiques é "segurar"; quantos a barra fica aberta, com os nomes, depois de uma troca; e quanto se espera pelo servidor. */
	private static final int SEGURAR = 6, MOSTRA = 45, ESPERA = 40;

	/** Quem a pessoa acabou de escolher: vale na tela dela antes de o servidor confirmar. */
	private static @Nullable UUID previsto;
	private static int esperando, mostra, segurando;
	/** Rolou o mouse com a tecla apertada: soltá-la já não lança ninguém. {@code presa} = ela desceu fora daqui, e só conta depois de subir. */
	private static boolean rolou, presa;

	private Escolhendo() {}

	private static KeyMapping tecla(String nome, int qual) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.galetocraft." + nome, InputConstants.Type.KEYSYM, qual, GaletocraftClient.TECLA_EQUIPE.getCategory()));
	}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(Escolhendo::tique);
		AoSair.registrar(() -> {
			previsto = null;
			esperando = mostra = segurando = 0;
			rolou = presa = false;
		});
	}

	private static void tique(Minecraft mc) {
		esperando = Math.max(0, esperando - 1);
		mostra = Math.max(0, mostra - 1);
		final LocalPlayer eu = mc.player;
		if (eu != null && (esperando == 0 || previsto != null && previsto.equals(Escolhido.qual(eu))))
			previsto = null;
		final boolean livre = eu != null && mc.screen == null && !eu.isSpectator() && !Bandinha.lutando() && !Visor.aberto();
		final boolean festa = Bandinha.naRinha() || PularFesta.agora(); // a barra do time ainda não voltou à tela: só o toque vale, para pular a festa
		int passos = 0;
		while (ANTES.consumeClick())
			passos--;
		while (DEPOIS.consumeClick())
			passos++;
		if (livre && !festa && passos != 0)
			passar(eu, passos);
		if (livre && (Encaixar.encaixando() || Demarcar.demarcando())) {
			segurando = 0; // ali a tecla vira a casa ou muda a área
			return;
		}
		boolean toque = false;
		while (GaletocraftClient.TECLA_LANCAR.consumeClick())
			toque = true;
		final boolean embaixo = GaletocraftClient.TECLA_LANCAR.isDown();
		if (!livre || presa) {
			presa = !livre || embaixo; // fechou a tela com a tecla ainda apertada: ela só volta a valer depois de subir
			segurando = 0;
			rolou = false;
			return;
		}
		if (embaixo) {
			if (++segurando == SEGURAR && !rolou && !festa && !EquipeTreinador.de(eu).equipe().isEmpty())
				mc.setScreen(new TelaRoda(true));
			return;
		}
		if ((toque || segurando > 0) && segurando < SEGURAR && !rolou)
			ClientPlayNetworking.send(new RedeRinha.Lancar());
		segurando = 0;
		rolou = false;
	}

	/** A roda do mouse. Devolve true se ela trocou de galeto, e não o item da mão. */
	public static boolean roda(double alto) {
		final Minecraft mc = Minecraft.getInstance();
		if (alto == 0 || mc.player == null || mc.screen != null || mc.player.isSpectator() || presa || Bandinha.naRinha() || PularFesta.agora() || !GaletocraftClient.TECLA_LANCAR.isDown() || EquipeTreinador.de(mc.player).equipe().size() < 2)
			return false;
		rolou = true;
		passar(mc.player, alto > 0 ? -1 : 1);
		return true;
	}

	/** Anda tantos lugares na barra do time, dando a volta. */
	static void passar(LocalPlayer eu, int passos) {
		final List<Guardado> bando = EquipeTreinador.de(eu).equipe();
		final Guardado ele = de(eu);
		mostra = MOSTRA;
		if (bando.size() > 1)
			escolher(eu, bando.get(Math.floorMod(bando.indexOf(ele) + passos, bando.size())));
	}

	/** Passa a ser este: a tela muda na hora, e o servidor fica sabendo. */
	static void escolher(LocalPlayer eu, Guardado quem) {
		mostra = MOSTRA;
		if (quem == de(eu))
			return;
		previsto = quem.id();
		esperando = ESPERA;
		ClientPlayNetworking.send(new Escolhido.Pedido(quem.id()));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.3f, 0.8f));
	}

	/** O escolhido, como a pessoa o vê agora (null = o Bando está vazio). */
	public static @Nullable Guardado de(LocalPlayer eu) {
		return Escolhido.de(EquipeTreinador.de(eu).equipe(), qual(eu));
	}

	/** O Bando com o escolhido na frente. */
	public static List<Guardado> time(LocalPlayer eu) {
		return Escolhido.time(EquipeTreinador.de(eu).equipe(), qual(eu));
	}

	private static @Nullable UUID qual(LocalPlayer eu) {
		return previsto != null ? previsto : Escolhido.qual(eu);
	}

	/** Quantos tiques a barra ainda fica aberta, com os nomes e as teclas. */
	static int mostrando() {
		return mostra;
	}
}
