package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Os galetos que andam na rua com alguém da vila, e os que ajudam numa banca. */
@ExtendWith(MinecraftLigado.class)
class CompadreTest {
	@Test
	void quemAndaComAlguemEPequenoENaoELenda() {
		for (String estilo : DadosDaVila.estilos()) {
			final List<String> l = Compadre.deRua(DadosDaVila.galetos(estilo));
			assertTrue(l.size() >= 3, estilo + ": " + l);
			assertEquals(l.size(), l.stream().distinct().count(), estilo + " repete: " + l);
			for (String e : l) {
				assertNotNull(ColoFichas.braco(e), estilo + ": " + e + " não passa numa porta");
				assertFalse(Regras.lendario(DadosGaletocraft.get().especie(e).raridade()), e);
			}
		}
	}

	@Test
	void quemAjudaNaBancaSabeOServico() {
		int quantas = 0;
		for (Oficio o : Oficio.values()) {
			final DadosDaVila.Parceria p = DadosDaVila.parceria(o);
			if (p == null)
				continue;
			quantas++;
			assertTrue(Oficio.DE_BANCA.contains(o), o + " não tem banca");
			assertFalse(p.galetos().isEmpty(), o.id());
			for (String e : p.galetos()) {
				assertNotNull(ColoFichas.braco(e), e + " é grande demais para ficar ao lado do balcão");
				assertTrue(Talentos.nivel(e, p.trabalho()) > 0, e + " não sabe " + p.trabalho().id() + " (" + o.id() + ")");
			}
			p.leva().forEach(i -> assertTrue(BuiltInRegistries.ITEM.containsKey(i), i.toString()));
		}
		assertTrue(quantas >= 5, "só " + quantas + " bancas têm quem ajude");
	}

	@Test
	void haProsaSobreGaletoNasDuasLinguas() {
		final int quantas = Textos.quantos("vila.prosa.galeto.%d.a", 1);
		assertTrue(quantas >= 6, "" + quantas);
		for (int i = 1; i <= quantas; i++)
			assertTrue(Textos.tem("vila.prosa.galeto." + i + ".b"), "falta a resposta da prosa " + i);
		assertTrue(Textos.tem("vila.compadre") && Textos.tem("vila.parceiro"));
	}
}
