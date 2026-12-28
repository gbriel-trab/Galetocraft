package br.galetocraft.client.tela;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.comercio.Vitrine;
import br.galetocraft.client.vila.CoisaNaTela;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.vila.Anotados;
import br.galetocraft.vila.Anotados.Anotado;
import br.galetocraft.vila.Bilhete;
import br.galetocraft.vila.Coisa;
import br.galetocraft.vila.PedeFilhote;
import br.galetocraft.vila.Pedido;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Quadro;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O quadro de pedidos de uma vila. Em cada papel, o desenho do que falta fazer, o rosto de quem pediu, o que é preciso, o prêmio e quem
 * do Bando dá conta. Embaixo fica o que ela pegou em outro dia ou em outra vila.
 */
public class TelaQuadro extends TelaBase {
	private static final int LARGURA = 372, ALTURA = 196, PAPEL_L = 112, PAPEL_A = 122, PASSO = 118, GUARDADO_A = 38, BOTAO_A = 16;
	/** O nome da vila no papel de outro dia: letra miúda, até três linhas, sem quebrar palavra no meio. */
	private static final float MIUDO = 0.75f;
	private static final int NOME_L = 75, NOME_LINHAS = 3;
	/** A caixa do desenho, dentro do papel, e o canto do rosto e do selo. */
	private static final int FIGURA_L = 70, FIGURA_A = 60, LADO = 82, ROSTO = 24;
	private static final double LONGE = 10;
	/** O papel do filhote fica preso do lado de fora da tábua. */
	private static final int FILHOTE_L = 36, FILHOTE_A = 74;
	private static final int TINTA = 0xFF4A2A16, TINTA_FRACA = 0xFF92724E, TINTA_OURO = 0xFF9A6408, TINTA_VERDE = 0xFF2F6B3A;
	private static final Identifier PAPEL = GaletocraftMod.id("cartela/papel"), TACHINHA = GaletocraftMod.id("cartela/tachinha"), CARIMBO = GaletocraftMod.id("cartela/carimbo_verde"),
			GRAO = GaletocraftMod.id("loja/grao"), VILA = GaletocraftMod.id("mapa/lugar_vila");

	private static final ItemStack OVO = new ItemStack(OvoItem.ITEM);

	private final Component rabisco;
	private final Map<String, CoisaNaTela.Medida> medidas = new HashMap<>();
	private final Map<Pessoa, PovoEntity> pessoas = new HashMap<>();
	private Quadro.Mostra mostra;
	private Anotados meus;
	private List<Guardado> bando;
	private List<Component> dica;
	private int tick;
	/** De onde ela a abriu: do quadro ou de uma coisa do outro lado do largo. */
	private @Nullable Vec3 daqui;

	public TelaQuadro(Quadro.Mostra mostra) {
		super(mostra.vila());
		this.mostra = mostra;
		rabisco = mostra.rabisco();
	}

