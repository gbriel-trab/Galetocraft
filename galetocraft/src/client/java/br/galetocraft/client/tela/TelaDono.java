package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.Donos;
import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A placa de um Dono do Pedaço: ele, o Vigor dele em pedaços (um por galeto que ele vale) com o amigo que vem na metade, a regra daquele
 * pedaço numa folha de cordel, o desenho que se ganha e, embaixo, quem do Bando luta.
 */
public class TelaDono extends TelaBase {
	private static final int LARGURA = 324, ALTURA = 206, RETRATO_L = 92, RETRATO_A = 106, COLUNA = 196, BARRA_A = 9, AMIGO = 26, FOLHA_A = 46, VAGA = 36, BOTAO_L = 118, BOTAO_A = 20,
			PREMIO = 42;
	/** Longe disso a conversa acaba (o servidor aceita até 12 blocos). */
	private static final double LONGE = 11;
	private static final int VIGOR = 0xFFD9482F, VIGOR_CLARO = 0xFFF2795C;

	private final Donos.Abrir a;
	private final DonosRegras.Dono dono;
	/** Quem vai lutar, na ordem em que entra. */
	private final List<UUID> vao = new ArrayList<>();
	private boolean comecou;

	public TelaDono(Donos.Abrir a) {
		super(Textos.t("dono.tela.quem", DonosRegras.N.dono(a.quem()).nome(), DonosRegras.N.dono(a.quem()).nivel()));
		this.a = a;
		this.dono = DonosRegras.N.dono(a.quem());
	}

	@Override
	protected void init() {
		super.init();
		if (!comecou)
			bando().stream().limit(Mote.quantos(dono.mote())).forEach(g -> vao.add(g.id()));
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
		if (!vao.remove(g.id()) && vao.size() < Mote.quantos(dono.mote()))
			vao.add(g.id());
	}

	private void lutar() {
		ClientPlayNetworking.send(new Donos.Lutar(a.entidade(), List.copyOf(vao)));
		onClose();
	}

	/** Para o teste automático: quem vai. */
	public List<UUID> testeVao() {
		return List.copyOf(vao);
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
		modelo(g, dono.especie(), lado, y + 18, lado + RETRATO_L, y + 18 + RETRATO_A, mx, my);
		g.renderOutline(lado - 1, y + 17, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		premio(g, lado, y + 18 + RETRATO_A + 6, mx, my, dica);

		g.drawString(font, Textos.t("dono.quer_dizer." + dono.especie()), coluna, y + 17, Terreiro.SUAVE, true);
		vigor(g, coluna, y + 31, mx, my, dica);
		regra(g, coluna, y + 70);

		final String quem = Textos.s("cadeira.tela.quem");
		final int vagas = baixo - BOTAO_A - 5 - VAGA;
		g.drawString(font, quem, coluna, vagas - 11, Terreiro.TEXTO, true);
		g.drawString(font, Textos.s("cadeira.tela.quantos", vao.size(), Mote.quantos(dono.mote())), coluna + 6 + font.width(quem), vagas - 11, Terreiro.DOURADO, true);
		final List<EquipeTreinador.Guardado> bando = bando();
		for (int i = 0; i < bando.size(); i++)
			vaga(g, bando.get(i), i, coluna + i * (VAGA + 4), vagas, mx, my, dica);
		botao(g, "lutar", coluna, baixo - BOTAO_A, BOTAO_L, BOTAO_A, Textos.s("dono.tela.lutar"), !vao.isEmpty(), mx, my, this::lutar);
		if (vao.isEmpty() && toque.ler("lutar", coluna, baixo - BOTAO_A, BOTAO_L, BOTAO_A, mx, my))
			dica.add(Textos.s("cadeira.tela.escolha"));
		botao(g, "agora_nao", coluna + BOTAO_L + 4, baixo - BOTAO_A, COLUNA - BOTAO_L - 4, BOTAO_A, Textos.s("galista.tela.agora_nao"), true, mx, my, this::onClose);
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> l = new ArrayList<>();
			dica.forEach(d -> l.addAll(font.split(Component.literal(d), 190)));
			Terreiro.dica(g, font, l, mx, my);
		}
	}

