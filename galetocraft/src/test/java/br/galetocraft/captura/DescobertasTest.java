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
		Descobertas.REDE.encode(fio, tudo);
		System.out.println("[Descobertas] o Galetário inteiro: " + fio.readableBytes() + " bytes");
		assertTrue(fio.array().length <= CABE / 4, "o Galetário ainda vai crescer: " + fio.readableBytes() + " bytes");
		fio.readBoolean();
		assertEquals(tudo, Descobertas.REDE.decode(fio));
		assertEquals(0, fio.readableBytes());
	}

	/** Golpe que saiu da grade, espécie que não existe mais e ordem trocada: nada se perde no caminho nem no arquivo do mundo. */
	@Test
	void oQueNaoEstaNaGradeTambemChega() {
		final List<String> nivel = Aprendizado.get().porNivel(9).stream().map(Aprendizado.Item::id).toList();
		final Descobertas d = new Descobertas(Map.of("vagalo", new Descobertas.Registro(true, List.of(nivel.get(3), "golpe_antigo", nivel.get(0)), List.of(nivel.get(0))),
				"sumiu", new Descobertas.Registro(false, List.of("x", "y"), List.of()), "taturico", new Descobertas.Registro(false, List.of(), List.of())), Map.of("wukoco", "Zé"));
		final ByteBuf fio = Unpooled.buffer();
		Descobertas.REDE.encode(fio, d);
		final Descobertas volta = Descobertas.REDE.decode(fio);
		assertEquals(0, fio.readableBytes());
		assertEquals(d.pistas(), volta.pistas());
		assertEquals(d.especies().keySet(), volta.especies().keySet());
		d.especies().forEach((id, r) -> {
			assertEquals(r.capturada(), volta.especies().get(id).capturada());
			assertEquals(new java.util.HashSet<>(r.golpes()), new java.util.HashSet<>(volta.especies().get(id).golpes()), id);
			assertEquals(r.niveis(), volta.especies().get(id).niveis(), id);
		});
		final var json = Descobertas.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Descobertas.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow());
	}
}
