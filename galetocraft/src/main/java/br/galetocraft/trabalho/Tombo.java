package br.galetocraft.trabalho;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.companheiro.Arvore;
import br.galetocraft.trabalho.companheiro.Natureza;
import io.netty.buffer.ByteBuf;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Uma árvore que tomba inteira: ele bica o pé dela, ela range, deita para o lado mais livre e vira toras espalhadas pelo chão. Os blocos
 * saem do mundo quando ela começa a cair; a queda quem desenha é a tela de cada um.
 */
public final class Tombo {
	/** Quanto ela leva para deitar, e quanto fica deitada antes de virar toras (ticks). */
	public static final int CAI = 32, ASSENTA = 9;
	/** Quantos blocos a tela desenha caindo, no máximo: todas as toras e as folhas que couberem. */
	private static final int DESENHA = 700;
	/** Até quantos blocos do pé pode haver folha no caminho dele. */
	private static final int RAMOS = 4;
	/** Quem está a menos que isto da linha em que ela cai está embaixo dela. */
	private static final double EMBAIXO = 1.6;

	/** Um bloco da árvore, contado a partir do pé, e o que é. */
	public record Pedaco(int x, int y, int z, BlockState bloco) {
		static final StreamCodec<ByteBuf, Pedaco> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE.map(b -> (int) b, i -> (byte) (int) i), Pedaco::x, ByteBufCodecs.BYTE.map(b -> (int) b, i -> (byte) (int) i), Pedaco::y,
				ByteBufCodecs.BYTE.map(b -> (int) b, i -> (byte) (int) i), Pedaco::z, ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), Pedaco::bloco, Pedaco::new);
	}

	/**
	 * Servidor → quem está por perto: esta árvore está caindo.
	 *
	 * @param pe    o bloco em cuja beirada ela gira
	 * @param rumo  para que lado ela deita
	 */
	public record Queda(BlockPos pe, Direction rumo, List<Pedaco> pedacos) implements CustomPacketPayload {
		public static final Type<Queda> TIPO = new Type<>(GaletocraftMod.id("queda_da_arvore"));
		static final StreamCodec<RegistryFriendlyByteBuf, Queda> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Queda::pe, Direction.STREAM_CODEC, Queda::rumo,
				Pedaco.CODEC.apply(ByteBufCodecs.list(DESENHA)), Queda::pedacos, Queda::new);

		@Override
		public Type<Queda> type() {
			return TIPO;
		}
	}

	private final BlockPos pe;
	private final Direction rumo;
	private final List<BlockPos> pes;
	/** O que cai em cada pedaço de chão, na ordem em que a árvore se estende. */
	private final Map<BlockPos, List<ItemStack>> deu = new LinkedHashMap<>();
	private final List<ItemStack> mudas = new ArrayList<>();
	private final ServerLevel mundo;
	private int toras, tick;

	private Tombo(ServerLevel mundo, BlockPos pe, Direction rumo, List<BlockPos> pes) {
		this.mundo = mundo;
		this.pe = pe;
		this.rumo = rumo;
		this.pes = pes;
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Queda.TIPO, Queda.CODEC);
	}

	/** Quantas bicadas o pé desta árvore leva: a grande leva mais. */
	public static int bicadas(Arvore a, double ritmo) {
		return Math.clamp(Math.round((3 + a.toras().size() / 3.0) / Math.max(0.5, ritmo)), 3, 16);
	}

	/** O tronco em que ele bica: o mais baixo que ainda está de pé, do lado dele. */
	public static BlockPos pe(Arvore a, Vec3 daqui) {
		final int baixo = a.toras().stream().mapToInt(BlockPos::getY).min().orElseThrow();
		return a.toras().stream().filter(t -> t.getY() == baixo).min(java.util.Comparator.comparingDouble(t -> Vec3.atCenterOf(t).distanceToSqr(daqui))).orElseThrow();
	}

	/**
	 * Árvore baixinha tem folha na altura da cabeça, e o corpo dele não chega ao tronco: a próxima folha a tirar para abrir caminho até o
	 * pé, de fora para dentro, pelo lado em que há menos delas (null = o que está na frente não é folha).
	 */
	public static @Nullable BlockPos ramo(BlockGetter mundo, BlockPos pe, Vec3 daqui) {
		BlockPos melhor = null;
		double menos = Double.MAX_VALUE;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos fora = null;
			int quantas = 0;
			boolean passa = true;
			for (int k = 1; k <= RAMOS && passa; k++)
				for (int alto = 0; alto <= 1; alto++) {
					final BlockPos p = pe.relative(d, k).above(alto);
					final BlockState s = mundo.getBlockState(p);
					if (Natureza.folha(s)) {
						quantas++;
						fora = p;
					} else if (!s.getCollisionShape(mundo, p).isEmpty()) {
						passa = false;
						break;
					}
				}
			final double nota = quantas * 4 + (passa ? 0 : 20) + Math.sqrt(Vec3.atCenterOf(pe.relative(d, RAMOS)).distanceToSqr(daqui));
			if (fora != null && nota < menos) {
				menos = nota;
				melhor = fora;
			}
		}
		return melhor;
	}

	/** Mais uma bicada no pé: a copa treme e solta umas folhas. */
	public static void tremer(ServerLevel mundo, Arvore a) {
		if (a.copa().isEmpty())
			return;
		final RandomSource sorte = mundo.getRandom();
		for (int i = 0; i < 6; i++) {
			final BlockPos p = a.copa().get(sorte.nextInt(a.copa().size()));
			final BlockState s = mundo.getBlockState(p);
			if (s.isAir())
				continue;
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), p.getX() + 0.5, p.getY() - 0.1, p.getZ() + 0.5, 4, 0.4, 0.1, 0.4, 0);
			if (i == 0)
				mundo.playSound(null, p, s.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.7f, 0.7f);
		}
	}

	/**
	 * A última bicada: ela sai do lugar e começa a cair.
	 *
	 * @param c          quem a derruba (null = ninguém está vendo)
	 * @param daqui      de que lado ele bica
	 * @param ferramenta com que as toras e as folhas contam como quebradas (o machado da pessoa empresta os encantamentos)
	 */
	public static Tombo derrubar(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, Vec3 daqui, Arvore a, ItemStack ferramenta) {
		final BlockPos meio = pe(a, daqui);
		final Direction rumo = rumo(mundo, a, meio, daqui);
		// gira na beirada do último tronco para aquele lado
		final BlockPos pe = a.toras().stream().filter(t -> t.getY() == meio.getY() && t.closerThan(meio, 2.5)).max(java.util.Comparator.comparingInt(t -> t.get(rumo.getAxis()) * rumo.getAxisDirection().getStep())).orElse(meio);
		final Tombo t = new Tombo(mundo, pe, rumo, a.pes());
		final List<Pedaco> pedacos = new ArrayList<>();
		final Set<BlockPos> minhas = new HashSet<>(a.toras()), folhas = new HashSet<>(soltas(mundo, a, minhas));
		for (BlockPos p : a.toras()) {
			final BlockState s = mundo.getBlockState(p);
			final List<ItemStack> l = Natureza.tora(s) ? Maos.levar(mundo, quem, p, ferramenta, c) : null;
			if (l == null)
				continue;
			t.toras++;
			t.cair(p, l);
			t.desenhar(pedacos, p, s);
		}
		for (BlockPos p : a.copa()) {
			final BlockState s = mundo.getBlockState(p);
			if (!folhas.contains(p) || s.canBeReplaced() || !Natureza.natural(s) || !Maos.pode(mundo, quem, p))
				continue;
			final List<ItemStack> l = new ArrayList<>(Block.getDrops(s, mundo, p, null, quem, ferramenta));
			for (ItemStack i : l)
				while (i.is(ItemTags.SAPLINGS) && !i.isEmpty() && t.mudas.size() < a.pes().size())
					t.mudas.add(i.split(1));
			l.removeIf(ItemStack::isEmpty);
			mundo.setBlock(p, s.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
			t.cair(p, l);
			t.desenhar(pedacos, p, s);
		}
		final BlockState tora = pedacos.isEmpty() ? mundo.getBlockState(pe) : pedacos.getFirst().bloco;
		mundo.playSound(null, pe, tora.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.6f, 0.5f);
		final Queda q = new Queda(pe, rumo, pedacos);
		for (ServerPlayer p : PlayerLookup.tracking(mundo, pe))
			ServerPlayNetworking.send(p, q);
		return t;
	}

	private void desenhar(List<Pedaco> l, BlockPos p, BlockState s) {
		final BlockPos d = p.subtract(pe);
		if (l.size() < DESENHA && Math.abs(d.getX()) < 127 && Math.abs(d.getY()) < 127 && Math.abs(d.getZ()) < 127)
			l.add(new Pedaco(d.getX(), d.getY(), d.getZ(), s));
	}

	/** Onde este bloco vai parar com ela deitada. */
	static BlockPos deitado(BlockPos pe, Direction rumo, BlockPos p) {
		final BlockPos d = p.subtract(pe);
		final int frente = d.getX() * rumo.getStepX() + d.getZ() * rumo.getStepZ(), alto = d.getY();
		return p.relative(rumo, alto + 1 - frente).atY(pe.getY() - frente);
	}

	private void cair(BlockPos p, List<ItemStack> l) {
		if (l.isEmpty())
			return;
		final BlockPos onde = deitado(pe, rumo, p);
		// dois blocos de chão por monte: uma pilha por tora encheria o chão de pilhas
		final List<ItemStack> monte = deu.computeIfAbsent(new BlockPos(onde.getX() & ~1, onde.getY(), onde.getZ() & ~1), k -> new ArrayList<>());
		for (ItemStack s : l) {
			for (ItemStack m : monte)
				if (ItemStack.isSameItemSameComponents(m, s)) {
					final int cabe = Math.min(s.getCount(), m.getMaxStackSize() - m.getCount());
					m.grow(cabe);
					s.shrink(cabe);
				}
			if (!s.isEmpty())
				monte.add(s);
		}
	}

	/** As folhas que caem com ela: as que estão mais perto de um tronco dela que do de uma vizinha. */
	private static List<BlockPos> soltas(ServerLevel mundo, Arvore a, Set<BlockPos> minhas) {
		if (a.copa().isEmpty())
			return List.of();
		final AABB tudo = a.copa().stream().map(AABB::new).reduce(AABB::minmax).orElseThrow().inflate(4);
		final List<BlockPos> alheias = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(tudo))
			if (mundo.isLoaded(p) && Natureza.tora(mundo.getBlockState(p)) && !minhas.contains(p))
				alheias.add(p.immutable());
		return a.copa().stream().filter(f -> {
			final BlockState s = mundo.getBlockState(f);
			if (s.getBlock() instanceof LeavesBlock && s.getValue(LeavesBlock.PERSISTENT))
				return false;
			return alheias.isEmpty() || perto(alheias, f) >= perto(a.toras(), f);
		}).toList();
	}

	private static int perto(List<BlockPos> troncos, BlockPos f) {
		int n = Integer.MAX_VALUE;
		for (BlockPos t : troncos)
			n = Math.min(n, t.distManhattan(f));
		return n;
	}

	/** O lado em que há menos coisa no caminho e ninguém embaixo; entre iguais, para longe de quem bica. */
	private static Direction rumo(ServerLevel mundo, Arvore a, BlockPos pe, Vec3 daqui) {
		final Set<BlockPos> minhas = new HashSet<>(a.toras());
		final List<LivingEntity> gente = mundo.getEntitiesOfClass(LivingEntity.class, new AABB(pe).inflate(a.toras().getFirst().getY() - pe.getY() + 4, 6, a.toras().getFirst().getY() - pe.getY() + 4), LivingEntity::isAlive);
		Direction melhor = Direction.NORTH;
		double menos = Double.MAX_VALUE;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			double n = 0;
			for (BlockPos t : a.toras()) {
				final BlockPos p = deitado(pe, d, t);
				if (!mundo.isLoaded(p))
					n += 5;
				else if (!minhas.contains(p) && !mundo.getBlockState(p).getCollisionShape(mundo, p).isEmpty())
					n += Natureza.natural(mundo.getBlockState(p)) ? 1 : 6; // em cima de uma casa, só se não há outro lado
				for (LivingEntity g : gente)
					if (Math.hypot(g.getX() - p.getX() - 0.5, g.getZ() - p.getZ() - 0.5) < EMBAIXO + g.getBbWidth() / 2)
						n += g instanceof ServerPlayer ? 40 : 4;
			}
			n += 0.5 * (d.getStepX() * (daqui.x - pe.getX() - 0.5) + d.getStepZ() * (daqui.z - pe.getZ() - 0.5));
			if (n < menos) {
				menos = n;
				melhor = d;
			}
		}
		return melhor;
	}

	/**
	 * Mais um tick da queda. False = ela já é toras no chão.
	 *
	 * @param solta recebe o que caiu, e onde
	 */
	public boolean andar(ServerPlayer quem, BiConsumer<Vec3, List<ItemStack>> solta) {
		if (++tick < CAI + ASSENTA)
			return true;
		deu.forEach((p, l) -> solta.accept(livre(mundo, p), l));
		deu.clear();
		plantar(quem, solta);
		return false;
	}

	/** Uma muda para cada pé: a árvore de quatro troncos só cresce de novo com as quatro. */
	private void plantar(ServerPlayer quem, BiConsumer<Vec3, List<ItemStack>> solta) {
		for (BlockPos p : pes)
			if (!mudas.isEmpty() && mudas.getLast().getItem() instanceof BlockItem b && Maos.por(mundo, quem, p, b.getBlock().defaultBlockState()))
				mudas.removeLast();
		if (!mudas.isEmpty())
			solta.accept(Vec3.atCenterOf(pe), List.copyOf(mudas));
		mudas.clear();
	}

	/** Alguém foi embora com ela no ar: o que falta cai já, no mundo dela. */
	public void acabar(ServerPlayer quem, BiConsumer<Vec3, List<ItemStack>> solta) {
		tick = CAI + ASSENTA;
		andar(quem, solta);
	}

	/** O primeiro lugar sem parede daqui para cima. */
	private static Vec3 livre(ServerLevel mundo, BlockPos p) {
		BlockPos q = p;
		for (int i = 0; i < 8 && mundo.getBlockState(q).isSuffocating(mundo, q); i++)
			q = q.above();
		return Vec3.atCenterOf(q);
	}

	/** O mundo em que ela caiu: a pessoa pode já estar noutro. */
	public ServerLevel mundo() {
		return mundo;
	}

	public int toras() {
		return toras;
	}

	public Vec3 meio() {
		return Vec3.atCenterOf(pe).add(Vec3.atLowerCornerOf(rumo.getUnitVec3i()).scale(3));
	}
}
