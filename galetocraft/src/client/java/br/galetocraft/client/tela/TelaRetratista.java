package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.foto.Enquadramento;
import br.galetocraft.client.foto.Fotos;
import br.galetocraft.client.foto.PanoRenderer;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.foto.Album;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.Estudio.Pedido;
import br.galetocraft.foto.Foto;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.foto.PanoMemoria;
import br.galetocraft.foto.Pose;
import br.galetocraft.foto.Sessao;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O estúdio da praça visto da máquina: em cima, o tapete e o pano pintado; no pé da janela, o Bando, as poses (cada uma com o desenho dele
 * naquela pose) e os botões. Batida a foto, ela aparece grande, ao lado da que já estava no álbum, se havia uma.
 */
public final class TelaRetratista extends TelaBase implements MostraOMundo {
	private static final int FAIXA_L = 412, FAIXA_A = 78, VAGA = 28, CELULA = 27, POR_LINHA = 5, BOTAO_L = 84, BOTAO_A = 18;
	/** Em quantos ticks a câmera chega na frente do pano, quanto dura o clarão, e quanto se espera a foto antes de deixar tentar de novo. */
	private static final int CHEGA = 14, CLARAO = 8, ESPERA = 40;
	/** Que altura se enquadra enquanto o tapete está vazio, e a folga por cima da crista, em blocos. */
	private static final double VAZIO = 1.5, FOLGA = 0.3;
	/** Em quantos ticks a câmera passa por cima da máquina. */
	private static final double PASSA = 14;
	/** Logo antes da máquina, e por cima dela, em blocos. */
	private static final double PORTA = 2.2;

	private final Estudio.Abrir abrir;
	private boolean leva;
	private @Nullable Guardado quem;
	private Pose pose = Pose.OLHANDO;
	private Estudio.@Nullable Revelou saiu;
	private @Nullable Foto antiga;
	private int idade, desde, esperando;
	/** Quanto a câmera já saiu da lente (1 = está atrás da máquina), a que distância ela fica lá atrás, e o campo de visão. */
	private double saida, saidaAntes, longe = Enquadramento.ATRAS, longeAntes = longe, campo = 60;
	private final VistaLivre vista = new VistaLivre(Minecraft.getInstance().options);

