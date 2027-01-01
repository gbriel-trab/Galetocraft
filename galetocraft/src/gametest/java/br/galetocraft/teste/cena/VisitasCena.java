package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mojang.authlib.GameProfile;

import br.galetocraft.entidade.AcessoGaleto;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.spawn.Lugares.Terreno;
import br.galetocraft.spawn.Visitas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Visita no terreiro (ideia 2): quem chega, a que distância, de quanto em quanto tempo e quantos cabem. */
public final class VisitasCena implements CenaNoJogo {
	/** Uma chegada, do jeito que ela aconteceu. menor[0] guarda o mais perto que ele chegou do jogador enquanto vinha. */
	private record Chegou(int tick, long hora, GaloEntity galo, double longe, boolean visto, boolean pertoDeIgual, boolean cantando, boolean dePassagem, double folga, double[] menor) {
		private String nome() {
			return galo.especie() + " a " + (int) longe + "→" + (int) menor[0] + (dePassagem ? " (passando)" : "") + (cantando ? " cantando" : "") + (visto ? " à vista" : "");
		}
	}

	/** Com a regra do mundo em 10: quantos cabem em volta de cada um, e quantos a exploração traz sozinha. */
	private static final int CHEIO = 10 * Visitas.POR_PONTO, ANDANDO = CHEIO * 4 / 5;
	/** Quantos de passagem se veem de uma vez: o último a caber ainda pode trazer o filhote dele. */
	private static final int PASSANDO = Visitas.DE_PASSAGEM_MAX + 1;

	private static final List<Chegou> CHEGADAS = new ArrayList<>();
	private static final Set<UUID> JA_VI = new HashSet<>();
	/** O maior bando que se viu em volta do jogador, tick por tick, e o maior número de galetos de passagem. */
	private static int maior, maiorDePassagem;
	private static boolean vigiando;
	/** A visita que ganhou etiqueta de nome. */
	private static GaloEntity deNome;

