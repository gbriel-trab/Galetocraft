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
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * As nove plumas do estandarte (ideia 19): que Mestres este jogador já venceu, na ordem em que venceu. Cada um pinta uma
 * pluma para sempre. Abre também vagas no poleiro, a cadeira na calçada e a Noite dos Mestres.
 */
public final class Plumas {
	/** Os nove, na ordem das plumas do estandarte: um de cada elemento e, no fim, o do Terreiro, que ensina o que não tem elemento. */
	public static final List<String> MESTRES = List.of("braseiro", "mare", "verdejar", "cascalho", "ventania", "faisca", "granizo", "penumbra", "terreiro");

	public static final AttachmentType<List<String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("plumas"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.STRING.listOf()), AttachmentSyncPredicate.targetOnly()));

	/** Até a 0.26 Granizo e Penumbra não pintavam pluma, e quem os vencia ficava anotado aqui: {@link #trazerDeFora} passa isso para o estandarte. */
	private static final AttachmentType<List<String>> VENCIDOS_DE_FORA = AttachmentRegistry.create(GaletocraftMod.id("mestres_de_fora"),
			b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());

	private Plumas() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Plumas dos Mestres: {}, {}", TIPO, VENCIDOS_DE_FORA);
		ServerPlayerEvents.JOIN.register(Plumas::trazerDeFora);
	}

	/** Mundo de antes da 0.27: as vitórias sobre Granizo e Penumbra viram plumas. */
	private static void trazerDeFora(ServerPlayer jogador) {
		final List<String> antes = jogador.getAttached(VENCIDOS_DE_FORA);
		if (antes == null)
			return;
		final List<String> l = new ArrayList<>(de(jogador));
		antes.stream().filter(m -> MESTRES.contains(m) && !l.contains(m)).forEach(l::add);
		jogador.setAttached(TIPO, List.copyOf(l));
		jogador.removeAttached(VENCIDOS_DE_FORA);
		if (todas(jogador))
			Caderneta.marcar(jogador, Caderneta.Meta.NOVE_PLUMAS);
	}

	/** Só para o teste automático: as vitórias anotadas como na 0.26, e a entrada no mundo que as traz. */
	public static void testeDeFora(ServerPlayer jogador, List<String> antes) {
		jogador.setAttached(VENCIDOS_DE_FORA, antes);
		trazerDeFora(jogador);
	}

	/** Os Mestres já vencidos, na ordem em que foram vencidos. */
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
			// a recompensa que o jogador vê e ouve: na arena, se ela ainda está de pé, e no Galetário
			LequeDePlumas.pintar(jogador, slug);
			final int n = Math.min(l.size(), MESTRES.size());
			Recados.avisar(jogador, Recados.Assunto.PLUMA, Textos.t("plumas.pintou", Textos.t("mestres.do." + slug), n, MESTRES.size()), ChatFormatting.GOLD, false, null);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.0f + n * 0.055f);
			Caderneta.marcar(jogador, Caderneta.Meta.PLUMA);
			if (todas(jogador)) {
				Recados.avisar(jogador, Recados.Assunto.NOITE, Textos.t("plumas.todas", Component.keybind("key.galetocraft.galetario")), ChatFormatting.GOLD, false, null);
				Caderneta.marcar(jogador, Caderneta.Meta.NOVE_PLUMAS);
			}
		}
		EventosRinha.VENCEU_MESTRE.invoker().venceu(jogador, slug, primeira);
	}
}
