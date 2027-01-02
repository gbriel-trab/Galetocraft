package br.galetocraft.teste.cena;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import com.google.gson.JsonArray;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Mede se os golpes de luz e de raio piscam a tela. A régua é a das páginas da internet (WCAG 2.2, critério 2.3.1): nada pode
 * piscar mais de três vezes em um segundo, a não ser que a parte que pisca seja pequena. Clarão é a luz que sobe e desce (ou
 * desce e sobe) pelo menos um décimo do total. A luta é de noite, quando o contraste é maior, com uma foto por tique, do
 * tamanho da janela: numa foto menor a tela da Rinha não encolhe junto, e um painel só tapa a arena inteira.
 */
public final class ClaroesCena implements CenaNoJogo {
	private static final int COLUNAS = 32, LINHAS = 18, CELAS = COLUNAS * LINHAS, SEGUNDO = 20, CLAROES = 3;
	/** GALETO_QUADROS=1: guarda as fotos, para ver o que piscou. */
	private static final boolean GUARDA = System.getenv("GALETO_QUADROS") != null;
	/** GALETO_VELOCIDADE=normal ou acelerada: os golpes só nessa; sem nada, nas duas. */
	private static final String SO_EM = System.getenv("GALETO_VELOCIDADE");
	/** GALETO_VEZES=6: cada luta tantas vezes. A câmera e o acaso mudam o que se vê, e uma medida só deixa passar quem pisca de vez em quando. */
	private static final int VEZES = System.getenv("GALETO_VEZES") == null ? 1 : Integer.parseInt(System.getenv("GALETO_VEZES"));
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
		/** Em que tiques a luz de cada pedaço virou de subida para descida, ou o contrário. */
		final List<List<Long>> viradas = new ArrayList<>();
		int quadros;
		long comeco;
		double maiorSalto, antes = -1;

		Medida() {
			for (int i = 0; i < CELAS; i++)
				viradas.add(new ArrayList<>());
		}

