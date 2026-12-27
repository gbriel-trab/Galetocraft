package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.Historia;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Uma folha da história "A manhã em que o galo não cantou" ({@link Historia}): a gravura, na arte de um povo, e quatro versos; a do fim tem
 * oito, em duas vezes. Quando um Mestre a conta, os versos chegam um por um, e um toque os traz de uma vez. No Galetário ela já está toda
 * escrita, e dali se passa para as outras que a pessoa conhece.
 */
public final class TelaFolha extends TelaBase {
	private static final int GRAVURA_L = 234, GRAVURA_A = 150, MARGEM = 12, CIMA = 11, LARGURA = GRAVURA_L + 2 * MARGEM, ALTURA = 226;
	private static final int LEGENDA = CIMA + GRAVURA_A + 4, VERSOS = LEGENDA + 12, LINHA = 11, SETA_L = 20, SETA_A = 28;
	private static final float MIUDA = 0.75f;
	/** Quantos versos aparecem de cada vez, e quantos tem a folha do fim. */
	private static final int QUADRA = 4;
	/** Em milésimos de segundo: a gravura aparece, um verso vem depois do outro, e cada um leva um tempo para firmar. */
	private static final int NASCE = 700, UM_VERSO = 1100, FIRMA = 600;
	/** Em ticks sem tela aberta: quanto uma folha espera a pessoa parar. Depois disso, ela que a leia no Galetário. */
	private static final int DESISTE = 600;

	private static @Nullable String esperando;
	private static int espera;

	private final List<String> folhas;
	private final boolean contando;
	private final @Nullable Screen volta;
	private int qual, quadra;
	private long desde = System.currentTimeMillis();
	private boolean avisou;

	private TelaFolha(List<String> folhas, int qual, boolean contando, @Nullable Screen volta) {
		super(Textos.t("historia.titulo"));
		this.folhas = folhas;
		this.qual = qual;
		this.contando = contando;
		this.volta = volta;
	}

	/** O Mestre conta esta folha agora. */
	static TelaFolha contada(String folha) {
		return new TelaFolha(List.of(folha), 0, true, null);
	}

