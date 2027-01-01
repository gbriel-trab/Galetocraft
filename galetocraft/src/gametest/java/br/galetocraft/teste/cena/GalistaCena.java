package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.GalistaEntity.Momento;
import br.galetocraft.galista.Galistas;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Galista de passagem (ideia 21) no jogo de verdade: as quatro aparências, quando ele vem e quando não vem, a chegada a pé até
 * quem está parado e até quem viaja, o desafio, a recusa, a Rinha ganha (com a pista no Galetário), perdida e largada no meio, quem vem de um
 * povo do mundo, e o mundo limpo no fim de tudo.
 * GALETO_GALISTA=aparencias,chegada... roda só algumas partes.
 */
public final class GalistaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_GALISTA", "").split(","));

	private Palco palco;
	/** O galista da vez (só se mexe nele no servidor). */
	private GalistaEntity ele;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		parte("aparencias", this::aparencias);
		parte("quando", this::quandoNaoVem);
		parte("chegada", this::chegadaERecusa);
		parte("longe", this::deLonge);
		parte("viagem", this::deViagem);
		parte("vitoria", this::vitoriaComPista);
		parte("livro", this::livroCompleto);
		parte("derrota", this::derrota);
		parte("fuga", this::fuga);
		parte("saidas", this::saidasNoMeio);
		parte("casa", this::casaFechada);
		parte("cansou", this::semResposta);
		parte("mundo", this::doMundo);
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.acordar(48); // é de até onde ele vem
		palco.comando("time set 2000");
		palco.bando("taturico:12", "axococo:11", "espinhoco:10");
		ele = null;
		palco.esperar(40); // quem acabou de saltar para outro lugar não recebe visita
		acao.run();
	}

	// ---------------------------------------------------------------- aparência

	private void aparencias() {
		interfaceLigada(false);
		campoDeVisao(40);
		palco.comando("tp @p 0.5 -60 0.5 0 9");
		for (Aparencia a : Aparencia.values())
			retrato(a);
		// os quatro juntos, de frente, de lado e de costas
		for (int giro : new int[] { 0, 90, 180 }) {
			palco.fazerNoServidor(p -> {
				for (Aparencia a : Aparencia.values())
					boneco(p, a, new Vec3(0.5 + (1.5 - a.ordinal()) * 1.35, -60, 5.6), 180 + giro);
			});
			palco.esperar(8);
			palco.foto("todos_" + (giro == 0 ? "frente" : giro == 90 ? "lado" : "costas"));
			tirarTodos();
		}
		campoDeVisao(70);
		interfaceLigada(true);
	}

	private void retrato(Aparencia a) {
		for (int giro : new int[] { 25, 90, 180 }) {
			palco.fazerNoServidor(p -> boneco(p, a, new Vec3(0.5, -60, 4), 180 + giro));
			palco.esperar(6);
			palco.foto("corpo_" + a.id() + "_" + (giro == 25 ? "frente" : giro == 90 ? "lado" : "costas"));
			tirarTodos();
		}
	}

	/** Um galista parado como estátua, só para a foto. */
	static void boneco(ServerPlayer p, Aparencia a, Vec3 onde, float giro) {
		final GalistaEntity g = Galistas.TIPO.create(p.level(), EntitySpawnReason.COMMAND);
		g.definir(new DadosGalista.Pessoa("Foto", a), List.of());
		g.setNoAi(true);
		g.snapTo(onde.x, onde.y, onde.z, giro, 0);
		g.setYBodyRot(giro);
		g.setYHeadRot(giro);
		p.level().addFreshEntity(g);
	}

	// ---------------------------------------------------------------- quando ele vem

	private void quandoNaoVem() {
		conferirQueNaoVem("com spawn_mobs desligado");
		palco.comando("gamerule spawn_mobs true");
		conferirQueVem("de manhã, a céu aberto e com dois galetos");
		palco.comando("time set 14000");
		conferirQueNaoVem("de noite");
		palco.comando("time set 10500");
		conferirQueNaoVem("no fim da tarde");
		palco.comando("time set 2000");
		palco.bando("taturico:12");
		conferirQueNaoVem("para quem só tem um galeto");
		palco.bando("taturico:12", "axococo:11");
		palco.comando("gamemode spectator @p");
		conferirQueNaoVem("para espectador");
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> p.getAbilities().flying = true);
		conferirQueNaoVem("para quem voa");
		palco.fazerNoServidor(p -> p.getAbilities().flying = false);
		palco.comando("gamemode survival @p");
		palco.conferir(palco.noServidor(p -> {
			p.setSleepingPos(p.blockPosition()); // sem cama ele acorda no tick seguinte: confere já
			final boolean veio = Galistas.testeTentar(p) != null;
			p.clearSleepingPos();
			return !veio;
		}), "não vem para quem dorme");
		palco.comando("fill -2 -60 -2 2 -57 2 minecraft:stone hollow");
		luzDoCeu(false);
		conferirQueNaoVem("no subsolo");
		palco.comando("fill -2 -60 -2 2 -57 2 minecraft:air");
		luzDoCeu(true);
		conferirQueVem("de novo a céu aberto");
		palco.comando("tp @p 0.5 -60 60.5 0 0");
		conferirQueNaoVem("para quem acabou de saltar para outro lugar");
		palco.comando("gamerule spawn_mobs false");
	}

	/** O contrário: sem isto, um "não vem" podia ser só falta de caminho. Tira o que veio e esquece o dia. */
	private void conferirQueVem(String quando) {
		visita();
		palco.conferir(ele != null, "vem " + quando);
		tirarTodos();
		ele = null;
		// ele já veio e já foi, e nada mais impede outro: só o dia
		palco.comando("gamerule spawn_mobs true");
		palco.conferir(palco.noServidor(p -> java.util.stream.IntStream.range(0, 12).allMatch(i -> Galistas.testeTentar(p) == null)), "um por dia");
		palco.fazerNoServidor(Galistas::testeOutroDia);
		palco.comando("gamerule spawn_mobs true");
	}

	/** Com a máquina cheia, a luz só chega bem depois do telhado. */
	private void luzDoCeu(boolean clara) {
		palco.conferir(palco.esperarComFolga(() -> palco.noServidor(p -> p.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, p.blockPosition()) > 13 == clara)),
				clara ? "sem o telhado, a luz do céu volta" : "debaixo do telhado, a luz do céu some");
		palco.esperar(10);
	}

	private void conferirQueNaoVem(String quando) {
		palco.esperar(2);
		palco.conferir(palco.noServidor(p -> Galistas.testeTentar(p) == null), "não vem " + quando);
	}

	/** Uma visita como as do jogo: ele escolhe quem vem, os galetos e de onde sai. */
	private void visita() {
		palco.fazerNoServidor(Galistas::testeOutroDia);
		palco.comando("gamerule spawn_mobs true");
		palco.esperarAte(100, () -> palco.noServidor(p -> br.galetocraft.vila.Estrada.rumo(p) != null)); // acabou de ser teleportado: para o jogo, ele ainda viaja depressa
		int i = 0;
		double pior = 0;
		for (; i < 12 && ele == null; i++) {
			final double[] ms = { 0 };
			ele = palco.noServidor(p -> {
				final long t = System.nanoTime();
				final GalistaEntity g = Galistas.testeTentar(p);
				ms[0] = (System.nanoTime() - t) / 1e6;
				return g;
			});
			pior = Math.max(pior, ms[0]);
		}
		if (ele == null)
			palco.log("não veio: " + palco.noServidor(p -> "hora " + p.level().getDayTime() % 24000 + ", recebe " + br.galetocraft.vila.Estrada.recebe(p) + ", rumo " + br.galetocraft.vila.Estrada.rumo(p) + ", mascate "
					+ br.galetocraft.vila.passagem.Passagem.chegando(p.level(), p.position(), 64) + ", noite " + br.galetocraft.mestre.NoiteDosMestres.perto(p.level(), p.position(), 64)));
		palco.log("veio na tentativa " + i + "; a mais demorada levou " + Math.round(pior * 10) / 10.0 + " ms do servidor");
		palco.comando("gamerule spawn_mobs false");
	}

	// ---------------------------------------------------------------- a chegada, o desafio e o não

	private void chegadaERecusa() {
		visita();
		palco.conferir(ele != null, "de manhã, a céu aberto, ele vem");
		if (ele == null)
			return;
		palco.log("veio " + nele(GalistaEntity::nome) + " com " + nele(g -> g.time().stream().map(t -> t.especie() + ":" + t.individuo().nivel()).toList()));
		final double longe = distancia();
		palco.conferir(longe >= 31 && longe <= 49, "surge a 32–48 blocos (veio " + longe + ")");
		palco.conferir(!naVista(), "surge fora da vista");
		palco.conferirIgual(List.of(11, 11), nele(g -> g.time().stream().map(t -> t.individuo().nivel()).toList()), "os dois galetos no nível do jogador (12, 11, 10)");
		palco.conferirIgual(nele(g -> g.time().stream().map(EquipeTreinador.Guardado::especie).toList()), nele(g -> g.companhia().stream().map(GaloEntity::especie).toList()),
				"na estrada vêm os mesmos dois que vão lutar");

		palco.esperar(40);
		final Vec3 antes = nele(GalistaEntity::position);
		palco.esperar(40);
		final double passo = nele(g -> g.position().distanceTo(antes)) / 2;
		palco.conferir(passo > 0.9 && passo < 2.4, "vem andando, sem correr (" + passo + " blocos por segundo" + (nele(GalistaEntity::isRemoved) ? "; sumiu do mundo" : "") + ")");
		palco.conferir(atras() < 4, "os galetos vêm com ele (o mais longe a " + atras() + " blocos)");
		for (int perto : new int[] { 16, 9 }) {
			palco.esperarAte(900, () -> distancia() < perto);
			olhar();
			palco.esperar(2);
			palco.foto("chegando_" + perto);
		}
		palco.conferir(palco.esperarAte(900, () -> momento() == Momento.ESPERANDO), "ele chega e para");
		final double parou = distancia();
		palco.conferir(parou > 3.4 && parou < 5.6, "para a uns 4 ou 5 blocos (veio " + parou + ")");
		olhar();
		palco.conferir(palco.esperarAte(40, () -> fala() != null), "grita o desafio: " + fala());
		palco.esperar(12);
		palco.foto("desafio");
		palco.fazerNoServidor(Galistas::testeOutroDia);
		palco.comando("gamerule spawn_mobs true");
		palco.esperar(2);
		palco.conferirIgual(null, palco.noServidor(Galistas::testeTentar), "com um por perto, não vem outro");
		palco.conferir(MapaCena.noMapa(palco, "galista"), "depois de visto, ele está no mapa");
		palco.comando("gamerule spawn_mobs false");

		// bater não faz nada, e ele não vai atrás de quem se afasta
		final Vec3 parado = nele(GalistaEntity::position);
		palco.fazerNoCliente(mc -> mc.gameMode.attack(mc.player, mc.level.getEntity(ele.getId())));
		palco.esperar(10);
		palco.conferir(nele(g -> g.getHealth() == g.getMaxHealth() && g.position().distanceTo(parado) < 0.2), "não leva dano nem é empurrado");
		palco.comando("tp @p 0.5 -60 20.5 180 0");
		palco.esperar(80);
		palco.conferir(nele(g -> g.position().distanceTo(parado) < 0.3), "o jogador foi embora e ele ficou onde parou");

		// quem está longe não responde por pacote, nem clicando
		mandar(ele.getId(), true);
		palco.conferirIgual(Momento.ESPERANDO, momento(), "resposta de longe não vale");
		palco.conferirIgual("nenhuma", palco.tela(), "e a Rinha não abre");
		final int outro = nele(g -> g.companhia().get(0).getId());
		mandar(outro, true);
		mandar(-5, false);
		palco.conferirIgual(Momento.ESPERANDO, momento(), "resposta para quem não é galista não faz nada");

		// a conversa
		aoLado(2.4);
		clicar();
		palco.conferirIgual("TelaConversa", palco.tela(), "clicar nele abre a conversa");
		palco.foto("tela");
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "Esc fecha");
		palco.conferirIgual(Momento.ESPERANDO, momento(), "fechar sem responder não é um não");
		clicar();
		clicarNoBotao(1);
		palco.conferirIgual("nenhuma", palco.tela(), "Agora não fecha a tela");
		palco.conferirIgual(Momento.BEBENDO, momento(), "ouviu o não: " + fala());
		palco.esperar(6);
		palco.foto("recusa");
		palco.conferir(palco.esperarAte(60, () -> nele(GalistaEntity::bebendo)), "toma água");
		palco.esperar(20);
		interfaceLigada(false);
		palco.foto("bebendo_frente");
		giroEmVolta(70, 2.4);
		palco.esperar(3);
		palco.foto("bebendo_lado");
		interfaceLigada(true);
		palco.conferir(palco.esperarAte(120, () -> momento() == Momento.PARTINDO), "segue viagem");
		palco.esperar(60);
		olhar();
		palco.esperar(2);
		palco.foto("indo_embora");
		aoLado(3); // com galetos rápidos ele já ia longe demais para o clique chegar
		clicar();
		palco.conferirIgual("nenhuma", palco.tela(), "de saída, não conversa mais");
		sumirNaEstrada();
		ninguemSobrou("depois da recusa");
	}

	/** Do mais longe que ele surge e com os galetos mais lentos: o caminho mais demorado que há. */
	private void deLonge() {
		ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Seu Zuza", Aparencia.VAQUEIRO), time("salambrasa:11", "espinhoco:11"), new Vec3(0.5, -60, -46.5)));
		palco.conferir(ele != null && palco.esperarAte(1200, () -> momento() == Momento.ESPERANDO), "de longe e devagar, ele chega");
		palco.conferir(distancia() < 5.6, "e não para no meio da estrada (parou a " + distancia() + ")");
		tirarTodos();
	}

	/** Quem está de viagem encontra o galista pela frente: ele sai de trás do que tapa a estrada e vem ao encontro. */
	private void deViagem() {
		palco.comando("fill -26 -60 60 26 -53 60 minecraft:stone");
		palco.fazerNoServidor(Galistas::testeOutroDia);
		palco.contexto.getInput().holdKey(o -> o.keyUp);
		palco.esperar(50);
		palco.comando("gamerule spawn_mobs true");
		for (int i = 0; i < 6 && ele == null; i++)
			ele = palco.noServidor(Galistas::testeTentar);
		palco.comando("gamerule spawn_mobs false");
		palco.conferir(ele != null, "vem para quem está de viagem");
		if (ele != null) {
			final Vec3 de = palco.noServidor(p -> ele.position().subtract(p.position()));
			palco.conferir(de.z > 0 && Math.abs(de.x) < de.z, "surge pela frente (a " + Math.round(de.x) + " para o lado e " + Math.round(de.z) + " adiante)");
			palco.conferir(!naVista(), "e fora da vista");
			palco.esperarAte(200, () -> palco.noServidor(p -> p.getZ() > 36));
		}
		palco.contexto.getInput().releaseKey(o -> o.keyUp);
		if (ele != null) {
			palco.conferir(palco.esperarAte(1200, () -> momento() == Momento.ESPERANDO), "os dois se encontram na estrada");
			palco.conferir(distancia() < 5.6, "ele para ao lado de quem viaja (a " + distancia() + ")");
			olhar();
			palco.esperar(12);
			palco.foto("na_estrada");
		}
		tirarTodos();
		palco.comando("fill -26 -60 60 26 -53 60 minecraft:air");
	}

	// ---------------------------------------------------------------- a Rinha

	private void vitoriaComPista() {
		// só falta encontrar o Axococó
		palco.fazerNoServidor(p -> {
			final Map<String, Descobertas.Registro> m = new HashMap<>();
			final DadosGaletocraft d = DadosGaletocraft.get();
			for (int i = 1; i <= d.totalEspecies(); i++)
				if (!"axococo".equals(d.especie(i).id()))
					m.put(d.especie(i).id(), new Descobertas.Registro(i % 3 != 0, List.of(), List.of()));
			p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of()));
		});
		palco.bando("taturico:12", "espinhoco:11", "cocorrego:12");
		chamar("Dona Nenê", Aparencia.MADRINHA, "libeloco:11", "salambrasa:11");
		aoLado(3);
		palco.foto("desafio_2");
		clicar();
		palco.foto("tela_2");
		clicarNoBotao(0);
		palco.conferir(palco.esperarAte(60, () -> "TelaRinha".equals(palco.tela())), "Aceitar a Rinha abre a Rinha");
		palco.conferirIgual(Momento.RINHA, momento(), "ele está na Rinha");
		palco.conferirIgual(0, nele(g -> g.companhia().size()), "os galetos de companhia saem de cena");
		palco.esperar(40);
		palco.foto("rinha_1");
		final String xp = experiencia();
		palco.comando("advancement revoke @p everything"); // a cena da caderneta, no mesmo mundo, marca todas
		lutar(true);
		palco.conferir(palco.esperarAte(400, () -> fala() != null), "perdeu e comenta: " + fala());
		palco.conferir(Ponteiro.feita(palco, br.galetocraft.meta.Caderneta.Meta.GALISTA), "a caderneta marca o galista");
		olhar();
		palco.esperar(12);
		palco.foto("perdeu");
		palco.conferir(!xp.equals(experiencia()), "a vitória dá XP (de " + xp + " para " + experiencia() + ")");
		final String primeira = fala();
		palco.conferir(palco.esperarAte(200, () -> fala() != null && !fala().equals(primeira)), "conta o segredo: " + fala());
		palco.conferir(fala() != null && fala().contains("Axococó"), "é o galeto que falta");
		palco.esperar(12);
		palco.foto("segredo");
		palco.conferir(palco.esperarAte(300, () -> nele(g -> g.companhia().size()) == 2), "a arena se desmonta e os dois galetos voltam para o lado dele");
		palco.conferirIgual(2, palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, ele.getBoundingBox().inflate(16), g -> g.papel().copia()).size()), "sem galeto repetido");
		palco.conferirIgual(Map.of("axococo", "Dona Nenê"), palco.noServidor(p -> Descobertas.de(p).pistas()), "a pista fica guardada com o nome de quem contou");
		palco.conferir(palco.esperarAte(300, () -> momento() == Momento.PARTINDO), "e segue viagem");

		// a pista no Galetário, passando o mouse
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(1)));
		palco.esperar(4);
		mouse(0.285, 0.604);
		palco.esperar(4);
		palco.foto("pista_no_galetario");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		mouse(0.5, 0.5);
		sumirNaEstrada();
		ninguemSobrou("depois da vitória");
	}

	/** Quem já pegou todo mundo não tem segredo para ouvir, mas também não fica de mãos vazias. */
	private void livroCompleto() {
		palco.fazerNoServidor(p -> {
			final Map<String, Descobertas.Registro> m = new HashMap<>();
			final DadosGaletocraft d = DadosGaletocraft.get();
			for (int i = 1; i <= d.totalEspecies(); i++)
				m.put(d.especie(i).id(), new Descobertas.Registro(true, List.of(), List.of()));
			p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of()));
			p.getInventory().clearContent();
		});
		palco.log("com o livro completo: " + palco.noServidor(Galistas::testeSegredo));
		palco.conferirIgual(4, palco.noServidor(p -> p.getInventory().countItem(br.galetocraft.registro.ModItens.QUIRERA)), "com o livro completo, ele deixa quirera");
		palco.comando("clear @p");
	}

	private void derrota() {
		palco.bando("taturico:1", "axococo:1");
		final Map<String, String> pistas = palco.noServidor(p -> Descobertas.de(p).pistas());
		chamar("Chico", Aparencia.FEIRANTE, "cocorion:45", "pirococo:45");
		aceitar();
		lutar(false);
		palco.conferir(palco.esperarAte(400, () -> fala() != null), "ganhou e comenta: " + fala());
		olhar();
		palco.esperar(12);
		palco.foto("ganhou");
		palco.conferirIgual(pistas, palco.noServidor(p -> Descobertas.de(p).pistas()), "quem perde não ouve segredo");
		palco.conferir(palco.esperarAte(300, () -> momento() == Momento.PARTINDO), "e segue viagem");
		palco.conferirIgual(2, nele(g -> g.companhia().size()), "com os dois galetos dele");
		tirarTodos();
		ninguemSobrou("depois da derrota");
	}

	private void fuga() {
		chamar("Zefa", Aparencia.TROPEIRA, "taturico:11", "quartzalo:11");
		aceitar();
		esperarVez();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(400, () -> fala() != null), "o jogador deixou a Rinha: " + fala());
		olhar();
		palco.esperar(10);
		palco.foto("deixou");
		palco.conferirIgual(2, nele(g -> g.companhia().size()), "os galetos dele voltam");
		palco.conferir(palco.esperarAte(300, () -> momento() == Momento.PARTINDO), "e segue viagem");
	}

	// ---------------------------------------------------------------- saídas no meio

	private void saidasNoMeio() {
		// mudar de dimensão no meio da Rinha
		chamar("Tonho", Aparencia.VAQUEIRO, "libeloco:11", "quartzalo:11");
		aceitar();
		esperarVez();
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 120 0.5");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p))), "mudou de dimensão: a Rinha acaba");
		palco.conferir(palco.esperarAte(100, () -> ele.isRemoved()), "e ele some");
		ninguemSobrou("o jogador mudou de dimensão no meio da Rinha");
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(60);
		ninguemSobrou("o jogador voltou da outra dimensão");

		// o galeto em campo some por fora: a Rinha é interrompida
		chamar("Damião", Aparencia.FEIRANTE, "libeloco:11", "quartzalo:11");
		aceitar();
		esperarVez();
		palco.comando("kill @e[type=galetocraft:libeloco]");
		palco.conferir(palco.esperarAte(60, () -> momento() == Momento.PARTINDO), "Rinha interrompida: ele segue viagem, sem comentar");
		palco.conferirIgual(2, nele(g -> g.companhia().size()), "com os dois galetos dele");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela da Rinha fechou");
		tirarTodos();
		// o galeto do /kill ainda cai no chão antes de sumir
		palco.esperarAte(100, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(64), g -> !g.isAlive()).isEmpty()));
		ninguemSobrou("a Rinha foi interrompida");

		// morrer com ele esperando a resposta
		chamar("Rita", Aparencia.TROPEIRA, "taturico:11", "quartzalo:11");
		palco.comando("kill @p");
		palco.conferir(palco.esperarAte(60, () -> momento() == Momento.PARTINDO), "o jogador morreu: ele vai embora");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(20);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		sumirNaEstrada();
		ninguemSobrou("o jogador morreu");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(20);

		// o pedaço do mundo dele descarrega
		palco.bando("taturico:12", "axococo:11", "espinhoco:10");
		chamar("Josué", Aparencia.FEIRANTE, "taturico:11", "quartzalo:11");
		palco.comando("tp @p 900.5 -60 0.5 0 0");
		palco.conferir(palco.esperarAte(200, () -> ele.isRemoved()), "o jogador foi para muito longe: ele some");
		palco.esperar(40);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(60);
		ninguemSobrou("o pedaço do mundo descarregou e voltou");
		palco.conferir(palco.noServidor(p -> !Galistas.TIPO.canSerialize()), "ele nunca é salvo no mundo");
	}

	// ---------------------------------------------------------------- casa fechada

	private void casaFechada() {
		palco.comando("fill -3 -60 -3 3 -57 3 minecraft:oak_planks hollow");
		palco.comando("setblock 0 -60 3 minecraft:oak_door[half=lower,facing=south]");
		palco.comando("setblock 0 -59 3 minecraft:oak_door[half=upper,facing=south]");
		palco.comando("fill -30 -61 14 12 -61 15 minecraft:water");
		palco.esperar(5);
		ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Luzia", Aparencia.TROPEIRA), time("taturico:11", "quartzalo:11"), new Vec3(0.5, -60, 26.5)));
		final boolean[] molhou = { false };
		palco.conferir(palco.esperarAte(1200, () -> {
			molhou[0] |= nele(g -> g.isInWater());
			return momento() == Momento.ESPERANDO;
		}), "com a porta fechada, ele para do lado de fora");
		palco.conferir(!molhou[0], "deu a volta no rio em vez de nadar");
		final double daPorta = nele(g -> g.position().distanceTo(new Vec3(0.5, -60, 3.5)));
		palco.log("parou a " + daPorta + " da porta, em " + nele(GalistaEntity::position));
		palco.conferir(daPorta > 1.9 && daPorta < 12, "perto, mas sem ficar na frente da porta");
		palco.conferir(palco.noServidor(p -> !p.level().getBlockState(new BlockPos(0, -60, 3)).getValue(DoorBlock.OPEN)), "a porta continua fechada");
		palco.conferir(palco.esperarAte(60, () -> fala() != null), "grita de lá: " + fala());
		aoLado(4);
		palco.esperar(6);
		palco.foto("fora_da_casa");
		// embaixo de um telhado não cabe a Rinha: ele avisa e continua esperando
		palco.comando("fill -6 -56 -6 14 -56 14 minecraft:oak_planks");
		palco.esperar(5);
		mandar(ele.getId(), true);
		palco.esperar(6);
		palco.conferirIgual("nenhuma", palco.tela(), "embaixo de um telhado a Rinha não começa");
		palco.conferirIgual(palco.noCliente(mc -> br.galetocraft.texto.Textos.s("galista.nao_cabe")), fala(), "ele avisa que ali não cabe");
		palco.conferirIgual(Momento.ESPERANDO, momento(), "e continua esperando");
		palco.foto("nao_cabe");
		palco.comando("kill @e[type=galetocraft:galista]");
		palco.comando("fill -8 -60 -8 16 -56 16 minecraft:air");
		palco.comando("fill -30 -61 14 12 -61 15 minecraft:grass_block");
		palco.esperar(30);
		ninguemSobrou("tirado do mundo pelo /kill");
	}

	// ---------------------------------------------------------------- sem resposta

	private void semResposta() {
		chamar("Seu Biu", Aparencia.VAQUEIRO, "morcegalo:11", "carangoco:11");
		palco.comando("tp @p 0.5 -60 -5.5 0 0");
		palco.conferirIgual(2400, DadosGalista.get().espera(), "espera a resposta por dois minutos");
		palco.fazerNoServidor(p -> ele.testeAdiantar(DadosGalista.get().espera() - 60));
		palco.esperar(20);
		palco.conferirIgual(Momento.ESPERANDO, momento(), "quase dois minutos: ainda espera");
		palco.conferir(palco.esperarAte(80, () -> momento() == Momento.BEBENDO), "sem resposta, ele cansa de esperar: " + fala());
		palco.conferir(palco.esperarAte(200, () -> momento() == Momento.PARTINDO), "e segue viagem");
	}

	// ---------------------------------------------------------------- quem vem de um povo do mundo

	/** A roupa e o nome são da terra dele, e antes do desafio vem o cumprimento de lá. O resto é igual para todos: a conversa, o não e a cabaça. */
	private void doMundo() {
		final PovoDoMundo povo = Povos.todos().stream().findFirst().orElse(null);
		palco.conferir(povo != null, "há um povo do mundo neste jogo");
		if (povo == null)
			return;
		for (int corpo : new int[] { 0, 1 }) {
			final var quem = AcessoVilas.gente(povo, Oficio.MORADOR).get(corpo);
			final String nome = "mundo_" + corpo + "_";
			palco.comando("tp @p 0.5 -60 0.5 0 0");
			ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa(quem.nome().getString(), Aparencia.VAQUEIRO, quem.cara()), time("morcegalo:11", "carangoco:11"), new Vec3(0.5, -60, 16.5)));
			palco.conferir(ele != null && palco.esperarAte(900, () -> momento() == Momento.ESPERANDO), nome + "chega andando");
			olhar();
			palco.conferir(palco.esperarAte(40, () -> fala() != null), nome + "fala ao chegar");
			palco.conferirIgual("povo." + povo.id() + ".oi.1", chaveDaFala(), nome + "primeiro o cumprimento da terra dele: " + fala());
			palco.conferirIgual(quem.cara(), palco.noCliente(mc -> ((GalistaEntity) mc.level.getEntity(ele.getId())).cara()), nome + "o cliente o vê com a cara dele");
			palco.esperar(12);
			palco.foto(nome + "oi");
			palco.conferir(palco.esperarAte(200, () -> chaveDaFala().startsWith("galista.desafio.")), nome + "depois o desafio: " + fala());
			aoLado(2.4);
			clicar();
			palco.conferirIgual("TelaConversa", palco.tela(), nome + "clicar nele abre a conversa");
			palco.foto(nome + "tela");
			clicarNoBotao(1);
			palco.conferir(palco.esperarAte(100, () -> nele(GalistaEntity::bebendo)), nome + "ouviu o não e toma água");
			palco.esperar(20);
			interfaceLigada(false);
			palco.foto(nome + "bebendo_frente");
			giroEmVolta(70, 2.4);
			palco.esperar(3);
			palco.foto(nome + "bebendo_lado");
			interfaceLigada(true);
			palco.semNinguem();
		}
	}

	/** A chave do que ele está dizendo; vazia = calado. */
	private String chaveDaFala() {
		return nele(g -> g.fala() != null && g.fala().getContents() instanceof TranslatableContents t ? t.getKey().replace("galetocraft.", "") : "");
	}

	// ---------------------------------------------------------------- ajudas

	private static List<EquipeTreinador.Guardado> time(String... galetos) {
		final List<EquipeTreinador.Guardado> l = new ArrayList<>();
		for (String g : galetos)
			l.add(Palco.galeto(g, net.minecraft.util.RandomSource.create(g.hashCode())));
		return l;
	}

	/** Este galista vem de 14 blocos à frente do jogador; espera ele chegar e gritar. */
	private void chamar(String nome, Aparencia a, String... galetos) {
		ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa(nome, a), time(galetos), p.position().add(0, 0, 14)));
		palco.conferir(ele != null && palco.esperarAte(600, () -> momento() == Momento.ESPERANDO) && palco.esperarAte(40, () -> fala() != null), nome + " chega e desafia: " + fala());
	}

	private void mandar(int entidade, boolean aceita) {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Galistas.Responder(entidade, aceita)));
		palco.esperar(6);
	}

	private void aceitar() {
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Galistas.Responder(ele.getId(), true)));
		palco.conferir(palco.esperarAte(60, () -> "TelaRinha".equals(palco.tela())), "a Rinha começa");
	}

	private <T> T nele(Function<GalistaEntity, T> f) {
		return palco.noServidor(p -> f.apply(ele));
	}

	/** Nível e XP do primeiro galeto do Bando. */
	private String experiencia() {
		return palco.noServidor(p -> {
			final var i = EquipeTreinador.de(p).equipe().get(0).individuo();
			return "nível " + i.nivel() + " + " + i.xp();
		});
	}

	private Momento momento() {
		return nele(GalistaEntity::momento);
	}

	/** O balão, como aparece na língua do jogo de teste. */
	private String fala() {
		return palco.noCliente(mc -> mc.level != null && mc.level.getEntity(ele.getId()) instanceof GalistaEntity g && g.fala() != null ? g.fala().getString() : null);
	}

	private double distancia() {
		return palco.noServidor(p -> Math.round(ele.distanceTo(p) * 10) / 10.0);
	}

	private double atras() {
		return nele(g -> g.companhia().stream().map(x -> Math.round(x.distanceTo(g) * 10) / 10.0).max(Double::compare).orElse(99.0));
	}

	/** Ele está dentro da tela do jogador, sem nada na frente. */
	private boolean naVista() {
		return palco.noServidor(p -> p.getViewVector(1).dot(ele.getEyePosition().subtract(p.getEyePosition()).normalize()) > 0.35 && p.hasLineOfSight(ele));
	}

	/** De costas para ele, ele some bem antes (de frente, só a 64 blocos: leva um minuto). */
	private void sumirNaEstrada() {
		olhar();
		palco.comando("execute as @p at @s run tp @s ~ ~ ~ ~180 0");
		palco.conferir(palco.esperarAte(1700, () -> ele.isRemoved()), "some na estrada quando ninguém está olhando");
		palco.conferir(distancia() < 40, "de costas, bem antes dos 64 blocos: a " + distancia());
	}

	/** Vira a cabeça do jogador para ele. */
	private void olhar() {
		palco.comando("execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing entity " + ele.getStringUUID() + " eyes");
		palco.esperar(3);
	}

	/** Põe o jogador a esta distância dele, na linha em que já estava, olhando para ele. */
	private void aoLado(double longe) {
		palco.fazerNoServidor(p -> {
			final Vec3 d = p.position().subtract(ele.position()).multiply(1, 0, 1).normalize().scale(longe);
			p.teleportTo(ele.getX() + d.x, ele.getY(), ele.getZ() + d.z);
		});
		olhar();
	}

	/** Anda em volta dele estes graus, para fotografar de outro lado. */
	private void giroEmVolta(double graus, double longe) {
		palco.fazerNoServidor(p -> {
			final Vec3 d = p.position().subtract(ele.position()).multiply(1, 0, 1).normalize().yRot((float) Math.toRadians(graus)).scale(longe);
			p.teleportTo(ele.getX() + d.x, ele.getY(), ele.getZ() + d.z);
		});
		olhar();
	}

	private void clicar() {
		palco.fazerNoCliente(mc -> mc.gameMode.interact(mc.player, mc.level.getEntity(ele.getId()), InteractionHand.MAIN_HAND));
		palco.esperar(4);
	}

	/** Leva o mouse ao botão da conversa e clica de verdade (0 = Aceitar a Rinha, 1 = Agora não). */
	private void clicarNoBotao(int i) {
		final double[] onde = palco.noCliente(mc -> {
			final double[] b = ((TelaConversa) mc.screen).testeToque(i == 0 ? "aceitar" : "agora_nao");
			return new double[] { b[0] / mc.getWindow().getGuiScaledWidth(), b[1] / mc.getWindow().getGuiScaledHeight() };
		});
		mouse(onde[0], onde[1]);
		palco.esperar(3);
		palco.foto("botao_" + i);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(4);
	}

	/** Leva o mouse a este ponto da janela (0 a 1). */
	private void mouse(double x, double y) {
		final int[] w = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		palco.contexto.getInput().setCursorPos(x * w[0], y * w[1]);
	}

	private void esperarVez() {
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		palco.esperarAte(400, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
	}

	/** Luta até o fim com o golpe mais forte de cada vez. */
	private void lutar(boolean paraGanhar) {
		for (int turno = 0; turno < 40; turno++) {
			esperarVez();
			if (!"TelaRinha".equals(palco.tela()))
				return;
			if (paraGanhar)
				palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha t)
					jogar(t);
			});
			palco.esperar(20);
		}
		palco.conferir(false, "a Rinha devia ter acabado");
	}

	private static void jogar(TelaRinha t) {
		final JsonObject e = t.estado();
		if (e.has("trocaObrigatoria") && e.get("trocaObrigatoria").getAsBoolean()) {
			final JsonArray eq = e.getAsJsonArray("equipe");
			for (int i = 0; i < eq.size(); i++)
				if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0 && !eq.get(i).getAsJsonObject().get("ativo").getAsBoolean()) {
					t.enviar("troca", i);
					return;
				}
		}
		final JsonArray gs = e.getAsJsonArray("golpes");
		int melhor = 0, poder = -1;
		for (int i = 0; i < gs.size(); i++) {
			final JsonObject g = gs.get(i).getAsJsonObject();
			if (g.get("pode").getAsBoolean() && g.get("poder").getAsInt() > poder) {
				poder = g.get("poder").getAsInt();
				melhor = i;
			}
		}
		t.enviar("golpe", melhor);
	}

	/** Em nenhum mundo ficou galista nem cópia de galeto. */
	private void ninguemSobrou(String quando) {
		palco.esperar(4);
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final List<String> l = new ArrayList<>();
			for (ServerLevel m : p.level().getServer().getAllLevels())
				m.getAllEntities().forEach(e -> {
					if (e instanceof GalistaEntity || e instanceof GaloEntity g && g.papel().copia())
						l.add(e.getType().toShortString() + " em " + m.dimension().identifier() + (e instanceof GaloEntity g ? " (" + g.papel() + ", vida " + g.getHealth()
								+ ", caindo há " + g.deathTime + ", idade " + g.tickCount + ", a " + (int) g.distanceTo(p) + " blocos)" : ""));
				});
			return l;
		}), "ninguém sobrou no mundo: " + quando);
	}

	/** Tira os galistas do mundo sem a queda nem a fumaça do /kill. */
	private void tirarTodos() {
		palco.fazerNoServidor(p -> List.copyOf(p.level().getEntities(Galistas.TIPO, e -> true)).forEach(GalistaEntity::discard));
		palco.esperar(3);
	}

	private void interfaceLigada(boolean liga) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = !liga);
	}

	private void campoDeVisao(int graus) {
		palco.fazerNoCliente(mc -> mc.options.fov().set(graus));
	}
}
