package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Nome de guerra (ideia 8). Depois de uma vitória, a Torcida grita um nome para o galeto que fez uma {@link Facanha}: o
 * jogador aceita, escreve outro ou recusa, uma vez só por galeto. A resposta fica na {@link Memoria} dele.
 * <p>
 * O nome gritado fica guardado com o jogador até ele responder: fechar a tela, sair do jogo ou cair o servidor não perde
 * a oferta, que volta depois da próxima Rinha ou quando ele entra de novo.
 */
public final class NomeDeGuerra {
	/** Quanto o jogo espera depois da Rinha (o caído ainda está saindo de cena) e depois de o jogador entrar no mundo, em ticks. */
	private static final int DEPOIS_DA_RINHA = 140, DEPOIS_DE_ENTRAR = 100, PROXIMA = 30;

	/** Um nome que a Torcida gritou e o jogador ainda não respondeu. */
	public record Oferta(UUID galeto, String facanha) {
		static final Codec<Oferta> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.STRING_CODEC.fieldOf("galeto").forGetter(Oferta::galeto),
				Codec.STRING.fieldOf("facanha").forGetter(Oferta::facanha)).apply(i, Oferta::new));
	}

	/** As respostas que faltam, na ordem em que foram gritadas (no máximo uma por galeto). */
	private static final AttachmentType<List<Oferta>> OFERTAS = AttachmentRegistry.create(GaletocraftMod.id("nomes_gritados"),
			b -> b.persistent(Oferta.CODEC.listOf()).copyOnDeath());

	/** Servidor → cliente: a Torcida gritou um nome para este galeto. {@code podeEscrever}: o mundo aceita nome escrito à mão. */
	public record Gritou(UUID galeto, String facanha, boolean podeEscrever) implements CustomPacketPayload {
		public static final Type<Gritou> TIPO = new Type<>(GaletocraftMod.id("nome_gritado"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gritou> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Gritou::galeto, ByteBufCodecs.stringUtf8(64), Gritou::facanha, ByteBufCodecs.BOOL, Gritou::podeEscrever,
				Gritou::new);

		@Override
		public Type<Gritou> type() {
			return TIPO;
		}
	}

	/** O que o jogador respondeu. {@code ADIAR}: fechou a tábua sem responder, e o nome volta depois. {@code DA_ESPECIE}: ficou com o apelido que tem a cara dele. */
	public enum Escolha { ACEITAR, ESCREVER, RECUSAR, ADIAR, DA_ESPECIE }

	/** Cliente → servidor: a resposta (o texto só conta em {@link Escolha#ESCREVER} e em {@link Escolha#DA_ESPECIE}). */
	public record Resposta(UUID galeto, int escolha, String texto) implements CustomPacketPayload {
		public static final Type<Resposta> TIPO = new Type<>(GaletocraftMod.id("nome_resposta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Resposta> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Resposta::galeto, ByteBufCodecs.VAR_INT, Resposta::escolha,
				ByteBufCodecs.stringUtf8(Apelidos.TAMANHO * 4), Resposta::texto, Resposta::new);

		public Resposta(UUID galeto, Escolha escolha, String texto) {
			this(galeto, escolha.ordinal(), texto);
		}

		@Override
		public Type<Resposta> type() {
			return TIPO;
		}
	}

	/** Jogador → em que tick do servidor a oferta dele vai para a tela. */
	private static final Map<UUID, Integer> AGENDA = new HashMap<>();
	/** Quem já recebeu a oferta e ainda não mexeu nela. */
	private static final Set<UUID> NA_TELA = new HashSet<>();

	private NomeDeGuerra() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Gritou.TIPO, Gritou.CODEC);
		PayloadTypeRegistry.playC2S().register(Resposta.TIPO, Resposta.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Resposta.TIPO, (p, ctx) -> responder(ctx.player(), p));
		EventosRinha.TERMINOU.register(r -> agendar(r.jogador(), DEPOIS_DA_RINHA));
		ServerPlayConnectionEvents.JOIN.register((h, envio, servidor) -> agendar(h.getPlayer(), DEPOIS_DE_ENTRAR));
		ServerPlayerEvents.LEAVE.register(p -> {
			AGENDA.remove(p.getUUID());
			NA_TELA.remove(p.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(NomeDeGuerra::entregar);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			AGENDA.clear();
			NA_TELA.clear();
		});
	}

	/** Os nomes que a Torcida gritou e este jogador ainda não respondeu. */
	public static List<Oferta> ofertas(Player jogador) {
		return jogador.getAttachedOrElse(OFERTAS, List.of());
	}

	/** A tábua do nome está para subir na tela desta pessoa, ou está nela: quem tem alguma coisa a dizer espera a vez. */
	public static boolean decidindo(ServerPlayer jogador) {
		return AGENDA.containsKey(jogador.getUUID()) || NA_TELA.contains(jogador.getUUID());
	}

	/**
	 * A Rinha acabou em vitória: das façanhas de quem lutou, a Torcida grita o nome da mais rara, entre os galetos que ainda
	 * não receberam nome nem oferta. Os outros continuam podendo ganhar o deles numa Rinha futura.
	 */
	public static void vitoria(ServerPlayer jogador, Map<UUID, Facanha> facanhas) {
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		Oferta melhor = null;
		for (Map.Entry<UUID, Facanha> f : facanhas.entrySet())
			if (semNome(jogador, equipe.achar(f.getKey())) && (melhor == null || f.getValue().compareTo(Facanha.de(melhor.facanha())) < 0))
				melhor = new Oferta(f.getKey(), f.getValue().id());
		if (melhor == null)
			return;
		final List<Oferta> l = new ArrayList<>(ofertas(jogador));
		l.add(melhor);
		jogador.setAttached(OFERTAS, List.copyOf(l));
		GaletocraftMod.LOGGER.debug("Nome de guerra: {} fez {}", melhor.galeto(), melhor.facanha());
	}

	private static boolean semNome(ServerPlayer jogador, EquipeTreinador.Guardado g) {
		return g != null && !g.memoria().nomeOferecido() && g.memoria().guerra().isEmpty()
				&& ofertas(jogador).stream().noneMatch(o -> o.galeto().equals(g.id()));
	}

	private static void agendar(ServerPlayer jogador, int ticks) {
		if (!ofertas(jogador).isEmpty())
			AGENDA.put(jogador.getUUID(), jogador.level().getServer().getTickCount() + ticks);
	}

	private static void entregar(MinecraftServer servidor) {
		if (AGENDA.isEmpty())
			return;
		for (UUID id : List.copyOf(AGENDA.keySet())) {
			final ServerPlayer jogador = servidor.getPlayerList().getPlayer(id);
			if (jogador == null) {
				AGENDA.remove(id);
				continue;
			}
			if (servidor.getTickCount() < AGENDA.get(id))
				continue;
			if (GerenciadorRinhas.emRinha(jogador) || !jogador.isAlive()) { // já está noutra Rinha: a oferta espera
				agendar(jogador, DEPOIS_DA_RINHA);
				continue;
			}
			if (GerenciadorRinhas.emCena(jogador)) // o vencido pode estar tonto, à espera da última Pena: a tábua não sobe na frente dele
				continue;
			AGENDA.remove(id);
			mostrar(jogador);
		}
	}

	/** Manda para a tela o primeiro nome que ainda vale (o galeto pode ter ido embora ou mudado de dono nesse meio-tempo). */
	private static void mostrar(ServerPlayer jogador) {
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final List<Oferta> valem = ofertas(jogador).stream().filter(o -> {
			final EquipeTreinador.Guardado g = equipe.achar(o.galeto());
			return g != null && !g.memoria().nomeOferecido() && Facanha.de(o.facanha()) != null;
		}).toList();
		jogador.setAttached(OFERTAS, valem.isEmpty() ? null : valem);
		if (!valem.isEmpty() && ServerPlayNetworking.canSend(jogador, Gritou.TIPO)) {
			NA_TELA.add(jogador.getUUID());
			ServerPlayNetworking.send(jogador, new Gritou(valem.get(0).galeto(), valem.get(0).facanha(), podeEscrever(jogador)));
		}
	}

	private static boolean podeEscrever(ServerPlayer jogador) {
		return !jogador.level().getGameRules().get(ModRegras.SO_NOMES_PRONTOS);
	}

	/** A resposta do jogador. O cliente pode mentir: só vale para um nome que foi mesmo gritado, num galeto que é dele. */
	private static void responder(ServerPlayer jogador, Resposta r) {
		NA_TELA.remove(jogador.getUUID());
		final Oferta oferta = ofertas(jogador).stream().filter(o -> o.galeto().equals(r.galeto())).findFirst().orElse(null);
		if (oferta == null || r.escolha() < 0 || r.escolha() >= Escolha.values().length || r.escolha() == Escolha.ADIAR.ordinal())
			return;
		final EquipeTreinador.Guardado g = EquipeTreinador.de(jogador).achar(oferta.galeto());
		final Facanha facanha = Facanha.de(oferta.facanha());
		if (g != null && !g.memoria().nomeOferecido() && facanha != null)
			switch (Escolha.values()[r.escolha()]) {
				case ACEITAR -> batizar(jogador, g, facanha.apelido());
				case ESCREVER -> {
					final String nome = Apelidos.escrito(r.texto());
					if (!podeEscrever(jogador))
						jogador.displayClientMessage(Textos.t("nome.so_prontos").withStyle(ChatFormatting.GRAY), true);
					if (nome.isEmpty() || !podeEscrever(jogador)) {
						agendar(jogador, 1); // a oferta continua de pé
						return;
					}
					batizar(jogador, g, nome);
				}
				case DA_ESPECIE -> {
					if (!Apelidos.ehDaEspecie(g.especie(), r.texto())) {
						agendar(jogador, 1);
						return;
					}
					batizar(jogador, g, r.texto());
				}
				case RECUSAR -> lembrar(jogador, g.id(), g.memoria().semApelido());
				case ADIAR -> {
				}
			}
		final List<Oferta> resto = ofertas(jogador).stream().filter(o -> !o.galeto().equals(oferta.galeto())).toList();
		jogador.setAttached(OFERTAS, resto.isEmpty() ? null : resto);
		agendar(jogador, PROXIMA);
	}

	private static void batizar(ServerPlayer jogador, EquipeTreinador.Guardado g, String apelido) {
		lembrar(jogador, g.id(), g.memoria().comApelido(apelido));
		Caderneta.marcar(jogador, Caderneta.Meta.APELIDO);
		Recados.avisar(jogador, Recados.Assunto.NOME, Textos.t("nome.pegou", Apelidos.nome(EquipeTreinador.de(jogador).achar(g.id()))), ChatFormatting.GOLD, false, null);
	}

	private static void lembrar(ServerPlayer jogador, UUID galeto, Memoria nova) {
		EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).mudar(galeto, x -> x.comMemoria(nova)));
	}
}
