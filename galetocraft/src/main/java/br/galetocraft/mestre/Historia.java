package br.galetocraft.mestre;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.netty.buffer.ByteBuf;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * "A manhã em que o galo não cantou", uma história em dez folhas. Cada Mestre sabe um pedaço, e o conta a quem o venceu, ali mesmo onde
 * os dois estão, uma vez só. O fim se ouve na Noite dos Mestres, e o céu responde ({@link Resposta}). As folhas ficam no Galetário para reler;
 * nada depende delas. As gravuras saem de {@code ferramentas/gerar_historia.py}, e os versos moram em {@code ferramentas/idiomas/historia.json}.
 */
public final class Historia {
	/** A folha que só se ouve com todos juntos. */
	public static final String FIM = "final";
	/** As dez, na ordem do livro: a de cada Mestre, como no estandarte, e o fim. */
	public static final List<String> FOLHAS = Stream.concat(Plumas.MESTRES.stream(), Stream.of(FIM)).toList();

	/** As folhas que já contaram a esta pessoa. */
	private static final AttachmentType<List<String>> CONTADAS = AttachmentRegistry.create(GaletocraftMod.id("historia"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.STRING.listOf()), AttachmentSyncPredicate.targetOnly()));

	/** Em ticks depois que a arena sai da frente: quando o Mestre convida, e quando ele começa a contar. */
	private static final int CONVIDA = 50, CONTA = 115;
	/** Em ticks: até quando ele espera a pessoa resolver o nome de guerra que a Torcida gritou. */
	private static final int ESPERA_O_NOME = 1200;
	/** A quantos blocos do Mestre se ouve a história. Quem foi embora a lê no Galetário. */
	private static final int PERTO = 14;

	/** As folhas cujos versos o dono já leu (vazio = a história não está no jogo). */
	private static final Set<String> VALEM = ler();
	private static @Nullable Boolean teste;

	private Historia() {}

	private static Set<String> ler() {
		try (var r = new InputStreamReader(Objects.requireNonNull(Historia.class.getResourceAsStream("/galetocraft_dados/historia.json")), StandardCharsets.UTF_8)) {
			final JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			if (!o.get("vale").getAsBoolean())
				return Set.of();
			final Set<String> faltam = o.getAsJsonArray("por_aprovar").asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet());
			return FOLHAS.stream().filter(f -> !faltam.contains(f)).collect(Collectors.toUnmodifiableSet());
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** Servidor → cliente: abre esta folha assim que a pessoa sossegar. */
	public record Contar(String folha) implements CustomPacketPayload {
		public static final Type<Contar> TIPO = new Type<>(GaletocraftMod.id("historia_contar"));
		static final StreamCodec<ByteBuf, Contar> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Contar::folha, Contar::new);

		@Override
		public Type<Contar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: ela ouviu e fechou a folha. */
	public record Ouviu(String folha) implements CustomPacketPayload {
		public static final Type<Ouviu> TIPO = new Type<>(GaletocraftMod.id("historia_ouviu"));
		static final StreamCodec<ByteBuf, Ouviu> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Ouviu::folha, Ouviu::new);

		@Override
		public Type<Ouviu> type() {
			return TIPO;
		}
	}

	/** Um Mestre que está para contar a folha dele. */
	private static final class Vez {
		final MestreEntity mestre;
		int t, espera;

		Vez(MestreEntity mestre) {
			this.mestre = mestre;
		}
	}

	private static final Map<UUID, Vez> VEZES = new HashMap<>();

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("A história dos Mestres: {}, valem: {}", CONTADAS, VALEM);
		PayloadTypeRegistry.playS2C().register(Contar.TIPO, Contar.CODEC);
		PayloadTypeRegistry.playC2S().register(Ouviu.TIPO, Ouviu.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Ouviu.TIPO, (o, ctx) -> ouviu(ctx.player(), o.folha()));
		EventosRinha.VENCEU_MESTRE.register((p, slug, primeira) -> venceu(p, slug));
		ServerTickEvents.END_SERVER_TICK.register(s -> VEZES.entrySet().removeIf(v -> !contar(s.getPlayerList().getPlayer(v.getKey()), v.getValue())));
		ServerPlayerEvents.LEAVE.register(p -> VEZES.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> VEZES.clear());
	}

	/** A história está no jogo? */
	public static boolean vale() {
		return teste == null ? !VALEM.isEmpty() : teste;
	}

	/** Os versos desta folha já foram lidos e aprovados? */
	public static boolean vale(String folha) {
		return teste == null ? VALEM.contains(folha) : teste;
	}

	private static List<String> contadas(Player p) {
		return p.getAttachedOrElse(CONTADAS, List.of());
	}

	/** Esta folha está no Galetário desta pessoa? A de um Mestre, desde que ela o venceu; a do fim, só depois de ouvida. Vale nos dois lados. */
	public static boolean sabe(Player p, String folha) {
		return vale(folha) && (FIM.equals(folha) ? contadas(p).contains(FIM) : Plumas.venceu(p, folha));
	}

	/** Ainda falta contar esta folha a ela? */
	static boolean falta(ServerPlayer p, String folha) {
		return vale(folha) && !contadas(p).contains(folha);
	}

	private static void venceu(ServerPlayer p, String slug) {
		// com os Mestres em volta do fogo ninguém para a noite no meio: essa folha está no livro, ou fica para a cadeira na calçada
		if (!FOLHAS.contains(slug) || !falta(p, slug) || NoiteDosMestres.emCurso(p) != null)
			return;
		p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(PERTO), m -> m.slug().equals(slug) && !m.indoEmbora()).stream()
				.min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(m -> VEZES.put(p.getUUID(), new Vez(m)));
	}

	/** Mais um tick de espera. Devolve false quando a folha já foi, ou quando não há mais quem a ouça. */
	private static boolean contar(@Nullable ServerPlayer p, Vez v) {
		if (p == null || !p.isAlive() || v.mestre.isRemoved() || v.mestre.level() != p.level() || v.mestre.distanceToSqr(p) > PERTO * PERTO)
			return false;
		if (GerenciadorRinhas.emCena(p)) // a arena ainda está de pé
			return true;
		if (GerenciadorRinhas.emRinha(p))
			return false;
		if (v.t == 0 && NomeDeGuerra.decidindo(p) && ++v.espera < ESPERA_O_NOME)
			return true;
		if (++v.t == CONVIDA)
			v.mestre.dizer(Prosa.CONTA);
		if (v.t < CONTA)
			return true;
		mandar(p, v.mestre.slug());
		return false;
	}

	static void mandar(ServerPlayer p, String folha) {
		ServerPlayNetworking.send(p, new Contar(folha));
	}

	private static void ouviu(ServerPlayer p, String folha) {
		final NoiteEmCurso noite = NoiteDosMestres.emCurso(p);
		if (!falta(p, folha) || (FIM.equals(folha) ? noite == null || !noite.contando() : !Plumas.venceu(p, folha)))
			return;
		final List<String> l = new ArrayList<>(contadas(p));
		l.add(folha);
		p.setAttached(CONTADAS, List.copyOf(l));
		if (noite != null && FIM.equals(folha))
			noite.ouviu();
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: a história entra no jogo, sai dele, ou (null) volta a ser o que está nos dados. */
	public static void testeVale(@Nullable Boolean vale) {
		teste = vale;
	}

	/** Só para o teste automático: as folhas que já contaram a esta pessoa. */
	public static List<String> testeContadas(ServerPlayer p) {
		return contadas(p);
	}

	/** Só para o teste automático: estas já foram contadas. */
	public static void testePor(ServerPlayer p, List<String> folhas) {
		p.setAttached(CONTADAS, List.copyOf(folhas));
	}
}
