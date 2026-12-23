package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rinha.EventosRinha;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * As sete plumas do estandarte (ideia 19): que Mestres este jogador já venceu, na ordem em que venceu. Cada um pinta uma
 * pluma para sempre. Abre também vagas no poleiro, a cadeira na calçada e a Noite dos sete.
 */
public final class Plumas {
	/** Os sete, na ordem das plumas do estandarte. */
	public static final List<String> MESTRES = List.of("braseiro", "mare", "verdejar", "cascalho", "ventania", "faisca", "terreiro");

	public static final AttachmentType<List<String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("plumas"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.STRING.listOf()), AttachmentSyncPredicate.targetOnly()));

	private Plumas() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Plumas dos Mestres: {}", TIPO);
	}

	/** Os Mestres vencidos, na ordem em que foram vencidos. */
	public static List<String> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	public static boolean venceu(Player jogador, String slug) {
		return de(jogador).contains(slug);
	}

	public static int quantas(Player jogador) {
		return de(jogador).size();
	}

	public static boolean todas(Player jogador) {
		return de(jogador).containsAll(MESTRES);
	}

	/** Venceu este Mestre: pinta a pluma, se ainda não estava pintada, e avisa o jogo. */
	public static void vencer(ServerPlayer jogador, String slug) {
		final boolean primeira = !venceu(jogador, slug);
		if (primeira) {
			final List<String> l = new ArrayList<>(de(jogador));
			l.add(slug);
			jogador.setAttached(TIPO, List.copyOf(l));
		}
		EventosRinha.VENCEU_MESTRE.invoker().venceu(jogador, slug, primeira);
	}
}
