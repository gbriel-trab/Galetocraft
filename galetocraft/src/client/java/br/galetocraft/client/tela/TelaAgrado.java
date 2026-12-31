package br.galetocraft.client.tela;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.itens.Trato;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Quem recebe o que está na mão: o Bando de corpo inteiro, cada um olhando para o mouse, e um clique basta. A marmita ou o
 * adereço voa até a medalha dele e o que ele levava volta para a mochila. Com a Ração de Treino e o Banho de Folhas vem mais uma
 * pergunta: qual atributo. Com Milho Dourado e Espigas, vê-se antes a que nível ele chega. Enquanto houver mais do mesmo na mão, a
 * tela fica aberta para dar a outro.
 */
public class TelaAgrado extends TelaBase {
	private static final int LARGURA = 372, ALTURA = 176, CARTAO_L = 66, CARTAO_A = 92, NICHO = 62, VAO = 5;
	private static final int VOO = 6, PULO = 12, FIM = 18, DEMORA = 60;

	private final InteractionHand mao;
	private final Item item;
	/** O que ele leva para a Rinha; null = um trato, que age na hora. */
	private final @Nullable ItemDeRinha agrado;
	private final @Nullable Trato trato;
	/** Ração ou banho: em quem. */
	private @Nullable UUID aluno;
	private int agora;
	/** O pedido que espera a resposta do servidor: quem, em qual atributo e desde quando. */
	private @Nullable UUID pedido;
	private int atributo, pediu;
	/** O último que recebeu, desde quando, e quanto o atributo tinha antes. */
	private @Nullable UUID recebeu;
	private int chegou = -100, antes, negou = -100;
	/** Como ele estava quando o trato foi pedido: mudou, o servidor respondeu. */
	private @Nullable Individuo eraAssim;
	private @Nullable UUID negado;
	private double deX, deY;

	public TelaAgrado(InteractionHand mao, ItemStack pilha) {
		super(Textos.t("agrado.titulo." + tipo(ItemDeRinha.de(pilha), Trato.de(pilha))));
		this.mao = mao;
		this.item = pilha.getItem();
		this.agrado = ItemDeRinha.de(pilha);
		this.trato = Trato.de(pilha);
	}

	private static String tipo(@Nullable ItemDeRinha i, @Nullable Trato t) {
		if (i != null)
			return i.uso == ItemDeRinha.Uso.MARMITA ? "marmita" : "adereco";
		return t == null || t == Trato.RACAO_DE_TREINO ? "racao" : t == Trato.BANHO_DE_FOLHAS ? "banho" : t == Trato.PURPURINA ? "purpurina" : "crescer";
	}

	/** Neste galeto ele faz alguma coisa? */
	private boolean serve(Guardado g) {
		return agrado != null ? agrado.serve(g) : trato != null && trato.serve(g);
	}

