package br.galetocraft.client.tela;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * O menu ITENS da Rinha: uma prateleira com as penas e as comidas em desenho grande, cada uma com o resultado escrito embaixo.
 * No pergaminho ao lado, o que o item aceso faz, a barra de antes e depois e, se ele não serve agora, o motivo.
 */
final class RinhaItens {
	static final int COLUNAS = 4;
	private static final int PE = 12, VAO = 3, DESENHO = 32, NICHO = 34;
	private static final int RUBI = 0xFFE0115F, VERDE = TelaRinha.VERDE, MILHO = TelaRinha.ENERGIA, FOLHA = 0xFF8FD4B0;
	private static final long TREME = 280, PISCA = 900;

	private final TelaRinha tela;
	/** O item aceso: o lugar dele na lista do servidor. */
	private int aceso;
	private int mouseX, mouseY;
	/** Quando o jogador insistiu num item que não serve agora, e quando o agrado agiu pela última vez. */
	private long negou, saltou;
	private int agiuAntes;

	RinhaItens(TelaRinha tela) {
		this.tela = tela;
	}

	private JsonArray itens() {
		return tela.estado.has("itens") ? tela.estado.getAsJsonArray("itens") : new JsonArray();
	}

	private JsonObject item(int i) {
		return itens().get(i).getAsJsonObject();
	}

	/** Nesta Rinha não vale item nenhum. */
	boolean vazio() {
		return itens().isEmpty();
	}

	private static boolean pode(JsonObject item) {
		return item.get("pode").getAsBoolean();
	}

	/** Acende o primeiro que dá para usar. */
	void abrir() {
		aceso = 0;
		for (int i = itens().size() - 1; i >= 0; i--)
			if (pode(item(i)))
				aceso = i;
		negou = 0;
	}

	// ---------------------------------------------------------------- escolher

	private void usar(int i) {
		aceso = i;
		final JsonArray banco = item(i).has("banco") ? item(i).getAsJsonArray("banco") : new JsonArray();
		if (pode(item(i)) && banco.size() > 1)
			tela.escolherNoBanco(item(i));
		else if (pode(item(i)) && !banco.isEmpty())
			tela.usarNoBanco(item(i).get("indice").getAsInt(), banco.get(0).getAsInt());
		else if (pode(item(i)))
			tela.enviar(item(i).get("acao").getAsString(), item(i).get("indice").getAsInt());
		else {
			negou = System.currentTimeMillis();
			negar();
		}
	}

