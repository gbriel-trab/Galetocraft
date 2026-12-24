package br.galetocraft.galista;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Roda;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galista.GalistaEntity.Fala;
import br.galetocraft.galista.GalistaEntity.Momento;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.NoiteDosSete;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Encontros;
import br.galetocraft.texto.Textos;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Galista de passagem (ideia 21): de vez em quando, de manhã até o meio da tarde, chega a pé um galista com dois galetos e
 * grita desafio. A Rinha é curta e no nível do jogador; se ele perde, conta onde mora um galeto que falta no Galetário.
 * <ul>
 * <li>no máximo um por dia do jogo para cada jogador, e dá para recusar sempre;</li>
 * <li>ele surge fora da vista, vem andando e para a uns passos; o corpo dele é o {@link GalistaEntity};</li>
 * <li>os números e a gente ficam em galetocraft_dados/galistas.json ({@link DadosGalista}).</li>
 * </ul>
 */
public final class Galistas {
	/** Quantas frases há de cada tipo em ferramentas/idiomas/galista.json (as chaves terminam em 1, 2, 3...). */
	static final int DESAFIOS = 8, RECUSAS = 3, CANSOU = 2, ABERTURAS = 3, PERDEU = 3, GANHOU = 3;

	public static final EntityType<GalistaEntity> TIPO = ModEntidades.registrar("galista", EntityType.Builder
			.<GalistaEntity>of(GalistaEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10));

	/** O último dia do jogo em que veio um galista para este jogador. */
	private static final AttachmentType<Long> DIA = AttachmentRegistry.create(GaletocraftMod.id("galista_dia"),
			b -> b.persistent(Codec.LONG).copyOnDeath());

	/** Os galistas que estão no mundo agora. */
	private static final Set<GalistaEntity> ATIVOS = new HashSet<>();
	/** Onde cada jogador estava na tentativa anterior: quem está de viagem não recebe visita. */
	private static final Map<UUID, Vec3> ONDE_ESTAVA = new HashMap<>();
	/** Quem já viu cada um deles: só então ele entra no mapa. */
	private static final Map<GalistaEntity, Set<UUID>> VISTOS = new HashMap<>();
	/** Galetos de um galista que sumiu, apagados no fim do tick (fora de qualquer percurso das entidades). */
	private static final List<GaloEntity> SOBRAS = new ArrayList<>();

	/** De quanto o jogador pode ter saído do lugar entre duas tentativas para ainda valer a pena vir. */
	private static final double DE_VIAGEM = 16;
	/** Menos luz do céu que isto é caverna ou porão. */
	private static final int LUZ_DO_CEU = 3;
	/** O mais longe do jogador que o fim do caminho pode ficar: de lá ele ainda grita e é ouvido. */
	private static final double FIM_DO_CAMINHO = 20;
	/** Distância para conversar e responder. */
	private static final double ALCANCE = 12;

	private Galistas() {}

	/** Servidor → cliente: abrir a conversa. O nome e a cara dele o cliente já vê; os galetos, não. */
	public record Abrir(int entidade, List<Galeto> galetos) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("galista_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade,
				Galeto.CODEC.apply(ByteBufCodecs.list(TimeGalista.QUANTOS)), Abrir::galetos, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Um galeto dele, como aparece na conversa. */
	public record Galeto(String especie, int nivel) {
		static final StreamCodec<ByteBuf, Galeto> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Galeto::especie, ByteBufCodecs.VAR_INT,
				Galeto::nivel, Galeto::new);
	}

