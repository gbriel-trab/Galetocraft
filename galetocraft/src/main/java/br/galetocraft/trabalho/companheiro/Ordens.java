package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Tudo o que a tecla sabe pedir, em ordem de preferência. */
public final class Ordens {
	private record Registrada(int prioridade, Ordem ordem) {}

	private static final List<Registrada> TODAS = new ArrayList<>();

	private Ordens() {}

	/** Uma ordem a mais. Quando duas servem para o mesmo alvo, ganha a de número menor (as de fábrica vão de 10 em 10, da árvore, 10, ao corredor, 110). */
	public static void registrar(int prioridade, Ordem ordem) {
		TODAS.add(new Registrada(prioridade, ordem));
		TODAS.sort(Comparator.comparingInt(Registrada::prioridade));
	}

	/**
	 * O que a tecla faz aqui.
	 *
	 * @param quem  quem vai: o que já está fora, se ele dá conta; senão, o melhor do Bando; null = ninguém do Bando dá conta
	 * @param nivel de que nível o serviço precisa
	 */
	public record Escolha(Ordem ordem, @Nullable Guardado quem, int nivel) {}

	/** O serviço deste alvo e quem vai fazê-lo, ou null se aqui não há serviço nenhum. */
	public static @Nullable Escolha escolher(Player pessoa, BlockPos alvo, Direction face, ItemStack naMao, @Nullable Guardado fora, List<Guardado> bando) {
		final List<Escolha> servem = new ArrayList<>();
		for (Registrada r : TODAS)
			if (r.ordem.serve(pessoa, alvo, face, naMao))
				servem.add(quemFaz(r.ordem, r.ordem.nivelPedido(pessoa, alvo, naMao), fora, bando));
		return melhor(servem, fora);
	}

	static Escolha quemFaz(Ordem o, int nivel, @Nullable Guardado fora, List<Guardado> bando) {
		return new Escolha(o, fora != null && Talentos.nivel(fora, o.talento()) >= nivel ? fora
				: Talentos.melhor(bando.stream().filter(g -> Talentos.nivel(g, o.talento()) >= nivel).toList(), o.talento()), nivel);
	}

	/** Primeiro o que ele, que já está ali, sabe fazer; depois o que outro do Bando sabe; por fim, o que ninguém sabe. */
	static @Nullable Escolha melhor(List<Escolha> servem, @Nullable Guardado fora) {
		return servem.stream().min(Comparator.comparingInt(e -> e.quem == null ? 2 : e.quem == fora ? 0 : 1)).orElse(null);
	}
}
