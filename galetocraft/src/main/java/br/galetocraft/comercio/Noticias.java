package br.galetocraft.comercio;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.comercio.Caderno.Ouvida;
import br.galetocraft.galista.Pistas;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.MestresNoMapa;
import br.galetocraft.meta.Proximo;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * O que o barbeiro ouviu dizer: onde mora um galeto que falta, que Mestre está acampado por perto e onde fica outra vila. A
 * pista do galeto fica no Galetário; a fogueira do Mestre ganha nome no mapa, e a vila vira um lugar dele. O que o jogador
 * já sabe não é notícia.
 */
public final class Noticias {
	/** Onde procurar a vila. O teste troca por outra: o mundo dele é plano e vazio. */
	public interface Guia {
		@Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio);
	}

	public static Guia guia = Vilas::maisPerto;

	/** A que distância ele olha em volta, em oito rumos, atrás de outra vila. */
	private static final int[] LONGE = { 400, 900, 1600 };

	private Noticias() {}

	/** Conta uma notícia deste tipo e anota o que der para anotar; null se não há nada de novo. */
	static @Nullable Component contar(String tipo, ServerPlayer p, Caderno c, String quemConta) {
		return switch (tipo) {
			case "noticia.galeto" -> Pistas.contar(p, quemConta, true);
			case "noticia.mestre" -> mestre(p);
			case "noticia.vila" -> vila(p, c);
			default -> null;
		};
	}

	static void tick(MinecraftServer servidor) {
		for (ServerPlayer p : servidor.getPlayerList().getPlayers())
			if ((servidor.getTickCount() + p.getId()) % 200 == 0)
				primeira(p);
	}

	/** Quem já tem um trio e nunca viu uma vila fica sabendo da mais perto, uma vez: ela vai para o mapa e para os recados. */
	private static void primeira(ServerPlayer p) {
		final ServerLevel mundo = p.level();
		if (Vilas.achouAlguma(p) || EquipeTreinador.de(p).equipe().size() < Proximo.BANDO_DO_MESTRE || GerenciadorRinhas.emCena(p) || !Vilas.sabeEmVolta(mundo, p.blockPosition()))
			return;
		final Caderno c = Caderno.de(p, Dia.hoje(mundo));
		final Vila v = c.primeiraVila ? null : guia.maisPerto(mundo, p.blockPosition(), LONGE[LONGE.length - 1]);
		if (v == null)
			return;
		c.primeiraVila = true;
		c.vilas.add(new Ouvida(GlobalPos.of(mundo.dimension(), v.praca()), v.nome()));
		Recados.avisar(p, Recados.Assunto.VILA, onde("comercio.noticia.primeira_vila", v.nome(), p, v.praca()), ChatFormatting.GOLD, false, v.praca());
	}

	private static @Nullable Component mestre(ServerPlayer p) {
		final MestresNoMapa.Fogueira f = MestresNoMapa.contar(p, LONGE[LONGE.length - 1]);
		return f == null ? null : onde("comercio.noticia.mestre_acampado", Mestres.nome(f.slug()), p, f.onde().pos());
	}

	private static @Nullable Component vila(ServerPlayer p, Caderno c) {
		final ServerLevel mundo = p.level();
		final BlockPos daqui = p.blockPosition();
		final Vila aqui = guia.maisPerto(mundo, daqui, LONGE[0] / 2);
		final Set<GlobalPos> sabe = Lugares.de(p).stream().filter(l -> l.tipo().equals("vila")).map(l -> GlobalPos.of(l.mundo(), l.onde())).collect(Collectors.toSet());
		for (int longe : LONGE) {
			Vila perto = null;
			for (int i = 0; i < 8; i++) {
				final double rumo = i * Math.PI / 4;
				final Vila v = guia.maisPerto(mundo, daqui.offset(Mth.floor(Math.cos(rumo) * longe), 0, Mth.floor(Math.sin(rumo) * longe)), longe / 2);
				if (v != null && (aqui == null || !v.praca().equals(aqui.praca())) && !sabe.contains(GlobalPos.of(mundo.dimension(), v.praca()))
						&& (perto == null || v.praca().distSqr(daqui) < perto.praca().distSqr(daqui)))
					perto = v;
			}
			if (perto != null) {
				c.vilas.add(new Ouvida(GlobalPos.of(mundo.dimension(), perto.praca()), perto.nome()));
				return onde("comercio.noticia.outra_vila", perto.nome(), p, perto.praca());
			}
		}
		return null;
	}

	/** "Fulano acampou a nordeste daqui, a uns 120 blocos." */
	private static Component onde(String chave, Component quem, ServerPlayer p, BlockPos la) {
		return Textos.t(chave, quem, Rumo.nome(p.position(), la), Rumo.longe(p.position(), la));
	}

	/**
	 * Para o mapa: as vilas de que ele só ouviu falar. Uma sai da lista quando ele a acha de verdade, e aí o mapa a mostra por conta das
	 * {@link Vilas}, ou quando chega ao lugar da praça. A altura não conta: ela pode ficar no alto do morro.
	 */
	static void lugares(ServerPlayer p, Consumer<Lugar> saida) {
		final Caderno c = Caderno.de(p, Dia.hoje(p.level()));
		final List<Vila> achou = c.vilas.isEmpty() ? List.of() : Vilas.conhecidas(p, p.level());
		c.vilas.removeIf(o -> o.onde().dimension() == p.level().dimension() && (o.onde().pos().atY(p.getBlockY()).closerThan(p.blockPosition(), DadosMapa.get().chegou())
				|| achou.stream().anyMatch(v -> v.praca().atY(0).equals(o.onde().pos().atY(0)))));
		c.vilas.forEach(o -> saida.accept(new Lugar("vila", o.onde().dimension(), o.onde().pos(), o.nome())));
	}
}
