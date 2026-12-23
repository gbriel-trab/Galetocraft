package br.galetocraft.teste.cena;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.AcessoRinha;
import com.google.gson.JsonArray;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * Mede se os golpes de luz e de raio piscam a tela. A régua é a das páginas da internet (WCAG 2.2, critério 2.3.1): nada pode
 * piscar mais de três vezes em um segundo, a não ser que a parte que pisca seja pequena. Clarão é a luz que sobe e desce (ou
 * desce e sobe) pelo menos um décimo do total. A luta é de noite, quando o contraste é maior, com uma foto por tique.
 */
public final class ClaroesCena implements CenaNoJogo {
	private static final int LARGURA = 320, ALTURA = 180, CELA = 10, COLUNAS = LARGURA / CELA, CELAS = COLUNAS * (ALTURA / CELA);
	private static final int SEGUNDO = 20, CLAROES = 3;
	/** Um quarto de 341 × 256 pontos numa tela de 1024 × 768. */
	private static final double PEQUENA = 0.25 * 341 * 256 / (1024 * 768);
	private static final double[] LINEAR = new double[256];
	static {
		for (int i = 0; i < 256; i++)
			LINEAR[i] = i / 255.0 <= 0.04045 ? i / 255.0 / 12.92 : Math.pow((i / 255.0 + 0.055) / 1.055, 2.4);
	}

	/** O que cada pedaço da tela fez durante um golpe. */
	private static final class Medida {
		final double[] extremo = new double[CELAS];
		final int[] sentido = new int[CELAS];
		final List<List<Integer>> viradas = new ArrayList<>();
		int quadros;
		double maiorSalto, antes = -1;

		Medida() {
			for (int i = 0; i < CELAS; i++)
				viradas.add(new ArrayList<>());
		}

		void olhar(double[] luz) {
			double total = 0;
			for (int i = 0; i < CELAS; i++) {
				total += luz[i] / CELAS;
				if (quadros == 0) {
					extremo[i] = luz[i];
					continue;
				}
				final double d = luz[i] - extremo[i];
				if (d * sentido[i] > 0)
					extremo[i] = luz[i];
				else if (Math.abs(d) >= 0.1 && Math.min(luz[i], extremo[i]) < 0.8) {
					viradas.get(i).add(quadros);
					sentido[i] = d > 0 ? 1 : -1;
					extremo[i] = luz[i];
				}
			}
			if (antes >= 0)
				maiorSalto = Math.max(maiorSalto, Math.abs(total - antes));
			antes = total;
			quadros++;
		}

		/** A maior parte da tela que piscou mais de tantas vezes dentro de um mesmo segundo. */
		double area(int maisDe) {
			int maior = 0;
			for (int de = 0; de < quadros; de++) {
				int celas = 0;
				for (List<Integer> v : viradas) {
					int n = 0;
					for (int q : v)
						if (q >= de && q < de + SEGUNDO)
							n++;
					if (n / 2 > maisDe)
						celas++;
				}
				maior = Math.max(maior, celas);
			}
			return maior / (double) CELAS;
		}
	}

	@Override
	public void rodar(Palco palco) throws Exception {
		conferirARegua(palco);
		palco.limpar();
		palco.comando("time set midnight");
		double pior = 0;
		for (Luta l : lutas())
			pior = Math.max(pior, lutar(palco, l.especie, l.golpes));
		palco.comando("time set noon");
		palco.conferir(pior <= PEQUENA, String.format(Locale.ROOT, "nenhum golpe pisca mais de %d vezes por segundo numa parte grande da tela: %.1f%% (o limite é %.1f%%)", CLAROES, 100 * pior, 100 * PEQUENA));
	}

	/** A régua acusa quem pisca de verdade: tela inteira acendendo e apagando cinco vezes por segundo, e aceita duas vezes. */
	private static void conferirARegua(Palco palco) {
		for (int[] caso : new int[][] { { 2, 1 }, { 5, 0 } }) {
			final Medida m = new Medida();
			for (int q = 0; q < 40; q++) {
				final double[] luz = new double[CELAS];
				java.util.Arrays.fill(luz, q / caso[0] % 2 == 0 ? 0.1 : 0.5);
				m.olhar(luz);
			}
			palco.conferirIgual(caso[1] == 1, m.area(CLAROES) > PEQUENA, "a régua com a tela mudando a cada " + caso[0] + " tiques");
		}
	}

	private record Luta(String especie, List<String> golpes) {}

