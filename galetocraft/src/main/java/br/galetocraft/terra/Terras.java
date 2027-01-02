package br.galetocraft.terra;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mato.Famosos;
import br.galetocraft.mato.vida.BrigaGoal;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.NiveisDoMato;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * As terras: pedaços do mapa em que uma espécie manda. No meio de cada uma há um terreiro com a estátua gigante dela ({@link TerraEstrutura})
 * e o chefe do bando, bem maior que os outros. Quem o vence faz amizade com a terra: ganha um prêmio e, a cada dia em que volta, um presente.
 * <p>
 * Onde fica cada terra sai só da semente do mundo: vale também para mundos de antes (sem a estátua onde o chão já existia).
 */
public final class Terras {
	private static final ResourceKey<StructureSet> CONJUNTO = ResourceKey.create(Registries.STRUCTURE_SET, GaletocraftMod.id("terras"));
	/** As vilas e os sítios tomam o lugar das vilas do Minecraft; as cidades são outro conjunto. De quantos pedaços para mais longe de cada uma nasce alguma coisa. */
	private static final ResourceKey<StructureSet> VILAS = BuiltinStructureSets.VILLAGES, CIDADES = ResourceKey.create(Registries.STRUCTURE_SET, GaletocraftMod.id("cidades"));
	private static final int DA_VILA = 8, DA_CIDADE = 10;
	/** O tamanho de uma terra, do meio até a beira, e de quão perto do meio se encontra o chefe. */
	public static final int RAIO = 128;
	private static final int DO_CHEFE = 56, LONGE = 128;
	/** O chefe é deste tamanho perto dos outros. */
	private static final double GRANDE = 1.6;
	private static final String CHEFE = "galetocraft_chefe_da_terra";
	/** Grãos da primeira vitória, das seguintes, do presente do dia e de quem expulsa um invasor. */
	private static final int PRIMEIRA = 50, DEPOIS = 15, PRESENTE = 10, DEFENDEU = 30, PENAS = 5;
	/** O invasor: um pouco menor que o chefe. Em um de cada tantos dias aparece um, e entre uma briga e outra eles tomam fôlego por tantos ticks. */
	private static final double INVASOR_GRANDE = 1.4;
	private static final String INVASOR = "galetocraft_invasor";
	private static final int UM_DIA_EM = 4, RESPIRO = 300, RESPIRO_MAIS = 200, GUARDA = 200;

	/** @param pedaco o pedaço do mundo do meio dela, que serve de nome; {@code centro} o chão no meio */
	public record Terra(ChunkPos pedaco, BlockPos centro, String especie) {
		String chave() {
			return this.pedaco.x + "," + this.pedaco.z;
		}

		double longe(BlockPos p) {
			return Math.hypot(p.getX() - this.centro.getX(), p.getZ() - this.centro.getZ());
		}
	}