	private static void vigiar() {
		if (vigiando)
			return;
		vigiando = true;
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getPlayerList().getPlayers().isEmpty())
				return;
			final ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			final List<GaloEntity> perto = Visitas.doJogador(p);
			maior = Math.max(maior, perto.size());
			maiorDePassagem = Math.max(maiorDePassagem, (int) perto.stream().filter(g -> g.getTags().contains(Visitas.MARCA_DE_PASSAGEM)).count());
			for (GaloEntity g : Palco.galetos(p)) {
				// parado de propósito pela cena, quem é mandado embora nunca sumiria, e a espécie dele não viria de novo
				if (g.papel() == Papel.DESPEDIDA && g.isNoAi())
					g.setNoAi(false);
				if (g.getTags().contains(Visitas.MARCA) && JA_VI.add(g.getUUID()))
					CHEGADAS.add(new Chegou(s.getTickCount(), p.level().getDayTime() % 24000, g, g.position().distanceTo(p.position()), AcessoVisitas.visto((ServerLevel) p.level(), g.blockPosition()),
							AcessoVisitas.pertoDeOutroIgual((ServerLevel) p.level(), g), AcessoGaleto.cantando(g), g.getTags().contains(Visitas.MARCA_DE_PASSAGEM), folga(p, g), new double[] { 999 }));
			}
			for (Chegou c : CHEGADAS)
				if (AcessoGaleto.chegando(c.galo()))
					c.menor()[0] = Math.min(c.menor()[0], c.galo().distanceTo(p));
		});
	}

	/** A distância, no plano, até o galeto mais perto dele. O filhote que chega com a mãe não conta: ele anda colado nela. */
	private static double folga(ServerPlayer p, GaloEntity g) {
		return Palco.galetos(p).stream().filter(o -> o != g && o.isAlive() && (o.turma() == null || !o.turma().equals(g.turma()))).mapToDouble(o -> o.position().subtract(g.position()).horizontalDistance()).min().orElse(999);
	}

	private static void recomecar() {
		CHEGADAS.clear();
		maior = maiorDePassagem = 0;
	}

	private static String lista() {
		return CHEGADAS.stream().map(Chegou::nome).collect(Collectors.joining(", "));
	}

	/** O menor intervalo entre duas chegadas seguidas, em ticks. O filhote chega junto com a mãe, e conta uma vez só. */
	private static int menorIntervalo(List<Chegou> quais) {
		int menor = Integer.MAX_VALUE;
		for (int i = 1; i < quais.size(); i++)
			if (quais.get(i).tick() != quais.get(i - 1).tick())
				menor = Math.min(menor, quais.get(i).tick() - quais.get(i - 1).tick());
		return menor;
	}

	private static int menorIntervalo() {
		return menorIntervalo(CHEGADAS);
	}

	/** A que distância do mais perto dos outros apareceu cada um dos que vieram na frente (o filhote fica com a mãe). */
	private static double maisApertado() {
		return CHEGADAS.stream().filter(VisitasCena::naFrente).mapToDouble(Chegou::folga).min().orElse(999);
	}

	/** Este veio na frente: sozinho, ou é ele que o filhote segue. */
	private static boolean naFrente(Chegou c) {
		return c.galo().turma() == null || c.galo().turma().equals(c.galo().getUUID());
	}

	private static boolean todos(java.util.function.Predicate<Chegou> regra) {
		return !CHEGADAS.isEmpty() && CHEGADAS.stream().allMatch(regra);
	}

	/**
	 * As visitas que ainda estão no mundo. Quem passeia para além de 32 blocos pode sumir sozinho, como todo bicho do Minecraft, e
	 * outro chega no lugar: por isso as contas de quantos cabem olham quem está em volta, não quantos já chegaram.
	 */
	private static List<GaloEntity> aindaAqui() {
		return CHEGADAS.stream().map(Chegou::galo).filter(g -> !g.isRemoved()).toList();
	}

	private static String raridade(GaloEntity g) {
		return g.dadosEspecie().raridade();
	}

	@Override
	public void rodar(Palco palco) {
		vigiar();
		palco.bando(); // quem não tem Bando não recebe galista de passagem no meio da conta
		palco.comando("forceload add -96 -96 95 95");
		palco.carregar(-96, -96, 95, 95);
		palco.esperar(60);
		ninguem(palco);
		planicie(palco);
		anoitecer(palco);
		amanhecerComVagasCheias(palco);
		dormir(palco);
		savana(palco);
		caverna(palco);
		rinha(palco);
		terrenoRuim(palco);
		raridades(palco);
		amigosECusto(palco);
		Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule galetocraft:visitas_por_jogador 10", "forceload remove all");
	}

	/** Olha o jogador por 5 minutos de mentira: ninguém pode chegar. */
	private static void ninguemChega(Palco palco, String quando) {
		palco.conferirIgual(0, palco.noServidor(p -> {
			final int agora = p.level().getServer().getTickCount();
			for (int i = 1; i <= 300; i++)
				AcessoVisitas.olhar(p, agora + i * 20);
			return Palco.galetos(p).size();
		}), "ninguém chega " + quando);
	}

	private static void ninguem(Palco palco) {
		ninguemChega(palco, "com o surgimento de criaturas desligado");
		Relogio.comandos(palco, "gamemode spectator @p", "gamerule spawn_mobs true");
		ninguemChega(palco, "para quem é espectador");
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 0", "gamemode survival @p", "tp @p 0.5 -60 0.5 0 0");
		ninguemChega(palco, "com o teto em zero");
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5");
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		ninguemChega(palco, "no Nether");
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 0", "execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(30);
		Relogio.acelerar(palco, 1900); // se a cena anterior virou o dia, os cantores dela ainda viriam
	}

	private static void planicie(Palco palco) {
		Relogio.bioma(palco, "plains", 80); // a cena das brigas deixa uma savana aqui
		palco.conferir(palco.noServidor(p -> p.level().getBiome(p.blockPosition()).unwrapKey().orElseThrow().identifier().getPath().equals("plains")), "o mundo de teste é planície");
		recomecar();
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		Relogio.acelerar(palco, 2200);
		palco.log("planície: " + lista() + "; menor intervalo " + menorIntervalo() + " ticks; " + (CHEGADAS.size() - aindaAqui().size()) + " já foram");
		palco.conferir(maiorDePassagem > 3 && maiorDePassagem <= PASSANDO, "na planície, onde mora pouca gente, passam vários, e param aí: " + maiorDePassagem);
		palco.conferir(todos(c -> raridade(c.galo()).equals("Comum") && (c.dePassagem() || c.galo().especie().equals("garnaparte"))), "são Caipiras de passagem, e o Garnaparte, que mora ali");
		palco.conferir(todos(c -> !naFrente(c) || c.longe() >= 23 && c.longe() <= 65), "aparecem a 24–64 blocos");
		palco.conferir(todos(c -> naFrente(c) || CHEGADAS.stream().anyMatch(o -> o.galo().getUUID().equals(c.galo().turma()) && o.tick() == c.tick())), "e o filhote chega junto com quem ele segue");
		palco.conferir(maisApertado() >= Visitas.AFASTADOS - 1, String.format(java.util.Locale.ROOT, "um de cada vez, e nenhum a menos de dezesseis blocos de outro: %.1f", maisApertado()));
		palco.conferir(CHEGADAS.stream().filter(c -> !naFrente(c)).allMatch(c -> c.galo().dadosEspecie().primeiraForma()), "só o filhote vem com alguém");
		palco.conferir(todos(c -> !c.visto()), "chegam fora do campo de visão");
		palco.conferir(todos(c -> !c.cantando()), "de dia, explorando, ninguém canta");
		palco.conferir(menorIntervalo() >= 20, "um segundo ou mais entre um e outro");
		palco.conferir(todos(c -> c.menor()[0] > 8), "ninguém vem andando até o jogador: " + CHEGADAS.stream().mapToDouble(c -> c.menor()[0]).min().orElse(0));
		// uma visita com etiqueta de nome não conta mais nem vai embora
		final int antes = palco.noServidor(p -> Visitas.doJogador(p).size());
		deNome = palco.noServidor(p -> Visitas.doJogador(p).get(0));
		palco.fazerNoServidor(p -> {
			deNome.setCustomName(Component.literal("Zé"));
			deNome.setPersistenceRequired();
		});
		palco.conferirIgual(antes - 1, palco.noServidor(p -> Visitas.doJogador(p).size()), "quem ganhou etiqueta de nome não conta como visita");
		olharPara(palco, aindaAqui().stream().filter(g -> g != deNome).findFirst().orElse(deNome), 7);
		palco.esperar(20);
		palco.foto("planicie");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
	}

	/** Leva o jogador para perto do galeto, olhando para ele. */
	private static void olharPara(Palco palco, GaloEntity g, double longe) {
		palco.fazerNoServidor(p -> {
			// de um lado onde o jogador caiba e nada tape a vista, de preferência na frente do galeto
			Vec3 onde = g.position().add(0, 0, -longe);
			for (int i = 0; i < 16; i++) {
				final Vec3 aqui = g.position().add(Vec3.directionFromRotation(0, g.yBodyRot + 25 + i * 22.5f).scale(longe));
				if (p.level().noCollision(p, p.getBoundingBox().move(aqui.subtract(p.position()))) && p.level().clip(new net.minecraft.world.level.ClipContext(aqui.add(0, 1.6, 0),
						g.getEyePosition(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
					onde = aqui;
					break;
				}
			}
			p.teleportTo(onde.x, g.getY(), onde.z);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.getEyePosition());
		});
	}

	private static void anoitecer(Palco palco) {
		// os da tarde ficam longe e fora da vista: de perto e à vista eles não dariam lugar a quem vem cantar
		palco.fazerNoServidor(p -> {
			int i = 0;
			// quem passeou para além de 64 blocos não conta agora, mas contaria se voltasse no meio da noite
			final List<GaloEntity> daTarde = Visitas.doJogador(p);
			Palco.galetos(p).stream().filter(g -> g != deNome && !daTarde.contains(g)).forEach(Entity::discard);
			for (GaloEntity g : daTarde) {
				g.snapTo(-40 + 8 * (i % 11), -60, -27 - 6 * (i / 11));
				i++;
				g.setNoAi(true);
			}
		});
		recomecar();
		// a segunda noite do mundo: a primeira é de lua cheia, com o dobro de cantores
		Relogio.comandos(palco, "time set 36450", "gamerule advance_time true");
		palco.conferir(palco.esperarAte(300, () -> !CHEGADAS.isEmpty()), "ao anoitecer, alguém chega em segundos");
		final GaloEntity primeiro = CHEGADAS.get(0).galo();
		olharPara(palco, primeiro, 5);
		palco.esperar(14);
		palco.foto("anoitecer_canta");
		palco.esperar(12);
		palco.foto("anoitecer_canta_2");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoServidor(p -> p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, primeiro.getEyePosition()));
		palco.esperar(120);
		palco.foto("anoitecer_vem_vindo");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		Relogio.acelerar(palco, 700);
		palco.log("anoitecer: " + lista() + "; menor intervalo " + menorIntervalo() + " ticks; no máximo " + maior + " em volta, " + maiorDePassagem + " de passagem");
		final List<Chegou> cantores = CHEGADAS.stream().filter(Chegou::cantando).toList();
		palco.conferirIgual(3, cantores.size(), "três chegam cantando");
		palco.conferir(cantores.stream().allMatch(c -> c.longe() >= 13 && c.longe() <= 29), "cantam a 14–28 blocos");
		palco.conferir(menorIntervalo(cantores) >= 60, "um de cada vez, com uns segundos entre eles");
		palco.conferir(maiorDePassagem <= PASSANDO, "os de passagem têm limite: " + maiorDePassagem);
		palco.conferir(maior <= CHEIO, "nunca passa do teto: " + maior);
		palco.conferir(cantores.stream().allMatch(c -> c.folga() >= Visitas.AFASTADOS - 1), "cada um canta do lugar dele, longe dos outros");
		palco.conferir(cantores.stream().noneMatch(c -> AcessoGaleto.chegando(c.galo())), "depois sossegam");
		palco.conferir(deNome.isAlive() && !deNome.isRemoved(), "quem tem etiqueta de nome ficou");
		olharPara(palco, cantores.get(cantores.size() - 1).galo(), 6);
		palco.esperar(20);
		palco.foto("noite");
		Relogio.comandos(palco, "tp @p 0.5 -60 0.5 0 0", "kill @e[name=\"Zé\"]");
	}

	private static void amanhecerComVagasCheias(Palco palco) {
		final int cabem = 3 * Visitas.POR_PONTO;
		Relogio.comandos(palco, "gamerule advance_time false", "gamerule galetocraft:visitas_por_jogador 3");
		palco.conferir(palco.esperarAte(40, () -> {
			Relogio.acelerar(palco, 60);
			return palco.noServidor(p -> Visitas.doJogador(p).size() <= cabem);
		}), "baixar o teto manda embora quem sobra");
		// com todos ao lado do jogador e à vista, ninguém vai embora e ninguém chega: ele pode estar de olho neles
		final Set<UUID> antigos = palco.noServidor(p -> Visitas.doJogador(p).stream().map(Entity::getUUID).collect(Collectors.toSet()));
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.fazerNoServidor(p -> {
			int i = 0;
			final List<GaloEntity> ficam = Visitas.doJogador(p);
			Palco.galetos(p).stream().filter(g -> !ficam.contains(g)).forEach(Entity::discard);
			for (GaloEntity g : ficam) {
				g.snapTo(-4.5 + 2 * (i % 6), -60, 6.5 + 3 * (i / 6));
				g.setNoAi(true);
				i++;
			}
		});
		recomecar();
		Relogio.comandos(palco, "time set 47420", "gamerule advance_time true");
		Relogio.acelerar(palco, 500);
		palco.conferirIgual(cabem, antigos.size(), "as vagas estão todas cheias");
		palco.conferir(CHEGADAS.isEmpty() && palco.noServidor(p -> Visitas.doJogador(p).size()) == antigos.size(), "quem o jogador está vendo de perto não vai embora");
		palco.foto("amanhecer_sem_vaga");
		// ele se afasta: aí os antigos dão lugar
		palco.comando("tp @p 0.5 -60 -24.5 180 0");
		Relogio.acelerar(palco, 1300);
		palco.log("amanhecer com teto 3: " + lista() + "; no máximo " + maior + " em volta");
		palco.conferirIgual(3, (int) CHEGADAS.stream().filter(Chegou::cantando).count(), "com as vagas cheias, três ainda chegam cantando");
		palco.conferir(maior <= cabem, "o teto não é ultrapassado nem por um tick: " + maior);
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.papel() == Papel.MATO && antigos.contains(g.getUUID())).count()) <= cabem - 3, "os mais antigos deram lugar a eles: cara nova todo dia");
		olharPara(palco, CHEGADAS.get(0).galo(), 6);
		palco.esperar(20);
		palco.foto("amanhecer");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
	}

	private static void dormir(Palco palco) {
		Relogio.semGaletos(palco);
		// a terceira noite do mundo: na primeira, de lua cheia, vem o dobro de cantores, e os de sobra chegariam junto com os do amanhecer
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 10", "time set 62000",
				"setblock 2 -60 1 minecraft:red_bed[part=foot,facing=south]", "setblock 2 -60 2 minecraft:red_bed[part=head,facing=south]");
		// os três da noite vêm antes de ele deitar: quem faltasse chegaria de manhã, junto com os do amanhecer
		recomecar();
		palco.conferir(palco.esperarAte(20, () -> {
			Relogio.acelerar(palco, 60);
			return CHEGADAS.stream().filter(Chegou::cantando).count() >= 3;
		}), "de noite, três chegam cantando");
		Relogio.semGaletos(palco);
		recomecar();
		final String deitou = palco.noServidor(p -> p.startSleepInBed(new BlockPos(2, -60, 2)).left().map(String::valueOf).orElse("sim"));
		palco.conferirIgual("sim", deitou, "o jogador deita na cama");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !p.isSleeping() && p.level().getDayTime() % 24000 < 1000)), "acorda de manhã");
		Relogio.acelerar(palco, 720);
		palco.log("dormiu e acordou: " + lista());
		// quem chegou antes de clarear ainda era da noite
		palco.conferirIgual(3, (int) CHEGADAS.stream().filter(c -> c.cantando() && c.hora() < 12000).count(), "ao acordar, três chegam cantando");
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "gamerule advance_time false", "time set noon", "fill 2 -60 1 2 -60 2 air");
	}

	private static void savana(Palco palco) {
		Relogio.bioma(palco, "savanna", 95);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		recomecar();
		// sem vaga para mais um de passagem, o próximo pode levar um minuto; e quem passeia para longe some antes de o quinto chegar
		palco.esperarAte(60, () -> {
			Relogio.acelerar(palco, 400);
			return maior >= ANDANDO * 3 / 4;
		});
		Relogio.acelerar(palco, 600);
		palco.log("savana: " + lista() + "; no máximo " + maior + " em volta");
		palco.conferir(maior >= ANDANDO * 3 / 4, "na savana, o mato enche: " + maior);
		palco.conferir(CHEGADAS.stream().anyMatch(c -> !c.dePassagem() && c.galo().especie().equals("taturico")), "quem mora ali aparece");
		palco.conferir(maisApertado() >= Visitas.AFASTADOS - 1, String.format(java.util.Locale.ROOT, "mesmo cheio, ninguém aparece colado em outro: %.1f", maisApertado()));
		palco.conferir(maior <= ANDANDO + 1 && maiorDePassagem <= PASSANDO, "parado no lugar, até quatro quintos do teto: " + maior + ", e " + maiorDePassagem + " de passagem");
		olharPara(palco, aindaAqui().get(0), 9);
		palco.esperar(5);
		palco.foto("savana");
		palco.comando("tp @p 0.5 -60 0.5 0 0");

		// andar para um lugar novo encontra gente em até um minuto, à frente ou dos lados
		recomecar();
		palco.fazerNoServidor(p -> p.setYRot(-90));
		int andou = 0, primeira = -1;
		for (int segundo = 0; segundo < 60; segundo++) {
			palco.fazerNoServidor(p -> p.teleportTo(p.getX() + 4.3, p.getY(), p.getZ()));
			palco.esperar(3);
			Relogio.acelerar(palco, 17);
			andou++;
			if (primeira < 0 && !CHEGADAS.isEmpty())
				primeira = andou;
		}
		palco.log("andando 1 minuto: " + lista() + "; a primeira aos " + primeira + " s");
		palco.conferir(primeira > 0, "andando para um lugar novo, alguém aparece em até um minuto");
		palco.conferir(maior <= CHEIO, "andando, o teto também vale: " + maior);
		Relogio.semGaletos(palco);
	}

	/** Quem anda pelo fundo da terra (habitats.json); o Morcegalo também mora na caverna de espeleotema. */
	private static final Set<String> ANDARILHOS = Set.of("morcegalo", "taturico", "quartzalo", "garnaparte", "kintsugema");

	private static void caverna(Palco palco) {
		// um morro de pedra maciça com um túnel escuro no meio
		Relogio.comandos(palco, "gamerule spawn_mobs false", "tp @p 400.5 -60 0.5 90 0");
		palco.carregar(352, -48, 448, 48);
		palco.esperar(40);
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "fill 360 -60 -34 440 -40 34 stone", "fill 368 -60 -2 432 -57 2 air", "fill 380 -60 -20 386 -56 20 air", "fill 412 -60 -20 418 -57 20 air",
				"effect give @p night_vision infinite 0 true", "tp @p 400.5 -60 0.5 90 0");
		palco.esperar(20);
		palco.conferir(palco.noServidor(AcessoVisitas::noSubsolo), "no túnel, o jogador está no subsolo");
		recomecar();
		palco.comando("gamerule spawn_mobs true");
		Relogio.acelerar(palco, 2200);
		palco.log("caverna sem morador: " + lista());
		palco.conferir(!CHEGADAS.isEmpty() && todos(c -> ANDARILHOS.contains(c.galo().especie())), "em caverna sem morador chegam só os andarilhos do fundo da terra");
		palco.conferir(todos(c -> !c.cantando()), "e ninguém canta debaixo da terra");
		Relogio.semGaletos(palco);
		recomecar();
		Relogio.bioma(palco, "dripstone_caves", new BlockPos(352, -64, -48), new BlockPos(448, -36, 48));
		palco.conferir(palco.esperarAte(12, () -> {
			Relogio.acelerar(palco, 400);
			return !CHEGADAS.isEmpty();
		}), "na caverna de espeleotema chega alguém");
		Relogio.acelerar(palco, 600);
		palco.log("caverna: " + lista());
		palco.conferir(todos(c -> ANDARILHOS.contains(c.galo().especie())), "e é o Morcegalo, que mora ali, ou um andarilho");
		palco.conferir(palco.noServidor(p -> todos(c -> {
			final BlockPos b = c.galo().blockPosition();
			return b.getY() >= -60 && b.getY() <= -56 && p.level().getBrightness(LightLayer.SKY, b) == 0 && p.level().noCollision(c.galo());
		})), "dentro do túnel, no escuro, sem ficar preso na pedra");
		olharPara(palco, CHEGADAS.get(0).galo(), 4);
		palco.comando("execute as @p at @s run setblock ~ ~ ~ minecraft:light[level=12]");
		palco.esperar(15);
		palco.foto("caverna");
		// com a caverna acesa não chega ninguém
		palco.comando("tp @p 400.5 -60 0.5 90 0");
		final GaloEntity morcegalo = CHEGADAS.get(0).galo();
		final List<BlockPos> noEscuro = palco.noServidor(p -> AcessoVisitas.lugares(p, morcegalo, Terreno.CAVERNA, 12, 48, 100));
		palco.conferir(noEscuro.size() > 60, "no escuro há lugar de sobra (" + noEscuro.size() + " de 100)");
		Relogio.comandos(palco, "fill 360 -61 -34 440 -61 34 glowstone");
		palco.esperar(20);
		palco.conferirIgual(0, palco.noServidor(p -> AcessoVisitas.lugares(p, morcegalo, Terreno.CAVERNA, 12, 48, 100).size()), "com a caverna acesa não há lugar");
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "effect clear @p", "tp @p 0.5 -60 0.5 0 0");
		palco.esperar(40);
	}

	private static void rinha(Palco palco) {
		palco.comando("gamerule spawn_mobs false");
		palco.bando("taturico:20", "axococo:20", "vagalo:20");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Tonho", "Tonho",
				List.of(Palco.galeto("castoroco:20", p.getRandom()))).em(p.position().add(0, 0, 8)), null)), "a Rinha começa");
		palco.comando("gamerule spawn_mobs true");
		recomecar();
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> AcessoVisitas.lugares(p, Palco.galetos(p).get(0), Terreno.SUPERFICIE, 12, 30, 300).stream().allMatch(
				b -> Palco.galetos(p).stream().filter(GaloEntity::emRinha).allMatch(g -> g.position().closerThan(Vec3.atBottomCenterOf(b), 16)) == false
						&& Palco.galetos(p).stream().filter(GaloEntity::emRinha).noneMatch(g -> g.position().closerThan(Vec3.atBottomCenterOf(b), 16)))),
				"nenhum lugar a menos de 16 blocos de uma Rinha");
		Relogio.acelerar(palco, 800);
		palco.log("durante a Rinha: " + lista());
		palco.conferir(palco.noServidor(p -> CHEGADAS.stream().allMatch(c -> Palco.galetos(p).stream().filter(GaloEntity::emRinha)
				.noneMatch(g -> g.distanceTo(c.galo()) < 15))), "as visitas não entram na Rinha");
		palco.foto("rinha");
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new RedeRinha.Acao("fugir", 0, 0, 2, -1)));
		palco.esperarAte(200, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)));
		palco.esperar(20);
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "gamerule spawn_mobs false");
	}

	/** Um terreno cheio de armadilhas: ninguém pode nascer em parede, telhado, copa, água, lava nem dentro de casa. */
	private static void terrenoRuim(Palco palco) {
		palco.comando("tp @p -400.5 -60 0.5 0 0");
		palco.esperar(40);
		Relogio.comandos(palco,
				// lago fundo, lago raso e lava
				"fill -430 -61 -30 -412 -61 -12 water", "fill -430 -63 -30 -420 -62 -12 water", "fill -388 -61 -30 -372 -61 -14 water", "fill -390 -61 14 -380 -61 28 lava",
				// casa de telhado fino, casa de telhado grosso, ponte e muros
				"fill -424 -60 10 -412 -56 24 oak_planks hollow", "fill -422 -60 -6 -414 -52 4 stone hollow", "fill -414 -54 -6 -402 -54 -4 stone", "fill -396 -60 10 -394 -50 30 stone",
				// árvores, cogumelo gigante, cactos e uma laje de folhas
				"fill -384 -60 -6 -370 -57 6 oak_leaves[persistent=true]", "fill -378 -60 -3 -376 -52 -1 oak_log", "fill -410 -60 -30 -402 -58 -22 red_mushroom_block",
				"fill -408 -61 14 -400 -61 26 sand", "fill -406 -60 16 -406 -60 24 cactus", "fill -404 -60 16 -404 -60 24 sweet_berry_bush[age=3]");
		palco.esperar(10);
		palco.comando("summon galetocraft:cocorak -400.5 -60 3.5 {NoAI:1b}");
		palco.esperar(10);
		final String ruins = palco.noServidor(p -> {
			final GaloEntity g = Palco.galetos(p).get(0);
			final ServerLevel m = (ServerLevel) p.level();
			final List<BlockPos> achou = AcessoVisitas.lugares(p, g, Terreno.SUPERFICIE, 12, 30, 600);
			final Set<String> erros = new TreeSet<>();
			for (BlockPos b : achou) {
				final BlockState chao = m.getBlockState(b.below());
				final double longe = Math.sqrt(p.distanceToSqr(Vec3.atBottomCenterOf(b)));
				if (longe < 11 || longe > 33)
					erros.add("longe demais ou de menos " + b.toShortString());
				if (!chao.isFaceSturdy(m, b.below(), Direction.UP) || chao.is(BlockTags.LEAVES) || chao.is(BlockTags.LOGS) || chao.is(net.minecraft.world.level.block.Blocks.RED_MUSHROOM_BLOCK))
					erros.add("em cima de " + chao.getBlock() + " " + b.toShortString());
				if (m.getFluidState(b.above()).is(FluidTags.WATER) || m.getFluidState(b).is(FluidTags.LAVA))
					erros.add("afogado " + b.toShortString());
				if (!m.noCollision(g.getType().getSpawnAABB(b.getX() + 0.5, b.getY(), b.getZ() + 0.5)))
					erros.add("preso na parede " + b.toShortString());
				for (int y = b.getY(); y < 0; y++)
					if (!m.getBlockState(b.atY(y)).isAir() && !m.getBlockState(b.atY(y)).is(BlockTags.LEAVES) && !m.getFluidState(b.atY(y)).is(FluidTags.WATER)) {
						erros.add("debaixo de " + m.getBlockState(b.atY(y)).getBlock() + " " + b.toShortString());
						break;
					}
			}
			return achou.size() + " lugares; erros: " + erros;
		});
		palco.log("terreno ruim: " + ruins);
		palco.conferir(ruins.endsWith("erros: []") && Integer.parseInt(ruins.split(" ")[0]) > 300, "nenhum lugar em parede, telhado, copa, água funda, lava nem dentro de casa");
		final String naAgua = palco.noServidor(p -> {
			final List<BlockPos> achou = AcessoVisitas.lugares(p, Palco.galetos(p).get(0), Terreno.AGUA, 12, 30, 200);
			return achou.stream().allMatch(b -> p.level().getFluidState(b.below()).is(FluidTags.WATER)) + " " + achou.size();
		});
		palco.conferir(naAgua.startsWith("true ") && !naAgua.endsWith(" 0"), "quem é do mar fica na água (" + naAgua + ")");
		palco.comando("tp @p -400.5 -50 -40 0 25");
		palco.esperar(3);
		palco.foto("terreno_ruim");
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "tp @p 0.5 -60 0.5 0 0");
		palco.esperar(40);
	}

	/** Quem chegaria em cada bioma, em 4 mil sorteios: nenhum Encantado, que só vem no evento dele. */
	private static void raridades(Palco palco) {
		final BlockPos pos = new BlockPos(20, -60, 20);
		for (String hora : List.of("noon", "midnight")) {
			palco.comando("time set " + hora);
			palco.esperar(2);
			for (String bioma : List.of("savanna", "desert", "meadow", "plains", "forest", "river", "swamp", "beach", "dark_forest", "jagged_peaks", "windswept_savanna", "cherry_grove", "taiga")) {
				Relogio.bioma(palco, bioma, 32);
				final Map<String, Integer> quem = palco.noServidor(p -> AcessoVisitas.quemViria((ServerLevel) p.level(), pos, false, 4000));
				palco.log(hora + " " + bioma + ": " + quem.entrySet().stream().map(e -> e.getKey() + " " + String.format(java.util.Locale.ROOT, "%.1f%%", e.getValue() / 40.0)).collect(Collectors.joining(", ")));
				if (quem.keySet().stream().anyMatch(id -> br.galetocraft.evento.encantado.EncantadosRegras.soNoEvento(id)))
					palco.conferir(false, "um Encantado solto em " + bioma + ": " + quem);
				palco.conferir(!quem.containsKey("ninguém"), "em " + bioma + " (" + hora + ") sempre há quem venha");
			}
		}
		Relogio.bioma(palco, "flower_forest", 32);
		final Map<String, Integer> passam = palco.noServidor(p -> AcessoVisitas.quemPassaria((ServerLevel) p.level(), pos, 4000));
		palco.log("de passagem à noite no bosque: " + passam);
		Relogio.bioma(palco, "plains", 32);
		final Map<String, Integer> planicie = palco.noServidor(p -> AcessoVisitas.quemPassaria((ServerLevel) p.level(), pos, 4000));
		final int deFora = planicie.values().stream().mapToInt(Integer::intValue).sum();
		palco.log("de passagem à noite na planície: " + planicie);
		palco.conferir(deFora > 800 && deFora < 1200 && !planicie.containsKey("garnaparte"), "onde o Garnaparte mora, um em cada quatro está só de passagem: " + deFora);
		palco.conferir(planicie.getOrDefault("libeloco", 0) > deFora / 2, "a maioria deles é da mesma região: " + planicie);
		palco.conferir(passam.containsKey("vagalo") && !passam.containsKey("morcegalo") && !passam.containsKey("axococo"), "de passagem à noite vem o Vagalo, nunca quem é só de caverna ou de água");
		palco.comando("time set noon");
	}

	/** Dois amigos juntos dividem o mesmo bando; e o custo de olhar quatro jogadores. */
	private static void amigosECusto(Palco palco) {
		Relogio.bioma(palco, "savanna", 95);
		Relogio.comandos(palco, "gamerule spawn_mobs true", "tp @p 60.5 -60 60.5 0 0");
		palco.esperar(20);
		palco.fazerNoServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final List<FakePlayer> amigos = new ArrayList<>();
			// longe do jogador de verdade: dois juntos e dois sozinhos
			final double[][] onde = { { -40, -40 }, { -34, -38 }, { -40, 60 }, { 60, -60 } };
			for (int i = 0; i < onde.length; i++) {
				final FakePlayer f = FakePlayer.get(m, new GameProfile(UUID.nameUUIDFromBytes(("amigo" + i).getBytes()), "Amigo" + i));
				f.snapTo(onde[i][0], -60, onde[i][1], 0, 0);
				m.addNewPlayer(f);
				amigos.add(f);
			}
			int agora = m.getServer().getTickCount(), maisJuntos = 0;
			for (int s = 0; s < 1200; s++) {
				agora += 20;
				for (FakePlayer f : amigos)
					AcessoVisitas.olhar(f, agora);
				maisJuntos = Math.max(maisJuntos, Visitas.doJogador(amigos.get(0)).size());
			}
			final int um = Visitas.doJogador(amigos.get(0)).size(), dois = Visitas.doJogador(amigos.get(1)).size(), sozinho = Visitas.doJogador(amigos.get(2)).size();
			palco.log("dois juntos: " + um + " e " + dois + " (no máximo " + maisJuntos + "); sozinho: " + sozinho);
			palco.conferir(maisJuntos <= ANDANDO + 1 && um > 0 && dois > 0, "dois amigos juntos dividem o mesmo bando");
			palco.conferir(sozinho > 0 && sozinho <= ANDANDO, "quem está longe tem o bando dele");

			// custo: tudo cheio (o caso de sempre) e trazendo alguém a cada olhada (o pior caso, que só acontece a cada 10 s)
			final long[] cheio = new long[4000], trazendo = new long[1500];
			for (int volta = 0; volta < 2; volta++)
				for (int i = 0; i < cheio.length; i++) {
					final long t = System.nanoTime();
					AcessoVisitas.olhar(amigos.get(i % 4), agora);
					cheio[i] = System.nanoTime() - t;
				}
			int vieram = 0;
			for (int i = 0; i < trazendo.length; i++) {
				agora += 1300;
				final int antes = Palco.galetos(p).size();
				final long t = System.nanoTime();
				AcessoVisitas.olhar(amigos.get(i % 4), agora);
				trazendo[i] = System.nanoTime() - t;
				final List<GaloEntity> agoraHa = Palco.galetos(p);
				if (agoraHa.size() > antes)
					vieram++;
				// abre vaga outra vez
				if (agoraHa.size() > 8)
					agoraHa.get(m.getRandom().nextInt(agoraHa.size())).discard();
			}
			palco.log("custo com 4 jogadores e " + Palco.galetos(p).size() + " galetos: olhada " + resumo(cheio) + "; olhada em que falta gente " + resumo(trazendo) + " (" + vieram + " chegadas)");
			final double porTick = media(cheio) * 4 / 20 + media(trazendo) * 4 / 200;
			palco.log(String.format(java.util.Locale.ROOT, "custo por tick com 4 jogadores: %.1f microssegundos (%.3f%% de um tick de 50 ms)", porTick, porTick / 500));
			palco.conferir(porTick < 500, "as visitas gastam menos de 1% do tick com 4 jogadores");
			amigos.forEach(f -> m.removePlayerImmediately(f, Entity.RemovalReason.DISCARDED));
		});
		Relogio.semGaletos(palco);
		Relogio.comandos(palco, "gamerule spawn_mobs false");
		Relogio.bioma(palco, "plains", 95);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
	}

	private static double media(long[] nanos) {
		return java.util.Arrays.stream(nanos).average().orElse(0) / 1000;
	}

	private static String resumo(long[] nanos) {
		final long[] o = nanos.clone();
		java.util.Arrays.sort(o);
		return String.format(java.util.Locale.ROOT, "média %.1f µs, metade até %.1f, 99%% até %.1f, pior %.1f", media(nanos), o[o.length / 2] / 1000.0, o[o.length * 99 / 100] / 1000.0,
				o[o.length - 1] / 1000.0);
	}
}
