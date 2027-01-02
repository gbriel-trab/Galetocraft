package br.galetocraft.entidade;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.google.gson.JsonParser;

import br.galetocraft.registro.ModSons;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * Cada galo, sua voz (ideia 10): o mesmo cacarejo num tom por espécie. Pequeno canta fino, grandalhão canta grosso.
 * <p>
 * A tabela segue o tamanho e o jeito de cada um. Duas espécies da mesma ala (principal ou secundária) ficam a pelo menos 9%
 * uma da outra: como cada canto varia até 4% para lá e para cá, nem assim elas se confundem (VozesTest confere).
 * <p>
 * Cada espécie tem também uma voz só dela, feita por conta em ferramentas/sons/voz.py ({@link Som}). Ela só vale quando o dono a
 * ouviu e aprovou: {@code galetocraft_dados/vozes.json} diz quais já valem, e as outras continuam com o cacarejo.
 */
public final class Vozes {
	/** O que uma voz diz. Quem ainda não tem a voz nova aprovada usa, em cada um, o som da galinha. */
	public enum Som {
		/** À toa, baixinho e curto. */
		CHAMADO("voz.canto"),
		/** O cocoricó da espécie. */
		CANTO("voz.canto"),
		/** Apanhou. */
		DOR("voz.dor"),
		/** Caiu. */
		QUEDA("voz.queda"),
		/** Venceu, terminou o serviço, ganhou carinho. */
		ALEGRIA("voz.canto");

		private final String deSempre;

		Som(String deSempre) {
			this.deSempre = deSempre;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** O som da galinha que faz as vezes deste. */
		public String deSempre() {
			return deSempre;
		}
	}

	/** As espécies cuja voz nova já foi aprovada. */
	private static Set<String> valem = ler();

	private static final Map<String, Float> TONS = Map.ofEntries(
			// gigantes: vêm do fundo do peito
			Map.entry("alectarion", 0.50565f), Map.entry("quetzalcoco", 0.52f), Map.entry("nidharok", 0.534f), Map.entry("vesperon", 0.5478f), Map.entry("frankoco", 0.5588f), Map.entry("abissario", 0.57f), Map.entry("glacibala", 0.5855f),
			Map.entry("karakanto", 0.60f), Map.entry("morsgard", 0.6176f), Map.entry("cocorak", 0.63f), Map.entry("orcarrasco", 0.65f), Map.entry("cabacoco", 0.68f), Map.entry("cisnevao", 0.70f),
			Map.entry("martelion", 0.7145f), Map.entry("cocorrego", 0.73f), Map.entry("alvorante", 0.75f), Map.entry("wukoco", 0.77f),
			// pesados e mandões
			Map.entry("abissolume", 0.79f), Map.entry("carangoco", 0.81f), Map.entry("corveu", 0.83f), Map.entry("cocorvolt", 0.85f), Map.entry("tartugalo", 0.87f), Map.entry("castoroco", 0.89f), Map.entry("renacoco", 0.93f),
			// de terreiro
			Map.entry("taturico", 0.98f), Map.entry("esporacus", 1.005f), Map.entry("pirococo", 1.03f), Map.entry("medusiria", 1.055f), Map.entry("salambrasa", 1.08f), Map.entry("esporoco", 1.13f),
			Map.entry("polvoco", 1.16f), Map.entry("mariposoco", 1.19f), Map.entry("cocorion", 1.22f), Map.entry("espinhoco", 1.25f), Map.entry("baiaco", 1.28f), Map.entry("sirenoco", 1.31f),
			// miúdos e espevitados
			Map.entry("garnaparte", 1.345f), Map.entry("quartzalo", 1.38f), Map.entry("axococo", 1.45f), Map.entry("faiscoco", 1.51f),
			Map.entry("kintsugema", 1.55f), Map.entry("libeloco", 1.59f),
			Map.entry("vagalo", 1.74f), Map.entry("morcegalo", 1.90f),
			// as primeiras formas: a voz da família, ainda fina
			Map.entry("dunico", 1.415f), Map.entry("oleana", 1.48f), Map.entry("marulino", 1.623f), Map.entry("ventisco", 1.656f), Map.entry("cinerim", 1.69f),
			Map.entry("cisneve", 1.776f), Map.entry("trovim", 1.812f), Map.entry("corvino", 1.849f));

	/** Até onde se ouve um canto à toa, em blocos. */
	static final double ALCANCE = 16;
	/** Volume de quem chega cantando: passa de 1, então se ouve a 40 blocos (e de perto não fica mais alto). */
	static final float AO_LONGE = 2.5f;

	/** As alturas em que existem a nota e a desafinada do concurso de canto, da mais grossa à mais fina: as mesmas de ferramentas/sons/concurso.py. */
	private static final double[] ALTURAS = { 0.64, 1, 1.5, 2.25 };

	private Vozes() {}

