package br.galetocraft.captura;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tela do Plantel (21/11): o jogador organiza quem anda no bando (até 5) e quem fica guardado no plantel. O servidor
 * confere cada pedido; durante uma Rinha nada muda.
 */
public final class OrganizarBando {
	private OrganizarBando() {}

	/**
	 * Cliente → servidor. acao: "trocar" (a e b mudam de lugar entre si; pelo menos um é do bando), "levar" (a do plantel),
	 * "guardar" e "frente" (a do bando) e "favorito" (liga ou desliga a estrela de a, em qualquer lugar).
	 */
	public record Pedido(String acao, UUID a, UUID b) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("organizar_bando"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Pedido::acao, UUIDUtil.STREAM_CODEC, Pedido::a, UUIDUtil.STREAM_CODEC, Pedido::b, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> organizar(ctx.player(), p));
	}

	/** Aplica o pedido na equipe (mesma regra no cliente, para a tela responder na hora). Null se não der. */
	public static EquipeTreinador aplicar(EquipeTreinador eq, Pedido p) {
		return switch (p.acao()) {
			case "trocar" -> eq.trocar(p.a(), p.b());
			case "levar" -> eq.levarAoBando(p.a());
			case "guardar" -> eq.guardarNoPlantel(p.a());
			case "frente" -> eq.porNaFrente(p.a());
			case "favorito" -> eq.favoritar(p.a());
			default -> null;
		};
	}

	static void organizar(ServerPlayer jogador, Pedido p) {
		if (GerenciadorRinhas.emRinha(jogador))
			return;
		final EquipeTreinador depois = aplicar(EquipeTreinador.de(jogador), p);
		if (depois == null)
			return;
		EquipeTreinador.gravar(jogador, depois);
		if (!"favorito".equals(p.acao()))
			Vozes.tocar(Vozes.Som.CHAMADO, jogador.level(), jogador, depois.equipe().get(0).especie(), 0.6f);
	}
}
