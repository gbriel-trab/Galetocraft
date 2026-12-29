package br.galetocraft.teste.cena;

import java.util.List;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.client.Options;

/**
 * Todos os que se montam, com alguém em cima: parado e correndo, do lado e de trás. Quem monta tem de aparecer inteiro da cintura
 * para cima, sem sumir dentro da cauda. GALETO_SELAS=cocorak,pirococo… fotografa só estes.
 */
public final class SelasCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_SELAS", "").split(","));

	@Override
	public void rodar(Palco palco) {
		final List<String> grandes = ModEntidades.GALOS.stream().map(ModEntidades::id).filter(e -> ColoFichas.sela(e) != null).filter(e -> SO.contains("") || SO.contains(e)).toList();
		for (String e : grandes) {
			palco.comando("tp @p 0.5 -60 0.5 0 5");
			palco.bando(e + ":20");
			palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
			palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.isPassenger())), e + ": montou");
			Olhar.deFora(palco, 90, 6, 6);
			palco.esperar(12);
			palco.foto(e + "_1");
			palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
			palco.esperar(30);
			palco.foto(e + "_2");
			Olhar.deFora(palco, 35, 14, 6);
			palco.foto(e + "_3");
			palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
			palco.fazerNoServidor(ColoEMontaria::recolher);
			Olhar.deDentro(palco);
			palco.limpar();
		}
		palco.conferir(!grandes.isEmpty(), grandes.size() + " grandes montados");
	}
}
