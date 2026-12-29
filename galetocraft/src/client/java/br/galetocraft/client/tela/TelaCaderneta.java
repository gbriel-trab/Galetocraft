package br.galetocraft.client.tela;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Fita;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Cartela;
import br.galetocraft.meta.Proximo;
import br.galetocraft.meta.Tinta;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Anotados;
import br.galetocraft.vila.Anotados.Anotado;
import br.galetocraft.vila.Bilhete;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A orelha "Metas" do Galetário, com tudo o que há para fazer num lugar só: à esquerda, o bilhete "Agora", as cinco metas grandes (cada
 * uma abre a sua página) e os pedidos das vilas; à direita, as vinte linhas da Caderneta do galista.
 */
public class TelaCaderneta extends TelaDoLivro {
	/** O desenho é a casa de 16 pontos com três de cada lado; as metas vão em quatro fileiras de cinco. */
	private static final int DESENHO = 16, CASA = 22, COLUNAS = 5, FILEIRA = 23, LINHA = 20;
	private static final int APAGADO = 0x48FFFFFF, PAPEL = 0x90F0DFB6;

	/**
	 * Uma meta grande, que se vê crescer.
	 *
	 * @param pede quanto fecha a conta, ou a próxima prenda
	 */
	private record Grande(String id, String desenho, int tem, int pede, Component dica, Supplier<Screen> abre) {}

	/** A meta que a pessoa tocou; null = a primeira que falta. */
	private @Nullable Meta tocada;
	/** Quantos pontos sobraram no pé de cada página no último desenho. */
	private final int[] sobra = new int[2];
	/** A altura de cada meta grande: com os pedidos embaixo, elas se apertam um pouco. */
	private int linha = LINHA;

	public TelaCaderneta() {
		super(Textos.t("caderneta.raiz.titulo"), Marcadores.Orelha.METAS);
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final int x = lv.pe() + 8, w = lv.meio() - lv.pe() - 16, y = lv.py() + 7, ate = lv.py() + lv.ph() - 3;
		final int bilhete = Agora.bilhete(g, font, toque, Agora.passo(eu), x, y, w, mx, my);
		final List<Anotado> pedidos = Anotados.de(eu).lista();
		linha = pedidos.isEmpty() ? LINHA : LINHA - 2;
		sobra[0] = ate - (pedidos.isEmpty() ? 5 : 6) * linha - bilhete - 6;
		final int gy = bilhete + 6 + Math.max(0, sobra[0] / 2);
		grandes(g, eu, x, gy, w, mx, my);
		if (!pedidos.isEmpty())
			pedidos(g, eu, pedidos, x, gy + 5 * linha, w, mx, my);
		sobra[1] = ate - metas(g, Agora.feitas(eu), lv.meio() + 9, y, lv.pd() - lv.meio() - 17, mx, my);
	}

	/** Para o teste automático: em que passo está quem joga, e quanto sobra no pé das páginas (negativo = não coube). */
	public Proximo testeAgora() {
		return Agora.passo(minecraft.player).qual();
	}

	public int[] testeSobra() {
		return sobra.clone();
	}

	// ---------------------------------------------------------------- as metas grandes

	private void grandes(GuiGraphics g, LocalPlayer eu, int x, int y, int w, int mx, int my) {
		final Tinta tinta = Tinta.de(Cartela.de(eu).fechadas()).proxima();
		final int degrau = Escada.de(eu).recorde();
		final Fita fita = Fita.de(degrau), ultima = Fita.values()[Fita.values().length - 1], outra = fita == ultima ? null : Fita.values()[fita.ordinal() + 1];
		for (Grande m : List.of(
				new Grande("especies", "item/caderneta/inicial", Descobertas.de(eu).capturadas(), DadosGaletocraft.get().totalEspecies(), Textos.t("agora.meta.especies.dica"), () -> new TelaGaletario(1)),
				new Grande("plumas", "item/caderneta/pluma", Plumas.de(eu).size(), Plumas.MESTRES.size(), Textos.t("agora.meta.plumas.dica"), () -> new TelaGaletario(3)),
				new Grande("alas", "gui/sprites/galetario/orelha_alas", QuadrosDasAlas.recebidos(eu).size(), QuadrosDasAlas.alas().size(), Textos.t("agora.meta.alas.dica"), TelaAlas::new),
				new Grande("cartelas", "gui/sprites/galetario/orelha_cartela", Cartela.de(eu).fechadas(), tinta == null ? Tinta.DE_FESTA.cartelas : tinta.cartelas,
						tinta == null ? Textos.t("agora.meta.cartelas.dica.todas") : Textos.t("agora.meta.cartelas.dica", tinta.cartelas), TelaCartela::new),
				new Grande("escada", "item/caderneta/escada", degrau, outra == null ? ultima.degrau() : outra.degrau(),
						outra == null ? Textos.t("agora.meta.escada.dica.todas") : Textos.t("agora.meta.escada.dica", outra.degrau()), TelaEstandarte::new))) {
			grande(g, m, x, y, w, mx, my);
			y += linha;
		}
	}

