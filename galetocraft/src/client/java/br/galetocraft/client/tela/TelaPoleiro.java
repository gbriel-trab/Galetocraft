package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/**
 * O poleiro de casa (cartão 7). Em cima, o terreiro no fim da tarde com quem mora ali: cada lugar da vara é uma vaga, e as que
 * faltam abrir são plumas que os Mestres ainda guardam. Embaixo, um ninho por galeto do Bando e do Plantel: clicar traz para o
 * poleiro ou devolve. As vagas são do jogador, então quem mora em outro poleiro aparece apagado e também ocupa a sua. O botão
 * direito abre a ficha. A dica de cada galeto mostra o presente que ele deixa no balaio ({@link BalaioDica}). O visitante só vê quem mora ali.
 */
public class TelaPoleiro extends TelaBase {
	private static final int CELULA = 34, FIGURA = 32, MARGEM = 12, BARRA = 12, CENA_A = 60;
	/** Altura de tudo o que não é ninho. */
	private static final int FIXO = 106;
	private static final int VOO = 240, INTEIRO = 0xFFFFFFFF, FANTASMA = 0x58FFFFFF;
	/** Mais longe que isto a tela fecha (o servidor aceita até 8 blocos). */
	private static final double LONGE = 7.5;

	private final Moradores.Abrir aberto;
	private int x0, y0, largura, altura, colunas, linhas, vagasX, ninhosX, ninhosY, fila;

	private record Lugar(int x, int y, int w, int h, Guardado quem, boolean ninho) {
		boolean tem(double mx, double my) {
			return Galinheiro.sobre(mx, my, x, y, w, h);
		}
	}

	private record Voo(int x, int y, long inicio) {}

	private List<Lugar> lugares = List.of();
	private Map<UUID, GlobalPos> vistas;
	private final Map<UUID, Voo> voos = new HashMap<>();
	private long avisoAte;
	private boolean puxandoMilho;
	/** O presente de quem está sob o mouse, e depois de que linha da dica ele entra. */
	private BalaioDica presente;
	private int presenteEm;

	public TelaPoleiro(Moradores.Abrir aberto) {
		super(aberto.meu() ? Textos.t("poleiro.titulo") : Textos.t("poleiro.titulo_de", aberto.dono()));
		this.aberto = aberto;
	}

	private int vagasNaTela() {
		return aberto.meu() ? PoleiroRegras.vagasNoMaximo() : Math.clamp(aberto.moradores().size(), 5, 10);
	}

	@Override
	protected void init() {
		colunas = vagasNaTela();
		linhas = aberto.meu() ? Math.clamp((height - 12 - FIXO) / CELULA, 2, 5) : 0;
		largura = colunas * CELULA + 2 * MARGEM + (aberto.meu() ? BARRA : 0);
		altura = aberto.meu() ? FIXO + linhas * CELULA : CENA_A + 26;
		x0 = (width - largura) / 2;
		y0 = (height - altura) / 2 + 4;
		ninhosX = x0 + MARGEM;
		ninhosY = y0 + FIXO - 11;
		vagasX = x0 + (largura - colunas * CELULA) / 2;
	}

	private int cenaY() {
		return y0 + 14;
	}

