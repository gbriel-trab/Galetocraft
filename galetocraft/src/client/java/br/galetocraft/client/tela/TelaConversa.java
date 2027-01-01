package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.galista.GalistaRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.evento.Trio;
import br.galetocraft.evento.TrioRegras;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Uma conversa com alguém que quer uma coisa: a pessoa à esquerda, o que ela diz num balão, o que ela traz (os galetos, ou um desenho) e
 * até duas respostas. É a mesma tela para o galista de passagem, o aprendiz da vila e quem cuida do celeiro. Fechar sem responder não é
 * um não.
 */
public final class TelaConversa extends TelaBase {
	private static final int LARGURA = 268, RETRATO_L = 88, RETRATO_A = 112, LADO = 108, LADO_L = 148, BALAO_A = 46, FICHA_A = 26, BOTAO_A = 18, LUA = 27, MEIO = 48, SACO = 48, PREMIO = 40;
	private static final int PLUMA_L = 11, PLUMA_A = 18, PLUMA_PASSO = 16;
	/** Pixels por bloco no retrato. */
	private static final float ESCALA = 64;
	private static final int TINTA = 0xFF4A2A16, DE_FORA = 0xFF2B5633, DO_CELEIRO = 0xFF7A4A1E;
	private static final Identifier BALAO = GaletocraftMod.id("loja/balao"), RABO = GaletocraftMod.id("loja/rabo"), NOITE = GaletocraftMod.id("loja/lua"),
			PLUMA = GaletocraftMod.id("casa/pluma"), SEM_PLUMA = GaletocraftMod.id("casa/pluma_presa"), DO_SACO = GaletocraftMod.id("textures/gui/trio/saco.png");

	/** Uma resposta: o que o botão diz e o que se manda ao servidor (null = é só ir embora). */
	private record Resposta(String nome, String texto, @Nullable CustomPacketPayload manda) {}

	/** Um desenho de {@value #MEIO} pontos de altura no lugar dos galetos, a partir deste canto. */
	private interface Desenho {
		void desenhar(GuiGraphics g, int x, int y);
	}

	private final int entidade;
	/** Longe disso a conversa acaba (o servidor aceita um pouco mais). */
	private final double longe;
	private final int pano;
	private final Component fala;
	private final List<Galistas.Galeto> galetos;
	private final @Nullable Desenho desenho;
	private final List<Resposta> respostas;
	/** Quantas Rinhas já se fez com esta pessoa e quantas o jogador venceu; −1 = isto não se conta com ela. */
	private final int encontros, vitorias;
	/** O que se ganha vencendo, girando no canto do retrato; vazio = nada de especial. */
	private ItemStack premio = ItemStack.EMPTY;

	private TelaConversa(int entidade, double longe, int pano, Component fala, List<Galistas.Galeto> galetos, @Nullable Desenho desenho, List<Resposta> respostas, int encontros, int vitorias) {
		super(nome(entidade));
		this.entidade = entidade;
		this.longe = longe;
		this.pano = pano;
		this.fala = fala;
		this.galetos = galetos;
		this.desenho = desenho;
		this.respostas = respostas;
		this.encontros = encontros;
		this.vitorias = vitorias;
	}

	/** O galista de passagem, que quer uma Rinha. */
	public static TelaConversa galista(int entidade, List<Galistas.Galeto> galetos) {
		final Component diz = pessoa(entidade) instanceof GalistaEntity g ? g.fala() : null;
		return new TelaConversa(entidade, 11, DE_FORA, diz != null ? diz : Textos.t("galista.desafio.7"), galetos, null, rinha(new Galistas.Responder(entidade, true), new Galistas.Responder(entidade, false)), -1, 0);
	}

