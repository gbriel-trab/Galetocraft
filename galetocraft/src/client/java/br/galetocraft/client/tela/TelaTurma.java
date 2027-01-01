package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.casa.BaseNoMundo;
import br.galetocraft.regiao.Recanto;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.registro.AbaDoMod;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Jeito;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.Expediente;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.BaseNaTela;
import br.galetocraft.trabalho.base.BaseNaTela.Acao;
import br.galetocraft.trabalho.base.BaseNaTela.Estado;
import br.galetocraft.trabalho.base.BaseNaTela.Linha;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Mimo;
import br.galetocraft.trabalho.base.MimosDaBase;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A aba Base do poleiro. À esquerda, o nível da base e as três metas do próximo; à direita, os postos, cada um com quem está nele, a
 * barrinha e o interruptor; embaixo, os moradores: tocar num e depois num posto prende um no outro, e tocar de novo solta. De segundo em
 * segundo o servidor conta como está tudo.
 */
public final class TelaTurma extends TelaBase {
	private static final int LARGURA = 376, CELULA = 34, LINHA = 23, ESQUERDA = 138, PE = 47;
	/** De quantos em quantos ticks a tela pergunta ao servidor. */
	private static final int PERGUNTA = 20;
	/** Uma barra parada não anda sozinha; a que anda segue o relógio entre uma resposta e outra. */
	private static final double MILIS_POR_TICK = 50;
	private static final double LONGE = 7.5;
	/** O que apressa o trabalho, na ordem em que a dica conta. */
	private static final List<String> BOAS = List.of("do_dia", "nivel", "mimos", "obra_prima", "cocho", "jeito", "em_casa", "dom", "dinamo", "compadres", "cuidado");
	private static final int APAGADO = 0x70FFFFFF, CHEIO = 0xFFFFFFFF;

	private final Moradores.Abrir aberto;
	private @Nullable Estado estado;
	private long chegou;
	private int x0, y0, altura, desde;
	/** O morador na mão: o próximo posto tocado é dele. */
	private @Nullable UUID escolhido;
	private final List<FormattedCharSequence> dica = new ArrayList<>();

	public TelaTurma(Moradores.Abrir aberto) {
		super(Textos.t("poleiro.titulo"));
		this.aberto = aberto;
	}

	@Override
	protected void init() {
		altura = TelaPoleiro.altura(height);
		x0 = (width - LARGURA) / 2;
		y0 = (height - altura) / 2 + 4;
		pedir(Acao.OLHAR, null, null);
	}

	/** O servidor respondeu. */
	public void receber(Estado novo) {
		if (!novo.onde().equals(aberto.onde()))
			return;
		estado = novo;
		chegou = Util.getMillis();
	}

	private void pedir(Acao acao, @Nullable BlockPos posto, @Nullable UUID galeto) {
		desde = 0;
		ClientPlayNetworking.send(new BaseNaTela.Pedido(aberto.onde(), acao, Optional.ofNullable(posto), Optional.ofNullable(galeto)));
	}

	@Override
	public void tick() {
		if (!minecraft.player.position().closerThan(Vec3.atCenterOf(aberto.onde()), LONGE) || !minecraft.level.getBlockState(aberto.onde()).is(PoleiroBlock.POLEIRO))
			onClose();
		else if (++desde >= PERGUNTA)
			pedir(Acao.OLHAR, null, null);
		if (estado != null)
			BaseNoMundo.mostrar(aberto.onde(), BaseRegras.raio(estado.nivel()));
	}

