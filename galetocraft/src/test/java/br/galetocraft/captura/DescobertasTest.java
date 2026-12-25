package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;

/** O Galetário vai inteiro para o dono dele cada vez que muda e cada vez que ele entra no mundo. */
class DescobertasTest {
	/** O Fabric mede o balde e não o que há nele, e o balde dobra de tamanho: acima disto ele vira 32768, e o Fabric recusa mais de 32 mil. */
	private static final int CABE = 16_384;

	@Test
	void oGaletarioInteiroCabeNumPacote() {
		final Map<String, Descobertas.Registro> especies = new HashMap<>();
		final Map<String, String> pistas = new HashMap<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			final List<String> golpes = Stream.concat(Aprendizado.get().porNivel(e.numero()).stream(), Aprendizado.get().porMestre(e.numero()).stream()).map(Aprendizado.Item::id).toList();
			especies.put(e.id(), new Descobertas.Registro(true, golpes, golpes));
			pistas.put(e.id(), "Xx_NomeDe16Letras");
		}
		final Descobertas tudo = new Descobertas(especies, pistas);

		final ByteBuf fio = Unpooled.buffer();
		fio.writeBoolean(true);
		ByteBufCodecs.fromCodec(Descobertas.CODEC).encode(fio, tudo);
		System.out.println("[Descobertas] o Galetário inteiro: " + fio.readableBytes() + " bytes");
		assertTrue(fio.array().length <= CABE, "quem completasse o Galetário não entraria mais no mundo: " + fio.readableBytes() + " bytes");
		fio.readBoolean();
		assertEquals(tudo, ByteBufCodecs.fromCodec(Descobertas.CODEC).decode(fio));
	}
}
