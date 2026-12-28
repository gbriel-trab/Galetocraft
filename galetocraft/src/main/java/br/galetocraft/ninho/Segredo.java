package br.galetocraft.ninho;

import java.util.List;
import java.util.stream.IntStream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.mundo.PenaDourada;
import net.minecraft.util.RandomSource;

/**
 * O que já está decidido dentro do ovo desde que ele foi posto. Não se guarda nem se manda a ninguém: sai sempre igual da identidade
 * do ovo e da semente do mundo, que só o servidor tem. Olhar o ovo contra a luz, portanto, não muda nada.
 *
 * @param gemas quem está lá dentro: um, ou dois de vez em quando
 */
record Segredo(List<Gema> gemas) {
	record Gema(Sexo sexo, boolean penaDourada) {}

	static Segredo de(Ovo ovo, long semente) {
		final RandomSource sorte = RandomSource.create(ovo.id().getMostSignificantBits() ^ Long.rotateLeft(ovo.id().getLeastSignificantBits(), 32) ^ semente);
		final Especie esp = DadosGaletocraft.get().especie(ovo.especie());
		final boolean noSangue = ovo.mae().map(Segredo::dourada).orElse(false) || ovo.pai().map(Segredo::dourada).orElse(false);
		final int quantas = sorte.nextInt(100) < NinhoRegras.N.gemas() ? 2 : 1;
		return new Segredo(IntStream.range(0, quantas)
				.mapToObj(i -> new Gema(Individuo.sortearSexo(esp, sorte), noSangue ? sorte.nextInt(100) < NinhoRegras.N.penaDourada() : sorte.nextInt(PenaDourada.N.umEm()) == 0))
				.toList());
	}

	private static boolean dourada(Guardado g) {
		return g.individuo().penaDourada();
	}

	boolean gemeos() {
		return gemas.size() > 1;
	}
}
