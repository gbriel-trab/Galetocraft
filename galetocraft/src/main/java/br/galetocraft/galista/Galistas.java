package br.galetocraft.galista;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.chefe.VelhoDoFim;
import br.galetocraft.desafio.Roda;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galista.GalistaEntity.Fala;
import br.galetocraft.galista.GalistaEntity.Momento;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.passagem.Passagem;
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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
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
			.<GalistaEntity>of(GalistaEntity::new, MobCategory.MISC).sized(PovoEntity.LARGO, PovoEntity.ALTO).fireImmune().noSave().noSummon().noLootTable().clientTrackingRange(10));

	/** O último dia do jogo em que veio um galista para este jogador. */
	private static final AttachmentType<Long> DIA = AttachmentRegistry.create(GaletocraftMod.id("galista_dia"),
			b -> b.persistent(Codec.LONG).copyOnDeath());

	/** Os galistas que estão no mundo agora. */
	private static final Set<GalistaEntity> ATIVOS = new HashSet<>();
	/** Quem um galista já decidiu visitar, mas de onde não havia como chegar sem ser visto: tenta de novo na próxima vez. */
	private static final Set<UUID> A_VISITAR = new HashSet<>();
	/** Quem já viu cada um deles: só então ele entra no mapa. */
	private static final Map<GalistaEntity, Set<UUID>> VISTOS = new HashMap<>();
	/** Galetos de um galista que sumiu, apagados no fim do tick (fora de qualquer percurso das entidades). */
	private static final List<GaloEntity> SOBRAS = new ArrayList<>();

	/** De até onde daria para vê-lo surgir, com os galetos grandes dele. */
	private static final double VISTA = 96;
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
		public static final StreamCodec<ByteBuf, Galeto> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Galeto::especie, ByteBufCodecs.VAR_INT,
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
			for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
				if (Estrada.vez(p, DadosGalista.get().intervalo()) && podeReceber(p) && (A_VISITAR.contains(p.getUUID()) || p.getRandom().nextDouble() < DadosGalista.get().chance())) {
					if (trazer(p) == null)
						A_VISITAR.add(p.getUUID());
					else
						A_VISITAR.remove(p.getUUID());
				}
		});
		ServerPlayerEvents.LEAVE.register(p -> A_VISITAR.remove(p.getUUID()));
		Lugares.fonte(Galistas::noMapa);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ATIVOS.clear();
			A_VISITAR.clear();
			VISTOS.clear();
			SOBRAS.clear();
		});
	}

	// ---------------------------------------------------------------- quando ele vem

	/** A hora, o lugar e o que o jogador está fazendo deixam um galista chegar agora. */
	static boolean podeReceber(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final DadosGalista d = DadosGalista.get();
		final long hora = mundo.getDayTime() % 24000;
		return hora >= d.horaMin() && hora <= d.horaMax() && Estrada.recebe(p) && p.getAttachedOrElse(DIA, -1L) != Dia.hoje(mundo)
				// a Noite dos Mestres ainda não acabou: a roda é deles
				&& !NoiteDosMestres.perto(mundo, p.position(), d.raio())
				// dois contra um não é Rinha justa
				&& EquipeTreinador.de(p).equipe().size() >= TimeGalista.QUANTOS
				&& ATIVOS.stream().noneMatch(g -> g.level() == mundo && g.distanceTo(p) < d.raio())
				// um de cada vez: o mascate está chegando
				&& !Passagem.chegando(mundo, p.position(), d.raio());
	}

	/** Há um galista por ali, chegando ou à espera da resposta? */
	public static boolean porPerto(ServerLevel mundo, Vec3 onde, double raio) {
		return ATIVOS.stream().anyMatch(g -> g.level() == mundo && g.momento() != Momento.PARTINDO && g.position().closerThan(onde, raio));
	}

	/** Sorteia quem vem e com que galetos, acha um lugar de onde dá para chegar a pé e põe todo mundo na estrada. */
	static GalistaEntity trazer(ServerPlayer p) {
		final RandomSource rnd = p.getRandom();
		final DadosGalista d = DadosGalista.get();
		final DadosGalista.Pessoa conhecido = Aprendizes.naEstrada(p, rnd);
		return chegar(p, conhecido != null ? conhecido : d.quemVem(Povos.todos(), rnd), TimeGalista.sortear(Escolhido.time(p), d, rnd), null);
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
		final DadosGalista d = DadosGalista.get();
		final Estrada.Vinda vinda = de == null ? Estrada.achar(g, p, d.perto(), d.longe(), VISTA) : new Estrada.Vinda(de, Estrada.daqui(g, de, p.position()), p.position());
		if (vinda == null || vinda.caminho() == null)
			return null;
		g.vir(p, vinda);
		mundo.addFreshEntity(g);
		g.chamarCompanhia();
		ATIVOS.add(g);
		p.setAttached(DIA, Dia.hoje(mundo));
		GaletocraftMod.LOGGER.debug("Galista {} a caminho de {}", g.nome(), p.getName().getString());
		return g;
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
				.com(g).comandadoPor(Comandante.comPlumas(Plumas.quantas(p)))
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
		if (r.venceu())
			Rasgado.doGalista(p, g.nome());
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
			case VITORIA -> {
				final Component boato = VelhoDoFim.cochicho(p, VelhoDoFim.GALISTA);
				if (boato == null)
					g.conversar(frase("galista.perdeu.", PERDEU, p), segredo);
				else
					g.conversar(frase("galista.perdeu.", PERDEU, p), segredo, new Fala(boato, null));
			}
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
		final Component pista = Pistas.contar(p, quem, false);
		if (pista == null) {
			// o livro está completo: em vez do segredo, um punhado de quirera
			p.getInventory().placeItemBackInInventory(new ItemStack(ModItens.QUIRERA, QUIRERA));
			return new Fala(Textos.t("galista.sabe_tudo"), null);
		}
		Recados.guardar(p, Recados.Assunto.GALISTA, pista, null);
		return new Fala(pista, Textos.t("galista.guardada", Component.keybind("key.galetocraft.galetario")).withStyle(ChatFormatting.GRAY));
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: este galista vem agora, deste lugar (null = de onde o jogo escolher), sem olhar hora nem dia. */
	public static GalistaEntity testeChegar(ServerPlayer p, DadosGalista.Pessoa pessoa, List<EquipeTreinador.Guardado> time, Vec3 de) {
		return chegar(p, pessoa, time, de);
	}

	/** Só para o teste automático: uma tentativa como as do jogo, sem o sorteio da chance. null = agora ele não vem. */
	public static GalistaEntity testeTentar(ServerPlayer p) {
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
