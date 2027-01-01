package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.MarcoBlock;
import br.galetocraft.regiao.MarcoMemoria;
import br.galetocraft.regiao.Recanto;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Pedido;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;

/**
 * O marco do recanto. Em cima, a paisagem da região que se está montando, com as setas para escolher outra; no meio, os três pedidos com
 * quanto já há em volta; embaixo, o que cada estrela dá.
 */
public final class TelaMarco extends TelaBase {
	private static final int LARGURA = 240, ALTURA = 196, CARTAO = 68, CARTAO_A = 42, PREMIO = 24;
	private static final double LONGE = 7.5;
	private static final int FUNDO = 0xFF1A0E08, CHEIO = 0xFFFFFFFF, APAGADO = 0x70FFFFFF;

	private final BlockPos onde;
	private int x0, y0;
	private final List<FormattedCharSequence> dica = new ArrayList<>();

	public TelaMarco(BlockPos onde) {
		super(Textos.t("marco.titulo"));
		this.onde = onde;
	}

	public static void registrar() {
		MarcoBlock.abrir = p -> {
			final Minecraft mc = Minecraft.getInstance();
			if (mc.screen == null)
				mc.setScreen(new TelaMarco(p));
		};
	}

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2 + 4;
	}

	private @Nullable MarcoMemoria marco() {
		return minecraft.level != null && minecraft.level.getBlockEntity(onde) instanceof MarcoMemoria m ? m : null;
	}

	@Override
	public void tick() {
		if (marco() == null || !minecraft.player.position().closerThan(Vec3.atCenterOf(onde), LONGE))
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		dica.clear();
		final MarcoMemoria m = marco();
		if (m == null || minecraft.player == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		Terreiro.tabua(g, x0, y0, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7, title.getString(), Terreiro.PANO_VERDE);
		final Regiao r = m.regiao();
		if (r != null) {
			paisagem(g, m, r, mx, my);
			pedidos(g, m, r, mx, my);
			premios(g, m, r, mx, my);
		}
		pe(g, m, mx, my);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void ler(Component frase, int cor) {
		dica.addAll(Galinheiro.frase(font, cor, frase));
	}

	private static void sprite(GuiGraphics g, String nome, int x, int y, int lado, int cor) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("trabalho/" + nome), x, y, lado, lado, cor);
	}

	/** A região que se monta aqui. As setas passam pelas que a pessoa já conheceu andando pelo mundo. */
	private void paisagem(GuiGraphics g, MarcoMemoria m, Regiao r, int mx, int my) {
		final int w = Paisagem.L * 2, h = Paisagem.A * 2, x = x0 + (LARGURA - w) / 2, y = y0 + 16;
		g.fill(x - 2, y - 2, x + w + 2, y + h + 2, FUNDO);
		Paisagem.desenhar(g, r, x, y, 2, true);
		g.fill(x, y + h - 12, x + w, y + h, 0xB01A0E08);
		g.drawCenteredString(font, r.nome(), x + w / 2, y + h - 10, 0xFF000000 | r.cor());
		for (int i = 0; i < Recanto.ESTRELAS; i++)
			sprite(g, i < m.estrelas() ? "estrela" : "estrela_vazia", x + w / 2 - 17 + i * 12, y + 3, 9, CHEIO);
		if (toque.por("paisagem", x, y, w, h, mx, my, () -> minecraft.setScreen(new TelaAtlas(r)))) {
			ler(r.nome(), 0xFFC23D);
			ler(Textos.t("marco.ver_no_atlas"), Galinheiro.DICA_SUAVE);
		}
		if (!m.ehDe(minecraft.player))
			return;
		for (int lado = -1; lado <= 1; lado += 2) {
			final int passo = lado, sx = lado < 0 ? x - 30 : x + w + 12;
			final boolean acesa = toque.por("seta" + lado, sx, y + h / 2 - 9, 18, 18, mx, my, () -> escolher(vizinha(r, passo).id()));
			Terreiro.botao(g, font, sx, y + h / 2 - 9, 18, 18, lado < 0 ? "<" : ">", acesa, true);
			if (acesa)
				ler(Textos.t("marco.escolher"), 0xFFF4E0);
		}
	}

	/** A próxima região que a pessoa já conheceu, para um lado ou para o outro. */
	private Regiao vizinha(Regiao r, int passo) {
		final List<Regiao> todas = Regioes.todas();
		final int i = todas.indexOf(r);
		return IntStream.range(1, todas.size()).mapToObj(n -> todas.get(Math.floorMod(i + n * passo, todas.size()))).filter(q -> Andancas.conhece(minecraft.player, q)).findFirst().orElse(r);
	}

	private void escolher(String qual) {
		ClientPlayNetworking.send(new MarcoBlock.Escolher(onde, qual));
	}

	/** Os três pedidos: o bloco, a barrinha e a estrela. */
	private void pedidos(GuiGraphics g, MarcoMemoria m, Regiao r, int mx, int my) {
		final int de = x0 + (LARGURA - 3 * CARTAO - 8) / 2, y = y0 + 75;
		for (int i = 0; i < Recanto.ESTRELAS; i++) {
			final Pedido p = r.pedidos().get(i);
			final int x = de + i * (CARTAO + 4), tem = Math.min(m.tem().get(i), p.quantos());
			final boolean pronto = tem >= p.quantos(), acesa = toque.ler("pedido" + i, x, y, CARTAO, CARTAO_A, mx, my);
			g.fill(x, y, x + CARTAO, y + CARTAO_A, acesa ? 0x90402818 : 0x66140A04);
			g.renderOutline(x, y, CARTAO, CARTAO_A, pronto ? Terreiro.DOURADO : FUNDO);
			g.renderItem(TelaAtlas.item(p), x + 8, y + 5);
			final String conta = tem + "/" + p.quantos();
			g.drawString(font, conta, x + 30, y + 10, pronto ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			barra(g, x + 6, y + 29, CARTAO - 24, 7, tem / (double) p.quantos(), pronto ? 0xFF3F8F4C : 0xFFB07A22);
			sprite(g, pronto ? "estrela" : "estrela_vazia", x + CARTAO - 14, y + 28, 9, CHEIO);
			if (acesa) {
				ler(Recantos.pedido(r, p), 0xFFF4E0);
				ler(Textos.t("marco.tem", m.tem().get(i), p.quantos()), pronto ? 0x8FD08A : 0xFFC23D);
				ler(Textos.t("marco.ate"), Galinheiro.DICA_SUAVE);
			}
		}
	}

	/** O que cada estrela dá: os daqui em casa, a visita do mato e o dom da região. */
	private void premios(GuiGraphics g, MarcoMemoria m, Regiao r, int mx, int my) {
		final int de = x0 + (LARGURA - 3 * CARTAO - 8) / 2, y = y0 + 123;
		for (int i = 0; i < Recanto.ESTRELAS; i++) {
			final int x = de + i * (CARTAO + 4);
			final boolean ganhou = m.estrelas() > i && m.lugar() == MarcoMemoria.Lugar.VALE, acesa = toque.ler("premio" + i, x, y, CARTAO, PREMIO, mx, my);
			g.fill(x, y, x + CARTAO, y + PREMIO, ganhou ? 0x703F8F4C : acesa ? 0x90402818 : 0x40140A04);
			g.renderOutline(x, y, CARTAO, PREMIO, ganhou ? 0xFF8FD08A : FUNDO);
			for (int e = 0; e <= i; e++)
				sprite(g, "estrela", x + 5 + e * 8, y + 8, 9, ganhou ? CHEIO : APAGADO);
			if (i == 0)
				sprite(g, "casa", x + CARTAO - 23, y + 4, 16, ganhou ? CHEIO : 0xB0FFFFFF);
			else if (i == 1)
				sprite(g, "visita", x + CARTAO - 23, y + 4, 16, ganhou ? CHEIO : 0xB0FFFFFF);
			else
				Recantos.dom(g, r, x + CARTAO - 23, y + 4, 16);
			if (!acesa)
				continue;
			ler(i == Recanto.ESTRELAS - 1 ? Recantos.fraseDoDom(r) : Textos.t("marco.ganha." + (i + 1)), ganhou ? 0x8FD08A : 0xFFF4E0);
			if (i == 0)
				emCasa(r);
		}
	}

	/** Quem, dos moradores, é daqui. */
	private void emCasa(Regiao r) {
		final var casas = Moradores.de(minecraft.player);
		final List<Guardado> deles = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).todos().stream().filter(q -> casas.containsKey(q.id()))
				.filter(q -> HabitatGaletos.daRegiao(r).contains(q.especie())).toList();
		ler(Textos.t(deles.isEmpty() ? "marco.em_casa.ninguem" : "marco.em_casa"), 0xFFC23D);
		deles.forEach(q -> ler(Component.literal("• ").append(Apelidos.nome(q)), 0xFFF4E0));
	}

	/** Embaixo: se ele faz parte da base, e o botão de deixar o marco escolher sozinho. */
	private void pe(GuiGraphics g, MarcoMemoria m, int mx, int my) {
		final int x = x0 + 12, y = y0 + 152, w = LARGURA - 24;
		final boolean meu = m.ehDe(minecraft.player), vale = m.lugar() == MarcoMemoria.Lugar.VALE;
		final Component frase = Textos.t(meu ? "marco.lugar." + m.lugar().name().toLowerCase(Locale.ROOT) : "marco.de_quem");
		int py = y;
		for (FormattedCharSequence f : font.split(frase, w)) {
			g.drawCenteredString(font, f, x0 + LARGURA / 2, py, vale || !meu ? 0xFF8FD08A : Terreiro.DOURADO);
			py += 10;
		}
		if (!meu)
			return;
		final boolean sozinho = m.escolhida().isEmpty();
		final String texto = Textos.s("marco.sozinho.botao");
		final int bw = font.width(texto) + 16, bx = x0 + (LARGURA - bw) / 2, by = y0 + ALTURA - 21;
		final boolean acesa = toque.por("sozinho", bx, by, bw, 14, mx, my, () -> escolher(sozinho && m.regiao() != null ? m.regiao().id() : ""));
		Terreiro.botao(g, font, bx, by, bw, 14, texto, acesa || sozinho, true);
		if (sozinho)
			g.fill(bx + 5, by + 14, bx + bw - 5, by + 15, Terreiro.DOURADO);
		if (acesa)
			ler(Textos.t("marco.sozinho"), 0xFFF4E0);
	}
}
