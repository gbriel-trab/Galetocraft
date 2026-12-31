package br.galetocraft.casa;

import br.galetocraft.captura.Escolhido;
import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Alforje;
import br.galetocraft.trabalho.companheiro.AoLado;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.trabalho.companheiro.Dupla;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Um galeto do Bando pelo mundo com o jogador (cartão 9): os pequenos vão debaixo do braço ({@link Colo}) e podem descer e
 * passear por perto; os grandes viram montaria ({@link Montaria}); e qualquer um anda ao lado, para ajudar ({@link Companheiro}).
 * Um de cada vez. É sempre uma cópia: o de verdade continua no Bando, na frente da fila se vai no braço ou de montaria. Tudo aqui
 * é do servidor.
 */
public final class ColoEMontaria {
	/** Longe assim do dono, ele volta para o Bando. */
	private static final double LONGE = 24;
	/** Quanto o que desceu passeia em volta de onde desceu, em blocos. */
	private static final int PASSEIO = 8;
	/** Quanto a montaria fica por perto depois que o jogador desce, e quanto ele demora para subir nela (ticks). */
	private static final int FICA = 240, SOBE = 8;
	/** De que distância dá para subir de novo. */
	private static final double ALCANCE = 6;
	/** De quanto em quanto tempo ele canta no braço, no mínimo, e o quanto isso varia (ticks). */
	private static final int CANTO_MIN = 500, CANTO_MAIS = 900;
	/** O pulo do braço para a arena: ticks e altura. */
	private static final int TICKS_PULO = 11;
	private static final double ALTURA_PULO = 1.1;

	private enum Lugar { BRACO, CHAO, MONTARIA, AO_LADO }

	/** O galeto que está fora com um jogador. */
	private static final class Fora {
		final UUID galeto;
		final String especie;
		Lugar lugar;
		/** A cópia no mundo (null no braço, enquanto espera uma Rinha acabar ou, ao lado, enquanto não há chão para ela). */
		GaloEntity corpo;
		/** Os passos de quem anda ao lado. */
		final AoLado passos = new AoLado();
		/** Tick do servidor em que o jogador sobe na montaria (0 = já subiu ou desistiu) e em que ela ficou sozinha. */
		int sobeEm, sozinhaDesde;
		int cantaEm;
		/** O rastro de penas douradas de quem vai no braço, se ele tem a marca. */
		final PenaDourada.Rastro rastro = new PenaDourada.Rastro();
		/** Sumiu porque o dono está numa Rinha: volta quando ela acabar. */
		boolean esperando;

		Fora(EquipeTreinador.Guardado g, Lugar lugar) {
			this(g.id(), g.especie(), lugar);
		}

		Fora(UUID galeto, String especie, Lugar lugar) {
			this.galeto = galeto;
			this.especie = especie;
			this.lugar = lugar;
		}
	}

	private record Pulo(GaloEntity quem, Vec3 de, Vec3 para, int desde) {}

	private static final Map<UUID, Fora> FORA = new HashMap<>();
	private static final List<Pulo> PULOS = new ArrayList<>();

	private ColoEMontaria() {}

