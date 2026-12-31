package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.chefe.RuinasRegras.Ruina;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Roda;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Premios;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Ô de casa!: galetos morando no templo do deserto, na mansão da mata, no navio encalhado e na torre de vigia ({@link RuinasRegras}). Nada é
 * construído nem quebrado. Quando chega um pedaço do mundo com uma destas construções, ela fica anotada; quando alguém se aproxima, o jogo
 * escolhe um chão bom do lado de fora, e é nesse terreiro que o dono e os moradores ficam. Tocar em qualquer um deles, ou lançar um galeto, é
 * bater palma na porta: são cinco lutas seguidas, o Vigor não volta entre elas e a última é com o dono.
 */
public final class Ruinas implements ChefeNoMundo {
	public static final String TIPO = "ruina";
	private static final RuinasRegras N = RuinasRegras.N;
	/** Até aqui do meio do terreiro dá para falar com eles, e daqui eles reparam em quem chega. */
	private static final double ALCANCE = 16, REPARA = 13;
	/** Quantos cantos se olham por segundo atrás de um terreiro, a folga em volta de cada um, e quantos ticks até procurar tudo de novo. */
	private static final int CANTOS = 40, FOLGA = 3, OUTRA_VEZ = 1200, PASSO = 6;
	/** O maior desnível entre o terreiro e o pé da parede mais perto dele. */
	private static final int DEGRAU = 14;
	private static final List<String> QUALQUER = List.of("#minecraft:is_overworld");

