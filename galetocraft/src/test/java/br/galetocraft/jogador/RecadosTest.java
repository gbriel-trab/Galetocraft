package br.galetocraft.jogador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Optional;

import br.galetocraft.jogador.Recados.Assunto;
import br.galetocraft.jogador.Recados.Recado;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** Os recados guardados: vão e voltam do disco inteiros, e a lista não cresce para sempre. */
class RecadosTest {
	private static Recado recado(int dia) {
		return new Recado(Assunto.MESTRE, Component.translatable("galetocraft.mestres.chegou", Component.translatable("galetocraft.comercio.rumo.0")), dia,
				Optional.of(GlobalPos.of(Level.OVERWORLD, new BlockPos(120, 70, -40))), true);
	}

	@Test
	void voltaDoDiscoIgual() {
		final Recado r = recado(12);
		assertEquals(r, Recado.CODEC.parse(JsonOps.INSTANCE, Recado.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow()).getOrThrow());
	}

	/** Um mundo guardado por outra versão: o que ela não sabe vira um aviso qualquer, e o recado não se perde. */
	@Test
	void recadoDeOutraVersaoNaoSePerde() {
		final JsonObject so = new JsonObject();
		so.addProperty("texto", "Boa tarde!");
		so.addProperty("assunto", "festa_no_celeiro");
		final Recado r = Recado.CODEC.parse(JsonOps.INSTANCE, so).getOrThrow();
		assertEquals(Assunto.AVISO, r.assunto());
		assertEquals("Boa tarde!", r.texto().getString());
		assertFalse(r.lido());
	}

	@Test
	void ficamOsVinteMaisNovos() {
		List<Recado> l = List.of();
		for (int dia = 0; dia < 25; dia++)
			l = Recados.com(l, recado(dia));
		assertEquals(Recados.QUANTOS, l.size());
		assertEquals(24, l.getFirst().dia());
		assertEquals(5, l.getLast().dia());
	}
}
