package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.EscadaBlock;
import br.galetocraft.desafio.EspantalhoBlock;
import br.galetocraft.desafio.Espantalhos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O galeto do jogador sempre à esquerda, do lado do cartão dele (escolha da pessoa dona, 24/12/2026): uma foto de cada tipo de
 * Rinha, com o lugar de cada um medido na tela, os lugares difíceis de pousar e o rosto de cada espécie nos cartões.
 * GALETO_LADO=mato,treino... roda só algumas partes.
 */
public final class LadoCena implements CenaNoJogo {
	/** Onde acaba o cartão e onde começa o painel de baixo, na tela menor (427×240). */
	private static final int CARTAO = 46, PAINEL = 165;
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_LADO", "").split(","));
	private static final BlockPos ONDE = new BlockPos(0, -60, 3);

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		PlumasCena.ouvir();
		parte("mato", this::mato);
		parte("grandes", this::grandes);
		parte("perto", this::perto);
		parte("rival", this::rival);
		parte("estreia", this::estreia);
		parte("treino", this::treino);
		parte("galista", () -> galista("galista", "taturico:14"));
		parte("altos", this::altos);
		parte("escada", this::escada);
		parte("espantalho", this::espantalho);
		parte("cadeira", this::cadeira);
		parte("noite", this::noite);
		parte("pouso", this::pousos);
		parte("retratos", this::retratos);
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		acao.run();
		fugir();
		palco.limpar();
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		palco.comando("fill -20 -61 -20 20 -61 20 minecraft:grass_block");
	}

	// ---------------------------------------------------------------- onde cada um aparece

	/** O retângulo que cada um dos dois ocupa na tela, em pontos da interface: {esquerda, cabeça, direita, pés}. O primeiro é o do jogador. */
	static double[][] vultos(Palco palco) {
		final int[] ids = palco.noServidor(p -> Arrays.stream(AcessoRinha.emCampo(p)).mapToInt(GaloEntity::getId).toArray());
		return palco.noCliente(mc -> Arrays.stream(ids).mapToObj(i -> {
			final AABB c = mc.level.getEntity(i).getBoundingBox();
			final double[] r = { 1e9, 1e9, -1e9, -1e9 };
			for (int k = 0; k < 8; k++) {
				final double[] v = naTela(mc, new Vec3((k & 1) == 0 ? c.minX : c.maxX, (k & 2) == 0 ? c.minY : c.maxY, (k & 4) == 0 ? c.minZ : c.maxZ));
				r[0] = Math.min(r[0], v[0]);
				r[1] = Math.min(r[1], v[1]);
				r[2] = Math.max(r[2], v[0]);
				r[3] = Math.max(r[3], v[1]);
			}
			return r;
		}).toArray(double[][]::new));
	}

	/** Um ponto do mundo em pontos da interface: {x, y}. */
	private static double[] naTela(Minecraft mc, Vec3 ponto) {
		final Vec3 v = mc.gameRenderer.projectPointToScreen(ponto);
		return new double[] { (v.x + 1) / 2 * mc.getWindow().getGuiScaledWidth(), (1 - v.y) / 2 * mc.getWindow().getGuiScaledHeight() };
	}

	private void abriu(String nome) {
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), nome + ": a Rinha abre");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		LutaDeTeste.acelerar(palco, true);
	}

	/** A faixa VS da abertura cobre a arena por quase dois segundos de relógio. */
	private void semFaixa() {
		final long fim = System.currentTimeMillis() + 2000;
		while (System.currentTimeMillis() < fim)
			palco.esperar(1);
	}

	/** Na vez do jogador, o galeto dele está na metade esquerda da tela e o outro na direita, sem um tapar o outro, e nenhum atrás dos botões. */
	private void conferir(String nome) {
		LutaDeTeste.suaVez(palco);
		semFaixa();
		final double[][] v = vultos(palco);
		final int[] tela = palco.noCliente(mc -> new int[] { mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight() });
		final String onde = String.format(Locale.ROOT, "%s em %d×%d, meu x %.0f a %.0f y %.0f a %.0f, dele x %.0f a %.0f y %.0f a %.0f", nome, tela[0], tela[1],
				v[0][0], v[0][2], v[0][1], v[0][3], v[1][0], v[1][2], v[1][1], v[1][3]);
		final double meu = (v[0][0] + v[0][2]) / 2, dele = (v[1][0] + v[1][2]) / 2;
		palco.conferir(meu < tela[0] / 2.0 && dele > tela[0] / 2.0 && v[0][2] < v[1][0] + 6, "o seu à esquerda e o outro à direita: " + onde);
		palco.foto(nome);
	}

	/** A altura na tela de um ponto do galeto do jogador: 0 = os pés, 1 = o alto da caixa. */
	private double naAltura(double fracao) {
		final int id = palco.noServidor(p -> AcessoRinha.emCampo(p)[0].getId());
		return palco.noCliente(mc -> {
			final Entity e = mc.level.getEntity(id);
			return naTela(mc, e.position().add(0, fracao * e.getBbHeight(), 0))[1];
		});
	}

	/** Do olho do jogador, nenhum bloco tapa um pedaço de um dos dois. */
	private void livre(String nome) {
		final int[] ids = palco.noServidor(p -> Arrays.stream(AcessoRinha.emCampo(p)).mapToInt(GaloEntity::getId).toArray());
		final int[] tapados = palco.noCliente(mc -> Arrays.stream(ids).map(id -> {
			final Entity g = mc.level.getEntity(id);
			final Vec3 olho = mc.player.getEyePosition(), ate = g.position().subtract(olho).multiply(1, 0, 1).normalize(), asa = new Vec3(-ate.z, 0, ate.x).scale(g.getBbWidth() / 2);
			return (int) IntStream.range(0, 81).filter(k -> mc.level.clip(new ClipContext(olho, g.position().add(asa.scale(k % 9 / 4.0 - 1)).add(0, g.getBbHeight() * (0.1 + 0.1 * (k / 9)), 0),
					ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS).count();
		}).toArray());
		palco.conferir(Arrays.stream(tapados).sum() == 0, nome + ": nenhum bloco na frente dos dois (pontos tapados de 81: " + Arrays.toString(tapados) + ")");
	}

	/** Contra gente há sempre lugar para o jogador se ajeitar: o galeto dele aparece do rosto aos pés, entre o cartão e o painel. */
	private void inteiro(String nome) {
		conferir(nome);
		final double rosto = naAltura(0.9), pes = naAltura(0);
		palco.conferir(rosto > CARTAO && pes < PAINEL + 6, String.format(Locale.ROOT, "%s: o seu aparece inteiro (rosto em y %.0f, pés em %.0f)", nome, rosto, pes));
	}

	private void fugir() {
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(100, () -> !"TelaRinha".equals(palco.tela()));
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		EscadaCena.livre(palco);
	}

	// ---------------------------------------------------------------- no mato

	private void mato() {
		palco.bando("cocorvolt:20", "axococo:12", "pirococo:14", "taturico:9", "mariposoco:9");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:18"), "no mato a Rinha abre");
		conferir("mato");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(6);
		conferir("mato_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		// o golpe de cada um sai para o lado do outro
		LutaDeTeste.acelerar(palco, false);
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		LutaDeTeste.jogar(palco, true);
		for (int i = 0; i < 10; i++) {
			palco.esperar(6);
			palco.foto("golpes_" + i);
		}
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		for (int i = 0; i < 5; i++) {
			palco.foto("fim_" + i);
			palco.esperar(22);
		}
	}

	private void grandes() {
		palco.bando("wukoco:50", "cocorrego:50", "renacoco:50", "sirenoco:50", "castoroco:50");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "quartzalo:50"), "entre grandes a Rinha abre");
		conferir("grandes");
	}

	private void perto() {
		perto("cocorak", true);
		perto("quetzalcoco", true);
		perto("cocorrego", true);
		perto("taturico", false);
	}

	/** Lançado a quatro blocos, o rosto de um galeto alto ficaria atrás do cartão: quem lança recua. Com um baixinho, fica onde está. */
	private void perto(String especie, boolean recua) {
		palco.limpar();
		palco.bando(especie + ":20", "axococo:12");
		palco.comando("tp @p 0.5 -60 0 0 10");
		palco.comando("summon galetocraft:quartzalo 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}");
		palco.esperar(10);
		palco.fazerNoServidor(p -> p.lookAt(EntityAnchorArgument.Anchor.EYES, LutaDeTeste.indomados(p).getFirst().getEyePosition()));
		palco.esperar(4);
		palco.conferir(LutaDeTeste.lancar(palco), especie + " de perto: a Rinha abre");
		conferir("perto_" + especie);
		palco.conferir(naAltura(0.9) > CARTAO, String.format(Locale.ROOT, "%s: o rosto aparece embaixo do cartão (y %.0f)", especie, naAltura(0.9)));
		final double recuou = 0.5 - palco.noServidor(p -> p.getZ());
		palco.conferir(recua ? recuou > 1 && recuou < 5 : recuou == 0, String.format(Locale.ROOT, "%s: quem lançou recuou %.1f", especie, recuou));
		fugir();
	}

	private void rival() {
		palco.bando("axococo:12", "taturico:10");
		final UUID id = RinhaNoPalco.indomado(palco, "cocorion:14", 0.5, 6.5);
		palco.fazerNoServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, id);
			EventosRinha.TERMINOU.invoker().terminou(new EventosRinha.Resultado(p, null, EventosRinha.Fim.DERROTA, List.of(), List.of(g.dadosEspecie()),
					g.individuo().nivel(), g, 5));
		});
		palco.esperar(10);
		RinhaNoPalco.mirar(palco, id, 7);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		abriu("rival");
		conferir("rival");
	}

	private void estreia() {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, false)));
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new EscolhaInicial.Escolher("marulino")));
		palco.conferir(palco.esperarAte(600, () -> palco.tela().equals("TelaConvite")), "os três da estreia chegam");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final UUID atrevido = palco.noServidor(p -> Estreia.doJogador(p).get(0).getUUID());
		RinhaNoPalco.mirar(palco, atrevido, 6);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		abriu("estreia");
		conferir("estreia");
	}

	// ---------------------------------------------------------------- contra gente

	private void treino() {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.of("braseiro", "faisca", "verdejar")));
		final UUID aluno = palco.bando("taturico:20", "axococo:20", "pirococo:20", "cocorvolt:18", "espinhoco:18").get(0);
		PlumasCena.trazer(palco, "mare");
		PlumasCena.treinar(palco, aluno, "mare");
		inteiro("treino");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(6);
		conferir("treino_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		LutaDeTeste.ateOFim(palco, true);
		for (int i = 0; i < 4; i++) {
			palco.foto("treino_fim_" + i);
			palco.esperar(25);
		}
	}

	private void altos() {
		for (String e : new String[] { "cocorak", "quetzalcoco", "wukoco", "cocorvolt" }) {
			galista("galista_" + e, e + ":14");
			palco.limpar();
			palco.comando("tp @p 0.5 -60 -4 0 10");
		}
	}

	private void galista(String nome, String primeiro) {
		palco.bando(primeiro, "axococo:12", "cocorvolt:12");
		final Vec3 antes = palco.noServidor(p -> p.position());
		final GalistaEntity ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Dona Nenê", Aparencia.values()[1]),
				List.of(Palco.galeto("espinhoco:13", RandomSource.create(1)), Palco.galeto("vagalo:12", RandomSource.create(2))), p.position().add(0, 0, 11)));
		palco.conferir(ele != null && palco.esperarAte(600, () -> palco.noServidor(p -> ele.momento() == GalistaEntity.Momento.ESPERANDO)), "a galista chega");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Galistas.Responder(ele.getId(), true)));
		abriu(nome);
		inteiro(nome);
		final double longe = palco.noServidor(p -> p.position().distanceTo(antes));
		fugir();
		final double passo = primeiro.startsWith("cocorak") || primeiro.startsWith("quetzalcoco") ? 4.2 : 3; // os dois mais altos pedem um passo a mais
		palco.conferir(Math.abs(longe - passo) < 0.1 && palco.noServidor(p -> p.position().distanceTo(antes)) < 0.1,
				String.format(Locale.ROOT, "%s: o jogador deu %.1f para o lado e no fim voltou", nome, longe));
	}

	private void escada() {
		palco.bando("taturico:14", "axococo:12", "cocorvolt:12");
		palco.conferir(palco.noServidor(p -> EscadaCena.porNaMao(p, EscadaBlock.ESCADA, ONDE)), "a escada entra no chão");
		noBloco("escada", new Escada.Subir(ONDE));
		// com um lago à esquerda, a arena abre no seco
		palco.comando("fill 2 -61 -4 14 -61 14 minecraft:water");
		palco.comando("tp @p 0.5 -60 0.5 0 10");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Escada.Subir(ONDE)));
		abriu("escada_no_lago");
		inteiro("escada_no_lago");
		livre("escada_no_lago");
		palco.conferir(palco.noServidor(p -> Arrays.stream(AcessoRinha.emCampo(p)).allMatch(g -> p.level().getFluidState(g.blockPosition().below()).isEmpty())),
				"escada_no_lago: os dois lutam no chão seco");
	}

	/** A escada e o espantalho não saem do lugar: de quem clica de longe ou de perto, ficam à direita do adversário, e não na frente dele. */
	private void noBloco(String nome, CustomPacketPayload desafiar) {
		for (double longe : new double[] { 3, 2.4, 2 }) {
			final String qual = nome + (longe == 3 ? "" : longe == 2 ? "_de_perto" : "_no_meio");
			palco.comando("tp @p 0.5 -60 " + (ONDE.getZ() + 0.5 - longe) + " 0 10");
			palco.esperar(5);
			palco.fazerNoCliente(mc -> ClientPlayNetworking.send(desafiar));
			abriu(qual);
			inteiro(qual);
			livre(qual);
			fugir();
		}
	}

	private void espantalho() {
		final List<UUID> ids = palco.bando("taturico:14", "axococo:12", "cocorvolt:12");
		palco.conferir(palco.noServidor(p -> EscadaCena.porNaMao(p, EspantalhoBlock.ESPANTALHO, ONDE)), "o espantalho entra no chão");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Espantalhos.Escolher(ONDE, ids)));
		palco.esperar(5);
		palco.fazerNoServidor(p -> Espantalhos.testeDono(p, ONDE, new UUID(7, 7), "Bia"));
		noBloco("espantalho", new Espantalhos.Lutar(ONDE));
	}

	private void cadeira() {
		palco.bando("taturico:14", "axococo:12", "cocorvolt:12");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, List.of("braseiro"));
			Cadeiras.testeOutraNoite(p);
		});
		CadeiraCena.casa(palco);
		palco.comando("tp @p 0.5 -60 -2.5 180 12");
		CadeiraCena.por(palco, "braseiro", CadeiraCena.CADEIRA, Direction.SOUTH);
		palco.comando("time set 13500");
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(p -> CadeiraCena.mestre(p, CadeiraCena.CADEIRA) != null && CadeiraCena.mestre(p, CadeiraCena.CADEIRA).sentado())),
				"o Mestre vem e senta");
		palco.conferir(CadeiraCena.conversar(palco), "ele aceita conversar");
		CadeiraCena.mouse(palco, 2, true);
		CadeiraCena.mouse(palco, 20, true);
		abriu("cadeira");
		inteiro("cadeira");
	}

	private void noite() {
		NoiteCena.comAsNove(palco);
		final List<UUID> ids = palco.bando(NoiteCena.BANDO);
		palco.comando("time set midnight");
		palco.esperar(3);
		palco.conferir(palco.noServidor(NoiteDosMestres::chamar), "os nove são chamados");
		palco.conferir(NoiteCena.ateAFase(palco, "RODA", 400) && NoiteCena.ateAFase(palco, "ESPERA", 900), "e vem o desafio");
		palco.fazerNoServidor(p -> NoiteDosMestres.testeLutar(p, ids.subList(0, 3)));
		abriu("noite");
		inteiro("noite");
		palco.conferirIgual(List.of(), palco.noCliente(mc -> mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(40)).stream().filter(m -> {
			final double[] cabeca = naTela(mc, m.position().add(0, 1.5, 0));
			return cabeca[0] < 0 || cabeca[0] > mc.getWindow().getGuiScaledWidth() || cabeca[1] < CARTAO || cabeca[1] > PAINEL;
		}).map(MestreEntity::slug).toList()), "a cabeça de cada um dos nove Mestres aparece entre os cartões e o painel");
		fugir();
		palco.fazerNoServidor(NoiteDosMestres::testeDesfazer);
	}

	// ---------------------------------------------------------------- os cartões

	/** O rosto de cada espécie no retrato: todas de uma vez, no tamanho do cartão da Rinha e no da tela do nome. */
	private void retratos() {
		palco.conferirIgual(List.of(), palco.noCliente(mc -> AcessoTelas.semRosto()), "toda espécie tem o rosto medido");
		for (boolean nome : new boolean[] { false, true }) {
			palco.fazerNoCliente(mc -> mc.setScreen(AcessoTelas.retratos(nome)));
			palco.esperar(30);
			palco.foto(nome ? "retratos_nome" : "retratos");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- onde é difícil pousar

	private void pousos() {
		pouso("parede", "à esquerda", "fill 4 -60 -8 4 -56 12 minecraft:stone_bricks");
		pouso("parede_colada", "à esquerda", "fill 3 -60 -8 3 -56 12 minecraft:stone_bricks");
		pouso("agua", "à esquerda", "fill 2 -61 -8 9 -61 12 minecraft:water");
		pouso("barranco", "à esquerda", "fill -6 -60 -8 1 -56 12 minecraft:stone", "tp @p 0.5 -55 -4 0 10");
		pouso("degrau", "à esquerda", "fill 2 -60 -8 9 -59 12 minecraft:stone");
		pouso("corredor", "à esquerda", "fill -6 -60 -8 7 -56 12 minecraft:deepslate", "fill -1 -60 -7 1 -58 11 minecraft:air");
		pouso("gruta", "à esquerda", "fill -9 -60 -9 9 -54 13 minecraft:deepslate", "fill -4 -60 -7 5 -57 11 minecraft:cave_air");
		pouso("tunel", "na frente", "fill -6 -60 -8 7 -56 12 minecraft:deepslate", "fill 0 -60 -7 0 -58 11 minecraft:air");
		// com uma árvore por perto: ele pousa noutro lugar, ou quem lança dá uns passos para o lado (sem isto, sumia meio galeto)
		pouso("arvore", "à esquerda", tronco(2, -2));
		pouso("arvore_do_lado", "à esquerda", tronco(1, -4));
		pouso("arvore_na_frente", "à esquerda", tronco(2, -1));
		pouso("mata", "à esquerda", tronco(1, -2), tronco(4, 1), tronco(-2, 1), tronco(-4, -3), tronco(6, -3), tronco(-3, 6), tronco(3, 7));
	}

	private static String tronco(int x, int z) {
		return "fill " + x + " -60 " + z + " " + x + " -54 " + z + " minecraft:oak_log";
	}

	/** Monta o lugar, põe o jogador e o indomado de frente um para o outro e olha onde o galeto lançado pousou. */
	private void pouso(String nome, String lado, String... montar) {
		palco.limpar();
		palco.comando("fill -20 -60 -20 20 -50 20 minecraft:air");
		palco.comando("fill -20 -61 -20 20 -61 20 minecraft:grass_block");
		// num túnel de um bloco, só um pequeno cabe sem as asas entrarem na parede
		palco.bando("tunel".equals(nome) ? "taturico:20" : "cocorvolt:20", "axococo:12");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		for (String c : montar)
			palco.comando(c);
		palco.comando("effect give @p minecraft:night_vision 60 0 true");
		final double chao = palco.noServidor(p -> p.getY());
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:morcegalo 0.5 %.1f 4 {Rotation:[180f,0f],NoAI:1b}", chao));
		palco.esperar(10);
		palco.conferir(LutaDeTeste.lancar(palco), nome + ": a Rinha abre");
		LutaDeTeste.acelerar(palco, true);
		palco.esperarAte(900, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
		palco.esperar(4);
		final String veio = palco.noServidor(p -> {
			final GaloEntity meu = AcessoRinha.emCampo(p)[0];
			final double[] g = AcessoRinha.naTela(p);
			return (Math.abs(g[0] - g[1]) < 1 ? "na frente" : g[0] < g[1] ? "à esquerda" : "à direita") + (p.level().noCollision(meu, meu.getBoundingBox().deflate(0.05).move(0, 0.06, 0)) ? "" : ", dentro da pedra")
					+ (p.hasLineOfSight(meu) ? "" : ", tapado") + (p.level().noCollision(meu, meu.getBoundingBox().move(0, -0.1, 0)) ? ", no ar" : "") + (meu.isInWater() ? ", na água" : "");
		});
		palco.log(nome + ": " + palco.noServidor(p -> Arrays.stream(AcessoRinha.emCampo(p)).map(g -> String.format(Locale.ROOT, "%.1f %.1f %.1f", g.getX(), g.getY(), g.getZ())).toList()));
		palco.conferirIgual(lado, veio, nome + ": onde o seu pousou");
		final double[] vistos = palco.noServidor(AcessoRinha::aparece);
		final String conta = String.format(Locale.ROOT, "%s: nada na frente dos dois (do seu aparecem %.0f%%, do outro %.0f%%)", nome, 100 * vistos[0], 100 * vistos[1]);
		if ("tunel".equals(nome) || "corredor".equals(nome)) // ali as asas passam da parede
			palco.log(conta);
		else
			palco.conferir(vistos[0] >= 0.9 && vistos[1] >= 0.9, conta);
		semFaixa();
		final double[][] v = vultos(palco);
		if ("à esquerda".equals(lado))
			palco.conferir(v[0][2] < v[1][0] && v[1][3] < PAINEL, String.format(Locale.ROOT, "%s: o outro aparece inteiro (o seu acaba em x %.0f; ele, de x %.0f, com os pés em y %.0f)", nome, v[0][2], v[1][0], v[1][3]));
		palco.foto("pouso_" + nome);
		fugir();
		palco.comando("effect clear @p");
	}
}