	/**
	 * Os golpes que mais brilham. Com GALETO_CLAROES=1/4, a primeira de quatro partes de todos os golpes do mod, cada um uma vez;
	 * com GALETO_CLAROES=G117,G111, só estes.
	 */
	private static List<Luta> lutas() {
		final String parte = System.getenv("GALETO_CLAROES");
		if (parte == null)
			return List.of(new Luta("cocorvolt", List.of("julgamento_dos_raios", "G079", "G080", "estalo_voltaico")),
					new Luta("quartzalo", List.of("O01304", "G066", "G078", "G103")),
					new Luta("renacoco", List.of("gc019a002", "gc019a001", "gc019a008", "gc019a024")),
					new Luta("vagalo", List.of("rele_luminoso", "choque_estatico", "G083", "G077")));
		final boolean lista = !parte.contains("/");
		final Set<String> so = Set.of(parte.split(",")), vistos = new HashSet<>();
		final List<Luta> todas = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			final List<String> seus = Stream.concat(Aprendizado.get().porNivel(e.numero()).stream(), Aprendizado.get().porMestre(e.numero()).stream())
					.map(Aprendizado.Item::id).filter(g -> !lista || so.contains(g)).filter(vistos::add).toList();
			for (int i = 0; i < seus.size(); i += 4)
				todas.add(new Luta(e.id(), seus.subList(i, Math.min(i + 4, seus.size()))));
		}
		if (lista)
			return todas;
		final int qual = Integer.parseInt(parte.split("/")[0]), de = Integer.parseInt(parte.split("/")[1]);
		return IntStream.range(0, todas.size()).filter(i -> i % de == qual - 1).mapToObj(todas::get).toList();
	}

	private static double lutar(Palco palco, String especie, List<String> golpes) throws IOException {
		palco.limpar();
		palco.fazerNoServidor(p -> {
			final Individuo ind = Individuo.novo(DadosGaletocraft.get().especie(especie), p.getRandom(), 100);
			golpes.forEach(ind::aprenderComMestre); // alguns só o Mestre ensina
			ind.escolherGolpes(golpes);
			// dois na reserva: há golpe que troca de galeto, que cura um ferido e que levanta um caído
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(new EquipeTreinador.Guardado(UUID.randomUUID(), especie, ind), Palco.galeto("taturico:100", p.getRandom()),
					Palco.galeto("axococo:100", p.getRandom())), List.of(), true, true));
		});
		palco.esperar(5);
		if (!LutaDeTeste.contraIndomado(palco, "taturico:100")) {
			palco.conferir(false, "a Rinha de " + especie + " abre");
			return 1;
		}
		double pior = 0;
		final List<String> faltam = new ArrayList<>(golpes);
		for (int rodada = 0; rodada < 14 && !faltam.isEmpty() && LutaDeTeste.suaVez(palco); rodada++) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
			if (palco.noServidor(AcessoRinha::ativo) != 0) { // o golpe de antes trocou de galeto: ele volta para os que faltam
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 0));
				palco.esperar(30);
				continue;
			}
			final String nome = faltam.remove(0);
			final String falta = palco.noServidor(p -> AcessoRinha.prepararPara(p, nome));
			final JsonArray gs = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().deepCopy()).getAsJsonArray("golpes");
			final int qual = IntStream.range(0, gs.size()).filter(i -> gs.get(i).getAsJsonObject().get("id").getAsString().equals(nome)).findFirst().orElse(-1);
			if (falta != null || qual < 0) {
				palco.conferir(false, especie + " não pôde usar " + nome + ": " + falta);
				continue;
			}
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("golpe", qual));
			final Medida m = new Medida();
			for (int q = 0; q < 160; q++) {
				palco.esperar(1);
				m.olhar(foto(palco));
				if (q > 30 && palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()))
					break;
			}
			palco.log(String.format(Locale.ROOT, "%s, %s: %d quadros; maior salto de luz da tela inteira %.3f; piscou mais de 1 vez por segundo em %.1f%%, mais de 2 em %.1f%%, mais de 3 em %.1f%%",
					especie, nome, m.quadros, m.maiorSalto, 100 * m.area(1), 100 * m.area(2), 100 * m.area(CLAROES)));
			pior = Math.max(pior, m.area(CLAROES));
		}
		palco.conferirIgual(List.of(), faltam, "todos os golpes de " + especie + " foram medidos");
		return pior;
	}

	/** A luz (de 0 a 1) de cada pedaço da tela agora. */
	private static double[] foto(Palco palco) throws IOException {
		final Path arquivo = palco.contexto.takeScreenshot(TestScreenshotOptions.of("claroes_quadro").withSize(LARGURA, ALTURA));
		final BufferedImage im = ImageIO.read(arquivo.toFile());
		Files.delete(arquivo);
		final double[] luz = new double[CELAS];
		for (int y = 0; y < ALTURA; y++)
			for (int x = 0; x < LARGURA; x++) {
				final int c = im.getRGB(x, y);
				luz[y / CELA * COLUNAS + x / CELA] += (0.2126 * LINEAR[c >> 16 & 255] + 0.7152 * LINEAR[c >> 8 & 255] + 0.0722 * LINEAR[c & 255]) / (CELA * CELA);
			}
		return luz;
	}
}
