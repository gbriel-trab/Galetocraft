package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.mato.Milho;
import br.galetocraft.ninho.Anilha;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.NinhoDeChocoBlock;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.ninho.Ovo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O ninho de choco. Vazio, escolhe-se a mãe de um lado e o pai do outro, com o ovo que sai deles no meio. Com ovo, a pessoa decide
 * a quem o filhote puxa, quem lhe ensina o primeiro golpe e, quando o ovo está pronto, abre. As contas são as de {@link NinhoRegras},
 * as mesmas do servidor.
 */
public class TelaNinho extends TelaBase {
	private static final int LARGURA = 404, ALTURA = 226, PALCO_A = 88, METADE = 112, COLUNA = 186, LADO = 22, POR_LINHA = 7, FILEIRAS = 3;
	private static final int LINHA = 13, GOLPES = 4, CELULA = 36, ANEL = 18;
	/** Daqui para cima, o Sangue garantido aparece em ouro. */
	private static final int FORTE = 30;
	/** Mais longe que isto a tela fecha (o servidor aceita até 8 blocos). */
	private static final double LONGE = 7.5;
	private static final int MAE = 0, PAI = 1;

	private final BlockPos onde;
	private final @Nullable UUID[] casal = new UUID[2];
	private final Rolagem[] listas = { new Rolagem("0"), new Rolagem("1") };
	private final Rolagem golpes = new Rolagem("g");
	/** Quem está mostrando o que ensina. */
	private @Nullable UUID professor;
	private int agora, ponteiro, mandou = -100;
	/** A anilha que se escolheu, antes de o ovo sair (null = nenhuma), e em qual dos dois. */
	private @Nullable Anilha anilha;
	private int comAnilha;

	public TelaNinho(BlockPos onde) {
		super(Textos.t("ninho.titulo"));
		this.onde = onde;
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA : EquipeTreinador.de(minecraft.player);
	}

	private @Nullable Ovo ovo() {
		return Ninhada.em(minecraft.player, GlobalPos.of(minecraft.level.dimension(), onde));
	}

	private static Especie especie(Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	/** Quanto falta, em palavras curtas: minutos ou, no fim, segundos. */
	static Component tempo(long ticks) {
		return ticks > 1200 ? Textos.t("ninho.minutos", Math.ceilDiv(ticks, 1200)) : Textos.t("ninho.segundos", Math.max(1, Math.ceilDiv(ticks, 20)));
	}

	@Override
	public void tick() {
		agora++;
		if (minecraft == null || minecraft.player == null || !minecraft.player.position().closerThan(Vec3.atCenterOf(onde), LONGE)
				|| !minecraft.level.getBlockState(onde).is(NinhoDeChocoBlock.BLOCO))
			onClose();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		if (minecraft == null || minecraft.player == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		ponteiro = mx;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5, dentro = x + 10, w = LARGURA - 20, topo = y + 12;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, dentro, topo, w, PALCO_A, 0xFF7A4A1E);
		g.fillGradient(dentro, topo + PALCO_A - 30, dentro + w, topo + PALCO_A, 0x00140A04, 0xC0140A04);
		g.renderOutline(dentro - 1, topo - 1, w + 2, PALCO_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_DOURADO);
		final Ovo ovo = ovo();
		if (ovo == null)
			escolherCasal(g, x, topo, mx, my, dica);
		else
			chocando(g, ovo, x, topo, mx, my, dica, tick);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void noPalco(GuiGraphics g, Guardado quem, int x, int topo, boolean esquerda) {
		final int dentro = x + 10, w = LARGURA - 20, gx = esquerda ? dentro + 2 : dentro + w - 112, lado = esquerda ? dentro : dentro + w - METADE;
		// cada um no lugar de onde vem; o ninho fica no meio dos dois
		Cenario.quadro(g, quem.especie(), lado, topo, METADE, PALCO_A, Cenario.pes(topo + 1, topo + PALCO_A - 11, 0.84f), ponteiro, topo + PALCO_A / 2);
		g.fillGradient(lado + 2, topo + PALCO_A - 24, lado + METADE - 2, topo + PALCO_A - 2, 0x00140A04, 0xD0140A04);
		modeloGirado(g, quem.especie(), gx, topo + 1, gx + 110, topo + PALCO_A - 11, esquerda ? -48 : 48, 6, 0.84f);
		final String sinal = quem.individuo().sexo().simbolo + " ", inteiro = sinal + Apelidos.nome(quem).getString();
		// o nome fica dentro do quadro dele; o apelido só aparece quando cabe inteiro
		final String n = font.width(inteiro) <= METADE - 10 ? inteiro
				: LivroAntigo.caber(font, sinal + Apelidos.chamado(quem.especie(), quem.memoria().apelido()), METADE - 10);
		g.drawString(font, n, esquerda ? dentro + 5 : dentro + w - 5 - font.width(n), topo + PALCO_A - 11, Terreiro.TEXTO, true);
	}

	/** O lugar de quem ainda não foi escolhido: o contorno de um galeto, com o sinal de macho ou de fêmea. */
	private void vago(GuiGraphics g, int x, int topo, boolean esquerda) {
		final int lado = esquerda ? x + 10 : x + LARGURA - 10 - METADE, cx = lado + METADE / 2;
		Terreiro.nicho(g, lado, topo, METADE, PALCO_A, false);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), cx - 28, topo + 10, 56, 56, 0xA08A6038);
		final Sexo sexo = esquerda ? Sexo.FEMEA : Sexo.MACHO;
		g.drawCenteredString(font, sexo.simbolo, cx, topo + PALCO_A - 13, esquerda ? Cenario.FEMEA : Cenario.MACHO);
	}

