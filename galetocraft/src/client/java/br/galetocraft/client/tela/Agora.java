package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Jornadas;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.chefe.Donos;
import br.galetocraft.chefe.DonosRegras;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.mapa.Radar;
import br.galetocraft.client.mixin.ClientAdvancementsAcesso;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Fita;
import br.galetocraft.foto.Album;
import br.galetocraft.galista.Pistas;
import br.galetocraft.guia.Guia;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Caminhos.Resposta;
import br.galetocraft.meta.Proximo;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.Ovo;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Turma;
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
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O que quem joga pode fazer agora ({@link Proximo}), dito em palavras: a frase, como se faz e a tela que ajuda. O próximo passo do jogo
 * fica num bilhete na Caderneta; na primeira página do Galetário quem fala é o {@link Compadre}. Tudo sai do que o cliente já sabe, e do
 * que o servidor {@link Achados achou} por perto.
 */
final class Agora {
	private static final int DENTRO = 7;
	/** Entre quantos dos mais fáceis se escolhe o que falta de hoje. */
	private static final int FACEIS = 3;
	/** A menos blocos que isto, a terra que o servidor achou é esta mesma. */
	private static final int AQUI = 48;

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

	/** O que o jogo sabe de quem joga, no lado dele. */
	static Proximo.Caminho caminho(LocalPlayer eu) {
		final Set<Meta> feitas = feitas(eu);
		final int bando = EquipeTreinador.de(eu).equipe().size(), plumas = Plumas.de(eu).size();
		int faltam = 0;
		boolean lenda = true;
		for (Especie e : DadosGaletocraft.get().especies())
			if (Descobertas.de(eu).conhecimento(e.id()) != Conhecimento.CAPTURADA)
				if (Regras.lendario(e.raridade()))
					lenda = false;
				else
					faltam++;
		final boolean visitou = Vilas.achouAlguma(eu);
		final Proximo.Extras extras = new Proximo.Extras(visitou, visitou && !semLugar(povo(eu)), fotos(eu) > 0, Turma.nivel(eu) < BaseRegras.nivelMaximo(),
				Ninhada.temCasal(eu), Ninhada.pronto(eu) != null, Andancas.regioes(eu).size() < Regioes.todas().size(), podeViajar(eu));
		return new Proximo.Caminho(feitas.contains(Meta.INICIAL) || bando > 0, feitas.contains(Meta.RINHA) || plumas > 0, convite(eu) == null, bando, visitou || semVila(eu),
				feitas.contains(Meta.POLEIRO), plumas, feitas.contains(Meta.NOITE), faltaDono(eu) && !semLugar(dono(eu)), faltam, Escada.de(eu).recorde(), ultimoDegrau(), lenda, extras);
	}

	private static Dupla.@Nullable Convite convite(LocalPlayer eu) {
		return Ajuda.TECLA.isUnbound() ? null : Dupla.Convite.de(eu);
	}

	/** Há galeto parado na Caixa, e o poleiro dele, aqui perto, não tem ninguém na estrada? De longe não dá para saber: então não se diz nada. */
	private static boolean podeViajar(LocalPlayer eu) {
		final BlockPos casa = maisPerto(eu, "poleiro");
		return casa != null && !Andancas.regioes(eu).isEmpty() && eu.level().getBlockEntity(casa) instanceof PoleiroMemoria p && (p.jornada() == null || p.jornada().voltou())
				&& !Jornadas.livres(eu).isEmpty();
	}

	private static int ultimoDegrau() {
		return Fita.values()[Fita.values().length - 1].degrau();
	}

	/** Quantas fotos faltam no álbum. */
	private static int fotos(LocalPlayer eu) {
		final Album album = Album.de(eu);
		int n = 0;
		for (int i = 0; i < Album.paginas(); i++)
			n += Album.cabem(i) - album.coladas(i);
		return n;
	}

	// ---------------------------------------------------------------- o que o servidor procura

