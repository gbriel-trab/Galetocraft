package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Pedido;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;

/**
 * O Atlas: as quinze regiões do mundo, pintadas à medida que a pessoa anda. Tocar numa mostra, na outra página, os lugares dela, os galetos
 * que vivem ali e o recanto que dá para montar na base.
 */
public final class TelaAtlas extends TelaDoLivro {
	private static final int COLUNAS = 3, GALETO = 24;

	/** A região aberta. Sem escolher nenhuma, é a de onde a pessoa está. */
	private @Nullable Regiao aberta;

	public TelaAtlas() {
		super(Textos.t("atlas.titulo"), Marcadores.Orelha.ATLAS);
	}

	/** Já aberto numa região. */
	public TelaAtlas(Regiao qual) {
		this();
		aberta = qual;
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		final LocalPlayer eu = minecraft.player;
		if (eu == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		final Regiao aqui = Regioes.daqui(eu.level().getBiome(eu.blockPosition()));
		if (aberta == null)
			aberta = aqui != null ? aqui : Regioes.todas().getFirst();
		grade(g, lv, eu, aqui, mx, my, dica);
		regiao(g, lv, eu, aberta, mx, my, dica);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Na esquerda, todas as regiões: com a barrinha de quantos galetos dali a pessoa já encontrou. */
	private void grade(GuiGraphics g, LivroAntigo.Paginas lv, LocalPlayer eu, @Nullable Regiao aqui, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Regiao> todas = Regioes.todas();
		final int linhas = (todas.size() + COLUNAS - 1) / COLUNAS, passoL = (lv.meio() - lv.pe() - 8) / COLUNAS, passoA = (lv.ph() - 12) / linhas;
		for (int i = 0; i < todas.size(); i++) {
			final Regiao r = todas.get(i);
			final int x = lv.pe() + 5 + i % COLUNAS * passoL + (passoL - Paisagem.L) / 2, y = lv.py() + 7 + i / COLUNAS * passoA;
			final boolean foi = Andancas.conhece(eu, r);
			final boolean acesa = toque.por("regiao." + r.id(), x - 1, y - 1, Paisagem.L + 2, Paisagem.A + 6, mx, my, () -> aberta = r);
			toque.folha();
			Paisagem.cartao(g, r, x, y, foi, r == aberta, acesa);
			final List<String> dali = HabitatGaletos.daRegiao(r);
			final int vistos = vistos(eu, dali);
			barra(g, x, y + Paisagem.A + 2, Paisagem.L, 3, dali.isEmpty() ? 0 : vistos / (double) dali.size(), vistos == dali.size() ? 0xFF4F8F3A : 0xFFC98A1E);
			if (r == aqui)
				Paisagem.alfinete(g, x + Paisagem.L - 8, y + 2);
			if (acesa) {
				dica.add(r.nome().withStyle(ChatFormatting.GOLD).getVisualOrderText());
				dica.add(Textos.t("atlas.galetos", vistos, dali.size()).withStyle(ChatFormatting.GRAY).getVisualOrderText());
				if (r == aqui)
					dica.add(Textos.t("atlas.aqui").withStyle(ChatFormatting.GREEN).getVisualOrderText());
			}
		}
	}

	private static int vistos(LocalPlayer eu, List<String> quais) {
		final Descobertas sabe = Descobertas.de(eu);
		return (int) quais.stream().filter(e -> sabe.conhecimento(e) != Conhecimento.DESCONHECIDA).count();
	}

	/** Na direita, a região aberta. */
	private void regiao(GuiGraphics g, LivroAntigo.Paginas lv, LocalPlayer eu, Regiao r, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = lv.meio() + 9, w = lv.pd() - 8 - x;
		final boolean foi = Andancas.conhece(eu, r);
		int y = lv.py() + 7;
		// a paisagem grande, com o nome numa faixa embaixo
		final int px = x + (w - Paisagem.L * 2) / 2;
		g.fill(px - 2, y - 2, px + Paisagem.L * 2 + 2, y + Paisagem.A * 2 + 2, 0xFF3A2410);
		Paisagem.desenhar(g, r, px, y, 2, foi);
		y += Paisagem.A * 2 + 5;
		final Component nome = r.nome();
		g.drawString(font, nome, x + (w - font.width(nome)) / 2, y, LivroAntigo.TINTA_VERMELHA, false);
		y += 12;

		// os lugares dela: uma pegada em cada um em que já se pisou
		final int passo = 11, de = x + (w - r.biomas().size() * passo + 3) / 2;
		for (int i = 0; i < r.biomas().size(); i++) {
			final String b = r.biomas().get(i);
			final boolean pisou = Andancas.de(eu).contains(b);
			lugar(g, de + i * passo, y, pisou, 0xFF000000 | r.cor());
			if (toque.ler("lugar." + i, de + i * passo - 1, y - 1, passo - 1, passo - 1, mx, my)) {
				dica.add(Andancas.nome(b).copy().withStyle(pisou ? ChatFormatting.GOLD : ChatFormatting.GRAY).getVisualOrderText());
				dica.add(Textos.t(pisou ? "atlas.pisou" : "atlas.falta").withStyle(ChatFormatting.GRAY).getVisualOrderText());
			}
		}
		y += 13;
		LivroAntigo.ornamento(g, x, y, w);
		y += 5;

		// quem vive ali
		final List<String> dali = HabitatGaletos.daRegiao(r);
		final int colunas = Math.min(dali.size(), dali.size() > 14 ? 8 : 7), lado = dali.size() > 14 ? GALETO - 4 : GALETO, ox = x + (w - colunas * lado) / 2;
		for (int i = 0; i < dali.size(); i++)
			galeto(g, eu, dali.get(i), ox + i % colunas * lado, y + i / colunas * lado, lado, mx, my, dica);

		recanto(g, r, x, lv.py() + lv.ph() - 36, w, mx, my, dica);
	}

	/** Um lugar: o quadradinho da cor da região, cheio se a pessoa já pisou nele. */
	private static void lugar(GuiGraphics g, int x, int y, boolean pisou, int cor) {
		g.fill(x, y, x + 8, y + 8, 0xFF3A2410);
		g.fill(x + 1, y + 1, x + 7, y + 7, pisou ? cor : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, 0.3));
		if (pisou)
			Galinheiro.sprite(g, "certo", x, y - 1, 9, 9);
	}

	private void galeto(GuiGraphics g, LocalPlayer eu, String id, int x, int y, int lado, int mx, int my, List<FormattedCharSequence> dica) {
		final Especie e = DadosGaletocraft.get().especie(id);
		if (e == null)
			return;
		final Conhecimento sabe = Descobertas.de(eu).conhecimento(id);
		final boolean viu = sabe != Conhecimento.DESCONHECIDA;
		final boolean acesa = viu ? toque.por("quem." + id, x, y, lado - 1, lado - 1, mx, my, () -> minecraft.setScreen(new TelaEspecie(this, e))) : toque.ler("quem." + id, x, y, lado - 1, lado - 1, mx, my);
		if (viu)
			toque.folha();
		g.fill(x, y, x + lado - 1, y + lado - 1, acesa ? 0x40A0783C : 0x1CA0783C);
		if (sabe == Conhecimento.CAPTURADA)
			g.renderOutline(x, y, lado - 1, lado - 1, 0xFFC98A1E);
		figura(g, id, x + 1, y + 1, lado - 3, viu ? -1 : 0xA0503820);
		if (!acesa)
			return;
		dica.add(Component.literal(viu ? e.nome() : "???").withStyle(ChatFormatting.GOLD).getVisualOrderText());
		dica.add(Textos.t("raridade." + chave(e.raridade())).withStyle(ChatFormatting.GRAY).getVisualOrderText());
	}

	private static String chave(String raridade) {
		return switch (raridade) {
			case "Comum" -> "comum";
			case "Raro" -> "raro";
			case "Épico" -> "epico";
			case "Mítico" -> "mitico";
			default -> "lendario";
		};
	}

	/** O recanto desta região: os três pedidos e o que a base ganha com todos. */
	private void recanto(GuiGraphics g, Regiao r, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		LivroAntigo.ornamento(g, x, y, w);
		g.fill(x, y + 5, x + w, y + 30, 0x1CA0783C);
		final int passo = 27, de = x + (w - 4 * passo - 8) / 2;
		for (int i = 0; i < r.pedidos().size(); i++) {
			final Pedido p = r.pedidos().get(i);
			g.renderItem(item(p), de + i * passo, y + 7);
			final String n = Integer.toString(p.quantos());
			g.drawString(font, n, de + i * passo + 18 - font.width(n) / 2, y + 19, LivroAntigo.TINTA, false);
		}
		final int sx = de + 3 * passo;
		for (int i = 0; i < 4; i++)
			g.fill(sx + i, y + 17 - 3 + i, sx + i + 1, y + 17 + 4 - i, LivroAntigo.SEPIA);
		Recantos.dom(g, r, sx + 9, y + 9, 16);
		if (toque.ler("recanto", x, y + 5, w, 25, mx, my)) {
			dica.addAll(font.split(Textos.t("atlas.recanto", r.nome()).withStyle(ChatFormatting.GOLD), 210));
			for (Pedido p : r.pedidos())
				dica.addAll(font.split(Component.literal("★ ").withColor(0xFFC23D).append(Recantos.pedido(r, p).withColor(0xFFF4E0)), 210));
			dica.addAll(font.split(Recantos.fraseDoDom(r).withColor(0x9BD48A), 210));
		}
	}

	static ItemStack item(Pedido p) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(p.icone())));
	}

	/** Para as provas: que região está aberta. */
	public @Nullable Regiao testeAberta() {
		return aberta;
	}
}
