package br.galetocraft.terra;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import br.galetocraft.terra.Maravilhas.Vista;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A casa de cada Mestre: o Altar de Cinzas, o Pavilhão das Marés e as outras, soltas pelo mapa, cada uma nas terras de quem mora nela. Quem
 * chega acha o Mestre sentado no lugar dele, sem esperar o berrante: em casa ele tem a classe Mestre e ensina todos os golpes, e o treino é
 * no terreiro da frente. A casa entra no mapa e dá um punhado de Grãos na primeira vez.
 */
public final class CasasDosMestres {
	public static final TagKey<Structure> ETIQUETA = TagKey.create(Registries.STRUCTURE, GaletocraftMod.id("casa_de_mestre"));
	private static final String NOME = "casa_de_mestre_", PECA = "casa_de_mestre/";
	/** Grãos pela casa de um Mestre que ele nunca visitou, e por outra do mesmo Mestre. */
	private static final int NOVA = 25, OUTRA = 5;
	/** O Mestre está em casa quando alguém chega a esta distância dela, em blocos; e quantos pedaços do mundo em volta se olha. */
	private static final int CHAMA = 56, PEDACOS = 4;
	/** Dois do mesmo Mestre não ficam à vista um do outro. */
	private static final int OUTRO = 128;

	/** Onde ele senta e o meio do terreiro, contados de dentro da peça, de frente para o norte. */
	record Casa(BlockPos assento, BlockPos roda) {}

	/** De casas_dos_mestres.json, na ordem dos Mestres. */
	static final Map<String, Casa> CASAS = ler();

	private static final AttachmentType<List<Vista>> VISTAS = AttachmentRegistry.create(GaletocraftMod.id("casas_dos_mestres"), b -> b.persistent(Vista.CODEC.listOf()).copyOnDeath());

	private CasasDosMestres() {}

	private static Map<String, Casa> ler() {
		try (InputStream in = CasasDosMestres.class.getResourceAsStream("/galetocraft_dados/casas_dos_mestres.json")) {
			if (in == null)
				throw new IllegalStateException("casas_dos_mestres.json ausente");
			final Map<String, Casa> m = new LinkedHashMap<>();
			JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().asMap().forEach((slug, v) -> {
				final JsonObject o = v.getAsJsonObject();
				m.put(slug, new Casa(ponto(o.getAsJsonArray("assento")), ponto(o.getAsJsonArray("roda"))));
			});
			return Map.copyOf(m);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo casas_dos_mestres.json", e);
		}
	}

