package br.galetocraft.client.mapa;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.lacos.TrocaNoAr;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.client.mapa.Icones.Alvo;
import br.galetocraft.client.mapa.Radar.Grupo;
import br.galetocraft.client.mapa.Radar.Visto;
import br.galetocraft.client.mapa.Vista.Ponto;
import br.galetocraft.client.mestre.NoiteNoTerreiro;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.texto.Textos;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

/** O mapinha redondo no canto da tela: o chão em volta, os galetos por perto e os lugares, numa peneira com o galo do telhado. */
public final class Mapinha {
	/**
	 * O diâmetro do medalhão dos galetos, a seta de quem joga, a grossura da moldura e as folgas até a beira da tela, em pontos. O galeto é um
	 * desenho pequeno, para o chão aparecer entre um e outro; a seta é maior.
	 */
	private static final int MEDALHAO = 10, SETA = 14, ARO = 6, FOLGA = 6, FOLGA_NORTE = 10;
	/** Embaixo do canto da direita ficam os efeitos do Minecraft: duas fileiras de 25 pontos. */
	private static final int EFEITOS = 52;
	/** O galo passa isto do alto da moldura, e a plaquinha, do pé dela; e as legendas do Minecraft, sete de uma vez, chegam a esta altura do chão. */
	private static final int GALO = 5, PLACA = 9, LEGENDAS = 100;
	/** A barra dos chefes, no meio da tela. */
	private static final int BARRA = 182;
	/** Quanto tempo a distância nova fica escrita embaixo, e de quanto em quanto os grupos são refeitos, em tiques. */
	private static final int AVISO = 40, REFAZER = 10;

	private static List<Grupo> grupos = List.of();
	private static List<Alvo> alvos = List.of();
	private static int avisar, tiques, quantos;
	/** Quantas linhas o placar do Minecraft tem agora; −1 = não há placar na tela. */
	private static int placar = -1;
	/** Até onde descem, à esquerda e à direita, as linhas do F3 que ficam na tela com ele fechado. */
	private static int[] fixas = new int[2];
	private static float[] redondo = {};
	private static int raioDoRedondo;

	private Mapinha() {}

