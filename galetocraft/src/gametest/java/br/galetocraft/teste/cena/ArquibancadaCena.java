package br.galetocraft.teste.cena;

import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.Vec3;

/**
 * Amigo na arquibancada: um segundo jogador senta no feno, grita uma vez, a torcida sobe 10, levanta onde estava e o Bando
 * dele ganha a metade da XP; e o primeiro jogador senta na Rinha do segundo, para ver o que aparece na tela.
 */
public final class ArquibancadaCena implements CenaNoJogo {
	private static final String ZE = "Ze";
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.fazerNoServidor(p -> Compadre.entrar(p, ZE, 8.5, -3.5, "taturico:10", "vagalo:10"));
		palco.esperar(5);
		amigoAjuda();
		tarde();
		marcada();
		semSentar();
		eNoFeno();
		eleSaiu();
	}

	private void ze(Consumer<ServerPlayer> acao) {
		palco.fazerNoServidor(p -> acao.accept(Compadre.achar(p, ZE)));
	}

	private boolean zeSentado() {
		return palco.noServidor(p -> Compadre.achar(p, ZE).isPassenger());
	}

	private static List<Interaction> fenos(ServerPlayer p) {
		return p.level().getEntitiesOfClass(Interaction.class, p.getBoundingBox().inflate(40));
	}

	/** Zé clica num fardo que o jogador vê bem de onde luta. */
	private boolean zeSenta() {
		return zeSenta(-5, 6);
	}

	/** Zé clica no feno mais perto daqui. */
	private boolean zeSenta(double cx, double cz) {
		return palco.noServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, ZE);
			for (Interaction f : fenos(p).stream().sorted(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(cx, -60, cz))).toList())
				if (UseEntityCallback.EVENT.invoker().interact(z, z.level(), InteractionHand.MAIN_HAND, f, null) != InteractionResult.PASS)
					return true;
			return false;
		});
	}

	private long xpDoZe() {
		return palco.noServidor(p -> EquipeTreinador.de(Compadre.achar(p, ZE)).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
	}

	private int torcida() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado().getAsJsonObject("torcida").get("valor").getAsInt() : -1);
	}

	private boolean abrir() {
		palco.limpar();
		palco.fazerNoServidor(p -> {
			if (Compadre.achar(p, ZE) instanceof ServerPlayer z)
				z.teleportTo(8.5, -60, -3.5);
		});
		palco.bando("cocorrego:20");
		palco.fazerNoServidor(p -> p.setAttached(br.galetocraft.rinha.Torcida.TIPO, 0));
		final boolean abriu = LutaDeTeste.contraIndomado(palco, "taturico:18");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.esperar(12);
		return abriu;
	}

	private void amigoAjuda() {
		palco.conferir(abrir(), "a Rinha abre");
		final int quantos = palco.noServidor(p -> fenos(p).size());
		palco.conferir(quantos > 0, "com um amigo por perto, o feno se deixa clicar (" + quantos + " fardos)");
		final Vec3 antes = palco.noServidor(p -> Compadre.achar(p, ZE).position());
		final long xp = xpDoZe();
		palco.conferir(zeSenta() && zeSentado(), "Zé sentou");
		palco.conferir(!zeSenta(), "sentado, não senta de novo");
		palco.esperar(20);
		palco.foto("1_sentado");
		filmar("1_de_lado");
		final int t0 = torcida();
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu("golpes"));
		ze(z -> Compadre.teclas(z, true, false));
		palco.esperar(8);
		palco.foto("2_grito");
		filmar("2_grito_de_lado");
		palco.conferir(palco.esperarAte(100, () -> torcida() == t0 + 10), "o grito somou 10 na torcida: " + t0 + " → " + torcida());
		palco.conferir(palco.noCliente(mc -> !((TelaRinha) mc.screen).aguardando()), "sem tirar a vez do jogador");
		ze(z -> Compadre.teclas(z, false, false));
		palco.esperar(3);
		ze(z -> Compadre.teclas(z, true, false));
		palco.esperar(20);
		palco.conferirIgual(t0 + 10, torcida(), "gritar de novo não soma");
		ze(z -> Compadre.teclas(z, false, false));

		// agachar levanta e volta para onde estava; sentar de novo não dá outro grito
		ze(z -> Compadre.teclas(z, false, true));
		palco.conferir(palco.esperarAte(20, () -> !zeSentado()), "agachar levanta");
		ze(z -> Compadre.teclas(z, false, false));
		palco.esperar(2);
		palco.conferir(palco.noServidor(p -> Compadre.achar(p, ZE).position().distanceTo(antes)) < 0.1, "de pé onde estava antes");
		palco.conferir(zeSenta(), "senta de novo");
		ze(z -> Compadre.teclas(z, true, false));
		palco.esperar(15);
		palco.conferirIgual(t0 + 10, torcida(), "sentar de novo não dá outro grito");
		ze(z -> Compadre.teclas(z, false, false));
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(10);
		palco.conferir(zeSentado(), "na festa do fim, Zé ainda está sentado");
		palco.foto("3_festa");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p))), "a cena acaba");
		palco.esperar(3);
		palco.conferir(!zeSentado() && palco.noServidor(p -> Compadre.achar(p, ZE).position().distanceTo(antes)) < 0.6, "a arena se desfez e ele está de pé no chão: "
				+ palco.noServidor(p -> Compadre.achar(p, ZE).position()));
		palco.conferirIgual(0, palco.noServidor(p -> fenos(p).size()), "nenhum feno ficou para trás");
		final long ganhou = xpDoZe() - xp;
		palco.conferir(ganhou > 0, "o Bando de Zé ganhou " + ganhou + " de XP");
		palco.log("XP de quem lutou: " + palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(0).individuo().xp()));
	}

	/** Olha a arena de lado, com a tela da Rinha escondida por um instante. */
	private void filmar(String nome) {
		final var tela = palco.noCliente(mc -> mc.screen);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(2);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.conferir(palco.noCliente(mc -> mc.screen) == tela, "a tela continua a mesma");
	}

	/** Sentar depois da metade, ou não gritar, não dá XP. */
	private void tarde() {
		palco.conferir(abrir(), "outra Rinha");
		palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
		final long xp = xpDoZe();
		palco.conferir(zeSenta(), "sentou no fim da luta");
		ze(z -> Compadre.teclas(z, true, false));
		palco.esperar(10);
		ze(z -> Compadre.teclas(z, false, false));
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		palco.conferirIgual(xp, xpDoZe(), "quem chegou depois da metade não ganha XP");

		palco.conferir(abrir(), "mais uma");
		palco.conferir(zeSenta(), "sentou cedo");
		palco.esperar(5);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		palco.conferirIgual(xp, xpDoZe(), "quem não gritou não ganha XP");
	}

	/** Outra jogadora, só para ser a adversária: ela não chega a entrar no mundo. */
	private static ServerPlayer bia(ServerPlayer p) {
		final ServerPlayer b = net.fabricmc.fabric.api.entity.FakePlayer.get((net.minecraft.server.level.ServerLevel) p.level(),
				new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("Bia".getBytes()), "Bia"));
		b.snapTo(0.5, -60, 5, 180, 0);
		return b;
	}

	/** Rinha marcada: o amigo senta do lado de quem ele torce; e, contra outro jogador, o grito não mexe na torcida. */
	private void marcada() {
		for (boolean contraJogador : new boolean[] { false, true }) {
			palco.limpar();
			palco.bando("cocorrego:20");
			palco.fazerNoServidor(p -> p.setAttached(br.galetocraft.rinha.Torcida.TIPO, 0));
			palco.comando("tp @p 0.5 -60 -4 0 10");
			ze(z -> z.teleportTo(-5.5, -60, -3.5));
			palco.esperar(3);
			palco.conferir(palco.noServidor(p -> {
				final Desafio d = new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho", List.of(Palco.galeto("frankoco:10", p.getRandom())));
				return GerenciadorRinhas.iniciar(p, contraJogador ? d.com(bia(p)) : d.em(p.position().add(0, 0, 8)), null);
			}), contraJogador ? "Rinha contra outro jogador" : "Rinha marcada");
			palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
			LutaDeTeste.suaVez(palco);
			palco.esperar(12);
			palco.conferir(zeSenta(-1.5, 4.5), "Zé clica no feno do lado do adversário e senta");
			final double longe = palco.noServidor(p -> Compadre.achar(p, ZE).position().distanceTo(new Vec3(-1.5, -60, 4.5)));
			palco.conferir(longe > 5, "mas vai para o lado de quem o chamou, a " + longe + " blocos do clique");
			final int antes = torcida();
			ze(z -> Compadre.teclas(z, true, false));
			palco.esperar(12);
			ze(z -> Compadre.teclas(z, false, false));
			palco.foto(contraJogador ? "9_contra_jogador" : "9_marcada");
			palco.conferirIgual(antes + (contraJogador ? 0 : 10), torcida(), contraJogador ? "contra jogador, o grito é só grito" : "o grito vale na Rinha marcada");
			final long xp = xpDoZe();
			LutaDeTeste.acelerar(palco, true);
			LutaDeTeste.ateOFim(palco, true);
			palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
			palco.conferir(contraJogador == (xpDoZe() == xp), "XP do Bando de Zé: +" + (xpDoZe() - xp));
		}
	}

	/** Quem está em outra Rinha não senta, e sair do servidor sentado não deixa nada para trás. */
	private void semSentar() {
		palco.conferir(abrir(), "Rinha");
		palco.conferir(zeSenta(), "Zé sentou");
		palco.fazerNoServidor(p -> Compadre.sair(p, ZE));
		palco.esperar(5);
		palco.conferirIgual("TelaRinha", palco.tela(), "o amigo saiu do servidor e a Rinha continua");
		palco.fazerNoServidor(p -> Compadre.entrar(p, ZE, 60.5, -3.5, "taturico:10", "vagalo:10"));
		palco.esperar(3);
		ze(z -> z.level().getServer().getCommands().performPrefixedCommand(z.level().getServer().createCommandSourceStack(), "summon galetocraft:axococo 60.5 -60 4 {NoAI:1b,Tags:[\"do_ze\"]}"));
		palco.esperar(3);
		palco.conferir(zeLuta(), "Zé começou a Rinha dele");
		palco.conferir(!zeSenta(), "quem está em outra Rinha não senta");
		palco.fazerNoServidor(p -> {
			GerenciadorRinhas.testeAcabar(Compadre.achar(p, ZE), EventosRinha.Fim.FUGA);
			GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA);
		});
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p) && !GerenciadorRinhas.emCena(Compadre.achar(p, ZE))));
	}

	private boolean zeLuta() {
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = Compadre.achar(p, ZE);
			final var alvo = Palco.galetos(p).stream().filter(g -> g.getTags().contains("do_ze") && g.desafiavel()).findFirst().orElseThrow();
			z.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo.getBoundingBox().getCenter());
			GerenciadorRinhas.testeLancar(z);
		});
		palco.esperar(5);
		return palco.noServidor(p -> GerenciadorRinhas.emRinha(Compadre.achar(p, ZE)));
	}

	/** Quem luta sai do servidor comigo sentado: a arena some na hora e eu fico de pé onde estava. */
	private void eleSaiu() {
		ze(z -> z.teleportTo(0.5, -60, -4));
		palco.comando("kill @e[tag=do_ze]");
		palco.esperar(30);
		palco.comando("summon galetocraft:axococo 0.5 -60 4 {NoAI:1b,Tags:[\"do_ze\"]}");
		palco.esperar(5);
		palco.conferir(zeLuta(), "Zé luta outra vez");
		palco.esperarAte(120, () -> palco.noServidor(p -> !fenos(p).isEmpty()));
		final Vec3 antes = palco.noServidor(ServerPlayer::position);
		palco.fazerNoServidor(p -> UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, fenos(p).get(0), null));
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.player.isPassenger())), "sentei");
		palco.fazerNoServidor(p -> Compadre.sair(p, ZE));
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> !mc.player.isPassenger())), "ele saiu do servidor: fico de pé");
		palco.esperar(3);
		palco.conferir(palco.noServidor(ServerPlayer::position).distanceTo(antes) < 0.3 && palco.noServidor(p -> fenos(p).isEmpty()), "onde estava, e a arena se foi");
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> !Bandinha.naRinha())), "a bandinha se cala");
	}

	/** Agora quem luta é Zé, e o jogador de verdade senta: a barra, a dica, a tecla e o fim. */
	private void eNoFeno() {
		palco.limpar();
		palco.bando("cocorrego:5");
		ze(z -> z.teleportTo(0.5, -60, -4));
		palco.comando("summon galetocraft:axococo 0.5 -60 4 {NoAI:1b,Tags:[\"do_ze\"]}");
		palco.comando("tp @p 7.5 -60 -5.5 0 0");
		palco.esperar(5);
		palco.conferir(zeLuta(), "Zé luta");
		palco.conferir(palco.esperarAte(120, () -> palco.noServidor(p -> !fenos(p).isEmpty())), "o feno se abre para mim");
		final Vec3 feno = palco.noServidor(p -> fenos(p).stream().map(Interaction::position).min(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(p.position()))).orElseThrow());
		palco.fazerNoServidor(p -> {
			final Vec3 fora = feno.subtract(0.5, feno.y, 1).multiply(1, 0, 1).normalize();
			p.teleportTo(feno.x + fora.x * 2.2, -60, feno.z + fora.z * 2.2);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, feno.add(0, 0.7, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(5);
		palco.foto("4_mirando_no_feno");
		final Vec3 antes = palco.noServidor(ServerPlayer::position);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.player.isPassenger())), "clicar no feno de verdade senta");
		palco.esperar(15);
		palco.foto("4_vista");
		final int[] tam = palco.noCliente(mc -> new int[] { mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight() });
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(4);
		palco.foto("4_vista_grande");
		palco.contexto.getInput().resizeWindow(tam[0], tam[1]);
		palco.esperar(3);
		palco.contexto.getInput().holdKeyFor(o -> o.keyJump, 3);
		palco.esperar(6);
		palco.foto("5_gritei");
		palco.conferir(palco.noCliente(mc -> Bandinha.naRinha()), "a bandinha de Zé toca para mim também");
		palco.contexto.getInput().holdKeyFor(o -> o.keyShift, 3);
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> !mc.player.isPassenger())), "agachar levanta");
		palco.esperar(5);
		palco.conferir(palco.noServidor(ServerPlayer::position).distanceTo(antes) < 0.3, "volto para onde estava");
		palco.foto("6_de_pe");
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.player.isPassenger())), "sento de novo");
		final long xp = palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(0).individuo().xp());
		for (int i = 0; i < 40 && palco.noServidor(p -> GerenciadorRinhas.emRinha(Compadre.achar(p, ZE))); i++) {
			ze(z -> {
				GerenciadorRinhas.testeEnfraquecerAdversario(z);
				GerenciadorRinhas.testeAgir(z, new br.galetocraft.rinha.RedeRinha.Acao("golpe", 1, 0, 0, -1));
			});
			palco.esperar(30);
		}
		palco.esperar(20);
		palco.foto("7_ele_venceu");
		final long ganhei = palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(0).individuo().xp()) - xp;
		palco.conferir(ganhei > 0, "Zé venceu e o meu Bando ganhou " + ganhei + " de XP");
		palco.conferir(palco.esperarAte(300, () -> palco.noCliente(mc -> !mc.player.isPassenger())), "a arena se desfaz e eu fico de pé");
		palco.esperar(5);
		palco.conferir(palco.noServidor(ServerPlayer::position).distanceTo(antes) < 0.3, "no mesmo lugar");
		palco.foto("8_fim");
	}
}
