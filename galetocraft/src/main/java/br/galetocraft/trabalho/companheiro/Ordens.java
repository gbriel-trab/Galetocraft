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

	/**
	 * O serviço deste alvo e quem vai fazê-lo, ou null se aqui não há serviço nenhum. {@code time} vem com o escolhido na frente: se ele
	 * sabe, é ele que vai.
	 */
	public static @Nullable Escolha escolher(Player pessoa, BlockPos alvo, Direction face, ItemStack naMao, @Nullable Guardado fora, List<Guardado> time) {
		final Guardado escolhido = time.isEmpty() ? null : time.getFirst();
		final List<Escolha> servem = new ArrayList<>();
		for (Registrada r : TODAS)
			if (r.ordem.serve(pessoa, alvo, face, naMao))
				servem.add(quemFaz(r.ordem, r.ordem.nivelPedido(pessoa, alvo, naMao), escolhido, fora, time));
		return melhor(servem, escolhido, fora);
	}

	static Escolha quemFaz(Ordem o, int nivel, @Nullable Guardado fora, List<Guardado> bando) {
		return quemFaz(o, nivel, null, fora, bando);
	}

	/** O escolhido, se dá conta; senão quem já está fora; e, se nem ele dá, o melhor do Bando. */
	static Escolha quemFaz(Ordem o, int nivel, @Nullable Guardado escolhido, @Nullable Guardado fora, List<Guardado> bando) {
		return new Escolha(o, escolhido != null && Talentos.nivel(escolhido, o.talento()) >= nivel ? escolhido : fora != null && Talentos.nivel(fora, o.talento()) >= nivel ? fora
				: Talentos.melhor(bando.stream().filter(g -> Talentos.nivel(g, o.talento()) >= nivel).toList(), o.talento()), nivel);
	}

	/** Primeiro o que o escolhido sabe fazer; depois o que sabe quem já está ali; o que outro do Bando sabe; por fim, o que ninguém sabe. */
	static @Nullable Escolha melhor(List<Escolha> servem, @Nullable Guardado escolhido, @Nullable Guardado fora) {
		return servem.stream().min(Comparator.comparingInt(e -> e.quem == null ? 3 : e.quem == escolhido ? 0 : e.quem == fora ? 1 : 2)).orElse(null);
	}
}
