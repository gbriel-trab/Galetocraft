package br.galetocraft.foto;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.foto.Foto.Clima;
import br.galetocraft.foto.Foto.Hora;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O que se vê pela máquina: quem está no quadro, como ele está, e que cenas aquilo pode ser. Quem decide é sempre o servidor. */
public final class Olhar {
	/** Até onde ela enxerga e a que distância do galeto alguém sai na mesma foto, em blocos; quantas vezes aproxima, no máximo. */
	public static final double ALCANCE, PERTO;
	public static final float ZOOM;
	/** O campo de visão da máquina sem aproximar, de alto a baixo do quadro, em graus; e o menor pedaço dele que um galeto tem de tomar. */
	public static final double ABERTURA = 56, PEQUENO = 0.09;
	/** Tão fundo na terra que já é gruta, em blocos. */
	private static final int FUNDO = 8;
	/** Até esta luz (0 a 15) está escuro para o Vagaló aparecer. */
	private static final int ESCURO = 6;
	private static final String VAGALO = "vagalo";

	static {
		try (InputStream in = Olhar.class.getResourceAsStream("/galetocraft_dados/foto.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			ALCANCE = o.get("alcance").getAsDouble();
			PERTO = o.get("perto").getAsDouble();
			ZOOM = o.get("zoom").getAsFloat();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo foto.json", e);
		}
	}

	private Olhar() {}

	/**
	 * O que há no quadro.
	 *
	 * @param longe ele está lá, mas sairia pequeno demais: é preciso chegar mais perto ou aproximar
	 */
	record Visto(GaloEntity quem, boolean longe) {}

	/** Quem sairia na foto de quem olha daqui: entre os que se veem inteiros o bastante, o mais perto do meio do quadro. */
	static @Nullable Visto naLente(ServerPlayer p, float zoom) {
		final Vec3 olho = p.getEyePosition(), frente = p.getViewVector(1);
		final double meia = Math.toRadians(ABERTURA / 2) / Math.clamp(zoom, 1, ZOOM);
		Visto melhor = null;
		double menor = Double.MAX_VALUE;
		for (GaloEntity g : p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(ALCANCE), g -> g.isAlive() && !g.isInvisible() && g.getVehicle() != p && p.getVehicle() != g)) {
			final Vec3 ate = g.getBoundingBox().getCenter().subtract(olho);
			final double longe = ate.length(), fora = Math.acos(Math.clamp(ate.dot(frente) / Math.max(longe, 0.01), -1, 1)), meio = Math.atan(g.getBbHeight() / 2 / Math.max(longe, 0.1));
			if (longe > ALCANCE || fora - meio * 0.5 > meia || !p.hasLineOfSight(g))
				continue;
			final boolean pequeno = meio / meia < PEQUENO;
			final double nota = fora / meia + (pequeno ? 10 : 0);
			if (nota < menor) {
				menor = nota;
				melhor = new Visto(g, pequeno);
			}
		}
		return melhor;
	}

	// ---------------------------------------------------------------- como ele está

	static Pose pose(GaloEntity g) {
		if (g.isDormindo())
			return Pose.DORMINDO;
		if (g.isDeitado())
			return Pose.DEITADO;
		if (g.danca() != GaloEntity.SEM_DANCA)
			return Pose.DANCANDO;
		final String gesto = g.gesto();
		final Pose doGesto = gesto.startsWith("trabalho_") ? Pose.TRABALHANDO : switch (gesto) {
			case GaloEntity.CANTAR, GaloEntity.CANTO, GaloEntity.NOTA, GaloEntity.DESAFINA -> Pose.CANTANDO;
			case GaloEntity.EXIBIR, GaloEntity.APRESENTACAO, GaloEntity.VITORIA -> Pose.EXIBINDO;
			case GaloEntity.BOCEJAR -> g.isVoando() ? null : Pose.BOCEJANDO; // no ar, o voo é que aparece
			case "ciscar" -> g.isVoando() ? null : Pose.CISCANDO;
			case "olhar" -> g.isVoando() ? null : Pose.OLHANDO;
			default -> null;
		};
		if (doGesto != null)
			return doGesto;
		if (g.isVoando())
			return Pose.VOANDO;
		if (g.emRinha() || g.isAggressive())
			return Pose.BRIGANDO;
		final double passo = new Vec3(g.getX() - g.xo, 0, g.getZ() - g.zo).length() * 20;
		if (passo < 0.25)
			return Pose.OLHANDO;
		final Animacoes.Ficha ficha = Animacoes.de(g.especie());
		return ficha.andar() == 0 ? Pose.VOANDO : g.isAssustado() || passo > ficha.andar() * GaloEntity.ANDAR_MAX * 1.3 ? Pose.CORRENDO : Pose.ANDANDO;
	}