	/** O servidor mandou os papéis: abre a tela, ou troca os que já estavam nela. */
	public static void receber(Quadro.Mostra mostra) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null)
			return;
		if (mc.screen instanceof TelaQuadro aberta && aberta.mostra.quadro().equals(mostra.quadro()))
			aberta.mostra = mostra;
		else
			mc.setScreen(new TelaQuadro(mostra));
	}

	private int x0() {
		return (width - LARGURA - (mostra.filhote().isPresent() ? FILHOTE_L - 6 : 0)) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	@Override
	public void tick() {
		tick++;
		if (minecraft.player == null || !minecraft.player.isAlive()) {
			onClose();
			return;
		}
		if (daqui == null)
			daqui = minecraft.player.position();
		if (!minecraft.player.position().closerThan(daqui, LONGE))
			onClose();
	}

	private void mexer(GlobalPos praca, Coisa coisa, boolean pega) {
		ClientPlayNetworking.send(new Quadro.Mexe(mostra.quadro(), praca, coisa, pega));
	}

	private boolean deHoje(Anotado a) {
		return a.praca().equals(mostra.praca()) && mostra.hoje().stream().anyMatch(b -> b.coisa() == a.bilhete().coisa());
	}

	/** Os que ela pegou em outro dia ou em outra vila. */
	private List<Anotado> guardados() {
		return meus.lista().stream().filter(a -> !deHoje(a)).toList();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
		super.render(g, mouseX, mouseY, parcial);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		meus = Anotados.de(minecraft.player).em(mostra.dia());
		bando = EquipeTreinador.de(minecraft.player).equipe();
		dica = null;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);
		for (int i = 0; i < mostra.hoje().size(); i++)
			papel(g, i, x + 12 + i * PASSO, y + 15, mx, my, parcial);
		if (mostra.hoje().isEmpty())
			g.drawCenteredString(font, Textos.t("pedido.vazio"), x + LARGURA / 2, y + 15 + PAPEL_A / 2 - 4, Terreiro.SUAVE);
		final List<Anotado> outros = guardados();
		for (int i = 0; i < outros.size(); i++)
			guardado(g, outros.get(i), x + 12 + i * PASSO, y + ALTURA - 9 - GUARDADO_A, mx, my);
		if (outros.isEmpty())
			g.drawCenteredString(font, Textos.t("pedido.como"), x + LARGURA / 2, y + ALTURA - 9 - GUARDADO_A / 2 - 4, Terreiro.SUAVE);
		mostra.filhote().ifPresent(f -> filhote(g, f, x + LARGURA - 6, y + 22, mx, my));
		if (!rabisco.getString().isEmpty())
			rabisco(g, x + 10, y + ALTURA - 6);
		toque.contorno(g);
		if (dica != null)
			Terreiro.dica(g, font, dica.stream().flatMap(c -> font.split(c, 190).stream()).toList(), mx, my);
	}

	/** Alguém passou e escreveu num pedaço de papel, preso embaixo do quadro. */
	private void rabisco(GuiGraphics g, int x, int y) {
		final Component frase = rabisco.copy().withStyle(ChatFormatting.ITALIC);
		final int l = font.width(frase) + 14;
		g.fill(x + 2, y + 3, x + l + 2, y + 19, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PAPEL, x, y, l, 17);
		g.drawString(font, frase, x + 7, y + 5, TINTA_FRACA, false);
	}

	/** Um papel comprido, preso do lado de fora: a vila quer um filhote de ninho. Clicar abre o pedido inteiro. */
	private void filhote(GuiGraphics g, PedeFilhote f, int x, int y, int mx, int my) {
		final boolean sobre = toque.por("filhote", x, y, FILHOTE_L, FILHOTE_A, mx, my, () -> minecraft.setScreen(new TelaFilhote(this, mostra, f)));
		final boolean tem = !f.feito() && EquipeTreinador.de(minecraft.player).todos().stream().anyMatch(f::serve);
		g.fill(x + 2, y + 3, x + FILHOTE_L + 2, y + FILHOTE_A + 2, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PAPEL, x, y, FILHOTE_L, FILHOTE_A);
		if (sobre || tem && tick / 10 % 2 == 0)
			g.renderOutline(x, y, FILHOTE_L, FILHOTE_A, OURO);
		figura(g, f.especie(), x + 5, y + 6, 26, 0xFFFFFFFF);
		g.renderItem(OVO, x + 10, y + 34);
		if (f.feito())
			g.blitSprite(RenderPipelines.GUI_TEXTURED, CARIMBO, x + 6, y + 47, 24, 24);
		else {
			final String paga = f.paga(2) + "+";
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GRAO, x + (FILHOTE_L - 9 - font.width(paga)) / 2, y + 57, 7, 8);
			g.drawString(font, paga, x + (FILHOTE_L - 9 - font.width(paga)) / 2 + 9, y + 57, TINTA_OURO, false);
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TACHINHA, x + FILHOTE_L / 2 - 4, y - 3, 8, 8);
		if (sobre)
			dica = List.of(Textos.t("pedido.filhote").withStyle(ChatFormatting.GOLD), f.feito() ? Textos.t("pedido.filhote.feito")
					: Textos.t("pedido.filhote.quer", f.quem().nome(), DadosGaletocraft.get().especie(f.especie()).nome()));
	}

	// ---------------------------------------------------------------- um papel

	private void papel(GuiGraphics g, int i, int x, int y, int mx, int my, float parcial) {
		final Bilhete b = mostra.hoje().get(i);
		final Coisa coisa = b.coisa();
		final boolean meu = meus.achar(mostra.praca(), coisa) != null, feito = meus.fez(mostra.praca(), coisa), sobre = toque.ler("papel_" + i, x, y, PAPEL_L, PAPEL_A - 24, mx, my);
		g.fill(x + 2, y + 3, x + PAPEL_L + 2, y + PAPEL_A + 2, 0x50000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PAPEL, x, y, PAPEL_L, PAPEL_A);
		if (meu || i == mostra.foco() && tick < 40 && tick / 5 % 2 == 0)
			g.renderOutline(x, y, PAPEL_L, PAPEL_A, OURO);
		CoisaNaTela.desenhar(g, medida(coisa, feito), sobre ? Mth.sin((tick + parcial) * 0.07f) : 0, x + 7, y + 7, x + 7 + FIGURA_L, y + 7 + FIGURA_A);
		rosto(g, b.quem(), x + LADO, y + 9, mx, my, parcial);
		selo(g, b, x + LADO, y + 37);
		if (feito)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, CARIMBO, x + 8, y + 8, 24, 24);
		escrever(g, coisa.titulo().getString(), x + PAPEL_L / 2, y + 71, TINTA);

		if (feito)
			escrever(g, Textos.s("pedido.feito"), x + PAPEL_L / 2, y + 95, TINTA_VERDE);
		else {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GRAO, x + 8, y + 84, 7, 8);
			g.drawString(font, "" + b.paga(), x + 17, y + 84, TINTA_OURO, false);
			quemServe(g, b, x + PAPEL_L - 7, y + 81);
			final boolean cabe = meus.cabe();
			botao(g, "mexer_" + i, x + 6, y + PAPEL_A - BOTAO_A - 6, PAPEL_L - 12, BOTAO_A,
					Textos.s(meu ? "pedido.largar" : cabe ? "pedido.pegar" : meus.lista().size() >= Pedido.GUARDA ? "pedido.cheio" : "pedido.chega"), meu || cabe, mx, my,
					() -> mexer(mostra.praca(), coisa, !meu));
		}
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TACHINHA, x + PAPEL_L / 2 - 4, y - 3, 8, 8);
		if (sobre)
			dica = oQueDiz(b, feito);
	}

	private void escrever(GuiGraphics g, String s, int meio, int y, int cor) {
		g.drawString(font, s, meio - font.width(s) / 2, y, cor, false);
	}

	private CoisaNaTela.Medida medida(Coisa coisa, boolean feita) {
		return medidas.computeIfAbsent(coisa.id() + feita, k -> CoisaNaTela.Medida.de(coisa, feita));
	}

	/** Quem pediu: só o rosto, que segue o mouse. */
	private void rosto(GuiGraphics g, Pessoa quem, int x, int y, int mx, int my, float parcial) {
		Terreiro.plumagem(g, x, y, ROSTO, ROSTO, 0xFF6B8F5A);
		final PovoEntity pessoa = pessoas.computeIfAbsent(quem, q -> {
			final PovoEntity p = new PovoEntity(PovoEntity.TIPO, minecraft.level);
			p.definir(q);
			return p;
		});
		if (minecraft.getEntityRenderDispatcher().getRenderer(pessoa).createRenderState(pessoa, parcial) instanceof PovoRenderer.Estado e) {
			final float escala = 38, lado = (float) Math.atan((x + ROSTO / 2f - mx) / 90f), altura = (float) Math.atan((y + ROSTO / 2f - my) / 90f);
			e.paraRetrato();
			e.lightCoords = 15728880;
			e.shadowPieces.clear();
			e.outlineColor = 0;
			e.nameTag = null;
			e.bodyRot = 180;
			e.yRot = lado * 20;
			e.xRot = -altura * 10 - Vitrine.DE_CIMA;
			g.guiRenderState.submitPicturesInPictureState(new Vitrine(e, null, e.rosto - ROSTO / 2f / escala + 0.03f, x, y, x + ROSTO, y + ROSTO, escala));
		}
		g.renderOutline(x - 1, y - 1, ROSTO + 2, ROSTO + 2, TINTA);
	}

	/** O que é preciso: o elemento, o trabalho, o peso, um braço, um canto ou uma caminhada. */
	private void selo(GuiGraphics g, Bilhete b, int x, int y) {
		final Pedido p = b.pedido();
		switch (p.tipo()) {
			case ELEMENTO -> desenho(g, "cartela/" + LivroAntigo.spriteElemento(p.elemento()), x, y, 24);
			case TRABALHO -> {
				desenho(g, "trabalho/" + p.gesto().id(), x + 4, y + 1, 16);
				for (int i = 0; i < b.nivel(); i++)
					desenho(g, "trabalho/ponto", x + 12 - 3 * b.nivel() + 6 * i, y + 19, 5);
			}
			case PESO -> {
				desenho(g, "cartela/pesado", x, y - 3, 24);
				escrever(g, quilos(p), x + 12, y + 22, TINTA);
			}
			case COLO -> desenho(g, "cartela/colo", x, y, 24);
			case CANTO -> desenho(g, "pedido/canto", x, y, 24);
			case ENCOMENDA -> g.blitSprite(RenderPipelines.GUI_TEXTURED, VILA, x + 3, y + 5, 17, 13);
		}
	}

	private static void desenho(GuiGraphics g, String qual, int x, int y, int lado) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id(qual), x, y, lado, lado);
	}

	/** "10+", "<5" ou "±6". */
	private static String quilos(Pedido p) {
		return p.ate() > 100 ? Math.round(p.de()) + "+" : p.de() <= 0 ? "<" + (int) Math.ceil(p.ate()) : "±" + Math.round((p.de() + p.ate()) / 2);
	}

	/** "10" ou "5,5", com a vírgula de quem lê. */
	private static String quilo(double kg) {
		return NumberFormat.getInstance(Lingua.daTela() == Lingua.PT ? Locale.of("pt") : Locale.ENGLISH).format(kg);
	}

	/** Quem do Bando dá conta, o que vai na frente; sem ninguém, um lugar vazio. */
	private void quemServe(GuiGraphics g, Bilhete b, int direita, int y) {
		final Pedido p = b.pedido();
		if (p.tipo() == Pedido.Tipo.ENCOMENDA) {
			final String longe = b.destino().map(d -> Textos.s("pedido.blocos", Rumo.longe(minecraft.player.position(), d.praca()))).orElse("");
			g.drawString(font, longe, direita - font.width(longe), y + 3, TINTA_FRACA, false);
			return;
		}
		final List<Guardado> l = queServem(b);
		if (l.isEmpty()) {
			final String nenhum = Textos.s("pedido.falta");
			g.drawString(font, nenhum, direita - font.width(nenhum), y + 3, TINTA_FRACA, false);
		}
		for (int i = 0; i < Math.min(5, l.size()); i++)
			figura(g, l.get(i).especie(), direita - 14 * (Math.min(5, l.size()) - i), y, 14, 0xFFFFFFFF);
	}

	private List<Guardado> queServem(Bilhete b) {
		return bando.stream().filter(x -> b.pedido().serve(x, b.nivel())).toList();
	}

	/** A dica do papel: o que a pessoa diz, do que precisa e quem do Bando serve. */
	private List<Component> oQueDiz(Bilhete b, boolean feito) {
		final List<Component> l = new ArrayList<>();
		l.add(b.quem().nome().copy().withStyle(ChatFormatting.GOLD));
		l.add(feito ? b.coisa().obrigado() : b.coisa().fala());
		if (feito)
			return l;
		l.add(precisa(b).withStyle(ChatFormatting.YELLOW));
		if (b.pedido().tipo() == Pedido.Tipo.ENCOMENDA) {
			b.destino().ifPresent(d -> l.add(Textos.t("pedido.para", d.nome(), Rumo.nome(minecraft.player.position(), d.praca()), Rumo.longe(minecraft.player.position(), d.praca()))
					.withStyle(ChatFormatting.GRAY)));
			return l;
		}
		final List<Guardado> quem = queServem(b);
		l.add((quem.isEmpty() ? Textos.t("pedido.serve.nenhum") : Textos.t("pedido.serve", String.join(", ", quem.stream().map(x -> Apelidos.nome(x).getString()).toList()))).withStyle(ChatFormatting.GRAY));
		return l;
	}

	private static MutableComponent precisa(Bilhete b) {
		final Pedido p = b.pedido();
		return switch (p.tipo()) {
			case ELEMENTO -> Textos.t("pedido.pede.elemento", p.elemento().nome(Lingua.daTela()));
			case TRABALHO -> Textos.t(b.nivel() > 1 ? "pedido.pede.trabalho2" : "pedido.pede.trabalho", p.gesto().nome());
			case PESO -> p.ate() > 100 ? Textos.t("pedido.pede.pesado", quilo(p.de())) : p.de() <= 0 ? Textos.t("pedido.pede.leve", quilo(p.ate()))
					: Textos.t("pedido.pede.entre", quilo(p.de()), quilo(p.ate()));
			case COLO -> Textos.t("pedido.pede.colo");
			case CANTO -> Textos.t("pedido.pede.canto");
			case ENCOMENDA -> Textos.t("pedido.pede.encomenda");
		};
	}

	// ---------------------------------------------------------------- o que ficou de outro dia

	private void guardado(GuiGraphics g, Anotado a, int x, int y, int mx, int my) {
		final Bilhete b = a.bilhete();
		final boolean sobre = toque.ler("guardado_" + b.coisa().id(), x, y, PAPEL_L - 14, GUARDADO_A, mx, my);
		g.fill(x, y, x + PAPEL_L, y + GUARDADO_A, 0x66140A04);
		g.renderOutline(x, y, PAPEL_L, GUARDADO_A, sobre ? OURO : COR_BORDA_FRACA);
		CoisaNaTela.desenhar(g, medida(b.coisa(), false), 0, x + 3, y + 3, x + 37, y + GUARDADO_A - 3);
		final Component onde = a.levando() ? b.destino().map(Bilhete.Destino::nome).orElse(a.vila()) : a.vila();
		g.pose().pushMatrix();
		g.pose().translate(x + 40, y + 4).scale(MIUDO, MIUDO);
		final var linhas = font.split(onde, NOME_L);
		for (int i = 0; i < Math.min(NOME_LINHAS, linhas.size()); i++)
			g.drawString(font, linhas.get(i), 0, 9 * i, Terreiro.TEXTO, true);
		g.pose().popMatrix();
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GRAO, x + 40, y + GUARDADO_A - 12, 7, 8);
		g.drawString(font, "" + b.paga(), x + 49, y + GUARDADO_A - 12, Terreiro.DOURADO, true);
		botao(g, "largar_" + b.coisa().id(), x + PAPEL_L - 14, y + 2, 12, 12, "×", true, mx, my, () -> mexer(a.praca(), b.coisa(), false));
		if (sobre)
			dica = Stream.of(b.coisa().titulo().withStyle(ChatFormatting.GOLD), precisa(b), a.levando() ? Textos.t("pedido.levando").withStyle(ChatFormatting.YELLOW)
					: Textos.t("pedido.em", a.vila()).withStyle(ChatFormatting.GRAY)).map(c -> (Component) c).toList();
	}
}
