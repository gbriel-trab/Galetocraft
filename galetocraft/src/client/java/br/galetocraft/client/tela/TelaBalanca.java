package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.balanca.Balanca;
import br.galetocraft.balanca.BalancaBlock;
import br.galetocraft.balanca.BalancaMemoria;
import br.galetocraft.balanca.Recordes.Linha;
import br.galetocraft.balanca.Recordes.Marca;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Peso;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A balança: uma faixa no pé da janela, para o estrado e o mostrador ficarem à vista. À esquerda o Bando, no meio o peso com a régua do mais
 * leve ao mais pesado que um da espécie pode ser, e um botão para o livro do mundo: um quadrinho por espécie, com as duas marcas dela.
 */
public final class TelaBalanca extends TelaBase implements MostraOMundo {
	private static final int FAIXA_L = 392, FAIXA_A = 78, VAGA = 28, BOTAO_L = 72, BOTAO_A = 18, REGUA = 112;
	private static final int LIVRO_L = 392, LIVRO_A = 212, COLUNAS = 6, POR_FOLHA = 4 * COLUNAS, CELULA_L = 61, CELULA_A = 42;
	/** Uma espécie que a pessoa ainda não viu: só a sombra. */
	private static final int SOMBRA = 0xFF1A0E08;
	/** Em quantos ticks o olhar chega na balança. */
	private static final int OLHA = 12;
	/** O alto do galinho do mostrador e a altura para onde se olha, em blocos: o meio da janela fica baixo porque a faixa tapa o pé dela. */
	private static final double MOSTRADOR = 2.4, MIRA = 0.72;
	/** O máximo que a câmera se afasta, em blocos. */
	private static final double RECUO = 5;
	/** Perto assim da câmera, em blocos, qualquer um tapa a cena. */
	private static final double COLADO = 2;
	/** Metade da largura da cena, da beira do estrado à da coluna, em blocos. */
	private static final double CENA = 1.6;

	private final Balanca.Abrir abrir;
	private final Map<String, Linha> livro = new HashMap<>();
	/** O que cada um pesou desde que a tela abriu. */
	private final Map<UUID, Integer> pesos = new HashMap<>();
	private @Nullable Guardado quem;
	private Balanca.@Nullable Pesou deu;
	private int idade, desde;
	private boolean lendo;
	/** A folha aberta do livro: cada uma tem quatro fileiras de espécies. */
	private int folha;
	private double recuo, recuoAntes;
	private final VistaLivre vista = new VistaLivre(Minecraft.getInstance().options);

