package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.mapa.Figuras;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.companheiro.Companheiro.Andamento;
import br.galetocraft.trabalho.companheiro.Companheiro.Assunto;
import br.galetocraft.trabalho.companheiro.Companheiro.Aviso;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O companheiro na tela, enquanto se joga: ao lado da mira, o que a tecla faz ali e quem faria; ao lado da barra de itens, quem está
 * fora, no que trabalha e quanto falta; e, por uns segundos, o aviso de um trabalho que ninguém do Bando sabe.
 */
public final class AjudaNaTela {
	/** As plaquinhas, em pontos: a altura, o desenho do trabalho e a cara; e a folga entre a mira e a dica. */
	private static final int ALTURA = 22, DESENHO = Oficios.DESENHO, CARA = 18, DA_MIRA = 11;
	/** A plaquinha de quem está fora: só ele, ou ele e o trabalho; e a barra de itens com a segunda mão, do meio até a ponta. */
	private static final int SO_ELE = ALTURA, COM_TRABALHO = ALTURA + DESENHO + 5, BARRA_DE_ITENS = 124;
	/** O aviso: quantos tiques fica, até onde vai o texto, a figura de quem sabe e a que altura do pé da tela ele acaba (em cima das frases do Minecraft). */
	private static final int FICA = 80, TEXTO = 170, FIGURA = 26, DO_PE = 74;

	private static @Nullable Aviso aviso;
	private static int resta;

