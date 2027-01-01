package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.ChefoesRegras.Chefao;
import br.galetocraft.chefe.ChefoesRegras.Grau;
import br.galetocraft.desafio.Roda;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.Premios;
import br.galetocraft.registro.ModItens;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mato.Despojos;
import br.galetocraft.mestre.NoiteRegras;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.terra.Chao;
import br.galetocraft.terra.Terras;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os chefões: galetos enormes, de coroa de bronze, prata ou ouro, espalhados pelo mundo de cima ({@link ChefoesRegras}). Onde cada um mora
 * sai só da semente do mundo, e vale também para mundos de antes. Quem chega perto fica sabendo dele, e ele entra no mapa. Joga-se o galeto
 * contra ele, como contra qualquer outro; quando ele cai, a recompensa salta do chão para todos que estão por perto. Dias depois, chega
 * outro no lugar.
 */
public final class Chefoes implements ChefeNoMundo {
	public static final String TIPO = "chefao";
	private static final ChefoesRegras N = ChefoesRegras.N;
	/** Quantos ticks até tentar de novo um lugar sem chão que sirva, e onde mais ele procura. */
	private static final int OUTRA_VEZ = 600;
	private static final int[] AO_LADO = { 0, 40 };
	private static final double REPARA = 22, FOI_EMBORA = 48;

	/** O lugar de um chefão. {@code vez}: quantos já caíram ali. */
	record Lugar(int cx, int cz, BlockPos centro, int vez, Chefao quem) {
		String chave() {
			return cx + "," + cz;
		}
	}

