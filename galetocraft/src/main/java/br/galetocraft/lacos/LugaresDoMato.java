package br.galetocraft.lacos;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;

/**
 * Onde uma pessoa já soltou galetos e os redutos que isso formou (ideia 13). Só as contas, sem mundo: três iguais soltos a
 * até {@link Numeros#RAIO} blocos fazem um reduto, que cresce com os próximos, e cada pessoa tem até {@link Numeros#REDUTOS}.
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

	/**
	 * @param dia    o último dia do mundo em que alguém apareceu ali
	 * @param vieram quantos já vieram nesse dia
	 * @param soltos quantos já foram soltos ali, até {@link Numeros#REDUTO_SANGUE}
	 */
	public record Reduto(String especie, String dimensao, BlockPos onde, String bioma, long dia, int vieram, int soltos) {
		/** Em vez de quantos vieram: hoje não vem ninguém. */
		private static final int NINGUEM = 99;
		static final Codec<Reduto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Reduto::especie),
				Codec.STRING.fieldOf("dimensao").forGetter(Reduto::dimensao), BlockPos.CODEC.fieldOf("onde").forGetter(Reduto::onde),
				Codec.STRING.optionalFieldOf("bioma", "").forGetter(Reduto::bioma), Codec.LONG.optionalFieldOf("dia", -1L).forGetter(Reduto::dia),
				Codec.INT.optionalFieldOf("vieram", 1).forGetter(Reduto::vieram), Codec.INT.optionalFieldOf("soltos", Numeros.SOLTOS).forGetter(Reduto::soltos))
				.apply(i, Reduto::new));

		public Reduto(String especie, String dimensao, BlockPos onde, String bioma, long dia) {
			this(especie, dimensao, onde, bioma, dia, 1, Numeros.SOLTOS);
		}

		/** De 1 a 3: traz um por dia, dois por dia, e dois com um de sangue melhor. */
		public int tamanho() {
			return soltos >= Numeros.REDUTO_SANGUE ? 3 : soltos >= Numeros.REDUTO_DOIS ? 2 : 1;
		}

		/** Quantos soltos fazem o próximo tamanho, ou 0 no maior. */
		public int proximo() {
			return switch (tamanho()) {
				case 1 -> Numeros.REDUTO_DOIS;
				case 2 -> Numeros.REDUTO_SANGUE;
				default -> 0;
			};
		}

		/** Hoje ainda vem alguém? */
		boolean falta(long hoje) {
			return dia != hoje || vieram < Math.min(2, tamanho());
		}

		/** O próximo a vir hoje é o de sangue melhor? (o primeiro do dia, no reduto maior) */
		boolean sangueMelhor(long hoje) {
			return tamanho() == 3 && dia != hoje;
		}

		private Reduto veio(long hoje) {
			return new Reduto(especie, dimensao, onde, bioma, hoje, dia == hoje ? vieram + 1 : 1, soltos);
		}

		private Reduto maisUm() {
			return new Reduto(especie, dimensao, onde, bioma, dia, vieram, soltos + 1);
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

	/** Mais um solto. Onde essa espécie já tem reduto, ele cresce; no maior, o galeto só volta para casa. */
	LugaresDoMato mais(Solto s) {
		final Reduto casa = daqui(s.especie(), s.dimensao(), s.onde());
		if (casa != null)
			return casa.proximo() == 0 ? this : new LugaresDoMato(soltos, redutos.stream().map(r -> r.mesmo(casa) ? r.maisUm() : r).toList());
		final List<Solto> l = new ArrayList<>(soltos);
		l.add(s);
		return new LugaresDoMato(List.copyOf(l.size() > LEMBRA ? l.subList(l.size() - LEMBRA, l.size()) : l), redutos);
	}

	/** O reduto desta espécie que recebe quem é solto aqui. Dois podem alcançar o mesmo lugar: vai para o que ainda cresce. */
	public @Nullable Reduto daqui(String especie, String dimensao, BlockPos onde) {
		final List<Reduto> perto = redutos.stream().filter(r -> r.especie().equals(especie) && r.dimensao().equals(dimensao) && perto(r.onde(), onde)).toList();
		return perto.stream().filter(r -> r.proximo() > 0).findFirst().orElse(perto.isEmpty() ? null : perto.getFirst());
	}

	/** O lugar que já juntou bichos bastantes e ainda não é reduto (o mais recente), ou null. Com os cinco cheios, ele espera. */
	public Reduto pronto() {
		for (int i = soltos.size() - 1; i >= 0; i--) {
			final Solto s = soltos.get(i);
			final int juntos = juntos(s.especie(), s.dimensao(), s.onde());
			if (juntos >= Numeros.SOLTOS)
				return new Reduto(s.especie(), s.dimensao(), s.onde(), s.bioma(), -1, 0, Math.min(juntos, Numeros.REDUTO_SANGUE));
		}
		return null;
	}

	/** O lugar que está pronto vira reduto, se couber mais um. Ele começa a trazer gente no dia seguinte. */
	LugaresDoMato comReduto(long hoje) {
		final Reduto novo = pronto();
		if (novo == null || redutos.size() >= Numeros.REDUTOS)
			return this;
		final List<Reduto> r = new ArrayList<>(redutos);
		r.add(new Reduto(novo.especie(), novo.dimensao(), novo.onde(), novo.bioma(), hoje, Reduto.NINGUEM, novo.soltos()));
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
		return new LugaresDoMato(soltos, redutos.stream().map(r -> r.mesmo(qual) ? r.veio(hoje) : r).toList());
	}

	/** Quantos dessa espécie já foram soltos em volta deste lugar, sem contar os que já viraram reduto. */
	public int juntos(String especie, String dimensao, BlockPos onde) {
		return (int) soltos.stream().filter(s -> s.junto(especie, dimensao, onde)).count();
	}
}
