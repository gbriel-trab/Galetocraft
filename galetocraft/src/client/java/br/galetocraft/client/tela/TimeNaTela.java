package br.galetocraft.client.tela;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.lacos.TrocaNoAr;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.mestre.NoiteNoTerreiro;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Vantagem;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;

/**
 * O time na tela do jogo: os cinco lugares do Bando, em pé, embaixo do mapinha. O escolhido, com quem todas as teclas falam, é o grande de
 * beirada dourada, com o nome, o nível, o Vigor e quanto falta para subir; os outros mostram a cara, o nível e o Vigor. Quem está solto tem
 * a beirada verde, e quem não aguenta mais lutar fica apagado, dormindo. Numa troca ({@link Escolhendo}) todos abrem por um instante, com
 * os nomes e as teclas; e com um indomado na mira cada um diz, com uma setinha, se leva vantagem.
 */
public final class TimeNaTela {
	/** Um lugar pequeno, um pequeno com o nome aberto, o do escolhido e até onde ele alarga por um nome comprido; e as alturas numa janela baixa e numa alta. */
	private static final int PEQUENO = 42, ABERTO = 84, GRANDE = 98, LARGO = 128, JANELA_ALTA = 300;
	private static final int[] BAIXA = { 15, 25 }, ALTA = { 18, 33 };
	private static final int VERDE = 0xFF6FC24A, RUIM = 0xFFE0503A;

	/** Onde o time está, {x, y, largura, altura}; null = fora da tela. */
	private static int @Nullable [] lugar;
	/** Quanto cada lugar já cresceu (1 = é o escolhido) e quanto os nomes já abriram, de 0 a 1. */
	private static final float[] CRESCEU = new float[EquipeTreinador.VAGAS_EQUIPE];
	private static float abriu;

	private TimeNaTela() {}

