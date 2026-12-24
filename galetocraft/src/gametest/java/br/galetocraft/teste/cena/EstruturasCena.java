package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import br.galetocraft.mundo.SemBichos;
import br.galetocraft.spawn.Visitas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.PlaceCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;

/**
 * Furos na exclusão dos bichos: põe no mundo todas as estruturas que trariam criatura (cabana de bruxa, monumento, mansão,
 * vila, posto, iglu, cidade do Fim, fortaleza, bastião, câmara de provas...), fica do lado dos geradores delas e deixa a
 * noite correr com o surgimento de criaturas ligado. Nenhum bicho, nenhuma exceção, nenhum aviso repetido no registro.
 */
public final class EstruturasCena implements CenaNoJogo {
	/** Tudo o que foi para o registro de WARN para cima: texto (sem números) → vezes. */
	private static final Map<String, Integer> AVISOS = new ConcurrentHashMap<>();
	private static final List<String> EXCECOES = java.util.Collections.synchronizedList(new ArrayList<>());
	private static boolean escutando;

	/** Estrutura → até quantos pedaços do mundo ela alcança para cada lado. As que pedem chão alto vão no teto do Nether. */
	private static final Map<String, Integer> NA_PLANICIE = new LinkedHashMap<>(), NO_NETHER = new LinkedHashMap<>();
	static {
		for (String e : List.of("swamp_hut", "igloo", "desert_pyramid", "jungle_pyramid", "buried_treasure", "ocean_ruin_cold", "ocean_ruin_warm", "shipwreck", "shipwreck_beached", "ruined_portal"))
			NA_PLANICIE.put(e, 4);
		for (String e : List.of("monument", "pillager_outpost", "trail_ruins"))
			NA_PLANICIE.put(e, 6);
		for (String e : List.of("mineshaft", "stronghold", "trial_chambers", "ancient_city", "village_desert", "village_savanna", "village_snowy", "village_taiga", "village_plains"))
			NA_PLANICIE.put(e, 7);
		for (String e : List.of("mansion", "end_city", "bastion_remnant", "fortress"))
			NO_NETHER.put(e, 7);
	}

	private static void escutar() {
		if (escutando)
			return;
		escutando = true;
		final AbstractAppender ouvido = new AbstractAppender("ouvido_da_cena", null, null, true, Property.EMPTY_ARRAY) {
			@Override
			public void append(LogEvent e) {
				if (!e.getLevel().isMoreSpecificThan(Level.WARN))
					return;
				final String texto = e.getMessage().getFormattedMessage();
				// a cena corre com o relógio de propósito; e montar por comando num pedaço já pronto do mundo rende este aviso
				// do próprio Minecraft, com ou sem o mod (na geração de verdade, não)
				if (texto.contains("Can't keep up") || texto.startsWith("Trying to mark a block for PostProcessing"))
					return;
				// de tempos em tempos o jogo busca a chave dos servidores da Mojang, e uma máquina de teste sem internet não os alcança
				if (texto.startsWith("Failed to request yggdrasil public key"))
					return;
				AVISOS.merge(e.getLoggerName().replaceAll(".*\\.", "") + ": " + texto.replaceAll("-?\\d+", "#"), 1, Integer::sum);
				if (e.getThrown() != null)
					EXCECOES.add(texto + " | " + e.getThrown());
			}
		};
		ouvido.start();
		((Logger) LogManager.getRootLogger()).addAppender(ouvido);
	}

