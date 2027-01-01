package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.registro.ModEntidades;

/** Os pequenos debaixo do braço, por fora (de frente e do lado) e pelos olhos do jogador. */
public final class ColoFotosCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		final List<String> pequenos = ModEntidades.GALOS.stream().map(ModEntidades::id).filter(e -> ColoFichas.braco(e) != null).toList();
		palco.conferir(pequenos.size() >= 15, pequenos.size() + " galetos pequenos vão no braço");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		for (String e : pequenos) {
			palco.fazerNoServidor(p -> p.setAttached(Colo.TIPO, new Colo(UUID.randomUUID(), e)));
			Olhar.deFora(palco, 150, 8, 2.2);
			palco.esperar(12);
			palco.foto(e + "_frente");
			Olhar.deFora(palco, 80, 8, 2.2);
			palco.foto(e + "_lado");
			Olhar.deDentro(palco);
			palco.foto(e + "_olhos");
		}
		palco.fazerNoServidor(p -> p.removeAttached(Colo.TIPO));
	}
}