	private AjudaNaTela() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Aviso.TIPO, (a, ctx) -> {
			if (a.assunto() == Assunto.APRENDEU)
				AvisoDoTalento.chegou(ctx.player(), a);
			else {
				aviso = a;
				resta = FICA;
				ctx.client().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.7f, 0.5f));
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			resta = Math.max(0, resta - 1);
			AvisoDoTalento.mostrar(mc);
		});
		AoSair.registrar(() -> {
			resta = 0;
			AvisoDoTalento.esquecer();
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, GaletocraftMod.id("dica_da_mira"), AjudaNaTela::dica);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, GaletocraftMod.id("companheiro"), AjudaNaTela::quemEstaFora);
		HudElementRegistry.addLast(GaletocraftMod.id("aviso_do_companheiro"), AjudaNaTela::aviso);
	}

	/** Com F1, com uma tela aberta, de espectador ou na Rinha, nada disto aparece. */
	private static boolean aparece(Minecraft mc) {
		return mc.player != null && !mc.options.hideGui && mc.screen == null && !mc.player.isSpectator() && !Bandinha.naRinha() && !Visor.aberto();
	}

	/** Um pedaço de madeira escura, que deixa ver o mundo por trás. */
	static void placa(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, 0xC024140A);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x905B3820);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xA07A4E2C);
	}

	/** O medalhão do mapa: a cara dele, nítida em qualquer tamanho de interface. */
	private static void cara(GuiGraphics g, String especie, int cx, int cy, int cor) {
		final int escala = Minecraft.getInstance().getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(1f / escala);
		final Figuras f = new Figuras(g, CARA * escala);
		f.galeto(DadosGaletocraft.get().especie(especie).numero(), true, 0, 0, cor);
		f.desenhar(g);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- ao lado da mira

	private static void dica(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		final Ajuda.Servico s = aparece(mc) && !Encaixar.encaixando() && !Ajuda.TECLA.isUnbound() ? Ajuda.dica(mc.player) : null;
		if (s == null)
			return;
		final String nome = Ajuda.TECLA.getTranslatedKeyMessage().getString();
		final int tecla = mc.font.width(nome) + 5, w = tecla + DESENHO + CARA + 11, x = g.guiWidth() / 2 + DA_MIRA, y = (g.guiHeight() - ALTURA) / 2;
		placa(g, x, y, w, ALTURA);
		tecla(g, mc.font, nome, x + 3, y + 4, tecla);
		Oficios.desenho(g, s.talento(), x + tecla + 5, y + 3);
		cara(g, s.escolha().quem().especie(), x + w - 3 - CARA / 2, y + ALTURA / 2, -1);
	}

	/** Uma tecla, com o nome dela. */
	static void tecla(GuiGraphics g, Font font, String nome, int x, int y, int w) {
		g.fill(x, y, x + w, y + 14, 0xFF24140A);
		g.fill(x + 1, y + 1, x + w - 1, y + 11, 0xFFFFF0D8);
		g.fill(x + 1, y + 11, x + w - 1, y + 13, 0xFFC9A877);
		g.drawString(font, nome, x + 3, y + 2, 0xFF3A2212, false);
	}

	/** A mira sozinha, ou com a tecla e um trabalho ao lado: para escolher nas opções do terreiro. */
	static void amostra(GuiGraphics g, int cx, int cy, boolean comDica) {
		final Font font = Minecraft.getInstance().font;
		final String nome = Ajuda.TECLA.getTranslatedKeyMessage().getString();
		final int tecla = font.width(nome) + 5, x = comDica ? cx - (tecla + DESENHO + 6) / 2 : cx;
		g.fill(x - 4, cy, x + 5, cy + 1, 0xFFFFF0D8);
		g.fill(x, cy - 4, x + 1, cy + 5, 0xFFFFF0D8);
		if (!comDica)
			return;
		tecla(g, font, nome, x + 9, cy - 7, tecla);
		Oficios.desenho(g, Talento.LENHA, x + 10 + tecla, cy - 8);
	}

	// ---------------------------------------------------------------- ao lado da barra de itens

	private static void quemEstaFora(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		final Guardado fora = aparece(mc) ? Ajuda.fora(mc.player) : null;
		if (fora == null)
			return;
		final Andamento a = Ajuda.agora();
		final int x = Math.max(1, g.guiWidth() / 2 - BARRA_DE_ITENS - COM_TRABALHO), y = g.guiHeight() - ALTURA - 1;
		placa(g, x, y, a.talento().isPresent() ? COM_TRABALHO : SO_ELE, ALTURA);
		cara(g, fora.especie(), x + ALTURA / 2, y + ALTURA / 2, a.aVista() ? -1 : 0x70FFFFFF); // escondido, à espera de um chão: apagado
		if (a.talento().isEmpty())
			return;
		final int dx = x + ALTURA + 1;
		// sem conta do que falta (pesca, fornalha), o desenho balança: ele está trabalhando
		final boolean conta = a.total() > 0;
		Oficios.desenho(g, a.talento().get(), dx, y + (conta || mc.player.tickCount / 10 % 2 == 0 ? 1 : 2));
		if (conta)
			TelaBase.barra(g, dx, y + ALTURA - 4, DESENHO, 2, a.feitos() / (double) a.total(), Terreiro.DOURADO);
	}

	// ---------------------------------------------------------------- ninguém sabe

	private static void aviso(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (resta == 0 || aviso == null || !aparece(mc))
			return;
		final Aviso a = aviso;
		final Font font = mc.font;
		final List<FormattedCharSequence> linhas = new ArrayList<>(font.split(a.assunto() == Assunto.PEDE_NIVEL ? Textos.t("companheiro.pede_nivel", a.talento().nome(), a.nivel())
				: Textos.t("companheiro.ninguem." + a.talento().id()), TEXTO));
		final int daFrase = linhas.size();
		final boolean conhece = !a.retrato().isEmpty();
		if (conhece)
			linhas.addAll(font.split(Textos.t(a.guardado() ? "companheiro.sabe.plantel" : "companheiro.sabe", DadosGaletocraft.get().especie(a.retrato()).nome()), TEXTO));
		final int texto = linhas.stream().mapToInt(font::width).max().orElse(0);
		final int w = 8 + DESENHO + 6 + texto + (conhece ? 6 + FIGURA : 0) + 8, h = Math.max(conhece ? FIGURA + 8 : 28, linhas.size() * 10 + 12);
		final int x = (g.guiWidth() - w) / 2, y = g.guiHeight() - DO_PE - h;
		Terreiro.tabua(g, x, y, w, h, false);
		Oficios.desenho(g, a.talento(), x + 8, y + (h - DESENHO) / 2);
		for (int i = 0; i < linhas.size(); i++)
			g.drawString(font, linhas.get(i), x + 14 + DESENHO, y + (h - linhas.size() * 10) / 2 + 1 + i * 10, i < daFrase ? Terreiro.TEXTO : Terreiro.SUAVE, true);
		if (conhece)
			TelaBase.figura(g, a.retrato(), x + w - 8 - FIGURA, y + (h - FIGURA) / 2, FIGURA, -1);
	}

	/** O aviso que está na tela agora, ou null. Para as cenas de teste. */
	public static @Nullable Aviso mostrando() {
		return resta > 0 ? aviso : null;
	}
}
