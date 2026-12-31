package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.chefe.BauDoChefe;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * O baú de um chefão, aberto: três prêmios sobem de dentro dele, um depois do outro, e a pessoa leva um. O escolhido cresce e os outros dois
 * caem de volta. Fechar sem escolher não gasta nada: o que há dentro continua lá.
 */
public final class TelaBau extends TelaBase {
	private static final int CARTAO_L = 106, CARTAO_A = 138, VAO = 10, BAU_L = 84, BAU_A = 56;
	/** Onde começa a escrita do cartão, embaixo da figura. */
	private static final int TEXTO = 77;
	/** Quantos ticks cada cartão leva para subir, quanto um espera pelo outro, e quanto dura a despedida. */
	private static final int SOBE = 9, ESPERA = 5, FIM = 26;
	private static final int[] CORES = { 0xFFC8763A, 0xFFB9C4D2, 0xFFFFC23D };

	private final InteractionHand mao;
	private final ItemStack bau, bauAberto;
	private final int cor;
	private List<ItemStack> premios = List.of();
	private int agora, abriu = -1, escolhido = -1, escolheu;

	public TelaBau(InteractionHand mao, ItemStack bau) {
		super(Textos.t("bau.titulo"));
		this.mao = mao;
		this.bau = bau.copy();
		this.bauAberto = bau.copy();
		this.bauAberto.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(bau.getItem()).withSuffix("_aberto"));
		this.cor = CORES[Math.clamp(bau.getItem() instanceof BauDoChefe b ? b.grau : 0, 0, 2)];
	}

	@Override
	public void tick() {
		agora++;
		if (premios.isEmpty() && minecraft.player != null) {
			premios = BauDoChefe.dentro(minecraft.player.getItemInHand(mao));
			if (premios.isEmpty())
				return;
			abriu = agora;
		}
		for (int i = 0; i < premios.size(); i++)
			if (agora - abriu == 4 + i * ESPERA)
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.CHICKEN_EGG, 1 + i * 0.16f, 0.8f));
		if (escolhido >= 0 && agora - escolheu > FIM)
			onClose();
	}

	/** Leva este. Também usado pela cena de teste. */
	public void escolher(int i) {
		if (escolhido >= 0 || i < 0 || i >= premios.size() || agora - abriu < 4 + i * ESPERA + SOBE)
			return;
		escolhido = i;
		escolheu = agora;
		ClientPlayNetworking.send(new BauDoChefe.Escolher(mao == InteractionHand.OFF_HAND, i));
	}

	/** Os três já estão à vista? */
	public boolean testePronta() {
		return !premios.isEmpty() && agora - abriu > 4 + premios.size() * ESPERA + SOBE;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		final int n = TelaRinha.numero(evento.key());
		if (n >= 0 && n < premios.size()) {
			escolher(n);
			return true;
		}
		return super.keyPressed(evento);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), cx = width / 2, alto = CARTAO_A + 8 + BAU_A, y = Math.max(20, (height - alto) / 2 + 6), boca = y + CARTAO_A + 22;
		final float t = agora + tick, aberto = abriu < 0 ? 0 : Math.min(1, (t - abriu) / 8);
		g.fillGradient(0, boca - 46, width, boca + 4, 0x00140B05, 0xE6140B05); // a barra de itens e a mão somem atrás do baú
		g.fill(0, boca + 4, width, height, 0xE6140B05);
		raios(g, cx, boca, t, aberto * (escolhido < 0 ? 1 : Math.max(0, 1 - (t - escolheu) / FIM)));
		// o baú treme antes de abrir
		final int treme = abriu < 0 || t - abriu < 4 ? Math.round(2 * Mth.sin(t * 2.6f)) : 0;
		ItemGirando.desenhar(g, abriu < 0 || t - abriu < 4 ? bau : bauAberto, cx - BAU_L / 2 + treme, y + CARTAO_A + 8, cx + BAU_L / 2 + treme, y + CARTAO_A + 8 + BAU_A, true);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		final int largura = premios.size() * (CARTAO_L + VAO) - VAO;
		for (int i = 0; i < premios.size(); i++)
			cartao(g, i, cx - largura / 2 + i * (CARTAO_L + VAO), y, cx, boca, t, mx, my, dica);
		Terreiro.faixaTitulo(g, font, cx, Math.max(2, y - 18), title.getString(), Terreiro.PANO_VERMELHO);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** A luz que sai de dentro: fachos que giram devagar, da cor do baú. */
	private void raios(GuiGraphics g, int x, int y, float t, float forca) {
		if (forca <= 0.01f)
			return;
		for (int i = 0; i < 12; i++) {
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().rotate((i * 30 + t * 0.7f) * Mth.DEG_TO_RAD);
			final int l = 5 + i % 3 * 3;
			g.fillGradient(-l, -190, l, 0, cor & 0xFFFFFF, (int) (70 * forca) << 24 | cor & 0xFFFFFF);
			g.pose().popMatrix();
		}
	}

	/** O nome, em até duas linhas, e o que ele faz, em letra menor. */
	private static List<FormattedCharSequence> nome(Font font, ItemStack p) {
		return font.split(p.getHoverName(), CARTAO_L - 10).stream().limit(2).toList();
	}

	private static List<FormattedCharSequence> faz(Font font, ItemStack p) {
		return font.split(Component.translatable(p.getItem().getDescriptionId() + ".dica"), (int) ((CARTAO_L - 10) / 0.75f));
	}

	/** Para o teste automático: o cartão deste prêmio mostra a frase inteira? */
	public static boolean testeCabe(Font font, ItemStack p) {
		return font.split(p.getHoverName(), CARTAO_L - 10).size() <= 2 && TEXTO + nome(font, p).size() * 10 + 2 + faz(font, p).size() * 8 <= CARTAO_A - 4;
	}

	private void cartao(GuiGraphics g, int i, int xFim, int yFim, int xBau, int yBau, float t, int mx, int my, List<FormattedCharSequence> dica) {
		final float s = Math.clamp((t - abriu - 4 - i * ESPERA) / SOBE, 0, 1);
		if (s <= 0)
			return;
		// sobe do baú passando um pouco do lugar; o que não foi escolhido cai de volta
		final float k = 1 - (1 - s) * (1 - s) * (1 - s), pulo = 14 * Mth.sin(s * Mth.PI), foi = escolhido < 0 ? 0 : Math.clamp((t - escolheu) / 12, 0, 1);
		final boolean este = i == escolhido, some = escolhido >= 0 && !este;
		final float volta = some ? foi * foi : 0, lado = k * (1 - volta);
		final int w = Math.round(CARTAO_L * Math.max(0.12f, lado)), h = Math.round(CARTAO_A * Math.max(0.12f, lado));
		final float mxc = Mth.lerp(lado, xBau, este ? Mth.lerp(foi, xFim + CARTAO_L / 2f, xBau) : xFim + CARTAO_L / 2f), myc = Mth.lerp(lado, yBau, yFim + CARTAO_A / 2f) - (some ? 0 : pulo);
		if (some && foi >= 1)
			return;
		final int x = Math.round(mxc - w / 2f), y = Math.round(myc - h / 2f);
		final boolean pronto = s >= 1 && escolhido < 0, aceso = pronto && toque.por("premio" + i, x, y, w, h, mx, my, () -> escolher(i));
		final ItemStack p = premios.get(i);
		final int sobe = aceso ? 3 : 0;
		Terreiro.placa(g, x, y - sobe, w, h, aceso || este, true);
		if (aceso || este)
			g.renderOutline(x - 1, y - sobe - 1, w + 2, h + 2, cor);
		if (lado < 0.99f && !este)
			return;
		g.fillGradient(x + 4, y + 4 - sobe, x + w - 4, y + 72 - sobe, cor & 0xFFFFFF | 0x18000000, cor & 0xFFFFFF | 0x78000000);
		ItemGirando.desenhar(g, p, x + 14, y + 6 - sobe, x + w - 14, y + 70 - sobe);
		if (p.getCount() > 1) {
			g.pose().pushMatrix();
			g.pose().translate(x + w - 10 - font.width("×" + p.getCount()) * 1.5f, y + 58 - sobe).scale(1.5f, 1.5f);
			g.drawString(font, "×" + p.getCount(), 0, 0, Terreiro.DOURADO, true);
			g.pose().popMatrix();
		}
		g.drawString(font, String.valueOf(i + 1), x + 8, y + 8 - sobe, aceso ? Terreiro.DOURADO : Terreiro.SUAVE, true);
		int ly = y + TEXTO - sobe;
		for (FormattedCharSequence l : nome(font, p)) {
			g.drawString(font, l, x + (w - font.width(l)) / 2, ly, aceso ? Terreiro.TEXTO_SOBRE : Terreiro.DOURADO, true);
			ly += 10;
		}
		ly += 2;
		for (FormattedCharSequence l : faz(font, p).stream().limit((y + h - sobe - 4 - ly) / 8).toList()) {
			g.pose().pushMatrix();
			g.pose().translate(x + (w - font.width(l) * 0.75f) / 2, ly).scale(0.75f, 0.75f);
			g.drawString(font, l, 0, 0, Terreiro.TEXTO, true);
			g.pose().popMatrix();
			ly += 8;
		}
	}
}
