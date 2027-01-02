package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.AcessoRinha.Lado;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import org.lwjgl.glfw.GLFW;

/**
 * As passivas numa Rinha de verdade, do jeito que quem joga vê. Duas partes: o renascer do Pirococó, em todos os jeitos de cair
 * ({@code renasce…}), e cada passiva uma vez ({@code taturico}, {@code vagalo}…): a conta muda como o texto promete, e a fita com o nome
 * dela desce do cartão de quem a tem. {@code coroa}: a do Alectarion, pedra por pedra. {@code asa}: a do Vésperon, da primeira ferida aos joelhos. E {@code golpes}: os golpes que só uma espécie tem e que têm movimento próprio, um por um.
 * GALETO_PASSIVA=renasce,taturico… roda só estas; GALETO_FOTO=sim fotografa a rodada inteira em que o Pirococó renasce.
 */
public final class PassivasCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_PASSIVA", "").split(","));
	private static final boolean FOTOS = System.getenv("GALETO_FOTO") != null;
	/** Garra Afiada, Crina Poderosa e Grão de Pedra: um golpe físico, um mágico e um mágico de Terra, todos sem gastar fôlego. */
	private static final String FISICO = "garra_afiada", MAGICO = "crina_poderosa", PEDRA = "G048", PARADO = "concentracao";

	/** GALETO_GOLPE=id: das provas dos golpes, só a deste. */
	private static final List<String> GOLPE = java.util.stream.Stream.of(System.getenv().getOrDefault("GALETO_GOLPE", "").split(",")).filter(g -> !g.isEmpty()).toList();

	@Override
	public void rodar(Palco palco) {
		if (querem("renasce"))
			renasce(palco);
		if (querem("renasce_jeitos"))
			renasceDeTodoJeito(palco);
		for (Prova p : PROVAS)
			if (querem(p.quem))
				p.rodar(palco);
		if (querem("coroa"))
			coroa(palco);
		if (querem("asa"))
			asaCaida(palco);
		if (querem("golpes"))
			golpes(palco);
	}

	private static boolean querem(String parte) {
		return SO.getFirst().isEmpty() || SO.contains(parte);
	}

	// ------------------------------------------------------------------ a rodada, tique a tique

	/** Uma linha do que passou na tela: em que tique, o que dizia, as duas barras e as duas fitas (vazio = nenhuma). */
	private record Visto(int tique, String fala, int meu, int dele, String fita, String fitaDele) {}

	/** Usa o golpe e segue a tela até a vez voltar (ou a Rinha fechar), anotando cada mudança. */
	private static List<Visto> rodada(Palco palco, String nome, boolean fotos) {
		LutaDeTeste.jogar(palco, true);
		return seguir(palco, nome, fotos);
	}

	private static List<Visto> seguir(Palco palco, String nome, boolean fotos) {
		final List<Visto> visto = new ArrayList<>();
		for (int t = 0; t < 700; t++) {
			final int agora = t;
			final Visto v = palco.noCliente(mc -> mc.screen instanceof TelaRinha r ? ver(r, agora) : null);
			if (v == null)
				break;
			final Visto antes = visto.isEmpty() ? null : visto.getLast();
			if (antes == null || !antes.fala().equals(v.fala()) || antes.meu() != v.meu() || antes.dele() != v.dele() || !antes.fita().equals(v.fita()) || !antes.fitaDele().equals(v.fitaDele())) {
				visto.add(v);
				if (nome != null)
					palco.log(String.format(Locale.ROOT, "%s tique %3d | meu %4d | dele %4d | %s%s%s", nome, t, v.meu(), v.dele(), v.fala(), v.fita().isEmpty() ? "" : " [" + v.fita() + "]",
							v.fitaDele().isEmpty() ? "" : " [dele: " + v.fitaDele() + "]"));
			}
			if (fotos && t % 6 == 0)
				palco.foto(String.format(Locale.ROOT, "%s_%03d", nome, t));
			if (t > 3 && palco.noCliente(mc -> mc.screen instanceof TelaRinha r && !r.aguardando()))
				break;
			palco.esperar(1);
		}
		return visto;
	}

	private static Visto ver(TelaRinha r, int tique) {
		final JsonObject e = r.estado();
		final JsonArray log = e.getAsJsonArray("log");
		final String fita = r.fitaDaPassiva(false), dele = r.fitaDaPassiva(true);
		return new Visto(tique, log.isEmpty() ? "" : log.get(log.size() - 1).getAsString(), e.getAsJsonObject("meu").get("hp").getAsInt(), e.getAsJsonObject("adv").get("hp").getAsInt(),
				fita == null ? "" : fita, dele == null ? "" : dele);
	}

	/** Quem luta contra quem, cada um só com o golpe que a prova pede. */
	static boolean lutar(Palco palco, boolean acelerada, String contra, String meu, String dele, String... bando) {
		palco.bando(bando);
		if (!LutaDeTeste.contraIndomado(palco, contra)) {
			palco.conferir(false, bando[0] + " contra " + contra + ": a Rinha abre");
			return false;
		}
		LutaDeTeste.acelerar(palco, acelerada);
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> {
			AcessoRinha.soCom(p, meu);
			AcessoRinha.eleUsa(p, dele);
		});
		palco.esperar(4); // a tela fica sabendo antes do primeiro golpe
		return true;
	}

	static void acabar(Palco palco) {
		if (palco.tela().equals("TelaRinha")) {
			LutaDeTeste.acelerar(palco, true);
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
			palco.esperarAte(200, () -> !palco.tela().equals("TelaRinha"));
		}
		if (palco.tela().equals("TelaRinha"))
			LutaDeTeste.ateOFim(palco, false);
		palco.esperar(6);
		palco.semNinguem();
	}

	// ------------------------------------------------------------------ o Pirococó

	private static String renasceu() {
		return Textos.em(Textos.Lingua.daTela(), "rinha.renasceu", "", "").replace("!", "").trim();
	}

	/** A cena inteira, no ritmo normal: cai, a barra zera, o fogo sobe, ele levanta. */
	private static void renasce(Palco palco) {
		if (!lutar(palco, false, "cocorak:30", FISICO, FISICO, "pirococo:30"))
			return;
		List<Visto> ate0 = List.of();
		for (int i = 0; i < 6 && ate0.stream().noneMatch(x -> x.meu() == 0); i++) { // ele pode se esquivar
			palco.fazerNoServidor(p -> AcessoRinha.vigorDe(p, 0, 1));
			palco.esperar(4);
			ate0 = rodada(palco, "renasce", FOTOS);
		}
		final List<Visto> v = ate0;
		final Visto caiu = v.stream().filter(x -> x.meu() == 0).findFirst().orElse(null), voltou = caiu == null ? null : v.stream().filter(x -> x.tique() > caiu.tique() && x.meu() > 0).findFirst().orElse(null);
		palco.conferir(caiu != null && voltou != null && voltou.tique() - caiu.tique() >= 40, "dá tempo de ver que ele caiu: a barra fica no zero por dois segundos (" + caiu + " → " + voltou + ")");
		palco.conferir(v.stream().anyMatch(x -> x.fala().contains(renasceu())), "a tela conta que ele renasceu");
		palco.conferir(v.stream().anyMatch(x -> !x.fita().isEmpty()), "e a fita mostra o nome da passiva");
		final Lado eu = palco.noServidor(p -> AcessoRinha.lado(p, true));
		palco.conferirIgual((eu.inteiro() + 9) / 10, eu.vigor(), "volta com 10% do Vigor");
		palco.conferirIgual(25, eu.danoFisico(), "e com +25% de dano");
		palco.esperar(70);
		palco.conferir(!palco.noServidor(p -> AcessoRinha.emCampo(p)[0].isDesmaiado() || AcessoRinha.emCampo(p)[0].isLevantando()), "e está de pé");
		if (FOTOS)
			palco.foto("renasce_de_pe");
		palco.fazerNoServidor(p -> AcessoRinha.eleUsa(p, PARADO));
		final List<Visto> forte = rodada(palco, "renasce_bate", false);
		palco.conferir(forte.stream().anyMatch(x -> x.fala().contains("+25%")), "o golpe seguinte sai com o bônus");
		acabar(palco);
	}

	/** Cai de todos os jeitos que a Rinha tem, e na acelerada também dá tempo de ver. */
	private static void renasceDeTodoJeito(Palco palco) {
		// acelerada, com mais dois no time: ninguém pede troca
		if (lutar(palco, true, "cocorak:30", FISICO, FISICO, "pirococo:30", "taturico:30", "axococo:30")) {
			List<Visto> caiu = List.of();
			for (int i = 0; i < 6 && caiu.stream().noneMatch(x -> x.meu() == 0); i++) { // ele pode se esquivar
				palco.fazerNoServidor(p -> AcessoRinha.vigorDe(p, 0, 1));
				palco.esperar(4);
				caiu = rodada(palco, "acelerada", false);
			}
			final List<Visto> v = caiu;
			final int zero = v.stream().filter(x -> x.meu() == 0).mapToInt(Visto::tique).findFirst().orElse(-1), de = v.stream().filter(x -> x.fala().contains(renasceu())).mapToInt(Visto::tique).findFirst().orElse(-1),
					ate = v.stream().filter(x -> de >= 0 && x.tique() > de && !x.fala().contains(renasceu())).mapToInt(Visto::tique).findFirst().orElse(9999);
			palco.conferir(zero >= 0 && de - zero >= 20 && ate - de >= 30, "na Rinha acelerada dá tempo de ver a queda e a volta (caiu em " + zero + ", renasceu em " + de + " e a fala ficou até " + ate + ")");
			palco.conferir(!palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().get("trocaObrigatoria").getAsBoolean()), "com outros no time, a tela não pede troca");
			palco.conferirIgual(0, palco.noServidor(AcessoRinha::ativo), "e quem está na arena é ele");
			acabar(palco);
		}
		// de veneno, no fim da rodada
		if (lutar(palco, true, "cocorak:30", FISICO, PARADO, "pirococo:30")) {
			palco.fazerNoServidor(p -> {
				AcessoRinha.deixar(p, 1, 100, "Envenenamento"); // atacando: a Concentração curaria o veneno
				AcessoRinha.vigorDe(p, 0, 1);
			});
			palco.esperar(4);
			renasceuAqui(palco, "de veneno");
		}
		// na armadilha, ao entrar no lugar de outro
		if (lutar(palco, true, "cocorak:30", PARADO, "G055", "taturico:30", "pirococo:30")) {
			rodada(palco, "armadilha", false);
			palco.fazerNoServidor(p -> {
				AcessoRinha.eleUsa(p, PARADO);
				AcessoRinha.vigorDe(p, 1, 1);
			});
			palco.esperar(4);
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
			palco.esperar(6);
			LutaDeTeste.suaVez(palco);
			palco.conferir(palco.noServidor(p -> AcessoRinha.lado(p, true).renasceu()), "renasce de uma armadilha, ao entrar");
			acabar(palco);
		}
		// nos espinhos de quem ele bateu
		if (lutar(palco, true, "espinhoco:30", FISICO, PARADO, "pirococo:30")) {
			palco.fazerNoServidor(p -> AcessoRinha.vigorDe(p, 0, 1));
			palco.esperar(4);
			renasceuAqui(palco, "nos espinhos");
		}
		// o do mato também: cair não é vencer
		if (lutar(palco, true, "pirococo:30", FISICO, PARADO, "cocorak:30")) {
			List<Visto> v = List.of();
			for (int i = 0; i < 6 && palco.tela().equals("TelaRinha") && !palco.noServidor(p -> AcessoRinha.lado(p, false)).renasceu(); i++) { // ele pode se esquivar
				palco.fazerNoServidor(p -> AcessoRinha.vigorDele(p, 1));
				palco.esperar(4);
				v = rodada(palco, "dele", false);
			}
			palco.conferir(palco.tela().equals("TelaRinha") && palco.noServidor(p -> AcessoRinha.lado(p, false)).renasceu(), "o Pirococó do mato também renasce, e a luta continua");
			final boolean fita = v.stream().anyMatch(x -> !x.fitaDele().isEmpty());
			palco.conferir(fita, "com a fita do lado dele");
			acabar(palco);
		}
	}

	private static void renasceuAqui(Palco palco, String como) {
		final List<Visto> v = rodada(palco, como.replace(' ', '_'), false);
		palco.conferir(palco.tela().equals("TelaRinha") && palco.noServidor(p -> AcessoRinha.lado(p, true)).renasceu() && v.stream().anyMatch(x -> x.fala().contains(renasceu())), "renasce " + como);
		acabar(palco);
	}

	// ------------------------------------------------------------------ a coroa do Alectarion

	/** As pedras acesas, como o jogador as vê: dois bits por elemento. */
	private static int pedras(Palco palco) {
		final int id = palco.noServidor(p -> AcessoRinha.emCampo(p)[0].getId());
		return palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g ? g.coroa() : -1);
	}

	private static int pedra(Elemento e, int quanto) {
		return quanto << 2 * e.ordinal();
	}

	/** Apanhar acende a pedra do elemento, fraca e depois forte; o Neutro não acende nada; a Oitava Volta sai com o elemento aprendido; sair apaga. */
	private static void coroa(Palco palco) {
		if (!lutar(palco, true, "cocorrego:50", PARADO, "G002", "alectarion:50", "taturico:50"))
			return;
		palco.conferirIgual(0, pedras(palco), "a coroa começa apagada");
		palco.esperar(50); // o letreiro da abertura sai da frente
		palco.foto("coroa_apagada");
		int agora = 0;
		for (int quanto = 1; quanto <= 2; quanto++) {
			for (int i = 0; i < 6 && agora != pedra(Elemento.FOGO, quanto); i++) { // ele pode se esquivar
				palco.fazerNoServidor(AcessoRinha::descansarTodos);
				palco.esperar(4);
				rodada(palco, "coroa_fogo_" + quanto, false);
				agora = pedras(palco);
			}
			palco.conferirIgual(pedra(Elemento.FOGO, quanto), agora, "a pedra do Fogo acende (" + quanto + ")");
			palco.esperar(30); // e as faíscas também
			palco.foto("coroa_fogo_" + quanto);
		}
		palco.fazerNoServidor(p -> AcessoRinha.eleUsa(p, FISICO));
		rodada(palco, "coroa_neutro", false);
		palco.conferirIgual(agora, pedras(palco), "o golpe Neutro não acende nada");
		final Elemento[] roda = { Elemento.AGUA, Elemento.PLANTA, Elemento.AR, Elemento.ELETRICO, Elemento.GELO, Elemento.ESCURIDAO, Elemento.TERRA };
		final String[] golpes = { "G016", "G030", "G058", "G072", "lasca_de_gelo", "bote_no_breu", "impacto_blindado" };
		for (int e = 0; e < roda.length; e++) {
			final String golpe = golpes[e];
			palco.fazerNoServidor(p -> AcessoRinha.eleUsa(p, golpe));
			final int quer = agora | pedra(roda[e], 1);
			for (int i = 0; i < 6 && (pedras(palco) & quer) != quer; i++) {
				palco.fazerNoServidor(AcessoRinha::descansarTodos);
				palco.esperar(4);
				rodada(palco, "coroa_" + golpe, false);
			}
			agora = pedras(palco);
			palco.conferir((agora & quer) == quer, "acende a de " + roda[e].nome);
		}
		palco.esperar(30);
		palco.foto("coroa_as_oito");
		palco.fazerNoServidor(p -> {
			AcessoRinha.descansarTodos(p);
			AcessoRinha.soCom(p, "gc032o005");
			AcessoRinha.eleUsa(p, PARADO);
		});
		palco.esperar(6);
		final String elemento = palco.noServidor(p -> AcessoRinha.saiCom(p, "gc032o005")).nome(Textos.Lingua.daTela());
		palco.foto("oitava_volta_no_cartao");
		final List<Visto> v = rodada(palco, "oitava_volta", FOTOS);
		palco.conferir(!elemento.equals(Elemento.TERRA.nome(Textos.Lingua.daTela())) && v.stream().anyMatch(x -> x.fala().contains(elemento)), "a Oitava Volta sai com o elemento " + elemento);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
		palco.esperar(6);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(0, pedras(palco), "quem entrou não tem coroa acesa");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 0));
		palco.esperar(6);
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> AcessoRinha.lado(p, true)).id().equals("alectarion") && (pedras(palco) & pedra(Elemento.FOGO, 3)) == 0, "e ele volta sem o que tinha aprendido");
		acabar(palco);
	}

	// ------------------------------------------------------------------ a asa do Vésperon

	private static String fala(Palco palco, String chave, Object... com) {
		return palco.noCliente(mc -> Textos.em(Textos.Lingua.daTela(), chave, com).trim());
	}

	/** Ferido, a asa acorda; com ela, a espada e as três quedas ganham mais uma pancada; o golpe que o derrubaria o deixa de joelhos, uma vez; sair a põe para dormir. */
	private static void asaCaida(Palco palco) {
		final String bateu = fala(palco, "rinha.asa_bateu"), joelhos = fala(palco, "rinha.de_joelhos", "");
		if (lutar(palco, false, "cocorrego:50", PARADO, FISICO, "vesperon:50", "taturico:50")) {
			for (int i = 0; i < 6 && !palco.noServidor(p -> AcessoRinha.lado(p, true)).asa(); i++) { // ele pode se esquivar
				palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 51, 100, null));
				palco.esperar(4);
				rodada(palco, "asa_acorda", FOTOS);
				LutaDeTeste.suaVez(palco);
			}
			palco.conferir(palco.noServidor(p -> AcessoRinha.lado(p, true)).asa(), "abaixo da metade do Vigor, a asa acorda");
			palco.esperar(10);
			palco.foto("asa_acordada");
			for (String golpe : List.of(FISICO, "gc041o003", "gc041o005", MAGICO)) {
				palco.fazerNoServidor(p -> {
					AcessoRinha.soCom(p, golpe);
					AcessoRinha.eleUsa(p, PARADO);
				});
				boolean asa = false;
				for (int i = 0; i < (golpe.equals(MAGICO) ? 1 : 5) && !asa; i++) {
					palco.fazerNoServidor(p -> {
						AcessoRinha.descansarTodos(p);
						AcessoRinha.adversarioAguenta(p);
					});
					palco.esperar(4);
					asa = rodada(palco, "asa_" + golpe, FOTOS).stream().anyMatch(x -> x.tique() > 0 && x.fala().contains(bateu)); // no tique 0 ainda está a fala da rodada de antes
					LutaDeTeste.suaVez(palco);
				}
				palco.conferirIgual(!golpe.equals(MAGICO), asa, "a asa bate junto com " + golpe);
			}
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
			palco.esperar(6);
			LutaDeTeste.suaVez(palco);
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 0));
			palco.esperar(6);
			LutaDeTeste.suaVez(palco);
			palco.conferir(palco.noServidor(p -> AcessoRinha.lado(p, true).id().equals("vesperon") && !AcessoRinha.lado(p, true).asa()), "ele sai, volta inteiro, e a asa dorme de novo");
			acabar(palco);
		}
		if (lutar(palco, false, "cocorak:50", PARADO, "G047", "vesperon:15", "taturico:50")) {
			final String golpeDuplo = fala(palco, "rinha.golpe_duplo");
			boolean caiu = false, duplo = false;
			for (int i = 0; i < 6 && !caiu; i++) {
				palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 60, 100, null));
				palco.esperar(4);
				final var falas = rodada(palco, "joelhos", FOTOS);
				caiu = falas.stream().anyMatch(x -> x.tique() > 0 && x.fala().contains(joelhos));
				duplo = falas.stream().anyMatch(x -> x.tique() > 0 && x.fala().contains(golpeDuplo));
				LutaDeTeste.suaVez(palco);
			}
			final Lado eu = palco.noServidor(p -> AcessoRinha.lado(p, true));
			// os joelhos seguram um golpe só: na sorte de um golpe duplo, o segundo o derruba, e é a regra
			palco.conferir(caiu && (eu.asa() && eu.vigor() == 1 || duplo && eu.vigor() == 0), "o golpe que o derrubaria o deixa de joelhos, com 1 de Vigor e a asa acordada: " + eu);
			acabar(palco);
		}
	}

	// ------------------------------------------------------------------ os golpes de cada um

	private static final List<List<String>> GOLPES = List.of(List.of("cocorvolt", "julgamento_dos_raios"), List.of("garnaparte", "gc025o003", "gc025o004", "gc025o005"),
			List.of("karakanto", "gc026o003", "gc026o004", "gc026o005"), List.of("alvorante", "gc027o003", "gc027o004", "gc027o005"), List.of("esporacus", "gc028o003", "gc028o004", "gc028o005"),
			List.of("kintsugema", "gc029o003", "gc029o004", "gc029o005"), List.of("cisnevao", "gc030o003", "gc030o004", "gc030o005"), List.of("corveu", "gc031o003", "gc031o004", "gc031o005"),
			List.of("alectarion", "gc032o003", "gc032o004", "gc032o005"), List.of("vesperon", "gc041o003", "gc041o004", "gc041o005", "bote_no_breu"), List.of("wukoco", "gc024o003", "gc024o004", "gc024o005"), List.of("quetzalcoco", "gc023o003", "gc023o004", "gc023o005"),
			List.of("cisnevao", "lasca_de_gelo", "sopro_polar", "estalactite", "espelho_de_gelo", "avalanche", "inverno_nos_ossos", "espora_de_granizo"),
			List.of("corveu", "carta_na_manga", "fogo_fatuo", "fumaca_e_espelhos", "truque_trocado"),
			List.of("cinerim", "G007", "G010"), List.of("marulino", "G017", "G022"), List.of("oleana", "G035", "G040"),
			List.of("dunico", "G053", "G046"), List.of("ventisco", "G058", "G060"), List.of("trovim", "G077", "G080"), List.of("cisneve", "sopro_polar", "avalanche"),
			List.of("corvino", "ruido_branco", "luz_apagada"), List.of("cisnevao", "primeira_neve"), List.of("corveu", "cai_a_noite"),
			List.of("tartugalo", "gc042o003", "gc042o004", "gc042o005"), List.of("polvoco", "gc043o003", "gc043o004", "gc043o005"), List.of("baiaco", "gc044o003", "gc044o004", "gc044o005"),
			List.of("martelion", "gc045o003", "gc045o004", "gc045o005"), List.of("morsgard", "gc046o003", "gc046o004", "gc046o005"), List.of("medusiria", "gc047o003", "gc047o004", "gc047o005"),
			List.of("abissolume", "gc048o003", "gc048o004", "gc048o005", "luz_apagada"), List.of("glacibala", "gc049o003", "gc049o004", "gc049o005"), List.of("orcarrasco", "gc050o003", "gc050o004", "gc050o005"),
			List.of("abissario", "gc052o003", "gc052o004", "gc052o005"),
			List.of("nidharok", "gc051o003", "gc051o004", "gc051o005", "luz_apagada", "bote_no_breu"), List.of("pirococo", "ave_fenix", "G009", "G010", "G011", "cococombustao", "penas_de_brasa"));

	/** Os golpes que só eles têm, no ritmo normal e um por um: a Rinha conta o golpe, e (com GALETO_FOTO) o movimento inteiro fica em fotos. */
	private static void golpes(Palco palco) {
		final boolean soltos = GOLPE.stream().anyMatch(g -> g.contains(":")); // GALETO_GOLPE=especie:golpe,…: qualquer golpe, de quem for
		final List<List<String>> todos = soltos ? GOLPE.stream().map(g -> List.of(g.split(":"))).toList() : GOLPES;
		for (String g : soltos ? List.<String>of() : GOLPE)
			palco.conferir(GOLPES.stream().anyMatch(l -> l.contains(g)), "a cena conhece o golpe " + g);
		for (List<String> l : todos)
			for (String id : l.subList(1, l.size())) {
				if (!soltos && !GOLPE.isEmpty() && !GOLPE.contains(id))
					continue;
				if (!lutar(palco, false, "cocorrego:50", id, PARADO, l.getFirst() + ":50", "taturico:50"))
					continue;
				final String nome = palco.noCliente(mc -> AcessoRinha.golpe(id).nome(Textos.Lingua.daTela()));
				final int folego = palco.noServidor(p -> AcessoRinha.lado(p, true)).folego();
				final List<Visto> v = id.equals("truque_trocado") ? trocaPeloAliado(palco, l.getFirst() + "_" + id) : rodada(palco, l.getFirst() + "_" + id, FOTOS);
				palco.conferir(v.stream().anyMatch(x -> x.fala().contains(nome)), l.getFirst() + " usa " + nome + " (tinha " + folego + " de fôlego)");
				if (id.equals("inverno_nos_ossos"))
					gelo(palco);
				if (CHAMA.containsKey(id))
					campo(palco, CHAMA.get(id));
				acabar(palco);
			}
	}

	/** Os golpes que chamam um campo novo, e o campo que cada um chama. */
	private static final java.util.Map<String, String> CHAMA = java.util.Map.of("primeira_neve", "nevasca", "cai_a_noite", "santuario_sombras");

	/** O campo entrou na luta, dá para ver no terreiro e na tela, e ainda vale na rodada seguinte. */
	private static void campo(Palco palco, String campo) {
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> AcessoRinha.campo(p, campo)), "o campo " + campo + " está valendo");
		palco.foto(campo + "_1");
		palco.esperar(12);
		palco.foto(campo + "_2");
		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		palco.esperar(4);
		rodada(palco, campo + "_depois", false);
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> AcessoRinha.campo(p, campo)), "e o campo " + campo + " continua na outra rodada");
	}

	/** Um golpe que troca pede quem entra: o golpe e o segundo do Bando, pelas teclas. */
	private static List<Visto> trocaPeloAliado(Palco palco, String nome) {
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_1);
		palco.esperar(3);
		palco.foto(nome + "_quem_entra");
		palco.contexto.getInput().pressKey(GLFW.GLFW_KEY_2);
		palco.esperar(2);
		final List<Visto> v = seguir(palco, nome, FOTOS);
		final Lado eu = palco.noServidor(p -> AcessoRinha.lado(p, true));
		palco.conferir(eu.id().equals("taturico"), "o aliado escolhido entrou: " + eu.id());
		palco.conferir(eu.ilusao(), "com uma ilusão no lugar dele");
		return v;
	}

	/** O outro ficou congelado: a tela mostra, ele perde a vez, o gelo quebra e por três rodadas não pega de novo. */
	private static void gelo(Palco palco) {
		LutaDeTeste.suaVez(palco);
		palco.log("congelado: " + palco.noServidor(p -> AcessoRinha.lado(p, false)));
		palco.foto("congelado");
		final List<Visto> v = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			palco.esperar(4);
			v.addAll(rodada(palco, "gelo_" + i, false));
			LutaDeTeste.suaVez(palco);
		}
		final Textos.Lingua lingua = palco.noCliente(mc -> Textos.Lingua.daTela());
		palco.conferir(v.stream().anyMatch(x -> x.fala().contains(Textos.em(lingua, "rinha.congelado", "").trim())), "congelado, ele perde a vez e o gelo quebra");
		palco.conferir(v.stream().anyMatch(x -> x.fala().contains(Textos.em(lingua, "rinha.nao_congela", "").trim())), "e logo depois não congela de novo");
	}

	// ------------------------------------------------------------------ cada passiva

	/** Os dois lados antes e depois da rodada, e tudo o que a tela disse. */
	private record Fim(Lado eu, Lado ele, Lado euAntes, Lado eleAntes, List<Visto> visto) {
		boolean disse(String parte) {
			return visto.stream().anyMatch(v -> v.fala().contains(parte));
		}

		/** A barra de Vigor do jogador subiu este tanto de uma vez? */
		boolean subiu(int pontos) {
			return java.util.stream.IntStream.range(1, visto.size()).anyMatch(i -> visto.get(i).meu() == visto.get(i - 1).meu() + pontos);
		}
	}

	/**
	 * Uma passiva: quem a tem, com quem luta, o que cada um faz e o que tem de mudar. {@code tentativas} é para o que depende da sorte: repete
	 * a rodada, com os dois inteiros, até a conta fechar.
	 */
	private record Prova(String quem, String bando, String contra, String meu, String dele, Consumer<ServerPlayer> preparar, int tentativas, String promessa, Predicate<Fim> certo) {
		void rodar(Palco palco) {
			final String[] time = (quem + ":30" + (bando.isEmpty() ? "" : "," + bando)).split(",");
			if (!lutar(palco, true, contra, meu, dele, time))
				return;
			final Especie especie = DadosGaletocraft.get().especie(quem);
			final String passiva = palco.noCliente(mc -> especie.passiva(Textos.Lingua.daTela()));
			boolean fita = false, certo = false;
			Fim f = null;
			int escapou = 0; // golpe que o outro desviou não conta como tentativa: sem batida não há conta para conferir
			for (int i = 0; i < tentativas + escapou && !(fita && certo); i++) {
				palco.fazerNoServidor(p -> {
					AcessoRinha.descansarTodos(p);
					preparar.accept(p);
				});
				palco.esperar(4);
				final Lado eu = palco.noServidor(p -> AcessoRinha.lado(p, true)), ele = palco.noServidor(p -> AcessoRinha.lado(p, false));
				final List<Visto> v = rodada(palco, tentativas > 1 ? null : quem, false);
				if (!palco.tela().equals("TelaRinha"))
					break;
				f = new Fim(palco.noServidor(p -> AcessoRinha.lado(p, true)), palco.noServidor(p -> AcessoRinha.lado(p, false)), eu, ele, v);
				certo |= this.certo.test(f);
				if (escapou < 3 && f.disse(palco.noCliente(mc -> Textos.em(Textos.Lingua.daTela(), "motor.esquivou", "").trim())))
					escapou++;
				fita |= v.stream().anyMatch(x -> x.fita().equals(passiva));
				if (palco.noCliente(mc -> mc.screen instanceof TelaRinha r && r.fitaDaPassiva(false) != null))
					palco.foto("fita_" + quem);
			}
			palco.conferir(certo, quem + ": " + promessa + (certo ? "" : " (" + f + ")"));
			palco.conferir(fita, quem + ": a fita \"" + passiva + "\" desce do cartão");
			acabar(palco);
		}
	}

	private static Consumer<ServerPlayer> nada() {
		return p -> {};
	}

	/** Uma de cada passiva só de um, e uma ou duas espécies de cada dividida (as regras conferem todas: PassivasTest). */
	private static final List<Prova> PROVAS = List.of(
			new Prova("cocorrego", "", "taturico:30", FISICO, FISICO, nada(), 5, "guarda 25% do dano que leva e devolve no próximo ataque", f -> f.euAntes.mare() > 0 && f.disse("+" + f.euAntes.mare())),
			new Prova("esporoco", "", "taturico:30", PARADO, MAGICO, p -> {
				AcessoRinha.deixar(p, 50, 100, null);
				AcessoRinha.deixarDele(p, 100, 100, "Envenenamento");
			}, 1, "o veneno do outro cura 10%", f -> f.subiu(decimo(f.eu))),
			new Prova("cocorak", "", "cocorrego:30", FISICO, PARADO, nada(), 1, "gasta 5% do Vigor e bate com +50%", f -> f.eu.vigor() == f.eu.inteiro() - vinteAvos(f.eu) && f.disse("+50%")),
			new Prova("cocorion", "", "taturico:30", FISICO, FISICO, nada(), 25, "esquiva e volta com +50%", f -> f.disse("+50%")),
			new Prova("cocorvolt", "", "cocorrego:30", "G076", FISICO, nada(), 6, "o segundo acerto Elétrico derruba o raio", f -> f.euAntes.nuvens() == 1 && f.eu.nuvens() == 0 && "Paralisia".equals(f.ele.estado())),
			new Prova("taturico", "", "cocorion:30", PARADO, FISICO, nada(), 6, "a casca segura metade do golpe físico", f -> f.disse("−50%")),
			new Prova("axococo", "", "taturico:30", PARADO, PARADO, p -> AcessoRinha.deixar(p, 50, 100, null), 1, "recupera 5% por rodada", f -> f.subiu(vinteAvos(f.eu))),
			new Prova("vagalo", "", "cocorrego:30", FISICO, PARADO, nada(), 4, "+25% em quem é mais pesado", f -> f.disse("+25%")),
			new Prova("morcegalo", "", "cocorrego:30", FISICO, PARADO, p -> AcessoRinha.deixarDele(p, 40, 100, null), 4, "+50% em quem está abaixo da metade", f -> f.disse("+50%")),
			new Prova("espinhoco", "", "taturico:30", PARADO, FISICO, nada(), 4, "quem bate se espeta em 10%", f -> f.ele.vigor() == f.ele.inteiro() - decimo(f.ele)),
			new Prova("salambrasa", "", "cocorrego:30", FISICO, PARADO, p -> AcessoRinha.deixar(p, 40, 100, null), 4, "abaixo da metade, +50%", f -> f.disse("+50%")),
			new Prova("quartzalo", "", "taturico:30", PARADO, FISICO, nada(), 4, "quem bate se espeta em 10%", f -> f.ele.vigor() == f.ele.inteiro() - decimo(f.ele)),
			new Prova("carangoco", "", "cocorion:30", PARADO, FISICO, nada(), 6, "a casca segura metade do golpe físico", f -> f.disse("−50%")),
			new Prova("libeloco", "", "cocorrego:30", FISICO, PARADO, nada(), 12, "metade das vezes bate de novo", f -> f.disse(Textos.em(Textos.Lingua.daTela(), "rinha.golpe_duplo"))),
			new Prova("castoroco", "", "cocorak:30", PARADO, FISICO, p -> AcessoRinha.deixar(p, 2, 100, null), 1, "aguenta com 1 de Vigor o golpe que o derrubaria", f -> f.eu.vigor() == 1 && f.euAntes.vigor() >= 1),
			new Prova("renacoco", "", "taturico:30", PARADO, PARADO, p -> AcessoRinha.deixar(p, 50, 100, null), 1, "queima uma chama e recupera 10%",
					f -> f.eu.chamas() == 2 && f.eu.vigor() == f.euAntes.vigor() + decimo(f.eu)),
			new Prova("frankoco", "", "cocorrego:30", PARADO, FISICO, p -> AcessoRinha.deixar(p, 50, 100, null), 6, "abaixo da metade, se costura e recupera 25%", f -> f.subiu((f.eu.inteiro() + 3) / 4)),
			new Prova("cabacoco", "", "cocorrego:30", "vulto_na_janela", PARADO, nada(), 6, "o Selo tira 5% por rodada", f -> f.ele.marcas().size() == 1),
			new Prova("sirenoco", "", "esporoco:30", "G020", FISICO, p -> AcessoRinha.soCom(p, switch (AcessoRinha.turno(p) % 3) {
				case 0 -> "G062";
				case 1 -> "ORIG_ARIA";
				default -> "G020";
			}), 9, "Água, Ar e suporte: com as três notas, o outro perde a vez", f -> f.disse(Textos.em(Textos.Lingua.daTela(), "rinha.encantado", "").trim())),
			new Prova("quetzalcoco", "", "taturico:30", MAGICO, "G002", nada(), 4, "na Ventania sem fim, o mágico sai com +10% e o vento desvia metade do golpe de Fogo",
					f -> f.disse("+10%") && f.disse("−50%")),
			new Prova("wukoco", "", "cocorrego:30", FISICO, PARADO, nada(), 5, "o bastão cresce a cada golpe físico", f -> f.eu.bastao() >= 2 && f.disse("+25%")),
			new Prova("karakanto", "", "taturico:30", PARADO, FISICO, nada(), 30, "um golpe físico em quatro volta envenenado", f -> "Envenenamento".equals(f.ele.estado())),
			new Prova("alvorante", "", "cocorrego:30", FISICO, PARADO, p -> AcessoRinha.soCom(p, AcessoRinha.turno(p) % 2 == 0 ? MAGICO : FISICO), 8,
					"com o Sol e a Lua no céu, bate +100%", f -> f.euAntes.eclipse() == 1 && f.disse("+100%")),
			new Prova("kintsugema", "", "taturico:30", PARADO, FISICO, nada(), 8, "cada golpe aguentado vira uma emenda, e cada uma tira 10%", f -> f.eu.emendas() >= 3 && f.disse("−20%")),
			new Prova("cisnevao", "", "cocorrego:30", MAGICO, PARADO, nada(), 4, "o golpe mágico deixa Geada: +25% de dano recebido", f -> f.ele.marcas().size() == 1 && f.disse("+25%")),
			new Prova("corveu", "", "taturico:30", PARADO, FISICO, nada(), 4, "o primeiro golpe acerta na ilusão", f -> f.euAntes.ilusao() && !f.eu.ilusao() && f.eu.vigor() == f.eu.inteiro()),
			new Prova("alectarion", "", "taturico:30", PARADO, "G002", nada(), 6, "do terceiro golpe de Fogo em diante, chega só a metade", f -> f.disse("−50%")),
			new Prova("vesperon", "", "cocorrego:30", PARADO, FISICO, p -> AcessoRinha.deixar(p, 51, 100, null), 6, "abaixo da metade, a asa acorda", f -> f.eu.asa() && f.eu.vigor() * 2 < f.eu.inteiro()));

	private static int vinteAvos(Lado l) {
		return (l.inteiro() + 19) / 20;
	}

	private static int decimo(Lado l) {
		return (l.inteiro() + 9) / 10;
	}
}
