package br.galetocraft.lacos;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;

/**
 * Onde uma pessoa já soltou galetos e os redutos que isso formou (ideia 13). Só as contas, sem mundo: três iguais soltos a
 * até {@link Numeros#RAIO} blocos fazem um reduto, e cada pessoa tem até {@link Numeros#REDUTOS}.
 *
 * @param soltos  os que ainda não viraram reduto
 * @param redutos os lugares dela
 */
public record LugaresDoMato(List<Solto> soltos, List<Reduto> redutos) {
	/** Um galeto solto ali. */
	public record Solto(String especie, String dimensao, BlockPos onde, String bioma) {
		static final Codec<Solto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Solto::especie),
				Codec.STRING.fieldOf("dimensao").forGetter(Solto::dimensao), BlockPos.CODEC.fieldOf("onde").forGetter(Solto::onde),
				Codec.STRING.optionalFieldOf("bioma", "").forGetter(Solto::bioma)).apply(i, Solto::new));

		boolean junto(String outra, String mundo, BlockPos la) {
			return especie.equals(outra) && dimensao.equals(mundo) && perto(onde, la);
		}
	}

	/** @param dia o último dia do mundo em que alguém apareceu ali */
	public record Reduto(String especie, String dimensao, BlockPos onde, String bioma, long dia) {
		static final Codec<Reduto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Reduto::especie),
				Codec.STRING.fieldOf("dimensao").forGetter(Reduto::dimensao), BlockPos.CODEC.fieldOf("onde").forGetter(Reduto::onde),
				Codec.STRING.optionalFieldOf("bioma", "").forGetter(Reduto::bioma), Codec.LONG.optionalFieldOf("dia", -1L).forGetter(Reduto::dia))
				.apply(i, Reduto::new));

		Reduto noDia(long hoje) {
			return new Reduto(especie, dimensao, onde, bioma, hoje);
		}

		/** O mesmo lugar (o dia não conta). */
		boolean mesmo(Reduto outro) {
			return especie.equals(outro.especie) && dimensao.equals(outro.dimensao) && onde.equals(outro.onde);
		}
	}

	public static final LugaresDoMato NENHUM = new LugaresDoMato(List.of(), List.of());
	public static final Codec<LugaresDoMato> CODEC = RecordCodecBuilder.create(i -> i.group(
			Solto.CODEC.listOf().optionalFieldOf("soltos", List.of()).forGetter(LugaresDoMato::soltos),
			Reduto.CODEC.listOf().optionalFieldOf("redutos", List.of()).forGetter(LugaresDoMato::redutos)).apply(i, LugaresDoMato::new));
	/** Soltos guardados por pessoa: passando disto, o mais antigo é esquecido. */
	private static final int LEMBRA = 120;

	/** Na mesma redondeza (altura não conta: morro acima ainda é o mesmo mato). */
	public static boolean perto(BlockPos a, BlockPos b) {
		final double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
		return x * x + z * z <= (double) Numeros.RAIO * Numeros.RAIO;
	}

	/** Mais um solto. Onde essa espécie já tem reduto, ele só volta para casa. */
	LugaresDoMato mais(Solto s) {
		if (redutos.stream().anyMatch(r -> s.junto(r.especie(), r.dimensao(), r.onde())))
			return this;
		final List<Solto> l = new ArrayList<>(soltos);
		l.add(s);
		return new LugaresDoMato(List.copyOf(l.size() > LEMBRA ? l.subList(l.size() - LEMBRA, l.size()) : l), redutos);
	}

	/** O lugar que já juntou bichos bastantes e ainda não é reduto (o mais recente), ou null. Com os cinco cheios, ele espera. */
	public Reduto pronto() {
		for (int i = soltos.size() - 1; i >= 0; i--) {
			final Solto s = soltos.get(i);
			if (soltos.stream().filter(o -> o.junto(s.especie(), s.dimensao(), s.onde())).count() >= Numeros.SOLTOS)
				return new Reduto(s.especie(), s.dimensao(), s.onde(), s.bioma(), -1);
		}
		return null;
	}

	/** O lugar que está pronto vira reduto, se couber mais um. Ele começa a trazer gente no dia seguinte. */
	LugaresDoMato comReduto(long hoje) {
		final Reduto novo = pronto();
		if (novo == null || redutos.size() >= Numeros.REDUTOS)
			return this;
		final List<Reduto> r = new ArrayList<>(redutos);
		r.add(novo.noDia(hoje));
		return new LugaresDoMato(semOsDe(novo), List.copyOf(r));
	}

	private List<Solto> semOsDe(Reduto r) {
		return soltos.stream().filter(s -> !s.junto(r.especie(), r.dimensao(), r.onde())).toList();
	}

	/** Desfaz um reduto ou desiste do lugar que estava pronto. Devolve o mesmo objeto se ele não existe. */
	LugaresDoMato sem(Reduto qual) {
		if (redutos.stream().anyMatch(qual::mesmo))
			return new LugaresDoMato(soltos, redutos.stream().filter(r -> !r.mesmo(qual)).toList());
		final List<Solto> l = semOsDe(qual);
		return l.size() == soltos.size() ? this : new LugaresDoMato(l, redutos);
	}

	LugaresDoMato veioAlguem(Reduto qual, long hoje) {
		return new LugaresDoMato(soltos, redutos.stream().map(r -> r.mesmo(qual) ? r.noDia(hoje) : r).toList());
	}

	/** Quantos dessa espécie já foram soltos em volta deste lugar, sem contar os que já viraram reduto. */
	public int juntos(String especie, String dimensao, BlockPos onde) {
		return (int) soltos.stream().filter(s -> s.junto(especie, dimensao, onde)).count();
	}
}