	/** Uma terra que o jogador conhece. @param venceu o dia em que ele venceu o chefe pela última vez (−1: nunca); {@code presente} o do último presente */
	record Minha(String especie, BlockPos centro, long venceu, long presente) {
		static final Codec<Minha> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Minha::especie), BlockPos.CODEC.fieldOf("centro").forGetter(Minha::centro),
				Codec.LONG.optionalFieldOf("venceu", -1L).forGetter(Minha::venceu), Codec.LONG.optionalFieldOf("presente", -1L).forGetter(Minha::presente)).apply(i, Minha::new));

		boolean amiga() {
			return this.venceu >= 0;
		}
	}

	private static final Codec<Map<String, Minha>> CODEC = Codec.unboundedMap(Codec.STRING, Minha.CODEC);
	private static final AttachmentType<Map<String, Minha>> MINHAS = AttachmentRegistry.create(GaletocraftMod.id("terras"), b -> b.persistent(CODEC).copyOnDeath());
	/** No mundo de cima: o dia em que o invasor de cada terra foi expulso, e o dia em que o chefe dela caiu. Ele volta no dia seguinte. */
	private static final AttachmentType<Map<String, Long>> DEFENDIDA = AttachmentRegistry.create(GaletocraftMod.id("terras_defendidas"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)));
	private static final AttachmentType<Map<String, Long>> CAIU = AttachmentRegistry.create(GaletocraftMod.id("terras_chefes"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)));

	// só com o mundo aberto
	private static final Long2ObjectMap<Optional<Terra>> SABIDAS = new Long2ObjectOpenHashMap<>();
	private static final Map<UUID, String> ONDE = new HashMap<>();
	/** De que espécie é o invasor de cada terra. */
	private static final Map<String, String> INVASORES = new HashMap<>();
	/** Quando o chefe e o invasor de cada terra brigam de novo. */
	private static final Map<String, Long> DE_NOVO = new HashMap<>();
	/** A última briga de cada terra, para saber se eles se acharam; e até quando o chefe de uma terra invadida não prega o olho. */
	private static final Map<String, BrigaGoal.Briga> ULTIMA = new HashMap<>();
	private static final Map<UUID, Long> EM_GUARDA = new HashMap<>();

	private Terras() {}

	public static void registrar() {
		Tipos.registrar();
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers()))
				if ((s.getTickCount() + p.getId()) % 20 == 0)
					olhar(p);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			SABIDAS.clear();
			ONDE.clear();
			DE_NOVO.clear();
			INVASORES.clear();
			ULTIMA.clear();
			EM_GUARDA.clear();
		});
		ServerPlayerEvents.LEAVE.register(p -> ONDE.remove(p.getUUID())); // quem volta noutro dia, dentro dela, chega de novo
		EventosRinha.TERMINOU.register(Terras::terminou);
		Lugares.fonte((p, saida) -> p.getAttachedOrElse(MINHAS, Map.of()).values().forEach(m -> saida.accept(new Lugar("terra", Level.OVERWORLD, m.centro(),
				Textos.t(m.amiga() ? "terra.mapa.amiga" : "terra.nome", nome(m.especie()))))));
	}

	private static Component nome(String especie) {
		return Component.translatable("entity.galetocraft." + especie);
	}

	// ---------------------------------------------------------------- onde ficam

	/** A terra que nasceria com o meio neste pedaço do mundo: chão plano e seco, e alguém que more ali. Null se não nasce nenhuma. */
	static @Nullable Terra nasceria(ChunkGenerator ger, RandomState estado, LevelHeightAccessor mundo, long semente, ChunkPos pedaco) {
		final int x = pedaco.getMiddleBlockX(), z = pedaco.getMiddleBlockZ();
		// o clima primeiro, que é barato: lá no alto ele é sempre o do chão, nunca o de uma caverna
		final Holder<Biome> bioma = ger.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(mundo.getMaxY()), QuartPos.fromBlock(z), estado.sampler());
		final String quem = dono(bioma, RandomSource.create(semente ^ Mth.getSeed(pedaco.x, 24011813, pedaco.z)));
		if (quem == null)
			return null;
		final BlockPos chao = Chao.achar(ger, mundo, estado, x, z, 12, 16, false);
		return chao == null ? null : new Terra(pedaco, chao, quem);
	}

	/** Quem manda numa terra deste bioma: um dos que moram nele e chegam de visita, os comuns com mais chance. As primeiras formas vivem com as adultas. */
	private static @Nullable String dono(Holder<Biome> bioma, RandomSource sorte) {
		final List<String> podem = new ArrayList<>();
		for (String id : HabitatGaletos.quemMora(bioma)) {
			final Especie e = DadosGaletocraft.get().especie(id);
			if (e == null || e.primeiraForma())
				continue;
			for (int i = "Comum".equals(e.raridade()) ? 3 : "Raro".equals(e.raridade()) ? 2 : 1; i > 0; i--)
				podem.add(id);
		}
		return podem.isEmpty() ? null : podem.get(sorte.nextInt(podem.size()));
	}

	/** A terra em que este ponto está, ou null. */
	public static @Nullable Terra daqui(ServerLevel mundo, BlockPos onde) {
		if (mundo.dimension() != Level.OVERWORLD || !mundo.getServer().getWorldData().worldGenOptions().generateStructures())
			return null;
		final StructureSet conjunto = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(CONJUNTO);
		if (conjunto == null || !(conjunto.placement() instanceof RandomSpreadStructurePlacement lugar))
			return null;
		final int cx = Math.floorDiv(onde.getX() >> 4, lugar.spacing()), cz = Math.floorDiv(onde.getZ() >> 4, lugar.spacing());
		Terra melhor = null;
		for (int i = -1; i <= 1; i++)
			for (int j = -1; j <= 1; j++) {
				final Terra t = noQuadrado(mundo, lugar, cx + i, cz + j);
				if (t != null && t.longe(onde) <= RAIO && (melhor == null || t.longe(onde) < melhor.longe(onde)))
					melhor = t;
			}
		return melhor;
	}

	/** Este pedaço do mundo está a menos de cinco pedaços do meio de uma terra que pode nascer. */
	static boolean pertoDoMeio(net.minecraft.core.RegistryAccess registros, long semente, ChunkPos pedaco) {
		return pertoDe(CONJUNTO, registros, semente, pedaco, 5);
	}

	/** Daqui, uma construção destas cairia em cima de uma vila ou de uma cidade: a regra do Minecraft só sabe se afastar de um conjunto, e elas são dois. */
	static boolean pertoDeVila(net.minecraft.core.RegistryAccess registros, long semente, ChunkPos pedaco) {
		return pertoDe(VILAS, registros, semente, pedaco, DA_VILA) || pertoDe(CIDADES, registros, semente, pedaco, DA_CIDADE);
	}

	/** Este pedaço está a menos de tantos pedaços de um lugar onde pode nascer alguém deste conjunto. */
	static boolean pertoDe(ResourceKey<StructureSet> qual, net.minecraft.core.RegistryAccess registros, long semente, ChunkPos pedaco, int longe) {
		final StructureSet conjunto = registros.lookupOrThrow(Registries.STRUCTURE_SET).getValue(qual);
		if (conjunto == null || !(conjunto.placement() instanceof RandomSpreadStructurePlacement lugar))
			return false;
		for (int i = -1; i <= 1; i++)
			for (int j = -1; j <= 1; j++) {
				final ChunkPos meio = lugar.getPotentialStructureChunk(semente, pedaco.x + i * longe, pedaco.z + j * longe);
				if (meio.getChessboardDistance(pedaco) < longe)
					return true;
			}
		return false;
	}

	private static @Nullable Terra noQuadrado(ServerLevel mundo, RandomSpreadStructurePlacement lugar, int cx, int cz) {
		final long chave = ChunkPos.asLong(cx, cz);
		Optional<Terra> t = SABIDAS.get(chave);
		if (t == null) {
			final var fonte = mundo.getChunkSource();
			final ChunkPos pedaco = lugar.getPotentialStructureChunk(fonte.getGeneratorState().getLevelSeed(), cx * lugar.spacing(), cz * lugar.spacing());
			t = Optional.ofNullable(lugar.isStructureChunk(fonte.getGeneratorState(), pedaco.x, pedaco.z)
					&& (!pertoDeVila(mundo.registryAccess(), mundo.getSeed(), pedaco) || jaHavia(mundo, lugar, pedaco)) ? nasceria(fonte.getGenerator(), fonte.randomState(), mundo, mundo.getSeed(), pedaco) : null);
			SABIDAS.put(chave, t);
		}
		return t.orElse(null);
	}

	/** Perto de vila não nasce mais terra; a que já estava num mundo de antes continua lá: a estátua está de pé, ou alguém já venceu o chefe dela. */
	private static boolean jaHavia(ServerLevel mundo, RandomSpreadStructurePlacement lugar, ChunkPos pedaco) {
		final Structure ela = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(GaletocraftMod.id("terra"));
		return ela != null && mundo.structureManager().checkStructurePresence(pedaco, ela, lugar, false) != StructureCheckResult.START_NOT_PRESENT
				|| mundo.getServer().overworld().getAttachedOrElse(CAIU, Map.of()).containsKey(pedaco.x + "," + pedaco.z);
	}

	// ---------------------------------------------------------------- quem chega

	private static void olhar(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Terra t = p.isSpectator() || !p.isAlive() ? null : daqui(mundo, p.blockPosition());
		final String antes = t == null ? ONDE.remove(p.getUUID()) : ONDE.put(p.getUUID(), t.chave());
		if (t == null)
			return;
		if (!t.chave().equals(antes) && !GerenciadorRinhas.emRinha(p))
			entrou(p, t);
		if (t.longe(p.blockPosition()) < DO_CHEFE) {
			chefe(mundo, t);
			invasao(mundo, t);
		}
	}

	private static void entrou(ServerPlayer p, Terra t) {
		final Map<String, Minha> minhas = new HashMap<>(p.getAttachedOrElse(MINHAS, Map.of()));
		final Minha antes = minhas.get(t.chave());
		final long hoje = Dia.hoje((ServerLevel) p.level());
		final boolean presente = antes != null && antes.amiga() && antes.presente() < hoje;
		Maravilhas.letreiro(p, Textos.t("terra.nome", nome(t.especie())).withStyle(ChatFormatting.GOLD),
				Textos.t(antes == null || !antes.amiga() ? "terra.desafio" : presente ? "terra.presente" : "terra.amiga"));
		if (antes == null) {
			minhas.put(t.chave(), new Minha(t.especie(), t.centro(), -1, -1));
			Recados.guardar(p, Recados.Assunto.MATO, Textos.t("terra.recado", nome(t.especie())), t.centro());
		} else if (presente) {
			minhas.put(t.chave(), new Minha(antes.especie(), antes.centro(), antes.venceu(), hoje));
			Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, PRESENTE));
			Maravilhas.dar(p, new ItemStack(ModItens.ESPIGA_MEDIA));
		} else
			return;
		p.setAttached(MINHAS, Map.copyOf(minhas));
	}

	/** Quem chega de visita nesta terra: quase sempre um do dono dela. */
	public static @Nullable String mandaEm(ServerLevel mundo, BlockPos onde) {
		final Terra t = daqui(mundo, onde);
		return t == null ? null : t.especie();
	}

	// ---------------------------------------------------------------- o chefe

	public static boolean ehChefe(GaloEntity g) {
		return g.getTags().contains(CHEFE);
	}

	private static @Nullable GaloEntity achar(ServerLevel mundo, Terra t) {
		return mundo.getEntitiesOfClass(GaloEntity.class, AABB.ofSize(t.centro().getCenter(), LONGE * 2, 256, LONGE * 2), g -> ehChefe(g) && g.isAlive()).stream().findFirst().orElse(null);
	}

	/** Põe o chefe ao pé da estátua, se ele não está lá e se hoje ainda não caiu. */
	private static void chefe(ServerLevel mundo, Terra t) {
		final Map<String, Long> caiu = mundo.getServer().overworld().getAttachedOrElse(CAIU, Map.of());
		if (caiu.getOrDefault(t.chave(), -1L) >= Dia.hoje(mundo) || !mundo.isPositionEntityTicking(t.centro()) || achar(mundo, t) != null
				|| !Visitas.podeChegar(mundo))
			return;
		final RandomSource sorte = mundo.getRandom();
		for (int i = 0; i < 24; i++) {
			// à frente da estátua, que olha para o norte
			final double giro = Math.PI * 1.5 + (sorte.nextDouble() - 0.5) * (i < 12 ? 1.6 : Math.PI * 2), longe = 11 + sorte.nextInt(6);
			final int x = t.centro().getX() + (int) Math.round(Math.cos(giro) * longe), z = t.centro().getZ() + (int) Math.round(Math.sin(giro) * longe);
			final BlockPos onde = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(onde.getY() - t.centro().getY()) > 8 || !mundo.getFluidState(onde).isEmpty()
					|| !(BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(t.especie())).create(mundo, EntitySpawnReason.EVENT) instanceof GaloEntity g))
				continue;
			g.getAttribute(Attributes.SCALE).setBaseValue(GRANDE);
			g.snapTo(x + 0.5, onde.getY(), z + 0.5, 180, 0);
			g.refreshDimensions();
			if (!mundo.noCollision(g))
				continue;
			g.setYHeadRot(180);
			g.setYBodyRot(180);
			g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(onde), EntitySpawnReason.EVENT, null);
			g.individuo().definirNivel(nivelDoChefe(mundo, t));
			g.individuo().melhorarSangue(sorte);
			g.addTag(CHEFE);
			g.setHomeTo(t.centro(), 22);
			g.entrarNaTurma(g.getUUID());
			if (mundo.addFreshEntity(g)) {
				Famosos.batizar(mundo, g);
				Visitas.guarda(mundo, g, 3);
			}
			return;
		}
	}

	// ---------------------------------------------------------------- a invasão

	public static boolean ehInvasor(GaloEntity g) {
		return g.getTags().contains(INVASOR);
	}

	/** Está disputando uma terra? Quem é da noite não dorme de dia com a terra em jogo, nem quem é do dia à noite. */
	public static boolean emGuarda(GaloEntity g) {
		return ehInvasor(g) || ehChefe(g) && EM_GUARDA.getOrDefault(g.getUUID(), -1L) > g.level().getGameTime();
	}

	private static @Nullable GaloEntity invasor(ServerLevel mundo, Terra t) {
		return mundo.getEntitiesOfClass(GaloEntity.class, AABB.ofSize(t.centro().getCenter(), LONGE * 2, 256, LONGE * 2), g -> ehInvasor(g) && g.isAlive()).stream().findFirst().orElse(null);
	}

	/** Hoje alguém quer tomar esta terra? Todos os que passam por ela no mesmo dia veem o mesmo. */
	private static boolean diaDeInvasao(ServerLevel mundo, Terra t) {
		final long hoje = Dia.hoje(mundo);
		return mundo.getServer().overworld().getAttachedOrElse(DEFENDIDA, Map.of()).getOrDefault(t.chave(), -1L) < hoje
				&& RandomSource.create(mundo.getSeed() ^ Mth.getSeed(t.pedaco().x, (int) hoje, t.pedaco().z)).nextInt(UM_DIA_EM) == 0;
	}

	/** O chefe e o invasor brigam, param para respirar e brigam de novo, até alguém ajudar um dos lados ou o dia acabar. */
	private static void invasao(ServerLevel mundo, Terra t) {
		final GaloEntity chefe = achar(mundo, t);
		GaloEntity i = invasor(mundo, t);
		if (chefe == null || !diaDeInvasao(mundo, t)) {
			if (i != null && !i.emRinha() && !i.preso()) { // o chefe caiu, ou o dia acabou: ele vira um galeto como os outros
				i.removeTag(INVASOR);
				i.clearHome();
				i.addTag(Visitas.MARCA);
			}
			return;
		}
		if (i == null) {
			if (!chefe.emRinha() && Visitas.podeChegar(mundo))
				i = invadir(mundo, t, chefe);
			if (i == null)
				return;
			for (ServerPlayer p : mundo.players())
				if (t.longe(p.blockPosition()) < RAIO && !GerenciadorRinhas.emRinha(p))
					Maravilhas.letreiro(p, Textos.t("terra.invasao").withStyle(ChatFormatting.RED), Textos.t("terra.invasao.quem", Famosos.nome(p, i)));
		}
		INVASORES.put(t.chave(), i.especie());
		final long agora = mundo.getGameTime();
		EM_GUARDA.values().removeIf(v -> v <= agora);
		EM_GUARDA.put(chefe.getUUID(), agora + GUARDA);
		final BrigaGoal.Briga antes = ULTIMA.get(t.chave());
		if (antes != null && antes.acabou() && !antes.seEnfrentaram() && !chefe.emRinha() && !i.emRinha() && !i.preso()) {
			// não se acharam (uma pedra, a água ou a estátua no meio): o invasor aparece mais perto, e já tentam outra vez
			ULTIMA.remove(t.chave());
			DE_NOVO.remove(t.chave());
			perto(mundo, chefe, i);
		}
		if (chefe.brincadeira != null || i.brincadeira != null || agora < DE_NOVO.getOrDefault(t.chave(), 0L))
			return;
		final BrigaGoal.Briga b = BrigaGoal.travar(chefe, i, true);
		if (b == null)
			return;
		ULTIMA.put(t.chave(), b);
		DE_NOVO.put(t.chave(), agora + RESPIRO + mundo.getRandom().nextInt(RESPIRO_MAIS) + BrigaGoal.DURA);
	}

	/** Os que vêm de longe: quem é do mar não atravessa a terra seca para brigar. */
	private static List<String> deLonge(Terra t, java.util.Collection<String> quais) {
		return forasteiros(t, quais).stream().filter(id -> !br.galetocraft.entidade.Nado.sabe(id)).toList();
	}

	/** Destas espécies, as que podem querer a terra: adultas, de outra espécie, e nenhum Encantado. */
	private static List<String> forasteiros(Terra t, java.util.Collection<String> quais) {
		return quais.stream().distinct().filter(id -> {
			final Especie e = DadosGaletocraft.get().especie(id);
			return e != null && !e.primeiraForma() && !id.equals(t.especie()) && !br.galetocraft.dados.Regras.lendario(e.raridade());
		}).toList();
	}

	/** Quem pode vir tomar esta terra: um vizinho do mesmo bioma; se ali só mora o dono dela, alguém dos biomas em volta; se nem assim, de qualquer lugar. */
	private static List<String> quemInvade(ServerLevel mundo, Terra t) {
		List<String> podem = forasteiros(t, HabitatGaletos.quemMora(mundo.getBiome(t.centro().above())));
		for (int longe = 192; podem.isEmpty() && longe <= 768; longe *= 2) {
			final List<String> dali = new ArrayList<>();
			for (int i = 0; i < 8; i++) {
				final double giro = Math.PI / 4 * i;
				dali.addAll(HabitatGaletos.quemMora(mundo.getUncachedNoiseBiome(QuartPos.fromBlock(t.centro().getX() + (int) (Math.cos(giro) * longe)), QuartPos.fromBlock(mundo.getMaxY()),
						QuartPos.fromBlock(t.centro().getZ() + (int) (Math.sin(giro) * longe)))));
			}
			podem = deLonge(t, dali);
		}
		return podem.isEmpty() ? deLonge(t, HabitatGaletos.todosQueMoram()) : podem;
	}

	/** Põe na terra alguém de outra espécie, quase tão grande e tão forte quanto o chefe. */
	private static @Nullable GaloEntity invadir(ServerLevel mundo, Terra t, GaloEntity chefe) {
		final RandomSource sorte = mundo.getRandom();
		final List<String> podem = quemInvade(mundo, t);
		if (podem.isEmpty())
			return null;
		final String quem = podem.get(sorte.nextInt(podem.size()));
		if (!(BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(quem)).create(mundo, EntitySpawnReason.EVENT) instanceof GaloEntity g))
			return null;
		g.getAttribute(Attributes.SCALE).setBaseValue(INVASOR_GRANDE);
		if (!perto(mundo, chefe, g))
			return null;
		g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(g.blockPosition()), EntitySpawnReason.EVENT, null);
		g.individuo().definirNivel(chefe.individuo().nivel());
		g.addTag(INVASOR);
		g.setHomeTo(t.centro(), 22);
		if (!mundo.addFreshEntity(g))
			return null;
		Famosos.batizar(mundo, g);
		return g;
	}

	/** Põe este galeto a uns passos do chefe, num lugar de onde se chega a ele andando. Devolve se achou. */
	private static boolean perto(ServerLevel mundo, GaloEntity chefe, GaloEntity g) {
		final RandomSource sorte = mundo.getRandom();
		final double x0 = g.getX(), y0 = g.getY(), z0 = g.getZ();
		for (int k = 0; k < 32; k++) {
			final double giro = sorte.nextDouble() * Math.PI * 2, longe = 9 + sorte.nextInt(6);
			final int x = (int) Math.round(chefe.getX() + Math.cos(giro) * longe), z = (int) Math.round(chefe.getZ() + Math.sin(giro) * longe);
			final BlockPos onde = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(onde.getY() - chefe.getY()) > 4 || !mundo.getFluidState(onde).isEmpty())
				continue;
			final net.minecraft.world.level.pathfinder.Path anda = chefe.getNavigation().createPath(onde, 1);
			if (k < 24 && (anda == null || !anda.canReach())) // nas últimas vezes, qualquer lugar serve
				continue;
			g.snapTo(x + 0.5, onde.getY(), z + 0.5, sorte.nextFloat() * 360, 0);
			g.refreshDimensions();
			if (!mundo.noCollision(g))
				continue;
			return true;
		}
		g.snapTo(x0, y0, z0, g.getYRot(), 0);
		return false;
	}

	/** Expulsou o invasor: a terra agradece, e quem ainda não era amigo dela passa a ser. */
	private static void defendeu(ServerLevel mundo, ServerPlayer p, Terra t) {
		final long hoje = Dia.hoje(mundo);
		final Map<String, Long> d = new HashMap<>(mundo.getServer().overworld().getAttachedOrElse(DEFENDIDA, Map.of()));
		d.values().removeIf(v -> v < hoje);
		d.put(t.chave(), hoje);
		mundo.getServer().overworld().setAttached(DEFENDIDA, Map.copyOf(d));
		final Map<String, Minha> minhas = new HashMap<>(p.getAttachedOrElse(MINHAS, Map.of()));
		minhas.put(t.chave(), new Minha(t.especie(), t.centro(), hoje, hoje));
		p.setAttached(MINHAS, Map.copyOf(minhas));
		Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, DEFENDEU));
		Maravilhas.dar(p, new ItemStack(br.galetocraft.captura.PenaEspecial.PRIMEIRA.item(), PENAS));
		Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t("terra.defendeu", nome(t.especie())), ChatFormatting.GOLD, true, t.centro());
		final GaloEntity chefe = achar(mundo, t);
		if (chefe != null && chefe.brincadeira == null)
			chefe.comemorarVitoria();
	}

	/** Um pouco mais forte que o mais forte dali. */
	private static int nivelDoChefe(ServerLevel mundo, Terra t) {
		final Especie e = DadosGaletocraft.get().especie(t.especie());
		final boolean adulta = DadosGaletocraft.get().primeiraFormaDe(e) != e;
		return Math.max(adulta ? Evolucao.NIVEL + 2 : 1, Math.min(NiveisDoMato.tetoDa(e), NiveisDoMato.tetoDe(mundo, t.centro()) + 2));
	}

	private static void terminou(EventosRinha.Resultado r) {
		if (!r.noMato() || r.fim() != EventosRinha.Fim.VITORIA && r.fim() != EventosRinha.Fim.CAPTURA)
			return;
		final ServerPlayer p = r.jogador();
		final ServerLevel mundo = (ServerLevel) p.level();
		final Terra t = daqui(mundo, p.blockPosition());
		if (t == null)
			return;
		final String outro = INVASORES.get(t.chave());
		if (r.indomado() != null ? ehInvasor(r.indomado())
				: outro != null && t.longe(p.blockPosition()) < DO_CHEFE && r.adversarios().stream().anyMatch(e -> e.id().equals(outro)) && invasor(mundo, t) == null) {
			INVASORES.remove(t.chave());
			defendeu(mundo, p, t);
			return;
		}
		// quem foi capturado já não está no mundo: era o chefe se é da espécie, do tamanho dele e sumiu dali
		final boolean era = r.indomado() != null ? ehChefe(r.indomado())
				: t.longe(p.blockPosition()) < DO_CHEFE && r.adversarios().stream().anyMatch(e -> e.id().equals(t.especie())) && r.nivelAdv() == nivelDoChefe(mundo, t) && achar(mundo, t) == null;
		if (era)
			venceu(mundo, p, t);
	}

	/** A Pena pegou este galeto no mato, sem Rinha: se era o invasor ou o chefe daqui, vale como vencer. */
	public static void capturou(ServerPlayer p, GaloEntity g) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Terra t = ehInvasor(g) || ehChefe(g) ? daqui(mundo, g.blockPosition()) : null;
		if (t == null)
			return;
		if (ehInvasor(g)) {
			INVASORES.remove(t.chave());
			defendeu(mundo, p, t);
		} else
			venceu(mundo, p, t);
	}

	/** Venceu (ou capturou) o chefe: a terra vira amiga. */
	static void venceu(ServerLevel mundo, ServerPlayer p, Terra t) {
		final MinecraftServer s = mundo.getServer();
		final long hoje = Dia.hoje(mundo);
		final Map<String, Long> caiu = new HashMap<>(s.overworld().getAttachedOrElse(CAIU, Map.of()));
		caiu.values().removeIf(d -> d < hoje);
		caiu.put(t.chave(), hoje);
		s.overworld().setAttached(CAIU, Map.copyOf(caiu));
		final Map<String, Minha> minhas = new HashMap<>(p.getAttachedOrElse(MINHAS, Map.of()));
		final Minha antes = minhas.put(t.chave(), new Minha(t.especie(), t.centro(), hoje, hoje));
		p.setAttached(MINHAS, Map.copyOf(minhas));
		final boolean primeira = antes == null || !antes.amiga();
		Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, primeira ? PRIMEIRA : DEPOIS));
		if (primeira) {
			Maravilhas.dar(p, new ItemStack(br.galetocraft.captura.PenaEspecial.PRIMEIRA.item(), 5));
			final Especie dela = DadosGaletocraft.get().especie(t.especie());
			Maravilhas.dar(p, br.galetocraft.ninho.NinhoRegras.fazNinho(dela) ? br.galetocraft.ninho.OvoItem.com(br.galetocraft.ninho.Ovo.achado(dela, "minecraft:plains"), null)
					: new ItemStack(ModItens.ESPIGA_GRANDE));
			Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t("terra.venceu", nome(t.especie())), ChatFormatting.GOLD, true, t.centro());
		} else
			Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t("terra.venceu.outra"), ChatFormatting.GOLD, false, null);
	}

	/** Ele já pisou em alguma? */
	public static boolean conhece(ServerPlayer p) {
		return !p.getAttachedOrElse(MINHAS, Map.of()).isEmpty();
	}

	/** A terra mais perto deste ponto, das que ficam a uma caminhada boa; null = não há nenhuma. */
	public static @Nullable Terra maisPerto(ServerLevel mundo, BlockPos onde) {
		if (mundo.dimension() != Level.OVERWORLD || !mundo.getServer().getWorldData().worldGenOptions().generateStructures())
			return null;
		return emVolta(mundo, onde, 3).stream().filter(java.util.Objects::nonNull).min(java.util.Comparator.comparingDouble(t -> t.longe(onde))).orElse(null);
	}

	/** As terras dos quadrados em volta de um ponto, com null onde não nasce nenhuma. */
	static List<Terra> emVolta(ServerLevel mundo, BlockPos onde, int quadrados) {
		final List<Terra> todas = new ArrayList<>();
		final StructureSet conjunto = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(CONJUNTO);
		if (conjunto != null && conjunto.placement() instanceof RandomSpreadStructurePlacement lugar)
			for (int i = -quadrados; i <= quadrados; i++)
				for (int j = -quadrados; j <= quadrados; j++)
					todas.add(noQuadrado(mundo, lugar, Math.floorDiv(onde.getX() >> 4, lugar.spacing()) + i, Math.floorDiv(onde.getZ() >> 4, lugar.spacing()) + j));
		return todas;
	}

	static @Nullable GaloEntity chefeDaqui(ServerLevel mundo, Terra t) {
		return achar(mundo, t);
	}

	static boolean amigo(ServerPlayer p, Terra t) {
		final Minha m = p.getAttachedOrElse(MINHAS, Map.of()).get(t.chave());
		return m != null && m.amiga();
	}

	/** Para as provas: hoje há invasão nesta terra. */
	static boolean testeInvadir(ServerLevel mundo, Terra t) {
		final GaloEntity chefe = achar(mundo, t);
		if (chefe == null)
			return false;
		for (int d = 0; d < 40 && !diaDeInvasao(mundo, t); d++)
			mundo.getServer().overworld().setDayTime(mundo.getServer().overworld().getDayTime() + 24000);
		return diaDeInvasao(mundo, t);
	}

	/** Só para as provas: este invasor some, e o próximo pode chegar já. */
	static void testeOutraInvasao(ServerLevel mundo, Terra t) {
		final GaloEntity i = invasor(mundo, t);
		if (i != null)
			i.discard();
		DE_NOVO.remove(t.chave());
		ULTIMA.remove(t.chave());
	}

	static @Nullable GaloEntity invasorDaqui(ServerLevel mundo, Terra t) {
		return invasor(mundo, t);
	}
}