	/** O pé de quem está na vara. */
	private int varaY() {
		return cenaY() + 37;
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	private boolean cheio() {
		return Moradores.de(minecraft.player).size() >= Moradores.vagas(minecraft.player);
	}

	private GlobalPos aqui() {
		return GlobalPos.of(minecraft.level.dimension(), aberto.onde());
	}

	/** O meio de uma parte da tela, para o teste clicar com o mouse de verdade: "vaga" e "ninho". */
	public int[] onde(String parte, int i) {
		return parte.equals("vaga") ? new int[] { vagasX + i * CELULA + CELULA / 2, cenaY() + 22 }
				: new int[] { ninhosX + i % colunas * CELULA + CELULA / 2, ninhosY + i / colunas * CELULA + CELULA / 2 };
	}

	@Override
	public void tick() {
		if (minecraft == null || minecraft.player == null || !minecraft.player.position().closerThan(Vec3.atCenterOf(aberto.onde()), LONGE)
				|| !minecraft.level.getBlockState(aberto.onde()).is(br.galetocraft.casa.PoleiroBlock.POLEIRO))
			onClose();
	}

	// ---------------------------------------------------------------- desenho

	static void sprite(GuiGraphics g, String nome, int x, int y, int w, int h, int cor) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(br.galetocraft.GaletocraftMod.MOD_ID, "casa/" + nome), x, y, w, h, cor);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		if (minecraft == null || minecraft.player == null)
			return;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		presente = null;
		Terreiro.tabua(g, x0, y0, largura, altura, false);
		sprite(g, "entardecer", ninhosX, cenaY(), largura - 2 * MARGEM, CENA_A, INTEIRO);
		g.renderOutline(ninhosX - 1, cenaY() - 1, largura - 2 * MARGEM + 2, CENA_A + 2, 0xFF1A0E08);
		Galinheiro.sprite(g, "poleiro", ninhosX + 1, varaY() - 1, largura - 2 * MARGEM - 2, 9);
		if (aberto.meu())
			meu(g, mx, my, dica);
		else
			deOutro(g, mx, my, dica);
		if (presente != null) {
			final List<ClientTooltipComponent> partes = new ArrayList<>(dica.stream().map(ClientTooltipComponent::create).toList());
			partes.add(presenteEm, presente);
			Terreiro.dicaComDesenho(g, font, partes, mx, my);
		} else if (!dica.isEmpty()) {
			Terreiro.dica(g, font, dica, mx, my);
		}
	}

	private void titulo(GuiGraphics g, String texto) {
		Terreiro.faixaTitulo(g, font, x0 + largura / 2, y0 - 7, texto, Terreiro.PANO_VERMELHO);
	}

	/** Quem está de visita: os moradores e o nome de cada um. */
	private void deOutro(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		titulo(g, title.getString());
		final List<Moradores.Visto> quem = aberto.moradores();
		final int inicio = x0 + (largura - quem.size() * CELULA) / 2;
		for (int i = 0; i < quem.size(); i++) {
			final Moradores.Visto v = quem.get(i);
			final int x = inicio + i * CELULA;
			final boolean sob = Galinheiro.sobre(mx, my, x, cenaY(), CELULA, CENA_A);
			figura(g, v.especie(), x + 1, varaY() - FIGURA + (sob ? -1 : 1), FIGURA, INTEIRO);
			nivel(g, x, v.nivel(), sob);
			if (sob) {
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, v.nome()));
				dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Component.literal((v.femea() ? Individuo.Sexo.FEMEA : Individuo.Sexo.MACHO).simbolo + " ")
						.append(Textos.t("bando.nivel", v.nivel()))));
			}
		}
		if (quem.isEmpty())
			recado(g, Textos.s("poleiro.ninguem"), cenaY() + 10);
	}

	private void meu(GuiGraphics g, int mx, int my, List<FormattedCharSequence> dica) {
		final EquipeTreinador eq = equipe();
		final Map<UUID, GlobalPos> casas = Moradores.de(minecraft.player);
		final int vagas = Moradores.vagas(minecraft.player);
		final GlobalPos aqui = aqui();
		arrumar(eq, casas, aqui);
		titulo(g, title.getString() + "  " + casas.size() + "/" + vagas);

		Lugar sob = null;
		for (Lugar l : lugares)
			if (l.tem(mx, my))
				sob = l;
		// as vagas: quem mora aqui, quem mora em outro poleiro, as livres e as que um Mestre ainda guarda
		final int ocupadas = (int) lugares.stream().filter(l -> !l.ninho()).count();
		for (int i = 0; i < colunas; i++) {
			final int x = vagasX + i * CELULA;
			final boolean nela = Galinheiro.sobre(mx, my, x, cenaY(), CELULA, CENA_A);
			if (i < ocupadas) {
				vaga(g, lugares.get(i), aqui.equals(casas.get(lugares.get(i).quem().id())), nela, dica);
			} else if (i < vagas) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), x + 6, varaY() - 23, 22, 22, nela ? 0xF0FFF4C0 : 0xA0FFF4E0);
				if (nela)
					dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("poleiro.vaga")));
			} else {
				sprite(g, "pluma_presa", x + 11, varaY() - 17, 11, 18, nela ? INTEIRO : 0xE8FFFFFF);
				if (nela)
					dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("poleiro.presa")));
			}
		}

		linha(g, casas.size(), vagas);
		g.renderOutline(ninhosX - 1, ninhosY - 1, colunas * CELULA + 2, linhas * CELULA + 2, 0xFF1A0E08);
		final List<Guardado> todos = eq.todos();
		for (int i = 0; i < colunas * linhas; i++) {
			final int k = fila * colunas + i, x = ninhosX + i % colunas * CELULA, y = ninhosY + i / colunas * CELULA;
			Galinheiro.sprite(g, "ninho_" + (1 + (k * 7 + k / 5) % 3), x, y, CELULA, CELULA);
			if (k < todos.size())
				ninho(g, eq, todos.get(k), casas.get(todos.get(k).id()), aqui, x, y, k < eq.equipe().size(), dica, mx, my);
		}
		milho(g);
		if (todos.isEmpty())
			recado(g, Textos.s("poleiro.sem_galetos"), ninhosY + (linhas * CELULA - 20) / 2);
		voar(g);
	}

	/** Entre as vagas e os ninhos: o que fazer e como abrir mais uma. */
	private void linha(GuiGraphics g, int moram, int vagas) {
		final int y = cenaY() + CENA_A + 7;
		final boolean cheio = moram >= vagas, avisando = cheio && Util.getMillis() < avisoAte;
		g.drawString(font, Textos.s(cheio ? "poleiro.cheio" : "poleiro.convite"), ninhosX, y,
				avisando ? Terreiro.DOURADO : Terreiro.TEXTO, true);
		if (vagas < PoleiroRegras.vagasNoMaximo()) {
			final String t = Textos.s("poleiro.vence");
			final int x = x0 + largura - MARGEM - font.width(t);
			g.drawString(font, t, x, y, avisando ? Terreiro.DOURADO : Terreiro.SUAVE, true);
			sprite(g, "pluma", x - 14, y - 6, 11, 18, INTEIRO);
		}
	}

	/** Alguém na vara. O que mora em outro poleiro ocupa a vaga, mas só a sombra dele está aqui. */
	private void vaga(GuiGraphics g, Lugar l, boolean daqui, boolean nela, List<FormattedCharSequence> dica) {
		final Guardado quem = l.quem();
		if (!voos.containsKey(quem.id()))
			figura(g, quem.especie(), l.x() + 1, varaY() - FIGURA + (nela ? -1 : 1), FIGURA, daqui ? INTEIRO : FANTASMA);
		nivel(g, l.x(), quem.individuo().nivel(), nela);
		if (!daqui)
			sprite(g, "outro", l.x() + 1, cenaY() + 2, 11, 10, INTEIRO);
		if (nela) {
			quemE(quem, dica);
			if (!daqui)
				dica.addAll(Galinheiro.frase(font, 0xF4E4C4, Textos.t("poleiro.outro")));
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t(daqui ? "poleiro.sai" : "poleiro.entra")));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("plantel.ficha")));
		}
	}

	/** Quem é e que presente deixa no balaio. */
	private void quemE(Guardado quem, List<FormattedCharSequence> dica) {
		dica.addAll(Galinheiro.dica(font, quem));
		presente = BalaioDica.de(DadosGaletocraft.get().especie(quem.especie()), quem.individuo());
		presenteEm = dica.size();
	}

	/** A plaquinha do nível, pendurada na vara por dois fios. */
	private void nivel(GuiGraphics g, int x, int nivel, boolean acesa) {
		final String nv = String.valueOf(nivel);
		final int w = Math.max(16, font.width(nv) + 8), px = x + (CELULA - w) / 2, y = varaY() + 9;
		g.fill(px + 3, y - 3, px + 4, y + 1, 0xFFB08A5A);
		g.fill(px + w - 4, y - 3, px + w - 3, y + 1, 0xFFB08A5A);
		Terreiro.placa(g, px, y, w, 12, acesa, true);
		g.drawString(font, nv, px + (w - font.width(nv)) / 2 + (nv.length() == 1 ? 1 : 0), y + 2, Terreiro.TEXTO, true);
	}

	private void ninho(GuiGraphics g, EquipeTreinador eq, Guardado quem, GlobalPos casa, GlobalPos aqui, int x, int y, boolean noBando,
			List<FormattedCharSequence> dica, int mx, int my) {
		final boolean sob = Galinheiro.sobre(mx, my, x, y, CELULA, CELULA), daqui = aqui.equals(casa);
		if (sob)
			g.renderOutline(x, y, CELULA, CELULA, Terreiro.DOURADO);
		figura(g, quem.especie(), x + 1, y + (sob ? 0 : 1), FIGURA, casa == null ? INTEIRO : FANTASMA);
		final String nv = String.valueOf(quem.individuo().nivel());
		final int nx = x + CELULA - 1 - font.width(nv), ny = y + CELULA - 9;
		g.fill(nx - 2, ny - 1, x + CELULA - 1, ny + 8, 0xC0241309);
		g.drawString(font, nv, nx, ny, Terreiro.TEXTO, false);
		if (noBando)
			sprite(g, "bando", x + CELULA - 9, y + 1, 7, 7, INTEIRO);
		if (casa != null)
			sprite(g, daqui ? "mora" : "outro", x + 2, y + 2, 11, 10, INTEIRO);
		if (sob) {
			quemE(quem, dica);
			if (noBando)
				dica.addAll(Galinheiro.frase(font, 0x8FD08A, Textos.t("poleiro.no_bando")));
			if (casa != null && !daqui)
				dica.addAll(Galinheiro.frase(font, 0xF4E4C4, Textos.t("poleiro.outro")));
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t(daqui ? "poleiro.sai" : casa == null && cheio() ? "poleiro.cheio" : "poleiro.entra")));
			dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("plantel.ficha")));
		}
	}

	private void recado(GuiGraphics g, String texto, int y) {
		final int w = font.width(texto) + 20, x = x0 + (largura - w) / 2;
		Terreiro.placa(g, x, y, w, 20, false, true);
		g.drawString(font, texto, x + 10, y + 6, Terreiro.TEXTO, true);
	}

	/** Põe cada um no seu lugar. Quem acabou de mudar voa do ninho para a vara, ou de volta. */
	private void arrumar(EquipeTreinador eq, Map<UUID, GlobalPos> casas, GlobalPos aqui) {
		fila = Math.clamp(fila, 0, ultimaFila());
		final List<Lugar> antes = lugares;
		lugares = new ArrayList<>();
		final List<Guardado> todos = eq.todos(), moram = new ArrayList<>(todos.stream().filter(q -> aqui.equals(casas.get(q.id()))).toList());
		moram.addAll(todos.stream().filter(q -> casas.containsKey(q.id()) && !aqui.equals(casas.get(q.id()))).toList());
		for (int i = 0; i < moram.size() && i < colunas; i++)
			lugares.add(new Lugar(vagasX + i * CELULA, cenaY(), CELULA, CENA_A, moram.get(i), false));
		for (int i = 0; i < colunas * linhas && fila * colunas + i < todos.size(); i++)
			lugares.add(new Lugar(ninhosX + i % colunas * CELULA, ninhosY + i / colunas * CELULA, CELULA, CELULA, todos.get(fila * colunas + i), true));
		if (vistas != null && !vistas.equals(casas))
			for (Guardado q : todos) {
				final boolean era = aqui.equals(vistas.get(q.id())), e = aqui.equals(casas.get(q.id()));
				if (era == e)
					continue;
				antes.stream().filter(l -> l.quem().id().equals(q.id()) && l.ninho() == e).findFirst()
						.ifPresent(l -> voos.put(q.id(), new Voo(l.x() + 1, l.ninho() ? l.y() + 1 : varaY() - FIGURA + 1, Util.getMillis())));
			}
		vistas = casas;
	}

	private void voar(GuiGraphics g) {
		final long agora = Util.getMillis();
		voos.values().removeIf(v -> agora - v.inicio() >= VOO);
		voos.forEach((id, v) -> {
			final Lugar para = lugares.stream().filter(l -> l.quem().id().equals(id)).findFirst().orElse(null);
			if (para == null)
				return;
			final double t = (agora - v.inicio()) / (double) VOO, anda = 1 - Math.pow(1 - t, 3);
			figura(g, para.quem().especie(), (int) Math.round(Mth.lerp(anda, v.x(), para.x() + 1)),
					(int) Math.round(Mth.lerp(anda, v.y(), para.ninho() ? para.y() + 1 : varaY() - FIGURA + 1) - 12 * Math.sin(Math.PI * t)), FIGURA, INTEIRO);
		});
	}

	// ---------------------------------------------------------------- rolagem

	private int ultimaFila() {
		return Math.max(0, (equipe().total() + colunas - 1) / colunas - linhas);
	}

	private int milhoA() {
		return Math.max(26, linhas * linhas * CELULA / (ultimaFila() + linhas));
	}

	private int milhoX() {
		return ninhosX + colunas * CELULA + 4;
	}

	private void milho(GuiGraphics g) {
		final int x = milhoX(), h = linhas * CELULA;
		g.fill(x, ninhosY, x + 8, ninhosY + h, 0x70140A04);
		g.renderOutline(x, ninhosY, 8, h, 0x60000000);
		if (ultimaFila() > 0)
			Galinheiro.sprite(g, "milho", x, ninhosY + (h - milhoA()) * fila / ultimaFila(), 8, milhoA());
	}

	private void puxar(double my) {
		final double livre = linhas * CELULA - milhoA();
		fila = Math.clamp(Math.round((my - ninhosY - milhoA() / 2.0) / livre * ultimaFila()), 0, ultimaFila());
	}

	// ---------------------------------------------------------------- mouse

	/** Traz para este poleiro ou devolve, se dá: é o servidor quem confere e decide. */
	private void mudar(Guardado quem) {
		final Map<UUID, GlobalPos> casas = Moradores.de(minecraft.player);
		final boolean mora = !aqui().equals(casas.get(quem.id()));
		if (mora && !casas.containsKey(quem.id()) && cheio()) {
			avisoAte = Util.getMillis() + 2500;
			return;
		}
		ClientPlayNetworking.send(new Moradores.Morar(aberto.onde(), quem.id(), mora));
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PARROT_FLY, mora ? 1.2f : 0.9f, 0.4f));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (aberto.meu() && minecraft != null && minecraft.player != null) {
			if (ultimaFila() > 0 && Galinheiro.sobre(evento.x(), evento.y(), milhoX() - 2, ninhosY, 12, linhas * CELULA)) {
				puxandoMilho = true;
				puxar(evento.y());
				return true;
			}
			for (Lugar l : lugares)
				if (l.tem(evento.x(), evento.y())) {
					if (evento.button() == 0)
						mudar(l.quem());
					else if (evento.button() == 1)
						minecraft.setScreen(new TelaGaleto(this, l.quem()));
					return true;
				}
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		puxandoMilho = false;
		return super.mouseReleased(evento);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		if (puxandoMilho)
			puxar(evento.y());
		return puxandoMilho || super.mouseDragged(evento, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (aberto.meu())
			fila = Math.clamp(fila - (int) Math.signum(dy), 0, ultimaFila());
		return true;
	}
}
