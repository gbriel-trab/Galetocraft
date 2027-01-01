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
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Roda;
import br.galetocraft.desafio.Rodas;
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
import br.galetocraft.vila.Estrada;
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
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Ô de casa!: galetos morando no templo do deserto, na mansão da mata, no navio encalhado e na torre de vigia ({@link RuinasRegras}). Nada é
 * construído nem quebrado. Quando chega um pedaço do mundo com uma destas construções, ela fica anotada; quando alguém se aproxima, o jogo
 * escolhe um chão bom do lado de fora, o mais perto que der da parede e da porta, e é nesse terreiro que o dono e os moradores ficam. Tocar em
 * qualquer um deles, ou lançar um galeto, é bater palma na porta: a pessoa diz quem quer que atenda, e as cinco lutas vêm uma atrás da outra na
 * mesma roda. O Vigor não volta entre elas, e a última é com o dono.
 */
public final class Ruinas implements ChefeNoMundo {
	public static final String TIPO = "ruina";
	private static final RuinasRegras N = RuinasRegras.N;
	/**
	 * Até aqui do meio do terreiro dá para falar com eles: quem lança um galeto em um deles de longe também vale
	 * ({@link GerenciadorRinhas#ALCANCE_ARREMESSO}). A tela se fecha um pouco depois disso.
	 */
	public static final double ALCANCE = GerenciadorRinhas.ALCANCE_ARREMESSO + 6;
	/** Daqui eles reparam em quem chega. */
	private static final double REPARA = 13;
	/** Quem já está a estes passos do meio luta de onde está, se a roda couber; os outros são levados até a beira dela. */
	private static final double NA_RODA = 7;
	/** Quantos cantos se olham por segundo atrás de um terreiro, a folga em volta de cada um, e quantos ticks até procurar tudo de novo. */
	private static final int CANTOS = 40, FOLGA = 3, OUTRA_VEZ = 1200, PASSO = 6;
	/** A até quantos blocos do dono o meio da roda pode ficar. */
	private static final int AO_LADO = 6;
	/** O maior desnível entre o terreiro e o pé da parede mais perto dele. */
	private static final int DEGRAU = 14;
	/** Cada bloco para longe da parede vale por tantos a mais longe da porta, e cada bloco de desnível (o primeiro é de graça), por tantos. Estar à vista da porta vale mais que encostar na parede depois da esquina. */
	private static final double PESA_LONGE = 1, PESA_DEGRAU = 3;
	/** O mesmo para o chão em que a roda da luta só cabe torta, com até {@code TORTA} tropeços, e para aquele em que ela não cabe. */
	private static final double RODA_TORTA = 10, SEM_RODA = 30;
	private static final int TORTA = 50;
	/** De onde se tira a medida da construção e como se escolhe o terreiro. Mudou, os que já estavam anotados são escolhidos de novo. */
	private static final int JEITO = 1;
	private static final List<String> QUALQUER = List.of("#minecraft:is_overworld");

