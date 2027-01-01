package br.galetocraft.evento.encantado;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.chefe.Clareira;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.evento.encantado.EncantadosRegras.Evento;
import br.galetocraft.itens.PlumaViva;
import br.galetocraft.itens.Premios;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.terra.Chao;
import br.galetocraft.terra.Terras;
import br.galetocraft.texto.Textos;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os Encantados não andam mais soltos pelo mato: cada um só aparece no evento dele (ou como chefe). De tempos em tempos, um lugar do mundo
 * acende numa cor, todos recebem o aviso e ele entra no mapa. Quem chega faz uma tarefa curta com a cara daquele Encantado ({@link Provas}),
 * e ele vem: um para cada pessoa que ajudou, até {@value #NO_MAXIMO}. Dali em diante é um galeto do mato como outro qualquer, para enfrentar e
 * capturar. Um evento por vez no mundo inteiro, e nenhum vai embora com gente por perto.
 */
public final class Encantados {
	private static final EncantadosRegras N = EncantadosRegras.N;
	/** O mapa e o resto do mod conhecem o lugar por este nome, mais o da espécie. */
	public static final String TIPO = "encantado_";
	private static final String MARCA = "galetocraft_encantado";
	private static final int NO_MAXIMO = 3;
	/** De quanto em quanto tempo se procura um lugar quando não havia nenhum, em ticks. */
	private static final int OUTRA_VEZ = 300;
	/** Num mundo que já existia, o primeiro vem depois disto. */
	private static final int LOGO = 2400;
	/** Até onde se vê a luz do lugar, em blocos: além do cenário, só ela. */
	private static final int FAROL = 256;
	/** Quantos pontos do mundo se olham de cada vez, e quantos deles podem pedir a altura do chão (que é a conta cara). */
	private static final int PONTOS = 220, ALTURAS = 14;
	/** Com quantos lugares bons a procura para. */
	private static final int BASTAM = 3;

	/**
	 * O evento aberto.
	 *
	 * @param certo o lugar já foi escolhido com o terreno à vista
	 * @param veio  a tarefa foi feita e ele já apareceu
	 * @param fim   o tick do mundo em que o lugar se apaga, se não houver ninguém por perto
	 */
	record Aberto(String especie, ResourceKey<Level> mundo, BlockPos onde, long fim, boolean certo, boolean veio, List<UUID> corpos) {
		static final Codec<Aberto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Aberto::especie), Level.RESOURCE_KEY_CODEC.fieldOf("mundo").forGetter(Aberto::mundo),
				BlockPos.CODEC.fieldOf("onde").forGetter(Aberto::onde), Codec.LONG.fieldOf("fim").forGetter(Aberto::fim), Codec.BOOL.optionalFieldOf("certo", false).forGetter(Aberto::certo),
				Codec.BOOL.optionalFieldOf("veio", false).forGetter(Aberto::veio), UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("corpos", List.of()).forGetter(Aberto::corpos)).apply(i, Aberto::new));

		Aberto em(BlockPos la) {
			return new Aberto(especie, mundo, la, fim, true, veio, corpos);
		}

		Aberto chegou(List<UUID> quem, long ate) {
			return new Aberto(especie, mundo, onde, ate, certo, true, List.copyOf(quem));
		}
	}

	/** @param proximo o tick do mundo em que se procura lugar para o próximo @param ultimos os que já foram, do mais novo para o mais velho */
	record Agenda(long proximo, List<String> ultimos, Optional<Aberto> aberto) {
		static final Codec<Agenda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("proximo").forGetter(Agenda::proximo),
				Codec.STRING.listOf().optionalFieldOf("ultimos", List.of()).forGetter(Agenda::ultimos), Aberto.CODEC.optionalFieldOf("aberto").forGetter(Agenda::aberto)).apply(i, Agenda::new));

		Agenda depois(long quando) {
			return new Agenda(quando, ultimos, Optional.empty());
		}

		Agenda com(Aberto a) {
			return new Agenda(proximo, ultimos, Optional.of(a));
		}

		Agenda abre(Aberto a) {
			return new Agenda(proximo, Stream.concat(Stream.of(a.especie()), ultimos.stream().filter(u -> !u.equals(a.especie()))).limit(N.eventos().size()).toList(), Optional.of(a));
		}
	}

	private static final AttachmentType<Agenda> AGENDA = AttachmentRegistry.create(GaletocraftMod.id("encantados"), b -> b.persistent(Agenda.CODEC));

	// só com o mundo aberto
	private static @Nullable Cenario cenario;
	/** Há quantas olhadas não há mais nenhum deles por ali. */
	private static int semCorpo;
	/** Quem está vendo a luz de longe (1) ou o cenário (2). */
	private static final Map<UUID, Integer> VEEM = new HashMap<>();
	/** Encantados de um evento que chegaram junto com o terreno: vê-se depois se ainda são de hoje. */
	private static final List<GaloEntity> CARREGADOS = new ArrayList<>();

	private Encantados() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Quadro.TIPO, Quadro.CODEC);
		PayloadTypeRegistry.playS2C().register(Quadro.Aviso.TIPO, Quadro.Aviso.CODEC);
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity g && g.getTags().contains(MARCA))
				CARREGADOS.add(g);
		});
		ServerTickEvents.END_SERVER_TICK.register(Encantados::tick);
		ServerPlayerEvents.LEAVE.register(p -> VEEM.remove(p.getUUID())); // a tela dela esqueceu tudo: na volta, recebe de novo
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			cenario = null;
			busca = null;
			VEEM.clear();
			CARREGADOS.clear();
		});
		Lugares.fonte((p, saida) -> agenda(p.level().getServer()).aberto()
				.ifPresent(a -> saida.accept(new Lugares.Lugar(TIPO + a.especie(), a.mundo(), a.onde(), Textos.t("encantado.lugar." + a.especie())))));
		// /galetos encantado <espécie>: abre o evento dele aqui (teste e servidores)
		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(
				Commands.literal("galetos").then(Commands.literal("encantado").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.argument("especie", StringArgumentType.word()).suggests((ctx, b) -> {
							N.eventos().forEach(e -> b.suggest(e.especie()));
							return b.buildFuture();
						}).executes(ctx -> {
							final Evento e = N.de(StringArgumentType.getString(ctx, "especie"));
							if (e == null) {
								ctx.getSource().sendFailure(Textos.t("encontro.nao_aparece", StringArgumentType.getString(ctx, "especie")));
								return 0;
							}
							final ServerPlayer p = ctx.getSource().getPlayerOrException();
							fechar(p.level().getServer());
							abrir(p.level(), e, p.blockPosition().relative(p.getDirection(), 12));
							return 1;
						})))));
	}

	private static Agenda agenda(MinecraftServer s) {
		final ServerLevel cima = s.overworld();
		return cima.getAttachedOrElse(AGENDA, new Agenda(Math.max(N.primeiro(), cima.getGameTime() + LOGO), List.of(), Optional.empty()));
	}

	private static void grava(MinecraftServer s, Agenda a) {
		s.overworld().setAttached(AGENDA, a);
	}

	// ---------------------------------------------------------------- o relógio

	private static void tick(MinecraftServer s) {
		if (cenario != null) {
			if (cenario.tick())
				chegar(s);
			mostrar(cenario.mundo, cenario.quadro(), cenario.mudouAgora());
		}
		if (s.getTickCount() % 20 == 11)
			olhar(s);
	}

	private static void olhar(MinecraftServer s) {
		final long agora = s.overworld().getGameTime();
		final Agenda a = agenda(s);
		if (!s.overworld().hasAttached(AGENDA))
			grava(s, a);
		if (a.aberto().isEmpty()) {
			limpar(null);
			if (busca != null ? busca.isDone() && !abrirOAchado(s) : agora >= a.proximo() && !procurar(s))
				grava(s, a.depois(agora + OUTRA_VEZ));
			return;
		}
		final Aberto e = a.aberto().get();
		limpar(e);
		final ServerLevel mundo = s.getLevel(e.mundo());
		if (mundo == null) {
			fechar(s);
			return;
		}
		final Vec3 meio = Vec3.atBottomCenterOf(e.onde());
		final double perto = mundo.players().stream().filter(p -> p.isAlive() && !p.isSpectator()).mapToDouble(p -> p.position().subtract(meio).horizontalDistance()).min().orElse(9999);
		// todos já foram capturados, ou foram embora (o terreno que acabou de chegar demora um pouco a trazer os bichos dele, e eles passeiam até os pedaços vizinhos)
		semCorpo = e.veio() && ChunkPos.rangeClosed(new ChunkPos(e.onde()), 1).allMatch(c -> mundo.areEntitiesLoaded(c.toLong())) && corpos(mundo, e).stream().noneMatch(Encantados::aindaDoEvento) ? semCorpo + 1 : 0;
		if (semCorpo > 3) {
			fechar(s);
			return;
		}
		if (agora > e.fim() && perto > N.montaA()) {
			if (!e.veio())
				for (ServerPlayer p : s.getPlayerList().getPlayers())
					GerenciadorRinhas.dizer(p, Textos.t("encantado.apagou", nome(e.especie())).withStyle(ChatFormatting.GRAY));
			fechar(s);
			return;
		}
		if (cenario == null && perto < N.montaA())
			montar(s, mundo, a, e);
		else if (cenario != null && perto > N.montaA() + 24) {
			cenario.sair();
			cenario = null;
		}
		if (cenario == null)
			mostrar(mundo, new Quadro(e.especie(), meio, e.veio() ? Quadro.Fase.VEIO : Quadro.Fase.ESPERA, 0, N.de(e.especie()).passos(), List.of()), true);
	}

	/** Manda o que cada um vê: de perto, tudo; de longe, só a luz. Quem saiu do alcance fica sabendo uma vez. */
	private static void mostrar(ServerLevel mundo, Quadro q, boolean mudou) {
		Quadro longe = null;
		for (ServerPlayer p : mundo.getServer().getPlayerList().getPlayers()) {
			final double d = p.level() == mundo ? p.position().distanceTo(q.meio()) : 9999;
			final int ve = d < N.veA() ? 2 : d < FAROL ? 1 : 0;
			final Integer via = ve == 0 ? VEEM.remove(p.getUUID()) : VEEM.put(p.getUUID(), ve);
			if (ve == 0) {
				if (via != null)
					ServerPlayNetworking.send(p, Quadro.NADA);
			} else if (via == null || via != ve || mudou && ve == 2) {
				if (ve == 1 && longe == null)
					longe = new Quadro(q.especie(), q.meio(), q.fase(), q.feitos(), q.total(), List.of());
				ServerPlayNetworking.send(p, ve == 2 ? q : longe);
			}
		}
	}

	private static void apagar(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers())
			if (VEEM.containsKey(p.getUUID()))
				ServerPlayNetworking.send(p, Quadro.NADA);
		VEEM.clear();
	}

	// ---------------------------------------------------------------- abrir e fechar

	/** A procura que está sendo feita ao lado do jogo; null = nenhuma. */
	private static @Nullable CompletableFuture<List<Achado>> busca;
	private static @Nullable ResourceKey<Level> ondeBusca;

	/** Escolhe uma pessoa e manda procurar um Encantado que more por perto dela, sem parar o jogo; false = ninguém para receber agora. */
	private static boolean procurar(MinecraftServer s) {
		final List<ServerPlayer> gente = s.getPlayerList().getPlayers().stream().filter(p -> Visitas.recebe(p) && (p.level().dimension() == Level.OVERWORLD || p.level().dimension() == Level.NETHER)).toList();
		if (gente.isEmpty() || !Calendario.ligado(s.overworld()))
			return false;
		final RandomSource sorte = s.overworld().getRandom();
		final ServerPlayer p = gente.get(sorte.nextInt(gente.size()));
		final Pergunta q = pergunta(p, agenda(s).ultimos(), sorte.nextLong());
		ondeBusca = p.level().dimension();
		busca = CompletableFuture.supplyAsync(q::lugares, Util.backgroundExecutor()).exceptionally(erro -> {
			GaletocraftMod.LOGGER.warn("A procura de um lugar para o Encantado falhou", erro);
			return List.of();
		});
		return true;
	}

	/** A procura acabou: abre no primeiro lugar que servir. */
	private static boolean abrirOAchado(MinecraftServer s) {
		final List<Achado> achados = busca.join();
		final ServerLevel mundo = s.getLevel(ondeBusca);
		busca = null;
		final Achado l = mundo == null ? null : livre(mundo, achados);
		if (l != null)
			abrir(mundo, l.evento(), l.onde());
		return l != null;
	}

	record Achado(Evento evento, BlockPos onde) {}

	/** Tudo o que a procura precisa saber, tirado do jogo antes de ela começar: dali em diante ela só fala com o gerador do mundo. */
	private record Pergunta(ServerLevel mundo, ChunkGenerator gerador, RandomState estado, BlockPos daqui, boolean nether, List<Evento> hora, List<String> ultimos, Set<String> tem, long sorte) {
		/** Os lugares que servem, do preferido em diante. */
		List<Achado> lugares() {
			final RandomSource sorteio = RandomSource.create(sorte);
			final int de = nether ? N.de() / 2 : N.de(), ate = nether ? N.ate() / 2 : N.ate();
			final Map<Evento, List<BlockPos>> pontos = new HashMap<>();
			for (int i = 0; i < PONTOS; i++) {
				final double a = sorteio.nextDouble() * Math.PI * 2, r = de + sorteio.nextDouble() * (ate - de);
				final int x = (int) (daqui.getX() + Math.cos(a) * r), z = (int) (daqui.getZ() + Math.sin(a) * r), y = nether ? daqui.getY() : mundo.getMaxY();
				final Holder<Biome> bioma = gerador.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), estado.sampler());
				for (Evento e : hora)
					if (HabitatGaletos.vive(e.especie(), bioma))
						pontos.computeIfAbsent(e, k -> new ArrayList<>()).add(new BlockPos(x, daqui.getY(), z));
			}
			final List<Achado> servem = new ArrayList<>();
			int alturas = ALTURAS;
			while (!pontos.isEmpty() && alturas > 0 && servem.size() < BASTAM) {
				final Evento e = N.daVez(hora.stream().filter(pontos::containsKey).toList(), ultimos, tem::contains, sorteio);
				if (e == null)
					break;
				for (BlockPos b : pontos.remove(e)) {
					// lá embaixo a altura só se sabe com o terreno à vista: o lugar certo é escolhido na chegada
					if (!nether && alturas-- <= 0)
						break;
					final BlockPos chao = nether ? b : Chao.achar(gerador, mundo, estado, b.getX(), b.getZ(), 10, 7, false);
					if (chao != null) {
						servem.add(new Achado(e, chao));
						if (servem.size() >= BASTAM)
							break;
					}
				}
			}
			return servem;
		}
	}

	private static Pergunta pergunta(ServerPlayer p, List<String> ultimos, long sorte) {
		final ServerLevel mundo = p.level();
		final Descobertas conhece = Descobertas.de(p);
		final boolean noite = mundo.isDarkOutside();
		final List<Evento> hora = N.eventos().stream().filter(e -> e.serve(noite)).toList();
		return new Pergunta(mundo, mundo.getChunkSource().getGenerator(), mundo.getChunkSource().randomState(), p.blockPosition(), mundo.dimensionType().hasCeiling(), hora, List.copyOf(ultimos),
				hora.stream().map(Evento::especie).filter(id -> conhece.conhecimento(id) == Conhecimento.CAPTURADA).collect(Collectors.toUnmodifiableSet()), sorte);
	}

	/** O primeiro que não cai na terra de um chefe. */
	private static @Nullable Achado livre(ServerLevel mundo, List<Achado> achados) {
		return achados.stream().filter(a -> Terras.daqui(mundo, a.onde()) == null).findFirst().orElse(null);
	}

	/** A procura inteira de uma vez, para as provas. */
	static @Nullable Achado achar(ServerPlayer p, List<String> ultimos, long sorte) {
		return livre(p.level(), pergunta(p, ultimos, sorte).lugares());
	}

	static void abrir(ServerLevel mundo, Evento e, BlockPos onde) {
		final MinecraftServer s = mundo.getServer();
		final Aberto a = new Aberto(e.especie(), mundo.dimension(), onde.immutable(), s.overworld().getGameTime() + N.dura(), false, false, List.of());
		grava(s, agenda(s).abre(a));
		GaletocraftMod.LOGGER.info("Evento do Encantado {}: {} em {}", e.especie(), onde.toShortString(), mundo.dimension().identifier());
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.level() != mundo) {
				Recados.guardar(p, Recados.Assunto.ENCANTADO, Textos.t("encantado.aviso." + e.especie()), null);
				continue;
			}
			Recados.guardar(p, Recados.Assunto.ENCANTADO, Textos.t("encantado.aviso." + e.especie()), onde);
			ServerPlayNetworking.send(p, new Quadro.Aviso(e.especie(), onde));
			p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BELL_RESONATE), SoundSource.NEUTRAL, p.getX(), p.getY(), p.getZ(), 0.8f, 1.4f, p.getRandom().nextLong()));
		}
	}

	/** Acaba o que houver e marca o próximo. */
	static void fechar(MinecraftServer s) {
		if (cenario != null)
			cenario.sair();
		cenario = null;
		apagar(s);
		final Agenda a = agenda(s);
		a.aberto().filter(Aberto::veio).ifPresent(e -> {
			final ServerLevel mundo = s.getLevel(e.mundo());
			if (mundo != null)
				corpos(mundo, e).stream().filter(Encantados::aindaDoEvento).forEach(GaloEntity::irEmbora);
		});
		grava(s, a.depois(s.overworld().getGameTime() + N.entre()));
	}

	/**
	 * Alguém chamou, com a Corneta do Céu ou com Plumas Vivas: o evento começa ali perto, na hora.
	 *
	 * @param especie null = o de quem mora por ali, ou outro da hora
	 * @return começou mesmo; false = nada se gasta, e a pessoa fica sabendo por quê
	 */
	public static boolean chamar(ServerPlayer p, @Nullable String especie) {
		final ServerLevel mundo = p.level();
		final MinecraftServer s = mundo.getServer();
		final Aberto ja = agenda(s).aberto().orElse(null);
		final String nao;
		if (mundo.dimension() != Level.OVERWORLD && mundo.dimension() != Level.NETHER || especie != null && N.de(especie) == null)
			nao = "encantado.chamar.aqui_nao";
		else if (ja != null && (cenario != null || ja.veio() || s.getPlayerList().getPlayers().stream()
				.anyMatch(q -> q.level().dimension() == ja.mundo() && (q == p ? N.montaA() * 2 : FAROL * 2) > q.position().distanceTo(Vec3.atCenterOf(ja.onde())))))
			nao = "encantado.chamar.ja_tem";
		else {
			final BlockPos onde = aliPerto(p);
			if (onde != null) {
				final Evento e = especie != null ? N.de(especie) : daqui(p, onde);
				if (ja != null) // o que esperava longe, sem ninguém a caminho, dá a vez
					fechar(s);
				abrir(mundo, e, onde);
				return true;
			}
			nao = "encantado.chamar.sem_lugar";
		}
		p.displayClientMessage(Textos.t(nao).withStyle(ChatFormatting.GOLD), true);
		return false;
	}

	/** Um chão bom à vista da pessoa, de preferência para onde ela olha. */
	private static @Nullable BlockPos aliPerto(ServerPlayer p) {
		final ServerLevel mundo = p.level();
		final boolean teto = mundo.dimensionType().hasCeiling();
		for (int longe : teto ? new int[] { 24, 40 } : new int[] { 42, 60, 30 })
			for (int i = 0; i < 8; i++) {
				final Vec3 rumo = Vec3.directionFromRotation(0, p.getYRot() + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 45);
				final BlockPos centro = BlockPos.containing(p.getX() + rumo.x * longe, p.getY(), p.getZ() + rumo.z * longe);
				if (!Clareira.chegou(mundo, centro, 20))
					continue;
				final BlockPos melhor = teto ? noTeto(mundo, centro) : Clareira.escolher(mundo, centro, 20, List.of(), false);
				if (melhor != null && Terras.daqui(mundo, melhor) == null)
					return melhor;
			}
		return null;
	}

	/** O evento de quem mora neste lugar a esta hora; se não mora nenhum, o de outro qualquer da hora. */
	private static Evento daqui(ServerPlayer p, BlockPos onde) {
		final ServerLevel mundo = p.level();
		final Descobertas conhece = Descobertas.de(p);
		final List<Evento> hora = N.eventos().stream().filter(e -> e.serve(mundo.isDarkOutside())).toList(),
				moram = hora.stream().filter(e -> HabitatGaletos.vive(e.especie(), mundo.getBiome(onde))).toList();
		return N.daVez(moram.isEmpty() ? hora : moram, agenda(mundo.getServer()).ultimos(), id -> conhece.conhecimento(id) == Conhecimento.CAPTURADA, mundo.getRandom());
	}

	// ---------------------------------------------------------------- no lugar

	/** Alguém está chegando: com o terreno à vista, o melhor canto dali vira o meio do cenário. */
	private static void montar(MinecraftServer s, ServerLevel mundo, Agenda agenda, Aberto e) {
		Aberto aqui = e;
		if (!e.certo()) {
			if (!Clareira.chegou(mundo, e.onde(), 20))
				return;
			final BlockPos melhor = mundo.dimensionType().hasCeiling() ? noTeto(mundo, e.onde()) : Clareira.escolher(mundo, e.onde(), 20, List.of(), false);
			if (melhor == null) { // o terreno enganou: outro, logo
				GaletocraftMod.LOGGER.info("Evento do Encantado {}: não há chão bom em {}", e.especie(), e.onde().toShortString());
				fechar(s);
				grava(s, agenda(s).depois(s.overworld().getGameTime() + OUTRA_VEZ));
				return;
			}
			aqui = e.em(melhor);
			grava(s, agenda.com(aqui));
		}
		if (mundo.isPositionEntityTicking(aqui.onde()))
			cenario = new Cenario(mundo, N.de(aqui.especie()), aqui.onde(), aqui.veio());
	}

	/** O chão mais plano e mais perto desta altura, num mundo de teto (o Nether). */
	private static @Nullable BlockPos noTeto(ServerLevel mundo, BlockPos centro) {
		BlockPos melhor = null;
		double nota = 18;
		final BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int dx = -18; dx <= 18; dx += 3)
			for (int dz = -18; dz <= 18; dz += 3)
				for (int y = 34; y < 110; y++) {
					if (!pisa(mundo, q, centro.getX() + dx, y, centro.getZ() + dz))
						continue;
					double n = Math.abs(y - centro.getY()) / 12.0 + Math.hypot(dx, dz) / 9;
					for (int k = 0; k < 16 && n < nota; k++) {
						final double a = k * Math.PI / 8, r = k % 2 == 0 ? 4 : 8;
						final int x = centro.getX() + dx + (int) (Math.cos(a) * r), z = centro.getZ() + dz + (int) (Math.sin(a) * r);
						double degrau = 3;
						for (int h = -2; h <= 2; h++)
							if (pisa(mundo, q, x, y + h, z))
								degrau = Math.min(degrau, Math.abs(h) * 0.5);
						n += degrau;
					}
					if (n < nota) {
						nota = n;
						melhor = new BlockPos(centro.getX() + dx, y, centro.getZ() + dz);
					}
				}
		return melhor;
	}

	private static boolean pisa(ServerLevel mundo, BlockPos.MutableBlockPos q, int x, int y, int z) {
		if (!mundo.getBlockState(q.set(x, y - 1, z)).blocksMotion() || mundo.getFluidState(q).is(FluidTags.LAVA))
			return false;
		for (int h = 0; h < 4; h++)
			if (mundo.getBlockState(q.set(x, y + h, z)).blocksMotion() || !mundo.getFluidState(q).isEmpty())
				return false;
		return true;
	}

	/** A tarefa foi feita: ele aparece, um para cada um que está ali. */
	private static void chegar(MinecraftServer s) {
		final Cenario c = cenario;
		final Aberto a = agenda(s).aberto().orElse(null);
		if (c == null || a == null)
			return;
		final List<ServerPlayer> ali = c.ali();
		final int quantos = Math.clamp(ali.size(), 1, NO_MAXIMO);
		final double comeca = c.mundo.getRandom().nextDouble() * Math.PI * 2;
		final List<UUID> corpos = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			final GaloEntity g = nascer(c, quantos == 1 ? c.meio : c.naRoda(comeca + i * Math.PI * 2 / quantos, 3), ali.isEmpty() ? null : ali.get(i % ali.size()));
			if (g == null)
				continue;
			corpos.add(g.getUUID());
			if (i == 0) {
				if (!CantoRaro.avisar(g))
					Vozes.cantar(g);
				Visitas.comPequeno(c.mundo, g);
			}
		}
		for (ServerPlayer p : ali) // uma Pluma Viva para cada um que ajudou
			Premios.saltar(c.mundo, c.meio, p, List.of(PlumaViva.com(a.especie(), 1)));
		grava(s, agenda(s).com(a.chegou(corpos, s.overworld().getGameTime() + N.fica())));
	}

	private static @Nullable GaloEntity nascer(Cenario c, Vec3 onde, @Nullable ServerPlayer para) {
		if (!(BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(c.evento.especie())).create(c.mundo, EntitySpawnReason.EVENT) instanceof GaloEntity g))
			return null;
		final float giro = para == null ? 0 : (float) Math.toDegrees(Math.atan2(para.getZ() - onde.z, para.getX() - onde.x)) - 90;
		g.snapTo(onde.x, onde.y, onde.z, giro, 0);
		g.setYHeadRot(giro);
		g.setYBodyRot(giro);
		g.finalizeSpawn(c.mundo, c.mundo.getCurrentDifficultyAt(g.blockPosition()), EntitySpawnReason.EVENT, null);
		g.addTag(MARCA);
		g.setPersistenceRequired();
		g.setHomeTo(BlockPos.containing(c.meio), 14);
		if (!c.mundo.addFreshEntity(g))
			return null;
		g.tocar(GaloEntity.EXIBIR);
		return g;
	}

	private static List<GaloEntity> corpos(ServerLevel mundo, Aberto e) {
		return e.corpos().stream().map(mundo::getEntity).filter(GaloEntity.class::isInstance).map(GaloEntity.class::cast).toList();
	}

	/** Continua solto, à espera de alguém: não foi capturado, não fugiu nem virou rival. */
	private static boolean aindaDoEvento(GaloEntity g) {
		return g.isAlive() && (g.papel() == Papel.MATO || g.emRinha() || g.preso());
	}

	/** Os que voltaram junto com o terreno depois de o evento deles acabar vão embora. */
	private static void limpar(@Nullable Aberto e) {
		if (CARREGADOS.isEmpty())
			return;
		final Set<UUID> deHoje = e == null ? Set.of() : new HashSet<>(e.corpos());
		for (GaloEntity g : CARREGADOS)
			if (!g.isRemoved() && !deHoje.contains(g.getUUID()) && aindaDoEvento(g) && !g.emRinha())
				g.discard();
		CARREGADOS.clear();
	}

	private static Component nome(String especie) {
		return Component.literal(DadosGaletocraft.get().especie(especie).nome());
	}

	// ---------------------------------------------------------------- para as provas

	static @Nullable Cenario testeCenario() {
		return cenario;
	}

	static Agenda testeAgenda(MinecraftServer s) {
		return agenda(s);
	}

	static List<GaloEntity> testeCorpos(MinecraftServer s) {
		return agenda(s).aberto().filter(a -> s.getLevel(a.mundo()) != null).map(a -> corpos(s.getLevel(a.mundo()), a)).orElse(List.of());
	}

	/** Chegou a hora: a do próximo, ou a de o aberto se apagar. */
	static void testePassou(MinecraftServer s) {
		final Agenda a = agenda(s);
		final long agora = s.overworld().getGameTime();
		grava(s, a.aberto().map(e -> a.com(new Aberto(e.especie(), e.mundo(), e.onde(), agora - 1, e.certo(), e.veio(), e.corpos()))).orElse(a.depois(agora - 1)));
	}

	/** Abre o evento desta espécie neste lugar. */
	public static void testeAbrir(ServerLevel mundo, String especie, BlockPos onde) {
		fechar(mundo.getServer());
		abrir(mundo, N.de(especie), onde);
	}

	public static void testeFechar(MinecraftServer s) {
		fechar(s);
	}
}
