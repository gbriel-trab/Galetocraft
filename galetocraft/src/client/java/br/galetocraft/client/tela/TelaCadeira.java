package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mestre.MestreRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.Mote;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * A revanche na cadeira da calçada: o Mestre à esquerda, os dois motes da noite em folhas de cordel à direita (e a opção de
 * lutar sem nenhum) e, embaixo, quem do Bando vai. Quem o mote não deixa entrar aparece riscado, com o motivo.
 */
public class TelaCadeira extends TelaBase {
	private static final int LARGURA = 380, ALTURA = 212, RETRATO_L = 96, RETRATO_A = 128, FOLHA_L = 254, FOLHA_A = 50, SEM_A = 18, VAGA = 36,
			BOTAO_L = 126, BOTAO_A = 24;
	/** Longe disso a conversa acaba (o servidor aceita até 12 blocos). */
	private static final double LONGE = 11;
	/** Pixels por bloco no retrato. */
	private static final float ESCALA = 62;

	private static final ItemStack OVO = new ItemStack(OvoItem.ITEM);

	private final Cadeiras.Abrir pacote;
	private final Elemento elemento;
	private final List<Mote> motes;
	/** O mote escolhido (null = nenhum) e quem vai lutar, na ordem em que entra. */
	private Mote mote;
	private final List<UUID> vao = new ArrayList<>();
	/** O jogador já escolheu alguém à mão: a tela não preenche mais sozinha. */
	private boolean mexeu;

	public TelaCadeira(Cadeiras.Abrir pacote) {
		super(Mestres.nome(pacote.slug()));
		this.pacote = pacote;
		this.elemento = Elemento.valueOf(pacote.elemento());
		this.motes = pacote.motes().stream().map(m -> Mote.valueOf(m.toUpperCase(Locale.ROOT))).toList();
	}

	@Override
	protected void init() {
		super.init();
		if (vao.isEmpty() && !mexeu) // começa no primeiro mote que este Bando cumpre
			escolher(motes.stream().filter(m -> bando().stream().anyMatch(g -> barra(g, m) == null)).findFirst().orElse(null));
	}

	/** Enquanto esta tela está aberta o Mestre não vai embora; o servidor precisa saber que ela fechou. */
	@Override
	public void removed() {
		super.removed();
		if (minecraft != null && minecraft.getConnection() != null)
			ClientPlayNetworking.send(new Mestres.Fechar(pacote.entidade()));
	}

	private MestreEntity mestre() {
		return minecraft != null && minecraft.level != null && minecraft.level.getEntity(pacote.entidade()) instanceof MestreEntity m && !m.isRemoved() ? m : null;
	}

