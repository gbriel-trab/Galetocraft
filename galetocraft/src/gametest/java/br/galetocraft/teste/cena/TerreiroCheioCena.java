package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.lwjgl.opengl.GL11;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Moradores;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Quanto pesa gente demais no terreiro: os 24 galetos de uma vez, e depois dez moradores, os sete Mestres e a bandinha juntos.
 * O tempo do quadro é do desenho feito pelo processador, sem placa de vídeo: vale para comparar uma cena com a outra.
 */
public final class TerreiroCheioCena implements CenaNoJogo {
	private static final BlockPos POLEIRO = new BlockPos(0, -60, -8);
	/** Mais do que isto por tick, num servidor de 50 ms, já seria peso demais para um terreiro só. */
	private static final double FOLGA_DO_TICK = 10;
	private static final List<Long> TICKS_DO_CLIENTE = new ArrayList<>();
	private static long comecou;
	private static boolean ligado;
	private Palco palco;

	private record Peso(double tick, double quadro, double envio, double cliente) {}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!ligado) {
			ligado = true;
			ClientTickEvents.START_CLIENT_TICK.register(mc -> comecou = System.nanoTime());
			ClientTickEvents.END_CLIENT_TICK.register(mc -> TICKS_DO_CLIENTE.add(System.nanoTime() - comecou));
		}
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		palco.semNinguem();
		olharDe(0.5, -56, -5.5, 0, 25);
		medir("aquecendo"); // a primeira medida paga a compilação do Java
		final Peso vazio = medir("terreiro vazio");
		vinteEQuatro(vazio);
		cheio();
		palco.fazerNoServidor(NoiteDosMestres::testeDesfazer);
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
		palco.comando("setblock 0 -60 -8 air");
		palco.comando("time set noon");
		palco.limpar();
	}

	private void olharDe(double x, double y, double z, double giro, double inclina) {
		palco.comando("gamemode spectator @p");
		palco.comando(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, giro, inclina));
		palco.esperar(20);
	}

	private void vinteEQuatro(Peso vazio) {
		palco.fazerNoServidor(p -> {
			final List<Especie> todas = new ArrayList<>();
			DadosGaletocraft.get().especies().forEach(todas::add);
			for (int i = 0; i < todas.size(); i++) {
				final var e = todas.get(i);
				GaloEntity.porCopia((ServerLevel) p.level(), e.id(), Individuo.novo(e, p.getRandom(), 20), Papel.MATO, new Vec3(-6.5 + i % 6 * 2.8, -60, -1 + i / 6 * 3.2), 180);
			}
		});
		palco.esperar(30);
		palco.conferirIgual(DadosGaletocraft.get().totalEspecies(), palco.noServidor(p -> Palco.galetos(p).size()), "um galeto de cada, todos juntos");
		palco.foto("24_galetos");
		final Peso p = medir("24 galetos");
		palco.conferir(p.tick - vazio.tick < FOLGA_DO_TICK, "24 galetos soltos cabem no tick do servidor");
		palco.semNinguem();
	}

	private void cheio() {
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		final List<UUID> ids = palco.bando(NoiteCena.BANDO);
		palco.fazerNoServidor(p -> {
			p.removeAttached(NoiteDosMestres.TIPO);
			p.setAttached(Plumas.TIPO, List.copyOf(Plumas.MESTRES));
			p.setAttached(Moradores.TIPO, Map.of());
			EquipeTreinador eq = EquipeTreinador.de(p);
			for (String g : List.of("cocorak:31", "quartzalo:9", "vagalo:12", "esporoco:26", "castoroco:8", "frankoco:40", "pirococo:33", "morcegalo:5", "salambrasa:11", "faiscoco:22"))
				eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
			EquipeTreinador.gravar(p, eq);
			p.teleportTo(0.5, -60, -10.5);
			PoleiroCena.por(p, POLEIRO);
			for (var g : eq.reservas())
				Moradores.atender(p, new Moradores.Morar(POLEIRO, g.id(), true));
			p.teleportTo(0.5, -60, 0.5);
		});
		palco.esperar(80);
		palco.conferirIgual(10L, palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.papel() == Papel.MORADOR).count()), "dez moradores no terreiro");
		olharDe(0.5, -55, 0.5, 180, 25);
		palco.foto("dez_moradores");
		medir("10 moradores soltos");
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(3);
		palco.conferir(palco.noServidor(NoiteDosMestres::chamar), "chamei os sete");
		palco.comando("time set 13600");
		palco.conferir(palco.esperarAte(700, () -> "SORTEIO".equals(NoiteCena.fase(palco))), "os sete na roda");
		palco.conferir(palco.esperarAte(500, () -> "TelaNoite".equals(palco.tela())), "a escolha abre");
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.esperar(3);
		olharDe(0.5, -52, -16.5, 0, 28);
		palco.foto("noite_e_moradores");
		palco.conferirIgual(7, palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(80)).size()), "sete Mestres");
		medir("10 moradores e a Noite dos Mestres");
		palco.comando("gamemode survival @p");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.esperar(5);
		palco.fazerNoServidor(p -> NoiteDosMestres.testeLutar(p, ids.subList(0, 3)));
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), "a luta começa");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.fecharBoasVindas();
		});
		LutaDeTeste.suaVez(palco);
		palco.fazerNoCliente(mc -> Bandinha.ouvir(100, false));
		palco.esperar(40);
		palco.foto("tudo_junto");
		palco.log("o maior recado da Rinha até aqui: " + palco.noCliente(mc -> ((TelaRinha) mc.screen).estado().toString().length()) + " letras (o limite da rede é 32767)");
		final Peso p = medir("10 moradores, a Noite, a Rinha e a bandinha");
		palco.conferir(p.tick < FOLGA_DO_TICK * 2, "o terreiro cheio cabe no tick do servidor");
	}

	/** O do meio e o pior quase sempre (95%) de tantas medidas, em milissegundos. */
	private static double[] meio(long[] t) {
		Arrays.sort(t);
		return new double[] { t[t.length / 2] / 1e6, t[t.length * 95 / 100] / 1e6 };
	}

	private Peso medir(String oQue) {
		// o passo do jogo, com os dois lados andando juntos: é dele o tick do cliente
		palco.fazerNoCliente(mc -> TICKS_DO_CLIENTE.clear());
		palco.esperar(60);
		final double[] cliente = palco.noCliente(mc -> meio(TICKS_DO_CLIENTE.stream().mapToLong(x -> x).toArray()));
		final double[][] quadro = palco.noCliente(mc -> {
			final long[] envio = new long[60], total = new long[60];
			for (int i = 0; i < total.length; i++) {
				GL11.glFinish();
				final long t = System.nanoTime();
				mc.gameRenderer.render(mc.getDeltaTracker(), true);
				envio[i] = System.nanoTime() - t;
				GL11.glFinish();
				total[i] = System.nanoTime() - t;
			}
			return new double[][] { meio(envio), meio(total) };
		});
		final double[] tick = palco.noServidor(p -> {
			final long[] t = new long[160];
			for (int i = 0; i < t.length; i++) {
				final long a = System.nanoTime();
				p.level().getServer().tickServer(() -> true);
				t[i] = System.nanoTime() - a;
			}
			return meio(t);
		});
		palco.log(String.format(Locale.ROOT, "PESO %s: servidor %.2f ms por tick (95%%: %.2f) | cliente %.2f ms por tick (95%%: %.2f) | quadro %.1f ms, dos quais %.1f ms montando (sem placa de vídeo) | %d galetos à vista",
				oQue, tick[0], tick[1], cliente[0], cliente[1], quadro[1][0], quadro[0][0], palco.noServidor(p -> Palco.galetos(p).size())));
		return new Peso(tick[0], quadro[1][0], quadro[0][0], cliente[0]);
	}
}
