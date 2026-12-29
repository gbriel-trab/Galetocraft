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
	/** O tamanho de uma terra, do meio até a beira, e de quão perto do meio se encontra o chefe. */
	public static final int RAIO = 128;
	private static final int DO_CHEFE = 56, LONGE = 128;
	/** O chefe é deste tamanho perto dos outros. */
	private static final double GRANDE = 1.6;
	private static final String CHEFE = "galetocraft_chefe_da_terra";
	/** Grãos da primeira vitória, das seguintes e do presente do dia. */
	private static final int PRIMEIRA = 50, DEPOIS = 15, PRESENTE = 10;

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
	/** No mundo de cima: o dia em que o chefe de cada terra caiu. Ele volta no dia seguinte. */
	private static final AttachmentType<Map<String, Long>> CAIU = AttachmentRegistry.create(GaletocraftMod.id("terras_chefes"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)));

	// só com o mundo aberto
	private static final Long2ObjectMap<Optional<Terra>> SABIDAS = new Long2ObjectOpenHashMap<>();
	private static final Map<UUID, String> ONDE = new HashMap<>();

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
		});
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
					? nasceria(fonte.getGenerator(), fonte.randomState(), mundo, mundo.getSeed(), pedaco) : null);
			SABIDAS.put(chave, t);
		}
		return t.orElse(null);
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
		if (t.longe(p.blockPosition()) < DO_CHEFE)
			chefe(mundo, t);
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
			if (mundo.addFreshEntity(g))
				Visitas.guarda(mundo, g, 3);
			return;
		}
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
		// quem foi capturado já não está no mundo: era o chefe se é da espécie, do tamanho dele e sumiu dali
		final boolean era = r.indomado() != null ? ehChefe(r.indomado())
				: t.longe(p.blockPosition()) < DO_CHEFE && r.adversarios().stream().anyMatch(e -> e.id().equals(t.especie())) && r.nivelAdv() == nivelDoChefe(mundo, t) && achar(mundo, t) == null;
		if (era)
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
}