	/** De quem é filho um ovo achado: só a sombra. */
	private void sombra(GuiGraphics g, int x, int topo, boolean esquerda) {
		final int dentro = x + 10, w = LARGURA - 20, cx = esquerda ? dentro + 57 : dentro + w - 57;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), cx - 28, topo + 12, 56, 56, 0x80301808);
		g.drawCenteredString(font, "?", cx, topo + 36, Terreiro.SUAVE);
		g.drawCenteredString(font, Textos.t("linhagem.do_mato"), cx, topo + PALCO_A - 11, Terreiro.SUAVE);
	}

	/** O ovo de uma espécie, com a cara dela na casca. */
	private static void casca(GuiGraphics g, String especie, int cx, int y, int lado, int cor) {
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/item/especie_spawn_egg.png".replace("especie", especie)), cx - lado / 2, y, 0, 0, lado, lado, 32, 32, 32, 32, cor);
	}

	private void noMeio(GuiGraphics g, Component texto, int cx, int y, int cor) {
		g.drawCenteredString(font, texto, cx, y, cor);
	}

	// ---------------------------------------------------------------- o ninho vazio

	/** Por que este não serve de jeito nenhum agora (null = serve, ainda que não com o par escolhido). */
	private @Nullable Component impede(Guardado g) {
		if (!NinhoRegras.fazNinho(especie(g)))
			return Textos.t("ninho.lenda");
		return Ninhada.choca(minecraft.player, g.id()) != null ? Textos.t("ninho.ocupada") : null;
	}

	private static String alas(Especie e) {
		return Stream.of(e.alaPrincipal(), e.alaSecundaria()).filter(java.util.Objects::nonNull).distinct().map(a -> Nomes.ala(Lingua.daTela(), a))
				.collect(java.util.stream.Collectors.joining(" · "));
	}

	private void escolher(int lado, Guardado quem) {
		casal[lado] = quem.id().equals(casal[lado]) ? null : quem.id();
		// com quem não combina, quem estava do outro lado dá a vez
		final Guardado par = casal[1 - lado] == null ? null : equipe().achar(casal[1 - lado]);
		if (casal[lado] != null && par != null && !NinhoRegras.combinam(especie(quem), especie(par)))
			casal[1 - lado] = null;
	}

	/** Para o teste automático: escolhe os dois. */
	public void testeCasal(UUID mae, UUID pai) {
		casal[MAE] = mae;
		casal[PAI] = pai;
	}

	private void escolherCasal(GuiGraphics g, int x, int topo, int mx, int my, List<FormattedCharSequence> dica) {
		final EquipeTreinador eq = equipe();
		final Guardado[] dois = new Guardado[2];
		for (int i = 0; i < 2; i++) {
			dois[i] = casal[i] == null ? null : eq.achar(casal[i]);
			if (dois[i] != null && impede(dois[i]) != null)
				dois[i] = null;
			if (dois[i] != null)
				noPalco(g, dois[i], x, topo, i == MAE);
			else
				vago(g, x, topo, i == MAE);
		}
		final int cx = x + LARGURA / 2, ly = topo + PALCO_A + 6;
		final boolean par = dois[MAE] != null && dois[PAI] != null && NinhoRegras.recusa(dois[MAE], dois[PAI]) == null;
		if (par) {
			final Especie nasce = NinhoRegras.nasce(especie(dois[MAE]), especie(dois[PAI]));
			casca(g, nasce.id(), cx - 54, topo + 10, 48, -1);
			previa(g, dois[MAE], dois[PAI], cx - 28, topo + 4, mx, my, dica);
			noMeio(g, Textos.t("ninho.nasce", nasce.nome()), cx, topo + PALCO_A - 22, Terreiro.DOURADO);
			noMeio(g, tempo(NinhoRegras.comCalor(NinhoRegras.demora(nasce, minecraft.player), NinhoRegras.esquenta(especie(dois[MAE])))), cx, topo + PALCO_A - 11, Terreiro.SUAVE);
			if (toque.ler("nasce", cx - 76, topo + 8, 46, 48, mx, my) || toque.ler("nasce.nome", cx - 76, topo + PALCO_A - 24, 152, 22, mx, my)) {
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(nasce == especie(dois[MAE]) ? "ninho.nasce.mae" : "ninho.nasce.pai", nasce.nome())));
				dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("ninho.frio")));
			}
		} else {
			g.blit(RenderPipelines.GUI_TEXTURED, net.minecraft.resources.Identifier.withDefaultNamespace("textures/item/egg.png"), cx - 28, topo + 12, 0, 0, 56, 56, 16, 16, 16, 16,
					0xB0301808);
			g.drawCenteredString(font, "?", cx, topo + 38, Terreiro.SUAVE);
		}
		for (int i = 0; i < 2; i++)
			if (dois[i] != null)
				anilha(g, i, i == MAE ? x + 14 : x + LARGURA - 14 - ANEL, topo + 4, mx, my, dica);
		final List<Guardado> todos = eq.todos();
		lista(g, MAE, todos.stream().filter(q -> q.individuo().sexo() == Sexo.FEMEA).toList(), dois[PAI], x + 10, ly, mx, my, dica);
		lista(g, PAI, todos.stream().filter(q -> q.individuo().sexo() == Sexo.MACHO).toList(), dois[MAE], x + LARGURA - 10 - COLUNA, ly, mx, my, dica);

		final int tem = Ninhada.milho(minecraft.player), custa = NinhoRegras.N.milho();
		final boolean cheia = Ninhada.de(minecraft.player).size() >= NinhoRegras.N.ovos(), comMilho = minecraft.player.hasInfiniteMaterials() || tem >= custa,
				pode = par && !cheia && comMilho && agora - mandou > 20;
		final Component texto = cheia ? Textos.t("ninho.cheia", NinhoRegras.N.ovos()) : !par ? Textos.t("ninho.escolha")
				: comMilho ? Textos.t("ninho.botar", custa) : Textos.conta("ninho.falta_milho", custa - tem);
		final int bw = 214, bx = cx - bw / 2, by = topo - 12 + ALTURA - 27;
		if (botao(g, "botar", bx, by, bw, 19, texto.getString(), pode, mx, my, () -> {
			mandou = agora;
			final Anilha posta = anilha != null && tem(anilha) ? anilha : null;
			ClientPlayNetworking.send(new Ninhada.Botar(onde, casal[MAE], casal[PAI], posta == null ? "" : posta.id, comAnilha == MAE));
		}))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.botar.dica")));
		g.renderItem(new ItemStack(Milho.ESPIGA), bx + bw + 4, by + 1);
		g.drawString(font, minecraft.player.hasInfiniteMaterials() ? "∞" : Integer.toString(tem), bx + bw + 22, by + 6, comMilho ? Terreiro.TEXTO : 0xFFFF9A7A, true);
	}

	/** O que pode sair deste casal: cada atributo nunca vem abaixo do mais fraco dos dois. */
	private void previa(GuiGraphics g, Guardado mae, Guardado pai, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		for (Atributo a : Atributo.values()) {
			final int iy = y + 10 * a.ordinal(), piso = NinhoRegras.piso(mae, pai, a);
			final String nome = a.nome(Lingua.daTela()), n = piso + "+";
			g.drawString(font, nome, x, iy, Terreiro.SUAVE, true);
			g.drawString(font, n, x + 106 - font.width(n), iy, piso >= FORTE ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			if (toque.ler("piso." + a.name(), x - 2, iy - 1, 110, 10, mx, my))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.piso", nome, piso)));
		}
	}

	private boolean tem(Anilha a) {
		return minecraft.player.hasInfiniteMaterials() || minecraft.player.getInventory().countItem(a.item) > 0;
	}

	/** A anilha de um dos dois: cada clique põe a próxima que a pessoa tem, e depois tira. */
	private void anilha(GuiGraphics g, int lado, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		if (anilha != null && !tem(anilha))
			anilha = null;
		final Anilha posta = comAnilha == lado ? anilha : null;
		final List<Anilha> tenho = Stream.of(Anilha.values()).filter(this::tem).toList();
		final boolean sobre = tenho.isEmpty() ? toque.ler("anilha." + lado, x, y, ANEL, ANEL, mx, my) : toque.por("anilha." + lado, x, y, ANEL, ANEL, mx, my, () -> {
			final int proxima = posta == null ? 0 : tenho.indexOf(posta) + 1;
			anilha = proxima < tenho.size() ? tenho.get(proxima) : null;
			comAnilha = lado;
		});
		anel(g, x, y, posta, sobre);
		if (!sobre)
			return;
		if (posta != null)
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, posta.item.getName(new ItemStack(posta.item))));
		dica.addAll(Galinheiro.frase(font, 0xFFF4E0, posta != null ? Textos.t("ninho.anilha.posta", Textos.t(lado == MAE ? "ninho.anilha.da_mae" : "ninho.anilha.do_pai"))
				: Textos.t(tenho.isEmpty() ? "ninho.anilha.falta" : "ninho.anilha.nenhuma")));
	}

	private void anel(GuiGraphics g, int x, int y, @Nullable Anilha qual, boolean sobre) {
		g.fill(x, y, x + ANEL, y + ANEL, qual != null ? 0xFF5A3A22 : 0x90201008);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Galinheiro.sprite("anilha"), x + 3, y + 3, ANEL - 6, ANEL - 6, qual != null ? qual.cor : 0x60FFF4E0);
		g.renderOutline(x, y, ANEL, ANEL, sobre ? BRANCO : qual != null ? COR_BORDA : COR_BORDA_FRACA);
	}

	/** Os galetos de um sexo, do Bando e do Plantel. Os que não combinam com o par ficam apagados. */
	private void lista(GuiGraphics g, int lado, List<Guardado> quem, @Nullable Guardado par, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawString(font, Textos.t(lado == MAE ? "ninho.maes" : "ninho.pais"), x, y, Terreiro.DOURADO, true);
		final int ly = y + 11, h = FILEIRAS * (LADO + 2) + 2;
		Terreiro.nicho(g, x, ly, COLUNA, h, false);
		if (quem.isEmpty()) {
			final List<FormattedCharSequence> linhas = font.split(Textos.t(lado == MAE ? "ninho.sem_mae" : "ninho.sem_pai"), COLUNA - 16);
			for (int i = 0; i < linhas.size(); i++)
				g.drawCenteredString(font, linhas.get(i), x + COLUNA / 2, ly + h / 2 - 5 * linhas.size() + 10 * i, Terreiro.SUAVE);
			return;
		}
		final int primeira = listas[lado].medir(Math.ceilDiv(quem.size(), POR_LINHA), FILEIRAS);
		listas[lado].setasNaMadeira(g, font, toque, x + COLUNA, y, mx, my);
		toque.lista(listas[lado]);
		for (int i = 0; i < FILEIRAS * POR_LINHA && primeira * POR_LINHA + i < quem.size(); i++) {
			final Guardado q = quem.get(primeira * POR_LINHA + i);
			final int qx = x + 10 + i % POR_LINHA * (LADO + 2), qy = ly + 2 + i / POR_LINHA * (LADO + 2);
			final Component impede = impede(q);
			final boolean este = q.id().equals(casal[lado]) && impede == null, combina = impede == null && (par == null || NinhoRegras.combinam(especie(q), especie(par)));
			final String nome = (lado == MAE ? "mae." : "pai.") + q.id();
			final boolean sobre = impede == null ? toque.por(nome, qx, qy, LADO, LADO, mx, my, () -> escolher(lado, q)) : toque.ler(nome, qx, qy, LADO, LADO, mx, my);
			g.fill(qx, qy, qx + LADO, qy + LADO, este ? 0xFF6E4A1C : 0xC0201008);
			figura(g, q.especie(), qx + 1, qy + 1, LADO - 2, combina ? 0xFFFFFFFF : 0x50FFFFFF);
			g.renderOutline(qx, qy, LADO, LADO, este ? COR_BORDA : sobre ? BRANCO : combina ? 0xFF9A7A3A : COR_BORDA_FRACA);
			if (sobre) {
				dica.addAll(Galinheiro.dicaComPena(font, q));
				if (NinhoRegras.fazNinho(especie(q)))
					dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("ninho.ala", alas(especie(q)))));
				if (impede != null || !combina)
					dica.addAll(Galinheiro.frase(font, 0xFF9A7A, impede != null ? impede : Textos.t("ninho.nao_combina", especie(par).nome())));
			}
		}
		toque.lista(null);
	}

	// ---------------------------------------------------------------- com ovo

	private void chocando(GuiGraphics g, Ovo ovo, int x, int topo, int mx, int my, List<FormattedCharSequence> dica, float tick) {
		ovo.mae().ifPresentOrElse(m -> noPalco(g, m, x, topo, true), () -> sombra(g, x, topo, true));
		ovo.pai().ifPresentOrElse(p -> noPalco(g, p, x, topo, false), () -> sombra(g, x, topo, false));
		final Anilha posta = Anilha.de(ovo.anilha().qual());
		if (posta != null) {
			final int ax = ovo.anilha().naMae() ? x + 14 : x + LARGURA - 14 - ANEL;
			final boolean sobre = toque.ler("anilha", ax, topo + 4, ANEL, ANEL, mx, my);
			anel(g, ax, topo + 4, posta, sobre);
			if (sobre)
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.anilha.posta", Textos.t(ovo.anilha().naMae() ? "ninho.anilha.da_mae" : "ninho.anilha.do_pai"))));
		}
		final long hora = Ninhada.agora(minecraft.level);
		final boolean pronto = ovo.pronto(hora);
		final Especie esp = DadosGaletocraft.get().especie(ovo.especie());
		final int cx = x + LARGURA / 2, ly = topo + PALCO_A + 6;
		final float vez = (agora + tick) % 40;
		casca(g, ovo.especie(), cx + (pronto && vez < 14 ? Math.round(Mth.sin(vez * 1.6f) * 2.5f) : 0), topo + 4, 56, -1);
		noMeio(g, Component.literal(esp.nome()), cx, topo + PALCO_A - 27, Terreiro.TEXTO);
		tempo(g, ovo, esp, hora, pronto, cx, topo + PALCO_A - 14, mx, my, dica);
		if (ovo.semPais())
			achado(g, x + 10, ly);
		else
			puxou(g, ovo, x + 10, ly, mx, my, dica);
		ensina(g, ovo, x + LARGURA - 10 - COLUNA, ly, mx, my, dica);

		final int bw = 214, by = topo - 12 + ALTURA - 27;
		final boolean pode = pronto && ovo.faltaEscolher() == 0 && agora - mandou > 20;
		final Component texto = !pronto ? Textos.t("ninho.abre_em", tempo(ovo.restam(hora)))
				: ovo.faltaEscolher() > 0 ? Textos.t(ovo.certos().isEmpty() ? "ninho.puxou.falta" : "ninho.puxou.falta.2") : Textos.t("ninho.abrir");
		botao(g, "abrir", cx - bw / 2, by, bw, 19, texto.getString(), pode, mx, my, () -> {
			ClientPlayNetworking.send(new Ninhada.Nascer(ovo.id()));
			onClose(); // o resto acontece no ninho
		});
		final int lw = (w() - bw) / 2 - 6;
		if (botao(g, "levar", cx + bw / 2 + 6, by, lw, 19, LivroAntigo.caber(font, Textos.s("ninho.levar"), lw - 6), true, mx, my, () -> {
			ClientPlayNetworking.send(new Ninhada.Levar(ovo.id()));
			onClose();
		}))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.levar.dica")));
		if (ovo.duasFamilias())
			familia(g, ovo, x + 10, by, lw, mx, my, dica);
	}

	private static int w() {
		return LARGURA - 20;
	}

	/** Entre duas famílias, qual ele leva: clicar troca. */
	private void familia(GuiGraphics g, Ovo ovo, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final Lingua l = Lingua.daTela();
		final boolean sobre = toque.por("familia", x, y, w, 19, mx, my, () -> ClientPlayNetworking.send(new Ninhada.DaFamilia(ovo.id(), !ovo.escolha().familiaDoPai())));
		g.fill(x, y, x + w, y + 19, LivroAntigo.misturar(ovo.familia().tinta(), 0xFF1A0E08, 0.55));
		g.renderOutline(x, y, w, 19, sobre ? BRANCO : ovo.familia().tinta());
		g.drawCenteredString(font, LivroAntigo.caber(font, ovo.familia().curto(l), w - 6), x + w / 2, y + 6, Terreiro.TEXTO);
		if (sobre)
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.familia.dica", ovo.familiaDaMae().completo(l), ovo.familiaDoPai().completo(l))));
	}

	/** No lugar de "Puxou a quem?", o que se sabe de um ovo que ninguém viu ser posto. */
	private void achado(GuiGraphics g, int x, int y) {
		g.drawCenteredString(font, Textos.t("ninho.achado"), x + COLUNA / 2, y, Terreiro.DOURADO);
		Terreiro.nicho(g, x, y + 11, COLUNA, 6 * LINHA - 1, false);
		final List<FormattedCharSequence> linhas = font.split(Textos.t("ninho.achado.texto"), COLUNA - 16);
		for (int i = 0; i < linhas.size(); i++)
			g.drawCenteredString(font, linhas.get(i), x + COLUNA / 2, y + 11 + 3 * LINHA - 5 * linhas.size() + 10 * i, Terreiro.TEXTO);
	}

	/** A barra do choco, com a chama de quem tem fogo por perto. */
	private void tempo(GuiGraphics g, Ovo ovo, Especie esp, long hora, boolean pronto, int cx, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final int w = 84, bx = cx - w / 2;
		final double foi = 1 - (double) NinhoRegras.semCalor(ovo.restam(hora), ovo.quente()) / NinhoRegras.demora(esp);
		g.fill(bx, y, bx + w, y + 8, 0xFF1A0E08);
		g.fill(bx + 1, y + 1, bx + 1 + (int) Math.round((w - 2) * Math.clamp(foi, 0, 1)), y + 7, pronto ? COR_BORDA : ovo.quente() ? 0xFFEE7A2A : 0xFFC98A3A);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(Elemento.FOGO)), bx + w + 3, y - 2, 11, 11, ovo.quente() ? -1 : 0x50FFFFFF);
		if (toque.ler("tempo", bx, y - 2, w + 15, 12, mx, my)) {
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, pronto ? Textos.t("ninho.pronto.dica") : Textos.t("ninho.abre_em", tempo(ovo.restam(hora)))));
			if (!pronto)
				dica.addAll(Galinheiro.frase(font, ovo.quente() ? 0xFFB070 : Galinheiro.DICA_SUAVE, Textos.t(ovo.quente() ? "ninho.quente" : "ninho.frio")));
		}
	}

	/** Puxou a quem? Uma linha por atributo, o Sangue da mãe de um lado e o do pai do outro: toca-se no que vem certo. */
	private void puxou(GuiGraphics g, Ovo ovo, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawCenteredString(font, Textos.t("ninho.puxou"), x + COLUNA / 2, y, Terreiro.DOURADO);
		g.drawString(font, Sexo.FEMEA.simbolo, x + CELULA / 2 - 3, y, Terreiro.TEXTO, true);
		g.drawString(font, Sexo.MACHO.simbolo, x + COLUNA - CELULA / 2 - 3, y, Terreiro.TEXTO, true);
		final Guardado mae = ovo.mae().get(), pai = ovo.pai().get();
		for (Atributo a : Atributo.values()) {
			final int iy = y + 11 + a.ordinal() * LINHA, dela = mae.individuo().sangue(a), dele = pai.individuo().sangue(a), piso = NinhoRegras.piso(mae, pai, a);
			sangue(g, ovo, a, true, dela, dela >= dele, x, iy, mx, my, dica);
			sangue(g, ovo, a, false, dele, dele >= dela, x + COLUNA - CELULA, iy, mx, my, dica);
			// no meio, o que já se sabe dele: o que vem certo, em ouro, ou de quanto para cima ele sai
			final boolean certoDela = ovo.vemCerto(a, true), certo = certoDela || ovo.vemCerto(a, false);
			final String nome = a.nome(Lingua.daTela()), n = certo ? Integer.toString(certoDela ? dela : dele) : piso + "+";
			final int nx = x + CELULA + 5, ate = x + COLUNA - CELULA - 5;
			g.drawString(font, nome, nx, iy + 2, certo ? Terreiro.TEXTO : Terreiro.SUAVE, true);
			g.drawString(font, n, ate - font.width(n), iy + 2, certo ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			if (toque.ler("piso." + a.name(), nx - 2, iy, ate - nx + 4, LINHA - 1, mx, my))
				dica.addAll(Galinheiro.frase(font, certo ? 0xFFC23D : 0xFFF4E0, Textos.t(certo ? "ninho.piso.certo" : "ninho.piso", nome, certo ? n : piso)));
		}
	}

	private void sangue(GuiGraphics g, Ovo ovo, Atributo a, boolean daMae, int valor, boolean maior, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final boolean este = ovo.vemCerto(a, daMae);
		final boolean sobre = toque.por((daMae ? "mae." : "pai.") + a.name(), x, y, CELULA, LINHA - 1, mx, my,
				() -> ClientPlayNetworking.send(new Ninhada.Puxar(ovo.id(), a.ordinal(), daMae)));
		final int cheio = Math.round((CELULA - 2) * valor / (float) Individuo.SANGUE_MAX), fim = y + LINHA - 1;
		g.fill(x, y, x + CELULA, fim, 0xFF1A0E08);
		// a barra cresce do meio da tela para fora, dos dois lados
		g.fill(daMae ? x + CELULA - 1 - cheio : x + 1, y + 1, daMae ? x + CELULA - 1 : x + 1 + cheio, fim - 1, este ? 0xFFC98A1E : maior ? 0xFF8A3A2A : 0xFF5A3026);
		g.drawCenteredString(font, (este ? "✔ " : "") + valor, x + CELULA / 2, y + 2, maior || este ? Terreiro.TEXTO : Terreiro.SUAVE);
		final Anilha posta = ovo.anilha().naMae() == daMae ? Anilha.de(ovo.anilha().qual()) : null;
		g.renderOutline(x, y, CELULA, LINHA - 1, este ? COR_BORDA : sobre ? BRANCO : posta != null ? posta.cor : COR_BORDA_FRACA);
		if (sobre) {
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t(daMae ? "ninho.puxou.mae" : "ninho.puxou.pai", a.nome(Lingua.daTela()), valor)));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("ninho.puxou.dica")));
		}
	}

	private Component papel(Ovo ovo, Guardado quem) {
		return Textos.t(ovo.mae().filter(m -> m.id().equals(quem.id())).isPresent() ? "ninho.mae" : ovo.pai().filter(p -> p.id().equals(quem.id())).isPresent() ? "ninho.pai"
				: "ninho.padrinho");
	}

	/** O primeiro golpe: os rostos de quem pode ensinar e o que o escolhido ensina. */
	private void ensina(GuiGraphics g, Ovo ovo, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> quem = Ninhada.professores(equipe(), ovo);
		final Guardado este = Stream.of(professor, ovo.escolha().professor().orElse(null)).filter(java.util.Objects::nonNull)
				.flatMap(id -> quem.stream().filter(q -> q.id().equals(id))).findFirst().orElse(quem.isEmpty() ? null : quem.getFirst());
		g.drawString(font, Textos.t("ninho.golpe"), x, y, Terreiro.DOURADO, true);
		if (toque.ler("golpe.titulo", x, y - 1, COLUNA - 28, 11, mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("ninho.golpe.dica")));
		for (int i = 0; i < quem.size(); i++) {
			final Guardado q = quem.get(i);
			final int qx = x + i * (LADO + 2) + (i > 1 && !ovo.semPais() ? 6 : 0), qy = y + 11;
			final boolean ele = q == este, sobre = toque.por("professor." + q.id(), qx, qy, LADO, LADO, mx, my, () -> {
				professor = q.id();
				golpes.topo();
			});
			g.fill(qx, qy, qx + LADO, qy + LADO, ele ? 0xFF5A3A22 : 0xC0201008);
			figura(g, q.especie(), qx + 1, qy + 1, LADO - 2, ele || sobre ? 0xFFFFFFFF : 0xB0FFFFFF);
			g.renderOutline(qx, qy, LADO, LADO, ele ? COR_BORDA : sobre ? BRANCO : COR_BORDA_FRACA);
			if (ovo.escolha().professor().filter(q.id()::equals).isPresent())
				g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("compadre"), qx + LADO - 8, qy - 2, 9, 9);
			if (sobre) {
				dica.addAll(Galinheiro.frase(font, 0xFFC23D, papel(ovo, q)));
				dica.addAll(Galinheiro.dica(font, q));
			}
		}
		final Lingua l = Lingua.daTela();
		// um ovo sem pais, com o Bando vazio, não tem quem lhe ensine nada
		final List<Aprendizado.Item> itens = este == null ? List.of() : Aprendizado.paraLer(Compadres.ensina(este, NinhoRegras.aluno(ovo)), l);
		final int ly = y + 11 + LADO + 3;
		Terreiro.nicho(g, x, ly, COLUNA, GOLPES * LINHA + 2, false);
		if (itens.isEmpty())
			g.drawCenteredString(font, Textos.s(este == null ? "ninho.golpe.ninguem" : "compadres.nada"), x + COLUNA / 2, ly + 22, Terreiro.SUAVE);
		final int primeiro = golpes.medir(itens.size(), GOLPES);
		golpes.setasNaMadeira(g, font, toque, x + COLUNA, y, mx, my);
		toque.lista(golpes);
		for (int i = 0; i < GOLPES && primeiro + i < itens.size(); i++) {
			final Aprendizado.Item item = itens.get(primeiro + i);
			final int iy = ly + 1 + i * LINHA;
			final boolean marcado = item.id().equals(ovo.golpe()) && ovo.escolha().professor().filter(este.id()::equals).isPresent();
			final boolean sobre = toque.por("golpe." + item.id(), x + 1, iy, COLUNA - 2, LINHA, mx, my,
					() -> ClientPlayNetworking.send(new Ninhada.Ensinar(ovo.id(), este.id(), marcado ? "" : item.id())));
			TelaCompadres.golpe(g, font, item, x + 1, iy, COLUNA - 2, marcado, sobre);
			if (sobre)
				dica.addAll(DicaGolpe.linhas(font, item));
		}
		toque.lista(null);
	}

	// ---------------------------------------------------------------- as listas

	private Rolagem sobAMao() {
		return ovo() != null ? golpes : listas[ponteiro < width / 2 ? MAE : PAI];
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return sobAMao().roda(sy);
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		return sobAMao().tecla(evento) || super.keyPressed(evento);
	}
}