	/**
	 * Uma construção deste mundo com galeto morando.
	 *
	 * @param chave    o pedaço do mundo em que ela começa: é o nome dela
	 * @param porta    o ponto, do lado de fora, diante do que ela tem de porta
	 * @param terreiro o meio do chão escolhido para as lutas, depois que alguém chegou perto
	 * @param jeito    por qual {@link #JEITO} ela foi anotada
	 */
	record Lugar(long chave, String ruina, BoundingBox caixa, BlockPos porta, Optional<BlockPos> terreiro, int jeito) {
		static final Codec<Lugar> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("chave").forGetter(Lugar::chave), Codec.STRING.fieldOf("ruina").forGetter(Lugar::ruina),
				BoundingBox.CODEC.fieldOf("caixa").forGetter(Lugar::caixa), BlockPos.CODEC.fieldOf("porta").forGetter(Lugar::porta),
				BlockPos.CODEC.optionalFieldOf("terreiro").forGetter(Lugar::terreiro), Codec.INT.optionalFieldOf("jeito", 0).forGetter(Lugar::jeito)).apply(i, Lugar::new));

		Lugar(long chave, String ruina, BoundingBox caixa, BlockPos porta, Optional<BlockPos> terreiro) {
			this(chave, ruina, caixa, porta, terreiro, JEITO);
		}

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
		/** A procura de um chão: de onde ela sai, os cantos que faltam olhar, o melhor lugar até agora e a nota dele. Null = não está procurando. */
		java.util.@Nullable Deque<Canto> cantos;
		BlockPos porta = BlockPos.ZERO;
		@Nullable BlockPos achado;
		double nota;
		/** O tick em que a procura pode recomeçar. */
		long tentar;

		void recolher() {
			for (Presenca c : corpos)
				c.tirar();
		}
	}

	/** Um canto em que se procura chão, e a nota do lugar dele: quanto menor, mais perto da porta e da parede. */
	record Canto(BlockPos onde, double nota) {}

	// só com o mundo aberto
	private static final List<Lugar> CHEGARAM = new ArrayList<>();
	private static final Map<Long, Quintal> QUINTAIS = new HashMap<>();
	private static final Map<Long, Set<UUID>> VIU = new HashMap<>();

	private Ruinas() {}

	/**
	 * Servidor → cliente: a porta da ruína.
	 *
	 * @param passo a luta em que a visita está, contada de 0
	 * @param moram os moradores de hoje, dois para cada luta antes da do dono ({@link RuinasRegras#atendem})
	 * @param vao   quem está na visita (vazio = ainda se escolhe), e com quanto Vigor
	 * @param pagos quantas das cinco lutas já deram XP hoje
	 */
	public record Abrir(long lugar, String ruina, BlockPos terreiro, int passo, List<String> moram, List<UUID> vao, List<Integer> vigor, List<String> comeu, boolean venceu, int pagos)
			implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("ruina_abrir"));
		private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> TEXTOS = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.of((b, a) -> {
			b.writeLong(a.lugar());
			b.writeUtf(a.ruina());
			b.writeBlockPos(a.terreiro());
			b.writeVarInt(a.passo());
			TEXTOS.encode(b, a.moram());
			b.writeCollection(a.vao(), (x, id) -> x.writeUUID(id));
			b.writeCollection(a.vigor(), net.minecraft.network.FriendlyByteBuf::writeVarInt);
			TEXTOS.encode(b, a.comeu());
			b.writeBoolean(a.venceu());
			b.writeVarInt(a.pagos());
		}, b -> new Abrir(b.readLong(), b.readUtf(), b.readBlockPos(), b.readVarInt(), TEXTOS.decode(b), b.readList(x -> x.readUUID()), b.readList(net.minecraft.network.FriendlyByteBuf::readVarInt),
				TEXTOS.decode(b), b.readBoolean(), b.readVarInt()));

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: ô de casa! {@code quais}: quem dos dois atende em cada uma das cinco lutas; {@code vao}: quem vai (só na primeira vez). */
	public record Lutar(long lugar, List<Integer> quais, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("ruina_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(ByteBufCodecs.LONG, Lutar::lugar, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), Lutar::quais,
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
			for (Map<?, ?> m : List.of(QUINTAIS, VIU))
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
			if (r != null) {
				final BoundingBox caixa = caixa(comeco);
				CHEGARAM.add(new Lugar(comeco.getChunkPos().toLong(), r.id(), caixa, porta(mundo, comeco, caixa), Optional.empty()));
			}
		});
	}

	/**
	 * O tamanho de verdade da construção. O que o Minecraft guarda para a torre de vigia engana: tem 12 blocos de folga para assentar o chão, e
	 * pedaços de 16 por 32 quase vazios, com uma tenda ou uma gaiola, espalhados em volta. Ali só vale a torre, de onde os outros saem.
	 */
	public static BoundingBox caixa(StructureStart comeco) {
		final List<StructurePiece> p = comeco.getPieces();
		return p.getFirst() instanceof PoolElementStructurePiece torre ? torre.getBoundingBox()
				: BoundingBox.encapsulatingBoxes(p.stream().map(StructurePiece::getBoundingBox).toList()).orElseGet(comeco::getBoundingBox);
	}

	private static void anotar(ServerLevel mundo) {
		final List<Lugar> l = new ArrayList<>(lugares(mundo));
		boolean mudou = false;
		for (Lugar novo : CHEGARAM)
			if (l.stream().noneMatch(x -> x.chave() == novo.chave() && x.jeito() == JEITO)) {
				l.removeIf(x -> x.chave() == novo.chave());
				l.add(novo);
				mudou = true;
			}
		CHEGARAM.clear();
		if (mudou)
			mundo.setAttached(LUGARES, List.copyOf(l));
	}

	/** Diante da porta, do lado de fora: o templo olha para um lado, e a mansão tem uma peça de entrada. Nas outras se chega por qualquer lado, e a porta é o meio delas ({@link #porOnde}). */
	private static BlockPos porta(ServerLevel mundo, StructureStart comeco, BoundingBox c) {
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

	/** De onde se começa a procurar: diante da porta ou, se a construção não tem uma, do lado por onde alguém vem chegando (o meio dela = por qualquer lado: quem chega já está em cima). */
	static BlockPos porOnde(BoundingBox c, BlockPos porta, int folga, @Nullable Vec3 quemChega) {
		if (!c.isInside(porta.getX(), c.minY(), porta.getZ()))
			return porta;
		final double mx = (c.minX() + c.maxX() + 1) / 2.0, mz = (c.minZ() + c.maxZ() + 1) / 2.0, dx = quemChega == null ? 0 : quemChega.x - mx, dz = quemChega == null ? 0 : quemChega.z - mz;
		final double vezes = Math.max(Math.abs(dx) / (c.getXSpan() / 2.0 + folga), Math.abs(dz) / (c.getZSpan() / 2.0 + folga));
		return vezes < 1 ? porta : BlockPos.containing(mx + dx / vezes, porta.getY(), mz + dz / vezes);
	}

	/** Os cantos em volta da construção em que se procura chão, do mais perto da porta e da parede para o mais longe. */
	static List<Canto> emVolta(BoundingBox c, BlockPos porta, List<Integer> aneis) {
		final List<Canto> l = new ArrayList<>();
		for (int anel : aneis) {
			final int x0 = c.minX() - anel, x1 = c.maxX() + anel, z0 = c.minZ() - anel, z1 = c.maxZ() + anel;
			final List<BlockPos> volta = new ArrayList<>();
			for (int x = x0; x <= x1; x += PASSO) {
				volta.add(new BlockPos(x, porta.getY(), z0));
				volta.add(new BlockPos(x, porta.getY(), z1));
			}
			for (int z = z0 + PASSO; z < z1; z += PASSO) {
				volta.add(new BlockPos(x0, porta.getY(), z));
				volta.add(new BlockPos(x1, porta.getY(), z));
			}
			volta.forEach(p -> l.add(new Canto(p, nota(p, porta, anel - aneis.getFirst()))));
		}
		l.sort(Comparator.comparingDouble(Canto::nota));
		return l;
	}

	private static double nota(BlockPos onde, BlockPos porta, double aMais) {
		return Math.hypot(onde.getX() - porta.getX(), onde.getZ() - porta.getZ()) + PESA_LONGE * Math.max(0, aMais);
	}

	/** O terreiro de antes, se ainda serve; senão, um novo. Null = ainda procurando, ou o terreno não chegou. */
	private static @Nullable BlockPos terreiro(ServerLevel mundo, Lugar l, Quintal q) {
		final BlockPos antes = l.terreiro().orElse(null);
		if (antes != null && (!mundo.isPositionEntityTicking(antes) || Clareira.serve(mundo, antes)))
			return antes;
		final long agora = mundo.getGameTime();
		final int colado = N.aneis().getFirst();
		if (agora < q.tentar)
			return null;
		if (q.cantos == null) {
			final Player chega = mundo.getNearestPlayer(l.porta().getX(), l.porta().getY(), l.porta().getZ(), -1, false);
			q.porta = porOnde(l.caixa(), l.porta(), colado, chega == null ? null : chega.position());
			if (!Clareira.chegou(mundo, q.porta, colado))
				return null;
			q.cantos = new java.util.ArrayDeque<>(emVolta(l.caixa(), q.porta, N.aneis()));
			q.achado = null;
			q.nota = Double.MAX_VALUE;
		}
		// do melhor canto para o pior: quando nem o próximo, com toda a folga dele, passaria do que já se achou, a procura acabou
		for (int i = 0; i < CANTOS && !q.cantos.isEmpty() && q.cantos.peekFirst().nota() - (1 + PESA_LONGE) * FOLGA * Mth.SQRT_OF_TWO < q.nota; i++) {
			final Canto canto = q.cantos.pollFirst();
			final BlockPos onde = !Clareira.chegou(mundo, canto.onde(), FOLGA) ? null : Clareira.escolher(mundo, canto.onde(), FOLGA, QUALQUER, false,
					x -> l.longe(x.getX() + 0.5, x.getZ() + 0.5) >= N.daParede() && desnivel(mundo, l, x) <= DEGRAU && Clareira.serve(mundo, x));
			if (onde != null) {
				double nota = nota(onde, q.porta, l.longe(onde.getX() + 0.5, onde.getZ() + 0.5) - colado) + PESA_DEGRAU * Math.max(0, desnivel(mundo, l, onde) - 1);
				if (nota < q.nota && rodaPerto(mundo, l, onde, Rodas.TROPECOS) == null)
					nota += rodaPerto(mundo, l, onde, TORTA) != null ? RODA_TORTA : SEM_RODA;
				if (nota < q.nota) {
					q.nota = nota;
					q.achado = onde;
				}
			}
			if (i == CANTOS - 1)
				return null; // o resto fica para o próximo segundo
		}
		q.cantos = null;
		if (q.achado == null) {
			q.tentar = agora + OUTRA_VEZ;
			GaletocraftMod.LOGGER.debug("Sem chão para um terreiro em volta de {} ({})", l.ruina(), l.porta());
			return null;
		}
		trocar(mundo, new Lugar(l.chave(), l.ruina(), l.caixa(), l.porta(), Optional.of(q.achado)));
		return q.achado;
	}

	/** A roda da luta neste terreiro: com o dono no meio ou, se ali o chão atrapalha, um pouco para um dos lados. Null = não cabe. */
	private static Rodas.@Nullable Canto rodaPerto(ServerLevel mundo, Lugar l, BlockPos onde, int tropecos) {
		final Vec3 meio = Vec3.atBottomCenterOf(onde), casa = paraCasa(l, onde);
		for (int longe = 0; longe <= AO_LADO; longe += 3)
			for (int i = 0; i < (longe == 0 ? 1 : 8); i++) {
				final Rodas.Canto c = Rodas.noMeio(mundo, meio.add(casa.yRot(Mth.PI + i * Mth.HALF_PI / 2).scale(longe)), casa, tropecos);
				if (c != null)
					return c;
			}
		return null;
	}

	/** Do terreiro para a construção, no plano e de tamanho 1. */
	private static Vec3 paraCasa(Lugar l, BlockPos onde) {
		final Vec3 ate = Vec3.atLowerCornerOf(l.caixa().getCenter().subtract(onde)).multiply(1, 0, 1);
		return ate.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : ate.normalize();
	}

	/** Quantos blocos este chão fica acima ou abaixo do pé da parede mais perto dele. A altura da caixa não serve: o Minecraft faz o navio no ar e só depois o assenta. */
	private static int desnivel(ServerLevel mundo, Lugar l, BlockPos onde) {
		final BoundingBox c = l.caixa();
		return Math.abs(onde.getY() - mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.clamp(onde.getX(), c.minX() - 1, c.maxX() + 1), Mth.clamp(onde.getZ(), c.minZ() - 1, c.maxZ() + 1)));
	}

	private static void trocar(ServerLevel mundo, Lugar novo) {
		mundo.setAttached(LUGARES, Stream.concat(lugares(mundo).stream().filter(x -> x.chave() != novo.chave()), Stream.of(novo)).toList());
	}

	// ---------------------------------------------------------------- no terreiro

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		if (!CHEGARAM.isEmpty())
			anotar(mundo);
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
		final boolean luta = quemLuta(mundo, q) != null;
		if (luta || q.periodo != periodo) { // com a roda aberta eles assistem de dentro; e de tempos em tempos mudam
			q.recolher();
			q.periodo = periodo;
		}
		if (luta)
			return;
		boolean alguem = false;
		final List<String> moram = N.moradores(mundo.getSeed(), l.chave(), Dia.hoje(mundo));
		for (int i = 0; i < q.corpos.length; i++) {
			final int qual = i;
			final BlockPos la = i == 0 ? onde : aoLado(mundo, l, onde, i);
			alguem |= la != null && q.corpos[i].olhar(mundo, Vec3.atBottomCenterOf(la), () -> nascer(mundo, l, r, la, qual, moram)) != null;
		}
		if (alguem)
			cumprimentar(mundo, l, q.corpos[0].corpo());
		else if (perto.isEmpty()) {
			QUINTAIS.remove(l.chave());
			VIU.remove(l.chave());
		}
	}

	/** Quem luta neste terreiro agora, contando a cena do fim: enquanto ela corre, os moradores ainda não voltaram. Null = ninguém. */
	private static @Nullable ServerPlayer quemLuta(ServerLevel mundo, Quintal q) {
		if (q.luta != null && mundo.getPlayerByUUID(q.luta) instanceof ServerPlayer p && (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p)))
			return p;
		q.luta = null;
		return null;
	}

	/** Um lugar em volta do dono, só deste morador. Null = não há chão para ele agora. */
	private static @Nullable BlockPos aoLado(ServerLevel mundo, Lugar l, BlockPos meio, int qual) {
		for (double longe = 4; longe >= 2; longe--)
			for (int vez = 0; vez < 3; vez++) {
				final double giro = 2 * Math.PI * (qual + (vez == 0 ? 0 : vez == 1 ? 0.3 : -0.3)) / N.passeiam() + (l.chave() & 7);
				final BlockPos la = Estrada.chao(mundo, meio.getX() + (int) Math.round(Math.cos(giro) * longe), meio.getZ() + (int) Math.round(Math.sin(giro) * longe));
				if (Math.abs(la.getY() - meio.getY()) <= 2 && Clareira.serve(mundo, la))
					return la;
			}
		return null;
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
			abrir(p, l);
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

	private static void abrir(ServerPlayer p, Lugar l) {
		if (!pode(p, l))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final Visita v = visita(p, l);
		final List<UUID> vao = v.vao().stream().filter(id -> EquipeTreinador.de(p).achar(id) != null).toList();
		ServerPlayNetworking.send(p, new Abrir(l.chave(), l.ruina(), l.terreiro().get(), v.passo(), N.moradores(p.level().getSeed(), l.chave(), v.dia()), vao,
				vao.stream().map(id -> v.vigor().getOrDefault(id, Integer.MAX_VALUE)).toList(), v.comeu(), livro(p).venceu().contains(l.ruina()), livro(p).pagos(l.chave(), v.dia())));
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
		if (quemLuta(p.level(), q) instanceof ServerPlayer outro) {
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
		final int media = RuinasRegras.media(niveis(vao));
		final List<String> moram = N.moradores(p.level().getSeed(), l.chave(), v.dia()), chamadas = new ArrayList<>();
		final List<Guardado> deles = new ArrayList<>();
		for (int passo = v.passo(); passo < N.lutas(); passo++) {
			final List<String> atendem = N.atendem(r, passo, moram);
			final Especie e = DadosGaletocraft.get().especie(atendem.get(Math.floorMod(passo < pedido.quais().size() ? pedido.quais().get(passo) : 0, atendem.size())));
			deles.add(new Guardado(UUID.randomUUID(), e.id(), Individuo.novo(e, p.getRandom(), N.nivel(r, passo, media))));
			chamadas.add(N.doDono(passo) ? Textos.em(p, "ruina.chega.dono", e.nome()) : Textos.em(p, "ruina.chega", passo + 1, N.lutas(), e.nome()));
		}
		final Vec3 roda = roda(p, l);
		final Desafio luta = new Desafio(Desafio.Tipo.RUINA, Textos.em(p, "ruina.nome." + r.id()), Textos.em(p, "ruina.curto." + r.id()), deles)
				.seguidas(chamadas, livro(p).pagos(l.chave(), v.dia()) - v.passo())
				.comChefe(Chefes.daRuina(r.vigor()))
				.falando(Textos.em(p, "ruina.abertura"))
				.nofim(Textos.em(p, "ruina.fim.perdeu"), Textos.em(p, "ruina.fim.deixou"))
				.aoVencer(Textos.em(p, "ruina.fim.dono", DadosGaletocraft.get().especie(r.dono()).nome()))
				.comandadoPor(null) // ninguém manda neles
				.continuando(new EventosRinha.Sobra(v.vigor(), v.comeu().stream().map(ItemDeRinha::de).filter(java.util.Objects::nonNull).collect(Collectors.toSet())))
				.em(roda)
				.aoTerminar(f -> acabou(f, l, r, agora));
		q.luta = p.getUUID();
		q.recolher(); // quem luta é uma cópia, na arena
		if (roda == null || !GerenciadorRinhas.iniciar(p, luta, v.vao())) {
			q.luta = null;
			p.displayClientMessage(Textos.t("galista.nao_cabe").withStyle(ChatFormatting.GOLD), true);
		}
	}

	/**
	 * A luta é no terreiro deles, com a casa ao fundo: quem já está ali luta de onde está, e quem falou de mais longe é levado até a beira da
	 * roda. Devolve o ponto que se passa a {@link Desafio#em}; null se não cabe de jeito nenhum.
	 */
	private static @Nullable Vec3 roda(ServerPlayer p, Lugar l) {
		final BlockPos onde = l.terreiro().orElseThrow();
		final Vec3 meio = Vec3.atBottomCenterOf(onde), daqui = Roda.lugar(p, meio, false);
		if (daqui != null && p.position().closerThan(meio, NA_RODA))
			return daqui;
		final Rodas.Canto boa = rodaPerto(p.level(), l, onde, Rodas.TROPECOS), canto = boa != null ? boa : rodaPerto(p.level(), l, onde, TORTA);
		if (canto == null)
			return daqui;
		p.stopRiding();
		p.teleportTo(canto.pe().x, canto.pe().y, canto.pe().z);
		return canto.lugar();
	}

	/** As lutas acabaram, todas ou não: o que já se venceu está vencido, e quem só foi embora volta para a luta em que parou. */
	private static void acabou(EventosRinha.Resultado f, Lugar l, Ruina r, Visita v) {
		final ServerPlayer p = f.jogador();
		final Map<UUID, Integer> vigor = new HashMap<>(v.vigor());
		vigor.putAll(f.sobra().vigor());
		final int passo = v.passo() + f.cairam().size();
		final Livro b = livro(p);
		final boolean primeira = b.pagos(l.chave(), v.dia()) < N.lutas(), segue = f.fim() != EventosRinha.Fim.DERROTA && !f.venceu() && v.vao().stream().anyMatch(id -> vigor.getOrDefault(id, 1) > 0);
		p.setAttached(LIVRO, b.pagou(l.chave(), v.dia(), passo)
				.com(segue ? Optional.of(new Visita(l.chave(), v.dia(), passo, v.vao(), Map.copyOf(vigor), f.sobra().comidas().stream().map(c -> c.id).toList())) : Optional.empty()));
		if (f.venceu())
			premiar(p, l, r, primeira);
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
		p.level().getServer().overworld().removeAttached(LUGARES);
		p.removeAttached(LIVRO);
	}
}