	@Override
	public void rodar(Palco palco) {
		escutar();
		AVISOS.clear();
		EXCECOES.clear();
		Relogio.comandos(palco, "difficulty hard", "gamerule spawn_mobs true", "gamerule galetocraft:visitas_por_jogador 0", "time set midnight", "gamerule advance_time true", "gamemode survival @p",
				"gamerule keep_inventory true", "effect give @p resistance infinite 10 true", "effect give @p fire_resistance infinite 0 true", "effect give @p water_breathing infinite 0 true");
		palco.conferir(palco.noServidor(p -> escutouOTeste()), "a cena ouve o registro do jogo");
		int x = 1200;
		for (Map.Entry<String, Integer> e : NA_PLANICIE.entrySet()) {
			visitar(palco, "minecraft:overworld", e.getKey(), e.getValue(), new BlockPos(x, -60, 0));
			x += 400;
		}
		// as nossas vêm do registro: um estilo novo de vila entra aqui sozinho
		for (String e : palco.noServidor(p -> p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).keySet().stream().filter(k -> k.getNamespace().equals("galetocraft")).map(Identifier::toString).sorted().toList())) {
			visitar(palco, "minecraft:overworld", e, 7, new BlockPos(x, -60, 0));
			x += 400;
		}
		x = 0;
		for (Map.Entry<String, Integer> e : NO_NETHER.entrySet()) {
			visitar(palco, "minecraft:the_nether", e.getKey(), e.getValue(), new BlockPos(x, 60, 0));
			x += 300;
		}
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(40);
		oResto(palco);