	/** Os pedidos das vilas que ela pegou: na dica, um por um; o toque mostra no mapa onde o primeiro espera. */
	private void pedidos(GuiGraphics g, LocalPlayer eu, List<Anotado> lista, int x, int y, int w, int mx, int my) {
		final Anotado um = lista.getFirst();
		final BlockPos onde = um.levando() ? um.bilhete().destino().map(Bilhete.Destino::praca).orElse(um.praca().pos()) : um.praca().pos();
		final boolean acesa = toque.por("pedidos", x - 2, y - 1, w + 4, linha - 1, mx, my, () -> minecraft.setScreen(um.praca().dimension() == eu.level().dimension() ? new TelaMapa(onde) : new TelaMapa()));
		toque.folha();
		if (acesa)
			g.fill(x - 2, y - 1, x + w + 2, y + linha - 2, 0x30A0783C);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/lugar_vila"), x, y, DESENHO, DESENHO);
		final String conta = String.valueOf(lista.size());
		g.drawString(font, Textos.s("agora.meta.pedidos"), x + DESENHO + 5, y + 4, acesa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA, false);
		g.drawString(font, conta, x + w - font.width(conta), y + 4, LivroAntigo.TINTA_SUAVE, false);
		if (acesa)
			Terreiro.dica(g, font, lista.stream().flatMap(a -> java.util.stream.Stream.of(a.bilhete().coisa().titulo().withStyle(ChatFormatting.GOLD), TelaQuadro.precisa(a.bilhete()),
					(a.levando() ? Textos.t("pedido.levando") : Textos.t("pedido.em", a.vila())).withStyle(ChatFormatting.GRAY))).flatMap(l -> font.split(l, 200).stream()).toList(), mx, my);
	}

	private void grande(GuiGraphics g, Grande m, int x, int y, int w, int mx, int my) {
		final boolean acesa = toque.por("grande_" + m.id, x - 2, y - 1, w + 4, linha - 1, mx, my, () -> minecraft.setScreen(m.abre.get())), cheia = m.tem >= m.pede;
		toque.folha();
		if (acesa)
			g.fill(x - 2, y - 1, x + w + 2, y + linha - 2, 0x30A0783C);
		desenho(g, m.desenho, x, y, -1);
		final int tx = x + DESENHO + 5;
		final String conta = m.tem + "/" + m.pede;
		g.drawString(font, Textos.s("agora.meta." + m.id), tx, y, acesa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA, false);
		g.drawString(font, conta, x + w - font.width(conta), y, cheia ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE, false);
		g.fill(tx, y + 11, x + w, y + 15, 0x38000000);
		g.fill(tx, y + 11, tx + (x + w - tx) * Math.min(m.tem, m.pede) / m.pede, y + 15, cheia ? OURO : LivroAntigo.FITA_VERDE);
		g.renderOutline(tx - 1, y + 10, x + w - tx + 2, 6, LivroAntigo.SEPIA);
		if (acesa)
			Terreiro.dica(g, font, font.split(m.dica, 200), mx, my);
	}

	// ---------------------------------------------------------------- a caderneta

	/** Devolve onde o texto acaba. */
	private int metas(GuiGraphics g, Set<Meta> feitas, int x, int y, int w, int mx, int my) {
		final Meta[] todas = Meta.values();
		final String conta = feitas.size() + "/" + todas.length;
		g.drawString(font, title, x, y, LivroAntigo.TINTA_VERMELHA, false);
		g.drawString(font, conta, x + w - font.width(conta), y, LivroAntigo.TINTA_SUAVE, false);
		LivroAntigo.ornamento(g, x, y + 11, w);

		Meta olha = tocada;
		final int gy = y + 16, vao = (w - COLUNAS * CASA) / (COLUNAS - 1);
		for (int i = 0; i < todas.length; i++) {
			final Meta m = todas[i];
			final int cx = x + (w - COLUNAS * CASA - (COLUNAS - 1) * vao) / 2 + i % COLUNAS * (CASA + vao), cy = gy + i / COLUNAS * FILEIRA;
			final boolean feita = feitas.contains(m);
			if (toque.por(m.id(), cx, cy, CASA, CASA, mx, my, () -> tocada = m))
				olha = m;
			if (olha == null && !feita)
				olha = m;
			casa(g, m, feita, olha == m, cx, cy);
		}
		int ly = gy + (todas.length + COLUNAS - 1) / COLUNAS * FILEIRA + 2;
		LivroAntigo.ornamento(g, x, ly, w);
		ly += 7;
		final String qual = "caderneta." + (olha == null ? "completa" : olha.id());
		g.drawString(font, Textos.s(qual + ".titulo"), x, ly, olha == null || feitas.contains(olha) ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA, false);
		ly = linhas(g, Textos.t(qual + ".verso").withStyle(ChatFormatting.ITALIC), x, ly + 11, w, LivroAntigo.TINTA_VERMELHA);
		return linhas(g, Textos.t(qual + ".como"), x, ly + 1, w, LivroAntigo.TINTA_SUAVE) - 2;
	}

	private static void casa(GuiGraphics g, Meta m, boolean feita, boolean olhada, int x, int y) {
		g.fill(x, y, x + CASA, y + CASA, feita ? 0x60FFF4D8 : 0x14A0783C);
		g.renderOutline(x, y, CASA, CASA, olhada ? LivroAntigo.TINTA_VERMELHA : feita ? LivroAntigo.FITA_DOURADA : LivroAntigo.SEPIA_CLARA);
		if (m == Meta.PENA) { // o desenho desta é a própria Pena
			g.renderItem(new ItemStack(ModItens.PENA_CAPTURA), x + 3, y + 3);
			if (!feita)
				g.fill(x + 3, y + 3, x + 3 + DESENHO, y + 3 + DESENHO, PAPEL);
		} else
			desenho(g, "item/caderneta/" + m.id(), x + 3, y + 3, feita ? -1 : APAGADO);
	}

	private int linhas(GuiGraphics g, Component texto, int x, int y, int w, int cor) {
		for (FormattedCharSequence l : font.split(texto, w)) {
			g.drawString(font, l, x, y, cor, false);
			y += 10;
		}
		return y;
	}

	/** Um desenho de 16 × 16, tingido por {@code cor}. */
	static void desenho(GuiGraphics g, String nome, int x, int y, int cor) {
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/" + nome + ".png"), x, y, 0, 0, DESENHO, DESENHO, DESENHO, DESENHO, cor);
	}
}