	/** Cliente → servidor: aceita a Rinha ou não. */
	public record Responder(int entidade, boolean aceita) implements CustomPacketPayload {
		public static final Type<Responder> TIPO = new Type<>(GaletocraftMod.id("galista_responder"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Responder> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Responder::entidade,
				ByteBufCodecs.BOOL, Responder::aceita, Responder::new);

		@Override
		public Type<Responder> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		FabricDefaultAttributeRegistry.register(TIPO, GalistaEntity.criarAtributos());
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Responder.TIPO, Responder.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Responder.TIPO, (r, ctx) -> responder(ctx.player(), r));
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			for (GaloEntity g : SOBRAS)
				if (!g.isRemoved())
					g.discard();
			SOBRAS.clear();
			// quem saiu do pedaço vivo do mundo congela: em vez disso, segue viagem de uma vez
			if (servidor.getTickCount() % 20 == 0)
				for (GalistaEntity g : List.copyOf(ATIVOS))
					if (!((ServerLevel) g.level()).isPositionEntityTicking(g.blockPosition()))
						g.sumir(false);
			if (servidor.getTickCount() % DadosGalista.get().intervalo() == 0)
				for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
					if (podeReceber(p) && p.getRandom().nextDouble() < DadosGalista.get().chance())
						trazer(p);
		});
		ServerPlayerEvents.LEAVE.register(p -> ONDE_ESTAVA.remove(p.getUUID()));
		Lugares.fonte(Galistas::noMapa);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ATIVOS.clear();
			VISTOS.clear();
			ONDE_ESTAVA.clear();
			SOBRAS.clear();
		});
	}

	// ---------------------------------------------------------------- quando ele vem

	/** A hora, o lugar e o que o jogador está fazendo deixam um galista chegar agora. */
	static boolean podeReceber(ServerPlayer p) {
		final Vec3 antes = ONDE_ESTAVA.put(p.getUUID(), p.position());
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosGalista d = DadosGalista.get();
		final long hora = mundo.getDayTime() % 24000;
		return mundo.dimension() == Level.OVERWORLD && hora >= d.horaMin() && hora <= d.horaMax() && mundo.getGameRules().get(GameRules.SPAWN_MOBS)
				&& p.getAttachedOrElse(DIA, -1L) != Dia.hoje(mundo)
				&& p.isAlive() && !p.isSpectator() && !p.isSleeping() && !p.isFallFlying() && !p.getAbilities().flying && !GerenciadorRinhas.emRinha(p)
				&& antes != null && antes.distanceTo(p.position()) < DE_VIAGEM
				&& mundo.getBrightness(LightLayer.SKY, p.blockPosition()) >= LUZ_DO_CEU
				// a Noite dos sete ainda não acabou: a roda é deles
				&& !NoiteDosSete.perto(mundo, p.position(), d.raio())
				// dois contra um não é Rinha justa
				&& EquipeTreinador.de(p).equipe().size() >= TimeGalista.QUANTOS
				&& ATIVOS.stream().noneMatch(g -> g.level() == mundo && g.distanceTo(p) < d.raio());
	}

	/** Sorteia quem vem e com que galetos, acha um lugar de onde dá para chegar a pé e põe todo mundo na estrada. */
	static GalistaEntity trazer(ServerPlayer p) {
		final RandomSource rnd = p.getRandom();
		final DadosGalista d = DadosGalista.get();
		return chegar(p, d.gente().get(rnd.nextInt(d.gente().size())), TimeGalista.sortear(EquipeTreinador.de(p).equipe(), d, rnd), null);
	}

	/**
	 * Este galista vem até o jogador.
	 *
	 * @param de de onde ele sai (null = procura um lugar longe da vista)
	 * @return null se não achou lugar
	 */
	private static GalistaEntity chegar(ServerPlayer p, DadosGalista.Pessoa pessoa, List<EquipeTreinador.Guardado> time, Vec3 de) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final GalistaEntity g = TIPO.create(mundo, EntitySpawnReason.EVENT);
		if (g == null)
			return null;
		g.definir(pessoa, time);
		final Path caminho = de == null ? acharLugar(g, p) : daqui(g, p, de);
		if (caminho == null)
			return null;
		g.vir(p, caminho);
		mundo.addFreshEntity(g);
		g.chamarCompanhia();
		ATIVOS.add(g);
		p.setAttached(DIA, Dia.hoje(mundo));
		GaletocraftMod.LOGGER.debug("Galista {} a caminho de {}", g.nome(), p.getName().getString());
		return g;
	}

	private static Path daqui(GalistaEntity g, ServerPlayer p, Vec3 de) {
		g.snapTo(de.x, de.y, de.z, (float) Math.toDegrees(Math.atan2(p.getZ() - de.z, p.getX() - de.x)) - 90, 0);
		g.setYBodyRot(g.getYRot());
		g.setYHeadRot(g.getYRot());
		g.setOnGround(true); // só quem está no chão sabe fazer caminho
		return g.caminhoAte(p.position());
	}

	/**
	 * Põe o galista num chão firme, longe da vista de todos, de onde ele chega andando até perto do jogador. Olha poucos
	 * caminhos por vez, para não pesar: se nenhum serve, o jogo tenta de novo dali a pouco.
	 */
	private static Path acharLugar(GalistaEntity g, ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosGalista d = DadosGalista.get();
		final RandomSource rnd = p.getRandom();
		Path melhor = null;
		Vec3 deOnde = null;
		double menor = FIM_DO_CAMINHO;
		for (int i = 0, caminhos = 0; i < 24 && caminhos < 3 && menor > 6; i++) {
			final double rumo = rnd.nextDouble() * Math.PI * 2, longe = d.perto() + rnd.nextDouble() * (d.longe() - d.perto());
			final int x = Mth.floor(p.getX() + Math.cos(rumo) * longe), z = Mth.floor(p.getZ() + Math.sin(rumo) * longe);
			if (!mundo.isPositionEntityTicking(new BlockPos(x, p.getBlockY(), z)))
				continue;
			final BlockPos pos = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			final Vec3 pe = Vec3.atBottomCenterOf(pos);
			if (!chaoFirme(mundo, pos) || !mundo.noCollision(TIPO.getSpawnAABB(pe.x, pe.y, pe.z)) || avistado(mundo, pe.add(0, 1.6, 0), 96))
				continue;
			caminhos++;
			final Path c = daqui(g, p, pe);
			if (c == null || c.getEndNode() == null || c.getNodeCount() < 8)
				continue;
			final double falta = Vec3.atBottomCenterOf(c.getEndNode().asBlockPos()).distanceTo(p.position());
			if (falta < menor) {
				menor = falta;
				melhor = c;
				deOnde = pe;
			}
		}
		if (melhor != null)
			daqui(g, p, deOnde);
		return melhor;
	}

	private static boolean chaoFirme(ServerLevel mundo, BlockPos pos) {
		final BlockState chao = mundo.getBlockState(pos.below());
		return chao.isFaceSturdy(mundo, pos.below(), Direction.UP) && !chao.is(BlockTags.LEAVES) && mundo.getFluidState(pos).isEmpty();
	}

	/** Alguém está olhando para este ponto agora: cabe na tela dele e nada tapa. */
	static boolean avistado(ServerLevel mundo, Vec3 ponto, double alcance) {
		for (ServerPlayer p : mundo.players()) {
			final Vec3 olho = p.getEyePosition(), d = ponto.subtract(olho);
			if (p.isSpectator() || d.length() > alcance || d.normalize().dot(p.getViewVector(1)) < 0.35)
				continue;
			if (mundo.clip(new ClipContext(olho, ponto, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS)
				return true;
		}
		return false;
	}

	/** O galista saiu do mundo, de qualquer jeito: os dois galetos vão junto. */
	static void sumiu(GalistaEntity g) {
		SOBRAS.addAll(g.companhia());
		ATIVOS.remove(g);
		VISTOS.remove(g);
	}

	/** No mapa de quem já o viu, até ele pegar a estrada de novo. */
	private static void noMapa(ServerPlayer p, Consumer<Lugar> saida) {
		for (GalistaEntity g : ATIVOS) {
			if (g.level() != p.level() || g.momento() == Momento.PARTINDO)
				continue;
			final Set<UUID> viram = VISTOS.computeIfAbsent(g, x -> new HashSet<>());
			if (viram.contains(p.getUUID()) || g.distanceTo(p) <= DadosMapa.get().galistaVisto() && p.hasLineOfSight(g) && viram.add(p.getUUID()))
				saida.accept(new Lugar("galista", p.level().dimension(), g.blockPosition(), Textos.t("mapa.lugar.galista", g.nome())));
		}
	}

	// ---------------------------------------------------------------- a conversa

	/** O jogador clicou nele. */
	static void clicar(ServerPlayer p, GalistaEntity g) {
		if (GerenciadorRinhas.emRinha(p) || g.momento() == Momento.RINHA || g.momento() == Momento.CONVERSA)
			return;
		if (!g.veioPor(p)) {
			p.displayClientMessage(Textos.t("galista.de_outro", g.nome()).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (g.momento() == Momento.PARTINDO || g.momento() == Momento.BEBENDO) {
			p.displayClientMessage(Textos.t("galista.de_saida", g.nome()).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		g.ouvir();
		ServerPlayNetworking.send(p, new Abrir(g.getId(), g.time().stream().map(x -> new Galeto(x.especie(), x.individuo().nivel())).toList()));
	}

	private static void responder(ServerPlayer p, Responder r) {
		if (!(p.level().getEntity(r.entidade()) instanceof GalistaEntity g) || !g.veioPor(p) || g.distanceTo(p) > ALCANCE || !p.isAlive() || p.isSpectator()
				|| GerenciadorRinhas.emRinha(p) || g.momento() != Momento.ESPERANDO && g.momento() != Momento.BEBENDO)
			return;
		if (r.aceita())
			comecar(p, g);
		else if (g.momento() == Momento.ESPERANDO)
			g.recusado();
	}

	private static void comecar(ServerPlayer p, GalistaEntity g) {
		final String nome = g.nome();
		final Desafio d = new Desafio(Desafio.Tipo.GALISTA, nome, nome, g.time())
				.falando(Textos.em(p, "galista.abertura." + (1 + p.getRandom().nextInt(ABERTURAS)), nome))
				.nofim(Textos.em(p, "galista.fim.perdeu", nome), Textos.em(p, "galista.fim.deixou", nome))
				.com(g)
				.aoTerminar(r -> acabou(r, g));
		final Vec3 lugar = Roda.lugar(p, g.position(), true);
		if (lugar != null && GerenciadorRinhas.iniciar(p, d.em(lugar), null)) {
			g.lutar();
		} else {
			g.ouvir();
			g.falar(Textos.t("galista.nao_cabe"));
		}
	}

	/** A Rinha acabou: quem perdeu conta um segredo, quem ganhou comenta, e a estrada chama. */
	private static void acabou(EventosRinha.Resultado r, GalistaEntity g) {
		final ServerPlayer p = r.jogador();
		if (r.venceu())
			Caderneta.marcar(p, Caderneta.Meta.GALISTA);
		final Fala segredo = r.venceu() ? segredo(p, g.nome()) : null;
		if (g.isRemoved()) {
			// ele não está mais aqui (sumiu no meio da Rinha), mas o prometido é cumprido
			if (segredo != null) {
				p.sendSystemMessage(GalistaEntity.noChat(g.nome(), segredo.frase()));
				if (segredo.recado() != null)
					p.sendSystemMessage(segredo.recado());
			}
			return;
		}
		switch (r.fim()) {
			case VITORIA -> g.conversar(frase("galista.perdeu.", PERDEU, p), segredo);
			case DERROTA -> g.conversar(frase("galista.ganhou.", GANHOU, p));
			case FUGA -> g.conversar(new Fala(Textos.t("galista.deixou"), null));
			default -> g.partir();
		}
	}

	private static Fala frase(String chave, int quantas, ServerPlayer p) {
		return new Fala(Textos.t(chave + (1 + p.getRandom().nextInt(quantas))), null);
	}

	/** Quanta quirera ele deixa a quem já sabe onde mora todo mundo. */
	private static final int QUIRERA = 4;

	/** Onde mora um galeto que falta no Galetário. A pista fica guardada lá, com o nome de quem contou. */
	private static Fala segredo(ServerPlayer p, String quem) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final List<Especie> todas = IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie).filter(java.util.Objects::nonNull).toList();
		final boolean unicoLivre = todas.stream().filter(e -> Pistas.morada(e.id()) != null && Pistas.morada(e.id()).unico())
				.noneMatch(e -> Encontros.jaCapturado(p.level().getServer(), e.id()));
		final Especie e = Pistas.escolher(todas, Descobertas.de(p), unicoLivre, Pistas.Agora.em(p.level()), p.getRandom());
		if (e == null) {
			// o livro está completo: em vez do segredo, um punhado de quirera
			p.getInventory().placeItemBackInInventory(new ItemStack(ModItens.QUIRERA, QUIRERA));
			return new Fala(Textos.t("galista.sabe_tudo"), null);
		}
		Descobertas.guardarPista(p, e.id(), quem);
		return new Fala(Pistas.texto(e), Textos.t("galista.guardada", Component.keybind("key.galetocraft.galetario")).withStyle(ChatFormatting.GRAY));
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: este galista vem agora, deste lugar (null = de onde o jogo escolher), sem olhar hora nem dia. */
	public static GalistaEntity testeChegar(ServerPlayer p, DadosGalista.Pessoa pessoa, List<EquipeTreinador.Guardado> time, Vec3 de) {
		return chegar(p, pessoa, time, de);
	}

	/** Só para o teste automático: uma tentativa como as do jogo, sem o sorteio da chance. null = agora ele não vem. */
	public static GalistaEntity testeTentar(ServerPlayer p) {
		ONDE_ESTAVA.putIfAbsent(p.getUUID(), p.position());
		return podeReceber(p) ? trazer(p) : null;
	}

	/** Só para o teste automático: o que o vencido conta a este jogador. */
	public static String testeSegredo(ServerPlayer p) {
		return segredo(p, "Dona Nenê").frase().getString();
	}

	/** Só para o teste automático: esquece que já veio um hoje. */
	public static void testeOutroDia(ServerPlayer p) {
		p.removeAttached(DIA);
	}
}
