package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.texto.Textos;

/** Galeria: a tábua do nome de guerra com cada espécie e cada façanha, para conferir o retrato e se todo texto cabe inteiro. */
public final class NomeRetratosCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		int k = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			final List<UUID> ids = palco.bando(e.id() + ":" + (5 + k * 4));
			final Facanha f = Facanha.values()[k++ % Facanha.values().length];
			palco.esperar(3);
			final List<String> cortados = palco.noCliente(mc -> {
				final EquipeTreinador.Guardado g = mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(ids.get(0));
				final TelaNome tela = new TelaNome(g, f, true);
				mc.setScreen(tela);
				final List<String> l = new ArrayList<>();
				for (Facanha x : Facanha.values()) {
					if (!tela.cabe(x.historia()))
						l.add(x.historia().getString());
					final var dica = Textos.t("nome.aceitar.dica", Apelidos.nome(g.especie(), g.individuo(), x.apelido()));
					if (!tela.cabe(dica))
						l.add(dica.getString());
				}
				// o nome mais largo que dá para escrever
				final var largo = Textos.t("nome.vai_ficar", Apelidos.nome(g.especie(), g.individuo(), "MMMM MMMM MMMM MMMMM"));
				if (!tela.cabe(largo))
					l.add(largo.getString());
				return l;
			});
			palco.conferir(cortados.isEmpty(), e.id() + ": todo texto cabe em duas linhas " + cortados);
			palco.esperar(12);
			palco.foto(e.id());
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		palco.conferirIgual(DadosGaletocraft.get().totalEspecies(), k, "todas as espécies");
	}
}