	private static BlockPos ponto(JsonArray a) {
		return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers())
				if ((s.getTickCount() + p.getId()) % 20 == 10 && !p.isSpectator() && p.isAlive() && p.level().dimension() == Level.OVERWORLD)
					olhar((ServerLevel) p.level(), p);
		});
		Lugares.fonte((p, saida) -> de(p).forEach(v -> saida.accept(new Lugar("casa_de_mestre", Level.OVERWORLD, v.onde(), Textos.t("casa_de_mestre.no_mapa", Textos.t("mestres.casa." + v.qual()), Mestres.nome(v.qual()))))));
	}

	/** As que este jogador já visitou. */
	static List<Vista> de(ServerPlayer p) {
		return p.getAttachedOrElse(VISTAS, List.of());
	}

	/** De quem é a casa que esta peça monta; null = não é casa de Mestre. */
	static @Nullable String daqui(Identifier peca) {
		return peca.getPath().startsWith(PECA) ? peca.getPath().substring(PECA.length()) : null;
	}

	private static @Nullable String deQuem(ServerLevel mundo, Structure s) {
		final Identifier id = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(s);
		return id != null && id.getPath().startsWith(NOME) ? id.getPath().substring(NOME.length()) : null;
	}

	/** Uma vez por segundo: as casas em volta desta pessoa ganham dono, e a que ela pisa entra no mapa dela. */
	private static void olhar(ServerLevel mundo, ServerPlayer p) {
		final ChunkPos aqui = p.chunkPosition();
		final Set<ChunkPos> vistas = new HashSet<>();
		for (int x = -PEDACOS; x <= PEDACOS; x++)
			for (int z = -PEDACOS; z <= PEDACOS; z++) {
				final ChunkPos pedaco = new ChunkPos(aqui.x + x, aqui.z + z);
				if (!mundo.hasChunk(pedaco.x, pedaco.z))
					continue;
				for (StructureStart s : mundo.structureManager().startsForStructure(pedaco, e -> deQuem(mundo, e) != null))
					if (s.isValid() && vistas.add(s.getChunkPos()) && s.getPieces().getFirst() instanceof PecaSolta peca)
						casa(mundo, p, s, peca, deQuem(mundo, s.getStructure()));
			}
	}

	private static void casa(ServerLevel mundo, ServerPlayer p, StructureStart s, PecaSolta peca, String slug) {
		final Casa c = CASAS.get(slug);
		if (c == null)
			return;
		final BlockPos assento = peca.noMundo(c.assento());
		if (assento.closerThan(p.blockPosition(), CHAMA))
			receber(mundo, slug, casa(peca, c));
		if (s.getBoundingBox().inflatedBy(3).isInside(p.blockPosition()))
			chegou(p, slug, assento);
	}

	private static MestreEntity.Casa casa(PecaSolta peca, Casa c) {
		final Direction frente = peca.getRotation().rotate(Direction.NORTH);
		return new MestreEntity.Casa(Vec3.atBottomCenterOf(peca.noMundo(c.assento())), frente.toYRot(), Vec3.atBottomCenterOf(peca.noMundo(c.roda())), frente.getOpposite().getUnitVec3());
	}

	/** O dono está em casa? Se não está, e nada o chamou para outro lugar aqui perto, aparece sentado no lugar dele. */
	static @Nullable MestreEntity receber(ServerLevel mundo, String slug, MestreEntity.Casa casa) {
		final BlockPos onde = BlockPos.containing(casa.assento());
		if (!mundo.isPositionEntityTicking(onde) || !mundo.areEntitiesLoaded(ChunkPos.asLong(onde)) || NoiteDosMestres.perto(mundo, casa.assento(), OUTRO)
				|| Mestres.convidadoPerto(mundo, casa.assento(), slug, OUTRO))
			return null;
		final MestreEntity m = Mestres.convidar(mundo, slug, casa.assento(), casa.giro());
		if (m != null)
			m.morar(casa);
		return m;
	}

	/** A pessoa entrou na casa deste Mestre: o nome do lugar na tela e o ponto no mapa. Devolve se ela nunca tinha estado nesta. */
	static boolean chegou(ServerPlayer p, String slug, BlockPos onde) {
		final List<Vista> antes = de(p);
		if (antes.stream().anyMatch(v -> v.onde().equals(onde)))
			return false;
		final boolean nova = antes.stream().noneMatch(v -> v.qual().equals(slug));
		final List<Vista> depois = new ArrayList<>(antes);
		depois.add(new Vista(slug, onde));
		if (depois.size() > 60) // a mais antiga sai do mapa; a de um Mestre que só tem uma, fica
			depois.remove(depois.stream().filter(v -> depois.stream().filter(o -> o.qual().equals(v.qual())).count() > 1).findFirst().orElse(depois.getFirst()));
		p.setAttached(VISTAS, List.copyOf(depois));
		Maravilhas.letreiro(p, Textos.t("mestres.casa." + slug).withStyle(ChatFormatting.GOLD), Textos.t("casa_de_mestre.mora", Mestres.nome(slug)));
		Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, nova ? NOVA : OUTRA));
		if (nova)
			Recados.guardar(p, Recados.Assunto.MESTRE, Textos.t("casa_de_mestre.recado", Textos.t("mestres.casa." + slug), Mestres.nome(slug)), onde);
		return true;
	}
}
