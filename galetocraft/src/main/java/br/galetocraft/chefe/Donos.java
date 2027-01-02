package br.galetocraft.chefe;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.DonosRegras.Dono;
import br.galetocraft.desafio.Roda;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.Premios;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.BuscaDeLugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.GaloDoTelhado;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os Donos do Pedaço: seis Caipiras que mandam cada um no canto dele ({@link DonosRegras}). O canto é procurado uma vez em cada mundo, aos
 * poucos e só pelo bioma; o ponto certo é escolhido quando alguém chega lá e o terreno existe ({@link Clareira}). Quem passa por perto fica
 * sabendo dele, e o mapa passa a mostrá-lo. Tocar nele, ou jogar um galeto, abre a placa com a regra da luta. Vencido, ele dá o desenho
 * dele para o estandarte e, daí em diante, acena quando aquela pessoa chega.
 */
public final class Donos implements ChefeNoMundo {
	public static final String TIPO = "dono";
	/** O desenho de quem venceu os seis. */
	public static final String TODOS = "donos";
	private static final DonosRegras N = DonosRegras.N;
	/** Até aqui dá para falar com ele; daqui ele repara em quem chega, e a esta distância a pessoa já foi embora. */
	private static final double ALCANCE = 12, REPARA = 14, FOI_EMBORA = 40;
	/** Pontos olhados entre uma consulta e outra ao relógio, e quantos ticks até tentar de novo um canto sem chão que sirva. */
	private static final int LOTE = 8, OUTRA_VEZ = 600;
	/** Sem chão que sirva no meio do canto, ele olha em volta, primeiro a esta distância, depois mais longe. */
	private static final int[] AO_LADO = { 40, 72 };

