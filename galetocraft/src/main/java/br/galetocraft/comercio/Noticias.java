package br.galetocraft.comercio;

import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.comercio.Caderno.Ouvida;
import br.galetocraft.galista.Pistas;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.MestresNoMapa;
import br.galetocraft.meta.Proximo;
import br.galetocraft.mundo.Dia;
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

	/** Quão perto o jogador tem de chegar para a vila sair da lista do que ouviu: dali em diante ele a conhece. */
	private static final int CHEGOU = 48;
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
		final Vila v = c.vilas.isEmpty() ? guia.maisPerto(mundo, p.blockPosition(), LONGE[LONGE.length - 1]) : null;
		if (v == null)
			return;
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

	/** "Fulano acampou a nordeste daqui, a uns 120 blocos." O norte do Minecraft é o z que diminui. */
	private static Component onde(String chave, Component quem, ServerPlayer p, BlockPos la) {
		final double dx = la.getX() + 0.5 - p.getX(), dz = la.getZ() + 0.5 - p.getZ();
		final int rumo = Math.floorMod(Math.round((float) (Math.atan2(dx, -dz) / (Math.PI / 4))), 8);
		return Textos.t(chave, quem, Textos.t("comercio.rumo." + rumo), Math.max(10, Mth.roundToward((int) Math.sqrt(dx * dx + dz * dz), 10)));
	}

	/** Para o mapa: as vilas de que ele só ouviu falar. A altura não conta: a praça pode ficar no alto do morro. */
	static void lugares(ServerPlayer p, Consumer<Lugar> saida) {
		final Caderno c = Caderno.de(p, Dia.hoje(p.level()));
		c.vilas.removeIf(o -> o.onde().dimension() == p.level().dimension() && o.onde().pos().atY(p.getBlockY()).closerThan(p.blockPosition(), CHEGOU));
		c.vilas.forEach(o -> saida.accept(new Lugar("vila", o.onde().dimension(), o.onde().pos(), o.nome())));
	}
}
