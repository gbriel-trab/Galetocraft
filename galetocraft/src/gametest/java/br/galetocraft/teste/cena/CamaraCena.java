package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;

import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * A Rinha nova na tela: a câmera em cada ângulo, arrastada e aproximada; os golpes direto no painel, com forte e fraco; a faixa com a
 * frase da vez, o pergaminho com tudo o que passou e os atalhos do teclado.
 */
public final class CamaraCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		especiais();
		if ("especiais".equals(System.getenv("GALETO_PARTE")))
			return;
		abrir();
		painel();
		angulos();
		mouse();
		registro();
		noMeioDaRodada();
		teclas();
		parede();
		fim();
	}

	private TelaRinha tela(net.minecraft.client.Minecraft mc) {
		return (TelaRinha) mc.screen;
	}

	private void tecla(int k) {
		palco.contexto.getInput().pressKey(k);
		palco.esperar(3);
	}

	private String angulo() {
		return palco.noCliente(mc -> tela(mc).testeAngulo());
	}

	/** Onde a câmera do jogo está mesmo, e a que distância dos olhos do treinador. */
	private Vec3 onde() {
		return palco.noCliente(mc -> mc.gameRenderer.getMainCamera().position());
	}

	private double doOlho() {
		return palco.noCliente(mc -> mc.gameRenderer.getMainCamera().position().distanceTo(mc.player.getEyePosition()));
	}

	/** Os dois lutadores estão inteiros dentro da tela, por este ângulo. */
	private void osDois(String nome) {
		final double[][] v = LadoCena.vultos(palco);
		final int[] t = Ponteiro.tela(palco);
		for (int i = 0; i < 2; i++)
			palco.conferir(v[i][0] > -8 && v[i][2] < t[0] + 8 && v[i][1] > -8 && v[i][3] < t[1] + 8 && v[i][2] - v[i][0] > 12,
					String.format(Locale.ROOT, "%s: %s aparece (x %.0f a %.0f, y %.0f a %.0f)", nome, i == 0 ? "o seu" : "o outro", v[i][0], v[i][2], v[i][1], v[i][3]));
	}

	/** As duas plaquinhas estão inteiras na tela, fora dos cantos, uma longe da outra, e em cima de quem é de cada uma. */
	private void placas(String nome) {
		final double[][] p = { palco.noCliente(mc -> tela(mc).testePlaca(false)), palco.noCliente(mc -> tela(mc).testePlaca(true)) };
		final int[] t = Ponteiro.tela(palco);
		final int[][] cantos = palco.noCliente(mc -> tela(mc).testeCantos());
		final boolean espera = palco.noCliente(mc -> tela(mc).aguardando());
		for (int i = 0; i < 2; i++) {
			final double[] c = p[i];
			final String de = nome + ": a plaquinha " + (i == 0 ? "do seu" : "do outro");
			palco.conferir(c[0] >= 0 && c[1] >= 0 && c[0] + c[2] <= t[0] && c[1] + c[3] <= t[1], String.format(Locale.ROOT, "%s está inteira na tela (%.0f, %.0f)", de, c[0], c[1]));
			for (int k = 0; k < cantos.length; k++)
				if (!espera || k > 1)
					palco.conferir(!batem(c, cantos[k]), de + " não encosta no canto " + k);
			final double pe = c[1] + c[3], meio = c[0] + c[2] / 2;
			palco.conferir(Math.abs(meio - c[4]) < c[2] && c[5] - pe > -30 && c[5] - pe < 70, String.format(Locale.ROOT, "%s está em cima dele: a %.0f para o lado e %.0f para cima", de, meio - c[4], c[5] - pe));
		}
		palco.conferir(!batem(p[0], new int[] { (int) p[1][0], (int) p[1][1], (int) p[1][2], (int) p[1][3] }), nome + ": uma plaquinha não tapa a outra");
	}

	private static boolean batem(double[] a, int[] b) {
		return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
	}

	private void abrir() {
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		palco.bando("cocorrego:30", "taturico:22", "faiscoco:18");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "pirococo:30"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoCliente(mc -> br.galetocraft.client.tela.AcessoTelas.camaraDoComeco(tela(mc)));
		palco.esperar(45); // a faixa "VS"
	}

	/** Com clima e santuário no alto da tela, nenhuma das plaquinhas pode tapar os dois. */
	private void comClima() {
		final java.util.function.Consumer<Boolean> por = sim -> palco.fazerNoCliente(mc -> {
			final JsonObject estado = tela(mc).estado();
			final JsonArray campo = new JsonArray();
			if (sim)
				for (String e : new String[] { "FOGO", "AGUA" }) {
					final JsonObject c = new JsonObject();
					c.addProperty("elemento", e);
					c.addProperty("rodadas", 4);
					c.addProperty("nome", e);
					c.addProperty("descricao", e);
					campo.add(c);
				}
			estado.add("campo", campo);
		});
		final com.google.gson.JsonElement antes = palco.noCliente(mc -> tela(mc).estado().get("campo"));
		por.accept(true);
		palco.esperar(30);
		placas("com clima");
		final double[] clima = palco.noCliente(mc -> tela(mc).testeLugar("campo"));
		palco.conferir(clima != null, "o clima aparece na tela");
		palco.foto("1_com_clima");
		for (int i = 0; i < 2 && clima != null; i++) {
			final boolean outro = i == 1;
			final double[] p = palco.noCliente(mc -> tela(mc).testePlaca(outro));
			// a tela anotou o meio do desenho da direita; o outro fica 25 pontos antes
			palco.conferir(!batem(p, new int[] { (int) clima[0] - 36, (int) clima[1] - 7, 47, 13 }), "a plaquinha " + (outro ? "do outro" : "do seu") + " não tapa o clima");
		}
		palco.fazerNoCliente(mc -> {
			if (antes == null)
				tela(mc).estado().remove("campo");
			else
				tela(mc).estado().add("campo", antes);
		});
		palco.esperar(20);
	}

	private void painel() {
		palco.conferirIgual("CINEMA", angulo(), "começa nos olhos do treinador");
		palco.conferir(doOlho() < 0.05, "e lá está a câmera");
		placas("começo");
		palco.foto("1_sua_vez");
		comClima();
		final JsonArray golpes = palco.noCliente(mc -> tela(mc).estado().getAsJsonArray("golpes"));
		palco.conferir(golpes.asList().stream().allMatch(g -> g.getAsJsonObject().has("vantagem")), "todo golpe diz se é forte ou fraco");
		palco.conferir(golpes.asList().stream().map(g -> g.getAsJsonObject())
				.filter(g -> g.get("elemento").getAsString().equals("Água") && g.get("poder").getAsInt() > 0).allMatch(g -> g.get("vantagem").getAsInt() == 1), "Água contra o Pirococó é forte");
		final int n = golpes.size();
		for (int i = 0; i < n; i++) {
			final int qual = i;
			palco.conferir(palco.noCliente(mc -> tela(mc).testeLugar("golpe" + qual)) != null, "o golpe " + (i + 1) + " está à mostra, sem abrir menu nenhum");
		}
		Ponteiro.mover(palco, palco.noCliente(mc -> tela(mc).testeLugar("golpe1")));
		palco.esperar(4);
		palco.foto("1_golpe_na_mira");
		Ponteiro.mover(palco, 2, 2);
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("1_sua_vez_grande");
		});
		tecla(GLFW.GLFW_KEY_G);
		palco.conferirIgual("galetos", palco.noCliente(mc -> tela(mc).testeMenu()), "G abre a troca");
		palco.foto("1_trocar");
		tecla(GLFW.GLFW_KEY_ESCAPE);
		tecla(GLFW.GLFW_KEY_I);
		palco.conferirIgual("itens", palco.noCliente(mc -> tela(mc).testeMenu()), "I abre os itens");
		palco.esperar(3);
		palco.foto("1_itens");
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("1_itens_grande");
		});
		tecla(GLFW.GLFW_KEY_ESCAPE);
	}

	private void angulos() {
		for (String nome : List.of("DE_TRAS", "DO_ALTO", "DA_FRENTE", "CINEMA")) {
			tecla(GLFW.GLFW_KEY_C);
			palco.conferirIgual(nome, angulo(), "a tecla C passa para o próximo ângulo");
			if (nome.equals("DE_TRAS"))
				palco.foto("2_nome_do_angulo");
			palco.esperar(30);
			if (nome.equals("CINEMA"))
				palco.conferir(doOlho() < 0.1, "de volta aos olhos: " + doOlho());
			else {
				palco.conferir(doOlho() > 1.2, nome + ": a câmera saiu dos olhos (" + String.format(Locale.ROOT, "%.1f", doOlho()) + " blocos)");
				osDois(nome);
			}
			placas(nome);
			palco.foto("2_" + nome.toLowerCase(Locale.ROOT));
		}
	}

	private void arrastar(double x, double y, double dx, double dy) {
		Ponteiro.mover(palco, x, y);
		palco.contexto.getInput().holdMouse(0);
		palco.esperar(1);
		for (int i = 1; i <= 5; i++) {
			Ponteiro.mover(palco, x + dx * i / 5, y + dy * i / 5);
			palco.esperar(1);
		}
		palco.contexto.getInput().releaseMouse(0);
		palco.esperar(12);
	}

	private void mouse() {
		final int[] t = Ponteiro.tela(palco);
		final Vec3 antes = onde();
		arrastar(t[0] / 2.0, t[1] / 2.0, 120, 10);
		palco.conferirIgual("LIVRE", angulo(), "arrastar solta a câmera");
		palco.conferir(onde().distanceTo(antes) > 2, "e ela girou em volta da roda: " + onde().distanceTo(antes));
		osDois("arrastada");
		placas("arrastada");
		palco.foto("3_arrastada");
		final Vec3 meio = palco.noServidor(p -> {
			final var g = AcessoRinha.emCampo(p);
			return g[0].position().lerp(g[1].position(), 0.5).add(0, 1, 0);
		});
		final double longe = onde().distanceTo(meio);
		palco.contexto.getInput().scroll(4);
		palco.esperar(15);
		palco.conferir(onde().distanceTo(meio) < longe - 0.8, String.format(Locale.ROOT, "a roda do mouse chega perto: %.1f → %.1f", longe, onde().distanceTo(meio)));
		palco.foto("3_perto");
		for (int i = 0; i < 30; i++)
			palco.contexto.getInput().scroll(-1);
		palco.esperar(20);
		palco.conferir(onde().distanceTo(meio) < 18, "e não vai para o fim do mundo: " + onde().distanceTo(meio));
		palco.foto("3_longe");
		palco.contexto.getInput().scroll(7);
		palco.esperar(10);
		final Vec3 parada = onde();
		palco.contexto.getInput().holdKeyFor(GLFW.GLFW_KEY_A, 10);
		palco.esperar(10);
		palco.conferir(onde().distanceTo(parada) > 1, "A também gira: " + onde().distanceTo(parada));
		final Vec3 solta = onde();
		palco.esperar(15);
		palco.conferir(onde().distanceTo(solta) < 0.4, "e solta a tecla, ela para");
		palco.contexto.getInput().holdKeyFor(GLFW.GLFW_KEY_UP, 10);
		palco.esperar(10);
		palco.conferir(onde().y > solta.y + 0.5, "a seta para cima sobe a câmera");
		palco.foto("3_teclas");
		// arrastar a partir de uma placa de golpe não gira a câmera, e um clique nela é o golpe
		tecla(GLFW.GLFW_KEY_C);
		palco.conferirIgual("CINEMA", angulo(), "C volta aos olhos");
		palco.esperar(25);
		final double[] lupa = palco.noCliente(mc -> tela(mc).testeLugar("ferramenta1"));
		Ponteiro.clicar(palco, lupa);
		palco.conferirIgual("DE_TRAS", angulo(), "o botão da câmera faz o mesmo que o C");
		palco.fazerNoCliente(mc -> br.galetocraft.client.tela.AcessoTelas.camaraDoComeco(tela(mc)));
		palco.esperar(20);
	}

	private void registro() {
		LutaDeTeste.acelerar(palco, false);
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		for (int i = 0; i < 2; i++) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			LutaDeTeste.acelerar(palco, true);
			tecla(GLFW.GLFW_KEY_2);
			palco.conferir(palco.noCliente(mc -> tela(mc).aguardando()), "o 2 usa o segundo golpe");
			LutaDeTeste.suaVez(palco);
		}
		final int frases = palco.noCliente(mc -> tela(mc).testeFrases());
		palco.conferir(frases > 5, "o registro guardou as frases: " + frases);
		tecla(GLFW.GLFW_KEY_L);
		palco.conferir(palco.noCliente(mc -> tela(mc).testeRegistroAberto()), "L abre o pergaminho");
		palco.foto("4_registro");
		palco.contexto.getInput().scroll(3);
		palco.esperar(3);
		palco.foto("4_registro_rolado");
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("4_registro_grande");
		});
		tecla(GLFW.GLFW_KEY_ESCAPE);
		palco.conferir(!palco.noCliente(mc -> tela(mc).testeRegistroAberto()), "Esc fecha");
	}

	/** Enquanto eles agem: a faixa no lugar do painel, a câmera chega perto, e arrastar não acelera nem escolhe nada. */
	private void noMeioDaRodada() {
		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		LutaDeTeste.acelerar(palco, false);
		palco.esperar(2);
		tecla(GLFW.GLFW_KEY_2);
		double maior = 0;
		int fotos = 0;
		for (int i = 0; i < 220 && palco.noCliente(mc -> mc.screen instanceof TelaRinha t && t.aguardando()); i++) {
			palco.esperar(1);
			maior = Math.max(maior, doOlho());
			if (i % 16 == 9 && fotos < 9)
				palco.foto("5_rodada_" + ++fotos);
		}
		palco.conferir(maior > 0.3, String.format(Locale.ROOT, "no cinema, a câmera chega perto de quem age: %.2f blocos", maior));
		LutaDeTeste.suaVez(palco);
		palco.esperar(40);
		palco.conferir(doOlho() < 0.1, "e volta aos olhos na vez da pessoa: " + doOlho());

		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		tecla(GLFW.GLFW_KEY_2);
		palco.esperar(12);
		final int[] t = Ponteiro.tela(palco);
		arrastar(t[0] / 2.0, t[1] / 2.0, -90, 0);
		palco.conferirIgual("LIVRE", angulo(), "dá para girar no meio dos golpes");
		palco.foto("5_girando");
		Ponteiro.telaGrande(palco, () -> {
			palco.esperar(4);
			palco.foto("5_girando_grande");
		});
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual("LIVRE", angulo(), "e ela fica onde a pessoa deixou");
	}

	private void teclas() {
		tecla(GLFW.GLFW_KEY_Z);
		palco.foto("6_detalhes");
		tecla(GLFW.GLFW_KEY_Z);
		tecla(GLFW.GLFW_KEY_I);
		palco.conferirIgual("itens", palco.noCliente(mc -> tela(mc).testeMenu()), "I abre a prateleira");
		palco.foto("6_itens");
		tecla(GLFW.GLFW_KEY_I);
		palco.conferirIgual("principal", palco.noCliente(mc -> tela(mc).testeMenu()), "e fecha");
		tecla(GLFW.GLFW_KEY_F);
		palco.foto("6_fugir");
		palco.conferirIgual("TelaRinha", palco.tela(), "um F só não foge");
		palco.esperar(80);
		palco.fazerNoServidor(p -> AcessoRinha.torcida(p, 100));
		palco.fazerNoCliente(mc -> tela(mc).enviar("item", 99)); // pede um estado novo
		palco.esperar(10);
		LutaDeTeste.suaVez(palco);
		palco.foto("6_torcida_cheia");
	}

	/** Uma parede entre a roda e a câmera: ela para antes. */
	private void parede() {
		palco.fazerNoCliente(mc -> br.galetocraft.client.tela.AcessoTelas.camaraDoComeco(tela(mc)));
		final Vec3 olho = palco.noCliente(mc -> mc.player.getEyePosition());
		palco.comando(String.format(Locale.ROOT, "fill -12 -60 %d 12 -52 %d minecraft:stone_bricks", (int) Math.floor(olho.z) - 2, (int) Math.floor(olho.z) - 2));
		palco.esperar(20);
		for (int i = 0; i < 14; i++)
			palco.contexto.getInput().scroll(-1);
		palco.esperar(20);
		palco.conferir(onde().z > Math.floor(olho.z) - 1.05, String.format(Locale.ROOT, "a câmera não atravessa a parede: z %.2f, a parede acaba em %.0f", onde().z, Math.floor(olho.z) - 1));
		palco.foto("7_parede");
	}

	private void fim() {
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(300, () -> palco.tela().equals("nenhuma")), "a Rinha acaba");
		palco.esperar(3);
		palco.conferir(doOlho() < 0.1 && !palco.noCliente(mc -> mc.gameRenderer.getMainCamera().isDetached()), "e a câmera do jogo é a de sempre");
	}

	/**
	 * O golpe que só uma espécie sabe corta para quem o faz e depois para o impacto; na segunda vez, e com golpes leves, a câmera fica quieta.
	 * Vale para os de preparo longo: um rápido, como Penas de Brasa, bate antes de 14 tiques e vai direto ao impacto ("020").
	 */
	private void especiais() {
		for (String g : System.getenv().getOrDefault("GALETO_GOLPE", "cocorion:punho_da_fortaleza,vesperon:gc041o005,wukoco:gc024o005,quetzalcoco:gc023o004").split(",")) {
			final String[] e = g.split(":");
			if (!PassivasCena.lutar(palco, false, "cocorrego:50", e[1], "concentracao", e[0] + ":50", "taturico:50"))
				continue;
			final String visto = usar(g.replace(':', '_'), true);
			palco.conferir(visto.contains("12"), g + ": a câmera chega perto de quem faz e corta para o impacto (" + visto + ")");
			palco.conferir(visto.endsWith("0"), g + ": e volta sozinha");
			LutaDeTeste.suaVez(palco);
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			palco.esperar(4);
			if (palco.noCliente(mc -> mc.screen instanceof TelaRinha)) {
				final String outra = usar(g.replace(':', '_') + "_outra_vez", false);
				palco.conferir(outra.replace("0", "").isEmpty(), g + ": na segunda vez ela não corta (" + outra + ")");
			}
			PassivasCena.acabar(palco);
		}
	}

	/** Usa o golpe e diz por que cortes a câmera passou, sem repetir: "0120". */
	private String usar(String nome, boolean fotos) {
		LutaDeTeste.jogar(palco, true);
		final StringBuilder visto = new StringBuilder("0");
		for (int t = 0; t < 400; t++) {
			final int c = palco.noCliente(mc -> mc.screen instanceof TelaRinha r ? r.testeCorte() : -1);
			if (c < 0)
				break;
			if (visto.charAt(visto.length() - 1) != '0' + c)
				visto.append(c);
			if (fotos && c > 0 && t % 4 == 0)
				palco.foto(String.format(Locale.ROOT, "especial_%s_%03d_%d", nome, t, c));
			if (t > 3 && palco.noCliente(mc -> mc.screen instanceof TelaRinha r && !r.aguardando()))
				break;
			palco.esperar(1);
		}
		// a vez pode voltar um instante antes de o corte acabar
		if (visto.charAt(visto.length() - 1) != '0' && palco.esperarAte(40, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha r) || r.testeCorte() == 0)))
			visto.append('0');
		return visto.toString();
	}
}