	@Override
	public void tick() {
		final MestreEntity m = mestre();
		if (m == null || m.acenando() || minecraft.player == null || m.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	private List<EquipeTreinador.Guardado> bando() {
		return minecraft == null || minecraft.player == null ? List.of() : minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).equipe();
	}

	// ---------------------------------------------------------------- a escolha

	private static Especie especie(EquipeTreinador.Guardado g) {
		return DadosGaletocraft.get().especie(g.especie());
	}

	/** Por que este galeto não entra neste mote, ou null. */
	private String barra(EquipeTreinador.Guardado g, Mote m) {
		final Especie e = especie(g);
		final Textos.Lingua l = Textos.Lingua.daTela();
		return e == null ? "" : m == null || !m.barra(e, elemento) ? null
				: Textos.s("cadeira.barra." + m.id(), m == Mote.CAIPIRA ? Nomes.raridade(l, e.raridade()) : elemento.nome(l));
	}

	private void escolher(Mote novo) {
		mote = novo;
		if (!mexeu)
			vao.clear();
		vao.removeIf(id -> bando().stream().noneMatch(g -> g.id().equals(id) && barra(g, mote) == null));
		while (vao.size() > Mote.quantos(mote))
			vao.removeLast();
		if (!mexeu || vao.isEmpty())
			for (EquipeTreinador.Guardado g : bando())
				if (vao.size() < Mote.quantos(mote) && !vao.contains(g.id()) && barra(g, mote) == null)
					vao.add(g.id());
	}

	private void alternar(EquipeTreinador.Guardado g) {
		if (vao.remove(g.id()))
			mexeu = true;
		else if (barra(g, mote) == null && vao.size() < Mote.quantos(mote)) {
			vao.add(g.id());
			mexeu = true;
		}
	}

	private void lutar() {
		ClientPlayNetworking.send(new Cadeiras.Lutar(pacote.entidade(), pacote.noite(), mote == null ? "" : mote.id(), List.copyOf(vao)));
		onClose();
	}

	// ---------------------------------------------------------------- medidas

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private int folhaX() {
		return x0() + LARGURA - 12 - FOLHA_L;
	}

	/** 0 e 1 = os motes; 2 = sem mote. */
	private int folhaY(int i) {
		return y0() + 14 + i * (FOLHA_A + 5);
	}

	private int vagaX(int i) {
		return x0() + 12 + i * (VAGA + 4);
	}

	private int vagaY() {
		return y0() + 164;
	}

	private int botaoX() {
		return x0() + LARGURA - 12 - BOTAO_L;
	}

	/** Para o teste automático: um ponto de cada coisa que se clica: 0 a 2 = folhas, 10 a 14 = Bando, 20 = o botão. */
	public double[] testeOnde(int a) {
		return a == 20 ? new double[] { botaoX() + BOTAO_L / 2.0, vagaY() + 8 } : a >= 10 ? new double[] { vagaX(a - 10) + VAGA / 2.0, vagaY() + VAGA / 2.0 }
				: new double[] { folhaX() + FOLHA_L / 2.0, folhaY(a) + 9 };
	}

	/** Para o teste automático: o mote escolhido e quem vai. */
	public Mote testeMote() {
		return mote;
	}

	public List<UUID> testeVao() {
		return List.copyOf(vao);
	}

	// ---------------------------------------------------------------- desenho

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		final List<String> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, x + 12, y + 14, RETRATO_L, RETRATO_A, 0xFF1F3A2A);
		retrato(g, x + 12, y + 14, mx, my, tick);
		g.renderOutline(x + 11, y + 13, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		if (pacote.ovo())
			ovo(g, x + 12 + RETRATO_L - 24, y + 14 + RETRATO_A - 24, mx, my, dica);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString() + " · " + Textos.s("cadeira.tela"), Terreiro.PANO_VERMELHO);
		for (int i = 0; i < 2; i++) {
			final Mote m = motes.get(i);
			final boolean sobre = toque.por("mote" + i, folhaX(), folhaY(i), FOLHA_L, FOLHA_A, mx, my, () -> escolher(m));
			toque.folha();
			folha(g, m, folhaX(), folhaY(i), sobre);
		}
		final boolean semMote = toque.por("sem_mote", folhaX(), folhaY(2), FOLHA_L, SEM_A, mx, my, () -> escolher(null));
		semMote(g, folhaX(), folhaY(2), semMote);
		if (semMote)
			dica.add(Textos.s("cadeira.tela.sem_mote.regra"));

