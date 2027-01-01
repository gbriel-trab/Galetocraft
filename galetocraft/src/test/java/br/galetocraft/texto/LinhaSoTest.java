package br.galetocraft.texto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.trabalho.obra.Plantas;

/**
 * O que o Minecraft escreve numa linha só, sem quebrar: a dica de um item e o aviso em cima da barra. Passou da janela, a ponta some.
 * A medida é a da letra do próprio jogo, sem abri-lo.
 */
class LinhaSoTest {
	/** A interface mais estreita que o Minecraft escolhe sozinho numa tela comum: 1280x720 e 2560x1440. */
	private static final int JANELA = 427;
	private static final Pattern DICA = Pattern.compile("(?:item|block)\\.galetocraft\\..+\\.(?:dica|como)|galetocraft\\.(?:agrado|pena_item)\\.como");
	/** Um comando que escreve em cima da barra (na conversa, que quebra a linha, o último argumento é false). */
	private static final Pattern AVISO = Pattern.compile("(?:displayClientMessage\\([^;]*, true\\)|setOverlayMessage\\([^;]*|Recados\\.avisar\\([^;]*, true, [^;]*);");
	private static final Pattern CHAVE = Pattern.compile("\"([a-z0-9_]+(?:\\.[a-z0-9_]+)+)\"");
	/** Um nome com as 16 letras que o Minecraft deixa um jogador ter. */
	private static final String NOME = "MariaBonitaDaRua";

	private static final Map<Integer, Integer> LETRAS = letras();

	@Test
	void aDicaDoItemCabeNaJanela() {
		final TreeSet<String> longas = new TreeSet<>();
		for (Lingua l : Lingua.values())
			l.textos().forEach((chave, texto) -> {
				if (DICA.matcher(chave).matches() && largura(texto) > JANELA - 2 * 4) // o quadro da dica encosta a 4 pontos da beira
					longas.add(l + " " + chave + " mede " + largura(texto));
			});
		assertTrue(longas.isEmpty(), "" + longas);
	}