	/** O servidor já respondeu que não há? */
	private static boolean semLugar(@Nullable Resposta r) {
		return r != null && r.onde().isEmpty();
	}

	/** Nenhuma vila de que ela ouviu falar, e nenhuma por perto. */
	private static boolean semVila(LocalPlayer eu) {
		return maisPerto(eu, "vila") == null && semLugar(vilaPerto(eu));
	}

	static @Nullable Resposta vilaPerto(LocalPlayer eu) {
		return Achados.sobre(eu, Que.VILA, "", r -> jaFoi(eu, r));
	}

	/** A vila mais perto de um povo que ela não conhece; null = o servidor ainda procura. */
	static @Nullable Resposta povo(LocalPlayer eu) {
		return Achados.sobre(eu, Que.POVO, "", r -> jaFoi(eu, r));
	}

	private static boolean jaFoi(LocalPlayer eu, Resposta r) {
		return r.onde().isPresent() && Vilas.achou(eu, GlobalPos.of(eu.level().dimension(), r.onde().get()));
	}

	/** A terra mais perto em que acampa um Mestre que falta. */
	static @Nullable Resposta mestre(LocalPlayer eu) {
		return Achados.sobre(eu, Que.MESTRE, "", r -> Plumas.de(eu).contains(r.quem()));
	}

	/** Ela já está lá: não há caminho para mostrar. */
	static boolean aqui(LocalPlayer eu, Resposta r) {
		return r.onde().isPresent() && r.onde().get().atY(eu.getBlockY()).closerThan(eu.blockPosition(), AQUI);
	}

	/** A terra mais perto em que mora esta espécie. */
	static @Nullable Resposta terraDe(LocalPlayer eu, String especie) {
		return Achados.sobre(eu, Que.ESPECIE, especie, r -> false);
	}

	static @Nullable Resposta dono(LocalPlayer eu) {
		return Achados.sobre(eu, Que.DONO, "", r -> r.onde().isPresent() && Donos.venceu(eu, r.quem()));
	}

	private static boolean faltaDono(LocalPlayer eu) {
		return Donos.pareo(eu) && DonosRegras.N.donos().keySet().stream().anyMatch(d -> !Donos.venceu(eu, d));
	}

	// ---------------------------------------------------------------- o que cada passo diz

	/** O próximo de quem segue o jogo do começo ao fim. */
	static Passo passo(LocalPlayer eu) {
		final Proximo.Caminho c = caminho(eu);
		return passo(eu, c, Proximo.de(c));
	}

	/** O do bilhete das metas: enquanto se aprende a jogar, é o passo do guia, o mesmo que está no canto da tela. */
	static Passo doBilhete(LocalPlayer eu) {
		final Passo p = passo(eu);
		final br.galetocraft.guia.Passo daVez = Opcoes.guia() ? Guia.de(eu).daVez() : null;
		return daVez == null ? p : new Passo(p.qual, GuiaNaTela.titulo(daVez), PaginaComeco.explica(daVez), daVez == br.galetocraft.guia.Passo.ESCOLHER ? TelaInicial::new : aba(0));
	}

