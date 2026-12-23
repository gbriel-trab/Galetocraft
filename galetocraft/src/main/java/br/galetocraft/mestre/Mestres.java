package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mestres Elementais no mundo (acervo oficial v1.1, elenco provisório e Competência Didática, 10/11/2026):
 * <ul>
 * <li>surgem de vez em quando perto do jogador, no bioma do habitat de cada um (frequência PROVISÓRIA: o banco não a
 * define), com classe Instrutor 65% / Veterano 25% / Mestre 10%; a classe decide a força dos golpes que ele ensina
 * ({@link Aprendizado#complexidade});</li>
 * <li>conversar com um Mestre revela, no Galetário, o que as espécies do seu bando aprendem em treino;</li>
 * <li>o treino é gratuito e repetível: escolhe-se o aprendiz e o golpe; a Rinha de treino faz o resto.</li>
 * </ul>
 * Só surgem Mestres que têm parceiros já no jogo (regra "só aprovados no jogo"); o Terreiro usa qualquer espécie.
 */
public final class Mestres {
	/** Peso das classes entre os Mestres que surgem (oficial). */
	private static final int[] PESO_CLASSE = { 65, 25, 10 };
	/** A cada quantos ticks tenta trazer um Mestre para perto de cada jogador, e a chance (PROVISÓRIO). */
	private static final int INTERVALO = 1200;
	private static final double CHANCE = 0.12;
	/** Sem outro Mestre a esta distância do jogador. */
	private static final double RAIO_SEM_MESTRE = 96;

	private Mestres() {}

	/** Servidor → cliente: abrir a tela do Mestre (entidade, id curto e classe). */
	public record Abrir(int entidade, String slug, int classe) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("mestre_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
				Abrir::entidade, ByteBufCodecs.STRING_UTF8, Abrir::slug, ByteBufCodecs.VAR_INT, Abrir::classe, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: treinar o galeto (identidade permanente) no golpe escolhido. */
	public record Treinar(int entidade, UUID galeto, String golpe) implements CustomPacketPayload {
		public static final Type<Treinar> TIPO = new Type<>(GaletocraftMod.id("mestre_treinar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Treinar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT,
				Treinar::entidade, UUIDUtil.STREAM_CODEC, Treinar::galeto, ByteBufCodecs.STRING_UTF8, Treinar::golpe, Treinar::new);

		@Override
		public Type<Treinar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Treinar.TIPO, Treinar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Treinar.TIPO, (p, ctx) -> treinar(ctx.player(), p));
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			if (servidor.getTickCount() % INTERVALO != 0)
				return;
			for (ServerPlayer p : servidor.getPlayerList().getPlayers())
				tentarSurgir(p);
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
										ctx.getSource().sendFailure(Component.literal("Mestre desconhecido: " + slug));
										return 0;
									}
									final Vec3 v = p.getViewVector(1f).multiply(1, 0, 1).normalize();
									final Vec3 pos = p.position().add(v.scale(6));
									final MestreEntity e = surgir((ServerLevel) p.level(), m, BlockPos.containing(pos), p.getRandom());
									if (e != null)
										e.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
									return e == null ? 0 : 1;
								})))));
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
				for (Elemento ameaca : Elemento.values())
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

	private static List<Especie> especiesNoJogo() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return java.util.stream.IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie).filter(e -> e != null && noJogo(e)).toList();
	}

	private static boolean noJogo(Especie e) {
		return BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(e.id()));
	}

	// ---------------------------------------------------------------- conversa e treino

	/** O jogador clicou no Mestre: revela o treino das espécies do bando e plantel e abre a tela. */
	static void abrir(ServerPlayer jogador, MestreEntity mestre) {
		if (GerenciadorRinhas.emRinha(jogador))
			return;
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final List<EquipeTreinador.Guardado> todos = new ArrayList<>(eq.equipe());
		todos.addAll(eq.reservas());
		for (EquipeTreinador.Guardado g : todos) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null)
				for (Aprendizado.Item i : Aprendizado.get().porMestre(e.numero()))
					Descobertas.aprenderComMestre(jogador, e, i.id());
		}
		ServerPlayNetworking.send(jogador, new Abrir(mestre.getId(), mestre.slug(), mestre.classe()));
	}

	static void treinar(ServerPlayer jogador, Treinar t) {
		final Entity ent = jogador.level().getEntity(t.entidade());
		if (!(ent instanceof MestreEntity mestre) || mestre.distanceToSqr(jogador) > 12 * 12)
			return;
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
		// o golpe precisa estar no treino da espécie, não pode ser assinatura nem já aprendido
		Aprendizado.Item item = null;
		for (Aprendizado.Item i : Aprendizado.get().porMestre(esp.numero()))
			if (i.id().equals(t.golpe()) && !i.exclusivo())
				item = i;
		if (item == null || aprendiz.individuo().golpesDeMestre().contains(item.id()))
			return;
		// a classe do Mestre decide a força das técnicas que ele ensina
		if (Aprendizado.complexidade(item) > mestre.classe()) {
			jogador.displayClientMessage(Component.literal("Este " + Aprendizado.CLASSES_MESTRE[mestre.classe()].toLowerCase()
					+ " não ensina uma técnica tão forte.").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Desafio treino = Desafio.treino(m, galetos(trio(m, especiesDoTime(m), especiesNoJogo(), jogador.getRandom()),
				EquipeTreinador.de(jogador).maiorNivel(), jogador.getRandom()), Aprendizado.golpe(esp.numero(), item))
				.falando(m.nome() + " aceitou o treino!")
				.nofim(m.nome() + " venceu o treino. Volte quando quiser tentar de novo.",
						"Você deixou o treino. O Mestre continua lá quando quiser voltar.")
				.com(mestre)
				.aoTerminar(r -> {
					if (r.venceu())
						Plumas.vencer(jogador, m.slug());
				});
		if (!GerenciadorRinhas.iniciar(jogador, treino, List.of(aprendiz.id())))
			jogador.displayClientMessage(Component.literal("Não deu para começar o treino aqui.").withStyle(ChatFormatting.GRAY), true);
	}

	// ---------------------------------------------------------------- surgimento

	private static void tentarSurgir(ServerPlayer p) {
		if (p.isSpectator() || GerenciadorRinhas.emRinha(p) || p.level().dimension() != Level.OVERWORLD)
			return;
		final RandomSource rnd = p.getRandom();
		if (rnd.nextDouble() >= CHANCE)
			return;
		final ServerLevel mundo = (ServerLevel) p.level();
		if (!mundo.getEntitiesOfClass(MestreEntity.class, new AABB(p.blockPosition()).inflate(RAIO_SEM_MESTRE)).isEmpty())
			return;
		final double ang = rnd.nextDouble() * Math.PI * 2, dist = 22 + rnd.nextDouble() * 16;
		final BlockPos alvo = BlockPos.containing(p.getX() + Math.cos(ang) * dist, p.getY(), p.getZ() + Math.sin(ang) * dist);
		if (!mundo.hasChunkAt(alvo))
			return;
		final Holder<Biome> bioma = mundo.getBiome(alvo);
		final List<Aprendizado.Mestre> candidatos = new ArrayList<>();
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			if (disponivel(m) && combina(bioma, m.biomas()))
				candidatos.add(m);
		if (candidatos.isEmpty())
			return;
		final MestreEntity e = surgir(mundo, candidatos.get(rnd.nextInt(candidatos.size())), alvo, rnd);
		if (e != null)
			GaletocraftMod.LOGGER.info("Mestre {} surgiu perto de {}", e.slug(), p.getName().getString());
	}

	private static boolean combina(Holder<Biome> bioma, List<String> biomas) {
		for (String b : biomas)
			if (b.startsWith("#") ? bioma.is(TagKey.create(Registries.BIOME, Identifier.parse(b.substring(1))))
					: bioma.is(ResourceKey.create(Registries.BIOME, Identifier.parse(b))))
				return true;
		return false;
	}

	/** Coloca o Mestre no chão da coluna, com a classe sorteada. */
	static MestreEntity surgir(ServerLevel mundo, Aprendizado.Mestre m, BlockPos perto, RandomSource rnd) {
		final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, perto.getX(), perto.getZ());
		final MestreEntity e = ModEntidades.MESTRE.create(mundo, EntitySpawnReason.EVENT);
		if (e == null)
			return null;
		int sorteio = rnd.nextInt(100), classe = 0;
		while (classe < PESO_CLASSE.length - 1 && sorteio >= PESO_CLASSE[classe])
			sorteio -= PESO_CLASSE[classe++];
		e.definir(m.slug(), classe);
		e.snapTo(perto.getX() + 0.5, y, perto.getZ() + 0.5, rnd.nextFloat() * 360f, 0);
		mundo.addFreshEntity(e);
		mundo.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
		return e;
	}
}