		// quem vai
		final int max = Mote.quantos(mote);
		final String quem = Textos.s("cadeira.tela.quem");
		g.drawString(font, quem, x + 12, vagaY() - 12, Terreiro.TEXTO, true);
		g.drawString(font, Textos.s("cadeira.tela.quantos", vao.size(), max), x + 18 + font.width(quem), vagaY() - 12, Terreiro.DOURADO, true);
		for (int i = 0; i < bando().size(); i++)
			vaga(g, bando().get(i), i, mx, my, dica);
		botao(g, "lutar", botaoX(), vagaY() - 2, BOTAO_L, BOTAO_A, Textos.s("cadeira.tela.lutar"), !vao.isEmpty(), mx, my, this::lutar);
		if (vao.isEmpty() && toque.ler("lutar", botaoX(), vagaY() - 2, BOTAO_L, BOTAO_A, mx, my))
			dica.add(Textos.s("cadeira.tela.escolha"));
		final boolean ninguem = bando().stream().noneMatch(b -> barra(b, mote) == null);
		int ly = vagaY() + BOTAO_A + 1;
		for (FormattedCharSequence l : font.split(Textos.t(ninguem ? "cadeira.tela.ninguem" : pacote.jaValeu() ? "cadeira.tela.ja_valeu" : "cadeira.tela.vale"), BOTAO_L + 24)) {
			g.drawString(font, l, x + LARGURA - 12 - font.width(l), ly, ninguem ? 0xFFFF9A7A : Terreiro.SUAVE, true);
			ly += 9;
		}
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> l = new ArrayList<>();
			dica.forEach(d -> l.addAll(font.split(net.minecraft.network.chat.Component.literal(d), 190)));
			Terreiro.dica(g, font, l, mx, my);
		}
	}

	/** Uma folha de cordel com o mote: o ícone, o verso e a regra. A escolhida fica clara, com moldura dourada e um "✔". */
	private void folha(GuiGraphics g, Mote m, int x, int y, boolean sobre) {
		final boolean e = m == mote;
		final Textos.Lingua l = Textos.Lingua.daTela();
		g.fill(x + 1, y + 2, x + FOLHA_L + 1, y + FOLHA_A + 2, 0x60000000);
		g.fill(x, y, x + FOLHA_L, y + FOLHA_A, e ? 0xFFFBF0D2 : sobre ? 0xFFEBD8AC : 0xFFD6BF92);
		g.renderOutline(x + 2, y + 2, FOLHA_L - 4, FOLHA_A - 4, LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, 0.6));
		if (e) {
			g.renderOutline(x - 1, y - 1, FOLHA_L + 2, FOLHA_A + 2, Terreiro.DOURADO);
			g.renderOutline(x, y, FOLHA_L, FOLHA_A, 0xFF9A6A14);
			g.drawString(font, "✔", x + FOLHA_L - 14, y + 6, LivroAntigo.TINTA_VERDE, false);
		}
		PlaquinhaDoMote.icone(g, m.id(), elemento, x + 8, y + 9, 2);
		final int tx = x + 48;
		g.drawString(font, m.verso(l, 1), tx, y + 6, LivroAntigo.TINTA, false);
		g.drawString(font, m.verso(l, 2), tx, y + 16, LivroAntigo.TINTA, false);
		int ly = y + 28;
		for (FormattedCharSequence f : font.split(net.minecraft.network.chat.Component.literal(m.regra(l, elemento)), FOLHA_L - 54)) {
			g.drawString(font, f, tx, ly, LivroAntigo.TINTA_VERMELHA, false);
			ly += 9;
		}
		if (m.deEntrada()) // a regra dos motes de entrada cabe numa linha; sobra a de baixo
			g.drawString(font, Textos.s("cadeira.tela.mesmo_tanto"), tx, y + 37, LivroAntigo.TINTA_SUAVE, false);
	}

	/** Ele ainda guarda um ovo da criação dele: aceso com um mote escolhido, apagado sem nenhum. */
	private void ovo(GuiGraphics g, int x, int y, int mx, int my, List<String> dica) {
		final boolean sobre = toque.ler("ovo", x, y, 22, 22, mx, my);
		g.fill(x, y, x + 22, y + 22, 0xC0140A04);
		g.renderItem(OVO, x + 3, y + 3);
		if (mote == null)
			g.fill(x + 1, y + 1, x + 21, y + 21, 0xA0140A04);
		g.renderOutline(x, y, 22, 22, mote == null ? COR_BORDA_FRACA : Terreiro.DOURADO);
		if (sobre)
			dica.add(Textos.s("cadeira.tela.ovo"));
	}

	private void semMote(GuiGraphics g, int x, int y, boolean sobre) {
		final boolean e = mote == null;
		Terreiro.botao(g, font, x, y, FOLHA_L, SEM_A, (e ? "✔ " : "") + Textos.s("cadeira.tela.sem_mote"), sobre || e, true);
		if (e)
			g.renderOutline(x - 1, y - 1, FOLHA_L + 2, SEM_A + 2, Terreiro.DOURADO);
	}

	private void vaga(GuiGraphics g, EquipeTreinador.Guardado gd, int i, int mx, int my, List<String> dica) {
		final String motivo = barra(gd, mote);
		final int ordem = vao.indexOf(gd.id()), x = vagaX(i), y = vagaY();
		final boolean muda = ordem >= 0 || motivo == null && vao.size() < Mote.quantos(mote);
		final boolean sobre = muda ? toque.por("galeto" + i, x, y, VAGA, VAGA, mx, my, () -> alternar(gd)) : toque.ler("galeto" + i, x, y, VAGA, VAGA, mx, my);
		g.fill(x, y, x + VAGA, y + VAGA, ordem >= 0 ? 0x90704A1C : sobre && motivo == null ? 0x80563721 : 0x66140A04);
		figura(g, gd.especie(), x + 3, y + 3, VAGA - 6, motivo != null ? 0xFF5A4C44 : ordem >= 0 || sobre ? 0xFFFFFFFF : 0xFFB8A898);
		g.renderOutline(x, y, VAGA, VAGA, ordem >= 0 ? Terreiro.DOURADO : COR_BORDA_FRACA);
		if (motivo != null) { // riscado: não entra neste mote
			for (int k = 4; k < VAGA - 4; k++)
				g.fill(x + k - 1, y + VAGA - 1 - k, x + k + 2, y + VAGA - k, 0xFFC23A2B);
		} else if (ordem >= 0) {
			g.fill(x + VAGA - 11, y + VAGA - 12, x + VAGA - 1, y + VAGA - 1, Terreiro.PANO_VERMELHO);
			g.drawString(font, String.valueOf(ordem + 1), x + VAGA - 8, y + VAGA - 10, 0xFFFFF0D8, false);
		}
		if (!sobre)
			return;
		dica.add(Textos.s("cadeira.tela.galeto", Apelidos.nome(Textos.Lingua.daTela(), gd), gd.individuo().sexo().simbolo, gd.individuo().nivel()));
		if (motivo != null)
			dica.add(motivo);
		else if (ordem < 0 && vao.size() >= Mote.quantos(mote))
			dica.add(Textos.s("cadeira.barra.cheio", vao.size()));
	}

	/** Ele, da cabeça à cintura, olhando para o mouse. */
	private void retrato(GuiGraphics g, int x, int y, int mx, int my, float tick) {
		final MestreEntity quem = mestre();
		if (quem == null || !(minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, tick) instanceof MestreRenderer.Estado e))
			return;
		final float lado = (float) Math.atan((x + RETRATO_L / 2f - mx) / 60f), altura = (float) Math.atan((y + 44 - my) / 60f);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		e.paraRetrato();
		e.bodyRot = 180 + lado * 12 - 14;
		e.yRot = Mth.clamp(lado * 24 + 8, -40, 40);
		e.xRot = -altura * 14;
		final Quaternionf camera = new Quaternionf(), pose = new Quaternionf().rotateZ((float) Math.PI);
		// o alto da crista ou do chapéu fica a uns pixels da moldura
		final float meio = e.alto - (RETRATO_A / 2f - 5) / ESCALA;
		g.submitEntityRenderState(e, ESCALA, new Vector3f(0, meio, 0), pose, camera, x, y, x + RETRATO_L, y + RETRATO_A);
	}
}