	/** O canto de um Dono neste mundo: o que a procura achou e, depois que alguém chegou lá, onde ele fica em pé. */
	record Canto(BlockPos centro, Optional<BlockPos> ponto) {
		static final Codec<Canto> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("centro").forGetter(Canto::centro),
				BlockPos.CODEC.optionalFieldOf("ponto").forGetter(Canto::ponto)).apply(i, Canto::new));

		BlockPos aqui() {
			return ponto.orElse(centro);
		}
	}

	/** Os cantos deste mundo, e quem já foi procurado: quem não está neles não tem lugar aqui. */
	record Cantos(Map<String, Canto> achados, List<String> procurados) {
		static final Codec<Cantos> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Canto.CODEC).optionalFieldOf("achados", Map.of()).forGetter(Cantos::achados),
				Codec.STRING.listOf().optionalFieldOf("procurados", List.of()).forGetter(Cantos::procurados)).apply(i, Cantos::new));
		static final Cantos NENHUM = new Cantos(Map.of(), List.of());
	}

	/** No mundo de cima. */
	private static final AttachmentType<Cantos> CANTOS = AttachmentRegistry.create(GaletocraftMod.id("donos_lugares"), b -> b.persistent(Cantos.CODEC));
	/** No jogador: de quem ele já sabe, e o dia em que venceu cada um pela última vez. */
	private static final AttachmentType<List<String>> CONHECE = AttachmentRegistry.create(GaletocraftMod.id("donos_conhecidos"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
	private static final AttachmentType<Map<String, Long>> VENCEU = AttachmentRegistry.create(GaletocraftMod.id("donos_vencidos"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());

	// só com o mundo aberto
	private static @Nullable BuscaDeLugares<Holder<Biome>> busca;
	private static final Map<String, Presenca> CORPOS = new HashMap<>();
	/** Quem luta com cada um agora, e quem já foi avisado de que tem de esperar. */
	private static final Map<String, UUID> LUTANDO = new HashMap<>(), ACABANDO = new HashMap<>();
	private static final Map<String, Set<UUID>> ESPERAM = new HashMap<>(), VIU = new HashMap<>();
	private static final Map<String, Long> TENTAR = new HashMap<>();

	private Donos() {}

	/** Servidor → cliente: a placa dele. {@code hoje}: já se venceram hoje, e agora é só pela diversão. */
	public record Abrir(int entidade, String quem, boolean hoje) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("dono_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade, ByteBufCodecs.STRING_UTF8, Abrir::quem,
				ByteBufCodecs.BOOL, Abrir::hoje, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: vamos! Quem vai, na ordem em que entra. */
	public record Lutar(int entidade, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("dono_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lutar::entidade,
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Lutar::vao, Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		ChefesNoMundo.registrar(TIPO, new Donos());
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (r, ctx) -> lutar(ctx.player(), r));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> comecarBusca(s.overworld()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			busca = null;
			for (Map<?, ?> m : List.of(CORPOS, LUTANDO, ACABANDO, ESPERAM, VIU, TENTAR))
				m.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Donos::tick);
		Lugares.fonte((p, saida) -> {
			final Cantos c = cantos(p.level());
			conhecidos(p).stream().filter(c.achados()::containsKey).filter(N.donos()::containsKey).forEach(id -> saida.accept(
					new Lugares.Lugar("chefe", net.minecraft.world.level.Level.OVERWORLD, c.achados().get(id).aqui(), Textos.t("dono.lugar", N.dono(id).nome(), N.dono(id).nivel()))));
		});
	}

	// ---------------------------------------------------------------- quem sabe o quê

	private static Cantos cantos(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(CANTOS, Cantos.NENHUM);
	}

	/** Os Donos de que este jogador já sabe, na ordem em que soube. */
	private static List<String> conhecidos(ServerPlayer p) {
		return p.getAttachedOrElse(CONHECE, List.of());
	}

	public static boolean venceu(Player p, String especie) {
		return Trofeus.tem(p, N.dono(especie).trofeu());
	}

	/** O Dono que vem depois para este jogador, e onde ele mora; vazio se faltam só os que não têm lugar neste mundo. */
	public record Proximo(Dono dono, BlockPos onde) {}

	/** O de nível mais baixo que ele ainda não venceu. */
	public static Optional<Proximo> proximo(ServerPlayer p) {
		final Map<String, Canto> achados = cantos(p.level()).achados();
		return N.donos().values().stream().filter(d -> achados.containsKey(d.especie()) && !venceu(p, d.especie())).findFirst().map(d -> new Proximo(d, achados.get(d.especie()).aqui()));
	}

	/** O Bando dele já é páreo para um Dono? */
	public static boolean pareo(Player p) {
		return EquipeTreinador.de(p).equipe().stream().anyMatch(g -> g.individuo().nivel() >= N.aPartirDoNivel());
	}

	// ---------------------------------------------------------------- onde eles moram

	private static void comecarBusca(ServerLevel mundo) {
		final Cantos c = cantos(mundo);
		final Map<String, List<String>> faltam = new LinkedHashMap<>();
		N.donos().values().stream().filter(d -> !c.procurados().contains(d.especie())).forEach(d -> faltam.put(d.especie(), d.biomas()));
		busca = faltam.isEmpty() ? null : GaloDoTelhado.busca(mundo, mundo.getRespawnData().pos(), N.longeDoComeco(), N.raio(), N.longeUmDoOutro(), N.folga(), faltam);
	}

	/** Um pedaço da procura, em cada tick; no fim ela vai para o mundo e não se repete. */
	private static void procurar(ServerLevel mundo) {
		final long ate = System.nanoTime() + (long) (N.milissegundosPorTick() * 1e6);
		do
			for (int i = 0; i < LOTE; i++)
				busca.andar();
		while (!busca.acabou() && System.nanoTime() < ate);
		if (!busca.acabou())
			return;
		final Map<String, Canto> l = new TreeMap<>(cantos(mundo).achados());
		busca.achados().forEach((id, onde) -> l.putIfAbsent(id, new Canto(onde.atY(mundo.getSeaLevel()), Optional.empty())));
		mundo.setAttached(CANTOS, new Cantos(Map.copyOf(l), List.copyOf(N.donos().keySet())));
		busca = null;
	}

	/** Onde ele fica em pé: o ponto de antes, se ainda serve; senão, o melhor chão dali. Null = o terreno ainda não chegou, ou ali não há onde. */
	private static @Nullable BlockPos ponto(ServerLevel mundo, Dono d, Canto c) {
		final BlockPos antes = c.ponto().orElse(null);
		if (antes != null && (!mundo.isPositionEntityTicking(antes) || Clareira.serve(mundo, antes)))
			return antes;
		final long agora = mundo.getGameTime();
		if (!Clareira.chegou(mundo, c.centro()) || agora < TENTAR.getOrDefault(d.especie(), 0L))
			return null;
		TENTAR.put(d.especie(), agora + OUTRA_VEZ);
		BlockPos novo = Clareira.escolher(mundo, c.centro(), d.biomas(), d.boca());
		for (int i = 0; i < 8 * AO_LADO.length && novo == null; i++) {
			final int longe = AO_LADO[i / 8];
			final BlockPos lado = c.centro().offset((int) (Math.cos(i * Math.PI / 4) * longe), 0, (int) (Math.sin(i * Math.PI / 4) * longe));
			if (Clareira.chegou(mundo, lado))
				novo = Clareira.escolher(mundo, lado, d.biomas(), d.boca());
		}
		if (novo == null) {
			GaletocraftMod.LOGGER.debug("O canto de {} ({}) não tem chão que sirva", d.nome(), c.centro());
			return null;
		}
		final Cantos todos = cantos(mundo);
		final Map<String, Canto> l = new TreeMap<>(todos.achados());
		l.put(d.especie(), new Canto(c.centro(), Optional.of(novo)));
		mundo.getServer().overworld().setAttached(CANTOS, new Cantos(Map.copyOf(l), todos.procurados()));
		return novo;
	}

	// ---------------------------------------------------------------- no mundo

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		if (busca != null)
			procurar(mundo);
		if (s.getTickCount() % 20 == 0)
			cantos(mundo).achados().forEach((id, canto) -> {
				if (N.dono(id) != null)
					olhar(mundo, N.dono(id), canto);
			});
	}

	private static void olhar(ServerLevel mundo, Dono d, Canto c) {
		final List<ServerPlayer> perto = mundo.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && longe(p, c.aqui()) <= N.conheceA()).toList();
		final Presenca corpo = CORPOS.computeIfAbsent(d.especie(), k -> new Presenca());
		if (perto.isEmpty() && corpo.corpo() == null)
			return;
		perto.forEach(p -> conhecer(p, d, c));
		if (LUTANDO.containsKey(d.especie()) || naCena(mundo, d.especie())) {
			esperar(mundo, d, c.aqui());
			return;
		}
		ESPERAM.remove(d.especie());
		if (!HabitatGaletos.horarioCerto(d.hora(), mundo)) {
			dormir(mundo, d, corpo);
			return;
		}
		final BlockPos onde = corpo.corpo() != null ? c.aqui() : ponto(mundo, d, c);
		final GaloEntity g = onde == null ? null : corpo.olhar(mundo, Vec3.atBottomCenterOf(onde), () -> nascer(mundo, d, onde));
		if (g != null)
			cumprimentar(mundo, d, g);
	}

	private static double longe(Player p, BlockPos onde) {
		return Math.hypot(p.getX() - onde.getX() - 0.5, p.getZ() - onde.getZ() - 0.5);
	}

	private static @Nullable GaloEntity nascer(ServerLevel mundo, Dono d, BlockPos onde) {
		return ChefesNoMundo.nascer(mundo, TIPO + ":" + d.especie(), d.especie(), d.ele(mundo.getRandom()).individuo(), Vec3.atBottomCenterOf(onde), mundo.getRandom().nextFloat() * 360, N.tamanho(), 3);
	}

	/** Passou a hora dele: some com um brilho, e quem está por perto fica sabendo quando volta. */
	private static void dormir(ServerLevel mundo, Dono d, Presenca corpo) {
		final GaloEntity g = corpo.corpo();
		if (g == null)
			return;
		mundo.sendParticles(Miudos.NUVEM, g.getX(), g.getY() + g.getBbHeight() / 2, g.getZ(), 16, 0.4, 0.4, 0.4, 0.02);
		for (ServerPlayer p : mundo.players())
			if (p.distanceTo(g) < FOI_EMBORA)
				p.displayClientMessage(Textos.t("dono.dormiu", d.nome()).withStyle(ChatFormatting.GRAY), true);
		corpo.tirar();
	}

	private static void conhecer(ServerPlayer p, Dono d, Canto c) {
		final List<String> l = conhecidos(p);
		if (l.contains(d.especie()))
			return;
		final List<String> mais = new ArrayList<>(l);
		mais.add(d.especie());
		p.setAttached(CONHECE, List.copyOf(mais));
		Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("noite".equals(d.hora()) ? "dono.conheceu.noite" : "dono.conheceu", d.nome(), d.nivel()), ChatFormatting.GOLD, false, c.aqui());
	}

	/** Quem chega enquanto outra pessoa luta com ele lê que tem de esperar, uma vez em cada luta. */
	private static void esperar(ServerLevel mundo, Dono d, BlockPos onde) {
		final UUID quem = LUTANDO.getOrDefault(d.especie(), ACABANDO.get(d.especie())); // na cena do fim, quem acabou de lutar
		if (quem == null)
			return;
		final Player luta = mundo.getPlayerByUUID(quem);
		for (ServerPlayer p : mundo.players())
			if (!p.getUUID().equals(quem) && !p.isSpectator() && longe(p, onde) < 24 && ESPERAM.computeIfAbsent(d.especie(), k -> new HashSet<>()).add(p.getUUID()))
				p.displayClientMessage((luta == null ? Textos.t("dono.espere") : Textos.t("dono.espere.quem", d.nome(), luta.getName())).withStyle(ChatFormatting.GRAY), true);
	}

	/** Ele repara em quem chega: bate o pé para quem ainda vai enfrentá-lo e acena para quem já o venceu. */
	private static void cumprimentar(ServerLevel mundo, Dono d, GaloEntity g) {
		final Set<UUID> viu = VIU.computeIfAbsent(d.especie(), k -> new HashSet<>());
		viu.removeIf(id -> !(mundo.getPlayerByUUID(id) instanceof Player p) || p.distanceTo(g) > FOI_EMBORA);
		for (ServerPlayer p : mundo.players()) {
			if (p.isSpectator() || !p.isAlive() || p.distanceTo(g) > REPARA || GerenciadorRinhas.emRinha(p) || !g.hasLineOfSight(p) || !viu.add(p.getUUID()))
				continue;
			g.getNavigation().stop();
			final float giro = (float) Math.toDegrees(Math.atan2(p.getZ() - g.getZ(), p.getX() - g.getX())) - 90;
			g.setYRot(giro);
			g.setYBodyRot(giro);
			g.getLookControl().setLookAt(p, 60, 60);
			if (venceu(p, d.especie())) {
				g.cantar();
				mundo.sendParticles(Miudos.BRILHO, g.getX(), g.getY() + g.getBbHeight(), g.getZ(), 7, 0.5, 0.3, 0.5, 0);
				p.displayClientMessage(Textos.t("dono.acena", d.nome()).withStyle(ChatFormatting.GREEN), true);
			} else
				g.tocar(GaloEntity.EXIBIR);
			return;
		}
	}

	// ---------------------------------------------------------------- a luta

	@Override
	public Component nome(String quem) {
		final Dono d = N.dono(quem);
		return Component.literal(d == null ? quem : d.nome());
	}

	@Override
	public void lancar(ServerPlayer p, GaloEntity corpo, String quem) {
		final Dono d = N.dono(quem);
		if (d == null || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty())
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
		else
			ServerPlayNetworking.send(p, new Abrir(corpo.getId(), d.especie(), venceuHoje(p, d)));
	}

	private static boolean venceuHoje(ServerPlayer p, Dono d) {
		return p.getAttachedOrElse(VENCEU, Map.of()).getOrDefault(d.especie(), Long.MIN_VALUE) == Dia.hoje(p.level());
	}

	private static void lutar(ServerPlayer p, Lutar r) {
		if (!(p.level().getEntity(r.entidade()) instanceof GaloEntity g) || !(ChefesNoMundo.de(g) instanceof Donos) || !g.isAlive() || g.distanceTo(p) > ALCANCE || !p.isAlive() || p.isSpectator()
				|| GerenciadorRinhas.emRinha(p))
			return;
		final Dono d = N.dono(g.chefe());
		final Set<UUID> bando = EquipeTreinador.de(p).equipe().stream().map(EquipeTreinador.Guardado::id).collect(Collectors.toSet());
		final List<UUID> vao = r.vao().stream().filter(bando::contains).distinct().toList();
		if (d == null || vao.isEmpty() || LUTANDO.containsKey(d.especie()))
			return;
		final Vec3 lugar = Roda.lugar(p, g.position(), false);
		final Desafio luta = new Desafio(Desafio.Tipo.DONO, d.nome(), d.nome(), d.time(p.getRandom()))
				.falando(Textos.em(p, "dono.abertura", d.nome()))
				.nofim(Textos.em(p, "dono.fim.perdeu", d.nome()), Textos.em(p, "dono.fim.deixou", d.nome()))
				.aoVencer(Textos.em(p, "dono.fim.venceu", d.nome()))
				.comMote(d.mote(), null)
				.comChefe(Chefes.dono(d.nome(), d.vigor()))
				.comandadoPor(new Comandante(0.3, 0, 0))
				.em(lugar)
				.aoTerminar(f -> acabou(f, d));
		if (venceuHoje(p, d))
			luta.semXp().semTempera();
		LUTANDO.put(d.especie(), p.getUUID());
		if (lugar != null && GerenciadorRinhas.iniciar(p, luta, vao)) {
			CORPOS.computeIfAbsent(d.especie(), k -> new Presenca()).tirar();
			g.discard(); // o que luta é a cópia dele na arena
		} else {
			LUTANDO.remove(d.especie());
			p.displayClientMessage(Textos.t("galista.nao_cabe").withStyle(ChatFormatting.GOLD), true);
		}
	}

	/** A cena do fim da luta com ele ainda corre: o corpo que lutou está na arena, e o do mundo ainda não volta. */
	private static boolean naCena(ServerLevel mundo, String qual) {
		final UUID quem = ACABANDO.get(qual);
		if (quem != null && mundo.getServer().getPlayerList().getPlayer(quem) instanceof ServerPlayer p && GerenciadorRinhas.emCena(p))
			return true;
		ACABANDO.remove(qual);
		return false;
	}

	private static void acabou(EventosRinha.Resultado r, Dono d) {
		LUTANDO.remove(d.especie());
		ACABANDO.put(d.especie(), r.jogador().getUUID());
		if (!r.venceu())
			return;
		final ServerPlayer p = r.jogador();
		final Map<String, Long> dias = new TreeMap<>(p.getAttachedOrElse(VENCEU, Map.of()));
		final Long antes = dias.put(d.especie(), Dia.hoje(p.level()));
		if (antes == null || antes != Dia.hoje(p.level()))
			Premios.dar(p, antes == null ? "dono" : "dono_de_novo");
		p.setAttached(VENCEU, Map.copyOf(dias));
		VIU.computeIfAbsent(d.especie(), k -> new HashSet<>()).remove(p.getUUID()); // quando ele voltar, já acena
		Trofeus.ganhar(p, d.trofeu());
		if (N.donos().keySet().stream().allMatch(id -> venceu(p, id)))
			Trofeus.ganhar(p, TODOS);
	}

	// ---------------------------------------------------------------- para as provas

	/** A procura dos cantos já acabou neste mundo? */
	public static boolean testeProcurou() {
		return busca == null;
	}

	/** Onde mora cada um. */
	public static Map<String, BlockPos> testeLugares(ServerLevel mundo) {
		return cantos(mundo).achados().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().aqui()));
	}

	/** Os que já têm o ponto certo, escolhido no terreno. */
	public static Set<String> testeFirmes(ServerLevel mundo) {
		return cantos(mundo).achados().entrySet().stream().filter(e -> e.getValue().ponto().isPresent()).map(Map.Entry::getKey).collect(Collectors.toSet());
	}

	/** Este mora aqui, e em mais nenhum lugar. */
	public static void testeMorar(ServerLevel mundo, String especie, BlockPos onde) {
		final Map<String, Canto> l = new TreeMap<>(cantos(mundo).achados());
		l.put(especie, new Canto(onde, Optional.of(onde)));
		mundo.getServer().overworld().setAttached(CANTOS, new Cantos(Map.copyOf(l), List.copyOf(N.donos().keySet())));
		busca = null;
	}

	/** Ninguém mora em lugar nenhum, e este jogador não sabe de ninguém nem venceu ninguém. */
	public static void testeEsquecer(ServerPlayer p) {
		p.level().getServer().overworld().removeAttached(CANTOS);
		p.removeAttached(CONHECE);
		p.removeAttached(VENCEU);
		CORPOS.values().forEach(Presenca::tirar);
		busca = null;
	}

	/** Como se esta pessoa lutasse com ele agora (null = ninguém luta). */
	public static void testeOutroLuta(String especie, @Nullable UUID quem) {
		if (quem == null)
			LUTANDO.remove(especie);
		else {
			LUTANDO.put(especie, quem);
			CORPOS.computeIfAbsent(especie, k -> new Presenca()).tirar();
		}
	}

	/** Como se a última vitória sobre ele tivesse sido noutro dia. */
	public static void testeOutroDia(ServerPlayer p) {
		p.removeAttached(VENCEU);
	}

	public static @Nullable GaloEntity testeCorpo(String especie) {
		final Presenca c = CORPOS.get(especie);
		return c == null ? null : c.corpo();
	}

	public static List<String> testeConhecidos(ServerPlayer p) {
		return conhecidos(p);
	}
}
