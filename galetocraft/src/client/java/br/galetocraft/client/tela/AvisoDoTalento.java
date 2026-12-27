package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Companheiro.Aviso;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** O galeto trabalhou tanto que subiu um nível no ofício: uma folha no canto da tela, com a cara dele, o desenho e as bolinhas. */
final class AvisoDoTalento implements Toast {
	private static final long DURA = 6000;
	private static final int FIGURA = 28, MARGEM = 6, ALTURA = 42;
	/** O que chegou e ainda não foi mostrado: na Rinha a tela dela é que manda, e o aviso espera. */
	private static final List<AvisoDoTalento> CHEGARAM = new ArrayList<>();

	private final Aviso aviso;
	private final Component titulo;
	private Visibility visivel = Visibility.SHOW;

	private AvisoDoTalento(Aviso aviso, Component nome) {
		this.aviso = aviso;
		this.titulo = Textos.t("oficio.subiu", nome);
	}

	static void chegou(Player eu, Aviso a) {
		final Guardado fora = Ajuda.fora(eu);
		CHEGARAM.add(new AvisoDoTalento(a, fora != null && fora.especie().equals(a.retrato()) ? Apelidos.nome(fora) : Component.literal(DadosGaletocraft.get().especie(a.retrato()).nome())));
	}

	static void mostrar(Minecraft mc) {
		if (CHEGARAM.isEmpty() || mc.player == null || mc.screen instanceof TelaRinha)
			return;
		CHEGARAM.forEach(mc.getToastManager()::addToast);
		CHEGARAM.clear();
	}

	static void esquecer() {
		CHEGARAM.clear();
	}

	@Override
	public Visibility getWantedVisibility() {
		return visivel;
	}

	@Override
	public void update(ToastManager avisos, long tempo) {
		visivel = tempo >= DURA * avisos.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
	}

	@Override
	public int width() {
		final Font font = Minecraft.getInstance().font;
		return MARGEM * 3 + FIGURA + Math.max(font.width(titulo), Oficios.LARGURA + 5 + font.width(aviso.talento().nome()));
	}

	@Override
	public int height() {
		return ALTURA;
	}

	@Override
	public void render(GuiGraphics g, Font font, long tempo) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), 0, 0, width(), ALTURA);
		TelaBase.figura(g, aviso.retrato(), MARGEM, (ALTURA - FIGURA) / 2, FIGURA, -1);
		final int x = MARGEM * 2 + FIGURA;
		g.drawString(font, titulo, x, 7, LivroAntigo.TINTA_VERMELHA, false);
		Oficios.um(g, aviso.talento(), aviso.nivel(), true, x, 19);
		g.drawString(font, aviso.talento().nome(), x + Oficios.LARGURA + 5, 24, LivroAntigo.TINTA, false);
	}
}