	/**
	 * Uma construção deste mundo com galeto morando.
	 *
	 * @param chave    o pedaço do mundo em que ela começa: é o nome dela
	 * @param porta    o ponto, do lado de fora, diante do que ela tem de porta
	 * @param terreiro o meio do chão escolhido para as lutas, depois que alguém chegou perto
	 */
	record Lugar(long chave, String ruina, BoundingBox caixa, BlockPos porta, Optional<BlockPos> terreiro) {
		static final Codec<Lugar> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("chave").forGetter(Lugar::chave), Codec.STRING.fieldOf("ruina").forGetter(Lugar::ruina),
				BoundingBox.CODEC.fieldOf("caixa").forGetter(Lugar::caixa), BlockPos.CODEC.fieldOf("porta").forGetter(Lugar::porta),
				BlockPos.CODEC.optionalFieldOf("terreiro").forGetter(Lugar::terreiro)).apply(i, Lugar::new));

		BlockPos aqui() {
			return terreiro.orElse(porta);
		}

		/** A quantos blocos, no plano, este ponto está da construção (0 = dentro). */
		double longe(double x, double z) {
			return Math.hypot(Math.max(0, Math.max(caixa.minX() - x, x - caixa.maxX() - 1)), Math.max(0, Math.max(caixa.minZ() - z, z - caixa.maxZ() - 1)));
		}
	}

	/**
	 * Uma visita no meio: em que luta ela está, quem foi, com quanto Vigor cada um saiu da última e o que já comeram.
	 *
	 * @param dia o de hoje: quem dorme começa de novo no dia seguinte
	 */
	public record Visita(long lugar, long dia, int passo, List<UUID> vao, Map<UUID, Integer> vigor, List<String> comeu) {
		static final Codec<Visita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("lugar").forGetter(Visita::lugar), Codec.LONG.fieldOf("dia").forGetter(Visita::dia),
				Codec.INT.optionalFieldOf("passo", 0).forGetter(Visita::passo), UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("vao", List.of()).forGetter(Visita::vao),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("vigor", Map.of()).forGetter(Visita::vigor),
				Codec.STRING.listOf().optionalFieldOf("comeu", List.of()).forGetter(Visita::comeu)).apply(i, Visita::new));

		boolean comecou() {
			return !vao.isEmpty();
		}
	}

	/**
	 * O que cada pessoa sabe e fez.
	 *
	 * @param conhece as ruínas que estão no mapa dela
	 * @param venceu  as ruínas ("templo") cujo dono ela já venceu
	 * @param dia     o dia de {@code hoje}
	 * @param hoje    quantos passos de cada lugar já deram XP neste dia
	 */
	record Livro(List<Long> conhece, List<String> venceu, long dia, Map<String, Integer> hoje, Optional<Visita> visita) {
		static final Codec<Livro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.listOf().optionalFieldOf("conhece", List.of()).forGetter(Livro::conhece),
				Codec.STRING.listOf().optionalFieldOf("venceu", List.of()).forGetter(Livro::venceu), Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Livro::dia),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("hoje", Map.of()).forGetter(Livro::hoje),
				Visita.CODEC.optionalFieldOf("visita").forGetter(Livro::visita)).apply(i, Livro::new));
		static final Livro VAZIO = new Livro(List.of(), List.of(), 0, Map.of(), Optional.empty());

		Livro com(Optional<Visita> v) {
			return new Livro(conhece, venceu, dia, hoje, v);
		}

		/** Até que passo deste lugar já se ganhou XP neste dia. */
		int pagos(long lugar, long agora) {
			return dia == agora ? hoje.getOrDefault(Long.toString(lugar), 0) : 0;
		}

		Livro pagou(long lugar, long agora, int passos) {
			final Map<String, Integer> m = new HashMap<>(dia == agora ? hoje : Map.of());
			m.merge(Long.toString(lugar), passos, Math::max);
			return new Livro(conhece, venceu, agora, Map.copyOf(m), visita);
		}
	}

	/** No mundo de cima. */
	private static final AttachmentType<List<Lugar>> LUGARES = AttachmentRegistry.create(GaletocraftMod.id("ruinas"), b -> b.persistent(Lugar.CODEC.listOf()));
	private static final AttachmentType<Livro> LIVRO = AttachmentRegistry.create(GaletocraftMod.id("ruinas_visitadas"), b -> b.persistent(Livro.CODEC).copyOnDeath());

	/** Os corpos de um terreiro, enquanto há alguém por perto. */
	private static final class Quintal {
		final Presenca[] corpos = Stream.generate(Presenca::new).limit(1 + N.passeiam()).toArray(Presenca[]::new);
		long periodo;
		/** Quem luta ali agora: o terreiro é um só. */
		@Nullable UUID luta;
		/** O próximo canto a olhar atrás de um chão, e o tick em que a procura recomeça. */
		int canto;
		long tentar;

		void recolher() {
			for (Presenca c : corpos)
				c.tirar();
		}
	}

	// só com o mundo aberto
	private static final List<Lugar> CHEGARAM = new ArrayList<>();
	private static final Map<Long, Quintal> QUINTAIS = new HashMap<>();
	/** De quem a luta acabou, e a tela espera a cena do fim para voltar. */
	private static final Map<UUID, Long> VOLTA_A_TELA = new HashMap<>();
	private static final Map<Long, Set<UUID>> VIU = new HashMap<>();

	private Ruinas() {}

	/**
	 * Servidor → cliente: a porta da ruína.
	 *
	 * @param atendem quem pode sair agora: dois moradores, ou só o dono
	 * @param vao     quem está na visita (vazio = ainda se escolhe), e com quanto Vigor
	 * @param semXp   este passo já deu XP hoje
	 * @param sozinha a porta se abre de novo depois de uma luta, sem ninguém ter batido
	 */
	public record Abrir(long lugar, String ruina, BlockPos terreiro, int passo, List<String> atendem, List<UUID> vao, List<Integer> vigor, List<String> comeu, boolean venceu, boolean semXp,
			boolean sozinha)
			implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("ruina_abrir"));
		private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> TEXTOS = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.of((b, a) -> {
			b.writeLong(a.lugar());
			b.writeUtf(a.ruina());
			b.writeBlockPos(a.terreiro());
			b.writeVarInt(a.passo());
			TEXTOS.encode(b, a.atendem());
			b.writeCollection(a.vao(), (x, id) -> x.writeUUID(id));
			b.writeCollection(a.vigor(), net.minecraft.network.FriendlyByteBuf::writeVarInt);
			TEXTOS.encode(b, a.comeu());
			b.writeBoolean(a.venceu());
			b.writeBoolean(a.semXp());
			b.writeBoolean(a.sozinha());
		}, b -> new Abrir(b.readLong(), b.readUtf(), b.readBlockPos(), b.readVarInt(), TEXTOS.decode(b), b.readList(x -> x.readUUID()), b.readList(net.minecraft.network.FriendlyByteBuf::readVarInt),
				TEXTOS.decode(b), b.readBoolean(), b.readBoolean(), b.readBoolean()));

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: ô de casa! {@code qual}: quem dos dois atende; {@code vao}: quem vai (só na primeira luta). */
	public record Lutar(long lugar, int qual, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("ruina_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Lutar::lugar, ByteBufCodecs.VAR_INT, Lutar::qual,
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Lutar::vao, Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: por hoje chega. */
	public record Parar(long lugar) implements CustomPacketPayload {
		public static final Type<Parar> TIPO = new Type<>(GaletocraftMod.id("ruina_parar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parar> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Parar::lugar, Parar::new);

		@Override
		public Type<Parar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		ChefesNoMundo.registrar(TIPO, new Ruinas());
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		PayloadTypeRegistry.playC2S().register(Parar.TIPO, Parar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (r, ctx) -> lutar(ctx.player(), r));
		ServerPlayNetworking.registerGlobalReceiver(Parar.TIPO, (r, ctx) -> parar(ctx.player(), r.lugar()));
		ServerChunkEvents.CHUNK_LOAD.register(Ruinas::chegou);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CHEGARAM.clear();
			for (Map<?, ?> m : List.of(QUINTAIS, VOLTA_A_TELA, VIU))
				m.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Ruinas::tick);
		Lugares.fonte((p, saida) -> {
			final List<Long> conhece = livro(p).conhece();
			if (!conhece.isEmpty())
				lugares(p.level()).stream().filter(l -> conhece.contains(l.chave()) && N.ruinas().containsKey(l.ruina()))
						.forEach(l -> saida.accept(new Lugares.Lugar("ruina", Level.OVERWORLD, l.aqui(), N.ruinas().get(l.ruina()).nome())));
		});
	}

	// ---------------------------------------------------------------- as construções

	private static List<Lugar> lugares(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(LUGARES, List.of());
	}

	private static @Nullable Lugar lugar(ServerLevel mundo, long chave) {
		return lugares(mundo).stream().filter(l -> l.chave() == chave).findFirst().orElse(null);
	}

	private static Livro livro(Player p) {
		return p.getAttachedOrElse(LIVRO, Livro.VAZIO);
	}

	/** Chegou um pedaço do mundo: começa nele alguma das construções? */
	private static void chegou(ServerLevel mundo, LevelChunk pedaco) {
		if (mundo.dimension() != Level.OVERWORLD || pedaco.getAllStarts().isEmpty())
			return;
		final var registro = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		pedaco.getAllStarts().forEach((construcao, comeco) -> {
			final Identifier id = registro.getKey(construcao);
			final Ruina r = id == null || !comeco.isValid() ? null : N.naConstrucao(id.toString());
			if (r != null)
				CHEGARAM.add(new Lugar(comeco.getChunkPos().toLong(), r.id(), comeco.getBoundingBox(), porta(mundo, comeco), Optional.empty()));
		});
	}

	private static void anotar(ServerLevel mundo) {
		final List<Lugar> l = new ArrayList<>(lugares(mundo));
		final int antes = l.size();
		for (Lugar novo : CHEGARAM)
			if (l.stream().noneMatch(x -> x.chave() == novo.chave()))
				l.add(novo);
		CHEGARAM.clear();
		if (l.size() > antes)
			mundo.setAttached(LUGARES, List.copyOf(l));
	}

	/** Diante da porta, do lado de fora: o templo olha para um lado, e a mansão tem uma peça de entrada. As outras se chegam por qualquer lado. */
	private static BlockPos porta(ServerLevel mundo, StructureStart comeco) {
		final BoundingBox c = comeco.getBoundingBox();
		Direction lado = null;
		for (StructurePiece p : comeco.getPieces()) {
			if (p instanceof net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece && p.getOrientation() != null)
				lado = p.getOrientation().getOpposite();
			else if (p.createTag(StructurePieceSerializationContext.fromLevel(mundo)).getStringOr("Template", "").equals("entrance")) {
				final BlockPos e = p.getBoundingBox().getCenter();
				lado = Direction.getApproximateNearest(e.getX() - c.getCenter().getX(), 0, e.getZ() - c.getCenter().getZ());
			}
		}
		final BlockPos meio = c.getCenter();
		return lado == null ? meio : meio.relative(lado, (lado.getAxis() == Direction.Axis.X ? c.getXSpan() : c.getZSpan()) / 2 + N.aneis().getFirst());
	}

	/** Os cantos em volta da construção em que se procura chão, do mais perto da porta para o mais longe. */
	static List<BlockPos> emVolta(BoundingBox c, BlockPos porta, List<Integer> aneis) {
		final List<BlockPos> l = new ArrayList<>();
		for (int anel : aneis) {
			final int x0 = c.minX() - anel, x1 = c.maxX() + anel, z0 = c.minZ() - anel, z1 = c.maxZ() + anel;
			for (int x = x0; x <= x1; x += PASSO) {
				l.add(new BlockPos(x, porta.getY(), z0));
				l.add(new BlockPos(x, porta.getY(), z1));
			}
			for (int z = z0 + PASSO; z < z1; z += PASSO) {
				l.add(new BlockPos(x0, porta.getY(), z));
				l.add(new BlockPos(x1, porta.getY(), z));
			}
		}
		l.sort(Comparator.comparingDouble(p -> p.distSqr(porta)));
		return l;
	}

	/** O terreiro de antes, se ainda serve; senão, um novo. Null = ainda procurando, ou o terreno não chegou. */
	private static @Nullable BlockPos terreiro(ServerLevel mundo, Lugar l, Quintal q) {
		final BlockPos antes = l.terreiro().orElse(null);
		if (antes != null && (!mundo.isPositionEntityTicking(antes) || Clareira.serve(mundo, antes)))
			return antes;
		final long agora = mundo.getGameTime();
		if (agora < q.tentar || !Clareira.chegou(mundo, l.porta(), N.aneis().getFirst()))
			return null;
		final List<BlockPos> cantos = emVolta(l.caixa(), l.porta(), N.aneis());
		for (int i = 0; i < CANTOS; i++) {
			if (q.canto >= cantos.size()) {
				q.canto = 0;
				q.tentar = agora + OUTRA_VEZ;
				GaletocraftMod.LOGGER.debug("Sem chão para um terreiro em volta de {} ({})", l.ruina(), l.porta());
				return null;
			}
			final BlockPos canto = cantos.get(q.canto++);
			if (!Clareira.chegou(mundo, canto, FOLGA))
				continue;
			final BlockPos onde = Clareira.escolher(mundo, canto, FOLGA, QUALQUER, false);
			if (onde == null || l.longe(onde.getX() + 0.5, onde.getZ() + 0.5) < N.daParede() || Math.abs(onde.getY() - peDaParede(mundo, l.caixa(), onde)) > DEGRAU || !Clareira.serve(mundo, onde))
				continue;
			q.canto = 0;
			trocar(mundo, new Lugar(l.chave(), l.ruina(), l.caixa(), l.porta(), Optional.of(onde)));
			return onde;
		}
		return null;
	}

	/** O chão ao pé da parede mais perto deste ponto. A altura da caixa não serve: o Minecraft faz o navio no ar e só depois o assenta. */
	private static int peDaParede(ServerLevel mundo, BoundingBox c, BlockPos onde) {
		return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.clamp(onde.getX(), c.minX() - 1, c.maxX() + 1), Mth.clamp(onde.getZ(), c.minZ() - 1, c.maxZ() + 1));
	}

	private static void trocar(ServerLevel mundo, Lugar novo) {
		mundo.setAttached(LUGARES, Stream.concat(lugares(mundo).stream().filter(x -> x.chave() != novo.chave()), Stream.of(novo)).toList());
	}

	// ---------------------------------------------------------------- no terreiro

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		if (!CHEGARAM.isEmpty())
			anotar(mundo);
		if (s.getTickCount() % 5 == 0)
			VOLTA_A_TELA.entrySet().removeIf(e -> voltar(mundo, e.getKey(), e.getValue()));
		if (s.getTickCount() % 20 == 0 && !mundo.players().isEmpty())
			lugares(mundo).forEach(l -> olhar(mundo, l));
	}

	/** Uma vez por segundo: quem chega fica sabendo dela, e os moradores saem para o terreiro. */
	private static void olhar(ServerLevel mundo, Lugar l) {
		final Ruina r = N.ruinas().get(l.ruina());
		final List<ServerPlayer> perto = mundo.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && l.longe(p.getX(), p.getZ()) <= N.conheceA()).toList();
		Quintal q = QUINTAIS.get(l.chave());
		if (r == null || perto.isEmpty() && q == null)
			return;
		if (q == null)
			QUINTAIS.put(l.chave(), q = new Quintal());
		final BlockPos onde = terreiro(mundo, l, q);
		if (onde == null)
			return;
		perto.forEach(p -> conhecer(p, l, r, onde));
		final long periodo = Math.floorDiv(Dia.hoje(mundo), N.dias());
		if (q.luta != null || q.periodo != periodo) { // com a roda aberta eles assistem de dentro; e de tempos em tempos mudam
			q.recolher();
			q.periodo = periodo;
		}
		if (q.luta != null)
			return;
		boolean alguem = false;
		final List<String> moram = N.moradores(mundo.getSeed(), l.chave(), Dia.hoje(mundo));
		for (int i = 0; i < q.corpos.length; i++) {
			final int qual = i;
			final BlockPos la = i == 0 ? onde : aoLado(mundo, l, onde, i);
			alguem |= q.corpos[i].olhar(mundo, Vec3.atBottomCenterOf(la), () -> nascer(mundo, l, r, la, qual, moram)) != null;
		}
		if (alguem)
			cumprimentar(mundo, l, q.corpos[0].corpo());
		else if (perto.isEmpty()) {
			QUINTAIS.remove(l.chave());
			VIU.remove(l.chave());
		}
	}

	/** Um lugar em volta do dono, para um morador; se ali não dá para ficar, junto dele mesmo. */
	private static BlockPos aoLado(ServerLevel mundo, Lugar l, BlockPos meio, int qual) {
		final double giro = 2 * Math.PI * qual / N.passeiam() + (l.chave() & 7);
		final int x = meio.getX() + (int) Math.round(Math.cos(giro) * 4), z = meio.getZ() + (int) Math.round(Math.sin(giro) * 4);
		final BlockPos la = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		return Math.abs(la.getY() - meio.getY()) <= 2 && Clareira.serve(mundo, la) ? la : meio;
	}

	private static @Nullable GaloEntity nascer(ServerLevel mundo, Lugar l, Ruina r, BlockPos onde, int qual, List<String> moram) {
		final String especie = qual == 0 ? r.dono() : moram.get(qual - 1);
		final Player chega = mundo.getNearestPlayer(onde.getX(), onde.getY(), onde.getZ(), 96, false);
		final int media = chega == null ? 1 : RuinasRegras.media(niveis(Escolhido.time(chega).stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).toList()));
		final Individuo ind = Individuo.novo(DadosGaletocraft.get().especie(especie), mundo.getRandom(), N.nivel(r, qual == 0 ? N.lutas() - 1 : 0, media));
		// de costas para a construção: é para fora que eles olham
		final BlockPos casa = l.caixa().getCenter();
		final float giro = (float) Math.toDegrees(Math.atan2(onde.getZ() - casa.getZ(), onde.getX() - casa.getX())) - 90;
		return ChefesNoMundo.nascer(mundo, TIPO + ":" + l.chave() + ":" + qual, especie, ind, Vec3.atBottomCenterOf(onde), giro, 1, qual == 0 ? 1 : 4);
	}

	private static List<Integer> niveis(List<Guardado> l) {
		return l.stream().map(g -> g.individuo().nivel()).toList();
	}

	private static void conhecer(ServerPlayer p, Lugar l, Ruina r, BlockPos onde) {
		final Livro b = livro(p);
		if (b.conhece().contains(l.chave()))
			return;
		p.setAttached(LIVRO, new Livro(Stream.concat(b.conhece().stream(), Stream.of(l.chave())).toList(), b.venceu(), b.dia(), b.hoje(), b.visita()));
		Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("ruina.conheceu", r.nome()), ChatFormatting.GOLD, false, onde);
	}

	/** O dono repara em quem chega, e a pessoa lê como se bate à porta. */
	private static void cumprimentar(ServerLevel mundo, Lugar l, @Nullable GaloEntity dono) {
		if (dono == null)
			return;
		final Set<UUID> viu = VIU.computeIfAbsent(l.chave(), k -> new java.util.HashSet<>());
		viu.removeIf(id -> !(mundo.getPlayerByUUID(id) instanceof Player p) || p.distanceTo(dono) > 3 * REPARA);
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.isAlive() && p.distanceTo(dono) < REPARA && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && viu.add(p.getUUID())) {
				dono.getLookControl().setLookAt(p, 60, 60);
				dono.tocar(livro(p).venceu().contains(l.ruina()) ? GaloEntity.CANTAR : GaloEntity.EXIBIR);
				p.displayClientMessage(Textos.t("ruina.chame").withStyle(ChatFormatting.GOLD), true);
				return;
			}
	}

	// ---------------------------------------------------------------- a porta

	@Override
	public Component nome(String quem) {
		final String[] p = quem.split(":");
		return Textos.t(p.length == 3 && p[2].equals("0") ? "ruina.quem.dono" : "ruina.quem.morador");
	}

	/** A ruína já tem a marca dela. */
	@Override
	public boolean noMapa(String quem) {
		return false;
	}

	@Override
	public void lancar(ServerPlayer p, GaloEntity corpo, String quem) {
		final String[] partes = quem.split(":");
		final Lugar l = partes.length == 3 ? lugar(p.level(), Long.parseLong(partes[1])) : null;
		if (l != null)
			abrir(p, l, false);
	}

	/** Dá para falar com eles daqui e agora? */
	private static boolean pode(ServerPlayer p, @Nullable Lugar l) {
		return l != null && N.ruinas().containsKey(l.ruina()) && l.terreiro().isPresent() && p.level().dimension() == Level.OVERWORLD && p.isAlive() && !p.isSpectator()
				&& Math.sqrt(p.distanceToSqr(Vec3.atBottomCenterOf(l.terreiro().get()))) <= ALCANCE && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p);
	}

	/** A visita desta pessoa a este lugar, ou uma nova, ainda sem ninguém: a de outro dia, a de outro lugar ou a de quem não está mais aqui não vale. */
	private static Visita visita(ServerPlayer p, Lugar l) {
		final long hoje = Dia.hoje(p.level());
		final EquipeTreinador eq = EquipeTreinador.de(p);
		return livro(p).visita().filter(v -> v.lugar() == l.chave() && v.dia() == hoje && v.vao().stream().anyMatch(id -> eq.achar(id) != null && v.vigor().getOrDefault(id, 1) > 0))
				.orElse(new Visita(l.chave(), hoje, 0, List.of(), Map.of(), List.of()));
	}

	private static void abrir(ServerPlayer p, Lugar l, boolean sozinha) {
		if (!pode(p, l))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final Ruina r = N.ruinas().get(l.ruina());
		final Visita v = visita(p, l);
		final List<UUID> vao = v.vao().stream().filter(id -> EquipeTreinador.de(p).achar(id) != null).toList();
		ServerPlayNetworking.send(p, new Abrir(l.chave(), l.ruina(), l.terreiro().get(), v.passo(), N.atendem(r, v.passo(), N.moradores(p.level().getSeed(), l.chave(), v.dia())), vao,
				vao.stream().map(id -> v.vigor().getOrDefault(id, Integer.MAX_VALUE)).toList(), v.comeu(), livro(p).venceu().contains(l.ruina()), v.passo() < livro(p).pagos(l.chave(), v.dia()), sozinha));
	}

	private static void parar(ServerPlayer p, long chave) {
		final Livro b = livro(p);
		if (b.visita().filter(v -> v.lugar() == chave).isEmpty() || GerenciadorRinhas.emRinha(p))
			return;
		p.setAttached(LIVRO, b.com(Optional.empty()));
		p.displayClientMessage(Textos.t("ruina.parou").withStyle(ChatFormatting.GREEN), true);
	}

	// ---------------------------------------------------------------- a luta

	private static void lutar(ServerPlayer p, Lutar pedido) {
		final Lugar l = lugar(p.level(), pedido.lugar());
		if (!pode(p, l))
			return;
		final Quintal q = QUINTAIS.computeIfAbsent(l.chave(), k -> new Quintal());
		if (q.luta != null && p.level().getPlayerByUUID(q.luta) instanceof ServerPlayer outro && GerenciadorRinhas.emRinha(outro)) {
			p.displayClientMessage(Textos.t("ruina.espere", outro.getName()).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Ruina r = N.ruinas().get(l.ruina());
		final EquipeTreinador eq = EquipeTreinador.de(p);
		Visita v = visita(p, l);
		if (!v.comecou())
			v = new Visita(v.lugar(), v.dia(), 0, pedido.vao().stream().distinct().filter(id -> eq.equipe().stream().anyMatch(g -> g.id().equals(id))).limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).toList(),
					Map.of(), List.of());
		final List<Guardado> vao = v.vao().stream().map(eq::achar).filter(java.util.Objects::nonNull).toList();
		if (vao.isEmpty())
			return;
		final Visita agora = v;
		final int passo = v.passo(), nivel = N.nivel(r, passo, RuinasRegras.media(niveis(vao)));
		final boolean dono = N.doDono(passo);
		final List<String> atendem = N.atendem(r, passo, N.moradores(p.level().getSeed(), l.chave(), v.dia()));
		final String especie = atendem.get(Math.floorMod(pedido.qual(), atendem.size()));
		final Vec3 meio = Vec3.atBottomCenterOf(l.terreiro().orElseThrow()), roda = Roda.lugar(p, meio, false);
		final String quem = DadosGaletocraft.get().especie(especie).nome();
		final Desafio luta = new Desafio(Desafio.Tipo.RUINA, Textos.em(p, "ruina.nome." + r.id()), Textos.em(p, "ruina.curto." + r.id()),
				List.of(new Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), p.getRandom(), nivel))))
				.falando(dono ? Textos.em(p, "ruina.abertura.dono", quem) : Textos.em(p, "ruina.abertura", passo + 1, N.lutas(), quem))
				.nofim(Textos.em(p, "ruina.fim.perdeu"), Textos.em(p, "ruina.fim.deixou"))
				.aoVencer(Textos.em(p, dono ? "ruina.fim.dono" : "ruina.fim.venceu", quem))
				.comandadoPor(null) // ninguém manda neles
				.continuando(new EventosRinha.Sobra(v.vigor(), v.comeu().stream().map(ItemDeRinha::de).filter(java.util.Objects::nonNull).collect(Collectors.toSet())))
				.em(roda)
				.aoTerminar(f -> acabou(f, l, r, agora));
		if (dono)
			luta.comChefe(Chefes.daRuina(r.vigor()));
		if (passo < livro(p).pagos(l.chave(), v.dia()))
			luta.semXp().semTempera();
		q.luta = p.getUUID();
		q.recolher(); // quem luta é uma cópia, na arena
		if (roda == null || !GerenciadorRinhas.iniciar(p, luta, v.vao())) {
			q.luta = null;
			p.displayClientMessage(Textos.t("galista.nao_cabe").withStyle(ChatFormatting.GOLD), true);
		}
	}

	private static void acabou(EventosRinha.Resultado f, Lugar l, Ruina r, Visita v) {
		final Quintal q = QUINTAIS.get(l.chave());
		if (q != null)
			q.luta = null;
		final ServerPlayer p = f.jogador();
		final Map<UUID, Integer> vigor = new HashMap<>(v.vigor());
		vigor.putAll(f.sobra().vigor());
		final boolean depe = v.vao().stream().anyMatch(id -> vigor.getOrDefault(id, 1) > 0), dono = N.doDono(v.passo());
		Livro b = livro(p);
		final boolean primeira = v.passo() >= b.pagos(l.chave(), v.dia());
		if (f.venceu())
			b = b.pagou(l.chave(), v.dia(), v.passo() + 1);
		final boolean segue = depe && f.fim() != EventosRinha.Fim.DERROTA && !(f.venceu() && dono);
		p.setAttached(LIVRO, b.com(segue ? Optional.of(new Visita(l.chave(), v.dia(), v.passo() + (f.venceu() ? 1 : 0), v.vao(), Map.copyOf(vigor), f.sobra().comidas().stream().map(c -> c.id).toList()))
				: Optional.empty()));
		if (f.venceu() && dono)
			premiar(p, l, r, primeira);
		else if (segue && f.venceu())
			VOLTA_A_TELA.put(p.getUUID(), l.chave());
		else if (f.venceu())
			GerenciadorRinhas.dizer(p, Textos.t("ruina.fim.juntos").withStyle(ChatFormatting.GRAY));
	}

	/**
	 * Na primeira vez, o enfeite e o desenho daquela ruína; depois, uma vez por dia em cada uma, um prato de algum povo do mundo.
	 *
	 * @param primeira é a primeira vitória do dia contra este dono
	 */
	private static void premiar(ServerPlayer p, Lugar l, Ruina r, boolean primeira) {
		final Livro b = livro(p);
		if (!b.venceu().contains(r.id())) {
			p.setAttached(LIVRO, new Livro(b.conhece(), Stream.concat(b.venceu().stream(), Stream.of(r.id())).toList(), b.dia(), b.hoje(), b.visita()));
			final ItemStack enfeite = new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(r.premio())));
			final Component nome = enfeite.getHoverName();
			p.getInventory().placeItemBackInInventory(enfeite);
			Trofeus.ganhar(p, r.trofeu());
			Premios.dar(p, "ruina");
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("ruina.premio", nome), ChatFormatting.GOLD, false, l.aqui());
		} else if (primeira) {
			Premios.dar(p, "ruina_de_novo");
			final List<PovoDoMundo> povos = new ArrayList<>(Povos.todos());
			if (povos.isEmpty())
				return;
			final PovoDoMundo povo = povos.get(p.getRandom().nextInt(povos.size()));
			final ItemStack prato = new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(povo.prato().id())));
			final Component nome = prato.getHoverName();
			p.getInventory().placeItemBackInInventory(prato);
			GerenciadorRinhas.dizer(p, Textos.t("ruina.prato", nome).withStyle(ChatFormatting.GREEN));
		}
	}

	/** A cena do fim já acabou? Então a porta se abre de novo para a próxima luta. Devolve se não há mais o que esperar. */
	private static boolean voltar(ServerLevel mundo, UUID quem, long chave) {
		if (!(mundo.getPlayerByUUID(quem) instanceof ServerPlayer p))
			return true;
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return false;
		final Lugar l = lugar(mundo, chave);
		if (pode(p, l))
			abrir(p, l, true);
		return true;
	}

	// ---------------------------------------------------------------- para as provas

	/** Uma ruína de mentira: a construção tem esta caixa, e o terreiro se procura como nas outras. */
	public static long testePor(ServerLevel mundo, String ruina, BoundingBox caixa, BlockPos porta) {
		final long chave = net.minecraft.world.level.ChunkPos.asLong(caixa.getCenter());
		trocar(mundo, new Lugar(chave, ruina, caixa, porta, Optional.empty()));
		return chave;
	}

	/** Uma ruína como a prova a vê: qual é, o meio dela, a porta e o terreiro, a que distância da parede ele fica e os corpos, o dono primeiro. */
	public record Vista(long chave, String ruina, BlockPos meio, BlockPos porta, Optional<BlockPos> terreiro, double daParede, List<GaloEntity> corpos) {}

	public static List<Vista> testeVer(ServerLevel mundo) {
		return lugares(mundo).stream().map(l -> {
			final Quintal q = QUINTAIS.get(l.chave());
			return new Vista(l.chave(), l.ruina(), l.caixa().getCenter(), l.porta(), l.terreiro(), l.terreiro().map(t -> l.longe(t.getX() + 0.5, t.getZ() + 0.5)).orElse(-1.0),
					q == null ? List.of() : Stream.of(q.corpos).map(Presenca::corpo).filter(java.util.Objects::nonNull).toList());
		}).toList();
	}

	public static Optional<Visita> testeVisita(ServerPlayer p) {
		return livro(p).visita();
	}

	public static List<String> testeVenceu(ServerPlayer p) {
		return livro(p).venceu();
	}

	/** Nenhuma ruína neste mundo, e a pessoa não conhece nenhuma. */
	public static void testeEsquecer(ServerPlayer p) {
		QUINTAIS.values().forEach(Quintal::recolher);
		QUINTAIS.clear();
		VIU.clear();
		VOLTA_A_TELA.clear();
		p.level().getServer().overworld().removeAttached(LUGARES);
		p.removeAttached(LIVRO);
	}
}