	/** Cliente → servidor: pega, monta ou guarda este galeto do Bando (sem nenhum: a tecla, que vale para o escolhido ou, com a pessoa montada, para quem a leva). */
	public record Pedido(Optional<UUID> galeto) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("levar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Pedido::galeto, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	/** Servidor → quem vê: o galeto no braço deste jogador está cantando. */
	public record Cantou(int jogador) implements CustomPacketPayload {
		public static final Type<Cantou> TIPO = new Type<>(GaletocraftMod.id("cantou_no_braco"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Cantou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cantou::jogador, Cantou::new);

		@Override
		public Type<Cantou> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Colo e montaria: {}", Colo.TIPO);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		PayloadTypeRegistry.playS2C().register(Cantou.TIPO, Cantou.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> pedir(ctx.player(), p.galeto().orElse(null)));
		// quem saiu do mundo com um galeto no braço ou ao lado volta com ele
		ServerPlayConnectionEvents.JOIN.register((h, envio, s) -> {
			final Colo c = Colo.de(h.getPlayer());
			final Dupla d = h.getPlayer().getAttached(Dupla.TIPO);
			if (c != null)
				FORA.put(h.getPlayer().getUUID(), new Fora(c.galeto(), c.especie(), Lugar.BRACO));
			else if (d != null)
				FORA.put(h.getPlayer().getUUID(), new Fora(d.galeto(), d.especie(), Lugar.AO_LADO));
		});
		ServerPlayerEvents.LEAVE.register(ColoEMontaria::sair);
		// o servidor dedicado que para salva todo mundo e quase nunca avisa a saída de cada um
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> PenaQueVolta.quemEsta(s).forEach(ColoEMontaria::sair));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (!FORA.isEmpty())
				new ArrayList<>(FORA.entrySet()).forEach(e -> {
					if (!viver(s, e.getKey(), e.getValue()))
						FORA.remove(e.getKey(), e.getValue());
				});
			PULOS.removeIf(p -> !pular(p, s.getTickCount()));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			FORA.clear();
			PULOS.clear();
		});
	}

	/** Saiu do mundo. No meio da Rinha, com o do braço escondido, a anotação volta antes de o jogador ser salvo. */
	private static void sair(ServerPlayer p) {
		final Fora f = FORA.remove(p.getUUID());
		if (f == null)
			return;
		apagar(f);
		if (f.lugar == Lugar.BRACO && f.esperando && p.isAlive())
			p.setAttached(Colo.TIPO, new Colo(f.galeto, f.especie));
	}

	// ---- o que o jogador pede ----

	/** A identidade do galeto que está fora com este jogador: no braço, passeando por perto ou de montaria (null = nenhum). */
	public static UUID quemEstaFora(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f == null ? null : f.galeto;
	}

	/** O galeto do Bando que está fora com este jogador (null = nenhum). */
	public static EquipeTreinador.Guardado guardadoFora(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f == null ? null : doBando(EquipeTreinador.de(jogador), f.galeto);
	}

	/** A cópia que está no mundo com este jogador (null = nenhuma, ou ele vai no braço). */
	public static GaloEntity corpo(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f == null || f.corpo == null || f.corpo.isRemoved() ? null : f.corpo;
	}

	/** Os passos do galeto que anda ao lado deste jogador (null = não há um ao lado). */
	public static AoLado aoLado(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f == null || f.lugar != Lugar.AO_LADO ? null : f.passos;
	}

	public static boolean noBraco(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f != null && f.lugar == Lugar.BRACO && !f.esperando;
	}

	/** Está agora nas costas do galeto dele? */
	public static boolean montado(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f != null && f.corpo != null && jogador.getVehicle() == f.corpo;
	}

	/** Está agora com um galeto debaixo do braço ou montado nele (passeando por perto não conta). */
	public static boolean levando(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f != null && (f.lugar == Lugar.BRACO || f.corpo != null && jogador.getVehicle() == f.corpo);
	}

	/** Traz para o Bando, na hora, o galeto que estiver fora com este jogador. */
	public static void recolher(ServerPlayer jogador) {
		final Fora f = FORA.remove(jogador.getUUID());
		if (f != null)
			guardar(jogador, f);
	}

	/** Este galeto mudou de dono ou voltou para o mato: se era ele que estava fora com o jogador, sai do braço ou da montaria já. */
	public static void deixou(ServerPlayer jogador, UUID galeto) {
		if (galeto.equals(quemEstaFora(jogador)))
			recolher(jogador);
	}

	/**
	 * O botão ou a tecla. O que já está fora vai do braço para o Bando, do chão para o braço, ou desce o jogador da montaria;
	 * qualquer outro do Bando vai para o braço ou vira montaria. Enquanto o Bando ainda está na arena (Rinha ou cena do fim), ninguém vem.
	 */
	public static void pedir(ServerPlayer jogador, UUID qual) {
		if (!jogador.isAlive() || jogador.isSpectator() || jogador.isSleeping() || GerenciadorRinhas.emRinha(jogador))
			return;
		if (GerenciadorRinhas.emCena(jogador)) {
			avisar(jogador, "colo.na_arena");
			return;
		}
		final Fora f = FORA.get(jogador.getUUID());
		if (f != null && f.esperando)
			return;
		final EquipeTreinador.Guardado ele = Escolhido.de(jogador);
		if (qual == null && ele != null && !montado(jogador))
			qual = ele.id();
		if (f != null && (qual == null || qual.equals(f.galeto))) {
			if (f.lugar == Lugar.CHAO || f.lugar == Lugar.AO_LADO)
				levar(jogador, f.galeto, f.especie);
			else if (f.lugar == Lugar.MONTARIA && f.sobeEm == 0 && f.corpo != null && jogador.getVehicle() != f.corpo)
				montar(jogador, f.galeto);
			else
				recolher(jogador);
			return;
		}
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		if (equipe.equipe().isEmpty()) {
			avisar(jogador, "colo.vazio");
			return;
		}
		final EquipeTreinador.Guardado g = doBando(equipe, qual);
		if (g != null)
			levar(jogador, g.id(), g.especie());
	}

	/** Pequeno, debaixo do braço; grande, de montaria. */
	private static void levar(ServerPlayer jogador, UUID id, String especie) {
		if (ColoFichas.sela(especie) != null)
			montar(jogador, id);
		else
			pegar(jogador, id);
	}

	/**
	 * Este galeto do Bando sai para andar ao lado do jogador. Quem está no braço pula para o chão; quem o leva nas costas continua
	 * levando. A ordem do Bando não muda: quem entra primeiro na Rinha é o mesmo de antes.
	 */
	public static void porAoLado(ServerPlayer jogador, EquipeTreinador.Guardado g) {
		final Fora antes = FORA.get(jogador.getUUID());
		final boolean ele = antes != null && antes.galeto.equals(g.id());
		if (ele && (antes.lugar == Lugar.AO_LADO || montado(jogador)) || Evolucao.evoluindo(jogador, g.id()))
			return;
		final Vec3 doBraco = ele && antes.lugar == Lugar.BRACO ? Colo.lugar(jogador, g.especie()) : null;
		final Fora f = new Fora(g, Lugar.AO_LADO);
		if (ele && antes.lugar == Lugar.CHAO && !antes.esperando) { // já está no mundo: é o mesmo corpo
			f.corpo = antes.corpo;
			f.passos.assumir(f.corpo);
		} else if (doBraco != null)
			jogador.removeAttached(Colo.TIPO);
		else
			recolher(jogador);
		FORA.put(jogador.getUUID(), f);
		jogador.setAttached(Dupla.TIPO, new Dupla(f.galeto, f.especie));
		if (f.corpo == null)
			f.corpo = f.passos.aparecer(jogador, g);
		pularParaArena(f.corpo, doBraco);
	}

	/** Este corpo, que já está no mundo, passa a andar ao lado do jogador: quem acabou de evoluir. */
	public static void assumirAoLado(ServerPlayer jogador, EquipeTreinador.Guardado g, GaloEntity corpo) {
		recolher(jogador);
		final Fora f = new Fora(g, Lugar.AO_LADO);
		f.corpo = corpo;
		f.passos.assumir(corpo);
		FORA.put(jogador.getUUID(), f);
		jogador.setAttached(Dupla.TIPO, new Dupla(f.galeto, f.especie));
	}

	/** Até onde o galeto lançado voa da mão, em blocos. */
	private static final double ARREMESSO = 9;

	/**
	 * A tecla de lançar, sem nenhum indomado na mira: o escolhido voa da mão para onde a pessoa olha e fica solto, andando com ela. Se
	 * é ele que já está solto, volta para o Bando; se é outro, os dois trocam de lugar. Com a pessoa montada, quem a leva vai para o chão.
	 */
	public static void lancar(ServerPlayer jogador) {
		if (GerenciadorRinhas.emCena(jogador)) {
			avisar(jogador, "colo.na_arena");
			return;
		}
		final Fora f = FORA.get(jogador.getUUID());
		if (f != null && f.esperando)
			return;
		final EquipeTreinador.Guardado g = f != null && montado(jogador) ? doBando(EquipeTreinador.de(jogador), f.galeto) : Escolhido.de(jogador);
		if (g == null || Evolucao.evoluindo(jogador, g.id())) // evoluindo, ele já está ali na frente
			return;
		final boolean ele = f != null && f.galeto.equals(g.id());
		if (ele && (f.lugar == Lugar.AO_LADO || f.lugar == Lugar.CHAO)) {
			jogador.displayClientMessage(Textos.t("solto.volta", nome(jogador, f.galeto)).withStyle(ChatFormatting.GRAY), true);
			recolher(jogador);
			return;
		}
		if (ele && f.lugar == Lugar.MONTARIA)
			jogador.stopRiding();
		final Vec3 mao = ele && f.lugar == Lugar.BRACO ? Colo.lugar(jogador, g.especie())
				: jogador.getEyePosition().add(Vec3.directionFromRotation(20, jogador.getYRot() + 40).scale(0.6));
		porAoLado(jogador, g);
		final GaloEntity corpo = corpo(jogador);
		jogador.swing(InteractionHand.MAIN_HAND, true);
		if (corpo == null) { // sem chão por perto: ele aparece assim que houver
			avisar(jogador, "solto.sem_chao");
			return;
		}
		PULOS.removeIf(p -> p.quem() == corpo);
		final Vec3 onde = ondeCai(jogador, corpo.getDimensions(corpo.getPose()));
		if (onde != null)
			corpo.setPos(onde);
		corpo.setYRot(jogador.getYRot());
		corpo.yBodyRot = corpo.yHeadRot = jogador.getYRot();
		pularParaArena(corpo, mao);
		Vozes.cantar(jogador.level(), corpo, g.especie(), 0.7f);
		jogador.displayClientMessage(Textos.t("solto.vai", nome(jogador, g.id())).withStyle(ChatFormatting.GOLD), true);
		Dupla.chamou(jogador);
	}

	private static net.minecraft.network.chat.Component nome(ServerPlayer jogador, UUID id) {
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), id);
		return g == null ? net.minecraft.network.chat.Component.empty() : br.galetocraft.captura.Apelidos.nome(g);
	}

	/** O chão para onde a pessoa olha, até o alcance do braço dela; null = nenhum lugar em que ele caiba de pé (cai ao lado dela). */
	private static Vec3 ondeCai(ServerPlayer jogador, EntityDimensions tamanho) {
		final ServerLevel mundo = jogador.level();
		final Vec3 olho = jogador.getEyePosition(), fim = olho.add(jogador.getViewVector(1).scale(ARREMESSO));
		final BlockHitResult bateu = mundo.clip(new net.minecraft.world.level.ClipContext(olho, fim, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, jogador));
		final Vec3 reto = bateu.getLocation();
		// de onde o olhar parou, um pouco para cá e para baixo, até o chão
		for (double volta = tamanho.width() / 2 + 0.1; volta < ARREMESSO; volta += 0.75) {
			final Vec3 p = reto.add(olho.subtract(reto).normalize().scale(volta));
			if (p.subtract(jogador.position()).horizontalDistance() < 1.2)
				return null;
			for (int dy = 1; dy >= -6; dy--) {
				final BlockPos b = BlockPos.containing(p.x, p.y + dy, p.z);
				final double chao = mundo.getBlockFloorHeight(b);
				final Vec3 onde = new Vec3(p.x, b.getY() + (Double.isFinite(chao) ? Math.max(0, chao) : 0), p.z);
				if (Double.isFinite(chao) && chao > -1e-3 && chao < 1 && Math.abs(onde.y - jogador.getY()) < 6 && mundo.getFluidState(b).isEmpty() && cabe(mundo, tamanho, onde))
					return onde;
			}
		}
		return null;
	}

	private static EquipeTreinador.Guardado doBando(EquipeTreinador equipe, UUID id) {
		return equipe.equipe().stream().filter(g -> g.id().equals(id)).findFirst().orElse(null);
	}

	/** Outra parte do mod põe este galeto do Bando no braço (só os pequenos). */
	public static void porNoBraco(ServerPlayer jogador, EquipeTreinador.Guardado g) {
		pegar(jogador, g.id());
	}

	private static void pegar(ServerPlayer jogador, UUID id) {
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), id);
		if (g == null || ColoFichas.braco(g.especie()) == null || Evolucao.evoluindo(jogador, id))
			return;
		recolher(jogador);
		Escolhido.escolher(jogador, id);
		final Fora f = new Fora(g, Lugar.BRACO);
		f.cantaEm = jogador.level().getServer().getTickCount() + CANTO_MIN;
		FORA.put(jogador.getUUID(), f);
		jogador.setAttached(Colo.TIPO, new Colo(f.galeto, f.especie));
		Vozes.tocar(Vozes.Som.CHAMADO, jogador.level(), jogador, f.especie, 0.5f);
		avisar(jogador, "colo.no_braco");
		Caderneta.marcar(jogador, Caderneta.Meta.COLO);
	}

	private static void montar(ServerPlayer jogador, UUID id) {
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), id);
		if (g == null || ColoFichas.sela(g.especie()) == null || Evolucao.evoluindo(jogador, id))
			return;
		final Fora antes = FORA.get(jogador.getUUID());
		if (jogador.isPassenger() && (antes == null || jogador.getVehicle() != antes.corpo)) {
			avisar(jogador, "colo.desca_antes");
			return;
		}
		recolher(jogador);
		final Vec3 onde = lugarAoLado(jogador, Montaria.tamanho(g.especie(), tamanho(g.especie())));
		if (onde == null || jogador.isInLava() || jogador.isFallFlying()) {
			avisar(jogador, "colo.sem_espaco");
			return;
		}
		final GaloEntity corpo = porCorpo(jogador, g, Papel.MONTARIA, onde, jogador.getYRot());
		if (corpo == null)
			return;
		Escolhido.escolher(jogador, id);
		final Fora f = new Fora(g, Lugar.MONTARIA);
		f.corpo = corpo;
		f.sobeEm = jogador.level().getServer().getTickCount() + SOBE;
		FORA.put(jogador.getUUID(), f);
		Vozes.tocar(Vozes.Som.CHAMADO, jogador.level(), corpo, corpo.especie(), 1);
	}

	/**
	 * Outra parte do mod põe a pessoa montada neste galeto do Bando, neste ponto e olhando para cá: na largada de uma corrida.
	 *
	 * @return false = ele não é dos grandes, ou não cabe ali
	 */
	public static boolean montarEm(ServerPlayer jogador, EquipeTreinador.Guardado g, Vec3 onde, float giro) {
		if (ColoFichas.sela(g.especie()) == null || !cabe(jogador.level(), Montaria.tamanho(g.especie(), tamanho(g.especie())), onde))
			return false;
		recolher(jogador);
		jogador.connection.teleport(onde.x, onde.y, onde.z, giro, 0);
		final GaloEntity corpo = porCorpo(jogador, g, Papel.MONTARIA, onde, giro);
		if (corpo == null)
			return false;
		Escolhido.escolher(jogador, g.id());
		final Fora f = new Fora(g, Lugar.MONTARIA);
		f.corpo = corpo;
		f.sobeEm = jogador.level().getServer().getTickCount() + 2;
		FORA.put(jogador.getUUID(), f);
		return true;
	}

	private static EntityDimensions tamanho(String especie) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie)).getDimensions();
	}

	private static GaloEntity porCorpo(ServerPlayer jogador, EquipeTreinador.Guardado g, Papel papel, Vec3 onde, float giro) {
		final GaloEntity corpo = GaloEntity.porCopia(jogador.level(), g.especie(), g.individuo(), papel, onde, giro);
		if (corpo == null)
			return null;
		corpo.setInvulnerable(true);
		corpo.setHomeTo(BlockPos.containing(onde), PASSEIO);
		comNome(corpo, g);
		nuvem(jogador.level(), corpo.position(), corpo.getBbHeight());
		return corpo;
	}

	/** Quem ganhou nome da pessoa o mostra em cima da cabeça enquanto anda pelo mundo com ela; e o que ele leva aparece nele. */
	public static void comNome(GaloEntity corpo, EquipeTreinador.Guardado g) {
		corpo.vestir(g.leva());
		final String nome = g.memoria().nomeProprio();
		corpo.setCustomName(nome.isEmpty() ? null : net.minecraft.network.chat.Component.literal(nome));
		corpo.setCustomNameVisible(!nome.isEmpty());
	}

	/** Mudou de nome, ou do que leva: se ele está solto no mundo agora, isso se vê na hora. */
	public static void mudou(ServerPlayer jogador, UUID galeto) {
		final EquipeTreinador.Guardado g = guardadoFora(jogador);
		final GaloEntity corpo = corpo(jogador);
		if (g != null && corpo != null && g.id().equals(galeto)) {
			comNome(corpo, g);
			corpo.definirIndividuo(g.individuo());
		}
	}

	/** Mão livre num bloco que não faz nada com o clique: se ele é o chão, quem está no braço desce ali. */
	public static boolean clicouNoBloco(ServerPlayer jogador, InteractionHand mao, BlockHitResult onde) {
		final Fora f = FORA.get(jogador.getUUID());
		if (f == null || f.lugar != Lugar.BRACO || f.esperando || mao != InteractionHand.MAIN_HAND || onde.getDirection() != Direction.UP
				|| !jogador.getMainHandItem().isEmpty() || !semUso(jogador.getOffhandItem()) || GerenciadorRinhas.emRinha(jogador))
			return false;
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), f.galeto);
		final Vec3 alvo = onde.getLocation();
		if (g == null)
			return false;
		if (!cabe(jogador.level(), tamanho(g.especie()), alvo)) {
			avisar(jogador, "colo.sem_espaco");
			return true;
		}
		descer(jogador, f, g, alvo);
		return true;
	}

	/** A outra mão vazia ou com o escudo: o clique no chão não faria mais nada. */
	private static boolean semUso(ItemStack item) {
		return item.isEmpty() || item.getUseAnimation() == ItemUseAnimation.BLOCK;
	}

	private static boolean descer(ServerPlayer jogador, Fora f, EquipeTreinador.Guardado g, Vec3 onde) {
		final double dx = jogador.getX() - onde.x, dz = jogador.getZ() - onde.z;
		final GaloEntity corpo = porCorpo(jogador, g, Papel.COMPANHIA, onde, (float) Math.toDegrees(Math.atan2(-dx, dz)));
		if (corpo == null)
			return false;
		f.lugar = Lugar.CHAO;
		f.corpo = corpo;
		jogador.removeAttached(Colo.TIPO);
		jogador.swing(InteractionHand.MAIN_HAND, true);
		return true;
	}

	/** Clicou num galeto de companhia ou de montaria: se é o dele, pega de volta ou sobe de novo; agachado, abre o alforje de quem carrega um. */
	public static boolean clicouNoGaleto(ServerPlayer jogador, GaloEntity galeto) {
		final Fora f = FORA.get(jogador.getUUID());
		if (f == null || f.corpo != galeto || GerenciadorRinhas.emRinha(jogador))
			return false;
		if (jogador.isShiftKeyDown() && Alforje.abrir(jogador))
			return true;
		if (f.lugar == Lugar.CHAO || f.lugar == Lugar.AO_LADO)
			levar(jogador, f.galeto, f.especie);
		else if (f.sobeEm == 0)
			subir(jogador, f);
		return true;
	}

	private static void subir(ServerPlayer jogador, Fora f) {
		f.sobeEm = 0;
		f.sozinhaDesde = jogador.level().getServer().getTickCount();
		if (jogador.isPassenger() || jogador.isSleeping() || jogador.isShiftKeyDown() || jogador.level() != f.corpo.level() || jogador.distanceToSqr(f.corpo) > ALCANCE * ALCANCE)
			return;
		f.corpo.setDormindo(false);
		f.corpo.getNavigation().stop();
		f.corpo.setYRot(jogador.getYRot());
		if (jogador.startRiding(f.corpo, true, true))
			Caderneta.marcar(jogador, Caderneta.Meta.COLO);
	}

	// ---- a cada tick ----

	/** Devolve false quando ele voltou para o Bando. */
	private static boolean viver(MinecraftServer s, UUID dono, Fora f) {
		final ServerPlayer jogador = s.getPlayerList().getPlayer(dono);
		if (jogador == null) {
			apagar(f);
			return false;
		}
		final int agora = s.getTickCount();
		if (!jogador.isAlive() || jogador.isSpectator() || agora % 20 == 0 && doBando(EquipeTreinador.de(jogador), f.galeto) == null) {
			guardar(jogador, f);
			return false;
		}
		if (GerenciadorRinhas.emRinha(jogador)) {
			if (!f.esperando)
				esconder(jogador, f, true);
			return true;
		}
		if (f.esperando)
			return GerenciadorRinhas.emCena(jogador) || Cochilo.deitou(jogador) || voltar(jogador, f);
		if (f.lugar == Lugar.BRACO) {
			if (Colo.de(jogador) == null)
				jogador.setAttached(Colo.TIPO, new Colo(f.galeto, f.especie));
			if (agora >= f.cantaEm)
				cantar(jogador, f, agora);
			soltarPena(jogador, f);
			return true;
		}
		if (f.lugar == Lugar.AO_LADO) {
			if (PULOS.stream().noneMatch(p -> p.quem() == f.corpo)) // ainda no pulo do braço para o chão
				f.corpo = f.passos.viver(jogador, f.corpo, doBando(EquipeTreinador.de(jogador), f.galeto), agora);
			return true;
		}
		if (f.corpo.isRemoved())
			return false;
		if (f.corpo.level() != jogador.level() || f.corpo.distanceToSqr(jogador) > LONGE * LONGE) {
			guardar(jogador, f);
			return false;
		}
		if (f.lugar == Lugar.CHAO)
			return true;
		if (f.sobeEm > 0) {
			if (agora >= f.sobeEm)
				subir(jogador, f);
		} else if (jogador.getVehicle() == f.corpo)
			f.sozinhaDesde = agora;
		else if (agora - f.sozinhaDesde > FICA || jogador.isPassenger()) { // sentou em outro lugar (barco, feno, cadeira): não vai voltar já
			guardar(jogador, f);
			return false;
		} else if (agora - f.sozinhaDesde == 1)
			f.corpo.setHomeTo(f.corpo.blockPosition(), PASSEIO / 2);
		return true;
	}

	/** No braço de quem anda, uma pena dourada de vez em quando. De carona (barco, montaria), nenhuma. */
	private static void soltarPena(ServerPlayer jogador, Fora f) {
		if (f.rastro.andou(jogador.position(), true, jogador.getRandom()) == null || jogador.isPassenger())
			return;
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), f.galeto);
		if (g != null && g.individuo().penaDourada())
			PenaDourada.cair(jogador.level(), Colo.lugar(jogador, f.especie));
	}

	private static void cantar(ServerPlayer jogador, Fora f, int agora) {
		final boolean primeiro = f.cantaEm == 0;
		f.cantaEm = agora + CANTO_MIN + jogador.getRandom().nextInt(CANTO_MAIS);
		if (primeiro)
			return;
		Vozes.cantar(jogador.level(), jogador, f.especie, 0.6f);
		final Cantou pacote = new Cantou(jogador.getId());
		PlayerLookup.tracking(jogador).forEach(p -> ServerPlayNetworking.send(p, pacote));
		ServerPlayNetworking.send(jogador, pacote);
	}

	/** Só para o teste automático: quem está no braço canta agora. */
	public static void testeCantar(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		if (f != null && f.lugar == Lugar.BRACO)
			f.cantaEm = 1;
	}

	/** Só para o teste automático: a cópia que está no mundo com este jogador (null = nenhuma). */
	public static GaloEntity testeCorpo(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		return f == null ? null : f.corpo;
	}

	// ---- Rinha ----

	/**
	 * A Rinha vai começar: quem monta desce e o galeto que estava fora sai de vista.
	 *
	 * @param primeiro o galeto que entra primeiro (null = nenhum do Bando)
	 * @return de onde ele pula para a arena, se é ele mesmo que estava fora; null se não
	 */
	public static Vec3 antesDaRinha(ServerPlayer jogador, EquipeTreinador.Guardado primeiro) {
		final Fora f = FORA.get(jogador.getUUID());
		if (f == null || f.esperando)
			return null;
		final Vec3 onde = f.lugar == Lugar.BRACO ? Colo.lugar(jogador, f.especie) : f.corpo == null ? jogador.position() : f.corpo.position();
		final boolean eEle = primeiro != null && primeiro.id().equals(f.galeto);
		esconder(jogador, f, !eEle);
		return eEle && onde.distanceToSqr(jogador.position()) < LONGE * LONGE ? onde : null;
	}

	/** O galeto do jogador, já no lugar dele na arena, chega até ali num pulo só (de = null: não faz nada). */
	public static void pularParaArena(GaloEntity quem, Vec3 de) {
		if (de == null || !(quem.level() instanceof ServerLevel mundo))
			return;
		PULOS.add(new Pulo(quem, de, quem.position(), mundo.getServer().getTickCount()));
		quem.setPos(de);
	}

	private static boolean pular(Pulo p, int agora) {
		if (p.quem().isRemoved())
			return false;
		final double t = Math.min(1, (agora - p.desde()) / (double) TICKS_PULO);
		final Vec3 onde = p.de().lerp(p.para(), t).add(0, 4 * ALTURA_PULO * t * (1 - t), 0);
		p.quem().setPos(onde);
		if (t < 1)
			return true;
		if (p.quem().level() instanceof ServerLevel mundo)
			mundo.sendParticles(Miudos.NUVEM, onde.x, onde.y + 0.1, onde.z, 8, 0.25, 0.05, 0.25, 0.02);
		return false;
	}

	/** Ele foi se deitar na rede com o jogador ({@link Cochilo}): sai do braço ou do chão e, quando os dois se levantarem, volta como estava. */
	static void foiSeDeitar(ServerPlayer jogador) {
		final Fora f = FORA.get(jogador.getUUID());
		if (f != null && !f.esperando)
			esconder(jogador, f, false);
	}

	private static void esconder(ServerPlayer jogador, Fora f, boolean comNuvem) {
		if (f.lugar == Lugar.BRACO && comNuvem)
			nuvem(jogador.level(), Colo.lugar(jogador, f.especie), 0.6f);
		else if (f.corpo != null && comNuvem && !f.corpo.isRemoved())
			nuvem((ServerLevel) f.corpo.level(), f.corpo.position(), f.corpo.getBbHeight());
		apagar(f);
		jogador.removeAttached(Colo.TIPO);
		f.esperando = true;
	}

	/** Acabou a Rinha: o do braço volta para o braço, o que passeava volta a passear e a montaria já está no Bando. */
	private static boolean voltar(ServerPlayer jogador, Fora f) {
		final EquipeTreinador.Guardado g = doBando(EquipeTreinador.de(jogador), f.galeto);
		if (g == null || f.lugar == Lugar.MONTARIA)
			return false;
		f.esperando = false;
		if (f.lugar == Lugar.CHAO) {
			final Vec3 onde = lugarAoLado(jogador, tamanho(f.especie));
			if (onde != null && descer(jogador, f, g, onde))
				return true;
			f.lugar = Lugar.BRACO;
		}
		if (f.lugar == Lugar.AO_LADO) // ele aparece onde houver chão
			return true;
		jogador.setAttached(Colo.TIPO, new Colo(f.galeto, f.especie));
		nuvem(jogador.level(), Colo.lugar(jogador, f.especie), 0.6f);
		return true;
	}

	// ---- sumir e aparecer ----

	private static void guardar(ServerPlayer jogador, Fora f) {
		if (f.lugar == Lugar.BRACO && !f.esperando && jogador.isAlive())
			nuvem(jogador.level(), Colo.lugar(jogador, f.especie), 0.6f);
		else if (f.corpo != null && !f.corpo.isRemoved() && f.lugar == Lugar.AO_LADO)
			AoLado.penas(f.corpo);
		else if (f.corpo != null && !f.corpo.isRemoved())
			nuvem((ServerLevel) f.corpo.level(), f.corpo.position(), f.corpo.getBbHeight());
		apagar(f);
		jogador.removeAttached(Colo.TIPO);
		jogador.removeAttached(Dupla.TIPO);
	}

	private static void apagar(Fora f) {
		if (f.corpo != null && !f.corpo.isRemoved()) {
			f.corpo.ejectPassengers();
			f.corpo.discard();
		}
		f.corpo = null;
	}

	private static void nuvem(ServerLevel mundo, Vec3 onde, float altura) {
		mundo.sendParticles(Miudos.NUVEM, onde.x, onde.y + altura * 0.45, onde.z, 6 + (int) (6 * altura), 0.15 + altura * 0.12, altura * 0.22, 0.15 + altura * 0.12, 0.02);
	}

	private static boolean cabe(ServerLevel mundo, EntityDimensions tamanho, Vec3 onde) {
		return mundo.noCollision(tamanho.makeBoundingBox(onde).deflate(1e-3));
	}

	/** Um lugar livre, no chão ou na água, ao lado do jogador; sem nenhum, o dele mesmo; null se nem ali cabe. */
	private static Vec3 lugarAoLado(ServerPlayer jogador, EntityDimensions tamanho) {
		final ServerLevel mundo = jogador.level();
		final double longe = tamanho.width() / 2 + 0.55;
		for (int giro : new int[] { -90, 90, -45, 45, 0, 180 }) {
			final Vec3 p = jogador.position().add(Vec3.directionFromRotation(0, jogador.getYRot() + giro).scale(longe));
			for (int dy = 1; dy >= -2; dy--) {
				final BlockPos b = BlockPos.containing(p.x, jogador.getY() + dy, p.z);
				final double chao = mundo.getBlockFloorHeight(b);
				final Vec3 onde = new Vec3(p.x, b.getY() + (Double.isFinite(chao) ? Math.max(0, chao) : 0), p.z);
				if ((Double.isFinite(chao) && chao > -1e-3 && chao < 1 || !mundo.getFluidState(b).isEmpty() && jogador.isInWater()) && cabe(mundo, tamanho, onde))
					return onde;
			}
		}
		return cabe(mundo, tamanho, jogador.position()) ? jogador.position() : null;
	}

	private static void avisar(ServerPlayer jogador, String chave) {
		jogador.displayClientMessage(Textos.t(Objects.requireNonNull(chave)).withStyle(ChatFormatting.GRAY), true);
	}
}
