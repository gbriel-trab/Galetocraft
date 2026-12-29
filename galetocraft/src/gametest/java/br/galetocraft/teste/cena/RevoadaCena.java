package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evento.Revoada;
import br.galetocraft.evento.Revoada.Viagem;
import br.galetocraft.evento.Vespera;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Oficio;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * A revoada, no jogo de verdade: a véspera, o aviso, os doze em fila torta, a parada para ciscar e beber, o rio no meio do caminho, quem se
 * atrasa, a Rinha com um deles, o canto do meio-dia, as três capturas de cada pessoa, a conta que anda sozinha quando ninguém vê, o mapa e o
 * pôr do sol. GALETO_REVOADA=vem,fila,rio,espera,rinha,captura,canta,longe,mapa,fim roda só algumas partes; GALETO_ESPECIE troca o galeto;
 * GALETO_REABRE=Revoada fecha o mundo no meio da viagem.
 */
public final class RevoadaCena implements CenaNoJogo, Reabre {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_REVOADA", "").split(","));
	private static final String ESPECIE = System.getenv().getOrDefault("GALETO_ESPECIE", "taturico");
	private static final int CHAO = -60, ESTRADA = 9;
	/** Mais do que isto num tick só, ninguém anda nem voa: sumiu em fumaça e apareceu adiante. */
	private static final double NUM_TICK = 1.5;
	/** Onde cada um estava no tick anterior, enquanto se conta; e a conta de voos e de sumiços. */
	private static final Map<GaloEntity, Vec3> ESTAVA = new IdentityHashMap<>();
	private static final Set<GaloEntity> VOAVA = Collections.newSetFromMap(new IdentityHashMap<>());
	private static boolean contando;
	private static int voos, fumacas;
	private Palco palco;

