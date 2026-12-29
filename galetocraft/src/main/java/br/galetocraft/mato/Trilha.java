package br.galetocraft.mato;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.rinha.EventosRinha;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Trilha do mato: a aba da tela Progressos que leva de casa até o Fim, um passo de cada vez (comer, plantar, achar ninho, enfrentar
 * bravo, descer, atravessar portais, juntar os despojos de cada um). As metas saem de ferramentas/gerar_trilha.py; as que o
 * Minecraft não sabe marcar sozinho são marcadas aqui.
 */
public final class Trilha {
	/** Quantos lugares diferentes de ninho e quantas espécies diferentes valem o passo do meio. */
	static final int LUGARES = 5, ESPECIES = 10;

	private Trilha() {}

	static void registrar() {
		EventosRinha.TERMINOU.register(r -> {
			if (!r.venceu() || !r.noMato())
				return;
			final ServerPlayer p = r.jogador();
			if (r.indomado() != null && r.indomado().bravo())
				bravo(p);
			final var mundo = p.level().dimension();
			if (mundo == Level.NETHER)
				marcar(p, "nether", "feito");
			else if (mundo == Level.END)
				marcar(p, "fim", "feito");
			else if (mundo == Level.OVERWORLD && p.getY() < 0)
				marcar(p, "fundo", "feito");
		});
	}

	/** Esvaziou um ninho deste tipo de lugar. */
	static void ninho(ServerPlayer p, String lugar) {
		marcar(p, "ninho", "feito");
		if (marcar(p, "ninhos", lugar) >= LUGARES)
			marcar(p, "cinco_ninhos", "feito");
	}

	/** Deu conta de um bravo, na Rinha ou na mão. */
	static void bravo(ServerPlayer p) {
		marcar(p, "bravo", "feito");
	}

	/** Recebeu o material desta espécie. */
	static void despojo(ServerPlayer p, String especie, boolean raro) {
		if (raro)
			marcar(p, "raro", "feito");
		if (marcar(p, "despojos", especie) >= ESPECIES)
			marcar(p, "dez_despojos", "feito");
	}

	/** Achou uma maravilha do mapa que ainda não conhecia. */
	public static void maravilha(ServerPlayer p, String qual) {
		marcar(p, "maravilha", "feito");
		marcar(p, "maravilhas", qual);
	}

	/** Um ovo dele abriu; com {@code temAvos}, já é a terceira geração. */
	public static void nasceu(ServerPlayer p, boolean temAvos) {
		marcar(p, "nasceu", "feito");
		if (temAvos)
			marcar(p, "linhagem", "feito");
	}

	/** Marca um pedaço de uma meta e devolve quantos pedaços dela já foram. */
	private static int marcar(ServerPlayer p, String meta, String pedaco) {
		final AdvancementHolder m = p.level().getServer().getAdvancements().get(GaletocraftMod.id("trilha/" + meta));
		if (m == null) // um pacote de dados tirou a meta
			return 0;
		p.getAdvancements().award(m, pedaco);
		final AdvancementProgress andamento = p.getAdvancements().getOrStartProgress(m);
		int feitos = 0;
		for (String ignorado : andamento.getCompletedCriteria())
			feitos++;
		return feitos;
	}
}