	private EquipeTreinador equipe() {
		return minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private int naMao() {
		final ItemStack s = minecraft.player.getItemInHand(mao);
		return s.is(item) ? s.getCount() : 0;
	}

	@Override
	boolean dentro() {
		return aluno != null;
	}

	/** Esc na segunda pergunta volta à primeira. */
	@Override
	public void onClose() {
		if (aluno != null)
			aluno = null;
		else
			super.onClose();
	}

	// ---------------------------------------------------------------- dar

	/** Dá a ele (ou, com a ração e o banho, pergunta o atributo). Também usado pelo teste. */
	public void escolher(int lugar) {
		final List<Guardado> bando = equipe().equipe();
		if (lugar < 0 || lugar >= bando.size() || pedido != null || naMao() == 0)
			return;
		final Guardado g = bando.get(lugar);
		if (!serve(g) || agrado != null && g.leva() == agrado)
			recusar(g.id());
		else if (trato != null && trato.escolheAtributo())
			aluno = g.id();
		else
			pedir(g.id(), 0);
	}

	/** O atributo que vai na ração ou no banho. Também usado pelo teste. */
	public void treinar(int qual) {
		final Guardado g = aluno == null ? null : equipe().achar(aluno);
		if (g == null || pedido != null || naMao() == 0)
			return;
		if (trato == null || !trato.serve(g, Atributo.values()[qual])) {
			recusar(g.id());
			return;
		}
		antes = g.individuo().tempera(Atributo.values()[qual]);
		pedir(g.id(), qual);
	}

	private void pedir(UUID quem, int qual) {
		final Guardado g = equipe().achar(quem);
		eraAssim = g == null ? null : g.individuo().copia();
		pedido = quem;
		atributo = qual;
		pediu = agora;
		final var janela = minecraft.getWindow();
		deX = minecraft.mouseHandler.xpos() * janela.getGuiScaledWidth() / janela.getScreenWidth();
		deY = minecraft.mouseHandler.ypos() * janela.getGuiScaledHeight() / janela.getScreenHeight();
		ClientPlayNetworking.send(new Itens.Dar(quem, mao == InteractionHand.OFF_HAND, qual));
	}

	private void recusar(UUID quem) {
		negado = quem;
		negou = agora;
		RinhaItens.negar();
	}

	/** O servidor já respondeu? A resposta é a própria equipe, que chega mudada. */
	private boolean veio() {
		final Guardado g = equipe().achar(pedido);
		return g != null && (agrado != null ? g.leva() == agrado : eraAssim != null && mudou(eraAssim, g.individuo()));
	}

	private static boolean mudou(Individuo a, Individuo b) {
		return a.xp() != b.xp() || a.nivel() != b.nivel() || a.purpurina() != b.purpurina() || Arrays.stream(Atributo.values()).anyMatch(x -> a.tempera(x) != b.tempera(x));
	}

	@Override
	public void tick() {
		agora++;
		if (pedido != null) {
			if (veio()) {
				recebeu = pedido;
				chegou = agora;
				pedido = null;
			} else if (agora - pediu > DEMORA) {
				recusar(pedido);
				pedido = null;
			}
		}
		if (recebeu != null && agora - chegou == VOO)
			minecraft.getSoundManager().play(subiu(equipe().achar(recebeu)) > 0 ? SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.3f, 0.6f)
					: SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 0.5f));
		if (pedido == null && naMao() == 0 && agora - chegou > FIM)
			minecraft.setScreen(null);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		final int n = TelaRinha.numero(evento.key());
		if (n >= 0) {
			if (aluno == null)
				escolher(n);
			else if (n < Atributo.values().length)
				treinar(n);
			return true;
		}
		return super.keyPressed(evento);
	}

	/** Quantos níveis o último que comeu subiu. */
	private int subiu(@Nullable Guardado g) {
		return g == null || eraAssim == null || trato == null || !g.id().equals(recebeu) ? 0 : g.individuo().nivel() - eraAssim.nivel();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		toque.comecar();
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		final Guardado quem = aluno == null ? null : equipe().achar(aluno);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, quem == null ? title.getString() : Textos.s(trato == Trato.BANHO_DE_FOLHAS ? "agrado.titulo.tirar" : "agrado.titulo.atributo"),
				agrado == null ? Terreiro.PANO_VERDE : Terreiro.PANO_DOURADO);
		oQueE(g, x + 10, y + 13, LARGURA - 20);
		final int meio = x + LARGURA / 2, pe = y + ALTURA - 16;
		final Guardado sobre = quem == null ? bando(g, meio, y + 58, mx, my, tick) : null;
		if (quem != null)
			atributos(g, quem, x + 10, y + 58, mx, my, tick);
		if (sobre == null || festa(sobre, tick) || serve(sobre) && (agrado == null || sobre.leva() == null))
			g.drawCenteredString(font, equipe().equipe().isEmpty() ? "" : Textos.s("agrado.rodape." + (quem == null ? tipo(agrado, trato) : trato == Trato.BANHO_DE_FOLHAS ? "tirar" : "atributo")), meio, pe,
					Terreiro.SUAVE);
		else if (!serve(sobre))
			g.drawCenteredString(font, Textos.s(agrado != null ? "agrado.so_caipira" : "agrado.nao." + tipo(null, trato)), meio, pe, 0xFFFF9A7A);
		else if (sobre.leva() == agrado)
			g.drawCenteredString(font, Textos.s("agrado.ja_leva"), meio, pe, 0xFFFF9A7A);
		else
			g.drawCenteredString(font, Textos.s("agrado.volta", sobre.leva().nome(Lingua.daTela())), meio, pe, 0xFFB8F0A0);
		toque.contorno(g);
	}

	/** O item ainda está voando para ele, ou ele acabou de receber? */
	private boolean festa(Guardado g, float tick) {
		return g.id().equals(recebeu) && agora + tick - chegou < VOO + PULO;
	}

	/** O item da mão, grande, com o nome e o que ele faz. */
	private void oQueE(GuiGraphics g, int x, int y, int w) {
		final int cor = agrado == null ? trato == null || trato.escolheAtributo() ? 0xFF7BCB45 : trato == Trato.PURPURINA ? 0xFFE58AD8 : 0xFFFFC23D : agrado.uso == ItemDeRinha.Uso.MARMITA ? 0xFFFF9F2E : 0xFFE8A630;
		g.fill(x, y, x + w, y + 38, 0x66140A04);
		g.fillGradient(x, y + 8, x + 42, y + 38, cor & 0xFFFFFF, 0x80000000 | cor & 0xFFFFFF);
		g.renderOutline(x, y, w, 38, COR_BORDA_FRACA);
		g.fill(x + 42, y + 1, x + 43, y + 37, COR_BORDA_FRACA);
		g.pose().pushMatrix();
		g.pose().translate(x + 5, y + 3);
		g.pose().scale(2, 2);
		g.renderItem(new ItemStack(item), 0, 0);
		g.pose().popMatrix();
		final String q = naMao() > 1 ? "×" + naMao() : "";
		g.drawString(font, q, x + w - 6 - font.width(q), y + 6, Terreiro.SUAVE, true);
		g.drawString(font, new ItemStack(item).getHoverName(), x + 50, y + 6, Terreiro.DOURADO, true);
		int yl = y + 17;
		for (FormattedCharSequence l : font.split(Component.translatable(item.getDescriptionId() + ".dica"), w - 58)) {
			g.drawString(font, l, x + 50, yl, Terreiro.TEXTO, true);
			yl += 10;
		}
	}

	/** O Bando em fila. Devolve quem está debaixo do mouse. */
	private @Nullable Guardado bando(GuiGraphics g, int cx, int y, int mx, int my, float tick) {
		final List<Guardado> bando = equipe().equipe();
		Guardado sobre = null;
		if (bando.isEmpty())
			g.drawCenteredString(font, Textos.s("agrado.sem_bando"), cx, y + 40, Terreiro.TEXTO);
		int x = cx - (bando.size() * (CARTAO_L + VAO) - VAO) / 2;
		for (int i = 0; i < bando.size(); i++) {
			final int lugar = i;
			final Guardado q = bando.get(i);
			final boolean aceso = toque.por("galeto" + i, x, y, CARTAO_L, CARTAO_A, mx, my, () -> escolher(lugar));
			cartao(g, q, i, x + treme(q.id(), tick), y, aceso, mx, my, tick);
			if (aceso) {
				sobre = q;
				if (!q.memoria().guerra().isEmpty()) // no cartão só cabe o nome
					Terreiro.dica(g, font, List.of(Apelidos.nome(q).getVisualOrderText()), toque.ponteiroX(mx), toque.ponteiroY(my));
			}
			x += CARTAO_L + VAO;
		}
		return sobre;
	}

	private int treme(UUID quem, float tick) {
		final float t = agora + tick - negou;
		return quem.equals(negado) && t < 6 ? Math.round(Mth.sin(t * 2.4f) * 2) : 0;
	}

	/** Um do Bando: o corpo inteiro no nicho da cor do elemento, a medalha do que ele leva no canto, nome e nível. */
	private void cartao(GuiGraphics g, Guardado q, int i, int x, int y, boolean aceso, int mx, int my, float tick) {
		final Especie esp = DadosGaletocraft.get().especie(q.especie());
		final boolean serve = serve(q) && (agrado == null || q.leva() != agrado) || festa(q, tick);
		Terreiro.placa(g, x, y, CARTAO_L, CARTAO_A, aceso, serve);
		nicho(g, esp, x + 3, y + 3, CARTAO_L - 6, NICHO);
		final float t = recebeu != null && recebeu.equals(q.id()) ? agora + tick - chegou - VOO : -1;
		final int pulo = t > 0 && t < PULO ? Math.round(7 * Mth.sin(t / PULO * Mth.PI)) : 0;
		vestindo(aceso && serve && agrado != null ? agrado : q.leva()); // com o mouse em cima, ele já prova o item
		modelo(g, q.especie(), x + 4, y + 7 - pulo, x + CARTAO_L - 4, y + 2 + NICHO - pulo, mx, my, 0.86f);
		if (!serve)
			g.fill(x + 3, y + 3, x + CARTAO_L - 3, y + 3 + NICHO, 0x80281A10);
		if (agrado != null) {
			final float cx = x + 13, cy = y + 13;
			final boolean voando = t < 0 && recebeu != null && recebeu.equals(q.id());
			Medalha.clarao(g, cx, cy, t / PULO);
			Medalha.desenhar(g, voando ? null : q.leva(), cx, cy, t > 0 && t < PULO ? 1 + 0.5f * Mth.sin(t / PULO * Mth.PI) : 1, true);
			if (voando)
				voar(g, cx, cy, 1 + t / VOO);
		} else if (t < 0 && recebeu != null && recebeu.equals(q.id()))
			voar(g, x + CARTAO_L / 2f, y + NICHO / 2f, 1 + t / VOO);
		final String nome = LivroAntigo.caber(font, Apelidos.chamado(q), CARTAO_L - 6);
		g.drawCenteredString(font, nome, x + CARTAO_L / 2, y + NICHO + 7, serve ? aceso ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO : Terreiro.APAGADO);
		if (trato != null && trato.cresce())
			crescer(g, q, x, y + NICHO + 18, aceso && serve && pedido == null && !festa(q, tick), t);
		else
			g.drawCenteredString(font, Textos.s("tela.nivel", q.individuo().nivel()), x + CARTAO_L / 2, y + NICHO + 18, serve ? Terreiro.SUAVE : Terreiro.APAGADO);
		g.drawString(font, String.valueOf(i + 1), x + CARTAO_L - 11, y + 6, aceso ? Terreiro.DOURADO : 0xFFB89870, true);
	}

	/** O nível e a barra até o próximo; com o mouse em cima, aonde ele chega se comer. @param t ticks desde que ele comeu (negativo = não agora) */
	private void crescer(GuiGraphics g, Guardado q, int x, int y, boolean previa, float t) {
		final Individuo hoje = q.individuo(), fica = previa ? trato.aplicado(q) : hoje;
		final int sobe = fica.nivel() - hoje.nivel(), subiu = t > 0 && t < PULO * 2 ? subiu(q) : 0;
		final String v = Textos.s("tela.nivel", hoje.nivel()) + (sobe > 0 ? "→" + fica.nivel() : "");
		g.drawCenteredString(font, v, x + CARTAO_L / 2, y - 1, sobe > 0 || subiu > 0 ? 0xFFB8F0A0 : Terreiro.SUAVE);
		final int bx = x + 6, bw = CARTAO_L - 12;
		g.fill(bx, y + 8, bx + bw, y + 10, 0xFF1A0E07);
		if (previa)
			g.fill(bx, y + 8, bx + (int) (bw * (sobe > 0 ? 1 : noNivel(fica))), y + 10, agora / 5 % 2 == 0 ? 0xFF7BCB45 : 0xFFB8F0A0);
		g.fill(bx, y + 8, bx + (int) (bw * noNivel(hoje)), y + 10, 0xFFFFC23D);
		if (subiu > 0)
			g.drawCenteredString(font, "+" + subiu, x + CARTAO_L / 2, y - NICHO + 4 - Math.round(t), 0xFFFFE27A);
	}

	/** Quanto do caminho até o próximo nível ele já andou, de 0 a 1. */
	private static double noNivel(Individuo i) {
		final long de = DadosGaletocraft.get().xpTotal(i.nivel()), ate = DadosGaletocraft.get().xpTotal(i.nivel() + 1);
		return ate <= de ? 1 : Math.clamp((i.xp() - de) / (double) (ate - de), 0, 1);
	}

	private static void nicho(GuiGraphics g, @Nullable Especie esp, int x, int y, int w, int h) {
		final int cor = esp == null || esp.elementos().isEmpty() ? 0x8A6A40 : esp.elementos().getFirst().cor;
		g.fill(x, y, x + w, y + h, 0xFF2A180E);
		g.fillGradient(x, y + 6, x + w, y + h, cor & 0xFFFFFF, 0xA0000000 | cor & 0xFFFFFF);
		g.renderOutline(x, y, w, h, 0xFF1A0E07);
	}

	/** O item indo da mão (o mouse) até ele. {@code t} vai de 0 a 1. */
	private void voar(GuiGraphics g, float cx, float cy, float t) {
		final float s = Mth.clamp(t, 0, 1), px = (float) Mth.lerp(s, deX, cx), py = (float) Mth.lerp(s, deY, cy) - 14 * Mth.sin(s * Mth.PI);
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		g.renderItem(new ItemStack(item), -8, -8);
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- a ração

	/** Quem vai comer (ou tomar banho), à esquerda, e os seis atributos com a Têmpera de hoje e a que fica. */
	private void atributos(GuiGraphics g, Guardado q, int x, int y, int mx, int my, float tick) {
		final int lado = 82, bx = x + lado + 8, bw = (LARGURA - 20 - lado - 8 - 4) / 2, bh = 27;
		final Especie esp = DadosGaletocraft.get().especie(q.especie());
		nicho(g, esp, x, y, lado, 79);
		final float t = agora + tick - chegou;
		final boolean comeu = q.id().equals(recebeu) && t < PULO;
		vestindo(q.leva());
		modelo(g, q.especie(), x + 3, y + 6 - (comeu ? Math.round(7 * Mth.sin(t / PULO * Mth.PI)) : 0), x + lado - 3, y + 76, mx, my, 0.86f);
		g.drawCenteredString(font, LivroAntigo.caber(font, Apelidos.nome(q).getString(), lado + 6), x + lado / 2, y + 82, Terreiro.TEXTO);
		for (Atributo a : Atributo.values()) {
			final int i = a.ordinal(), px = bx + i % 2 * (bw + 4), py = y + i / 2 * (bh + 4), tem = q.individuo().tempera(a);
			final boolean serve = trato != null && trato.serve(q, a), aceso = toque.por("atributo" + i, px, py, bw, bh, mx, my, () -> treinar(i));
			Terreiro.placa(g, px, py, bw, bh, aceso, serve);
			g.drawString(font, a.nome(Lingua.daTela()), px + 6, py + 5, !serve ? Terreiro.APAGADO : aceso ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO, true);
			final int fica = aceso && serve ? trato.depois(tem) : tem;
			final String v = fica != tem ? tem + "→" + fica : String.valueOf(tem);
			g.drawString(font, v, px + bw - 6 - font.width(v), py + 5, !serve ? Terreiro.DOURADO : aceso ? 0xFFB8F0A0 : Terreiro.SUAVE, true);
			final int tx = px + 6, tw = bw - 12, ty = py + bh - 9;
			g.fill(tx, ty, tx + tw, ty + 4, 0xFF1A0E07);
			g.fill(tx, ty, tx + tw * tem / Individuo.TEMPERA_MAXIMA, ty + 4, 0xFFD9A05B);
			g.fill(tx, ty, tx + tw * tem / Individuo.TEMPERA_MAXIMA, ty + 1, 0x60FFFFFF);
			if (fica != tem) // o que entra pisca em verde; o que sai, em azul de água
				g.fill(tx + tw * Math.min(tem, fica) / Individuo.TEMPERA_MAXIMA, ty, tx + tw * Math.max(tem, fica) / Individuo.TEMPERA_MAXIMA, ty + 4,
						fica > tem ? agora / 5 % 2 == 0 ? 0xFF7BCB45 : 0xFFB8F0A0 : agora / 5 % 2 == 0 ? 0xFF68BED0 : 0xFFC8F0F8);
			if (comeu && i == atributo)
				g.drawCenteredString(font, (tem > antes ? "+" : "") + (tem - antes), px + bw / 2, py - 2 - Math.round(t), 0xFFB8F0A0);
		}
	}

	/** Para o teste automático: esperando o servidor, ou o item ainda voando? */
	public boolean testeOcupada() {
		return pedido != null || agora - chegou <= PULO + VOO;
	}
}
