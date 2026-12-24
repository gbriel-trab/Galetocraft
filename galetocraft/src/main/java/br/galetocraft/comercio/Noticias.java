package br.galetocraft.comercio;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.comercio.Caderno.Ouvido;
import br.galetocraft.galista.Pistas;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import org.jspecify.annotations.Nullable;

/**
 * O que o barbeiro ouviu dizer: onde mora um galeto que falta, que Mestre está acampado por perto e onde fica outra vila. A
 * pista do galeto fica no Galetário; o Mestre e a vila viram um lugar no mapa. Ele não conta o que o jogador já tem no mapa.
 */
public final class Noticias {
	/** Onde procurar a vila. O teste troca por outra: o mundo dele é plano e vazio. */
	public interface Guia {
		@Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio);
	}

	public static Guia guia = Vilas::maisPerto;

	/** Quão perto o jogador tem de chegar para o lugar sair da lista do que ouviu: dali em diante ele o conhece. */
	private static final int CHEGOU = 48;
	/** A que distância ele olha em volta, em oito rumos, atrás de outra vila. */
	private static final int[] LONGE = { 400, 900, 1600 };

	private Noticias() {}

	/** Conta uma notícia deste tipo e anota o que der para anotar; null se não há nada de novo. */
	static @Nullable Component contar(String tipo, ServerPlayer p, Caderno c, String quemConta) {
		return switch (tipo) {
			case "noticia.galeto" -> Pistas.contar(p, quemConta, true);
			case "noticia.mestre" -> mestre(p, c);
			case "noticia.vila" -> vila(p, c);
			default -> null;
		};
	}

	private static @Nullable Component mestre(ServerPlayer p, Caderno c) {
		final List<Lugar> sabe = Lugares.de(p);
		final MestreEntity m = p.level().getEntities(EntityTypeTest.forClass(MestreEntity.class),
				x -> x.campo() != null && x.falta() > 0 && !x.convidado() && !x.indoEmbora() && !tem(sabe, "mestre", x.level().dimension(), x.campo().fogueira())).stream()
				.min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
		if (m == null)
			return null;
		final BlockPos fogueira = m.campo().fogueira();
		c.lugares.add(new Ouvido("mestre", GlobalPos.of(m.level().dimension(), fogueira), Mestres.nome(m.slug()), m.level().getGameTime() + m.falta()));
		return onde("comercio.noticia.mestre_acampado", Mestres.nome(m.slug()), p, fogueira);
	}

	private static @Nullable Component vila(ServerPlayer p, Caderno c) {
		final ServerLevel mundo = p.level();
		final BlockPos daqui = p.blockPosition();
		final Vila aqui = guia.maisPerto(mundo, daqui, LONGE[0] / 2);
		final List<Lugar> sabe = Lugares.de(p);
		for (int longe : LONGE) {
			Vila perto = null;
			for (int i = 0; i < 8; i++) {
				final double rumo = i * Math.PI / 4;
				final Vila v = guia.maisPerto(mundo, daqui.offset(Mth.floor(Math.cos(rumo) * longe), 0, Mth.floor(Math.sin(rumo) * longe)), longe / 2);
				if (v != null && (aqui == null || !v.praca().equals(aqui.praca())) && !tem(sabe, "vila", mundo.dimension(), v.praca())
						&& (perto == null || v.praca().distSqr(daqui) < perto.praca().distSqr(daqui)))
					perto = v;
			}
			if (perto != null) {
				c.lugares.add(new Ouvido("vila", GlobalPos.of(mundo.dimension(), perto.praca()), perto.nome(), 0));
				return onde("comercio.noticia.outra_vila", perto.nome(), p, perto.praca());
			}
		}
		return null;
	}

	private static boolean tem(List<Lugar> mapa, String tipo, ResourceKey<Level> mundo, BlockPos onde) {
		return mapa.stream().anyMatch(l -> l.tipo().equals(tipo) && l.mundo() == mundo && l.onde().equals(onde));
	}

	/** "Fulano acampou a nordeste daqui, a uns 120 blocos." O norte do Minecraft é o z que diminui. */
	private static Component onde(String chave, Component quem, ServerPlayer p, BlockPos la) {
		final double dx = la.getX() + 0.5 - p.getX(), dz = la.getZ() + 0.5 - p.getZ();
		final int rumo = Math.floorMod(Math.round((float) (Math.atan2(dx, -dz) / (Math.PI / 4))), 8);
		return Textos.t(chave, quem, Textos.t("comercio.rumo." + rumo), Math.max(10, Mth.roundToward((int) Math.sqrt(dx * dx + dz * dz), 10)));
	}

	/** Para o mapa: o que ele ouviu e ainda vale. */
	static void lugares(ServerPlayer p, Consumer<Lugar> saida) {
		final Caderno c = Caderno.de(p, Dia.hoje(p.level()));
		final long agora = p.level().getGameTime();
		c.lugares.removeIf(o -> o.ate() > 0 && agora >= o.ate()
				|| o.onde().dimension() == p.level().dimension() && o.onde().pos().atY(p.getBlockY()).closerThan(p.blockPosition(), CHEGOU));
		c.lugares.forEach(o -> saida.accept(new Lugar(o.tipo(), o.onde().dimension(), o.onde().pos(), o.nome())));
	}
}
