package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mestre.MestreRenderer;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Conversa com um Mestre Elemental, no livro antigo (o "Diário dos Mestres"). À esquerda, o Mestre: retrato,
 * título, classe, especialidade, a fala dele e os galetos que ele leva. À direita, o treino: escolha o aprendiz no
 * bando e o golpe que a espécie dele aprende com Mestre; a fita "Treinar!" começa a Rinha de treino. Regras
 * oficiais (v1.1): o Mestre demonstra o golpe; golpe de dano precisa acertar o aprendiz, golpe de suporte basta ele
 * ver; e é preciso vencer na mesma batalha. Grátis e sem limite.
 */
public class TelaMestre extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	private static final int LINHA = 11;

	private final int entidade;
	private final String slug;
	private final int classe;
	/** Dias do jogo que faltam para ele seguir viagem; -1 = não vai embora sozinho. */
	private final int dias;
	private UUID aprendiz;
	private String golpe;
	private int rolagem;
	private Aprendizado.Item sobMouse;

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();

	public TelaMestre(Mestres.Abrir pacote) {
		super(Textos.t("mestres.tela"));
		this.entidade = pacote.entidade();
		this.slug = pacote.slug();
		this.classe = Math.max(0, Math.min(2, pacote.classe()));
		this.dias = pacote.dias();
	}

	/** Enquanto esta tela está aberta o Mestre não vai embora; o servidor precisa saber que ela fechou. */
	@Override
	public void removed() {
		super.removed();
		if (minecraft != null && minecraft.getConnection() != null)
			ClientPlayNetworking.send(new Mestres.Fechar(entidade));
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	/** Para o teste automático: escolhe o aprendiz e o golpe e pede o treino. */
	public void treinar(UUID galeto, String id) {
		aprendiz = galeto;
		golpe = id;
		comecar();
	}

	/** Para o teste automático: o primeiro golpe que o aprendiz ainda pode aprender aqui. */
	public String primeiroGolpe(UUID galeto) {
		for (EquipeTreinador.Guardado g : equipe().equipe())
			if (g.id().equals(galeto))
				for (Aprendizado.Item i : treinaveis(g))
					if (!g.individuo().golpesDeMestre().contains(i.id()) && ensina(i))
						return i.id();
		return null;
	}

	private void comecar() {
		if (aprendiz == null || golpe == null)
			return;
		ClientPlayNetworking.send(new Mestres.Treinar(entidade, aprendiz, golpe));
		onClose();
	}

	/** Este Mestre ensina a técnica? A classe dele decide a força (Instrutor < Veterano < Mestre). */
	private boolean ensina(Aprendizado.Item i) {
		return Aprendizado.complexidade(i) <= classe;
	}

	/** O que a espécie aprende em treino: primeiro o que este Mestre ensina, depois o que pede um Mestre mais forte. */
	private List<Aprendizado.Item> treinaveis(EquipeTreinador.Guardado g) {
		final Especie e = DadosGaletocraft.get().especie(g.especie());
		if (e == null)
			return List.of();
		return Aprendizado.get().porMestre(e.numero()).stream().filter(i -> !i.exclusivo())
				.sorted(java.util.Comparator.comparingInt((Aprendizado.Item i) -> ensina(i) ? 0 : 1)
						.thenComparingInt(Aprendizado::complexidade))
				.toList();
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		sobMouse = null;
		final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("mestres.diario"));
		// fita Fechar
		final String fechar = Textos.s("mestres.fechar");
		final int fw = font.width(fechar) + 12, fx = lv.pd() - 6 - fw;
		final boolean sF = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
		LivroAntigo.fita(g, font, fx, lv.y() + 2, fw, sF ? 17 : 15, 0xFF5A3A22, fechar, sF);
		areas.add(new Area(fx, lv.y() + 2, fw, 20, this::onClose));
		if (m == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		paginaMestre(g, m, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaTreino(g, m, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, Textos.s("mestres.casa." + slug));
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, Textos.s("mestres.treino"));
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	// ---------------------------------------------------------------- página do Mestre

	/** Como o boneco do inventário, mas sem a plaquinha do nome: ela sairia cortada na borda, e o nome já está escrito em cima. */
	private void retrato(GuiGraphics g, LivingEntity quem, int x1, int y1, int x2, int y2, int mx, int my) {
		final EntityRenderState e = minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, 1);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		final float lado = (float) Math.atan((((x1 + x2) / 2f) - mx) / 40f), altura = (float) Math.atan((((y1 + y2) / 2f) - my) / 40f);
		if (e instanceof LivingEntityRenderState v) {
			v.bodyRot = 180 + lado * 20;
			v.yRot = lado * 20;
			v.xRot = -altura * 20;
		}
		final Quaternionf camera = new Quaternionf().rotateX(altura * 20 * Mth.DEG_TO_RAD), pose = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
		final float alto = e instanceof MestreRenderer.Estado m ? m.alto : e.boundingBoxHeight; // inteiro, com a crista, o chapéu ou a copa
		g.submitEntityRenderState(e, Math.max(10, (y2 - y1) / (alto + 0.2f)), new Vector3f(0, alto / 2 + 0.02f, 0), pose, camera, x1, y1, x2, y2);
	}

	private void paginaMestre(GuiGraphics g, Aprendizado.Mestre m, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		g.drawString(font, Mestres.classe(classe, slug), x, y, VERMELHA, false);
		final Elemento el = m.elementoBase();
		final Textos.Lingua l = Textos.Lingua.daTela();
		final String esp = (el == null ? Elemento.NEUTRO : el).nome(l), nome = m.nome(l);
		int ex = x + w - font.width(esp);
		g.drawString(font, esp, ex, y, el == null ? TINTA_SUAVE : LivroAntigo.tinta(el), false);
		final String sp = LivroAntigo.spriteElemento(el);
		if (sp != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex - 13, y - 2, 12, 12);
		// nome grande e título
		final int esc = font.width(nome) * 2 <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(esc, esc);
		g.drawString(font, nome, 0, 0, TINTA, false);
		g.pose().popMatrix();
		int ly = y + 12 + 9 * esc + 3;
		g.drawString(font, LivroAntigo.caber(font, m.titulo(l), w), x, ly, SEPIA, false);
		ly += 12;

		// retrato: o próprio Mestre do mundo, numa prancha
		final int ph = Math.min(78, h - (ly - y) - 52);
		LivroAntigo.prancha(g, x, ly, w, ph, TINTA_SUAVE);
		final Entity ent = minecraft == null || minecraft.level == null ? null : minecraft.level.getEntity(entidade);
		if (ent instanceof LivingEntity vivo) {
			retrato(g, vivo, x + 3, ly + 3, x + w - 3, ly + ph - 3, mx, my);
		}
		if (dias >= 0) {
			final String fica = dias == 0 ? Textos.s("mestres.fica_hoje") : dias == 1 ? Textos.s("mestres.fica_um") : Textos.s("mestres.fica", dias);
			final int fx = x + w - 4 - font.width(fica), fy = ly + ph - 13;
			g.nextStratum(); // por cima do retrato: copa, crista e cadeira não cobrem o aviso
			g.fill(fx - 3, fy - 2, x + w - 1, fy + 10, PERGAMINHO);
			g.drawString(font, fica, fx, fy, SEPIA, false);
		}
		// galetos que ele leva, no canto da prancha
		int ix = x + 5;
		for (Especie e : Mestres.especiesDoTime(m)) {
			if (ix + 18 > x + w - 4)
				break;
			figura(g, e.id(), ix, ly + ph - 21, 16, 0xFFFFFFFF);
			if (mx >= ix && mx < ix + 16 && my >= ly + ph - 21 && my < ly + ph - 5)
				dica.addAll(font.split(Textos.t("mestres.parceiro", e.nome()), 200));
			ix += 18;
		}
		ly += ph + 5;
		// a fala dele, a tinta
		for (FormattedCharSequence f : font.split(Component.literal("“" + m.fala(l) + "”"), w)) {
			if (ly + 8 > y + h)
				break;
			g.drawString(font, f, x, ly, TINTA_SUAVE, false);
			ly += 10;
		}
	}

	// ---------------------------------------------------------------- página do treino

	private void paginaTreino(GuiGraphics g, Aprendizado.Mestre m, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		final EquipeTreinador eq = equipe();
		g.drawString(font, Textos.s("mestres.quem"), x, y, VERMELHA, false);
		// aprendiz: os galetos do bando
		int ax = x, ay = y + 11;
		EquipeTreinador.Guardado sel = null;
		if (aprendiz == null && !eq.equipe().isEmpty())
			aprendiz = eq.equipe().get(0).id();
		for (EquipeTreinador.Guardado gd : eq.equipe()) {
			final boolean s = mx >= ax && mx < ax + 22 && my >= ay && my < ay + 22, e = gd.id().equals(aprendiz);
			if (e)
				sel = gd;
			g.fill(ax, ay, ax + 22, ay + 22, e ? 0x40A0783C : s ? 0x28A0783C : 0x10A0783C);
			g.renderOutline(ax, ay, 22, 22, e ? TINTA : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			if (!icone(g, gd.especie(), ax + 2, ay + 2, 18))
				modelo(g, gd.especie(), ax + 1, ay + 1, ax + 21, ay + 21, mx, my);
			final Especie esp = DadosGaletocraft.get().especie(gd.especie());
			if (s && esp != null)
				dica.addAll(font.split(Textos.t("mestres.galeto", esp.nome(), gd.individuo().sexo().simbolo, gd.individuo().nivel()), 200));
			areas.add(new Area(ax, ay, 22, 22, () -> {
				aprendiz = gd.id();
				golpe = null;
				rolagem = 0;
			}));
			ax += 25;
		}
		int ly = ay + 28;
		if (sel == null) {
			g.drawString(font, Textos.s("mestres.bando_vazio"), x, ly, SEPIA, false);
			return;
		}
		final Especie esp = DadosGaletocraft.get().especie(sel.especie());
		g.drawString(font, Textos.s("mestres.golpes"), x, ly, VERMELHA, false);
		final List<Aprendizado.Item> lista = treinaveis(sel);
		final String n = Textos.s("mestres.quantos", lista.stream().filter(this::ensina).count(), lista.size());
		g.drawString(font, n, x + w - font.width(n), ly, TINTA_SUAVE, false);
		ly += 11;
		if (lista.isEmpty()) {
			g.drawString(font, Textos.s("mestres.sem_treino"), x, ly, SEPIA, false);
			return;
		}
		// lista com rolagem; o pé guarda a descrição e a fita de treinar
		final int fimLista = y + h - 46;
		final int cabe = Math.max(1, (fimLista - ly) / LINHA);
		rolagem = Math.max(0, Math.min(rolagem, lista.size() - cabe));
		if (rolagem > 0)
			g.drawString(font, "▲", x + w - font.width(n) - 10, ly - 11, SEPIA, false);
		if (rolagem + cabe < lista.size())
			g.drawString(font, "▼", x + w - 6, fimLista - 8, SEPIA, false);
		for (int k = rolagem; k < Math.min(lista.size(), rolagem + cabe); k++) {
			final Aprendizado.Item i = lista.get(k);
			final boolean sabe = sel.individuo().golpesDeMestre().contains(i.id()), ensina = ensina(i);
			final boolean s = mx >= x - 2 && mx < x + w + 2 && my >= ly - 1 && my < ly + LINHA - 1, e = i.id().equals(golpe);
			if (s)
				sobMouse = i;
			if (e || (s && !sabe && ensina))
				g.fill(x - 2, ly - 1, x + w + 2, ly + LINHA - 1, e ? 0x40A0783C : 0x24A0783C);
			if (e)
				g.fill(x - 2, ly - 1, x - 1, ly + LINHA - 1, VERMELHA);
			final String spr = LivroAntigo.spriteElemento(i.elemento());
			if (spr != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(spr), x, ly, 9, 9);
			final int c = sabe || !ensina ? LivroAntigo.SEPIA_CLARA : LivroAntigo.tinta(i.elemento());
			final String exige = ensina ? "" : Mestres.classe(Aprendizado.complexidade(i)).getString();
			g.drawString(font, LivroAntigo.caber(font, i.nome(Textos.Lingua.daTela()), w - 26 - (exige.isEmpty() ? 0 : font.width(exige) + 4)), x + 12, ly + 1, c, false);
			if (sabe)
				g.drawString(font, "✔", x + w - 8, ly + 1, LivroAntigo.TINTA_VERDE, false);
			else if (!ensina) {
				g.drawString(font, exige, x + w - font.width(exige), ly + 1, LivroAntigo.SEPIA, false);
				if (s)
					dica.addAll(font.split(Textos.t("mestres.forte." + Aprendizado.complexidade(i)), 200));
			} else
				areas.add(new Area(x - 2, ly - 1, w + 4, LINHA, () -> golpe = i.id()));
			ly += LINHA;
		}

		// pé: o golpe escolhido (ou sob o mouse) e a fita de treinar
		final Aprendizado.Item mostrar = sobMouse != null ? sobMouse : lista.stream().filter(i -> i.id().equals(golpe)).findFirst().orElse(null);
		final int py = y + h - 42;
		LivroAntigo.ornamento(g, x, py, w);
		if (mostrar != null) {
			final boolean dano = mostrar.poder() != null && mostrar.poder() > 0
					&& ("fisico".equals(mostrar.categoria()) || "magico".equals(mostrar.categoria()));
			final String custo = mostrar.energia() == null || mostrar.energia() == 0 ? Textos.s("mestres.sem_custo") : Textos.s("mestres.folego", mostrar.energia());
			final String sub = dano ? Textos.s("mestres.dano", mostrar.poder(), custo) : Textos.s("mestres.suporte", custo);
			g.drawString(font, LivroAntigo.caber(font, sub, w), x, py + 5, TINTA_SUAVE, false);
			final String req = Textos.s(dano ? "mestres.levar" : "mestres.ver");
			g.drawString(font, LivroAntigo.caber(font, req, w), x, py + 15, SEPIA, false);
			final String efeito = mostrar.descricao(Textos.Lingua.daTela());
			if (!efeito.isEmpty() && sobMouse != null)
				dica.addAll(font.split(Component.literal(efeito), 200));
		} else
			g.drawString(font, LivroAntigo.caber(font, Textos.s("mestres.escolha"), w), x, py + 5, SEPIA, false);
		final String tr = Textos.s("mestres.treinar");
		final int tw = font.width(tr) + 16, tx = x + w - tw, ty = y + h - 16;
		final boolean pode = golpe != null && !jaSabe(sel, golpe);
		final boolean sT = pode && mx >= tx && mx < tx + tw && my >= ty && my < ty + 14;
		g.fill(tx, ty, tx + tw, ty + 14, pode ? (sT ? 0xFFB8342A : LivroAntigo.FITA_VERMELHA) : 0x40A0783C);
		g.renderOutline(tx, ty, tw, 14, pode ? 0xFF5A1410 : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
		g.drawString(font, tr, tx + 8, ty + 3, pode ? 0xFFFFF0D8 : LivroAntigo.SEPIA_CLARA, false);
		if (pode)
			areas.add(new Area(tx, ty, tw, 14, this::comecar));
		if (esp != null && mx >= x && mx < x + w && my >= y - 1 && my < y + 9)
			dica.addAll(font.split(Textos.t("mestres.regra"), 200));
	}

	private static boolean jaSabe(EquipeTreinador.Guardado g, String id) {
		return g.individuo().golpesDeMestre().contains(id);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		rolagem = Math.max(0, rolagem - (int) Math.signum(sy) * 2);
		return true;
	}
}
