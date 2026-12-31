package br.galetocraft.chefe;

import br.galetocraft.captura.Escolhido;
import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Roda;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.GaloEntity.FeitoCasa;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.Premios;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Vila;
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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A casa que não estava ali ontem: de noite, na mata fechada, um Cabacocó se faz de cabana perto de quem passa, de janela acesa e chaminé
 * fumegando. Quem bate na porta luta com ela, no nível do Bando. Quem vence escolhe: ela vem junto, ou vai morar na beira de uma vila
 * ({@link CasasNasVilas}). Ao amanhecer ela não está mais lá; quem a venceu e não respondeu a reencontra numa das noites seguintes.
 */
public final class CasaDaMata implements ChefeNoMundo {
	public static final String TIPO = "casa";
	/** O desenho de quem a venceu. */
	public static final String TROFEU = "casa";
	private static final CasaRegras N = CasaRegras.N;
	/** Até aqui dá para falar com ela; daqui se ouve a porta ranger; quem está até aqui também teve a noite da casa. */
	private static final double ALCANCE = 14, RANGE = 11, TAMBEM = 64;
	/** Quem lhe deve a resposta e está até aqui a segura no lugar, mesmo de dia. */
	private static final double ESPERA = 24;
	/** Da batida na porta até ela se levantar, e até a luta; quanto dura a alegria de quem vai junto; e de quanto em quanto ela lembra que espera (ticks). */
	private static final int LEVANTA = 22, LUTA = 56, FESTA = 44, LEMBRA = 160;
	/** Em quantos lados da pessoa ela procura uma clareira de cada vez. */
	private static final int LADOS = 6;
	/** Quem volta a uma pessoa não escolhe a mata: qualquer chão serve. */
	private static final List<String> QUALQUER = List.of("#minecraft:is_overworld");