	/** O som seco de "agora não". */
	static void negar() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.8f));
	}

	private void folhear(int paginas) {
		final int n = itens().size(), pagina = Math.floorMod(aceso / COLUNAS + paginas, (n + COLUNAS - 1) / COLUNAS);
		aceso = Math.min(n - 1, pagina * COLUNAS);
	}

	/**
	 * Setas andam, Enter usa, e o número usa o item dele (se ele está em outra página, primeiro mostra). Devolve false se a
	 * tecla não é daqui.
	 */
	boolean tecla(int k) {
		final int n = itens().size();
		if (n == 0)
			return false;
		switch (k) {
			case 262 -> aceso = (aceso + 1) % n;
			case 263 -> aceso = Math.floorMod(aceso - 1, n);
			case 264, 267 -> folhear(1);
			case 265, 266 -> folhear(-1);
			case 257, 335, 32 -> usar(aceso);
			default -> {
				final int i = TelaRinha.numero(k);
				if (i < 0 || i >= n)
					return false;
				if (i / COLUNAS == aceso / COLUNAS)
					usar(i);
				else
					aceso = i;
			}
		}
		return true;
	}

	// ---------------------------------------------------------------- a prateleira

	/** As quatro placas da página, e embaixo as comidas já usadas, as páginas e Voltar. Devolve onde ficou a Pena de Captura. */
	Licoes.Alvo desenhar(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my) {
		final int n = itens().size(), lw = (w - VAO * (COLUNAS - 1)) / COLUNAS, lh = h - PE - 2;
		aceso = Math.clamp(aceso, 0, Math.max(0, n - 1));
		final boolean andou = mx != mouseX || my != mouseY;
		mouseX = mx;
		mouseY = my;
		Licoes.Alvo pena = null;
		final int pagina = aceso / COLUNAS, primeiro = pagina * COLUNAS;
		for (int c = 0; c < COLUNAS; c++) {
			final int i = primeiro + c, px = x + c * (lw + VAO);
			if (i >= n) {
				vago(g, px, y, lw, lh);
				continue;
			}
			final boolean sobre = !tela.aguardando() && Galinheiro.sobre(mx, my, px, y, lw, lh);
			if (sobre && andou)
				aceso = i;
			placa(g, font, i, px, y, lw, lh);
			tela.areas.add(new TelaRinha.Area(px, y, lw, lh, () -> usar(i)));
			if ("captura".equals(item(i).get("acao").getAsString()) && item(i).get("indice").getAsInt() == 0 && pode(item(i)))
				pena = new Licoes.Alvo(px, y, lw, lh);
		}
		rodape(g, font, x, y + h - PE, w, n, pagina, mx, my);
		return pena;
	}

	/** Lugar vazio da prateleira: a placa apagada, sem nada em cima. */
	private static void vago(GuiGraphics g, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaRinha.PLACA_OFF, x, y, w, h);
		g.fillGradient(x + 3, y + 3, x + w - 3, y + NICHO, 0x30140A04, 0x60140A04);
	}

	private void placa(GuiGraphics g, Font font, int i, int x0, int y, int w, int h) {
		final JsonObject j = item(i);
		final boolean serve = pode(j), este = i == aceso;
		final long t = System.currentTimeMillis() - negou;
		final int x = este && t < TREME ? x0 + (int) Math.round(Math.sin(t / 18.0) * 2) : x0, cor = cor(j), forte = serve ? cor : 0xFF5A4636;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !serve ? TelaRinha.PLACA_OFF : este ? TelaRinha.PLACA_SOBRE : TelaRinha.PLACA, x, y, w, h);
		// o nicho escuro, com a luz da cor do item subindo da prateleira
		g.fill(x + 3, y + 3, x + w - 3, y + NICHO, 0x80140A04);
		if (serve)
			g.fillGradient(x + 3, y + 14, x + w - 3, y + NICHO, cor & 0xFFFFFF, (este ? 0x90000000 : 0x50000000) | cor & 0xFFFFFF);
		tela.icone(g, new ItemStack(oItem(j)), x + (w - DESENHO) / 2, y + 2, DESENHO);
		if (!serve)
			g.fill(x + 3, y + 3, x + w - 3, y + NICHO, 0xA0281A10);
		g.fill(x + 2, y + NICHO, x + w - 2, y + NICHO + 2, forte);
		g.fill(x + 2, y + NICHO, x + w - 2, y + NICHO + 1, 0x50FFFFFF);
		if (i < 9)
			g.drawString(font, String.valueOf(i + 1), x + 5, y + 5, este ? TelaRinha.DESTAQUE : 0xFFB89870, true);
		if (contavel(j)) {
			final String q = String.valueOf(j.get("quantos").getAsInt());
			g.drawString(font, q, x + w - 5 - font.width(q), y + NICHO - 9, serve ? 0xFFFFFFFF : TelaRinha.APAGADO, true);
		}
		final String curto = LivroAntigo.caber(font, curto(j), w - 4);
		g.drawString(font, curto, x + (w - font.width(curto)) / 2 + 1, y + NICHO + 4, serve ? este ? 0xFFFFF4C0 : TelaRinha.TEXTO : TelaRinha.APAGADO, true);
		if (este)
			g.renderOutline(x, y, w, h, TelaRinha.DESTAQUE);
	}

	private void rodape(GuiGraphics g, Font font, int x, int y, int w, int n, int pagina, int mx, int my) {
		final String volta = Textos.s("rinha.tela.voltar");
		final int vw = font.width(volta) + 16;
		botao(g, font, x + w - vw, y, vw, volta, mx, my, () -> tela.abrirMenu("principal"));
		int livre = x + w - vw - VAO;
		if (n > COLUNAS) {
			final String qual = (pagina + 1) + "/" + (n + COLUNAS - 1) / COLUNAS;
			final int qw = font.width(qual) + 8;
			botao(g, font, livre - 16, y, 16, "▶", mx, my, () -> folhear(1));
			g.drawString(font, qual, livre - 16 - qw + 4, y + 3, TelaRinha.TEXTO, true);
			botao(g, font, livre - 32 - qw, y, 16, "◀", mx, my, () -> folhear(-1));
			livre -= 32 + qw + VAO;
		}
		if (tela.estado.has("comidas")) {
			final int usadas = tela.estado.get("comidas").getAsInt(), cabem = tela.estado.get("comidasCabem").getAsInt();
			final String t = Textos.s("rinha.tela.comidas", usadas, cabem);
			g.drawString(font, LivroAntigo.caber(font, t, livre - x - 2), x + 2, y + 3, usadas >= cabem ? 0xFFFF9A7A : TelaRinha.SUAVE, true);
		}
	}

	private void botao(GuiGraphics g, Font font, int x, int y, int w, String txt, int mx, int my, Runnable acao) {
		Terreiro.botao(g, font, x, y, w, PE, txt, !tela.aguardando() && Galinheiro.sobre(mx, my, x, y, w, PE), true);
		tela.areas.add(new TelaRinha.Area(x, y, w, PE, acao));
	}

	// ---------------------------------------------------------------- o pergaminho

	/** O item aceso por extenso: nome, resultado, a barra de antes e depois e se gasta a vez (ou por que não serve agora). */
	void ficha(GuiGraphics g, Font font, int x, int y, int w, int h) {
		final JsonObject j = item(aceso);
		final Item item = oItem(j);
		final String q = contavel(j) ? "×" + j.get("quantos").getAsInt() : "";
		g.drawString(font, q, x + w - font.width(q), y, LivroAntigo.TINTA_SUAVE, false);
		int yl = y;
		final String nome = new ItemStack(item).getHoverName().getString();
		g.drawString(font, LivroAntigo.caber(font, nome, w - font.width(q) - 4), x, yl, LivroAntigo.TINTA_VERMELHA, false);
		yl += 12;
		final boolean barra = j.has("vigor") || j.has("folego");
		if (barra)
			for (String parte : j.get("efeito").getAsString().split(" · "))
				yl = escrever(g, font, parte, x, yl, w, y + h, LivroAntigo.TINTA);
		else
			yl = escrever(g, font, Component.translatable(chaveDaDica(item)).getString(), x, yl, w, y + h, LivroAntigo.TINTA);
		if (barra) {
			antesEDepois(g, x, yl + 1, w, j);
			yl += 13;
		}
		if (pode(j)) {
			final boolean livre = j.has("livre") && j.get("livre").getAsBoolean();
			escrever(g, font, Textos.s(livre ? "rinha.tela.nao_gasta_vez" : "rinha.tela.gasta_vez"), x, yl, w, y + h, livre ? LivroAntigo.TINTA_VERDE : LivroAntigo.TINTA_SUAVE);
			return;
		}
		final long t = System.currentTimeMillis() - negou;
		if (t < PISCA)
			g.fill(x - 2, yl - 2, x + w + 2, y + h, (int) (0x70 * (1 - t / (float) PISCA)) << 24 | 0xE8413A);
		escrever(g, font, j.get("porque").getAsString(), x, yl, w, y + h, LivroAntigo.TINTA_VERMELHA);
	}

	private static String chaveDaDica(Item item) {
		return item == br.galetocraft.registro.ModItens.PENA_CAPTURA ? "galetocraft.rinha.tela.pena.dica" : item.getDescriptionId() + ".dica";
	}

	private static int escrever(GuiGraphics g, Font font, String texto, int x, int y, int w, int ate, int cor) {
		for (FormattedCharSequence l : font.split(Component.literal(texto), w)) {
			if (y + 8 > ate + 2)
				break;
			g.drawString(font, l, x, y, cor, false);
			y += 10;
		}
		return y;
	}

	/** A barra de hoje cheia e, listrado e andando, o tanto que o item põe. */
	private static void antesEDepois(GuiGraphics g, int x, int y, int w, JsonObject j) {
		final boolean vigor = j.has("vigor");
		final List<Integer> deAte = j.getAsJsonArray(vigor ? "vigor" : "folego").asList().stream().map(e -> e.getAsInt()).toList();
		final int dentro = w - 2, de = x + 1 + dentro * deAte.get(0) / 100, ate = x + 1 + dentro * deAte.get(1) / 100;
		g.fill(x, y, x + w, y + 9, 0xFF24140A);
		g.fill(x + 1, y + 1, x + w - 1, y + 8, 0xFF5A4030);
		final int cor = vigor ? TelaRinha.corHp(deAte.get(0) / 100.0) : MILHO, nova = vigor ? TelaRinha.corHp(deAte.get(1) / 100.0) : MILHO;
		g.fill(x + 1, y + 1, de, y + 8, cor);
		final int passo = (int) (System.currentTimeMillis() / 90 % 8);
		for (int lx = de; lx < ate; lx++)
			for (int ly = 0; ly < 7; ly++)
				if (Math.floorMod(lx + ly - passo, 8) < 4)
					g.fill(lx, y + 1 + ly, lx + 1, y + 2 + ly, nova);
				else
					g.fill(lx, y + 1 + ly, lx + 1, y + 2 + ly, 0xFFF6E7C4);
		g.fill(x + 1, y + 1, ate, y + 2, 0x60FFFFFF);
		g.fill(de, y, de + 1, y + 9, 0xFF24140A);
	}

	// ---------------------------------------------------------------- o agrado ao lado do nome

	/** A marmita ou o adereço numa medalha: salta quando age, conta quantas vezes ainda vale e se apaga quando já fez a sua parte. */
	void medalha(GuiGraphics g, Font font, JsonObject lado, int x, int y, int mx, int my) {
		final ItemDeRinha i = ItemDeRinha.de(lado.get("agrado").getAsString());
		if (i == null)
			return;
		final int l = Medalha.LADO, resta = lado.get("agradoResta").getAsInt(), agiu = tela.estado.get("agradoAgiu").getAsInt();
		final float cx = x + l / 2f, cy = y + l / 2f;
		final long agora = System.currentTimeMillis();
		if (agiu != agiuAntes)
			saltou = agora;
		agiuAntes = agiu;
		final float t = Math.min(1, (agora - saltou) / 800f);
		Medalha.clarao(g, cx, cy, t);
		// o próximo ataque sai com ele: a medalha bate como um coração
		final boolean armado = lado.has("agradoArmado");
		if (armado)
			Medalha.clarao(g, cx, cy, (agora % 1000) / 1000f);
		Medalha.desenhar(g, i, cx, cy, 1 + 0.5f * (float) Math.sin(t * Math.PI) + (armado ? 0.08f * (float) Math.sin(agora / 160.0) : 0), resta > 0 || t < 1);
		if (resta > 1) {
			final int nx = x + l - font.width(String.valueOf(resta)), ny = y + l - 7;
			g.fill(nx - 2, ny - 2, nx + font.width(String.valueOf(resta)) + 1, ny + 8, 0xFF1A0E07);
			g.drawString(font, String.valueOf(resta), nx, ny - 1, 0xFFFFE07A, false);
		}
		final List<String> dica = new java.util.ArrayList<>(List.of(i.nome(Textos.Lingua.daTela()), Component.translatable(chaveDaDica(i.item())).getString()));
		if (resta != 1)
			dica.add(resta <= 0 ? Textos.s("rinha.tela.agrado.ja") : Textos.s("rinha.tela.agrado.resta", resta));
		tela.dica(g, mx, my, x, y, l, l, dica.toArray(String[]::new));
	}

	/** A medalha pequena de quem leva alguma coisa, no canto da figura dele. */
	static void medalhinha(GuiGraphics g, JsonObject galeto, int cx, int cy) {
		if (galeto.has("agrado"))
			Medalha.desenhar(g, ItemDeRinha.de(galeto.get("agrado").getAsString()), cx, cy, 0.65f, galeto.get("agradoResta").getAsInt() > 0);
	}

	/** ". Leva: Guizo", para a dica de quem leva alguma coisa. */
	static String leva(JsonObject galeto) {
		final ItemDeRinha i = galeto.has("agrado") ? ItemDeRinha.de(galeto.get("agrado").getAsString()) : null;
		return i == null ? "" : ". " + Textos.s("agrado.leva", i.nome(Textos.Lingua.daTela()));
	}

	// ---------------------------------------------------------------- cada item

	private static Item oItem(JsonObject j) {
		return BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(j.get("id").getAsString()));
	}

	/** A Pena de Captura não acaba: o número dela não diz nada. */
	private static boolean contavel(JsonObject j) {
		return !"captura".equals(j.get("acao").getAsString()) || j.get("indice").getAsInt() > 0;
	}

	private static int cor(JsonObject j) {
		return switch (ItemDeRinha.de(j.get("id").getAsString())) {
			case BROA_DE_FUBA -> VERDE;
			case CALDO_DE_CANA -> MILHO;
			case CHA_DE_BOLDO -> FOLHA;
			case SOPA_DE_PEDRA -> 0xFFE08A3C;
			case SAIS_DE_CHEIRO -> 0xFFB58CFF;
			case DISCO_RISCADO -> 0xFFE8503C;
			case LIMAO_EM_CONSERVA -> 0xFFF2D94A;
			case QUEBRA_QUEIXO -> 0xFFD98A3A;
			case TINTA_DE_LULA -> 0xFF6A7CFF;
			case GENGIBRE -> 0xFFFFB05A;
			case null, default -> RUBI;
		};
	}

	/** O resultado em poucas letras: "40→90%" de Vigor, "35→100" de Fôlego (já cheio ou já usado, isso). Das penas e dos outros, o que fazem. */
	private static String curto(JsonObject j) {
		if (j.has("ja"))
			return Textos.s("rinha.tela.usado");
		if (!j.has("vigor") && !j.has("folego"))
			return Textos.s("item".equals(j.get("acao").getAsString()) ? "rinha.tela.curto." + j.get("id").getAsString() : "rinha.tela.capturar");
		final JsonArray deAte = j.getAsJsonArray(j.has("vigor") ? "vigor" : "folego");
		if (deAte.get(0).getAsInt() >= 100)
			return Textos.s(pode(j) ? "rinha.tela.protege" : "rinha.tela.cheio");
		return deAte.get(0).getAsInt() + "→" + deAte.get(1).getAsInt() + (j.has("vigor") ? "%" : "");
	}

	// ---------------------------------------------------------------- para os testes

	int teste() {
		return aceso;
	}
}
