package br.galetocraft.casa;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.terra.Maravilhas;
import br.galetocraft.texto.Textos;

/**
 * O nome que o dono dá ao terreiro. Ele aparece na tela do poleiro, no mapa e grande no meio da tela de quem chega: o dono de volta de
 * uma viagem, ou alguém de visita.
 */
public final class NomeDoTerreiro {
	public static final int TAMANHO = 24;
	private static final double ALCANCE = 8;
	/** Quem esteve a menos disto do terreiro ainda não saiu dele; e de quanto em quanto tempo ele pode receber a mesma pessoa de novo, em ticks. */
	private static final double LONGE = 72;
	private static final int DESCANSO = 2400;

	/** Cliente → servidor: o dono escreveu o nome ("" = volta a não ter). */
	public record Batizar(BlockPos onde, String nome) implements CustomPacketPayload {
		public static final Type<Batizar> TIPO = new Type<>(GaletocraftMod.id("terreiro_batizar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Batizar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Batizar::onde, ByteBufCodecs.stringUtf8(64), Batizar::nome, Batizar::new);

		@Override
		public Type<Batizar> type() {
			return TIPO;
		}
	}

	/** Em que terreiro cada pessoa está, e quando foi recebida nele. */
	private record Esta(BlockPos onde, long desde) {}

	private static final Map<UUID, Esta> AQUI = new HashMap<>();

	private NomeDoTerreiro() {}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Batizar.TIPO, Batizar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Batizar.TIPO, (p, ctx) -> batizar(ctx.player(), p));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> AQUI.clear());
	}

	public static String limpar(String escrito) {
		return Apelidos.limpar(escrito, TAMANHO);
	}

	/** Só o dono, de perto, e num mundo que deixa escrever nomes. Devolve se mudou. */
	public static boolean batizar(ServerPlayer p, Batizar pedido) {
		if (!p.position().closerThan(Vec3.atCenterOf(pedido.onde()), ALCANCE) || !(p.level().getBlockEntity(pedido.onde()) instanceof PoleiroMemoria casa) || !casa.ehDe(p))
			return false;
		final String nome = limpar(pedido.nome());
		if (!nome.isEmpty() && p.level().getGameRules().get(ModRegras.SO_NOMES_PRONTOS)) {
			p.displayClientMessage(Textos.t("nome.so_prontos").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		if (nome.equals(casa.base().nome()))
			return false;
		casa.base(casa.base().comNome(nome));
		if (!nome.isEmpty())
			saudar(p, casa);
		return true;
	}

	/** Uma vez por segundo: alguém chegou a um terreiro com nome, vindo de longe? */
	static void receber(MinecraftServer servidor) {
		for (ServerPlayer p : servidor.getPlayerList().getPlayers()) {
			final ServerLevel mundo = p.level();
			final Esta antes = AQUI.get(p.getUUID());
			if (antes != null && p.blockPosition().closerThan(antes.onde(), LONGE))
				continue;
			final PoleiroMemoria casa = Moradores.poleiros(mundo).filter(c -> !c.daVila() && !c.base().nome().isEmpty() && c.turma().alcanca(p.blockPosition())).findFirst().orElse(null);
			final long agora = mundo.getGameTime();
			if (casa == null) {
				if (antes != null && agora - antes.desde() > DESCANSO)
					AQUI.remove(p.getUUID());
				continue;
			}
			if (antes == null || !antes.onde().equals(casa.getBlockPos()) || agora - antes.desde() > DESCANSO) {
				AQUI.put(p.getUUID(), new Esta(casa.getBlockPos(), agora));
				saudar(p, casa);
			}
		}
	}

	/** Para as provas: faz de conta que ele não passou por terreiro nenhum hoje. */
	public static void testeEsquecer(ServerPlayer p) {
		AQUI.remove(p.getUUID());
	}

	private static void saudar(ServerPlayer p, PoleiroMemoria casa) {
		AQUI.put(p.getUUID(), new Esta(casa.getBlockPos(), casa.getLevel().getGameTime()));
		Maravilhas.letreiro(p, net.minecraft.network.chat.Component.literal(casa.base().nome()).withStyle(ChatFormatting.GOLD),
				casa.ehDe(p) ? Textos.t("terreiro.seu", casa.base().nivel()) : Textos.t("terreiro.de", casa.nomeDoDono()));
	}
}
