package br.galetocraft.rinha;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Mensagens da Rinha entre cliente e servidor. */
public final class RedeRinha {
	private RedeRinha() {}

	/** Cliente → servidor: arremessar o galeto da equipe no selvagem que está na mira (tecla R). */
	public record Lancar() implements CustomPacketPayload {
		public static final Type<Lancar> TIPO = new Type<>(GaletocraftMod.id("rinha_lancar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lancar> CODEC = StreamCodec.unit(new Lancar());

		@Override
		public Type<Lancar> type() {
			return TIPO;
		}
	}

	/**
	 * Cliente → servidor: a escolha do turno.
	 *
	 * @param tipo     "golpe", "troca", "captura" ou "fugir"
	 * @param indice   golpe (0..4) ou galeto da troca (0..2)
	 * @param usarPena declarar o uso da Pena de Ritmo neste golpe
	 */
	public record Acao(String tipo, int indice, boolean usarPena) implements CustomPacketPayload {
		public static final Type<Acao> TIPO = new Type<>(GaletocraftMod.id("rinha_acao"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Acao> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Acao::tipo, ByteBufCodecs.VAR_INT, Acao::indice, ByteBufCodecs.BOOL, Acao::usarPena,
				Acao::new);

		@Override
		public Type<Acao> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o estado completo da Rinha em JSON (ou {"aberta":false} para fechar a tela). */
	public record Estado(String json) implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("rinha_estado"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = ByteBufCodecs.STRING_UTF8
				.<RegistryFriendlyByteBuf>cast().map(Estado::new, Estado::json);

		@Override
		public Type<Estado> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Lancar.TIPO, Lancar.CODEC);
		PayloadTypeRegistry.playC2S().register(Acao.TIPO, Acao.CODEC);
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
	}
}
