package br.galetocraft.client.tela;

import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.lacos.Mato;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PedeFilhote;
import br.galetocraft.vila.Quadro;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O papel que pede um filhote de ninho: a espécie, o que ele precisa ter, quanto a vila paga e quem da pessoa serve. Escolhido um, a
 * tela pergunta de novo, com o nome dele, e só então o botão de segurar o manda morar na vila.
 */
public class TelaFilhote extends TelaBase {
	private static final int LARGURA = 316, ALTURA = 178, FOTO_L = 96, BOTAO_A = 20, CARA = 26, POR_FILA = 6;
	private static final int VERDE = 0xFFB8F0A0, LARANJA = 0xFFF0A07A;
	private static final Identifier GRAO = GaletocraftMod.id("loja/grao");

	private final Screen pai;
	private final Quadro.Mostra mostra;
	private final PedeFilhote pede;
	private final Segurar segurar = new Segurar(40);
	/** Quem ela pensa em mandar (null = ainda escolhe). */
	private @Nullable UUID escolhido;
	/** De onde ela a abriu: do quadro ou de uma coisa do outro lado do largo. */
	private @Nullable Vec3 daqui;

	public TelaFilhote(Screen pai, Quadro.Mostra mostra, PedeFilhote pede) {
		super(Textos.t("pedido.filhote"));
		this.pai = pai;
		this.mostra = mostra;
		this.pede = pede;
	}

	@Override
	boolean dentro() {
		return escolhido != null;
	}

	@Override
	public void onClose() {
		if (escolhido != null)
			escolhido = null;
		else if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador equipe() {
		return EquipeTreinador.de(minecraft.player);
	}

	/** Os filhotes de ninho que servem, no Bando e no Plantel. */
	private List<Guardado> servem() {
		return equipe().todos().stream().filter(pede::serve).toList();
	}

	@Override
	public void tick() {
		if (daqui == null && minecraft.player != null)
			daqui = minecraft.player.position();
		if (minecraft.player == null || !minecraft.player.isAlive() || !minecraft.player.position().closerThan(daqui, TelaQuadro.LONGE)) {
			escolhido = null;
			minecraft.setScreen(null);
			return;
		}
		final Guardado g = escolhido == null ? null : equipe().achar(escolhido);
		if (escolhido != null && g == null)
			escolhido = null;
		if (segurar.tick() && g != null && PedeFilhote.trava(equipe(), g) == Mato.Trava.NENHUMA) {
			ClientPlayNetworking.send(new PedeFilhote.Entregar(mostra.quadro(), pede.especie(), pede.atributo(), g.id()));
			minecraft.setScreen(null);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, x + 12, y + 16, FOTO_L, ALTURA - 28, 0xFF2B5633);
		modelo(g, pede.especie(), x + 13, y + 17, x + 11 + FOTO_L, y + ALTURA - 13, mx, my);
		g.renderOutline(x + 11, y + 15, FOTO_L + 2, ALTURA - 26, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);
		final int tx = x + 12 + FOTO_L + 10, tw = x + LARGURA - 12 - tx;
		final Guardado quem = escolhido == null ? null : equipe().achar(escolhido);
		if (quem == null)
			pedido(g, tx, y + 17, tw, y + ALTURA - 14, mx, my);
		else
			despedida(g, quem, tx, y + 17, tw, y + ALTURA - 14, mx, my, tick);
		toque.contorno(g);
	}

	private int texto(GuiGraphics g, Component t, int x, int y, int l, int cor) {
		for (FormattedCharSequence s : font.split(t, l)) {
			g.drawString(font, s, x, y, cor, true);
			y += 10;
		}
		return y;
	}

	private static void grao(GuiGraphics g, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GRAO, x, y, 7, 8);
	}

