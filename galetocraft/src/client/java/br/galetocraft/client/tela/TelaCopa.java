package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.AoSair;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Chave;
import br.galetocraft.desafio.Copa;
import br.galetocraft.desafio.Copa.Acao;
import br.galetocraft.desafio.Copa.Vista;
import br.galetocraft.desafio.CopaRegras;
import br.galetocraft.desafio.Ficha;
import br.galetocraft.desafio.TacaBlock;
import br.galetocraft.desafio.TrioDaEscada;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A Copa dos Espantalhos. Na folha da chave, os rostos andam para o meio conforme vencem, com o mote de cada fase entre eles, e embaixo fica
 * quem vem agora (ou quem estiver aceso). Dali se passa para a folha do time; e, quando há um prêmio a escolher, ele vem primeiro.
 */
public final class TelaCopa extends TelaDeTrio {
	private static final int MARGEM = 12, LARGO = LARGURA - 2 * MARGEM, CARA = 30, VAO = 18, MEIO = 71, FICHA_Y = 148, FICHA_A = 44, RETRATO_L = 62;
	/** O meio de cada rosto, de cima para baixo, em cada fase: quatro, dois e um de cada lado. */
	private static final int[][] ALTOS = { { 15, 47, 95, 127 }, { 31, 111 }, { MEIO } };
	private static final int PASSOU = 0xFFFFC23D, CAIU = 0x52FFFFFF, FUNDO = 0xFF3A2519, MEU = 0xFF2F6B3A, VISTO = 0xFF9CE07A;
	/** Longe disso a chave se fecha. */
	private static final double LONGE = 7.5;
	private static final Identifier CHAPEU = GaletocraftMod.id("textures/item/chapeu_de_palha.png");

	private enum Folha { CHAVE, TIME, PREMIO }

	/** A chave que se abre sozinha depois de uma luta, à espera da hora ({@link Sossego}). */
	private static Copa.@Nullable Abrir esperando;

	private Copa.Abrir a;
	private Chave chave;
	private Folha folha;
	/** Quem vem na próxima luta, de corpo inteiro. */
	private @Nullable PovoEntity rival;

	public TelaCopa(Copa.Abrir a) {
		super(Textos.t("copa.nome"));
		receber(a);
	}

