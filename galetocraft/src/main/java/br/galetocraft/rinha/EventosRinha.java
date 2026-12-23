package br.galetocraft.rinha;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/**
 * Avisos do jogo para as outras partes do mod (metas, plumas, rival, apelidos...), sem que a Rinha precise conhecer
 * cada uma. Todos rodam no servidor.
 */
public final class EventosRinha {
	private EventosRinha() {}

	/** Como uma Rinha acabou. INTERROMPIDA: o jogador saiu, morreu ou algo sumiu do mundo; não conta como derrota. */
	public enum Fim { VITORIA, DERROTA, CAPTURA, FUGA, INTERROMPIDA }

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
	 */
	public record Resultado(ServerPlayer jogador, Desafio desafio, Fim fim, List<EquipeTreinador.Guardado> lutaram,
			List<Especie> adversarios, int nivelAdv, GaloEntity indomado, int rodadas) {
		public boolean venceu() {
			return fim == Fim.VITORIA;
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

	/** O jogador venceu um Mestre (treino, revanche ou Noite dos sete), já com a pluma pintada. */
	public static final Event<VenceuMestre> VENCEU_MESTRE = EventFactory.createArrayBacked(VenceuMestre.class, ouvintes -> (jogador, slug, primeira) -> {
		for (VenceuMestre o : ouvintes)
			o.venceu(jogador, slug, primeira);
	});
}
