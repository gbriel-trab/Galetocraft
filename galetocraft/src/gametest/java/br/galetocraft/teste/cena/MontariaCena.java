package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.client.Options;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Montar num dos grandes (cartão 9): subir, andar, degrau, pulo, queda, água, descer, teto baixo, portal, barco e Rinha. */
public final class MontariaCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.bando("pirococo:20", "taturico:5");
		subir();
		andar();
		pular();
		agua();
		descer();
		apertado();
		mundo();
		rinha();
	}

	private void tecla() {
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LEVAR);
		palco.esperar(4);
	}

	private boolean montado() {
		return palco.noServidor(p -> p.getVehicle() instanceof GaloEntity) && palco.noCliente(mc -> mc.player.getVehicle() instanceof GaloEntity);
	}

	private boolean montar() {
		if (montado())
			return true;
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.esperar(4);
		tecla();
		return palco.esperarAte(40, this::montado);
	}

	private Vec3 onde() {
		return palco.noCliente(mc -> mc.player.getVehicle() == null ? mc.player.position() : mc.player.getVehicle().position());
	}

	/** Leva a montaria, com o jogador em cima, para o meio do terreiro nesta altura. */
	private void levar(double y) {
		palco.fazerNoServidor(p -> Palco.galetos(p).getFirst().teleportTo(0.5, y, 0.5));
	}

	private int noMundo() {
		return palco.noServidor(p -> Palco.galetos(p).size());
	}

	private void subir() {
		tecla();
		palco.conferir(palco.noServidor(p -> !p.isPassenger() && Palco.galetos(p).size() == 1), "o galeto surge ao lado antes de o jogador subir");
		palco.conferir(palco.esperarAte(40, this::montado), "a tecla monta no primeiro do Bando");
		palco.conferir(palco.noCliente(mc -> !mc.player.getVehicle().showVehicleHealth()), "sem barra de vida no lugar da fome");
		palco.conferir(palco.noServidor(p -> !p.getVehicle().hasExactlyOnePlayerPassenger() && !p.getVehicle().shouldBeSaved()), "a cópia nunca é salva com o jogador");
		palco.esperar(10);
		palco.foto("1_olhos");
	}

	private void andar() {
		levar(-60);
		palco.esperar(5);
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.esperar(20);
		final Vec3 a = onde();
		palco.esperar(20);
		final double v = onde().distanceTo(a);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		final double certo = ColoFichas.velocidade("pirococo");
		palco.conferir(Math.abs(v - certo) < certo * 0.12, "anda a " + v + " blocos/s (a ficha diz " + certo + ")");
		final Vec3 cliente = onde();
		palco.conferir(palco.noServidor(p -> p.getVehicle() != null && p.getVehicle().position().distanceTo(cliente) < 2), "o servidor acompanha");
		// degraus de um bloco
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("fill -4 -60 8 4 -60 9 stone");
		palco.comando("fill -4 -60 10 4 -59 12 stone");
		palco.conferir(montar(), "montou de novo");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyUp, 24);
		palco.conferir(onde().z > 9, "subiu os degraus sem pular (z " + onde().z + ")");
		palco.comando("fill -4 -60 8 4 -59 12 air");
		palco.esperar(10);
	}

	private void pular() {
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(4);
		palco.conferir(montar(), "montou para pular");
		palco.esperar(10);
		palco.contexto.getInput().holdKey((Options o) -> o.keyJump);
		double alto = 0;
		int noChao = 0;
		for (int i = 0; i < 60; i++) {
			palco.esperar(1);
			alto = Math.max(alto, onde().y + 60);
			noChao += palco.noCliente(mc -> mc.player.getVehicle().onGround()) ? 1 : 0;
		}
		palco.contexto.getInput().releaseKey((Options o) -> o.keyJump);
		palco.conferir(alto > 1.05 && alto < 1.6, "pula um bloco e pouco (" + alto + ")");
		palco.conferir(noChao >= 3, "segurar o espaço não o faz planar: volta ao chão");
		palco.comando("effect clear @p");
		palco.comando("gamerule natural_health_regeneration false"); // sem a cura, a vida mostra quanto a queda doeu
		for (int queda : new int[] { 5, 14 }) {
			levar(-60 + queda);
			palco.esperar(60);
			final float vida = palco.noServidor(p -> p.getHealth());
			// a montaria tira 3 blocos da queda, e os 3 primeiros não doem: 5 blocos não machucam e 14 tiram 8
			palco.conferir(queda == 5 ? vida == 20 : vida >= 11 && vida <= 13, "queda de " + queda + ": vida " + vida);
		}
		palco.comando("gamerule natural_health_regeneration true");
		palco.comando("effect give @p instant_health 1 5");
	}

	private void agua() {
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("fill -4 -64 6 4 -61 24 water");
		palco.comando("tp @p 0.5 -60 2.5 0 0");
		palco.esperar(4);
		palco.conferir(montar(), "montou na beira da água");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.esperar(60);
		final Vec3 a = onde();
		palco.esperar(20);
		final double v = onde().distanceTo(a);
		palco.conferir(palco.noServidor(p -> p.getVehicle() != null && p.getVehicle().isInWater() && !p.isUnderWater()), "nada com a cabeça do jogador de fora");
		palco.conferir(v > 0.8 && v < 4.5, "devagar (" + v + " blocos/s)");
		Olhar.deFora(palco, 90, 8, 5);
		palco.foto("2_agua");
		Olhar.deDentro(palco);
		palco.conferir(palco.esperarAte(240, () -> onde().z > 26), "e sai do outro lado sozinho (z " + onde().z + ")");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.comando("fill -4 -64 6 4 -62 24 dirt");
		palco.comando("fill -4 -61 6 4 -61 24 grass_block");
	}

	private void descer() {
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(4);
		palco.conferir(montar(), "montou para descer");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		palco.esperar(6);
		palco.conferir(!montado() && noMundo() == 1, "agachar desce, e ele fica por perto");
		palco.conferir(palco.noServidor(p -> p.onGround() && p.level().noCollision(p)), "o jogador desce no chão, livre");
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.setNoAi(true)));
		palco.fazerNoServidor(p -> {
			final GaloEntity g = Palco.galetos(p).getFirst();
			p.connection.teleport(g.getX(), g.getY(), g.getZ() - 2.6, 0, 12);
		});
		palco.esperar(8);
		palco.foto("3_espera");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.setNoAi(false)));
		palco.conferir(palco.esperarAte(20, this::montado), "clicar nele monta de novo");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyShift, 3);
		palco.esperar(6);
		Relogio.acelerar(palco, 260);
		palco.conferirIgual(0, noMundo(), "depois de um tempo sozinho ele volta para o Bando");
		palco.conferir(montar(), "montou");
		tecla();
		palco.conferir(!palco.noServidor(p -> p.isPassenger()) && noMundo() == 0, "a tecla, montado, desce e o guarda");
	}

	private void apertado() {
		palco.comando("fill -3 -58 -3 3 -58 3 stone");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(6);
		tecla();
		palco.esperar(20);
		palco.conferir(!montado() && noMundo() == 0, "debaixo de um teto baixo ele não vem");
		palco.foto("4_teto");
		palco.comando("fill -3 -58 -3 3 -58 3 air");
		// montado, o teto segura os dois: a cabeça do jogador não entra na pedra
		palco.comando("fill -3 -58 6 3 -58 12 stone");
		palco.conferir(montar(), "montou na frente de um teto baixo");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyUp, 40);
		palco.conferir(palco.noServidor(p -> !p.isInWall() && p.getHealth() == p.getMaxHealth()) && onde().z < 6, "e não entra debaixo dele");
		palco.comando("fill -3 -58 6 3 -58 12 air");
	}

	private void mundo() {
		// portal: quem monta desce
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("fill -3 -61 8 4 -55 8 obsidian");
		palco.comando("fill -2 -60 8 3 -56 8 nether_portal");
		palco.esperar(4);
		palco.conferir(montar(), "montou perto do portal");
		palco.contexto.getInput().holdKeyFor((Options o) -> o.keyUp, 30);
		palco.esperar(4);
		// os dois lados têm de concordar: só o cliente a pé deixaria o jogador preso no lugar da montaria
		palco.conferir(palco.noServidor(p -> !p.isPassenger()) && palco.noCliente(mc -> !mc.player.isPassenger()), "no portal o jogador desce da montaria, no servidor e na tela");
		palco.conferir(palco.noServidor(ServerPlayer::position).distanceTo(palco.noCliente(mc -> mc.player.position())) < 0.5, "e os dois concordam sobre onde ele está");
		palco.comando("fill -3 -61 8 4 -61 8 grass_block");
		palco.comando("fill -3 -60 8 4 -55 8 air");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.comando("execute in overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(20);
		// barco
		palco.conferir(montar(), "montou antes do barco");
		palco.comando("summon oak_boat 0.5 -60 3.5");
		palco.comando("ride @p dismount");
		palco.comando("ride @p mount @e[type=oak_boat,limit=1]");
		palco.esperar(4);
		palco.conferirIgual(0, noMundo(), "sentou em outro lugar: a montaria volta já para o Bando");
		tecla();
		palco.conferir(palco.noServidor(p -> p.getVehicle() != null && !(p.getVehicle() instanceof GaloEntity)), "no barco a tecla não tira o jogador dele");
		palco.comando("ride @p dismount");
		palco.comando("kill @e[type=oak_boat]");
		// outra dimensão
		palco.fazerNoServidor(ColoEMontaria::recolher);
		palco.esperar(4);
		palco.conferir(montar(), "montou antes de viajar");
		palco.comando("execute in the_nether run tp @p 0 120 0");
		palco.esperar(20);
		palco.comando("execute in overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(20);
		palco.conferir(!montado() && noMundo() == 0, "trocou de dimensão: ele voltou para o Bando");
	}

	private void rinha() {
		palco.conferir(montar(), "montou antes da Rinha");
		palco.conferir(LutaDeTeste.lancarNoIndomado(palco, "espinhoco:9"), "a Rinha abriu com o jogador montado");
		palco.conferir(palco.noServidor(p -> !p.isPassenger()), "ele desceu antes");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> p.onGround() && p.level().noCollision(p))), "e está no chão, livre (" + palco.noServidor(p -> p.position() + " " + p.onGround()) + ")");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.papel() == Papel.MONTARIA)
				&& Palco.galetos(p).stream().filter(g -> g.papel() == Papel.EM_CAMPO && g.especie().equals("pirococo")).count() == 1), "e quem ele montava foi para a arena");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperar(12);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().size() == 2), "o Bando continua inteiro");
		// o indomado fica mesmo (o jogador fugiu); do lado dele não pode sobrar nem a cópia da arena nem a montaria
		final List<String> sobrou = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> !g.selvagem()).map(g -> g.especie() + " " + g.papel()).toList());
		palco.conferir(sobrou.isEmpty(), "nada para trás " + sobrou);
		Relogio.semGaletos(palco);
	}
}