	/** O aprendiz de uma vila: cada Rinha é uma pluma embaixo dele. Enquanto ele treina, uma lua para cada noite que falta. */
	public static TelaConversa aprendiz(Aprendizes.Abrir a) {
		final boolean treina = a.falta() > 0;
		final TelaConversa t = new TelaConversa(a.entidade(), 11, DE_FORA, a.fala(), treina ? List.of() : a.galetos(), !treina ? null : (g, x, y) -> {
			for (int i = 0; i < a.falta(); i++)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, NOITE, x + LADO_L / 2 - (a.falta() * (LUA + 8) - 8) / 2 + i * (LUA + 8), y + (MEIO - LUA) / 2, LUA, LUA);
		}, treina ? List.of(new Resposta("ate_logo", "aprendiz.tela.ate_logo", null)) : rinha(new Aprendizes.Responder(a.entidade(), true), new Aprendizes.Responder(a.entidade(), false)), a.encontros(), a.vitorias());
		t.premio = a.premio();
		return t;
	}

	/** Quem cuida do celeiro: o que sumiu e o saco furado, com o rastro que ele deixou. */
	public static TelaConversa celeiro(Trio.Pedido p) {
		return new TelaConversa(p.entidade(), 14, DO_CELEIRO, Textos.t("trio.pedido", Trio.grao(p.estilo())), List.of(), (g, x, y) -> saco(g, p.estilo(), x + (LADO_L - 64) / 2, y - 3),
				List.of(new Resposta("vou", "trio.vou", new Trio.Responder(p.praca(), true)), new Resposta("hoje_nao", "trio.nao", new Trio.Responder(p.praca(), false))), -1, 0);
	}

	private static List<Resposta> rinha(CustomPacketPayload sim, CustomPacketPayload nao) {
		return List.of(new Resposta("aceitar", "galista.tela.aceitar", sim), new Resposta("agora_nao", "galista.tela.agora_nao", nao));
	}

	private static Component nome(int entidade) {
		final LivingEntity p = pessoa(entidade);
		return p == null || p.getCustomName() == null ? Component.empty() : p.getCustomName();
	}

	private static @Nullable LivingEntity pessoa(int entidade) {
		final Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(entidade) instanceof LivingEntity p && !p.isRemoved() ? p : null;
	}

	/** Quantos pontos os galetos (ou o desenho) ocupam entre o balão e os botões. */
	private int meio() {
		return galetos.isEmpty() ? MEIO : galetos.size() * (FICHA_A + 2);
	}

	private int altura() {
		return Math.max(encontros < 0 ? 144 : 162, 16 + BALAO_A + 4 + meio() + 2 + respostas.size() * (BOTAO_A + 2) + 8);
	}

	@Override
	public void tick() {
		final LivingEntity p = pessoa(entidade);
		if (p == null || p instanceof GalistaEntity g && g.bebendo() || minecraft.player == null || p.distanceTo(minecraft.player) > longe)
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), alto = altura(), x = (width - LARGURA) / 2, y = (height - alto) / 2 + 4, fundo = y + alto - 10;
		Terreiro.tabua(g, x, y, LARGURA, alto, false);
		Terreiro.plumagem(g, x + 12, y + 16, RETRATO_L, RETRATO_A, pano);
		final LivingEntity quem = pessoa(entidade);
		if (quem instanceof GalistaEntity galista)
			retrato(g, galista, x + 12, y + 16, mx, my, tick);
		else if (quem instanceof PovoEntity povo)
			gente(g, povo, x + 12, y + 16, RETRATO_L, RETRATO_A, ESCALA, mx, my, tick);
		g.renderOutline(x + 11, y + 15, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		if (!premio.isEmpty())
			premio(g, x + 12 + RETRATO_L - PREMIO + 6, y + 16 + RETRATO_A - PREMIO - 2, mouseX, mouseY);
		if (encontros >= 0)
			plumas(g, x + 12 + (RETRATO_L - (Aprendizes.ENCONTROS - 1) * PLUMA_PASSO - PLUMA_L) / 2, y + 16 + RETRATO_A + 6);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		dizer(g, x + LADO, y + 16);
		final int de = y + 16 + BALAO_A + 4, botoes = fundo - respostas.size() * (BOTAO_A + 2) + 2;
		if (desenho != null)
			desenho.desenhar(g, x + LADO, (de + botoes - MEIO) / 2);
		for (int i = 0; i < galetos.size(); i++)
			ficha(g, galetos.get(i), x + LADO, de + i * (FICHA_A + 2));
		for (int i = 0; i < respostas.size(); i++) {
			final Resposta r = respostas.get(i);
			botao(g, r.nome, x + LADO, botoes + i * (BOTAO_A + 2), LADO_L, BOTAO_A, Textos.s(r.texto), true, mx, my, () -> {
				if (r.manda != null)
					ClientPlayNetworking.send(r.manda);
				onClose();
			});
		}
		toque.contorno(g);
	}

	private void dizer(GuiGraphics g, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, BALAO, x, y, LADO_L, BALAO_A);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, RABO, x - 8, y + 12, 9, 11);
		final List<FormattedCharSequence> linhas = font.split(fala, LADO_L - 14);
		if (linhas.size() * 10 > BALAO_A)
			TESTE_APERTADOS.add(fala.getString() + " (" + linhas.size() * 10 + " > " + BALAO_A + ")");
		int ly = y + (BALAO_A - linhas.size() * 10) / 2 + 1;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, x + 7, ly, TINTA, false);
			ly += 10;
		}
	}

	/** Um galeto dele: o retrato, o nome e o nível. */
	private void ficha(GuiGraphics g, Galistas.Galeto gd, int x, int y) {
		g.fill(x, y, x + LADO_L, y + FICHA_A, 0x66140A04);
		g.renderOutline(x, y, LADO_L, FICHA_A, COR_BORDA_FRACA);
		figura(g, gd.especie(), x + 2, y + 1, FICHA_A - 2, 0xFFFFFFFF);
		final var especie = DadosGaletocraft.get().especie(gd.especie());
		g.drawString(font, especie == null ? gd.especie() : especie.nome(), x + FICHA_A + 4, y + 4, Terreiro.TEXTO, true);
		g.drawString(font, Textos.t("galista.tela.nivel", gd.nivel()), x + FICHA_A + 4, y + 14, Terreiro.SUAVE, true);
	}

	/** O tesouro da vila: ele gira numa plaquinha, e o mouse em cima mostra o que ele faz. */
	private void premio(GuiGraphics g, int x, int y, int mx, int my) {
		g.fill(x, y, x + PREMIO, y + PREMIO, 0xE62A160A);
		g.renderOutline(x, y, PREMIO, PREMIO, 0xFFE3B23C);
		g.renderOutline(x - 1, y - 1, PREMIO + 2, PREMIO + 2, 0xFF4A2A16);
		ItemGirando.desenhar(g, premio, x + 2, y + 2, x + PREMIO - 2, y + PREMIO - 2);
		final String txt = Textos.s("aprendiz.tela.premio");
		final int w = font.width(txt) + 10;
		Terreiro.flamula(g, font, x + PREMIO - w, y - 11, w, 12, 0xFF2F6B3A, txt); // para a esquerda: do outro lado estão os galetos
		if (mx >= x && mx < x + PREMIO && my >= y && my < y + PREMIO)
			g.setTooltipForNextFrame(font, premio, mx, my);
	}

	/** Para o teste automático: o tesouro que está à mostra ("" = nenhum). */
	public String testePremio() {
		return premio.isEmpty() ? "" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(premio.getItem()).getPath();
	}

	/** Uma pluma por Rinha: dourada se o jogador venceu, escura se perdeu, e só a sombra das que ainda vêm. */
	private void plumas(GuiGraphics g, int x, int y) {
		for (int i = 0; i < Aprendizes.ENCONTROS; i++)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, i < vitorias ? PLUMA : SEM_PLUMA, x + i * PLUMA_PASSO, y, PLUMA_L, PLUMA_A, i < encontros ? 0xFFFFFFFF : 0x50FFFFFF);
	}

	/** Ele, do chapéu à cintura, olhando para o mouse. */
	private void retrato(GuiGraphics g, GalistaEntity quem, int x, int y, int mx, int my, float tick) {
		if (!(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof GalistaRenderer.Estado e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 40 - my) / 60f);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.fala = null;
		e.gesto = 0;
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14;
		final Quaternionf camera = new Quaternionf(), pose = new Quaternionf().rotateZ((float) Math.PI);
		// o topo do chapéu fica a uns pixels da moldura, para qualquer altura de pessoa
		final float meio = e.alto - (RETRATO_A / 2f - 6) / ESCALA;
		g.submitEntityRenderState(e, ESCALA, new Vector3f(0, meio, 0), pose, camera, x, y, x + RETRATO_L, y + RETRATO_A);
	}

	/** O saco e o grão que cai do furo, na cor do que aquela vila guarda: um pulinho de cada vez, para o lado de fora. */
	private static void saco(GuiGraphics g, String estilo, int x, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, DO_SACO, x, y, 0, 0, SACO, SACO, 32, 32, 32, 32);
		final int cor = 0xFF000000 | TrioRegras.N.celeiros().get(estilo).cor(), sombra = LivroAntigo.misturar(cor, 0xFF000000, 0.35);
		final int[][] chao = { { 40, 47 }, { 46, 49 }, { 51, 46 }, { 57, 49 }, { 60, 45 }, { 35, 50 } };
		for (int[] p : chao)
			graozinho(g, x + p[0], y + p[1], cor, sombra);
		final float t = System.currentTimeMillis() % 1100 / 1100f;
		graozinho(g, x + 31 + Math.round(16 * t), y + 39 + Math.round(-10 * t + 18 * t * t), cor, sombra);
	}

	private static void graozinho(GuiGraphics g, int x, int y, int cor, int sombra) {
		g.fill(x, y, x + 3, y + 2, cor);
		g.fill(x, y + 2, x + 3, y + 3, sombra);
	}
}
