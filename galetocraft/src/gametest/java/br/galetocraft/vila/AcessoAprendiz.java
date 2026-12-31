package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mundo.Dia;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Abre às cenas o aprendiz de cada vila. Os largos são ditos pelo meio deles. */
public final class AcessoAprendiz {
	/** O que os dois já viveram. */
	public record Historia(int encontros, int vitorias, int roupa, int falta) {}

	private AcessoAprendiz() {}

	private static Vila vila(ServerPlayer p, BlockPos praca) {
		final BlockEntity b = p.level().getBlockEntity(praca.below());
		return ((LugarMemoria) b).vila();
	}

	/** O aprendiz que uma vila deste povo podia ter. */
	public static Pessoa pessoa(PovoDoMundo povo) {
		return Aprendizes.pessoa(povo, 3, new HashSet<>());
	}

	/** Ele, se está na rua. */
	public static @Nullable PovoEntity quem(ServerLevel mundo, BlockPos praca) {
		return Povo.acordados(mundo).stream().filter(e -> e.rotina instanceof Aprendiz a && a.vila().praca().equals(praca)).findFirst().orElse(null);
	}

	public static @Nullable GaloEntity galeto(PovoEntity e) {
		return e.rotina.compadre == null ? null : e.rotina.compadre.corpo();
	}

	public static boolean lutando(PovoEntity e) {
		return e.rotina instanceof Aprendiz a && a.lutando();
	}

	public static Historia historia(ServerPlayer p, BlockPos praca) {
		final Rivalidade r = Aprendizes.de(p, vila(p, praca));
		return new Historia(r.encontros(), r.vitorias(), r.roupa(), r.faltam(Dia.hoje(p.level())));
	}

	/** Como se já tivessem lutado estas vezes, a última há muito tempo. Com zero, não se conhecem. */
	public static void por(ServerPlayer p, BlockPos praca, int encontros, int vitorias) {
		final Vila v = vila(p, praca);
		final List<Rivalidade> l = new ArrayList<>(p.getAttachedOrElse(Aprendizes.HISTORIAS, List.of()));
		l.removeIf(r -> r.vila().equals(GlobalPos.of(p.level().dimension(), praca)));
		p.setAttached(Aprendizes.HISTORIAS, List.copyOf(l));
		if (encontros == 0)
			return;
		final Rivalidade r = Aprendizes.de(p, v);
		p.setAttached(Aprendizes.HISTORIAS, Aprendizes.com(l, new Rivalidade(r.vila(), encontros, vitorias, -10, 0, r.quem(), r.cara(), false)));
	}

	/** As espécies que o jogador mais usa passam a ser estas. */
	public static void usou(ServerPlayer p, String... especies) {
		p.setAttached(Aprendizes.USADOS, List.of(especies));
	}

	public static List<String> usados(ServerPlayer p) {
		return p.getAttachedOrElse(Aprendizes.USADOS, List.of());
	}

	/** Esquece quem ele já chamou: como se ele tivesse acabado de sair de casa. */
	public static void saiuDeCasa(PovoEntity e) {
		((Aprendiz) e.rotina).testeEsquecer();
	}

	/** A hora de ir para outro canto do largo não chega antes disto. */
	public static void demorar(PovoEntity e, int ticks) {
		e.rotina.esperar(ticks);
	}

	public static @Nullable String naEstrada(ServerPlayer p) {
		final var q = Aprendizes.naEstrada(p, p.getRandom());
		return q == null ? null : q.nome() + " " + q.cara();
	}

	public static List<Guardado> comOCompadre(PovoEntity e, int nivel) {
		return List.of(e.rotina.compadre.paraARinha(nivel));
	}
}
