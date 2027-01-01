package br.galetocraft.rinha;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Avisos do jogo para as outras partes do mod (metas, plumas, rival, apelidos...), sem que a Rinha precise conhecer
 * cada uma. Todos rodam no servidor.
 */
public final class EventosRinha {
	private EventosRinha() {}

	/** Como uma Rinha acabou. INTERROMPIDA: o jogador saiu, morreu ou algo sumiu do mundo; não conta como derrota. */
	public enum Fim { VITORIA, DERROTA, CAPTURA, FUGA, INTERROMPIDA }

	/** Coisas que o jogador fez ou viu na Rinha, para quem conta depois ({@link Feitos} anota). */
	public enum Fato {
		/** A Chuva caiu em algum momento, do céu ou de um golpe. */
		CHUVA,
		/** Um golpe dele foi super eficaz e tirou Vigor. */
		SUPER_EFICAZ,
		/** Os galetos dele usaram quatro golpes diferentes, sem contar a Concentração. */
		QUATRO_GOLPES,
		/** Usou um golpe de suporte; usou a Concentração. */
		SUPORTE, CONCENTRACAO,
		/** Usou o Embalo, com a Torcida cheia. */
		EMBALO,
		/** Deixou o adversário com um estado (Chamusca, Tontura...). */
		ESTADO,
		/** Levou mais de um galeto, e no fim só um estava de pé. */
		ULTIMO_DE_PE,
		/** O galeto em campo no fim tem Vigor de sobra ({@code cartela.json}). */
		FOLGADO,
		/** O maior nível do lado de lá é maior que o de todos os que lutaram por ele, contado antes da XP. */
		MAIS_FORTE
	}

	/**
	 * O Vigor com que cada galeto do jogador saiu de campo e o que eles comeram ({@link Desafio#continuando}).
	 *
	 * @param emCampo quem estava em campo no fim: numa vitória, quem deu o último golpe
	 */
	public record Sobra(Map<UUID, Integer> vigor, Set<ItemDeRinha> comidas, @Nullable UUID emCampo) {
		public static final Sobra NADA = new Sobra(Map.of(), Set.of());

		public Sobra(Map<UUID, Integer> vigor, Set<ItemDeRinha> comidas) {
			this(vigor, comidas, null);
		}
	}

	/**
	 * Uma Rinha que acabou.
	 *
	 * @param desafio     quem era o adversário, ou null contra um indomado
	 * @param lutaram     os galetos do jogador que entraram em campo (os de verdade, com o nível de depois)
	 * @param adversarios as espécies que o adversário levou
	 * @param nivelAdv    o maior nível do lado de lá
	 * @param indomado    o galeto do mato que lutou, se ele ainda está no mundo (null em desafio e depois de uma captura). Se
	 *                    ele perdeu, está desmaiado na {@link CenaFinal} e vai correr para o mato, a não ser que seja o rival
	 * @param rodadas     em que rodada ela acabou
	 * @param fatos       o que aconteceu nela
	 * @param sobra       como ficaram os galetos do jogador, para quem marca várias lutas seguidas
	 * @param cairam      o nível de cada um do lado de lá que caiu, na ordem em que entraram
	 */
	public record Resultado(ServerPlayer jogador, Desafio desafio, Fim fim, List<EquipeTreinador.Guardado> lutaram,
			List<Especie> adversarios, int nivelAdv, GaloEntity indomado, int rodadas, Set<Fato> fatos, Sobra sobra, List<Integer> cairam) {
		public Resultado(ServerPlayer jogador, Desafio desafio, Fim fim, List<EquipeTreinador.Guardado> lutaram, List<Especie> adversarios, int nivelAdv,
				GaloEntity indomado, int rodadas) {
			this(jogador, desafio, fim, lutaram, adversarios, nivelAdv, indomado, rodadas, Set.of());
		}

		public Resultado(ServerPlayer jogador, Desafio desafio, Fim fim, List<EquipeTreinador.Guardado> lutaram, List<Especie> adversarios, int nivelAdv,
				GaloEntity indomado, int rodadas, Set<Fato> fatos) {
			this(jogador, desafio, fim, lutaram, adversarios, nivelAdv, indomado, rodadas, fatos, Sobra.NADA);
		}

		public Resultado(ServerPlayer jogador, Desafio desafio, Fim fim, List<EquipeTreinador.Guardado> lutaram, List<Especie> adversarios, int nivelAdv,
				GaloEntity indomado, int rodadas, Set<Fato> fatos, Sobra sobra) {
			this(jogador, desafio, fim, lutaram, adversarios, nivelAdv, indomado, rodadas, fatos, sobra, List.of());
		}

		public boolean fez(Fato fato) {
			return fatos.contains(fato);
		}

		/** É das que dão XP? Treino, revanche e espantalho que já pagaram, escada e Noite dos Mestres não dão. */
		public boolean daXp() {
			return desafio == null || desafio.daXp;
		}

		public boolean venceu() {
			return fim == Fim.VITORIA;
		}

		/**
		 * As vitórias que dão prêmio, pelo nível de quem perdeu. Uma Rinha vale uma, e só se foi vencida. Em lutas seguidas ({@link Desafio#seguidas})
		 * vale uma cada adversário que caiu, tenha a pessoa chegado ao fim ou não.
		 */
		public List<Integer> premiadas() {
			if (!daXp())
				return List.of();
			if (desafio != null && desafio.seguidas != null)
				return cairam.subList(Math.min(cairam.size(), desafio.seguidas.pagaDesde()), cairam.size());
			return fim == Fim.VITORIA || fim == Fim.CAPTURA ? List.of(nivelAdv) : List.of();
		}

		/** Contra um indomado do mato? */
		public boolean noMato() {
			return desafio == null;
		}

		/** Desafio deste tipo? */
		public boolean de(Desafio.Tipo tipo) {
			return desafio != null && desafio.tipo == tipo;
		}
	}

	@FunctionalInterface
	public interface Terminou {
		void terminou(Resultado r);
	}

	/** Toda Rinha que acaba, com o jogador já solto e a equipe dele já gravada. */
	public static final Event<Terminou> TERMINOU = EventFactory.createArrayBacked(Terminou.class, ouvintes -> r -> {
		for (Terminou o : ouvintes)
			o.terminou(r);
	});

	@FunctionalInterface
	public interface Capturou {
		void capturou(ServerPlayer jogador, EquipeTreinador.Guardado novo, boolean especieNova, boolean naRinha);
	}

	/** Um galeto acabou de entrar na equipe pela Pena (no mundo ou no meio de uma Rinha). */
	public static final Event<Capturou> CAPTUROU = EventFactory.createArrayBacked(Capturou.class, ouvintes -> (jogador, novo, especieNova, naRinha) -> {
		for (Capturou o : ouvintes)
			o.capturou(jogador, novo, especieNova, naRinha);
	});

	@FunctionalInterface
	public interface VenceuMestre {
		void venceu(ServerPlayer jogador, String slug, boolean primeiraVez);
	}

	/** O jogador venceu um Mestre (treino, revanche ou Noite dos Mestres), já com a pluma pintada. */
	public static final Event<VenceuMestre> VENCEU_MESTRE = EventFactory.createArrayBacked(VenceuMestre.class, ouvintes -> (jogador, slug, primeira) -> {
		for (VenceuMestre o : ouvintes)
			o.venceu(jogador, slug, primeira);
	});
}
