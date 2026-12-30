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

	/** Cliente → servidor: arremessar o galeto da equipe no selvagem que está na mira (tecla R). Acabada a luta, pula a festa. */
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
	 * @param tipo   "golpe", "troca", "captura" ou "fugir"
	 * @param indice golpe (0..4) ou galeto da troca (0..2)
	 * @param pena   Pena de Ritmo: 0 = não usar, 1 = Canto Ofensivo (ataque), 2 = Canto da Guarda
	 * @param regiao região mirada (0..3, ver {@link Regiao})
	 * @param guarda região protegida nesta rodada (−1 = Guarda neutra)
	 */
	public record Acao(String tipo, int indice, int pena, int regiao, int guarda) implements CustomPacketPayload {
		public static final Type<Acao> TIPO = new Type<>(GaletocraftMod.id("rinha_acao"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Acao> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Acao::tipo, ByteBufCodecs.VAR_INT, Acao::indice, ByteBufCodecs.VAR_INT, Acao::pena,
				ByteBufCodecs.VAR_INT, Acao::regiao, ByteBufCodecs.VAR_INT, Acao::guarda, Acao::new);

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

	/** Em que ponto está o golpe: vai bater daqui a tantos ticks, bateu agora, ou passou do lado. */
	public enum Momento { COMECOU, BATEU, PASSOU }

	/**
	 * Servidor → cliente, para quem luta e para quem assiste: o que mostrar no mundo ({@link br.galetocraft.dados.Efeitos}).
	 *
	 * @param qual  o golpe ("G001") ou o sinal ("sinal:cura")
	 * @param de    quem usou
	 * @param em    quem levou (num sinal, o mesmo)
	 * @param ticks no começo, em quantos ticks ele bate
	 * @param forca 0 = pouco eficaz, 1 = normal, 2 = em cheio
	 */
	public record Efeito(String qual, int de, int em, Momento momento, int ticks, int forca) implements CustomPacketPayload {
		public static final Type<Efeito> TIPO = new Type<>(GaletocraftMod.id("rinha_efeito"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Efeito> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Efeito::qual, ByteBufCodecs.VAR_INT, Efeito::de, ByteBufCodecs.VAR_INT, Efeito::em,
				ByteBufCodecs.idMapper(i -> Momento.values()[Math.clamp(i, 0, Momento.values().length - 1)], Momento::ordinal), Efeito::momento,
				ByteBufCodecs.VAR_INT, Efeito::ticks, ByteBufCodecs.VAR_INT, Efeito::forca, Efeito::new);

		@Override
		public Type<Efeito> type() {
			return TIPO;
		}
	}

	/** A festa do fim: acabou, corre, corre com o vencido tonto à espera da última Pena, ou a pessoa a pulou. */
	public enum Como { ACABOU, CORRE, COM_PENA, PULOU }

	/** Servidor → cliente: em que pé está a cena do fim, para a tela oferecer a tecla que a pula. */
	public record Festa(Como como) implements CustomPacketPayload {
		public static final Type<Festa> TIPO = new Type<>(GaletocraftMod.id("rinha_festa"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Festa> CODEC = StreamCodec.composite(
				ByteBufCodecs.idMapper(i -> Como.values()[Math.clamp(i, 0, Como.values().length - 1)], Como::ordinal), Festa::como, Festa::new);

		@Override
		public Type<Festa> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Lancar.TIPO, Lancar.CODEC);
		PayloadTypeRegistry.playC2S().register(Acao.TIPO, Acao.CODEC);
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		PayloadTypeRegistry.playS2C().register(Efeito.TIPO, Efeito.CODEC);
		PayloadTypeRegistry.playS2C().register(Festa.TIPO, Festa.CODEC);
	}
}
