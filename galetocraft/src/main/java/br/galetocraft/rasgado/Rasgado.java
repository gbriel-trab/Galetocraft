package br.galetocraft.rasgado;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rasgado.RasgadoRegras.Tesouro;
import br.galetocraft.registro.EnfeitesDoMapa;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O mapa rasgado: quatro pedaços de papel e um X em algum lugar do mundo desta pessoa. O primeiro pedaço escolhe o lugar ({@link Procura}); na
 * mesa ({@link Mesa}) ela junta os quatro; por cima do mapa do jogo, escorrega o papel até ele encaixar; e no X, riscado no chão, cava e acha
 * o baú que um galeto enterrou ({@link BauBlock}). Não há seta nem prazo, e quem reconhece o lugar com um pedaço só pode ir cavar antes.
 */
public final class Rasgado {
	/** Até onde se procura uma vila para o X não cair nela, e quantas. */
	private static final int VILAS_ATE = 900, VILAS = 6;
	/** A quantos blocos do ponto do papel o X do chão pode ficar, se ali há água, árvore ou casa. */
	private static final int EM_VOLTA = 12;

	static final AttachmentType<Rascunho> RASCUNHO = AttachmentRegistry.create(GaletocraftMod.id("mapa_rasgado"),
			b -> b.persistent(Rascunho.CODEC).copyOnDeath().syncWith(Rascunho.REDE, AttachmentSyncPredicate.targetOnly()));
	static final AttachmentType<Mesa> MESA = AttachmentRegistry.create(GaletocraftMod.id("mapa_rasgado_mesa"),
			b -> b.persistent(Mesa.CODEC).copyOnDeath().syncWith(Mesa.REDE, AttachmentSyncPredicate.targetOnly()));
	static final AttachmentType<Achados> ACHADOS = AttachmentRegistry.create(GaletocraftMod.id("mapa_rasgado_achados"),
			b -> b.persistent(Achados.CODEC).copyOnDeath().syncWith(Achados.REDE, AttachmentSyncPredicate.targetOnly()));
	/** O bloco em que estão os riscos, enquanto a pessoa está perto dele. */
	private static final AttachmentType<BlockPos> COVA = AttachmentRegistry.create(GaletocraftMod.id("mapa_rasgado_cova"),
			b -> b.syncWith(BlockPos.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	/** Por quem se está escolhendo um lugar agora. */
	private static final Set<UUID> PROCURANDO = new HashSet<>();

	/** Servidor → cliente: a mesa se abre. @param novo o pedaço que acaba de chegar, ou -1 */
	public record Abrir(int novo) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("rasgado_abrir"));
		static final StreamCodec<ByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::novo, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o que saiu do baú. @param novo a pessoa ainda não tinha este */
	public record Achou(int tesouro, boolean novo) implements CustomPacketPayload {
		public static final Type<Achou> TIPO = new Type<>(GaletocraftMod.id("rasgado_achou"));
		static final StreamCodec<ByteBuf, Achou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Achou::tesouro, ByteBufCodecs.BOOL, Achou::novo, Achou::new);

		@Override
		public Type<Achou> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: os pedaços estão assim na mesa. */
	public record Arrumar(int arrumacao) implements CustomPacketPayload {
		public static final Type<Arrumar> TIPO = new Type<>(GaletocraftMod.id("rasgado_arrumar"));
		static final StreamCodec<ByteBuf, Arrumar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Arrumar::arrumacao, Arrumar::new);

		@Override
		public Type<Arrumar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: o papel está em cima deste lugar do mapa. @param folga quantos blocos ele pode estar torto: de longe a mão é menos firme */
	public record Soltar(int x, int z, int folga) implements CustomPacketPayload {
		public static final Type<Soltar> TIPO = new Type<>(GaletocraftMod.id("rasgado_soltar"));
		static final StreamCodec<ByteBuf, Soltar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Soltar::x, ByteBufCodecs.VAR_INT, Soltar::z, ByteBufCodecs.VAR_INT, Soltar::folga, Soltar::new);

		@Override
		public Type<Soltar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: joga fora este mapa, para o próximo pedaço começar outro. */
	public record Largar() implements CustomPacketPayload {
		public static final Type<Largar> TIPO = new Type<>(GaletocraftMod.id("rasgado_largar"));
		static final StreamCodec<ByteBuf, Largar> CODEC = StreamCodec.unit(new Largar());

		@Override
		public Type<Largar> type() {
			return TIPO;
		}
	}

	/** O papel pode estar torto em cima do mapa até tantos blocos, por mais longe que se olhe. */
	public static final int FOLGA_MAIOR = 24;

	private Rasgado() {}

	public static void registrar() {
		BauBlock.registrar();
		EnfeitesDoMapa.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Achou.TIPO, Achou.CODEC);
		PayloadTypeRegistry.playC2S().register(Arrumar.TIPO, Arrumar.CODEC);
		PayloadTypeRegistry.playC2S().register(Soltar.TIPO, Soltar.CODEC);
		PayloadTypeRegistry.playC2S().register(Largar.TIPO, Largar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Arrumar.TIPO, (a, c) -> arrumar(c.player(), a.arrumacao()));
		ServerPlayNetworking.registerGlobalReceiver(Soltar.TIPO, (s, c) -> soltar(c.player(), s));
		ServerPlayNetworking.registerGlobalReceiver(Largar.TIPO, (l, c) -> esquecer(c.player()));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers())
				if ((s.getTickCount() + p.getId()) % 20 == 0)
					olhar(p);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> PROCURANDO.clear());
		PlayerBlockBreakEvents.AFTER.register((mundo, quem, onde, estado, memoria) -> {
			if (quem instanceof ServerPlayer p && onde.equals(cova(p)))
				desenterrar(p, onde);
		});
		Lugares.fonte(Rasgado::noMapa);
	}

	// ---------------------------------------------------------------- o que a pessoa tem (vale nos dois lados)

	/** O papel desta pessoa, ou null se ela não tem pedaço nenhum. */
	public static @Nullable Rascunho rascunho(Player p) {
		final Rascunho r = p.getAttached(RASCUNHO);
		return r != null && r.inteiro() && p.getAttached(MESA) != null ? r : null;
	}

	public static Mesa mesa(Player p) {
		return p.getAttachedOrElse(MESA, Mesa.VAZIA);
	}

	/** O X no mundo, para quem já encaixou o papel no mapa; antes disso, null. */
	public static @Nullable BlockPos xis(Player p) {
		final Rascunho r = rascunho(p);
		return r == null ? null : mesa(p).encaixe().map(c -> c.offset(r.xis().getX(), 0, r.xis().getZ())).orElse(null);
	}

	public static Achados achados(Player p) {
		return p.getAttachedOrElse(ACHADOS, Achados.NENHUM);
	}

	/** Onde estão os riscos no chão, se a pessoa está perto deles. */
	public static @Nullable BlockPos cova(Player p) {
		return p.getAttached(COVA);
	}

	// ---------------------------------------------------------------- os pedaços

	private static void avisar(ServerPlayer p, String chave, Object... args) {
		p.displayClientMessage(Textos.t(chave, args).withStyle(ChatFormatting.GOLD), true);
	}

	private static void som(ServerPlayer p, SoundEvent qual, float volume, float tom) {
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), qual, SoundSource.PLAYERS, volume, tom);
	}

	/** Ela usou um pedaço: ele vai para a mesa, ou começa um mapa novo com o X perto daqui. */
	static void usar(ServerPlayer p) {
		if (GerenciadorRinhas.emRinha(p) || PROCURANDO.contains(p.getUUID()))
			return;
		final Rascunho r = rascunho(p);
		if (r == null)
			comecar(p);
		else if (mesa(p).quantos() == Mesa.PEDACOS) {
			avisar(p, "rasgado.ja_inteiro");
			ServerPlayNetworking.send(p, new Abrir(-1));
		} else if (gastar(p))
			ganhar(p, r, mesa(p));
	}

	/** Tira um pedaço da mochila. */
	private static boolean gastar(ServerPlayer p) {
		if (p.hasInfiniteMaterials())
			return true;
		final int onde = p.getMainHandItem().is(ModItens.PEDACO_DE_MAPA) ? p.getInventory().getSelectedSlot() : p.getInventory().findSlotMatchingItem(new ItemStack(ModItens.PEDACO_DE_MAPA));
		final ItemStack pilha = onde >= 0 ? p.getInventory().getItem(onde) : p.getOffhandItem();
		if (!pilha.is(ModItens.PEDACO_DE_MAPA))
			return false;
		pilha.shrink(1);
		return true;
	}

	private static void ganhar(ServerPlayer p, Rascunho r, Mesa m) {
		final int novo = IntStream.range(0, Mesa.PEDACOS).map(i -> r.ordem() >> 2 * i & 3).filter(q -> !m.tem(q)).findFirst().orElseThrow();
		p.setAttached(MESA, m.ganhar(novo, p.getRandom()));
		som(p, SoundEvents.BOOK_PAGE_TURN, 1, 0.9f);
		ServerPlayNetworking.send(p, new Abrir(novo));
	}

	private static void comecar(ServerPlayer p) {
		final ServerLevel mundo = p.level();
		if (mundo.dimension() != Level.OVERWORLD) {
			avisar(p, "rasgado.so_la_em_cima");
			return;
		}
		final MinecraftServer servidor = mundo.getServer();
		final UUID quem = p.getUUID();
		final BlockPos daqui = p.blockPosition();
		final List<BlockPos> vilas = new ArrayList<>();
		while (vilas.size() < VILAS && Vilas.maisPerto(mundo, daqui, VILAS_ATE, vilas) instanceof Vila v)
			vilas.add(v.praca());
		PROCURANDO.add(quem);
		avisar(p, "rasgado.abrindo");
		Procura.comecar(Sondagem.de(mundo), RasgadoRegras.N::jeito, daqui, vilas, mundo.getSeaLevel(), mundo.getRandom().nextLong()).whenCompleteAsync((r, erro) -> {
			PROCURANDO.remove(quem);
			final ServerPlayer agora = servidor.getPlayerList().getPlayer(quem);
			if (agora == null || !agora.isAlive() || rascunho(agora) != null)
				return;
			if (erro != null) {
				GaletocraftMod.LOGGER.warn("Mapa rasgado: não deu para ler o chão deste mundo", erro);
				avisar(agora, "rasgado.apagado");
			} else if (r.isEmpty())
				avisar(agora, "rasgado.so_agua");
			else if (gastar(agora)) {
				final BlockPos la = r.get().xisNoMundo();
				final int tesouro = tesouro(achados(agora), servidor.overworld().getUncachedNoiseBiome(la.getX() >> 2, servidor.overworld().getMaxY() >> 2, la.getZ() >> 2), agora.getRandom());
				final Rascunho novo = r.get().com(tesouro);
				agora.setAttached(RASCUNHO, novo);
				ganhar(agora, novo, Mesa.VAZIA);
			}
		}, servidor);
	}

	/** O que há no baú: um que ela ainda não tem e que não é da terra em que o X está. */
	static int tesouro(Achados achados, Holder<Biome> bioma, RandomSource sorte) {
		final List<Tesouro> todos = RasgadoRegras.N.tesouros();
		List<Integer> l = IntStream.range(0, todos.size()).filter(i -> !achados.tem(i)).boxed().toList();
		if (l.isEmpty())
			l = IntStream.range(0, todos.size()).boxed().toList();
		final List<Integer> deLonge = l.stream().filter(i -> !Mestres.combina(bioma, todos.get(i).perto())).toList();
		final List<Integer> serve = deLonge.isEmpty() ? l : deLonge;
		return serve.get(sorte.nextInt(serve.size()));
	}

	// ---------------------------------------------------------------- a mesa e o mapa

	private static void arrumar(ServerPlayer p, int arrumacao) {
		final Rascunho r = rascunho(p);
		final Mesa m = r == null ? null : mesa(p).arrumada(arrumacao);
		if (m == null)
			return;
		p.setAttached(MESA, m);
		if (!m.fechada())
			return;
		som(p, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1, 1);
		if (r.liso())
			encaixar(p, r, "rasgado.lisa");
	}

	private static void soltar(ServerPlayer p, Soltar onde) {
		final Rascunho r = rascunho(p);
		final int folga = Math.clamp(onde.folga(), RasgadoRegras.N.folga(), FOLGA_MAIOR);
		if (r != null && mesa(p).fechada() && mesa(p).encaixe().isEmpty() && p.level().dimension() == Level.OVERWORLD && Math.abs(onde.x() - r.canto().getX()) <= folga
				&& Math.abs(onde.z() - r.canto().getZ()) <= folga)
			encaixar(p, r, "rasgado.encaixou");
	}

	private static void encaixar(ServerPlayer p, Rascunho r, String frase) {
		p.setAttached(MESA, mesa(p).encaixada(r.canto()));
		som(p, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1, 1.2f);
		som(p, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.4f);
		Recados.avisar(p, Recados.Assunto.AVISO, Textos.t(frase), ChatFormatting.GOLD, true, r.xisNoMundo().atY(p.level().getSeaLevel()));
	}

	/** Este mapa não existe mais. */
	private static void esquecer(ServerPlayer p) {
		p.removeAttached(RASCUNHO);
		p.removeAttached(MESA);
		p.removeAttached(COVA);
	}

	private static void noMapa(ServerPlayer p, Consumer<Lugar> saida) {
		final Rascunho r = rascunho(p);
		if (r != null && mesa(p).encaixe().isPresent())
			saida.accept(new Lugar("xis", Level.OVERWORLD, Optional.ofNullable(cova(p)).orElse(r.xisNoMundo().atY(p.level().getSeaLevel())), Textos.t("rasgado.lugar")));
	}

	// ---------------------------------------------------------------- o X

	/** Uma vez por segundo: chegou perto do X? Então os riscos aparecem no chão, mesmo que ela só tenha um pedaço do papel. */
	private static void olhar(ServerPlayer p) {
		final Rascunho r = rascunho(p);
		final BlockPos antes = cova(p);
		BlockPos agora = null;
		if (r != null && p.level().dimension() == Level.OVERWORLD) {
			final BlockPos la = r.xisNoMundo();
			final double longe = Math.hypot(p.getX() - la.getX(), p.getZ() - la.getZ());
			if (longe <= RasgadoRegras.N.ve() + (antes == null ? 0 : 8) && p.level().isPositionEntityTicking(la.atY(p.getBlockY())))
				agora = antes != null && serve(p.level(), antes) ? antes : cavavel(p.level(), la);
		}
		if (agora == null ? antes != null : !agora.equals(antes))
			p.setAttached(COVA, agora);
	}

	/** O bloco de chão mais perto deste ponto em que um galeto enterraria um baú. */
	static @Nullable BlockPos cavavel(ServerLevel mundo, BlockPos la) {
		return BlockPos.withinManhattanStream(la, EM_VOLTA, 0, EM_VOLTA).map(b -> new BlockPos(b.getX(), mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()) - 1, b.getZ()))
				.filter(b -> serve(mundo, b)).findFirst().orElse(null);
	}

	/** Chão mole ou pedra, inteiro, seco, com o céu ou só folhas em cima, e que ninguém pôs ali para guardar coisa. */
	private static boolean serve(ServerLevel mundo, BlockPos onde) {
		final BlockState e = mundo.getBlockState(onde), cima = mundo.getBlockState(onde.above());
		final float dureza = e.getDestroySpeed(mundo, onde);
		return e.isCollisionShapeFullBlock(mundo, onde) && dureza > 0 && dureza <= 3 && !e.hasBlockEntity() && !e.is(BlockTags.LOGS) && !e.is(BlockTags.LEAVES) && !e.is(BlockTags.PLANKS)
				&& cima.getCollisionShape(mundo, onde.above()).isEmpty() && cima.getFluidState().isEmpty();
	}

	/** Cavou no X: aparece o baú, e o papel cumpriu o que prometia. */
	public static void desenterrar(ServerPlayer p, BlockPos onde) {
		final Rascunho r = rascunho(p);
		if (r == null)
			return;
		BauBlock.por(p, onde, r.tesouro(), r.semente());
		esquecer(p);
		avisar(p, "rasgado.achou");
	}

	/** O baú se abriu: o que havia nele é da pessoa. */
	static void abriu(ServerPlayer p, int qual) {
		final Tesouro t = RasgadoRegras.N.tesouros().get(Math.clamp(qual, 0, RasgadoRegras.N.tesouros().size() - 1));
		final Achados a = achados(p);
		final boolean novo = !a.tem(qual);
		p.setAttached(ACHADOS, a.com(qual));
		p.getInventory().placeItemBackInInventory(new ItemStack(EnfeitesDoMapa.de(t.id())));
		if (novo)
			Trofeus.ganhar(p, t.trofeu());
		ServerPlayNetworking.send(p, new Achou(qual, novo));
	}

	// ---------------------------------------------------------------- de onde vêm os pedaços

	private static ItemStack umPedaco() {
		return new ItemStack(ModItens.PEDACO_DE_MAPA);
	}

	private static void dar(ServerPlayer p, MutableComponent frase) {
		p.getInventory().placeItemBackInInventory(umPedaco());
		p.sendSystemMessage(frase.withStyle(ChatFormatting.GOLD));
		som(p, SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.1f);
	}

	/** Ela esvaziou um balaio: às vezes, e no máximo uma vez por dia, no fundo há um pedaço de papel. */
	public static void noBalaio(ServerPlayer p) {
		final long hoje = Dia.hoje(p.level());
		if (achados(p).balaio() != hoje && p.getRandom().nextInt(RasgadoRegras.N.balaio()) == 0) {
			p.setAttached(ACHADOS, achados(p).doBalaio(hoje));
			dar(p, Textos.t("rasgado.do_balaio"));
		}
	}

	/** Ela trocou com um mascate (ou um regatão): a primeira troca do dia vem embrulhada num pedaço de mapa. */
	public static void daMala(ServerPlayer p) {
		final long hoje = Dia.hoje(p.level());
		if (achados(p).mala() == hoje)
			return;
		p.setAttached(ACHADOS, achados(p).daMala(hoje));
		dar(p, Textos.t("rasgado.da_mala"));
	}

	/** Ela venceu um galista de passagem: às vezes ele larga um pedaço de papel que não lhe serviu. */
	public static void doGalista(ServerPlayer p, String quem) {
		if (p.getRandom().nextInt(RasgadoRegras.N.galista()) == 0)
			dar(p, Textos.t("rasgado.do_galista", quem));
	}

	/** A Revoada parou para ciscar: um deles larga o papel que trazia no bico, para cada pessoa que está ali. Só ela o pega. */
	public static void daRevoada(ServerLevel mundo, List<Vec3> galetos) {
		final long hoje = Dia.hoje(mundo);
		for (ServerPlayer p : mundo.players()) {
			final Vec3 perto = galetos.stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
			if (p.isSpectator() || perto == null || !perto.closerThan(p.position(), RasgadoRegras.N.revoada()) || achados(p).revoada() == hoje)
				continue;
			p.setAttached(ACHADOS, achados(p).daRevoada(hoje));
			final ItemEntity papel = new ItemEntity(mundo, perto.x, perto.y + 0.6, perto.z, umPedaco(), 0, 0.2, 0);
			papel.setTarget(p.getUUID());
			papel.setPickUpDelay(20);
			papel.setGlowingTag(true);
			mundo.addFreshEntity(papel);
			p.sendSystemMessage(Textos.t("rasgado.da_revoada").withStyle(ChatFormatting.GOLD));
		}
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: nada disto aconteceu com esta pessoa. */
	public static void testeEsquecer(ServerPlayer p) {
		esquecer(p);
		p.removeAttached(ACHADOS);
		PROCURANDO.remove(p.getUUID());
	}

	/** Só para o teste automático: este papel, com estes pedaços na mesa. */
	public static void testePor(ServerPlayer p, Rascunho r, Mesa m) {
		p.setAttached(RASCUNHO, r);
		p.setAttached(MESA, m);
	}

	/** Só para o teste automático: já achou estes. */
	public static void testeAchou(ServerPlayer p, int quais) {
		p.setAttached(ACHADOS, new Achados(quais, Integer.bitCount(quais), 0, 0, 0));
	}
}
