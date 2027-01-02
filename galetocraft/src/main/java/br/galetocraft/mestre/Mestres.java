package br.galetocraft.mestre;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Roda;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.passagem.Passagem;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Mestres Elementais no mundo (acervo oficial v1.1, elenco provisório e Competência Didática, 10/11/2026):
 * <ul>
 * <li>chegam de vez em quando perto do jogador, no bioma do habitat de cada um, tocam o berrante, acampam por três dias do
 * jogo e seguem viagem ({@link Acampamento}); quem o jogador ainda não venceu aparece antes (frequência PROVISÓRIA: o banco
 * não a define). A classe, Instrutor 65% / Veterano 25% / Mestre 10%, decide a força dos golpes que ele ensina
 * ({@link Aprendizado#complexidade});</li>
 * <li>cada um só ensina golpes do próprio elemento ({@link Aprendizado.Mestre#ensina}); conversar com ele revela, no Galetário, o que as
 * espécies do seu bando aprendem com ele;</li>
 * <li>o treino é gratuito e repetível: escolhe-se o aprendiz e o golpe; a Rinha de treino faz o resto. Quem não tem o que aprender com
 * ele pode só desafiá-lo: a vitória pinta a pluma do mesmo jeito.</li>
 * </ul>
 * Só chegam Mestres que têm parceiros já no jogo (regra "só aprovados no jogo"); o Terreiro usa qualquer espécie.
 */
public final class Mestres {
	/** Peso das classes entre os Mestres que chegam (oficial). */
	private static final int[] PESO_CLASSE = { 65, 25, 10 };
	/** A cada quantos ticks tenta trazer um Mestre para perto de cada jogador. */
	private static final int INTERVALO = 1200;
	/** Força do berrante: com o volume das vozes no Baixo, dá para ouvir a mais de 100 blocos. */
	static final float VOLUME_BERRANTE = 20;
	private static final Set<String> MESTRAS = Set.of("mare", "verdejar", "ventania", "penumbra");

	/** Os Mestres carregados agora e os que acabaram de carregar. Olhados só no fim do tick do servidor. */
	static final Set<MestreEntity> NO_MUNDO = new LinkedHashSet<>();
	private static final List<MestreEntity> CARREGARAM = new ArrayList<>();

	private Mestres() {}

	/** Servidor → cliente: abrir a tela do Mestre (entidade, id curto, classe e quantos dias ele ainda fica; -1 = não conta). */
	public record Abrir(int entidade, String slug, int classe, int dias) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("mestre_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
				Abrir::entidade, ByteBufCodecs.STRING_UTF8, Abrir::slug, ByteBufCodecs.VAR_INT, Abrir::classe, ByteBufCodecs.VAR_INT, Abrir::dias,
				Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: treinar o galeto (identidade permanente) no golpe escolhido ("" = só desafiar o Mestre). */
	public record Treinar(int entidade, UUID galeto, String golpe) implements CustomPacketPayload {
		public static final Type<Treinar> TIPO = new Type<>(GaletocraftMod.id("mestre_treinar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Treinar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
				Treinar::entidade, UUIDUtil.STREAM_CODEC, Treinar::galeto, ByteBufCodecs.STRING_UTF8, Treinar::golpe, Treinar::new);

		@Override
		public Type<Treinar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: fechou a tela do Mestre (enquanto está aberta, ele não vai embora). */
	public record Fechar(int entidade) implements CustomPacketPayload {
		public static final Type<Fechar> TIPO = new Type<>(GaletocraftMod.id("mestre_fechar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fechar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
				Fechar::entidade, Fechar::new);

		@Override
		public Type<Fechar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Treinar.TIPO, Treinar.CODEC);
		PayloadTypeRegistry.playC2S().register(Fechar.TIPO, Fechar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Treinar.TIPO, (p, ctx) -> treinar(ctx.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(Fechar.TIPO, (p, ctx) -> {
			if (ctx.player().level().getEntity(p.entidade()) instanceof MestreEntity m)
				m.conversar(ctx.player(), false);
		});
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof MestreEntity m) {
				NO_MUNDO.add(m);
				CARREGARAM.add(m);
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> {
			if (e instanceof MestreEntity m)
				NO_MUNDO.remove(m);
		});
		MestresNoMapa.registrar();
		ServerLifecycleEvents.SERVER_STOPPED.register(servidor -> {
			NO_MUNDO.clear();
			CARREGARAM.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			// os dias passaram com o lugar descarregado: ele já foi embora
			for (MestreEntity m : List.copyOf(CARREGARAM))
				if (m.falta() == 0 && !m.convidado())
					m.discard();
			CARREGARAM.clear();
			if (servidor.getTickCount() % 20 == 0)
				for (MestreEntity m : List.copyOf(NO_MUNDO))
					if (!m.isRemoved())
						m.conferirEstadia((ServerLevel) m.level());
			if (servidor.getTickCount() % INTERVALO == 0)
				for (ServerPlayer p : servidor.getPlayerList().getPlayers())
					tentarChegar(p);
		});
		// /galetos mestre <id>: traz um Mestre para perto (teste e servidores)
		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(
				Commands.literal("galetos").then(Commands.literal("mestre")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
								.suggests((ctx, b) -> {
									Aprendizado.get().mestres().forEach(m -> b.suggest(m.slug()));
									return b.buildFuture();
								})
								.executes(ctx -> {
									final ServerPlayer p = ctx.getSource().getPlayerOrException();
									final String slug = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id");
									final Aprendizado.Mestre m = Aprendizado.get().mestre(slug);
									if (m == null) {
										ctx.getSource().sendFailure(Textos.t("mestres.desconhecido", slug));
										return 0;
									}
									return trazerAqui(p, m) == null ? 0 : 1;
								})))));
	}

	// ---------------------------------------------------------------- como se chamam

	public static MutableComponent nome(String slug) {
		return Textos.t("mestre." + slug + ".nome");
	}

	/** Instrutor, Veterano ou Mestre. */
	public static MutableComponent classe(int classe) {
		return Textos.t("classe_mestre." + Math.max(0, Math.min(2, classe)));
	}

	/** A classe de quem está ensinando: Instrutora, Veterana ou Mestra para as Mestras. */
	public static MutableComponent classe(int classe, String slug) {
		return Textos.t("classe_mestre." + Math.max(0, Math.min(2, classe)) + (MESTRAS.contains(slug) ? ".f" : ""));
	}

	// ---------------------------------------------------------------- quem pode treinar

	/** As espécies que o Mestre leva ao treino: parceiros do elenco que já estão no jogo (Terreiro: qualquer uma). */
	public static List<Especie> especiesDoTime(Aprendizado.Mestre m) {
		if ("terreiro".equals(m.slug()))
			return especiesNoJogo();
		final List<Especie> l = new ArrayList<>();
		final DadosGaletocraft d = DadosGaletocraft.get();
		for (int n : m.parceiros()) {
			final Especie e = d.especie(n);
			if (e != null && noJogo(e))
				l.add(e);
		}
		return l;
	}

	/**
	 * O trio do treino: os parceiros do Mestre, sem repetir, e um coringa comum na reserva, que vence um elemento que vence
	 * o do Mestre. É o coringa que dá sentido à troca do Mestre em desvantagem (antes podia vir o mesmo galeto três vezes).
	 */
	public static List<Especie> trio(Aprendizado.Mestre m, List<Especie> doTime, List<Especie> todas, RandomSource rnd) {
		final List<Especie> trio = new ArrayList<>(), resto = new ArrayList<>(doTime);
		while (trio.size() < 2 && !resto.isEmpty())
			trio.add(resto.remove(rnd.nextInt(resto.size())));
		final DadosGaletocraft d = DadosGaletocraft.get();
		if (!m.parceiros().isEmpty() && !trio.isEmpty()) {
			final Elemento meu = Elemento.deNome(m.elemento());
			final List<Especie> coringas = new ArrayList<>();
			for (Especie e : todas) {
				if (!List.of("Comum", "Raro").contains(e.raridade()) || e.elementos().contains(meu))
					continue;
				for (Elemento ameaca : d.emJogo())
					if (d.multiplicador(ameaca, meu) > 1 && e.elementos().stream().anyMatch(x -> d.multiplicador(x, ameaca) > 1)) {
						coringas.add(e);
						break;
					}
			}
			if (!coringas.isEmpty())
				trio.add(coringas.get(rnd.nextInt(coringas.size())));
		}
		while (trio.size() < 3 && !doTime.isEmpty())
			trio.add(resto.isEmpty() ? doTime.get(rnd.nextInt(doTime.size())) : resto.remove(rnd.nextInt(resto.size())));
		return trio;
	}

	/** Galetos novos destas espécies, todos no mesmo nível: o time de quem não é jogador. */
	public static List<EquipeTreinador.Guardado> galetos(List<Especie> especies, int nivel, RandomSource rnd) {
		return especies.stream().map(e -> new EquipeTreinador.Guardado(UUID.randomUUID(), e.id(), br.galetocraft.galo.Individuo.novo(e, rnd, nivel))).toList();
	}

	public static boolean disponivel(Aprendizado.Mestre m) {
		return !especiesDoTime(m).isEmpty();
	}

	static List<Especie> especiesNoJogo() {
		return DadosGaletocraft.get().adultas().stream().filter(Mestres::noJogo).toList();
	}

	private static boolean noJogo(Especie e) {
		return BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(e.id()));
	}

	// ---------------------------------------------------------------- conversa e treino

	/** O jogador clicou no Mestre: revela o que ele ensina às espécies do bando e do plantel e abre a tela. */
	static void abrir(ServerPlayer jogador, MestreEntity mestre) {
		if (GerenciadorRinhas.emRinha(jogador))
			return;
		mestre.conversar(jogador, true);
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final List<EquipeTreinador.Guardado> todos = new ArrayList<>(eq.equipe());
		todos.addAll(eq.reservas());
		for (EquipeTreinador.Guardado g : todos) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null)
				for (Aprendizado.Item i : Aprendizado.get().porMestre(e.numero(), mestre.dados()))
					Descobertas.aprenderComMestre(jogador, e, i.id());
		}
		ServerPlayNetworking.send(jogador, new Abrir(mestre.getId(), mestre.slug(), mestre.classe(),
				mestre.convidado() || mestre.falta() < 0 ? -1 : (int) ((mestre.falta() + 12000) / 24000)));
	}

	static void treinar(ServerPlayer jogador, Treinar t) {
		final Entity ent = jogador.level().getEntity(t.entidade());
		// quem veio sentar na cadeira ou lutar na Noite dos Mestres não dá treino, nem quem largou o acampamento para isso; quem está em casa, dá
		if (!(ent instanceof MestreEntity mestre) || mestre.indoEmbora() || mestre.convidado() && mestre.casa() == null || mestre.fora() || GerenciadorRinhas.emRinha(jogador)
				|| mestre.distanceToSqr(jogador) > MestreEntity.ALCANCE_DA_CONVERSA * MestreEntity.ALCANCE_DA_CONVERSA)
			return;
		if (mestre.treinandoComOutro(jogador)) { // os dois estavam com a conversa aberta e o outro clicou antes
			jogador.displayClientMessage(Textos.t("mestres.ocupado", nome(mestre.slug())).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Aprendizado.Mestre m = mestre.dados();
		if (m == null)
			return;
		EquipeTreinador.Guardado aprendiz = null;
		for (EquipeTreinador.Guardado g : EquipeTreinador.de(jogador).equipe())
			if (g.id().equals(t.galeto()))
				aprendiz = g;
		if (aprendiz == null)
			return;
		final Especie esp = DadosGaletocraft.get().especie(aprendiz.especie());
		if (esp == null)
			return;
		// o golpe precisa ser do elemento dele e do treino da espécie, e não pode ser assinatura nem já aprendido
		Aprendizado.Item item = null;
		for (Aprendizado.Item i : Aprendizado.get().porMestre(esp.numero(), m))
			if (i.id().equals(t.golpe()) && !i.exclusivo())
				item = i;
		if (!t.golpe().isEmpty() && (item == null || aprendiz.individuo().golpesDeMestre().contains(item.id())))
			return;
		// a classe do Mestre decide a força das técnicas que ele ensina
		if (item != null && Aprendizado.complexidade(item) > mestre.classe()) {
			jogador.displayClientMessage(Textos.t("mestres.fraco", nome(mestre.slug())).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Vec3 lugar = mestre.casa() != null && noTerreiro(jogador, mestre) instanceof Vec3 l ? l : Roda.lugar(jogador, mestre.position(), true);
		if (lugar == null) {
			jogador.displayClientMessage(Textos.t("desafio.sem_espaco").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final String nome = m.nome(Textos.Lingua.de(jogador));
		final Desafio treino = Desafio.treino(Textos.Lingua.de(jogador), m, galetos(trio(m, especiesDoTime(m), especiesNoJogo(), jogador.getRandom()),
				EquipeTreinador.de(jogador).maiorNivel(), jogador.getRandom()), item == null ? null : Aprendizado.golpe(esp.numero(), item))
				.falando(Textos.em(jogador, item == null ? "mestres.aceitou.desafio" : "mestres.aceitou", nome))
				.nofim(Textos.em(jogador, "mestres.venceu", nome), Textos.em(jogador, "mestres.deixou"))
				.com(mestre).em(lugar).comandadoPor(Comandante.comPlumas(Plumas.quantas(jogador)))
				.aoTerminar(r -> {
					if (r.venceu())
						Plumas.vencer(jogador, m.slug());
				});
		if (GerenciadorRinhas.iniciar(jogador, treino, List.of(aprendiz.id())))
			mestre.treinar(jogador);
		else
			jogador.displayClientMessage(Textos.t("mestres.sem_lugar").withStyle(ChatFormatting.GRAY), true);
	}

	/** O treino na casa dele é no terreiro da frente: leva a pessoa até a beira da roda e devolve para onde ela abre. Null se lá não dá. */
	private static @Nullable Vec3 noTerreiro(ServerPlayer jogador, MestreEntity mestre) {
		final Vec3 meio = mestre.casa().terreiro(), frente = mestre.casa().paraCasa();
		for (int giro : new int[] { 40, 20, 0, 60, -20, 80 }) { // a casa aparece atrás da briga
			final Vec3 rumo = frente.yRot((float) -Math.toRadians(giro)), pe = Roda.beira(meio, rumo);
			final BlockPos bloco = BlockPos.containing(pe);
			if (Roda.tropecos(jogador.level(), pe, rumo, true) < 0 || !jogador.level().noCollision(jogador, jogador.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(pe).deflate(0.05))
					|| !jogador.level().getFluidState(bloco).isEmpty())
				continue;
			jogador.stopRiding();
			jogador.teleportTo(pe.x, pe.y, pe.z);
			return pe.add(rumo.scale(5));
		}
		return null;
	}

	/** O dono da casa está nela agora, por aqui? Então ele não acampa ao lado. */
	private static boolean emCasaPerto(ServerLevel mundo, Vec3 onde, String slug) {
		return NO_MUNDO.stream().anyMatch(m -> m.level() == mundo && m.casa() != null && m.slug().equals(slug) && m.position().closerThan(onde, MestreEntity.VAI_ATE));
	}

	// ---------------------------------------------------------------- chegada

	/** Com quantos no Bando o treino de um Mestre já é Rinha justa (ele traz três). */
	private static final int BANDO_DE_TREINO = GerenciadorRinhas.TAMANHO_EQUIPE_RINHA;

	/** Um Mestre só acampa por perto de quem tem três galetos para levar ao treino, e espera os três da estreia irem embora. */
	public static boolean pronto(ServerPlayer p) {
		return !br.galetocraft.estreia.Estreia.porPerto(p) && EquipeTreinador.de(p).equipe().size() >= BANDO_DE_TREINO;
	}

	private static void tentarChegar(ServerPlayer p) {
		if (!pronto(p) || p.isSpectator() || GerenciadorRinhas.emRinha(p) || p.level().dimension() != Level.OVERWORLD
				|| NoiteDosMestres.perto((ServerLevel) p.level(), p.position(), Cadeiras.VAI_PARA_A_RODA)
				|| Passagem.chegando((ServerLevel) p.level(), p.position(), Acampamento.regras().longe()) || p.getRandom().nextDouble() >= Acampamento.chance(!Plumas.todas(p)))
			return;
		chegarPerto(p);
	}

	/**
	 * Traz um Mestre para perto deste jogador agora, se houver lugar, bioma de alguém e nenhum outro acampado na região.
	 * O sorteio do minuto fica em {@link #tentarChegar}.
	 */
	public static MestreEntity chegarPerto(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Acampamento.Regras r = Acampamento.regras();
		if (!mundo.getGameRules().get(GameRules.SPAWN_MOBS) || acampadoPerto(mundo, p.position(), r.semOutro()))
			return null;
		final RandomSource rnd = p.getRandom();
		// olha vários cantos em volta: se a mata de quem falta começa ali na frente, ele pode vir de lá
		final Map<Aprendizado.Mestre, List<Acampamento.Campo>> vagas = new LinkedHashMap<>();
		for (int i = 0; i < 12; i++) {
			final double ang = rnd.nextDouble() * Math.PI * 2, dist = r.perto() + rnd.nextDouble() * (r.longe() - r.perto());
			final Acampamento.Campo c = Acampamento.procurar(mundo, Mth.floor(p.getX() + Math.cos(ang) * dist), Mth.floor(p.getZ() + Math.sin(ang) * dist), 4, rnd);
			if (c == null || Math.abs(c.fogueira().getY() - p.getY()) > 40 || acampadoPerto(mundo, c.fogo(), r.semOutro()))
				continue;
			final Holder<Biome> bioma = mundo.getBiome(c.fogueira());
			for (Aprendizado.Mestre m : Aprendizado.get().mestres())
				if (disponivel(m) && combina(bioma, m.biomas()) && !emCasaPerto(mundo, c.fogo(), m.slug()))
					vagas.computeIfAbsent(m, x -> new ArrayList<>()).add(c);
		}
		final Aprendizado.Mestre m = Acampamento.sortear(List.copyOf(vagas.keySet()), x -> Plumas.venceu(p, x.slug()), rnd);
		if (m == null)
			return null;
		final MestreEntity e = acampar(mundo, m, vagas.get(m).get(rnd.nextInt(vagas.get(m).size())), rnd);
		if (e != null)
			GaletocraftMod.LOGGER.info("Mestre {} acampou em {} perto de {}", e.slug(), e.blockPosition().toShortString(), p.getName().getString());
		return e;
	}

	/** Um Mestre acabou de acampar por ali? O mascate não chega no mesmo minuto. */
	public static boolean chegando(ServerLevel mundo, Vec3 onde, double raio) {
		return NO_MUNDO.stream().anyMatch(m -> m.level() == mundo && !m.convidado() && m.tickCount < CHEGOU_AGORA && m.position().closerThan(onde, raio));
	}

	private static final int CHEGOU_AGORA = 1200;

	/** Há um Mestre viajante a menos desta distância? (convidado não conta: ele não acampa) */
	private static boolean acampadoPerto(ServerLevel mundo, Vec3 onde, double raio) {
		return !mundo.getEntitiesOfClass(MestreEntity.class, AABB.ofSize(onde, raio * 2, raio * 2, raio * 2), m -> !m.convidado()).isEmpty();
	}

	/** O comando: o Mestre chega sentado 6 blocos à frente do jogador, com a fogueira do lado. */
	private static MestreEntity trazerAqui(ServerPlayer p, Aprendizado.Mestre m) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Vec3 v = p.getViewVector(1f).multiply(1, 0, 1).normalize();
		final Vec3 pos = p.position().add(v.scale(6));
		final int x = Mth.floor(pos.x), z = Mth.floor(pos.z);
		final BlockPos alvo = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		final int frente = Direction.getApproximateNearest(v).get2DDataValue();
		for (int volta : new int[] { 1, 3, 0, 2 }) {
			final int lado = (Math.max(0, frente) + volta) & 3;
			final Acampamento.Campo c = Acampamento.montar(mundo, alvo.relative(Direction.from2DDataValue(lado), -2), lado);
			if (c != null && c.lado() == lado)
				return acampar(mundo, m, c, p.getRandom());
		}
		return colocar(mundo, m, Vec3.atBottomCenterOf(alvo), p.getYRot() + 180, null, p.getRandom());
	}

	private static MestreEntity acampar(ServerLevel mundo, Aprendizado.Mestre m, Acampamento.Campo c, RandomSource rnd) {
		return colocar(mundo, m, c.assento(), c.giro() + 180, c, rnd);
	}

	/** O viajante chega: classe sorteada, dias contando, berrante para quem está por perto e fogueira acesa. */
	private static MestreEntity colocar(ServerLevel mundo, Aprendizado.Mestre m, Vec3 onde, float giro, Acampamento.Campo c, RandomSource rnd) {
		int sorteio = rnd.nextInt(100), classe = 0;
		while (classe < PESO_CLASSE.length - 1 && sorteio >= PESO_CLASSE[classe])
			sorteio -= PESO_CLASSE[classe++];
		final MestreEntity e = criar(mundo, m.slug(), classe, onde, giro);
		if (e == null)
			return null;
		e.chegar(c);
		mundo.addFreshEntity(e);
		mundo.sendParticles(Miudos.NUVEM, e.getX(), e.getY() + 1, e.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
		mundo.playSound(null, e.getX(), e.getEyeY(), e.getZ(), ModSons.BERRANTE, SoundSource.NEUTRAL, VOLUME_BERRANTE, 0.96f + rnd.nextFloat() * 0.08f);
		for (ServerPlayer p : mundo.players())
			if (p.distanceToSqr(e) < 96 * 96)
				MestresNoMapa.avisar(p, e);
		return e;
	}

	private static MestreEntity criar(ServerLevel mundo, String slug, int classe, Vec3 onde, float giro) {
		final MestreEntity e = ModEntidades.MESTRE.create(mundo, EntitySpawnReason.EVENT);
		if (e == null)
			return null;
		e.definir(slug, classe);
		e.snapTo(onde.x, onde.y, onde.z, Mth.wrapDegrees(giro), 0);
		e.yHeadRot = e.yBodyRot = e.getYRot();
		return e;
	}

	/**
	 * Põe um Mestre exatamente aqui, virado para {@code giro}, como convidado de outra parte do jogo (a cadeira na calçada, a
	 * Noite dos Mestres): não acampa, não toca o berrante, não conta dias e não vai embora sozinho. Não é salvo com o mundo:
	 * quando o mundo abre de novo, quem convidou chama outra vez. Para mandá-lo embora, {@link MestreEntity#irEmbora}
	 * (acena, sai andando e some) ou {@code discard()} (some na hora). Vem com a classe Mestre; {@link MestreEntity#definir}
	 * troca. Nulo se o id não existe.
	 */
	public static MestreEntity convidar(ServerLevel mundo, String slug, Vec3 onde, float giro) {
		if (Aprendizado.get().mestre(slug) == null)
			return null;
		final MestreEntity e = criar(mundo, slug, PESO_CLASSE.length - 1, onde, giro);
		if (e != null) {
			e.tornarConvidado();
			mundo.addFreshEntity(e);
		}
		return e;
	}

	/** Este Mestre já está por aqui como convidado: em casa, numa cadeira ou na roda dos Mestres? */
	public static boolean convidadoPerto(ServerLevel mundo, Vec3 onde, String slug, double raio) {
		return NO_MUNDO.stream().anyMatch(m -> m.level() == mundo && !m.isRemoved() && m.convidado() && m.slug().equals(slug) && m.position().closerThan(onde, raio));
	}

	public static boolean combina(Holder<Biome> bioma, List<String> biomas) {
		for (String b : biomas)
			if (b.startsWith("#") ? bioma.is(TagKey.create(Registries.BIOME, Identifier.parse(b.substring(1))))
					: bioma.is(ResourceKey.create(Registries.BIOME, Identifier.parse(b))))
				return true;
		return false;
	}
}
