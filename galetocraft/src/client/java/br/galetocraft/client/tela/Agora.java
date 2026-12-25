package br.galetocraft.client.tela;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mixin.ClientAdvancementsAcesso;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Fita;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Proximo;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.spawn.Encontros;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.vila.Vilas;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O bilhete "Agora", preso no Galetário: o próximo passo de quem joga ({@link Proximo}), como se faz e, num toque, a tela que
 * ajuda. Tudo sai do que o cliente já sabe.
 */
final class Agora {
	private static final int DENTRO = 7;

	/** @param abre a tela que ajuda; null = é lá fora que se resolve */
	record Passo(Proximo qual, Component frase, Component como, @Nullable Supplier<Screen> abre) {}

	private Agora() {}

	/** As metas da Caderneta que ele já cumpriu. As que o servidor ainda nem mostrou não estão cumpridas. */
	static Set<Meta> feitas(LocalPlayer eu) {
		final ClientAdvancements metas = eu.connection.getAdvancements();
		final Map<AdvancementHolder, AdvancementProgress> progresso = ((ClientAdvancementsAcesso) metas).galetocraft$progresso();
		final Set<Meta> feitas = EnumSet.noneOf(Meta.class);
		for (Meta m : Meta.values()) {
			final AdvancementHolder h = metas.get(GaletocraftMod.id("caderneta/" + m.id()));
			final AdvancementProgress p = h == null ? null : progresso.get(h);
			if (p != null && p.isDone())
				feitas.add(m);
		}
		return feitas;
	}

	static Passo passo(LocalPlayer eu) {
		final Set<Meta> feitas = feitas(eu);
		final Descobertas sabe = Descobertas.de(eu);
		final EquipeTreinador time = EquipeTreinador.de(eu);
		final int bando = time.equipe().size(), plumas = Plumas.de(eu).size(), recorde = Escada.de(eu).recorde();
		int faltam = 0;
		boolean lenda = true;
		for (Especie e : DadosGaletocraft.get().especies())
			if (sabe.conhecimento(e.id()) != Conhecimento.CAPTURADA)
				if (Regras.lendario(e.raridade()))
					lenda = Encontros.temDono(eu); // a que já é de outra pessoa não volta: procurar seria à toa
				else
					faltam++;
		final Fita ultima = Fita.values()[Fita.values().length - 1];
		final Dupla.Convite convite = Ajuda.TECLA.isUnbound() ? null : Dupla.Convite.de(eu);
		final Proximo qual = Proximo.de(new Proximo.Caminho(feitas.contains(Meta.INICIAL) || bando > 0, feitas.contains(Meta.RINHA) || plumas > 0, convite == null, bando,
				Vilas.achouAlguma(eu) || maisPerto(eu, "vila") == null, feitas.contains(Meta.POLEIRO), plumas, feitas.contains(Meta.NOITE), faltam, recorde,
				ultima.degrau(), lenda));
		final Component tecla = Component.keybind("key.galetocraft.lancar");
		return switch (qual) {
			case INICIAL -> passo(qual, TelaInicial::new);
			case RINHA -> new Passo(qual, frase(qual), como(qual, tecla), null);
			case AJUDA -> new Passo(qual, convite.frase(), como(qual, Apelidos.nome(convite.quem())), null);
			case BANDO -> bando(bando < Proximo.BANDO_DO_MESTRE ? Proximo.BANDO_DO_MESTRE : Proximo.BANDO_CHEIO, !time.reservas().isEmpty());
			case VILA -> vila(eu);
			case POLEIRO -> poleiro(eu);
			case MESTRE, PLUMAS -> mestre(eu, qual, Plumas.MESTRES.size() - plumas);
			case NOITE -> passo(qual, plumas(-1));
			case GALETARIO -> new Passo(qual, faltam == 1 ? Textos.t("agora.galetario.um") : frase(qual, faltam), como(qual), aba(1));
			case ESCADA -> new Passo(qual, frase(qual, ultima.degrau()), recorde == 0 ? Textos.t("agora.escada.como.primeira") : como(qual, recorde), null);
			case LENDA -> passo(qual, null);
			case FESTA -> festa(Meta.values().length - feitas.size());
		};
	}

	/** Já passou por tudo. Se ainda falta meta na Caderneta, o bilhete diz quantas: "fez de tudo" ao lado de 17/20 seria mentira. */
	static Passo festa(int metas) {
		return metas == 0 ? passo(Proximo.FESTA, TelaCartela::new)
				: new Passo(Proximo.FESTA, Textos.conta("agora.festa.metas", metas), Textos.t("agora.festa.metas.como"), null);
	}

	/** Falta gente no Bando: se há galeto dele no Plantel, é só trazer; se não, capturar. */
	private static Passo bando(int pede, boolean noPlantel) {
		final Component frase = frase(Proximo.BANDO, pede);
		if (noPlantel)
			return new Passo(Proximo.BANDO, frase, Textos.t("agora.bando.como.plantel"), () -> new TelaPlantel(Minecraft.getInstance().screen));
		return new Passo(Proximo.BANDO, frase, pede == Proximo.BANDO_DO_MESTRE ? como(Proximo.BANDO, pede) : Textos.t("agora.bando.como.cheio"), aba(1));
	}

	/** Quem já montou um poleiro e não escolheu ninguém só precisa escolher. */
	private static Passo poleiro(LocalPlayer eu) {
		if (Mapa.lugares().stream().noneMatch(l -> l.tipo().equals("poleiro")))
			return passo(Proximo.POLEIRO, null);
		final BlockPos perto = maisPerto(eu, "poleiro");
		return new Passo(Proximo.POLEIRO, Textos.t("agora.poleiro.vazio"), Textos.t("agora.poleiro.vazio.como"), perto == null ? null : () -> new TelaMapa(perto));
	}

