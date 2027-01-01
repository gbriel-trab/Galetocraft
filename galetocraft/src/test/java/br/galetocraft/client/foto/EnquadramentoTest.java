package br.galetocraft.client.foto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.foto.Sessao;
import br.galetocraft.registro.ModEntidades;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** A câmera do estúdio: os 24 cabem inteiros na tela, e a máquina nunca fica na frente deles. */
@ExtendWith(MinecraftLigado.class)
class EnquadramentoTest {
	/** Onde ficam os pés em janelas desta altura, da menor em que as telas do mod cabem para cima. */
	private static final double[] PES = { 1 - 2.0 * 89 / 240, 1 - 2.0 * 89 / 270, 1 - 2.0 * 89 / 360, 1 - 2.0 * 89 / 540 };
	private static final double FOLGA = 0.3;

	private static double cabe(Enquadramento e, double pes) {
		final double s = e.atras() ? 1 : 0;
		return Enquadramento.cabe(Enquadramento.longe(s, e.longe()), Enquadramento.alto(s, e.longe()), e.campo(), pes);
	}

	@Test
	void osVinteEQuatroCabemInteiros() {
		for (double pes : PES)
			for (EntityType<GaloEntity> t : ModEntidades.GALOS)
				for (double noAr : new double[] { 0, Sessao.NO_AR }) {
					final double alto = ModEntidades.alturaDoDesenho(t) + noAr + FOLGA;
					final Enquadramento e = Enquadramento.para(alto, pes);
					assertTrue(cabe(e, pes) >= alto - 0.01, EntityType.getKey(t) + " " + alto + " não cabe: " + e + " mostra " + cabe(e, pes));
				}
	}

	/** Só o Nidhárok, do tamanho de uma casa, manda a câmera mais para trás do que os outros. */
	@Test
	void soONidharokMandaACameraLaLonge() {
		for (double pes : PES)
			for (EntityType<GaloEntity> t : ModEntidades.GALOS)
				assertEquals(t == ModEntidades.NIDHAROK, Enquadramento.para(ModEntidades.alturaDoDesenho(t) + FOLGA, pes).longe() > Enquadramento.LONGE + 0.06, EntityType.getKey(t).toString());
	}

	/** Os pequenos são vistos pela lente; de trás da máquina, só quem não cabe nela. */
	@Test
	void soOsGrandesPedemACameraLaAtras() {
		for (double pes : PES) {
			assertFalse(Enquadramento.para(ModEntidades.CASTOROCO.getHeight() + FOLGA, pes).atras());
			assertFalse(Enquadramento.para(ModEntidades.VAGALO.getHeight() + FOLGA, pes).atras());
			assertTrue(Enquadramento.para(ModEntidades.QUETZALCOCO.getHeight() + FOLGA, pes).atras());
		}
	}

	/** Os pés ficam sempre na linha deles, por onde a câmera passar. */
	@Test
	void osPesNaoSaemDoLugar() {
		for (double pes : PES)
			for (double s = 0; s <= 1; s += 0.05) {
				final double d = Enquadramento.longe(s, 4.2), a = Enquadramento.alto(s, 4.2), desce = Math.toRadians(Enquadramento.desce(d, a, 60, pes));
				assertEquals(pes, Math.tan(Math.atan2(a, d) - desce) / Math.tan(Math.toRadians(30)), 1e-6);
			}
	}

	/** A máquina de verdade, medida no desenho dela: a câmera dá a volta por cima, e lá de trás ela não tapa quem posa. */
	@Test
	void aMaquinaNaoFicaNaFrente() throws Exception {
		final JsonObject modelo = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/galetocraft/models/block/fotografo/maquina.json"))).getAsJsonObject();
		for (JsonElement el : modelo.getAsJsonArray("elements")) {
			final JsonArray de = el.getAsJsonObject().getAsJsonArray("from"), ate = el.getAsJsonObject().getAsJsonArray("to");
			// a máquina está no terceiro bloco depois do tapete, com a lente (o norte dela) virada para ele
			final double perto = 2.5 + de.get(2).getAsDouble() / 16, longe = 2.5 + ate.get(2).getAsDouble() / 16, alto = ate.get(1).getAsDouble() / 16;
			assertTrue(perto > Enquadramento.LENTE + 0.04, "a câmera está dentro da lente: " + el);
			assertTrue(alto < perto * Enquadramento.SOBE, "de trás, isto tapa os pés de quem posa: " + el);
			for (double atras : new double[] { Enquadramento.ATRAS, Enquadramento.LONGE, Enquadramento.LONGISSIMO })
				for (double s = 0; s <= 1.0001; s += 0.02) {
					final double d = Enquadramento.longe(s, atras), a = Enquadramento.alto(s, atras);
					final double foraD = Math.max(0, Math.max(perto - d, d - longe)), foraA = Math.max(0, a - alto);
					assertTrue(Math.hypot(foraD, foraA) > 0.04, "a câmera bate na máquina em s = " + s + ": " + el);
				}
		}
	}
}
