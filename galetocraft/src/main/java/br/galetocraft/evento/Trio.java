package br.galetocraft.evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.chefe.Prendas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Roda;
import br.galetocraft.desafio.TrioDaEscada;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Plano;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Celeiro;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * "Sumiu o milho!": no dia deles ({@link Calendario}), o Trio do Papo Furado leva o saco do celeiro de uma vila. Quem cuida do celeiro
 * ({@link Celeiro}) conta a quem passa; quem topa segue o grão que caiu do saco furado até o esconderijo, ouve o plano infalível do dia
 * ({@link Plano}) e luta contra os três. "Hoje não" também é resposta, e eles nunca mexem no que é de quem joga.
 * <p>
 * O que houve com cada vila e com cada pessoa fica gravado no mundo até o dia acabar ({@link Caso}); os três em carne e osso são a
 * {@link CenaDoTrio}, e só existem com alguém que topou por perto.
 */
public final class Trio {
	/** Até que hora do dia uma vila ainda pode dar pela falta do saco, em ticks. */
	private static final int DE_MANHA = 300, ATE = 11000;
	/** De quanto em quanto tempo quem cuida do celeiro chama a mesma pessoa de novo, e quanto se espera por ela no largo, em ticks. */
	private static final int DE_NOVO = 500, DEMORA = 400;
	/** Quem chega ao largo de repente chega antes da gente dele: este tanto de espera por ela, que ainda pode estar abrindo a porta. */
	private static final int ACORDA = 100;
	/** A que distância se conversa, quem está junto na hora da vitória, e de que distância do largo se entrega o saco se não há ninguém na rua. */
	private static final double ALCANCE = 12, JUNTO = 48, NO_LARGO = 14, ENTREGA = 7;
	private static final int CHAMADOS = 3;
	public static final String TROFEU = "trio";

	/** O que uma pessoa fez hoje: foi atrás deles, disse que hoje não, venceu ou perdeu e ainda não voltou à vila, ou já foi agradecida. */
	public enum Vez {
		FOI, HOJE_NAO, VENCEU, PERDEU, PAGO;

		static final Codec<Vez> CODEC = Codec.STRING.xmap(Vez::valueOf, Vez::name);

		boolean voltando() {
			return this == VENCEU || this == PERDEU;
		}
	}

