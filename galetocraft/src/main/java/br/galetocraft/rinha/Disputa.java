package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** Uma Rinha entre dois Bandos que ninguém está vendo, resolvida por conta: o motor é o de sempre, sem mundo e sem tela. */
public final class Disputa {
	/** Rodada em que o juiz para a luta: ganha quem tem mais Vigor de pé. */
	private static final int LIMITE = 60;

	private Disputa() {}

	/** O primeiro Bando vence? Os dois jogam igual: sempre o golpe de mais dano. */
	public static boolean vence(List<Guardado> um, List<Guardado> outro, @Nullable Mote mote, RandomSource rnd) {
		final Rinha r = new Rinha(combatentes(um), combatentes(outro), rnd, 0, true, Textos.Lingua.PT, mote);
		r.escolhaAdv = x -> Comandante.melhor(x, x.adv, x.meu());
		while (r.venceu == null && r.turno() < LIMITE)
			if (r.trocaObrigatoria())
				r.acao(new RedeRinha.Acao("troca", reserva(r), 0, 0, 0));
			else
				r.acao(new RedeRinha.Acao("golpe", r.meu().golpes.indexOf(Comandante.melhor(r, r.meu(), r.adv)), 1, reserva(r), -1));
		return r.venceu != null ? r.venceu : vigor(r.meus) >= vigor(r.advs);
	}

	private static List<Combatente> combatentes(List<Guardado> bando) {
		return new ArrayList<>(bando.stream().map(g -> new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo().copia(), null)).toList());
	}

	/** Quem entra no lugar de quem caiu: o mais inteiro; −1 = ninguém. */
	private static int reserva(Rinha r) {
		int melhor = -1;
		for (int i = 0; i < r.meus.size(); i++)
			if (r.meus.get(i) != r.meu() && r.meus.get(i).vivo() && (melhor < 0 || r.meus.get(i).hp > r.meus.get(melhor).hp))
				melhor = i;
		return melhor;
	}

	private static double vigor(List<Combatente> lado) {
		return lado.stream().mapToDouble(c -> Math.max(0, c.hp) / (double) c.hpMax).sum();
	}
}