	private TelaBalanca(Balanca.Abrir abrir) {
		super(Textos.t("balanca.nome"));
		this.abrir = abrir;
		abrir.livro().forEach(l -> livro.put(l.especie(), l));
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Balanca.Abrir.TIPO, (a, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaBalanca(a));
		});
		ClientPlayNetworking.registerGlobalReceiver(Balanca.Pesou.TIPO, (r, ctx) -> {
			if (ctx.client().screen instanceof TelaBalanca t)
				t.pesou(r);
		});
	}

	/** Só para a prova das telas. */
	public static TelaBalanca teste(Balanca.Abrir abrir, @Nullable Guardado quem, Balanca.@Nullable Pesou deu, boolean lendo) {
		final TelaBalanca t = new TelaBalanca(abrir);
		t.quem = quem;
		t.lendo = lendo;
		if (deu != null)
			t.pesou(deu);
		return t;
	}

	private void pesou(Balanca.Pesou r) {
		livro.put(r.linha().especie(), r.linha());
		pesos.put(r.galeto(), r.peso());
		if (quem == null || !quem.id().equals(r.galeto()))
			return;
		deu = r;
		desde = idade;
	}

	public Balanca.@Nullable Pesou testeDeu() {
		return deu;
	}

	// ---------------------------------------------------------------- a janela

	/** Com a balança à vista, a barra do jogo e a mira saem da frente. */
	@Override
	protected void init() {
		super.init();
		vista.abrir();
	}

	@Override
	public void removed() {
		vista.fechar();
		super.removed();
	}

	/** Ela se desenha em cima do mundo: aparece no lugar, sem deslizar. */
	@Override
	boolean desliza() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		if (lendo)
			super.renderBackground(g, mx, my, tick);
	}

	@Override
	boolean dentro() {
		return lendo;
	}

	/** Esc fecha o livro primeiro. */
	@Override
	public void onClose() {
		if (lendo)
			lendo = false;
		else
			super.onClose();
	}

	private @Nullable BalancaMemoria balanca() {
		return minecraft.level != null && minecraft.level.getBlockEntity(abrir.onde()) instanceof BalancaMemoria m ? m : null;
	}

	@Override
	public void tick() {
		super.tick();
		idade++;
		final var eu = minecraft.player;
		if (eu == null || !eu.isAlive() || !eu.blockPosition().closerThan(abrir.onde(), Balanca.ALCANCE) || balanca() == null) {
			lendo = false;
			onClose();
			return;
		}
		recuoAntes = recuo;
		recuo += (Mth.clamp(longe() - eu.getEyePosition().distanceTo(meio()), 0, RECUO) - recuo) * 0.25;
		if (idade > OLHA)
			return;
		// o olhar vai sozinho para o meio dela, um pouco para o lado da coluna: a faixa não tapa o estrado, nem o alto da janela o mostrador
		final Vec3 la = meio().subtract(eu.getEyePosition());
		final float giro = (float) (Mth.atan2(la.z, la.x) * Mth.RAD_TO_DEG) - 90, desce = (float) -(Mth.atan2(la.y, la.horizontalDistance()) * Mth.RAD_TO_DEG);
		final float resta = 1f / (OLHA + 1 - idade);
		eu.setYRot(eu.getYRot() + Mth.wrapDegrees(giro - eu.getYRot()) * resta);
		eu.setXRot(Mth.lerp(resta, eu.getXRot(), desce));
	}

	/** Para onde se olha: entre o estrado e a coluna. */
	private Vec3 meio() {
		return Vec3.atBottomCenterOf(abrir.onde()).relative(balanca().getBlockState().getValue(BlocoDoTerreiro.FACING).getCounterClockWise(), 0.4).add(0, MIRA, 0);
	}

	/** Quem está na balança, ou chegando nela. */
	private @Nullable GaloEntity corpo() {
		final Vec3 estrado = Vec3.atBottomCenterOf(abrir.onde());
		final List<GaloEntity> eles = minecraft.level.getEntitiesOfClass(GaloEntity.class, new AABB(abrir.onde()).inflate(2, 1, 2), g -> g.papel() == Papel.PLATEIA);
		return eles.stream().min(Comparator.comparingDouble(g -> g.distanceToSqr(estrado))).orElse(null);
	}

	/** De que distância o mostrador e o galeto cabem inteiros acima da faixa, com o campo de visão que a pessoa usa. */
	private double longe() {
		final GaloEntity ele = corpo();
		final double alto = Math.max(MOSTRADOR, ele == null ? 0 : BalancaBlock.TAMPO + ele.alturaDoDesenho()), grosso = ele == null ? 0 : ele.getBbWidth() / 2;
		return (alto + 0.2 - MIRA) / Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2) + grosso + 0.2;
	}

	@Override
	public float recuo(float tick) {
		return (float) Mth.lerp(tick, recuoAntes, recuo);
	}

	/** Quem está colado na câmera, ou na frente do estrado e do mostrador. Quem se pesa nunca some. */
	@Override
	public boolean tapa(Entity quem) {
		return balanca() != null && !(quem instanceof GaloEntity g && g.papel() == Papel.PLATEIA) && MostraOMundo.noCaminho(quem, meio(), CENA, COLADO);
	}

	private List<Guardado> bando() {
		return minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).equipe();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (lendo)
			livro(g, mx, my, dica);
		else
			faixa(g, mx, my, tick, dica);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void linhas(GuiGraphics g, Component texto, int meio, int y, int largo, int cor) {
		for (FormattedCharSequence l : font.split(texto, largo)) {
			g.drawString(font, l, meio - font.width(l) / 2, y, cor, true);
			y += 10;
		}
	}

	// ---------------------------------------------------------------- a faixa

	private void faixa(GuiGraphics g, int mx, int my, float tick, List<FormattedCharSequence> dica) {
		final int x = (width - FAIXA_L) / 2, y = height - FAIXA_A - 3, esquerda = x + 12 + 5 * (VAGA + 3), direita = x + FAIXA_L - 18 - BOTAO_L, meio = (esquerda + direita) / 2;
		Terreiro.tabua(g, x, y, FAIXA_L, FAIXA_A, false);
		for (int d : new int[] { esquerda, direita }) {
			g.fill(d, y + 8, d + 1, y + FAIXA_A - 8, 0x70000000);
			g.fill(d + 1, y + 8, d + 2, y + FAIXA_A - 8, 0x28FFE8C8);
		}
		final BalancaMemoria m = balanca();
		final UUID usa = m == null ? null : m.quem();
		final boolean outra = usa != null && minecraft.player != null && !usa.equals(minecraft.player.getUUID());
		vagas(g, x + 10, y + 9, !outra, mx, my, dica);
		final int dentro = direita - esquerda - 12;
		if (outra)
			linhas(g, Textos.t("balanca.tela.espere"), meio, y + 29, dentro, Terreiro.SUAVE);
		else if (quem == null)
			linhas(g, Textos.t(bando().isEmpty() ? "desafio.sem_bando" : "balanca.tela.quem"), meio, y + (bando().isEmpty() ? 34 : 15), dentro, Terreiro.SUAVE);
		else
			peso(g, quem, m, meio, y, dentro, tick);
		botao(g, "livro", direita + 9, y + 18, BOTAO_L, BOTAO_A, Textos.s("balanca.tela.livro"), true, mx, my, () -> lendo = true);
		botao(g, "sair", direita + 9, y + 42, BOTAO_L, BOTAO_A, Textos.s("balanca.tela.sair"), true, mx, my, this::onClose);
	}

	/** O Bando: quem já subiu mostra quanto pesou, e o dono de um recorde, a seta dele. */
	private void vagas(GuiGraphics g, int x, int y, boolean livre, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> bando = bando();
		for (int i = 0; i < 5; i++) {
			final int vx = x + i * (VAGA + 3), vy = y + 6;
			final Guardado b = i < bando.size() ? bando.get(i) : null;
			if (b == null) {
				g.fill(vx, vy, vx + VAGA, vy + VAGA, 0x44140A04);
				g.renderOutline(vx, vy, VAGA, VAGA, 0x886A4A2A);
				continue;
			}
			final boolean sobre = livre ? toque.por("galeto" + i, vx, vy, VAGA, VAGA, mx, my, () -> chamar(b)) : toque.ler("galeto" + i, vx, vy, VAGA, VAGA, mx, my);
			final boolean ele = quem != null && b.id().equals(quem.id());
			g.fill(vx, vy, vx + VAGA, vy + VAGA, sobre ? COR_CARTAO_SOBRE : ele ? 0xFF4A3220 : 0x88140A04);
			figura(g, b.especie(), vx + 2, vy + 2, VAGA - 4, livre ? 0xFFFFFFFF : 0xFF8A8078);
			g.renderOutline(vx, vy, VAGA, VAGA, ele ? COR_BORDA : COR_BORDA_FRACA);
			final Linha l = livro.get(b.especie());
			final String seta = l == null ? "" : (dele(l.maior(), b) ? "▲" : "") + (dele(l.menor(), b) ? "▼" : "");
			if (pesos.containsKey(b.id()) || !seta.isEmpty()) {
				final String txt = numero(Peso.de(b.especie(), b.individuo()));
				g.drawString(font, txt, vx + (VAGA - font.width(txt)) / 2, vy + VAGA + 4, seta.isEmpty() ? Terreiro.TEXTO : Terreiro.DOURADO, true);
				g.drawString(font, seta, vx + (VAGA - font.width(seta)) / 2, vy + VAGA + 14, Terreiro.DOURADO, true);
			}
			if (sobre)
				dica.addAll(Galinheiro.dica(font, b));
		}
	}

	private static boolean dele(Optional<Marca> m, Guardado g) {
		return m.isPresent() && m.get().qual().equals(Optional.of(g.id()));
	}

	private void chamar(Guardado g) {
		quem = g;
		deu = null;
		ClientPlayNetworking.send(new Balanca.Pesar(abrir.onde(), g.id()));
	}

	/** O número que sobe com o ponteiro, a régua da espécie com ele andando nela, e o que o livro diz. */
	private void peso(GuiGraphics g, Guardado b, @Nullable BalancaMemoria m, int meio, int y, int dentro, float tick) {
		final Especie e = DadosGaletocraft.get().especie(b.especie());
		final double agora = deu != null ? deu.peso() : m == null || m.peso() == 0 || minecraft.level == null ? 0 : Math.max(0, m.marca(minecraft.level.getGameTime() + tick));
		final boolean bateu = deu != null && (deu.maior() || deu.menor());
		final float pulo = bateu ? Math.max(0, 1 - (idade + tick - desde) / 12) * 0.5f : 0;
		final String txt = Peso.escrito(Lingua.daTela(), (int) Math.round(agora));
		g.pose().pushMatrix();
		g.pose().translate(meio, y + 16);
		g.pose().scale(2 + pulo, 2 + pulo);
		g.drawString(font, txt, -font.width(txt) / 2, -4, deu != null ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		g.pose().popMatrix();
		regua(g, e, livro.get(b.especie()), agora, meio - REGUA / 2, y + 45);
		if (deu != null)
			linhas(g, resposta(b, deu), meio, y + 60, dentro, bateu ? Terreiro.DOURADO : Terreiro.SUAVE);
	}

	/** Do mais leve ao mais pesado que um desta espécie pode ser: o risco do meio é o peso natural, e as setas, as marcas do livro. */
	private void regua(GuiGraphics g, Especie e, @Nullable Linha l, double agora, int x, int y) {
		g.fill(x - 1, y - 1, x + REGUA + 1, y + 3, 0xFF2A160C);
		g.fill(x, y, x + REGUA, y + 2, 0xFFE9D6AE);
		for (int i = 0; i <= 10; i++) {
			final int rx = x + Math.round(i * (REGUA - 1) / 10f);
			g.fill(rx, y + 2, rx + 1, y + (i % 5 == 0 ? 7 : 5), 0xFFE9D6AE);
		}
		if (l != null) {
			l.maior().ifPresent(m -> seta(g, m, "▲", x + ate(e, m.peso()), y + 5));
			l.menor().ifPresent(m -> seta(g, m, "▼", x + ate(e, m.peso()), y + 5));
		}
		if (agora > 0)
			figura(g, e.id(), x + ate(e, agora) - 8, y - 16, 16, 0xFFFFFFFF);
	}

	private void seta(GuiGraphics g, Marca m, String qual, int x, int y) {
		g.drawString(font, qual, x - font.width(qual) / 2, y, meu(m) ? Terreiro.DOURADO : Terreiro.SUAVE, true);
	}

	private boolean meu(Marca m) {
		return minecraft.player != null && m.de(minecraft.player.getUUID());
	}

	/** Em que ponto da régua fica este peso; o ponteiro que passa do ponto não sai dela. */
	private static int ate(Especie e, double peso) {
		return (int) Math.round(Mth.clamp((peso - Peso.menor(e)) / (Peso.maior(e) - Peso.menor(e)), -0.03, 1.03) * (REGUA - 1));
	}

	/** O que o livro diz de quem acabou de subir: bateu, o recorde já era dele, ou quanto faltou para o mais perto dos dois. */
	private static Component resposta(Guardado b, Balanca.Pesou r) {
		if (r.maior() && r.menor())
			return Textos.t("balanca.tela.primeiro");
		if (r.maior() || r.menor())
			return Textos.t(r.maior() ? "balanca.tela.maior" : "balanca.tela.menor");
		if (dele(r.linha().maior(), b) || dele(r.linha().menor(), b))
			return Textos.t("balanca.tela.ainda");
		final int acima = r.linha().maior().orElseThrow().peso() - r.peso(), abaixo = r.peso() - r.linha().menor().orElseThrow().peso();
		return acima == 0 || abaixo == 0 ? Textos.t("balanca.tela.empate") : acima <= abaixo ? Textos.t("balanca.tela.falta_maior", Peso.texto(acima)) : Textos.t("balanca.tela.falta_menor", Peso.texto(abaixo));
	}

	private static String numero(int peso) {
		return Textos.s("peso.numero", peso / 10, peso % 10);
	}

	// ---------------------------------------------------------------- o livro

	private void livro(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = (width - LIVRO_L) / 2, y = (height - LIVRO_A) / 2 + 6;
		Terreiro.tabua(g, x, y, LIVRO_L, LIVRO_A, false);
		Terreiro.faixaTitulo(g, font, x + LIVRO_L / 2, y - 8, Textos.s("balanca.livro.titulo"), Terreiro.PANO_VERMELHO);
		for (int i = 0; i < Math.min(POR_FOLHA, abrir.livro().size() - folha * POR_FOLHA); i++)
			quadrinho(g, abrir.livro().get(folha * POR_FOLHA + i).especie(), x + 13 + i % COLUNAS * CELULA_L, y + 13 + i / COLUNAS * (CELULA_A + 1), mx, my, dica);
		if (folha > 0)
			LivroAntigo.seta(g, toque, "antes", x + 14, y + LIVRO_A - 25, BOTAO_A, -1, mx, my, () -> virar(-1));
		if (folha < folhas() - 1)
			LivroAntigo.seta(g, toque, "depois", x + LIVRO_L - 14 - BOTAO_A, y + LIVRO_A - 25, BOTAO_A, 1, mx, my, () -> virar(1));
		botao(g, "voltar", x + LIVRO_L / 2 - 40, y + LIVRO_A - 25, 80, BOTAO_A, Textos.s("balanca.livro.voltar"), true, mx, my, () -> lendo = false);
	}

	private int folhas() {
		return Math.max(1, -Math.floorDiv(-abrir.livro().size(), POR_FOLHA));
	}

	private void virar(int para) {
		folha = Math.clamp(folha + para, 0, folhas() - 1);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (!lendo)
			return super.mouseScrolled(mx, my, dx, dy);
		virar(-(int) Math.signum(dy));
		return true;
	}

	/** Para a prova das telas: já nesta folha do livro. */
	public TelaBalanca testeFolha(int qual) {
		folha = qual;
		return this;
	}

	/** Uma espécie e as duas marcas dela; em dourado, as que são de quem está lendo. */
	private void quadrinho(GuiGraphics g, String especie, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Linha l = livro.get(especie);
		final boolean viu = minecraft.player != null && Descobertas.de(minecraft.player).conhecimento(especie) != Descobertas.Conhecimento.DESCONHECIDA;
		final boolean minha = l.maior().filter(this::meu).isPresent() || l.menor().filter(this::meu).isPresent();
		final boolean sobre = toque.ler("quadro_" + especie, x, y, CELULA_L - 2, CELULA_A - 1, mx, my);
		g.fill(x, y, x + CELULA_L - 2, y + CELULA_A - 1, sobre ? COR_CARTAO_SOBRE : 0x88140A04);
		g.renderOutline(x, y, CELULA_L - 2, CELULA_A - 1, minha ? COR_BORDA : COR_BORDA_FRACA);
		figura(g, especie, x + 2, y + 7, 27, viu ? 0xFFFFFFFF : SOMBRA);
		marca(g, l.maior(), "▲", viu, x + 29, y + 9);
		marca(g, l.menor(), "▼", viu, x + 29, y + 23);
		if (!sobre)
			return;
		if (!viu) {
			dica.addAll(font.split(Textos.t("balanca.livro.oculto"), 190));
			return;
		}
		final Especie e = DadosGaletocraft.get().especie(especie);
		dica.add(Component.literal(e.nome()).withStyle(ChatFormatting.GOLD).getVisualOrderText());
		dica.add(Textos.t("balanca.livro.natural", e.peso(Lingua.daTela())).withStyle(ChatFormatting.GRAY).getVisualOrderText());
		for (Map.Entry<String, Optional<Marca>> m : List.of(Map.entry("▲", l.maior()), Map.entry("▼", l.menor())))
			m.getValue().ifPresent(v -> dica.add(Textos.t("balanca.livro.de", m.getKey(), Peso.texto(v.peso()), v.galeto(), v.dono()).getVisualOrderText()));
		if (l.maior().isEmpty())
			dica.addAll(font.split(Textos.t("balanca.livro.vazio"), 190));
	}

	private void marca(GuiGraphics g, Optional<Marca> m, String seta, boolean viu, int x, int y) {
		// de cem quilos para cima não cabe a vírgula: ela fica na dica
		final String txt = !viu ? "?" : m.isEmpty() ? "-" : m.get().peso() < 1000 ? numero(m.get().peso()) : String.valueOf(Math.round(m.get().peso() / 10f));
		final int cor = viu && m.filter(this::meu).isPresent() ? Terreiro.DOURADO : viu ? Terreiro.TEXTO : Terreiro.APAGADO;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 1);
		g.pose().scale(0.75f, 0.75f);
		g.drawString(font, seta, 0, 0, cor, true);
		g.pose().popMatrix();
		g.drawString(font, txt, x + 7, y, cor, true);
	}
}
