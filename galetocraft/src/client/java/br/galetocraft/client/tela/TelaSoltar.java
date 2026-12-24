package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galista.Pistas;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.lacos.Mato;
import br.galetocraft.lacos.Mato.Trava;
import br.galetocraft.lacos.Numeros;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * De volta ao mato (ideia 13): o galeto, onde a espécie dele vive e o botão de segurar com o nome dele. Longe de casa, ou se
 * ele não pode ir, o botão some e a placa diz por quê. Soltou, a tela fecha para o jogador ver a despedida.
 */
public class TelaSoltar extends TelaBase {
	private static final int LARGURA = 292, ALTURA = 152, FOTO_L = 96, BOTAO_A = 20;
	private final Screen pai;
	private final Guardado galeto;
	private final Segurar segurar = new Segurar(40);
	private int[] fica;

	public TelaSoltar(Screen pai, Guardado galeto) {
		super(Textos.t("mato.titulo"));
		this.pai = pai;
		this.galeto = galeto;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private Trava trava() {
		final Guardado g = equipe().achar(galeto.id());
		return g == null || minecraft.level == null ? Trava.ULTIMO : Mato.trava(equipe(), g, minecraft.level.getBiome(minecraft.player.blockPosition()));
	}

	private Component porque(Trava t) {
		final String sexo = "." + Apelidos.sexo(galeto.individuo());
		final Component casa = Pistas.onde(galeto.especie());
		return switch (t) {
			case LENDA -> Textos.t("mato.lenda");
			case FAVORITO -> Textos.t("mato.favorito");
			case ULTIMO -> Textos.t("mato.ultimo");
			case LONGE -> Textos.t("mato.longe" + sexo, especie().nome(), casa);
			case NENHUMA -> Textos.t("mato.aqui" + sexo, casa);
		};
	}

	private Especie especie() {
		return DadosGaletocraft.get().especie(galeto.especie());
	}

	@Override
	public void tick() {
		if (segurar.tick() && trava() == Trava.NENHUMA) {
			ClientPlayNetworking.send(new Mato.Soltar(galeto.id()));
			minecraft.setScreen(null);
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2;
		final Trava trava = trava();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, x + 12, y + 16, FOTO_L, ALTURA - 28, 0xFF2B5633);
		modelo(g, galeto.especie(), x + 13, y + 17, x + 11 + FOTO_L, y + ALTURA - 13, mx, my);
		g.renderOutline(x + 11, y + 15, FOTO_L + 2, ALTURA - 26, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);

		final int tx = x + 12 + FOTO_L + 10, tw = x + LARGURA - 12 - tx;
		int ty = y + 17;
		final Component nome = Apelidos.nome(galeto);
		for (FormattedCharSequence l : font.split(nome, tw)) {
			g.drawString(font, l, tx, ty, Terreiro.DOURADO, true);
			ty += 10;
		}
		ty += 3;
		for (FormattedCharSequence l : font.split(porque(trava), tw)) {
			g.drawString(font, l, tx, ty, Terreiro.TEXTO, true);
			ty += 10;
		}
		if (trava == Trava.NENHUMA && galeto.memoria().inicial()) {
			ty += 2;
			for (FormattedCharSequence l : font.split(Textos.t("mato.inicial." + Apelidos.sexo(galeto.individuo())), tw)) {
				g.drawString(font, l, tx, ty, 0xFFF0A07A, true);
				ty += 10;
			}
		}
		if (trava == Trava.NENHUMA && galeto.leva() instanceof ItemDeRinha i) {
			Medalha.desenhar(g, i, x + 25, y + 29, 1, true);
			final List<FormattedCharSequence> volta = font.split(Textos.t("agrado.volta", i.nome(Textos.Lingua.daTela())), tw);
			for (int n = 0; n < volta.size() && ty + 12 + 10 * n < y + ALTURA - 14 - 2 * BOTAO_A - 18; n++)
				g.drawString(font, volta.get(n), tx, ty + 2 + 10 * n, 0xFFB8F0A0, true);
		}
		// a conta do reduto: um ninho cheio para cada um que já foi solto aqui, contando com este
		final int botaoY = y + ALTURA - 14 - (trava == Trava.NENHUMA ? 2 * BOTAO_A + 3 : BOTAO_A);
		final br.galetocraft.lacos.LugaresDoMato.Reduto casa = MeusRedutos.ondeEstou(galeto.especie());
		if (trava == Trava.NENHUMA && casa != null) {
			final int ry = botaoY - 15;
			g.drawString(font, MeusRedutos.conta(casa), tx + MeusRedutos.ninhos(g, casa, tx, ry) + 4, ry + 2, Terreiro.SUAVE, true);
			if (Galinheiro.sobre(mx, my, tx, ry - 1, tw, 13))
				Terreiro.dica(g, font, List.copyOf(Galinheiro.frase(font, 0xFFF4E0, MeusRedutos.explica(casa))), mx, my);
		} else if (trava == Trava.NENHUMA && Mato.formaReduto(especie())) {
			final int ja = Math.min(Numeros.SOLTOS, MeusRedutos.soltosAqui(galeto.especie())), ry = botaoY - 15;
			for (int i = 0; i < Numeros.SOLTOS; i++)
				g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("reduto"), tx + i * 16, ry, 13, 11,
						i < ja ? 0xFFFFFFFF : i == ja ? 0xFFD0D0D0 & (0x60FFFFFF | ((int) (127 + 127 * Math.sin(System.currentTimeMillis() / 250.0)) << 24)) : 0x48FFFFFF);
			g.drawString(font, ja + "/" + Numeros.SOLTOS, tx + Numeros.SOLTOS * 16 + 3, ry + 2, Terreiro.SUAVE, true);
			if (Galinheiro.sobre(mx, my, tx, ry - 1, tw, 13))
				Terreiro.dica(g, font, List.copyOf(Galinheiro.frase(font, 0xFFF4E0, Textos.t("mato.conta.dica"))), mx, my);
		}
		if (trava == Trava.NENHUMA)
			segurar.desenhar(g, font, tx, botaoY, tw, BOTAO_A, Textos.s("mato.segure", especie().nome()), mx, my, tick, true, 0xFF9E2A22);
		else
			segurar.esvaziar();
		final int fy = y + ALTURA - 14 - BOTAO_A;
		fica = new int[] { tx, fy, tw, BOTAO_A };
		Terreiro.botao(g, font, tx, fy, tw, BOTAO_A, Textos.s("mato.fica"), Galinheiro.sobre(mx, my, tx, fy, tw, BOTAO_A), true);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (trava() == Trava.NENHUMA && segurar.clicar(evento.x(), evento.y()))
			return true;
		if (fica != null && Galinheiro.sobre(evento.x(), evento.y(), fica[0], fica[1], fica[2], fica[3])) {
			onClose();
			return true;
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		segurar.soltar();
		return super.mouseReleased(evento);
	}

	/** Para o teste automático: o meio do botão de segurar. */
	public double[] testeSegurar() {
		return new double[] { segurar.meioX(), segurar.meioY() };
	}
}
