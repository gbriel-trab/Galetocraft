package br.galetocraft.corrida;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.ColoFichas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.itens.Premios;
import br.galetocraft.itens.Uteis;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.registro.ModItens;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A corrida da porteira: quem espalha de quatro a doze porteiras ({@link PorteiraBlock}) pelo terreno tem uma pista. Monta-se num dos
 * grandes, passa-se por todas na ordem e tenta-se baixar o tempo, com a sombra da melhor volta correndo do lado: a da própria pessoa ou a de
 * outra. Não há sorte nem aposta: o que decide é a curva e o pulo.
 *
 * <p>Quem conta o tempo é o {@link Cronometro}, passo a passo do galeto; aqui estão as portas da pista e as regras de uma volta valer.
 */
public final class Corrida {
	/** De que distância da largada se corre, em blocos. */
	public static final int PERTO_DA_LARGADA = 12;
	/** Três, dois, um, em tiques. */
	public static final int CONTAGEM = 60;
	/** Longe assim da próxima porteira (em blocos), ou tanto tempo sem passar por uma (em tiques), a volta acabou. */
	private static final int LONGE = Pista.LONGE + 64, DEMOROU = 60 * 20;
	/** Um passo maior que este, para os lados, ninguém dá correndo. */
	private static final double SALTO = 3;
	/** Quanto se espera a pessoa subir no galeto, o sinal de que a contagem acabou, e a festa da chegada, em tiques. */
	private static final int SOBE = 40, ESPERA = 200, FESTA = 45;

	/** Uma linha do placar: a melhor volta de alguém, sem o caminho. */
	public record Marca(UUID quem, String nome, String galeto, int tempo) {
		static final StreamCodec<ByteBuf, Marca> REDE = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Marca::quem, ByteBufCodecs.STRING_UTF8, Marca::nome, ByteBufCodecs.STRING_UTF8, Marca::galeto,
				ByteBufCodecs.VAR_INT, Marca::tempo, Marca::new);