	/** Os moradores deste poleiro, na ordem do Bando e do Plantel. */
	private List<Guardado> moram() {
		final Map<UUID, GlobalPos> casas = Moradores.de(minecraft.player);
		final GlobalPos aqui = GlobalPos.of(minecraft.level.dimension(), aberto.onde());
		return minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).todos().stream().filter(g -> aqui.equals(casas.get(g.id()))).toList();
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		dica.clear();
		if (minecraft.player == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		Terreiro.tabua(g, x0, y0, LARGURA, altura, false);
		Terreiro.faixaTitulo(g, font, x0 + LARGURA / 2, y0 - 7, AbasDoPoleiro.titulo(aberto.onde()), Terreiro.PANO_VERMELHO);
		if (AbasDoPoleiro.desenhar(g, toque, font, x0 + LARGURA / 2, y0, x0 + LARGURA, AbasDoPoleiro.BASE, aberto, mx, my))
			ler(Textos.t("terreiro.batizar"), 0xFFF4E0);
		if (estado != null) {
			final List<Guardado> gente = moram();
			nivel(g, estado, mx, my);
			postos(g, estado, gente, mx, my);
			moradores(g, estado, gente, mx, my);
		}
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private int corpoY() {
		return y0 + 33;
	}

	private void ler(Component frase, int cor) {
		dica.addAll(Galinheiro.frase(font, cor, frase));
	}

	private static void sprite(GuiGraphics g, Identifier qual, int x, int y, int lado, int cor) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, qual, x, y, lado, lado, cor);
	}

	private static Identifier trabalho(String nome) {
		return GaletocraftMod.id("trabalho/" + nome);
	}

	private void caixa(GuiGraphics g, int x, int y, int w, int h, boolean acesa) {
		Terreiro.nicho(g, x, y, w, h, acesa);
	}

	/** O desenho do nível, o que ele dá e as três metas do próximo. */
	private void nivel(GuiGraphics g, Estado e, int mx, int my) {
		final int x = x0 + 12, y = corpoY();
		caixa(g, x, y, ESQUERDA, 54, false);
		sprite(g, trabalho("base_" + e.nivel()), x + 3, y + 3, 48, CHEIO);
		final BaseRegras.Nivel agora = BaseRegras.nivel(e.nivel());
		g.drawString(font, Textos.s("base.nivel", e.nivel()), x + 56, y + 4, Terreiro.DOURADO, true);
		recantos(g, e, x + 55, y + 16, mx, my);
		mimos(g, e, x + 55, y + 35, mx, my);
		if (toque.ler("nivel", x, y, 52, 54, mx, my) || toque.ler("nivel", x + 52, y, ESQUERDA - 52, 15, mx, my)) {
			ler(Textos.t("base.nivel.dica", agora.raio(), BaseRegras.vagas(e.nivel()), agora.pressa()), 0xFFF4E0);
			if (e.nivel() < BaseRegras.nivelMaximo())
				ler(Textos.t("base.nivel.proximo", e.nivel() + 1, BaseRegras.raio(e.nivel() + 1)), 0xFFC23D);
		}
		final List<BaseRegras.Meta> metas = BaseRegras.metas(e.nivel());
		int py = y + 61;
		if (metas.isEmpty()) {
			for (FormattedCharSequence f : font.split(Textos.t("base.maximo"), ESQUERDA)) {
				g.drawString(font, f, x, py, Terreiro.TEXTO, true);
				py += 10;
			}
			return;
		}
		g.drawString(font, Textos.s("base.para", e.nivel() + 1), x, py, Terreiro.SUAVE, true);
		for (int i = 0; i < Math.min(metas.size(), e.metas().size()); i++)
			meta(g, metas.get(i), e.metas().get(i), i, x, py + 12 + i * 21, mx, my);
	}

	/** Um quadrinho por recanto que o nível deixa: o que já rende, com o dom da região, e os que faltam montar. */
	private void recantos(GuiGraphics g, Estado e, int x, int y, int mx, int my) {
		for (int i = 0; i < e.nivel(); i++) {
			final int cx = x + i * 16;
			final BaseNaTela.Recantinho r = i < e.recantos().size() ? e.recantos().get(i) : null;
			final Regiao qual = r == null ? null : Regioes.de(r.regiao());
			final boolean acesa = toque.ler("recanto" + i, cx, y, 15, 16, mx, my);
			if (qual == null) {
				g.fill(cx, y, cx + 15, y + 16, 0x40140A04);
				g.renderOutline(cx, y, 15, 16, acesa ? Terreiro.DOURADO : 0x60FFF4E0);
				if (acesa) {
					ler(Textos.t("base.recanto.vaga"), 0xFFF4E0);
					ler(Textos.t("base.recanto.como"), Galinheiro.DICA_SUAVE);
				}
				continue;
			}
			g.fill(cx, y, cx + 15, y + 16, 0xFF000000 | qual.cor());
			g.fill(cx + 1, y + 1, cx + 14, y + 15, 0x80140A04);
			Recantos.dom(g, qual, cx, y, 15, r.estrelas() == Recanto.ESTRELAS ? CHEIO : APAGADO);
			if (acesa) {
				ler(Component.empty().append(qual.nome()).append(" " + "★".repeat(r.estrelas()) + "☆".repeat(Recanto.ESTRELAS - r.estrelas())), qual.cor());
				ler(r.estrelas() == Recanto.ESTRELAS ? Recantos.fraseDoDom(qual) : Textos.t("base.recanto.falta"), r.estrelas() == Recanto.ESTRELAS ? 0x8FD08A : 0xFFF4E0);
			}
		}
	}

	/** Os cinco mimos: aceso, há um perto do poleiro; apagado, falta. */
	private void mimos(GuiGraphics g, Estado e, int x, int y, int mx, int my) {
		for (Mimo m : Mimo.values()) {
			final int cx = x + m.ordinal() * 16;
			final boolean tem = e.mimos().contains(m.id()), acesa = toque.ler("mimo_" + m.id(), cx, y, 15, 16, mx, my);
			g.fill(cx, y, cx + 15, y + 16, tem ? 0x705A8F3A : 0x40140A04);
			final ItemStack icone = new ItemStack(m.icone);
			g.pose().pushMatrix();
			g.pose().translate(cx + 1, y + 1.5f);
			g.pose().scale(13 / 16f);
			g.renderItem(icone, 0, 0);
			g.pose().popMatrix();
			if (!tem)
				g.fill(cx, y, cx + 15, y + 16, 0xB0281408);
			g.renderOutline(cx, y, 15, 16, acesa ? Terreiro.DOURADO : tem ? 0xFF8FD08A : 0x60FFF4E0);
			if (acesa) {
				ler(Textos.t("base.mimo." + m.id()), tem ? 0x8FD08A : 0xFFC23D);
				ler(Textos.t("base.mimo." + m.id() + ".usa"), 0xFFF4E0);
				ler(tem ? Textos.t("base.mimo.tem", BaseRegras.doMimo()) : Textos.t("base.mimo.falta", MimosDaBase.RAIO, BaseRegras.doMimo()), tem ? 0x8FD08A : Galinheiro.DICA_SUAVE);
			}
		}
	}

	private void meta(GuiGraphics g, BaseRegras.Meta m, BaseNaTela.Alvo a, int i, int x, int y, int mx, int my) {
		final boolean acesa = toque.ler("meta" + i, x, y, ESQUERDA, 20, mx, my);
		caixa(g, x, y, ESQUERDA, 20, acesa);
		// se há dois jeitos de cumprir, aparece o que está mais adiantado
		final boolean outro = m.ou() != null && a.temOutro() / (double) m.ou().quantos() > a.tem() / (double) m.quantos();
		final BaseRegras.Meta qual = outro ? m.ou() : m;
		final int tem = Math.min(outro ? a.temOutro() : a.tem(), qual.quantos());
		sprite(g, qual.conta().desenho(), x + 2, y + 2, 16, CHEIO);
		barra(g, x + 22, y + 5, 92, 10, a.feita() ? 1 : tem / (double) qual.quantos(), a.feita() ? 0xFF3F8F4C : 0xFFB07A22);
		final String conta = (a.feita() ? qual.quantos() : tem) + "/" + qual.quantos();
		g.drawString(font, conta, x + 68 - font.width(conta) / 2, y + 6, Terreiro.TEXTO, true);
		if (a.feita())
			Galinheiro.sprite(g, "certo", x + 119, y + 4, 12, 12);
		if (acesa)
			ler(m.frase(), a.feita() ? 0x8FD08A : 0xFFF4E0);
	}

	/** A lista dos postos. */
	private void postos(GuiGraphics g, Estado e, List<Guardado> gente, int mx, int my) {
		final int x = x0 + ESQUERDA + 24, y = corpoY(), w = x0 + LARGURA - 12 - x;
		final List<Linha> l = e.postos();
		g.drawString(font, Textos.s("base.postos", l.size()), x, y + 2, Terreiro.TEXTO, true);
		if (l.isEmpty()) {
			vazia(g, x, y + 18, w);
			return;
		}
		final boolean algum = l.stream().anyMatch(Linha::ligado);
		final String todos = Textos.s("base.todos");
		final int cx = x + w - 12 - TelaPosto.CHAVE_L;
		g.drawString(font, todos, cx - 5 - font.width(todos), y + 2, Terreiro.SUAVE, true);
		final boolean acesa = toque.por("todos", cx, y, TelaPosto.CHAVE_L, TelaPosto.CHAVE_A, mx, my, () -> pedir(algum ? Acao.DESLIGAR_TODOS : Acao.LIGAR_TODOS, null, null));
		TelaPosto.chave(g, cx, y, algum, acesa);
		if (acesa)
			ler(Textos.t(algum ? "base.folga" : "base.trabalho"), 0xFFF4E0);

		final int cabem = Math.max(1, (y0 + altura - PE - 12 - (y + 14)) / LINHA), fila = rolagem.medir(l.size(), cabem);
		final Guardado mao = gente.stream().filter(q -> q.id().equals(escolhido)).findFirst().orElse(null);
		toque.lista(rolagem);
		for (int i = 0; i < Math.min(cabem, l.size() - fila); i++)
			posto(g, l.get(fila + i), fila + i, mao, x, y + 14 + i * LINHA, w - 12, mx, my);
		toque.lista(null);
		rolagem.espiga(g, toque, x + w - 8, y + 14, cabem * LINHA - 2);
	}

	/** Nenhum posto ainda: o que pôr, em desenho. */
	private void vazia(GuiGraphics g, int x, int y, int w) {
		int linha = y;
		for (FormattedCharSequence f : font.split(Textos.t("base.sem_postos"), w)) {
			g.drawString(font, f, x, linha, Terreiro.SUAVE, true);
			linha += 10;
		}
		final List<Block> blocos = PostosDaBase.todos().stream().filter(b -> !AbaDoMod.aposentado(b)).toList();
		for (int i = 0; i < blocos.size(); i++)
			g.renderItem(new ItemStack(blocos.get(i)), x + i * (w / blocos.size()), linha + 6);
	}

	private void posto(GuiGraphics g, Linha p, int i, @Nullable Guardado mao, int x, int y, int w, int mx, int my) {
		final Talento t = Talento.de(p.talento());
		final PostoMemoria.Escalado e = p.turma().isEmpty() ? null : p.turma().getFirst();
		final boolean serve = mao != null && t != null && Talentos.nivel(mao, t) > 0, dorme = p.parado().orElse(null) == Parado.DORMINDO;
		final boolean preso = e != null && p.presos().contains(e.galeto());
		final int h = LINHA - 2, cx = x + w - TelaPosto.CHAVE_L - 3;
		final boolean acesa = toque.por("posto" + i, x, y, cx - x - 2, h, mx, my, () -> tocar(p, mao, serve));
		caixa(g, x, y, w, h, acesa);
		if (serve)
			g.renderOutline(x, y, w, h, Terreiro.DOURADO);
		final int cor = mao == null || serve ? CHEIO : APAGADO;
		g.renderItem(new ItemStack(p.bloco()), x + 2, y + 2);
		if (e == null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), x + 23, y + 3, 15, 15, 0x80FFF4E0);
		else
			figura(g, e.especie(), x + 21, y + 1, 19, dorme ? 0xFF8088B0 : cor);
		if (preso)
			sprite(g, trabalho("tachinha"), x + 33, y, 9, CHEIO);
		final int bx = x + 45, bl = cx - bx - 38;
		g.drawString(font, font.plainSubstrByWidth(e == null ? Textos.s("posto.vazio.curto") : TelaPosto.nome(minecraft.player, e).getString(), bl), bx, y + 3,
				e == null ? Terreiro.APAGADO : Terreiro.TEXTO, true);
		final double anda = p.andamento() + (Util.getMillis() - chegou) / MILIS_POR_TICK * p.velocidade();
		barra(g, bx, y + 14, bl, 4, anda - Math.floor(anda), p.velocidade() > 0 ? OURO : CINZA_ESCURO);
		p.parado().ifPresent(porque -> sprite(g, porque.desenho(), cx - 20, y + 2, 16, CHEIO));
		// a bandeirinha: este trabalho vem primeiro
		final boolean foco = p.talento().equals(estado.foco()), bandeira = toque.por("foco" + i, cx - 36, y + 1, 15, h - 2, mx, my, () -> pedir(Acao.FOCAR, p.onde(), null));
		sprite(g, trabalho("foco"), cx - 36, y + 2, 16, foco ? CHEIO : bandeira ? 0xE0FFFFFF : 0x60FFFFFF);
		final boolean chave = toque.por("ligar" + i, cx, y + 5, TelaPosto.CHAVE_L, TelaPosto.CHAVE_A, mx, my, () -> pedir(Acao.LIGAR, p.onde(), null));
		TelaPosto.chave(g, cx, y + 5, p.ligado(), chave);
		if (bandeira) {
			ler(Textos.t(foco ? "base.foco.tirar" : "base.foco", t == null ? "" : t.nome()), 0xFFF4E0);
			ler(Textos.t("base.foco.como"), Galinheiro.DICA_SUAVE);
		} else if (chave) {
			ler(Textos.t(p.ligado() ? "posto.desligar" : "posto.ligar"), 0xFFF4E0);
		} else if (acesa) {
			ler(p.bloco().getName(), 0xFFF4E0);
			if (t != null)
				ler(e == null ? t.nome() : Textos.t("posto.nivel", t.nome(), e.nivel()), Galinheiro.DICA_SUAVE);
			p.parado().ifPresent(porque -> ler(porque.frase(), 0xFFC23D));
			if (!p.animo().isEmpty()) {
				ler(Textos.t("base.animo", p.animo().values().stream().mapToInt(Integer::intValue).sum()), 0x8FD08A);
				BOAS.stream().filter(p.animo()::containsKey).forEach(k -> ler(Textos.t("base.animo." + k, p.animo().get(k)), Galinheiro.DICA_SUAVE));
			}
			if (mao != null)
				ler(Textos.t(!serve ? "base.nao_sabe" : p.presos().contains(mao.id()) ? "base.soltar" : "base.prender"), serve ? 0xFFC23D : 0xE07A5F);
			else if (preso)
				ler(Textos.t("base.preso"), Galinheiro.DICA_SUAVE);
		}
	}

	/** Com um morador na mão, prende ou solta; sem ninguém na mão, pega quem trabalha ali. */
	private void tocar(Linha p, @Nullable Guardado mao, boolean serve) {
		if (mao == null) {
			escolhido = p.turma().isEmpty() ? null : p.turma().getFirst().galeto();
		} else if (serve) {
			final boolean solta = p.presos().contains(mao.id());
			pedir(solta ? Acao.SOLTAR : Acao.PRENDER, solta ? null : p.onde(), mao.id());
			escolhido = null;
		}
	}

	/** Embaixo, quem mora aqui e o que cada um faz. */
	private void moradores(GuiGraphics g, Estado e, List<Guardado> gente, int mx, int my) {
		final int y = y0 + altura - PE + 4, inicio = x0 + (LARGURA - Math.max(1, gente.size()) * CELULA) / 2;
		final Component fala = Textos.t(gente.isEmpty() ? "base.ninguem_mora" : e.postos().isEmpty() ? "base.sem_trabalho" : escolhido == null ? "base.escolha" : "base.agora_o_posto");
		g.drawCenteredString(font, fala, x0 + LARGURA / 2, y - 10, escolhido == null ? Terreiro.SUAVE : Terreiro.DOURADO);
		for (int i = 0; i < gente.size(); i++) {
			final Guardado q = gente.get(i);
			final int x = inicio + i * CELULA;
			final Linha dele = e.postos().stream().filter(p -> p.turma().stream().anyMatch(s -> s.galeto().equals(q.id()))).findFirst().orElse(null);
			final String faz = dele != null ? dele.talento() : e.livres().get(q.id());
			final boolean nela = toque.por("morador" + i, x, y, CELULA - 2, PE - 12, mx, my, () -> pegar(q), () -> minecraft.setScreen(new TelaGaleto(this, q)));
			caixa(g, x, y, CELULA - 2, PE - 12, nela);
			if (q.id().equals(escolhido))
				g.renderOutline(x, y, CELULA - 2, PE - 12, Terreiro.DOURADO);
			figura(g, q.especie(), x + 1, y + 1, 30, faz == null ? 0xC0FFFFFF : CHEIO);
			if (faz != null) {
				g.fill(x + 17, y + PE - 28, x + CELULA - 3, y + PE - 13, 0xA0140A04);
				sprite(g, trabalho(faz), x + 16, y + PE - 29, 16, CHEIO);
			}
			if (e.postos().stream().anyMatch(p -> p.presos().contains(q.id())))
				sprite(g, trabalho("tachinha"), x + 1, y + 1, 9, CHEIO);
			final Regiao casa = e.recantos().stream().filter(r -> r.estrelas() > 0).map(r -> Regioes.de(r.regiao())).filter(r -> r != null && HabitatGaletos.daRegiao(r).contains(q.especie()))
					.findFirst().orElse(null);
			if (casa != null)
				sprite(g, trabalho("casa"), x + CELULA - 15, y + 1, 12, CHEIO);
			final boolean doDia = Expediente.doDia(minecraft.player, q.id());
			if (doDia)
				sprite(g, trabalho("do_dia"), x - 2, y + PE - 28, 16, CHEIO);
			if (nela) {
				ler(br.galetocraft.captura.Apelidos.nome(q), 0xFFF4E0);
				if (doDia)
					ler(Textos.t("base.do_dia", BaseRegras.oficio().doDia()), Terreiro.DOURADO);
				if (casa != null)
					ler(Textos.t("base.em_casa", casa.nome()), 0x8FD08A);
				ler(dele != null ? Textos.t("base.trabalha_em", dele.bloco().getName()) : faz != null ? Textos.t("base.faz." + faz) : Textos.t("base.a_toa"), 0xFFC23D);
				dica.addAll(Oficios.doJeito(font, Jeito.de(q)));
				sabe(q);
				ler(Textos.t("plantel.ficha"), Galinheiro.DICA_SUAVE);
			}
		}
	}

	/** O que ele sabe fazer, com o nível. */
	private void sabe(Guardado q) {
		final var linha = Component.empty();
		for (Talento t : Talento.values())
			if (Talentos.nivel(q, t) > 0)
				linha.append(Component.literal(linha.getSiblings().isEmpty() ? "" : "  ")).append(Textos.t("base.sabe", t.nome(), Talentos.nivel(q, t)));
		ler(linha, Galinheiro.DICA_SUAVE);
	}

	/** Tocar em quem está na mão o larga; se ele está preso num posto, o solta de lá. */
	private void pegar(Guardado q) {
		if (!q.id().equals(escolhido)) {
			escolhido = q.id();
			return;
		}
		escolhido = null;
		if (estado != null && estado.postos().stream().anyMatch(p -> p.presos().contains(q.id())))
			pedir(Acao.SOLTAR, null, q.id());
	}
}
