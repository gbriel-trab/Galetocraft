package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaEscada;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Atributo;
import br.galetocraft.desafio.Altura;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Escada do galinheiro (ideia 25) no jogo de verdade: pôr, clicar, subir, vencer, perder, largar no meio, o trio que espera, a fita no
 * mundo e na arena, e os casos ruins. GALETO_ESCADA=subida,fita... roda só algumas partes.
 */
public final class EscadaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_ESCADA", "").split(","));
	private static final BlockPos ONDE = new BlockPos(0, -60, 3);

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		PlumasCena.ouvir();
		parte("subida", this::subida);
		parte("derrota", this::derrota);
		parte("ruins", this::casosRuins);
		parte("casa", this::encostadaNaCasa);
		parte("fita", this::fitaNoMundo);
		parte("telas", this::telas);
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air"); // a próxima cena precisa da mira livre
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		palco.bando("taturico:12", "axococo:11", "espinhoco:10", "vagalo:9");
		palco.fazerNoServidor(p -> Escada.testePor(p, 0, 0));
		palco.fazerNoCliente(mc -> TelaEscada.esquecer());
		palco.conferir(palco.noServidor(p -> porNaMao(p, EscadaBlock.ESCADA, ONDE)), "a escada entra no chão");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(5);
		acao.run();
	}

	/** O jogador clica no chão com o bloco na mão, de frente para o sul. Devolve se ele entrou. */
	public static boolean porNaMao(ServerPlayer p, Block bloco, BlockPos onde) {
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bloco));
		p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(onde), Direction.UP, onde.below(), false));
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return p.level().getBlockState(onde).is(bloco);
	}

	private boolean clicar() {
		if (!palco.tela().equals("nenhuma"))
			livre(palco);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		return palco.esperarAte(30, () -> palco.tela().equals("TelaEscada"));
	}

	private void clicarEmSubir() {
		final double[] onde = palco.noCliente(mc -> {
			final double[] b = ((TelaEscada) mc.screen).testeBotao();
			final double k = mc.getWindow().getGuiScale();
			return new double[] { b[0] * k, b[1] * k };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
	}

	private boolean subir() {
		if (!clicar())
			return false;
		clicarEmSubir();
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		if (abriu)
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		return abriu;
	}

	private Altura altura() {
		return palco.noServidor(Escada::de);
	}

	private List<String> trio() {
		return altura().proximo().stream().map(EquipeTreinador.Guardado::especie).toList();
	}

	private Map<UUID, List<Object>> forcas() {
		return palco.noServidor(p -> {
			final Map<UUID, List<Object>> m = new java.util.HashMap<>();
			for (EquipeTreinador.Guardado g : EquipeTreinador.de(p).todos())
				m.put(g.id(), List.of(g.individuo().nivel(), g.individuo().xp(), Arrays.stream(Atributo.values()).map(a -> g.individuo().tempera(a)).toList()));
			return m;
		});
	}

	private void sairDaCena() {
		palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		livre(palco);
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(5);
	}

	/** Fecha o que se abriu sozinho depois da Rinha, como o nome de guerra que a Torcida gritou. */
	static void livre(Palco palco) {
		for (int i = 0; i < 3; i++) {
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.esperar(3);
		}
	}

	// ---------------------------------------------------------------- vencer, subir e a meta

	private void subida() {
		palco.conferir(clicar(), "clicar abre a tela");
		palco.esperar(25);
		palco.foto("tela_no_chao");
		final List<String> trio = trio();
		palco.conferirIgual(3, trio.stream().distinct().count() == 3 ? 3 : 0, "três espécies diferentes guardam o degrau: " + trio);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(clicar() && trio().equals(trio), "fechar e abrir não muda o trio");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		final var antes = forcas();
		palco.conferir(subir(), "Subir abre a Rinha");
		palco.conferirIgual(trio, palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonArray("equipeAdv").asList().stream()
				.map(x -> x.getAsJsonObject().get("especie").getAsString()).toList()), "o trio é o que a tela mostrou");
		palco.conferirIgual(12, palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("adv").get("nivel").getAsInt()), "no meio do caminho entre a média (11) e o mais forte (12) dos três que lutam");
		palco.conferirIgual("ESCADA", palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().getAsJsonObject("desafio").get("tipo").getAsString()), "a Rinha é da escada");
		LutaDeTeste.suaVez(palco);
		palco.foto("arena");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(3);
		palco.conferirIgual(new Altura(1, 1, List.of()), altura(), "venceu: subiu para o degrau 1, que é recorde");
		palco.conferirIgual(antes, forcas(), "nem XP nem Têmpera para ninguém");
		palco.conferir(palco.noServidor(GerenciadorRinhas::emCena) && PlumasCena.leu(palco, "escada.recorde", 1) == 0, "enquanto ele comemora, o chat espera: " + PlumasCena.LEU);
		sairDaCena();
		palco.conferirIgual(1L, PlumasCena.leu(palco, "escada.recorde", 1), "e depois da comemoração conta o recorde");
		palco.conferirIgual(1, palco.noCliente(mc -> mc.level.getBlockEntity(ONDE) instanceof br.galetocraft.desafio.EscadaMemoria e ? e.recorde() : -1), "a fita aparece na escada");
		palco.conferir(clicar(), "abre de novo");
		palco.esperar(8);
		palco.foto("tela_subindo");
		palco.esperar(25);
		palco.foto("tela_subiu");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// quatro degraus depois: a fita muda de cor e a caderneta marca
		palco.fazerNoServidor(p -> Escada.testePor(p, 4, 4));
		PlumasCena.LEU.clear();
		palco.conferir(subir(), "sobe de novo");
		palco.esperar(10);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.esperar(5);
		palco.conferirIgual(5, altura().degrau(), "chegou ao degrau 5");
		palco.conferir(palco.noServidor(p -> p.getAdvancements().getOrStartProgress(((net.minecraft.server.level.ServerLevel) p.level()).getServer().getAdvancements()
				.get(br.galetocraft.GaletocraftMod.id("caderneta/escada"))).isDone()), "a caderneta marca a meta da escada");
		sairDaCena();
		final List<String> corEDesenho = palco.noCliente(mc -> List.of(Textos.s("escada.fita_nova", Textos.s("escada.fita.verde")),
				Textos.s("escada.prenda", Textos.s("estandarte.desenho.escada"))));
		palco.conferirIgual(corEDesenho, PlumasCena.LEU.stream().filter(corEDesenho::contains).toList(), "depois da cena, o chat conta a cor nova e o desenho de estandarte que veio com ela");
	}

	// ---------------------------------------------------------------- perder, fugir e sair

	private void derrota() {
		palco.fazerNoServidor(p -> Escada.testePor(p, 6, 8));
		palco.conferir(clicar(), "a tela abre");
		final List<String> trio = trio();
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(subir(), "a Rinha abre");
		LutaDeTeste.ateOFim(palco, false);
		palco.esperar(3);
		palco.conferirIgual(new Altura(5, 8, List.of()), altura(), "perdeu: desceu um só, e o recorde fica");
		sairDaCena();
		clicar();
		palco.log("trio de antes " + trio + ", trio novo " + trio());
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		palco.conferir(subir(), "a Rinha abre de novo");
		palco.esperar(20);
		LutaDeTeste.suaVez(palco);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.esperarAte(200, () -> !palco.tela().equals("TelaRinha"));
		palco.conferirIgual(4, altura().degrau(), "largar no meio também desce um");
		sairDaCena();
		palco.fazerNoServidor(p -> Escada.testePor(p, 0, 8));
		palco.conferir(subir(), "do chão também se sobe");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		palco.esperar(3);
		palco.conferirIgual(0, altura().degrau(), "nunca passa do chão para baixo");
		sairDaCena();
		palco.conferir(subir(), "mais uma");
		palco.fazerNoServidor(p -> Escada.testePor(p, 3, 8));
		palco.fazerNoServidor(p -> {
			p.teleportTo(0.5, -60, 60.5);
			GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA);
		});
		palco.esperar(3);
		palco.conferirIgual(2, altura().degrau(), "ir embora no meio da Rinha desce um");
		sairDaCena();
		// o que o mundo interrompe com o jogador ainda aqui (o servidor fechando, por exemplo) não conta
		palco.conferir(subir(), "e outra");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA));
		palco.esperar(3);
		palco.conferirIgual(2, altura().degrau(), "o servidor interrompeu: não desce");
		palco.conferir(PlumasCena.leu(palco, "escada.nao_valeu") == 1, "e o chat diz que não valeu");
		sairDaCena();
		palco.fazerNoServidor(p -> Escada.testeRecordeDe(((net.minecraft.server.level.ServerLevel) p.level()).getServer(), p.getUUID(), "NomeAntigo", 8));
		palco.conferir(clicar(), "abre depois de mudar de nome");
		palco.conferir(palco.noServidor(p -> Escada.recordes(((net.minecraft.server.level.ServerLevel) p.level()).getServer()).get(p.getUUID())
				.equals(new Escada.Recorde(p.getGameProfile().name(), 8))), "quem mudou de nome aparece com o de agora, no mesmo degrau");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.noServidor(p -> {
			final ServerPlayer ze = Compadre.entrar(p, "Zeca", 1.5, 1.5, "taturico:20");
			Escada.testePor(ze, 6, 8);
			return Escada.subir(ze, ONDE);
		}), "outro jogador também sobe");
		palco.esperar(20);
		palco.conferirIgual(5, palco.noServidor(p -> {
			final ServerPlayer ze = Compadre.achar(p, "Zeca");
			Compadre.sair(p, "Zeca");
			return Escada.de(ze).degrau();
		}), "sair do jogo no meio da Rinha desce um");
	}

	// ---------------------------------------------------------------- o que não pode

	private void casosRuins() {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Escada.Subir(new BlockPos(5, -60, 5))));
		palco.esperar(5);
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha), "pacote apontando para onde não há escada não vale");
		palco.comando("tp @p 0.5 -60 -12.5 0 0");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Escada.Subir(ONDE)));
		palco.esperar(5);
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha), "de longe não vale");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, true)));
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Escada.Subir(ONDE)));
		palco.esperar(5);
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha) && PlumasCena.leu(palco, "desafio.sem_bando") > 0, "sem Bando, o jogo diz por quê");
		palco.bando("taturico:20");
		palco.conferir(palco.noServidor(p -> Escada.subir(p, ONDE)), "com um galeto só já dá");
		palco.conferir(!palco.noServidor(p -> Escada.subir(p, ONDE)), "no meio da Rinha não começa outra");
		palco.fazerNoServidor(p -> p.level().destroyBlock(ONDE.above(), false));
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.esperar(5);
		palco.conferirIgual(1, altura().degrau(), "quebraram a escada no meio da Rinha: a vitória vale do mesmo jeito");
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(ONDE).isAir()), "as duas metades se foram");
	}

	/** Encostada na parede de uma casa, com o jogador entre as duas: a roda abre para o lado livre, no chão. */
	private void encostadaNaCasa() {
		palco.comando("fill -6 -60 4 6 -56 10 minecraft:oak_planks hollow");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(5);
		palco.conferir(subir(), "a Rinha abre com a casa atrás da escada");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> !g.selvagem()).allMatch(g -> g.getY() < -58)), "nenhum galeto foi parar no telhado");
		LutaDeTeste.suaVez(palco);
		palco.foto("arena_com_casa");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(5);
		palco.comando("fill -9 -56 -9 9 -56 9 minecraft:oak_planks");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(5);
		PlumasCena.LEU.clear();
		palco.conferir(!palco.noServidor(p -> Escada.subir(p, ONDE)), "debaixo de um telhado não há lugar");
		palco.esperar(3);
		palco.conferir(PlumasCena.leu(palco, "desafio.sem_espaco") > 0, "e o jogo diz por quê");
	}

	// ---------------------------------------------------------------- a fita à vista

	private void fitaNoMundo() {
		palco.comando("tp @p 0.5 -60 1.2 0 22");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int r : new int[] { 3, 7, 10, 17, 24, 27, 31 }) {
			palco.fazerNoServidor(p -> Escada.testePor(p, r, r));
			palco.esperar(6);
			palco.foto("fita_" + r);
		}
		palco.comando("tp @p -2.2 -60 -3 -28 6");
		palco.esperar(4);
		palco.foto("fita_de_longe");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		for (int r : new int[] { 8, 22, 30 }) {
			palco.fazerNoServidor(p -> Escada.testePor(p, r, r));
			palco.conferir(palco.noServidor(p -> Escada.subir(p, ONDE)), "a Rinha abre com recorde " + r);
			palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "a tela da Rinha também");
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
			LutaDeTeste.acelerar(palco, true);
			LutaDeTeste.suaVez(palco);
			palco.foto("estandarte_" + r);
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
			sairDaCena();
		}
	}

	private void telas() {
		palco.fazerNoServidor(p -> {
			final var servidor = ((net.minecraft.server.level.ServerLevel) p.level()).getServer();
			Escada.testePor(p, 11, 14);
			int n = 0;
			for (String nome : List.of("Zeca", "Bia_do_Terreiro9", "Tonho", "MariaBonita", "Chico", "Rosa", "Dudu"))
				Escada.testeRecordeDe(servidor, nome, 17 - 2 * n++);
		});
		final String antes = palco.noCliente(mc -> mc.options.languageCode);
		for (String lingua : List.of("pt_br", "en_us"))
			for (int[] t : new int[][] { { 854, 480 }, { 1920, 1080 } }) {
				palco.lingua(lingua);
				palco.contexto.getInput().resizeWindow(t[0], t[1]);
				palco.esperar(3);
				palco.conferir(clicar(), "abre em " + lingua + " " + t[0]);
				palco.esperar(25);
				palco.foto("tela_" + lingua + "_" + t[0]);
				clicarParaDica();
				palco.foto("dica_" + lingua + "_" + t[0]);
				palco.fazerNoCliente(mc -> mc.setScreen(null));
			}
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.lingua(antes);
	}

	private void clicarParaDica() {
		final double[] onde = palco.noCliente(mc -> {
			final double[] b = ((TelaEscada) mc.screen).testeBotao();
			final double k = mc.getWindow().getGuiScale();
			return new double[] { b[0] * k, b[1] * k };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(3);
	}
}