	/**
	 * O que cada pessoa tem com ela.
	 *
	 * @param ultima  o dia ({@link Dia}) da última casa
	 * @param vencida a que ela venceu e a quem ainda não respondeu
	 */
	record Historia(long ultima, Optional<Individuo> vencida) {
		static final Historia NENHUMA = new Historia(Long.MIN_VALUE / 2, Optional.empty());
		static final Codec<Historia> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("ultima", NENHUMA.ultima()).forGetter(Historia::ultima),
				Individuo.CODEC.optionalFieldOf("vencida").forGetter(Historia::vencida)).apply(i, Historia::new));
	}

	private static final AttachmentType<Historia> HISTORIA = AttachmentRegistry.create(GaletocraftMod.id("casa_da_mata"), b -> b.persistent(Historia.CODEC).copyOnDeath());

	/** Uma casa que está na mata agora. Não se guarda no mundo: amanhã ela não estaria ali. */
	private static final class Cabana {
		final BlockPos onde;
		final float giro;
		final Individuo ela;
		final Presenca corpo = new Presenca();
		final Set<UUID> ouviram = new HashSet<>();
		/** Quem bateu na porta, e em que tick do servidor. */
		@Nullable UUID bateu;
		int desde;
		/** Quem luta com ela agora, e quem ainda vê a cena do fim: até lá, a casa é a que está na arena. */
		@Nullable UUID luta, cena;
		/** Quem a venceu e ainda não respondeu, e se a pergunta já se abriu sozinha. */
		@Nullable UUID responde;
		boolean perguntou;

		Cabana(BlockPos onde, float giro, Individuo ela) {
			this.onde = onde;
			this.giro = giro;
			this.ela = ela;
		}

		double longe(ServerPlayer p) {
			return Math.hypot(p.getX() - onde.getX() - 0.5, p.getZ() - onde.getZ() - 0.5);
		}
	}

	private static final List<Cabana> CABANAS = new ArrayList<>();
	/** As que já são de alguém: o corpo canta mais um pouco, até o tick marcado, e some. */
	private static final Map<GaloEntity, Integer> VAO_JUNTO = new HashMap<>();

	/** Servidor → cliente: ela quer saber. {@code vila} é onde ela pode morar; vazio = nenhuma vila serve. */
	public record Abrir(int entidade, int nivel, Optional<Component> vila) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("casa"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade, ByteBufCodecs.VAR_INT, Abrir::nivel,
				ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Abrir::vila, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: vem comigo, ou vai morar na vila. */
	public record Responder(int entidade, boolean vem) implements CustomPacketPayload {
		public static final Type<Responder> TIPO = new Type<>(GaletocraftMod.id("casa_responder"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Responder> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Responder::entidade, ByteBufCodecs.BOOL, Responder::vem,
				Responder::new);

		@Override
		public Type<Responder> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		ChefesNoMundo.registrar(TIPO, new CasaDaMata());
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Responder.TIPO, Responder.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Responder.TIPO, (r, ctx) -> responder(ctx.player(), r));
		ServerTickEvents.END_SERVER_TICK.register(CasaDaMata::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CABANAS.clear();
			VAO_JUNTO.clear();
		});
		CasasNasVilas.registrar();
	}

	private static Historia historia(ServerPlayer p) {
		return p.getAttachedOrElse(HISTORIA, Historia.NENHUMA);
	}

	// ---------------------------------------------------------------- ela aparece

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		List.copyOf(CABANAS).stream().filter(c -> c.bateu != null).forEach(c -> levantar(mundo, c));
		VAO_JUNTO.entrySet().removeIf(e -> {
			if (s.getTickCount() < e.getValue() && e.getKey().isAlive())
				return false;
			fumaca(mundo, e.getKey());
			e.getKey().discard();
			return true;
		});
		if (s.getTickCount() % 20 == 0)
			List.copyOf(CABANAS).forEach(c -> olhar(mundo, c));
		if (s.getTickCount() % 40 == 0)
			mundo.players().forEach(p -> procurar(mundo, p));
	}

	static boolean noite(ServerLevel mundo) {
		return HabitatGaletos.horarioCerto("noite", mundo);
	}

	/** Chegou a vez desta pessoa? Se chegou, e há onde, a casa aparece fora da vista dela. */
	private static void procurar(ServerLevel mundo, ServerPlayer p) {
		if (!noite(mundo) || !p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || CABANAS.stream().anyMatch(c -> c.longe(p) < N.umaDaOutra())
				|| mundo.getBrightness(LightLayer.SKY, p.blockPosition()) < 5 || p.getRandom().nextDouble() > N.chance())
			return;
		final Historia h = historia(p);
		final long faz = Dia.hoje(mundo) - h.ultima();
		// quem ainda lhe deve uma resposta a encontra na noite seguinte, em qualquer lugar
		if (h.vencida().isPresent() ? faz > 0
				: faz >= N.noites() && EquipeTreinador.de(p).equipe().size() >= N.galetos() && Mestres.combina(mundo.getBiome(p.blockPosition()), N.biomas()))
			aparecer(mundo, p, h);
	}

	private static boolean aparecer(ServerLevel mundo, ServerPlayer p, Historia h) {
		final Vec3 olha = p.getViewVector(1);
		final int meio = (N.perto() + N.longe()) / 2, folga = (N.longe() - N.perto()) / 2;
		// ao lado ou atrás de quem passa: ela "já estava ali"
		BlockPos onde = null;
		for (int lado = 0; lado < LADOS && onde == null; lado++) { // na mata fechada quase todo canto é tronco: olha vários
			final double rumo = Math.atan2(olha.z, olha.x) + (p.getRandom().nextBoolean() ? 1 : -1) * Math.toRadians(70 + p.getRandom().nextDouble() * 110);
			final BlockPos centro = BlockPos.containing(p.getX() + Math.cos(rumo) * meio, p.getY(), p.getZ() + Math.sin(rumo) * meio);
			if (!Clareira.chegou(mundo, centro, folga))
				continue;
			final BlockPos ali = Clareira.escolher(mundo, centro, folga, h.vencida().isPresent() ? QUALQUER : N.biomas(), false);
			if (ali != null && mundo.isPositionEntityTicking(ali) && Math.abs(ali.getY() - p.getY()) <= 24 && !Estrada.avistado(mundo, Vec3.atBottomCenterOf(ali).add(0, 1.6, 0), 96))
				onde = ali;
		}
		if (onde == null)
			return false;
		// a que esperava a resposta desta pessoa noutro canto vem para cá
		List.copyOf(CABANAS).stream().filter(c -> p.getUUID().equals(c.responde)).forEach(c -> sumir(mundo, c));
		final Individuo ela = h.vencida().orElseGet(() -> Individuo.novo(DadosGaletocraft.get().especie(CasaRegras.ESPECIE), p.getRandom(), CasaRegras.nivel(quemVai(p))));
		final Cabana c = new Cabana(onde, Estrada.giro(Vec3.atBottomCenterOf(onde), p.position()), ela);
		h.vencida().ifPresent(x -> {
			c.responde = p.getUUID();
			c.perguntou = true; // desta vez é a pessoa quem vai até ela
		});
		CABANAS.add(c);
		final long hoje = Dia.hoje(mundo);
		for (ServerPlayer q : mundo.players())
			if (q == p || c.longe(q) < TAMBEM)
				q.setAttached(HISTORIA, new Historia(hoje, historia(q).vencida()));
		ranger(mundo, onde, 3.5f, 0.45f);
		olhar(mundo, c);
		return true;
	}

	private static void ranger(ServerLevel mundo, BlockPos onde, float alto, float tom) {
		som(mundo, onde, SoundEvents.WOODEN_DOOR_OPEN, alto, tom);
	}

	private static void som(ServerLevel mundo, BlockPos onde, SoundEvent qual, float alto, float tom) {
		mundo.playSound(null, onde, qual, SoundSource.NEUTRAL, alto, tom);
	}

	/** Uma vez por segundo: o corpo dela, o rangido para quem chega, a pergunta a quem a venceu, e o fim da noite. */
	private static void olhar(ServerLevel mundo, Cabana c) {
		if (c.cena != null && !(mundo.getPlayerByUUID(c.cena) instanceof ServerPlayer p && GerenciadorRinhas.emCena(p)))
			c.cena = null;
		if (c.luta != null || c.bateu != null || c.cena != null)
			return;
		final ServerPlayer deve = c.responde != null && mundo.getPlayerByUUID(c.responde) instanceof ServerPlayer p && c.longe(p) < ESPERA ? p : null;
		if (!noite(mundo) && deve == null) { // quem está respondendo não a vê sumir no meio da conversa
			sumir(mundo, c);
			return;
		}
		final GaloEntity g = c.corpo.olhar(mundo, Vec3.atBottomCenterOf(c.onde), () -> nascer(mundo, c));
		if (g == null)
			return;
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && c.longe(p) < RANGE && c.ouviram.add(p.getUUID()))
				ranger(mundo, c.onde, 0.8f, 0.6f);
		if (deve == null || GerenciadorRinhas.emRinha(deve) || GerenciadorRinhas.emCena(deve))
			return;
		if (!c.perguntou) {
			c.perguntou = true;
			c.desde = mundo.getServer().getTickCount();
			perguntar(deve, g);
		} else if (c.longe(deve) < RANGE && mundo.getServer().getTickCount() - c.desde >= LEMBRA) {
			c.desde = mundo.getServer().getTickCount();
			deve.displayClientMessage(Textos.t("casa.quer_saber").withStyle(ChatFormatting.GOLD), true);
		}
	}

	private static @Nullable GaloEntity nascer(ServerLevel mundo, Cabana c) {
		final GaloEntity g = ChefesNoMundo.nascer(mundo, TIPO, CasaRegras.ESPECIE, c.ela, Vec3.atBottomCenterOf(c.onde), c.giro, 1, 0);
		if (g != null)
			g.sentarFeitoCasa(FeitoCasa.ACESA);
		return g;
	}

	private static void sumir(ServerLevel mundo, Cabana c) {
		final GaloEntity g = c.corpo.corpo();
		if (g != null)
			fumaca(mundo, g);
		c.corpo.tirar();
		CABANAS.remove(c);
	}

	static void fumaca(ServerLevel mundo, GaloEntity g) {
		mundo.sendParticles(Miudos.NUVEM, g.getX(), g.getY() + g.getBbHeight() / 2, g.getZ(), 22, 0.6, 0.8, 0.6, 0.02);
	}

	private static @Nullable Cabana qual(GaloEntity corpo) {
		return CABANAS.stream().filter(c -> c.corpo.corpo() == corpo).findFirst().orElse(null);
	}

	// ---------------------------------------------------------------- a porta

	@Override
	public Component nome(String quem) {
		return Textos.t(CasasNasVilas.QUEM.equals(quem) ? "casa.vila.nome" : "casa.nome");
	}

	/** A da mata não aparece no mapa nem diz quem é: a surpresa é dela. */
	@Override
	public boolean visivel(String quem) {
		return CasasNasVilas.QUEM.equals(quem);
	}

	@Override
	public boolean canta(String quem) {
		return false;
	}

	@Override
	public void lancar(ServerPlayer p, GaloEntity corpo, String quem) {
		if (CasasNasVilas.QUEM.equals(quem)) {
			CasasNasVilas.cumprimentar(p, corpo);
			return;
		}
		final Cabana c = qual(corpo);
		if (c == null || c.luta != null || c.bateu != null || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		if (c.responde != null) {
			final var dele = p.level().getPlayerByUUID(c.responde);
			if (p.getUUID().equals(c.responde))
				perguntar(p, corpo);
			else
				p.displayClientMessage((dele == null ? Textos.t("casa.espera") : Textos.t("casa.espera.quem", dele.getName())).withStyle(ChatFormatting.GRAY), true);
		} else if (EquipeTreinador.de(p).equipe().isEmpty())
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
		else {
			c.bateu = p.getUUID();
			c.desde = p.level().getServer().getTickCount();
			levantar(p.level(), c);
		}
	}

	/** Toc, toc, toc. A casa abre os olhos, fica de pé e, dali a pouco, luta. */
	private static void levantar(ServerLevel mundo, Cabana c) {
		final int faz = mundo.getServer().getTickCount() - c.desde;
		final GaloEntity g = c.corpo.corpo();
		if (g == null || !(mundo.getPlayerByUUID(c.bateu) instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator() || g.distanceTo(p) > ALCANCE) {
			c.bateu = null; // foi embora: ela senta de novo
			if (g != null)
				g.sentarFeitoCasa(FeitoCasa.ACESA);
			return;
		}
		if (faz < 18 && faz % 6 == 0)
			som(mundo, c.onde, SoundEvents.WOOD_HIT, 1.2f, 0.75f);
		else if (faz == LEVANTA) {
			ranger(mundo, c.onde, 1.2f, 0.55f);
			g.sentarFeitoCasa(FeitoCasa.NAO);
			g.tocar(GaloEntity.EXIBIR);
			p.displayClientMessage(Textos.t("casa.levanta").withStyle(ChatFormatting.GOLD), true);
		} else if (faz >= LUTA) {
			c.bateu = null;
			lutar(mundo, p, c, g);
		}
	}

	// ---------------------------------------------------------------- a luta

	private static List<EquipeTreinador.Guardado> quemVai(ServerPlayer p) {
		return Escolhido.time(p).stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA).toList();
	}

	private static void lutar(ServerLevel mundo, ServerPlayer p, Cabana c, GaloEntity g) {
		final List<EquipeTreinador.Guardado> vao = quemVai(p);
		final Vec3 lugar = Roda.lugar(p, g.position(), false);
		c.ela.definirNivel(CasaRegras.nivel(vao));
		c.luta = p.getUUID();
		if (lugar != null && !vao.isEmpty() && GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.CASA, Textos.em(p, "casa.nome"), Textos.em(p, "casa.curto"),
				List.of(new EquipeTreinador.Guardado(UUID.randomUUID(), CasaRegras.ESPECIE, c.ela.copia())))
						.falando(Textos.em(p, "casa.abertura.1"), Textos.em(p, "casa.abertura.2"))
						.nofim(Textos.em(p, "casa.fim.perdeu"), Textos.em(p, "casa.fim.deixou"))
						.aoVencer(Textos.em(p, "casa.fim.venceu"))
						.comChefe(Chefes.casa())
						.comandadoPor(new Comandante(0.3, 0, 0))
						.em(lugar)
						.aoTerminar(r -> acabou(r, c)), vao.stream().map(EquipeTreinador.Guardado::id).toList()))
			c.corpo.tirar(); // a que luta é a cópia dela na arena
		else {
			c.luta = null;
			g.sentarFeitoCasa(FeitoCasa.ACESA);
			p.displayClientMessage(Textos.t("galista.nao_cabe").withStyle(ChatFormatting.GOLD), true);
		}
	}

	private static void acabou(EventosRinha.Resultado r, Cabana c) {
		c.luta = null;
		final ServerPlayer p = r.jogador();
		c.cena = p.getUUID();
		if (!r.venceu())
			return;
		c.responde = p.getUUID();
		p.setAttached(HISTORIA, new Historia(historia(p).ultima(), Optional.of(c.ela.copia())));
		if (Trofeus.ganhar(p, TROFEU))
			Premios.dar(p, "casa_da_mata");
	}

	// ---------------------------------------------------------------- a escolha

	private static void perguntar(ServerPlayer p, GaloEntity g) {
		ServerPlayNetworking.send(p, new Abrir(g.getId(), Math.min(g.individuo().nivel(), N.nivelDaCaptura()),
				Optional.ofNullable(CasasNasVilas.ondeCabe(p, g.blockPosition())).map(Vila::nome)));
	}

	private static void responder(ServerPlayer p, Responder r) {
		if (!(p.level().getEntity(r.entidade()) instanceof GaloEntity g) || !p.isAlive() || g.distanceTo(p) > ALCANCE || GerenciadorRinhas.emRinha(p))
			return;
		final Cabana c = qual(g);
		if (c == null || !p.getUUID().equals(c.responde))
			return;
		final Vila vila = r.vem() ? null : CasasNasVilas.ondeCabe(p, c.onde);
		if (r.vem() ? !CapturaPena.temPena(p) : vila == null)
			return;
		final ServerLevel mundo = p.level();
		p.setAttached(HISTORIA, new Historia(historia(p).ultima(), Optional.empty()));
		CABANAS.remove(c);
		g.sentarFeitoCasa(FeitoCasa.NAO);
		ranger(mundo, c.onde, 1, 0.8f);
		if (r.vem()) {
			g.individuo().definirNivel(Math.min(g.individuo().nivel(), N.nivelDaCaptura()));
			CapturaPena.quisVir(p, g);
			mundo.sendParticles(Miudos.CORACAO, g.getX(), g.getY() + g.getBbHeight(), g.getZ(), 8, 0.7, 0.4, 0.7, 0);
			g.cantar();
			VAO_JUNTO.put(g, mundo.getServer().getTickCount() + FESTA);
		} else {
			CasasNasVilas.receber(p, vila, g.individuo().copia());
			g.despedirDe(p); // canta, vai andando, olha para trás e some
		}
	}

	// ---------------------------------------------------------------- para as provas

	/** Faz uma casa aparecer agora para esta pessoa, como se a sorte tivesse vindo. Devolve se havia onde. */
	public static boolean testeAparecer(ServerPlayer p) {
		return aparecer(p.level(), p, historia(p));
	}

	/** Põe uma casa neste lugar, para esta pessoa. */
	public static void testePor(ServerPlayer p, BlockPos onde, float giro) {
		CABANAS.add(new Cabana(onde, giro, Individuo.novo(DadosGaletocraft.get().especie(CasaRegras.ESPECIE), p.getRandom(), CasaRegras.nivel(quemVai(p)))));
		olhar(p.level(), CABANAS.getLast());
	}

	/** Onde há casas agora. */
	public static List<BlockPos> testeOnde() {
		return CABANAS.stream().map(c -> c.onde).toList();
	}

	/** O corpo da última que apareceu. */
	public static @Nullable GaloEntity testeCorpo() {
		return CABANAS.isEmpty() ? null : CABANAS.getLast().corpo.corpo();
	}

	/** Esta pessoa ainda deve uma resposta? */
	public static boolean testeDeve(ServerPlayer p) {
		return historia(p).vencida().isPresent();
	}

	/** Nenhuma casa em lugar nenhum, e esta pessoa nunca viu uma. */
	public static void testeEsquecer(ServerPlayer p) {
		List.copyOf(CABANAS).forEach(c -> sumir(p.level(), c));
		p.removeAttached(HISTORIA);
		CasasNasVilas.testeEsquecer(p.level());
	}
}