	/** Falta pluma: se há uma fogueira de Mestre no mapa dele, é para lá; se não, a gravura de um lugar onde um dos que faltam acampa. */
	private static Passo mestre(LocalPlayer eu, Proximo qual, int faltam) {
		final Component frase = qual == Proximo.MESTRE ? frase(qual) : faltam == 1 ? Textos.t("agora.plumas.uma") : frase(qual, faltam);
		final BlockPos fogueira = maisPerto(eu, l -> fogueiraQueServe(l, Plumas.de(eu)));
		if (fogueira != null)
			return new Passo(qual, frase, rumo(eu, "agora.mestre.fogueira", fogueira), () -> new TelaMapa(fogueira));
		final String falta = Plumas.MESTRES.stream().filter(s -> !Plumas.de(eu).contains(s)).findFirst().orElseThrow();
		return new Passo(qual, frase, Textos.t("agora.mestre.como", Textos.t("galo_do_telhado.lugar." + falta)), plumas(Plumas.MESTRES.indexOf(falta)));
	}

	/** A fogueira de um Mestre que ele já venceu fica acesa mais uns dias, mas dali não vem pluma. A de quem ele ainda não viu, quem sabe. */
	static boolean fogueiraQueServe(Lugar l, Collection<String> plumas) {
		return l.tipo().equals("mestre") && plumas.stream().noneMatch(s -> l.nome().equals(Textos.t("mapa.lugar.mestre", Mestres.nome(s))));
	}

	/** A vila de que ele ouviu falar e a que ainda não foi: para que lado fica. */
	private static Passo vila(LocalPlayer eu) {
		final BlockPos praca = maisPerto(eu, "vila");
		return new Passo(Proximo.VILA, frase(Proximo.VILA), rumo(eu, "agora.vila.como", praca), () -> new TelaMapa(praca));
	}

	/** O lugar deste tipo mais perto dele, dos que estão no mapa. */
	private static @Nullable BlockPos maisPerto(LocalPlayer eu, String tipo) {
		return maisPerto(eu, l -> l.tipo().equals(tipo));
	}

	private static @Nullable BlockPos maisPerto(LocalPlayer eu, Predicate<Lugar> qual) {
		return Mapa.lugares().stream().filter(l -> l.mundo() == eu.level().dimension() && qual.test(l)).map(Lugar::onde)
				.min(Comparator.comparingDouble(eu.blockPosition()::distSqr)).orElse(null);
	}

	private static Component rumo(LocalPlayer eu, String chave, BlockPos la) {
		return Textos.t(chave, Rumo.nome(eu.position(), la), Rumo.longe(eu.position(), la));
	}

	private static Passo passo(Proximo qual, @Nullable Supplier<Screen> abre) {
		return new Passo(qual, frase(qual), como(qual), abre);
	}

	private static Component frase(Proximo qual, Object... args) {
		return Textos.t("agora." + qual.id(), args);
	}

	private static Component como(Proximo qual, Object... args) {
		return Textos.t("agora." + qual.id() + ".como", args);
	}

	private static Supplier<Screen> aba(int qual) {
		return () -> new TelaGaletario(qual);
	}

	private static Supplier<Screen> plumas(int tocada) {
		return () -> {
			PaginaPlumas.mostrar(tocada);
			return new TelaGaletario(3);
		};
	}

	// ---------------------------------------------------------------- o desenho

	/** O bilhete inteiro, com o jeito de fazer; o toque abre a tela que ajuda, se há uma. Devolve onde ele termina. */
	static int inteiro(GuiGraphics g, Font font, Areas toque, Passo p, int x, int y, int w, int mx, int my) {
		return papel(g, font, toque, p, font.split(p.como, w - DENTRO * 2), p.abre == null ? null : () -> Minecraft.getInstance().setScreen(p.abre.get()), x, y, w, mx, my);
	}

	/** Só a frase, para onde há pouco espaço: o toque abre a página da Caderneta, onde está o resto. */
	static int curto(GuiGraphics g, Font font, Areas toque, Passo p, int x, int y, int w, int mx, int my) {
		return papel(g, font, toque, p, List.of(), () -> Minecraft.getInstance().setScreen(new TelaCaderneta()), x, y, w, mx, my);
	}

	private static int papel(GuiGraphics g, Font font, Areas toque, Passo p, List<FormattedCharSequence> como, @Nullable Runnable acao, int x, int y, int w, int mx, int my) {
		final List<FormattedCharSequence> frase = font.split(p.frase, w - DENTRO * 2);
		final int h = DENTRO * 2 + 10 * (1 + frase.size() + como.size()) - 1 + (como.isEmpty() ? 0 : 2);
		final boolean acesa = acao != null && toque.por("agora", x, y, w, h, mx, my, acao);
		g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x38000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("tachinha"), x + w / 2 - 4, y - 3, 8, 8);
		int ly = y + DENTRO;
		g.drawString(font, Textos.s("agora.titulo"), x + DENTRO, ly, LivroAntigo.TINTA_VERMELHA, false);
		if (acao != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("seta"), x + w - DENTRO - 7 + (acesa ? 1 : 0), ly, 7, 7, acesa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA);
		for (FormattedCharSequence l : frase)
			g.drawString(font, l, x + DENTRO, ly += 10, LivroAntigo.TINTA, false);
		ly += 2;
		for (FormattedCharSequence l : como)
			g.drawString(font, l, x + DENTRO, ly += 10, LivroAntigo.TINTA_SUAVE, false);
		if (acesa && como.isEmpty()) // embaixo do bilhete, para não tapar a frase
			Terreiro.dica(g, font, font.split(p.como, 200), mx, y + h + 18);
		return y + h;
	}
}
