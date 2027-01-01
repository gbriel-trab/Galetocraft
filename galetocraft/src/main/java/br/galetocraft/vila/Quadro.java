package br.galetocraft.vila;

import br.galetocraft.efeito.Miudos;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.Papo;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.Vespera;
import br.galetocraft.itens.Premios;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.vila.Anotados.Anotado;
import br.galetocraft.vila.Pedido.Tipo;
import br.galetocraft.vila.QuadroMemoria.Posto;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O quadro de pedidos: quem mora na vila pede uma ajuda, a pessoa pega o papel, um galeto dela faz e o Papo ganha Grãos. Aqui fica o
 * que acontece quando se clica no quadro, na coisa ou em quem pediu; os três do dia e as coisas do largo são de {@link QuadroMemoria}.
 */
public final class Quadro {
	/** De longe do quadro e das coisas dele não se pega papel. */
	public static final double ALCANCE = 10;
	/** No colo: até onde da coisa vale, e até onde ele ainda espera a pessoa voltar. */
	private static final double PERTINHO = 3.5, SAIU = 8;
	/** A caixa está entregue quando a pessoa chega a tantos blocos do meio do largo. */
	private static final double ENTREGA = 12;
	/** Até onde o largo tem de estar carregado para a caixa achar um canto nele. */
	private static final int LARGO = 16;

	/** Servidor → a própria pessoa: abre a tela. {@code foco}: o papel que ela veio ver ({@link #SEM_FOCO} = nenhum). {@code rabisco}: o que alguém escreveu embaixo dele (vazio = nada). {@code filhote}: o que a vila pede de quem faz ninho. */
	public record Mostra(BlockPos quadro, GlobalPos praca, Component vila, long dia, List<Bilhete> hoje, int foco, Component rabisco, Optional<PedeFilhote> filhote) implements CustomPacketPayload {
		public static final Type<Mostra> TIPO = new Type<>(GaletocraftMod.id("quadro"));
		static final StreamCodec<RegistryFriendlyByteBuf, Mostra> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Mostra::quadro, GlobalPos.STREAM_CODEC, Mostra::praca,
				ComponentSerialization.STREAM_CODEC, Mostra::vila, ByteBufCodecs.VAR_LONG, Mostra::dia, Bilhete.NA_REDE.apply(ByteBufCodecs.list()), Mostra::hoje, ByteBufCodecs.VAR_INT,
				Mostra::foco, ComponentSerialization.STREAM_CODEC, Mostra::rabisco, ByteBufCodecs.optional(PedeFilhote.NA_REDE), Mostra::filhote, Mostra::new);

