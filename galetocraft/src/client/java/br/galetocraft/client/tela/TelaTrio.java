package br.galetocraft.client.tela;

import java.util.List;
import java.util.Objects;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.TrioDaEscada;
import br.galetocraft.evento.Trio;
import br.galetocraft.evento.TrioRegras;
import br.galetocraft.rinha.Plano;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** O plano infalível de hoje, desenhado pelo próprio Trio, com a regra que ele muda, os três deles e os três de quem luta. */
public final class TelaTrio extends TelaDeTrio {
	/** A faixa com a regra do plano, entre as cartas e o time: por ela, a grade mostra uma fileira a menos. */
	private static final int REGRA_A = 24;
	private static final int DESENHO_L = 62;

	private final Trio.Contar contar;
	private final Plano plano;
	private final Identifier desenho;

	public TelaTrio(Trio.Contar contar) {
		super(Textos.t("trio.plano." + contar.plano()));
		this.contar = contar;
		this.plano = Plano.de(contar.plano());
		this.desenho = GaletocraftMod.id("textures/gui/trio/" + contar.plano() + ".png");
	}

	/** Abre assim que der. Devolve se já abriu. */
	public static boolean mostrar(Trio.Contar contar) {
		if (Minecraft.getInstance().screen != null)
			return false;
		Minecraft.getInstance().setScreen(new TelaTrio(contar));
		return true;
	}

	@Override
	int altura() {
		return ALTURA - 7;
	}

	@Override
	int linhas() {
		return 2;
	}

	@Override
	int faixa() {
		return REGRA_A;
	}

	@Override
	public void tick() {
		super.tick();
		if (minecraft.player == null || !minecraft.player.isAlive())
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		Terreiro.tabua(g, x, y, LARGURA, altura(), false);
		g.blit(RenderPipelines.GUI_TEXTURED, desenho, x + 14, y + 14, 0, 0, DESENHO_L, CARTA_A, 124, 160, 124, 160);
		final List<FormattedCharSequence> regra = font.split(Textos.t("trio.plano." + plano.id() + ".regra"), LARGURA - 32);
		int ly = y + 14 + CARTA_A + 4 + (REGRA_A - 4 - regra.size() * 10) / 2 + 1;
		for (FormattedCharSequence l : regra) {
			g.drawString(font, l, x + (LARGURA - font.width(l)) / 2, ly, Terreiro.DOURADO, true);
			ly += 10;
		}
		final List<Guardado> vao = vao();
		final List<Especie> deles = deles(vao);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, vao.isEmpty() ? title.getString() : title.getString() + " · " + Textos.s("galista.tela.nivel", TrioDaEscada.nivel(vao)), Terreiro.PANO_VERMELHO);
		final Guardado olhado = escolha(g, deles, mx, my);
		botao(g, "lutar", vagaX(0), botaoY(), 3 * VAGA + 4, 20, Textos.s("trio.tela.lutar"), !vao.isEmpty(), mx, my, this::lutar);
		toque.contorno(g);
		if (olhado != null)
			Terreiro.dica(g, font, dica(olhado, deles, 0), mx, my);
	}

	/** Os três deles. No plano da fantasia, mudam com quem você escolhe. */
	private List<Especie> deles(List<Guardado> vao) {
		return (plano == Plano.FANTASIA ? vao.stream().map(Guardado::especie) : TrioRegras.N.galetos().stream()).map(DadosGaletocraft.get()::especie).filter(Objects::nonNull).toList();
	}

	private void lutar() {
		ClientPlayNetworking.send(new Trio.Lutar(contar.praca(), vao().stream().map(Guardado::id).toList()));
		onClose();
	}
}
