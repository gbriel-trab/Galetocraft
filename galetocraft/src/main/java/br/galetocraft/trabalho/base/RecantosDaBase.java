package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.regiao.MarcoMemoria;
import br.galetocraft.regiao.Recanto;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Talento;

/**
 * Os recantos de uma base: os marcos do dono ao alcance do poleiro. Cada nível da base deixa valer mais um, e dois da mesma região não
 * somam. Uma estrela e quem é daquela região trabalha em casa; três, e a base inteira ganha o dom dela. Só há coisa boa para ganhar:
 * quem não monta recanto nenhum trabalha como sempre trabalhou.
 */
public final class RecantosDaBase {
	/** Um recanto que vale agora. */
	public record Vale(BlockPos onde, Regiao regiao, int estrelas) {
		public boolean completo() {
			return estrelas == Recanto.ESTRELAS;
		}
	}

	private List<Vale> valem = List.of();

	/** Os que valem, do mais estrelado para o menos. */
	public List<Vale> valem() {
		return valem;
	}

	/** Procura os marcos da base e diz a cada um em que pé ele está. O que dois poleiros do dono alcançam é do mais perto. */
	void achar(ServerLevel mundo, PoleiroMemoria casa, int altura, long agora) {
		final BlockPos aqui = casa.getBlockPos();
		final UUID dono = casa.dono();
		final List<PoleiroMemoria> outros = Moradores.poleiros(mundo).filter(o -> o != casa && dono.equals(o.dono())).toList();
		final List<MarcoMemoria> marcos = Baus.achar(mundo, aqui, casa.base().raio(), altura, b -> b instanceof MarcoMemoria m && dono.equals(m.dono())).stream()
				.map(p -> mundo.getBlockEntity(p) instanceof MarcoMemoria m ? m : null).filter(Objects::nonNull)
				.filter(m -> outros.stream().noneMatch(o -> o.turma().alcanca(m.getBlockPos()) && Turma.maisPerto(o.getBlockPos(), aqui, m.getBlockPos())))
				.sorted(Comparator.comparingInt((MarcoMemoria m) -> -m.estrelas()).thenComparingDouble(m -> m.getBlockPos().distSqr(aqui))).toList();
		final List<Vale> l = new ArrayList<>();
		int quantos = 0;
		for (MarcoMemoria m : marcos) {
			final Regiao r = m.regiao();
			final MarcoMemoria.Lugar lugar = r != null && l.stream().anyMatch(v -> v.regiao() == r) ? MarcoMemoria.Lugar.REPETIDO
					: quantos >= casa.base().nivel() ? MarcoMemoria.Lugar.SOBRANDO : MarcoMemoria.Lugar.VALE;
			m.daBase(lugar, agora);
			if (lugar != MarcoMemoria.Lugar.VALE)
				continue;
			quantos++;
			if (r != null)
				l.add(new Vale(m.getBlockPos(), r, m.estrelas()));
		}
		valem = List.copyOf(l);
	}

	// ---------------------------------------------------------------- uma estrela: a casa de alguém

	/** O recanto que é a casa desta espécie (null = nenhum). De dois, o mais estrelado. */
	public @Nullable Vale de(String especie) {
		return valem.stream().filter(v -> v.estrelas() > 0 && HabitatGaletos.daRegiao(v.regiao()).contains(especie)).findFirst().orElse(null);
	}

	// ---------------------------------------------------------------- três estrelas: o dom da região

	/** A base tem este dom? */
	public boolean dom(String qual) {
		return valem.stream().anyMatch(v -> v.completo() && v.regiao().dom().equals(qual));
	}

	/** Os dons que a base tem agora. */
	public Set<String> dons() {
		return valem.stream().filter(Vale::completo).map(v -> v.regiao().dom()).collect(Collectors.toSet());
	}

	/** Quantos recantos estão completos. */
	int completos() {
		return (int) valem.stream().filter(Vale::completo).count();
	}

	/** Quanto os recantos somam ao ritmo desta espécie neste trabalho, em porcento. */
	int pressa(String especie, Talento trabalho) {
		final BaseRegras.Pressa p = BaseRegras.N.pressa();
		return (de(especie) != null ? p.emCasa() : 0) + (dom(trabalho.id()) ? p.dom() : 0) + (dom("tudo") ? p.domDeTudo() : 0);
	}
}