	public TelaRetratista(Estudio.Abrir abrir) {
		super(Textos.t("foto.tela.titulo"));
		this.abrir = abrir;
		this.leva = abrir.leva();
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Estudio.Abrir.TIPO, (a, ctx) -> {
			if (ctx.client().screen instanceof TelaRetratista t && t.abrir.pano().equals(a.pano()))
				t.leva = a.leva();
			else if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaRetratista(a));
		});
		ClientPlayNetworking.registerGlobalReceiver(Estudio.Revelou.TIPO, (r, ctx) -> {
			if (ctx.client().screen instanceof TelaRetratista t)
				t.revelou(r, Album.de(ctx.player()).retratos().get(r.foto().especie()));
			else
				AvisoDaFoto.mostrar(r);
		});
	}

	/** Só para a prova das telas. */
	public static TelaRetratista teste(Estudio.Abrir abrir, @Nullable Guardado quem, Pose pose, Estudio.@Nullable Revelou saiu, @Nullable Foto antiga) {
		final TelaRetratista t = new TelaRetratista(abrir);
		t.quem = quem;
		t.pose = pose;
		if (saiu != null)
			t.revelou(saiu, antiga);
		return t;
	}

	private void revelou(Estudio.Revelou r, @Nullable Foto noAlbum) {
		saiu = r;
		antiga = r.retrato() ? null : noAlbum;
		desde = idade;
		esperando = 0;
	}

	// ---------------------------------------------------------------- a janela

	@Override
	protected void init() {
		super.init();
		vista.abrir();
	}

	@Override
	public void removed() {
		vista.fechar();
		if (ClientPlayNetworking.canSend(Estudio.Pedir.TIPO))
			ClientPlayNetworking.send(new Estudio.Pedir(abrir.pano(), Pedido.SAIR));
		super.removed();
	}

	/** O mundo fica à vista. */
	/** Ela se desenha em cima do mundo: aparece no lugar, sem deslizar. */
	@Override
	boolean desliza() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {}

	@Override
	boolean dentro() {
		return saiu != null;
	}

	/** Esc guarda a foto primeiro. */
	@Override
	public void onClose() {
		if (saiu != null)
			saiu = null;
		else
			super.onClose();
	}

	private @Nullable PanoMemoria pano() {
		return minecraft.level != null && minecraft.level.getBlockEntity(abrir.pano()) instanceof PanoMemoria m ? m : null;
	}

	private Direction frente() {
		final PanoMemoria m = pano();
		return m == null ? Direction.NORTH : m.getBlockState().getValue(BlocoDoTerreiro.FACING);
	}

	private Vec3 tapete() {
		return Vec3.atBottomCenterOf(PanoBlock.tapete(abrir.pano(), frente()));
	}

	/** Quem está no tapete, ou chegando nele. */
	private @Nullable GaloEntity corpo() {
		final Vec3 la = tapete();
		return minecraft.level.getEntitiesOfClass(GaloEntity.class, new AABB(la, la).inflate(2.8, 1.5, 2.8), g -> g.papel() == Papel.PLATEIA).stream().min(Comparator.comparingDouble(g -> g.distanceToSqr(la)))
				.orElse(null);
	}

	private boolean noTapete() {
		final GaloEntity ele = corpo();
		return ele != null && ele.position().subtract(tapete()).horizontalDistance() < 0.15;
	}

	/** Outra pessoa está usando o tapete. */
	private boolean ocupado() {
		final PanoMemoria m = pano();
		return m != null && m.quem() != null && minecraft.player != null && !m.quem().equals(minecraft.player.getUUID());
	}

	@Override
	public void tick() {
		super.tick();
		idade++;
		if (esperando > 0)
			esperando--;
		final var eu = minecraft.player;
		if (eu == null || !eu.isAlive() || !eu.blockPosition().closerThan(abrir.pano(), Estudio.ALCANCE) || pano() == null) {
			saiu = null;
			onClose();
			return;
		}
		final GaloEntity ele = corpo();
		final Enquadramento e = Enquadramento.para(ele == null ? VAZIO : ele.alturaDoDesenho() + (ele.isVoando() ? Sessao.NO_AR : 0) + FOLGA, pes());
		saidaAntes = saida;
		saida = Mth.clamp(saida + (e.atras() ? 1 : -1) / PASSA, 0, 1);
		longeAntes = longe;
		longe += (e.longe() - longe) * 0.2;
		campo += (e.campo() - campo) * 0.25;
	}

	// ---------------------------------------------------------------- a câmera

	@Override
	public float campo() {
		return (float) campo;
	}

	/** Os pés de quem posa ficam logo acima da faixa. */
	private double pes() {
		return 1 - 2.0 * (FAIXA_A + 11) / height;
	}

	@Override
	public @Nullable Camara camara(float tick) {
		if (minecraft == null || minecraft.player == null || pano() == null)
			return null;
		final double saiu = Mth.smoothstep(Mth.lerp(tick, saidaAntes, saida)), atras = Mth.lerp(tick, longeAntes, longe), d = Enquadramento.longe(saiu, atras), alto = Enquadramento.alto(saiu, atras);
		final Direction f = frente();
		final Vec3 onde = livre(tapete().relative(f, Math.min(d, PORTA)).add(0, Math.max(alto, PORTA), 0), tapete().relative(f, d).add(0, alto, 0));
		final float giro = f.getOpposite().toYRot(), inclina = (float) Enquadramento.desce(d, alto, campo, pes()), k = Mth.clamp((idade + tick) / CHEGA, 0, 1), s = k * k * (3 - 2 * k);
		if (s >= 1)
			return new Camara(onde, giro, inclina);
		final Vec3 olho = minecraft.player.getEyePosition(tick), dali = olho.subtract(tapete());
		// de trás da máquina, o olhar passa por cima dela
		final double arco = dali.x * f.getStepX() + dali.z * f.getStepZ() > PORTA ? 3.6 * s * (1 - s) : 0;
		return new Camara(olho.lerp(onde, s).add(0, arco, 0), Mth.rotLerp(s, minecraft.player.getViewYRot(tick), giro), Mth.lerp(s, minecraft.player.getViewXRot(tick), inclina));
	}

	/** Por cima da máquina pode haver um toldo: a câmera pára antes dele. */
	private Vec3 livre(Vec3 de, Vec3 ate) {
		if (de.distanceToSqr(ate) < 1)
			return ate;
		final HitResult bate = minecraft.level.clip(new ClipContext(de, ate, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, minecraft.player));
		return bate.getType() == HitResult.Type.MISS ? ate : bate.getLocation().lerp(de, 0.2);
	}

	@Override
	public boolean tapa(Entity quem) {
		return pano() != null && !(quem instanceof GaloEntity g && g.papel() == Papel.PLATEIA) && MostraOMundo.noCaminho(quem, tapete(), PanoRenderer.LARGO / 32.0, 1.4);
	}

	// ---------------------------------------------------------------- a tela

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		final int x = (width - FAIXA_L) / 2, y = height - FAIXA_A - 3;
		if (saiu != null)
			mostrar(g, y);
		if (saiu != null && idade + tick - desde < CLARAO)
			g.fill(0, 0, width, height, Math.round(255 * (1 - (idade + tick - desde) / CLARAO)) << 24 | 0xFFFDF2);
		Terreiro.tabua(g, x, y, FAIXA_L, FAIXA_A, false);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		if (saiu != null)
			saida(g, x, y, mx, my);
		else
			faixa(g, x, y, mx, my, dica);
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

	private static void risco(GuiGraphics g, int x, int y) {
		g.fill(x, y + 8, x + 1, y + FAIXA_A - 8, 0x70000000);
		g.fill(x + 1, y + 8, x + 2, y + FAIXA_A - 8, 0x28FFE8C8);
	}

	private void faixa(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final int esquerda = x + 12 + 5 * (VAGA + 3), direita = x + FAIXA_L - 18 - BOTAO_L;
		risco(g, esquerda, y);
		risco(g, direita, y);
		final boolean outra = ocupado();
		vagas(g, x + 10, y + 10, !outra, mx, my, dica);
		final int meio = (x + 8 + esquerda) / 2, dentro = esquerda - x - 20;
		if (outra)
			linhas(g, Textos.t("foto.tela.espere"), meio, y + 45, dentro, Terreiro.SUAVE);
		else if (quem == null)
			linhas(g, Textos.t(bando().isEmpty() ? "desafio.sem_bando" : "foto.tela.quem"), meio, y + 49, dentro, Terreiro.DOURADO);
		else if (esperando > 0)
			linhas(g, Textos.t("foto.tela.passarinho"), meio, y + 49, dentro, Terreiro.DOURADO);
		else {
			g.drawString(font, LivroAntigo.caber(font, Apelidos.nome(quem).getString(), dentro), meio - Math.min(dentro, font.width(Apelidos.nome(quem))) / 2, y + 45, Terreiro.TEXTO, true);
			linhas(g, Textos.t("foto.pose." + pose.id()), meio, y + 57, dentro, Terreiro.SUAVE);
		}
		poses(g, esquerda + (direita - esquerda + 2 - POR_LINHA * CELULA) / 2, y + (FAIXA_A - 2 * CELULA) / 2, !outra && quem != null && esperando == 0, mx, my, dica);
		final int bx = direita + 10;
		botao(g, "bater", bx, y + 9, BOTAO_L, BOTAO_A, Textos.s("foto.tela.bater"), !outra && quem != null && esperando == 0 && noTapete(), mx, my, () -> {
			esperando = ESPERA;
			ClientPlayNetworking.send(new Estudio.Pedir(abrir.pano(), Pedido.BATER));
		});
		final boolean emprestar = botao(g, "maquina", bx, y + 30, BOTAO_L, BOTAO_A, Textos.s("foto.tela.maquina"), !leva, mx, my,
				() -> ClientPlayNetworking.send(new Estudio.Pedir(abrir.pano(), Pedido.EMPRESTAR)));
		if (emprestar || leva && mx >= bx && mx < bx + BOTAO_L && my >= y + 30 && my < y + 30 + BOTAO_A)
			dica.addAll(font.split(Textos.t(leva ? "foto.tela.maquina.ja" : "foto.tela.maquina.dica"), 190));
		botao(g, "sair", bx, y + 51, BOTAO_L, BOTAO_A, Textos.s("foto.tela.sair"), true, mx, my, this::onClose);
	}

	private List<Guardado> bando() {
		return minecraft.player == null ? List.of() : EquipeTreinador.de(minecraft.player).equipe();
	}

	private void vagas(GuiGraphics g, int x, int y, boolean livre, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Guardado> bando = bando();
		for (int i = 0; i < 5; i++) {
			final int vx = x + i * (VAGA + 3);
			final Guardado b = i < bando.size() ? bando.get(i) : null;
			if (b == null) {
				g.fill(vx, y, vx + VAGA, y + VAGA, 0x44140A04);
				g.renderOutline(vx, y, VAGA, VAGA, 0x886A4A2A);
				continue;
			}
			final boolean sobre = livre && esperando == 0 ? toque.por("galeto" + i, vx, y, VAGA, VAGA, mx, my, () -> posar(b, pose)) : toque.ler("galeto" + i, vx, y, VAGA, VAGA, mx, my);
			final boolean ele = quem != null && b.id().equals(quem.id());
			g.fill(vx, y, vx + VAGA, y + VAGA, sobre ? COR_CARTAO_SOBRE : ele ? 0xFF4A3220 : 0x88140A04);
			figura(g, b.especie(), vx + 2, y + 2, VAGA - 4, livre ? 0xFFFFFFFF : 0xFF8A8078);
			g.renderOutline(vx, y, VAGA, VAGA, ele ? COR_BORDA : COR_BORDA_FRACA);
			if (sobre)
				dica.addAll(Galinheiro.dica(font, b));
		}
	}

	/** Ele, assim. */
	private void posar(Guardado g, Pose nova) {
		quem = g;
		pose = Sessao.sabe(g.especie(), nova) ? nova : Pose.OLHANDO;
		ClientPlayNetworking.send(new Estudio.Posar(abrir.pano(), g.id(), pose));
	}

	private void poses(GuiGraphics g, int x, int y, boolean livre, int mx, int my, List<FormattedCharSequence> dica) {
		for (int i = 0; i < Pose.DO_ESTUDIO.size(); i++) {
			final Pose p = Pose.DO_ESTUDIO.get(i);
			final int px = x + i % POR_LINHA * CELULA, py = y + i / POR_LINHA * CELULA, lado = CELULA - 2;
			final boolean sabe = quem == null || Sessao.sabe(quem.especie(), p), esta = quem != null && p == pose;
			final boolean sobre = livre && sabe ? toque.por("pose_" + p.id(), px, py, lado, lado, mx, my, () -> posar(quem, p)) : toque.ler("pose_" + p.id(), px, py, lado, lado, mx, my);
			g.fill(px, py, px + lado, py + lado, sobre && livre && sabe ? COR_CARTAO_SOBRE : esta ? 0xFF4A3220 : 0x88140A04);
			if (quem != null && sabe)
				Fotos.pose(g, quem.especie(), p, px + 2, py + 2, lado - 4, lado - 4, livre ? 0xFFFFFFFF : 0xFF8A8078);
			g.renderOutline(px, py, lado, lado, esta ? COR_BORDA : COR_BORDA_FRACA);
			if (sobre)
				dica.addAll(font.split(Textos.t(sabe ? "foto.pose." + p.id() : "foto.tela.nao_sabe"), 190));
		}
	}

	// ---------------------------------------------------------------- a foto

	/** A que acabou de sair, grande; se o álbum já tinha outra dele, as duas lado a lado. */
	private void mostrar(GuiGraphics g, int chao) {
		final Album.Moldura m = Album.de(minecraft.player).moldura();
		g.fill(0, 0, width, height, 0x90000000);
		if (antiga == null) {
			final int l = 160, a = 120;
			Fotos.emoldurada(g, saiu.foto(), m, (width - l) / 2, (chao - a) / 2, l, a);
			return;
		}
		final int l = 140, a = 105, vao = 10, y = (chao - a - 14) / 2, x = width / 2 - vao - l, x2 = width / 2 + vao;
		Fotos.emoldurada(g, antiga, m, x, y, l, a);
		Fotos.emoldurada(g, saiu.foto(), m, x2, y, l, a);
		linhas(g, Textos.t("foto.tela.antigo"), x + l / 2, y + a + 11, l, Terreiro.SUAVE);
		linhas(g, Textos.t("foto.tela.este"), x2 + l / 2, y + a + 11, l, Terreiro.DOURADO);
	}

	private void saida(GuiGraphics g, int x, int y, int mx, int my) {
		final int direita = x + FAIXA_L - 18 - BOTAO_L, bx = direita + 10, meio = (x + direita) / 2, dentro = direita - x - 30;
		risco(g, direita, y);
		final List<Component> diz = new ArrayList<>();
		diz.add(antiga == null ? Textos.t("foto.tela.novo") : Textos.t("foto.tela.troca", DadosGaletocraft.get().especie(saiu.foto().especie()).nome()));
		final Optional<Album.Moldura> ganhou = saiu.ganhou();
		ganhou.ifPresent(m -> diz.add(Textos.t("foto.aviso.moldura", Textos.t("album.moldura." + m.id()))));
		int ly = y + (FAIXA_A - diz.stream().mapToInt(d -> font.split(d, dentro).size() * 10 + 4).sum()) / 2 + 2;
		for (int i = 0; i < diz.size(); i++) {
			linhas(g, diz.get(i), meio, ly, dentro, i == 0 && antiga != null ? Terreiro.TEXTO : Terreiro.DOURADO);
			ly += font.split(diz.get(i), dentro).size() * 10 + 4;
		}
		if (antiga == null) {
			botao(g, "outra", bx, y + 18, BOTAO_L, BOTAO_A, Textos.s("foto.tela.outra"), true, mx, my, () -> saiu = null);
			botao(g, "sair", bx, y + 42, BOTAO_L, BOTAO_A, Textos.s("foto.tela.sair"), true, mx, my, () -> {
				saiu = null;
				onClose();
			});
			return;
		}
		botao(g, "trocar", bx, y + 18, BOTAO_L, BOTAO_A, Textos.s("foto.tela.trocar"), true, mx, my, () -> {
			ClientPlayNetworking.send(new Estudio.Colar(0, false, saiu.foto()));
			saiu = null;
		});
		botao(g, "deixar", bx, y + 42, BOTAO_L, BOTAO_A, Textos.s("foto.tela.deixar"), true, mx, my, () -> saiu = null);
	}
}