		@Override
		public Type<Mostra> type() {
			return TIPO;
		}
	}

	public static final int SEM_FOCO = 99;

	/** Cliente → servidor: pega um papel deste quadro, ou larga um que já pegou (de qualquer vila). */
	public record Mexe(BlockPos quadro, GlobalPos praca, Coisa coisa, boolean pega) implements CustomPacketPayload {
		public static final Type<Mexe> TIPO = new Type<>(GaletocraftMod.id("quadro_mexe"));
		static final StreamCodec<RegistryFriendlyByteBuf, Mexe> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Mexe::quadro, GlobalPos.STREAM_CODEC, Mexe::praca, Coisa.NA_REDE,
				Mexe::coisa, ByteBufCodecs.BOOL, Mexe::pega, Mexe::new);

		@Override
		public Type<Mexe> type() {
			return TIPO;
		}
	}

	/** Uma pessoa ao lado de um banco ou de um berço com um galeto no braço: há quantos ticks. */
	private static final class NoColo {
		final BlockPos onde;
		int ticks;

		NoColo(BlockPos onde) {
			this.onde = onde;
		}
	}

	private static final Map<UUID, NoColo> COLOS = new HashMap<>();

	private Quadro() {}

	static void registrar() {
		Anotados.registrar();
		PedeFilhote.registrar();
		PayloadTypeRegistry.playS2C().register(Mostra.TIPO, Mostra.CODEC);
		PayloadTypeRegistry.playC2S().register(Mexe.TIPO, Mexe.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mexe.TIPO, (m, ctx) -> mexer(ctx.player(), m));
		Lugares.fonte(Quadro::lugares);
		Companheiro.outroServico((p, alvo) -> p.level().getBlockState(alvo).is(CoisaBlock.COISA) && clicar(p, alvo));
		ServerTickEvents.END_SERVER_TICK.register(Quadro::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			COLOS.clear();
			QuadroMemoria.esquecer();
		});
	}

	// ---------------------------------------------------------------- o ladrilho do meio do largo põe o quadro

	/** Põe o quadro deste largo no melhor lugar livre; null = nenhum serve. */
	static @Nullable BlockPos nascer(ServerLevel mundo, LugarMemoria largo) {
		for (Pedido.Canto c : Pedido.cantos(largo.tamanho(), true)) {
			final QuadroMemoria.Lugar la = QuadroMemoria.noMundo(largo, c);
			final List<BlockPos> seis = QuadroBlock.seis(la.onde(), la.frente());
			if (!IntStream.range(0, 3).allMatch(i -> QuadroMemoria.livre(mundo, seis.get(i)) && QuadroMemoria.livre(mundo, seis.get(i).relative(la.frente()))))
				continue;
			QuadroBlock.por(mundo, la.onde(), la.frente());
			if (mundo.getBlockEntity(la.onde()) instanceof QuadroMemoria q)
				q.nasceu(largo.vila().praca());
			return la.onde();
		}
		return null;
	}

	// ---------------------------------------------------------------- a tela

	static void abrir(ServerPlayer p, QuadroMemoria q, @Nullable Coisa foco) {
		final LugarMemoria largo = q.largo();
		if (largo == null || largo.vila() == null || p.isSpectator())
			return;
		final List<Bilhete> hoje = q.deHoje();
		final int qual = IntStream.range(0, hoje.size()).filter(i -> hoje.get(i).coisa() == foco).findFirst().orElse(SEM_FOCO);
		ServerPlayNetworking.send(p, new Mostra(q.getBlockPos(), q.praca(), largo.vila().nome(), q.dia(), hoje, qual, rabisco(p), Optional.ofNullable(q.filhote(p.level()))));
	}

	/** O que alguém escreveu embaixo do quadro: o evento de hoje ou de amanhã; num dia comum, talvez alguém tenha visto o velho do Fim. */
	private static Component rabisco(ServerPlayer p) {
		final Component evento = Vespera.noQuadro(p.level());
		if (!evento.getString().isEmpty())
			return evento;
		final Component velho = VelhoDoFim.cochicho(p, VelhoDoFim.QUADRO);
		return velho == null ? Component.empty() : velho;
	}

	/** Ao pé do quadro ou de uma das coisas dele, que ficam pelo largo: os papéis se abrem dos dois jeitos. */
	static boolean aoAlcance(ServerPlayer p, QuadroMemoria q) {
		return p.blockPosition().closerThan(q.getBlockPos(), ALCANCE) || q.postos().stream().anyMatch(x -> p.position().closerThan(x.meio(), ALCANCE));
	}

	private static void mexer(ServerPlayer p, Mexe m) {
		if (!m.pega()) {
			final Anotados meus = Anotados.de(p);
			final Anotado a = meus.achar(m.praca(), m.coisa());
			if (a != null) {
				soltarACaixa(p, a);
				p.setAttached(Anotados.TIPO, meus.sem(a, false));
			}
			return;
		}
		final QuadroMemoria q = QuadroMemoria.abertos(p.level()).filter(x -> x.getBlockPos().equals(m.quadro()) && m.praca().equals(x.praca())).findFirst().orElse(null);
		if (q == null || !p.isAlive() || p.isSpectator() || !aoAlcance(p, q))
			return;
		final LugarMemoria largo = q.largo();
		final Bilhete b = q.deHoje().stream().filter(x -> x.coisa() == m.coisa()).findFirst().orElse(null);
		final Anotados meus = Anotados.de(p).em(q.dia());
		if (largo == null || largo.vila() == null || !meus.cabe() || meus.achar(q.praca(), m.coisa()) != null || meus.fez(q.praca(), m.coisa()))
			return;
		if (b == null) { // o dia virou com a tela aberta: já são outros papéis
			abrir(p, q, null);
			return;
		}
		p.setAttached(Anotados.TIPO, meus.com(new Anotado(q.praca(), largo.vila().nome(), q.getBlockPos(), b, q.dia(), false)));
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1);
		final PovoEntity quem = QuadroMemoria.quemPediu(p.level(), b);
		if (quem != null && quem.rotina != null && quem.closerThan(p, 24))
			quem.rotina.acenar(60);
	}

	// ---------------------------------------------------------------- clicar na coisa ou em quem pediu

	/** Clicaram numa coisa do largo: quem já pegou o pedido põe um galeto para fazer; quem não pegou vê o papel. False = ela não é de quadro nenhum. */
	static boolean clicar(ServerPlayer p, BlockPos onde) {
		final QuadroMemoria q = QuadroMemoria.abertos(p.level()).filter(x -> x.posto(onde) != null).findFirst().orElse(null);
		if (q == null)
			return false;
		final Posto posto = q.posto(onde);
		final Anotado a = Anotados.de(p).achar(q.praca(), posto.coisa());
		if (a == null || a.levando() || posto.feito() > 0)
			abrir(p, q, posto.coisa());
		else
			fazer(p, q, posto, a);
		return true;
	}

	/** Esta pessoa espera, hoje, por alguma coisa que pediu no quadro? */
	static boolean pediu(ServerLevel mundo, PovoEntity quem) {
		return QuadroMemoria.abertos(mundo).flatMap(q -> q.postos().stream()).anyMatch(x -> x.deHoje() && x.feito() == 0 && QuadroMemoria.quemPediu(mundo, x.bilhete()) == quem);
	}

	/** Clicaram em alguém: se é quem pediu alguma coisa e está ao lado dela, vale como clicar na coisa. */
	static boolean clicou(ServerPlayer p, PovoEntity quem) {
		for (QuadroMemoria q : QuadroMemoria.abertos(p.level()).toList())
			for (Posto x : q.postos())
				if (x.deHoje() && x.feito() == 0 && quem.position().closerThan(x.meio(), 4) && QuadroMemoria.quemPediu(p.level(), x.bilhete()) == quem)
					return clicar(p, x.onde());
		return false;
	}

	private static void fazer(ServerPlayer p, QuadroMemoria q, Posto posto, Anotado a) {
		final Pedido pedido = a.bilhete().pedido();
		final List<Guardado> bando = EquipeTreinador.de(p).equipe();
		if (pedido.tipo() == Tipo.ENCOMENDA) {
			levar(p, q, posto, a);
			return;
		}
		if (Companheiro.fazendo(p) instanceof FazPedido f && f.onde.equals(posto.onde()))
			return;
		final Guardado vai = pedido.quemVai(bando, ColoEMontaria.guardadoFora(p), a.bilhete().nivel());
		if (vai == null) { // a tela mostra o que falta
			abrir(p, q, posto.coisa());
			if (pedido.tipo() == Tipo.TRABALHO)
				Companheiro.quemSabe(p, pedido.gesto(), a.bilhete().nivel());
			else
				avisar(p, Textos.t("pedido.ninguem"), ChatFormatting.GRAY);
			return;
		}
		if (pedido.tipo() == Tipo.COLO) {
			if (!ColoEMontaria.noBraco(p))
				ColoEMontaria.porNoBraco(p, vai);
			COLOS.compute(p.getUUID(), (id, antes) -> antes != null && antes.onde.equals(posto.onde()) ? antes : new NoColo(posto.onde()));
			avisar(p, Textos.t("pedido.no_colo"), ChatFormatting.GOLD);
			return;
		}
		Companheiro.fazer(p, vai, pedido.gesto(), new FazPedido(posto.onde(), pedido, quem -> pronto(quem, posto.onde())));
	}

	// ---------------------------------------------------------------- pronto

	/** A coisa ficou pronta pelas mãos desta pessoa: ela muda, quem pediu agradece e os Grãos entram no Papo. */
	private static void pronto(ServerPlayer p, BlockPos onde) {
		final QuadroMemoria q = QuadroMemoria.abertos(p.level()).filter(x -> x.posto(onde) != null).findFirst().orElse(null);
		final Posto posto = q == null ? null : q.posto(onde);
		final Anotado a = posto == null ? null : Anotados.de(p).achar(q.praca(), posto.coisa());
		if (a == null)
			return;
		q.pronto(p.level(), posto);
		pagar(p, a, posto.meio());
		agradecer(p.level(), QuadroMemoria.quemPediu(p.level(), a.bilhete()), p, posto.coisa());
	}

	private static void pagar(ServerPlayer p, Anotado a, Vec3 onde) {
		p.setAttached(Anotados.TIPO, Anotados.de(p).em(Dia.hoje(p.level())).sem(a, true));
		final int graos = a.bilhete().paga();
		Papo.guardar(p, graos);
		Premios.doPedido(p);
		PenaDourada.soltar(p.level(), onde.add(0, 1, 0), 8);
		p.level().playSound(null, p.blockPosition(), Comercio.NO_PAPO, SoundSource.PLAYERS, 0.8f, 1);
		avisar(p, Textos.t("pedido.pago", graos), ChatFormatting.GOLD);
	}

	private static void agradecer(ServerLevel mundo, @Nullable PovoEntity quem, ServerPlayer p, Coisa coisa) {
		agradecer(mundo, quem, p, coisa.obrigado());
	}

	static void agradecer(ServerLevel mundo, @Nullable PovoEntity quem, ServerPlayer p, Component obrigado) {
		if (quem == null || quem.rotina == null || !quem.closerThan(p, 24))
			return;
		quem.rotina.conversar(p);
		quem.rotina.acenar(80);
		quem.dizer(obrigado);
	}

	// ---------------------------------------------------------------- a encomenda

	private static void levar(ServerPlayer p, QuadroMemoria q, Posto posto, Anotado a) {
		final Bilhete.Destino la = a.bilhete().destino().orElse(null);
		if (la == null)
			return;
		p.setAttached(Anotados.TIPO, Anotados.de(p).trocar(a, a.comACaixa(true)));
		q.pronto(p.level(), posto);
		p.level().playSound(null, posto.onde(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
		avisar(p, Textos.t("pedido.leve", la.nome(), Rumo.nome(p.position(), la.praca()), Rumo.longe(p.position(), la.praca())), ChatFormatting.GOLD);
	}

	/** Largou a encomenda no meio do caminho: o galeto não fica com a caixa na cabeça. */
	private static void soltarACaixa(ServerPlayer p, Anotado a) {
		final GaloEntity c = a.levando() ? ColoEMontaria.corpo(p) : null;
		if (c != null)
			c.levar(ItemStack.EMPTY);
	}

	/** Quem leva uma caixa: o galeto que está com a pessoa a carrega na cabeça, e ela chega sozinha ao largo certo. */
	private static void comACaixa(ServerPlayer p) {
		for (Anotado a : Anotados.de(p).lista()) {
			final Bilhete.Destino la = a.levando() ? a.bilhete().destino().orElse(null) : null;
			if (la == null)
				continue;
			final GaloEntity c = ColoEMontaria.corpo(p);
			if (c != null && c.levando().isEmpty())
				c.levar(Coisa.ENCOMENDA.desenho(false));
			if (!p.level().dimension().equals(a.praca().dimension()) || p.distanceToSqr(Vec3.atBottomCenterOf(la.praca()).with(Direction.Axis.Y, p.getY())) > ENTREGA * ENTREGA)
				continue;
			if (!p.level().hasChunksAt(la.praca().offset(-LARGO, 0, -LARGO), la.praca().offset(LARGO, 0, LARGO)))
				continue; // o largo ainda está chegando: sem ele a caixa não teria onde ficar
			if (c != null)
				c.levar(ItemStack.EMPTY);
			final QuadroMemoria dela = QuadroMemoria.doLargo(p.level(), la.praca());
			if (dela != null)
				dela.receber(p.level(), a.bilhete());
			pagar(p, a, p.position());
			agradecer(p.level(), Povo.acordados(p.level()).stream().filter(e -> e.oficio() == Oficio.MORADOR && e.closerThan(p, 20))
					.min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null), p, Coisa.ENCOMENDA);
			return;
		}
	}

	// ---------------------------------------------------------------- a cada tick

	private static void tick(MinecraftServer s) {
		if (s.getTickCount() % 20 == 0)
			PenaQueVolta.quemEsta(s).forEach(Quadro::comACaixa);
		if (!COLOS.isEmpty())
			COLOS.entrySet().removeIf(e -> {
				final ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
				return p == null || !consolar(p, e.getValue());
			});
	}

	/** Um galeto no braço, bem pertinho: os corações sobem e, no fim, está feito. False = acabou ou a pessoa foi embora. */
	private static boolean consolar(ServerPlayer p, NoColo c) {
		final Vec3 meio = Vec3.atCenterOf(c.onde);
		if (!ColoEMontaria.noBraco(p) || !p.position().closerThan(meio, SAIU) || !(p.level().getBlockState(c.onde).is(CoisaBlock.COISA)))
			return false;
		if (!p.position().closerThan(meio, PERTINHO) || ++c.ticks % 20 != 0)
			return true;
		p.level().sendParticles(Miudos.CORACAO, meio.x, meio.y + 0.5, meio.z, 2, 0.3, 0.2, 0.3, 0);
		if (c.ticks / 20 < Pedido.de(p.level().getBlockState(c.onde).getValue(CoisaBlock.QUAL)).vezes())
			return true;
		pronto(p, c.onde);
		return false;
	}

	/** No mapa: o quadro de cada pedido que ela pegou ou, com a caixa na mão, a vila que espera por ela. */
	private static void lugares(ServerPlayer p, Consumer<Lugares.Lugar> saida) {
		for (Anotado a : Anotados.de(p).lista()) {
			final Bilhete.Destino la = a.levando() ? a.bilhete().destino().orElse(null) : null;
			saida.accept(new Lugares.Lugar("pedido", a.praca().dimension(), la == null ? a.quadro() : la.praca(), Textos.t("pedido.no_mapa", a.bilhete().coisa().titulo(), la == null ? a.vila() : la.nome())));
		}
	}

	private static void avisar(ServerPlayer p, MutableComponent oque, ChatFormatting cor) {
		p.displayClientMessage(oque.withStyle(cor), true);
	}
}
