package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.mapa.Icones;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.jogador.Recados;
import br.galetocraft.jogador.Recados.Assunto;
import br.galetocraft.jogador.Recados.Recado;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * A orelha dos recados: os avisos grandes que passaram na tela, do mais novo para o mais velho, com o dia. O que fala de um
 * lugar abre o mapa nele.
 */
public class TelaRecados extends TelaDoLivro {
	/** Cada recado: duas linhas de texto e uma com o dia. */
	private static final int ALTURA = 30, POR_PAGINA = 6;
	private static final long DIA = 24000;

	/** Quantos, do alto da lista, são novos para quem abriu a página; e se o servidor já foi avisado de que ela foi lida. */
	private int novos;
	private boolean avisado;

	public TelaRecados() {
		super(Textos.t("recados.titulo"), Marcadores.Orelha.RECADOS);
		rolagem.passo(2);
	}

	@Override
	public void tick() {
		super.tick();
		final int chegaram = minecraft.player == null ? 0 : Recados.novos(minecraft.player);
		if (chegaram > 0 && !avisado) {
			novos += chegaram;
			ClientPlayNetworking.send(new Recados.Lidos());
		}
		avisado = chegaram > 0;
	}

	/** Para o teste automático: quantos aparecem como novos. */
	public int testeNovos() {
		return novos;
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final List<Recado> todos = Recados.de(eu);
		final int x = lv.pe() + 8, w = lv.meio() - lv.pe() - 16, y = lv.py() + 9, direita = lv.meio() + 9;
		if (todos.isEmpty()) {
			int ly = y;
			g.drawString(font, title, x, ly, LivroAntigo.TINTA_VERMELHA, false);
			for (FormattedCharSequence l : font.split(Textos.t("recados.vazio"), w))
				g.drawString(font, l, x, ly += 11, LivroAntigo.TINTA_SUAVE, false);
			g.pose().pushMatrix(); // na outra página, a carta que ainda não chegou
			g.pose().translate((lv.meio() + lv.pd()) / 2f, lv.py() + lv.ph() / 2f);
			g.pose().scale(5, 5);
			TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_recados", -8, -8, 0x50FFFFFF);
			g.pose().popMatrix();
			return;
		}
		final int primeiro = rolagem.medir(todos.size(), POR_PAGINA * 2);
		toque.lista(rolagem);
		for (int i = primeiro; i < Math.min(todos.size(), primeiro + POR_PAGINA * 2); i++) {
			final int casa = i - primeiro;
			recado(g, eu, i, todos.get(i), casa < POR_PAGINA ? x : direita, y + casa % POR_PAGINA * ALTURA, casa < POR_PAGINA ? w : lv.pd() - direita - 14, mx, my);
		}
		toque.lista(null);
		rolagem.setas(g, font, toque, lv.pd() - 11, y, y + POR_PAGINA * ALTURA - 12, mx, my);
	}

	private void recado(GuiGraphics g, LocalPlayer eu, int qual, Recado r, int x, int y, int w, int mx, int my) {
		final GlobalPos onde = r.onde().orElse(null);
		final boolean aqui = onde != null && onde.dimension() == eu.level().dimension();
		final boolean acesa = aqui ? toque.por("recado_" + qual, x - 2, y - 2, w + 4, ALTURA - 1, mx, my, () -> minecraft.setScreen(new TelaMapa(onde.pos())))
				: toque.ler("recado_" + qual, x - 2, y - 2, w + 4, ALTURA - 1, mx, my);
		if (aqui)
			toque.folha();
		if (acesa)
			g.fill(x - 2, y - 2, x + w + 2, y + ALTURA - 3, 0x30A0783C);
		desenho(g, r.assunto(), x + 8, y + 9);
		if (qual < novos)
			ponto(g, x + 11, y - 2);

		final int tx = x + 21, largura = w - 21;
		final List<String> linhas = LivroAntigo.linhas(font, r.texto(), largura, 2);
		for (int i = 0; i < linhas.size(); i++)
			g.drawString(font, linhas.get(i), tx, y + 9 * i, LivroAntigo.TINTA, false);
		final long passados = Math.floorDiv(eu.level().getDayTime(), DIA) - r.dia();
		final Component dia = passados == 0 ? Textos.t("recados.hoje") : passados == 1 ? Textos.t("recados.ontem") : Textos.t("recados.dia", r.dia() + 1);
		g.drawString(font, aqui ? Textos.t("recados.no_mapa", dia) : dia, tx, y + 9 * linhas.size(), acesa && aqui ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA, false);
		if (acesa) {
			final List<FormattedCharSequence> dica = new ArrayList<>(font.split(r.texto(), 200));
			if (onde != null)
				dica.addAll(font.split(Textos.t(aqui ? "recados.ver" : "recados.outro_mundo").withColor(0xDCC3A0), 200));
			if (onde != null || linhas.getLast().endsWith("…"))
				Terreiro.dica(g, font, dica, mx, my);
		}
	}

	/** O sinal de recado novo, na lista e na orelha. */
	static void ponto(GuiGraphics g, int x, int y) {
		g.fill(x, y + 1, x + 6, y + 5, 0xFF5A0E0E);
		g.fill(x + 1, y, x + 5, y + 6, 0xFF5A0E0E);
		g.fill(x + 1, y + 1, x + 5, y + 5, 0xFFE0402E);
		g.fill(x + 1, y + 1, x + 3, y + 3, 0xFFFF8A6A);
	}

	private static void desenho(GuiGraphics g, Assunto a, int x, int y) {
		switch (a) {
			case MESTRE, CADEIRA, GALISTA, RIVAL, REDUTO, VILA, CHEFE, NINHO, ENCANTADO -> Icones.desenho(g, GaletocraftMod.id("mapa/lugar_" + a.id()), x, y, 1, 255);
			case PENA -> g.renderItem(new ItemStack(ModItens.PENA_CAPTURA), x - 8, y - 8);
			case BASE -> g.renderItem(new ItemStack(PoleiroBlock.POLEIRO), x - 8, y - 8);
			case ALA -> TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_alas", x - 8, y - 8, -1);
			case CARTELA -> TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_cartela", x - 8, y - 8, -1);
			case AVISO -> TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_recados", x - 8, y - 8, -1);
			case ATLAS -> TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_atlas", x - 8, y - 8, -1);
			case NOITE, PLUMA, MATO, ESCADA -> TelaCaderneta.desenho(g, "item/caderneta/" + a.id(), x - 8, y - 8, -1);
			case NOME -> TelaCaderneta.desenho(g, "item/caderneta/apelido", x - 8, y - 8, -1);
			case TROFEU -> TelaCaderneta.desenho(g, "gui/sprites/galetario/orelha_estandarte", x - 8, y - 8, -1);
		}
	}
}
