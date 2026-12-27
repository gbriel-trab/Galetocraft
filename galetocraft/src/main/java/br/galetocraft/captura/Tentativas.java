package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena.Previsao;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * As tentativas com a Pena que estão acontecendo no mato. O feixe prende o galeto, o rubi pulsa três vezes e só então sai o
 * resultado, num sorteio só. Enquanto isso ele não anda, não some e é só deste jogador, que não começa outra. Se o jogador
 * sai, morre, muda de mundo ou vai para longe, nada aconteceu: a tentativa não conta.
 * <p>
 * O servidor só guarda e decide; o feixe, as penas e os sons são de cada computador ({@code client/captura}), que recebe um
 * aviso quando começa e outro quando acaba ({@link Feixe}).
 */
public final class Tentativas {
	/** Escapou: ele se sacode por estes ticks e só então corre. */
	private static final int SACODE = 16;
	/** Mais longe que isto, em blocos, o feixe se parte. */
	private static final double LONGE = 24;

	private static final List<Tentativa> EM_CURSO = new ArrayList<>();

	private static final class Tentativa {
		final ServerPlayer jogador;
		final GaloEntity alvo;
		final ItemStack daMao;
		final Identifier espera;
		final @Nullable PenaEspecial pena;
		final Previsao previsao;
		/** Tonto no chão, depois da Rinha: a última Pena. */
		final boolean ultima;
		int falta = ContaDaPena.SUSPENSE;
		boolean escapou;

		Tentativa(ServerPlayer jogador, GaloEntity alvo, ItemStack daMao, @Nullable PenaEspecial pena, Previsao previsao) {
			this.jogador = jogador;
			this.alvo = alvo;
			this.daMao = daMao;
			this.espera = jogador.getCooldowns().getCooldownGroup(daMao);
			this.pena = pena;
			this.previsao = previsao;
			this.ultima = alvo.papel() == Papel.TONTO;
		}

		/** Os dois ainda estão aqui, e nada mudou entre eles. */
		boolean vale() {
			return jogador.isAlive() && !jogador.isRemoved() && !jogador.isSpectator() && jogador.level() == alvo.level() && jogador.distanceTo(alvo) <= LONGE
					&& !GerenciadorRinhas.emRinha(jogador) && alvo.isAlive() && ultima == (alvo.papel() == Papel.TONTO);
		}
	}

