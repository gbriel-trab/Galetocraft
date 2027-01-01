package br.galetocraft.evento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Competidores;
import br.galetocraft.vila.LugarMemoria;
import br.galetocraft.vila.Ouvintes;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * "Segura a nota!": no dia dele ({@link Calendario}), o largo de toda vila vira palco. Quem clica no caixote ({@link PalcoBlock}) inscreve um
 * galeto do Bando contra três da vila, uma vez por dia em cada uma. Não é Rinha, e nível não conta: cada fôlego soma, e cada um a mais é mais
 * perto de desafinar ({@link CantoRegras}). Quem ganha deixa o nome do galeto na tábua até alguém ganhar de novo ali.
 * <p>
 * Aqui estão as portas do concurso: quando ele abre, quem pode cantar e o que vai pela rede. O que se passa no largo é o {@link Concurso}.
 */
public final class Canto {
	public static final String TROFEU = "canto";
	/** Quantos da vila cantam contra quem se inscreve. */
	static final int RIVAIS = 3;
	/** De que distância do caixote alguém ainda se inscreve, em blocos. */
	private static final double ALCANCE = 8;

	/** O que está acontecendo no largo. FORA = não há mais concurso. */
	public enum Fase {
		CHEGAM, PEDIDO, SOBE, CANTA, ESPERA, DESAFINA, PALMAS, FIM, FORA;

