package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.foto.Fotos;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.Foto;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.network.chat.Component;

/** A foto que a máquina emprestada acabou de tirar: um papel que desliza no canto da tela, com a imagem e, embaixo dela, onde ela foi parar no álbum. */
public final class AvisoDaFoto implements Toast {
	private static final long DURA = 3500;
	private static final int LARG = 84, ALT = 63, BEIRA = 6, LINHA = 10;
	private static final int PAPEL = 0xFFF6EBD2, SOMBRA = 0xFFC9B48A;

	private final Foto foto;
	private final List<Component> linhas = new ArrayList<>();
	private Visibility visivel = Visibility.SHOW;

	private AvisoDaFoto(Estudio.Revelou r) {
		foto = r.foto();
		linhas.add(Textos.t(r.cena() ? "foto.aviso.cena" : r.retrato() ? "foto.aviso.retrato" : "foto.aviso.rolo"));
		linhas.add(r.cena() ? Textos.t("foto.cena." + foto.cena().orElseThrow().id()) : Component.literal(foto.quem()));
		r.ganhou().ifPresent(m -> linhas.add(Textos.t("foto.aviso.moldura", Textos.t("album.moldura." + m.id()))));
	}

	static void mostrar(Estudio.Revelou r) {
		Minecraft.getInstance().getToastManager().addToast(new AvisoDaFoto(r));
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
		return Math.max(LARG, linhas.stream().mapToInt(l -> Minecraft.getInstance().font.width(l)).max().orElse(0)) + 2 * BEIRA;
	}

	@Override
	public int height() {
		return BEIRA + ALT + 5 + linhas.size() * LINHA + 3;
	}

	@Override
	public void render(GuiGraphics g, Font font, long tempo) {
		final int w = width(), h = height();
		g.fill(0, 0, w, h, SOMBRA);
		g.fill(1, 1, w - 1, h - 2, PAPEL);
		Fotos.foto(g, foto, (w - LARG) / 2, BEIRA, LARG, ALT);
		g.renderOutline((w - LARG) / 2 - 1, BEIRA - 1, LARG + 2, ALT + 2, 0xFF8A6A44);
		for (int i = 0; i < linhas.size(); i++)
			g.drawString(font, linhas.get(i), (w - font.width(linhas.get(i))) / 2, BEIRA + ALT + 5 + i * LINHA, i == 1 ? LivroAntigo.TINTA : LivroAntigo.TINTA_VERMELHA, false);
	}
}
