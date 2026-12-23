package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.client.Options;

/** Os doze grandes com o jogador nas costas: parados e andando, de lado, de frente, e pelos olhos do jogador. */
public final class MontariaFotosCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		final List<String> grandes = ModEntidades.GALOS.stream().map(ModEntidades::id).filter(e -> ColoFichas.sela(e) != null).toList();
		palco.conferirIgual(12, grandes.size(), "doze viram montaria");
		for (String e : grandes) {
			palco.comando("tp @p 0.5 -60 0.5 0 5");
			palco.bando(e + ":20");
			palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
			palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.isPassenger())), e + ": subiu");
			Olhar.deFora(palco, 90, 6, 4.5);
			palco.esperar(10);
			palco.foto(e + "_lado");
			Olhar.deFora(palco, 150, 6, 4.5);
			palco.foto(e + "_frente");
			Olhar.deDentro(palco);
			palco.esperar(10);
			palco.foto(e + "_olhos");
			Olhar.deFora(palco, 90, 6, 4.5);
			palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
			palco.esperar(25);
			palco.foto(e + "_anda1");
			palco.esperar(3);
			palco.foto(e + "_anda2");
			palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
			palco.fazerNoServidor(ColoEMontaria::recolher);
			Olhar.deDentro(palco);
		}
	}
}
