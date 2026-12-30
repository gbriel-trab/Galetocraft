package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.spawn.Visitas;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Quanto as visitas pesam no servidor com 1, 5 e 20 jogadores espalhados, onde ninguém pode chegar, e com um jogador voando depressa. */
public final class PesoCena implements CenaNoJogo {
	/** Distância entre um jogador e outro: ninguém divide o bando com ninguém. */
	private static final int ESPACO = 320;

	private static final List<FakePlayer> GENTE = new ArrayList<>();
	private static final Map<Entity.RemovalReason, Integer> SAIRAM = new HashMap<>();
	/** Os galetos que entraram no mundo. */
	private static final java.util.Set<UUID> VIERAM = new java.util.HashSet<>();
	/** Em que tique cada um deles chegou. */
	private static final List<Integer> QUANDO = new java.util.ArrayList<>();
	private static long gasto, pior;
	private static int olhadas;
	private static boolean ligado;

	/** Olha os jogadores de mentira como o jogo olha os de verdade: cada um uma vez por segundo. */
	private static void ligar() {
		if (ligado)
			return;
		ligado = true;
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			long nesteTick = 0;
			for (FakePlayer f : GENTE)
				if ((s.getTickCount() + f.getId()) % 20 == 0) {
					final long t = System.nanoTime();
					AcessoVisitas.olhar(f, s.getTickCount());
					nesteTick += System.nanoTime() - t;
					olhadas++;
				}
			gasto += nesteTick;
			pior = Math.max(pior, nesteTick);
		});
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity && VIERAM.add(e.getUUID()))
				QUANDO.add(mundo.getServer().getTickCount());
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity)
				SAIRAM.merge(e.getRemovalReason() == null ? Entity.RemovalReason.UNLOADED_TO_CHUNK : e.getRemovalReason(), 1, Integer::sum);
		});
	}

	static FakePlayer gente(ServerLevel m, int i, double x, double y, double z) {
		final FakePlayer f = FakePlayer.get(m, new GameProfile(UUID.nameUUIDFromBytes(("peso" + m.dimension().identifier() + i).getBytes()), "Peso" + i));
		f.snapTo(x, y, z, 0, 0);
		m.addNewPlayer(f);
		return f;
	}

	private static long tick(MinecraftServer s) {
		final long t = System.nanoTime();
		s.tickServer(() -> true);
		return System.nanoTime() - t;
	}

	/** O tempo de um tick inteiro do servidor, em milissegundos (o do meio, em 200). */
	private static double tickDoMeio(Palco palco) {
		final long[] t = new long[200];
		for (int feito = 0; feito < t.length; feito += 40) { // aos poucos: com a máquina cheia, tudo de uma vez passa dos 10 segundos da ferramenta
			final int de = feito;
			palco.fazerNoServidor(p -> {
				for (int i = de; i < de + 40; i++)
					t[i] = tick(p.level().getServer());
			});
			palco.esperar(1);
		}
		java.util.Arrays.sort(t);
		return t[t.length / 2] / 1e6;
	}

	@Override
	public void rodar(Palco palco) {
		ligar();
		palco.limpar();
		Relogio.comandos(palco, "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 10");
		palco.servidor.runOnServer(s -> s.getPlayerList().setSimulationDistance(6));
		for (int n : new int[] { 1, 5, 20 })
			espalhados(palco, n);
		palco.fazerNoServidor(p -> sair((ServerLevel) p.level()));
		voando(palco);
		ondeNinguemChega(palco);
		palco.servidor.runOnServer(s -> s.getPlayerList().setSimulationDistance(10));
		Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule galetocraft:visitas_por_jogador 10");
		palco.limpar();
	}

	private static void sair(ServerLevel m) {
		GENTE.forEach(f -> m.removePlayerImmediately(f, Entity.RemovalReason.DISCARDED));
		GENTE.clear();
	}

	private static void espalhados(Palco palco, int n) {
		palco.fazerNoServidor(p -> {
			for (int i = GENTE.size(); i < n; i++)
				GENTE.add(gente((ServerLevel) p.level(), i, 1000.5 + i % 5 * ESPACO, -60, 1000.5 + i / 5 * ESPACO));
		});
		assentar(palco);
		palco.comando("gamerule galetocraft:visitas_por_jogador 0");
		Relogio.acelerar(palco, 400);
		final double vazio = tickDoMeio(palco);
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		final int pedacos = palco.noServidor(p -> ((ServerLevel) p.level()).getChunkSource().getLoadedChunksCount());
		gasto = pior = olhadas = 0;
		// uma noite cai no meio: explorando chegam até 32; na virada, mais 3 cantando
		palco.comando("time set 12000");
		palco.comando("gamerule advance_time true");
		final int ticks = 2400;
		Relogio.acelerar(palco, ticks);
		palco.comando("gamerule advance_time false");
		final double porTick = gasto / 1000.0 / ticks, umPior = pior / 1000.0;
		final double cheio = tickDoMeio(palco);
		final List<Integer> quantos = palco.noServidor(p -> GENTE.stream().map(f -> Visitas.doJogador(f).size()).toList());
		palco.log(String.format(Locale.ROOT, "%d jogadores: as visitas gastam %.1f µs por tick (pior tick %.0f µs, %d olhadas); galetos em volta de cada um: %s; tick inteiro do servidor %.2f ms sem galetos e %.2f ms com eles",
				n, porTick, umPior, olhadas, quantos, vazio, cheio));
		palco.conferir(quantos.stream().allMatch(q -> q > 0 && q <= 10 * Visitas.POR_PONTO), n + " jogadores: cada um com o bando dele, nunca mais de " + 10 * Visitas.POR_PONTO);
		palco.conferir(porTick < 500, n + " jogadores: menos de 1% do tick");
		palco.conferirIgual(pedacos, palco.noServidor(p -> ((ServerLevel) p.level()).getChunkSource().getLoadedChunksCount()), "nenhum pedaço de mundo carregado a mais");
		palco.comando("time set noon");
	}

	/** Meio minuto de élitro com foguete (30 blocos por segundo), no passo do jogo: quem ficou para trás some ou dorme no pedaço dele, sem encher. */
	private static void voando(Palco palco) {
		// os três que vêm cantar na virada do dia não seguem o intervalo dos outros: que cheguem (ou desistam) antes do voo
		Relogio.acelerar(palco, 1900);
		Relogio.semGaletos(palco);
		palco.comando("gamemode creative @p");
		// o chão do caminho pronto antes de voar: com a máquina cheia ele não carregava a tempo e não havia onde chegar
		Relogio.comandos(palco, "forceload add 0 -1049 511 -952", "forceload add 512 -1049 1000 -952", "tp @p 0.5 -50 -1000.5 -90 0");
		palco.carregar(0, -1049, 1000, -952);
		assentar(palco);
		SAIRAM.clear();
		VIERAM.clear();
		QUANDO.clear();
		// com a máquina cheia o mundo demora a carregar, e as primeiras chegam antes de ele levantar voo
		final int antes = VIERAM.size();
		int maior = 0;
		for (int i = 0; i < 600; i++) {
			maior = Math.max(maior, palco.noServidor(p -> {
				p.teleportTo(p.getX() + 1.5, -50, p.getZ());
				return Visitas.doJogador(p).size();
			}));
			palco.esperar(1);
		}
		final int vieram = VIERAM.size() - antes;
		palco.comando("tp @p 0.5 -50 1000.5 -90 0");
		palco.esperar(100);
		palco.log("voando 900 blocos em 30 s: " + vieram + " chegaram (mais " + antes + " antes de ele sair), no máximo " + maior + " em volta; depois que ele foi embora: " + SAIRAM);
		palco.conferir(vieram >= 1 && SAIRAM.values().stream().mapToInt(Integer::intValue).sum() >= vieram, "voando depressa também se vê gente lá embaixo, e quem ficou para trás some: vieram " + vieram + ", saíram " + SAIRAM);
		palco.conferir(java.util.stream.IntStream.range(1, QUANDO.size()).allMatch(i -> QUANDO.get(i).equals(QUANDO.get(i - 1)) || QUANDO.get(i) - QUANDO.get(i - 1) >= 20), "uma turma de cada vez, um segundo ou mais entre elas");
		palco.comando("forceload remove all");
		palco.conferir(maior <= 8 * Visitas.POR_PONTO, "e não passa de quatro quintos do teto: " + maior);
		Relogio.comandos(palco, "gamemode survival @p", "tp @p 0.5 -60 0.5 0 0");
		palco.esperar(20);
	}

	/** Espera os pedaços do mundo em volta de todos acabarem de carregar. */
	private static void assentar(Palco palco) {
		int antes = -1, parado = 0;
		for (int i = 0; i < 100 && parado < 4; i++) {
			palco.esperar(20);
			final int agora = palco.noServidor(p -> ((ServerLevel) p.level()).getChunkSource().getLoadedChunksCount());
			parado = agora == antes ? parado + 1 : 0;
			antes = agora;
		}
	}

	/** No vazio e no alto do céu ninguém chega; no Nether e no Fim, só os andarilhos dali. Nada é carregado, e a olhada custa quase nada. */
	private static void ondeNinguemChega(Palco palco) {
		int numero = 100;
		for (String[] l : new String[][] { { "the_nether", "80", "Nether" }, { "the_end", "90", "Fim" }, { "overworld", "-300", "vazio" }, { "overworld", "200", "alto do céu" } }) {
			final int quem = numero++; // um jogador novo em cada lugar: o mesmo, já retirado do mundo, não recebe ninguém em lugar nenhum
			palco.fazerNoServidor(p -> {
				for (ServerLevel m : p.level().getServer().getAllLevels())
					if (m.dimension().identifier().getPath().equals(l[0]))
						GENTE.add(gente(m, quem, 3000.5, Double.parseDouble(l[1]), 3000.5));
			});
			palco.esperar(60);
			palco.fazerNoServidor(p -> {
				final FakePlayer f = GENTE.getLast();
				final ServerLevel m = (ServerLevel) f.level();
				final int pedacos = m.getChunkSource().getLoadedChunksCount();
				int agora = m.getServer().getTickCount() + 10000;
				final int voltas = 2000;
				final java.util.Set<UUID> antes = new java.util.HashSet<>(VIERAM);
				if (l[0].equals("overworld"))
					palco.conferir(Visitas.recebe(f), l[2] + ": ele pode receber visita, só falta lugar");
				final long t = System.nanoTime();
				for (int i = 0; i < voltas; i++)
					AcessoVisitas.olhar(f, agora += 1300);
				final double custo = (System.nanoTime() - t) / 1000.0 / voltas;
				final int vieram = VIERAM.size() - antes.size(); // quem entrou no mundo, a qualquer altura
				palco.log(String.format(Locale.ROOT, "%s: %.1f µs por olhada (uma por segundo), %d chegaram", l[2], custo, vieram));
				palco.conferir(custo < 1000, l[2] + ": quase não custa");
				final String daqui = m.dimension().identifier().toString();
				final java.util.List<String> quais = new java.util.ArrayList<>();
				for (Entity e : m.getAllEntities())
					if (e instanceof GaloEntity g && VIERAM.contains(g.getUUID()) && !antes.contains(g.getUUID()))
						quais.add(g.especie());
				if (l[0].equals("overworld"))
					palco.conferir(vieram == 0, l[2] + ": ninguém chega");
				else
					palco.conferir(vieram <= 10 * Visitas.POR_PONTO && quais.stream().allMatch(q -> br.galetocraft.spawn.HabitatGaletos.andaPor(q).contains(daqui)
							|| br.galetocraft.spawn.HabitatGaletos.vive(q, m.getBiome(f.blockPosition()))), l[2] + ": só chega quem anda por lá: " + quais);
				palco.conferirIgual(pedacos, m.getChunkSource().getLoadedChunksCount(), l[2] + ": nenhum pedaço carregado a mais");
				m.removePlayerImmediately(f, Entity.RemovalReason.DISCARDED);
				GENTE.removeLast();
			});
		}
		palco.conferir(palco.noServidor(p -> p.level().dimension() == Level.OVERWORLD), "o jogador de verdade não saiu do lugar");
	}
}