	/**
	 * O que conta para saber se é uma cena.
	 *
	 * @param comPar outro dança com ele
	 * @param escuro é noite, ou há pouca luz ali
	 * @param gente  alguém da vila está ao lado
	 */
	record Vista(String especie, Pose pose, Papel papel, boolean comPar, boolean escuro, boolean gente, boolean molhado, boolean neve, Hora hora, boolean luaCheia) {}

	/** As cenas que esta vista pode ser, na ordem do álbum. */
	static List<Cena> cenas(Vista v) {
		final List<Cena> l = new ArrayList<>();
		for (Cena c : Cena.values())
			if (switch (c) {
				case SONO -> v.pose == Pose.DORMINDO && v.papel == Papel.MORADOR;
				case PAR -> v.pose == Pose.DANCANDO && v.comPar;
				case LUZ -> v.especie.equals(VAGALO) && v.escuro && v.pose != Pose.DORMINDO;
				case TRABALHO -> v.pose == Pose.TRABALHANDO;
				case AURORA -> v.pose == Pose.CANTANDO && v.hora == Hora.AMANHECER;
				case REVOADA -> v.papel == Papel.VIAJANTE;
				case AMIZADE -> v.gente;
				case BANHO -> v.molhado;
				case NO_AR -> v.pose == Pose.VOANDO;
				case CARA -> v.papel == Papel.CHEFE;
				case SERENATA -> v.pose == Pose.CANTANDO && v.luaCheia;
				case NEVE -> v.neve;
			})
				l.add(c);
		return l;
	}

	/** Entre as que valem, a primeira que ainda falta no álbum; se não falta nenhuma, a primeira. */
	static Optional<Cena> qual(List<Cena> valem, Album album) {
		return valem.stream().filter(c -> !album.cenas().containsKey(c)).findFirst().or(() -> valem.stream().findFirst());
	}

	// ---------------------------------------------------------------- o mundo em volta

	private static List<GaloEntity> par(GaloEntity g) {
		return g.danca() == GaloEntity.SEM_DANCA ? List.of()
				: g.level().getEntitiesOfClass(GaloEntity.class, g.getBoundingBox().inflate(PERTO), o -> o != g && o.danca() != GaloEntity.SEM_DANCA && o.distanceTo(g) < PERTO + 0.5);
	}

	private static List<PovoEntity> gente(GaloEntity g) {
		return g.level().getEntitiesOfClass(PovoEntity.class, g.getBoundingBox().inflate(PERTO), o -> o.distanceTo(g) < PERTO && (o.cara().isEmpty() || Povos.de(o.povo()) != null));
	}

	private static Hora hora(ServerLevel mundo) {
		return mundo.dimensionType().hasFixedTime() ? Hora.DIA : Hora.de(mundo.getDayTime());
	}

	static Clima clima(ServerLevel mundo, BlockPos p) {
		if (!mundo.isRaining() || !mundo.canSeeSky(p.above()))
			return Clima.LIMPO;
		return switch (mundo.getBiome(p).value().getPrecipitationAt(p, mundo.getSeaLevel())) {
			case RAIN -> Clima.CHUVA;
			case SNOW -> Clima.NEVE;
			case NONE -> Clima.LIMPO;
		};
	}

