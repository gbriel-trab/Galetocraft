package br.galetocraft.guia;

import java.util.List;
import java.util.Locale;

import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.regiao.MarcoBlock;
import br.galetocraft.registro.ModItens;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que se aprende no começo do jogo, na ordem em que o {@link Guia} ensina: uma coisa por vez, e um presente por cada uma. */
public enum Passo {
	/** Escolher o parceiro. */
	ESCOLHER,
	/** Lutar uma Rinha até o fim. */
	LUTAR,
	/** Soltar um galeto para passear ao lado. */
	SOLTAR,
	/** Capturar um galeto com a Pena. */
	CAPTURAR,
	/** Trocar de galeto na barra do time. */
	TROCAR,
	/** Fazer um Curador e curar o time. */
	CURAR,
	/** Pedir ajuda ao galeto. */
	AJUDAR,
	/** Fincar a Estaca de Trabalho e marcar uma área para ele cuidar. */
	AREA,
	/** Abrir o mapa. */
	MAPA,
	/** Ter três no Bando. */
	TRES,
	/** Fazer a Caixa e abri-la. */
	GUARDAR,
	/** Montar um poleiro, com alguém nele. */
	POLEIRO,
	/** Montar na base um recanto com a cara de uma região. */
	RECANTO,
	/** Chegar a uma terra que tem dono. */
	TERRA,
	/** Chegar a uma vila. */
	VILA,
	/** Ter um galeto que evoluiu, ou que já é adulto no nível da evolução. */
	CRESCER;

	/** O presente de quem cumpre. É sempre uma coisa que o passo seguinte usa, ou que dá gosto de ter no começo. */
	public List<ItemStack> premio() {
		return switch (this) {
			case ESCOLHER -> List.of();
			case LUTAR -> List.of(new ItemStack(ModItens.PAO_DE_QUEIJO, 5));
			case SOLTAR, TROCAR, AREA, MAPA, GUARDAR -> List.of(new ItemStack(ModItens.GRAOS, 10));
			case AJUDAR -> List.of(new ItemStack(PostosDaBase.ESTACA));
			case CURAR -> List.of(new ItemStack(Items.IRON_INGOT));
			case CAPTURAR -> List.of(new ItemStack(PenaEspecial.PRIMEIRA.item(), 5), new ItemStack(Items.IRON_INGOT));
			case TRES -> List.of(new ItemStack(PoleiroBlock.POLEIRO));
			case POLEIRO -> List.of(new ItemStack(MarcoBlock.MARCO));
			case RECANTO -> List.of(new ItemStack(PostosDaBase.PRANCHETA));
			case TERRA, VILA -> List.of(new ItemStack(ModItens.GRAOS, 25));
			case CRESCER -> List.of(new ItemStack(ModItens.GRAOS, 50));
		};
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