	private Tentativas() {}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Feixe.TIPO, Feixe.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(s -> EM_CURSO.removeIf(t -> !passar(t)));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> EM_CURSO.clear());
	}

	/** Está no meio de uma tentativa, ou tomando fôlego da última com esta mesma Pena. */
	static boolean ocupado(ServerPlayer jogador, ItemStack pilha) {
		return EM_CURSO.stream().anyMatch(t -> t.jogador.getUUID().equals(jogador.getUUID())) || jogador.getCooldowns().isOnCooldown(pilha);
	}

	static void comecar(ServerPlayer jogador, GaloEntity alvo, ItemStack pilha, @Nullable PenaEspecial pena, Previsao previsao) {
		alvo.setDormindo(false);
		alvo.prender(true);
		jogador.getCooldowns().addCooldown(pilha, ContaDaPena.SUSPENSE + ContaDaPena.FOLEGO);
		EM_CURSO.add(new Tentativa(jogador, alvo, pilha, pena, previsao));
		mostrar(Momento.PRENDEU, jogador, alvo, pena, ContaDaPena.SUSPENSE);
	}

	/** Um tick. Devolve false quando a tentativa acabou. */
	private static boolean passar(Tentativa t) {
		if (t.escapou) {
			if (t.alvo.isRemoved())
				return false;
			if (--t.falta > 0)
				return true;
			t.alvo.prender(false);
			if (t.alvo.isAlive())
				t.alvo.assustar((ServerLevel) t.alvo.level(), t.jogador);
			return false;
		}
		if (!t.vale())
			return desfazer(t);
		if (--t.falta > 0)
			return true;
		final boolean pegou = CapturaPena.pegou(t.jogador, t.previsao.chance());
		// a pena especial tem de estar com ele ainda (podia tê-la jogado fora no meio)
		if (pegou && t.previsao.gasta() && !CapturaPena.gastar(t.jogador, t.pena, t.daMao))
			return desfazer(t);
		if (pegou) {
			final boolean nova = Descobertas.de(t.jogador).conhecimento(t.alvo.dadosEspecie().id()) != Descobertas.Conhecimento.CAPTURADA;
			mostrar(nova ? Momento.PEGOU_NOVA : Momento.PEGOU, t.jogador, t.alvo, t.pena, 0);
			CapturaPena.pegar(t.jogador, t.alvo, t.pena, t.ultima);
		} else {
			mostrar(Momento.ESCAPOU, t.jogador, t.alvo, t.pena, 0);
			CapturaPena.errar(t.jogador, t.alvo, t.pena);
			if (!t.ultima) {
				t.alvo.tocar("sacudir");
				t.escapou = true;
				t.falta = SACODE;
				return true;
			}
			t.alvo.prender(false);
		}
		if (t.ultima)
			GerenciadorRinhas.fimDaUltimaPena(t.alvo, pegou);
		return false;
	}

	private static boolean desfazer(Tentativa t) {
		t.alvo.prender(false);
		if (!t.jogador.isRemoved())
			t.jogador.getCooldowns().removeCooldown(t.espera);
		mostrar(Momento.DESFEZ, t.jogador, t.alvo, t.pena, 0);
		return false;
	}

	// ------------------------------------------------------------------ o que se vê

	public enum Momento {
		/** O feixe prendeu: o resultado sai em {@code ticks}. */
		PRENDEU,
		/** Pegou; e pegou uma espécie que faltava. */
		PEGOU, PEGOU_NOVA,
		ESCAPOU,
		/** Acabou sem resultado. */
		DESFEZ,
		/** Só para quem o venceu: ele está tonto no chão e a última Pena vale por {@code ticks} (0 = não vale mais). */
		TONTO
	}

	/**
	 * Servidor → cliente: um momento da captura, no mato ou na Rinha.
	 *
	 * @param jogador e galeto: os números deles neste mundo
	 * @param pena    0 = a Pena de Captura; 1 + a ordem em {@link PenaEspecial} = a especial
	 */
	public record Feixe(Momento momento, int jogador, int galeto, int pena, int ticks) implements CustomPacketPayload {
		public static final Type<Feixe> TIPO = new Type<>(GaletocraftMod.id("feixe"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Feixe> CODEC = StreamCodec.composite(
				ByteBufCodecs.idMapper(i -> Momento.values()[Math.clamp(i, 0, Momento.values().length - 1)], Momento::ordinal), Feixe::momento,
				ByteBufCodecs.VAR_INT, Feixe::jogador, ByteBufCodecs.VAR_INT, Feixe::galeto, ByteBufCodecs.VAR_INT, Feixe::pena,
				ByteBufCodecs.VAR_INT, Feixe::ticks, Feixe::new);

		@Override
		public Type<Feixe> type() {
			return TIPO;
		}
	}

	private static void mostrar(Momento momento, ServerPlayer jogador, GaloEntity alvo, @Nullable PenaEspecial pena, int ticks) {
		mostrar(momento, jogador, alvo, pena == null ? 0 : 1 + pena.ordinal(), ticks);
	}

	/** Conta este momento para quem usou a Pena e para todos os que veem o galeto. */
	public static void mostrar(Momento momento, ServerPlayer jogador, GaloEntity alvo, int pena, int ticks) {
		final Feixe f = new Feixe(momento, jogador.getId(), alvo.getId(), pena, ticks);
		if (jogador.connection != null && !jogador.isRemoved())
			ServerPlayNetworking.send(jogador, f);
		if (momento != Momento.TONTO)
			PlayerLookup.tracking(alvo).stream().filter(p -> p != jogador).forEach(p -> ServerPlayNetworking.send(p, f));
	}
}
