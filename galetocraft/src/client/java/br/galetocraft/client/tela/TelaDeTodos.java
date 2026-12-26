package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.chefe.DeTodos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

/**
 * A placa de um galeto que é de todos: ele, os rostos de quem está na roda agora, a barra única (que se acerta sozinha enquanto a placa
 * está aberta), a regra numa folha de cordel, o que se ganha e, embaixo, quem do Bando vai.
 */
public class TelaDeTodos extends TelaBase {
	private static final int LARGURA = 324, ALTURA = 206, RETRATO_L = 92, RETRATO_A = 106, COLUNA = 196, BARRA_A = 9, ROSTO = 22, FOLHA_A = 44, VAGA = 36, BOTAO_L = 118, BOTAO_A = 20, PREMIO = 42;
	/** Longe disso a conversa acaba (o servidor aceita até 12 blocos). */
	private static final double LONGE = 11;
	private static final int VIGOR = 0xFFD9482F, VIGOR_CLARO = 0xFFF2795C;

	private final DeTodos.Abrir a;
	private final DeTodos chefe;
	private final String quem;
	private DeTodos.Agora agora;
	/** Quem vai lutar, na ordem em que entra. */
	private final List<UUID> vao = new ArrayList<>();
	private boolean comecou;

	private TelaDeTodos(DeTodos.Abrir a, DeTodos chefe, String quem) {
		super(chefe.nome(quem));
		this.a = a;
		this.chefe = chefe;
		this.quem = quem;
		this.agora = a.agora();
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(DeTodos.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null && ctx.client().level != null && ctx.client().level.getEntity(pacote.entidade()) instanceof GaloEntity g
					&& ChefesNoMundo.de(g) instanceof DeTodos t)
				ctx.client().setScreen(new TelaDeTodos(pacote, t, g.chefe()));
		});
		ClientPlayNetworking.registerGlobalReceiver(DeTodos.Mudou.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen instanceof TelaDeTodos t && t.a.entidade() == pacote.entidade())
				t.agora = pacote.agora();
		});
	}

	@Override
	protected void init() {
		super.init();
		if (!comecou)
			bando().stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).forEach(g -> vao.add(g.id()));
		comecou = true;
	}

	@Override
	public void tick() {
		if (minecraft == null || minecraft.player == null || minecraft.level == null || !(minecraft.level.getEntity(a.entidade()) instanceof GaloEntity g) || g.isRemoved()
				|| g.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	private List<EquipeTreinador.Guardado> bando() {
		return minecraft == null || minecraft.player == null ? List.of() : minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe();
	}

	private void alternar(EquipeTreinador.Guardado g) {
		if (!vao.remove(g.id()) && vao.size() < GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
			vao.add(g.id());
	}

	/** A roda enche e esvazia com a placa aberta; o resto só muda quando se abre de novo. */
	private DeTodos.Impede impede() {
		if (a.impede() != DeTodos.Impede.NADA && a.impede() != DeTodos.Impede.CHEIO)
			return a.impede();
		return agora.dentro().size() >= a.cabem() ? DeTodos.Impede.CHEIO : DeTodos.Impede.NADA;
	}

	private void lutar() {
		ClientPlayNetworking.send(new DeTodos.Entrar(a.entidade(), List.copyOf(vao)));
		onClose();
	}

	/** Para o teste automático: quem vai. */
	public List<UUID> testeVao() {
		return List.copyOf(vao);
	}

	/** Para o teste automático: o que a placa mostra agora. */
	public DeTodos.Agora testeAgora() {
		return agora;
	}

	public DeTodos.Impede testeImpede() {
		return impede();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4;
		final int lado = x + 14, coluna = x + LARGURA - 14 - COLUNA, baixo = y + ALTURA - 12;
		final List<String> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, lado, y + 18, RETRATO_L, RETRATO_A, 0xFF1F3A2A);
		modelo(g, especie(), lado, y + 18, lado + RETRATO_L, y + 18 + RETRATO_A, mx, my);
		g.renderOutline(lado - 1, y + 17, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		premio(g, lado, y + 18 + RETRATO_A + 6, mx, my, dica);

		rostos(g, coluna, y + 17, mx, my, dica);
		vigor(g, coluna, y + 44, mx, my, dica);
		final DeTodos.Impede impede = impede();
		regra(g, coluna, y + 72, impede);

		final String luta = Textos.s("cadeira.tela.quem");
		final int vagas = baixo - BOTAO_A - 5 - VAGA;
		g.drawString(font, luta, coluna, vagas - 11, Terreiro.TEXTO, true);
		g.drawString(font, Textos.s("cadeira.tela.quantos", vao.size(), GerenciadorRinhas.TAMANHO_EQUIPE_RINHA), coluna + 6 + font.width(luta), vagas - 11, Terreiro.DOURADO, true);
		final List<EquipeTreinador.Guardado> bando = bando();
		for (int i = 0; i < bando.size(); i++)
			vaga(g, bando.get(i), i, coluna + i * (VAGA + 4), vagas, mx, my, dica);
		final boolean pode = impede == DeTodos.Impede.NADA && !vao.isEmpty();
		botao(g, "lutar", coluna, baixo - BOTAO_A, BOTAO_L, BOTAO_A, Textos.s(agora.dentro().isEmpty() ? "todos.tela.lutar" : "todos.tela.junto"), pode, mx, my, this::lutar);
		if (!pode && toque.ler("lutar", coluna, baixo - BOTAO_A, BOTAO_L, BOTAO_A, mx, my))
			dica.add(impede == DeTodos.Impede.NADA ? Textos.s("cadeira.tela.escolha") : impede.frase(chefe.textos()).getString());
		botao(g, "agora_nao", coluna + BOTAO_L + 4, baixo - BOTAO_A, COLUNA - BOTAO_L - 4, BOTAO_A, Textos.s("galista.tela.agora_nao"), true, mx, my, this::onClose);
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> l = new ArrayList<>();
			dica.forEach(d -> l.addAll(font.split(Component.literal(d), 190)));
			Terreiro.dica(g, font, l, mx, my);
		}
	}

	private String especie() {
		return quem.substring(quem.indexOf(':') + 1);
	}

	/** Um lugar por roda que cabe aqui, com o rosto de quem está nela. Do lado, até quando ele fica. */
	private void rostos(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		for (int i = 0; i < a.cabem(); i++) {
			final int rx = x + i * (ROSTO + 4);
			g.fill(rx, y, rx + ROSTO, y + ROSTO, 0x90140A04);
			if (i < agora.dentro().size())
				PlayerFaceRenderer.draw(g, pele(agora.dentro().get(i).quem()), rx + 3, y + 3, ROSTO - 6);
			else { // um lugar vago: a sombra de alguém
				g.fill(rx + 7, y + 4, rx + 15, y + 11, 0x40FFF0D8);
				g.fill(rx + 4, y + 13, rx + 18, y + ROSTO - 1, 0x40FFF0D8);
			}
			g.renderOutline(rx, y, ROSTO, ROSTO, i < agora.dentro().size() ? Terreiro.DOURADO : COR_BORDA_FRACA);
		}
		final int largo = a.cabem() * (ROSTO + 4) - 4, tx = x + largo + 7;
		g.drawString(font, Textos.t("todos.tela.roda", agora.dentro().size(), a.cabem()), tx, y + 2, Terreiro.TEXTO, true);
		g.drawString(font, a.falta() == 1 ? Textos.t(chefe.textos() + ".tela.falta.um") : Textos.t(chefe.textos() + ".tela.falta", a.falta()), tx, y + 13, Terreiro.SUAVE, true);
		if (toque.ler("roda", x, y, largo, ROSTO, mx, my)) {
			if (!agora.dentro().isEmpty())
				dica.add(String.join(", ", agora.dentro().stream().map(DeTodos.Rosto::nome).toList()));
			dica.add(Textos.s("todos.tela.torcida"));
		}
	}

	private PlayerSkin pele(UUID id) {
		final PlayerInfo i = minecraft == null || minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
		return i == null ? DefaultPlayerSkin.get(id) : i.getSkin();
	}

	/** A barra que é de todos. */
	private void vigor(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final int by = y + 11, cheio = agora.inteiro() <= 0 ? 0 : Math.round(COLUNA * Math.clamp(agora.resta() / agora.inteiro(), 0, 1));
		g.drawString(font, Textos.t("todos.tela.barra"), x, y, Terreiro.TEXTO, true);
		g.fill(x - 1, by, x + COLUNA + 1, by + BARRA_A + 2, 0xFF1D0F08);
		g.fill(x, by + 1, x + cheio, by + 1 + BARRA_A, VIGOR);
		g.fill(x, by + 1, x + cheio, by + 3, VIGOR_CLARO);
		if (toque.ler("vigor", x - 1, y - 1, COLUNA + 2, BARRA_A + 15, mx, my))
			dica.add(Textos.s(chefe.textos() + ".tela.barra"));
	}

	/** A regra numa folha de cordel; quando não dá para entrar, o porquê. */
	private void regra(GuiGraphics g, int x, int y, DeTodos.Impede impede) {
		g.fill(x + 1, y + 2, x + COLUNA + 1, y + FOLHA_A + 2, 0x60000000);
		g.fill(x, y, x + COLUNA, y + FOLHA_A, 0xFFFBF0D2);
		g.renderOutline(x + 2, y + 2, COLUNA - 4, FOLHA_A - 4, LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, 0.6));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/lugar_chefe"), x + 8, y + 6, 30, 32);
		final boolean livre = impede == DeTodos.Impede.NADA;
		final List<FormattedCharSequence> l = font.split(livre ? Textos.t(chefe.textos() + ".tela.regra") : impede.frase(chefe.textos()), COLUNA - 52);
		int ly = y + (FOLHA_A - l.size() * 9) / 2 + 1;
		for (FormattedCharSequence f : l) {
			g.drawString(font, f, x + 45, ly, livre ? LivroAntigo.TINTA : LivroAntigo.TINTA_VERMELHA, false);
			ly += 9;
		}
	}

	/** O que se ganha: o desenho do estandarte (com um visto, se já é da pessoa), o que vem junto, e o nome na placa da vila. */
	private void premio(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final String trofeu = chefe.trofeu(quem), id = chefe.premio(quem);
		final boolean tem = minecraft != null && minecraft.player != null && Trofeus.tem(minecraft.player, trofeu);
		final int px = x + RETRATO_L - PREMIO;
		for (int cx : new int[] { x, px }) {
			g.fill(cx, y, cx + PREMIO, y + PREMIO, 0xFF8A6A48);
			g.renderOutline(cx, y, PREMIO, PREMIO, tem && cx == x ? COR_BORDA_FRACA : Terreiro.DOURADO);
		}
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/item/estandarte/" + trofeu + ".png"), x + 5, y + 5, 0, 0, 32, 32, 32, 32, 32, 32, -1);
		if (tem)
			g.drawString(font, "✔", x + PREMIO - 8, y + 1, 0xFF9CE07A, true);
		final ItemStack item = id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)));
		if (item.isEmpty())
			g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("ruina/tigela"), px + 5, y + 5, 32, 32);
		else {
			g.pose().pushMatrix();
			g.pose().translate(px + 5, y + 5);
			g.pose().scale(2, 2);
			g.renderItem(item, 0, 0);
			g.pose().popMatrix();
		}
		if (toque.ler("premio", x, y, PREMIO, PREMIO, mx, my))
			dica.add(Textos.s(tem ? "todos.tela.premio.tem" : "todos.tela.premio"));
		if (toque.ler("prenda", px, y, PREMIO, PREMIO, mx, my))
			dica.add(item.isEmpty() ? Textos.s("todos.tela.prato") : item.getHoverName().getString());
		final Component mais = Textos.t("todos.tela.placa");
		g.drawString(font, mais, x + (RETRATO_L - font.width(mais)) / 2, y + PREMIO + 5, Terreiro.SUAVE, true);
	}

	private void vaga(GuiGraphics g, EquipeTreinador.Guardado gd, int i, int x, int y, int mx, int my, List<String> dica) {
		final int ordem = vao.indexOf(gd.id());
		final boolean cheio = ordem < 0 && vao.size() >= GerenciadorRinhas.TAMANHO_EQUIPE_RINHA;
		final boolean sobre = cheio ? toque.ler("galeto" + i, x, y, VAGA, VAGA, mx, my) : toque.por("galeto" + i, x, y, VAGA, VAGA, mx, my, () -> alternar(gd));
		g.fill(x, y, x + VAGA, y + VAGA, ordem >= 0 ? 0x90704A1C : sobre ? 0x80563721 : 0x66140A04);
		figura(g, gd.especie(), x + 3, y + 3, VAGA - 6, ordem >= 0 || sobre ? 0xFFFFFFFF : 0xFFB8A898);
		g.renderOutline(x, y, VAGA, VAGA, ordem >= 0 ? Terreiro.DOURADO : COR_BORDA_FRACA);
		if (ordem >= 0) {
			g.fill(x + VAGA - 11, y + VAGA - 12, x + VAGA - 1, y + VAGA - 1, Terreiro.PANO_VERMELHO);
			g.drawString(font, String.valueOf(ordem + 1), x + VAGA - 8, y + VAGA - 10, 0xFFFFF0D8, false);
		}
		if (!sobre)
			return;
		dica.add(Textos.s("cadeira.tela.galeto", Apelidos.nome(Textos.Lingua.daTela(), gd), gd.individuo().sexo().simbolo, gd.individuo().nivel()));
		final var especie = DadosGaletocraft.get().especie(gd.especie());
		if (especie != null)
			dica.add(String.join(" · ", especie.elementos().stream().map(e -> e.nome(Textos.Lingua.daTela())).toList()));
		if (cheio)
			dica.add(Textos.s("cadeira.barra.cheio", vao.size()));
	}
}
