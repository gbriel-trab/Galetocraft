package br.galetocraft.client.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.chefe.VelhoEntity;
import br.galetocraft.client.AoSair;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O céu do Fim para quem se senta na pedra ao lado do velho: uma constelação por espécie. A de quem a pessoa já teve brilha
 * inteira, e a que ela olha conta a história dela; a que falta é só um pontinho. Não passa pelo servidor: cada um vê o seu céu.
 */
public final class CeuDoVelho {
	private static final Identifier ESTRELA = GaletocraftMod.id("textures/ceu/estrela.png");
	/** A altura da fileira de baixo, em graus, e a da última espécie da conta, que fica no alto de tudo. */
	private static final double EMBAIXO = 16, NO_ALTO = 84;
	/** Até onde a fileira vai para cada lado: um pouco menos do que a cabeça de quem está sentado vira, para todas poderem ser olhadas. */
	private static final double PARA_O_LADO = AssentoEntity.VIRA - 3;
	/** Meia largura de cada desenho, em graus: a maior em que todas cabem, e nunca mais que isto. {@code FOLGA}: de um desenho ao outro. */
	private static final double LARGO = 7.2, LARGO_NO_ALTO = 12, FOLGA = 1.1;
	/** A que distância dos olhos ele é pintado, e a parte da distância de visão que a névoa ainda não pega. */
	private static final double LONGE = 40, SEM_NEVOA = 0.8;
	/** Uma se acende depois da outra, em tantos ticks; quanto demora para a escolhida clarear; e a que distância da mira ela ainda vale, em graus. */
	private static final int UMA_A_UMA = 3, ACENDE = 24, CLAREIA = 9, MIRA = 9;
	/** Quanto o assento pode estar longe da pedra dele e ainda ser ela. */
	private static final double NA_PEDRA = 1;

	/** Uma constelação: onde fica no céu, para quem olha para onde o velho olha, e as estrelas dela em volta do meio, de −1 a 1. */
	private record Desenho(Especie especie, double lado, double sobe, double largo, float[][] estrelas, float[] olho, int cor) {
		Vec3 meio(float frente) {
			return Vec3.directionFromRotation((float) -sobe, frente + (float) lado);
		}

		/** Um ponto do desenho, na distância 1. */
		Vec3 ponto(float frente, float x, float y) {
			final double k = Math.tan(Math.toRadians(largo));
			return meio(frente).add(Vec3.directionFromRotation(0, frente + (float) lado + 90).scale(x * k)).add(Vec3.directionFromRotation((float) -sobe - 90, frente + (float) lado).scale(y * k));
		}
	}

	private static @Nullable List<Desenho> desenhos;
	/** O quanto cada uma está clara, de 0 a {@link #CLAREIA}, neste tick e no anterior. */
	private static final int[] CLARO = new int[256], ANTES = new int[256];
	private static int idade, escolhida = -1;
	private static float frente;

