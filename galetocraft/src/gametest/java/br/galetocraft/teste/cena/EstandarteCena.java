package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaEstandarte;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Escada;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.Estandarte;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/**
 * O estandarte do terreiro no jogo de verdade: escolher pano, desenho e nome no Galetário, o servidor conferir, guardar e
 * devolver, e a arena mostrar. GALETO_ESTANDARTE=pagina,arena... roda só algumas partes.
 */
public final class EstandarteCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_ESTANDARTE", "").split(","));
	private static final List<String> BANDO = List.of("pirococo", "axococo", "taturico", "cocorak", "mariposoco");
	private static final String DESENHO = "galetocraft_estandarte_desenho", NOME = "galetocraft_estandarte_nome";

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		parte("pagina", this::pagina);
		parte("fitas", this::desenhosDasFitas);
		parte("mentira", this::pacoteMentiroso);
		parte("regra", this::soNomesProntos);
		parte("arena", this::naArena);
		parte("tudo", this::tudoJunto);
		parte("panos", this::todosNaArena);
		por(Estandarte.PADRAO);
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.bando(BANDO.stream().map(id -> id + ":20").toArray(String[]::new));
		palco.fazerNoServidor(p -> {
			p.removeAttached(Descobertas.TIPO);
			EquipeTreinador.de(p).todos().forEach(g -> Descobertas.capturar(p, DadosGaletocraft.get().especie(g.especie()), g.individuo()));
		});
		por(Estandarte.PADRAO);
		acao.run();
	}

	// ------------------------------------------------------------------ a página

	private void abrir() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEstandarte()));
		palco.esperar(8);
	}

	private Estandarte guardado() {
		return palco.noServidor(Estandarte::de);
	}

	private Estandarte naTela() {
		return palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeSeu());
	}

	private void janela(int l, int a) {
		palco.contexto.getInput().resizeWindow(l, a);
		palco.esperar(5);
		mouse(5, 5);
	}

	private void mouse(double x, double y) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(x * e, y * e);
		palco.esperar(2);
	}

	/** Clica de verdade na área número i da página (negativo = contando do fim). */
	private void clicar(int i) {
		final int[] p = palco.noCliente(mc -> {
			final var l = ((TelaEstandarte) mc.screen).testeAreas();
			return l.get(i < 0 ? l.size() + i : i);
		});
		mouse(p[0], p[1]);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(4);
	}

	private void pagina() {
		final String lingua = palco.noCliente(mc -> mc.options.languageCode);
		abrir();
		palco.conferirIgual(Estandarte.PADRAO, naTela(), "quem nunca escolheu vê o de sempre");
		palco.foto("pagina_de_sempre");
		for (int i = 0; i < Estandarte.CORES.size(); i++) {
			clicar(i);
			palco.conferirIgual(Estandarte.CORES.get(i), guardado().cor(), "o clique no pano guarda na hora");
		}
		for (int i = 0; i < Estandarte.DESENHOS.size(); i++) {
			clicar(12 + i);
			palco.conferirIgual(Estandarte.DESENHOS.get(i), guardado().desenho(), "o clique no desenho guarda na hora");
		}
		palco.conferirIgual("pirococo", guardado().especie(), "a silhueta começa pela do primeiro do Bando");
		clicar(4); // azul
		palco.foto("pagina_pirococo");
		clicar(25);
		palco.conferirIgual("cocorak", guardado().especie(), "a seta passa para o próximo que ele já teve, na ordem do Galetário");
		clicar(24);
		clicar(24);
		final String ultimo = DadosGaletocraft.get().adultas().stream().map(e -> e.id()).filter(BANDO::contains).reduce((a, b) -> b).orElseThrow();
		palco.conferirIgual(ultimo, guardado().especie(), "a outra volta, e da ponta passa para o último do Galetário");
		// setas do nome: depois de panos, desenhos e setas do galeto
		clicar(27);
		palco.conferirIgual("#serra", guardado().nome(), "a seta põe um nome pronto");
		palco.conferirIgual(Textos.s("estandarte.nome.serra"), palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeCaixa().getValue()), "e ele aparece na caixa");
		palco.foto("pagina_nome_pronto");
		clicar(28);
		palco.conferirIgual("", guardado().nome(), "o × tira o nome");

		// escrever: clique na caixa, letras e nada de botão de salvar
		final int[] caixa = palco.noCliente(mc -> {
			final var c = ((TelaEstandarte) mc.screen).testeCaixa();
			return new int[] { c.getX() + 20, c.getY() + 4 };
		});
		mouse(caixa[0], caixa[1]);
		palco.contexto.getInput().pressMouse(0);
		palco.contexto.getInput().typeChars("Terreiro da §Hora\"} h");
		palco.esperar(20);
		palco.conferirIgual("Terreiro da Hora\"} h", guardado().nome(), "o nome escrito é guardado sozinho, limpo");
		palco.conferir(palco.tela().equals("TelaEstandarte"), "a letra H, escrevendo, não fecha a página");
		palco.fazerNoCliente(mc -> ((TelaEstandarte) mc.screen).testeCaixa().setValue("Sítio da Mainha"));
		palco.fazerNoCliente(mc -> mc.setScreen(null)); // fechou antes da hora de guardar
		palco.esperar(5);
		palco.conferirIgual("Sítio da Mainha", guardado().nome(), "fechar a página guarda o que faltava");
		abrir();
		palco.conferirIgual(guardado(), naTela(), "reabrir mostra o que foi guardado");
		palco.contexto.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		palco.comando("kill @p");
		palco.esperar(25);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(25);
		palco.conferirIgual("Sítio da Mainha", guardado().nome(), "a morte não apaga");

		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			Escada.testePor(p, 0, 20);
		});
		por(new Estandarte("cyan", "mandacaru", "", "#madrugada"));
		for (String l : new String[] { "pt_br", "en_us" }) {
			palco.lingua(l);
			for (int[] j : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
				janela(j[0], j[1]);
				abrir();
				mouse(5, 5);
				palco.foto("pagina_" + l.substring(0, 2) + "_" + j[0]);
			}
		}
		palco.lingua(lingua);
		janela(854, 480);
		palco.fazerNoServidor(p -> {
			p.removeAttached(Plumas.TIPO);
			Escada.testePor(p, 0, 0);
		});
	}

	/** A última fileira: um desenho por fita da escada, na sombra até ele chegar lá. */
	private void desenhosDasFitas() {
		final int ultimaDaFileira = 18, abaixo = 27; // o primeiro desenho da segunda fileira, e a distância entre elas
		abrir();
		palco.conferirIgual(12 + 12 + 2, palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeAreas().size()), "sem fita nenhum deles se clica");
		final int[] p = palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeAreas().get(ultimaDaFileira));
		mouse(p[0] + 2 * 27, p[1] + abaixo);
		palco.foto("fitas_nenhuma");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(5);
		palco.conferirIgual(Estandarte.PADRAO, guardado(), "clicar na sombra não muda nada");

		palco.fazerNoServidor(j -> Escada.testePor(j, 3, 12));
		abrir();
		palco.conferirIgual(12, palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeRecorde()), "vale o recorde, e não o degrau de hoje");
		clicar(24);
		palco.conferirIgual("escada", guardado().desenho(), "com a fita verde, a escada");
		clicar(25);
		palco.conferirIgual("ferradura", guardado().desenho(), "com a azul, a ferradura");
		palco.foto("fitas_duas");
		final Estandarte antes = guardado();
		mandar(antes.comDesenho("viola", ""));
		palco.conferirIgual(antes, guardado(), "a viola é do degrau 15");

		palco.fazerNoServidor(j -> Escada.testePor(j, 30, 30));
		abrir();
		for (int i = 0; i < Estandarte.PRENDAS.size(); i++) {
			clicar(24 + i);
			palco.conferirIgual(Estandarte.PRENDAS.get(i), guardado().desenho(), "no degrau 30, todos");
		}
		mouse(5, 5);
		palco.foto("fitas_todas");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		por(guardado().comCor("purple"));
		lutar(4);
		palco.conferirIgual("coroa", desenhoNaArena(), "a coroa vai para a arena");
		palco.foto("arena_coroa");
		acabar();
		palco.fazerNoServidor(j -> Escada.testePor(j, 0, 0));
	}

	/** O cliente pode mandar o que quiser: o que não existe ou não é dele não muda nada. */
	private void pacoteMentiroso() {
		final Estandarte bom = new Estandarte("blue", "sol", "", "#lua");
		mandar(bom);
		palco.conferirIgual(bom, guardado(), "um pedido certo vale");
		for (Estandarte ruim : List.of(bom.comCor("red"), bom.comCor("pink"), bom.comDesenho("sanfona", ""), bom.comDesenho("coroa", ""), bom.comDesenho(Estandarte.GALETO, "quetzalcoco"),
				bom.comDesenho(Estandarte.GALETO, ""), bom.comNome("#nao_existe"))) {
			mandar(ruim);
			palco.conferirIgual(bom, guardado(), "recusado: " + ruim);
		}
		mandar(bom.comNome("um nome comprido demais para caber na tábua"));
		palco.conferirIgual("um nome comprido dem", guardado().nome(), "nome comprido é cortado");
	}

	private void mandar(Estandarte e) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Estandarte.Escolher(e)));
		palco.esperar(4);
	}

	private void regra(boolean ligada) {
		palco.servidor.runOnServer(s -> s.overworld().getGameRules().set(ModRegras.SO_NOMES_PRONTOS, ligada, s));
	}

	private void soNomesProntos() {
		mandar(Estandarte.PADRAO.comNome("Nome Escrito"));
		regra(true);
		mandar(guardado().comNome("Outro Nome"));
		palco.conferirIgual("Nome Escrito", guardado().nome(), "com a regra, nome escrito não entra");
		mandar(guardado().comCor("lime"));
		palco.conferirIgual("lime", guardado().cor(), "mas o pano continua mudando, com o nome de antes guardado");
		mandar(guardado().comCor(Estandarte.PADRAO.cor()));
		lutar(4);
		palco.conferirIgual(null, nomeNaArena(), "e o escrito antes dela não aparece na arena");
		acabar();
		abrir();
		palco.conferir(!palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeCaixa().canConsumeInput()), "a caixa não deixa escrever");
		palco.foto("pagina_nome_escondido");
		clicar(Estandarte.CORES.indexOf("brown"));
		palco.conferirIgual("brown", guardado().cor(), "com o nome antigo guardado, trocar o pano ainda vale");
		palco.conferirIgual("Nome Escrito", guardado().nome(), "e o nome antigo continua lá, para quando a regra sair");
		clicar(25); // sem setas de galeto: panos (12), desenhos (12) e as duas setas do nome
		palco.conferirIgual("#serra", guardado().nome(), "os prontos continuam valendo");
		palco.foto("pagina_so_prontos");
		regra(false);
	}

	// ------------------------------------------------------------------ a arena

	private void por(Estandarte e) {
		palco.fazerNoServidor(p -> Estandarte.testePor(p, e));
		palco.esperar(3);
	}

	private void lutar(double longe) {
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("summon galetocraft:esporoco 0.5 -60 " + (longe + 0.5) + " {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.conferir(LutaDeTeste.lancar(palco), "a Rinha abriu");
		palco.esperar(150); // o rastro do arremesso brilha bem na frente do estandarte
	}

	private void acabar() {
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
		palco.semNinguem();
		palco.esperar(5);
	}

	/** O modelo do desenho que está na arena, ou nulo se não há um só. */
	private String desenhoNaArena() {
		return palco.noServidor(p -> {
			final var l = p.level().getEntitiesOfClass(Display.ItemDisplay.class, p.getBoundingBox().inflate(40), e -> e.getTags().contains(DESENHO));
			return l.size() != 1 ? null : l.get(0).getSlot(0).get().get(DataComponents.CUSTOM_MODEL_DATA).strings().get(0);
		});
	}

	/** O nome escrito na arena, na língua do jogador, ou nulo se não há um só. */
	private String nomeNaArena() {
		return palco.noCliente(mc -> {
			String texto = null;
			for (var e : mc.level.entitiesForRendering())
				if (e instanceof Display.TextDisplay t && t.textRenderState() != null && !t.textRenderState().text().getString().isEmpty())
					texto = texto == null ? t.textRenderState().text().getString() : "mais de um";
			return texto;
		});
	}

	private void naArena() {
		lutar(4);
		palco.conferirIgual("losango", desenhoNaArena(), "quem nunca escolheu tem o losango");
		palco.conferirIgual(null, nomeNaArena(), "sem nome não há tábua");
		palco.foto("arena_de_sempre");
		acabar();
		palco.conferirIgual(null, desenhoNaArena(), "o desenho vai embora com a arena");

		por(new Estandarte("light_blue", Estandarte.GALETO, "pirococo", "#serra"));
		lutar(4);
		palco.conferirIgual("galeto_pirococo", desenhoNaArena(), "a silhueta escolhida");
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("estandarte.nome.serra")), nomeNaArena(), "o nome pronto, na língua de quem olha");
		palco.foto("arena_pirococo");
		palco.comando("time set midnight");
		palco.esperar(15);
		palco.foto("arena_noite");
		palco.comando("time set noon");
		acabar();

		por(new Estandarte("purple", "sol", "", "\"},{Aspas\\ e chaves"));
		palco.fazerNoServidor(p -> {
			final var eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(eq.equipe().get(1)), List.of(), true, true));
		});
		lutar(7);
		palco.conferirIgual("\"},{Aspas\\ e chaves", nomeNaArena(), "o que o jogador escreveu é só texto");
		palco.foto("arena_longe");
		acabar();
	}

	/** Sete plumas, fita dourada, nome comprido, o Bando assistindo e o adversário de pé na roda, nas duas janelas. */
	private void tudoJunto() {
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			Escada.testePor(p, 0, 20);
		});
		por(new Estandarte("yellow", "mandacaru", "", "Rancho da Mangabeira"));
		lutar(5);
		palco.foto("tudo_mato");
		janela(1920, 1080);
		palco.foto("tudo_mato_1080");
		janela(854, 480);
		acabar();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("execute as @p at @p run galetos mestre mare");
		palco.comando("tp @p 0.5 -60 3.5 0 5");
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Maré", "Maré", List.of(Palco.galeto("taturico:20", p.getRandom())))
				.com(FogueiraCena.mestre(p)), null)), "a Rinha contra a Mestra começa");
		palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		palco.esperar(70);
		palco.foto("tudo_mestra");
		janela(1920, 1080);
		palco.foto("tudo_mestra_1080");
		janela(854, 480);
		acabar();
		palco.fazerNoServidor(p -> {
			p.removeAttached(Plumas.TIPO);
			Escada.testePor(p, 0, 0);
		});
	}

	/** Cada pano e cada desenho na arena de verdade, doze Rinhas. */
	private void todosNaArena() {
		for (int i = 0; i < Estandarte.CORES.size(); i++) {
			final String desenho = Estandarte.DESENHOS.get(i), cor = Estandarte.CORES.get(i);
			por(new Estandarte(cor, desenho, desenho.equals(Estandarte.GALETO) ? "cocorak" : "", "#" + Estandarte.NOMES.get(i)));
			lutar(4);
			palco.conferir(desenhoNaArena() != null && desenhoNaArena().startsWith(desenho), cor + " com " + desenho);
			palco.foto("pano_" + cor + "_" + desenho);
			acabar();
		}
	}
}
