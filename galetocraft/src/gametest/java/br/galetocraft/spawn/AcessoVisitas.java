package br.galetocraft.spawn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.spawn.Lugares.Terreno;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** Abre às cenas de teste (que ficam em outro pacote) o que as visitas guardam para si. */
public final class AcessoVisitas {
	private AcessoVisitas() {}

	/** Uma olhada num jogador, como a de cada segundo. */
	public static void olhar(ServerPlayer p, int agora) {
		Visitas.olhar(p, agora);
	}

	public static boolean noSubsolo(ServerPlayer p) {
		return Lugares.noSubsolo(p);
	}

	public static boolean visto(ServerLevel mundo, BlockPos pos) {
		return Lugares.visto(mundo, pos);
	}

	/** Se há outro da mesma espécie perto demais deste: a visita só chega onde não há. */
	public static boolean pertoDeOutroIgual(ServerLevel mundo, GaloEntity g) {
		final int longe = HabitatGaletos.habitats().get(g.especie()).distanciaMinima();
		return longe > 0 && !mundo.getEntitiesOfClass(GaloEntity.class, new AABB(g.blockPosition()).inflate(longe - 1, 32, longe - 1),
				o -> o != g && o.getType() == g.getType() && o.selvagem()).isEmpty();
	}

	/** Sorteia muitas vezes quem chegaria neste ponto. "de passagem" junta quem não mora ali; "ninguém" é ninguém. */
	public static Map<String, Integer> quemViria(ServerLevel mundo, BlockPos pos, boolean subsolo, int vezes) {
		final Map<String, Integer> m = new TreeMap<>();
		for (int i = 0; i < vezes; i++) {
			final Visitas.Escolhido e = Visitas.escolher(mundo, pos, subsolo, true, mundo.getRandom().nextDouble(), 1, mundo.getRandom());
			m.merge(e == null ? "ninguém" : e.dePassagem() ? "de passagem" : e.quem().habitat().id(), 1, Integer::sum);
		}
		return m;
	}

	/** Que parte do sorteio de uma chegada neste ponto é desta espécie (0 a 1), com os Encantados valendo tantas vezes. */
	public static double fatia(ServerLevel mundo, BlockPos pos, String especie, int encantados) {
		final int vezes = 3000;
		int deu = 0;
		for (int i = 0; i < vezes; i++) {
			final Visitas.Escolhido e = Visitas.escolher(mundo, pos, false, false, (i + 0.5) / vezes, encantados, mundo.getRandom());
			if (e != null && e.quem().habitat().id().equals(especie))
				deu++;
		}
		return (double) deu / vezes;
	}

	/** As espécies que apareceriam de passagem neste ponto agora. */
	public static Map<String, Integer> quemPassaria(ServerLevel mundo, BlockPos pos, int vezes) {
		final Map<String, Integer> m = new TreeMap<>();
		for (int i = 0; i < vezes; i++) {
			final Visitas.Escolhido e = Visitas.escolher(mundo, pos, false, true, mundo.getRandom().nextDouble(), 1, mundo.getRandom());
			if (e != null && e.dePassagem())
				m.merge(e.quem().habitat().id(), 1, Integer::sum);
		}
		return m;
	}

	/** Lugares sorteados em volta do jogador, do jeito que as visitas e os encontros fazem. */
	public static List<BlockPos> lugares(ServerPlayer p, GaloEntity quem, Terreno terreno, double de, double ate, int vezes) {
		final List<BlockPos> l = new ArrayList<>();
		for (int i = 0; i < vezes; i++) {
			final BlockPos pos = Lugares.achar(p, new Lugares.Pedido(quem.getType(), de, ate, terreno, false, 0));
			if (pos != null)
				l.add(pos);
		}
		return l;
	}

	/** O último encontro deste jogador ainda segura os próximos? */
	public static boolean temEncontro(ServerPlayer p) {
		return Encontros.temEncontro(p);
	}

	/** Como se a Lenda que está no mundo já tivesse esperado os cinco minutos dela. */
	public static void lendaEsperou(ServerPlayer p) {
		Encontros.testeEsperou();
	}

	/** Chama um encontro raro para perto, como o comando /galetos encontro. Null se não achou lugar. */
	public static GaloEntity encontro(ServerPlayer p, String especie) {
		return Encontros.gerar(p, regra(especie));
	}

	/** O sorteio deste encontro raro acaba de sair: ele chega, se tem lugar e vaga. */
	public static GaloEntity sorteado(ServerPlayer p, String especie) {
		return Encontros.chegar(p, regra(especie));
	}

	/** Tantas tempestades passam, uma atrás da outra, sem ninguém no lugar dele: quantas chamaram este encontro. No fim, ninguém fica chamado. */
	public static int tempestades(ServerPlayer p, String especie, int quantas) {
		final ServerLevel mundo = p.level().getServer().overworld();
		int chamaram = 0;
		for (int i = 0; i < quantas; i++) {
			mundo.setRainLevel(1);
			mundo.setThunderLevel(1);
			Encontros.depoisDaTempestade(mundo.getServer());
			mundo.setThunderLevel(0);
			Encontros.depoisDaTempestade(mundo.getServer()); // ainda chove: nada feito
			if (Encontros.CHAMADOS.containsKey(regra(especie)))
				return -1;
			mundo.setRainLevel(0);
			Encontros.depoisDaTempestade(mundo.getServer());
			if (Encontros.CHAMADOS.remove(regra(especie)) != null)
				chamaram++;
		}
		return chamaram;
	}

	/** O sorteio do fim da tempestade acaba de chamar este encontro: ele tem cinco minutos para achar alguém. */
	public static void chamado(ServerPlayer p, String especie) {
		Encontros.CHAMADOS.put(regra(especie), p.level().getGameTime() + 6000);
	}

	public static boolean aindaChamado(String especie) {
		return Encontros.CHAMADOS.containsKey(regra(especie));
	}

	private static Encontros.Regra regra(String especie) {
		return Encontros.regras().stream().filter(r -> r.habitat().id().equals(especie)).findFirst().orElseThrow();
	}
}
