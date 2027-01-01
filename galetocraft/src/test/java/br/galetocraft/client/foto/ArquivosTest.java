package br.galetocraft.client.foto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Reader;
import java.nio.file.Files;
import java.util.Map;
import java.util.stream.Stream;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.foto.AcervoDosArquivos;
import br.galetocraft.foto.Pose;
import org.junit.jupiter.api.Test;

/** O jogo lê a lista das figuras do mesmo jeito que as provas. */
class ArquivosTest {
	@Test
	void osRecortesSaoOsDaFolha() throws Exception {
		final AcervoDosArquivos acervo = new AcervoDosArquivos();
		final Map<String, Map<String, Revelar.Corte>> cortes;
		try (Reader r = Files.newBufferedReader(AcervoDosArquivos.PASTA.resolve("figuras.json"))) {
			cortes = Arquivos.cortes(r);
		}
		assertEquals(53, cortes.size(), "os 51, a gente e os enfeites");
		cortes.forEach((grupo, l) -> l.forEach((nome, c) -> assertEquals(acervo.corte(grupo, nome), c, grupo + " " + nome)));
		for (Especie e : DadosGaletocraft.get().especies())
			assertTrue(Stream.of(Pose.values()).allMatch(p -> cortes.get(e.id()).containsKey(p.id())), e.id());
	}

	/** Na grade do estúdio ele cabe inteiro em toda pose, com os pés sempre na mesma altura. */
	@Test
	void naGradeEleCabeInteiro() {
		final AcervoDosArquivos acervo = new AcervoDosArquivos();
		for (Especie e : DadosGaletocraft.get().especies())
			for (Pose p : Pose.DO_ESTUDIO) {
				final int[] f = Revelar.figura(e.id(), p, 84, 84, acervo);
				int noPe = 0, cheios = 0;
				for (int i = 0; i < f.length; i++) {
					cheios += f[i] >>> 24 > 127 ? 1 : 0;
					noPe += i >= 81 * 84 && f[i] >>> 24 > 40 ? 1 : 0;
				}
				assertTrue(noPe > 0 && cheios > 84 * 84 / 12, e.id() + " " + p.id() + ": " + cheios + " pontos, " + noPe + " no pé");
			}
	}
}
