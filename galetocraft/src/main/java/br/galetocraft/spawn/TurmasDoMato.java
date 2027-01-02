package br.galetocraft.spawn;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.terra.Terras;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * Quando os galetos do mato chegam em turma, e quem dela entra na briga. É o que faz o mato dar trabalho a quem leva três galetos:
 * contra um só, mesmo do nível do Bando, três quase nunca perdem. Os números estão em {@code galetocraft_dados/turmas.json}.
 */
public final class TurmasDoMato {
	private static final JsonObject N;
	/** O nível do mais forte do Bando a partir do qual há turmas, e o quanto os outros podem ser mais fracos que o chefe dela. */
	public static final int NIVEL, MAIS_FRACOS;
	/** A maior turma que o mato traz. */
	public static final int MAIOR = 3;

	static {
		try (InputStream in = TurmasDoMato.class.getResourceAsStream("/galetocraft_dados/turmas.json")) {
			N = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			NIVEL = N.get("nivel").getAsInt();
			MAIS_FRACOS = N.get("mais_fracos").getAsInt();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo turmas.json", e);
		}
	}

	private TurmasDoMato() {}

	/** Quantos companheiros chegam com este, para um Bando com este número de galetos e este nível: nenhum, um ou dois. */
	static int companheiros(@Nullable Especie especie, int galetos, int nivel, RandomSource rnd) {
		final JsonObject chance = N.getAsJsonObject("chance");
		if (especie == null || especie.primeiraForma() || galetos < MAIOR || nivel < NIVEL || !chance.has(especie.raridade()) || rnd.nextInt(100) >= chance.get(especie.raridade()).getAsInt())
			return 0;
		return rnd.nextInt(100) < N.get("de_tres").getAsInt() ? 2 : 1;
	}

	/** O nível de um companheiro deste chefe. */
	static int nivel(Especie especie, int doChefe, RandomSource rnd) {
		return Math.max(Math.min(doChefe, NiveisDoMato.faixaDa(especie).de()), doChefe - rnd.nextInt(MAIS_FRACOS + 1));
	}

	/** Os da turma deste que entram na briga com ele, do mais perto para o mais longe: nunca mais do que os galetos que a pessoa leva. */
	public static List<GaloEntity> entramCom(ServerPlayer jogador, GaloEntity alvo, int meus) {
		if (meus < 2 || !briga(alvo) || EquipeTreinador.de(jogador).maiorNivel() < NIVEL)
			return List.of();
		return juntos(alvo).stream().sorted(Comparator.comparingDouble((GaloEntity g) -> g.distanceToSqr(alvo))).limit(Math.min(meus, MAIOR) - 1).toList();
	}

	/** De quantos é a turma que toparia a briga com este, contando com ele (1 = ele anda sozinho). É o que a mira diz. */
	public static int tamanho(GaloEntity g) {
		return g.turma() == null || !briga(g) ? 1 : Math.min(MAIOR, 1 + juntos(g).size());
	}

	private static List<GaloEntity> juntos(GaloEntity alvo) {
		if (alvo.turma() == null)
			return List.of();
		return alvo.level().getEntitiesOfClass(GaloEntity.class, alvo.getBoundingBox().inflate(N.get("ate").getAsDouble()),
				g -> g != alvo && alvo.turma().equals(g.turma()) && g.getType() == alvo.getType() && briga(g));
	}

	/** Do mato, de pé e livre. Quem manda numa terra ou a invade luta sozinho, e o bravo já tem a briga dele. */
	private static boolean briga(GaloEntity g) {
		return g.isAlive() && g.papel() == Papel.MATO && !g.emRinha() && !g.preso() && !g.bravo() && !g.isDesmaiado() && !g.isLevantando() && !g.isPassenger() && !g.isVehicle() && !g.isLeashed()
				&& !Terras.ehChefe(g) && !Terras.ehInvasor(g);
	}
}