	/**
	 * Um saco que sumiu.
	 *
	 * @param dia    {@link Dia#hoje}
	 * @param guarda quem cuida do celeiro
	 * @param trilha o rastro, da porteira ao esconderijo
	 * @param foram  o Trio já fugiu
	 */
	public record Caso(long dia, BlockPos praca, String estilo, Celeiro.Guarda guarda, Plano plano, List<BlockPos> trilha, boolean foram, Map<UUID, Vez> gente) {
		static final Codec<Caso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("dia").forGetter(Caso::dia), BlockPos.CODEC.fieldOf("praca").forGetter(Caso::praca),
				Codec.STRING.fieldOf("estilo").forGetter(Caso::estilo), Celeiro.Guarda.CODEC.fieldOf("guarda").forGetter(Caso::guarda),
				Codec.STRING.xmap(Plano::de, Plano::id).fieldOf("plano").forGetter(Caso::plano), BlockPos.CODEC.listOf().fieldOf("trilha").forGetter(Caso::trilha),
				Codec.BOOL.optionalFieldOf("foram", false).forGetter(Caso::foram),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Vez.CODEC).optionalFieldOf("gente", Map.of()).forGetter(Caso::gente)).apply(i, Caso::new));

		public BlockPos esconderijo() {
			return trilha.getLast();
		}

		public @Nullable Vez vez(ServerPlayer p) {
			return gente.get(p.getUUID());
		}

		Caso com(UUID quem, Vez vez) {
			final Map<UUID, Vez> g = new HashMap<>(gente);
			g.put(quem, vez);
			return new Caso(dia, praca, estilo, guarda, plano, trilha, foram, Map.copyOf(g));
		}

		Caso fugiram() {
			return new Caso(dia, praca, estilo, guarda, plano, trilha, true, gente);
		}
	}

	/** No mundo de cima: os casos de hoje, um por vila visitada. */
	private static final AttachmentType<List<Caso>> CASOS = AttachmentRegistry.create(GaletocraftMod.id("trio"), b -> b.persistent(Caso.CODEC.listOf()));
	/** Na pessoa: o dia em que ela já ouviu falar deles. */
	private static final AttachmentType<Long> SOUBE = AttachmentRegistry.create(GaletocraftMod.id("trio_soube"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** A procura do esconderijo de uma vila, e o que ela achou. */
	private static final class Procura {
		final Esconderijo onde;
		@Nullable List<BlockPos> trilha;

		Procura(Esconderijo onde) {
			this.onde = onde;
		}
	}

	// só com o mundo aberto; a chave é o meio da praça
	private static final Map<BlockPos, Procura> PROCURAS = new HashMap<>();
	private static final Map<BlockPos, CenaDoTrio> CENAS = new HashMap<>();
	private static final Map<UUID, Long> CHAMOU = new HashMap<>(), ESPERA = new HashMap<>();

	// ---------------------------------------------------------------- na rede

	/** Servidor → cliente: a conversa com quem cuida do celeiro. */
	public record Pedido(int entidade, BlockPos praca, String estilo) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("trio_pedido"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Pedido::entidade, BlockPos.STREAM_CODEC, Pedido::praca,
				ByteBufCodecs.STRING_UTF8, Pedido::estilo, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: vai atrás deles, ou hoje não. */
	public record Responder(BlockPos praca, boolean topa) implements CustomPacketPayload {
		public static final Type<Responder> TIPO = new Type<>(GaletocraftMod.id("trio_responder"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Responder> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Responder::praca, ByteBufCodecs.BOOL, Responder::topa, Responder::new);

		@Override
		public Type<Responder> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o grão no chão, para quem topou. Sem pontos, ele some. */
	public record Rastro(int cor, List<BlockPos> pontos) implements CustomPacketPayload {
		public static final Type<Rastro> TIPO = new Type<>(GaletocraftMod.id("trio_rastro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Rastro> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Rastro::cor, BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(128)),
				Rastro::pontos, Rastro::new);
		static final Rastro NENHUM = new Rastro(0, List.of());

		@Override
		public Type<Rastro> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o plano deles, e quem você leva. */
	public record Contar(BlockPos praca, String plano) implements CustomPacketPayload {
		public static final Type<Contar> TIPO = new Type<>(GaletocraftMod.id("trio_plano"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Contar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Contar::praca, ByteBufCodecs.STRING_UTF8, Contar::plano, Contar::new);

		@Override
		public Type<Contar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: para a Rinha, com estes. */
	public record Lutar(BlockPos praca, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("trio_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Lutar::praca,
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Lutar::vao, Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	private Trio() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Pedido.TIPO, Pedido.CODEC);
		PayloadTypeRegistry.playS2C().register(Rastro.TIPO, Rastro.CODEC);
		PayloadTypeRegistry.playS2C().register(Contar.TIPO, Contar.CODEC);
		PayloadTypeRegistry.playC2S().register(Responder.TIPO, Responder.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Responder.TIPO, (r, ctx) -> responder(ctx.player(), r.praca(), r.topa()));
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (l, ctx) -> lutar(ctx.player(), l.praca(), l.vao()));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> mostrarRastro(conexao.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(Trio::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> esquecer());
	}

	private static void esquecer() {
		PROCURAS.clear();
		CENAS.clear();
		CHAMOU.clear();
		ESPERA.clear();
	}

	// ---------------------------------------------------------------- os casos de hoje

	private static List<Caso> casos(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(CASOS, List.of());
	}

	static @Nullable Caso caso(ServerLevel mundo, BlockPos praca) {
		return casos(mundo).stream().filter(c -> c.praca().equals(praca)).findFirst().orElse(null);
	}

	/** O caso em que esta pessoa já respondeu alguma coisa hoje. */
	private static @Nullable Caso dela(ServerPlayer p) {
		return casos(p.level()).stream().filter(c -> c.vez(p) != null).findFirst().orElse(null);
	}

	private static void gravar(ServerLevel mundo, Caso novo) {
		final List<Caso> l = new ArrayList<>(casos(mundo));
		l.removeIf(c -> c.praca().equals(novo.praca()));
		l.add(novo);
		mundo.getServer().overworld().setAttached(CASOS, List.copyOf(l));
	}

	private static void tick(MinecraftServer servidor) {
		final ServerLevel mundo = servidor.overworld();
		final long agora = mundo.getGameTime();
		if (agora % 20 == 0) {
			virou(mundo);
			contar(mundo);
			procurar(mundo);
			for (Caso c : casos(mundo))
				cuidar(mundo, c);
		}
		if (agora % 4 == 0)
			achar(mundo);
		CENAS.values().removeIf(c -> !c.tick(mundo));
	}

	/** O dia acabou: quem já tinha lutado recebe o agradecimento mesmo sem ter voltado, e o rastro some. */
	private static void virou(ServerLevel mundo) {
		final long hoje = Dia.hoje(mundo);
		final List<Caso> velhos = casos(mundo).stream().filter(c -> c.dia() != hoje && !(CENAS.get(c.praca()) instanceof CenaDoTrio cena && cena.ocupados())).toList();
		if (velhos.isEmpty())
			return;
		mundo.setAttached(CASOS, casos(mundo).stream().filter(c -> !velhos.contains(c)).toList());
		for (Caso c : velhos) {
			c.gente().forEach((quem, vez) -> {
				if (vez.voltando())
					Prendas.dar(mundo, quem, prenda(mundo, c, vez));
				if (mundo.getServer().getPlayerList().getPlayer(quem) instanceof ServerPlayer p && vez == Vez.FOI) {
					ServerPlayNetworking.send(p, Rastro.NENHUM);
					if (!c.foram())
						p.sendSystemMessage(Textos.t("trio.apagou").withStyle(ChatFormatting.GRAY));
				}
			});
			if (CENAS.remove(c.praca()) instanceof CenaDoTrio cena)
				cena.sumir(mundo);
		}
	}

	private static boolean eHoje(ServerLevel mundo) {
		final int hora = (int) Math.floorMod(mundo.getDayTime(), 24000L);
		return Calendario.hoje(mundo) == Calendario.Evento.TRIO && hora >= DE_MANHA && hora <= ATE;
	}

	/** De manhã, uma linha só, para quem já conhece alguma vila. */
	private static void contar(ServerLevel mundo) {
		if (!eHoje(mundo))
			return;
		final long hoje = Dia.hoje(mundo);
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.getAttachedOrElse(SOUBE, -1L) != hoje && Vilas.achouAlguma(p)) {
				p.setAttached(SOUBE, hoje);
				if (dela(p) == null)
					Recados.avisar(p, Recados.Assunto.AVISO, Textos.t("trio.hoje"), ChatFormatting.GOLD, false, null);
			}
	}

	/** Alguém está numa vila no dia deles: foi o celeiro dela. */
	private static void procurar(ServerLevel mundo) {
		if (!eHoje(mundo)) {
			PROCURAS.clear();
			return;
		}
		for (ServerPlayer p : mundo.players()) {
			final Vila v = p.isSpectator() || dela(p) != null || EquipeTreinador.de(p).equipe().isEmpty() ? null : Vilas.daqui(mundo, p.blockPosition());
			if (v == null || PROCURAS.containsKey(v.praca()) || caso(mundo, v.praca()) != null || !TrioRegras.N.celeiros().containsKey(v.estilo()))
				continue;
			final Esconderijo e = Esconderijo.comecar(mundo, v.praca(), Dia.hoje(mundo));
			if (e != null)
				PROCURAS.put(v.praca(), new Procura(e));
		}
	}

	private static void achar(ServerLevel mundo) {
		for (Map.Entry<BlockPos, Procura> x : List.copyOf(PROCURAS.entrySet())) {
			final Procura q = x.getValue();
			if (q.trilha == null)
				q.trilha = q.onde.passo(mundo);
			final Celeiro.Guarda g = q.trilha == null ? null : Celeiro.escolher(mundo, x.getKey());
			final Vila v = g == null ? null : Vilas.daqui(mundo, x.getKey());
			if (v == null)
				continue;
			PROCURAS.remove(x.getKey());
			final int n = Plano.values().length;
			final Plano plano = Plano.values()[(Calendario.rodizio(Calendario.vez(mundo, 0), mundo.getSeed(), "trio", n) + casos(mundo).size()) % n];
			gravar(mundo, new Caso(Dia.hoje(mundo), v.praca(), v.estilo(), g, plano, q.trilha, false, Map.of()));
		}
	}

	// ---------------------------------------------------------------- na vila

	/** O que se guardava ali: "o milho", "a cevada". */
	public static Component grao(String estilo) {
		return Textos.t("trio.grao." + estilo);
	}

	private static void cuidar(ServerLevel mundo, Caso c) {
		final long agora = mundo.getGameTime();
		if (!c.foram() && Celeiro.chamar(mundo, c.praca(), c.guarda(), TrioRegras.N.chamaA(), p -> podeTopar(p) && agora >= CHAMOU.getOrDefault(p.getUUID(), 0L),
				Textos.t("trio.chama." + (1 + mundo.getRandom().nextInt(CHAMADOS)), grao(c.estilo()))) instanceof ServerPlayer p)
			CHAMOU.put(p.getUUID(), agora + DE_NOVO);
		if (c.gente().containsValue(Vez.VENCEU) || c.gente().containsValue(Vez.PERDEU)) {
			final PovoEntity ela = Celeiro.naRua(mundo, c.guarda());
			Celeiro.noLargo(mundo, c.praca(), c.guarda());
			for (ServerPlayer p : mundo.players())
				if (c.vez(p) instanceof Vez v && v.voltando() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))
					if (ela != null && p.closerThan(ela, ENTREGA) && ela.hasLineOfSight(p))
						entregar(mundo, p, ela);
					else if (!p.position().closerThan(Vec3.atBottomCenterOf(c.praca()), NO_LARGO))
						ESPERA.remove(p.getUUID());
					else if (agora > ESPERA.computeIfAbsent(p.getUUID(), k -> agora) + (ela == null ? ACORDA : DEMORA)) // já foi dormir, ou não acha o caminho
						entregar(mundo, p, null);
		}
		if (!c.foram() && !CENAS.containsKey(c.praca()) && !topou(mundo, c, CenaDoTrio.APARECEM).isEmpty() && mundo.isPositionEntityTicking(c.esconderijo()))
			CENAS.put(c.praca(), new CenaDoTrio(c));
	}

	/** Pode ir atrás deles: ainda não respondeu hoje, tem com quem lutar e não está ocupada. */
	private static boolean podeTopar(ServerPlayer p) {
		return dela(p) == null && !p.isSpectator() && !EquipeTreinador.de(p).equipe().isEmpty() && !GerenciadorRinhas.emRinha(p);
	}

	/** Quem foi atrás deles, ainda não lutou e está a tantos blocos do esconderijo. */
	static List<ServerPlayer> topou(ServerLevel mundo, Caso c, double longe) {
		return porPerto(mundo, c, longe, Vez.FOI);
	}

	private static List<ServerPlayer> porPerto(ServerLevel mundo, Caso c, double longe, Vez... quais) {
		final Vec3 la = Vec3.atBottomCenterOf(c.esconderijo());
		return mundo.players().stream().filter(p -> List.of(quais).contains(c.vez(p) == null ? Vez.PAGO : c.vez(p)) && !p.isSpectator() && p.position().closerThan(la, longe)).toList();
	}

	/** Clicaram em alguém: se é quem cuida do celeiro, ou um dos três, a conversa é esta. */
	public static boolean clicou(ServerPlayer p, PovoEntity quem) {
		for (CenaDoTrio cena : CENAS.values())
			if (cena.eDeles(quem)) {
				cena.clicou(p);
				return true;
			}
		final ServerLevel mundo = p.level();
		final Caso c = mundo.dimension() != Level.OVERWORLD ? null : casos(mundo).stream().filter(x -> Celeiro.naRua(mundo, x.guarda()) == quem).findFirst().orElse(null);
		if (c == null)
			return false;
		final Vez vez = c.vez(p);
		if (vez != null && vez.voltando())
			entregar(mundo, p, quem);
		else if (vez == Vez.FOI && !c.foram())
			dizerOnde(p, c, quem);
		else if (!c.foram() && podeTopar(p))
			ServerPlayNetworking.send(p, new Pedido(quem.getId(), c.praca(), c.estilo()));
		else
			return false;
		return true;
	}

	private static void responder(ServerPlayer p, BlockPos praca, boolean topa) {
		final ServerLevel mundo = p.level();
		final Caso c = mundo.dimension() != Level.OVERWORLD ? null : caso(mundo, praca);
		final PovoEntity ela = c == null ? null : Celeiro.naRua(mundo, c.guarda());
		if (c == null || c.foram() || !podeTopar(p) || ela == null || !ela.closerThan(p, ALCANCE + 4))
			return;
		gravar(mundo, c.com(p.getUUID(), topa ? Vez.FOI : Vez.HOJE_NAO));
		if (!topa) {
			Celeiro.falar(ela, p, Textos.t("trio.hoje_nao"));
			return;
		}
		dizerOnde(p, c, ela);
		mostrarRastro(p);
	}

	/** De que lado o rastro começa: no balão dela e na conversa, para quem piscar. */
	private static void dizerOnde(ServerPlayer p, Caso c, PovoEntity ela) {
		final BlockPos comeco = c.trilha().getFirst();
		final Component onde = Textos.t("trio.onde", Rumo.nome(p.position(), comeco), Rumo.longe(p.position(), comeco));
		Celeiro.falar(ela, p, onde);
		p.sendSystemMessage(br.galetocraft.galista.GalistaEntity.noChat(ela.getName().getString(), onde));
	}

	private static void mostrarRastro(ServerPlayer p) {
		final Caso c = dela(p);
		if (c != null && c.vez(p) == Vez.FOI && !c.foram() && ServerPlayNetworking.canSend(p, Rastro.TIPO))
			ServerPlayNetworking.send(p, new Rastro(TrioRegras.N.celeiros().get(c.estilo()).cor(), c.trilha()));
	}

	/** Ela voltou à vila: com o saco, ou só com a história. */
	private static void entregar(ServerLevel mundo, ServerPlayer p, @Nullable PovoEntity ela) {
		final Caso c = dela(p);
		final Vez vez = c == null ? null : c.vez(p);
		if (vez == null || !vez.voltando())
			return;
		gravar(mundo, c.com(p.getUUID(), Vez.PAGO));
		if (ela != null)
			Celeiro.falar(ela, p, Textos.t(vez == Vez.VENCEU ? "trio.voltou" : "trio.tentou", grao(c.estilo())));
		Prendas.dar(mundo, p.getUUID(), prenda(mundo, c, vez));
	}

	private static Prendas.Prenda prenda(ServerLevel mundo, Caso c, Vez vez) {
		final boolean venceu = vez == Vez.VENCEU;
		final Vila vila = Vilas.conhecida(mundo, c.praca());
		return new Prendas.Prenda(venceu ? "trio.premio" : "trio.consolo", vila == null ? Textos.t("trio.uma_vila") : vila.nome(), venceu ? TROFEU : "",
				Stream.concat(Collections.nCopies(TrioRegras.N.pratos()[venceu ? 0 : 1], TrioRegras.N.prato(c.estilo())).stream(), Stream.of(venceu ? "espiga_media" : "espiga_pequena")).toList(), Optional.empty());
	}

	// ---------------------------------------------------------------- a luta

	static void contarPlano(ServerPlayer p, Caso c) {
		ServerPlayNetworking.send(p, new Contar(c.praca(), c.plano().id()));
	}

	private static void lutar(ServerPlayer p, BlockPos praca, List<UUID> vao) {
		final ServerLevel mundo = p.level();
		final Caso c = mundo.dimension() != Level.OVERWORLD ? null : caso(mundo, praca);
		final CenaDoTrio cena = c == null ? null : CENAS.get(praca);
		if (cena == null || c.foram() || c.vez(p) != Vez.FOI || !cena.prontos() || GerenciadorRinhas.emRinha(p) || !cena.chefe().closerThan(p, ALCANCE + 2))
			return;
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final List<Guardado> seus = vao.stream().distinct().map(eq::achar).filter(Objects::nonNull).toList();
		if (seus.isEmpty())
			return;
		final Textos.Lingua l = Textos.Lingua.de(p);
		final Desafio d = c.plano().armar(new Desafio(Desafio.Tipo.TRIO, Textos.em(l, "trio.nome"), Textos.em(l, "trio.curto"),
				TrioRegras.N.time(c.plano(), seus.stream().map(g -> DadosGaletocraft.get().especie(g.especie())).toList(), TrioDaEscada.nivel(seus), p.getRandom()))
				.falando(Textos.em(l, "trio.abre", c.plano().nome(l))).nofim(Textos.em(l, "trio.fim.perdeu"), Textos.em(l, "trio.fim.deixou")).aoVencer(Textos.em(l, "trio.fim.venceu"))
				.comandadoPor(TrioRegras.N.comandante())).com(cena.chefe()).aoTerminar(r -> acabou(mundo, praca, r));
		final Vec3 lugar = Roda.lugar(p, cena.chefe().position(), true);
		if (lugar != null && GerenciadorRinhas.iniciar(p, d.em(lugar), seus.stream().map(Guardado::id).toList()))
			cena.lutar(mundo, p);
		else
			cena.chefe().dizer(Textos.t("galista.nao_cabe"));
	}

	private static void acabou(ServerLevel mundo, BlockPos praca, EventosRinha.Resultado r) {
		final Caso c = caso(mundo, praca);
		final CenaDoTrio cena = CENAS.get(praca);
		if (c == null)
			return;
		if (r.fim() == EventosRinha.Fim.INTERROMPIDA) { // o mundo atrapalhou: esta luta não aconteceu
			if (cena != null)
				cena.esperar(mundo);
			return;
		}
		final ServerPlayer p = r.jogador();
		Caso novo = c.com(p.getUUID(), r.venceu() ? Vez.VENCEU : Vez.PERDEU);
		if (r.venceu())
			for (ServerPlayer amigo : porPerto(mundo, c, JUNTO, Vez.FOI, Vez.PERDEU)) // quem já perdeu e ficou para ver também vence junto
				novo = novo.com(amigo.getUUID(), Vez.VENCEU);
		final boolean fogem = r.venceu() || topou(mundo, novo, JUNTO).isEmpty();
		if (fogem)
			novo = novo.fugiram();
		gravar(mundo, novo);
		final Vila vila = Vilas.conhecida(mundo, praca);
		for (ServerPlayer q : mundo.players()) {
			final Vez vez = novo.vez(q);
			if (vez == null || vez == c.vez(q) && !(fogem && vez == Vez.FOI))
				continue;
			ServerPlayNetworking.send(q, Rastro.NENHUM);
			GerenciadorRinhas.dizer(q, vez == Vez.FOI ? Textos.t("trio.ja_foram").withStyle(ChatFormatting.GRAY)
					: Textos.t(vez == Vez.VENCEU ? "trio.leve" : "trio.conte", vila == null ? Textos.t("trio.uma_vila") : vila.nome()).withStyle(ChatFormatting.GOLD));
			if (vez == Vez.VENCEU && vila != null)
				Vilas.agradecer(mundo, vila, q.getName().getString());
		}
		if (cena == null)
			return;
		if (fogem)
			cena.despedir(mundo, p, r.venceu());
		else
			cena.esperar(mundo);
	}

	// ---------------------------------------------------------------- para as provas

	/** Só para o teste automático: como se hoje ainda não tivesse havido nada. */
	public static void testeEsquecer(ServerLevel mundo) {
		CENAS.values().forEach(c -> c.sumir(mundo));
		esquecer();
		mundo.getServer().overworld().removeAttached(CASOS);
		mundo.players().forEach(p -> {
			p.removeAttached(SOUBE);
			ServerPlayNetworking.send(p, Rastro.NENHUM);
		});
	}

	/** Só para o teste automático: como está a procura do esconderijo desta vila, e o que falta aos cantos que não servem. */
	public static String testeProcura(ServerLevel mundo, BlockPos praca) {
		final Procura q = PROCURAS.get(praca);
		final Esconderijo de_novo = Esconderijo.comecar(mundo, praca, Dia.hoje(mundo));
		return (q == null ? "não procura" : q.trilha != null ? "falta quem cuide do celeiro" : "procurando") + "; cantos: " + (de_novo == null ? "sem porteira" : de_novo.testeConta(mundo));
	}

	public static List<Caso> testeCasos(ServerLevel mundo) {
		return casos(mundo);
	}

	/** Só para o teste automático: troca o plano de hoje. */
	public static void testePlano(ServerLevel mundo, BlockPos praca, Plano plano) {
		final Caso c = caso(mundo, praca);
		gravar(mundo, new Caso(c.dia(), c.praca(), c.estilo(), c.guarda(), plano, c.trilha(), c.foram(), c.gente()));
		if (CENAS.remove(praca) instanceof CenaDoTrio cena)
			cena.sumir(mundo);
	}

	/** Só para o teste automático: o que esta pessoa fez hoje (null = nada ainda). */
	public static void testeVez(ServerPlayer p, BlockPos praca, @Nullable Vez vez) {
		final Caso c = caso(p.level(), praca);
		final Map<UUID, Vez> g = new HashMap<>(c.gente());
		g.remove(p.getUUID());
		if (vez != null)
			g.put(p.getUUID(), vez);
		gravar(p.level(), new Caso(c.dia(), c.praca(), c.estilo(), c.guarda(), c.plano(), c.trilha(), false, Map.copyOf(g)));
	}

	/** Só para o teste automático: ela topa, esteja onde estiver. */
	public static void testeTopa(ServerPlayer p, BlockPos praca) {
		testeVez(p, praca, Vez.FOI);
		mostrarRastro(p);
	}

	public static @Nullable CenaDoTrio testeCena(BlockPos praca) {
		return CENAS.get(praca);
	}
}
