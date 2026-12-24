package br.galetocraft.vila;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.galetocraft.comercio.NomesDeGente;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

/**
 * Quem mora numa vila, em fila: cada casa continua a conta da anterior. Assim os vizinhos só repetem o corpo quando os corpos
 * acabam, e ninguém ali tem o nome de outro. A fila depende só da vila: atrás da mesma porta está sempre a mesma pessoa.
 */
final class Vizinhos {
	/** Quem passeia na praça vem antes das casas, com números negativos: no máximo estes. */
	private static final int DA_PRACA = 8;
	/** O nome da peça diz quantos moram nela: vila/fazenda/casa/2/ipe_0d, vila/colonia/casa/1/marco. */
	private static final Pattern CASA = Pattern.compile("/casa/(\\d+)/");
	private static final Pattern TRATAMENTO = Pattern.compile("^(Dona|Seu) ");

	private Vizinhos() {}

	/** O número da primeira pessoa deste lugar na fila da vila. */
	static int fila(ServerLevel mundo, BlockPos onde) {
		final StructureStart s = Vilas.comeco(mundo, onde);
		int n = 0;
		if (s != null)
			for (StructurePiece p : s.getPieces())
				if (p instanceof PoolElementStructurePiece e && e.getElement() instanceof SinglePoolElement peca) {
					final Matcher casa = CASA.matcher(peca.getTemplateLocation().getPath());
					if (!casa.find())
						continue;
					if (p.getBoundingBox().isInside(onde))
						return n;
					n += Integer.parseInt(casa.group(1));
				}
		return -DA_PRACA;
	}

	private static long semente(Vila vila) {
		return Mth.getSeed(vila.praca()) >>> 5;
	}

	/** Quem mora nas casas gasta os corpos do começo para o fim, e quem passeia na praça, do fim para o começo: eles só se repetem quando a vila tem mais gente do que há corpos. */
	static int corpo(Vila vila, int fila) {
		return (int) Math.floorMod(semente(vila) + (fila < 0 ? -1 - DA_PRACA - fila : fila), (long) Oficio.MORADOR.corpos);
	}

	/** O primeiro nome do sorteio que ninguém antes dele na fila já tem, nem quem vende: onde mora a Dona Luzia não há outra Luzia. */
	static Component nome(Vila vila, int fila) {
		final Set<String> usados = new HashSet<>();
		for (Oficio o : Oficio.DE_BANCA)
			for (int corpo = 0; corpo < o.corpos; corpo++)
				usados.add(semTratamento(nome(vila, o, corpo)));
		for (int i = -DA_PRACA;; i++)
			for (int vez = 0;; vez++) {
				final Component nome = NomesDeGente.de(Oficio.MORADOR, corpo(vila, i), semente(vila) + i * 7919L + vez * 104729L);
				if (!usados.add(semTratamento(nome)) && vez < 500)
					continue;
				if (i >= fila)
					return nome;
				break;
			}
	}

	/** Quem vende: a vila escolhe um ponto da lista de nomes, e dali em diante cada ofício tem o seu. */
	static Component nome(Vila vila, Oficio oficio, int corpo) {
		return NomesDeGente.daLista(oficio, corpo, semente(vila) + oficio.ordinal());
	}

	private static String semTratamento(Component nome) {
		return TRATAMENTO.matcher(nome.getString()).replaceFirst("");
	}
}
