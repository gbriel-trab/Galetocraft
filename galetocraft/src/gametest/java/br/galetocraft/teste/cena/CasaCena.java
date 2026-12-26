package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.AcessoCasa;
import br.galetocraft.chefe.CasaDaMata;
import br.galetocraft.chefe.CasaRegras;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaCasa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.GaloEntity.FeitoCasa;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A casa que não estava ali ontem, no jogo de verdade: de noite, na mata, longe da vista; a batida na porta com a mão e com a tecla; a luta de
 * porta aberta e porta fechada; a escolha por mouse e por teclado; a mudança para a beira de uma vila; e quem não responde. Com
 * GALETO_MUNDO=normal ou inteiro, numa mata de verdade. GALETO_CASA=aparece,porta,... roda só algumas partes.
 */
public final class CasaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_CASA", "").split(","));
	private static final CasaRegras N = CasaRegras.N;
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1))
			mata();
		else {
			parte("aparece", this::aparece);
			parte("porta", this::porta);
			parte("luta", this::luta);
			parte("vem", this::vem);
			parte("depois", this::depois);
			parte("vila", this::vila);
			palco.fazerNoServidor(p -> {
				CasaDaMata.testeEsquecer(p);
				Trofeus.testePor(p, List.of());
			});
		}
		palco.comando("gamerule minecraft:advance_time true");
		palco.comando("time set noon");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
		palco.comando("time set midnight");
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45", "axococo:20", "vagalo:20");
		palco.fazerNoServidor(p -> {
			CasaDaMata.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
		});
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		acao.run();
	}

	private String naBarra() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private void calar() {
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
	}

	private GaloEntity ela() {
		return palco.noServidor(p -> CasaDaMata.testeCorpo());
	}

	private FeitoCasa como() {
		return palco.noServidor(p -> CasaDaMata.testeCorpo() == null ? null : CasaDaMata.testeCorpo().feitoCasa());
	}

	private List<BlockPos> casas() {
		return palco.noServidor(p -> CasaDaMata.testeOnde());
	}

	private long casasDe(String especie) {
		return palco.noServidor(p -> {
			final EquipeTreinador e = EquipeTreinador.de(p);
			return java.util.stream.Stream.concat(e.equipe().stream(), e.reservas().stream()).filter(g -> g.especie().equals(especie)).count();
		});
	}

	/** Põe uma casa a tantos blocos ao sul, virada para quem está no meio do mundo. */
	private void por(int z) {
		palco.esperarAte(200, () -> palco.noServidor(p -> p.level().isDarkOutside())); // o relógio pulou para a meia-noite: o céu escurece daí a pouco
		palco.fazerNoServidor(p -> CasaDaMata.testePor(p, new BlockPos(0, -60, z), 180));
		palco.conferir(palco.esperarAte(60, () -> ela() != null), "a casa está ali");
		palco.esperar(10);
	}

	// ---------------------------------------------------------------- ela aparece

	private void aparece() {
		palco.conferirIgual(false, palco.noServidor(CasaDaMata::testeAparecer), "no campo ela não tem onde ficar");
		Relogio.bioma(palco, "dark_forest", 72);
		palco.chegar();
		palco.bando("cocorion:45", "pirococo:45");
		Relogio.acelerar(palco, 5000);
		palco.conferirIgual(List.of(), casas(), "com dois galetos no Bando ela não vem");
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45");
		palco.comando("time set noon");
		Relogio.acelerar(palco, 5000);
		palco.conferirIgual(List.of(), casas(), "nem de dia");
		palco.comando("time set midnight");
		final int[] demorou = new int[1];
		for (; demorou[0] < 12_000 && casas().isEmpty(); demorou[0] += 200)
			Relogio.acelerar(palco, 200);
		palco.conferirIgual(1, casas().size(), "de noite, na mata, ela aparece (" + demorou[0] / 20 + " s)");
		if (casas().isEmpty())
			return;
		final BlockPos onde = casas().getFirst();
		final double longe = Math.hypot(onde.getX(), onde.getZ()), lado = Math.toDegrees(Math.abs(Math.atan2(onde.getX(), onde.getZ())));
		palco.conferir(longe >= N.perto() - 3 && longe <= N.longe() + 3, String.format(Locale.ROOT, "a 30 a 50 blocos: %.0f", longe));
		palco.conferir(lado > 55, String.format(Locale.ROOT, "fora da frente de quem olha: a %.0f graus", lado));
		palco.conferir(palco.esperarAte(60, () -> ela() != null), "com corpo");
		palco.conferirIgual(FeitoCasa.ACESA, como(), "sentada feito casa, de luz acesa");
		palco.conferirIgual(false, palco.noServidor(p -> br.galetocraft.chefe.ChefesNoMundo.visivel(CasaDaMata.testeCorpo())), "nem o mapa nem a mira contam quem é");
		Relogio.acelerar(palco, 5000);
		palco.conferirIgual(1, casas().size(), "e é uma só");
		final GaloEntity c = ela();
		final Vec3 antes = c.position();
		final Vec3 meio = Vec3.atBottomCenterOf(onde);
		final double frente = 180 + palco.noServidor(p -> CasaDaMata.testeCorpo().getYRot());
		Vitrines.olhar(palco, meio.add(0, 1, 0), 24, frente + 20, 1.5);
		palco.esperar(120);
		palco.foto("mata_de_longe");
		Vitrines.olhar(palco, meio.add(0, 1.2, 0), 5.5, frente + 25, 0.8);
		palco.esperar(60);
		palco.foto("mata_de_perto");
		palco.conferir(ela() != null && ela().position().distanceTo(antes) < 0.05, "ela não se mexe");

		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("time set noon");
		palco.conferir(palco.esperarAte(60, () -> casas().isEmpty()), "ao amanhecer não há mais casa nenhuma");
		palco.comando("time set midnight");
		Relogio.acelerar(palco, 6000);
		palco.conferirIgual(List.of(), casas(), "na mesma noite ela não volta");
		Relogio.bioma(palco, "plains", 72);
	}

	// ---------------------------------------------------------------- a porta

	private void porta() {
		por(9);
		palco.comando("tp @p 0.5 -60 5.5 0 0");
		palco.esperar(5);
		mirar(3);
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(8);
		palco.conferirIgual(FeitoCasa.ACESA, como(), "três batidas na porta, e ela ainda é uma casa");
		palco.conferir(palco.esperarAte(40, () -> como() == FeitoCasa.NAO), "e se levanta");
		palco.conferirIgual(Textos.s("casa.levanta"), naBarra(), "de olhos abertos");
		palco.esperar(6);
		palco.foto("levanta");
		palco.comando("tp @p 0.5 -60 -14.5 0 0");
		palco.conferir(palco.esperarAte(40, () -> como() == FeitoCasa.ACESA), "quem sai correndo a vê sentar de novo");
		palco.esperar(40);
		palco.conferirIgual("nenhuma", palco.tela(), "sem luta");

		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.VAZIA));
		palco.comando("tp @p 0.5 -60 5.5 0 0");
		palco.esperar(5);
		mirar(3);
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(30);
		palco.conferirIgual(FeitoCasa.ACESA, como(), "sem galeto no Bando ela nem se mexe");
		palco.conferirIgual(Textos.s("rinha.aviso.bando_vazio"), naBarra(), "e a pessoa lê por quê");
	}

	private void mirar(double longe) {
		RinhaNoPalco.mirar(palco, palco.noServidor(p -> CasaDaMata.testeCorpo().getUUID()), longe);
	}

	/** Lança contra a casa e espera a Rinha. */
	private boolean lutar() {
		mirar(5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		final boolean abriu = palco.esperarAte(140, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(abriu, "a batida na porta vira Rinha");
		if (abriu)
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha r)
					r.fecharBoasVindas();
			});
		return abriu;
	}

	/** Até o fim, sem ver a cena. */
	private void acabar(boolean vencer) {
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, vencer);
	}

	private boolean semCena() {
		return !palco.tela().equals("TelaRinha") && !palco.noServidor(GerenciadorRinhas::emCena) && !palco.noServidor(GerenciadorRinhas::emRinha);
	}

	// ---------------------------------------------------------------- a luta

	private void luta() {
		por(12);
		if (!lutar())
			return;
		LutaDeTeste.suaVez(palco);
		final GaloEntity adv = palco.noServidor(p -> AcessoRinha.emCampo(p)[1]);
		palco.conferirIgual("cabacoco", adv.especie(), "é um Cabacocó");
		palco.conferirIgual(45, palco.noServidor(p -> adv.individuo().nivel()), "no nível de quem luta");
		palco.conferir(palco.esperarAte(20, () -> ela() == null), "a casa do lugar é a que está na arena");
		palco.conferirIgual(FeitoCasa.NAO, palco.noServidor(p -> adv.feitoCasa()), "primeira rodada: porta aberta, ela está de pé");
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		palco.foto("luta_aberta");
		LutaDeTeste.jogar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(FeitoCasa.APAGADA, palco.noServidor(p -> adv.feitoCasa()), "segunda: porta fechada, sentada e sem luz");
		palco.foto("luta_fechada");
		palco.comando("time set noon");
		palco.esperar(30);
		palco.foto("luta_fechada_de_dia");
		palco.comando("time set midnight");
		final int antes = palco.noServidor(AcessoRinha::vigorDele);
		LutaDeTeste.jogar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(antes, palco.noServidor(AcessoRinha::vigorDele), "quem bate na porta fechada não fere a casa");
		palco.conferirIgual(FeitoCasa.NAO, palco.noServidor(p -> adv.feitoCasa()), "terceira: aberta de novo");
		acabar(false);
		palco.conferir(palco.esperarAte(600, this::semCena), "perder também acaba");
		palco.conferir(palco.esperarAte(80, () -> como() == FeitoCasa.ACESA), "ela volta para o lugar e acende a janela");
		palco.conferirIgual(List.of(), palco.noServidor(Trofeus::de), "sem desenho");
		palco.conferirIgual(false, palco.noServidor(CasaDaMata::testeDeve), "e sem escolha");
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45");
		palco.conferir(lutar(), "na mesma noite dá para tentar de novo");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.INTERROMPIDA));
		palco.conferir(palco.esperarAte(300, this::semCena) && palco.esperarAte(80, () -> como() == FeitoCasa.ACESA), "a luta interrompida também a devolve");
	}

	// ---------------------------------------------------------------- a escolha

	/** Vence e chega até a pergunta. */
	private TelaCasa vencer() {
		if (!lutar())
			return null;
		LutaDeTeste.suaVez(palco);
		acabar(true);
		palco.conferir(palco.esperarAte(900, () -> palco.tela().equals("TelaCasa")), "vencida, ela pergunta para onde vai");
		return tela();
	}

	private TelaCasa tela() {
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaCasa t && t.testeToque("vem") != null));
		return palco.noCliente(mc -> mc.screen instanceof TelaCasa t ? t : null);
	}

	private void vem() {
		palco.bando("cocorion:65", "pirococo:65", "salambrasa:65");
		palco.comando("give @p galetocraft:pena_captura");
		por(12);
		final TelaCasa t = vencer();
		if (t == null)
			return;
		palco.conferirIgual(List.of("casa"), palco.noServidor(Trofeus::de), "o desenho da casa já é da pessoa");
		palco.esperar(8);
		palco.foto("escolha");
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("vem")));
		palco.esperar(5);
		palco.foto("escolha_vem");
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("vila")));
		palco.esperar(5);
		palco.foto("escolha_sem_vila");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("vila")));
		palco.esperar(3);
		palco.conferirIgual("TelaCasa", palco.tela(), "sem conhecer nenhuma vila, esse quadro não se clica");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("vem")));
		palco.esperar(8);
		palco.conferirIgual(1L, casasDe("cabacoco"), "vem comigo: ela entra no Bando");
		palco.conferirIgual(N.nivelDaCaptura(), palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().filter(g -> g.especie().equals("cabacoco")).mapToInt(g -> g.individuo().nivel()).sum()),
				"no nível 50, mesmo vencida no 65");
		palco.conferirIgual(true, palco.noServidor(CapturaPena::temPena), "e a Pena fica");
		palco.conferirIgual(false, palco.noServidor(CasaDaMata::testeDeve), "respondido");
		palco.foto("vem_comigo");
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> ((ServerLevel) p.level()).getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(40), g -> g.papel() == br.galetocraft.entidade.Papel.CHEFE).isEmpty())),
				"o corpo canta e some");
		palco.conferirIgual(List.of(), casas(), "não há mais casa na mata");
	}

	/** Quem não responde: ela espera, some com o dia e volta noutra noite. */
	private void depois() {
		palco.comando("clear @p");
		por(12);
		final TelaCasa t = vencer();
		if (t == null)
			return;
		palco.conferirIgual(false, palco.noServidor(CapturaPena::temPena), "sem Pena no bolso");
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("vem")));
		palco.esperar(5);
		palco.foto("escolha_sem_pena");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("vem")));
		palco.esperar(3);
		palco.conferirIgual("TelaCasa", palco.tela(), "sem Pena, ela não vem");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		calar();
		palco.comando("tp @p 0.5 -60 6.5 0 0");
		palco.conferir(palco.esperarAte(260, () -> naBarra().equals(Textos.s("casa.quer_saber"))), "ela lembra que está esperando: " + naBarra());
		palco.comando("time set noon");
		palco.esperar(60);
		palco.conferirIgual(1, casas().size(), "de dia, com a pessoa ao lado, ela continua ali");
		mirar(3);
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaCasa")), "tocar nela pergunta de novo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0.5 -60 -40.5 0 0");
		palco.conferir(palco.esperarAte(80, () -> casas().isEmpty()), "sem ninguém por perto, o dia a leva");
		palco.conferirIgual(true, palco.noServidor(CasaDaMata::testeDeve), "a resposta continua devendo");
		palco.comando("time add 1d");
		palco.comando("time set midnight");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoServidor(p -> p.level().getServer().overworld().setDayTime(p.level().getServer().overworld().getDayTime() + 24_000));
		for (int i = 0; i < 60 && casas().isEmpty(); i++)
			Relogio.acelerar(palco, 200);
		palco.conferirIgual(1, casas().size(), "na noite seguinte ela aparece por perto, mesmo no campo");
		if (casas().isEmpty())
			return;
		palco.conferir(palco.esperarAte(60, () -> ela() != null), "com corpo");
		palco.comando("give @p galetocraft:pena_captura");
		final Vec3 onde = Vec3.atBottomCenterOf(casas().getFirst());
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f -60 %.1f", onde.x, onde.z - 6));
		palco.chegar();
		palco.esperar(30);
		palco.conferirIgual("nenhuma", palco.tela(), "desta vez a pessoa é quem vai até ela");
		mirar(4);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaCasa")), "e ela pergunta outra vez");
		if (tela() == null)
			return;
		// só com o teclado: a primeira parada do Tab é o primeiro quadro
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB);
		palco.esperar(3);
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER);
		palco.esperar(8);
		palco.conferirIgual(1L, casasDe("cabacoco"), "pelo teclado também se responde");
	}

	// ---------------------------------------------------------------- a vila

	private Optional<BlockPos> lugar(BlockPos praca) {
		return palco.noServidor(p -> AcessoCasa.nasVilas((ServerLevel) p.level()).getOrDefault(praca, Optional.empty()));
	}

	private void vila() {
		final String estilo = System.getenv().getOrDefault("GALETO_ESTILO", "andes");
		final var l = VilaCena.erguer(palco, System.getenv().getOrDefault("GALETO_TAMANHO", "vila"), estilo, 3000, 0);
		palco.comando("gamemode survival @p");
		palco.comando(String.format("tp @p %d -60 %d 0 0", l.praca().getX(), l.praca().getZ() + 4));
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !Vilas.conhecidas(p, (ServerLevel) p.level()).isEmpty())), "a pessoa conhece a vila");
		final Vila v = palco.noServidor(p -> Vilas.conhecidas(p, (ServerLevel) p.level()).getFirst());
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		por(12);
		final TelaCasa t = vencer();
		if (t == null)
			return;
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("vila")));
		palco.esperar(6);
		palco.foto("escolha_vila");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("vila")));
		palco.esperar(10);
		palco.conferirIgual(false, palco.noServidor(CasaDaMata::testeDeve), "respondido");
		palco.conferir(palco.noCliente(mc -> Recados.de(mc.player).getFirst().texto().getString()).contains(v.nome().getString()), "o recado diz onde ela foi morar: " + v.nome().getString());
		palco.esperar(90);
		palco.foto("vai_embora");
		palco.conferirIgual(true, palco.noServidor(p -> AcessoCasa.nasVilas((ServerLevel) p.level()).containsKey(v.praca())), "a vila a espera");
		palco.conferirIgual(true, lugar(v.praca()).isEmpty(), "o lugar só se escolhe quando alguém chega");

		palco.comando(String.format("tp @p %d -60 %d 0 0", v.praca().getX(), v.praca().getZ() + 4));
		palco.chegar();
		palco.conferir(palco.esperarAte(300, () -> lugar(v.praca()).isPresent()), "ela acha um lugar na beira da vila");
		if (lugar(v.praca()).isEmpty())
			return;
		final BlockPos onde = lugar(v.praca()).get();
		final var pecas = palco.noServidor(p -> Vilas.pecas((ServerLevel) p.level(), v.praca()));
		final int daVila = pecas.stream().mapToInt(b -> Math.max(Math.max(b.minX() - onde.getX(), onde.getX() - b.maxX()), Math.max(b.minZ() - onde.getZ(), onde.getZ() - b.maxZ()))).min().orElse(99);
		palco.log("mora em " + onde.toShortString() + ", a " + daVila + " blocos da vila e a " + Math.round(Math.hypot(onde.getX() - v.praca().getX(), onde.getZ() - v.praca().getZ())) + " do meio do largo");
		palco.conferir(daVila >= N.naVilaPerto() && daVila <= N.naVilaLonge(), "fora das casas e das ruas, e perto delas");
		palco.conferir(palco.esperarAte(100, () -> corpoDaVila(v) != null), "com corpo");
		palco.esperar(25);
		palco.conferirIgual(FeitoCasa.ACESA, palco.noServidor(p -> AcessoCasa.daVila(v.praca()).feitoCasa()), "de noite, janela acesa");
		final Vec3 meio = Vec3.atBottomCenterOf(onde), largo = Vec3.atBottomCenterOf(v.praca());
		final Vec3 para = largo.subtract(meio).multiply(1, 0, 1).normalize();
		VilaCena.foto(palco, meio.add(para.scale(13)).add(4 * para.z, 3.5, -4 * para.x), meio.add(0, 1, 0), "na_vila_a_noite");
		VilaCena.foto(palco, meio.subtract(para.scale(13)).add(0, 7, 0), meio.add(para.scale(8)).add(0, 1, 0), "na_vila_de_tras");
		palco.comando("time set noon");
		palco.esperar(40);
		palco.conferirIgual(FeitoCasa.APAGADA, palco.noServidor(p -> AcessoCasa.daVila(v.praca()).feitoCasa()), "de dia, apagada");
		VilaCena.foto(palco, meio.add(para.scale(9)).add(3 * para.z, 2.5, -3 * para.x), meio.add(0, 1, 0), "na_vila_de_dia");

		// o bom-dia, uma vez por dia
		palco.comando("gamemode survival @p");
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %d %.1f", meio.x + para.x * 30, onde.getY(), meio.z + para.z * 30));
		palco.esperar(30);
		palco.fazerNoServidor(p -> p.level().getServer().overworld().setDayTime(p.level().getServer().overworld().getDayTime() + 24_000));
		calar();
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %d %.1f", meio.x + para.x * 6, onde.getY(), meio.z + para.z * 6));
		palco.conferir(palco.esperarAte(60, () -> naBarra().equals(Textos.s("casa.vila.dia"))), "quem passa ganha um bom-dia: " + naBarra());
		palco.esperar(50);
		calar();
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %d %.1f", meio.x + para.x * 30, onde.getY(), meio.z + para.z * 30));
		palco.esperar(30);
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %d %.1f", meio.x + para.x * 5, onde.getY(), meio.z + para.z * 5));
		palco.esperar(60);
		palco.conferirIgual("", naBarra(), "uma vez por dia");
		RinhaNoPalco.mirar(palco, palco.noServidor(p -> AcessoCasa.daVila(v.praca()).getUUID()), 3);
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(20, () -> naBarra().equals(Textos.s("casa.vila.dia"))), "e outro para quem toca nela: " + naBarra());
		palco.esperar(40);
		palco.conferirIgual("nenhuma", palco.tela(), "sem luta");

		// uma por vila
		palco.comando("time set midnight");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45");
		por(12);
		final TelaCasa outra = vencer();
		if (outra == null)
			return;
		Ponteiro.clicar(palco, palco.noCliente(mc -> outra.testeToque("vila")));
		palco.esperar(3);
		palco.conferirIgual("TelaCasa", palco.tela(), "a vila que já tem uma não recebe outra");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private GaloEntity corpoDaVila(Vila v) {
		return palco.noServidor(p -> AcessoCasa.daVila(v.praca()));
	}

	// ---------------------------------------------------------------- numa mata de verdade

	private void mata() {
		palco.comando("gamemode creative @p");
		palco.comando("weather clear");
		palco.comando("time set midnight");
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45");
		final BlockPos perto = palco.noServidor(p -> {
			final var m = (ServerLevel) p.level();
			final var achou = m.findClosestBiome3d(b -> Mestres.combina(b, N.biomas()), p.blockPosition(), 6400, 32, 64);
			return achou == null ? null : achou.getFirst();
		});
		palco.conferir(perto != null, "há mata fechada neste mundo");
		if (perto == null)
			return;
		palco.log("a mata: " + perto.toShortString());
		int coube = 0, tentou = 0;
		final List<String> onde = new ArrayList<>();
		for (int i = 0; i < 30 && tentou < 24; i++) {
			final int x = perto.getX() + (i % 6 - 2) * 48, z = perto.getZ() + (i / 6 - 2) * 48;
			palco.comando("tp @p " + x + " 140 " + z);
			palco.chegar();
			final Integer y = palco.noServidor(p -> Mestres.combina(p.level().getBiome(new BlockPos(x, 80, z)), N.biomas()) ? p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : null);
			if (y == null)
				continue;
			palco.comando("tp @p " + x + " " + y + " " + z);
			palco.esperarAte(600, () -> palco.noServidor(p -> java.util.stream.IntStream.range(0, 8)
					.allMatch(q -> ((ServerLevel) p.level()).isPositionEntityTicking(p.blockPosition().offset((int) (48 * Math.cos(q * Math.PI / 4)), 0, (int) (48 * Math.sin(q * Math.PI / 4)))))));
			for (int k = 0; k < 4; k++) {
				tentou++;
				if (!palco.noServidor(CasaDaMata::testeAparecer))
					continue;
				coube++;
				final BlockPos c = casas().getLast();
				onde.add(c.toShortString() + " a " + Math.round(Math.hypot(c.getX() - x, c.getZ() - z)));
				if (coube == 1 || coube == 4)
					visitar(c, coube);
				palco.fazerNoServidor(CasaDaMata::testeEsquecer);
			}
		}
		palco.log("coube em " + coube + " de " + tentou + ": " + onde);
		palco.conferir(tentou >= 8 && coube >= tentou / 3, "na mata de verdade ela acha onde ficar em pelo menos uma de cada três vezes: " + coube + " de " + tentou);
	}

	private void visitar(BlockPos c, int qual) {
		palco.conferir(palco.noServidor(p -> Mestres.combina(p.level().getBiome(c), N.biomas())), "na mata");
		palco.conferir(palco.esperarAte(100, () -> ela() != null), "com corpo");
		if (ela() == null)
			return;
		final Vec3 meio = Vec3.atBottomCenterOf(c);
		final double frente = 180 + palco.noServidor(p -> CasaDaMata.testeCorpo().getYRot());
		Vitrines.olhar(palco, meio.add(0, 1.2, 0), 14, frente + 15, 2);
		palco.esperar(100);
		palco.foto("mata_de_verdade_" + qual + "_longe");
		Vitrines.olhar(palco, meio.add(0, 1.2, 0), 6, frente + 20, 1);
		palco.esperar(40);
		palco.foto("mata_de_verdade_" + qual);
		palco.comando("gamemode survival @p");
		if (lutar()) {
			LutaDeTeste.suaVez(palco);
			palco.foto("mata_de_verdade_" + qual + "_rinha");
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
			palco.esperarAte(300, this::semCena);
		} else
			palco.log("não coube a Rinha: " + naBarra());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode creative @p");
	}
}
