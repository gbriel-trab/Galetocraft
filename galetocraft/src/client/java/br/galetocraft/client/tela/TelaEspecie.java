package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galista.Pistas;
import br.galetocraft.lacos.Mato;
import br.galetocraft.mato.Despojos;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Página da ESPÉCIE no Galetário (pedido do dono, 21/11): fala da espécie, não do galeto que o jogador tem.
 * Página da esquerda: prancha com o modelo 3D de frente, elementos, raridade, proporção de sexos, a ficha da
 * espécie (atributos-base no nível 50), passiva, peso e ala. Página da direita: os golpes, em duas fitas —
 * "Por nível" (com o nível em que cada um é aprendido) e "Com Mestre" (treino com Mestre Elemental), da grade
 * oficial v1261 do banco. Só aparece o que o jogador já descobriu ({@link Descobertas}): encontrar mostra a
 * aparência e os golpes vistos; capturar mostra a ficha toda e os golpes até o nível do galeto; subir de nível e
 * os Mestres revelam o resto. De quantos golpes faltam descobrir, só o número.
 */
public class TelaEspecie extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			PERGAMINHO = LivroAntigo.PERGAMINHO, FITA_MESTRE = LivroAntigo.FITA_DOURADA; // sem azul (paleta Terreiro)

	private final Screen pai;
	private final Especie esp;
	private final Lingua lingua = Lingua.daTela();
	/** Fita aberta na página da direita: 0 = Por nível, 1 = Com Mestre, 2 = Redutos, 3 = Ninho (lembrada enquanto o jogo está aberto). */
	private static int listaLembrada = 0;
	private int lista = listaLembrada;
	private final PaginaRedutos redutos = new PaginaRedutos();
	/** Arrastar o modelo 3D gira o galeto. */
	private final GiroModelo giro = new GiroModelo();
	/** O que o jogador sabe da espécie (lido a cada quadro: muda ao vivo se descobrir algo). */
	private Descobertas desc = Descobertas.VAZIA;
	private boolean capturada;
	/** O lado de cada retrato da página do ninho. */
	private static final int CARA = 24;
	/** A largura dos dois quadradinhos do que ela deixa no mato. */
	private static final int DESPOJOS = 38;

	public TelaEspecie(Screen pai, Especie especie) {
		super(Component.literal(especie.nome()));
		this.pai = pai;
		this.esp = especie;
		rolagem.passo(3);
	}

	/** Para o teste automático: 0 = Por nível, 1 = Com Mestre, 2 = Redutos, 3 = Ninho. */
	public void abrirLista(int i) {
		lista = i;
		listaLembrada = i;
		rolagem.topo();
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		desc = minecraft != null && minecraft.player != null ? Descobertas.de(minecraft.player) : Descobertas.VAZIA;
		capturada = desc.conhecimento(esp.id()) == Descobertas.Conhecimento.CAPTURADA;
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));
		final List<FormattedCharSequence> dica = new ArrayList<>();

		paginaEsquerda(g, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		final boolean temRedutos = capturada && Mato.formaReduto(esp), fazNinho = capturada && NinhoRegras.fazNinho(esp);
		if (!temRedutos && lista == 2 || !fazNinho && lista == 3)
			lista = 0;
		if (lista == 2)
			redutos.desenhar(g, font, toque, esp, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, tick, dica);
		else if (lista == 3)
			casais(g, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, mx, my, dica);
		else
			paginaDireita(g, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, numero());
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, Textos.s(lista == 2 ? "reduto.fita" : lista == 3 ? "casais.fita" : "tela.golpes"));

		// fitas no topo: as duas listas de golpes, os redutos e com quem ela faz ninho
		final String[] nomes = { Textos.s("especie.fita_nivel"), Textos.s("especie.fita_mestre"), Textos.s("reduto.fita"), Textos.s("casais.fita") };
		final int[] cores = { LivroAntigo.FITA_VERDE, FITA_MESTRE, 0xFF6A4526, 0xFF2E5C8A };
		int fx = lv.pd() - 6;
		for (int i = 3; i >= 0; i--) {
			final int k = i;
			if (i == 3 && !fazNinho || i == 2 && !temRedutos)
				continue;
			fx = LivroAntigo.fita(g, font, toque, "fita" + (i + 1), fx, lv.y() + 2, 12, cores[i], nomes[i], i == lista, mx, my, () -> abrirLista(k)) - 4;
		}
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** "Nº 021" */
	private String numero() {
		return Textos.s("tela.numero", esp.noGaletario());
	}

	// ---------------------------------------------------------------- esquerda: a espécie

	private void paginaEsquerda(GuiGraphics g, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawString(font, numero(), x, y, VERMELHA, false);
		final String raridade = capturada ? Nomes.raridade(lingua, esp.raridade()) : "???";
		g.drawString(font, raridade, x + w - font.width(raridade), y, TINTA_SUAVE, false);

		final int escNome = font.width(esp.nome()) * 2 <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(escNome, escNome);
		g.drawString(font, esp.nome(), 0, 0, TINTA, false);
		g.pose().popMatrix();

		int ex = x;
		final int ey = y + 12 + 9 * escNome + 4;
		for (Elemento e : esp.elementos()) {
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ey - 2, 12, 12);
				ex += 14;
			}
			g.drawString(font, e.nome(lingua), ex, ey, LivroAntigo.tinta(e), false);
			ex += font.width(e.nome(lingua)) + 8;
		}

		// de baixo para cima: peso e ala, passiva, ficha (Nv 50)
		final int yRodape = y + h - 10;
		final String peso = capturada ? esp.peso(lingua) : "?? kg";
		final String alas = capturada ? esp.alas(lingua) : "???";
		g.drawString(font, peso, x, yRodape, TINTA_SUAVE, false);
		g.drawString(font, LivroAntigo.caber(font, alas, w - font.width(peso) - 8), x + w - Math.min(font.width(alas), w - font.width(peso) - 8),
				yRodape, TINTA_SUAVE, false);
		if (toque.ler("peso", x, yRodape - 1, w, 10, mx, my))
			dica.addAll(font.split(!capturada ? Textos.t("especie.peso.oculto") : alas.isEmpty() ? Textos.t("especie.peso.sem_ala")
					: Textos.t("especie.peso.dica", alas), 200));

		final String passiva = "◆ " + (!capturada ? "???" : esp.passiva() == null ? "-" : esp.passiva(lingua));
		final int yPassiva = yRodape - 12;
		g.drawString(font, LivroAntigo.caber(font, passiva, w), x, yPassiva, VERMELHA, false);
		final boolean naPassiva = toque.ler("passiva", x, yPassiva - 1, w, 10, mx, my);
		if (!capturada && naPassiva)
			dica.addAll(font.split(Textos.t("especie.passiva.oculta"), 200));
		if (capturada && naPassiva && esp.passivaDescricao() != null) {
			dica.addAll(font.split(Component.literal(passiva), 200));
			dica.addAll(font.split(Component.literal(esp.passivaDescricao(lingua)), 200));
		}

		// jeito de brigar (hábito do indomado): quem já viu a espécie pode ler, para se preparar antes de capturar
		int yHabito = yPassiva;
		if (esp.habito() != null) {
			yHabito -= 11;
			final boolean sabe = desc.conhecimento(esp.id()) != Descobertas.Conhecimento.DESCONHECIDA;
			g.drawString(font, LivroAntigo.caber(font, Textos.s("especie.briga", sabe ? esp.habito(lingua) : "???"), w), x, yHabito, TINTA, false);
			if (toque.ler("habito", x, yHabito - 1, w, 10, mx, my)) {
				dica.addAll(font.split(Textos.t("especie.briga.dica"), 200));
				dica.addAll(font.split(sabe ? Component.literal(esp.habito(lingua)) : Textos.t("especie.briga.oculta"), 200));
			}
		}

		// onde ela mora: quem a capturou sabe, e quem ouviu de um galista também
		final int yMora = yHabito - 11;
		final boolean sabeOnde = capturada || desc.pistas().containsKey(esp.id());
		if (!Pistas.onde(esp.id()).getString().isEmpty()) {
			yHabito = yMora;
			g.drawString(font, LivroAntigo.caber(font, Textos.s("especie.mora", sabeOnde ? Pistas.onde(esp.id()) : "???"), w), x, yMora, TINTA, false);
			if (toque.ler("mora", x, yMora - 1, w, 10, mx, my)) {
				dica.addAll(font.split(sabeOnde ? Pistas.texto(esp) : Textos.t("especie.mora.oculta"), 200));
				if (sabeOnde)
					for (String lugar : HabitatGaletos.andaPor(esp.id()))
						dica.addAll(font.split(Textos.t("despojos.tambem." + lugar.substring(lugar.indexOf(':') + 1)).withColor(0xFFC23D), 200));
			}
		}

		// ficha da espécie: atributos-base no nível 50, em 3 colunas × 2 linhas
		final int yAtr = yHabito - 27;
		final Atributo[] ordem = Atributo.values();
		final int cw = w / 3;
		if (Simples.ligado())
			for (Simples.Jeito j : Simples.Jeito.values())
				Simples.linha(g, font, j, capturada ? j.estrelas(esp) : -1, x + j.ordinal() % 2 * (w / 2 + 3), yAtr + j.ordinal() / 2 * 11 - 1, w / 2 - (j.ordinal() % 2 == 0 ? 1 : 3));
		for (int i = 0; !Simples.ligado() && i < ordem.length; i++) {
			final int ax = x + (i % 3) * cw, ay = yAtr + (i / 3) * 10;
			final String v = capturada ? String.valueOf(esp.base(ordem[i])) : "??";
			g.drawString(font, ordem[i].sigla(lingua), ax, ay, TINTA_SUAVE, false);
			g.drawString(font, v, ax + cw - 6 - font.width(v), ay, TINTA, false);
		}
		final int yTitAtr = yAtr - 11;
		g.drawString(font, Textos.s("especie.ficha"), x, yTitAtr, VERMELHA, false);
		final String nv = Textos.s(Simples.ligado() ? "simples.mais" : "simples.menos");
		final int nx = x + w - font.width(nv);
		final boolean troca = toque.por("detalhes", nx - 2, yTitAtr - 1, font.width(nv) + 2, 10, mx, my, () -> br.galetocraft.client.Opcoes.detalhes(Simples.ligado()));
		g.drawString(font, nv, nx, yTitAtr, troca ? VERMELHA : LivroAntigo.TINTA_VERDE, false);
		if (toque.ler("ficha", x, yTitAtr - 1, nx - 4 - x, yAtr + 21 - yTitAtr, mx, my) && (!Simples.ligado() || !capturada))
			dica.addAll(font.split(capturada ? Textos.t("especie.ficha.dica") : Textos.t("especie.ficha.oculta"), 200));

		// prancha com o modelo 3D de frente e a proporção de sexos no canto
		final int topo = ey + 13, base = yTitAtr - 5;
		final int x1 = x + 3, y1 = topo + 3, x2 = x + w - 3, y2 = base - 3;
		// no meio do espaço que sobra entre o que ela deixa e os trabalhos dela: quem tem asa larga não fica atrás dos desenhos
		giro.desenhar(g, font, toque, esp.id(), x1, y1, x2, y2, y2, 0.94f, (DESPOJOS - Oficios.larguraNoCanto(esp.id(), capturada)) / 2, mx, my, dica, Terreiro.TEXTO);
		final double pm = esp.probabilidadeMacho();
		if (!capturada)
			Cenario.letreiro(g, font, "♂ ? ♀ ?", x + 5, topo + 5, Terreiro.SUAVE);
		else if (pm >= 0.999)
			Cenario.letreiro(g, font, Textos.s("especie.so_macho"), x + 5, topo + 5, Cenario.MACHO);
		else if (pm <= 0.001)
			Cenario.letreiro(g, font, Textos.s("especie.so_femea"), x + 5, topo + 5, Cenario.FEMEA);
		else if (!Simples.ligado()) {
			final String m = "♂ " + Math.round(pm * 100) + "%", f = "♀ " + Math.round((1 - pm) * 100) + "%";
			// na tela pequena, um ao lado do outro: embaixo fica o que ela deixa
			final boolean lado = base - topo < 50;
			final int ml = Cenario.letreiro(g, font, m, x + 5, topo + 5, Cenario.MACHO);
			Cenario.letreiro(g, font, f, x + 5 + (lado ? ml + 1 : 0), topo + (lado ? 5 : 18), Cenario.FEMEA);
		}
		despojos(g, x + 5, base - 21, mx, my, dica);
		Oficios.canto(g, font, toque, esp.id(), capturada, x + w - 5, topo + 5, mx, my, dica);
	}

	/** O que ela deixa quando perde no mato: o de sempre e, com moldura dourada, o raro. */
	private void despojos(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Despojos.DaEspecie d = Despojos.de(esp.id());
		if (d == null)
			return;
		Terreiro.nicho(g, x, y, 18, 18, false);
		g.renderItem(d.deixa(), x + 1, y + 1);
		Terreiro.nicho(g, x + 20, y, 18, 18, true);
		g.renderItem(d.raro(), x + 21, y + 1);
		if (!toque.ler("despojos", x, y, DESPOJOS, 18, mx, my))
			return;
		dica.clear(); // o quadro em volta diz que o modelo gira
		dica.addAll(font.split(Textos.t("despojos.titulo").withColor(0xFFC23D), 200));
		dica.addAll(font.split(Textos.t("despojos.sempre", d.deixa().getHoverName()), 200));
		dica.addAll(font.split(Textos.t("despojos.raro", d.raro().getHoverName(), Despojos.chanceDoRaro(esp.raridade(), false)), 200));
	}

	// ---------------------------------------------------------------- direita: com quem faz ninho

	/** Os retratos de quem combina com ela; de quem a pessoa ainda não viu, só a sombra. */
	private void casais(GuiGraphics g, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Especie> pares = NinhoRegras.pares(esp);
		final long vistos = pares.stream().filter(this::viu).count();
		g.drawString(font, Textos.t("casais.titulo"), x, y, VERMELHA, false);
		final String n = vistos + "/" + pares.size();
		g.drawString(font, n, x + w - font.width(n), y, TINTA_SUAVE, false);
		if (toque.ler("casais", x, y - 1, w, 10, mx, my))
			dica.addAll(font.split(Textos.t("casais.titulo.dica"), 200));
		final int porLinha = Math.max(1, (w + 3) / (CARA + 3));
		for (int i = 0; i < pares.size(); i++) {
			final Especie e = pares.get(i);
			final boolean vista = viu(e);
			final int qx = x + i % porLinha * (CARA + 3), qy = y + 13 + i / porLinha * (CARA + 3);
			final boolean sobre = toque.ler("par." + e.id(), qx, qy, CARA, CARA, mx, my);
			g.fill(qx, qy, qx + CARA, qy + CARA, sobre ? 0x60A0783C : 0x30A0783C);
			figura(g, e.id(), qx + 1, qy + 1, CARA - 2, vista ? -1 : 0xB0241408);
			g.renderOutline(qx, qy, CARA, CARA, sobre ? VERMELHA : LivroAntigo.SEPIA_CLARA);
			if (!sobre)
				continue;
			dica.addAll(font.split(vista ? Component.literal(e.nome()) : Textos.t("casais.sombra"), 200));
			if (vista && umSexoSo(e) != null)
				dica.addAll(font.split(umSexoSo(e).withColor(0xFFC23D), 200));
		}
		// o que se deve saber dela antes de procurar um par
		int ly = y + 13 + Math.ceilDiv(pares.size(), porLinha) * (CARA + 3) + 5;
		final Component dela = umSexoSo(esp);
		for (Component linha : List.of(dela != null ? dela : Textos.t("casais.nasce"), Textos.t("casais.choca", NinhoRegras.demora(esp) / 1200)))
			for (FormattedCharSequence l : font.split(linha, w)) {
				g.drawString(font, l, x, ly, linha == dela ? VERMELHA : TINTA_SUAVE, false);
				ly += 10;
			}
	}

	private boolean viu(Especie e) {
		return desc.conhecimento(e.id()) != Descobertas.Conhecimento.DESCONHECIDA;
	}

	/** O aviso de quem só tem machos ou só tem fêmeas (null = tem dos dois). */
	private static net.minecraft.network.chat.@Nullable MutableComponent umSexoSo(Especie e) {
		return e.probabilidadeMacho() >= 1 ? Textos.t("casais.so_macho") : e.probabilidadeMacho() <= 0 ? Textos.t("casais.so_femea") : null;
	}

	// ---------------------------------------------------------------- direita: os golpes

	private void paginaDireita(GuiGraphics g, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		final Aprendizado ap = Aprendizado.get();
		final boolean mestre = lista == 1;
		final List<Aprendizado.Item> itens = Aprendizado.paraLer(mestre ? ap.porMestre(esp.numero()) : ap.porNivel(esp.numero()), lingua).stream()
				.sorted(Comparator.comparingInt(i -> mestre ? Plumas.MESTRES.indexOf(ap.quemEnsina(i).slug()) : 0)).toList(); // juntos, os de um mesmo Mestre
		g.drawString(font, mestre ? Textos.s("especie.mestre") : Textos.s("especie.nivel"), x, y, VERMELHA, false);
		// só os que já se conhece; dos outros, numa linha só, quantos faltam
		final List<Aprendizado.Item> sabidos = itens.stream().filter(i -> desc.conheceGolpe(esp.id(), i.id())).toList();
		final int faltam = itens.size() - sabidos.size(), linhas = sabidos.size() + (faltam > 0 ? 1 : 0);
		final String n = sabidos.size() + "/" + itens.size();
		g.drawString(font, n, x + w - font.width(n), y, TINTA_SUAVE, false);
		if (toque.ler("lista", x, y - 1, w, 10, mx, my))
			dica.addAll(font.split(mestre ? Textos.t("especie.mestre.dica") : Textos.t("especie.nivel.dica"), 200));
		int ly = y + 12;
		if (itens.isEmpty()) {
			for (FormattedCharSequence l : font.split(Textos.t("especie.sem_grade"), w)) {
				g.drawString(font, l, x, ly, TINTA_SUAVE, false);
				ly += 10;
			}
			return;
		}
		final int linha = Math.max(10, Math.min(11, (h - 12) / Math.max(1, linhas)));
		final int colNivel = mestre ? 7 : font.width("50") + 6;
		// rolagem quando a lista não cabe na página (a roda do mouse desce e sobe)
		final int cabe = Math.max(1, (y + h - ly - 9) / linha + 1), primeira = rolagem.medir(linhas, cabe); // linhas cujo texto cabe inteiro
		toque.lista(rolagem);
		for (Aprendizado.Item it : sabidos.subList(Math.min(primeira, sabidos.size()), Math.min(sabidos.size(), primeira + cabe))) {
			final boolean sobre = toque.ler("golpe." + it.id(), x, ly - 1, w, linha, mx, my);
			final boolean sabeNivel = desc.conheceNivel(esp.id(), it.id());
			final int c = LivroAntigo.tinta(it.elemento());
			if (sobre)
				g.fill(x - 2, ly - 1, x + w + 2, ly + 9, 0x30A0783C);
			if (mestre)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.simbolo(it.elemento())), x, ly - 1, 10, 10);
			else {
				g.fill(x, ly, x + 2, ly + 8, c);
				final String nv = sabeNivel ? String.valueOf(it.nivel()) : "?";
				g.drawString(font, nv, x + 4 + colNivel - 4 - font.width(nv), ly, TINTA_SUAVE, false);
			}
			final int nx = x + 6 + colNivel;
			final String nome = (it.exclusivo() ? "★ " : "") + it.nome(lingua);
			g.drawString(font, LivroAntigo.caber(font, nome, x + w - nx), nx, ly, it.exclusivo() ? VERMELHA : c, false);
			if (sobre) {
				dica.addAll(font.split(Component.literal(it.nome(lingua)).withColor(it.elemento() == null || it.elemento() == Elemento.NEUTRO
						? 0xFFF4E0 : it.elemento().cor), 200));
				final String sub = fatos(it.elemento() == null ? "" : it.elemento().nome(lingua), Simples.ligado() && !poder(it.id(), it.poder()).isEmpty() ? "" : Nomes.categoria(lingua, it.categoria()),
						poder(it.id(), it.poder()), custo(it.energia(), ""));
				dica.addAll(font.split(Component.literal(sub).withColor(0xDCC3A0), 200));
				if (it.descricao() != null)
					dica.addAll(font.split(Component.literal(it.descricao(lingua)), 200));
				if (it.exclusivo())
					dica.addAll(font.split(Textos.t("especie.assinatura")
							.withColor(0xFFC23D), 200));
				else if (mestre) {
					final int classe = Aprendizado.complexidade(it);
					dica.addAll(font.split(Textos.t("especie.mestre.quem", Mestres.nome(ap.quemEnsina(it).slug())).withColor(0x9FD0FF), 200));
					if (classe > 0)
						dica.addAll(font.split(Textos.t("mestres.forte." + classe).withColor(0xDCC3A0), 200));
				} else if (sabeNivel)
					dica.addAll(font.split(Textos.t("especie.nivel.aprende", it.nivel()).withColor(0xB8F0A0), 200));
				else
					dica.addAll(font.split(Textos.t("especie.nivel.visto").withColor(0xB8F0A0), 200));
			}
			ly += linha;
		}
		if (faltam > 0 && primeira + cabe >= linhas) {
			final boolean sobre = toque.ler("golpe.faltam", x, ly - 1, w, linha, mx, my);
			if (sobre)
				g.fill(x - 2, ly - 1, x + w + 2, ly + 9, 0x20A0783C);
			g.fill(x, ly, x + 2, ly + 8, LivroAntigo.SEPIA_CLARA);
			g.drawString(font, Textos.s("especie.faltam", faltam), x + 6 + colNivel, ly, LivroAntigo.SEPIA, false);
			if (sobre)
				dica.addAll(font.split(mestre ? Textos.t("especie.mestre.oculto") : Textos.t("especie.nivel.oculto"), 200));
		}
		toque.lista(null);
		rolagem.setas(g, font, toque, x + w - 6, y + 10, y + h - 8, mx, my);
	}

	@Override
	public void tick() {
		if (lista == 2)
			redutos.tick();
	}

	/** Para o teste automático: o meio do botão de desfazer do reduto i. */
	public double[] testeReduto(int i) {
		return toque.meio("desfazer" + i);
	}

	/** Para o teste automático: o meio do "mais ›" (ou "menos ›"). */
	public double[] testeDetalhes() {
		return toque.meio("detalhes");
	}

	/** Para o teste automático: gira o modelo (graus). */
	public void girar(float graus, float inclinacao) {
		giro.definir(graus, inclinacao);
	}
}