	/** Primeiro, o que a vila quer e quem serve. */
	private void pedido(GuiGraphics g, int x, int y, int l, int fim, int mx, int my) {
		final Especie e = DadosGaletocraft.get().especie(pede.especie());
		final Atributo precisa = pede.precisa();
		y = texto(g, Textos.t("pedido.filhote.quer", pede.quem().nome(), e.nome()), x, y, l, Terreiro.TEXTO) + 3;
		if (precisa != null)
			y = texto(g, Textos.t("pedido.filhote.com", Textos.t("atributo." + precisa.chave), PedeFilhote.sangue()), x, y, l, Terreiro.DOURADO) + 3;
		grao(g, x, y);
		y = texto(g, Component.literal(pede.paga(2) + " · " + Textos.s("pedido.filhote.avos", pede.pagaMais())), x + 11, y, l - 11, Terreiro.DOURADO) + 3;
		g.drawString(font, Textos.s(pede.dias() == 1 ? "pedido.filhote.hoje" : "pedido.filhote.dias", pede.dias()), x, y, Terreiro.SUAVE, true);
		y += 15;
		final List<Guardado> l1 = servem();
		if (pede.feito())
			texto(g, Textos.t("pedido.filhote.feito"), x, y, l, VERDE);
		else if (l1.isEmpty())
			texto(g, Textos.t("pedido.filhote.nenhum", e.nome()), x, y, l, Terreiro.TEXTO);
		else {
			for (int i = 0; i < Math.min(2 * POR_FILA, l1.size()); i++) {
				final Guardado q = l1.get(i);
				final int cx = x + i % POR_FILA * (CARA + 4), cy = y + i / POR_FILA * (CARA + 4);
				final boolean sobre = toque.por("filhote_" + i, cx, cy, CARA, CARA, mx, my, () -> escolhido = q.id());
				g.fill(cx, cy, cx + CARA, cy + CARA, sobre ? 0x90704A1C : 0x66140A04);
				figura(g, q.especie(), cx + 2, cy + 2, CARA - 4, 0xFFFFFFFF);
				g.renderOutline(cx, cy, CARA, CARA, sobre ? Terreiro.DOURADO : COR_BORDA_FRACA);
				if (sobre)
					Terreiro.dica(g, font, List.of(Apelidos.nome(q).getVisualOrderText(), Textos.t("pedido.filhote.paga", pede.paga(q)).getVisualOrderText()), mx, my);
			}
		}
		botao(g, "volta", x, fim - BOTAO_A, l, BOTAO_A, Textos.s("pedido.filhote.volta"), true, mx, my, this::onClose);
	}

	/** Depois, a segunda pergunta: este mesmo, com o nome dele. */
	private void despedida(GuiGraphics g, Guardado quem, int x, int y, int l, int fim, int mx, int my, float tick) {
		final Mato.Trava trava = PedeFilhote.trava(equipe(), quem);
		y = texto(g, Apelidos.nome(quem), x, y, l, Terreiro.DOURADO) + 3;
		if (trava != Mato.Trava.NENHUMA)
			texto(g, Textos.t(trava == Mato.Trava.FAVORITO ? "mato.favorito" : "mato.ultimo"), x, y, l, LARANJA);
		else {
			y = texto(g, Textos.t("pedido.filhote.vai." + Apelidos.sexo(quem.individuo()), mostra.vila()), x, y, l, Terreiro.TEXTO) + 5;
			grao(g, x, y);
			g.drawString(font, "+" + pede.paga(quem), x + 11, y, VERDE, true);
		}
		if (trava == Mato.Trava.NENHUMA)
			segurar.desenhar(g, font, toque, "mandar", x, fim - 2 * BOTAO_A - 3, l, BOTAO_A, Textos.s("pedido.filhote.segure"), mx, my, tick, true, 0xFF9E2A22);
		else
			segurar.esvaziar();
		botao(g, "fica", x, fim - BOTAO_A, l, BOTAO_A, Textos.s("mato.fica"), true, mx, my, this::onClose);
	}

	/** Para o teste automático: quem serve, e o meio do botão de segurar. */
	public int testeServem() {
		return servem().size();
	}

	public double[] testeSegurar() {
		return new double[] { segurar.meioX(), segurar.meioY() };
	}
}