	/** Quantos já caíram num quadrado, e o dia em que caiu o último. */
	record Queda(int vez, long dia) {
		static final Codec<Queda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("vez").forGetter(Queda::vez), Codec.LONG.fieldOf("dia").forGetter(Queda::dia)).apply(i, Queda::new));
	}

	/** Um chefão de que a pessoa sabe. */
	record Visto(int vez, String quem, BlockPos onde) {
		static final Codec<Visto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("vez").forGetter(Visto::vez), Codec.STRING.fieldOf("quem").forGetter(Visto::quem),
				BlockPos.CODEC.fieldOf("onde").forGetter(Visto::onde)).apply(i, Visto::new));
	}

	/** No mundo de cima. */
	private static final AttachmentType<Map<String, Queda>> CAIRAM = AttachmentRegistry.create(GaletocraftMod.id("chefoes_caidos"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Queda.CODEC)));
	private static final AttachmentType<Map<String, Visto>> VISTOS = AttachmentRegistry.create(GaletocraftMod.id("chefoes_vistos"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Visto.CODEC)).copyOnDeath());

	// só com o mundo aberto
	private static final Long2ObjectMap<Optional<BlockPos>> SABIDOS = new Long2ObjectOpenHashMap<>();
	private static final Map<String, Presenca> CORPOS = new HashMap<>();
	private static final Map<String, BlockPos> PONTOS = new HashMap<>();
	private static final Map<String, Long> TENTAR = new HashMap<>();
	private static final Map<String, UUID> LUTANDO = new HashMap<>(), ACABANDO = new HashMap<>();
	private static final Map<String, Set<UUID>> VIU = new HashMap<>();

	private Chefoes() {}

	public static void registrar() {
		BauDoChefe.registrar();
		ChefesNoMundo.registrar(TIPO, new Chefoes());
		ServerTickEvents.END_SERVER_TICK.register(Chefoes::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			SABIDOS.clear();
			for (Map<?, ?> m : List.of(CORPOS, PONTOS, TENTAR, LUTANDO, ACABANDO, VIU))
				m.clear();
		});
		Lugares.fonte((p, saida) -> {
			final Map<String, Queda> cairam = cairam(p.level().getServer());
			p.getAttachedOrElse(VISTOS, Map.of()).forEach((chave, v) -> {
				final Chefao c = ChefoesRegras.de(v.quem());
				if (c != null && cairam.getOrDefault(chave, new Queda(0, 0)).vez() == v.vez())
					saida.accept(new Lugares.Lugar("chefao_" + N.graus().get(c.grau()).id(), Level.OVERWORLD, v.onde(), Textos.t("chefao.lugar", apelido(p, c), N.graus().get(c.grau()).nivel())));
			});
		});
	}

	private static Map<String, Queda> cairam(MinecraftServer s) {
		return s.overworld().getAttachedOrElse(CAIRAM, Map.of());
	}

	private static String apelido(ServerPlayer p, Chefao c) {
		return Apelidos.daEspecie(Textos.Lingua.de(p), c.especie(), c.apelido());
	}

	// ---------------------------------------------------------------- onde ficam

	/** O chão no meio do lugar deste quadrado, ou vazio: água, barranco, perto demais do começo ou terra de alguém. */
	private static @Nullable BlockPos centro(ServerLevel mundo, int cx, int cz) {
		final long chave = ChunkPos.asLong(cx, cz);
		Optional<BlockPos> o = SABIDOS.get(chave);
		if (o == null) {
			final int[] m = N.meio(mundo.getSeed(), cx, cz);
			final var fonte = mundo.getChunkSource();
			BlockPos chao = doComeco(mundo, m[0], m[1]) < N.longeDoComeco() ? null : Chao.achar(fonte.getGenerator(), mundo, fonte.randomState(), m[0], m[1], 8, 10, false);
			if (chao != null && Terras.daqui(mundo, chao) != null)
				chao = null;
			SABIDOS.put(chave, o = Optional.ofNullable(chao));
		}
		return o.orElse(null);
	}

	private static double doComeco(ServerLevel mundo, int x, int z) {
		final BlockPos c = mundo.getRespawnData().pos();
		return Math.hypot(x - c.getX(), z - c.getZ());
	}

	/** Quem mora neste quadrado agora; null = ninguém, ou o último ainda não faz tantos dias que caiu. */
	private static @Nullable Lugar lugar(ServerLevel mundo, int cx, int cz) {
		final BlockPos centro = centro(mundo, cx, cz);
		if (centro == null)
			return null;
		final Queda q = cairam(mundo.getServer()).get(cx + "," + cz);
		if (q != null && Dia.hoje(mundo) < q.dia() + N.voltaEm())
			return null;
		final int vez = q == null ? 0 : q.vez();
		final var fonte = mundo.getChunkSource();
		final Holder<Biome> bioma = fonte.getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(centro.getX()), QuartPos.fromBlock(mundo.getMaxY()), QuartPos.fromBlock(centro.getZ()),
				fonte.randomState().sampler());
		final Chefao c = N.quem(HabitatGaletos.quemReina(bioma), doComeco(mundo, centro.getX(), centro.getZ()), ChefoesRegras.sorte(mundo.getSeed(), cx, cz, vez + 1));
		return c == null ? null : new Lugar(cx, cz, centro, vez, c);
	}

	/** Os que moram a até tantos blocos deste ponto. */
	static List<Lugar> perto(ServerLevel mundo, BlockPos onde, int blocos) {
		final List<Lugar> l = new ArrayList<>();
		for (int cx = Math.floorDiv(onde.getX() - blocos, N.quadrado()); cx <= Math.floorDiv(onde.getX() + blocos, N.quadrado()); cx++)
			for (int cz = Math.floorDiv(onde.getZ() - blocos, N.quadrado()); cz <= Math.floorDiv(onde.getZ() + blocos, N.quadrado()); cz++) {
				final Lugar a = lugar(mundo, cx, cz);
				if (a != null && longe(a.centro(), onde) <= blocos)
					l.add(a);
			}
		return l;
	}

	/** O mais perto deste ponto, onde ele mora; null = nenhum numa caminhada boa. */
	public static @Nullable BlockPos maisPerto(ServerLevel mundo, BlockPos onde) {
		return mundo.dimension() != Level.OVERWORLD ? null : perto(mundo, onde, 2 * N.quadrado()).stream().map(Lugar::centro).min(Comparator.comparingDouble(c -> longe(c, onde))).orElse(null);
	}

	private static double longe(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	/** Onde ele fica em pé: o melhor chão dali, escolhido quando o terreno chega. */
	private static @Nullable BlockPos ponto(ServerLevel mundo, Lugar a) {
		final BlockPos antes = PONTOS.get(a.chave());
		if (antes != null && (!mundo.isPositionEntityTicking(antes) || Clareira.serve(mundo, antes)))
			return antes;
		final long agora = mundo.getGameTime();
		if (!Clareira.chegou(mundo, a.centro()) || agora < TENTAR.getOrDefault(a.chave(), 0L))
			return null;
		BlockPos novo = null;
		for (int i = 0; i < 8 * AO_LADO.length && novo == null; i++) {
			final int longe = AO_LADO[i / 8];
			if (longe == 0 && i % 8 > 0)
				continue;
			final BlockPos lado = a.centro().offset((int) (Math.cos(i * Math.PI / 4) * longe), 0, (int) (Math.sin(i * Math.PI / 4) * longe));
			if (Clareira.chegou(mundo, lado))
				novo = Clareira.escolher(mundo, lado, List.of(), false);
		}
		TENTAR.put(a.chave(), agora + OUTRA_VEZ);
		if (novo != null)
			PONTOS.put(a.chave(), novo);
		return novo;
	}

	// ---------------------------------------------------------------- no mundo

	private static void tick(MinecraftServer s) {
		if (s.getTickCount() % 20 != 7)
			return;
		final ServerLevel mundo = s.overworld();
		if (!s.getWorldData().worldGenOptions().generateStructures() && PONTOS.isEmpty()) // mundo plano de quem constrói: sem surpresas
			return;
		final Map<String, Lugar> aqui = new HashMap<>();
		for (ServerPlayer p : mundo.players())
			if (p.isAlive() && !p.isSpectator())
				for (Lugar a : perto(mundo, p.blockPosition(), N.conheceA())) {
					aqui.put(a.chave(), a);
					conhecer(p, a);
				}
		aqui.values().forEach(a -> olhar(mundo, a));
		CORPOS.entrySet().removeIf(e -> {
			if (aqui.containsKey(e.getKey()))
				return false;
			e.getValue().tirar();
			return true;
		});
	}

	private static void olhar(ServerLevel mundo, Lugar a) {
		if (LUTANDO.containsKey(a.chave()) || naCena(mundo, a.chave()) || !Visitas.podeChegar(mundo))
			return;
		final Presenca corpo = CORPOS.computeIfAbsent(a.chave(), k -> new Presenca());
		final BlockPos onde = corpo.corpo() != null ? PONTOS.getOrDefault(a.chave(), a.centro()) : ponto(mundo, a);
		final GaloEntity g = onde == null ? null : corpo.olhar(mundo, Vec3.atBottomCenterOf(onde), () -> nascer(mundo, a, onde));
		if (g != null)
			cumprimentar(mundo, a, g);
	}

	/** O maior tamanho que couber ali. */
	private static @Nullable GaloEntity nascer(ServerLevel mundo, Lugar a, BlockPos onde) {
		final Grau grau = N.graus().get(a.quem().grau());
		final var ind = NoiteRegras.galeto(a.quem().especie(), grau.nivel(), List.of(), mundo.getRandom()).individuo();
		final var medida = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(a.quem().especie())).getDimensions();
		float tamanho = grau.tamanho();
		while (tamanho > 1.5f && !mundo.noCollision(medida.scale(tamanho).makeBoundingBox(Vec3.atBottomCenterOf(onde)).move(0, 0.05, 0).deflate(0.1, 0, 0.1)))
			tamanho -= 0.25f;
		return ChefesNoMundo.nascer(mundo, ChefoesRegras.texto(a.quem()), a.quem().especie(), ind, Vec3.atBottomCenterOf(onde), mundo.getRandom().nextFloat() * 360, tamanho, 5);
	}

	/** Quem chega perto fica sabendo, e ele entra no mapa. */
	private static void conhecer(ServerPlayer p, Lugar a) {
		final Map<String, Visto> l = p.getAttachedOrElse(VISTOS, Map.of());
		final Visto antes = l.get(a.chave());
		final BlockPos onde = PONTOS.getOrDefault(a.chave(), a.centro());
		if (antes != null && antes.vez() == a.vez() && antes.onde().equals(onde))
			return;
		final Map<String, Visto> mais = new HashMap<>(l);
		mais.put(a.chave(), new Visto(a.vez(), ChefoesRegras.texto(a.quem()), onde));
		p.setAttached(VISTOS, Map.copyOf(mais));
		if (antes == null || antes.vez() != a.vez())
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("chefao.perto." + N.graus().get(a.quem().grau()).id(), apelido(p, a.quem()), N.graus().get(a.quem().grau()).nivel()),
					ChatFormatting.GOLD, false, onde);
	}

	/** Ele se vira para quem chega e mostra o tamanho das asas. */
	private static void cumprimentar(ServerLevel mundo, Lugar a, GaloEntity g) {
		final Set<UUID> viu = VIU.computeIfAbsent(a.chave(), k -> new HashSet<>());
		viu.removeIf(id -> !(mundo.getPlayerByUUID(id) instanceof Player p) || p.distanceTo(g) > FOI_EMBORA);
		for (ServerPlayer p : mundo.players()) {
			if (p.isSpectator() || !p.isAlive() || p.distanceTo(g) > REPARA || GerenciadorRinhas.emRinha(p) || !g.hasLineOfSight(p) || !viu.add(p.getUUID()))
				continue;
			g.getNavigation().stop();
			final float giro = (float) Math.toDegrees(Math.atan2(p.getZ() - g.getZ(), p.getX() - g.getX())) - 90;
			g.setYRot(giro);
			g.setYBodyRot(giro);
			g.getLookControl().setLookAt(p, 60, 60);
			g.tocar(GaloEntity.EXIBIR);
			br.galetocraft.entidade.Vozes.cantar(g);
			return;
		}
	}

	// ---------------------------------------------------------------- a luta

	@Override
	public Component nome(String quem) {
		final Chefao c = ChefoesRegras.de(quem);
		return c == null ? Component.literal(quem) : Textos.t("chefao.nome", Apelidos.daEspecie(Textos.Lingua.daTela(), c.especie(), c.apelido()));
	}

	/** O mapa já tem a coroa no lugar dele. */
	@Override
	public boolean noMapa(String quem) {
		return false;
	}

	@Override
	public void tocar(ServerPlayer p, GaloEntity corpo, String quem) {
		p.displayClientMessage(Textos.t("chefao.toque", Component.keybind("key.galetocraft.lancar")).withStyle(ChatFormatting.GOLD), true);
	}

	@Override
	public void lancar(ServerPlayer p, GaloEntity corpo, String quem) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Lugar a = CORPOS.entrySet().stream().filter(e -> e.getValue().corpo() == corpo).findFirst().flatMap(e -> perto(mundo, corpo.blockPosition(), 128).stream()
				.filter(l -> l.chave().equals(e.getKey())).findFirst()).orElse(null);
		if (a == null || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || LUTANDO.containsKey(a.chave()))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final Grau grau = N.graus().get(a.quem().grau());
		final String nome = apelido(p, a.quem());
		final Vec3 onde = corpo.position(), lugar = Roda.lugar(p, onde, false);
		final Desafio luta = new Desafio(Desafio.Tipo.CHEFAO, nome, nome, List.of(NoiteRegras.galeto(a.quem().especie(), grau.nivel(), List.of(), p.getRandom())))
				.falando(Textos.em(p, "chefao.abertura", nome))
				.nofim(Textos.em(p, "chefao.fim.perdeu", nome), Textos.em(p, "chefao.fim.deixou", nome))
				.aoVencer(Textos.em(p, "chefao.fim.venceu", nome))
				.comChefe(Chefes.chefao(nome, grau.vigor(), grau.naRinha(), a.quem().grau() + 1))
				.comandadoPor(new Comandante(0.2, 0, 0))
				.em(lugar)
				.aoTerminar(r -> acabou(r, a, onde));
		LUTANDO.put(a.chave(), p.getUUID());
		if (lugar != null && GerenciadorRinhas.iniciar(p, luta, null))
			CORPOS.get(a.chave()).tirar(); // o que luta é a cópia dele na arena
		else {
			LUTANDO.remove(a.chave());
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

	private static void acabou(EventosRinha.Resultado r, Lugar a, Vec3 onde) {
		LUTANDO.remove(a.chave());
		ACABANDO.put(a.chave(), r.jogador().getUUID());
		if (!r.venceu())
			return;
		final ServerPlayer quemVenceu = r.jogador();
		final ServerLevel mundo = quemVenceu.level().getServer().overworld();
		final Map<String, Queda> cairam = new HashMap<>(cairam(mundo.getServer()));
		cairam.put(a.chave(), new Queda(a.vez() + 1, Dia.hoje(mundo)));
		mundo.setAttached(CAIRAM, Map.copyOf(cairam));
		VIU.remove(a.chave());
		mundo.playSound(null, onde.x, onde.y, onde.z, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1, 0.7f);
		mundo.sendParticles(Miudos.ESTRELINHA, onde.x, onde.y + 1.2, onde.z, 40, 1, 0.8, 1, 0.12);
		for (ServerPlayer p : List.copyOf(mundo.players()))
			if (p == quemVenceu || p.isAlive() && !p.isSpectator() && p.position().distanceTo(onde) <= N.divideA())
				premiar(mundo, p, a.quem(), onde, p == quemVenceu ? Premios.vezesNosGraos(r) : 1);
	}

	/** O tesouro salta do chão, onde ele estava. Só esta pessoa pega o que é dela. */
	private static void premiar(ServerLevel mundo, ServerPlayer p, Chefao c, Vec3 onde, int vezesNosGraos) {
		final Grau grau = N.graus().get(c.grau());
		final List<ItemStack> l = new ArrayList<>();
		for (ItemStack pilha : grau.pilhas())
			for (int i = 0; i < (pilha.is(ModItens.GRAOS) ? vezesNosGraos : 1); i++)
				l.add(pilha.copy());
		l.add(BauDoChefe.com(c.grau(), c.especie(), mundo.getRandom()));
		final Despojos.DaEspecie dela = Despojos.de(c.especie());
		if (dela != null && !dela.raro().isEmpty())
			l.add(dela.raro().copy());
		Premios.saltar(mundo, onde, p, l);
		ExperienceOrb.award(mundo, onde.add(0, 0.5, 0), grau.xp());
		Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t("chefao.venceu", apelido(p, c)), ChatFormatting.GOLD, true, null);
	}

	// ---------------------------------------------------------------- para as provas

	/** Os que moram em volta deste ponto: a chave e onde ficam. */
	public static Map<String, BlockPos> testePerto(ServerLevel mundo, BlockPos onde, int blocos) {
		final Map<String, BlockPos> l = new HashMap<>();
		perto(mundo, onde, blocos).forEach(a -> l.put(a.chave(), a.centro()));
		return l;
	}

	/** Quem mora ali agora ("chefao:0:taturico:12"), ou null. */
	public static @Nullable String testeQuem(ServerLevel mundo, String chave) {
		final String[] p = chave.split(",");
		final Lugar a = lugar(mundo, Integer.parseInt(p[0]), Integer.parseInt(p[1]));
		return a == null ? null : ChefoesRegras.texto(a.quem());
	}

	public static @Nullable GaloEntity testeCorpo(String chave) {
		return CORPOS.containsKey(chave) ? CORPOS.get(chave).corpo() : null;
	}

	/** Neste quadrado mora alguém, bem aqui (o mundo das provas é plano, sem terreno sorteado). */
	public static String testeMorar(ServerLevel mundo, BlockPos onde) {
		final int cx = Math.floorDiv(onde.getX(), N.quadrado()), cz = Math.floorDiv(onde.getZ(), N.quadrado());
		SABIDOS.put(ChunkPos.asLong(cx, cz), Optional.of(onde));
		PONTOS.put(cx + "," + cz, onde);
		return cx + "," + cz;
	}

	/** O desta vez cai agora, e o próximo já pode chegar. */
	public static void testeCair(ServerLevel mundo, String chave) {
		final Map<String, Queda> m = new HashMap<>(cairam(mundo.getServer()));
		m.put(chave, new Queda(m.getOrDefault(chave, new Queda(0, 0)).vez() + 1, Dia.hoje(mundo) - N.voltaEm()));
		mundo.getServer().overworld().setAttached(CAIRAM, Map.copyOf(m));
		if (CORPOS.containsKey(chave))
			CORPOS.remove(chave).tirar();
	}

	/** Como se todos os que caíram tivessem caído há dias. */
	public static void testePassarDias(ServerLevel mundo) {
		final Map<String, Queda> m = new HashMap<>();
		cairam(mundo.getServer()).forEach((k, q) -> m.put(k, new Queda(q.vez(), Dia.hoje(mundo) - N.voltaEm())));
		mundo.getServer().overworld().setAttached(CAIRAM, Map.copyOf(m));
	}

	/** Ninguém mora em lugar nenhum, e esta pessoa não sabe de ninguém. */
	public static void testeEsquecer(ServerPlayer p) {
		p.level().getServer().overworld().removeAttached(CAIRAM);
		p.removeAttached(VISTOS);
		CORPOS.values().forEach(Presenca::tirar);
		for (Map<?, ?> m : List.of(CORPOS, PONTOS, TENTAR, LUTANDO, ACABANDO, VIU, SABIDOS))
			m.clear();
	}
}
