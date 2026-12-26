package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.Donos;
import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.chefe.DonosRegras.Dono;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaDono;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Os Donos do Pedaço, no jogo de verdade: quem chega perto fica sabendo e vê no mapa, o corpo dele, a placa por mouse e por teclado, a luta
 * com o amigo na metade, o desenho para o estandarte, o aceno de quem já foi vencido, a revanche do mesmo dia, o sétimo desenho e quem espera
 * a vez. Com GALETO_MUNDO=normal ou inteiro, onde os seis moram de verdade. GALETO_DONOS=chegada,placa,... roda só algumas partes.
 */
public final class DonosCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_DONOS", "").split(","));
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1)) {
			mundo();
			return;
		}
		palco.comando("gamerule minecraft:advance_time false");
		parte("chegada", this::chegada);
		parte("placa", this::placa);
		parte("luta", this::luta);
		parte("setimo", this::setimo);
		parte("espera", this::espera);
		palco.fazerNoServidor(p -> {
			Donos.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
		});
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
		palco.comando("time set noon");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		palco.fazerNoServidor(p -> {
			Donos.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
		});
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		acao.run();
	}

	private void mora(String especie, int z) {
		palco.fazerNoServidor(p -> Donos.testeMorar((ServerLevel) p.level(), especie, new BlockPos(0, -60, z)));
	}

	private GaloEntity corpo(String especie) {
		return palco.noServidor(p -> Donos.testeCorpo(especie));
	}

	private boolean aparece(String especie) {
		return palco.esperarAte(200, () -> corpo(especie) != null);
	}

	private String naBarra() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private boolean acenou(String especie) {
		return naBarra().equals(Textos.s("dono.acena", nome(especie)));
	}

	/** Apaga o que está escrito em cima da barra. */
	private void calar() {
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
	}

	private String ultimoRecado() {
		return palco.noCliente(mc -> Recados.de(mc.player).isEmpty() ? "" : Recados.de(mc.player).getFirst().texto().getString());
	}

	private static String nome(String especie) {
		return DonosRegras.N.dono(especie).nome();
	}

	// ---------------------------------------------------------------- quem chega

	private void chegada() {
		mora("vagalo", 230);
		palco.esperar(50);
		palco.conferirIgual(List.of(), palco.noServidor(Donos::testeConhecidos), "a 230 blocos, ninguém sabe dele");
		palco.conferir(!MapaCena.noMapa(palco, "chefe"), "nem o mapa");
		palco.comando("tp @p 0.5 -60 40.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(60, () -> !palco.noServidor(Donos::testeConhecidos).isEmpty()), "a menos de 200, a pessoa fica sabendo");
		palco.esperar(3);
		palco.conferirIgual(Textos.s("dono.conheceu.noite", nome("vagalo"), 50), ultimoRecado(), "a conversa diz quem é, e que ele só está à noite");
		palco.conferir(palco.esperarAte(100, () -> MapaCena.noMapa(palco, "chefe")), "e ele entra no mapa");
		palco.foto("conheceu");

		palco.comando("tp @p 0.5 -60 216.5 0 6");
		palco.chegar();
		palco.esperar(60);
		palco.conferirIgual(null, corpo("vagalo"), "de dia o lugar está vazio");
		palco.comando("time set midnight");
		palco.conferir(aparece("vagalo"), "de noite ele está lá");
		if (corpo("vagalo") == null)
			return;
		palco.conferirIgual(Papel.CHEFE, palco.noServidor(p -> Donos.testeCorpo("vagalo").papel()), "com corpo de chefe");
		palco.esperar(20);
		Vitrines.olhar(palco, new Vec3(0.5, -59.2, 230.5), 4.5, 20, 0.9);
		palco.esperar(12);
		palco.foto("vagalo_a_noite");
		palco.comando("time set noon");
		palco.conferir(palco.esperarAte(60, () -> corpo("vagalo") == null), "ao amanhecer ele vai dormir");
		palco.esperar(3);
		palco.conferirIgual(Textos.s("dono.dormiu", nome("vagalo")), naBarra(), "e quem está perto fica sabendo");
	}

	// ---------------------------------------------------------------- a placa

	/** Chega perto dele e lança: abre a placa. */
	private TelaDono abrir(String especie) {
		if (!aparece(especie)) {
			palco.conferir(false, nome(especie) + " está no lugar dele");
			return null;
		}
		final UUID id = palco.noServidor(p -> Donos.testeCorpo(especie).getUUID());
		for (int i = 0; i < 4 && !palco.tela().equals("TelaDono"); i++) {
			RinhaNoPalco.mirar(palco, id, 5);
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			palco.esperarAte(20, () -> palco.tela().equals("TelaDono"));
		}
		palco.conferirIgual("TelaDono", palco.tela(), "lançar contra ele abre a placa");
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaDono t && t.testeToque("agora_nao") != null)); // já desenhada
		return palco.noCliente(mc -> mc.screen instanceof TelaDono t ? t : null);
	}

	private List<UUID> bando(int... quais) {
		return palco.noServidor(p -> Arrays.stream(quais).mapToObj(i -> EquipeTreinador.de(p).equipe().get(i).id()).toList());
	}

	private void placa() {
		mora("espinhoco", 12);
		final TelaDono t = abrir("espinhoco");
		if (t == null)
			return;
		palco.conferirIgual(bando(0, 1, 2), palco.noCliente(mc -> t.testeVao()), "já vêm escolhidos os três primeiros do Bando");
		palco.esperar(6);
		palco.foto("placa_espinhoco");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("galeto1")));
		palco.conferirIgual(bando(0, 2), palco.noCliente(mc -> t.testeVao()), "um clique tira");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("galeto4")));
		palco.conferirIgual(bando(0, 2, 4), palco.noCliente(mc -> t.testeVao()), "e outro põe, no fim da fila");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("galeto1")));
		palco.conferirIgual(bando(0, 2, 4), palco.noCliente(mc -> t.testeVao()), "com três escolhidos não entra mais ninguém");
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("vigor")));
		palco.esperar(4);
		palco.foto("placa_amigo");
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("premio")));
		palco.esperar(4);
		palco.foto("placa_premio");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("agora_nao")));
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "agora não: a placa fecha");
		palco.conferir(corpo("espinhoco") != null, "e ele continua ali");

		abrir("espinhoco");
		palco.comando("tp @p 0.5 -60 -6.5 0 0");
		palco.conferir(palco.esperarAte(30, () -> palco.tela().equals("nenhuma")), "quem se afasta larga a placa");

		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.VAZIA));
		palco.esperar(3);
		RinhaNoPalco.mirar(palco, palco.noServidor(p -> Donos.testeCorpo("espinhoco").getUUID()), 5);
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(10);
		palco.conferirIgual("nenhuma", palco.tela(), "sem galeto no Bando a placa não abre");
		palco.fazerNoServidor(p -> palco.conferirIgual(false, GerenciadorRinhas.emRinha(p), "nem a Rinha"));
	}

	// ---------------------------------------------------------------- a luta

	/** Da placa à Rinha. */
	private boolean comecar(String especie) {
		final TelaDono t = abrir(especie);
		if (t == null)
			return false;
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("lutar")));
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(abriu, "Vamos! abre a Rinha com " + nome(especie));
		if (abriu)
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha r) {
					r.fecharBoasVindas();
					r.acelerarSempre(true);
				}
			});
		return abriu;
	}

	private void vencer() {
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(500, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
	}

	private long xp() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
	}

	private void luta() {
		mora("taturico", 14);
		palco.bando("cocorrego:70", "esporoco:70", "axococo:70");
		if (!comecar("taturico"))
			return;
		palco.conferir(palco.esperarAte(20, () -> corpo("taturico") == null), "o corpo dele sai do lugar: quem luta é ele");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual("taturico", palco.noServidor(p -> AcessoRinha.emCampo(p)[1].especie()), "ele começa");
		palco.conferirIgual(1.5, palco.noServidor(p -> Math.round(AcessoRinha.emCampo(p)[1].getScale() * 100) / 100.0), "do tamanho dele");
		palco.foto("luta");
		palco.esperar(60);
		palco.conferirIgual(null, corpo("taturico"), "enquanto lutam, não há outro no lugar");
		final long antes = xp();
		vencer();
		palco.conferirIgual(List.of("dono_taturico"), palco.noServidor(Trofeus::de), "vencido, ele dá o desenho para o estandarte");
		palco.conferir(xp() > antes, "e a vitória vale XP: " + antes + " e " + xp());
		palco.foto("venceu");

		// ele volta e acena, na hora e em cada visita
		palco.comando("tp @p 0.5 -60 6.5 0 4");
		palco.conferir(aparece("taturico"), "ele volta para o lugar dele");
		palco.conferir(palco.esperarAte(100, () -> acenou("taturico")), "e acena para quem acabou de vencer: " + naBarra());
		palco.esperar(6);
		palco.foto("acena");
		calar();
		palco.esperar(100);
		palco.conferir(!acenou("taturico"), "uma vez só");
		palco.comando("tp @p 0.5 -60 -40.5 0 0");
		palco.chegar();
		palco.esperar(45);
		palco.comando("tp @p 0.5 -60 4.5 0 4");
		palco.conferir(palco.esperarAte(100, () -> acenou("taturico")), "e de novo na visita seguinte: " + naBarra());

		// a revanche do mesmo dia é só pela diversão
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).equipe().forEach(g -> g.individuo().definirNivel(70)));
		final TelaDono t = abrir("taturico");
		if (t == null)
			return;
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("premio")));
		palco.esperar(5);
		palco.foto("placa_de_novo");
		palco.fazerNoCliente(mc -> t.onClose());
		palco.esperar(3);
		final long outra = xp();
		if (!comecar("taturico"))
			return;
		vencer();
		palco.conferirIgual(outra, xp(), "a segunda vitória do dia não dá XP");
		palco.conferirIgual(1, palco.noServidor(p -> Trofeus.de(p).size()), "nem outro desenho");
		palco.fazerNoServidor(Donos::testeOutroDia);
		final TelaDono amanha = abrir("taturico");
		palco.conferir(amanha != null, "no outro dia dá para lutar de novo valendo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// quem perde lê o que ele diz, e ele volta
		palco.esperar(3);
		if (!comecar("taturico"))
			return;
		LutaDeTeste.ateOFim(palco, false);
		palco.esperarAte(500, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.conferir(aparece("taturico"), "quem perde o encontra no mesmo lugar");
	}

	// ---------------------------------------------------------------- os seis

	private void setimo() {
		final List<String> cinco = DonosRegras.N.donos().values().stream().map(Dono::trofeu).limit(5).toList();
		palco.fazerNoServidor(p -> Trofeus.testePor(p, cinco));
		palco.bando("cocorvolt:100", "esporoco:100", "cocorak:100");
		mora("axococo", 14);
		if (!comecar("axococo"))
			return;
		LutaDeTeste.suaVez(palco);
		palco.foto("luta_axococo");
		vencer();
		palco.conferirIgual(7, palco.noServidor(p -> Trofeus.de(p).size()), "o sexto dá também o sétimo desenho: " + palco.noServidor(Trofeus::de));
		palco.conferirIgual(true, palco.noServidor(p -> Trofeus.tem(p, Donos.TODOS)), "a bandeira no morro");
	}

	private void espera() {
		mora("salambrasa", 14);
		palco.conferir(aparece("salambrasa"), "ele está lá");
		palco.fazerNoServidor(p -> Donos.testeOutroLuta("salambrasa", UUID.randomUUID()));
		palco.conferir(palco.esperarAte(60, () -> naBarra().equals(Textos.s("dono.espere"))), "outra pessoa luta com ele: espere a sua vez (" + naBarra() + ")");
		palco.conferirIgual(null, corpo("salambrasa"), "e o lugar está vazio");
		palco.fazerNoServidor(p -> Donos.testeOutroLuta("salambrasa", null));
		palco.conferir(aparece("salambrasa"), "acabou a luta da outra: ele volta");
		// quem sai no meio da luta não o deixa preso
		if (!comecar("salambrasa"))
			return;
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA));
		palco.esperarAte(300, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.conferir(aparece("salambrasa"), "a luta interrompida também o devolve");
	}

	// ---------------------------------------------------------------- onde moram, num mundo de verdade

	private static ServerLevel deCima(ServerPlayer p) {
		return (ServerLevel) p.level();
	}

	private void mundo() {
		palco.comando("gamemode creative @p");
		palco.comando("weather clear");
		palco.comando("gamerule minecraft:advance_time false");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60");
		palco.conferir(palco.esperarAte(2400, () -> palco.noServidor(p -> Donos.testeProcurou())), "a procura dos cantos acaba");
		final Map<String, BlockPos> cantos = palco.noServidor(p -> Donos.testeLugares(deCima(p)));
		final BlockPos comeco = palco.noServidor(p -> deCima(p).getRespawnData().pos());
		palco.log("começo do mundo: " + comeco.toShortString());
		palco.conferirIgual(DonosRegras.N.donos().keySet(), new java.util.TreeSet<>(cantos.keySet()).stream().collect(java.util.stream.Collectors.toSet()), "os seis têm lugar neste mundo");
		for (Dono d : DonosRegras.N.donos().values()) {
			if (!cantos.containsKey(d.especie()) || !SO.get(0).isEmpty() && !SO.contains(d.especie()))
				continue;
			final BlockPos c = cantos.get(d.especie());
			final double longe = Math.hypot(c.getX() - comeco.getX(), c.getZ() - comeco.getZ());
			palco.log("---- " + d.nome() + " (" + d.especie() + ") a " + Math.round(longe) + " blocos do começo: " + c.toShortString());
			palco.conferir(longe >= DonosRegras.N.longeDoComeco() - 1, "longe do começo do mundo");
			visitar(d, c);
		}
		palco.comando("gamerule minecraft:advance_time true");
	}

	private void visitar(Dono d, BlockPos c) {
		palco.comando("time set " + ("noite".equals(d.hora()) ? "midnight" : "noon"));
		palco.comando(String.format("tp @p %d 170 %d 0 60", c.getX(), c.getZ() - 20));
		palco.chegar();
		palco.conferir(palco.esperarAte(1200, () -> corpo(d.especie()) != null), "ele está lá");
		if (corpo(d.especie()) == null) {
			palco.log("sem corpo; ponto escolhido: " + palco.noServidor(p -> Donos.testeFirmes(deCima(p))));
			return;
		}
		final BlockPos onde = palco.noServidor(p -> Donos.testeLugares(deCima(p)).get(d.especie()));
		palco.log(String.format(Locale.ROOT, "o ponto: %s, a %.0f blocos do que a procura achou; bioma %s; chão %s", onde.toShortString(), Math.hypot(onde.getX() - c.getX(), onde.getZ() - c.getZ()),
				palco.noServidor(p -> deCima(p).getBiome(onde).getRegisteredName()), palco.noServidor(p -> deCima(p).getBlockState(onde.below()))));
		palco.conferir(palco.noServidor(p -> Mestres.combina(deCima(p).getBiome(onde), d.biomas())), "num bioma dele");
		palco.conferir(palco.noServidor(p -> deCima(p).getFluidState(onde.below()).isEmpty() && deCima(p).getFluidState(onde).isEmpty()), "no seco");
		palco.conferir(palco.noServidor(p -> Vilas.daqui(deCima(p), onde) == null), "fora de vila");
		palco.conferir(palco.noServidor(p -> deCima(p).canSeeSky(onde.above())) || !d.boca(), "com céu em cima");
		palco.esperar(20);
		final Vec3 ele = palco.noServidor(p -> Donos.testeCorpo(d.especie()).position());
		Vitrines.olhar(palco, ele.add(0, 1, 0), 13, 150, 6);
		palco.esperar(40);
		palco.foto("mundo_" + d.especie() + "_longe");
		Vitrines.olhar(palco, ele.add(0, 0.8, 0), 5, 160, 1.2);
		palco.esperar(10);
		palco.foto("mundo_" + d.especie());
		// cabe uma Rinha ali?
		palco.comando("gamemode survival @p");
		final TelaDono t = abrir(d.especie());
		if (t != null) {
			Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("lutar")));
			palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "cabe uma Rinha ali: " + naBarra());
			if (palco.tela().equals("TelaRinha")) {
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
				LutaDeTeste.suaVez(palco);
				palco.foto("mundo_" + d.especie() + "_rinha");
				palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
				palco.esperarAte(300, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
			}
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode creative @p");
	}
}
