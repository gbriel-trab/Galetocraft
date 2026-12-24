package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.BandosProntos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.spawn.Encontros;
import br.galetocraft.teste.Rede;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sair do servidor dedicado e entrar de novo (GALETO_DEDICADO=Reentrada) com um galeto no braço, montado, no meio da Rinha, na cena do
 * fim, com uma Lenda à espera da última Pena e sentado na arquibancada: nada se perde, nada dobra e nada fica para trás. Quem ficou no servidor continua a vida.
 * E o servidor que para no meio da Rinha.
 */
public final class ReentradaCena implements CenaNoJogo {
	private static final String ZE = "Ze";
	private static final BlockPos POLEIRO = new BlockPos(-6, -60, 9);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!Rede.dedicado()) {
			palco.conferir(false, "esta cena precisa de GALETO_DEDICADO=Reentrada");
			return;
		}
		final List<UUID> ids = palco.bando("taturico:12", "pirococo:20", "axococo:9", "vagalo:10", "faiscoco:8", "quartzalo:7");
		palco.fazerNoServidor(p -> {
			final var esp = DadosGaletocraft.get().especie("cocorak");
			Descobertas.sincronizarBando(p);
			Descobertas.capturar(p, esp, br.galetocraft.galo.Individuo.novo(esp, p.getRandom(), 5));
			p.setAttached(PenaDoJogador.TIPO, PenaDoJogador.xp(p) + 77);
			Plumas.vencer(p, "ventania");
			BandosProntos.atender(p, new BandosProntos.Pedido(true, 1));
			PoleiroCena.por(p, POLEIRO);
			p.teleportTo(-5.5, -60, 6.5);
			Moradores.atender(p, new Moradores.Morar(POLEIRO, ids.get(5), true));
			Compadre.entrar(p, ZE, 4.5, 3.5, "cocorrego:9", "vagalo:10");
		});
		palco.esperar(30);
		palco.conferirIgual(1, palco.noServidor(p -> Moradores.de(p).size()), "um morador no poleiro");
		noBraco(ids);
		montado(ids);
		naRinha(ids);
		naCenaDoFim();
		comALendaTonta();
		naArquibancada();
		oServidorPara(ids);
		palco.fazerNoServidor(p -> Compadre.sair(p, ZE));
		palco.comando("setblock -6 -60 9 air");
		palco.esperar(5);
	}

	// ---- atalhos ----

	/** Tudo o que é do jogador. */
	private static String dados(Player p) {
		return EquipeTreinador.CODEC.encodeStart(JsonOps.INSTANCE, EquipeTreinador.de(p)).getOrThrow() + "|" + new java.util.TreeMap<>(Descobertas.de(p).especies()) + new java.util.TreeMap<>(Descobertas.de(p).pistas()) + "|" + PenaDoJogador.xp(p) + "|"
				+ p.getAttachedOrElse(Plumas.TIPO, List.of()) + "|" + new java.util.TreeMap<>(Moradores.de(p)) + "|" + BandosProntos.de(p, 1);
	}

	/** Sai, confere o servidor vazio dele, e entra de novo. Os dados têm de voltar iguais, no servidor e na tela. */
	private void sairEEntrar(String quando, Consumer<ServerLevel> semEle) {
		final String antes = palco.noServidor(ReentradaCena::dados);
		Rede.sair();
		palco.esperar(12);
		palco.servidor.runOnServer(s -> semEle.accept(s.overworld()));
		Rede.entrar();
		palco.esperar(25);
		palco.conferirIgual(antes, palco.noServidor(ReentradaCena::dados), quando + ": no servidor volta tudo igual");
		palco.conferirIgual(antes, palco.noCliente(mc -> dados(mc.player)), quando + ": e na tela também");
	}

	private static List<GaloEntity> doPapel(ServerLevel m, Papel papel) {
		return todos(m).stream().filter(GaloEntity.class::isInstance).map(GaloEntity.class::cast).filter(g -> g.papel() == papel).toList();
	}

	private static List<Entity> todos(ServerLevel m) {
		final List<Entity> l = new java.util.ArrayList<>();
		m.getAllEntities().forEach(l::add);
		return l;
	}

	/** Peças da arena, feno, galinhas e cópias que lutam. */
	private static long sobras(ServerLevel m) {
		return todos(m).stream().filter(e -> e instanceof Display || e instanceof Interaction || e instanceof br.galetocraft.rinha.GalinhaTorcida
				|| e instanceof GaloEntity g && (g.papel() == Papel.EM_CAMPO || g.papel() == Papel.PLATEIA)).count();
	}

	// ---- cenas ----

	private void noBraco(List<UUID> ids) {
		palco.fazerNoServidor(p -> {
			p.teleportTo(0.5, -60, 0.5);
			ColoEMontaria.pedir(p, ids.get(0));
			final ServerPlayer z = Compadre.achar(p, ZE);
			ColoEMontaria.pedir(z, EquipeTreinador.de(z).equipe().get(1).id());
		});
		palco.esperar(6);
		sairEEntrar("com um galeto no braço", m -> {
			palco.conferirIgual(0, doPapel(m, Papel.COMPANHIA).size(), "nenhuma cópia ficou no mundo sem o dono");
			palco.conferir(m.players().stream().anyMatch(z -> Colo.de(z) != null), "Zé continua com o dele no braço");
		});
		palco.conferirIgual("taturico", palco.noCliente(mc -> Colo.de(mc.player) == null ? "" : Colo.de(mc.player).especie()), "entrei com ele no braço");
		palco.conferirIgual("vagalo", palco.noCliente(mc -> mc.level.players().stream().filter(z -> z != mc.player).map(Colo::de)
				.filter(java.util.Objects::nonNull).map(Colo::especie).findFirst().orElse("ninguém")), "e vejo o que Zé já tinha no braço antes de eu chegar");
		palco.comando("tp @p 0.5 -60 0.5 -45 5");
		palco.esperar(10);
		palco.foto("1_braco");
		palco.fazerNoServidor(p -> Compadre.achar(p, ZE).removeAttached(Colo.TIPO));
		// ele desce para passear: agora há um corpo no mundo, que tem de sumir junto com o dono
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> ColoEMontaria.clicouNoBloco(p, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(0.5, -60, 2.5), Direction.UP, new BlockPos(0, -61, 2), false)));
		palco.conferirIgual(1, palco.noServidor(p -> doPapel(p.level(), Papel.COMPANHIA).size()), "ele desceu do braço e passeia");
		sairEEntrar("com o galeto passeando", m -> palco.conferirIgual(0, doPapel(m, Papel.COMPANHIA).size(), "quem passeava some junto com o dono"));
		palco.conferirIgual(0, palco.noServidor(p -> doPapel(p.level(), Papel.COMPANHIA).size() + doPapel(p.level(), Papel.MATO).size()), "e está de volta no Bando, não no mato");
	}

	private void montado(List<UUID> ids) {
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, ids.get(1)));
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> mc.player.getVehicle() instanceof GaloEntity)), "montei");
		sairEEntrar("montado", m -> palco.conferirIgual(0, doPapel(m, Papel.MONTARIA).size(), "a montaria não fica no mundo"));
		palco.conferirIgual(0, palco.noServidor(p -> doPapel(p.level(), Papel.MONTARIA).size() + doPapel(p.level(), Papel.MATO).size()), "nem volta comigo, nem vira galeto do mato");
		palco.conferir(palco.noServidor(p -> !p.isPassenger() && p.position().distanceTo(new Vec3(0.5, -60, 0.5)) < 4), "de pé, onde eu estava");
	}

	private void naRinha(List<UUID> ids) {
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, ids.get(0)));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "axococo:12"), "Rinha contra um indomado");
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> sobras(p.level())) > 5, "a arena está montada");
		sairEEntrar("no meio da Rinha", m -> {
			palco.conferirIgual(0L, sobras(m), "a arena, a torcida e o meu galeto saíram do mundo");
			palco.conferirIgual(1, doPapel(m, Papel.MATO).size(), "o indomado ficou");
			palco.conferir(doPapel(m, Papel.MATO).stream().noneMatch(g -> g.emRinha() || g.isInvulnerable()), "e está livre");
		});
		palco.conferirIgual("nenhuma", palco.tela(), "volto sem a tela da Rinha");
		palco.conferir(palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)), "e fora dela");
		palco.conferirIgual("taturico", palco.noCliente(mc -> Colo.de(mc.player) == null ? "ninguém" : Colo.de(mc.player).especie()), "e com quem estava no braço antes dela");
		// quem sai no meio volta com a câmera da Rinha, girada para o lado: mira nele de novo
		palco.fazerNoServidor(p -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, doPapel(p.level(), Papel.MATO).getFirst().getBoundingBox().getCenter()));
		palco.esperar(4);
		palco.conferir(LutaDeTeste.lancar(palco), "dá para lutar de novo com ele");
	}

	private void naCenaDoFim() {
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(GerenciadorRinhas::emCena)), "a cena do fim começa");
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> sobras(p.level())) > 5, "e está montada");
		sairEEntrar("na cena do fim", m -> {
			palco.conferirIgual(0L, sobras(m), "a cena se desmonta quando saio");
			palco.conferirIgual(0, doPapel(m, Papel.MATO).size(), "o vencido foi embora ou está indo");
			palco.conferir(doPapel(m, Papel.DESPEDIDA).stream().noneMatch(g -> g.isDesmaiado() || g.emRinha() || g.isInvulnerable()), "e ninguém ficou caído nem preso");
		});
	}

	/** A última Pena pega a Lenda com certeza: quem sai do mundo antes de usá-la, com a Pena na mochila, leva a Lenda junto. */
	private void comALendaTonta() {
		lutarComALenda();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> doPapel(p.level(), Papel.TONTO).size() == 1)), "a Lenda vencida fica tonta");
		palco.comando("clear @p");
		sairEEntrar("com a Lenda tonta, mas sem a Pena", m -> palco.conferir(lendas(m).stream().allMatch(g -> g.papel() == Papel.DESPEDIDA), "ela vai embora"));
		palco.conferirIgual(0L, palco.noServidor(ReentradaCena::lendasDele), "e não vem comigo");

		lutarComALenda();
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> doPapel(p.level(), Papel.TONTO).size() == 1)), "outra Lenda tonta, com a Pena na mochila");
		sairComALenda("com a Lenda tonta", 1);

		lutarComALenda();
		final long mexeu = palco.noServidor(ServerPlayer::getLastActionTime);
		palco.conferir(LutaDeTeste.ateDecidir(palco) && !palco.noServidor(GerenciadorRinhas::emCena), "a Lenda caiu, e as mensagens da vitória ainda estão na tela");
		palco.conferir(palco.noServidor(ServerPlayer::getLastActionTime) > mexeu, "e quem escolhe golpes não conta como parado para o servidor (player-idle-timeout)");
		sairComALenda("com a Rinha da Lenda já vencida", 2);
		palco.fazerNoServidor(AcessoVisitas::lendaLivre);
	}

	private void lutarComALenda() {
		palco.semNinguem();
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(ModItens.PENA_CAPTURA)));
		palco.conferir(LutaDeTeste.contraIndomado(palco, "quetzalcoco:5"), "Rinha contra a Lenda");
		LutaDeTeste.suaVez(palco);
	}

	/** Ela não fica no mundo, vem uma só, o recado conta, e sair de novo não a dobra nem a perde. */
	private void sairComALenda(String quando, long minhas) {
		palco.fazerNoServidor(AcessoVisitas::lendaLivre);
		Rede.sair();
		palco.esperar(12);
		palco.servidor.runOnServer(s -> {
			palco.conferirIgual(0L, sobras(s.overworld()), quando + ": a arena se desmonta");
			palco.conferirIgual(0, lendas(s.overworld()).size(), quando + ": ela não ficou no mundo");
			palco.conferir(Encontros.jaCapturado(s, "quetzalcoco"), quando + ": e o mundo sabe que ela tem dono");
		});
		Rede.entrar();
		palco.esperar(25);
		palco.conferirIgual(minhas, palco.noServidor(ReentradaCena::lendasDele), quando + ": a Lenda veio comigo, uma só");
		palco.conferir(palco.noCliente(mc -> Recados.de(mc.player).stream().limit(3).anyMatch(r -> !r.lido() && r.assunto() == Recados.Assunto.PENA && r.texto().getString().contains("Quetzalcocó"))),
				quando + ": um recado conta");
		sairEEntrar(quando + ", saindo outra vez", m -> palco.conferirIgual(0, lendas(m).size(), "nenhuma Lenda no mundo"));
	}

	private static List<GaloEntity> lendas(ServerLevel m) {
		return todos(m).stream().filter(GaloEntity.class::isInstance).map(GaloEntity.class::cast).filter(g -> g.dadosEspecie() != null && g.dadosEspecie().id().equals("quetzalcoco")).toList();
	}

	private static long lendasDele(ServerPlayer p) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		return Stream.of(eq.equipe(), eq.reservas()).flatMap(List::stream).filter(g -> g.especie().equals("quetzalcoco")).count();
	}

	private void naArquibancada() {
		palco.semNinguem();
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, ZE);
			z.teleportTo(0.5, -60, -4);
			p.teleportTo(7.5, -60, -5.5);
		});
		palco.comando("summon galetocraft:axococo 0.5 -60 4 {NoAI:1b}");
		palco.esperar(5);
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, ZE);
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, doPapel(p.level(), Papel.MATO).getFirst().getBoundingBox().getCenter());
			GerenciadorRinhas.testeLancar(z);
		});
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> todos(p.level()).stream().anyMatch(Interaction.class::isInstance))), "Zé luta e o feno se abre para mim");
		final Vec3 antes = palco.noServidor(ServerPlayer::position);
		palco.fazerNoServidor(p -> UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND,
				todos(p.level()).stream().filter(Interaction.class::isInstance).findFirst().orElseThrow(), null));
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.player.isPassenger())), "sentei");
		palco.esperar(10);
		palco.foto("2_sentado");
		sairEEntrar("sentado no feno", m -> palco.conferir(m.players().stream().allMatch(GerenciadorRinhas::emRinha), "a Rinha de Zé continua sem mim"));
		palco.conferir(palco.noServidor(p -> !p.isPassenger() && p.position().distanceTo(antes) < 0.6), "volto de pé onde estava antes de sentar");
		palco.foto("3_vendo_ze_lutar");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(Compadre.achar(p, ZE), EventosRinha.Fim.FUGA));
		palco.esperar(10);
		palco.conferirIgual(0L, palco.noServidor(p -> sobras(p.level())), "e nada da arena dele fica para trás");
	}

	/** O servidor dedicado que para salva todos e quase nunca avisa a saída de cada um: o que se guarda ao sair se guarda ali também. */
	private void oServidorPara(List<UUID> ids) {
		palco.semNinguem();
		palco.fazerNoServidor(p -> {
			Compadre.achar(p, ZE).teleportTo(4.5, -60, 3.5);
			p.teleportTo(0.5, -60, 0.5);
			ColoEMontaria.pedir(p, ids.get(0));
		});
		palco.conferir(LutaDeTeste.contraIndomado(palco, "axococo:12"), "mais uma Rinha, com um galeto no braço");
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> Colo.de(p) == null), "durante ela o do braço se esconde");
		palco.conferirIgual("taturico", palco.noServidor(p -> {
			ServerLifecycleEvents.SERVER_STOPPING.invoker().onServerStopping(p.level().getServer());
			return Colo.de(p) == null ? "ninguém" : Colo.de(p).especie();
		}), "o servidor vai parar no meio dela: quem estava no braço volta para ele antes de o jogador ser salvo");
	}
}
