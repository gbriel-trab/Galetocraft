package br.galetocraft.itens;

import java.util.Arrays;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.ItemStack;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.galo.Individuo;
import br.galetocraft.dados.Regras;

/** O que se dá a um galeto fora da Rinha e age na hora: ele come, ou toma banho, e pronto. O que cada um faz está em {@link Itens#dar}. */
public enum Trato {
	/** Mais Têmpera num atributo. */
	RACAO_DE_TREINO,
	/** Tira a Têmpera de um atributo e devolve em Ração. */
	BANHO_DE_FOLHAS,
	/** Um nível, em qualquer nível. */
	MILHO_DOURADO,
	/** XP, em três tamanhos. */
	ESPIGA_PEQUENA, ESPIGA_MEDIA, ESPIGA_GRANDE,
	/** Só enfeite: ele passa a deixar cubinhos da cor do elemento por onde anda. */
	PURPURINA;

	/** O nome do item. */
	public final String id = name().toLowerCase(Locale.ROOT);

	/** Pergunta também o atributo? */
	public boolean escolheAtributo() {
		return this == RACAO_DE_TREINO || this == BANHO_DE_FOLHAS;
	}

	/** É de crescer: Milho Dourado ou Espiga? */
	public boolean cresce() {
		return this == MILHO_DOURADO || xp() > 0;
	}

	/** A XP de uma Espiga; 0 nos outros. */
	public int xp() {
		return switch (this) {
			case ESPIGA_PEQUENA -> Numeros.ESPIGA_PEQUENA;
			case ESPIGA_MEDIA -> Numeros.ESPIGA_MEDIA;
			case ESPIGA_GRANDE -> Numeros.ESPIGA_GRANDE;
			default -> 0;
		};
	}

	/** Neste galeto ele faz alguma coisa? */
	public boolean serve(Guardado g) {
		return escolheAtributo() ? Arrays.stream(Atributo.values()).anyMatch(a -> serve(g, a))
				: this == PURPURINA ? !g.individuo().purpurina() : g.individuo().nivel() < Regras.NIVEL_MAXIMO;
	}

	/** E neste atributo dele? */
	public boolean serve(Guardado g, Atributo a) {
		return this == BANHO_DE_FOLHAS ? g.individuo().tempera(a) > 0 : g.individuo().tempera(a) < Individuo.TEMPERA_MAXIMA;
	}

	/** Quanta Têmpera o atributo passa a ter. */
	public int depois(int tempera) {
		return this == BANHO_DE_FOLHAS ? 0 : Math.min(Individuo.TEMPERA_MAXIMA, tempera + Numeros.RACAO_TEMPERA);
	}

	/** Uma cópia do galeto já com o que este trato faz (sem atributo escolhido): é o que a tela mostra antes, e o que fica depois. */
	public Individuo aplicado(Guardado g) {
		final Individuo ind = g.individuo().copia();
		if (this == MILHO_DOURADO)
			ind.definirNivel(ind.nivel() + 1);
		else if (xp() > 0)
			ind.ganharXp(xp());
		else if (this == PURPURINA)
			ind.porPurpurina();
		return ind;
	}

	/** O deste item, ou null se ele é outra coisa. */
	public static @Nullable Trato de(ItemStack pilha) {
		final String id = Itens.id(pilha);
		for (Trato t : values())
			if (t.id.equals(id))
				return t;
		return null;
	}
}
