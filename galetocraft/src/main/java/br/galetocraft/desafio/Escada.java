package br.galetocraft.desafio;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Escada do galinheiro (ideia 25): uma torre de Rinhas para bater recorde. Cada subida é contra um trio do nível do jogador,
 * comandado pelo jogo. Venceu, a fita sobe um degrau; perdeu ou largou no meio, desce um. Não paga XP nem Têmpera: o prêmio é a
 * cor da fita e o recorde à vista dos amigos.
 */
public final class Escada {
	/** Quantos recordes a tela mostra. */
	private static final int MELHORES = 5;
	/** Folga, em blocos, além do alcance da mão. */
	private static final double FOLGA = 3;
	private static final int DEGRAU_DA_META = 5;

	/** O recorde de alguém, com o nome que ele tinha da última vez que o bateu ou abriu a escada. */
	public record Recorde(String nome, int degrau) {
		static final Codec<Recorde> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Recorde::nome),
				Codec.INT.fieldOf("degrau").forGetter(Recorde::degrau)).apply(i, Recorde::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Recorde> PACOTE = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Recorde::nome,
				ByteBufCodecs.VAR_INT, Recorde::degrau, Recorde::new);
	}

	/** A fita de cada jogador. O cliente dele sabe em que degrau ela está; o trio do próximo, só ao abrir a escada. */
	private static final AttachmentType<Altura> ALTURA = AttachmentRegistry.create(GaletocraftMod.id("escada"),
			b -> b.persistent(Altura.CODEC).initializer(() -> Altura.CHAO).copyOnDeath().syncWith(Altura.REDE, AttachmentSyncPredicate.targetOnly()));
	/** Os recordes de todos, guardados no mundo. */
	private static final AttachmentType<Map<UUID, Recorde>> RECORDES = AttachmentRegistry.create(GaletocraftMod.id("escada_recordes"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Recorde.CODEC)).initializer(Map::of));

	public static BlockEntityType<EscadaMemoria> MEMORIA;
	/** As escadas carregadas. Avisar uma pode terminar de carregar o pedaço de mundo do lado, com outra dentro: a volta por elas anda por uma cópia. */
	private static final Set<EscadaMemoria> NO_MUNDO = new CopyOnWriteArraySet<>();

	private Escada() {}

	/** Servidor → cliente: a escada vista por este jogador. */
	public record Abrir(BlockPos onde, int degrau, int recorde, List<Ficha> proximo, List<Recorde> amigos) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("escada_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::onde,
				ByteBufCodecs.VAR_INT, Abrir::degrau, ByteBufCodecs.VAR_INT, Abrir::recorde, Ficha.CODEC.apply(ByteBufCodecs.list(3)), Abrir::proximo,
				Recorde.PACOTE.apply(ByteBufCodecs.list(MELHORES)), Abrir::amigos, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: quero subir por esta escada. */
	public record Subir(BlockPos onde) implements CustomPacketPayload {
		public static final Type<Subir> TIPO = new Type<>(GaletocraftMod.id("escada_subir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Subir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Subir::onde, Subir::new);

		@Override
		public Type<Subir> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		EscadaBlock.registrar();
		MEMORIA = ModBlocos.memoria("escada_galinheiro", EscadaMemoria::new, EscadaBlock.ESCADA);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Subir.TIPO, Subir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Subir.TIPO, (p, ctx) -> subir(ctx.player(), p.onde()));
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((b, mundo) -> {
			if (b instanceof EscadaMemoria e)
				NO_MUNDO.add(e);
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((b, mundo) -> NO_MUNDO.remove(b));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> NO_MUNDO.clear());
	}

	// ---------------------------------------------------------------- a fita e os recordes

	public static Altura de(Player jogador) {
		return jogador.getAttachedOrElse(ALTURA, Altura.CHAO);
	}

	/** Os recordes de todos os jogadores deste mundo. */
	public static Map<UUID, Recorde> recordes(MinecraftServer servidor) {
		return servidor.overworld().getAttachedOrElse(RECORDES, Map.of());
	}

	/** Os melhores, do mais alto para o mais baixo. */
	static List<Recorde> melhores(Map<UUID, Recorde> todos) {
		return todos.values().stream().filter(r -> r.degrau() > 0)
				.sorted(Comparator.comparingInt(Recorde::degrau).reversed().thenComparing(Recorde::nome)).limit(MELHORES).toList();
	}

	private static void anotarRecorde(ServerPlayer jogador, int degrau) {
		final MinecraftServer servidor = ((ServerLevel) jogador.level()).getServer();
		final Map<UUID, Recorde> novo = new HashMap<>(recordes(servidor));
		novo.put(jogador.getUUID(), new Recorde(jogador.getGameProfile().name(), degrau));
		servidor.overworld().setAttached(RECORDES, Map.copyOf(novo));
		for (EscadaMemoria e : NO_MUNDO)
			if (e.de(jogador.getUUID()))
				e.mudou();
	}

	/**
	 * O trio que guarda o próximo degrau, no nível de agora. Quem são eles não muda enquanto o jogador não lutar; se uma das
	 * espécies saiu do jogo, vem outro trio.
	 */
	static List<Guardado> proximo(ServerPlayer jogador) {
		final Altura a = de(jogador);
		final int nivel = TrioDaEscada.nivel(Escolhido.time(jogador));
		List<Guardado> trio = Ficha.queExistem(a.proximo());
		if (trio.size() < 3) {
			trio = TrioDaEscada.sortear(a.degrau() + 1, nivel, jogador.getRandom());
			jogador.setAttached(ALTURA, a.com(trio));
		}
		return trio.stream().map(g -> {
			final Individuo i = g.individuo().copia();
			i.definirNivel(nivel);
			return new Guardado(g.id(), g.especie(), i, g.memoria());
		}).toList();
	}

	// ---------------------------------------------------------------- a tela e a subida

	/** O jogador clicou na escada ({@code onde} = a metade de baixo). */
	public static void abrir(ServerPlayer jogador, BlockPos onde) {
		if (GerenciadorRinhas.emRinha(jogador))
			return;
		final Altura a = de(jogador);
		final Recorde dele = recordes(((ServerLevel) jogador.level()).getServer()).get(jogador.getUUID());
		if (dele != null && !dele.nome().equals(jogador.getGameProfile().name())) // mudou de nome desde que o bateu
			anotarRecorde(jogador, dele.degrau());
		ServerPlayNetworking.send(jogador, new Abrir(onde, a.degrau(), a.recorde(), proximo(jogador).stream().map(Ficha::de).toList(),
				melhores(recordes(((ServerLevel) jogador.level()).getServer()))));
	}

	/** O jogador pediu para subir. Devolve se a Rinha começou. */
	public static boolean subir(ServerPlayer jogador, BlockPos onde) {
		if (GerenciadorRinhas.emRinha(jogador) || !podeUsar(jogador, onde) || !jogador.level().getBlockState(onde).is(EscadaBlock.ESCADA))
			return false;
		if (EquipeTreinador.de(jogador).equipe().isEmpty()) {
			Roda.avisar(jogador, Textos.t("desafio.sem_bando"));
			return false;
		}
		final Vec3 lugar = Roda.abrir(jogador, onde);
		if (lugar == null)
			return false;
		final int degrau = de(jogador).degrau() + 1;
		final Desafio d = new Desafio(Desafio.Tipo.ESCADA, Textos.em(jogador, "escada.degrau", degrau), Textos.em(jogador, "escada.galinheiro"), proximo(jogador))
				.falando(Textos.em(jogador, "escada.abertura", degrau))
				.aoVencer(Textos.em(jogador, "escada.venceu", degrau))
				.nofim(Textos.em(jogador, "escada.perdeu"), Textos.em(jogador, "escada.largou"))
				.comandadoPor(TrioDaEscada.comandante(degrau))
				.semXp().semTempera().em(lugar)
				.aoTerminar(r -> acabou(r, onde));
		return GerenciadorRinhas.iniciar(jogador, d, null);
	}

	/** Perto o bastante, vivo e jogando: o pacote pode mentir. */
	static boolean podeUsar(ServerPlayer jogador, BlockPos onde) {
		return jogador.isAlive() && !jogador.isSpectator() && jogador.isWithinBlockInteractionRange(onde, FOLGA) && jogador.level().isLoaded(onde);
	}

	/**
	 * Só não conta a Rinha que o próprio mundo atrapalhou: sair do jogo ou fugir para outro lugar é largar no meio. Quando a
	 * conexão cai, a Rinha acaba antes de o jogador constar como desconectado: quem diz que ele saiu é a conexão fechada.
	 */
	private static void acabou(EventosRinha.Resultado r, BlockPos onde) {
		final ServerPlayer p = r.jogador();
		if (r.fim() == EventosRinha.Fim.INTERROMPIDA && p.connection.isAcceptingMessages() && p.isAlive() && podeUsar(p, onde)) {
			GerenciadorRinhas.dizer(p, Textos.t("escada.nao_valeu").withStyle(ChatFormatting.GRAY));
			return;
		}
		final Altura antes = de(p), agora = antes.depois(r.venceu());
		p.setAttached(ALTURA, agora);
		if (agora.recorde() > antes.recorde())
			anotarRecorde(p, agora.recorde());
		if (agora.degrau() >= DEGRAU_DA_META)
			Caderneta.marcar(p, Caderneta.Meta.ESCADA);
		contar(p, antes, agora, onde);
	}

	private static void contar(ServerPlayer p, Altura antes, Altura agora, BlockPos onde) {
		if (agora.degrau() == antes.degrau()) {
			GerenciadorRinhas.dizer(p, Textos.t("escada.no_chao").withStyle(ChatFormatting.GRAY));
			return;
		}
		final boolean subiu = agora.degrau() > antes.degrau(), recorde = agora.recorde() > antes.recorde();
		final MutableComponent frase = Textos.t(!subiu ? agora.degrau() == 0 ? "escada.desceu_ao_chao" : "escada.desceu" : recorde ? "escada.recorde" : "escada.subiu", agora.degrau());
		GerenciadorRinhas.dizer(p, frase.withStyle(subiu ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		final Fita fita = Fita.de(agora.degrau());
		if (recorde && fita != Fita.de(antes.recorde())) {
			final MutableComponent nova = Textos.t("escada.fita_nova", Textos.t("escada.fita." + fita.id()).withColor(fita.cor));
			Recados.avisar(p, Recados.Assunto.ESCADA, nova, ChatFormatting.GOLD, false, onde);
			GerenciadorRinhas.dizer(p, Textos.t("escada.prenda", Textos.t("estandarte.desenho." + fita.prenda).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
		}
		if (!subiu)
			return;
		final ServerLevel mundo = (ServerLevel) p.level();
		final BlockState estado = mundo.getBlockState(onde);
		if (!estado.is(EscadaBlock.ESCADA))
			return;
		final Vec3 no = Vec3.atLowerCornerOf(onde).add(BlocoDoTerreiro.virar(EscadaBlock.travessa(Math.min(agora.degrau(), EscadaBlock.TRAVESSAS)), estado.getValue(BlocoDoTerreiro.FACING)));
		mundo.sendParticles(new DustParticleOptions(fita.cor, 1), no.x, no.y, no.z, 24, 0.25, 0.1, 0.25, 0);
		mundo.playSound(null, onde, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 1.2f);
	}

	/** Só para o teste automático: põe a fita neste degrau, com este recorde. */
	public static void testePor(ServerPlayer p, int degrau, int recorde) {
		p.setAttached(ALTURA, new Altura(degrau, recorde, List.of()));
		anotarRecorde(p, recorde);
	}

	/** Só para o teste automático: um recorde de outro jogador. */
	public static void testeRecordeDe(MinecraftServer servidor, String nome, int degrau) {
		testeRecordeDe(servidor, UUID.nameUUIDFromBytes(nome.getBytes(java.nio.charset.StandardCharsets.UTF_8)), nome, degrau);
	}

	/** Só para o teste automático: o recorde desta pessoa, com este nome. */
	public static void testeRecordeDe(MinecraftServer servidor, UUID quem, String nome, int degrau) {
		final Map<UUID, Recorde> novo = new HashMap<>(recordes(servidor));
		novo.put(quem, new Recorde(nome, degrau));
		servidor.overworld().setAttached(RECORDES, Map.copyOf(novo));
	}
}
