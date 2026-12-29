package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

	/** Os Mestres de longe: ensinam e têm casa como os outros, mas não são dos sete e não pintam pluma no estandarte. */
	public static final List<String> DE_FORA = List.of("granizo", "penumbra");

	private static final AttachmentType<List<String>> VENCIDOS_DE_FORA = AttachmentRegistry.create(GaletocraftMod.id("mestres_de_fora"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.STRING.listOf()), AttachmentSyncPredicate.targetOnly()));

	private Plumas() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Plumas dos Mestres: {}, {}", TIPO, VENCIDOS_DE_FORA);
	}

	/** Os dos sete já vencidos, na ordem em que foram vencidos. */
	public static List<String> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	public static boolean venceu(Player jogador, String slug) {
		return de(jogador).contains(slug) || jogador.getAttachedOrElse(VENCIDOS_DE_FORA, List.of()).contains(slug);
	}

	/** Todo Mestre já vencido, dos sete ou de longe. */
	public static List<String> vencidos(Player jogador) {
		final List<String> l = new ArrayList<>(de(jogador));
		l.addAll(jogador.getAttachedOrElse(VENCIDOS_DE_FORA, List.of()));
		return List.copyOf(l);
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
		if (primeira && DE_FORA.contains(slug)) {
			final List<String> l = new ArrayList<>(jogador.getAttachedOrElse(VENCIDOS_DE_FORA, List.of()));
			l.add(slug);
			jogador.setAttached(VENCIDOS_DE_FORA, List.copyOf(l));
			Recados.avisar(jogador, Recados.Assunto.MESTRE, Textos.t("plumas.de_fora", Textos.t("mestres.do." + slug)), ChatFormatting.GOLD, false, null);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.2f);
		} else if (primeira) {
			final List<String> l = new ArrayList<>(de(jogador));
			l.add(slug);
			jogador.setAttached(TIPO, List.copyOf(l));
			// a recompensa que o jogador vê e ouve: na arena, se ela ainda está de pé, e no Galetário
			LequeDePlumas.pintar(jogador, slug);
			final int n = Math.min(l.size(), MESTRES.size());
			Recados.avisar(jogador, Recados.Assunto.PLUMA, Textos.t("plumas.pintou", Textos.t("mestres.do." + slug), n), ChatFormatting.GOLD, false, null);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.0f + n * 0.07f);
			Caderneta.marcar(jogador, Caderneta.Meta.PLUMA);
			if (todas(jogador)) {
				Recados.avisar(jogador, Recados.Assunto.NOITE, Textos.t("plumas.todas", Component.keybind("key.galetocraft.galetario")), ChatFormatting.GOLD, false, null);
				Caderneta.marcar(jogador, Caderneta.Meta.SETE_PLUMAS);
			}
		}
		EventosRinha.VENCEU_MESTRE.invoker().venceu(jogador, slug, primeira);
	}
}
