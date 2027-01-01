package br.galetocraft.trabalho.base;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.BaseRegras.Conta;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

/**
 * O que a base de um poleiro já conquistou. Fica salva no poleiro, e vai com o dono quando ele muda o poleiro de lugar.
 *
 * @param nivel     de 1 a 5
 * @param servicos  quantos serviços já foram feitos nela
 * @param trabalhos os trabalhos em que já saiu ao menos um serviço
 * @param obras     quantas obras terminadas
 * @param feitas    as metas do próximo nível já cumpridas: uma vez feita, está feita
 * @param comeu     o último dia em que todos comeram no cocho (0 = nunca)
 * @param fixos     quem o dono prendeu num posto, e em qual
 * @param foco      o trabalho que o dono quer primeiro ("" = nenhum)
 * @param nome      como o dono chama o terreiro ("" = sem nome)
 */
public record Base(int nivel, int servicos, Set<Talento> trabalhos, int obras, Set<Conta> feitas, long comeu, Map<UUID, BlockPos> fixos, String foco, String nome) {
	public static final Base NOVA = new Base(1, 0, Set.of(), 0, Set.of(), 0, Map.of(), "", "");

	private static final Codec<Talento> TALENTO = Codec.stringResolver(Talento::id, Talento::de);

	private static <T> Codec<Set<T>> conjunto(Codec<T> um) {
		return um.listOf().xmap(Set::copyOf, List::copyOf);
	}

	public static final Codec<Base> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("nivel", 1).forGetter(Base::nivel),
			Codec.INT.optionalFieldOf("servicos", 0).forGetter(Base::servicos),
			conjunto(TALENTO).optionalFieldOf("trabalhos", Set.of()).forGetter(Base::trabalhos),
			Codec.INT.optionalFieldOf("obras", 0).forGetter(Base::obras),
			conjunto(Conta.CODEC).optionalFieldOf("feitas", Set.of()).forGetter(Base::feitas),
			Codec.LONG.optionalFieldOf("comeu", 0L).forGetter(Base::comeu),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockPos.CODEC).optionalFieldOf("fixos", Map.of()).forGetter(Base::fixos),
			Codec.STRING.optionalFieldOf("foco", "").forGetter(Base::foco),
			Codec.STRING.optionalFieldOf("nome", "").forGetter(Base::nome)).apply(i, Base::new));

	/** A mesma base, neste nível. */
	public Base noNivel(int qual) {
		return new Base(qual, servicos, trabalhos, obras, feitas, comeu, fixos, foco, nome);
	}

	public int raio() {
		return BaseRegras.raio(nivel);
	}

	Base comServicos(Talento qual, int quantos) {
		final Set<Talento> t = EnumSet.of(qual, trabalhos.toArray(Talento[]::new));
		return new Base(nivel, servicos + quantos, Collections.unmodifiableSet(t), obras, feitas, comeu, fixos, foco, nome);
	}

	Base comObra() {
		return new Base(nivel, servicos, trabalhos, obras + 1, feitas, comeu, fixos, foco, nome);
	}

	Base comMeta(Conta qual) {
		final Set<Conta> f = new HashSet<>(feitas);
		return f.add(qual) ? new Base(nivel, servicos, trabalhos, obras, Set.copyOf(f), comeu, fixos, foco, nome) : this;
	}

	/** Um nível a mais, com as metas do seguinte por fazer. */
	Base subiu() {
		return new Base(nivel + 1, servicos, trabalhos, obras, Set.of(), comeu, fixos, foco, nome);
	}

	Base comComida(long hoje) {
		return new Base(nivel, servicos, trabalhos, obras, feitas, hoje, fixos, foco, nome);
	}

	/** Prende este morador neste posto, ou solta (null). */
	Base comFixo(UUID galeto, BlockPos posto) {
		final Map<UUID, BlockPos> f = new HashMap<>(fixos);
		if (posto == null)
			f.remove(galeto);
		else
			f.put(galeto, posto);
		return new Base(nivel, servicos, trabalhos, obras, feitas, comeu, Map.copyOf(f), foco, nome);
	}

	/** Este trabalho vem primeiro ("" = nenhum: cada um vai para onde rende mais). */
	public Base comFoco(String qual) {
		return new Base(nivel, servicos, trabalhos, obras, feitas, comeu, fixos, qual, nome);
	}

	/** Como o dono chama o terreiro ("" = ainda sem nome). */
	public Base comNome(String qual) {
		return new Base(nivel, servicos, trabalhos, obras, feitas, comeu, fixos, foco, qual);
	}
}
