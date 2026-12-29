package br.galetocraft.meta;

import java.util.Locale;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Caderneta do galista (ideia 24): 20 metas curtas na tela Progressos do Minecraft, cada uma com um verso que ensina uma
 * coisa do jogo. A tela, o aviso e a gravação são do próprio Minecraft (data/galetocraft/advancement/caderneta); aqui só se
 * marca que a coisa aconteceu. Nenhuma dá força.
 */
public final class Caderneta {
	public enum Meta {
		/** Escolheu o primeiro galeto. */
		INICIAL,
		/** Capturou um galeto com a Pena. */
		PENA,
		/** Venceu uma Rinha. */
		RINHA,
		/** Usou quatro golpes diferentes na mesma Rinha ("Golpe novo, o povo grita"). */
		INEDITO,
		/** Encheu a Torcida e usou o Embalo. */
		EMBALO,
		/** Acertou um golpe com vantagem de elemento. */
		VANTAGEM,
		/** Encheu as cinco vagas do Bando. */
		BANDO,
		/** Capturou um galeto de noite. */
		NOTURNO,
		/** Levou um galeto no colo ou montou num dos grandes. */
		COLO,
		/** Tem galetos morando num poleiro. */
		POLEIRO,
		/** Um galeto ganhou nome de guerra. */
		APELIDO,
		/** Venceu a revanche contra o rival. */
		REVANCHE,
		/** Dois galetos viraram compadres. */
		COMPADRES,
		/** Soltou um galeto no lugar da espécie dele. */
		MATO,
		/** Venceu um galista de passagem. */
		GALISTA,
		/** Venceu um Mestre: a primeira pluma. */
		PLUMA,
		/** Venceu um Mestre na cadeira da calçada. */
		CADEIRA,
		/** Subiu cinco degraus na escada do galinheiro. */
		ESCADA,
		/** As sete plumas. */
		SETE_PLUMAS,
		/** Venceu a Noite dos sete Mestres. */
		NOITE;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private Caderneta() {}

	public static void registrar() {}

	/** Ele já cumpriu esta? */
	public static boolean cumprida(ServerPlayer jogador, Meta meta) {
		final AdvancementHolder m = jogador.level().getServer().getAdvancements().get(GaletocraftMod.id("caderneta/" + meta.id()));
		return m != null && jogador.getAdvancements().getOrStartProgress(m).isDone();
	}

	/** Marca a meta como cumprida (na segunda vez não faz nada). */
	public static void marcar(ServerPlayer jogador, Meta meta) {
		if (meta == Meta.COLO) // a cartela tem esta também, quantas vezes vier
			Cartelas.cumpriu(jogador, Set.of(MetaDaCartela.COLO));
		final AdvancementHolder m = jogador.level().getServer().getAdvancements().get(GaletocraftMod.id("caderneta/" + meta.id()));
		if (m == null)
			return;
		for (String criterio : jogador.getAdvancements().getOrStartProgress(m).getRemainingCriteria())
			jogador.getAdvancements().award(m, criterio);
	}
}
