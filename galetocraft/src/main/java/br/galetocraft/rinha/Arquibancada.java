package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.registro.ModSons;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Amigo na arquibancada (ideia 27): quem clica no feno de uma Rinha em andamento senta do lado de quem luta, vê a torcida dele
 * e grita "Aê, galeto!" com a tecla de pular, uma vez, que soma {@link Torcida#GRITO} na torcida. Se o amigo vence, o Bando
 * de quem gritou ganha a parte dele da XP (xp_bando.json). Agachar levanta. Cada um volta para onde estava em pé antes de
 * sentar: o feno é só desenho e não segura ninguém.
 */
public final class Arquibancada {
	/** Quantos amigos cabem. */
	static final int LUGARES = 3;
	/** Quem está a mais do que isto do meio da roda não pede feno que se possa clicar. */
	private static final double PERTO = 20;
	/** Onde o corpo encosta no fardo, contado do topo dele. */
	private static final double ASSENTO = 0.02;

	/** Um amigo sentado. */
	private static final class Amigo {
		final ServerPlayer jogador;
		final Entity cadeira;
		final Vec3 lugar, deOnde;

		Amigo(ServerPlayer jogador, Entity cadeira, Vec3 lugar, Vec3 deOnde) {
			this.jogador = jogador;
			this.cadeira = cadeira;
			this.lugar = lugar;
			this.deOnde = deOnde;
		}
	}

	/** Quem está sentado agora, em qualquer Rinha. */
	private static final Map<UUID, Arquibancada> SENTADOS = new HashMap<>();

	private final Rinha rinha;
	private final ArenaTerreiro arena;
	private final Plateia plateia;
	private final List<Amigo> amigos = new ArrayList<>();
	/**
	 * Quem já gritou nesta Rinha, e quem sentou antes da metade dela (só o grito desses vale XP). Levantar e sentar de novo não
	 * dá outro grito nem tira a vez de ninguém.
	 */
	private final Set<UUID> gritaram = new HashSet<>(), cedo = new HashSet<>();
	private boolean clicavel;
	private int tick, torcida;
	private boolean porUmFio;

	Arquibancada(Rinha rinha, ArenaTerreiro arena, Plateia plateia, int torcida) {
		this.rinha = rinha;
		this.arena = arena;
		this.plateia = plateia;
		this.torcida = torcida;
	}

	/**
	 * Servidor → cliente: o que quem assiste vê.
	 *
	 * @param sentado  false = levantou: a barra some
	 * @param dono     de quem é a torcida
	 * @param porUmFio o galeto do amigo está quase caindo (a bandinha corre)
	 * @param gritou   já usou o grito
	 * @param fim      como a Rinha acabou (nome de {@link EventosRinha.Fim}), ou "" enquanto ela dura
	 */
	public record Vista(boolean sentado, String dono, int torcida, boolean porUmFio, boolean gritou, String fim) implements CustomPacketPayload {
		public static final Type<Vista> TIPO = new Type<>(GaletocraftMod.id("arquibancada_vista"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Vista::sentado,
				ByteBufCodecs.STRING_UTF8, Vista::dono, ByteBufCodecs.VAR_INT, Vista::torcida, ByteBufCodecs.BOOL, Vista::porUmFio,
				ByteBufCodecs.BOOL, Vista::gritou, ByteBufCodecs.STRING_UTF8, Vista::fim, Vista::new);

		@Override
		public Type<Vista> type() {
			return TIPO;
		}
	}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Vista.TIPO, Vista.CODEC);
		UseEntityCallback.EVENT.register((jogador, mundo, mao, alvo, onde) -> {
			if (!(jogador instanceof ServerPlayer p))
				return InteractionResult.PASS;
			final Arquibancada a = GerenciadorRinhas.arquibancadaDe(alvo);
			return a != null && a.sentar(p, alvo.position()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> levantar(conexao.getPlayer()));
	}

	/** Está sentado em alguma arquibancada? */
	static boolean sentado(ServerPlayer p) {
		return SENTADOS.containsKey(p.getUUID());
	}

	/** Põe este jogador de pé, onde ele estava antes de sentar. */
	static void levantar(ServerPlayer p) {
		final Arquibancada a = SENTADOS.get(p.getUUID());
		if (a != null)
			a.levantar(a.amigos.stream().filter(x -> x.jogador.getUUID().equals(p.getUUID())).findFirst().orElseThrow());
	}

	/** O feno, as galinhas e os galetos desta arquibancada: clicar em qualquer um deles é querer sentar. */
	boolean tem(Entity e) {
		return arena.feno(e) || plateia.tem(e);
	}

	/** Senta no fardo livre mais perto de onde clicou, do lado de quem luta. Devolve false se não dá. */
	boolean sentar(ServerPlayer p, Vec3 onde) {
		if (p.getUUID().equals(rinha.jogador.getUUID()) || p.isSpectator() || !p.isAlive() || p.isPassenger() || p.level() != rinha.mundo
				|| rinha.finalizando() || rinha.encerrada() || GerenciadorRinhas.emRinha(p) || sentado(p))
			return false;
		final Vec3 lugar = amigos.size() >= LUGARES ? null : plateia.ceder(onde, arena.fardosDoJogador());
		if (lugar == null) {
			p.displayClientMessage(Textos.t("arquibancada.cheia").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		final ServerLevel mundo = rinha.mundo;
		final Entity cadeira = EntityType.ITEM_DISPLAY.create(mundo, EntitySpawnReason.TRIGGERED);
		final Vec3 deOnde = p.position();
		if (cadeira != null) {
			cadeira.snapTo(lugar.x, lugar.y + ASSENTO, lugar.z, 0, 0);
			arena.marcar(cadeira);
			mundo.addFreshEntity(cadeira);
		}
		if (cadeira == null || !p.startRiding(cadeira, true, true)) {
			if (cadeira != null)
				cadeira.discard();
			plateia.devolver(lugar);
			return false;
		}
		p.lookAt(EntityAnchorArgument.Anchor.EYES, arena.centro().add(0, 0.7, 0));
		amigos.add(new Amigo(p, cadeira, lugar, deOnde));
		if (!rinha.passouDaMetade())
			cedo.add(p.getUUID());
		SENTADOS.put(p.getUUID(), this);
		mundo.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GRASS_PLACE, SoundSource.PLAYERS, 0.8f, 0.9f);
		mostrar(amigos.get(amigos.size() - 1), "");
		return true;
	}

	private void levantar(Amigo a) {
		if (!amigos.remove(a))
			return;
		final ServerPlayer p = a.jogador;
		SENTADOS.remove(p.getUUID());
		// quem saiu dali de outro jeito (pérola, comando, outra dimensão) já está onde queria
		final boolean aqui = p.isAlive() && p.level() == rinha.mundo && p.position().closerThan(a.lugar, 4);
		if (p.getVehicle() == a.cadeira)
			p.stopRiding();
		a.cadeira.discard();
		if (aqui) {
			final Vec3 v = livre(p, a.deOnde) ? a.deOnde : noChao(p, a.deOnde);
			p.teleportTo(v.x, v.y, v.z);
			p.fallDistance = 0;
		}
		plateia.devolver(a.lugar);
		if (!p.hasDisconnected())
			enviar(p, new Vista(false, "", 0, false, true, ""));
	}

	private static boolean livre(ServerPlayer p, Vec3 v) {
		return p.level().noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(v));
	}

	/** Alguém construiu onde ele estava: fica em cima. */
	private static Vec3 noChao(ServerPlayer p, Vec3 v) {
		return new Vec3(v.x, p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(v.x), Mth.floor(v.z)), v.z);
	}

	void tick() {
		tick++;
		// o feno só vira clicável quando chega alguém para clicar
		if (!clicavel && tick % 10 == 0 && rinha.mundo.players().stream()
				.anyMatch(p -> !p.getUUID().equals(rinha.jogador.getUUID()) && p.position().closerThan(arena.centro(), PERTO))) {
			clicavel = true;
			arena.abrirArquibancada();
		}
		for (Amigo a : List.copyOf(amigos)) {
			if (!a.jogador.isAlive() || a.jogador.hasDisconnected() || a.jogador.getVehicle() != a.cadeira)
				levantar(a);
			else if (a.jogador.getLastClientInput().jump())
				gritar(a);
		}
	}

	/** "Aê, galeto!": uma vez por Rinha, enquanto ela dura. */
	private void gritar(Amigo a) {
		if (rinha.finalizando() || rinha.encerrada() || !gritaram.add(a.jogador.getUUID()))
			return;
		final ServerPlayer p = a.jogador;
		arena.balao(p.position().add(0, p.getBbHeight() + 0.35, 0), "galetocraft.arquibancada.grito");
		rinha.mundo.playSound(null, p.blockPosition(), ModSons.VOZ, SoundSource.PLAYERS, 1.4f, 1.55f);
		if (vale())
			rinha.grito(p.getGameProfile().name());
		mostrar(a, "");
	}

	/** Contra outro jogador, amigo não ajuda: nem a torcida sobe nem a XP sai. */
	private boolean vale() {
		return rinha.desafio == null || !(rinha.desafio.npc instanceof Player);
	}

	/** O estado que acabou de aparecer na tela de quem luta. */
	void ver(JsonObject estado) {
		final JsonObject meu = estado.getAsJsonObject("meu");
		final int valor = estado.getAsJsonObject("torcida").get("valor").getAsInt();
		final double vigor = meu.get("hp").getAsDouble();
		final boolean fio = vigor > 0 && vigor <= meu.get("hpMax").getAsDouble() * Torcida.FRACAO_BRAVURA;
		if (valor == torcida && fio == porUmFio)
			return;
		torcida = valor;
		porUmFio = fio;
		amigos.forEach(a -> mostrar(a, ""));
	}

	/** A Rinha acabou: quem ajudou ganha a parte dele, e todos ainda ficam sentados vendo a cena do fim. */
	void terminou(EventosRinha.Fim fim, long xpDaVitoria) {
		for (Amigo a : List.copyOf(amigos)) {
			mostrar(a, fim.name());
			if (fim == EventosRinha.Fim.VITORIA && gritaram.contains(a.jogador.getUUID()) && cedo.contains(a.jogador.getUUID()) && vale() && a.jogador.isAlive())
				XpBando.amigo(a.jogador, rinha.jogador.getGameProfile().name(), PartilhaXp.parte(xpDaVitoria, PartilhaXp.get().amigo()));
		}
	}

	/** A arena vai se desmontar: todos de pé. */
	void remover() {
		List.copyOf(amigos).forEach(this::levantar);
	}

	private void mostrar(Amigo a, String fim) {
		enviar(a.jogador, new Vista(true, rinha.jogador.getGameProfile().name(), torcida, porUmFio, gritaram.contains(a.jogador.getUUID()), fim));
	}

	private static void enviar(ServerPlayer p, Vista v) {
		if (p.connection != null && ServerPlayNetworking.canSend(p, Vista.TIPO))
			ServerPlayNetworking.send(p, v);
	}
}
