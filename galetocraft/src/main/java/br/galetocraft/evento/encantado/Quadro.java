package br.galetocraft.evento.encantado;

import br.galetocraft.GaletocraftMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Servidor → cliente: como está agora o cenário do evento de um Encantado, para quem está perto. O cliente desenha tudo em 3D
 * ({@code client.golpe.EncantadoNoMundo}) e conta a tarefa no alto da tela.
 *
 * @param especie de quem é; vazio = não há mais nada aqui
 * @param feitos  quantos passos da tarefa já foram
 */
public record Quadro(String especie, Vec3 meio, Fase fase, int feitos, int total, List<Coisa> coisas) implements CustomPacketPayload {
	/** Em que ponto o evento está. */
	public enum Fase {
		/** Montado, à espera de alguém chegar ao meio. */
		ESPERA,
		/** A tarefa está valendo. */
		TAREFA,
		/** Deu certo: ele vem vindo. */
		VEM,
		/** Ele está aqui. */
		VEIO
	}

	/** O que é cada coisa do cenário. */
	public enum Que { NINHO, GRAVETO, CONCHA, COGUMELO, MONTE, ARGOLA, HASTE, BRASEIRO, NOTA, SOL, LUA, LUZ, VELA, RODA, NAVIO, LANTERNA }

	/**
	 * Uma coisa do cenário.
	 *
	 * @param estado o que cada tipo faz dele: aceso, amassado, quantos gravetos...
	 * @param giro   para onde ela olha, em graus; na {@link Que#RODA}, o raio dela
	 * @param quem   a pessoa que a carrega (-1 = ninguém)
	 */
	public record Coisa(int id, Que que, Vec3 onde, int estado, float giro, int quem) {
		static final StreamCodec<RegistryFriendlyByteBuf, Coisa> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Coisa::id, um(Que.values()), Coisa::que, Vec3.STREAM_CODEC, Coisa::onde,
				ByteBufCodecs.VAR_INT, Coisa::estado, ByteBufCodecs.FLOAT, Coisa::giro, ByteBufCodecs.VAR_INT, Coisa::quem, Coisa::new);
	}

	/** Servidor → cliente: um evento acabou de abrir neste mundo. Vira uma faixa com a cara dele no alto da tela. */
	public record Aviso(String especie, BlockPos onde) implements CustomPacketPayload {
		public static final Type<Aviso> TIPO = new Type<>(GaletocraftMod.id("encantado_aviso"));
		static final StreamCodec<RegistryFriendlyByteBuf, Aviso> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Aviso::especie, BlockPos.STREAM_CODEC, Aviso::onde, Aviso::new);

		@Override
		public Type<Aviso> type() {
			return TIPO;
		}
	}

	static final Quadro NADA = new Quadro("", Vec3.ZERO, Fase.ESPERA, 0, 0, List.of());

	public static final Type<Quadro> TIPO = new Type<>(GaletocraftMod.id("encantado"));
	static final StreamCodec<RegistryFriendlyByteBuf, Quadro> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Quadro::especie, Vec3.STREAM_CODEC, Quadro::meio, um(Fase.values()), Quadro::fase,
			ByteBufCodecs.VAR_INT, Quadro::feitos, ByteBufCodecs.VAR_INT, Quadro::total, Coisa.CODEC.apply(ByteBufCodecs.list()), Quadro::coisas, Quadro::new);

	private static <E extends Enum<E>> StreamCodec<io.netty.buffer.ByteBuf, E> um(E[] todos) {
		return ByteBufCodecs.idMapper(i -> todos[Math.floorMod(i, todos.length)], Enum::ordinal);
	}

	@Override
	public Type<Quadro> type() {
		return TIPO;
	}
}
