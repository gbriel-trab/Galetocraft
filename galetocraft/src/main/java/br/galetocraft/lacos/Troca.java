package br.galetocraft.lacos;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.captura.SincroniaEquipe;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Itens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/**
 * Troca no fio do bigode (ideia 28). Dois jogadores frente a frente: um se agacha e clica no outro de mão vazia, o outro
 * responde do mesmo jeito. Cada um escolhe um galeto, os dois cartões ficam no ar entre eles, e a troca só vale quando os
 * dois se agacham juntos, olhando um para o outro.
 * <p>
 * Tudo se decide no servidor. A troca é uma conta só ({@link #trocar(EquipeTreinador, UUID, String, EquipeTreinador, UUID, String)}):
 * ou devolve as duas equipes novas ou nada. O que acontecer no meio (alguém sai, morre, se afasta, entra numa Rinha) só
 * desfaz a conversa, porque nenhum galeto muda de dono antes do aperto de mão.
 */
public final class Troca {
	/** Depois de a oferta mudar, o aperto de mão espera isto: ninguém troca o cartão no último instante. */
	private static final int LER = 30;
	/** Os dois se agacham com até isto de diferença (ticks). */
	private static final int JUNTOS = 20;
	/** O outro está no meio da vista de quem olha (cerca de 30 graus para cada lado). */
	private static final double OLHANDO = Math.cos(Math.toRadians(30));

	private Troca() {}

	// ---------------------------------------------------------------- pacotes

	/** Por que a conversa acabou (ou não): a tela e os cartões do cliente seguem isto. */
	public enum Fase { ESCOLHENDO, TROCOU, ACABOU }

