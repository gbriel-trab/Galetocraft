package br.galetocraft.jogador;

import java.util.List;
import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.ModRegras;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import org.jspecify.annotations.Nullable;

/**
 * As regras do mundo ({@link ModRegras}) em botões, na aba Mundo dos ajustes: quem é dono do mundo, ou cuida do servidor, muda sem
 * escrever comando nenhum. Os outros só veem. Vale na hora e fica salvo com o mundo; o /gamerule continua mudando as mesmas regras.
 */
public final class AjustesDoMundo {
	/** Rinhas fáceis: o golpe do adversário vem com três quartos da força. */
	public static final double MAO_LEVE = 0.75;

	/** Cada ajuste e o que cada botão dele põe na regra, na ordem da tela. */
	public enum Ajuste {
		MATO(ModRegras.VISITAS_POR_JOGADOR, 3, 6, 10), BRAVOS(ModRegras.BRAVOS, false, true), RINHAS(ModRegras.RINHAS_FACEIS, true, false), XP(ModRegras.EXPERIENCIA, 1, 2, 3),
		EVENTOS(ModRegras.EVENTOS, false, true), MAPA(ModRegras.MAPA_MOSTRA_GALETOS, false, true);

		private final GameRule<?> regra;
		private final List<Object> valores;

		<T> Ajuste(GameRule<T> regra, Object... valores) {
			this.regra = regra;
			this.valores = List.of(valores);
		}

		public String nome() {
			return name().toLowerCase(Locale.ROOT);
		}

		public int quantos() {
			return valores.size();
		}

		/** Qual botão está valendo; −1 = um valor do meio, posto por comando. */
		int agora(MinecraftServer s) {
			return valores.indexOf(s.overworld().getGameRules().get(regra));
		}

		@SuppressWarnings("unchecked")
		void por(MinecraftServer s, int qual) {
			s.overworld().getGameRules().set((GameRule<Object>) regra, valores.get(qual), s);
		}
	}

	private static volatile @Nullable MinecraftServer servidor;
	/** Do lado de quem joga: o último recado do servidor. */
	private static volatile Estado visto = new Estado(new byte[0], false, 1);

	private AjustesDoMundo() {}

	/** Cliente → servidor: aperta este botão. Fora da lista (−1), só pergunta como está. */
	public record Mudar(byte ajuste, byte qual) implements CustomPacketPayload {
		public static final Type<Mudar> TIPO = new Type<>(GaletocraftMod.id("ajuste_do_mundo"));
		public static final StreamCodec<FriendlyByteBuf, Mudar> CODEC = StreamCodec.of((b, m) -> b.writeByte(m.ajuste).writeByte(m.qual), b -> new Mudar(b.readByte(), b.readByte()));

		@Override
		public Type<Mudar> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o botão que vale em cada ajuste, se este jogador pode mexer e quantas vezes a XP conta. */
	public record Estado(byte[] quais, boolean pode, int vezes) implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("ajustes_do_mundo"));
		public static final StreamCodec<FriendlyByteBuf, Estado> CODEC = StreamCodec.of((b, e) -> b.writeByteArray(e.quais).writeBoolean(e.pode).writeByte(e.vezes),
				b -> new Estado(b.readByteArray(16), b.readBoolean(), b.readByte()));

		@Override
		public Type<Estado> type() {
			return TIPO;
		}

		/** −1 = não se sabe, ou um valor que não tem botão. */
		public int qual(Ajuste a) {
			return a.ordinal() < quais.length ? quais[a.ordinal()] : -1;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Mudar.TIPO, Mudar.CODEC);
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(s -> servidor = s);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> servidor = null);
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, s) -> contar(conexao.getPlayer()));
		ServerPlayNetworking.registerGlobalReceiver(Mudar.TIPO, (m, ctx) -> {
			final ServerPlayer p = ctx.player();
			if (m.ajuste >= 0 && m.ajuste < Ajuste.values().length && pode(p)) {
				final Ajuste a = Ajuste.values()[m.ajuste];
				if (m.qual >= 0 && m.qual < a.quantos()) {
					a.por(ctx.server(), m.qual);
					ctx.server().getPlayerList().getPlayers().forEach(AjustesDoMundo::contar);
					return;
				}
			}
			contar(p);
		});
	}

	/** O dono do mundo (com ou sem truques) e quem cuida do servidor. */
	public static boolean pode(ServerPlayer p) {
		final MinecraftServer s = p.level().getServer();
		return s.isSingleplayerOwner(p.nameAndId()) || Commands.LEVEL_GAMEMASTERS.check(p.permissions());
	}

	private static void contar(ServerPlayer p) {
		if (!ServerPlayNetworking.canSend(p, Estado.TIPO))
			return;
		final MinecraftServer s = p.level().getServer();
		final byte[] quais = new byte[Ajuste.values().length];
		for (Ajuste a : Ajuste.values())
			quais[a.ordinal()] = (byte) a.agora(s);
		ServerPlayNetworking.send(p, new Estado(quais, pode(p), s.overworld().getGameRules().get(ModRegras.EXPERIENCIA)));
	}

	/** O cliente guarda o recado do servidor. */
	public static void chegou(Estado e) {
		visto = e;
	}

	/** Como o mundo está, do lado de quem joga. */
	public static Estado visto() {
		return visto;
	}

	/** Quantas vezes a XP dos galetos conta neste mundo (1 fora de um mundo, como nos testes). */
	public static int vezes() {
		final MinecraftServer s = servidor;
		return s == null ? visto.vezes : s.overworld().getGameRules().get(ModRegras.EXPERIENCIA);
	}

	/** Quanto da força do adversário chega no galeto do jogador. */
	public static double maoDoAdversario(MinecraftServer s) {
		return s.overworld().getGameRules().get(ModRegras.RINHAS_FACEIS) ? MAO_LEVE : 1;
	}
}
