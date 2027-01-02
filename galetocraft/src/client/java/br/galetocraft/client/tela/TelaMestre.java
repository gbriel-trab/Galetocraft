package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mestre.MestreRenderer;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Conversa com um Mestre Elemental, no livro antigo (o "Diário dos Mestres"). À esquerda, o Mestre: retrato,
 * título, classe, especialidade, a fala dele e os galetos que ele leva. À direita, o treino: escolha o aprendiz no
 * bando e o golpe que a espécie dele aprende com este Mestre, que só ensina os do próprio elemento; embaixo, com que
 * outros Mestres estão os demais. O botão começa a Rinha de treino. Regras oficiais (v1.1): o Mestre demonstra o golpe;
 * golpe de dano precisa acertar o aprendiz, golpe de suporte basta ele ver; e é preciso vencer na mesma batalha. Sem
 * golpe escolhido, é só um desafio, que pinta a pluma do mesmo jeito. Grátis e sem limite.
 */
public class TelaMestre extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	private static final int LINHA = 11;

	private final int entidade;
	/** Em que quarteto do time o Mestre do Terreiro está. */
	private int vezDeles;
	private final String slug;
	private final int classe;
	/** Dias do jogo que faltam para ele seguir viagem; -1 = não vai embora sozinho. */
	private final int dias;
	private UUID aprendiz;
	private String golpe;
	private Aprendizado.Item sobMouse;

	public TelaMestre(Mestres.Abrir pacote) {
		super(Textos.t("mestres.tela"));
		this.entidade = pacote.entidade();
		this.slug = pacote.slug();
		this.classe = Math.max(0, Math.min(2, pacote.classe()));
		this.dias = pacote.dias();
		rolagem.passo(2);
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
		if (aprendiz == null)
			return;
		ClientPlayNetworking.send(new Mestres.Treinar(entidade, aprendiz, golpe == null ? "" : golpe));
		onClose();
	}

	/** A classe dele dá conta deste golpe (Instrutor < Veterano < Mestre)? */
	private boolean ensina(Aprendizado.Item i) {
		return Aprendizado.complexidade(i) <= classe;
	}

	/** O que a espécie aprende com ele: primeiro o que ele já ensina, depois o que pede a mesma pessoa numa classe mais alta. */
	private List<Aprendizado.Item> treinaveis(EquipeTreinador.Guardado g) {
		final Especie e = DadosGaletocraft.get().especie(g.especie());
		if (e == null)
			return List.of();
		return Aprendizado.get().porMestre(e.numero(), Aprendizado.get().mestre(slug)).stream().filter(i -> !i.exclusivo())
				.sorted(java.util.Comparator.comparingInt((Aprendizado.Item i) -> ensina(i) ? 0 : 1)
						.thenComparingInt(Aprendizado::complexidade))
				.toList();
	}

	/** Quem já vem escolhido: o da vez, se há golpe aqui para ele; senão, o primeiro do Bando que tem o que aprender. */
	private EquipeTreinador.Guardado primeiroAprendiz(EquipeTreinador eq) {
		final EquipeTreinador.Guardado daVez = Escolhendo.de(minecraft.player);
		return faltamAqui(daVez) > 0 ? daVez : eq.equipe().stream().filter(g -> faltamAqui(g) > 0).findFirst().orElse(daVez);
	}

	/** Quantos golpes este galeto ainda pode aprender aqui, hoje. */
	private int faltamAqui(EquipeTreinador.Guardado g) {
		return (int) treinaveis(g).stream().filter(i -> ensina(i) && !jaSabe(g, i.id())).count();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		sobMouse = null;
		final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("mestres.diario"));
		if (m == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		paginaMestre(g, m, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaTreino(g, m, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, Textos.s("mestres.casa." + slug));
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, Textos.s("mestres.treino"));
		LivroAntigo.fita(g, font, toque, "fechar", lv.pd() - 6, lv.y() + 2, 12, 0xFF5A3A22, Textos.s("mestres.fechar"), false, mx, my, this::onClose);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	// ---------------------------------------------------------------- página do Mestre

	/** De corpo inteiro e de pé no chão da prancha, olhando para o mouse. Sem a plaquinha do nome, que já está escrito em cima. */
	private void retrato(GuiGraphics g, LivingEntity quem, int x1, int y1, int x2, int y2, int mx, int my) {
		if (!cabe(x1, y1, x2, y2))
			return;
		final EntityRenderState e = minecraft.getEntityRenderDispatcher().getRenderer(quem).createRenderState(quem, 1);
		e.lightCoords = 15728880;
		e.shadowPieces.clear();
		e.outlineColor = 0;
		e.nameTag = null;
		if (e instanceof MestreRenderer.Estado m)
			m.paraRetrato();
		final float lado = (float) Math.atan((((x1 + x2) / 2f) - mx) / 40f), altura = (float) Math.atan((((y1 + y2) / 2f) - my) / 40f);
		if (e instanceof LivingEntityRenderState v) {
			v.bodyRot = 180 + lado * 14;
			v.yRot = lado * 24;
			v.xRot = -altura * 14;
		}
		final float alto = e instanceof MestreRenderer.Estado m ? m.alto : e.boundingBoxHeight; // inteiro, com a crista, o chapéu ou a copa
		vivo(g, e, Math.max(10, (y2 - y1) / (alto + 0.2f)), new Vector3f(0, alto / 2 + 0.02f, 0), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x1, y1, x2, y2);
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

		// retrato: o próprio Mestre do mundo, de corpo inteiro, com o time dele dos dois lados
		final List<FormattedCharSequence> fala = font.split(Component.literal("“" + m.fala(l) + "”"), w);
		final int ph = Math.min(78, h - (ly - y) - (dias < 0 ? 5 : 17) - 10 * fala.size());
		Cenario.lugar(g, Cenario.aqui(), x + 3, ly + 3, w - 6, ph - 6, ly + ph - 7, mx, my);
		Cenario.moldura(g, x + 3, ly + 3, w - 6, ph - 6);
		final Entity ent = minecraft == null || minecraft.level == null ? null : minecraft.level.getEntity(entidade);
		if (ent instanceof LivingEntity vivo) {
			retrato(g, vivo, x + 3, ly + 3, x + w - 3, ly + ph - 3, mx, my);
		}
		final List<Especie> time = Mestres.especiesDoTime(m);
		// o do Terreiro luta com qualquer um: eles se revezam, quatro por vez, e esperam enquanto a pessoa olha
		if (Movimento.ligado() && !(mx >= x && mx < x + w && my >= ly && my < ly + ph))
			vezDeles = (int) (Util.getMillis() / 3000 % 100_000);
		final int lado = 26, primeiro = time.size() > 4 ? vezDeles * 4 : 0;
		for (int i = 0; i < Math.min(4, time.size()); i++) {
			final Especie e = time.get((primeiro + i) % time.size());
			final int longe = 26 + i / 2 * lado, ix = x + w / 2 + (i % 2 == 0 ? -longe - lado : longe), iy = ly + ph - 6 - lado;
			figura(g, e.id(), ix, iy, lado, 0xFFFFFFFF);
			if (toque.ler("parceiro." + i, ix, iy, lado, lado, mx, my))
				dica.addAll(font.split(Textos.t("mestres.parceiro", e.nome()), 200));
		}
		ly += ph + 5;
		if (dias >= 0) {
			final String fica = dias == 0 ? Textos.s("mestres.fica_hoje") : dias == 1 ? Textos.s("mestres.fica_um") : Textos.s("mestres.fica", dias);
			g.drawString(font, fica, x + (w - font.width(fica)) / 2, ly - 1, SEPIA, false);
			ly += 12;
		}
		// a fala dele, a tinta
		for (FormattedCharSequence f : fala) {
			g.drawString(font, f, x, ly, TINTA_SUAVE, false);
			ly += 10;
		}
	}

	// ---------------------------------------------------------------- página do treino

	private void paginaTreino(GuiGraphics g, Aprendizado.Mestre m, int x, int y, int w, int h, int mx, int my,
			List<FormattedCharSequence> dica) {
		final EquipeTreinador eq = equipe();
		g.drawString(font, Textos.s("mestres.quem"), x, y, VERMELHA, false);
		if (!eq.equipe().isEmpty() && toque.ler("regra", x, y - 1, w, 10, mx, my))
			dica.addAll(font.split(Textos.t("mestres.regra"), 200));
		// aprendiz: os galetos do bando
		int ax = x, ay = y + 11;
		EquipeTreinador.Guardado achado = null;
		if (aprendiz == null && !eq.equipe().isEmpty())
			aprendiz = primeiroAprendiz(eq).id();
		for (EquipeTreinador.Guardado gd : eq.equipe()) {
			final boolean e = gd.id().equals(aprendiz), s = toque.por("aprendiz." + gd.id(), ax, ay, 22, 22, mx, my, () -> {
				aprendiz = gd.id();
				golpe = null;
				rolagem.topo();
			});
			if (e)
				achado = gd;
			g.fill(ax, ay, ax + 22, ay + 22, e ? 0x40A0783C : s ? 0x28A0783C : 0x10A0783C);
			g.renderOutline(ax, ay, 22, 22, e ? TINTA : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			figura(g, gd.especie(), ax + 2, ay + 2, 18, 0xFFFFFFFF);
			// quantos golpes há para ele aqui: dá para ver quem trazer sem clicar num por um
			final int aprende = faltamAqui(gd);
			if (aprende > 0) {
				final String quantos = String.valueOf(aprende);
				final int lq = font.width(quantos) + 3, qx = ax + 23 - lq, qy = ay + 14;
				g.fill(qx, qy, qx + lq, qy + 9, LivroAntigo.TINTA_VERDE);
				g.drawString(font, quantos, qx + 2, qy + 1, 0xFFFFF4E0, false);
			}
			final Especie esp = DadosGaletocraft.get().especie(gd.especie());
			if (s && esp != null) {
				dica.addAll(font.split(Textos.t("mestres.galeto", br.galetocraft.captura.Apelidos.chamado(gd), gd.individuo().sexo().simbolo, gd.individuo().nivel()), 200));
				if (aprende > 0)
					dica.addAll(font.split(Textos.t("mestres.aprende", aprende).withColor(0xB8F0A0), 200));
			}
			ax += 25;
		}
		int ly = ay + 28;
		if (achado == null) {
			g.drawString(font, Textos.s("mestres.bando_vazio"), x, ly, SEPIA, false);
			return;
		}
		final EquipeTreinador.Guardado sel = achado;
		g.drawString(font, Textos.s("mestres.golpes"), x, ly, VERMELHA, false);
		final List<Aprendizado.Item> lista = treinaveis(sel);
		final String n = Textos.s("mestres.quantos", lista.stream().filter(this::ensina).count(), lista.size());
		g.drawString(font, n, x + w - font.width(n), ly, TINTA_SUAVE, false);
		ly += 11;
		final int fimLista = y + h - 46 - comOutros(g, sel, x, y + h - 59, w, mx, my, dica);
		if (lista.stream().noneMatch(i -> !jaSabe(sel, i.id()))) {
			final Component c = Textos.t(lista.isEmpty() ? "mestres.nada_aqui" : "mestres.tudo_aqui", br.galetocraft.captura.Apelidos.chamado(sel));
			for (FormattedCharSequence f : font.split(c, w)) {
				g.drawString(font, f, x, ly, lista.isEmpty() ? SEPIA : LivroAntigo.TINTA_VERDE, false);
				ly += 10;
			}
			ly += 2;
		}
		// lista com rolagem; o pé guarda a descrição e o botão
		final int cabe = Math.max(1, (fimLista - ly) / LINHA), primeiro = rolagem.medir(lista.size(), cabe);
		final int lw = rolagem.ate() > 0 ? w - 10 : w; // as setinhas têm a coluna delas
		rolagem.setas(g, font, toque, x + w - 6, ly + 1, ly + (cabe - 1) * LINHA + 1, mx, my);
		toque.lista(rolagem);
		for (int k = primeiro; k < Math.min(lista.size(), primeiro + cabe); k++) {
			final Aprendizado.Item i = lista.get(k);
			final boolean sabe = sel.individuo().golpesDeMestre().contains(i.id()), ensina = ensina(i), e = i.id().equals(golpe);
			final boolean s = sabe || !ensina ? toque.ler("golpe." + i.id(), x - 2, ly - 1, lw + 4, LINHA, mx, my)
					: toque.por("golpe." + i.id(), x - 2, ly - 1, lw + 4, LINHA, mx, my, () -> golpe = i.id().equals(golpe) ? null : i.id());
			if (s)
				sobMouse = i;
			if (e || (s && !sabe && ensina))
				g.fill(x - 2, ly - 1, x + lw + 2, ly + LINHA - 1, e ? 0x40A0783C : 0x24A0783C);
			if (e)
				g.fill(x - 2, ly - 1, x - 1, ly + LINHA - 1, VERMELHA);
			final String spr = LivroAntigo.spriteElemento(i.elemento());
			if (spr != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(spr), x, ly, 9, 9);
			final int c = sabe || !ensina ? LivroAntigo.SEPIA_CLARA : LivroAntigo.tinta(i.elemento());
			final String exige = ensina ? "" : Mestres.classe(Aprendizado.complexidade(i)).getString();
			g.drawString(font, LivroAntigo.caber(font, i.nome(Textos.Lingua.daTela()), lw - 26 - (exige.isEmpty() ? 0 : font.width(exige) + 4)), x + 12, ly + 1, c, false);
			if (sabe)
				g.drawString(font, "✔", x + lw - 8, ly + 1, LivroAntigo.TINTA_VERDE, false);
			else if (!ensina) {
				g.drawString(font, exige, x + lw - font.width(exige), ly + 1, LivroAntigo.SEPIA, false);
				if (s)
					dica.addAll(font.split(Textos.t("mestres.forte." + Aprendizado.complexidade(i)), 200));
			}
			ly += LINHA;
		}
		toque.lista(null);

		// pé: o golpe escolhido (ou sob o mouse) e o botão, que sem golpe é só um desafio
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
		} else {
			final boolean pintada = Plumas.venceu(minecraft.player, slug);
			if (faltamAqui(sel) > 0)
				g.drawString(font, LivroAntigo.caber(font, Textos.s("mestres.escolha"), w), x, py + 5, SEPIA, false);
			g.drawString(font, LivroAntigo.caber(font, Textos.s(pintada ? "mestres.so_treino" : "mestres.so_lutar"), w), x, py + 15, pintada ? SEPIA : VERMELHA, false);
		}
		final String tr = Textos.s(golpe == null ? "mestres.desafiar" : "mestres.treinar");
		final int tw = font.width(tr) + 24;
		botao(g, "treinar", x + w - tw, y + h - 16, tw, 16, tr, golpe == null || !jaSabe(sel, golpe), mx, my, this::comecar);
	}

	/** Numa linha só de símbolos, os outros Mestres que têm golpe para este galeto: quantos, quem e onde procurar. Devolve a altura que tomou. */
	private int comOutros(GuiGraphics g, EquipeTreinador.Guardado sel, int x, int y, int w, int mx, int my, List<FormattedCharSequence> dica) {
		final Aprendizado ap = Aprendizado.get();
		final Especie e = DadosGaletocraft.get().especie(sel.especie());
		final Map<String, Integer> faltam = new LinkedHashMap<>();
		if (e != null)
			for (String s : Plumas.MESTRES) {
				final int n = s.equals(slug) ? 0 : (int) ap.porMestre(e.numero(), ap.mestre(s)).stream().filter(i -> !i.exclusivo() && !jaSabe(sel, i.id())).count();
				if (n > 0)
					faltam.put(s, n);
			}
		if (faltam.isEmpty())
			return 0;
		final String titulo = Textos.s("mestres.com_outros");
		g.drawString(font, titulo, x, y + 2, SEPIA, false);
		int ix = x + font.width(titulo) + 6;
		for (Map.Entry<String, Integer> f : faltam.entrySet()) {
			final Elemento el = ap.mestre(f.getKey()).elementoBase();
			final String n = String.valueOf(f.getValue());
			final int l = 11 + font.width(n);
			if (ix + l > x + w)
				break;
			final boolean sobre = toque.ler("outro." + f.getKey(), ix - 1, y, l + 2, 12, mx, my);
			if (sobre) {
				g.fill(ix - 1, y, ix + l + 1, y + 12, 0x28A0783C);
				dica.addAll(font.split(Textos.t("mestres.com_outro", Mestres.nome(f.getKey()), f.getValue()), 200));
				dica.addAll(font.split(Textos.t("mestres.com_outro.onde", Textos.t("galo_do_telhado.lugar." + f.getKey())).withColor(0xDCC3A0), 200));
			}
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.simbolo(el)), ix, y + 1, 10, 10);
			g.drawString(font, n, ix + 11, y + 2, TINTA_SUAVE, false);
			ix += l + 5;
		}
		return 14;
	}

	private static boolean jaSabe(EquipeTreinador.Guardado g, String id) {
		return g.individuo().golpesDeMestre().contains(id);
	}
}