	static void registrar() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, GaletocraftMod.id("mapinha"), Mapinha::desenhar);
	}

	/** Some com F1, com F3, com qualquer tela aberta, na Rinha, em volta da fogueira da Noite dos Mestres e enquanto os cartões da troca estão no ar: ele cobriria o nome do da esquerda. */
	public static boolean aparece() {
		final Minecraft mc = Minecraft.getInstance();
		return Opcoes.mapinha() && Mapa.pronto() && mc.player != null && mc.screen == null && !mc.options.hideGui
				&& !mc.debugEntries.isOverlayVisible() && !Bandinha.naRinha() && !NoiteNoTerreiro.naRoda() && !TrocaNoAr.noAr() && !Visor.aberto();
	}

	static void mudarDistancia() {
		Opcoes.mudarDistancia();
		avisar = AVISO;
		tiques = 0;
	}

	static void tique() {
		avisar = Math.max(0, avisar - 1);
		placar = linhasDoPlacar(Minecraft.getInstance());
		fixas = LinhasFixas.alturas(Minecraft.getInstance());
		final List<Visto> vistos = Mapa.radar().vistos();
		if (tiques++ % REFAZER == 0 || vistos.size() != quantos) {
			quantos = vistos.size();
			final List<Grupo> todos = Radar.juntar(vistos, zoom().vezes(), MEDALHAO * escala());
			grupos = todos.subList(0, Math.min(DadosMapa.get().figuras(), todos.size()));
		}
	}

	static void esquecer() {
		grupos = List.of();
		alvos = List.of();
	}

	private static int escala() {
		return Minecraft.getInstance().getWindow().getGuiScale();
	}

	/** O tamanho escolhido, ou o maior que não encosta na barra dos chefes numa janela estreita. */
	public static int lado() {
		final int cabe = (Minecraft.getInstance().getWindow().getGuiScaledWidth() - BARRA) / 2 - FOLGA;
		return Math.min(Opcoes.mapinhaLado(), cabe >= 96 ? 96 : cabe >= 80 ? 80 : 64);
	}

	/** O canto de cima, à esquerda, da moldura: {x, y}, em pontos da tela. */
	private static int[] canto(LocalPlayer eu) {
		final Window janela = Minecraft.getInstance().getWindow();
		final int altura = janela.getGuiScaledHeight(), lado = lado();
		final boolean efeitos = !eu.getActiveEffects().isEmpty();
		final Opcoes.Canto c = livre(Opcoes.mapinhaCanto(), altura, lado, efeitos, fixas, placar, Minecraft.getInstance().options.showSubtitles().get());
		return new int[] { c == Opcoes.Canto.CIMA_ESQUERDA ? FOLGA : janela.getGuiScaledWidth() - lado - FOLGA, topo(c, altura, lado, efeitos, fixas) };
	}

	/**
	 * Onde cabe uma coluna de {@code altura} no lado esquerdo da tela, {x, y}: embaixo do mapinha, se ele mora ali; no alto, se ele
	 * mora do outro lado; e ao lado dele, se ele é tão grande que não sobra lugar embaixo. Nunca em cima das linhas do F3 que a pessoa
	 * deixou na tela.
	 */
	public static int[] embaixo(LocalPlayer eu, int altura) {
		final int pe = Minecraft.getInstance().getWindow().getGuiScaledHeight() - 2;
		final int alto = Math.max(FOLGA, Math.min(fixas[0] + 3, pe - altura));
		if (!Opcoes.mapinha())
			return new int[] { FOLGA, alto };
		final int[] c = canto(eu);
		if (c[0] != FOLGA)
			return new int[] { FOLGA, alto };
		final int y = c[1] + lado() + PLACA + 3;
		return y + altura <= pe ? new int[] { FOLGA, y } : new int[] { FOLGA + lado() + 4, alto };
	}

	/** De onde o lado direito da tela está livre, embaixo do mapinha se ele mora ali: a beirada da direita e a altura, {x, y}. O primeiro aviso de Progresso do Minecraft, que toma o canto por uns segundos, cabe em cima. */
	public static int[] direita(LocalPlayer eu) {
		final int beirada = Minecraft.getInstance().getWindow().getGuiScaledWidth() - FOLGA;
		final int y = Math.max(36 + (eu.getActiveEffects().isEmpty() ? 0 : EFEITOS / 2), fixas[1] + 3);
		if (!Opcoes.mapinha())
			return new int[] { beirada, y };
		final int[] c = canto(eu);
		return new int[] { beirada, c[0] != FOLGA && c[1] < y + 40 ? c[1] + lado() + PLACA + 3 : y };
	}

	/** Onde o mapinha começa, de cima para baixo, em cada canto. */
	static int topo(Opcoes.Canto canto, int altura, int lado, boolean efeitos, int[] fixas) {
		final int noPe = altura - lado - FOLGA_NORTE - 2; // embaixo dele ainda cabe a plaquinha
		return Math.min(noPe, switch (canto) {
			case CIMA_ESQUERDA -> Math.max(FOLGA_NORTE, fixas[0] + GALO);
			case CIMA_DIREITA -> Math.max(FOLGA_NORTE + (efeitos ? EFEITOS : 0), fixas[1] + GALO);
			case BAIXO_DIREITA -> noPe;
		});
	}

	/**
	 * O canto que a pessoa escolheu, se o placar e as legendas do Minecraft, que moram na direita da tela, não ficariam embaixo dele. Senão, o
	 * outro da direita; e, se nem esse serve, o da esquerda.
	 *
	 * @param fixas  até onde descem as linhas do F3, à esquerda e à direita
	 * @param linhas quantas tem o placar; −1 = não há placar
	 */
	static Opcoes.Canto livre(Opcoes.Canto escolhido, int altura, int lado, boolean efeitos, int[] fixas, int linhas, boolean legendas) {
		// as contas de Gui: 9 pontos por linha, com o título em cima, um pouco acima do meio da tela
		final int pe = altura / 2 + linhas * 3, titulo = pe - linhas * 9 - 10;
		final int livre = Math.min(linhas < 0 ? altura : titulo, legendas ? altura - LEGENDAS : altura);
		final boolean emCima = topo(Opcoes.Canto.CIMA_DIREITA, altura, lado, efeitos, fixas) + lado + PLACA <= livre;
		final boolean embaixo = !legendas && (linhas < 0 || topo(Opcoes.Canto.BAIXO_DIREITA, altura, lado, efeitos, fixas) >= pe);
		if (escolhido == Opcoes.Canto.CIMA_ESQUERDA || (escolhido == Opcoes.Canto.CIMA_DIREITA ? emCima : embaixo))
			return escolhido;
		return emCima ? Opcoes.Canto.CIMA_DIREITA : embaixo ? Opcoes.Canto.BAIXO_DIREITA : Opcoes.Canto.CIMA_ESQUERDA;
	}

	/** O placar que Gui desenharia agora: o da cor do time da pessoa ou o de todos. */
	private static int linhasDoPlacar(Minecraft mc) {
		final Scoreboard quadro = mc.level.getScoreboard();
		final PlayerTeam time = quadro.getPlayersTeam(mc.player.getScoreboardName());
		final DisplaySlot daCor = time == null ? null : DisplaySlot.teamColorToSlot(time.getColor());
		final Objective doTime = daCor == null ? null : quadro.getDisplayObjective(daCor), qual = doTime != null ? doTime : quadro.getDisplayObjective(DisplaySlot.SIDEBAR);
		return qual == null ? -1 : (int) quadro.listPlayerScores(qual).stream().filter(l -> !l.isHidden()).limit(15).count();
	}

	/** O meio dele na tela, {x, y}, em pontos. */
	public static int[] meio() {
		final int[] c = canto(Minecraft.getInstance().player);
		return new int[] { c[0] + lado() / 2, c[1] + lado() / 2 };
	}

	/** Do meio até a moldura, em pixels da tela. */
	private static int raio() {
		return (lado() / 2 - ARO) * escala();
	}

	public static Zoom zoom() {
		return Zoom.doMapinha(raio(), Opcoes.mapinhaDistancia());
	}

	/** Quantos blocos ele mostra do meio até a moldura. */
	public static int alcance() {
		return (int) Math.round(raio() / zoom().vezes());
	}

	/** O que foi desenhado no último quadro, e onde. */
	public static List<Alvo> alvos() {
		return alvos;
	}

	public static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		if (aparece())
			desenhar(g, Minecraft.getInstance().player, tempo.getGameTimeDeltaPartialTick(false));
	}

	/** O mapinha na tela de opções, no lugar em que ele vai ficar: a pessoa vê na hora o que mudou. */
	public static void amostra(GuiGraphics g) {
		final Minecraft mc = Minecraft.getInstance();
		if (Opcoes.mapinha() && Mapa.pronto() && mc.player != null)
			desenhar(g, mc.player, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	private static void desenhar(GuiGraphics g, LocalPlayer eu, float parte) {
		final int escala = escala(), lado = lado(), raio = raio(), x = canto(eu)[0], y = canto(eu)[1];
		final Vec3 aqui = eu.getPosition(parte);
		final float rumo = (float) Math.toRadians(eu.getViewYRot(parte) + 180);
		final Vista vista = Vista.de(aqui.x, aqui.z, zoom(), Opcoes.mapinhaGira() ? -rumo : 0);

		g.pose().pushMatrix();
		g.pose().translate(x + lado / 2f, y + lado / 2f);
		g.pose().scale(1f / escala);
		if (raioDoRedondo != raio) {
			raioDoRedondo = raio;
			redondo = Chao.redondo(raio + ARO * escala / 2f);
		}
		Chao.desenhar(g, redondo, vista, escala, Mapa.luz());
		// o que chega perto da moldura some aos poucos, antes de passar por cima dela
		final double some = raio - escala, cheio = raio - 4 * escala;
		final List<Alvo> desenhados = Icones.lugares(g, Mapa.marcos(), vista, escala, p -> aosPoucos(p, cheio, some));
		desenhados.addAll(Icones.galetos(g, grupos, vista, MEDALHAO, escala, parte, p -> aosPoucos(p, cheio, some)));

		final Figuras eu0 = new Figuras(g, SETA * escala);
		eu0.marca(Marca.EU, 0, 0, 1, vista.giro() + rumo, -1);
		eu0.desenhar(g);
		final int l = lado * escala;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/peneira_" + lado), -l / 2, -l / 2, l, l);
		final int fora = raio + 4 * escala;
		Icones.desenho(g, GaletocraftMod.id("mapa/norte"), Math.round(fora * Mth.sin(vista.giro())), -Math.round(fora * Mth.cos(vista.giro())), escala, 255);
		beira(g, vista, raio, escala, parte, some, desenhados);
		g.pose().popMatrix();
		alvos = desenhados;
		plaquinha(g, eu, x, y + lado, lado);
	}

	private static int aosPoucos(Ponto p, double cheio, double some) {
		return (int) (255 * Math.clamp((some - p.longe()) / (some - cheio), 0, 1));
	}

	/** O que está longe demais mas a pessoa quer achar: o galeto que ela segue, os do Apito e os lugares. */
	private static void beira(GuiGraphics g, Vista vista, int raio, int escala, float parte, double some, List<Alvo> desenhados) {
		final Figuras figuras = new Figuras(g, MEDALHAO * escala);
		final List<Ponto> ocupados = new ArrayList<>();
		for (Visto v : Mapa.radar().vistos()) {
			final Ponto p = vista.ponto(v.onde(parte));
			if (!v.destaque && !Rumo.ehEste(v) || p.longe() < some)
				continue;
			final Ponto na = p.a(raio - 2 * escala);
			if (!Rumo.ehEste(v) && ocupados.stream().anyMatch(o -> Icones.tapa(o, na, escala)))
				continue;
			ocupados.add(na);
			seta(figuras, p, raio, escala);
			Icones.galeto(figuras, v, na, parte, v.opacidade(parte));
			desenhados.add(new Alvo(na, new Grupo(v, 1), null));
		}
		for (Alvo a : Icones.naBeira(vista, escala, ocupados, p -> p.longe() < some ? null : p.a(raio))) {
			if (Rumo.ehEste(a.marco()))
				seta(figuras, a.onde(), raio, escala);
			Icones.desenho(g, a.marco().desenho(), a.onde().x(), a.onde().y(), escala, 255);
			desenhados.add(a);
		}
		figuras.desenhar(g);
	}

	/** A ponta para fora da moldura: é para lá. */
	private static void seta(Figuras figuras, Ponto p, int raio, int escala) {
		final Ponto fora = p.a(raio + 8 * escala);
		figuras.marca(Marca.PONTA, fora.x(), fora.y(), 1, p.rumo(), -1);
	}

	/** Embaixo da moldura: a distância que acabou de mudar, quanto falta até o que a pessoa segue ou as coordenadas. */
	private static void plaquinha(GuiGraphics g, LocalPlayer eu, int x, int y, int lado) {
		final Component texto = texto(eu);
		if (texto == null)
			return;
		final Font fonte = Minecraft.getInstance().font;
		final int larga = fonte.width(texto) + 8, px = Mth.clamp(x + (lado - larga) / 2, 2, g.guiWidth() - larga - 2);
		g.fill(px, y - 3, px + larga, y + PLACA, 0xFF24140A);
		g.fill(px + 1, y - 2, px + larga - 1, y + 8, 0xFF5B3820);
		g.fill(px + 1, y - 2, px + larga - 1, y - 1, 0xFF7A4E2C);
		g.drawString(fonte, texto, px + 4, y - 1, 0xFFFFF0D8, false);
	}

	private static @Nullable Component texto(LocalPlayer eu) {
		if (avisar > 0)
			return Textos.t("mapa.blocos", alcance());
		final int falta = Rumo.falta(eu, Mapa.radar());
		if (falta >= 0)
			return Textos.t("mapa.blocos", falta);
		final BlockPos p = eu.blockPosition();
		return Opcoes.mapinhaCoordenadas() && !eu.isReducedDebugInfo() ? Component.literal(p.getX() + " " + p.getY() + " " + p.getZ()) : null;
	}
}