	/** Ela a lê de novo, e pode passar para as outras que conhece; ao fechar, volta para a tela de onde veio. */
	static TelaFolha reler(String folha, @Nullable Screen volta) {
		final var jogador = Minecraft.getInstance().player;
		final List<String> tem = Historia.FOLHAS.stream().filter(f -> f.equals(folha) || jogador != null && Historia.sabe(jogador, f)).toList();
		return new TelaFolha(tem, tem.indexOf(folha), false, volta);
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Historia.Contar.TIPO, (c, ctx) -> {
			esperando = c.folha();
			espera = 0;
		});
		ClientTickEvents.END_CLIENT_TICK.register(TelaFolha::mostrar);
	}

	private static void mostrar(Minecraft mc) {
		if (esperando == null)
			return;
		if (mc.level == null || mc.screen == null && ++espera > DESISTE && !Historia.FIM.equals(esperando))
			esperando = null;
		else if (Sossego.agora()) {
			final String folha = esperando;
			esperando = null;
			mc.setScreen(contada(folha));
		}
	}

	private String folha() {
		return folhas.get(qual);
	}

	private int quadras() {
		return Historia.FIM.equals(folha()) ? 2 : 1;
	}

	@Override
	public void added() {
		super.added();
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
	}

	/** Quanto disto já apareceu, de 0 a 1, tantos milésimos depois de a folha se abrir. */
	private float quanto(long depois, int leva) {
		return contando ? Mth.clamp((System.currentTimeMillis() - desde - depois) / (float) leva, 0, 1) : 1;
	}

	private float verso(int i) {
		return quanto(NASCE + (long) i * UM_VERSO, FIRMA);
	}

	/** Um toque: os versos que faltam, depois a outra quadra, depois ela se fecha. */
	private void tocar() {
		if (verso(QUADRA - 1) < 1)
			desde = 0;
		else if (quadra + 1 < quadras()) {
			quadra++;
			desde = System.currentTimeMillis() - NASCE; // a gravura já está ali
		} else
			onClose();
	}

	private void virar(int passo) {
		qual += passo;
		quadra = 0;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(volta);
	}

	@Override
	public void removed() {
		super.removed();
		if (contando && !avisou && ClientPlayNetworking.canSend(Historia.Ouviu.TIPO)) {
			avisou = true;
			ClientPlayNetworking.send(new Historia.Ouviu(folha()));
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4;
		g.fill(x + 3, y + 4, x + LARGURA + 3, y + ALTURA + 4, 0x80000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("livro_pagina"), x, y, LARGURA, ALTURA);
		toque.por("folha", x, y, LARGURA, ALTURA, mx, my, this::tocar);
		toque.folha();
		gravura(g, x + MARGEM, y + CIMA);
		miudo(g, Textos.s("historia." + folha() + ".arte"), x + MARGEM, y + LEGENDA, LivroAntigo.SEPIA);
		if (verso(QUADRA - 1) >= 1) {
			final String toque = Textos.s(quadra + 1 < quadras() ? "historia.toque.continua" : "historia.toque.fecha");
			miudo(g, toque, x + LARGURA - MARGEM - font.width(toque) * MIUDA, y + LEGENDA, LivroAntigo.TINTA_VERMELHA);
		}
		for (int i = 0; i < QUADRA; i++) {
			final float a = verso(i);
			if (a > 0.05f)
				g.drawString(font, texto(quadra * QUADRA + i), x + (LARGURA - font.width(texto(quadra * QUADRA + i))) / 2, y + VERSOS + i * LINHA,
						(int) (a * 255) << 24 | LivroAntigo.TINTA & 0xFFFFFF, false);
		}
		if (qual > 0)
			seta(g, "antes", x - SETA_L - 6, y + CIMA + (GRAVURA_A - SETA_A) / 2, -1, mx, my);
		if (qual < folhas.size() - 1)
			seta(g, "depois", x + LARGURA + 6, y + CIMA + (GRAVURA_A - SETA_A) / 2, 1, mx, my);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, title.getString(), Terreiro.PANO_VERMELHO);
		toque.contorno(g);
	}

	private String texto(int i) {
		return Textos.s("historia." + folha() + "." + (i + 1));
	}

	/** O desenho sai do papel aos poucos, na primeira vez. */
	private void gravura(GuiGraphics g, int x, int y) {
		g.renderOutline(x - 2, y - 2, GRAVURA_L + 4, GRAVURA_A + 4, LivroAntigo.SEPIA_CLARA);
		g.renderOutline(x - 1, y - 1, GRAVURA_L + 2, GRAVURA_A + 2, LivroAntigo.SEPIA);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/gui/historia/" + folha() + ".png"), x, y, 0, 0, GRAVURA_L, GRAVURA_A, GRAVURA_L, GRAVURA_A);
		final int papel = (int) (255 * (1 - quanto(0, NASCE)));
		if (quadra == 0 && papel > 0)
			g.fill(x, y, x + GRAVURA_L, y + GRAVURA_A, papel << 24 | LivroAntigo.PERGAMINHO & 0xFFFFFF);
	}

	private void miudo(GuiGraphics g, String txt, float x, int y, int cor) {
		g.pose().pushMatrix();
		g.pose().translate(x, y).scale(MIUDA, MIUDA);
		g.drawString(font, txt, 0, 0, cor, false);
		g.pose().popMatrix();
	}

	/** A folha do lado, espiando por trás desta. */
	private void seta(GuiGraphics g, String nome, int x, int y, int lado, int mx, int my) {
		final boolean sobre = toque.por(nome, x, y, SETA_L, SETA_A, mx, my, () -> virar(lado));
		toque.folha();
		g.fill(x + 2, y + 2, x + SETA_L + 2, y + SETA_A + 2, 0x80000000);
		g.fill(x, y, x + SETA_L, y + SETA_A, sobre ? 0xFFFFF2CE : LivroAntigo.PERGAMINHO);
		g.renderOutline(x, y, SETA_L, SETA_A, LivroAntigo.SEPIA);
		g.pose().pushMatrix();
		g.pose().translate(x + SETA_L / 2f, y + SETA_A / 2f).rotate(lado < 0 ? Mth.PI : 0).scale(1.5f).translate(-3.5f, -3.5f); // de costas (escala negativa) ela não se vê
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("seta"), 0, 0, 7, 7, sobre ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA_SUAVE);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: a folha aberta, quantos versos já se leem e em que parte dela está ("mare 4 0"). */
	public String testeOnde() {
		int le = 0;
		for (int i = 0; i < QUADRA; i++)
			le += verso(i) >= 1 ? 1 : 0;
		return folha() + " " + le + " " + quadra;
	}

	/** Só para o teste automático: um Mestre conta esta folha, sem Mestre nenhum. */
	public static Screen testeContada(String folha) {
		return contada(folha);
	}

	/** Só para o teste automático: a folha como no Galetário. */
	public static Screen testeReler(String folha) {
		return reler(folha, null);
	}
}