	private void receber(Copa.Abrir nova) {
		a = nova;
		chave = nova.chave();
		folha = nova.escolha().isEmpty() ? Folha.CHAVE : Folha.PREMIO;
		rival = null;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Copa.Abrir.TIPO, (pacote, ctx) -> {
			esperando = null;
			if (ctx.client().screen instanceof TelaCopa aberta)
				aberta.receber(pacote);
			else if (pacote.voltou())
				esperando = pacote;
			else if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaCopa(pacote));
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (esperando == null || !Sossego.agora())
				return;
			final Copa.Abrir a = esperando;
			esperando = null;
			if (perto(mc, a))
				mc.setScreen(new TelaCopa(a));
		});
		AoSair.registrar(() -> esperando = null);
	}

	private static boolean perto(Minecraft mc, Copa.Abrir a) {
		return mc.player != null && mc.player.isAlive() && mc.player.position().distanceTo(a.onde().getBottomCenter()) <= LONGE;
	}

	@Override
	public void tick() {
		super.tick();
		if (!perto(minecraft, a))
			fechar();
	}

	@Override
	boolean dentro() {
		return folha == Folha.TIME;
	}

	/** A escolha do time fica dentro da chave: sair dela é voltar à chave. */
	@Override
	public void onClose() {
		if (dentro())
			folha = Folha.CHAVE;
		else
			fechar();
	}

	/** Sai de tudo de uma vez: a luta vai começar, ou a pessoa foi para longe. */
	private void fechar() {
		super.onClose();
	}

	private void fazer(Acao acao, int qual) {
		ClientPlayNetworking.send(new Copa.Fazer(a.onde(), acao, qual, acao == Acao.LUTAR ? vao().stream().map(Guardado::id).toList() : List.of()));
		if (acao == Acao.LUTAR)
			fechar();
	}

	/** Para o teste automático. */
	public String testeFolha() {
		return folha.name();
	}

	public Copa.Abrir testeCopa() {
		return a;
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		final List<FormattedCharSequence> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final String titulo = switch (folha) {
			case CHAVE -> {
				chave(g, x + MARGEM, y + 13, mx, my, dica);
				yield title.getString();
			}
			case TIME -> {
				time(g, x, y, mx, my, tick, dica);
				yield Textos.s("copa.tela.contra", fase(chave.vencidas()), a.vagas().get(chave.adversario()).nome());
			}
			case PREMIO -> {
				premios(g, x + MARGEM, y + 22, mx, my, dica);
				yield Textos.s("copa.tela.premio");
			}
		};
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 8, titulo, Terreiro.PANO_VERMELHO);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void dizer(List<FormattedCharSequence> dica, Component texto) {
		dica.addAll(font.split(texto, 190));
	}

	private static String fase(int f) {
		return Textos.s("copa.fase." + (f < Chave.FASES ? Chave.NOMES.get(f) : "taca"));
	}

	// ---- a chave ----

	private void chave(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		int aceso = Chave.FALTA;
		// primeiro os traços apagados, para os de quem passou ficarem por cima
		for (boolean passou : new boolean[] { false, true })
			for (int luta = 0; luta < Chave.LUTAS; luta++)
				tracos(g, x, y, luta, passou);
		for (int f = 0; f < Chave.FASES; f++) {
			final int fx = f, vezes = f == 2 ? 1 : 2;
			for (int lado = 0; lado < vezes; lado++) {
				final int ix = f == 2 ? x + LARGO / 2 - 8 : x + (lado == 0 ? f * (CARA + VAO) + CARA / 2 - 8 : LARGO - f * (CARA + VAO) - CARA / 2 - 8), iy = y + MEIO - 8;
				if (f == chave.vencidas() && chave.viva())
					g.fill(ix - 2, iy - 1, ix + 18, iy + 17, 0x90B07A1E);
				PlaquinhaDoMote.icone(g, a.motes().get(f).id(), null, ix, iy, 1);
				if (toque.ler("mote" + f + (lado == 0 ? "" : "b"), ix - 1, iy - 1, 18, 18, mx, my)) {
					final Mote m = a.motes().get(fx);
					dizer(dica, Component.literal(fase(fx) + ": " + m.nome(Textos.Lingua.daTela(), null)));
					dizer(dica, Component.literal(m.regra(Textos.Lingua.daTela(), null)));
				}
			}
		}
		for (int f = 0; f < Chave.FASES; f++)
			for (int lado = 0; lado < 2; lado++)
				for (int i = 0; i < ALTOS[f].length; i++) {
					final int luta = f == 0 ? 2 * lado + i / 2 : f == 1 ? 4 + lado : 6;
					final int vaga = f == 0 ? 4 * lado + i : chave.venceu().get(f == 1 ? 2 * lado + i : 4 + lado), cx = x + (lado == 0 ? f * (CARA + VAO) : LARGO - f * (CARA + VAO) - CARA), cy = y + ALTOS[f][i] - CARA / 2;
					if (rosto(g, "vaga" + f + lado + i, vaga, cx, cy, vaga != Chave.FALTA && chave.venceu().get(luta) != Chave.FALTA && chave.venceu().get(luta) != vaga, mx, my))
						aceso = vaga;
				}
		if (meio(g, x + LARGO / 2, y, mx, my, dica))
			aceso = chave.campeao();
		ficha(g, x, y + FICHA_Y, aceso != Chave.FALTA ? aceso : chave.viva() ? chave.adversario() : Math.max(0, chave.campeao()), mx, my);
	}

	/** Os dois traços de uma luta até a seguinte: só os de quem passou, ou só os outros. */
	private void tracos(GuiGraphics g, int x, int y, int luta, boolean passou) {
		final int f = Chave.fase(luta), lado = luta < 4 ? luta / 2 : luta < 6 ? luta - 4 : 0;
		if (f == 2) { // os dois da final vão direto ao mote dela, e dali para cima
			for (int l = 0; l < 2; l++) {
				final int finalista = chave.venceu().get(4 + l);
				if (passou != (finalista != Chave.FALTA && finalista == chave.campeao()))
					continue;
				final int de = x + 2 * (CARA + VAO) + CARA, ate = x + LARGO / 2 - 10;
				traco(g, l == 0 ? de : x + LARGO - (ate - x), y + MEIO, l == 0 ? ate : x + LARGO - (de - x), y + MEIO, passou);
			}
			if (passou == (chave.campeao() != Chave.FALTA))
				traco(g, x + LARGO / 2, y + 44, x + LARGO / 2, y + MEIO - 9, passou);
			return;
		}
		final int linha = f == 0 ? luta % 2 : 0, ate = ALTOS[f + 1][linha];
		final int[] quem = chave.lados(luta);
		for (int i = 0; i < 2; i++) {
			if (passou != (quem[i] != Chave.FALTA && chave.venceu().get(luta) == quem[i]))
				continue;
			final int de = ALTOS[f][2 * linha + i], perto = f * (CARA + VAO) + CARA, vira = perto + VAO / 2, longe = perto + VAO;
			final int x1 = lado == 0 ? x + perto : x + LARGO - perto, x2 = lado == 0 ? x + vira : x + LARGO - vira, x3 = lado == 0 ? x + longe : x + LARGO - longe;
			traco(g, x1, y + de, x2, y + de, passou);
			traco(g, x2, y + de, x2, y + ate, passou);
			traco(g, x2, y + ate, x3, y + ate, passou);
		}
	}

	private static void traco(GuiGraphics g, int x1, int y1, int x2, int y2, boolean passou) {
		g.fill(Math.min(x1, x2) - 1, Math.min(y1, y2) - 1, Math.max(x1, x2) + 1, Math.max(y1, y2) + 1, passou ? PASSOU : COR_BORDA_FRACA);
	}

	/** O rosto de quem está numa vaga, ou um lugar vazio. Devolve se está aceso. */
	private boolean rosto(GuiGraphics g, String nome, int vaga, int x, int y, boolean caiu, int mx, int my) {
		if (vaga == Chave.FALTA) {
			g.fill(x, y, x + CARA, y + CARA, 0xFF1D110A);
			g.renderOutline(x, y, CARA, CARA, COR_BORDA_FRACA);
			return false;
		}
		final boolean sobre = nome != null && toque.ler(nome, x, y, CARA, CARA, mx, my);
		// quem caiu fica desbotado na madeira; escurecido, ele pareceria alguém de pele escura
		g.fill(x, y, x + CARA, y + CARA, sobre ? COR_CARTAO_SOBRE : caiu ? (vaga == 0 ? 0x502F6B3A : 0) : vaga == 0 ? MEU : FUNDO);
		cara(g, a.vagas().get(vaga), vaga, x, y, caiu ? CAIU : 0xFFFFFFFF);
		g.renderOutline(x, y, CARA, CARA, sobre || vaga == 0 && !caiu ? COR_BORDA : COR_BORDA_FRACA);
		return sobre;
	}

	/** Só o rosto, em 30 por 30: o da pele de quem é gente de verdade (as cópias com um chapéu de palha), ou o do corpo de quem é das vilas. */
	private void cara(GuiGraphics g, Vista v, int vaga, int x, int y, int cor) {
		if (v.amigo().isPresent()) {
			PlayerFaceRenderer.draw(g, pele(v.amigo().get()), x + 3, y + (vaga == 0 ? 3 : 5), 24, cor);
			if (vaga != 0)
				g.blit(RenderPipelines.GUI_TEXTURED, CHAPEU, x - 1, y - 11, 0, 0, 32, 32, 32, 32, cor);
			return;
		}
		final String corpo = v.cara().isEmpty() ? "morador_" + v.corpo() : v.cara().substring(v.cara().indexOf('/') + 1);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/gui/rosto/" + corpo + ".png"), x, y, 1, 1, CARA, CARA, 32, 32, cor);
	}

	private PlayerSkin pele(UUID id) {
		final PlayerInfo i = minecraft == null || minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
		return i == null ? DefaultPlayerSkin.get(id) : i.getSkin();
	}

	/** Entre os dois finalistas: a taça (ou quem a levou) e o que cada fase paga. Devolve se o campeão está aceso. */
	private boolean meio(GuiGraphics g, int cx, int y, int mx, int my, List<FormattedCharSequence> dica) {
		boolean aceso = false;
		if (chave.campeao() != Chave.FALTA) {
			g.fill(cx - 19, y + 6, cx + 19, y + 44, 0xFFB07A1E);
			aceso = rosto(g, "campeao", chave.campeao(), cx - 15, y + 10, false, mx, my);
			g.renderItem(new ItemStack(TacaBlock.TACA), cx + 9, y + 32);
		} else {
			g.pose().pushMatrix();
			g.pose().translate(cx - 20, y + 3);
			g.pose().scale(2.5f, 2.5f);
			g.renderItem(new ItemStack(TacaBlock.TACA), 0, 0);
			g.pose().popMatrix();
			if (toque.ler("taca", cx - 20, y + 3, 40, 40, mx, my)) {
				dizer(dica, Textos.t("copa.tela.como"));
				if (a.titulos() > 0)
					dizer(dica, Textos.conta("copa.tela.titulos", a.titulos()));
			}
		}
		final int[] quais = { Copa.SEMIFINAL, Copa.VICE, Copa.CAMPEAO };
		final ItemStack[] coisas = { item(Povos.todos().getFirst().prato().id(), CopaRegras.N.premios().get("semifinal").get("prato")), item("pena_cafune", 1), new ItemStack(TacaBlock.TACA) };
		final String titulo = Textos.s("copa.tela.premios");
		g.drawString(font, titulo, cx - font.width(titulo) / 2, y + 97, Terreiro.DOURADO, true);
		for (int i = 0; i < quais.length; i++) {
			final int px = cx - 43 + i * 30, py = y + 109;
			final boolean levou = (a.levou() & quais[i]) != 0;
			g.fill(px, py, px + 26, py + 26, 0x90140A04);
			g.renderItem(coisas[i], px + 5, py + 5);
			g.renderItemDecorations(font, coisas[i], px + 5, py + 5);
			g.renderOutline(px, py, 26, 26, COR_BORDA_FRACA);
			if (levou) {
				g.fill(px + 1, py + 1, px + 25, py + 25, 0x90140A04);
				g.drawString(font, "✔", px + 17, py + 2, VISTO, true);
			}
			if (toque.ler("premio" + i, px, py, 26, 26, mx, my)) {
				final String qual = i == 0 ? "semifinal" : i == 1 ? "vice" : "campeao";
				dizer(dica, i == 2 ? Textos.t("copa.tela.premio." + qual) : Textos.t("copa.tela.premio." + qual, CopaRegras.N.premios().get(qual).get("prato")));
				dizer(dica, levou ? Textos.conta("copa.tela.volta", a.faltam()) : Textos.t("copa.tela.semana"));
			}
		}
		return aceso;
	}

	private static ItemStack item(String id, int quantos) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)), quantos);
	}

	/** Embaixo: até onde esta pessoa foi, quem ela é, os três dela e o botão. */
	private void ficha(GuiGraphics g, int x, int y, int vaga, int mx, int my) {
		final Vista v = a.vagas().get(vaga);
		final boolean eu = vaga == 0;
		g.fill(x, y, x + LARGO, y + FICHA_A, 0x66140A04);
		g.renderOutline(x, y, LARGO, FICHA_A, COR_BORDA_FRACA);
		rosto(g, null, vaga, x + 7, y + 7, false, mx, my);
		final int tx = x + 44;
		final int venceu = (int) chave.venceu().stream().filter(q -> q == vaga).count();
		g.drawString(font, fase(venceu), tx, y + 7, Terreiro.DOURADO, true);
		g.drawString(font, font.plainSubstrByWidth(v.nome(), 112), tx, y + 18, Terreiro.TEXTO, true);
		final Component de = eu ? a.titulos() == 0 ? Component.empty() : Textos.conta("copa.tela.titulos", a.titulos())
				: v.amigo().isPresent() ? Textos.t("copa.tela.copia") : Pessoa.povo(v.cara()).isEmpty() ? Component.empty() : Textos.t("povo." + Pessoa.povo(v.cara()));
		g.drawString(font, de, tx, y + 29, Terreiro.SUAVE, true);
		final List<String> trio = eu ? vao().stream().map(Guardado::especie).toList() : v.trio().stream().map(Ficha::especie).toList();
		for (int i = 0; i < trio.size(); i++)
			figura(g, trio.get(i), x + 160 + i * 34, y + 6, 32, 0xFFFFFFFF);
		if (chave.viva())
			botao(g, "time", x + LARGO - 90, y + 12, 82, 20, Textos.s("copa.tela.time"), chave.adversario() != Chave.FALTA, mx, my, () -> folha = Folha.TIME);
		else
			botao(g, "nova", x + LARGO - 90, y + 12, 82, 20, Textos.s("copa.tela.nova"), true, mx, my, () -> fazer(Acao.NOVA, 0));
	}

	// ---- quem vai ----

	private void time(GuiGraphics g, int x, int y, int mx, int my, float tick, List<FormattedCharSequence> dica) {
		final Vista ele = a.vagas().get(chave.adversario());
		if (rival == null) {
			rival = new PovoEntity(PovoEntity.TIPO, minecraft.level);
			rival.definir(new Pessoa(Oficio.MORADOR, ele.corpo(), ele.cara(), Component.literal(ele.nome())));
		}
		Terreiro.plumagem(g, x + 14, y + 14, RETRATO_L, CARTA_A, 0xFF5A2A20);
		gente(g, rival, x + 14, y + 14, RETRATO_L, CARTA_A, 48, mx, my, tick);
		g.renderOutline(x + 13, y + 13, RETRATO_L + 2, CARTA_A + 2, COR_BORDA_FRACA);
		final List<Especie> trio = ele.trio().stream().map(f -> DadosGaletocraft.get().especie(f.especie())).toList();
		final Guardado olhado = escolha(g, trio, mx, my);
		final Mote m = a.motes().get(chave.vencidas());
		final int ly = vagaY() + VAGA + 4;
		PlaquinhaDoMote.icone(g, m.id(), null, vagaX(0), ly, 1);
		if (!vao().isEmpty())
			g.drawString(font, Textos.t("copa.tela.nivel", TrioDaEscada.nivel(vao())), vagaX(0) + 20, ly + 4, Terreiro.SUAVE, true);
		if (toque.ler("mote", vagaX(0), ly, 3 * VAGA + 4, 17, mx, my)) {
			dizer(dica, Component.literal(m.nome(Textos.Lingua.daTela(), null)));
			dizer(dica, Component.literal(m.regra(Textos.Lingua.daTela(), null)));
			dizer(dica, Textos.t("copa.tela.nivel.dica"));
		}
		botao(g, "lutar", vagaX(0), botaoY(), 60, 20, Textos.s("noite.tela.lutar"), !vao().isEmpty(), mx, my, () -> fazer(Acao.LUTAR, 0));
		botao(g, "voltar", vagaX(0) + 63, botaoY(), 40, 20, Textos.s("velho.tela.voltar"), true, mx, my, () -> folha = Folha.CHAVE);
		if (olhado != null)
			dica.addAll(dica(olhado, trio, 0));
	}

	// ---- o prêmio de escolher ----

	private void premios(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final int n = a.escolha().size(), vao = 13, de = x + (LARGO - n * PRESENTE_L - (n - 1) * vao) / 2;
		for (int i = 0; i < n; i++) {
			final ItemStack s = a.escolha().get(i);
			final int qual = i;
			if (presente(g, i, s, s.getHoverName(), de + i * (PRESENTE_L + vao), y, mx, my, () -> fazer(Acao.LEVAR, qual)))
				getTooltipFromItem(minecraft, s).forEach(t -> dizer(dica, t));
		}
		g.drawCenteredString(font, Textos.s("copa.tela.escolha"), x + LARGO / 2, y + PRESENTE_A + 14, Terreiro.SUAVE);
	}
}
