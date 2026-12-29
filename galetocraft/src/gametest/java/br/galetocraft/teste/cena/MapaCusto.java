package br.galetocraft.teste.cena;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mapa.Lugares;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;

/** Quanto o mapa custa, medido com o jogo rodando: cada quadro do mapinha com 24 galetos em volta e cada tique. */
public final class MapaCusto {
	/** Soma os tempos de uma coisa que acontece muitas vezes. */
	public static final class Cronometro {
		private static final ThreadMXBean RELOGIO = ManagementFactory.getThreadMXBean();
		private final LongArrayList tempos = new LongArrayList();
		private long inicio;

		public void comeca() {
			inicio = agora();
		}

		public void acaba() {
			tempos.add(agora() - inicio);
		}

		void zerar() {
			tempos.clear();
		}

		/** O tempo de processador desta linha: a vez que a máquina cheia dá a outro programa não conta. */
		private static long agora() {
			return RELOGIO.getCurrentThreadCpuTime();
		}

		double media() {
			return tempos.longStream().average().orElse(0) / 1e6;
		}

		/** Quase sempre (98 vezes em cada 100) gasta até isto, em milissegundos. */
		double quaseSempre() {
			final long[] t = tempos.longStream().sorted().toArray();
			return t.length == 0 ? 0 : t[(t.length - 1) * 98 / 100] / 1e6;
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "média %.3f ms, 98%% das vezes até %.3f ms, pior %.2f ms, %d vezes", media(), quaseSempre(),
					tempos.longStream().max().orElse(0) / 1e6, tempos.size());
		}
	}

	/** Ligado pelo mixin MapaRelogioMixin em todo tique do jogo. */
	public static final Cronometro TIQUE = new Cronometro();

	private MapaCusto() {}

	/** Um galeto de cada espécie em volta, o mapinha grande e longe: o quadro mais cheio que o jogo costuma ter. */
	static void medir(Palco palco) {
		final List<String> especies = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies()) {
			final double giro = especies.size() * 2.4, longe = 8 + 60.0 * especies.size() / DadosGaletocraft.get().totalEspecies(); // até 68 blocos: mais longe do que isso o Minecraft já não os manda
			final var id = RinhaNoPalco.indomado(palco, e.id() + ":12", 0.5 + longe * Math.cos(giro), 0.5 + longe * Math.sin(giro));
			palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, id).setNoAi(true));
			especies.add(e.id());
		}
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			Opcoes.mapinhaTamanho(2);
		});
		TIQUE.zerar();
		palco.esperar(100);
		palco.log("o tique do mapa, parado, com 24 galetos: " + TIQUE);
		palco.conferir(TIQUE.quaseSempre() < 2, "o tique do mapa gasta menos de 2 ms");
		palco.fazerNoServidor(p -> {
			final Cronometro lugares = new Cronometro();
			for (int k = 0; k < 2000; k++) {
				if (k == 1000)
					lugares.zerar();
				lugares.comeca();
				Lugares.de(p);
				lugares.acaba();
			}
			palco.log("no servidor, a cada 2 segundos, juntar os lugares de um jogador: " + lugares);
		});
		palco.foto("custo_24_galetos");
		palco.conferirIgual(especies.size(), palco.noCliente(mc -> Mapa.radar().vistos().size()), "um de cada, todos no mapinha");
		// a faixa de baixo do mapa grande não tem lugar para todos
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(15);
		final List<String> naFaixa = palco.noCliente(mc -> especies.stream().filter(e -> ((TelaMapa) mc.screen).testeToque("perto." + e) != null).toList());
		palco.conferir(naFaixa.size() > 8 && naFaixa.size() < especies.size() && naFaixa.contains("quetzalcoco"), "a faixa mostra as que cabem, e a Lenda está entre elas: " + naFaixa);
		palco.foto("custo_24_galetos_grande");
		palco.conferir(quadro(palco, "mapa grande", (mc, g) -> mc.screen.render(g, 0, 0, 0)) < 2, "um quadro do mapa grande com 24 galetos gasta menos de 2 ms");
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.esperar(3);
		palco.conferir(quadro(palco, "mapinha", (mc, g) -> Mapinha.desenhar(g, mc.getDeltaTracker())) < 1, "um quadro do mapinha com 24 galetos gasta menos de 1 ms");
		quadros(palco);
		palco.semNinguem();
	}

	/** Monta este desenho muitas vezes, como o jogo faz a cada quadro, e conta os pontos que ele manda. Devolve a média, em milissegundos. */
	private static double quadro(Palco palco, String qual, BiConsumer<Minecraft, GuiGraphics> desenho) {
		final Cronometro montar = new Cronometro(), mandar = new Cronometro();
		final AtomicInteger pontos = new AtomicInteger();
		palco.fazerNoCliente(mc -> {
			final GuiRenderState estado = new GuiRenderState();
			final GuiGraphics g = new GuiGraphics(mc, estado, 0, 0);
			final VertexConsumer conta = new Conta(pontos);
			for (int k = 0; k < 6000; k++) {
				if (k == 3000) { // até aqui foi só para o Java esquentar
					montar.zerar();
					mandar.zerar();
					pontos.set(0);
				}
				estado.reset();
				montar.comeca();
				desenho.accept(mc, g);
				montar.acaba();
				mandar.comeca();
				estado.forEachElement(e -> e.buildVertices(conta), GuiRenderState.TraverseRange.ALL);
				mandar.acaba();
			}
		});
		palco.log("um quadro do " + qual + " com 24 galetos: montar " + montar + "; mandar os pontos " + mandar + "; " + pontos.get() / 3000 + " pontos por quadro");
		return montar.media() + mandar.media();
	}

	/** Quanto dura o quadro inteiro do jogo sem e com o mapinha. Alternados, para a máquina cheia pesar igual nos dois; vale o do meio. */
	private static void quadros(Palco palco) {
		final List<Double> sem = new ArrayList<>(), com = new ArrayList<>();
		for (int i = 0; i < 120; i++) {
			final boolean liga = i % 2 == 1;
			palco.fazerNoCliente(mc -> Opcoes.mapinha(liga));
			palco.esperar(3);
			(liga ? com : sem).add(palco.noCliente(mc -> mc.getFrameTimeNs() / 1e6));
		}
		palco.log(String.format(Locale.ROOT, "o quadro inteiro do jogo (com a placa de vídeo imitada pelo processador): %.2f ms sem o mapinha, %.2f ms com ele",
				sem.stream().sorted().skip(30).findFirst().orElseThrow(), com.stream().sorted().skip(30).findFirst().orElseThrow()));
	}

	/** Recebe os pontos como o jogo receberia, e só conta. */
	private record Conta(AtomicInteger quantos) implements VertexConsumer {
		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			quantos.incrementAndGet();
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return this;
		}

		@Override
		public VertexConsumer setColor(int cor) {
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float l) {
			return this;
		}
	}
}