	public static void registrar() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, GaletocraftMod.id("time"), TimeNaTela::desenhar);
		TimeNaMochila.registrar();
	}

	/** Some com F1, F3, telas, na Rinha, com a máquina de fotos, enquanto os cartões da troca estão no ar e na roda da fogueira: ele cobriria o da esquerda. */
	private static boolean aparece(Minecraft mc) {
		return Opcoes.time() && mc.player != null && mc.screen == null && !mc.options.hideGui && !mc.player.isSpectator() && !mc.debugEntries.isOverlayVisible() && !Bandinha.naRinha() && !Visor.aberto()
				&& !TrocaNoAr.noAr() && !NoiteNoTerreiro.naRoda();
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		lugar = null;
		if (!aparece(mc))
			return;
		final LocalPlayer eu = mc.player;
		final List<Guardado> time = EquipeTreinador.de(eu).equipe();
		if (time.isEmpty())
			return;
		final int[] alturas = g.guiHeight() >= JANELA_ALTA ? ALTA : BAIXA;
		final int alto = (alturas[0] + 1) * (EquipeTreinador.VAGAS_EQUIPE - 1) + alturas[1] + 1;
		final int[] onde = Mapinha.embaixo(eu, alto);
		final Guardado ele = Escolhendo.de(eu);
		final float passo = Math.min(1, tempo.getRealtimeDeltaTicks() * 0.45f);
		abriu += ((Escolhendo.mostrando() > 0 ? 1 : 0) - abriu) * passo;
		final Especie alvo = NivelNaMira.alvo() == null ? null : DadosGaletocraft.get().especie(NivelNaMira.alvo().especie());
		float y = onde[1];
		final int daSeta = alvo == null ? 0 : 8, aberto = aberto(mc.font, time, alturas[0] + daSeta), grande = grande(mc.font, ele, alturas[1], daSeta);
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final Guardado quem = i < time.size() ? time.get(i) : null;
			CRESCEU[i] += ((quem == ele ? 1 : 0) - CRESCEU[i]) * passo;
			final int de = Math.round(y);
			y += Mth.lerp(CRESCEU[i], alturas[0], alturas[1]) + 1;
			final int h = Math.round(y) - de - 1, w = Math.round(Mth.lerp(CRESCEU[i], Mth.lerp(abriu, PEQUENO, aberto), grande));
			if (quem == null) {
				vazia(g, onde[0], de, h);
				continue;
			}
			final boolean fora = Acoes.fora(eu, quem);
			if (CRESCEU[i] > 0.5)
				vaga(g, mc.font, eu, quem, onde[0], de, w, h, true, fora);
			else
				pequena(g, mc.font, eu, quem, onde[0], de, w, h, fora, daSeta);
			seta(g, onde[0] + w - 9, de + 2, Vantagem.contra(DadosGaletocraft.get().especie(quem.especie()), alvo));
			if (quem == ele && abriu > 0.6)
				teclas(g, mc.font, eu, quem, onde[0] + w + 4, de + (h - 15) / 2, time.size() > 1);
		}
		lugar = new int[] { onde[0], onde[1], grande, alto };
	}

	/** Todos abrem do mesmo tamanho: o que o nome mais comprido do time pede, além da cara e da setinha. */
	private static int aberto(Font font, List<Guardado> time, int resto) {
		int w = ABERTO;
		for (Guardado g : time)
			w = Math.max(w, resto + 11 + font.width(Apelidos.chamado(g)) + font.width(String.valueOf(g.individuo().nivel())));
		return Math.min(w, LARGO);
	}

	private static int grande(Font font, @Nullable Guardado ele, int h, int daSeta) {
		return ele == null ? GRANDE : Mth.clamp(cara(h) + 9 + daSeta + font.width(Apelidos.chamado(ele)), GRANDE, LARGO);
	}

	private static int cara(int h) {
		return h >= 32 ? 28 : h >= 24 ? 22 : h >= 22 ? 20 : 16;
	}

	/** Um dos outros: a cara, o nível e o Vigor e, com a barra aberta, o nome. */
	private static void pequena(GuiGraphics g, Font font, LocalPlayer eu, Guardado quem, int x, int y, int w, int h, boolean fora, int daSeta) {
		final int vigor = Saude.agora(eu, quem.id()), cara = h - 1;
		final boolean dorme = Saude.dorme(eu, quem.id());
		AjudaNaTela.placa(g, x, y, w, h);
		fita(g, x, y, h, fora ? VERDE : 0xFF7A4E2C);
		TelaBase.figura(g, quem.especie(), x + 3, y + (h - cara) / 2, cara, dorme ? 0xFF6A5A50 : -1);
		final int tx = x + cara + 5, ty = y + (h - 11) / 2 + 1;
		final String n = String.valueOf(quem.individuo().nivel());
		final boolean nome = w > PEQUENO + 20;
		if (nome) {
			g.drawString(font, curto(font, Apelidos.chamado(quem), x + w - 7 - daSeta - font.width(n) - tx), tx, ty, dorme ? Terreiro.SUAVE : Terreiro.TEXTO, true);
			g.drawString(font, n, x + w - 3 - daSeta - font.width(n), ty, Terreiro.SUAVE, true);
		} else
			g.drawString(font, n, tx, ty, dorme ? Terreiro.SUAVE : Terreiro.TEXTO, true);
		TelaBase.barra(g, tx, ty + 9, x + w - 3 - tx, 2, vigor / 100.0, corDoVigor(vigor));
		if (Evolucao.pronto(quem))
			EvolucaoNaTela.sinal(g, x + w - 6, y + (h - Acoes.DESENHO) / 2);
		if (dorme)
			zzz(g, font, eu, x + 3 + cara, y);
	}

	/** As teclas da troca ao lado do escolhido: as de andar na barra e a que o solta ou o guarda. */
	private static void teclas(GuiGraphics g, Font font, LocalPlayer eu, Guardado ele, int x, int y, boolean troca) {
		int tx = x;
		if (troca) {
			tx += tecla(g, font, Escolhendo.ANTES, tx, y) + 1;
			tx += tecla(g, font, Escolhendo.DEPOIS, tx, y) + 5;
		}
		tx += tecla(g, font, GaletocraftClient.TECLA_LANCAR, tx, y) + 2;
		Acoes.desenho(g, NivelNaMira.alvo() != null ? "rinha" : Acoes.fora(eu, ele) ? "guardar" : "soltar", tx, y - 1, -1);
	}

	/** Uma tecla de 14 de altura; as setas do teclado saem desenhadas, que o nome delas é comprido. Devolve a largura (0 = sem tecla). */
	static int tecla(GuiGraphics g, Font font, KeyMapping qual, int x, int y) {
		if (qual.isUnbound())
			return 0;
		final int para = qual.matches(new KeyEvent(InputConstants.KEY_UP, 0, 0)) ? -1 : qual.matches(new KeyEvent(InputConstants.KEY_DOWN, 0, 0)) ? 1 : 0;
		if (para == 0) {
			final String nome = qual.getTranslatedKeyMessage().getString();
			final int w = font.width(nome) + 5;
			AjudaNaTela.tecla(g, font, nome, x, y, w);
			return w;
		}
		AjudaNaTela.tecla(g, font, "", x, y, 13);
		for (int i = 0; i < 4; i++)
			g.fill(x + 6 - i, y + (para < 0 ? 3 + i : 8 - i), x + 7 + i, y + (para < 0 ? 4 + i : 9 - i), 0xFF3A2212);
		return 13;
	}

	/** A setinha da vantagem: verde para cima, vermelha para baixo, ou nada. */
	static void seta(GuiGraphics g, int x, int y, int contra) {
		if (contra == 0)
			return;
		for (int borda = 1; borda >= 0; borda--)
			for (int i = 0; i < 4; i++) {
				final int ly = contra > 0 ? y + i : y + 3 - i;
				g.fill(x + 3 - i - borda, ly - borda, x + 4 + i + borda, ly + 1 + borda, borda == 1 ? 0xFF24140A : contra > 0 ? 0xFF8BE05A : RUIM);
			}
	}

	/** Um galeto do time num cartãozinho de {@code w × h} (de 17 pontos de altura para cima). */
	static void vaga(GuiGraphics g, Font font, LocalPlayer eu, Guardado quem, int x, int y, int w, int h, boolean escolhido, boolean fora) {
		final int vigor = Saude.agora(eu, quem.id());
		final boolean dorme = Saude.dorme(eu, quem.id());
		AjudaNaTela.placa(g, x, y, w, h, escolhido);
		final boolean pronto = Evolucao.pronto(quem);
		if (pronto) // a beirada pulsa: ele quer evoluir
			g.renderOutline(x - 1, y - 1, w + 2, h + 2, 90 + (int) (80 * Mth.sin(System.currentTimeMillis() % 6283 / 300f)) << 24 | 0xFFE27A);
		fita(g, x, y, h, fora ? VERDE : escolhido ? Terreiro.DOURADO : 0xFF7A4E2C);
		final int cara = cara(h);
		TelaBase.figura(g, quem.especie(), x + 3, y + (h - cara) / 2, cara, dorme ? 0xFF6A5A50 : -1);
		if (w < cara + 30) // só a cara cabe: a barrinha vai embaixo dela
			TelaBase.barra(g, x + 3, y + h - 2, w - 4, 2, vigor / 100.0, corDoVigor(vigor));
		else {
			final int tx = x + 3 + cara + 3, tw = x + w - 3 - tx, ty = y + (h - 19) / 2;
			g.drawString(font, curto(font, Apelidos.chamado(quem), tw), tx, ty + 1, dorme ? Terreiro.SUAVE : escolhido ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			final String n = String.valueOf(quem.individuo().nivel());
			g.drawString(font, n, tx, ty + 11, Terreiro.TEXTO, true);
			final int bx = tx + 20, bw = x + w - 4 - bx;
			TelaBase.barra(g, bx, ty + 11, bw, 4, vigor / 100.0, corDoVigor(vigor));
			TelaBase.barra(g, bx, ty + 16, bw, 2, xp(quem), 0xFF6FB8FF);
		}
		if (pronto)
			EvolucaoNaTela.sinal(g, x - 4, y + h - Acoes.DESENHO + 3); // no canto de baixo da cara, sem tapar o nível
		if (dorme)
			zzz(g, font, eu, x + 3 + cara, y);
	}

	private static void zzz(GuiGraphics g, Font font, LocalPlayer eu, int direita, int y) {
		final String z = Textos.s("time.zzz");
		g.drawString(font, z, direita - font.width(z) + 1, y + (eu.tickCount / 12 % 2 == 0 ? 0 : 1), 0xFFBFD8FF, true);
	}

	/** Lugar sem ninguém: só a sombra, para se ver que ainda cabe gente. */
	private static void vazia(GuiGraphics g, int x, int y, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.peca("plaquinha"), x, y, 20, h, 0.4f);
	}

	/** A fitinha da esquerda, que diz quem está solto: clara em cima, escura embaixo. */
	private static void fita(GuiGraphics g, int x, int y, int h, int cor) {
		g.fillGradient(x, y + 1, x + 2, y + h - 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25), LivroAntigo.misturar(cor, 0xFF000000, 0.25));
	}

	static int corDoVigor(int vigor) {
		return vigor > 50 ? 0xFF5FCB4A : vigor > 25 ? 0xFFE8B030 : 0xFFE0503A;
	}

	/** Quanto do nível ele já andou, de 0 a 1. */
	static double xp(Guardado g) {
		final var d = DadosGaletocraft.get();
		final long ini = d.xpTotal(g.individuo().nivel()), fim = d.xpTotal(g.individuo().nivel() + 1);
		return fim <= ini ? 1 : (g.individuo().xp() - ini) / (double) (fim - ini);
	}

	/** O texto cortado na largura, sem reticências: num nome, a letra que falta não faz falta. */
	private static String curto(Font font, String t, int w) {
		return font.width(t) <= w ? t : font.plainSubstrByWidth(t, w);
	}

	/** Onde o time está agora, {x, y, largura, altura}; null = não está na tela. */
	public static int @Nullable [] testeLugar() {
		return lugar == null ? null : lugar.clone();
	}
}
