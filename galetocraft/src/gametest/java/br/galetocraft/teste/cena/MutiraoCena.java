package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.DeTodos;
import br.galetocraft.chefe.Mutirao;
import br.galetocraft.chefe.Prendas;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaDeTodos;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.Recados;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PlacaMemoria;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * O Mutirão, no jogo de verdade: o teimoso deitado na saída da vila, a placa, a luta sozinha e a dois (a segunda pessoa é de mentira, mas a
 * Rinha dela é uma Rinha inteira), o prêmio de quem ajudou, o nome na placa da vila, o cochilo e o dia em que ele cansa. Com
 * GALETO_MUNDO=inteiro, se ele acha onde deitar nas vilas que nascem com o terreno. GALETO_MUTIRAO=chega,placa,... roda só algumas partes.
 */
public final class MutiraoCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_MUTIRAO", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "andes");
	private static final GameProfile AMIGA = new GameProfile(UUID.nameUUIDFromBytes("amiga do mutirao".getBytes()), "Wanjiru");
	private Palco palco;
	private VilaCena.Lugar vila;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures() && p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1)) {
			mundo();
			return;
		}
		palco.comando("gamerule minecraft:advance_time false");
		palco.limpar();
		vila = VilaCena.erguer(palco, "vila", ESTILO, 1200, 40);
		parte("chega", this::chega);
		parte("placa", this::placa);
		parte("dois", this::dois);
		parte("perde", this::perde);
		parte("cansa", this::cansa);
		palco.fazerNoServidor(p -> {
			Mutirao.testeEsquecer(p.level());
			Trofeus.testePor(p, List.of());
		});
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode survival @p");
		palco.comando("time set 3000");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		palco.fazerNoServidor(p -> {
			Mutirao.testeEsquecer(p.level());
			Trofeus.testePor(p, List.of());
			Recados.testeEsquecer(p);
		});
		palco.comando("tp @p " + vila.praca().getX() + " " + (vila.praca().getY() + 1) + " " + vila.praca().getZ());
		palco.chegar();
		palco.esperarAte(200, () -> palco.noServidor(p -> Vilas.conhecida(p.level(), vila.praca()) != null));
		acao.run();
	}

	private GaloEntity corpo() {
		return palco.noServidor(p -> Mutirao.testeCorpo());
	}

	private BlockPos onde() {
		return palco.noServidor(p -> Mutirao.testeOnde(p.level()));
	}

	private String naVila() {
		return palco.noServidor(p -> Vilas.conhecida(p.level(), vila.praca()).nome().getString());
	}

	private static String nome(String especie) {
		return Textos.s("mutirao.nome", DadosGaletocraft.get().especie(especie).nome());
	}

	/** Ele chega à vila e deita; a pessoa vai até perto dele. */
	private boolean chegar(String especie) {
		palco.fazerNoServidor(p -> Mutirao.testeChegar(p.level(), especie, vila.praca()));
		// quem vai pela conversa e pelo mapa sai pela porteira mais perto
		final BlockPos saida = palco.noServidor(p -> Vilas.entradas(p.level(), vila.praca()).getFirst()).beira();
		palco.comando("tp @p " + saida.getX() + " " + (saida.getY() + 1) + " " + saida.getZ());
		palco.chegar();
		final boolean achou = palco.esperarAte(700, () -> onde() != null);
		palco.conferir(achou, nome(especie) + " acha onde deitar");
		if (!achou)
			return false;
		final BlockPos o = onde();
		palco.fazerNoServidor(p -> p.teleportTo(o.getX() + 0.5, o.getY(), o.getZ() + 5.5));
		palco.chegar();
		return palco.esperarAte(200, () -> corpo() != null);
	}

	private String recados() {
		return palco.noCliente(mc -> String.join(" | ", Recados.de(mc.player).stream().map(r -> r.texto().getString()).toList()));
	}

	// ---------------------------------------------------------------- ele chega

	private void chega() {
		final boolean esta = chegar("castoroco");
		palco.conferir(recados().contains(Textos.s("mutirao.chegou", DadosGaletocraft.get().especie("castoroco").nome(), naVila())), "a conversa chama todos: " + recados());
		palco.conferir(palco.esperarAte(100, () -> MapaCena.noMapa(palco, "chefe")), "e ele está no mapa");
		palco.conferir(esta, "o corpo dele está lá");
		if (!esta)
			return;
		final BlockPos o = onde();
		final double longe = Math.hypot(o.getX() - vila.praca().getX(), o.getZ() - vila.praca().getZ());
		palco.log(String.format(Locale.ROOT, "deitou em %s, a %.0f blocos do meio do largo", o.toShortString(), longe));
		palco.conferir(palco.noServidor(p -> Vilas.peca(p.level(), o) == null), "fora das casas e das ruas da vila");
		palco.conferirIgual(Papel.CHEFE, palco.noServidor(p -> Mutirao.testeCorpo().papel()), "com corpo de chefe");
		palco.conferirIgual(true, palco.noServidor(p -> Mutirao.testeCorpo().isDeitado() && !Mutirao.testeCorpo().isDormindo()), "deitado, de olho aberto");
		palco.conferirIgual(1.5, palco.noServidor(p -> Math.round(Mutirao.testeCorpo().getScale() * 100) / 100.0), "uma vez e meia o tamanho dele");
		final List<Vec3> rodas = palco.noServidor(p -> Mutirao.testeEle().testeRodas(p.level(), Vec3.atBottomCenterOf(o)));
		palco.conferirIgual(4, rodas.size(), "cabem quatro rodas em volta dele");
		palco.conferir(maisPerto(rodas) >= 13.9, String.format(Locale.ROOT, "nenhuma em cima da outra: a menor distância é %.1f", maisPerto(rodas)));
		Vitrines.olhar(palco, Vec3.atBottomCenterOf(o).add(0, 0.9, 0), 5, palco.noServidor(p -> 180 + Mutirao.testeCorpo().getYRot() + 25), 0.8);
		palco.esperar(12);
		palco.foto("deitado");
		palco.comando("gamemode creative @p");
		final Vec3 meio = Vec3.atBottomCenterOf(o), praca = Vec3.atBottomCenterOf(vila.praca()), fora = meio.subtract(praca).multiply(1, 0, 1).normalize();
		VilaCena.olhar(palco, meio.add(fora.scale(13)).add(0, 7, 0), meio.add(fora.scale(-8)));
		palco.esperar(12);
		palco.foto("na_saida_da_vila");
		palco.comando("gamemode survival @p");
	}

	private static double maisPerto(List<Vec3> rodas) {
		double menor = Double.MAX_VALUE;
		for (int i = 0; i < rodas.size(); i++)
			for (int j = 0; j < i; j++)
				menor = Math.min(menor, rodas.get(i).subtract(rodas.get(j)).horizontalDistance());
		return menor;
	}

	// ---------------------------------------------------------------- a placa

	private TelaDeTodos abrir() {
		if (!palco.esperarAte(200, () -> corpo() != null)) {
			palco.conferir(false, "ele está no lugar dele");
			return null;
		}
		final UUID id = palco.noServidor(p -> Mutirao.testeCorpo().getUUID());
		for (int i = 0; i < 4 && !palco.tela().equals("TelaDeTodos"); i++) {
			RinhaNoPalco.mirar(palco, id, 5);
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			palco.esperarAte(20, () -> palco.tela().equals("TelaDeTodos"));
		}
		palco.conferirIgual("TelaDeTodos", palco.tela(), "lançar contra ele abre a placa");
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaDeTodos t && t.testeToque("agora_nao") != null));
		return palco.noCliente(mc -> mc.screen instanceof TelaDeTodos t ? t : null);
	}

	private void placa() {
		if (!chegar("carangoco"))
			return;
		final TelaDeTodos t = abrir();
		if (t == null)
			return;
		palco.esperar(6);
		palco.foto("placa_vazia");
		palco.conferirIgual(3, palco.noCliente(mc -> t.testeVao().size()), "já vêm escolhidos os três primeiros do Bando");
		palco.conferirIgual(DeTodos.Impede.NADA, palco.noCliente(mc -> t.testeImpede()), "e dá para entrar");
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("galeto1")));
		palco.conferirIgual(2, palco.noCliente(mc -> t.testeVao().size()), "um clique tira");
		// alguém entra enquanto a placa está aberta: o rosto e a barra aparecem sozinhos
		entraAmiga();
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> t.testeAgora().dentro().size()) == 1), "quem entra aparece na placa aberta");
		palco.fazerNoServidor(p -> AcessoRinha.adversarioAguenta(amiga(p)));
		Ponteiro.mover(palco, palco.noCliente(mc -> t.testeToque("roda")));
		palco.esperar(4);
		palco.foto("placa_com_gente");
		palco.fazerNoCliente(mc -> t.onClose());
		palco.esperar(20);
		final Vec3 ali = palco.noServidor(p -> Mutirao.testeEle().testeRoda(AMIGA.id()));
		palco.comando("gamemode creative @p");
		VilaCena.olhar(palco, ali.add(9, 6, 9), ali.add(0, 0.5, 0));
		palco.esperar(12);
		palco.foto("quem_assiste");
		palco.comando("gamemode survival @p");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(amiga(p), EventosRinha.Fim.FUGA));
		palco.conferirIgual(false, palco.noServidor(p -> Mutirao.testeEle().testeRoda(AMIGA.id()) != null), "quem foge sai da roda");
		palco.esperar(20);
	}

	// ---------------------------------------------------------------- a segunda pessoa

	private static ServerPlayer amiga(ServerPlayer p) {
		return FakePlayer.get(p.level().getServer().overworld(), AMIGA);
	}

	private void entraAmiga() {
		palco.fazerNoServidor(p -> {
			final ServerPlayer a = amiga(p);
			final Vec3 ele = Mutirao.testeCorpo().position();
			a.setPos(ele.x + 3, ele.y, ele.z);
			EquipeTreinador.gravar(a, new EquipeTreinador(java.util.stream.Stream.of("cocorak:60", "cocorrego:60", "esporoco:60").map(g -> Palco.galeto(g, p.getRandom())).toList(), List.of(), true, true));
			Mutirao.testeEle().testeEntrar(a, Mutirao.testeCorpo(), EquipeTreinador.de(a).equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		});
		palco.conferirIgual(true, palco.noServidor(p -> GerenciadorRinhas.emRinha(amiga(p))), "a amiga entrou na roda dela");
	}

	private boolean entrar() {
		final TelaDeTodos t = abrir();
		if (t == null)
			return false;
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("lutar")));
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(abriu, "e eu na minha");
		if (abriu)
			palco.fazerNoCliente(mc -> {
				if (mc.screen instanceof TelaRinha r) {
					r.fecharBoasVindas();
					r.acelerarSempre(true);
				}
			});
		return abriu;
	}

	private double[] barra() {
		return palco.noServidor(p -> Mutirao.testeEle().testeBarra());
	}

	private void dois() {
		if (!chegar("castoroco"))
			return;
		entraAmiga();
		final double so = barra()[1];
		if (!entrar())
			return;
		palco.conferirIgual(Math.round(2 * so * 100), Math.round(barra()[1] * 100), "cada pessoa pôs o mesmo na barra: " + so + " e " + barra()[1] + " galetos");
		LutaDeTeste.suaVez(palco);
		final Vec3 minha = palco.noServidor(p -> AcessoRinha.emCampo(p)[1].position()), dela = palco.noServidor(p -> AcessoRinha.emCampo(amiga(p))[1].position());
		palco.conferir(minha.distanceTo(dela) > 9, String.format(Locale.ROOT, "o meu e o dela estão a %.1f blocos um do outro", minha.distanceTo(dela)));
		palco.foto("luta_a_dois");
		palco.conferirIgual(1.5, palco.noServidor(p -> Math.round(AcessoRinha.emCampo(p)[1].getScale() * 100) / 100.0), "ele luta do tamanho que tinha deitado");
		// o que eu tiro sai da dela também
		final double antes = barra()[0];
		LutaDeTeste.jogar(palco, true);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.conferir(barra()[0] < antes, String.format(Locale.ROOT, "o que eu tiro sai da barra de todos: de %.2f para %.2f", antes, barra()[0]));
		// ela foge: leva o que não usou, e a minha barra volta ao meu tamanho
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(amiga(p), EventosRinha.Fim.FUGA));
		palco.conferirIgual(Math.round(so * 100), Math.round(barra()[1] * 100), "quem foge leva o que pôs: ficam " + barra()[1]);
		LutaDeTeste.jogar(palco, false);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.foto("sozinha_de_novo");
		palco.fazerNoServidor(p -> Mutirao.testeEsquecer(p.level()));
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA));
		palco.esperarAte(300, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));

		// e agora até o fim: ela cai, eu venço, e as duas ganham
		if (!chegar("quartzalo"))
			return;
		entraAmiga();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(amiga(p), EventosRinha.Fim.DERROTA));
		palco.conferirIgual(true, palco.noServidor(p -> Mutirao.testeOnde(p.level()) != null), "ela caiu e ele continua ali");
		Mutirao.testeAcordar();
		if (!entrar())
			return;
		final String placaAntes = naPlaca();
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> Mutirao.testeEle().testeSoFalta(0.01));
		LutaDeTeste.jogar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(600, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.esperar(20);
		palco.foto("venceu");
		palco.conferirIgual(List.of("mutirao_quartzalo"), palco.noServidor(Trofeus::de), "o desenho dele para o estandarte");
		palco.conferirIgual("", palco.noServidor(p -> Mutirao.testeQuem(p.level())), "a estrada está livre");
		palco.conferir(recados().contains(naVila()), "a vila agradece: " + recados());
		palco.conferirIgual(1, palco.noServidor(p -> Prendas.testeEsperam(p.level(), AMIGA.id())), "o prêmio da amiga, que não está no jogo, espera por ela");
		palco.fazerNoServidor(p -> {
			Prendas.receber(amiga(p));
			palco.conferirIgual(List.of("mutirao_quartzalo"), Trofeus.de(amiga(p)), "ela volta e ganha o mesmo");
			palco.conferir(amiga(p).getInventory().getNonEquipmentItems().stream().anyMatch(i -> !i.isEmpty()), "com o prato da terra");
			palco.conferirIgual(0, Prendas.testeEsperam(p.level(), AMIGA.id()), "uma vez só");
		});
		palco.conferirIgual("", placaAntes, "antes a placa não tinha nome nenhum");
		palco.conferir(palco.esperarAte(260, () -> naPlaca().contains("Wanjiru")), "os nomes estão na placa da vila: " + naPlaca());
		palco.conferirIgual(2, naPlaca().split(",").length, "os dois");
		fotoDaPlaca();
	}

	/** As placas da entrada desta vila que estão carregadas: os nomes da primeira que tem algum. */
	private String naPlaca() {
		final BlockPos b = placaDaEntrada();
		return b == null ? "sem placa" : palco.noServidor(p -> p.level().getBlockEntity(b) instanceof PlacaMemoria m ? String.join(",", m.ajudaram()) : "sumiu");
	}

	private BlockPos placaDaEntrada() {
		return palco.noServidor(p -> {
			final ServerLevel m = p.level();
			BlockPos melhor = null;
			for (Vilas.Entrada e : Vilas.entradas(m, vila.praca()))
				for (BlockPos b : BlockPos.betweenClosed(e.beira().offset(-14, -1, -14), e.beira().offset(14, 9, 14)))
					if (m.isLoaded(b) && m.getBlockEntity(b) instanceof PlacaMemoria && (melhor == null || b.distSqr(p.blockPosition()) < melhor.distSqr(p.blockPosition())))
						melhor = b.immutable();
			return melhor;
		});
	}

	private void fotoDaPlaca() {
		final BlockPos b = placaDaEntrada();
		if (b == null)
			return;
		final Vec3 fora = palco.noServidor(p -> Vilas.entradas(p.level(), vila.praca()).stream().min(java.util.Comparator.comparingDouble(e -> e.beira().distSqr(b))).orElseThrow().fora().getUnitVec3());
		palco.comando("gamemode creative @p");
		palco.contexto.getInput().resizeWindow(1600, 900);
		VilaCena.olhar(palco, Vec3.atCenterOf(b).add(fora.scale(4.5)).add(0, -0.4, 0), Vec3.atCenterOf(b));
		palco.esperar(12);
		palco.foto("placa_da_vila");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- quem perde, e quando ele cansa

	private void perde() {
		if (!chegar("mariposoco") || !entrar())
			return;
		LutaDeTeste.ateOFim(palco, false);
		palco.esperarAte(600, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.conferir(palco.esperarAte(100, () -> corpo() != null && palco.noServidor(p -> Mutirao.testeCorpo().isDormindo())), "venceu e tirou um cochilo");
		palco.foto("cochila");
		palco.conferirIgual(List.of(), palco.noServidor(Trofeus::de), "quem perde não ganha nada, por enquanto");
		TelaDeTodos t = abrir();
		palco.conferirIgual(DeTodos.Impede.JA_FOI, palco.noCliente(mc -> t == null ? null : t.testeImpede()), "uma tentativa por dia");
		palco.esperar(4);
		palco.foto("placa_ja_foi");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		Mutirao.testeAcordar();
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> Mutirao.testeCorpo().isDeitado())), "ele acorda e continua ali");
		palco.comando("time add 24000");
		palco.esperar(30);
		final TelaDeTodos amanha = abrir();
		palco.conferirIgual(DeTodos.Impede.NADA, palco.noCliente(mc -> amanha == null ? null : amanha.testeImpede()), "no outro dia tem de novo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void cansa() {
		if (!chegar("libeloco"))
			return;
		for (int dia = 1; dia <= 3; dia++) {
			palco.conferirIgual("libeloco", palco.noServidor(p -> Mutirao.testeQuem(p.level())), "dia " + dia + ": ele está na estrada");
			palco.comando("time add 24000");
			palco.esperar(30);
		}
		palco.conferirIgual("", palco.noServidor(p -> Mutirao.testeQuem(p.level())), "no fim do terceiro dia ele cansou");
		palco.conferirIgual(null, corpo(), "ninguém mais manda no corpo dele");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(20), g -> g.getScale() > 1.4f && !g.isDeitado()).size()) == 1), "ele se levanta");
		palco.foto("vai_embora");
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(30), g -> g.getScale() > 1.4f).isEmpty())), "e some no mato");
	}

	// ---------------------------------------------------------------- as vilas que nascem com o terreno

	private void mundo() {
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 3000", "weather clear", "tp @p 0 200 0");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
		final int querem = Integer.parseInt(System.getenv().getOrDefault("GALETO_AMOSTRA", "8"));
		final Set<Vila> vilas = new LinkedHashSet<>();
		for (int anel = 1; anel <= 8 && vilas.size() < querem; anel++)
			for (int lado = 0; lado < 4 && vilas.size() < querem; lado++) {
				final BlockPos daqui = new BlockPos((lado % 2 == 0 ? 1 : -1) * anel * 900, 64, (lado < 2 ? 1 : -1) * anel * 900);
				final Vila v = palco.noServidor(p -> Vilas.maisPerto(p.level(), daqui, 700));
				if (v != null)
					vilas.add(v);
			}
		final List<Integer> rodas = new ArrayList<>();
		int n = 0;
		for (Vila v : vilas) {
			Relogio.comandos(palco, "tp @p " + v.praca().getX() + " " + (v.praca().getY() + 50) + " " + v.praca().getZ());
			palco.chegar();
			final boolean viu = palco.esperarAte(900, () -> palco.noServidor(p -> p.level().isPositionEntityTicking(v.praca()) && Vilas.conhecida(p.level(), v.praca()) != null));
			final long desde = System.nanoTime();
			int andou = 0;
			palco.fazerNoServidor(p -> Mutirao.testeChegar(p.level(), List.copyOf(br.galetocraft.chefe.MutiraoRegras.N.teimosos().keySet()).get(rodas.size() % 6), v.praca()));
			boolean achou = false;
			for (int i = 0; i < 6 && !achou && !palco.noServidor(p -> Mutirao.testeQuem(p.level())).isEmpty(); i++) {
				achou = palco.esperarAte(i == 0 ? 120 : 240, () -> onde() != null || palco.noServidor(p -> Mutirao.testeQuem(p.level())).isEmpty()) && onde() != null;
				final BlockPos la = palco.noServidor(p -> Mutirao.testeNoMapa(p.level()));
				if (!achou && la != null) { // como quem segue a coroa do mapa
					andou++;
					Relogio.comandos(palco, "tp @p " + la.getX() + " " + (v.praca().getY() + 50) + " " + la.getZ());
				}
			}
			final BlockPos o = onde();
			final int cabem = achou ? palco.noServidor(p -> Mutirao.testeEle().testeRodas(p.level(), Vec3.atBottomCenterOf(o)).size()) : 0;
			rodas.add(cabem);
			palco.log(String.format(Locale.ROOT, "%s de %s em %s%s: %s, %d rodas, a %.0f blocos do largo, em %.1f s, seguindo o mapa %d vezes", v.tamanho(), v.estilo(), v.praca().toShortString(),
					viu ? "" : " (não carregou)", achou ? "deitou em " + o.toShortString() : "não achou lugar", cabem,
					achou ? Math.hypot(o.getX() - v.praca().getX(), o.getZ() - v.praca().getZ()) : 0, (System.nanoTime() - desde) / 1e9, andou));
			if (achou && n < 5) {
				palco.esperarAte(100, () -> corpo() != null);
				final Vec3 meio = Vec3.atBottomCenterOf(o), fora = meio.subtract(Vec3.atBottomCenterOf(v.praca())).multiply(1, 0, 1).normalize();
				VilaCena.olhar(palco, meio.add(fora.scale(12)).add(0, 8, 0), meio.add(fora.scale(-7)));
				palco.esperar(20);
				palco.foto("mundo_" + n++ + "_" + v.estilo() + "_" + v.tamanho());
			}
		}
		palco.log("rodas em cada vila: " + rodas);
		palco.conferir(rodas.stream().noneMatch(r -> r == 0), "em toda vila ele acha onde deitar: " + rodas);
		palco.conferir(rodas.stream().filter(r -> r >= 2).count() * 10 >= rodas.size() * 7L, "em sete de cada dez cabem duas pessoas ou mais");
		palco.fazerNoServidor(p -> Mutirao.testeEsquecer(p.level()));
	}
}
