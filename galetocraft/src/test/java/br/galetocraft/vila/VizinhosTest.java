package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Numa vila não há duas pessoas com o mesmo nome, nem quem mora com o nome de quem vende: no mapa e na praça só existe um Jair. */
class VizinhosTest {
	/** Quantos a maior cidade põe nas casas; na praça passeiam até oito. */
	private static final int NAS_CASAS = 28;

	@Test
	void naMesmaVilaNinguemTemONomeDoOutro() {
		for (int v = 0; v < 400; v++) {
			final Vila vila = new Vila(new BlockPos(v * 1601 - 200_000, 60 + v % 60, v * -977), "fazenda", "cidade", Component.empty());
			final Map<String, String> donos = new HashMap<>();
			for (Oficio o : Oficio.DE_BANCA) // cada banca tem um dono só, e o corpo dele sai do lugar dela
				unico(donos, Vizinhos.nome(vila, o, (v >> o.ordinal()) % o.corpos), o.id(), vila);
			for (int fila = -8; fila < NAS_CASAS; fila++)
				unico(donos, Vizinhos.nome(vila, fila), "morador " + fila, vila);
		}
	}

	private static void unico(Map<String, String> donos, Component nome, String quem, Vila vila) {
		final String outro = donos.putIfAbsent(nome.getString().replaceFirst("^(Dona|Seu) ", ""), quem);
		assertEquals(null, outro, "também se chama " + nome.getString() + " na vila de " + vila.praca().toShortString() + ": " + quem);
	}
}