	@Test
	void oAvisoEmCimaDaBarraCabeNaJanela() throws IOException {
		final TreeSet<String> avisos = new TreeSet<>(), longos = new TreeSet<>();
		for (String raiz : List.of("src/main/java", "src/client/java"))
			try (Stream<Path> arquivos = Files.walk(Path.of(raiz))) {
				for (Path a : arquivos.filter(a -> a.toString().endsWith(".java")).toList())
					AVISO.matcher(Files.readString(a)).results().forEach(m -> CHAVE.matcher(m.group()).results().forEach(k -> avisos.add("galetocraft." + k.group(1))));
			}
		for (Lingua l : Lingua.values())
			for (String chave : avisos) {
				final String texto = l.textos().get(chave);
				if (texto != null && largura(texto.replaceAll("%(?:\\d\\$)?s", Matcher.quoteReplacement(NOME))) > JANELA)
					longos.add(l + " " + chave + ": " + texto);
			}
		assertTrue(avisos.size() > 40, "achou os avisos: " + avisos);
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** No cartão da Rinha, a etiqueta do estado divide a linha com os elementos e não pode chegar ao retrato. */
	@Test
	void oEstadoCabeNoCartaoDaRinha() {
		final int linha = 140 - 42 - 16 + 3, elemento = 14, beiras = 6; // TelaRinha: o cartão mais estreito, sem o retrato e as folgas
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values())
			for (String e : List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia")) {
				final String curto = Nomes.estadoCurto(l, e);
				if (largura(curto) + beiras > linha - 2 * elemento)
					longos.add(l + " " + curto + " mede " + largura(curto));
			}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O que vale agora na luta de um chefe cabe inteiro na tabuleta debaixo da plaquinha dele. */
	@Test
	void oAvisoDoChefeCabeNaTabuleta() {
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values())
			l.textos().forEach((chave, texto) -> {
				if (chave.startsWith("chefe.") && chave.contains(".aviso."))
					cabe(longos, l, texto, 146); // RinhaPlacas.MAIOR
			});
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** Na Prancheta de Obra, o nome do povo cabe entre as duas setas, e o da casa, na largura da imagem dela. */
	@Test
	void osNomesDaObraCabemNaPrancheta() {
		final int entreAsSetas = 137 - 2 * 14, daImagem = 200 - 8; // TelaPrancheta: a página do livro e a casa em 3D
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			for (String p : Plantas.povos())
				cabe(longos, l, l.textos().get("galetocraft.povo." + p), entreAsSetas);
			for (Plantas.Folha f : Plantas.todas())
				cabe(longos, l, f.deQuem() == null ? l.textos().get("galetocraft.planta." + f.id().replace('/', '.'))
						: l.textos().get("galetocraft.planta.estatua").formatted(DadosGaletocraft.get().especie(f.deQuem()).nome()), daImagem);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** No quadro de pedidos: o título e o prêmio no papel, o texto no botão, a explicação embaixo; e os avisos, na linha em cima da barra. */
	@Test
	void osPedidosCabemNosPapeis() {
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			for (String c : l.textos().keySet())
				if (c.matches("galetocraft\\.pedido\\.[a-z]+") && l.textos().containsKey(c + ".fala"))
					cabe(longos, l, l.textos().get(c), 112 - 8);
			for (String c : new String[] { "pegar", "largar", "chega", "cheio", "feito" })
				cabe(longos, l, l.textos().get("galetocraft.pedido." + c), 100 - 6);
			for (String c : new String[] { "falta", "blocos" })
				cabe(longos, l, l.textos().get("galetocraft.pedido." + c).replace("%s", "1500"), 74);
			for (String c : new String[] { "como", "vazio" })
				cabe(longos, l, l.textos().get("galetocraft.pedido." + c), 372 - 24);
			for (String c : new String[] { "ninguem", "no_colo", "pago", "leve" })
				cabe(longos, l, l.textos().get("galetocraft.pedido." + c).replaceFirst("%s", "Vila do Vento Largo").replaceFirst("%s", "a nordeste").replaceFirst("%s", "1500"), JANELA);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O nome da vila no papel do pedido de outro dia, em letra miúda: até três linhas, e nenhuma palavra partida no meio. */
	@Test
	void oNomeDaVilaCabeNoPapelDeOutroDia() {
		final TreeSet<String> longos = new TreeSet<>();
		final int[] vistos = { 0 };
		for (Lingua l : Lingua.values())
			l.textos().forEach((molde, nome) -> {
				final Matcher m = Pattern.compile("galetocraft\\.vila\\.nome\\.(?:([a-z]+)\\.)?(sitio|vila|cidade)\\.\\d+").matcher(molde);
				if (!m.matches())
					return;
				l.textos().forEach((c, lugar) -> {
					if (!c.matches("galetocraft\\.vila\\.lugar\\." + (m.group(1) == null ? "[a-z]+" : m.group(1)) + "\\.\\d+"))
						return;
					final String inteiro = nome.replace("%s", lugar);
					vistos[0]++;
					for (String palavra : inteiro.split(" "))
						cabe(longos, l, palavra, 75);
					if (linhas(inteiro, 75) > 3)
						longos.add(l + " em " + linhas(inteiro, 75) + " linhas: " + inteiro);
				});
			});
		assertTrue(longos.isEmpty(), longos.size() + ": " + longos);
		assertTrue(vistos[0] > 1000, "só " + vistos[0] + " nomes conferidos");
	}

	/** O papel preso embaixo do quadro do largo não passa da beira dele, qualquer que seja o galeto da vez. */
	@Test
	void oAvisoDoQuadroCabeNaTabua() {
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values())
			for (String c : l.textos().keySet())
				if (c.startsWith("galetocraft.quadro.aviso.") || c.equals("galetocraft.velho.cochicho.quadro"))
					cabe(longos, l, l.textos().get(c).replace("%s", "Mariposocó"), 372 - 20 - 14);
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** Na placa de um Dono do Pedaço, na linha em cima da barra e na fala do galo do telhado. */
	@Test
	void osDonosCabemNaPlaca() {
		final TreeSet<String> longos = new TreeSet<>();
		final String comprido = "Quirquincho", pessoa = "W".repeat(16);
		for (Lingua l : Lingua.values()) {
			for (DonosRegras.Dono d : DonosRegras.N.donos().values()) {
				cabe(longos, l, l.textos().get("galetocraft.dono.quer_dizer." + d.especie()), 196);
				cabe(longos, l, l.textos().get("galetocraft.mote." + d.mote().id() + ".nome"), 196 - 51);
			}
			cabe(longos, l, l.textos().get("galetocraft.dono.tela.diversao"), 92 + 12);
			for (String c : new String[] { "dormiu", "espere", "espere.quem", "acena" })
				cabe(longos, l, l.textos().get("galetocraft.dono." + c).replace("%1$s", comprido).replace("%2$s", pessoa).replace("%s", comprido), JANELA);
			for (String c : new String[] { "donos", "tudo", "completo" })
				cabe(longos, l, l.textos().get("galetocraft.galo_do_telhado." + c).replace("%s", "40"), JANELA);
			cabe(longos, l, l.textos().get("galetocraft.galo_do_telhado.aponta").replace("%s", l.textos().get("galetocraft.galo_do_telhado.lugar.dono").replace("%s", "100")), JANELA);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O Trio do Papo Furado: a conversa do celeiro no balão dela, a regra do plano em duas linhas, o aviso na plaquinha da Rinha e cada fala em três linhas. */
	@Test
	void oTrioCabeNasTelas() {
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final String pedido = l.textos().get("galetocraft.trio.pedido"), nivel = " · " + l.textos().get("galetocraft.galista.tela.nivel").replace("%s", "100");
			for (String c : l.textos().keySet()) {
				if (!c.startsWith("galetocraft.trio."))
					continue;
				final String k = c.substring("galetocraft.trio.".length()), t = l.textos().get(c);
				if (k.contains(".aviso"))
					cabe(longos, l, t, 140 - 14);
				else if (k.matches("plano\\.[a-z]+"))
					cabe(longos, l, t + nivel, 380 - 80);
				else if (k.matches("plano\\.[a-z]+\\.regra") && linhas(t, 380 - 32) > 2 || k.matches(".*\\.[123]|voltou|tentou|onde|disfarca|hoje_nao") && linhas(t.replace("%s", "o grão-de-bico"), 160) > 3
						|| k.startsWith("grao.") && linhas(pedido.replace("%s", t), 148 - 14) > 6)
					longos.add(l + " " + t);
			}
			for (String b : new String[] { "vou", "nao" })
				cabe(longos, l, l.textos().get("galetocraft.trio." + b), 76 - 10);
			cabe(longos, l, l.textos().get("galetocraft.trio.tela.lutar"), 3 * 33 + 4 - 10);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O concurso de canto: a regra e a pergunta em duas linhas, e na faixa do pé da janela cada coisa no seu lugar (TelaCanto). */
	@Test
	void oConcursoCabeNaFaixa() {
		final int pedido = 86, meio = 178;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> l.textos().get("galetocraft.canto." + k);
			if (linhas(t.apply("tela.regra"), 292) > 2 || linhas(t.apply("tela.sair"), 196) > 2)
				longos.add(l + ": a regra ou a pergunta");
			cabe(longos, l, t.apply("tela.quem") + "   " + t.apply("tela.nivel"), 292);
			for (String p : new String[] { "comprido", "forte", "engracado" }) {
				cabe(longos, l, t.apply("pedido." + p), pedido);
				if (linhas(t.apply("pedido." + p + ".regra"), meio) > 2)
					longos.add(l + ": a regra do " + p);
				for (int i = 1; i <= 2; i++) // o balão de quem pede
					if (linhas(t.apply("pede." + p + "." + i), 160) > 2)
						longos.add(l + ": " + t.apply("pede." + p + "." + i));
			}
			cabe(longos, l, t.apply("tela.rodada").replace("%1$s", "3").replace("%2$s", "3"), pedido);
			cabe(longos, l, t.apply("tela.pede"), meio);
			cabe(longos, l, t.apply("tela.desafinou") + " +40", meio);
			cabe(longos, l, t.apply("tela.ganhou").replace("%s", NOME), meio);
			cabe(longos, l, t.apply("tela.segurar"), 80 - 10);
			cabe(longos, l, t.apply("tela.adiantar"), 80 - 10);
			cabe(longos, l, t.apply("tela.parar").replace("%s", "80"), 92 - 10);
			cabe(longos, l, t.apply("tela.cantar"), 88 - 10);
			cabe(longos, l, t.apply("tela.voltar"), 88 - 10);
			cabe(longos, l, t.apply("tela.sair.sim"), 92 - 10);
			cabe(longos, l, t.apply("tela.sair.nao"), 92 - 10);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** A balança: na faixa, o convite em quatro linhas e cada resposta numa só; nos botões, no título e em cima do mostrador, o que for (TelaBalanca). */
	@Test
	void aBalancaCabeNaFaixa() {
		final int meio = 123, botao = 72 - 10;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> l.textos().get("galetocraft.balanca." + k);
			if (linhas(t.apply("tela.quem"), meio) > 5 || linhas(t.apply("tela.espere"), meio) > 3)
				longos.add(l + ": o convite ou a espera");
			for (String r : new String[] { "primeiro", "maior", "menor", "ainda", "empate", "falta_maior", "falta_menor" })
				cabe(longos, l, t.apply("tela." + r).replace("%s", "88,8 kg"), meio);
			cabe(longos, l, t.apply("tela.livro"), botao);
			cabe(longos, l, t.apply("tela.sair"), botao);
			cabe(longos, l, t.apply("livro.voltar"), 80 - 10);
			cabe(longos, l, t.apply("livro.natural").replace("%s", "180,0 kg"), 190);
			for (String quem : new String[] { "maior", "menor" })
				for (int i = 1; i <= 3; i++) // o balão de quem viu
					if (linhas(t.apply("povo." + quem + "." + i).replaceFirst("%s", "Quetzalcocó").replace("%s", "180,0 kg"), 160) > 3)
						longos.add(l + ": " + t.apply("povo." + quem + "." + i));
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** A história: cada verso numa linha da folha, a legenda e o convite na mesma linha, o título na faixa (TelaFolha), e os balões de quem conta. */
	@Test
	void aHistoriaCabeNaFolha() {
		final int folha = 234;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> l.textos().get("galetocraft." + k);
			cabe(longos, l, t.apply("historia.titulo"), folha - 2 * 22);
			for (String f : br.galetocraft.mestre.Historia.FOLHAS) {
				final boolean fim = br.galetocraft.mestre.Historia.FIM.equals(f);
				for (int i = 1; i <= (fim ? 8 : 4); i++)
					cabe(longos, l, t.apply("historia." + f + "." + i), folha);
				cabe(longos, l, t.apply("historia." + f + ".arte") + "   " + t.apply(fim ? "historia.toque.continua" : "historia.toque.fecha"), (int) (folha / 0.75));
			}
			for (int i = 1; i <= 3; i++)
				if (linhas(t.apply("cadeira.fala.conta." + i), 160) > 3)
					longos.add(l + ": o convite " + i);
			if (linhas(t.apply("noite.historia"), 160) > 3)
				longos.add(l + ": o Mestre Terreiro chama");
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/**
	 * "E agora, compadre?": o balão dentro do quadrinho (três linhas deixam a crista do galeto de fora), o botão ao lado dos carimbos e o
	 * aviso em cima da barra de quem pediu o caminho.
	 */
	@Test
	void oCompadreCabeNoQuadrinho() {
		final int quadro = 160, balao = quadro - 20, botao = 86 - 8, dica = 210;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> Objects.requireNonNull(l.textos().get("galetocraft.agora." + k), k);
			cabe(longos, l, t.apply("compadre.sem_nome"), quadro - 12);
			cabe(longos, l, t.apply("compadre.ninguem"), quadro - 12);
			for (String c : new String[] { "ver", "abrir", "procura" })
				cabe(longos, l, t.apply("caminho." + c), botao);
			final TreeSet<String> falas = new TreeSet<>();
			for (br.galetocraft.meta.Proximo p : br.galetocraft.meta.Proximo.values()) {
				if (p == br.galetocraft.meta.Proximo.GALETARIO)
					for (br.galetocraft.dados.Especie e : br.galetocraft.dados.DadosGaletocraft.get().especies())
						falas.add(t.apply("falta." + (e.probabilidadeMacho() > 0 ? "o" : "a")).replace("%s", e.nome()));
				if (p == br.galetocraft.meta.Proximo.AJUDA)
					for (br.galetocraft.trabalho.Talento x : br.galetocraft.trabalho.Talento.values())
						falas.add(t.apply("ajuda." + x.id()).replace("%s", l == Lingua.PT ? "Shift esquerdo" : "Left Shift"));
				else if (p == br.galetocraft.meta.Proximo.POVO)
					for (String e : br.galetocraft.vila.DadosDaVila.estilos())
						falas.add(t.apply("povo").replace("%s", l.textos().get("galetocraft.povo." + e)));
				else if (p == br.galetocraft.meta.Proximo.PLUMAS)
					for (String m : br.galetocraft.mestre.Plumas.MESTRES)
						falas.addAll(List.of(t.apply("pluma").replace("%s", t.apply("pluma." + m)), t.apply("pluma.so").replace("%s", t.apply("pluma." + m))));
				else
					falas.add(t.apply(p.id()).replace("%s", "30"));
			}
			for (String c : new String[] { "rinha.como", "povo.espera", "poleiro.vazio", "mestre.perto", "pedido.pegou", "foto.um", "festa.metas", "festa.metas.um", "galetario.um" })
				falas.add(t.apply(c).replace("%s", c.startsWith("rinha") ? "G" : "20"));
			for (String f : falas)
				if (linhas(f, balao) > 3)
					longos.add(l + ": balão \"" + f + "\"");
			// na Caderneta a mesma ideia vai num bilhete, em cima das cinco metas grandes
			for (br.galetocraft.trabalho.Talento x : br.galetocraft.trabalho.Talento.values())
				if (linhas(t.apply("ajuda." + x.id()).replace("%s", "Z"), 153) + linhas(t.apply("ajuda.como").replace("%s", "Quetzalcocó"), 153) > 5)
					longos.add(l + ": bilhete da ajuda, " + x.id());
			for (String c : l.textos().keySet())
				if (c.matches("galetocraft\\.agora\\.(.+\\.como(\\..+)?|compadre\\.esconder|vontade\\.outra|falta\\.(perto|aqui|lembra)|vila\\.espera|mestre\\.fogueira)") && linhas(l.textos().get(c).replaceAll("%(1\\$)?s", "norte").replaceAll("%2\\$s", "1.500"), dica) > 5)
					longos.add(l + ": dica " + c);
			for (int r = 0; r < 8; r++) {
				final String lado = l.textos().get("galetocraft.comercio.rumo." + r);
				for (String nome : new String[] { t.apply("lugar.mestre"), t.apply("lugar.dono"), t.apply("lugar.falta.a").replace("%s", "Quetzalcocó"), "Um nome de vila com trinta e duas" })
					cabe(longos, l, t.apply("caminho").replace("%1$s", nome).replace("%2$s", lado).replace("%3$s", "12.800"), JANELA);
			}
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** A corrida da porteira: os avisos de quem monta a pista e de quem corre, em cima da barra, e o que vai no quadro dela (TelaPista). */
	@Test
	void aCorridaCabeNoQuadro() {
		final int mapa = 156, coluna = 180, botao = coluna - 10;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> Objects.requireNonNull(l.textos().get("galetocraft.corrida." + k), k);
			for (String c : l.textos().keySet())
				if (c.matches("galetocraft\\.corrida\\.(posta\\..+|parou\\..+|colada|cheia|longe)"))
					cabe(longos, l, l.textos().get(c).replace("%s", "128"), JANELA);
			cabe(longos, l, t.apply("sem_espaco").replace("%s", "Um apelido de vinte!"), JANELA);
			cabe(longos, l, t.apply("pista_de").replace("%s", NOME), 300);
			cabe(longos, l, t.apply("tela.porteiras").replaceFirst("%s", "12").replace("%s", "768"), mapa);
			for (String c : new String[] { "falta", "faltam", "buraco" })
				cabe(longos, l, t.apply("tela." + c).replace("%s", "12"), 2 * mapa);
			if (linhas(t.apply("tela.longe").replaceFirst("%s", "12").replaceFirst("%s", "1").replaceFirst("%s", "768").replace("%s", "64"), mapa) > 3)
				longos.add(l + ": tela.longe");
			for (int i = 0; i < 8; i++)
				if (linhas(t.apply("tela.largada").replaceFirst("%s", "770").replace("%s", l.textos().get("galetocraft.comercio.rumo." + i)), mapa) > 2)
					longos.add(l + ": tela.largada, rumo " + i);
			for (String c : new String[] { "recorde", "melhorou", "primeira", "venceu", "quase" })
				cabe(longos, l, t.apply("tela." + c).replace("%s", "10:59,99"), mapa);
			for (String c : new String[] { "fila", "correr", "de_novo", "sem_sombra" })
				cabe(longos, l, t.apply("tela." + c), botao);
			for (br.galetocraft.dados.Especie e : DadosGaletocraft.get().especies())
				cabe(longos, l, t.apply("tela.melhores").replace("%s", e.nome()), coluna - 1);
			for (String c : new String[] { "ninguem", "sem_grande" })
				if (linhas(t.apply("tela." + c), coluna - 8) > 5)
					longos.add(l + ": tela." + c);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O fotógrafo: a faixa do estúdio, o visor da máquina emprestada, o papel que desliza com a foto e o álbum. */
	@Test
	void asFotosCabemNasTelas() {
		final String maior = "Quetzalcocó";
		final int bando = 147, botao = 84 - 8, dica = 190, miudo = (int) (JANELA / 0.75f), pagina = 183, legenda = 157, noAlbum = 110 - 10;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> Objects.requireNonNull(l.textos().get("galetocraft." + k), k);
			for (String c : new String[] { "bater", "maquina", "sair", "outra", "trocar", "deixar" })
				cabe(longos, l, t.apply("foto.tela." + c), botao);
			if (linhas(t.apply("foto.tela.espere"), bando) > 3 || linhas(t.apply("foto.tela.quem"), bando) > 2 || linhas(t.apply("desafio.sem_bando"), bando) > 2 || linhas(t.apply("foto.tela.passarinho"), bando) > 2)
				longos.add(l + ": embaixo do Bando");
			for (String c : new String[] { "maquina.dica", "maquina.ja", "nao_sabe" })
				if (linhas(t.apply("foto.tela." + c), dica) > 4)
					longos.add(l + ": tela." + c);
			for (String c : new String[] { "antigo", "este" })
				cabe(longos, l, t.apply("foto.tela." + c), 140);
			if (linhas(t.apply("foto.tela.troca").replace("%s", maior), 278) + linhas(t.apply("foto.aviso.moldura").replace("%s", t.apply("album.moldura.palha")), 278) > 4)
				longos.add(l + ": tela.troca");
			for (br.galetocraft.foto.Pose p : br.galetocraft.foto.Pose.values())
				cabe(longos, l, t.apply("foto.pose." + p.id()), bando);
			cabe(longos, l, t.apply("foto.fechado"), JANELA);
			cabe(longos, l, t.apply("foto.visor.ajuda").replaceFirst("%s", l == Lingua.PT ? "Botão direito" : "Right Button").replace("%s", l == Lingua.PT ? "Shift esquerdo" : "Left Shift"), miudo);
			for (String c : new String[] { "ninguem", "longe" })
				cabe(longos, l, t.apply("foto.visor." + c), JANELA);
			for (br.galetocraft.foto.Cena c : br.galetocraft.foto.Cena.values()) {
				cabe(longos, l, t.apply("foto.visor.falta").replace("%s", maior + " · " + t.apply("foto.cena." + c.id())), JANELA);
				cabe(longos, l, t.apply("foto.cena." + c.id()), legenda);
				if (linhas(t.apply("foto.cena." + c.id() + ".dica"), dica) > 3)
					longos.add(l + ": dica de " + c.id());
			}
			for (br.galetocraft.foto.Album.Moldura m : br.galetocraft.foto.Album.Moldura.values()) // o papel que desliza não pode chegar perto da mira
				cabe(longos, l, t.apply("foto.aviso.moldura").replace("%s", t.apply("album.moldura." + m.id())), 160);
			for (String c : new String[] { "retratos", "cenas", "rolo", "molduras" })
				cabe(longos, l, t.apply("album." + c), pagina - 2 * 24);
			for (String c : new String[] { "colar.retrato", "colar.cena", "voltar" })
				cabe(longos, l, t.apply("album." + c), noAlbum);
			cabe(longos, l, t.apply("album.colada"), legenda);
			for (br.galetocraft.foto.Foto.Hora h : br.galetocraft.foto.Foto.Hora.values())
				cabe(longos, l, t.apply("foto.quando." + h.getSerializedName()).replace("%s", "1234"), legenda);
			for (String c : new String[] { "falta", "oculta", "moldura.como.retratos", "moldura.como.cenas" })
				if (linhas(t.apply("album." + c).replace("%s", "12"), dica) > 4)
					longos.add(l + ": album." + c);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O mapa rasgado: na mesa, a coluna em letra miúda, a fala e os botões; no baú, o nome do enfeite e o bilhete; no mapa, a fala do alto. */
	@Test
	void oMapaRasgadoCabeNaMesa() {
		final int coluna = 74, fala = 196, botao = 92 - 8, carta = 108 - 10, bilhete = 144 - 26, noMapa = JANELA - 37 - 11 - 90;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			final java.util.function.Function<String, String> t = k -> Objects.requireNonNull(l.textos().get("galetocraft." + k), k);
			for (String c : new String[] { "ja_inteiro", "so_la_em_cima", "abrindo", "apagado", "so_agua", "achou", "encaixou", "lisa" })
				cabe(longos, l, t.apply("rasgado." + c), JANELA);
			cabe(longos, l, t.apply("rasgado.bau_de").replace("%s", NOME), JANELA);
			cabe(longos, l, t.apply("rasgado.tela.baus") + " 8/8", coluna);
			final int miudas = linhas(t.apply("rasgado.tela.regra").replaceFirst("%s", "200").replace("%s", "600"), (int) (coluna / 0.75f)) + linhas(t.apply("rasgado.tela.antes"), (int) (coluna / 0.75f));
			if (miudas > 12)
				longos.add(l + ": coluna em " + miudas + " linhas");
			for (String c : new String[] { "faltam", "faltam.um", "junte", "pronta", "encaixou" })
				if (linhas(t.apply("rasgado.tela." + c).replace("%s", "3"), fala) > 3)
					longos.add(l + ": tela." + c);
			for (String c : new String[] { "no_mapa", "ver", "largar", "largar_mesmo" })
				cabe(longos, l, t.apply("rasgado.tela." + c), botao);
			cabe(longos, l, t.apply("rasgado.bau.guardar"), 112);
			for (String c : new String[] { "escorregue", "teclado", "nao_casou", "em_branco", "encaixou" })
				if (t.apply("rasgado.mapa." + c).lines().mapToInt(x -> linhas(x, noMapa)).sum() > 2)
					longos.add(l + ": mapa." + c);
			if (linhas(t.apply("rasgado.bau.estandarte"), (int) (carta / 0.75f)) > 2)
				longos.add(l + ": bau.estandarte");
			for (br.galetocraft.rasgado.RasgadoRegras.Tesouro q : br.galetocraft.rasgado.RasgadoRegras.N.tesouros()) {
				if (linhas(l.textos().get("block.galetocraft." + q.id()), carta) > 2 || linhas(t.apply("rasgado.bau.de." + q.id()), (int) (carta / 0.75f)) > 2)
					longos.add(l + ": nome de " + q.id());
				if (linhas(t.apply("rasgado.bilhete." + q.id()), bilhete) > 7)
					longos.add(l + ": bilhete de " + q.id());
				if (linhas(t.apply("estandarte.desenho." + q.trofeu()), carta) > 2)
					longos.add(l + ": " + q.trofeu());
			}
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** O velho do Fim: as duas linhas de cada constelação cabem na faixa delas, e os textos da conversa, nos cartões e nos botões (TelaVelho). */
	@Test
	void aConversaDoVelhoCabeNosCartoes() {
		final int cartao = 118 - 12, botao = 118 - 10 - 6, aoLado = 118 - 32, fala = 100 - 10, regra = 348 - 24;
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			l.textos().keySet().stream().filter(c -> c.startsWith("galetocraft.velho.ceu.")).forEach(c -> cabe(longos, l, l.textos().get(c), 380));
			for (String c : new String[] { "rinha", "pedido", "ceu", "prato" })
				cabe(longos, l, l.textos().get("galetocraft.velho.tela." + c), cartao);
			for (String c : new String[] { "lutar", "aceitar", "de_novo", "sentar", "entregar", "levar" })
				cabe(longos, l, l.textos().get("galetocraft.velho.tela." + c), botao);
			cabe(longos, l, l.textos().get("galetocraft.velho.tela.tem_presente"), fala - 6);
			cabe(longos, l, l.textos().get("galetocraft.velho.tela.um_presente"), fala);
			for (String c : l.textos().keySet()) {
				final int linhas = c.matches("galetocraft\\.velho\\.fala\\..+") ? linhas(l.textos().get(c), fala) : c.matches("galetocraft\\.velho\\.pedido\\.[a-z_]+\\.regra") ? linhas(l.textos().get(c), regra)
						: c.matches("galetocraft\\.velho\\.pedido\\.(?!quase)[a-z_]+") ? linhas(l.textos().get(c), aoLado) : 0;
				if (linhas > (c.contains(".fala.") ? 5 : 2))
					longos.add(l + " " + c + " pede " + linhas + " linhas");
			}
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** Na folha da chave e na do time, cada coisa tem uma linha só. */
	@Test
	void aCopaCabeNaChave() {
		final TreeSet<String> longos = new TreeSet<>();
		for (Lingua l : Lingua.values()) {
			for (String c : new String[] { "time", "nova" })
				cabe(longos, l, l.textos().get("galetocraft.copa.tela." + c), 82 - 6);
			for (String c : new String[] { "tela.copia", "fase.quartas", "fase.semifinal", "fase.final", "fase.taca" })
				cabe(longos, l, l.textos().get("galetocraft.copa." + c), 112);
			cabe(longos, l, l.textos().get("galetocraft.copa.tela.titulos").formatted(999), 112);
			cabe(longos, l, l.textos().get("galetocraft.copa.tela.nivel").formatted(100), 3 * 33 + 4 - 20);
			cabe(longos, l, l.textos().get("galetocraft.copa.tela.premios"), 104 - 6);
			for (var p : br.galetocraft.vila.Povos.todos())
				cabe(longos, l, l.textos().get("galetocraft.povo." + p.id()), 112);
		}
		assertTrue(longos.isEmpty(), "" + longos);
	}

	/** Em quantas linhas desta largura o jogo quebra este texto. */
	private static int linhas(String texto, int ate) {
		int n = 1, x = 0;
		for (String palavra : texto.split(" ")) {
			final int w = largura(palavra);
			if (x > 0 && x + 4 + w > ate) {
				n++;
				x = w;
			} else
				x += (x > 0 ? 4 : 0) + w;
		}
		return n;
	}

	private static void cabe(TreeSet<String> longos, Lingua l, String texto, int ate) {
		final String s = Objects.requireNonNull(texto), grande = s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
		if (largura(grande) > ate)
			longos.add(l + " " + grande + " mede " + largura(grande) + " e cabem " + ate);
	}

	private static int largura(String texto) {
		return texto.replace("%%", "%").codePoints().map(c -> Objects.requireNonNull(LETRAS.get(c), () -> "a letra " + Character.toString(c))).sum();
	}

	/** Quanto anda cada letra, como o jogo conta: a última coluna pintada do desenho dela, mais uma de espaço. */
	private static Map<Integer, Integer> letras() {
		final Map<Integer, Integer> l = new HashMap<>(Map.of((int) ' ', 4));
		try (InputStreamReader fonte = new InputStreamReader(LinhaSoTest.class.getResourceAsStream("/assets/minecraft/font/include/default.json"), StandardCharsets.UTF_8)) {
			for (JsonElement e : JsonParser.parseReader(fonte).getAsJsonObject().getAsJsonArray("providers")) {
				final JsonObject p = e.getAsJsonObject();
				final JsonArray fileiras = p.getAsJsonArray("chars");
				final BufferedImage folha = ImageIO.read(LinhaSoTest.class.getResource("/assets/minecraft/textures/" + p.get("file").getAsString().split(":")[1]));
				final int alto = folha.getHeight() / fileiras.size(), largo = folha.getWidth() / fileiras.get(0).getAsString().length();
				final float escala = (p.has("height") ? p.get("height").getAsInt() : 8) / (float) alto;
				for (int f = 0; f < fileiras.size(); f++) {
					final int[] cs = fileiras.get(f).getAsString().codePoints().toArray();
					for (int c = 0; c < cs.length; c++) {
						final int x = c * largo, y = f * alto;
						int w = largo;
						while (w > 0 && !pintada(folha, x + w - 1, y, alto))
							w--;
						l.putIfAbsent(cs[c], (int) (0.5 + w * escala) + 1);
					}
				}
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		return l;
	}

	private static boolean pintada(BufferedImage folha, int x, int y, int alto) {
		return IntStream.range(y, y + alto).anyMatch(i -> folha.getRGB(x, i) >>> 24 != 0);
	}
}
