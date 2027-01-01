package br.galetocraft.casa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Turma;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * Quem mora no poleiro (ideia 7). As vagas são do jogador, não do bloco: aqui fica, salvo nele, em que poleiro mora cada
 * galeto. Eles continuam no Bando ou no Plantel; no terreiro anda uma cópia ({@link PoleiroVida}).
 */
public final class Moradores {
	private static final Codec<Map<UUID, GlobalPos>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, GlobalPos.CODEC);

	public static final AttachmentType<Map<UUID, GlobalPos>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("moradores"),
			b -> b.persistent(CODEC).initializer(Map::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	/** Até onde o braço alcança o poleiro, em blocos (com folga para quem está andando). */
	private static final double ALCANCE = 8;
	/** De quanto em quanto tempo o poleiro confere com o dono quem mora nele, em ticks. */
	private static final int CONFERE = 20;

	/**
	 * Os poleiros carregados agora. Mexer num deles, na beira de um pedaço de mundo, espera o pedaço do lado ficar pronto, e com ele pode
	 * chegar outro poleiro no meio de uma volta por todos: por isso a volta anda por uma cópia.
	 */
	private static final Set<PoleiroMemoria> POLEIROS = new CopyOnWriteArraySet<>();
	/** Os poleiros de cada jogador, com ou sem moradores, para o mapa mostrar os que estão longe. */
	private static final AttachmentType<List<Anotado>> NO_MAPA = AttachmentRegistry.create(GaletocraftMod.id("poleiros_no_mapa"),
			b -> b.persistent(Anotado.CODEC.listOf()).copyOnDeath());

	/** Um poleiro no mapa do dono e o nome do terreiro ("" = sem nome). Antes dos nomes guardava-se só o lugar: ainda se lê. */
	record Anotado(GlobalPos lugar, String nome) {
		static final Codec<Anotado> CODEC = Codec.withAlternative(RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("lugar").forGetter(Anotado::lugar),
				Codec.STRING.optionalFieldOf("nome", "").forGetter(Anotado::nome)).apply(i, Anotado::new)), GlobalPos.CODEC.xmap(l -> new Anotado(l, ""), Anotado::lugar));
	}

	private Moradores() {}

	// ---------------------------------------------------------------- pacotes

	/** Um morador como o visitante o vê. */
	public record Visto(String especie, int nivel, boolean femea, Component nome) {
		static final StreamCodec<RegistryFriendlyByteBuf, Visto> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Visto::especie,
				ByteBufCodecs.VAR_INT, Visto::nivel, ByteBufCodecs.BOOL, Visto::femea, ComponentSerialization.STREAM_CODEC, Visto::nome, Visto::new);
	}

	/** Servidor → cliente: abre a tela do poleiro. A do dono lê a equipe dele; a do visitante mostra {@code moradores}. */
	public record Abrir(BlockPos onde, boolean meu, String dono, List<Visto> moradores) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("poleiro_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::onde,
				ByteBufCodecs.BOOL, Abrir::meu, ByteBufCodecs.STRING_UTF8, Abrir::dono, Visto.CODEC.apply(ByteBufCodecs.list()), Abrir::moradores, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o dono clicou num morador e vê a ficha dele. */
	public record Ficha(UUID galeto) implements CustomPacketPayload {
		public static final Type<Ficha> TIPO = new Type<>(GaletocraftMod.id("poleiro_ficha"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ficha> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Ficha::galeto, Ficha::new);

		@Override
		public Type<Ficha> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: este galeto vem morar neste poleiro ({@code mora}) ou deixa de morar nele. */
	public record Morar(BlockPos onde, UUID galeto, boolean mora) implements CustomPacketPayload {
		public static final Type<Morar> TIPO = new Type<>(GaletocraftMod.id("poleiro_morar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Morar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Morar::onde,
				UUIDUtil.STREAM_CODEC, Morar::galeto, ByteBufCodecs.BOOL, Morar::mora, Morar::new);

		@Override
		public Type<Morar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Moradores do poleiro: {}", TIPO);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Ficha.TIPO, Ficha.CODEC);
		PayloadTypeRegistry.playC2S().register(Morar.TIPO, Morar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Morar.TIPO, (p, ctx) -> atender(ctx.player(), p));
		Jornadas.registrar();
		NomeDoTerreiro.registrar();

		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((b, mundo) -> {
			if (b instanceof PoleiroMemoria p)
				POLEIROS.add(p);
		});
		ServerTickEvents.END_SERVER_TICK.register(Moradores::tick);
		Lugares.fonte(Moradores::noMapa);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> List.copyOf(POLEIROS).forEach(PoleiroMemoria::fechou)); // antes de salvar: o que levam fica nos baús
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> POLEIROS.clear());
		UseEntityCallback.EVENT.register((quem, mundo, mao, alvo, onde) -> alvo instanceof GaloEntity g && g.papel() == Papel.MORADOR && !quem.isSpectator()
				? clicar(quem, g, mao) : InteractionResult.PASS);
		// são cópias: nada as fere (o comando /kill ainda tira do mundo)
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, fonte, dano) -> !(e instanceof GaloEntity g) || g.papel() != Papel.MORADOR && !g.ajudante()
				|| fonte.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
	}

	// ---------------------------------------------------------------- vagas

	/** Em que poleiro mora cada galeto deste jogador (quem não mora em nenhum não aparece). */
	public static Map<UUID, GlobalPos> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, Map.of());
	}

	/** Quantos galetos ele pode ter morando nos poleiros: cada Mestre vencido e cada nível da base abrem mais uma vaga. */
	public static int vagas(Player jogador) {
		return PoleiroRegras.vagas(Plumas.quantas(jogador) + BaseRegras.vagas(Turma.nivel(jogador)));
	}

	private static void gravar(ServerPlayer jogador, Map<UUID, GlobalPos> casas) {
		jogador.setAttached(TIPO, Map.copyOf(casas));
	}

	/** Os poleiros carregados neste mundo. */
	public static Stream<PoleiroMemoria> poleiros(ServerLevel mundo) {
		return POLEIROS.stream().filter(p -> !p.isRemoved() && p.getLevel() == mundo);
	}

	/** O terreiro de cada poleiro carregado neste mundo. */
	static Stream<PoleiroVida> terreiros(ServerLevel mundo) {
		return poleiros(mundo).map(p -> p.vida);
	}

	/** Atende o pedido, se ele vale: poleiro dele e ao alcance, galeto dele, vaga livre e fora de Rinha. */
	public static boolean atender(ServerPlayer jogador, Morar pedido) {
		if (!jogador.isAlive() || GerenciadorRinhas.emRinha(jogador) || !jogador.blockPosition().closerThan(pedido.onde(), ALCANCE)
				|| !(jogador.level().getBlockEntity(pedido.onde()) instanceof PoleiroMemoria poleiro) || !poleiro.ehDe(jogador))
			return false;
		return mudar(jogador, poleiro, pedido.galeto(), pedido.mora());
	}

	/** Traz este galeto dele para este poleiro dele, ou o devolve. False = não há vaga, ou nada mudou. */
	public static boolean mudar(ServerPlayer jogador, PoleiroMemoria poleiro, UUID galeto, boolean mora) {
		final Map<UUID, GlobalPos> casas = new TreeMap<>(conferir(jogador));
		final GlobalPos aqui = poleiro.lugar();
		if (mora) {
			// quem já mora em outro poleiro só muda de casa: não gasta vaga nova
			if (EquipeTreinador.de(jogador).achar(galeto) == null || aqui.equals(casas.get(galeto)) || !casas.containsKey(galeto) && casas.size() >= vagas(jogador))
				return false;
			casas.put(galeto, aqui);
			Caderneta.marcar(jogador, Caderneta.Meta.POLEIRO);
		} else if (!casas.remove(galeto, aqui)) {
			return false;
		}
		gravar(jogador, casas);
		POLEIROS.stream().filter(p -> p.ehDe(jogador)).forEach(p -> p.atualizar(jogador));
		return true;
	}

	/** Tira das vagas quem não é mais dele e quem morava num poleiro que não existe mais (só olha lugares já carregados). */
	static Map<UUID, GlobalPos> conferir(ServerPlayer jogador) {
		final Map<UUID, GlobalPos> antes = de(jogador);
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		return manter(jogador, (id, casa) -> equipe.achar(id) != null && existe(jogador, casa), antes);
	}

	/** O poleiro deste lugar acabou: quem morava nele deixa a vaga. */
	static void despejar(ServerPlayer jogador, GlobalPos casa) {
		manter(jogador, (id, onde) -> !onde.equals(casa), de(jogador));
	}

	private static Map<UUID, GlobalPos> manter(ServerPlayer jogador, BiPredicate<UUID, GlobalPos> fica, Map<UUID, GlobalPos> antes) {
		final Map<UUID, GlobalPos> depois = new TreeMap<>(antes);
		depois.entrySet().removeIf(e -> !fica.test(e.getKey(), e.getValue()));
		if (depois.size() != antes.size())
			gravar(jogador, depois);
		return depois;
	}

	/** Os poleiros deste jogador: anota os que vê carregados e esquece os que não existem mais. */
	private static void noMapa(ServerPlayer jogador, Consumer<Lugar> saida) {
		final List<Anotado> antes = jogador.getAttachedOrElse(NO_MAPA, List.of()), agora = new ArrayList<>(antes);
		for (PoleiroMemoria p : POLEIROS) {
			if (p.isRemoved() || !p.ehDe(jogador))
				continue;
			final Anotado este = new Anotado(p.lugar(), p.base().nome());
			final int i = IntStream.range(0, agora.size()).filter(k -> agora.get(k).lugar().equals(este.lugar())).findFirst().orElse(-1);
			if (i < 0)
				agora.add(este);
			else
				agora.set(i, este);
		}
		agora.removeIf(a -> !existe(jogador, a.lugar()));
		if (!agora.equals(antes))
			jogador.setAttached(NO_MAPA, List.copyOf(agora));
		agora.forEach(a -> saida.accept(new Lugar("poleiro", a.lugar().dimension(), a.lugar().pos(), a.nome().isEmpty() ? Textos.t("mapa.lugar.poleiro") : Component.literal(a.nome()))));
	}

	/** Ali ainda há um poleiro dele, ou o lugar está longe demais para saber. */
	private static boolean existe(ServerPlayer jogador, GlobalPos onde) {
		final ServerLevel mundo = jogador.level().getServer().getLevel(onde.dimension());
		return mundo != null && (!mundo.hasChunkAt(onde.pos()) || mundo.getBlockEntity(onde.pos()) instanceof PoleiroMemoria p && p.ehDe(jogador));
	}

	// ---------------------------------------------------------------- cliques

	/** Clicou no poleiro. O que ninguém tomou (posto por comando ou de mundo antigo) fica com o primeiro que mexe. */
	static void abrir(ServerPlayer jogador, PoleiroMemoria poleiro) {
		if (poleiro.daVila()) {
			jogador.displayClientMessage(Textos.t("vila.poleiro"), true);
			return;
		}
		if (poleiro.dono() == null)
			poleiro.tomarPosse(jogador);
		final boolean meu = poleiro.ehDe(jogador);
		if (meu) {
			conferir(jogador);
			poleiro.atualizar(jogador);
		}
		ServerPlayNetworking.send(jogador, new Abrir(poleiro.getBlockPos(), meu, poleiro.nomeDoDono(), poleiro.retratos().stream()
				.map(g -> new Visto(g.especie(), g.individuo().nivel(), g.individuo().sexo() == Individuo.Sexo.FEMEA, Apelidos.nome(g))).toList()));
	}

	/** Clicou num morador: o dono abre a ficha; os outros veem quem ele é e de quem. */
	private static InteractionResult clicar(Player quem, GaloEntity galeto, InteractionHand mao) {
		if (mao == InteractionHand.MAIN_HAND && quem instanceof ServerPlayer jogador)
			for (PoleiroMemoria p : POLEIROS) {
				final Guardado g = p.vida.quemE(galeto);
				if (g == null)
					continue;
				galeto.getLookControl().setLookAt(jogador, 30, 30);
				if (p.daVila())
					jogador.displayClientMessage(Textos.t("vila.galeto", Apelidos.nome(g), p.lidaDaVila().faz(g, galeto)), true);
				else if (p.ehDe(jogador) && EquipeTreinador.de(jogador).achar(g.id()) != null)
					ServerPlayNetworking.send(jogador, new Ficha(g.id()));
				else
					jogador.displayClientMessage(Textos.t("poleiro.de_quem", Apelidos.nome(g), p.nomeDoDono()), true);
				return InteractionResult.SUCCESS;
			}
		if (mao == InteractionHand.MAIN_HAND && quem instanceof ServerPlayer jogador)
			br.galetocraft.ninho.Choca.clicar(jogador, galeto);
		return InteractionResult.SUCCESS;
	}

	// ---------------------------------------------------------------- o tempo passa

	private static void tick(MinecraftServer servidor) {
		if (servidor.getTickCount() % CONFERE == 0) {
			for (ServerPlayer p : servidor.getPlayerList().getPlayers())
				if (!de(p).isEmpty())
					conferir(p);
			for (PoleiroMemoria poleiro : POLEIROS)
				if (!poleiro.isRemoved() && poleiro.dono() != null && servidor.getPlayerList().getPlayer(poleiro.dono()) instanceof ServerPlayer p)
					poleiro.atualizar(p);
			for (PoleiroMemoria poleiro : POLEIROS)
				if (!poleiro.isRemoved()) {
					poleiro.deixarPresentes((ServerLevel) poleiro.getLevel());
					Jornadas.conferir((ServerLevel) poleiro.getLevel(), poleiro);
				}
			Jornadas.liberar(servidor);
			NomeDoTerreiro.receber(servidor);
		}
		// só no fim do tick, nunca no meio de um carregamento: quem some, some com segurança
		for (PoleiroMemoria poleiro : new ArrayList<>(POLEIROS))
			if (poleiro.isRemoved()) {
				poleiro.vida.recolher();
				poleiro.turma().anotar((ServerLevel) poleiro.getLevel());
				POLEIROS.remove(poleiro);
			} else {
				if (poleiro.daVila())
					poleiro.lidaDaVila().tick((ServerLevel) poleiro.getLevel());
				else
					poleiro.turma().tick((ServerLevel) poleiro.getLevel());
				poleiro.vida.tick((ServerLevel) poleiro.getLevel());
			}
	}

	// ---------------------------------------------------------------- para as cenas de teste

	/** As cópias que andam em volta deste poleiro agora. */
	public static List<GaloEntity> testeCorpos(PoleiroMemoria poleiro) {
		return poleiro.vida.corpos();
	}

	/** O que o terreiro deste poleiro está fazendo, e onde cada um está ("vara 0", "chão", "solto"...). */
	public static String testeCena(PoleiroMemoria poleiro) {
		return poleiro.vida.toString();
	}
}
