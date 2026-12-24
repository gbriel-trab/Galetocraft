package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaConvite;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Estreia no terreiro do começo ao fim: escolher o inicial traz os três, o convite, as três lições, a Pena que pega com
 * certeza; dispensar, perder, fugir, sair no meio, chegar na caverna, na água e de noite.
 */
public final class EstreiaCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		apagarBoasVindas();
		caminhoInteiro();
		dispensada();
		perdida();
		noMeio();
		ocupado();
		semLugar();
		quemJaJogava();
	}

	private static void apagarBoasVindas() {
		net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("galetocraft_boas_vindas.txt").toFile().delete();
	}

	/** Escolhe o inicial como a tela faz. */
	private void escolher(String inicial) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, false)));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new EscolhaInicial.Escolher(inicial)));
		palco.esperar(3);
		palco.conferir(pendente(), "escolheu " + inicial + ": a estreia está por fazer");
	}

	private boolean pendente() {
		return palco.noServidor(Estreia::pendente);
	}

	private List<UUID> tres() {
		return palco.noServidor(p -> Estreia.doJogador(p).stream().map(GaloEntity::getUUID).toList());
	}

	private boolean convite(int limite) {
		return palco.esperarAte(limite, () -> palco.tela().equals("TelaConvite"));
	}

	private void clicarNoConvite(int botao) {
		clicar(palco.noCliente(mc -> ((TelaConvite) mc.screen).centro(botao)));
	}

	/** Clique de verdade neste ponto da tela. */
	private void clicar(double[] onde) {
		final double k = palco.noCliente(mc -> mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth());
		palco.contexto.getInput().setCursorPos(onde[0] * k, onde[1] * k);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
	}

	private String licao() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.licao() : "fechada");
	}

	private boolean esperarLicao(String qual) {
		return palco.esperarAte(400, () -> licao().equals(qual));
	}

	private void menu(String qual) {
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu(qual));
		palco.esperar(3);
	}

	/** Fora da tela por alguns segundos de relógio (a faixa da abertura conta tempo de verdade). */
	private void relogio(long ms) {
		final long fim = System.currentTimeMillis() + ms;
		while (System.currentTimeMillis() < fim)
			palco.esperar(1);
	}

	private void foraTodos(List<UUID> ids, String quando) {
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> ids.stream().allMatch(i -> RinhaNoPalco.achar(p, i) == null))), quando + ": os três sumiram do mundo");
		palco.conferir(tres().isEmpty(), quando + ": ninguém mais da estreia");
	}

	private void caminhoInteiro() {
		palco.fazerNoServidor(p -> p.setAttached(br.galetocraft.rinha.Torcida.TIPO, 0));
		escolher("cocorrego");
		palco.conferir(palco.esperarAte(200, () -> tres().size() == 3), "em poucos segundos os três estão no mundo");
		final List<UUID> ids = tres();
		palco.conferir(palco.noServidor(p -> Estreia.doJogador(p).stream().allMatch(g -> g.papel() == Papel.ESTREIA && g.isInvulnerable() && !g.shouldBeSaved())), "são da estreia, ninguém os machuca e não são salvos no mundo");
		palco.esperar(25);
		palco.foto("1_vindo");
		palco.conferir(convite(320), "o convite abre");
		final double[] longe = palco.noServidor(p -> Estreia.doJogador(p).stream().mapToDouble(g -> g.distanceTo(p)).toArray());
		palco.conferir(longe[0] < 9.5 && longe[1] < 13 && longe[2] < 13, "eles estão por perto: " + java.util.Arrays.toString(longe));
		palco.esperar(4);
		palco.foto("2_convite");
		final int[] antes = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(4);
		palco.foto("2_convite_grande");
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);

		// Esc é responder depois; a tecla de lançar em qualquer um dos três traz a Rinha
		palco.contexto.getInput().pressKey(256);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha o convite");
		palco.foto("2_depois");
		penaFora(ids);
		RinhaNoPalco.mirar(palco, ids.get(1), 5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(30, () -> palco.tela().equals("TelaRinha")), "a tecla de lançar num deles aceita o desafio");
		final JsonObject e = palco.noCliente(mc -> ((TelaRinha) mc.screen).estado());
		palco.conferir(e.has("estreia"), "é a Rinha da estreia, contra " + e.getAsJsonObject("adv").get("nome").getAsString());
		palco.conferir(e.getAsJsonObject("adv").get("hp").getAsInt() < e.getAsJsonObject("adv").get("hpMax").getAsInt(), "ele chega um pouco cansado");

		duasLinhas();

		// golpe
		palco.conferir(esperarLicao("GOLPE"), "primeira lição: o golpe");
		palco.conferir(palco.noServidor(p -> ids.subList(1, 3).stream().allMatch(i -> RinhaNoPalco.achar(p, i) != null && RinhaNoPalco.achar(p, i).isNoAi())), "os outros dois assistem da beira");
		palco.esperar(3);
		balaoLivre("golpe");
		palco.foto("3_golpe");
		menu("golpes");
		balaoLivre("menu dos golpes");
		palco.foto("3_golpe_menu");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(4);
		palco.foto("3_golpe_menu_grande");
		menu("principal");
		palco.foto("3_golpe_grande");
		palco.contexto.getInput().resizeWindow(antes[0], antes[1]);
		palco.esperar(3);
		RinhaNoPalco.agir(palco);
		palco.conferir(!licao().equals("GOLPE"), "usou o golpe: a lição sai");

		// torcida
		palco.conferir(esperarLicao("TORCIDA"), "segunda lição: a Torcida, no primeiro ponto dela");
		palco.esperar(3);
		palco.foto("4_torcida");
		RinhaNoPalco.vez(palco);
		palco.conferir(licao().equals("TORCIDA") || licao().equals("PENA"), "a lição da Torcida fica até o jogador agir");
		balaoLivre("Torcida");
		palco.foto("4_torcida_vez");

		// Pena
		final double vigor = palco.noCliente(mc -> {
			final JsonObject a = ((TelaRinha) mc.screen).estado().getAsJsonObject("adv");
			return a.get("hp").getAsDouble() / a.get("hpMax").getAsDouble();
		});
		if (vigor > 0.5) {
			palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
			// uma jogada que não o derruba atualiza a tela
			LutaDeTeste.jogar(palco, false);
			palco.esperar(3);
			RinhaNoPalco.vez(palco);
		}
		palco.conferir(palco.esperarAte(400, () -> licao().equals("PENA")), "terceira lição: a Pena, com ele cansado");
		palco.esperar(3);
		balaoLivre("Pena");
		palco.foto("5_pena");
		menu("itens");
		balaoLivre("Pena no menu");
		palco.foto("5_pena_menu");
		// na outra língua, o botão e a frase têm outro tamanho
		final String lingua = palco.lingua(palco.noCliente(mc -> mc.options.languageCode).equals("en_us") ? "pt_br" : "en_us");
		palco.esperar(3);
		balaoLivre("Pena no menu, na outra língua");
		palco.foto("5_pena_menu_outra_lingua");
		palco.lingua(lingua);
		palco.fazerNoServidor(p -> p.setAttached(PenaDoJogador.TIPO, 0L));
		PenaNoPalco.sorte(palco, false); // cansado, o da estreia vem até sem sorte
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(p -> EquipeTreinador.de(p).total() == 2)), "a Pena pegou na primeira");
		PenaNoPalco.sorte(palco, null);
		palco.conferir(palco.esperarAte(600, () -> !palco.tela().equals("TelaRinha")), "a Rinha acabou");
		palco.esperar(30);
		palco.foto("6_depois");
		palco.conferir(!pendente(), "a estreia está feita");
		foraTodos(ids, "depois da captura");
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		palco.esperar(120);
		palco.conferir(tres().isEmpty(), "e não voltam");
	}

	/** O balão da lição não tapa o adversário, que agora fica do lado dos botões, nem o "Já sei jogar". */
	private void balaoLivre(String qual) {
		final double[] b = palco.noCliente(mc -> AcessoTelas.balao((TelaRinha) mc.screen)), dele = LadoCena.vultos(palco)[1],
				jaSei = palco.noCliente(mc -> AcessoTelas.jaSei((TelaRinha) mc.screen));
		longe(b, dele, "o balão não tapa o adversário (" + qual + ")");
		longe(b, jaSei, "nem o botão de quem já sabe (" + qual + ")");
	}

	private void longe(double[] b, double[] outro, String oQue) {
		palco.conferir(b != null && (b[2] < outro[0] || b[0] > outro[2] || b[3] < outro[1] || b[1] > outro[3]),
				oQue + ": " + Arrays.toString(b) + " e " + Arrays.toString(Arrays.stream(outro).map(Math::rint).toArray()));
	}

	/** Todo texto de lição cabe em duas linhas, nas duas línguas. */
	private void duasLinhas() {
		for (String lingua : new String[] { "pt_br", "en_us" })
			palco.conferirIgual("[]", palco.noCliente(mc -> {
				try (var le = mc.getResourceManager().openAsReader(br.galetocraft.GaletocraftMod.id("lang/" + lingua + ".json"))) {
					return com.google.gson.JsonParser.parseReader(le).getAsJsonObject().entrySet().stream()
							.filter(e -> e.getKey().startsWith("galetocraft.estreia.licao.") && TelaRinha.linhasDaLicao(e.getValue().getAsString()) > 2)
							.map(e -> e.getValue().getAsString()).toList().toString();
				} catch (java.io.IOException e) {
					return e.toString();
				}
			}), "lições com mais de duas linhas em " + lingua);
	}

	/** Usar a Pena num deles fora da Rinha não o captura. */
	private void penaFora(List<UUID> ids) {
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItens.PENA_CAPTURA)));
		for (UUID id : ids)
			palco.conferir(!PenaNoPalco.usar(palco, id, true), "fora da Rinha, a Pena nem tenta");
		palco.conferir(palco.noServidor(p -> ids.stream().allMatch(i -> RinhaNoPalco.achar(p, i) != null) && EquipeTreinador.de(p).total() == 1), "e os três continuam ali");
	}

	private void dispensada() {
		palco.limpar();
		palco.comando("time set midnight");
		apagarBoasVindas();
		escolher("pirococo");
		palco.conferir(convite(500), "de noite o convite também abre");
		palco.esperar(3);
		palco.foto("7_noite");
		final List<UUID> ids = tres();
		clicarNoConvite(1);
		palco.conferirIgual("nenhuma", palco.tela(), "'Já sei jogar' fecha o convite");
		palco.conferir(!pendente(), "dispensada para sempre");
		palco.esperar(15);
		palco.foto("7_dispensados");
		foraTodos(ids, "dispensados");
		entrarDeNovo();
		palco.esperar(260);
		palco.conferir(tres().isEmpty(), "na próxima entrada não voltam");
		palco.comando("time set noon");
	}

	/** O que o servidor vive quando o jogador sai e volta. */
	private void entrarDeNovo() {
		palco.fazerNoServidor(p -> {
			ServerPlayerEvents.LEAVE.invoker().onLeave(p);
			ServerPlayConnectionEvents.JOIN.invoker().onPlayReady(p.connection, ServerPlayNetworking.getSender(p), p.level().getServer());
		});
		palco.esperar(3);
	}

	private void perdida() {
		palco.limpar();
		escolher("cocorak");
		palco.conferir(convite(500), "convite");
		clicarNoConvite(0);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "'Aceitar' abre a Rinha");
		final List<UUID> ids = tres();
		palco.conferir(esperarLicao("GOLPE"), "lição do golpe");
		palco.conferir(pendente(), "a estreia ainda vale antes de perder");
		palco.conferir(!palco.noServidor(br.galetocraft.mestre.Mestres::pronto), "e com ela por fazer nenhum Mestre vem acampar");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).acelerarSempre(true));
		LutaDeTeste.ateOFim(palco, false);
		palco.esperar(40);
		palco.foto("8_perdeu");
		palco.conferir(palco.noServidor(p -> ids.stream().map(i -> RinhaNoPalco.achar(p, i)).noneMatch(g -> g != null && g.papel() == Papel.RIVAL)), "perdeu: nenhum virou rival");
		foraTodos(ids, "depois da derrota");
		palco.conferir(!pendente(), "perder também conta como feita");
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));

		// "Já sei jogar" dentro da Rinha: só as dicas somem
		palco.limpar();
		escolher("cocorak");
		palco.conferir(convite(500), "convite de novo, para quem já sabe jogar");
		clicarNoConvite(0);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")) && esperarLicao("GOLPE"), "a Rinha abre com a lição do golpe");
		clicar(palco.noCliente(mc -> ((TelaRinha) mc.screen).botaoJaSei()));
		palco.conferir(palco.noCliente(mc -> ((TelaRinha) mc.screen).botaoJaSei() == null && ((TelaRinha) mc.screen).licao().isEmpty()), "'Já sei jogar' dentro da Rinha apaga as lições");
		palco.conferir(!pendente(), "e a estreia não volta mais");
		palco.foto("8_sem_licoes");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
	}

	/** Fugir ou sair no meio não gasta a estreia. */
	private void noMeio() {
		palco.limpar();
		escolher("esporoco");
		palco.conferir(convite(500), "convite");
		clicarNoConvite(0);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "Rinha");
		final List<UUID> ids = tres();
		RinhaNoPalco.vez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> !palco.tela().equals("TelaRinha"));
		foraTodos(ids, "fugiu");
		palco.conferir(pendente(), "fugir deixa a estreia para a próxima entrada");
		palco.conferir(palco.noServidor(p -> !Estreia.porPerto(p)), "e até lá ela não segura os Mestres nem o mascate");
		palco.esperar(100);
		palco.conferir(tres().isEmpty(), "nesta entrada eles não insistem");
		entrarDeNovo();
		palco.conferir(palco.esperarAte(400, () -> tres().size() == 3), "na próxima entrada os três voltam");
		final List<UUID> outros = tres();
		palco.fazerNoServidor(p -> ServerPlayerEvents.LEAVE.invoker().onLeave(p));
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> outros.stream().allMatch(i -> RinhaNoPalco.achar(p, i) == null)), "sair com eles à espera os tira do mundo na hora");
		palco.conferir(pendente(), "e ela continua valendo");
		// o jogador anda: eles vão atrás; se vai muito longe, começam de novo por lá
		entrarDeNovo();
		palco.conferir(convite(600), "convite outra vez");
		palco.contexto.getInput().pressKey(256);
		palco.comando("tp @p 18.5 -60 0.5 0 0");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> Estreia.doJogador(p).size() == 3 && Estreia.doJogador(p).get(0).distanceTo(p) < 9.5)), "andou: eles foram atrás");
		// fechar é responder depois: o convite não toma a tela de novo sozinho; chamar um deles traz de volta
		palco.conferir(!palco.esperarAte(300, () -> palco.tela().equals("TelaConvite")), "fechou e andou: o convite não se abre sozinho outra vez");
		palco.foto("9_responder_depois");
		palco.fazerNoServidor(p -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker()
				.interact(p, p.level(), InteractionHand.MAIN_HAND, Estreia.doJogador(p).get(0), null));
		palco.conferir(convite(40), "tocar num deles traz o convite de volta");
		palco.contexto.getInput().pressKey(256);
		palco.comando("tp @p 80.5 -60 0.5 0 0");
		palco.conferir(palco.esperarAte(700, () -> palco.noServidor(p -> Estreia.doJogador(p).size() == 3 && Estreia.doJogador(p).get(0).distanceTo(p) < 9.5)), "foi longe: eles aparecem por lá");
		palco.conferir(!palco.esperarAte(200, () -> palco.tela().equals("TelaConvite")), "e nem assim o convite volta a tomar a tela sozinho");
		// quem deixa para depois não fica sem Mestre nem mascate o dia inteiro: cinco minutos, e os três vão embora até a próxima entrada
		palco.conferir(palco.noServidor(Estreia::porPerto), "enquanto esperam, eles seguram os Mestres e o mascate");
		final List<UUID> cansados = tres();
		palco.fazerNoServidor(p -> Estreia.testeEsperou(p, 6000));
		foraTodos(cansados, "cansaram de esperar");
		palco.conferir(pendente() && palco.noServidor(p -> !Estreia.porPerto(p)), "a estreia continua por fazer, e não segura mais ninguém");
		entrarDeNovo();
		palco.conferir(convite(600), "e na próxima entrada eles convidam de novo");
		// morrer com o convite aberto
		palco.fazerNoServidor(p -> p.kill((net.minecraft.server.level.ServerLevel) p.level()));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(20);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(pendente(), "morrer não gasta a estreia");
		palco.conferir(convite(900), "e o convite volta depois de renascer");
		clicarNoConvite(1);
	}

	/** Quem escolheu e não parou quieto não perde a estreia: o convite espera a hora dele, e volta se os três o perderem de vista antes. */
	private void ocupado() {
		palco.limpar();
		palco.comando("tp @p 0.5 -60 0.5 0 -90");
		escolher("cocorvolt");
		palco.contexto.getInput().holdKey((Options o) -> o.keyAttack); // de botão apertado, socando o ar
		palco.conferir(palco.esperarAte(400, () -> tres().size() == 3), "ocupado: os três chegam");
		palco.esperar(230);
		palco.conferirIgual("nenhuma", palco.tela(), "e o convite espera a hora dele");
		final List<UUID> deAntes = tres();
		palco.comando("tp @p 60.5 -60 0.5 0 -90");
		palco.conferir(palco.esperarAte(400, () -> tres().size() == 3 && !tres().equals(deAntes)), "ele foi longe demais: os três o acham de novo");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyAttack);
		palco.conferir(convite(500), "ele para, e só então o convite se abre");
		clicarNoConvite(1);
	}

	/** Caverna apertada, sala fechada demais e água em volta. */
	private void semLugar() {
		palco.limpar();
		palco.esperar(200);
		// debaixo da terra, um salão de caverna
		palco.comando("fill 90 -60 -10 110 -50 12 stone");
		palco.comando("fill 95 -60 -5 105 -57 8 air");
		palco.comando("setblock 100 -60 -4 torch");
		palco.comando("tp @p 100.5 -60 -2.5 0 5");
		palco.esperar(10);
		escolher("cocorion");
		palco.conferir(convite(600), "na caverna os três também chegam");
		palco.esperar(3);
		palco.foto("9_caverna");
		palco.conferir(palco.noServidor(p -> Estreia.doJogador(p).stream().allMatch(g -> g.level().noCollision(g))), "ninguém ficou preso na pedra");
		clicarNoConvite(0);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaRinha")), "e a Rinha abre lá embaixo");
		RinhaNoPalco.vez(palco);
		relogio(1500);
		palco.foto("9_caverna_rinha");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).acelerarSempre(true));
		PlumasCena.ouvir();
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(!pendente(), "vencer conta como feita");
		final String eAgora = palco.noCliente(mc -> Textos.s("agora.depois_da_estreia", Component.keybind("key.galetocraft.galetario")));
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena) && !PlumasCena.LEU.contains(eAgora), "na cena do fim, hora da última Pena, a conversa ainda não diz: " + eAgora);
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena acaba");
		palco.esperar(3);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "agora.depois_da_estreia", Component.keybind("key.galetocraft.galetario")), "e diz depois dela");

		// sem espaço nenhum: espera até haver
		palco.comando("fill 90 -60 -10 110 -50 12 stone");
		palco.comando("fill 100 -60 0 100 -58 0 air");
		palco.comando("tp @p 100.5 -60 0.5 0 0");
		palco.esperar(5);
		escolher("cocorvolt");
		palco.esperar(200);
		palco.conferir(tres().isEmpty() && pendente(), "sem lugar, ninguém nasce e a estreia espera");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.conferir(convite(600), "ao sair, os três chegam");
		clicarNoConvite(1);
		palco.esperar(100);

		// uma ilhota de 7 blocos no meio da água (de perto, que longe dali o Minecraft não põe a água)
		palco.comando("tp @p 100.5 -60 20.5 0 5");
		palco.carregar(85, -15, 115, 15);
		palco.comando("fill 90 -64 -10 110 -50 12 air");
		palco.comando("fill 85 -61 -15 115 -61 15 water");
		palco.comando("fill 85 -62 -15 115 -62 15 stone");
		palco.comando("fill 98 -61 -3 102 -61 7 grass_block");
		palco.conferir(palco.noServidor(p -> p.level().getFluidState(new net.minecraft.core.BlockPos(90, -61, 0)).is(net.minecraft.tags.FluidTags.WATER)), "há água em volta da ilhota");
		palco.comando("tp @p 100.5 -60 -1.5 0 5");
		palco.esperar(10);
		escolher("pirococo");
		palco.conferir(convite(600), "numa ilhota os três também chegam");
		palco.esperar(3);
		palco.foto("9_ilhota");
		palco.conferir(palco.noServidor(p -> !Estreia.doJogador(p).get(0).isInWater()), "o atrevido está no seco");
		palco.conferir(palco.noServidor(p -> Estreia.doJogador(p).stream().allMatch(g -> g.distanceTo(Estreia.doJogador(p).get(0)) < 6)), "e os outros dois, juntinho dele");
		clicarNoConvite(1);
		palco.comando("fill 85 -61 -15 115 -61 15 grass_block");
	}

	/** Quem já tinha galeto antes desta versão não recebe a estreia. */
	private void quemJaJogava() {
		palco.limpar();
		palco.bando("cocorrego:20");
		entrarDeNovo();
		palco.esperar(260);
		palco.conferir(!pendente() && tres().isEmpty(), "quem já jogava não recebe a estreia");
	}
}