	/**
	 * Servidor → cliente: como está a conversa.
	 *
	 * @param outro   id da entidade do outro jogador
	 * @param nome    nome dele
	 * @param minha   o que eu ofereço (na fase TROCOU, o que eu dei)
	 * @param dele    o que ele oferece (na fase TROCOU, o que eu recebi)
	 * @param abrir   abre a tela de escolha
	 */
	public record Estado(Fase fase, int outro, String nome, Optional<Guardado> minha, Optional<Guardado> dele, boolean abrir)
			implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("troca"));
		private static final StreamCodec<io.netty.buffer.ByteBuf, Optional<Guardado>> CARTAO = ByteBufCodecs
				.optional(ByteBufCodecs.fromCodec(Guardado.CODEC));
		public static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.composite(
				ByteBufCodecs.idMapper(i -> Fase.values()[Math.clamp(i, 0, 2)], Fase::ordinal), Estado::fase, ByteBufCodecs.VAR_INT, Estado::outro,
				ByteBufCodecs.STRING_UTF8, Estado::nome, CARTAO, Estado::minha, CARTAO, Estado::dele, ByteBufCodecs.BOOL, Estado::abrir, Estado::new);

		@Override
		public Type<Estado> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: ofereço este galeto (vazio = nenhum). */
	public record Oferecer(Optional<UUID> galeto) implements CustomPacketPayload {
		public static final Type<Oferecer> TIPO = new Type<>(GaletocraftMod.id("troca_oferecer"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Oferecer> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Oferecer::galeto, Oferecer::new);

		@Override
		public Type<Oferecer> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: desisto da troca. */
	public record Desistir() implements CustomPacketPayload {
		public static final Type<Desistir> TIPO = new Type<>(GaletocraftMod.id("troca_desistir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Desistir> CODEC = StreamCodec.unit(new Desistir());

		@Override
		public Type<Desistir> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		PayloadTypeRegistry.playC2S().register(Oferecer.TIPO, Oferecer.CODEC);
		PayloadTypeRegistry.playC2S().register(Desistir.TIPO, Desistir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Oferecer.TIPO, (o, ctx) -> oferecer(ctx.player(), o.galeto().orElse(null)));
		ServerPlayNetworking.registerGlobalReceiver(Desistir.TIPO, (d, ctx) -> desistir(ctx.player()));
		UseEntityCallback.EVENT.register((quem, mundo, mao, alvo, onde) -> {
			if (mao != InteractionHand.MAIN_HAND || !(alvo instanceof net.minecraft.world.entity.player.Player outro) || quem.isSpectator()
					|| !quem.getMainHandItem().isEmpty() || !quem.isShiftKeyDown() && !(quem instanceof ServerPlayer p && conversa(p) != null))
				return InteractionResult.PASS;
			if (quem instanceof ServerPlayer p && outro instanceof ServerPlayer o)
				clicar(p, o);
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(Troca::tick);
		ServerPlayerEvents.LEAVE.register(Troca::saiu);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CONVERSAS.clear();
			CONVITES.clear();
		});
	}

	// ---------------------------------------------------------------- a conta

	/** Por que um galeto não entra na troca. */
	public enum Trava { NENHUMA, INICIAL, FAVORITO, ULTIMO }

	/** A mesma conta na tela e no servidor. */
	public static Trava trava(EquipeTreinador eq, Guardado g) {
		if (g.memoria().inicial())
			return Trava.INICIAL;
		if (!g.podeSair())
			return Trava.FAVORITO;
		return eq.sem(g.id()) == null ? Trava.ULTIMO : Trava.NENHUMA;
	}

	/** As duas equipes depois da troca, e o que cada um recebeu. */
	public record Feita(EquipeTreinador um, EquipeTreinador outro, Guardado recebeUm, Guardado recebeOutro) {}

	/**
	 * A troca inteira, sem mexer em nada: as duas equipes novas, com cada galeto uma vez só, ou null se ela não vale (alguém
	 * não tem o galeto, ele não pode sair, ou os dois lados já o teriam).
	 */
	public static Feita trocar(EquipeTreinador um, UUID doUm, String nomeUm, EquipeTreinador outro, UUID doOutro, String nomeOutro) {
		final Guardado a = um.achar(doUm), b = outro.achar(doOutro);
		if (a == null || b == null || trava(um, a) != Trava.NENHUMA || trava(outro, b) != Trava.NENHUMA || um.achar(doOutro) != null
				|| outro.achar(doUm) != null)
			return null;
		final Guardado paraUm = entregue(b, nomeOutro), paraOutro = entregue(a, nomeUm);
		return new Feita(um.sem(doUm).comCapturado(paraUm), outro.sem(doOutro).comCapturado(paraOutro), paraUm, paraOutro);
	}

	private static Guardado entregue(Guardado g, String donoDeAntes) {
		return new Guardado(g.id(), g.especie(), g.individuo().copia(), g.memoria().trocadoPor(donoDeAntes)).comLinhagem(g.linhagem());
	}

	// ---------------------------------------------------------------- a conversa

	/** Um lado da conversa. */
	private static final class Lado {
		private final ServerPlayer quem;
		private UUID oferta;
		/** O galeto oferecido, como o outro o está vendo. */
		private byte[] mostrado;
		/** Tick em que se agachou pela última vez (−1 = está de pé). */
		private int agachou = -1;

		private Lado(ServerPlayer quem) {
			this.quem = quem;
		}
	}

	private static final class Conversa {
		private final Lado um, outro;
		/** Tick da última mudança de oferta. */
		private int mudou;

		private Conversa(ServerPlayer um, ServerPlayer outro, int agora) {
			this.um = new Lado(um);
			this.outro = new Lado(outro);
			this.mudou = agora;
		}

		private Lado lado(ServerPlayer p) {
			return this.um.quem == p ? this.um : this.outro;
		}

		private Lado doOutro(ServerPlayer p) {
			return this.um.quem == p ? this.outro : this.um;
		}
	}

	/** Quem se ofereceu a quem, e até que tick. */
	private record Convite(UUID para, int ate) {}

	/** Jogador → a conversa em que ele está (os dois lados apontam para a mesma). */
	private static final Map<UUID, Conversa> CONVERSAS = new HashMap<>();
	private static final Map<UUID, Convite> CONVITES = new HashMap<>();

	private static Conversa conversa(ServerPlayer p) {
		return CONVERSAS.get(p.getUUID());
	}

	/** Está no meio de uma troca (outras partes não devem mexer nos galetos dele). */
	public static boolean trocando(ServerPlayer p) {
		return conversa(p) != null;
	}

	/** De frente um para o outro, livres e a até {@code ate} blocos. */
	private static boolean juntos(ServerPlayer a, ServerPlayer b, double ate) {
		return a != b && livre(a) && livre(b) && a.level() == b.level() && a.position().closerThan(b.position(), ate);
	}

	private static boolean livre(ServerPlayer p) {
		return p.isAlive() && !p.isRemoved() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p);
	}

	/** Um jogador agachado e de mão vazia clicou no outro: convida, aceita ou volta a escolher. */
	public static void clicar(ServerPlayer p, ServerPlayer outro) {
		final int agora = p.level().getServer().getTickCount();
		final Conversa c = conversa(p);
		if (c != null) {
			if (c.doOutro(p).quem == outro)
				mandar(c, c.lado(p), true, Fase.ESCOLHENDO);
			return;
		}
		if (!juntos(p, outro, Numeros.TROCA_ALCANCE + 1) || conversa(outro) != null) {
			avisar(p, Textos.t("troca.agora_nao", outro.getName()));
			return;
		}
		if (EquipeTreinador.de(p).total() == 0 || EquipeTreinador.de(outro).total() == 0)
			return;
		final Convite dele = CONVITES.get(outro.getUUID());
		if (dele != null && dele.para().equals(p.getUUID()) && agora <= dele.ate()) {
			CONVITES.remove(outro.getUUID());
			CONVITES.remove(p.getUUID());
			final Conversa nova = new Conversa(p, outro, agora);
			CONVERSAS.put(p.getUUID(), nova);
			CONVERSAS.put(outro.getUUID(), nova);
			mandar(nova, nova.um, true, Fase.ESCOLHENDO);
			mandar(nova, nova.outro, true, Fase.ESCOLHENDO);
			return;
		}
		final Convite meu = CONVITES.put(p.getUUID(), new Convite(outro.getUUID(), agora + Numeros.ACEITAR));
		if (meu != null && meu.para().equals(outro.getUUID()) && agora <= meu.ate())
			return; // já avisou
		avisar(p, Textos.t("troca.ofereceu", outro.getName()));
		avisar(outro, Textos.t("troca.convite", p.getName()));
		outro.level().playSound(null, outro.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
	}

	/** O jogador põe um galeto na troca, muda ou tira. O acordo de antes não vale mais. */
	public static void oferecer(ServerPlayer p, UUID galeto) {
		final Conversa c = conversa(p);
		if (c == null)
			return;
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = galeto == null ? null : eq.achar(galeto);
		final UUID nova = g != null && trava(eq, g) == Trava.NENHUMA ? galeto : null;
		final Lado meu = c.lado(p);
		if (java.util.Objects.equals(nova, meu.oferta))
			return;
		final boolean mudou = meu.oferta != null;
		meu.oferta = nova;
		novaOferta(c);
		if (g != null && nova != null)
			Vozes.tocar(Vozes.Som.CHAMADO, p.level(), p, g.especie(), 0.5f);
		if (mudou && c.doOutro(p).oferta != null)
			avisar(c.doOutro(p).quem, Textos.t("troca.mudou", p.getName()));
	}

	private static void novaOferta(Conversa c) {
		c.mudou = c.um.quem.level().getServer().getTickCount();
		c.um.agachou = c.outro.agachou = -1;
		for (Lado l : List.of(c.um, c.outro))
			l.mostrado = oferta(l).map(SincroniaEquipe::forma).orElse(null);
		mandar(c, c.um, false, Fase.ESCOLHENDO);
		mandar(c, c.outro, false, Fase.ESCOLHENDO);
	}

	public static void desistir(ServerPlayer p) {
		final Conversa c = conversa(p);
		if (c != null)
			acabar(c, Textos.t("troca.desistiu", p.getName()));
	}

	private static void saiu(ServerPlayer p) {
		CONVITES.remove(p.getUUID());
		desistir(p);
	}

	private static void acabar(Conversa c, Component porque) {
		CONVERSAS.remove(c.um.quem.getUUID());
		CONVERSAS.remove(c.outro.quem.getUUID());
		for (Lado l : List.of(c.um, c.outro)) {
			mandar(c, l, false, Fase.ACABOU);
			avisar(l.quem, porque);
		}
	}

	private static void avisar(ServerPlayer p, Component texto) {
		p.displayClientMessage(Component.empty().append(texto).withStyle(ChatFormatting.GOLD), true);
	}

	private static Optional<Guardado> oferta(Lado l) {
		return l.oferta == null ? Optional.empty() : Optional.ofNullable(EquipeTreinador.de(l.quem).achar(l.oferta));
	}

	private static void mandar(Conversa c, Lado para, boolean abrir, Fase fase) {
		final Lado outro = c.doOutro(para.quem);
		enviar(para.quem, new Estado(fase, outro.quem.getId(), outro.quem.getGameProfile().name(), oferta(para), oferta(outro), abrir));
	}

	private static void enviar(ServerPlayer p, Estado e) {
		if (p.connection != null && !p.hasDisconnected() && ServerPlayNetworking.canSend(p, Estado.TIPO))
			ServerPlayNetworking.send(p, e);
	}

	// ---------------------------------------------------------------- o aperto de mão

	private static void tick(MinecraftServer s) {
		if (CONVERSAS.isEmpty() && CONVITES.isEmpty())
			return;
		final int agora = s.getTickCount();
		CONVITES.values().removeIf(c -> agora > c.ate());
		for (Conversa c : List.copyOf(new java.util.HashSet<>(CONVERSAS.values())))
			olhar(c, agora);
	}

	private static void olhar(Conversa c, int agora) {
		final ServerPlayer a = c.um.quem, b = c.outro.quem;
		if (!juntos(a, b, Numeros.TROCA_CANCELA) || agora - c.mudou > Numeros.PARADA) {
			acabar(c, Textos.t("troca.desfeita"));
			return;
		}
		// o galeto oferecido saiu da equipe, virou favorito ou ficou sozinho no Bando: a oferta cai. Se o dono mexeu nele (golpes,
		// uma espiga com o compadre), o outro vê como ele ficou e ganha tempo novo para ler
		boolean caiu = false;
		for (Lado l : List.of(c.um, c.outro)) {
			final EquipeTreinador eq = EquipeTreinador.de(l.quem);
			final Guardado g = l.oferta == null ? null : eq.achar(l.oferta);
			if (l.oferta != null && (g == null || trava(eq, g) != Trava.NENHUMA)) {
				l.oferta = null;
				caiu = true;
			} else if (g != null && !Arrays.equals(l.mostrado, SincroniaEquipe.forma(g)))
				caiu = true;
			if (!l.quem.isShiftKeyDown())
				l.agachou = -1;
			else if (l.agachou < 0)
				l.agachou = agora;
		}
		if (caiu) {
			novaOferta(c);
			return;
		}
		if (c.um.oferta == null || c.outro.oferta == null || c.um.agachou < c.mudou + LER || c.outro.agachou < c.mudou + LER
				|| Math.abs(c.um.agachou - c.outro.agachou) > JUNTOS || !juntos(a, b, Numeros.TROCA_ALCANCE + 0.5) || !olha(a, b) || !olha(b, a))
			return;
		apertarAsMaos(c);
	}

	private static boolean olha(ServerPlayer quem, ServerPlayer para) {
		final Vec3 rumo = para.getEyePosition().subtract(quem.getEyePosition()).multiply(1, 0, 1);
		return rumo.lengthSqr() < 0.01 || rumo.normalize().dot(quem.getLookAngle().multiply(1, 0, 1).normalize()) >= OLHANDO;
	}

	/** Os dois galetos mudam de dono de uma vez. Antes daqui nada mudou; depois daqui os dois jogadores já estão gravados. */
	private static void apertarAsMaos(Conversa c) {
		final ServerPlayer a = c.um.quem, b = c.outro.quem;
		final Feita f = trocar(EquipeTreinador.de(a), c.um.oferta, a.getGameProfile().name(), EquipeTreinador.de(b), c.outro.oferta,
				b.getGameProfile().name());
		if (f == null) {
			acabar(c, Textos.t("troca.desfeita"));
			return;
		}
		CONVERSAS.remove(a.getUUID());
		CONVERSAS.remove(b.getUUID());
		// o que cada um levava é do dono, e não vai junto
		final ItemDeRinha deA = EquipeTreinador.de(a).achar(c.um.oferta).leva(), deB = EquipeTreinador.de(b).achar(c.outro.oferta).leva();
		EquipeTreinador.gravar(a, f.um());
		EquipeTreinador.gravar(b, f.outro());
		Itens.devolver(a, deA);
		Itens.devolver(b, deB);
		ColoEMontaria.deixou(a, c.um.oferta);
		ColoEMontaria.deixou(b, c.outro.oferta);
		gravarOsDois(a.level().getServer());
		recebeu(a, b, f.recebeOutro(), f.recebeUm());
		recebeu(b, a, f.recebeUm(), f.recebeOutro());
		a.swing(InteractionHand.MAIN_HAND, true);
		b.swing(InteractionHand.MAIN_HAND, true);
		final Vec3 meio = a.position().add(b.position()).scale(0.5);
		a.level().playSound(null, meio.x, meio.y + 1, meio.z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.3f);
		GaletocraftMod.LOGGER.info("Troca: {} deu {} a {} por {}", a.getGameProfile().name(), f.recebeOutro().especie(), b.getGameProfile().name(),
				f.recebeUm().especie());
	}

	/**
	 * Cada jogador mora num arquivo: gravados juntos, uma queda do servidor não deixa o galeto nos dois nem em nenhum. No mundo
	 * aberto para amigos, o dono dele não volta do arquivo de jogador e sim do {@code level.dat}, que só sai com o mundo
	 * inteiro (é o mesmo salvamento que o jogo faz sozinho de tempos em tempos).
	 */
	private static void gravarOsDois(MinecraftServer s) {
		if (s.isDedicatedServer())
			s.getPlayerList().saveAll();
		else
			s.saveEverything(true, false, false);
	}

	private static void recebeu(ServerPlayer p, ServerPlayer de, Guardado deu, Guardado novo) {
		final Especie esp = DadosGaletocraft.get().especie(novo.especie());
		if (esp != null)
			Descobertas.capturar(p, esp, novo.individuo());
		enviar(p, new Estado(Fase.TROCOU, de.getId(), de.getGameProfile().name(), Optional.of(deu), Optional.of(novo), false));
		avisar(p, Textos.t("troca.recebeu", Apelidos.nome(novo), de.getName()));
	}
}