	static {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (!contando)
				return;
			for (GaloEntity g : Revoada.testeCorpos()) {
				final Vec3 antes = ESTAVA.put(g, g.position());
				if (antes != null && antes.distanceTo(g.position()) > NUM_TICK)
					fumacas++;
				if (!g.isVoando())
					VOAVA.remove(g);
				else if (VOAVA.add(g))
					voos++;
			}
		});
	}

	private void contar(boolean sim) {
		palco.fazerNoServidor(p -> {
			contando = sim;
			ESTAVA.clear();
			VOAVA.clear();
			if (sim)
				voos = fumacas = 0;
		});
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		parte("vem", this::vem);
		parte("fila", this::fila);
		parte("rio", this::rio);
		parte("espera", this::espera);
		parte("rinha", this::rinha);
		parte("captura", this::captura);
		parte("canta", this::canta);
		parte("longe", this::longe);
		parte("mapa", this::mapa);
		parte("fim", this::fim);
		if (SO.contains("mundo"))
			mundo();
		palco.fazerNoServidor(p -> Revoada.testeEsquecer(p.level()));
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> Revoada.testeEsquecer(p.level()));
		palco.limpar();
		palco.comando("time set 1000");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60");
		palco.fazerNoServidor(p -> Recados.testeEsquecer(p));
		acao.run();
	}

	// ---------------------------------------------------------------- ajudas

	/** Começa uma viagem que passa por aqui, de oeste para leste, com a pessoa a poucos blocos da estrada. */
	private void comecar(int de, int ate, double folga) {
		palco.fazerNoServidor(p -> {
			final double pressa = Math.clamp(GaloEntity.pernas(ESPECIE), 1, 2);
			Revoada.testeComecar(p.level(), ESPECIE, new BlockPos(de, CHAO, ESTRADA), new BlockPos(ate, CHAO, ESTRADA), (int) ((ate - de) / (pressa * 0.62 * folga) * 20));
		});
		palco.conferir(palco.esperarAte(60, () -> quantos() > 0), "com alguém perto, eles aparecem");
	}

	private int quantos() {
		return palco.noServidor(p -> Revoada.testeCorpos().size());
	}

	private List<GaloEntity> corpos() {
		return palco.noServidor(p -> Revoada.testeCorpos());
	}

	private List<Vec3> onde() {
		return palco.noServidor(p -> Revoada.testeCorpos().stream().map(GaloEntity::position).toList());
	}

	private Viagem viagem() {
		return palco.noServidor(p -> Revoada.testeViagem(p.level()));
	}

	private boolean parados() {
		return palco.noServidor(p -> Revoada.testeParados());
	}

	private boolean esperando() {
		return palco.noServidor(p -> Revoada.testeEsperando());
	}

	/** Como está cada um, para o registro. */
	private void diz() {
		palco.log(palco.noServidor(p -> String.format(Locale.ROOT, "a conta em x=%.1f, esperando=%s; ", Revoada.testeViagem(p.level()).rota().aqui(p.level().getGameTime()).x, Revoada.testeEsperando())
				+ java.util.stream.IntStream.range(0, Revoada.testeCorpos().size()).mapToObj(Revoada::testeDiz).collect(java.util.stream.Collectors.joining(" | "))));
	}

	private String recados() {
		return palco.noCliente(mc -> String.join(" | ", Recados.de(mc.player).stream().map(r -> r.texto().getString()).toList()));
	}

	/** O maior vão entre dois vizinhos da fila. */
	private static double vao(List<Vec3> l) {
		double v = 0;
		for (int i = 1; i < l.size(); i++)
			v = Math.max(v, l.get(i).subtract(l.get(i - 1)).horizontalDistance());
		return v;
	}

	private static double comprimento(List<Vec3> l) {
		return l.getFirst().subtract(l.getLast()).horizontalDistance();
	}

	/** Uma foto grande da fila: de lado e um pouco de cima. */
	private void foto(String nome, double longe, double alto) {
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.comando("gamemode creative @p");
		final List<Vec3> l = onde();
		final Vec3 meio = l.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / l.size());
		VilaCena.olhar(palco, meio.add(3, alto, -longe), meio.add(0, 0.4, 0));
		final boolean hud = palco.noCliente(mc -> {
			final boolean antes = mc.options.hideGui;
			mc.options.hideGui = true;
			return antes;
		});
		palco.esperar(12);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = hud);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 0.5");
	}

	private void umDia() {
		palco.fazerNoServidor(p -> p.level().setDayTime((Math.floorDiv(p.level().getDayTime(), 24_000L) + 1) * 24_000L + 40));
		palco.esperar(30);
	}

	// ---------------------------------------------------------------- a véspera e o dia

	private void vem() {
		palco.comando("gamerule minecraft:spawn_mobs true"); // o mundo das provas nasce sem criaturas, e assim nenhuma revoada passa
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		int dias = 0;
		for (; dias < 14 && !palco.noServidor(p -> Calendario.amanha(p.level()) == Calendario.Evento.REVOADA); dias++) {
			umDia();
			palco.conferir(palco.noServidor(p -> Calendario.hoje(p.level()) != Calendario.Evento.REVOADA) || palco.noServidor(p -> Dia.hoje(p.level())) >= Calendario.COMECA, "nada nos primeiros dias");
		}
		palco.log("a véspera é o dia " + palco.noServidor(p -> Dia.hoje(p.level())) + " do mundo");
		palco.conferir(dias < 14, "há uma revoada marcada");
		palco.fazerNoServidor(p -> Revoada.testeEsquecer(p.level()));
		palco.esperar(30);
		palco.conferir(viagem() == null, "na véspera ninguém passa ainda");
		palco.conferir(palco.noServidor(p -> Vespera.agora(p.level()).stream().anyMatch(n -> n.chave().equals("revoada.amanha"))), "mas a vila já sabe");
		final String especie = palco.noServidor(p -> Revoada.daVez(p.level(), 1).id()), frase = palco.noServidor(p -> Vespera.noQuadro(p.level()).getString());
		palco.conferir(frase.contains(DadosGaletocraft.get().especie(especie).nome()), "o quadro diz quem vem: " + frase);
		conta(Oficio.BARBEARIA, "amanhã", especie);
		conta(Oficio.BOTEQUIM, "amanhã", especie);
		umDia();
		palco.conferir(palco.esperarAte(60, () -> viagem() != null), "ao amanhecer eles partem");
		final Viagem v = viagem();
		if (v == null)
			return;
		palco.conferirIgual(especie, v.especie(), "é a espécie que a vila disse");
		palco.conferir(Regras.caipira(DadosGaletocraft.get().especie(v.especie()).raridade()), "e é Caipira");
		palco.conferirIgual(12, v.restam().size(), "são doze");
		final BlockPos perto = v.rota().maisPerto(new Vec3(0.5, CHAO, 0.5));
		final double longe = Math.hypot(perto.getX(), perto.getZ());
		palco.conferir(longe >= 45 && longe <= 125, "a estrada passa a " + Math.round(longe) + " blocos de mim");
		palco.log(String.format(Locale.ROOT, "vão de %s a %s: %.0f blocos em %d ticks", v.rota().de().toShortString(), v.rota().ate().toShortString(),
				Vec3.atCenterOf(v.rota().de()).distanceTo(Vec3.atCenterOf(v.rota().ate())), v.rota().chega() - v.rota().sai()));
		palco.esperar(30);
		palco.conferir(recados().contains(Textos.s("revoada.hoje", DadosGaletocraft.get().especie(especie).nome(), "", "").substring(0, 12)), "o aviso: " + recados());
		palco.conferir(MapaCena.noMapa(palco, Revoada.tipoNoMapa(especie)), "e eles estão no mapa");
		final int avisos = palco.noCliente(mc -> Recados.de(mc.player).size());
		palco.esperar(80);
		palco.conferirIgual(avisos, palco.noCliente(mc -> Recados.de(mc.player).size()), "o aviso vem uma vez só");
		palco.conferir(palco.noServidor(p -> Vespera.agora(p.level()).stream().anyMatch(n -> n.chave().equals("revoada.hoje"))), "a vila conta que é hoje");
		conta(Oficio.BARBEARIA, "", especie);
		palco.comando("gamerule minecraft:spawn_mobs false");
		palco.semNinguem();
	}

	/** Quem atende ali conta da revoada, com o nome de quem vem, a quem fica de prosa. */
	private void conta(Oficio onde, String quando, String especie) {
		final String nome = DadosGaletocraft.get().especie(especie).nome();
		palco.fazerNoServidor(p -> {
			p.level().setDayTime(Math.floorDiv(p.level().getDayTime(), 24_000L) * 24_000L + 4000);
			Comercio.testeEsquecer(p);
			Comercio.conversar(p, LojasCena.chamar(p, onde, 0, "fazenda", new BlockPos(4000, CHAO, 0)));
		});
		if (!palco.esperarAte(100, () -> palco.tela().equals("TelaLoja"))) {
			palco.conferir(false, "a loja abre: " + onde);
			return;
		}
		String fala = fala();
		for (int i = 0; i < 4 && !fala.contains(nome); i++) {
			palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaLoja t && t.testeToque("conversar") != null));
			final String antes = fala;
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaLoja) mc.screen).testeToque("conversar")));
			palco.esperarAte(40, () -> !fala().equals(antes));
			fala = fala();
		}
		palco.conferir(fala.contains(nome) && fala.toLowerCase(Locale.ROOT).contains(quando), onde.id() + " conta: " + fala);
		palco.fazerNoCliente(mc -> ((TelaLoja) mc.screen).testeParada());
		palco.esperar(4);
		palco.foto("conta_" + onde.id() + (quando.isEmpty() ? "_hoje" : "_vespera"));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.semNinguem();
		palco.esperar(5);
	}

	private String fala() {
		return palco.noCliente(mc -> mc.screen instanceof TelaLoja t ? t.testeLoja().fala().getString() : "");
	}

	// ---------------------------------------------------------------- a fila

	private void fila() {
		comecar(-24, 160, 1);
		palco.conferirIgual(12, quantos(), "doze corpos");
		palco.conferir(corpos().stream().allMatch(g -> g.papel() == Papel.VIAJANTE && !g.shouldBeSaved()), "que não ficam salvos no mundo");
		palco.comando("gamemode creative @p");
		palco.esperar(40);
		foto("fila_andando", 11, 5);
		foto("fila_de_cima", 3, 15);
		int andou = 0, parou = 0, paradas = 0;
		double salto = 0, vaoMaior = 0;
		boolean antesParado = parados();
		List<Vec3> antes = onde();
		final List<Double> passos = new ArrayList<>(), comprimentos = new ArrayList<>();
		String fotoParada = "";
		for (int i = 0; i < 60; i++) {
			palco.esperar(20);
			final List<Vec3> l = onde();
			if (l.size() != antes.size()) {
				palco.conferir(false, "eram " + antes.size() + " e agora são " + l.size());
				return;
			}
			for (int k = 0; k < l.size(); k++) {
				final double s = l.get(k).subtract(antes.get(k)).horizontalDistance();
				final int qual = k;
				if (s > 3.4 || k > 0 && l.get(k).subtract(l.get(k - 1)).horizontalDistance() > 4)
					palco.log(String.format(Locale.ROOT, "%ds: andou %.1f; %s", i, s, palco.noServidor(p -> Revoada.testeDiz(qual))));
				salto = Math.max(salto, s);
			}
			final boolean p = parados();
			if (p)
				parou++;
			else {
				andou++;
				if (!antesParado) {
					passos.add(l.getFirst().subtract(antes.getFirst()).horizontalDistance());
					comprimentos.add(comprimento(l));
					vaoMaior = Math.max(vaoMaior, vao(l));
				}
			}
			if (p && !antesParado)
				paradas++;
			antesParado = p;
			antes = l;
			if (p && fotoParada.isEmpty()) {
				palco.esperar(50);
				foto(fotoParada = "ciscando", 10, 4);
				antes = onde();
				antesParado = parados();
			}
		}
		final double conta = palco.noServidor(p -> Revoada.testeViagem(p.level()).rota().aqui(p.level().getGameTime()).x);
		palco.log(String.format(Locale.ROOT, "em 60 s: %d andando, %d parados, %d paradas; blocos por segundo do primeiro %s; fila de %s blocos; maior vão %.1f; maior salto em 1 s %.1f; o primeiro em x=%.0f, a conta em x=%.0f",
				andou, parou, paradas, passos.stream().map(d -> String.format(Locale.ROOT, "%.1f", d)).toList(), comprimentos.stream().map(d -> String.format(Locale.ROOT, "%.0f", d)).toList(), vaoMaior, salto,
				antes.getFirst().x, conta));
		palco.conferir(andou >= 20 && paradas >= 1, "andam e param para ciscar");
		palco.conferir(Math.abs(antes.getFirst().x - conta) < 18, "o primeiro anda junto com a conta");
		palco.conferir(salto < 5, "ninguém pula de um lugar para o outro no plano: " + salto);
		palco.conferir(!comprimentos.isEmpty() && Collections.max(comprimentos) < 34, "a fila não se desmancha");
		// quem corre ao lado não os espanta
		palco.comando("gamemode survival @p");
		for (int i = 0; i < 5; i++) {
			final Vec3 q = onde().get(4);
			palco.comando(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f", q.x, q.y, q.z - 1.6));
			palco.esperar(10);
		}
		palco.conferir(corpos().stream().noneMatch(GaloEntity::isAssustado) && quantos() == 12, "eu ando no meio deles e ninguém se assusta");
	}

	/** Um rio atravessa a estrada: uns bebem, e todos passam para o outro lado. */
	private void rio() {
		palco.comando("fill 6 -61 -14 12 -61 32 minecraft:water");
		palco.comando("gamemode creative @p");
		comecar(-30, 140, 1);
		boolean bebeu = false, voou = false;
		int naAgua = 0;
		for (int i = 0; i < 70 && onde().stream().anyMatch(v -> v.x < 13); i++) {
			palco.esperar(20);
			if (parados() && !bebeu && onde().getFirst().x > 2) {
				palco.esperarAte(170, () -> naBeira() >= 3); // os de trás ainda vêm chegando
				final long bebem = naBeira();
				palco.conferir(bebem >= 2 && bebem <= 5, bebem + " bebem na beira do rio: x=" + onde().stream().map(v -> String.format(Locale.ROOT, "%.1f", v.x)).toList());
				foto("no_rio", 7, 3);
				bebeu = true;
			}
			naAgua = Math.max(naAgua, (int) corpos().stream().filter(GaloEntity::isInWater).count());
			if (!voou && noAr() >= 2) {
				foto("voam", 8, 3);
				voou = true;
			}
		}
		palco.conferir(voou, "passam por cima dele batendo asa");
		palco.conferir(bebeu, "pararam para beber");
		palco.log("no rio: maior número dentro da água ao mesmo tempo " + naAgua + "; agora em x=" + onde().stream().map(v -> Math.round(v.x)).toList());
		palco.conferirIgual(12, quantos(), "ninguém se perdeu no rio");
		palco.conferir(onde().stream().allMatch(v -> v.x >= 12.5), "e todos passaram para o outro lado");
		palco.esperar(100);
		foto("depois_do_rio", 11, 5);
		palco.comando("fill 6 -61 -14 12 -61 32 minecraft:grass_block");
	}

	private long noAr() {
		return corpos().stream().filter(GaloEntity::isVoando).count();
	}

	/** Quantos estão no chão colado no rio, de um lado ou do outro. */
	private long naBeira() {
		return onde().stream().filter(v -> Math.abs(v.x - 5.5) < 0.6 || Math.abs(v.x - 13.5) < 0.6).count();
	}

	/** Um deles fica para trás: os outros esperam. */
	private void espera() {
		comecar(-20, 160, 1);
		palco.esperar(100);
		palco.esperarAte(400, () -> !parados());
		final UUID sexto = corpos().get(5).getUUID();
		palco.fazerNoServidor(p -> ((GaloEntity) p.level().getEntity(sexto)).prender(true));
		palco.conferir(palco.esperarAte(40, () -> esperando() && parados()), "com um deles preso por uma Pena, os outros esperam");
		palco.esperar(60);
		final Vec3 la = onde().getFirst();
		foto("esperam", 10, 4);
		palco.esperar(40);
		palco.conferir(onde().getFirst().distanceTo(la) < 3, "e não vão embora sem ele");
		palco.fazerNoServidor(p -> ((GaloEntity) p.level().getEntity(sexto)).prender(false));
		palco.conferir(palco.esperarAte(300, () -> !esperando()), "solto, ele alcança a fila");
		palco.esperar(200);
		palco.conferir(onde().getFirst().x > la.x + 4, "e todos seguem");
		// um susto
		palco.fazerNoServidor(p -> {
			final GaloEntity g = Revoada.testeCorpos().get(8);
			g.assustar(p.level(), p);
		});
		palco.esperar(10);
		palco.conferir(corpos().stream().anyMatch(GaloEntity::isAssustado), "um deles leva um susto e foge");
		palco.conferir(palco.esperarAte(700, () -> corpos().stream().noneMatch(GaloEntity::isAssustado) && !esperando()), "passa o susto, ele volta para a fila");
		palco.conferirIgual(12, quantos(), "continuam doze");
	}

	// ---------------------------------------------------------------- com a pessoa

	private void rinha() {
		comecar(-14, 160, 1);
		palco.esperar(120);
		palco.esperarAte(400, () -> !parados());
		final UUID quarto = corpos().get(3).getUUID();
		palco.conferir(RinhaNoPalco.lancar(palco, quarto), "dá para lutar com um deles");
		palco.esperar(160);
		palco.conferir(palco.noServidor(p -> Revoada.testeCorpos().stream().filter(g -> !g.emRinha()).allMatch(g -> g.distanceToSqr(Revoada.testeCorpos().get(3)) > 25)), "os outros abrem a roda");
		palco.log("a que distância da luta: " + palco.noServidor(p -> Revoada.testeCorpos().stream().filter(g -> !g.emRinha()).map(g -> Math.round(g.distanceTo(Revoada.testeCorpos().get(3)))).toList()));
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.esperar(10);
		palco.foto("roda_da_rinha");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.conferir(RinhaNoPalco.vez(palco), "a Rinha corre");
		palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
		palco.conferir(RinhaNoPalco.ateOFim(palco, 30) >= 0, "venci");
		palco.conferir(palco.esperarAte(300, () -> quantos() == 11), "o vencido sai da viagem: são " + quantos());
		palco.esperar(60);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final double x = onde().getFirst().x;
		palco.conferir(palco.esperarAte(500, () -> onde().getFirst().x > x + 5), "e os onze seguem viagem");
		palco.conferirIgual(11, viagem().restam().size(), "a conta também sabe que são onze");
	}

	private void captura() {
		comecar(-14, 160, 1);
		palco.comando("give @p galetocraft:pena_captura");
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:pena_captura");
		palco.esperar(60);
		final int tinha = palco.noServidor(p -> EquipeTreinador.de(p).todos().size());
		for (int i = 1; i <= 3; i++) {
			final UUID alvo = corpos().get(2).getUUID();
			RinhaNoPalco.mirar(palco, alvo, 4);
			palco.conferir(PenaNoPalco.usar(palco, alvo, true), "a Pena serve no " + i + "º");
			palco.conferirIgual(i, palco.noServidor(p -> Revoada.testeQuantos(p)), "e conta");
			final int faltam = 12 - i;
			palco.conferir(palco.esperarAte(60, () -> quantos() == faltam), "são " + quantos() + " na fila");
		}
		palco.conferirIgual(tinha + 3, palco.noServidor(p -> EquipeTreinador.de(p).todos().size()), "os três são meus");
		final UUID quarto = corpos().get(2).getUUID();
		RinhaNoPalco.mirar(palco, quarto, 4);
		palco.conferir(!PenaNoPalco.usar(palco, quarto, true), "no quarto a Pena nem tenta");
		palco.esperar(4);
		final String aviso = palco.noCliente(mc -> ((br.galetocraft.teste.mixin.GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((br.galetocraft.teste.mixin.GuiAcesso) mc.gui).galetocraft$aviso().getString());
		palco.conferirIgual(Textos.s("captura.revoada"), aviso, "e diz por quê");
		palco.conferirIgual(9, quantos(), "nove seguem viagem");
		// o primeiro da fila também pode ser capturado por outra pessoa: aí manda o segundo
		palco.fazerNoServidor(p -> Revoada.testeCorpos().getFirst().discard());
		palco.conferir(palco.esperarAte(60, () -> quantos() == 8), "sem o primeiro, são oito");
		final double x = onde().getFirst().x;
		if (!palco.esperarAte(700, () -> onde().getFirst().x > x + 5))
			diz();
		palco.conferir(onde().getFirst().x > x + 5, "e o segundo puxa a fila");
		final double maior = vao(onde());
		palco.conferir(maior < 6, "e a fila se fechou no lugar dos que saíram: o maior vão tem " + String.format(Locale.ROOT, "%.1f", maior) + " blocos");
	}

	/** Meio-dia: param e cantam, um depois do outro. */
	private void canta() {
		comecar(-20, 160, 1);
		palco.esperar(60);
		final Vec3 sexto = onde().get(6);
		palco.comando("gamemode creative @p");
		VilaCena.olhar(palco, sexto.add(1, 2.6, -8), sexto.add(0, 0.5, 0)); // perto o bastante para ouvir os doze
		Ouvido.SONS.clear();
		palco.comando("time set 6000");
		palco.conferir(palco.esperarAte(60, this::parados), "ao meio-dia eles param");
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.esperar(84);
		palco.foto("canto_do_meio_dia");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(60);
		final List<Long> quando = Ouvido.SONS.stream().filter(Ouvido.Som::canta).map(Ouvido.Som::quando).toList();
		palco.conferir(quando.size() >= 11, "e cantam: ouvi " + quando.size());
		palco.log("de quanto em quanto: " + java.util.stream.IntStream.range(1, quando.size()).mapToObj(i -> quando.get(i) - quando.get(i - 1)).toList());
		palco.conferir(viagem().cantou(), "uma vez só por viagem");
		final double x = onde().getFirst().x;
		palco.conferir(palco.esperarAte(500, () -> onde().getFirst().x > x + 4), "depois seguem");
	}

	/** Ninguém por perto: os corpos somem e a conta anda. De volta, eles estão mais adiante, e são os mesmos. */
	private void longe() {
		comecar(-24, 400, 1);
		palco.esperar(100);
		final List<Long> eram = corpos().stream().map(g -> g.individuo().xp()).toList();
		final double x = onde().getFirst().x;
		palco.comando("tp @p 0.5 -60 400.5");
		palco.chegar();
		palco.conferir(palco.esperarAte(100, () -> quantos() == 0), "longe de todos eles não têm corpo");
		final double conta = palco.noServidor(p -> Revoada.testeOnde(p.level()).x);
		palco.conferir(Math.abs(conta - x) < 14, "a conta segue de onde eles estavam: " + Math.round(x) + " e " + Math.round(conta));
		Relogio.acelerar(palco, 1200);
		final double depois = palco.noServidor(p -> Revoada.testeOnde(p.level()).x);
		palco.conferir(depois > conta + 30, "e andou sozinha até x=" + Math.round(depois));
		palco.comando("tp @p " + Math.round(depois) + " -60 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(100, () -> quantos() == 12), "alguém chega e eles estão ali");
		palco.conferirIgual(eram, corpos().stream().map(g -> g.individuo().xp()).toList(), "os mesmos doze, na mesma ordem");
		palco.conferir(Math.abs(onde().getFirst().x - depois) < 14, "no lugar que a conta dizia");
	}

	private void mapa() {
		MapaCena.conhece(palco, ESPECIE);
		comecar(-24, 300, 1);
		palco.comando("tp @p 0.5 -60 250.5"); // de longe eles não têm corpo; e mais perto, ainda não
		palco.esperarAte(100, () -> quantos() == 0);
		palco.comando("tp @p 0.5 -60 100.5");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.marcos().stream().anyMatch(m -> m.tipo().equals(Revoada.tipoNoMapa(ESPECIE))))), "a fileira de figurinhas aparece no mapa de quem está longe");
		palco.contexto.getInput().resizeWindow(1600, 900);
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaMapa")), "abro o mapa");
		palco.esperar(20);
		palco.foto("mapa_revoada");
		final var alvo = palco.noCliente(mc -> ((TelaMapa) mc.screen).alvos().stream().filter(a -> a.marco() != null && a.marco().tipo().equals(Revoada.tipoNoMapa(ESPECIE))).findFirst().orElse(null));
		palco.conferir(alvo != null, "ela está no mapa grande");
		if (alvo != null) {
			final double[] na = palco.noCliente(mc -> ((TelaMapa) mc.screen).naTela(alvo.marco().meio().x, alvo.marco().meio().z));
			Ponteiro.mover(palco, na);
			palco.esperar(6);
			palco.foto("mapa_revoada_cartao");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.contexto.getInput().resizeWindow(854, 480);
		// de perto, cada um tem o seu medalhão, e a fileira some
		palco.comando("tp @p 0.5 -60 0.5");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> quantos() == 12 && palco.noCliente(mc -> Mapa.marcos().stream().noneMatch(m -> m.tipo().startsWith("revoada")))), "de perto, a fileira dá lugar a cada um deles");
		palco.esperar(20);
		palco.foto("mapinha_de_perto");
	}

	private void fim() {
		comecar(-20, 160, 1);
		palco.esperar(60);
		final List<GaloEntity> eram = corpos();
		palco.comando("time set 12000");
		palco.conferir(palco.esperarAte(60, () -> quantos() == 0), "ao pôr do sol a viagem acaba");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> eram.stream().allMatch(g -> g.isRemoved() || g.papel() == Papel.DESPEDIDA))), "cada um vai para o seu mato");
		palco.esperar(20);
		foto2("por_do_sol", eram);
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> eram.stream().allMatch(GaloEntity::isRemoved))), "e somem");
		palco.conferir(viagem().acabou(), "a conta sabe que acabou");
		palco.conferir(!MapaCena.noMapa(palco, Revoada.tipoNoMapa(ESPECIE)), "e o mapa também");
		palco.comando("time set 1000");
		palco.esperar(60);
		palco.conferir(quantos() == 0, "não passam duas vezes no mesmo dia");
	}

	// ---------------------------------------------------------------- em chão de verdade

	/** Quantos segundos a pessoa vai atrás deles em cada lugar. */
	private static final int SEGUNDOS = 75;

	/** GALETO_MUNDO=normal: a viagem de sempre, com morro, árvore e rio no caminho. A pessoa a alcança no meio e vai atrás. */
	private void mundo() {
		final int vista = palco.noCliente(mc -> mc.options.renderDistance().get());
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(8));
		palco.comando("gamemode creative @p");
		int i = 0;
		for (String onde : System.getenv().getOrDefault("GALETO_BIOMAS", "flower_forest,windswept_hills,taiga,savanna").split(","))
			noMundo(onde, new String[] { "taturico", "mariposoco", "axococo", "castoroco" }[i++ % 4]);
		palco.fazerNoServidor(p -> Revoada.testeEsquecer(p.level()));
		palco.fazerNoCliente(mc -> mc.options.renderDistance().set(vista));
	}

	private void noMundo(String bioma, String especie) {
		palco.log("---- no mundo: " + bioma + ", " + especie);
		palco.comando("time set 1000");
		palco.comando("weather clear");
		final BlockPos la = palco.noServidor(p -> {
			final var achou = p.level().findClosestBiome3d(b -> b.is(net.minecraft.resources.Identifier.withDefaultNamespace(bioma)), new BlockPos(0, 80, 0), 6400, 32, 64);
			return achou == null ? null : achou.getFirst();
		});
		if (la == null) {
			palco.log("não há " + bioma + " por perto");
			return;
		}
		palco.comando("tp @p " + la.getX() + " 200 " + la.getZ());
		palco.fazerNoServidor(p -> Revoada.testeComecarPerto(p, especie));
		final Viagem v = viagem();
		palco.log(String.format(Locale.ROOT, "%s em %s; a estrada passa a %.0f blocos dali", bioma, la.toShortString(), Vec3.atCenterOf(v.rota().maisPerto(Vec3.atCenterOf(la))).distanceTo(Vec3.atCenterOf(la))));
		seguir();
		palco.acordar(48);
		if (!palco.esperarAte(300, () -> quantos() > 0)) {
			palco.conferir(false, bioma + ": eles aparecem");
			return;
		}
		palco.esperar(60);
		int parou = 0, sumiram = 0;
		double vaoMaior = 0, andou = 0;
		List<Vec3> antes = onde();
		boolean fotoNoAr = false;
		contar(true);
		for (int s = 0; s < SEGUNDOS; s++) {
			if (s % 3 == 0)
				seguir();
			palco.esperar(20);
			final List<Vec3> l = onde();
			if (l.isEmpty()) {
				sumiram++;
				palco.log(s + "s: somem todos, e a conta os leva adiante; o chão de 4 em 4 blocos: " + adiante(antes.getFirst()));
				if (!palco.esperarAte(900, () -> {
					seguir();
					return quantos() > 0;
				})) {
					palco.conferir(false, bioma + ": sumiram e não voltaram");
					return;
				}
				antes = onde();
				continue;
			}
			if (l.size() != antes.size()) {
				palco.conferir(false, bioma + ": eram " + antes.size() + " e agora são " + l.size());
				return;
			}
			andou += l.getFirst().subtract(antes.getFirst()).horizontalDistance();
			vaoMaior = Math.max(vaoMaior, vao(l));
			if (parados())
				parou++;
			antes = l;
			if (s == 20 || s == 50)
				deUmBomLugar("mundo_" + bioma + "_" + s);
			if (!fotoNoAr && noAr() >= 2) {
				deUmBomLugar("mundo_" + bioma + "_no_ar");
				fotoNoAr = true;
			}
		}
		contar(false);
		final double conta = palco.noServidor(p -> Revoada.testeOnde(p.level()).subtract(Revoada.testeCorpos().getFirst().position()).horizontalDistance());
		palco.log(String.format(Locale.ROOT, "%s: em %d s o primeiro andou %.0f blocos, %d s parados, %d voos, %d sumiços em fumaça, maior vão %.1f, a %.0f blocos da conta", bioma, SEGUNDOS, andou, parou, voos, fumacas, vaoMaior, conta));
		palco.conferirIgual(12, quantos(), bioma + ": continuam doze");
		palco.conferir(andou > 20, bioma + ": andaram " + Math.round(andou) + " blocos");
		palco.conferir(fumacas <= 2, bioma + ": quase nunca somem em fumaça (" + fumacas + ")");
		palco.conferir(conta < 40, bioma + ": não se perdem da conta (" + Math.round(conta) + ")");
		palco.conferir(sumiram <= 1, bioma + ": passam pelo que há no caminho sem sumir de vista (" + sumiram + ")");
	}

	/** O que há na estrada, daqui para a frente: a altura e o bloco de cima. */
	private String adiante(Vec3 daqui) {
		return palco.noServidor(p -> {
			final var rota = Revoada.testeViagem(p.level()).rota();
			final Vec3 rumo = Vec3.atLowerCornerOf(rota.ate().subtract(rota.de())).multiply(1, 0, 1).normalize();
			final StringBuilder b = new StringBuilder();
			for (int i = 0; i <= 72; i += 4) {
				final BlockPos c = br.galetocraft.vila.Estrada.chao(p.level(), (int) Math.floor(daqui.x + rumo.x * i), (int) Math.floor(daqui.z + rumo.z * i));
				b.append(i).append(':').append(c.getY()).append(p.level().isPositionEntityTicking(c) ? "" : "*").append(' ')
						.append(p.level().getBlockState(c.below()).getBlock().getDescriptionId().replace("block.minecraft.", "")).append("  ");
			}
			return b.toString();
		});
	}

	/** Vai para perto da fila, no ar. */
	private void seguir() {
		palco.fazerNoServidor(p -> {
			final Vec3 l = Revoada.testeCorpos().isEmpty() ? Revoada.testeOnde(p.level()) : Revoada.testeCorpos().get(5).position();
			final int chao = p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) l.x + 8, (int) l.z - 8);
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.connection.teleport(l.x + 8, Math.max(chao, l.y) + 8, l.z - 8, 45, 40);
		});
	}

	/** Uma foto de onde se vê a fila sem nada na frente. */
	private void deUmBomLugar(String nome) {
		final List<Vec3> l = onde();
		final Vec3 meio = l.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / l.size());
		final Vec3 olho = palco.noServidor(p -> {
			Vec3 melhor = meio.add(0, 14, -8);
			int viu = -1;
			for (double alto : new double[] { 4, 6, 9 })
				for (int volta = 0; volta < 12; volta++) {
					final double a = Math.PI * volta / 6;
					final Vec3 o = meio.add(Math.cos(a) * 12, alto, Math.sin(a) * 12);
					if (!p.level().getBlockState(BlockPos.containing(o)).isAir())
						continue;
					final int n = (int) l.stream().filter(q -> p.level().clip(new net.minecraft.world.level.ClipContext(o, q.add(0, 0.6, 0), net.minecraft.world.level.ClipContext.Block.VISUAL,
							net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS).count();
					if (n > viu) {
						viu = n;
						melhor = o;
					}
				}
			return melhor;
		});
		palco.contexto.getInput().resizeWindow(1600, 900);
		VilaCena.olhar(palco, olho, meio.add(0, 0.4, 0));
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(14);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
	}

	private void foto2(String nome, List<GaloEntity> l) {
		palco.contexto.getInput().resizeWindow(1600, 900);
		final Vec3 meio = palco.noServidor(p -> l.get(l.size() / 2).position());
		palco.comando("gamemode creative @p");
		VilaCena.olhar(palco, meio.add(2, 5, -13), meio);
		palco.esperar(8);
		palco.foto(nome);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- o mundo fecha no meio da viagem

	private static String quemEram = "";
	private static double andaram;
	private static int recadosAntes;

	/** Quem é cada um dos que restam, na ordem da fila. */
	private String quemSao() {
		return palco.noServidor(p -> String.join("\n", Revoada.testeViagem(p.level()).restam().stream().map(m -> m.vaga() + " " + Individuo.CODEC.encodeStart(JsonOps.INSTANCE, m.quem()).getOrThrow()).toList()));
	}

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		palco.comando("time set 1000");
		palco.bando("cocorak:60");
		palco.comando("give @p galetocraft:pena_captura 4");
		palco.comando("item replace entity @p weapon.mainhand with galetocraft:pena_captura");
		comecar(-24, 300, 1);
		palco.esperar(60);
		final UUID um = palco.noServidor(p -> Revoada.testeCorpos().get(4).getUUID());
		RinhaNoPalco.mirar(palco, um, 4);
		palco.conferir(PenaNoPalco.usar(palco, um, true) && palco.esperarAte(200, () -> quantos() == 11), "capturo um dos doze");
		palco.esperar(100);
		quemEram = quemSao();
		andaram = onde().getFirst().x;
		recadosAntes = palco.noCliente(mc -> Recados.de(mc.player).size());
		palco.log("fecho o mundo com o primeiro em x=" + andaram + " e " + recadosAntes + " recados");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		this.palco = palco;
		palco.conferir(palco.esperarAte(200, () -> quantos() > 0), "abrindo o mundo de novo, eles ainda estão na estrada");
		palco.conferirIgual(quemEram, quemSao(), "os mesmos onze, na mesma ordem");
		palco.conferirIgual(11, palco.noServidor(p -> {
			int n = 0;
			for (var e : p.level().getAllEntities())
				if (e instanceof GaloEntity g && g.papel() == Papel.VIAJANTE)
					n++;
			return n;
		}), "e nenhum repetido");
		final double x = onde().getFirst().x;
		palco.conferir(x > andaram - 8 && x < andaram + 25, "seguem de onde estavam: x=" + andaram + " e agora x=" + x);
		palco.conferirIgual(1, palco.noServidor(p -> Revoada.testeQuantos(p)), "e a conta de quantos já peguei também");
		palco.esperar(60);
		palco.conferirIgual(recadosAntes, palco.noCliente(mc -> Recados.de(mc.player).size()), "o aviso não vem de novo");
		palco.conferir(palco.esperarAte(300, () -> onde().getFirst().x > x + 4), "e andam");
		palco.fazerNoServidor(p -> Revoada.testeEsquecer(p.level()));
	}
}
