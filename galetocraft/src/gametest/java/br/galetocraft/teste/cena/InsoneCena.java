package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.DeTodos;
import br.galetocraft.chefe.Insone;
import br.galetocraft.chefe.InsoneRegras;
import br.galetocraft.chefe.Prendas;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaDeTodos;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.Recados;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.Ouvido;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * O galo que não dorme, no jogo de verdade: o trovão e a chegada, o canto fora de hora, a estrada de uma vila à outra (com corpo e sem corpo),
 * o cansaço que não volta, o sono no largo e o que ganha quem ajudou. Com GALETO_MUNDO=inteiro, uma viagem inteira por terreno de verdade.
 * GALETO_INSONE=chega,anda,cansa,dorme,sozinho roda só algumas partes.
 */
public final class InsoneCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_INSONE", "").split(","));
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "estepe");
	private static final GameProfile AMIGO = new GameProfile(UUID.nameUUIDFromBytes("amigo do insone".getBytes()), "Temujin");
	private Palco palco;
	private VilaCena.Lugar vila, outra;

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
		if (faz("anda"))
			outra = VilaCena.erguer(palco, "sitio", ESTILO, 1200, 360);
		parte("chega", this::chega);
		parte("anda", this::anda);
		parte("cansa", this::cansa);
		parte("dorme", this::dorme);
		parte("sozinho", this::sozinho);
		palco.fazerNoServidor(p -> {
			Insone.testeEsquecer(p.level());
			Trofeus.testePor(p, List.of());
		});
		palco.comando("gamerule minecraft:advance_time true");
		palco.limpar();
	}

	private static boolean faz(String nome) {
		return SO.get(0).isEmpty() || SO.contains(nome);
	}

	private void parte(String nome, Runnable acao) {
		if (!faz(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode survival @p");
		palco.comando("time set 12200");
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		palco.fazerNoServidor(p -> {
			Insone.testeEsquecer(p.level());
			Trofeus.testePor(p, List.of());
			Recados.testeEsquecer(p);
		});
		conhecer(vila);
		acao.run();
	}

	private void conhecer(VilaCena.Lugar l) {
		palco.comando("tp @p " + l.praca().getX() + " " + (l.praca().getY() + 1) + " " + l.praca().getZ());
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> Vilas.conhecida(p.level(), l.praca()) != null)), "conheci a vila de " + l.praca().toShortString());
	}

	private Vila deVerdade(VilaCena.Lugar l) {
		return palco.noServidor(p -> Vilas.conhecida(p.level(), l.praca()));
	}

	private static String especie() {
		return DadosGaletocraft.get().especie("frankoco").nome();
	}

	private static String nome() {
		return Textos.s("insone.nome", especie());
	}

	private GaloEntity corpo() {
		return palco.noServidor(p -> Insone.testeCorpo());
	}

	private BlockPos aqui() {
		return palco.noServidor(p -> Insone.testeAqui(p.level()));
	}

	private String oQueFaz() {
		return palco.noServidor(p -> Insone.testeFaz());
	}

	private String recados() {
		return palco.noCliente(mc -> String.join(" | ", Recados.de(mc.player).stream().map(r -> r.texto().getString()).toList()));
	}

	private static double longe(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	/** Ele acorda perto desta vila; a pessoa vai pela porteira mais perto até onde ele está. */
	private boolean chegar() {
		palco.fazerNoServidor(p -> Insone.testeAcordar(p.level(), Vilas.conhecida(p.level(), vila.praca())));
		final BlockPos saida = palco.noServidor(p -> Vilas.entradas(p.level(), vila.praca()).getFirst()).beira();
		palco.comando("tp @p " + saida.getX() + " " + (saida.getY() + 1) + " " + saida.getZ());
		palco.chegar();
		final boolean achou = palco.esperarAte(700, () -> palco.noServidor(p -> Insone.testeLugar()) != null);
		palco.conferir(achou, "ele acha onde ficar, na saída da vila");
		if (!achou)
			return false;
		irAteEle(5.5);
		final boolean esta = palco.esperarAte(200, () -> corpo() != null);
		palco.conferir(esta, "o corpo dele está lá");
		return esta;
	}

	private void irAteEle(double longe) {
		final BlockPos o = aqui();
		palco.fazerNoServidor(p -> p.teleportTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5 + longe));
		palco.chegar();
	}

	// ---------------------------------------------------------------- ele chega

	private void chega() {
		if (!chegar())
			return;
		palco.conferir(recados().contains(Textos.s("insone.chegou", especie(), deVerdade(vila).nome())), "a conversa conta: " + recados());
		palco.conferir(palco.esperarAte(100, () -> MapaCena.noMapa(palco, "insone")), "e ele está no mapa");
		final BlockPos o = aqui();
		palco.log(String.format(Locale.ROOT, "está em %s, a %.0f blocos do meio do largo", o.toShortString(), longe(o, vila.praca())));
		palco.conferir(palco.noServidor(p -> Vilas.peca(p.level(), o) == null), "fora das casas e das ruas da vila");
		palco.conferirIgual(Papel.CHEFE, palco.noServidor(p -> Insone.testeCorpo().papel()), "com corpo de chefe");
		palco.conferirIgual("fica", oQueFaz(), "parado na saída da vila");
		palco.comando("time set 14000");
		palco.acordar(16);
		palco.conferirIgual(false, palco.noServidor(p -> Insone.testeCorpo().isDormindo()), "acordado no meio da noite");
		// canta fora de hora, e não só uma vez
		Ouvido.SONS.clear();
		final int[] cantos = { 0 };
		for (int i = 0; i < 12 && cantos[0] < 2; i++) {
			Relogio.acelerar(palco, 200);
			palco.esperar(3);
			cantos[0] = (int) Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto")).count();
		}
		palco.conferir(cantos[0] >= 2, "canta fora de hora: ouvi " + cantos[0]);
		palco.conferir(longe(aqui(), o) <= 2, "e não sai do lugar à noite: andou " + longe(aqui(), o));
		palco.comando("gamemode creative @p");
		palco.contexto.getInput().resizeWindow(1600, 900);
		final Vec3 meio = Vec3.atBottomCenterOf(o), fora = meio.subtract(Vec3.atBottomCenterOf(vila.praca())).multiply(1, 0, 1).normalize();
		VilaCena.olhar(palco, meio.add(fora.scale(6)).add(fora.yRot(1.57f).scale(2)).add(0, 2.4, 0), meio.add(0, 1.6, 0));
		palco.esperar(12);
		palco.foto("de_noite_perto");
		VilaCena.olhar(palco, meio.add(fora.scale(14)).add(0, 6, 0), meio.add(fora.scale(-8)));
		palco.esperar(12);
		palco.foto("de_noite_na_saida");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
	}

	// ---------------------------------------------------------------- a estrada

	private void anda() {
		conhecer(outra);
		conhecer(vila);
		if (!chegar())
			return;
		palco.comando("time set 1000");
		final BlockPos de = aqui();
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> Insone.testePartir(p.level(), Vilas.conhecida(p.level(), outra.praca()), 1.6));
		palco.conferirIgual("anda", oQueFaz(), "amanheceu: ele segue para a outra vila");
		// de longe (15 blocos), vendo cada passo
		final List<Double> passos = new ArrayList<>();
		final Vec3[] antes = { palco.noServidor(p -> Insone.testeCorpo().position()) };
		for (int i = 0; i < 12; i++) {
			atras(16);
			palco.esperar(20);
			final Vec3 a = palco.noServidor(p -> Insone.testeCorpo() == null ? null : Insone.testeCorpo().position());
			if (a != null) {
				passos.add(a.subtract(antes[0]).horizontalDistance());
				antes[0] = a;
			}
		}
		palco.log("blocos por segundo: " + passos.stream().map(d -> String.format(Locale.ROOT, "%.1f", d)).toList());
		palco.conferir(longe(aqui(), de) > 10, "ele anda: em 12 segundos foi a " + Math.round(longe(aqui(), de)) + " blocos dali");
		palco.conferir(passos.stream().allMatch(d -> d < 4), "sem pular de um lugar para outro");
		palco.contexto.getInput().resizeWindow(1600, 900);
		deLado(7, 2);
		palco.foto("na_estrada");
		palco.contexto.getInput().resizeWindow(854, 480);
		// alguém chega perto: ele espera um pouco, e depois segue
		palco.comando("gamemode survival @p");
		irAteEle(4);
		palco.esperar(30);
		final BlockPos parou = aqui();
		palco.esperar(60);
		palco.conferir(longe(aqui(), parou) <= 1, "comigo perto ele para e espera");
		palco.foto("espera");
		Relogio.acelerar(palco, InsoneRegras.N.espera() * 20 + 40);
		palco.esperar(60);
		palco.conferir(longe(aqui(), parou) > 3, "mas não para sempre: já está a " + Math.round(longe(aqui(), parou)) + " blocos");
		// ninguém por perto: o corpo some e a conta continua
		final BlockPos dali = aqui();
		palco.comando("gamemode creative @p");
		palco.comando("tp @p " + (dali.getX() + 400) + " -50 " + dali.getZ());
		palco.chegar();
		palco.conferir(palco.esperarAte(100, () -> corpo() == null), "longe de todos ele não tem corpo");
		final long falta = Math.round(longe(aqui(), outra.praca()));
		Relogio.acelerar(palco, 400);
		palco.conferir(falta - longe(aqui(), outra.praca()) > 15, "e continua a andar: faltavam " + falta + ", faltam " + Math.round(longe(aqui(), outra.praca())));
		// quem o espera na outra vila o vê chegar
		palco.comando("tp @p " + outra.praca().getX() + " " + (outra.praca().getY() + 20) + " " + outra.praca().getZ());
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !Vilas.entradas(p.level(), outra.praca()).isEmpty())), "as porteiras da outra vila já se conhecem");
		final BlockPos porteira = palco.noServidor(p -> Vilas.entradas(p.level(), outra.praca())).stream().map(Vilas.Entrada::beira)
				.min(java.util.Comparator.comparingDouble(b -> longe(b, dali))).orElse(outra.praca());
		palco.comando("tp @p " + (porteira.getX() + 12) + " " + (porteira.getY() + 6) + " " + porteira.getZ());
		palco.chegar();
		palco.log("espero por ele na porteira de " + porteira.toShortString() + "; as da vila: "
				+ palco.noServidor(p -> Vilas.entradas(p.level(), outra.praca())).stream().map(e -> e.beira().toShortString()).toList());
		final StringBuilder caminho = new StringBuilder();
		for (int i = 0; i < 60 && !oQueFaz().equals("fica"); i++) {
			Relogio.acelerar(palco, 60);
			final BlockPos a = aqui();
			caminho.append(String.format(Locale.ROOT, " %d,%d%s", a.getX(), a.getZ(), corpo() == null ? "" : "*"));
		}
		palco.log("o caminho dele (* = com corpo):" + caminho);
		palco.conferirIgual("fica", oQueFaz(), "chegou à outra vila");
		final BlockPos la = aqui();
		palco.log(String.format(Locale.ROOT, "chegou em %s, a %.0f blocos do largo dela; o lugar que achou é %s", la.toShortString(), longe(la, outra.praca()), palco.noServidor(p -> Insone.testeLugar())));
		palco.conferir(palco.noServidor(p -> Insone.testeLugar()) != null && longe(la, palco.noServidor(p -> Insone.testeLugar())) < 3, "e ficou no chão que achou na saída dela");
		palco.conferir(palco.noServidor(p -> Vilas.peca(p.level(), la) == null), "fora das casas");
		palco.conferir(recados().contains(Textos.s("insone.outra", nome(), deVerdade(outra).nome())), "e todos ficam sabendo: " + recados());
		palco.conferirIgual(List.of(vila.praca(), outra.praca()), palco.noServidor(p -> Insone.testeParadas()), "duas vilas, na ordem");
		palco.conferir(palco.esperarAte(25, () -> corpo() != null), "com corpo, porque estou vendo: " + Math.round(longe(la, porteira)) + " blocos da porteira em que espero");
		palco.contexto.getInput().resizeWindow(1600, 900);
		deLado(8, 3);
		palco.foto("na_outra_vila");
		palco.contexto.getInput().resizeWindow(854, 480);
	}

	/** A câmera atrás dele, a esta distância. */
	private void atras(double quanto) {
		final BlockPos a = aqui();
		palco.comando("tp @p " + (a.getX() + 0.5 + quanto) + " " + (a.getY() + 5) + " " + (a.getZ() + 0.5) + " 90 15");
	}

	private void deLado(double quanto, double alto) {
		final BlockPos a = aqui();
		VilaCena.olhar(palco, Vec3.atBottomCenterOf(a).add(quanto, alto, quanto * 0.6), Vec3.atBottomCenterOf(a).add(0, 1.2, 0));
		palco.esperar(6);
	}

	// ---------------------------------------------------------------- o cansaço

	private TelaDeTodos abrir() {
		if (!palco.esperarAte(200, () -> corpo() != null)) {
			palco.conferir(false, "ele está no lugar dele");
			return null;
		}
		final UUID id = palco.noServidor(p -> Insone.testeCorpo().getUUID());
		for (int i = 0; i < 4 && !palco.tela().equals("TelaDeTodos"); i++) {
			RinhaNoPalco.mirar(palco, id, 5);
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			palco.esperarAte(20, () -> palco.tela().equals("TelaDeTodos"));
		}
		palco.conferirIgual("TelaDeTodos", palco.tela(), "lançar contra ele abre a placa");
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaDeTodos t && t.testeToque("agora_nao") != null));
		return palco.noCliente(mc -> mc.screen instanceof TelaDeTodos t ? t : null);
	}

	private boolean entrar() {
		final TelaDeTodos t = abrir();
		if (t == null)
			return false;
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque("lutar")));
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(abriu, "a Rinha começa");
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
		return palco.noServidor(p -> Insone.testeEle().testeBarra());
	}

	private void acabarACena() {
		palco.esperarAte(600, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
		palco.esperar(10);
	}

	private static ServerPlayer amigo(ServerPlayer p) {
		return FakePlayer.get(p.level().getServer().overworld(), AMIGO);
	}

	private void cansa() {
		if (!chegar())
			return;
		final TelaDeTodos t = abrir();
		if (t == null)
			return;
		palco.esperar(6);
		palco.foto("placa");
		palco.conferirIgual(DeTodos.Impede.NADA, palco.noCliente(mc -> t.testeImpede()), "dá para entrar");
		palco.conferirIgual(Math.round(InsoneRegras.N.vigor() * 100), Math.round(barra()[0] * 100), "ele está inteiro: " + barra()[0] + " galetos");
		palco.fazerNoCliente(mc -> t.onClose());
		if (!entrar())
			return;
		LutaDeTeste.suaVez(palco);
		for (int i = 0; i < 6 && barra()[0] > InsoneRegras.N.vigor() - 0.3; i++) {
			LutaDeTeste.jogar(palco, true);
			palco.esperar(4);
			LutaDeTeste.suaVez(palco);
		}
		palco.foto("luta");
		final double ficou = barra()[0];
		palco.conferir(ficou < InsoneRegras.N.vigor(), String.format(Locale.ROOT, "cansei um pouco dele: falta %.2f", ficou));
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		acabarACena();
		palco.esperar(40);
		palco.conferirIgual(Math.round(ficou * 100), Math.round(barra()[0] * 100), "fugi, e o que cansei não volta");
		// de noite para o dia também não, e posso lutar de novo na mesma hora
		final TelaDeTodos de_novo = abrir();
		palco.conferirIgual(DeTodos.Impede.NADA, palco.noCliente(mc -> de_novo == null ? null : de_novo.testeImpede()), "e já posso tentar outra vez");
		palco.conferirIgual(Math.round(ficou * 100), palco.noCliente(mc -> de_novo == null ? 0L : (long) Math.round(de_novo.testeAgora().resta() * 100)), "a placa mostra o que falta");
		palco.esperar(4);
		palco.foto("placa_cansado");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// quem perde também cansou o dele
		if (!entrar())
			return;
		LutaDeTeste.ateOFim(palco, false);
		acabarACena();
		palco.conferir(barra()[0] <= ficou + 0.001, String.format(Locale.ROOT, "perdi, e o cansaço fica: falta %.2f", barra()[0]));
		palco.conferirIgual(List.of(), palco.noServidor(Trofeus::de), "quem perde não ganha nada, por enquanto");
		palco.conferirIgual("fica", oQueFaz(), "e ele continua acordado");
	}

	// ---------------------------------------------------------------- enfim, sono

	private void dorme() {
		if (!chegar())
			return;
		palco.comando("time set 14000");
		// um amigo o cansa um pouco e vai embora do jogo
		palco.fazerNoServidor(p -> {
			final ServerPlayer a = amigo(p);
			final Vec3 ele = Insone.testeCorpo().position();
			a.setPos(ele.x + 3, ele.y, ele.z);
			EquipeTreinador.gravar(a, new EquipeTreinador(java.util.stream.Stream.of("cocorak:60", "cocorrego:60", "esporoco:60").map(g -> Palco.galeto(g, p.getRandom())).toList(), List.of(), true, true));
			Insone.testeEle().testeEntrar(a, Insone.testeCorpo(), EquipeTreinador.de(a).equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		});
		palco.conferirIgual(true, palco.noServidor(p -> GerenciadorRinhas.emRinha(amigo(p))), "um amigo entrou na roda dele");
		for (int i = 0; i < 40 && barra()[0] > InsoneRegras.N.vigor() - 0.05; i++) {
			final int qual = i % 4;
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAgir(amigo(p), new RedeRinha.Acao("golpe", qual, 0, -1, -1)));
			palco.esperar(20);
		}
		palco.conferir(barra()[0] < InsoneRegras.N.vigor(), "e cansou um pouco dele: falta " + barra()[0]);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(amigo(p), EventosRinha.Fim.FUGA));
		if (!entrar())
			return;
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> Insone.testeEle().testeSoFalta(0.01));
		LutaDeTeste.jogar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		acabarACena();
		palco.conferir(List.of("vai_dormir", "dorme").contains(oQueFaz()), "enfim ele ficou com sono: " + oQueFaz());
		palco.foto("com_sono");
		palco.conferirIgual(List.of(InsoneRegras.TROFEU), palco.noServidor(Trofeus::de), "o desenho dele para o estandarte");
		palco.conferir(palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().anyMatch(i -> i.getItemHolder().getRegisteredName().equals("galetocraft:" + InsoneRegras.REDE))), "e a rede para o terreiro");
		palco.conferir(recados().contains(deVerdade(vila).nome().getString()), "a vila agradece: " + recados());
		palco.conferirIgual(1, palco.noServidor(p -> Prendas.testeEsperam(p.level(), AMIGO.id())), "o prêmio de quem não está no jogo espera por ele");
		// vai até o largo e dorme
		palco.comando("gamemode creative @p");
		int voltas = 0;
		for (; voltas < 80 && oQueFaz().equals("vai_dormir"); voltas++) {
			atras(12);
			palco.esperar(20);
		}
		palco.conferirIgual("dorme", oQueFaz(), "deitou em " + voltas + " segundos");
		palco.conferir(palco.esperarAte(60, () -> corpo() != null && palco.noServidor(p -> Insone.testeCorpo().isDormindo())), "de olho fechado");
		final BlockPos cama = aqui();
		final double doMeio = longe(cama, vila.praca());
		palco.conferir(doMeio >= 9.5 && doMeio <= 18, String.format(Locale.ROOT, "no largo da vila, fora da roda: a %.1f blocos do meio", doMeio));
		palco.contexto.getInput().resizeWindow(1600, 900);
		deLado(6, 3);
		palco.foto("dormindo_no_largo");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.conferir(palco.esperarAte(100, () -> MapaCena.noMapa(palco, "insone")), "o mapa ainda o mostra");
		// quem o toca só ouve que é para não acordar
		palco.comando("gamemode survival @p");
		irAteEle(2.5);
		palco.fazerNoServidor(p -> Insone.testeEle().tocar(p, Insone.testeCorpo(), "insone:frankoco"));
		palco.esperar(4);
		palco.conferirIgual("nenhuma", palco.tela(), "tocar nele não abre nada");
		palco.comando("time set 1000");
		palco.comando("time add 24000");
		palco.esperar(30);
		palco.conferirIgual("dorme", oQueFaz(), "dorme o dia inteiro");
		palco.comando("time add 24000");
		palco.esperar(30);
		palco.conferirIgual("", oQueFaz(), "e acorda na outra manhã");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(30), g -> g.especie().equals("frankoco") && g.papel() != Papel.MORADOR && !g.isDormindo()).size()) >= 1), "ele se levanta");
		palco.foto("acordou");
	}

	private void sozinho() {
		if (!chegar())
			return;
		final BlockPos o = aqui();
		palco.comando("time set 1000");
		for (int noite = 1; noite <= InsoneRegras.N.noites(); noite++) {
			palco.conferirIgual("fica", oQueFaz(), "noite " + noite + ": sem outra vila por perto, ele fica nesta");
			palco.conferir(longe(o, aqui()) < 3, "no mesmo lugar");
			palco.comando("time add 24000");
			// a conta das vilas em volta é feita aos poucos
			palco.esperarAte(100, () -> palco.noServidor(p -> Vilas.sabeEmVolta(p.level(), vila.praca())));
			palco.esperar(40);
		}
		palco.conferirIgual("", oQueFaz(), "passou a última noite: ele dormiu sozinho");
		palco.conferirIgual(null, corpo(), "ninguém mais manda no corpo dele");
		palco.conferirIgual(List.of(), palco.noServidor(Trofeus::de), "e ninguém ganha nada");
	}

	// ---------------------------------------------------------------- terreno de verdade

	private void mundo() {
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 1000", "weather clear", "tp @p 0 200 0");
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
		final Vila de = palco.noServidor(p -> Vilas.maisPerto(p.level(), new BlockPos(0, 64, 0), 2500));
		if (de == null) {
			palco.conferir(false, "há uma vila perto do começo");
			return;
		}
		Relogio.comandos(palco, "tp @p " + de.praca().getX() + " " + (de.praca().getY() + 50) + " " + de.praca().getZ());
		palco.chegar();
		palco.esperarAte(900, () -> palco.noServidor(p -> p.level().isPositionEntityTicking(de.praca()) && Vilas.conhecida(p.level(), de.praca()) != null));
		palco.fazerNoServidor(p -> Insone.testeAcordar(p.level(), de));
		for (int i = 0; i < 6 && palco.noServidor(p -> Insone.testeLugar()) == null; i++) {
			palco.esperarAte(200, () -> palco.noServidor(p -> Insone.testeLugar()) != null);
			final BlockPos la = palco.noServidor(p -> Insone.testeNoMapa());
			if (la != null)
				Relogio.comandos(palco, "tp @p " + la.getX() + " " + (de.praca().getY() + 40) + " " + la.getZ());
		}
		palco.conferir(palco.noServidor(p -> Insone.testeLugar()) != null, "ele acha onde ficar em " + de.estilo());
		// amanhece: a vila mais perto, achada só por conta, um quadrado por segundo
		final long desde = System.nanoTime();
		palco.comando("time add 24000");
		palco.conferir(palco.esperarAte(2400, () -> oQueFaz().equals("anda")), "de manhã ele segue viagem");
		final List<BlockPos> paradas = palco.noServidor(p -> Insone.testeParadas());
		if (paradas.size() < 2)
			return;
		final BlockPos ate = paradas.getLast();
		palco.log(String.format(Locale.ROOT, "de %s para %s: %.0f blocos; levou %.0f s para escolher", de.praca().toShortString(), ate.toShortString(), longe(de.praca(), ate), (System.nanoTime() - desde) / 1e9));
		palco.fazerNoServidor(p -> Insone.testePressa(2.8));
		int semCorpo = 0, pulos = 0, segundos = 0, parado = 0;
		Vec3 antes = Vec3.atBottomCenterOf(aqui());
		final double total = longe(aqui(), ate);
		for (; segundos < 420 && oQueFaz().equals("anda"); segundos++) {
			final BlockPos a = aqui();
			final Vec3 rumo = Vec3.atBottomCenterOf(ate).subtract(Vec3.atBottomCenterOf(a)).multiply(1, 0, 1).normalize();
			palco.fazerNoServidor(p -> p.connection.teleport(a.getX() - rumo.x * 13, Math.max(a.getY(), p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) (a.getX() - rumo.x * 13),
					(int) (a.getZ() - rumo.z * 13))) + 7, a.getZ() - rumo.z * 13, (float) Math.toDegrees(Math.atan2(-rumo.x, rumo.z)), 25));
			palco.esperar(20);
			final boolean tem = corpo() != null;
			final Vec3 b = tem ? palco.noServidor(p -> Insone.testeCorpo() == null ? null : Insone.testeCorpo().position()) : Vec3.atBottomCenterOf(aqui() == null ? ate : aqui());
			if (b == null)
				continue;
			final double foi = b.subtract(antes).horizontalDistance();
			semCorpo += tem ? 0 : 1;
			pulos += tem && foi > 5 ? 1 : 0;
			parado += tem && foi < 0.5 ? 1 : 0;
			antes = b;
			if (segundos % 40 == 20)
				palco.foto("estrada_" + segundos);
			if (segundos % 30 == 0)
				palco.log(String.format(Locale.ROOT, "%d s: em %s, faltam %.0f; sem corpo %d s, parado %d s, pulos %d", segundos, aqui() == null ? "?" : aqui().toShortString(), longe(aqui() == null ? ate : aqui(), ate), semCorpo, parado, pulos));
		}
		palco.log(String.format(Locale.ROOT, "andou %.0f blocos em %d s; sem corpo %d s, parado %d s, pulos %d; ficou em %s, a %.0f blocos do largo", total, segundos, semCorpo, parado, pulos, aqui().toShortString(), longe(aqui(), ate)));
		palco.conferirIgual("fica", oQueFaz(), "chegou à outra vila a pé");
		palco.conferir(palco.noServidor(p -> Insone.testeLugar()) != null, "e achou onde ficar");
		palco.conferir(semCorpo * 3 <= segundos, "quase sempre à vista de quem o segue: " + semCorpo + " de " + segundos + " s sem corpo");
		palco.esperar(20);
		palco.foto("chegou");
		palco.fazerNoServidor(p -> Insone.testeEsquecer(p.level()));
	}
}
