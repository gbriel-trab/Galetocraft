package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.mundo.GaloDoTelhado;
import br.galetocraft.mundo.GaloDoTelhadoMemoria;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * GALETO_MUNDO=normal: o galo do telhado num mundo com biomas. Quanto a procura custa, se o lugar é mesmo o que ele diz, o toque, a
 * pluma ganha, os nove vencidos, o Nether, a visita, o dono fora do jogo e o mundo salvo.
 */
public final class GaloNoMundoCena implements CenaNoJogo {
	/** O jirau: tábuas no ar, com uma escada, uma laje, uma cerca e um muro. */
	private int y;
	/** O que a visita leu na conversa. */
	private final List<String> conversa = new CopyOnWriteArrayList<>();

	private BlockPos escada() {
		return new BlockPos(0, y + 2, 0);
	}

	@Override
	public void rodar(Palco palco) {
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() < 2))
			throw new AssertionError("esta cena pede GALETO_MUNDO=normal");
		palco.comando("gamemode creative @p");
		palco.comando("time set noon");
		palco.comando("weather clear");
		palco.comando("tp @p 0.5 150 -5.5 0 20");
		palco.chegar();
		palco.fazerNoServidor(p -> p.removeAttached(Plumas.TIPO));
		y = palco.noServidor(p -> Math.max(64, p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0))) + 12;
		palco.comando(String.format("fill -6 %d -6 6 %d 6 minecraft:oak_planks", y, y));
		palco.comando(String.format("setblock 0 %d 0 minecraft:oak_stairs[facing=east]", y + 1));
		palco.comando(String.format("setblock 4 %d 0 minecraft:oak_slab", y + 1));
		palco.comando(String.format("setblock 4 %d 4 minecraft:oak_fence", y + 1));
		palco.comando(String.format("setblock -4 %d 4 minecraft:cobblestone_wall", y + 1));
		palco.comando(String.format("tp @p 0.5 %d -4.5 0 -10", y + 1));
		palco.esperar(10);

		medir(palco);
		colocar(palco);
		tocar(palco);
		vencer(palco);
		visita(palco);
		reabrir(palco);
		ingles(palco);
		nether(palco);
	}

	// ---------------------------------------------------------------- quanto custa

	private void medir(Palco palco) {
		// aquece antes de medir: a primeira volta paga a compilação
		palco.fazerNoServidor(p -> GaloDoTelhado.testeMedir((ServerLevel) p.level(), new BlockPos(700, 0, 700), Set.copyOf(Plumas.MESTRES)));
		double porPonto = 0;
		int pontos = 0;
		for (int[] l : new int[][] { { 0, 0 }, { 5000, 0 }, { -5000, 3000 }, { 20000, 20000 }, { -12000, -8000 }, { 3000, -15000 } }) {
			final GaloDoTelhado.Medida m = palco.noServidor(p -> GaloDoTelhado.testeMedir((ServerLevel) p.level(), new BlockPos(l[0], 0, l[1]), Set.copyOf(Plumas.MESTRES)));
			porPonto += m.ms();
			pontos += m.pontos();
			palco.log(String.format(Locale.ROOT, "procura inteira de %d %d: %.0f ms, %d pontos, pior lote %.2f ms, longe %s", l[0], l[1], m.ms(), m.pontos(), m.piorLote(), longe(new BlockPos(l[0], 0, l[1]), m.achados())));
		}
		palco.log(String.format(Locale.ROOT, "%.4f ms por ponto", porPonto / pontos));
		// o jeito do Minecraft, de uma vez só: quanto demora e se ele acha mais perto
		final BlockPos casa = escada();
		final Map<String, BlockPos> nossos = palco.noServidor(p -> GaloDoTelhado.testeMedir((ServerLevel) p.level(), casa, Set.copyOf(Plumas.MESTRES)).achados());
		for (String s : Plumas.MESTRES)
			palco.fazerNoServidor(p -> {
				final List<String> biomas = Aprendizado.get().mestre(s).biomas();
				final long t = System.nanoTime();
				final var dele = ((ServerLevel) p.level()).findClosestBiome3d(b -> Mestres.combina(b, biomas), casa, 6400, 32, 64);
				final double ms = (System.nanoTime() - t) / 1e6, longe = dele == null ? -1 : plano(casa, dele.getFirst());
				final double nosso = nossos.containsKey(s) ? plano(casa, nossos.get(s)) : -1;
				palco.log(String.format(Locale.ROOT, "%s: Minecraft %.0f ms, a %.0f blocos; nós, a %.0f", s, ms, longe, nosso));
				palco.conferir(dele == null || nosso >= 0 && nosso < longe + 64, s + ": não há lugar bem mais perto do que o que achamos");
			});
	}

	private static double plano(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	private static String longe(BlockPos daqui, Map<String, BlockPos> achados) {
		final StringBuilder r = new StringBuilder();
		for (String s : Plumas.MESTRES)
			r.append(s).append(' ').append(achados.containsKey(s) ? Math.round(plano(daqui, achados.get(s))) : "—").append(' ');
		return r.toString();
	}

	// ---------------------------------------------------------------- pôr, tocar, vencer

	private static String mestre(Palco palco, BlockPos onde) {
		return palco.noServidor(p -> GaloDoTelhadoCena.galo(p, onde).mestre());
	}

	private static boolean decidiu(Palco palco, BlockPos onde) {
		return palco.esperarAte(2400, () -> palco.noServidor(p -> !GaloDoTelhadoCena.galo(p, onde).procurando()));
	}

	private static String lugar(Palco palco, String chave, String mestre) {
		return palco.noCliente(mc -> Textos.s("galo_do_telhado." + chave, Textos.s("galo_do_telhado.lugar." + mestre)));
	}

	/** O que ele aponta é verdade: vai até lá, olha o bioma do chão e confere o rumo. */
	private static void conferirLugar(Palco palco, BlockPos onde, String quando) {
		final String m = mestre(palco, onde);
		final BlockPos la = palco.noServidor(p -> GaloDoTelhadoCena.galo(p, onde).testeLugares().get(m));
		palco.conferir(palco.noServidor(p -> {
			final ServerLevel mundo = (ServerLevel) p.level();
			mundo.getChunk(la.getX() >> 4, la.getZ() >> 4);
			final Holder<Biome> b = mundo.getBiome(new BlockPos(la.getX(), mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, la.getX(), la.getZ()), la.getZ()));
			palco.log(m + ": " + b.getRegisteredName() + " a " + Math.round(plano(onde, la)) + " blocos");
			return Mestres.combina(b, Aprendizado.get().mestre(m).biomas());
		}), quando + ": no chão daquele lugar há mesmo o bioma de " + m);
		final double certo = Mth.positiveModulo(Math.toDegrees(Math.atan2(la.getX() - onde.getX(), onde.getZ() - la.getZ())), 360);
		palco.conferir(palco.esperarAte(240, () -> palco.noCliente(mc -> mc.level.getBlockEntity(onde) instanceof GaloDoTelhadoMemoria g
				&& Math.abs(g.giro().velocidade()) < 1 && Math.abs(Mth.wrapDegrees(g.giro().angulo(1) - certo)) < 4)), quando + ": o bico parou em " + Math.round(certo) + " graus");
		palco.esperar(40);
		palco.conferir(Math.abs(Mth.wrapDegrees(GaloDoTelhadoCena.bico(palco, onde) - certo)) < 6, quando + ": e ficou lá, " + GaloDoTelhadoCena.bico(palco, onde));
	}

	private void colocar(Palco palco) {
		final BlockPos e = escada();
		palco.fazerNoServidor(p -> GaloDoTelhadoCena.por(p, e.below()));
		palco.esperar(1);
		final String diz = GaloDoTelhadoCena.aviso(palco), m0 = mestre(palco, e);
		// com a máquina folgada, um tique já basta para ele achar o lugar: aí ele diz logo para onde vai apontar
		palco.conferir(diz.equals(palco.noCliente(mc -> Textos.s("galo_do_telhado.procurando"))) || !m0.isEmpty() && diz.equals(lugar(palco, "aponta", m0)), "posto na escada: diz que está girando, ou já o que achou: " + diz);
		palco.esperar(15);
		palco.conferir(palco.noCliente(mc -> ((GaloDoTelhadoMemoria) mc.level.getBlockEntity(e)).giro().velocidade()) > 15, "gira a toda");
		palco.conferir(decidiu(palco, e), "decidiu");
		palco.esperar(2);
		final String m = mestre(palco, e);
		palco.conferirIgual(lugar(palco, "aponta", m), GaloDoTelhadoCena.aviso(palco), "diz o lugar, sem o nome");
		palco.conferir(palco.noServidor(p -> {
			final Map<String, BlockPos> l = GaloDoTelhadoCena.galo(p, e).testeLugares();
			return l.values().stream().filter(o -> plano(e, o) > 0).allMatch(o -> plano(e, o) >= plano(e, l.get(m)));
		}), "o primeiro é o lugar mais perto");
		palco.foto("aviso");
		conferirLugar(palco, e, "posto na escada");

		// mais três, um em cada apoio, todos de uma vez: a procura é dividida e todos chegam ao fim
		final BlockPos[] outros = { new BlockPos(4, y + 2, 0), new BlockPos(4, y + 2, 4), new BlockPos(-4, y + 2, 4) };
		palco.fazerNoServidor(p -> {
			for (BlockPos o : outros)
				GaloDoTelhadoCena.por(p, o.below());
		});
		final long[] pior = { 0 };
		final boolean todos = palco.esperarAte(4800, () -> palco.noServidor(p -> {
			pior[0] = Math.max(pior[0], p.level().getServer().getTickTimesNanos()[Math.floorMod(p.level().getServer().getTickCount() - 1, 100)]);
			for (BlockPos o : outros)
				if (!GaloDoTelhadoCena.galo(p, o).testeProcurou())
					return false;
			return GaloDoTelhadoCena.galo(p, e).testeProcurou();
		}));
		palco.conferir(todos, "os quatro acabaram de procurar; o tick mais demorado levou " + pior[0] / 1_000_000 + " ms");
		for (BlockPos o : outros)
			conferirLugar(palco, o, "posto em " + o.toShortString());
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		GaloDoTelhadoCena.tirar(palco, "quatro", new Vec3(0.5, y + 2.2, 2), 9, 0, 0.8);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("gamemode creative @p");
		palco.comando(String.format("tp @p 0.5 %d -4.5 0 -10", y + 1));
		palco.esperar(5);
	}

	private void tocar(Palco palco) {
		final BlockPos e = escada();
		final Set<String> ha = palco.noServidor(p -> GaloDoTelhadoCena.galo(p, e).testeLugares().keySet());
		palco.log("achados: " + ha);
		final String comeco = mestre(palco, e);
		final List<String> roda = new ArrayList<>(), certo = new ArrayList<>();
		final int i = Plumas.MESTRES.indexOf(comeco);
		for (int k = 1; k <= Plumas.MESTRES.size(); k++)
			if (ha.contains(Plumas.MESTRES.get((i + k) % Plumas.MESTRES.size())))
				certo.add(Plumas.MESTRES.get((i + k) % Plumas.MESTRES.size()));
		for (int k = 0; k < certo.size(); k++) {
			palco.fazerNoServidor(p -> GaloDoTelhadoCena.tocar(p, e));
			palco.esperar(2);
			final String m = mestre(palco, e);
			roda.add(m);
			final boolean aqui = palco.noServidor(p -> GaloDoTelhadoCena.galo(p, e).rumo() == null);
			palco.conferirIgual(lugar(palco, aqui ? "aqui" : "aponta", m), GaloDoTelhadoCena.aviso(palco), "tocado: diz o lugar na hora");
			if (!aqui)
				conferirLugar(palco, e, "tocado");
		}
		palco.conferirIgual(certo, roda, "o toque passa por todos, na ordem do estandarte, e volta ao começo");

		// com o botão do mouse de verdade, mirando no galo
		final String antes = mestre(palco, e);
		palco.comando(String.format("tp @p 0.5 %d -2.5 0 -16", y + 1));
		palco.esperar(10);
		palco.contexto.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		palco.esperar(5);
		palco.conferir(!mestre(palco, e).equals(antes), "o clique do mouse no galo também escolhe outro");
	}

	private void vencer(Palco palco) {
		final BlockPos e = escada();
		// clique repetido: cada um passa adiante, sem procurar de novo e sem travar
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 30; i++)
				GaloDoTelhadoCena.tocar(p, e);
		});
		palco.conferir(palco.noServidor(p -> !GaloDoTelhadoCena.galo(p, e).procurando()), "trinta toques seguidos: nada a procurar de novo");
		final String m = mestre(palco, e);
		palco.fazerNoServidor(p -> Plumas.vencer(p, m));
		palco.conferir(palco.esperarAte(60, () -> !mestre(palco, e).equals(m)), "venceu quem ele apontava: escolhe outro sozinho");
		conferirLugar(palco, e, "depois da vitória");
		final String agora = mestre(palco, e);
		final String outro = Plumas.MESTRES.stream().filter(s -> !s.equals(agora) && !s.equals(m)).findFirst().orElseThrow();
		palco.fazerNoServidor(p -> Plumas.vencer(p, outro));
		palco.esperar(60);
		palco.conferirIgual(agora, mestre(palco, e), "venceu outro: continua onde estava");
		palco.fazerNoServidor(p -> Plumas.MESTRES.forEach(s -> Plumas.vencer(p, s)));
		palco.conferir(palco.esperarAte(60, () -> mestre(palco, e).isEmpty()), "venceu os nove: larga o rumo");
		palco.fazerNoServidor(p -> GaloDoTelhadoCena.tocar(p, e));
		palco.esperar(2);
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("galo_do_telhado.donos", br.galetocraft.chefe.DonosRegras.N.aPartirDoNivel())), GaloDoTelhadoCena.aviso(palco), "e diz por quê: faltam os Donos, e o Bando ainda é fraco");
		palco.esperar(200);
		final float a = GaloDoTelhadoCena.bico(palco, e);
		palco.esperar(60);
		palco.conferir(Mth.positiveModulo(GaloDoTelhadoCena.bico(palco, e) - a, 360) > 5, "gira só com o vento");
		// começa de novo com três faltando
		palco.fazerNoServidor(p -> {
			p.removeAttached(Plumas.TIPO);
			p.setAttached(Plumas.TIPO, List.of("braseiro", "cascalho", "faisca", "terreiro"));
			GaloDoTelhadoCena.tocar(p, e);
		});
		palco.conferir(decidiu(palco, e) && FALTAM.contains(mestre(palco, e)), "com cinco dos nove faltando, escolhe entre eles");
	}

	// ---------------------------------------------------------------- de quem é, salvar, Nether

	/** Os Mestres que faltam ao dono, que já tem a pluma de quatro dos nove. */
	private static final Set<String> FALTAM = Set.of("mare", "verdejar", "ventania", "granizo", "penumbra");

	private void visita(Palco palco) {
		final BlockPos e = escada();
		palco.fazerNoServidor(p -> {
			final ServerPlayer ze = Compadre.entrar(p, "Ze", 2, -3);
			ze.teleportTo(2, y + 1, -3);
			ze.setAttached(Plumas.TIPO, List.of("mare", "verdejar", "ventania"));
		});
		palco.esperar(5);
		final List<String> roda = new ArrayList<>();
		for (int i = 0; i < FALTAM.size(); i++) {
			palco.fazerNoServidor(p -> GaloDoTelhadoCena.tocar(Compadre.achar(p, "Ze"), e));
			roda.add(mestre(palco, e));
		}
		palco.conferirIgual(FALTAM, Set.copyOf(roda), "a visita toca: roda entre os que faltam ao dono, não a ela");
		palco.fazerNoServidor(p -> Compadre.sair(p, "Ze"));

		// o dono fora do jogo: o jogador do teste passa a ser a visita
		final String antes = mestre(palco, e);
		palco.comando(String.format("data merge block 0 %d 0 {dono:[I;7,7,7,7],nome_do_dono:\"Ana\"}", y + 2));
		palco.esperar(100);
		palco.fazerNoCliente(mc -> ClientReceiveMessageEvents.GAME.register((fala, naFaixa) -> {
			if (!naFaixa)
				conversa.add(fala.getString());
		}));
		palco.fazerNoServidor(p -> GaloDoTelhadoCena.tocar(p, e));
		palco.esperar(3);
		palco.conferirIgual(antes, mestre(palco, e), "sem o dono no jogo, continua no último");
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("galo_do_telhado.de", "Ana", Textos.s("galo_do_telhado." + "aponta", Textos.s("galo_do_telhado.lugar." + antes)))),
				String.join(" / ", conversa), "e a visita lê na conversa de quem ele é: na faixa a frase não cabe");
		palco.foto("aviso_da_visita");
	}

	private void reabrir(Palco palco) {
		final BlockPos e = escada();
		palco.esperar(120);
		final float antes = palco.noServidor(p -> GaloDoTelhadoCena.galo(p, e).rumo());
		palco.comando("tp @p 1500.5 200 0.5");
		palco.conferir(palco.esperarAte(2400, () -> palco.noServidor(p -> p.level().getChunkSource().getChunkNow(0, 0) == null)), "o pedaço do jirau descarregou");
		palco.comando(String.format("tp @p 0.5 %d -4.5 0 -10", y + 1));
		palco.conferir(palco.esperarAte(2400, () -> GaloDoTelhadoCena.bico(palco, e) >= 0), "e voltou");
		palco.conferir(Math.abs(Mth.wrapDegrees(GaloDoTelhadoCena.bico(palco, e) - antes)) < 6, "voltou apontado para o mesmo lado, sem girar");
		palco.conferir(palco.noServidor(p -> GaloDoTelhadoCena.galo(p, e).testeProcurou() && !GaloDoTelhadoCena.galo(p, e).procurando()), "sem procurar de novo");
	}

	private void ingles(Palco palco) {
		final String era = palco.lingua("en_us");
		conversa.clear();
		palco.fazerNoServidor(p -> GaloDoTelhadoCena.tocar(p, escada()));
		palco.esperar(3);
		palco.conferir(conversa.size() == 1 && conversa.getFirst().startsWith("Ana's weathercock: It points to "), "em inglês: " + conversa);
		palco.foto("aviso_em_ingles");
		palco.lingua(era);
	}

	private void nether(Palco palco) {
		palco.comando("execute in minecraft:the_nether run fill -2 99 -2 2 104 2 air");
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5");
		palco.chegar();
		palco.comando("execute in minecraft:the_nether run fill -2 99 -2 2 104 2 air");
		palco.comando("execute in minecraft:the_nether run fill -2 99 -2 2 99 2 netherrack");
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5 0 0");
		palco.esperar(10);
		palco.fazerNoServidor(p -> GaloDoTelhadoCena.por(p, new BlockPos(0, 99, 2)));
		palco.esperar(3);
		palco.conferirIgual(palco.noCliente(mc -> Textos.s("galo_do_telhado.nao_ajuda")), GaloDoTelhadoCena.aviso(palco), "no Nether o vento não ajuda");
		palco.conferir(palco.noServidor(p -> {
			final GaloDoTelhadoMemoria g = GaloDoTelhadoCena.galo(p, new BlockPos(0, 100, 2));
			return g.rumo() == null && !g.procurando() && g.testeLugares().isEmpty();
		}), "e ele nem procura");
	}
}
