package br.galetocraft.comercio;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: a loja inteira, como ela está para este jogador, e o que acabou de acontecer nela. A tela abre com a
 * primeira e troca com as seguintes.
 *
 * @param fala        o que ela diz (vazio = continua com a fala de antes)
 * @param aberta      false = já fechou e atende pela janela
 * @param dias        em quantos dias diferentes já houve negócio aqui; −1 = aqui não há cartão de freguês
 * @param aindaCompra quantos Grãos ela ainda paga hoje a este jogador
 */
public record Loja(Quem quem, Momento momento, Component fala, boolean aberta, int dias, List<Vaga> prateleira, List<Mercadoria> compra, int aindaCompra,
		List<Servico> servicos) implements CustomPacketPayload {
	public static final Type<Loja> TIPO = new Type<>(GaletocraftMod.id("loja"));

	/**
	 * Quem atende: o bastante para a tela desenhar a pessoa e a banca, mesmo que ela já tenha se recolhido.
	 *
	 * @param cara   {@link Pessoa#cara}
	 * @param estilo o da vila; vazio = de passagem
	 */
	public record Quem(Oficio oficio, int corpo, String cara, Component nome, String estilo, BlockPos onde) {
		static final StreamCodec<RegistryFriendlyByteBuf, Quem> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.map(Oficio::de, Oficio::id), Quem::oficio,
				ByteBufCodecs.VAR_INT, Quem::corpo, ByteBufCodecs.STRING_UTF8, Quem::cara, ComponentSerialization.STREAM_CODEC, Quem::nome, ByteBufCodecs.STRING_UTF8, Quem::estilo,
				BlockPos.STREAM_CODEC, Quem::onde, Quem::new);

		static Quem de(Pessoa p, String estilo, BlockPos onde) {
			return new Quem(p.oficio(), p.corpo(), p.cara(), p.nome(), estilo, onde);
		}

		public Pessoa pessoa() {
			return new Pessoa(oficio, corpo, cara, nome);
		}

		/** De que povo do mundo é a loja: o da vila ou, na estrada, o de quem vende. */
		public String terra() {
			return estilo.isEmpty() ? pessoa().povo() : estilo;
		}

		public Banca banca() {
			return DadosComercio.get().banca(oficio, terra(), pessoa().povo());
		}
	}

	/** Por que está mais barato. */
	public enum Motivo { NENHUM, TERRA, FREGUES, OFERTA, XEPA }

	/** O que fez a loja mudar. */
	public enum Fato {
		ABRIU, CONVERSOU, COMPROU, TROCOU, VENDEU, CONSERTOU, OUVIU_NOTICIA, CONTOU_HISTORIA, BENZEU, TIROU_PUNHADO,
		/** Não deu: faltou Grão, lugar na mochila ou a coisa que ela pediu; ou ela não pode mais hoje. */
		FALTOU_GRAO, FALTOU_LUGAR, FALTOU_COISA, POR_HOJE_CHEGA,
		/** A prateleira não é mais a que estava na tela (virou o dia, fechou, começou a xepa). */
		MUDOU;

		private static final StreamCodec<ByteBuf, Fato> CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Fato::ordinal);

		/** Deu negócio: é hora de festa na tela. */
		public boolean negocio() {
			return ordinal() >= COMPROU.ordinal() && ordinal() <= TIROU_PUNHADO.ordinal();
		}
	}

	/**
	 * @param id    a mercadoria ou o serviço
	 * @param graos quanto entrou (positivo) ou saiu (negativo) do Papo
	 */
	public record Momento(Fato fato, String id, int graos) {
		static final StreamCodec<RegistryFriendlyByteBuf, Momento> CODEC = StreamCodec.composite(Fato.CODEC, Momento::fato, ByteBufCodecs.STRING_UTF8, Momento::id,
				ByteBufCodecs.VAR_INT, Momento::graos, Momento::new);

		static Momento de(Fato fato) {
			return new Momento(fato, "", 0);
		}
	}

	/**
	 * Uma coisa na prateleira.
	 *
	 * @param cheio  o preço sem desconto
	 * @param quer   o que ela pede em troca ({@link Lote#NADA} = Grãos)
	 * @param restam quantas vezes ainda dá para comprar hoje
	 * @param porDia quantas vezes por dia
	 * @param hoje   só hoje: amanhã gira
	 */
	public record Vaga(Lote oque, int cheio, int preco, Motivo motivo, Lote quer, int restam, int porDia, boolean hoje) {
		static final StreamCodec<RegistryFriendlyByteBuf, Vaga> CODEC = StreamCodec.composite(Lote.CODEC, Vaga::oque, ByteBufCodecs.VAR_INT, Vaga::cheio,
				ByteBufCodecs.VAR_INT, Vaga::preco, ByteBufCodecs.VAR_INT.map(i -> Motivo.values()[Math.floorMod(i, Motivo.values().length)], Motivo::ordinal), Vaga::motivo,
				Lote.CODEC, Vaga::quer, ByteBufCodecs.VAR_INT, Vaga::restam, ByteBufCodecs.VAR_INT, Vaga::porDia, ByteBufCodecs.BOOL, Vaga::hoje, Vaga::new);

		public boolean troca() {
			return !quer.equals(Lote.NADA);
		}
	}

	/**
	 * Uma coisa que ela faz: "noticia.galeto", "noticia.mestre", "noticia.vila", "historias" ou "bencao".
	 *
	 * @param graos quanto custa (negativo = ela é quem paga; 0 = de graça)
	 * @param pode  false = já foi, ou não há nada novo para contar
	 */
	public record Servico(String id, int graos, boolean pode) {
		static final StreamCodec<RegistryFriendlyByteBuf, Servico> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Servico::id, ByteBufCodecs.VAR_INT,
				Servico::graos, ByteBufCodecs.BOOL, Servico::pode, Servico::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, Loja> CODEC = StreamCodec.composite(Quem.CODEC, Loja::quem, Momento.CODEC, Loja::momento,
			ComponentSerialization.STREAM_CODEC, Loja::fala, ByteBufCodecs.BOOL, Loja::aberta, ByteBufCodecs.VAR_INT, Loja::dias, Vaga.CODEC.apply(ByteBufCodecs.list()),
			Loja::prateleira, Mercadoria.CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), Loja::compra, ByteBufCodecs.VAR_INT, Loja::aindaCompra,
			Servico.CODEC.apply(ByteBufCodecs.list()), Loja::servicos, Loja::new);

	@Override
	public Type<Loja> type() {
		return TIPO;
	}

	/** Como a loja está, sem o que aconteceu: para saber se algo mudou desde a última que o jogador viu. */
	Loja parada() {
		return new Loja(quem, Momento.de(Fato.MUDOU), Component.empty(), aberta, dias, prateleira, compra, aindaCompra, servicos);
	}
}