	private CeuDoVelho() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(CeuDoVelho::tique);
		WorldRenderEvents.BEFORE_ENTITIES.register(CeuDoVelho::desenhar);
		HudElementRegistry.addLast(GaletocraftMod.id("ceu_do_velho"), CeuDoVelho::contar);
		AoSair.registrar(CeuDoVelho::apagar);
	}

	/** A espécie cuja história está na tela; null = nenhuma. */
	public static @Nullable String testeEscolhida() {
		return escolhida < 0 ? null : desenhos().get(escolhida).especie().id();
	}

	/** Onde fica cada uma: para que lado, a que altura e a meia largura, em graus. */
	public static List<double[]> testeLugares() {
		return desenhos().stream().map(d -> new double[] { d.lado(), d.sobe(), d.largo() }).toList();
	}

	/** Quantas constelações há no céu agora: 0 = a pessoa não está na pedra. */
	public static int testeNoCeu() {
		return idade == 0 ? 0 : desenhos().size();
	}

	/** Para que lado olhar para ver esta espécie: giro e inclinação. */
	public static float[] testeOnde(String especie) {
		final Desenho d = desenhos().stream().filter(x -> x.especie().id().equals(especie)).findFirst().orElseThrow();
		return new float[] { frente + (float) d.lado(), (float) -d.sobe() };
	}

	private static void apagar() {
		idade = 0;
		escolhida = -1;
		java.util.Arrays.fill(CLARO, 0);
		java.util.Arrays.fill(ANTES, 0);
	}

	private static List<Desenho> desenhos() {
		if (desenhos == null) {
			final List<Desenho> l = new ArrayList<>();
			final JsonObject todas = ler().getAsJsonObject("especies");
			final List<Especie> especies = new ArrayList<>();
			DadosGaletocraft.get().especies().forEach(e -> {
				if (todas.has(e.id()))
					especies.add(e);
			});
			// a Lenda vai para o alto; as outras, na ordem do Galetário, de baixo para cima
			especies.sort(java.util.Comparator.comparing((Especie e) -> br.galetocraft.dados.Regras.lendario(e.raridade())));
			final List<double[]> lugares = lugares(especies.size() - 1);
			for (int i = 0; i < lugares.size(); i++)
				l.add(ler(especies.get(i), todas, lugares.get(i)[0], lugares.get(i)[1], lugares.get(i)[2]));
			l.add(ler(especies.getLast(), todas, 0, NO_ALTO, LARGO_NO_ALTO));
			desenhos = List.copyOf(l);
		}
		return desenhos;
	}

	/** Em fileiras, de baixo para cima, o mais largo que der sem encostar uma na outra: com mais espécies, cada desenho encolhe um pouco. */
	private static List<double[]> lugares(int quantas) {
		for (double largo = LARGO;; largo -= 0.1) {
			final List<double[]> l = new ArrayList<>();
			for (double sobe = EMBAIXO; sobe < NO_ALTO - LARGO_NO_ALTO - largo && l.size() < quantas; sobe += 2 * largo * FOLGA) {
				final double passo = 2 * largo * FOLGA / Math.cos(Math.toRadians(sobe));
				final int n = Math.min((int) (2 * PARA_O_LADO / passo) + 1, quantas - l.size()); // a última fileira, com menos, também fica no meio
				for (int j = 0; j < n; j++)
					l.add(new double[] { (j - (n - 1) / 2.0) * passo, sobe, largo });
			}
			if (l.size() == quantas)
				return l;
		}
	}

	private static Desenho ler(Especie e, JsonObject todas, double lado, double sobe, double largo) {
		final JsonObject o = todas.getAsJsonObject(e.id());
		final JsonArray l = o.getAsJsonArray("estrelas");
		final float[][] estrelas = new float[l.size()][];
		for (int i = 0; i < estrelas.length; i++)
			estrelas[i] = dois(l.get(i).getAsJsonArray());
		return new Desenho(e, lado, sobe, largo, estrelas, dois(o.getAsJsonArray("olho")), e.elementos().getFirst().cor & 0xFFFFFF);
	}

	private static float[] dois(JsonArray a) {
		return new float[] { a.get(0).getAsFloat(), a.get(1).getAsFloat() };
	}

	private static JsonObject ler() {
		try (InputStream in = CeuDoVelho.class.getResourceAsStream("/galetocraft_dados/constelacoes.json")) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo constelacoes.json", e);
		}
	}

	private static boolean teve(Minecraft mc, Desenho d) {
		return Descobertas.de(mc.player).conhecimento(d.especie().id()) == Conhecimento.CAPTURADA;
	}

	private static void tique(Minecraft mc) {
		if (mc.isPaused())
			return;
		final VelhoEntity velho = mc.player == null || !(mc.player.getVehicle() instanceof AssentoEntity a) ? null
				: mc.level.getEntitiesOfClass(VelhoEntity.class, a.getBoundingBox().inflate(4), v -> v.outraPedra().distanceTo(a.position()) < NA_PEDRA).stream().findFirst().orElse(null);
		if (velho == null) {
			if (idade > 0)
				apagar();
			return;
		}
		idade++;
		frente = velho.frente();
		final Vec3 olhar = mc.player.getViewVector(1);
		int perto = -1;
		double melhor = Math.cos(Math.toRadians(MIRA));
		final List<Desenho> l = desenhos();
		for (int i = 0; i < l.size(); i++) {
			final double quanto = l.get(i).meio(frente).dot(olhar);
			if (quanto > melhor && idade > i * UMA_A_UMA + ACENDE) {
				melhor = quanto;
				perto = i;
			}
		}
		if (perto != escolhida && perto >= 0 && teve(mc, l.get(perto)))
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f + 1.25f * perto / l.size(), 0.5f));
		escolhida = perto;
		for (int i = 0; i < l.size(); i++) {
			ANTES[i] = CLARO[i];
			CLARO[i] = Mth.clamp(CLARO[i] + (i == perto ? 1 : -1), 0, CLAREIA);
		}
	}

	// ---------------------------------------------------------------- no céu

	private static void desenhar(WorldRenderContext ctx) {
		final Minecraft mc = Minecraft.getInstance();
		if (idade == 0 || mc.player == null)
			return;
		final float t = idade + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), parcial = t - idade;
		final double longe = Math.min(LONGE, mc.options.getEffectiveRenderDistance() * 16 * SEM_NEVOA);
		final List<Desenho> l = desenhos();
		for (int i = 0; i < l.size(); i++) {
			final float claro = Mth.lerp(parcial, ANTES[i], CLARO[i]) / CLAREIA;
			final Desenho d = l.get(i);
			if (claro > 0 && teve(mc, d))
				ctx.commandQueue().submitCustomGeometry(ctx.matrices(), RenderTypes.text(GaletocraftMod.id("textures/ceu/" + d.especie().id() + ".png")), (pose, v) -> figura(pose, v, d, longe * 1.02, claro));
		}
		final boolean[] tem = new boolean[l.size()];
		for (int i = 0; i < tem.length; i++)
			tem[i] = teve(mc, l.get(i));
		ctx.commandQueue().order(1).submitCustomGeometry(ctx.matrices(), RenderTypes.text(ESTRELA), (pose, v) -> {
			for (int i = 0; i < l.size(); i++) {
				final float acende = Mth.clamp((t - i * UMA_A_UMA) / ACENDE, 0, 1);
				if (acende > 0)
					estrelas(pose, v, l.get(i), longe, tem[i], acende, Mth.lerp(parcial, ANTES[i], CLARO[i]) / CLAREIA, t + i * 37);
			}
		});
	}

	/** O corpo do galeto, feito de luz, por trás das estrelas. */
	private static void figura(PoseStack.Pose pose, VertexConsumer v, Desenho d, double longe, float claro) {
		final int cor = cor(d.cor(), 0.62f * claro);
		canto(pose, v, d.ponto(frente, -1, 1).scale(longe), 0, 0, cor);
		canto(pose, v, d.ponto(frente, -1, -1).scale(longe), 0, 1, cor);
		canto(pose, v, d.ponto(frente, 1, -1).scale(longe), 1, 1, cor);
		canto(pose, v, d.ponto(frente, 1, 1).scale(longe), 1, 0, cor);
	}

	private static void estrelas(PoseStack.Pose pose, VertexConsumer v, Desenho d, double longe, boolean tem, float acende, float claro, float t) {
		if (!tem) {
			ponto(pose, v, d, longe, d.olho()[0], d.olho()[1], 0.05f, cor(0xCFC6E6, acende * (0.45f + 0.35f * claro + 0.1f * Mth.sin(t * 0.06f))));
			return;
		}
		final float[][] e = d.estrelas();
		final int fio = cor(d.cor(), acende * (0.16f + 0.6f * claro));
		for (int i = 0; i < e.length; i++) {
			final float[] a = e[i], b = e[(i + 1) % e.length];
			fio(pose, v, d, longe, a, b, 0.016f + 0.01f * claro, fio);
		}
		for (int i = 0; i < e.length; i++) {
			final float pisca = 0.82f + 0.18f * Mth.sin(t * 0.11f + i * 2.4f), maior = i % 4 == 0 ? 1.35f : 1;
			ponto(pose, v, d, longe, e[i][0], e[i][1], 0.1f * maior * (1 + 0.25f * claro), cor(d.cor(), acende * pisca * 0.75f));
			ponto(pose, v, d, longe, e[i][0], e[i][1], 0.05f * maior, cor(0xFFFFFF, acende * pisca));
		}
		ponto(pose, v, d, longe, d.olho()[0], d.olho()[1], 0.09f, cor(0xFFE9A8, acende));
	}

	private static void ponto(PoseStack.Pose pose, VertexConsumer v, Desenho d, double longe, float x, float y, float meia, int cor) {
		canto(pose, v, d.ponto(frente, x - meia, y + meia).scale(longe), 0, 0, cor);
		canto(pose, v, d.ponto(frente, x - meia, y - meia).scale(longe), 0, 1, cor);
		canto(pose, v, d.ponto(frente, x + meia, y - meia).scale(longe), 1, 1, cor);
		canto(pose, v, d.ponto(frente, x + meia, y + meia).scale(longe), 1, 0, cor);
	}

	/** Um fio de luz: a fatia do meio da estrela, esticada de uma até a outra. */
	private static void fio(PoseStack.Pose pose, VertexConsumer v, Desenho d, double longe, float[] a, float[] b, float meia, int cor) {
		final float dx = b[0] - a[0], dy = b[1] - a[1], n = Math.max(1e-4f, Mth.sqrt(dx * dx + dy * dy)), lx = -dy / n * meia, ly = dx / n * meia;
		canto(pose, v, d.ponto(frente, a[0] + lx, a[1] + ly).scale(longe), 0.5f, 0, cor);
		canto(pose, v, d.ponto(frente, a[0] - lx, a[1] - ly).scale(longe), 0.5f, 1, cor);
		canto(pose, v, d.ponto(frente, b[0] - lx, b[1] - ly).scale(longe), 0.5f, 1, cor);
		canto(pose, v, d.ponto(frente, b[0] + lx, b[1] + ly).scale(longe), 0.5f, 0, cor);
	}

	private static void canto(PoseStack.Pose pose, VertexConsumer v, Vec3 p, float u, float w, int cor) {
		v.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(cor).setUv(u, w).setLight(LightTexture.FULL_BRIGHT);
	}

	private static int cor(int rgb, float forca) {
		return Math.round(255 * Mth.clamp(forca, 0, 1)) << 24 | rgb & 0xFFFFFF;
	}

	// ---------------------------------------------------------------- a história

	/** O nome e as duas linhas da que está na mira; da que falta, só o que ele diz dela. */
	private static void contar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (idade == 0 || escolhida < 0 || mc.player == null || mc.options.hideGui || mc.screen != null)
			return;
		final Desenho d = desenhos().get(escolhida);
		final boolean tem = teve(mc, d);
		final float claro = Mth.clamp(CLARO[escolhida] / (float) CLAREIA, 0.05f, 1);
		final Font font = mc.font;
		final String nome = tem ? d.especie().nome() : Textos.s("velho.ceu.falta"), id = d.especie().id();
		final String[] linhas = { Textos.s(tem ? "velho.ceu." + id + ".1" : "velho.ceu.falta.1"), Textos.s(tem ? "velho.ceu." + id + ".2" : "velho.ceu.falta.2") };
		final int largo = Math.max(font.width(nome) * 3 / 2, Math.max(font.width(linhas[0]), font.width(linhas[1]))) + 24, x = (g.guiWidth() - largo) / 2, y = g.guiHeight() - 104, a = Math.round(255 * claro) << 24;
		g.fillGradient(x, y, x + largo, y + 44, Math.round(150 * claro) << 24 | 0x0E0A1C, Math.round(190 * claro) << 24 | 0x0E0A1C);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f - font.width(nome) * 0.75f, y + 5);
		g.pose().scale(1.5f, 1.5f);
		g.drawString(font, nome, 0, 0, a | (tem ? clara(d.cor()) : 0xCFC6E6), true);
		g.pose().popMatrix();
		for (int i = 0; i < 2; i++)
			g.drawString(font, linhas[i], (g.guiWidth() - font.width(linhas[i])) / 2, y + 21 + 11 * i, a | 0xF6ECD8, true);
	}

	/** A cor do elemento, mais para o branco: em cima do escuro ela tem de se ler. */
	private static int clara(int rgb) {
		return Mth.lerpInt(0.35f, rgb >> 16 & 255, 255) << 16 | Mth.lerpInt(0.35f, rgb >> 8 & 255, 255) << 8 | Mth.lerpInt(0.35f, rgb & 255, 255);
	}
}