		static Marca de(Volta v) {
			return new Marca(v.quem(), v.nome(), v.galeto(), v.tempo());
		}
	}

	public record Placar(String especie, List<Marca> marcas) {
		static final StreamCodec<ByteBuf, Placar> REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Placar::especie, Marca.REDE.apply(ByteBufCodecs.list(16)), Placar::marcas, Placar::new);
	}

	/**
	 * Servidor → cliente, na chegada.
	 *
	 * @param antes  a melhor volta que a pessoa tinha com esta espécie (0 = nenhuma)
	 * @param sombra o tempo da sombra que correu com ela (0 = nenhuma)
	 * @param lugar  em que lugar do placar ela entrou (0 = não entrou)
	 */
	public record Acabou(UUID galeto, int tempo, int antes, int sombra, int lugar) implements CustomPacketPayload {
		public static final Type<Acabou> TIPO = new Type<>(GaletocraftMod.id("corrida_acabou"));
		public static final StreamCodec<ByteBuf, Acabou> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Acabou::galeto, ByteBufCodecs.VAR_INT, Acabou::tempo, ByteBufCodecs.VAR_INT,
				Acabou::antes, ByteBufCodecs.VAR_INT, Acabou::sombra, ByteBufCodecs.VAR_INT, Acabou::lugar, Acabou::new);

		@Override
		public Type<Acabou> type() {
			return TIPO;
		}

		public boolean venceuASombra() {
			return sombra > 0 && tempo < sombra;
		}
	}

	/**
	 * Servidor → cliente: o quadro da pista.
	 *
	 * @param qual  o número da porteira em que se clicou
	 * @param minha a pessoa é a dona da pista
	 * @param deu   como foi a volta que acabou agora, se é por isso que a tela se abre
	 */
	public record Abrir(UUID pista, Component titulo, boolean minha, int qual, List<Porteira> porteiras, Pista.Estado estado, int a, int b, int blocos, List<Placar> placares, Optional<Acabou> deu)
			implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("corrida_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Abrir::pista, ComponentSerialization.STREAM_CODEC, Abrir::titulo,
				ByteBufCodecs.BOOL, Abrir::minha, ByteBufCodecs.VAR_INT, Abrir::qual, Porteira.REDE.apply(ByteBufCodecs.list(Pista.MAXIMO)), Abrir::porteiras,
				ByteBufCodecs.idMapper(i -> Pista.Estado.values()[Mth.clamp(i, 0, Pista.Estado.values().length - 1)], Pista.Estado::ordinal), Abrir::estado, ByteBufCodecs.VAR_INT, Abrir::a,
				ByteBufCodecs.VAR_INT, Abrir::b, ByteBufCodecs.VAR_INT, Abrir::blocos, Placar.REDE.apply(ByteBufCodecs.list(64)), Abrir::placares, ByteBufCodecs.optional(Acabou.CODEC), Abrir::deu,
				Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** A sombra que vai correr do lado. */
	public record Sombra(String nome, boolean sua, String especie, int tempo, List<Integer> passagens, byte[] rastro) {
		static final StreamCodec<ByteBuf, Sombra> REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Sombra::nome, ByteBufCodecs.BOOL, Sombra::sua, ByteBufCodecs.STRING_UTF8, Sombra::especie,
				ByteBufCodecs.VAR_INT, Sombra::tempo, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Pista.MAXIMO)), Sombra::passagens, ByteBufCodecs.byteArray(Rastro.MAIOR), Sombra::rastro,
				Sombra::new);
	}

	/** Servidor → cliente: a pessoa está montada na largada, e a contagem começa. */
	public record Largada(List<Porteira> porteiras, Optional<Sombra> sombra) implements CustomPacketPayload {
		public static final Type<Largada> TIPO = new Type<>(GaletocraftMod.id("corrida_largada"));
		public static final StreamCodec<ByteBuf, Largada> CODEC = StreamCodec.composite(Porteira.REDE.apply(ByteBufCodecs.list(Pista.MAXIMO)), Largada::porteiras,
				ByteBufCodecs.optional(Sombra.REDE), Largada::sombra, Largada::new);

		@Override
		public Type<Largada> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: mais uma porteira. */
	public record Passou(int feitas, int tempo) implements CustomPacketPayload {
		public static final Type<Passou> TIPO = new Type<>(GaletocraftMod.id("corrida_passou"));
		public static final StreamCodec<ByteBuf, Passou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Passou::feitas, ByteBufCodecs.VAR_INT, Passou::tempo, Passou::new);

		@Override
		public Type<Passou> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: a volta não vale mais, e por quê. */
	public record Parou(Component motivo) implements CustomPacketPayload {
		public static final Type<Parou> TIPO = new Type<>(GaletocraftMod.id("corrida_parou"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parou> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Parou::motivo, Parou::new);

		@Override
		public Type<Parou> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: correr nesta pista, com este galeto, contra a sombra desta pessoa (ou sem nenhuma). */
	public record Correr(UUID pista, UUID galeto, Optional<UUID> sombra) implements CustomPacketPayload {
		public static final Type<Correr> TIPO = new Type<>(GaletocraftMod.id("corrida_correr"));
		public static final StreamCodec<ByteBuf, Correr> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Correr::pista, UUIDUtil.STREAM_CODEC, Correr::galeto,
				ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Correr::sombra, Correr::new);

		@Override
		public Type<Correr> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a contagem dele acabou, e daqui para a frente cada passo conta. */
	public record Valendo() implements CustomPacketPayload {
		public static final Type<Valendo> TIPO = new Type<>(GaletocraftMod.id("corrida_valendo"));
		public static final StreamCodec<ByteBuf, Valendo> CODEC = StreamCodec.unit(new Valendo());

		@Override
		public Type<Valendo> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a dona da pista tapa os buracos da fila. */
	public record Fila(UUID pista) implements CustomPacketPayload {
		public static final Type<Fila> TIPO = new Type<>(GaletocraftMod.id("corrida_fila"));
		public static final StreamCodec<ByteBuf, Fila> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Fila::pista, Fila::new);

		@Override
		public Type<Fila> type() {
			return TIPO;
		}
	}

	private enum Fase { SOBE, CONTA, VALENDO, FIM }

	/** Alguém correndo. */
	private static final class Volteio {
		final Pista pista;
		final Guardado galeto;
		final @Nullable Volta sombra;
		/** A pista como ela era na largada: se alguém mexe numa porteira, a volta não vale. */
		final int desenho;
		final List<Porteira> porteiras;
		Fase fase = Fase.SOBE;
		int desde;
		@Nullable Cronometro relogio;
		@Nullable Acabou fim;

		Volteio(Pista pista, Guardado galeto, @Nullable Volta sombra, int agora) {
			this.pista = pista;
			this.galeto = galeto;
			this.sombra = sombra;
			desenho = pista.desenho();
			porteiras = pista.porteiras();
			desde = agora;
		}
	}

	/** Só com o mundo aberto. */
	private static final Map<UUID, Volteio> CORRENDO = new HashMap<>();

	private Corrida() {}

	public static void registrar() {
		PorteiraBlock.registrar();
		PorteiraMemoria.TIPO = ModBlocos.memoria("porteira_de_corrida", PorteiraMemoria::new, PorteiraBlock.PORTEIRA);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Largada.TIPO, Largada.CODEC);
		PayloadTypeRegistry.playS2C().register(Passou.TIPO, Passou.CODEC);
		PayloadTypeRegistry.playS2C().register(Acabou.TIPO, Acabou.CODEC);
		PayloadTypeRegistry.playS2C().register(Parou.TIPO, Parou.CODEC);
		PayloadTypeRegistry.playC2S().register(Correr.TIPO, Correr.CODEC);
		PayloadTypeRegistry.playC2S().register(Valendo.TIPO, Valendo.CODEC);
		PayloadTypeRegistry.playC2S().register(Fila.TIPO, Fila.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Correr.TIPO, (c, ctx) -> correr(ctx.player(), c));
		ServerPlayNetworking.registerGlobalReceiver(Valendo.TIPO, (v, ctx) -> valendo(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(Fila.TIPO, (f, ctx) -> fecharFila(ctx.player(), f.pista()));
		ServerPlayerEvents.LEAVE.register(p -> CORRENDO.remove(p.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(Corrida::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> CORRENDO.clear());
		// no mapa, a largada das pistas da pessoa
		Lugares.fonte((p, saida) -> {
			for (Pista pista : Pistas.de(p.level().getServer()).todas())
				if (pista.de(p.getUUID()) && pista.mundo.equals(p.level().dimension()) && !pista.porteiras().isEmpty())
					saida.accept(new Lugares.Lugar("corrida", pista.mundo, pista.porteiras().getFirst().onde(), Textos.t("corrida.sua_pista")));
		});
	}

	// ---------------------------------------------------------------- montar a pista

	private static void avisar(ServerPlayer p, MutableComponent texto) {
		p.displayClientMessage(texto.withStyle(ChatFormatting.GOLD), true);
	}

	/** Cabe uma porteira desta pessoa aqui? Se não, ela fica sabendo por quê. */
	static boolean podePor(ServerPlayer p, BlockPos onde) {
		final Pistas livro = Pistas.de(p.level().getServer());
		for (Pista outra : livro.todas())
			if (outra.mundo.equals(p.level().dimension()) && outra.porteiras().stream().anyMatch(q -> Pista.blocos(q.onde(), onde) < Pista.PERTO)) {
				avisar(p, Textos.t("corrida.colada", Pista.PERTO));
				return false;
			}
		final Pista pista = livro.daVez(p.getUUID(), p.level().dimension(), onde);
		if (pista == null)
			return true;
		final Porteira impede = pista.impede(onde);
		if (pista.cheia())
			avisar(p, Textos.t("corrida.cheia", Pista.MAXIMO));
		else if (impede != null)
			avisar(p, Textos.t("corrida.longe", impede.numero(), Pista.blocos(impede.onde(), onde), Pista.LONGE));
		return !pista.cheia() && impede == null;
	}

	static void posta(ServerPlayer p, BlockPos onde, int giro) {
		final ServerLevel mundo = p.level();
		final Pistas livro = Pistas.de(mundo.getServer());
		final Pista ja = livro.daVez(p.getUUID(), mundo.dimension(), onde);
		final Pista pista = ja != null ? ja : livro.nova(new Pista(UUID.randomUUID(), mundo.dimension(), p.getUUID(), "", null));
		final int n = pista.proximoNumero();
		pista.nome(p.getName().getString());
		pista.por(new Porteira(n, onde.immutable(), giro, pista.porteiras().stream().filter(q -> q.numero() == n - 1).map(Porteira::cor).findFirst().orElse(DyeColor.RED)));
		mudou(mundo, livro, pista);
		final Pista.Conferida c = pista.conferir();
		avisar(p, ja == null ? Textos.t("corrida.posta.largada", Pista.LONGE) : switch (c.estado()) {
			case PRONTA -> Textos.t("corrida.posta.pronta", n);
			case LONGE -> Textos.t("corrida.posta.volta", n, c.blocos(), Pista.LONGE);
			case BURACO -> Textos.t("corrida.posta.buraco", n, c.a());
			case POUCAS -> Textos.t(c.a() == 1 ? "corrida.posta.falta" : "corrida.posta.faltam", n, c.a());
		});
	}

	/** A pista mudou: vai para o livro, e as porteiras que alguém está vendo se pintam de novo. */
	private static void mudou(ServerLevel mundo, Pistas livro, Pista pista) {
		livro.setDirty();
		for (Porteira q : pista.porteiras())
			if (mundo.isLoaded(q.onde()))
				mundo.sendBlockUpdated(q.onde(), mundo.getBlockState(q.onde()), mundo.getBlockState(q.onde()), 2);
	}

	/** Tiraram a porteira que estava aqui. */
	static void tirada(ServerLevel mundo, BlockPos onde) {
		final Pistas livro = Pistas.de(mundo.getServer());
		final Pista pista = livro.daPorteira(mundo.dimension(), onde);
		if (pista == null)
			return;
		if (pista.tirar(onde))
			livro.tirar(pista);
		else
			mudou(mundo, livro, pista);
	}

	/** Muda a cor do pano. False = já é essa, ou esta porteira não é de pista nenhuma. */
	static boolean pintar(ServerLevel mundo, BlockPos onde, DyeColor cor) {
		final Pistas livro = Pistas.de(mundo.getServer());
		final Pista pista = livro.daPorteira(mundo.dimension(), onde);
		final Porteira q = pista == null ? null : pista.em(onde);
		if (q == null || q.cor() == cor)
			return false;
		pista.por(new Porteira(q.numero(), q.onde(), q.giro(), cor));
		mudou(mundo, livro, pista);
		return true;
	}

	private static void fecharFila(ServerPlayer p, UUID qual) {
		final Pistas livro = Pistas.de(p.level().getServer());
		final Pista pista = livro.pista(qual);
		if (pista == null || !pista.de(p.getUUID()) || !pista.mundo.equals(p.level().dimension()))
			return;
		pista.fecharFila();
		mudou(p.level(), livro, pista);
		abrir(p, pista, 0, null);
	}

	/** O giro de quem está nesta porteira e olha para a seguinte. */
	static float rumo(Porteira eu, List<Porteira> fila) {
		final int i = fila.indexOf(eu);
		final Vec3 la = fila.get((i + 1) % fila.size()).meio().subtract(eu.meio());
		return la.horizontalDistanceSqr() < 1 ? eu.graus() : (float) (Mth.atan2(la.z, la.x) * Mth.RAD_TO_DEG) - 90;
	}

	// ---------------------------------------------------------------- o quadro

	static void clicou(ServerPlayer p, BlockPos onde) {
		final Volteio v = CORRENDO.get(p.getUUID());
		if (p.isSpectator() || GerenciadorRinhas.emRinha(p) || v != null && v.fase != Fase.FIM)
			return;
		final ServerLevel mundo = p.level();
		final Pistas livro = Pistas.de(mundo.getServer());
		Pista pista = livro.daPorteira(mundo.dimension(), onde);
		if (pista == null) { // posta por comando, ou de um mundo sem o livro: entra na pista de quem clicou
			if (podePor(p, onde))
				posta(p, onde, mundo.getBlockState(onde).getValue(PorteiraBlock.GIRO));
			return;
		}
		// alguma pode ter sumido sem avisar
		for (Porteira q : pista.porteiras())
			if (mundo.isLoaded(q.onde()) && !mundo.getBlockState(q.onde()).is(PorteiraBlock.PORTEIRA))
				tirada(mundo, q.onde());
		CORRENDO.remove(p.getUUID());
		abrir(p, pista, pista.em(onde).numero(), null);
	}

	private static void abrir(ServerPlayer p, Pista pista, int qual, @Nullable Acabou deu) {
		final Pista.Conferida c = pista.conferir();
		final Vila vila = pista.praca == null ? null : Vilas.daqui(p.level(), pista.praca);
		final Component titulo = pista.dono != null ? Textos.t("corrida.pista_de", pista.nome()) : vila == null ? Textos.t("corrida.pista") : vila.nome();
		final List<Placar> placares = new ArrayList<>();
		for (String e : pista.especies())
			placares.add(new Placar(e, pista.marcas(e).stream().map(Marca::de).toList()));
		ServerPlayNetworking.send(p, new Abrir(pista.id, titulo, pista.de(p.getUUID()), qual, pista.porteiras(), c.estado(), c.a(), c.b(), c.blocos(), placares, Optional.ofNullable(deu)));
	}

	// ---------------------------------------------------------------- a volta

	private static void correr(ServerPlayer p, Correr c) {
		final Pista pista = Pistas.de(p.level().getServer()).pista(c.pista());
		if (!p.isAlive() || p.isSpectator() || p.isSleeping() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || pista == null || !pista.mundo.equals(p.level().dimension())
				|| !pista.conferir().pronta())
			return;
		final Porteira largada = pista.porteiras().getFirst();
		final Guardado g = EquipeTreinador.de(p).equipe().stream().filter(x -> x.id().equals(c.galeto())).findFirst().orElse(null);
		if (g == null || ColoFichas.sela(g.especie()) == null || !p.blockPosition().closerThan(largada.onde(), PERTO_DA_LARGADA))
			return;
		if (p.isPassenger() && !ColoEMontaria.montado(p)) {
			avisar(p, Textos.t("colo.desca_antes"));
			return;
		}
		if (!ColoEMontaria.montarEm(p, g, largada.meio(), rumo(largada, pista.porteiras()))) {
			avisar(p, Textos.t("corrida.sem_espaco", Apelidos.nome(g)));
			return;
		}
		CORRENDO.put(p.getUUID(), new Volteio(pista, g, c.sombra().map(quem -> pista.marca(g.especie(), quem)).orElse(null), p.level().getServer().getTickCount()));
	}

	/** De manhã, na pista de quem está no jogo e em primeiro nela, alguém das vilas também corre: um por pista e por dia. */
	private static void vizinhos(MinecraftServer s) {
		final Pistas livro = Pistas.de(s);
		if (livro.todas().isEmpty() || !livro.outroDia(Dia.hoje(s.overworld())))
			return;
		final RandomSource rnd = s.overworld().getRandom();
		final List<PovoDoMundo> povos = List.copyOf(Povos.todos());
		for (Pista pista : livro.todas()) {
			final ServerPlayer dono = pista.dono == null ? null : s.getPlayerList().getPlayer(pista.dono);
			if (dono == null || !pista.conferir().pronta())
				continue;
			for (String e : pista.especies()) {
				final PovoDoMundo povo = povos.get(rnd.nextInt(povos.size()));
				final List<String> nomes = rnd.nextBoolean() ? povo.mulheres() : povo.homens();
				final String galeto = DadosGaletocraft.get().especie(e).nome();
				final Volta v = pista.vizinho(e, ColoFichas.velocidade(e), nomes.get(rnd.nextInt(nomes.size())), galeto);
				if (v == null)
					continue;
				pista.correu(e, v);
				Recados.avisar(dono, Recados.Assunto.AVISO, Textos.t("corrida.vizinho", v.nome(), galeto, Volta.texto(v.tempo())), ChatFormatting.GOLD, false,
						pista.mundo.equals(dono.level().dimension()) ? pista.porteiras().getFirst().onde() : null);
				break;
			}
		}
	}

	private static void tick(MinecraftServer s) {
		if (s.getTickCount() % 40 == 0)
			vizinhos(s);
		if (CORRENDO.isEmpty())
			return;
		final int agora = s.getTickCount();
		for (UUID id : List.copyOf(CORRENDO.keySet())) {
			final ServerPlayer p = s.getPlayerList().getPlayer(id);
			final Volteio v = CORRENDO.get(id);
			if (p == null)
				CORRENDO.remove(id);
			else if (v.fase == Fase.FIM) {
				if (agora - v.desde < FESTA)
					continue;
				CORRENDO.remove(id);
				if (p.isAlive() && !GerenciadorRinhas.emRinha(p) && p.level().dimension().equals(v.pista.mundo) && p.blockPosition().closerThan(v.porteiras.getFirst().onde(), Pista.LONGE))
					abrir(p, v.pista, 1, v.fim);
			} else
				olhar(p, v, agora);
		}
	}

	/** A cada tique: a volta ainda vale? */
	private static void olhar(ServerPlayer p, Volteio v, int agora) {
		final boolean montado = ColoEMontaria.montado(p);
		if (v.fase == Fase.SOBE) {
			if (montado) {
				v.fase = Fase.CONTA;
				v.desde = agora;
				ServerPlayNetworking.send(p, new Largada(v.porteiras, Optional.ofNullable(v.sombra)
						.map(x -> new Sombra(x.nome(), x.quem().equals(p.getUUID()), v.galeto.especie(), x.tempo(), x.passagens(), x.rastro()))));
			} else if (agora - v.desde > SOBE)
				CORRENDO.remove(p.getUUID());
			return;
		}
		final String motivo = !montado ? "desceu" : v.pista.desenho() != v.desenho ? "mudou" : v.fase == Fase.CONTA ? agora - v.desde > ESPERA ? "demorou" : null
				: v.relogio.desdeAUltima() > DEMOROU ? "demorou" : !p.blockPosition().closerThan(v.relogio.daVez().onde(), LONGE) ? "longe" : null;
		if (motivo != null)
			parar(p, motivo);
	}

	private static void parar(ServerPlayer p, String motivo) {
		if (CORRENDO.remove(p.getUUID()) != null)
			ServerPlayNetworking.send(p, new Parou(Textos.t("corrida.parou." + motivo)));
	}

	/** A contagem da pessoa chegou ao fim. O aviso vem na mesma fila dos passos do galeto: o que veio antes dele não conta, e tudo o que vem depois conta. */
	private static void valendo(ServerPlayer p) {
		final Volteio v = CORRENDO.get(p.getUUID());
		if (v == null || v.fase != Fase.CONTA)
			return;
		final Entity corpo = p.getVehicle();
		if (corpo == null || p.level().getServer().getTickCount() - v.desde < CONTAGEM - 10 || corpo.position().distanceTo(v.porteiras.getFirst().meio()) > 1.5) {
			parar(p, "queimou");
			return;
		}
		v.fase = Fase.VALENDO;
		v.relogio = new Cronometro(v.porteiras, corpo.position(), corpo.getYRot());
	}

	/** Chegou mais um passo do que esta pessoa conduz ({@code mixin/ServerGamePacketListenerImplMixin}). */
	public static void andou(ServerPlayer p) {
		final Volteio v = CORRENDO.isEmpty() ? null : CORRENDO.get(p.getUUID());
		final Entity corpo = p.getVehicle();
		if (v == null || v.fase != Fase.VALENDO || corpo == null || !ColoEMontaria.montado(p))
			return;
		if (v.relogio.aqui().subtract(corpo.position()).horizontalDistance() > SALTO) {
			parar(p, "longe");
			return;
		}
		final Porteira daVez = v.relogio.daVez();
		if (v.relogio.passo(corpo.position(), corpo.getYRot()))
			passou(p, v, daVez);
	}

	private static void passou(ServerPlayer p, Volteio v, Porteira q) {
		final ServerLevel mundo = p.level();
		final int feitas = v.relogio.passagens().size();
		final Vec3 meio = q.meio();
		mundo.playSound(null, meio.x, meio.y + 2, meio.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.2f, 0.7f + 1.1f * feitas / v.porteiras.size());
		for (int lado : new int[] { -1, 1 }) {
			final Vec3 mastro = meio.add(Vec3.directionFromRotation(0, q.graus() + 90).scale(lado * 2.1));
			mundo.sendParticles(new DustParticleOptions(q.cor().getTextureDiffuseColor(), 1.4f), mastro.x, mastro.y + 3, mastro.z, 14, 0.15, 1.6, 0.15, 0.02);
		}
		if (v.relogio.acabou())
			chegou(p, v);
		else
			ServerPlayNetworking.send(p, new Passou(feitas, v.relogio.tempo()));
	}

	private static void chegou(ServerPlayer p, Volteio v) {
		final ServerLevel mundo = p.level();
		final String especie = v.galeto.especie();
		final int tempo = v.relogio.tempo();
		final Volta antes = v.pista.marca(especie, p.getUUID());
		final int lugar = v.pista.correu(especie, new Volta(p.getUUID(), p.getName().getString(), Apelidos.nome(Textos.Lingua.de(p), v.galeto), tempo, v.relogio.passagens(), v.desenho, v.relogio.rastro()));
		Pistas.de(mundo.getServer()).setDirty();
		v.fim = new Acabou(v.galeto.id(), tempo, antes == null ? 0 : antes.tempo(), v.sombra == null ? 0 : v.sombra.tempo(), lugar);
		v.fase = Fase.FIM;
		v.desde = mundo.getServer().getTickCount();
		ServerPlayNetworking.send(p, v.fim);
		final Vec3 la = v.porteiras.getFirst().meio();
		if (v.fim.venceuASombra() || lugar == 1) {
			mundo.playSound(null, la.x, la.y + 1, la.z, ModSons.PALMAS, SoundSource.PLAYERS, 1, 1);
			mundo.sendParticles(Miudos.ESTRELINHA, la.x, la.y + 5, la.z, 40, 1.6, 0.6, 1.6, 0.12);
		}
		// a Sela de Corrida é de quem vence: a própria melhor volta ou uma sombra. Quem já tem uma no bolso não junta outra
		if ((antes != null && tempo < antes.tempo() || v.fim.venceuASombra()) && !Uteis.noBolso(p, ModItens.SELA))
			Premios.darNaMao(p, "corrida", "corrida.premio");
		// as fitas: vencer a própria melhor volta, e a sombra de outra pessoa
		if (antes != null && tempo < antes.tempo())
			Trofeus.ganhar(p, "corrida");
		if (v.fim.venceuASombra() && !v.sombra.quem().equals(p.getUUID()))
			Trofeus.ganhar(p, "corrida_outro");
	}

	// ---------------------------------------------------------------- para as provas

	/** Em que fase esta pessoa está: "", "SOBE", "CONTA", "VALENDO" ou "FIM". */
	public static String testeFase(ServerPlayer p) {
		return CORRENDO.containsKey(p.getUUID()) ? CORRENDO.get(p.getUUID()).fase.name() : "";
	}

	public static @Nullable Porteira testeDaVez(ServerPlayer p) {
		final Volteio v = CORRENDO.get(p.getUUID());
		return v == null || v.relogio == null ? null : v.relogio.daVez();
	}

	public static List<Pista> testePistas(MinecraftServer s) {
		return List.copyOf(Pistas.de(s).todas());
	}

	public static @Nullable Pista testePista(ServerLevel mundo, BlockPos onde) {
		return Pistas.de(mundo.getServer()).daPorteira(mundo.dimension(), onde);
	}

	public static void testeEsquecer(MinecraftServer s) {
		CORRENDO.clear();
		final Pistas livro = Pistas.de(s);
		List.copyOf(livro.todas()).forEach(livro::tirar);
	}
}