	static Passo passo(LocalPlayer eu, Proximo.Caminho c, Proximo qual) {
		return switch (qual) {
			case INICIAL -> passo(qual, TelaInicial::new);
			case RINHA -> new Passo(qual, frase(qual), como(qual, Component.keybind("key.galetocraft.lancar")), null);
			case AJUDA -> {
				final Dupla.Convite convite = Objects.requireNonNull(convite(eu));
				yield new Passo(qual, convite.frase(), como(qual, Apelidos.nome(convite.quem())), null);
			}
			case BANDO -> bando(c.bando() < Proximo.BANDO_DO_MESTRE ? Proximo.BANDO_DO_MESTRE : Proximo.BANDO_CHEIO, !EquipeTreinador.de(eu).reservas().isEmpty());
			case VILA -> vila(eu);
			case POLEIRO -> poleiro(eu);
			case MESTRE, PLUMAS -> mestre(eu, qual);
			case NOITE -> passo(qual, plumas(-1));
			case DONO -> passo(qual, null);
			case GALETARIO -> galetario(eu, c.faltam());
			case ESCADA -> new Passo(qual, frase(qual, c.ultimo()), c.recorde() == 0 ? Textos.t("agora.escada.como.primeira") : como(qual, c.recorde()), null);
			case LENDA -> passo(qual, null);
			case FESTA -> festa(Meta.values().length - feitas(eu).size());
			case POVO -> povo(eu, povo(eu));
			case FOTO -> new Passo(qual, Textos.conta("agora.foto", fotos(eu)), como(qual), TelaAlbum::new);
			case NINHO -> passo(qual, null);
			case NINHADA -> ninhada(Ninhada.pronto(eu));
			case BASE -> new Passo(qual, frase(qual, Turma.nivel(eu) + 1), como(qual), null);
			case PEDIDO -> pedido(eu);
			case OBRA -> passo(qual, TelaPrancheta::livro);
			case REGIAO -> new Passo(qual, frase(qual), como(qual, Andancas.regioes(eu).size(), Regioes.todas().size()), TelaAtlas::new);
			case VIAGEM -> passo(qual, null);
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
			return new Passo(Proximo.BANDO, frase, Textos.t("agora.bando.como.plantel"), () -> TelaGaletario.noPasso(br.galetocraft.guia.Passo.GUARDAR));
		return new Passo(Proximo.BANDO, frase, pede == Proximo.BANDO_DO_MESTRE ? como(Proximo.BANDO, pede) : Textos.t("agora.bando.como.cheio"), aba(1));
	}

	/** Quem já montou um poleiro e não escolheu ninguém só precisa escolher. */
	private static Passo poleiro(LocalPlayer eu) {
		if (Mapa.lugares().stream().noneMatch(l -> l.tipo().equals("poleiro")))
			return passo(Proximo.POLEIRO, null);
		final BlockPos perto = maisPerto(eu, "poleiro");
		return new Passo(Proximo.POLEIRO, Textos.t("agora.poleiro.vazio"), Textos.t("agora.poleiro.vazio.como"), perto == null ? null : () -> new TelaMapa(perto));
	}

	/** Falta pluma: se há uma fogueira de Mestre no mapa dele, é para lá; se não, a terra onde um dos que faltam acampa. */
	private static Passo mestre(LocalPlayer eu, Proximo qual) {
		final Lugar fogueira = fogueira(eu);
		if (fogueira != null)
			return new Passo(qual, qual == Proximo.MESTRE ? frase(qual) : Textos.t("agora.mestre.perto"), rumo(eu, "agora.mestre.fogueira", fogueira.onde()),
					() -> new TelaMapa(fogueira.onde()));
		final String falta = quemEspera(eu);
		final Component frase = qual == Proximo.MESTRE ? frase(qual) : Textos.t(Plumas.de(eu).size() == Plumas.MESTRES.size() - 1 ? "agora.pluma.so" : "agora.pluma", Textos.t("agora.pluma." + falta));
		return new Passo(qual, frase, Textos.t("agora.mestre.como", Textos.t("galo_do_telhado.lugar." + falta)), plumas(Plumas.MESTRES.indexOf(falta)));
	}

	/** O Mestre de que o bilhete fala: o da terra mais perto ou, enquanto não se sabe, o primeiro que falta. */
	static String quemEspera(LocalPlayer eu) {
		final Resposta r = mestre(eu);
		return r != null && r.onde().isPresent() ? r.quem() : Plumas.MESTRES.stream().filter(s -> !Plumas.de(eu).contains(s)).findFirst().orElseThrow();
	}

	static @Nullable Lugar fogueira(LocalPlayer eu) {
		return lugar(eu, l -> fogueiraQueServe(l, Plumas.de(eu)));
	}

	/** A fogueira de um Mestre que ele já venceu fica acesa mais uns dias, mas dali não vem pluma, nem da dos Mestres de longe. A de quem ele ainda não viu, quem sabe. */
	static boolean fogueiraQueServe(Lugar l, Collection<String> plumas) {
		return l.tipo().equals("mestre") && Stream.concat(plumas.stream(), Plumas.DE_FORA.stream()).noneMatch(s -> l.nome().equals(Textos.t("mapa.lugar.mestre", Mestres.nome(s))));
	}

	/** Para que lado fica a vila mais perto, das que há por ali e das de que ela ouviu falar. */
	private static Passo vila(LocalPlayer eu) {
		final BlockPos praca = ondeHaVila(eu);
		return praca == null ? new Passo(Proximo.VILA, frase(Proximo.VILA), Textos.t("agora.vila.espera"), null)
				: new Passo(Proximo.VILA, frase(Proximo.VILA), rumo(eu, "agora.vila.como", praca), () -> new TelaMapa(praca));
	}

	static @Nullable BlockPos ondeHaVila(LocalPlayer eu) {
		final Resposta r = vilaPerto(eu);
		return r != null && r.onde().isPresent() ? r.onde().get() : maisPerto(eu, "vila");
	}

	private static Passo povo(LocalPlayer eu, @Nullable Resposta r) {
		if (r == null || r.onde().isEmpty())
			return new Passo(Proximo.POVO, Textos.t("agora.povo.espera"), Textos.t("agora.povo.espera.como"), null);
		return new Passo(Proximo.POVO, frase(Proximo.POVO, Textos.t("povo." + r.terra())), rumo(eu, "agora.povo.como", r.onde().get()), null);
	}

	/** Um ovo pronto vem antes de pôr outro. */
	private static Passo ninhada(@Nullable Ovo pronto) {
		if (pronto == null)
			return passo(Proximo.NINHADA, null);
		final GlobalPos onde = pronto.onde().orElseThrow();
		return new Passo(Proximo.NINHADA, Textos.t("agora.ninhada.pronto", DadosGaletocraft.get().especie(pronto.especie()).nome()), Textos.t("agora.ninhada.pronto.como"),
				onde.dimension() == Minecraft.getInstance().level.dimension() ? () -> new TelaMapa(onde.pos()) : null);
	}

	/** Um pedido que ela já pegou vem antes: é o papel que está no bolso. */
	private static Passo pedido(LocalPlayer eu) {
		final Lugar pegou = lugar(eu, l -> l.tipo().equals("pedido"));
		return pegou == null ? passo(Proximo.PEDIDO, null) : new Passo(Proximo.PEDIDO, Textos.t("agora.pedido.pegou"), pegou.nome(), null);
	}

	/** Quem falta no Galetário: um que ela já viu ou de que alguém lhe falou; dos outros, só quantos são. */
	private static Passo galetario(LocalPlayer eu, int faltam) {
		final Especie e = quemFalta(eu);
		if (e == null)
			return new Passo(Proximo.GALETARIO, Textos.conta("agora.galetario", faltam), como(Proximo.GALETARIO), aba(1));
		final Resposta terra = terraDe(eu, e.id());
		final Component como = porPerto(e.id()) != null ? Textos.t("agora.falta.perto") : terra != null && aqui(eu, terra) ? Textos.t("agora.falta.aqui")
				: Descobertas.de(eu).pistas().containsKey(e.id()) ? Pistas.texto(e) : Textos.t("agora.falta.lembra", Apelidos.nome(Escolhendo.de(eu)));
		return new Passo(Proximo.GALETARIO, Textos.t("agora.falta." + artigo(e), e.nome()), como, () -> new TelaEspecie(Minecraft.getInstance().screen, e));
	}

	/** A espécie que só tem fêmea é "a": a Esporocó, a Sirenocó. */
	static String artigo(Especie e) {
		return e.probabilidadeMacho() > 0 ? "o" : "a";
	}

	/** De três em três dias volta a mesma: a que está à vista agora, se há uma, ou uma das mais fáceis. null = ela ainda não sabe de nenhuma. */
	static @Nullable Especie quemFalta(LocalPlayer eu) {
		final Descobertas sabe = Descobertas.de(eu);
		final List<Especie> faltam = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (sabe.conhecimento(e.id()) != Conhecimento.CAPTURADA && sabe.ouviuFalar(e.id()) && !Regras.lendario(e.raridade()))
				faltam.add(e);
		if (faltam.isEmpty())
			return null;
		faltam.sort(Pistas.DO_MAIS_FACIL);
		return faltam.stream().filter(e -> porPerto(e.id()) != null).findFirst().orElseGet(() -> faltam.get(vezDoDia(eu, Math.min(FACEIS, faltam.size()))));
	}

	/** O número de hoje, de 0 até este: a mesma ideia o dia inteiro. */
	static int vezDoDia(LocalPlayer eu, int quantos) {
		return (int) Math.floorMod(eu.level().getDayTime() / 24000, (long) quantos);
	}

	/** O galeto do mato de que se está falando, pelo número da entidade: enquanto a página fica aberta, continua a ser o mesmo. */
	private static int deQuem = -1;

	static void olharDeNovo() {
		deQuem = -1;
	}

	/** O galeto do mato mais perto dela, dos que o mapa mostra. */
	static Radar.@Nullable Visto porPerto(@Nullable String especie) {
		final List<Radar.Visto> l = Mapa.radar().vistos().stream().filter(v -> v.solto() && (especie == null || v.especie.id().equals(especie))).toList();
		final Radar.Visto v = l.stream().filter(x -> x.quem.getId() == deQuem).findFirst().or(() -> l.stream().min(Comparator.comparingDouble(Radar.Visto::longe))).orElse(null);
		if (v != null)
			deQuem = v.quem.getId();
		return v;
	}

	/** O lugar deste tipo mais perto dele, dos que estão no mapa. */
	private static @Nullable BlockPos maisPerto(LocalPlayer eu, String tipo) {
		final Lugar l = lugar(eu, x -> x.tipo().equals(tipo));
		return l == null ? null : l.onde();
	}

	static @Nullable Lugar lugar(LocalPlayer eu, Predicate<Lugar> qual) {
		return Mapa.lugares().stream().filter(l -> l.mundo() == eu.level().dimension() && qual.test(l)).min(Comparator.comparingDouble(l -> l.onde().distSqr(eu.blockPosition())))
				.orElse(null);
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

	/** O bilhete, com o jeito de fazer; o toque abre a tela que ajuda, se há uma. Devolve onde ele termina. */
	static int bilhete(GuiGraphics g, Font font, Areas toque, Passo p, int x, int y, int w, int mx, int my) {
		final List<FormattedCharSequence> frase = font.split(p.frase, w - DENTRO * 2), como = font.split(p.como, w - DENTRO * 2);
		final int h = DENTRO * 2 + 10 * (1 + frase.size() + como.size()) + 1;
		final boolean acesa = p.abre != null && toque.por("agora", x, y, w, h, mx, my, () -> Minecraft.getInstance().setScreen(p.abre.get()));
		g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x38000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), x, y, w, h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("tachinha"), x + w / 2 - 4, y - 3, 8, 8);
		int ly = y + DENTRO;
		g.drawString(font, Textos.s("agora.titulo"), x + DENTRO, ly, LivroAntigo.TINTA_VERMELHA, false);
		if (p.abre != null)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("seta"), x + w - DENTRO - 7 + (acesa ? 1 : 0), ly, 7, 7, acesa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA);
		for (FormattedCharSequence l : frase)
			g.drawString(font, l, x + DENTRO, ly += 10, LivroAntigo.TINTA, false);
		ly += 2;
		for (FormattedCharSequence l : como)
			g.drawString(font, l, x + DENTRO, ly += 10, LivroAntigo.TINTA_SUAVE, false);
		return y + h;
	}
}
