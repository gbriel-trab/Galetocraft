package br.galetocraft.rinha;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Regras;
import br.galetocraft.jogador.Recados;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * Os troféus: desenhos do estandarte que só tem quem venceu uma luta grande, ganhou um concurso ou achou um tesouro. Cada um se ganha uma vez
 * e fica para sempre; a página do estandarte mostra apagados os que faltam, com o jeito de ganhar ({@code estandarte.como.<id>}).
 *
 * <p>Quais existem e em que ordem: galetocraft_dados/trofeus.json, escrito por ferramentas/gerar_estandarte.py a partir dos desenhos de
 * ferramentas/estandartes/.
 */
public final class Trofeus {
	/** Todos, na ordem da página. */
	public static final List<String> TODOS = ler();

	private static final AttachmentType<List<String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("trofeus"),
			b -> b.persistent(Codec.STRING.listOf()).copyOnDeath().syncWith(ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(200)), AttachmentSyncPredicate.targetOnly()));

	private Trofeus() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Troféus: {} de {}", TODOS.size(), TIPO.identifier());
		EventosRinha.TERMINOU.register(r -> {
			if (r.noMato() && (r.venceu() || r.fim() == EventosRinha.Fim.CAPTURA))
				r.adversarios().stream().filter(e -> Regras.lendario(e.raridade())).forEach(e -> ganhar(r.jogador(), daLenda(e.id())));
		});
	}

	/** O desenho que cada Lenda do mato dá: o Devorador tem o dele. */
	static String daLenda(String especie) {
		return especie.equals("nidharok") ? "abismo" : "lenda";
	}

	private static List<String> ler() {
		try (InputStream in = Trofeus.class.getResourceAsStream("/galetocraft_dados/trofeus.json")) {
			final List<String> l = new ArrayList<>();
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("trofeus"))
				l.add(e.getAsString());
			return List.copyOf(l);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Os que ele ganhou, na ordem em que ganhou. */
	public static List<String> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	public static boolean tem(Player jogador, String id) {
		return de(jogador).contains(id);
	}

	/**
	 * Ganhou este troféu: o desenho passa a valer no estandarte e ele fica sabendo.
	 *
	 * @return se foi a primeira vez
	 */
	public static boolean ganhar(ServerPlayer jogador, String id) {
		if (!TODOS.contains(id))
			throw new IllegalArgumentException("não existe o troféu " + id);
		if (tem(jogador, id))
			return false;
		final List<String> l = new ArrayList<>(de(jogador));
		l.add(id);
		jogador.setAttached(TIPO, List.copyOf(l));
		Recados.avisar(jogador, Recados.Assunto.TROFEU, Textos.t("trofeu.ganhou", Textos.t("estandarte.desenho." + id)), ChatFormatting.GOLD, false, null);
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 0.9f);
		return true;
	}

	/** Só para as cenas de teste: fica só com estes, sem aviso. */
	public static void testePor(ServerPlayer jogador, List<String> quais) {
		jogador.setAttached(TIPO, List.copyOf(quais));
	}
}