		palco.log("avisos no registro: " + (AVISOS.isEmpty() ? "nenhum" : AVISOS));
		palco.conferirIgual(List.of(), List.copyOf(EXCECOES), "exceções no registro");
		palco.conferirIgual(List.of(), AVISOS.entrySet().stream().filter(a -> a.getValue() > 3).map(Object::toString).toList(), "avisos que se repetem");
		Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule galetocraft:visitas_por_jogador 10", "gamerule advance_time false", "gamerule keep_inventory false", "difficulty normal", "effect clear @p");
	}

	private static boolean escutouOTeste() {
		br.galetocraft.GaletocraftMod.LOGGER.warn("aviso de teste da cena");
		final boolean ouviu = AVISOS.keySet().stream().anyMatch(a -> a.contains("aviso de teste da cena"));
		AVISOS.clear();
		return ouviu;
	}

	/** Põe a estrutura, registra o começo dela (como a geração do mundo faz), anda até os geradores e deixa a noite correr. */
	private static void visitar(Palco palco, String mundo, String estrutura, int pedacos, BlockPos onde) {
		final ChunkPos centro = new ChunkPos(onde);
		palco.comando("execute in " + mundo + " run tp @p " + onde.getX() + ".5 " + (onde.getY() + 70) + " " + onde.getZ() + ".5");
		palco.comando("effect give @p slow_falling infinite 0 true");
		palco.comando("execute in " + mundo + " run forceload add " + (centro.getMinBlockX() - pedacos * 16) + " " + (centro.getMinBlockZ() - pedacos * 16) + " " + (centro.getMinBlockX() + pedacos * 16) + " "
				+ (centro.getMinBlockZ() + pedacos * 16));
		final boolean carregou = palco.esperarAte(1500, () -> palco.noServidor(p -> {
			for (int cx = -pedacos; cx <= pedacos; cx++)
				for (int cz = -pedacos; cz <= pedacos; cz++)
					if (!((ServerLevel) p.level()).isLoaded(new ChunkPos(centro.x + cx, centro.z + cz).getWorldPosition()))
						return false;
			return true;
		}));
		final String deu = !carregou ? "o mundo não carregou" : palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final Holder.Reference<Structure> e = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(estrutura)));
			if (estrutura.equals("monument")) {
				monumento(m, e.value(), centro);
				return "";
			}
			for (int tentativa = 0; tentativa < 6; tentativa++)
				try {
					PlaceCommand.placeStructure(m.getServer().createCommandSourceStack().withLevel(m).withSuppressedOutput(), e, onde.offset(tentativa * 16, 0, 0));
					registrar(m, e, new ChunkPos(onde.offset(tentativa * 16, 0, 0)));
					return "";
				} catch (CommandSyntaxException erro) {
					if (tentativa == 5)
						return erro.getMessage();
				}
			return "";
		});
		palco.conferir(deu.isEmpty(), "estrutura " + estrutura + (deu.isEmpty() ? "" : ": " + deu));
		// ao lado de cada tipo de gerador que ela tem, e no meio dela
		final List<BlockPos> pontos = palco.noServidor(p -> geradores((ServerLevel) p.level(), centro, pedacos));
		if (pontos.isEmpty())
			pontos.add(palco.noServidor(p -> p.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, onde)));
		final StringBuilder visto = new StringBuilder();
		for (BlockPos b : pontos) {
			palco.comando("execute in " + mundo + " run tp @p " + (b.getX() + 0.5) + " " + (b.getY() + 1) + " " + (b.getZ() + 0.5));
			palco.esperar(2);
			Relogio.acelerar(palco, 260);
			final String bloco = palco.noServidor(p -> p.level().getBlockState(b).toString());
			visto.append(bloco).append(' ');
		}
		final List<String> bichos = bichos(palco);
		palco.conferirIgual(List.of(), bichos, "bichos em " + estrutura);
		palco.conferirIgual(0, palco.noServidor(p -> marcas((ServerLevel) p.level(), centro, pedacos)), "blocos de montagem esquecidos em " + estrutura);
		if (estrutura.equals("ancient_city"))
			gritador(palco, centro, pedacos);
		palco.log(estrutura + ": " + visto);
		if (estrutura.equals("trial_chambers"))
			palco.conferir(visto.toString().contains("trial_spawner_state=inactive"), "o gerador da câmara de provas se apaga");
		if (List.of("swamp_hut", "village_plains", "monument").contains(estrutura)) {
			palco.comando("time set noon");
			palco.fazerNoServidor(p -> {
				final BlockPos alto = p.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, onde.offset(-18, 0, -22));
				p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
				p.teleportTo(alto.getX(), alto.getY() + 14, alto.getZ());
				p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, onde.getCenter().add(8, 0, 8));
			});
			palco.esperar(30);
			palco.foto(estrutura);
			Relogio.comandos(palco, "gamemode survival @p", "time set midnight");
		}
		if (estrutura.equals("village_plains")) {
			// a noite inteira numa vila, do lado de fora das casas
			palco.fazerNoServidor(p -> {
				final BlockPos chao = p.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, onde.offset(6, 0, 6));
				p.teleportTo(chao.getX() + 0.5, chao.getY(), chao.getZ() + 0.5);
			});
			// quem não dorme há dias chama fantasma, e a maldição chama invasão: aqui não vem ninguém
			palco.fazerNoServidor(p -> p.getStats().setValue(p, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), 200_000));
			palco.comando("effect give @p bad_omen infinite 0 true");
			final long antes = System.nanoTime();
			Relogio.acelerar(palco, 1000);
			palco.log("mil ticks de noite na vila em " + (System.nanoTime() - antes) / 1_000_000 + " ms");
			palco.conferirIgual(List.of(), bichos(palco), "mil ticks de noite na vila: bichos");
			palco.conferir(palco.noServidor(p -> !((ServerLevel) p.level()).isRaided(p.blockPosition())), "maldição na vila: nenhuma invasão");
			palco.comando("effect clear @p bad_omen");
			// e agora com visitas: os galetos chegam à vila
			palco.comando("gamerule galetocraft:visitas_por_jogador 10");
			Relogio.acelerar(palco, 1200);
			palco.log("visitas na vila: " + palco.noServidor(p -> Visitas.doJogador(p).stream().map(g -> g.especie() + " a " + (int) g.distanceTo(p)).toList()));
			palco.conferir(palco.noServidor(p -> !Visitas.doJogador(p).isEmpty()), "os galetos visitam a vila vazia");
			palco.comando("gamerule galetocraft:visitas_por_jogador 0");
			palco.fazerNoServidor(p -> Palco.galetos(p).forEach(Entity::discard));
		}
		palco.comando("execute in " + mundo + " run forceload remove all");
	}

	/** O monumento só aceita o fundo do mar da geração: aqui ele é montado peça por peça, com os guardiões-mestres dele. */
	private static void monumento(ServerLevel m, Structure tipo, ChunkPos onde) {
		final StructurePiecesBuilder pecas = new StructurePiecesBuilder();
		pecas.addPiece(new OceanMonumentPieces.MonumentBuilding(m.getRandom(), onde.getMinBlockX() - 29, onde.getMinBlockZ() - 29, Direction.NORTH));
		final StructureStart comeco = new StructureStart(tipo, onde, 0, pecas.build());
		final BoundingBox caixa = comeco.getBoundingBox();
		ChunkPos.rangeClosed(new ChunkPos(SectionPos.blockToSectionCoord(caixa.minX()), SectionPos.blockToSectionCoord(caixa.minZ())),
				new ChunkPos(SectionPos.blockToSectionCoord(caixa.maxX()), SectionPos.blockToSectionCoord(caixa.maxZ()))).forEach(c -> comeco.placeInChunk(m, m.structureManager(),
						m.getChunkSource().getGenerator(), m.getRandom(), new BoundingBox(c.getMinBlockX(), m.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), m.getMaxY() + 1, c.getMaxBlockZ()), c));
		registrar(m, tipo, comeco, onde);
	}

	/** A estrutura passa a valer para o jogo: é assim que a fortaleza e a cabana pedem os bichos delas. */
	static void registrar(ServerLevel m, Holder.Reference<Structure> e, ChunkPos onde) {
		final StructureStart comeco = comeco(m, e, onde);
		if (comeco.isValid())
			registrar(m, e.value(), comeco, onde);
	}

	/** As peças que o jogo escolheria para esta construção aqui, ainda fora do mundo. */
	static StructureStart comeco(ServerLevel m, Holder.Reference<Structure> e, ChunkPos onde) {
		final var fonte = m.getChunkSource();
		return e.value().generate(e, m.dimension(), m.registryAccess(), fonte.getGenerator(), fonte.getGenerator().getBiomeSource(), fonte.randomState(), m.getStructureManager(), m.getSeed(), onde, 0, m, b -> true);
	}

	private static void registrar(ServerLevel m, Structure tipo, StructureStart comeco, ChunkPos onde) {
		m.getChunk(onde.x, onde.z).setStartForStructure(tipo, comeco);
		final BoundingBox caixa = comeco.getBoundingBox();
		for (int cx = SectionPos.blockToSectionCoord(caixa.minX()); cx <= SectionPos.blockToSectionCoord(caixa.maxX()); cx++)
			for (int cz = SectionPos.blockToSectionCoord(caixa.minZ()); cz <= SectionPos.blockToSectionCoord(caixa.maxZ()); cz++)
				if (m.hasChunk(cx, cz))
					m.getChunk(cx, cz).addReferenceForStructure(tipo, onde.toLong());
	}

	/** Um gerador comum, um de câmara de provas e uma colmeia, se houver. */
	private static List<BlockPos> geradores(ServerLevel m, ChunkPos centro, int pedacos) {
		final Map<Class<?>, BlockPos> um = new LinkedHashMap<>();
		for (int cx = -pedacos; cx <= pedacos; cx++)
			for (int cz = -pedacos; cz <= pedacos; cz++)
				for (BlockEntity b : m.getChunk(centro.x + cx, centro.z + cz).getBlockEntities().values())
					if (b instanceof SpawnerBlockEntity || b instanceof TrialSpawnerBlockEntity || b instanceof BeehiveBlockEntity)
						um.putIfAbsent(b.getClass(), b.getBlockPos());
		return new ArrayList<>(um.values());
	}

	/** Pedaços das estruturas que o jogo troca por um bicho ou um baú na hora de montar: nenhum pode sobrar à vista. */
	static int marcas(ServerLevel m, ChunkPos centro, int pedacos) {
		final int[] sobram = {0};
		for (int cx = -pedacos; cx <= pedacos; cx++)
			for (int cz = -pedacos; cz <= pedacos; cz++)
				for (LevelChunkSection s : m.getChunk(centro.x + cx, centro.z + cz).getSections())
					if (s.maybeHas(EstruturasCena::marca))
						s.getStates().count((b, quantos) -> sobram[0] += marca(b) ? quantos : 0);
		return sobram[0];
	}

	private static boolean marca(BlockState b) {
		return b.is(Blocks.STRUCTURE_BLOCK) || b.is(Blocks.JIGSAW);
	}

	/** Quatro gritos na cidade antiga: seria a hora do Guardião. */
	private static void gritador(Palco palco, ChunkPos centro, int pedacos) {
		final BlockPos onde = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			for (int cx = -pedacos; cx <= pedacos; cx++)
				for (int cz = -pedacos; cz <= pedacos; cz++)
					for (BlockEntity b : m.getChunk(centro.x + cx, centro.z + cz).getBlockEntities().values())
						if (b instanceof SculkShriekerBlockEntity && b.getBlockState().getValue(SculkShriekerBlock.CAN_SUMMON))
							return b.getBlockPos();
			return null;
		});
		palco.conferir(onde != null, "a cidade antiga tem um gritador");
		if (onde == null)
			return;
		palco.fazerNoServidor(p -> p.teleportTo(onde.getX() + 0.5, onde.getY() + 1, onde.getZ() + 0.5));
		boolean escureceu = false;
		for (int grito = 0; grito < 5; grito++) {
			palco.fazerNoServidor(p -> ((SculkShriekerBlockEntity) p.level().getBlockEntity(onde)).tryShriek((ServerLevel) p.level(), p));
			Relogio.acelerar(palco, 120);
			escureceu |= palco.noServidor(p -> p.hasEffect(MobEffects.DARKNESS));
			Relogio.acelerar(palco, 120);
		}
		palco.conferir(escureceu, "o gritador gritou de verdade: a tela escurece");
		palco.conferirIgual(List.of(), bichos(palco), "bichos depois de cinco gritos");
	}

	/** Colmeia de mundo antigo com uma abelha de estimação, golem, ovos e o que mais daria vida. */
	private static void oResto(Palco palco) {
		palco.comando("time set noon");
		palco.comando("setblock 3 -60 3 minecraft:bee_nest[facing=south]{bees:[{entity_data:{id:\"minecraft:bee\",CustomName:\"Mel\"},min_ticks_in_hive:5,ticks_in_hive:0},{entity_data:{id:\"minecraft:bee\"},min_ticks_in_hive:5,ticks_in_hive:0}]}");
		palco.esperar(3);
		Relogio.acelerar(palco, 400);
		palco.conferirIgual(0, palco.noServidor(p -> ((BeehiveBlockEntity) p.level().getBlockEntity(new BlockPos(3, -60, 3))).getOccupantCount()), "a colmeia de mundo antigo se esvazia");
		palco.conferirIgual(1L, palco.noServidor(p -> {
			try (var l = java.nio.file.Files.lines(p.level().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("galetocraft_bichos_guardados.txt"))) {
				return l.filter(s -> s.contains("Mel")).count();
			} catch (java.io.IOException e) {
				return 0L;
			}
		}), "a abelha com nome foi guardada no arquivo uma vez só");
		palco.conferirIgual(List.of(), bichos(palco), "bichos no fim de tudo");
		palco.comando("setblock 3 -60 3 air");
	}

	/** Todo bicho do Minecraft vivo em qualquer dimensão. */
	private static List<String> bichos(Palco palco) {
		return palco.noServidor(p -> {
			final List<String> l = new ArrayList<>();
			p.level().getServer().getAllLevels().forEach(m -> m.getAllEntities().forEach(e -> {
				// de propósito, sem perguntar ao mod quais são os bichos: um esquecido na lista dele apareceria aqui
				if (e instanceof Mob && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("minecraft"))
					l.add(e.getType() + " " + e.blockPosition().toShortString());
			}));
			return l;
		});
	}
}