	/** Quanto Vigor ele tem: um pedaço de barra por galeto. O amigo dele está onde a barra se parte em duas. */
	private void vigor(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final int pedacos = (int) Math.round(dono.vigor()), meio = x + COLUNA / 2, by = y + 12;
		g.drawString(font, Textos.t("dono.tela.vigor", pedacos), x, y - 2, Terreiro.TEXTO, true);
		g.fill(x - 1, by, x + COLUNA + 1, by + BARRA_A + 2, 0xFF1D0F08);
		for (int i = 0; i < pedacos; i++) {
			final int de = x + i * COLUNA / pedacos, ate = x + (i + 1) * COLUNA / pedacos - (i + 1 < pedacos ? 1 : 0);
			g.fill(de, by + 1, ate, by + 1 + BARRA_A, VIGOR);
			g.fill(de, by + 1, ate, by + 3, VIGOR_CLARO);
		}
		final int ax = meio - AMIGO / 2, ay = by - 3;
		Terreiro.placa(g, ax - 2, ay - 1, AMIGO + 4, AMIGO + 2, true, true);
		figura(g, dono.ajudante(), ax, ay, AMIGO, 0xFFFFFFFF);
		if (toque.ler("vigor", x - 1, y - 2, COLUNA + 2, AMIGO + 12, mx, my))
			dica.add(Textos.s(dono.mote() == Mote.SEM_TROCA ? "dono.tela.ajuda.so_ele" : "dono.tela.ajuda"));
	}

	/** A regra deste pedaço, numa folha de cordel pregada na placa. */
	private void regra(GuiGraphics g, int x, int y) {
		final Textos.Lingua l = Textos.Lingua.daTela();
		g.fill(x + 1, y + 2, x + COLUNA + 1, y + FOLHA_A + 2, 0x60000000);
		g.fill(x, y, x + COLUNA, y + FOLHA_A, 0xFFFBF0D2);
		g.renderOutline(x + 2, y + 2, COLUNA - 4, FOLHA_A - 4, LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, 0.6));
		PlaquinhaDoMote.icone(g, dono.mote().id(), null, x + 7, y + 7, 2);
		g.drawString(font, dono.mote().nome(l, null), x + 45, y + 7, LivroAntigo.TINTA, false);
		int ly = y + 19;
		for (FormattedCharSequence f : font.split(Component.literal(dono.mote().regra(l, null)), COLUNA - 51)) {
			g.drawString(font, f, x + 45, ly, LivroAntigo.TINTA_VERMELHA, false);
			ly += 9;
		}
	}

	/** O desenho que ele dá para o estandarte; com um visto, se já é da pessoa. Quem já o venceu hoje luta só pela diversão. */
	private void premio(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final boolean tem = minecraft != null && minecraft.player != null && Donos.venceu(minecraft.player, dono.especie());
		final int px = x + (RETRATO_L - PREMIO) / 2;
		g.fill(px, y, px + PREMIO, y + PREMIO, 0xFF8A6A48);
		g.renderOutline(px, y, PREMIO, PREMIO, tem ? COR_BORDA_FRACA : Terreiro.DOURADO);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/item/estandarte/" + dono.trofeu() + ".png"), px + 5, y + 5, 0, 0, 32, 32, 32, 32, 32, 32, -1);
		if (tem)
			g.drawString(font, "✔", px + PREMIO - 8, y + 1, 0xFF9CE07A, true);
		if (toque.ler("premio", px, y, PREMIO, PREMIO, mx, my)) {
			dica.add(Textos.s(tem ? "dono.tela.premio.tem" : "dono.tela.premio"));
			dica.add(Textos.s(a.hoje() ? "dono.tela.hoje" : "dono.tela.vale"));
		}
		if (a.hoje()) {
			final Component t = Textos.t("dono.tela.diversao");
			g.drawString(font, t, x + (RETRATO_L - font.width(t)) / 2, y + PREMIO + 4, Terreiro.SUAVE, true);
		}
	}

	private void vaga(GuiGraphics g, EquipeTreinador.Guardado gd, int i, int x, int y, int mx, int my, List<String> dica) {
		final int ordem = vao.indexOf(gd.id());
		final boolean cheio = ordem < 0 && vao.size() >= Mote.quantos(dono.mote());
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
