package br.galetocraft.spawn;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evolucao.Evolucao;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * O nível de quem nasce solto no mundo: em volta do mais forte do Bando de quem está mais perto, dentro da faixa da raridade dele
 * ({@link #faixaDa}). Quem está começando encontra gente pequena, e quem já é forte encontra quem dá trabalho. A Lenda é sempre do
 * mesmo nível, o mais alto que há. Os números estão em {@code galetocraft_dados/niveis_do_mato.json}.
 */
public final class NiveisDoMato {
	/** Do menor ao maior nível, os dois inclusive. */
	public record Faixa(int de, int ate) {
		private int sortear(RandomSource rnd) {
			return de + rnd.nextInt(ate - de + 1);
		}
	}

	/** O nível mais alto do mato, fora a Lenda, e o nível de toda Lenda. */
	public static final int TETO, LENDA;
	/** Até quantos níveis do mais forte do Bando, e até onde a janela vai pelo menos. */
	public static final int JANELA, COMECO_ATE;
	/** Perto de onde o mundo começa: até quantos blocos, que nível, e quantos blocos depois disso cabe um a mais. */
	private static final int COMECO, MANSO, POR_NIVEL;
	private static final Map<String, Faixa> FAIXAS;
	/** Até onde se procura quem está mais perto do que nasce, em blocos. */
	private static final double PERTO = 128;

	static {
		try (InputStream in = NiveisDoMato.class.getResourceAsStream("/galetocraft_dados/niveis_do_mato.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Faixa> faixas = new HashMap<>();
			o.getAsJsonObject("faixas").entrySet().forEach(e -> {
				final JsonArray f = e.getValue().getAsJsonArray();
				faixas.put(e.getKey(), new Faixa(f.get(0).getAsInt(), f.get(1).getAsInt()));
			});
			FAIXAS = Map.copyOf(faixas);
			TETO = faixas.values().stream().mapToInt(Faixa::ate).max().orElseThrow();
			JANELA = o.get("janela").getAsInt();
			COMECO_ATE = o.get("comeco_ate").getAsInt();
			final JsonObject manso = o.getAsJsonObject("manso");
			COMECO = manso.get("blocos").getAsInt();
			MANSO = manso.get("nivel").getAsInt();
			POR_NIVEL = manso.get("blocos_por_nivel").getAsInt();
			LENDA = o.get("lenda").getAsInt();
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo niveis_do_mato.json", e);
		}
	}

	private NiveisDoMato() {}

	/** O nível mais alto que se encontra a esta distância do começo do mundo, para um Bando mais fraco que isso. */
	public static int tetoA(double distancia) {
		return (int) Math.clamp(MANSO + (distancia - COMECO) / POR_NIVEL, MANSO, TETO);
	}

	/** O mesmo neste lugar: no Nether, no Fim e no fundo da terra não há lugar manso. */
	public static int tetoDe(LevelReader mundo, BlockPos onde) {
		if (!(mundo instanceof ServerLevel s) || s.dimension() != Level.OVERWORLD || fundo(s, onde))
			return TETO;
		final BlockPos comeco = s.getRespawnData().pos();
		return tetoA(Math.hypot(onde.getX() - comeco.getX(), onde.getZ() - comeco.getZ()));
	}

	/** No fundo da terra: bem abaixo do chão dali. */
	private static boolean fundo(ServerLevel mundo, BlockPos onde) {
		return mundo.hasChunkAt(onde) && onde.getY() < mundo.getHeight(Heightmap.Types.WORLD_SURFACE, onde.getX(), onde.getZ()) - 24;
	}

	/** Os níveis em que esta espécie anda solta, pela raridade dela. */
	public static Faixa faixaDa(@Nullable Especie especie) {
		if (especie == null)
			return new Faixa(1, TETO);
		if (lenda(especie))
			return new Faixa(LENDA, LENDA);
		// a primeira forma que chega ao nível de evoluir já evoluiu, e a adulta dela não existe abaixo dele
		if (especie.primeiraForma())
			return new Faixa(1, Evolucao.NIVEL - 1);
		final Faixa f = FAIXAS.getOrDefault(especie.raridade(), new Faixa(1, TETO));
		return adultaDeAlguem(especie) ? new Faixa(Math.max(Evolucao.NIVEL, f.de()), f.ate()) : f;
	}

	private static boolean adultaDeAlguem(Especie especie) {
		return DadosGaletocraft.get().primeiraFormaDe(especie) != especie;
	}

	/** O nível mais alto em que esta espécie anda solta. */
	public static int tetoDa(@Nullable Especie especie) {
		return faixaDa(especie).ate();
	}

	/**
	 * Os níveis em que esta espécie pode nascer agora.
	 *
	 * @param bando o nível do mais forte do Bando de quem está perto
	 * @param lugar o nível mais alto daquele lugar ({@link #tetoDe}); um Bando mais forte do que isso encontra gente até do nível dele
	 */
	public static Faixa para(@Nullable Especie especie, int bando, int lugar) {
		final Faixa f = faixaDa(especie);
		if (lenda(especie))
			return f;
		final int teto = Math.max(lugar, bando), daqui = Math.max(1, bando - JANELA), ateAqui = Math.min(teto, Math.max(COMECO_ATE, bando + JANELA)), quarto = (f.ate() - f.de()) / 4;
		int de = Math.max(f.de(), daqui), ate = Math.min(f.ate(), ateAqui);
		if (f.de() > ateAqui) { // forte demais para o Bando
			de = f.de();
			ate = f.de() + quarto;
		} else if (f.ate() < daqui) { // fraco demais
			de = f.ate() - quarto;
			ate = f.ate();
		}
		if (ate > teto) { // o lugar manso vale mais que a faixa; só quem já evoluiu não existe abaixo do nível de evoluir
			final int piso = adultaDeAlguem(especie) ? Evolucao.NIVEL : 1;
			ate = Math.max(piso, teto);
			de = Math.max(piso, Math.min(de, Math.min(ate, daqui)));
		}
		return new Faixa(de, ate);
	}

	/** O nível de um galeto desta espécie que acaba de aparecer para um Bando desta força, num lugar assim ({@link #para}). */
	public static int sortear(@Nullable Especie especie, RandomSource rnd, int bando, int lugar) {
		return para(especie, bando, lugar).sortear(rnd);
	}

	/** O mesmo sem ninguém por perto: qualquer um da faixa dele. */
	public static int sortear(@Nullable Especie especie, RandomSource rnd) {
		return faixaDa(especie).sortear(rnd);
	}

	/** O nível de um galeto desta espécie que acaba de aparecer aqui. */
	public static int sortear(@Nullable Especie especie, RandomSource rnd, LevelReader mundo, BlockPos onde) {
		final int bando = bandoPerto(mundo, onde);
		return bando == 0 ? sortear(especie, rnd) : sortear(especie, rnd, bando, tetoDe(mundo, onde));
	}

	/** O mais forte do Bando de quem está mais perto daqui (0 = não há ninguém). */
	public static int bandoPerto(LevelReader mundo, BlockPos onde) {
		if (!(mundo instanceof ServerLevel s))
			return 0;
		final Player perto = s.getNearestPlayer(onde.getX() + 0.5, onde.getY() + 0.5, onde.getZ() + 0.5, PERTO, e -> e.isAlive() && !e.isSpectator());
		return perto instanceof ServerPlayer p ? EquipeTreinador.de(p).maiorNivel() : 0;
	}

	/** O chefe de um lugar: dois níveis acima do mais forte que se encontra ali, até o teto da raridade dele. */
	public static int doChefe(Especie especie, int bando, int lugar) {
		final int maisForte = Math.min(Math.max(lugar, bando), Math.max(COMECO_ATE, bando + JANELA));
		return Math.max(adultaDeAlguem(especie) ? Evolucao.NIVEL + 2 : 1, Math.min(tetoDa(especie), maisForte + 2));
	}

	/** O nível do rival depois de vencer: um a mais, até o teto do mato. Quem já está acima dele (mundo antigo) não desce. */
	public static int depoisDeVencer(Especie especie, int nivel) {
		return lenda(especie) ? Math.max(nivel, LENDA) : Math.max(nivel, Math.min(tetoDa(especie), nivel + 1));
	}

	/**
	 * O nível de um galeto lido do mundo salvo, talvez por uma versão de outras regras: quem anda solto acima do teto da raridade desce
	 * até ele, e a Lenda fica no nível de agora. O rival já lutou com alguém, e quem está de partida pode ter sido solto pelo dono: esses
	 * ficam como estão.
	 */
	public static int noMundo(Especie especie, int nivel, Papel papel) {
		if (papel != Papel.MATO && papel != Papel.REDUTO)
			return nivel;
		return lenda(especie) ? LENDA : Math.min(nivel, tetoDa(especie));
	}

	private static boolean lenda(@Nullable Especie especie) {
		return especie != null && Regras.lendario(especie.raridade());
	}
}
