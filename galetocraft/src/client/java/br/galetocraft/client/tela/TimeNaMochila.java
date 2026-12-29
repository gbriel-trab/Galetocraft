package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.OrganizarBando;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mixin.JanelaAcesso;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.cura.Saude;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O time na mochila (tecla E): os mesmos cinco, ao lado da janela. Clicar num deles abre a ficha, com tudo o que é dele: nome, golpes,
 * atributos, item e passeio. O botão direito o põe na frente. Com o livro de receitas aberto sobra pouco lugar, e ficam só as caras.
 */
final class TimeNaMochila {
	/** Largura cheia, largura só com a cara, altura de uma vaga e altura da placa com o título. */
	private static final int CHEIA = 104, ESTREITA = 24, VAGA = 27, TITULO = 15;

	private TimeNaMochila() {}

	static void registrar() {
		ScreenEvents.AFTER_INIT.register((mc, tela, largura, altura) -> {
			if (mc.player == null || !(tela instanceof InventoryScreen || tela instanceof CreativeModeInventoryScreen))
				return;
			for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
				Screens.getButtons(tela).add(new Vaga((AbstractContainerScreen<?>) tela, i));
		});
	}

	/** O lugar da coluna ao lado desta janela, {x, y, largura}; largura 0 = não cabe. */
	private static int[] coluna(AbstractContainerScreen<?> tela) {
		final JanelaAcesso j = (JanelaAcesso) tela;
		int livre = j.galetocraft$esquerda();
		if (tela instanceof InventoryScreen && livre > (tela.width - j.galetocraft$largura()) / 2 + 20)
			livre = (tela.width - 147) / 2 - 86 - 30; // o livro de receitas abriu: ele e as orelhas dele tomaram o lugar
		else if (tela instanceof CreativeModeInventoryScreen)
			livre -= 26; // o botão da nossa aba
		final int w = livre >= CHEIA + 6 ? CHEIA : livre >= 78 ? livre - 6 : livre >= ESTREITA + 2 ? ESTREITA : livre >= 20 ? livre : 0;
		return new int[] { Math.max(0, livre - w - (w > ESTREITA ? 4 : 0)), Math.max(2, (tela.height - TITULO - VAGA * EquipeTreinador.VAGAS_EQUIPE) / 2), w };
	}

	private static final class Vaga extends AbstractWidget {
		private final AbstractContainerScreen<?> tela;
		private final int i;

		Vaga(AbstractContainerScreen<?> tela, int i) {
			super(0, 0, CHEIA, VAGA - 1, Component.empty());
			this.tela = tela;
			this.i = i;
			arrumar();
		}

		private @Nullable Guardado quem() {
			final LocalPlayer eu = Minecraft.getInstance().player;
			final List<Guardado> time = eu == null ? List.of() : EquipeTreinador.de(eu).equipe();
			return this.i < time.size() ? time.get(this.i) : null;
		}

		private void arrumar() {
			final int[] c = coluna(this.tela);
			setX(c[0]);
			setY(c[1] + TITULO + this.i * VAGA);
			setWidth(c[2]);
			this.active = this.visible = c[2] > 0 && Opcoes.time() && Minecraft.getInstance().player != null && !EquipeTreinador.de(Minecraft.getInstance().player).equipe().isEmpty();
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
			arrumar(); // a janela anda quando o livro de receitas abre
			if (!this.visible)
				return;
			final Minecraft mc = Minecraft.getInstance();
			final int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			if (this.i == 0) {
				Terreiro.tabua(g, x - 4, y - TITULO, w + 8, TITULO + VAGA * EquipeTreinador.VAGAS_EQUIPE + 4, false);
				if (w > ESTREITA)
					g.drawCenteredString(mc.font, Textos.t("time.titulo"), x + w / 2, y - 10, Terreiro.DOURADO);
			}
			final Guardado quem = quem();
			if (quem == null) {
				g.fill(x, y, x + w, y + h, 0x5024140A);
				g.renderOutline(x, y, w, h, 0x407A4E2C);
				return;
			}
			final Guardado fora = Ajuda.fora(mc.player);
			TimeNaTela.vaga(g, mc.font, mc.player, quem, x, y, w, h, this.i == 0, fora != null && fora.id().equals(quem.id()));
			if (!isHovered() && !isFocused())
				return;
			g.renderOutline(x, y, w, h, Terreiro.DOURADO);
			if (!isHovered())
				return;
			final List<FormattedCharSequence> dica = new ArrayList<>(Galinheiro.dicaComPena(mc.font, quem));
			final int vigor = Saude.agora(mc.player, quem.id());
			dica.addAll(Galinheiro.frase(mc.font, TimeNaTela.corDoVigor(vigor) & 0xFFFFFF, Saude.dorme(mc.player, quem.id()) ? Textos.t("cura.dorme") : Textos.t("cura.vigor", vigor)));
			dica.addAll(Galinheiro.frase(mc.font, Galinheiro.DICA_SUAVE, Textos.t(this.i == 0 ? "time.dica.primeiro" : "time.dica")));
			g.setTooltipForNextFrame(mc.font, dica, mx, my);
		}

		@Override
		protected boolean isValidClickButton(MouseButtonInfo botao) {
			return botao.button() == 0 || botao.button() == 1;
		}

		@Override
		public void onClick(MouseButtonEvent clique, boolean duplo) {
			final Guardado quem = quem();
			if (quem == null)
				return;
			if (clique.button() == 0)
				Minecraft.getInstance().setScreen(new TelaGaleto(this.tela, quem));
			else if (this.i > 0)
				ClientPlayNetworking.send(new OrganizarBando.Pedido("frente", quem.id(), quem.id()));
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput saida) {
			final Guardado quem = quem();
			if (quem != null)
				saida.add(net.minecraft.client.gui.narration.NarratedElementType.TITLE, Component.literal(Apelidos.chamado(quem) + " " + quem.individuo().nivel()));
		}
	}
}
