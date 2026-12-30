package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.sounds.SoundSource;

/**
 * Os golpes da Rinha usados fora dela, por dois galetos do mato que brigam entre si: o mesmo gesto do corpo e o mesmo efeito no mundo, sem
 * Vigor, sem fôlego e sem tela.
 */
public final class GolpeSolto {
	/** Os de cena comprida ficam para a Rinha: no mato, ninguém espera tanto tempo pela pancada. */
	private static final int DEMORA = 46;

	/** @param bate em quantos ticks ele acerta; {@code avanca} vai até o outro e volta */
	public record Pronto(Golpe golpe, String clipe, int bate, boolean avanca) {}

	private GolpeSolto() {}

	/** Os golpes que este galeto sabe e que machucam. */
	public static List<Pronto> de(GaloEntity g) {
		if (g.dadosEspecie() == null)
			return List.of();
		return new Combatente(g.dadosEspecie(), g.individuo(), null).golpes.stream().filter(Rinha::ofensivo).map(golpe -> {
			final ClipesRinha.Clipe c = ClipesRinha.toca(g.especie(), golpe);
			return new Pronto(golpe, c.nome(), c.impacto(), c.avanca());
		}).filter(p -> p.bate() <= DEMORA).toList();
	}

	/** Quanto este golpe rende neste alvo, só pelos elementos (1 = normal). */
	public static double rende(Pronto p, GaloEntity alvo) {
		return alvo.dadosEspecie() == null ? 1 : Regras.multiplicadorElemental(DadosGaletocraft.get(), p.golpe().elemento(), alvo.dadosEspecie());
	}

	public static void comecar(GaloEntity de, GaloEntity em, Pronto p) {
		de.tocar(p.clipe());
		mostrar(p, de, em, RedeRinha.Momento.COMECOU, p.bate(), 1);
	}

	/** @param forca 0 = rendeu pouco, 1 = normal, 2 = em cheio */
	public static void acertar(GaloEntity de, GaloEntity em, Pronto p, int forca) {
		mostrar(p, de, em, RedeRinha.Momento.BATEU, 0, forca);
		em.tocar(forca == 2 ? GaloEntity.DOR_FORTE : GaloEntity.ACAO_DOR);
		em.level().playSound(null, em.blockPosition(), Vozes.som(em.especie(), Vozes.Som.DOR), SoundSource.NEUTRAL, 0.8f, Vozes.tom(em.especie(), Vozes.Som.DOR));
	}

	public static void errar(GaloEntity de, GaloEntity em, Pronto p) {
		mostrar(p, de, em, RedeRinha.Momento.PASSOU, 0, 1);
		em.tocar(GaloEntity.ESQUIVA);
	}

	private static void mostrar(Pronto p, GaloEntity de, GaloEntity em, RedeRinha.Momento momento, int ticks, int forca) {
		final RedeRinha.Efeito e = new RedeRinha.Efeito(p.golpe().id(), de.getId(), em.getId(), momento, ticks, forca);
		PlayerLookup.tracking(de).forEach(q -> ServerPlayNetworking.send(q, e));
	}
}