	private static Set<String> ler() {
		try (var r = new InputStreamReader(Objects.requireNonNull(Vozes.class.getResourceAsStream("/galetocraft_dados/vozes.json")), StandardCharsets.UTF_8)) {
			final Set<String> ids = new HashSet<>();
			JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("valem").forEach(e -> ids.add(e.getAsString()));
			return Set.copyOf(ids);
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** A voz nova desta espécie já vale? */
	public static boolean nova(String especie) {
		return valem.contains(especie);
	}

	/** Só para as provas: faz valer as vozes destas espécies; {@code null} volta ao que está nos dados. */
	public static void testeValem(@Nullable Set<String> especies) {
		valem = especies == null ? ler() : Set.copyOf(especies);
	}

	/** O tom da espécie: 1 é o da galinha comum; menos é grosso, mais é fino (o jogo aceita de 0,5 a 2). */
	public static float tom(String especie) {
		return TONS.getOrDefault(especie, 1f);
	}

	/** Em que tom tocar este som: a voz nova já nasce na altura da espécie, e o cacarejo tem de ser levado até ela. */
	public static float tom(String especie, Som som) {
		return nova(especie) ? 1 : tom(especie);
	}

	/** O nome deste som na voz desta espécie, como está em sounds.json. */
	public static String nome(String especie, Som som) {
		return nova(especie) ? "voz." + especie + "." + som.id() : som.deSempre();
	}

	/** Este som na voz desta espécie. */
	public static SoundEvent som(String especie, Som som) {
		return ModSons.voz(nome(especie, som));
	}

	/**
	 * Quantos ticks um galeto espera, no mínimo, entre dois cantos à toa, com tantos por perto (contando ele). Sozinho, uns 8
	 * segundos; com dez, um minuto. O terreiro todo dá mais ou menos um canto a cada 7 segundos, cheio ou vazio: no intervalo
	 * da galinha comum, dez galetos dariam quase dois por segundo.
	 */
	static int intervalo(int galetosPorPerto) {
		return 120 * Math.clamp(galetosPorPerto, 1, 12);
	}

	/** O galeto canta agora, na voz dele. */
	public static void cantar(GaloEntity galeto) {
		if (galeto != null && galeto.level() instanceof ServerLevel mundo)
			cantar(mundo, galeto, galeto.especie(), 1);
	}

	/** O galeto canta para ser ouvido de longe: é como chegam as visitas do amanhecer e do anoitecer. */
	public static void cantarAoLonge(GaloEntity galeto) {
		if (galeto != null && galeto.level() instanceof ServerLevel mundo)
			cantar(mundo, galeto, galeto.especie(), AO_LONGE);
	}

	/**
	 * O canto da manhã ({@code spawn.FilaDeCantos}): só este jogador ouve, do lado em que o galeto está e na altura pedida.
	 *
	 * @param altura de 0 a 1, já com a distância descontada
	 * @param sorte  a mesma para todos os que ouvem este canto: o cacarejo é um só
	 */
	public static void cantarPara(ServerPlayer ouvinte, GaloEntity galeto, double altura, long sorte) {
		ouvinte.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(som(galeto.especie(), Som.CANTO)), SoundSource.NEUTRAL, galeto.getX(),
				galeto.getY(), galeto.getZ(), volume(galeto.distanceTo(ouvinte), altura), tom(galeto.especie(), Som.CANTO), sorte));
	}

	/** Que volume dar a um som para ele chegar nesta altura a quem está a esta distância: o jogo o baixa aos poucos até zero em 16 blocos × volume. */
	static float volume(double distancia, double altura) {
		final double v = distancia / (ALCANCE * (1 - altura));
		return (float) (v > 1 ? v : altura / (1 - distancia / ALCANCE));
	}

	/** Ele segura uma nota comprida, tantas vezes mais aguda que a voz dele. */
	public static void nota(GaloEntity galeto, double sobe) {
		naAltura(galeto, ModSons.NOTAS, tom(galeto.especie()) * sobe);
	}

	/** A nota racha no meio. */
	public static void desafinar(GaloEntity galeto) {
		naAltura(galeto, ModSons.DESAFINADAS, tom(galeto.especie()));
	}

	/** Mudar o tom de um som muda também a duração dele: por isso cada um existe em várias alturas, e toca o mais perto da que se quer. */
	private static void naAltura(GaloEntity galeto, SoundEvent[] sons, double altura) {
		galeto.level().playSound(null, galeto.getX(), galeto.getEyeY(), galeto.getZ(), sons[maisPerto(altura)], SoundSource.NEUTRAL, 1.4f, (float) tomDoSom(altura));
	}

	private static int maisPerto(double altura) {
		int melhor = 0;
		for (int i = 1; i < ALTURAS.length; i++)
			if (Math.abs(Math.log(altura / ALTURAS[i])) < Math.abs(Math.log(altura / ALTURAS[melhor])))
				melhor = i;
		return melhor;
	}

	/** Em que tom o som mais perto desta altura toca: 1 é como ele foi feito. */
	static double tomDoSom(double altura) {
		return altura / ALTURAS[maisPerto(altura)];
	}

	/** Um canto na voz desta espécie, vindo de alguém. Volume acima de 1 não fica mais alto, só vai mais longe (16 blocos × volume). */
	public static void cantar(ServerLevel mundo, Entity deOnde, String especie, float volume) {
		tocar(Som.CANTO, mundo, deOnde, especie, volume);
	}

	/** Este som na voz desta espécie, vindo de alguém. */
	public static void tocar(Som som, ServerLevel mundo, Entity deOnde, String especie, float volume) {
		mundo.playSound(null, deOnde.getX(), deOnde.getY(), deOnde.getZ(), som(especie, som), SoundSource.NEUTRAL, volume, tom(especie, som));
	}

	/** O galeto comemora na voz dele. Quem ainda não tem voz própria comemora calado, como sempre foi. */
	public static void festejar(@Nullable GaloEntity galeto) {
		soComVoz(galeto, Som.ALEGRIA);
	}

	/** O galeto cai desmaiado. Quem ainda não tem voz própria cai calado, como sempre foi. */
	public static void cair(@Nullable GaloEntity galeto) {
		soComVoz(galeto, Som.QUEDA);
	}

	private static void soComVoz(@Nullable GaloEntity galeto, Som som) {
		if (galeto != null && nova(galeto.especie()) && galeto.level() instanceof ServerLevel mundo)
			tocar(som, mundo, galeto, galeto.especie(), 1);
	}
}