		static final StreamCodec<ByteBuf, Fase> CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Fase::ordinal);
	}

	/** O que quem julga manda: mais um fôlego, parar com o que tem, pular a vez dos outros, ir embora. */
	public enum Decisao {
		SEGURA, PARA, ADIANTA, SAI;

		static final StreamCodec<ByteBuf, Decisao> CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Decisao::ordinal);
	}

	/**
	 * Um dos quatro, como a tela o mostra. O primeiro da lista é sempre o de quem se inscreveu.
	 *
	 * @param pontos o que fez em cada rodada que já cantou
	 */
	public record Cantor(String especie, String galeto, String dono, List<Integer> pontos) {
		static final StreamCodec<ByteBuf, Cantor> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Cantor::especie, ByteBufCodecs.stringUtf8(64), Cantor::galeto,
				ByteBufCodecs.stringUtf8(64), Cantor::dono, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)), Cantor::pontos, Cantor::new);

		public int total() {
			return pontos.stream().mapToInt(Integer::intValue).sum();
		}
	}

	/** Servidor → cliente: contra quem se canta hoje nesta vila. */
	public record Abrir(BlockPos palco, List<Cantor> rivais) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("canto_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::palco, Cantor.CODEC.apply(ByteBufCodecs.list(RIVAIS)), Abrir::rivais,
				Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: é este que canta. */
	public record Inscrever(BlockPos palco, UUID galeto) implements CustomPacketPayload {
		public static final Type<Inscrever> TIPO = new Type<>(GaletocraftMod.id("canto_inscrever"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Inscrever> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Inscrever::palco, UUIDUtil.STREAM_CODEC, Inscrever::galeto,
				Inscrever::new);

		@Override
		public Type<Inscrever> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → cliente, a cada mudança: como está o concurso de quem recebe.
	 *
	 * @param rodada   a primeira é 0
	 * @param canta    quem está no caixote ou subindo nele; −1 = ninguém
	 * @param folegos  em que fôlego da nota ele está
	 * @param venceram só no fim: os que fizeram mais pontos
	 */
	public record Estado(Fase fase, int rodada, CantoRegras.Pedido pedido, int canta, int folegos, List<Cantor> cantores, List<Integer> venceram) implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("canto_estado"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.composite(Fase.CODEC, Estado::fase, ByteBufCodecs.VAR_INT, Estado::rodada,
				ByteBufCodecs.VAR_INT.map(CantoRegras.Pedido::de, CantoRegras.Pedido::ordinal), Estado::pedido, ByteBufCodecs.VAR_INT, Estado::canta, ByteBufCodecs.VAR_INT, Estado::folegos,
				Cantor.CODEC.apply(ByteBufCodecs.list(RIVAIS + 1)), Estado::cantores, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(RIVAIS + 1)), Estado::venceram, Estado::new);
		static final Estado FORA = new Estado(Fase.FORA, 0, CantoRegras.Pedido.COMPRIDO, -1, 0, List.of(), List.of());

		@Override
		public Type<Estado> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor. */
	public record Decidir(Decisao oque) implements CustomPacketPayload {
		public static final Type<Decidir> TIPO = new Type<>(GaletocraftMod.id("canto_decidir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Decidir> CODEC = StreamCodec.composite(Decisao.CODEC, Decidir::oque, Decidir::new);

		@Override
		public Type<Decidir> type() {
			return TIPO;
		}
	}

	/** Em que largos (o meio de cada um) uma pessoa já cantou neste dia. */
	private record Diario(long dia, List<BlockPos> largos) {
		static final Codec<Diario> CODEC = RecordCodecBuilder.create(
				i -> i.group(Codec.LONG.fieldOf("dia").forGetter(Diario::dia), BlockPos.CODEC.listOf().fieldOf("largos").forGetter(Diario::largos)).apply(i, Diario::new));
		static final Diario NENHUM = new Diario(-1, List.of());
	}

	private static final AttachmentType<Diario> DIARIO = AttachmentRegistry.create(GaletocraftMod.id("canto"), b -> b.persistent(Diario.CODEC).copyOnDeath());
	/** Na pessoa: o último dia de concurso de que ela já soube. */
	private static final AttachmentType<Long> SOUBE = AttachmentRegistry.create(GaletocraftMod.id("canto_soube"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** Só com o mundo aberto: os concursos que estão acontecendo, pelo meio do largo. */
	private static final Map<BlockPos, Concurso> CENAS = new HashMap<>();

	/** Alguém da vila e o galeto que essa pessoa pôs para cantar hoje. */
	record Rival(Pessoa pessoa, String especie) {}

	private Canto() {}

	public static void registrar() {
		PalcoBlock.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		PayloadTypeRegistry.playC2S().register(Inscrever.TIPO, Inscrever.CODEC);
		PayloadTypeRegistry.playC2S().register(Decidir.TIPO, Decidir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Inscrever.TIPO, (i, ctx) -> inscrever(ctx.player(), i.palco(), i.galeto()));
		ServerPlayNetworking.registerGlobalReceiver(Decidir.TIPO, (d, ctx) -> {
			for (Concurso c : List.copyOf(CENAS.values()))
				if (c.juiz() == ctx.player())
					c.decidir(d.oque());
		});
		ServerPlayerEvents.LEAVE.register(p -> CENAS.values().removeIf(c -> {
			if (c.juiz() != p)
				return false;
			c.fechar(false);
			return true;
		}));
		ServerTickEvents.END_SERVER_TICK.register(Canto::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> esquecer());
	}

	private static void esquecer() {
		CENAS.values().forEach(c -> c.fechar(false));
		CENAS.clear();
	}

	private static void tick(MinecraftServer servidor) {
		final ServerLevel mundo = servidor.overworld();
		if (mundo.getGameTime() % 20 == 0)
			contar(mundo);
		CENAS.values().removeIf(c -> !c.tick());
	}

	// ---------------------------------------------------------------- quando

	/** É dia de concurso e ainda dá tempo de se inscrever. */
	public static boolean aberto(ServerLevel mundo) {
		return mundo.dimension() == Level.OVERWORLD && Calendario.hoje(mundo) == Calendario.Evento.CANTO && Math.floorMod(mundo.getDayTime(), 24000L) <= CantoRegras.N.fecha();
	}

	/** De manhã, uma linha só, para quem já conhece alguma vila. */
	private static void contar(ServerLevel mundo) {
		if (!aberto(mundo))
			return;
		final long hoje = Dia.hoje(mundo);
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.getAttachedOrElse(SOUBE, -1L) != hoje && Vilas.achouAlguma(p)) {
				p.setAttached(SOUBE, hoje);
				Recados.avisar(p, Recados.Assunto.AVISO, Textos.t("canto.hoje"), ChatFormatting.GOLD, false, null);
			}
	}

	/** O concurso que está acontecendo neste largo, para a gente da vila assistir (null = nenhum). */
	public static LugarMemoria.@Nullable Show show(ServerLevel mundo, BlockPos praca) {
		final Concurso c = mundo.dimension() == Level.OVERWORLD ? CENAS.get(praca) : null;
		return c == null ? null : c.show();
	}

	// ---------------------------------------------------------------- quem

	/** Por que esta pessoa não pode cantar aqui agora; null = pode. */
	private static @Nullable Component porQueNao(ServerPlayer p, @Nullable BlockPos praca, BlockPos palco) {
		final ServerLevel mundo = p.level();
		if (praca == null || mundo.dimension() != Level.OVERWORLD)
			return Textos.t("canto.enfeite");
		if (!Calendario.ligado(mundo))
			return Textos.t("canto.desligado");
		final long hoje = Dia.hoje(mundo);
		final int faltam = Calendario.faltam(hoje, mundo.getSeed(), Calendario.Evento.CANTO);
		if (faltam > 0)
			return Textos.conta("canto.falta", faltam);
		if (!aberto(mundo))
			return Textos.t("canto.fechou", 1 + Calendario.faltam(hoje + 1, mundo.getSeed(), Calendario.Evento.CANTO));
		final Diario d = p.getAttachedOrElse(DIARIO, Diario.NENHUM);
		if (d.dia() == hoje && d.largos().contains(praca))
			return Textos.t("canto.ja_cantou");
		if (CENAS.containsKey(praca))
			return Textos.t("canto.espere");
		if (!Ouvintes.livre(mundo, praca))
			return Textos.t("canto.rinha");
		if (EquipeTreinador.de(p).equipe().isEmpty())
			return Textos.t("desafio.sem_bando");
		return Concurso.lado(mundo, praca, palco) == null ? Textos.t("canto.tapado") : null;
	}

	private static void avisar(ServerPlayer p, Component porque) {
		p.displayClientMessage(porque.copy().withStyle(ChatFormatting.GOLD), true);
	}

	/** Os três da vila contra quem se canta hoje: os mesmos para todo mundo, e cada galeto de uma espécie. */
	private static List<Rival> rivais(ServerLevel mundo, BlockPos praca, String estilo) {
		final Random sorte = new Random(mundo.getSeed() * 31 + praca.asLong() * 17 + Dia.hoje(mundo));
		final Set<String> usadas = new HashSet<>();
		final List<Rival> l = new ArrayList<>();
		for (Competidores.Competidor c : Competidores.chamar(estilo, RIVAIS, sorte)) {
			final List<String> novas = c.galetos().stream().filter(e -> !usadas.contains(e)).toList(), de = novas.isEmpty() ? c.galetos() : novas;
			l.add(new Rival(c.pessoa(), de.get(sorte.nextInt(de.size()))));
			usadas.add(l.getLast().especie());
		}
		return l;
	}

	/** Clicaram num caixote. */
	static void clicou(ServerPlayer p, BlockPos palco) {
		final ServerLevel mundo = p.level();
		if (p.isSpectator() || !(mundo.getBlockEntity(palco) instanceof PalcoMemoria m))
			return;
		final Component nao = porQueNao(p, m.praca(), palco);
		if (nao != null)
			avisar(p, nao);
		else
			ServerPlayNetworking.send(p, new Abrir(palco, rivais(mundo, m.praca(), PalcoBlock.estilo(mundo, palco)).stream().map(Concurso::vista).toList()));
	}

	private static void inscrever(ServerPlayer p, BlockPos palco, UUID qual) {
		final ServerLevel mundo = p.level();
		if (!p.blockPosition().closerThan(palco, ALCANCE) || !(mundo.getBlockEntity(palco) instanceof PalcoMemoria m) || GerenciadorRinhas.emRinha(p) || !p.isAlive())
			return;
		if (CENAS.get(m.praca()) instanceof Concurso c && c.juiz() == p)
			return; // clicou de novo antes de a resposta chegar: o concurso dela já começou
		final Guardado quem = EquipeTreinador.de(p).equipe().stream().filter(g -> g.id().equals(qual)).findFirst().orElse(null);
		final Component nao = porQueNao(p, m.praca(), palco);
		if (nao != null || quem == null) {
			ServerPlayNetworking.send(p, Estado.FORA);
			if (nao != null)
				avisar(p, nao);
			return;
		}
		final String estilo = PalcoBlock.estilo(mundo, palco);
		CENAS.put(m.praca(), new Concurso(p, m.praca(), palco, estilo, quem, rivais(mundo, m.praca(), estilo)));
	}

	/** A vez desta pessoa nesta vila, hoje, já foi. */
	static void cantou(ServerPlayer p, BlockPos praca) {
		final long hoje = Dia.hoje(p.level());
		final Diario d = p.getAttachedOrElse(DIARIO, Diario.NENHUM);
		final List<BlockPos> l = new ArrayList<>(d.dia() == hoje ? d.largos() : List.of());
		if (!l.contains(praca))
			l.add(praca);
		p.setAttached(DIARIO, new Diario(hoje, List.copyOf(l)));
	}

	// ---------------------------------------------------------------- para as provas

	/** Só para o teste automático: todo fôlego de risco desafina, nenhum desafina, ou (null) é na sorte. */
	static @Nullable Boolean testeDesafina;
	/** Só para o teste automático: o que o povo pede em todas as rodadas (null = na sorte). */
	static CantoRegras.@Nullable Pedido testePedido;

	public static void testeSorte(@Nullable Boolean desafina, CantoRegras.@Nullable Pedido pedido) {
		testeDesafina = desafina;
		testePedido = pedido;
	}

	/** Só para o teste automático: como se ninguém tivesse cantado hoje. */
	public static void testeEsquecer(ServerLevel mundo) {
		esquecer();
		testeSorte(null, null);
		mundo.players().forEach(p -> {
			p.removeAttached(DIARIO);
			p.removeAttached(SOUBE);
		});
	}

	public static @Nullable Concurso testeCena(BlockPos praca) {
		return CENAS.get(praca);
	}
}