	private static boolean naNeve(ServerLevel mundo, BlockPos p) {
		for (BlockPos q : List.of(p, p.below())) {
			final BlockState s = mundo.getBlockState(q);
			if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW))
				return true;
		}
		return false;
	}

	private static Vista vista(ServerLevel mundo, GaloEntity g) {
		final BlockPos p = BlockPos.containing(g.getBoundingBox().getCenter());
		final Hora hora = hora(mundo);
		return new Vista(g.especie(), pose(g), g.papel(), !par(g).isEmpty(), hora == Hora.NOITE && mundo.canSeeSky(p) || mundo.getMaxLocalRawBrightness(p) <= ESCURO, !gente(g).isEmpty(),
				g.isInWaterOrRain() && clima(mundo, p) != Clima.NEVE, clima(mundo, p) == Clima.NEVE || naNeve(mundo, g.blockPosition()), hora, LuaCheia.agora(mundo));
	}

	/** Que cena sairia se a foto fosse agora. */
	static Optional<Cena> cena(ServerPlayer p, GaloEntity g) {
		return qual(cenas(vista(p.level(), g)), Album.de(p));
	}

	/** A terra que aparece atrás: a do povo, dentro de uma vila; senão, a do mato em volta. */
	static String fundo(ServerLevel mundo, BlockPos p, @Nullable Vila vila) {
		if (vila != null)
			return vila.estilo();
		if (mundo.dimensionType().hasSkyLight() && mundo.getBrightness(LightLayer.SKY, p) == 0 && mundo.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) - p.getY() > FUNDO)
			return Fundos.GRUTA;
		return Fundos.de(mundo.getBiome(p));
	}

	/** A foto que esta pessoa tira dele agora, no mato ou onde for. */
	static Foto foto(ServerPlayer p, GaloEntity g) {
		final ServerLevel mundo = p.level();
		final BlockPos onde = g.blockPosition();
		final Vila vila = Vilas.daqui(mundo, onde);
		final Optional<Cena> cena = cena(p, g);
		final String outro = cena.isEmpty() ? "" : switch (cena.get()) {
			case PAR -> par(g).stream().min((a, b) -> Double.compare(a.distanceToSqr(g), b.distanceToSqr(g))).map(GaloEntity::especie).orElse("");
			case AMIZADE -> gente(g).stream().min((a, b) -> Double.compare(a.distanceToSqr(g), b.distanceToSqr(g))).map(e -> corpo(p, e)).orElse("");
			default -> "";
		};
		final Clima clima = clima(mundo, onde);
		// a neve que só está no chão também tem de aparecer na foto
		final String fundo = cena.orElse(null) == Cena.NEVE && clima != Clima.NEVE ? Fundos.NEVE : fundo(mundo, onde, vila);
		return new Foto(g.especie(), pose(g), fundo, hora(mundo), clima, g.individuo().penaDourada(), nome(p, g), vila != null ? Foto.lugar(vila.nome()) : bioma(mundo, onde),
				(int) Dia.hoje(mundo), cena, outro);
	}

	/** O corpo desta pessoa, como se chama nas figuras: "edo_2", ou "morador_7" da gente de sempre. O aprendiz sai com a roupa que quem fotografa vê. */
	private static String corpo(ServerPlayer p, PovoEntity e) {
		if (e.cara().isEmpty())
			return e.oficio().id() + "_" + e.corpo();
		final String cara = !Aprendizes.ehAprendiz(e.cara()) ? e.cara()
				: Aprendizes.vestidoPara(p, e.cara(), GlobalPos.of(e.level().dimension(), e.vila() == null ? BlockPos.ZERO : e.vila()));
		return cara.substring(cara.indexOf('/') + 1);
	}

	private static String bioma(ServerLevel mundo, BlockPos p) {
		return mundo.getBiome(p).unwrapKey().map(k -> Util.makeDescriptionId("biome", k.identifier())).orElse("");
	}

	/** O nome dele na língua de quem fotografa; vazio se é do mato, ou se só se chama pela espécie. */
	private static String nome(ServerPlayer p, GaloEntity g) {
		final Guardado meu = ColoEMontaria.corpo(p) == g ? ColoEMontaria.guardadoFora(p) : null;
		if (meu != null)
			return meu.memoria().apelido().isEmpty() ? "" : Apelidos.nome(Textos.Lingua.de(p), meu);
		return g.getCustomName() != null && g.getCustomName().getContents() instanceof TranslatableContents ? escrito(Textos.Lingua.de(p), g.getCustomName()) : "";
	}

	/** Um texto do mod, com os que ele tem dentro, escrito nesta língua. */
	private static String escrito(Textos.Lingua lingua, Component c) {
		if (!(c.getContents() instanceof TranslatableContents t) || !t.getKey().startsWith("galetocraft."))
			return c.getString();
		final Object[] dentro = new Object[t.getArgs().length];
		for (int i = 0; i < dentro.length; i++)
			dentro[i] = t.getArgs()[i] instanceof Component x ? escrito(lingua, x) : t.getArgs()[i];
		return Textos.em(lingua, t.getKey().substring("galetocraft.".length()), dentro);
	}
}