		void olhar(double[] luz, long tique) {
			double total = 0;
			for (int i = 0; i < CELAS; i++) {
				total += luz[i] / CELAS;
				if (quadros == 0) {
					comeco = tique;
					extremo[i] = luz[i];
					continue;
				}
				final double d = luz[i] - extremo[i];
				if (d * sentido[i] > 0)
					extremo[i] = luz[i];
				else if (Math.abs(d) >= 0.1 && Math.min(luz[i], extremo[i]) < 0.8) {
					viradas.get(i).add(tique);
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
			long maior = 0;
			for (long de : viradas.stream().flatMap(List::stream).distinct().toList())
				maior = Math.max(maior, viradas.stream().filter(v -> v.stream().filter(t -> t >= de && t < de + SEGUNDO).count() / 2 > maisDe).count());
			return maior / (double) CELAS;
		}

		/** Onde e quando: as celas da tela (coluna, linha) que piscaram mais de tantas vezes no pior segundo, com os tiques das viradas. */
		String onde(int maisDe) {
			long pior = -1, maior = 0;
			for (long de : viradas.stream().flatMap(List::stream).distinct().sorted().toList()) {
				final long n = viradas.stream().filter(v -> v.stream().filter(t -> t >= de && t < de + SEGUNDO).count() / 2 > maisDe).count();
				if (n > maior) {
					maior = n;
					pior = de;
				}
			}
			final long de = pior;
			return IntStream.range(0, CELAS).filter(i -> viradas.get(i).stream().filter(t -> t >= de && t < de + SEGUNDO).count() / 2 > maisDe)
					.mapToObj(i -> "(" + i % COLUNAS + "," + i / COLUNAS + ") " + viradas.get(i).stream().filter(t -> t >= de && t < de + SEGUNDO).map(t -> t - comeco).toList()).collect(java.util.stream.Collectors.joining("; "));
		}
	}

	@Override
	public void rodar(Palco palco) throws Exception {
		conferirARegua(palco);
		palco.limpar();
		palco.comando("time set midnight");
		final String quais = System.getenv("GALETO_CLAROES");
		if (quais == null || quais.equals("captura"))
			calmo(palco, "nenhuma captura", capturas(palco));
		if (!"captura".equals(quais)) {
			double pior = 0;
			for (Luta l : lutas())
				for (boolean acelerada : new boolean[] { false, true }) // na acelerada tudo vem mais junto
					for (int vez = 0; vez < VEZES && (SO_EM == null || SO_EM.equals("acelerada") == acelerada); vez++)
						pior = Math.max(pior, lutar(palco, l.especie, l.golpes, acelerada));
			LutaDeTeste.acelerar(palco, false);
			calmo(palco, "nenhum golpe", pior);
		}
		palco.comando("time set noon");
	}

	private static void calmo(Palco palco, String quem, double pior) {
		palco.conferir(pior <= PEQUENA, String.format(Locale.ROOT, "%s pisca mais de %d vezes por segundo numa parte grande da tela: %.1f%% (o limite é %.1f%%)", quem, CLAROES, 100 * pior, 100 * PEQUENA));
	}

	/** A régua acusa quem pisca de verdade: tela inteira acendendo e apagando cinco vezes por segundo, e aceita duas vezes. */
	private static void conferirARegua(Palco palco) {
		for (int[] caso : new int[][] { { 2, 1 }, { 5, 0 } }) {
			final Medida m = new Medida();
			for (int q = 0; q < 40; q++) {
				final double[] luz = new double[CELAS];
				java.util.Arrays.fill(luz, q / caso[0] % 2 == 0 ? 0.1 : 0.5);
				m.olhar(luz, q);
			}
			palco.conferirIgual(caso[1] == 1, m.area(CLAROES) > PEQUENA, "a régua com a tela mudando a cada " + caso[0] + " tiques");
		}
	}

	private record Luta(String especie, List<String> golpes) {}

	/**
	 * Os golpes que mais brilham. Com GALETO_CLAROES=1/4, a primeira de quatro partes de todos os golpes do mod, cada um uma vez;
	 * com GALETO_CLAROES=G117,G111, só estes, e com GALETO_CLAROES=vagalo:G077,vagalo:G083, só estes com este galeto (com partes ou lista, a captura fica de fora); com GALETO_CLAROES=captura, nenhum: só a captura.
	 */
	private static List<Luta> lutas() {
		final String parte = System.getenv("GALETO_CLAROES");
		if (parte == null)
			return List.of(new Luta("cocorvolt", List.of("julgamento_dos_raios", "G079", "G080", "estalo_voltaico")),
					new Luta("quartzalo", List.of("O01304", "G066", "G078", "G103")),
					new Luta("renacoco", List.of("gc019a002", "gc019a001", "gc019a008", "gc019a024")),
					new Luta("vagalo", List.of("rele_luminoso", "choque_estatico", "G083", "G077")));
		if (parte.contains(":"))
			return Stream.of(parte.split(",")).map(x -> x.split(":")).collect(java.util.stream.Collectors.groupingBy(x -> x[0], LinkedHashMap::new, java.util.stream.Collectors.mapping(x -> x[1], java.util.stream.Collectors.toList())))
					.entrySet().stream().map(e -> new Luta(e.getKey(), e.getValue())).toList();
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

	private static double lutar(Palco palco, String especie, List<String> golpes, boolean acelerada) throws IOException {
		palco.limpar();
		palco.comando("time set midnight"); // limpar o palco traz o meio-dia de volta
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
		LutaDeTeste.acelerar(palco, acelerada);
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
			final double este = medir(palco, especie + ", " + nome + (acelerada ? ", acelerada" : ""), 320, true);
			if (este > PEQUENA)
				palco.log("PISCA DEMAIS: " + especie + ", " + nome + (acelerada ? ", acelerada" : ""));
			pior = Math.max(pior, este);
		}
		palco.conferirIgual(List.of(), faltam, "todos os golpes de " + especie + " foram medidos");
		return pior;
	}

	/** Olha a tela por tantos tiques (na Rinha, até a vez voltar) e devolve a parte dela que piscou mais do que pode. */
	private static double medir(Palco palco, String oQue, int tiques, boolean naRinha) throws IOException {
		final Medida m = new Medida();
		final Map<Long, CompletableFuture<double[]>> fotos = new LinkedHashMap<>();
		final long de = agora(palco);
		for (long t = de; t < de + tiques; t = agora(palco)) { // tirar a foto já leva um tique
			fotos.put(t, foto(palco));
			if (naRinha && t > de + 60 && palco.noCliente(mc -> !(mc.screen instanceof TelaRinha r) || !r.aguardando()))
				break;
		}
		while (!fotos.values().stream().allMatch(CompletableFuture::isDone))
			palco.contexto.waitTick();
		fotos.forEach((t, luz) -> m.olhar(luz.join(), t));
		palco.log(String.format(Locale.ROOT, "%s: %d quadros; maior salto de luz da tela inteira %.3f; piscou mais de 1 vez por segundo em %.1f%%, mais de 2 em %.1f%%, mais de 3 em %.1f%%",
				oQue, m.quadros, m.maiorSalto, 100 * m.area(1), 100 * m.area(2), 100 * m.area(CLAROES)));
		if (m.area(CLAROES) > PEQUENA / 2)
			palco.log("onde: " + m.onde(CLAROES));
		return m.area(CLAROES);
	}

	private static long agora(Palco palco) {
		return palco.noCliente(mc -> mc.level.getGameTime());
	}

	/**
	 * A captura, com o maior dos galetos e com o mais claro: ele bate as asas e clareia a cada batida da pedra, e no fim a luz
	 * estoura. No mato, tão de perto quanto dá para ver ele inteiro, e quase encostado, quando ele enche a tela; na Rinha,
	 * também na acelerada, em que tudo vem mais junto.
	 */
	private static double capturas(Palco palco) throws IOException {
		double pior = 0;
		for (String quem : List.of("cocorak", "cocorion"))
			for (boolean pega : new boolean[] { true, false }) {
				for (double longe : new double[] { 3, 1.6 })
					pior = Math.max(pior, noMato(palco, quem, pega, longe));
				for (boolean acelerada : new boolean[] { false, true })
					pior = Math.max(pior, naRinha(palco, quem, pega, acelerada));
			}
		PenaNoPalco.sorte(palco, null);
		return pior;
	}

	/** De noite, com o bando dado, uma Pena na mão e o álbum vazio: a festa é a de espécie nova. */
	private static void prontoParaCapturar(Palco palco, boolean pega) {
		palco.limpar();
		palco.comando("time set midnight");
		palco.bando("cocorak:60", "taturico:60");
		palco.fazerNoServidor(p -> {
			p.removeAttached(Descobertas.TIPO);
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA));
		});
		PenaNoPalco.sorte(palco, pega);
	}

	private static double noMato(Palco palco, String quem, boolean pega, double longe) throws IOException {
		prontoParaCapturar(palco, pega);
		final UUID g = RinhaNoPalco.indomado(palco, quem + ":30", 0.5, 5.5);
		RinhaNoPalco.mirar(palco, g, longe);
		if (!palco.noServidor(p -> PenaNoPalco.tentar(p, RinhaNoPalco.achar(p, g)))) {
			palco.conferir(false, "a Pena tenta pegar " + quem + " no mato");
			return 1;
		}
		return medir(palco, quem + " no mato, a " + longe + " blocos, " + (pega ? "pegou" : "escapou"), 80, false);
	}

	private static double naRinha(Palco palco, String quem, boolean pega, boolean acelerada) throws IOException {
		prontoParaCapturar(palco, pega);
		final String nome = quem + " na Rinha" + (acelerada ? " acelerada" : "") + ", " + (pega ? "pegou" : "escapou");
		if (!LutaDeTeste.contraIndomado(palco, quem + ":30")) {
			palco.conferir(false, nome + ": a Rinha abre");
			return 1;
		}
		LutaDeTeste.acelerar(palco, acelerada);
		LutaDeTeste.suaVez(palco);
		palco.esperar(50); // o cartaz do começo sai da frente
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
		return medir(palco, nome, 220, true);
	}

	/** A luz (de 0 a 1) de cada pedaço da tela agora. */
	private static CompletableFuture<double[]> foto(Palco palco) throws IOException {
		if (GUARDA) {
			final BufferedImage im = ImageIO.read(palco.contexto.takeScreenshot("claroes_quadro").toFile());
			return CompletableFuture.completedFuture(luz(im.getWidth(), im.getHeight(), im::getRGB));
		}
		// a foto da biblioteca de teste nunca é solta da memória: com milhares de quadros, o jogo cai
		final CompletableFuture<double[]> pronta = new CompletableFuture<>();
		palco.contexto.waitTick();
		palco.fazerNoCliente(mc -> Screenshot.takeScreenshot(mc.getMainRenderTarget(), im -> {
			try (im) {
				pronta.complete(luz(im.getWidth(), im.getHeight(), im::getPixel));
			} catch (RuntimeException e) {
				pronta.completeExceptionally(e);
			}
		}));
		return pronta; // a placa de vídeo entrega um pouco depois: não dá para parar e esperar, senão se perdem quadros
	}

	/** A luz de cada cela da tela. */
	private static double[] luz(int largura, int altura, IntBinaryOperator cor) {
		final double[] luz = new double[CELAS];
		final int[] pontos = new int[CELAS];
		for (int y = 0; y < altura; y++)
			for (int x = 0; x < largura; x++) {
				final int c = cor.applyAsInt(x, y), cela = y * LINHAS / altura * COLUNAS + x * COLUNAS / largura;
				luz[cela] += 0.2126 * LINEAR[c >> 16 & 255] + 0.7152 * LINEAR[c >> 8 & 255] + 0.0722 * LINEAR[c & 255];
				pontos[cela]++;
			}
		for (int i = 0; i < CELAS; i++)
			luz[i] /= pontos[i];
		return luz;
	}

}
