package br.galetocraft.estreia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Lugares;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Dupla;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Estreia no terreiro (ideia 1): escolhido o inicial, três Caipiras chegam ciscando perto do jogador, onde ele estiver, e o
 * mais atrevido desafia o galeto dele. A Rinha é uma só, ganhável, e a tela dela ensina uma coisa por vez. Vale uma vez por
 * jogador: acaba quando ele luta até o fim ou diz que já sabe jogar. Quem sai no meio encontra os três de novo na próxima
 * entrada. Eles são só daquele jogador, não são salvos no mundo e não contam como visita.
 */
public final class Estreia {
	/** Verdadeiro enquanto o jogador ainda não fez nem dispensou a estreia. Quem já tinha galeto antes dela não tem. */
	private static final AttachmentType<Boolean> PENDENTE = AttachmentRegistry.create(GaletocraftMod.id("estreia"),
			b -> b.persistent(Codec.BOOL).copyOnDeath());

	/** De quanto em quanto tempo procurar lugar, e quanto esperar os três virem andando antes de darem um pulo até ali. */
	private static final int DE_NOVO = 40, CAMINHO = 180;
	/** O canto do atrevido, antes de o convite aparecer. */
	private static final int CANTO = 34;
	/** A esta distância ele ainda desafia; mais longe, os três vão atrás do jogador; e além da última, se perdem dele. */
	private static final double ALCANCE = 9, LONGE = 32;
	/** Quanto os três esperam quem deixou o convite para depois, e de quanto em quanto tempo o lembram (tiques). */
	private static final int PACIENCIA = 6000, LEMBRAR = 1200;
	private static final double[] DISTANCIAS = { 5, 5.8, 4.4, 6.8, 8 };

	private enum Fase { VINDO, CANTANDO, ESPERANDO, RINHA, GRACA }

	/** Os três que vieram para um jogador; o primeiro é o atrevido. */
	private static final class Grupo {
		final List<GaloEntity> galetos;
		Vec3 palco;
		Fase fase = Fase.VINDO;
		int desde;

		Grupo(List<GaloEntity> galetos, Vec3 palco, int agora) {
			this.galetos = galetos;
			this.palco = palco;
			this.desde = agora;
		}

		GaloEntity atrevido() {
			return galetos.get(0);
		}

		void passar(Fase nova, int agora) {
			fase = nova;
			desde = agora;
		}
	}

	private static final Map<UUID, Grupo> GRUPOS = new HashMap<>();
	/** Quando tentar trazer os três para cada jogador (tique do servidor). */
	private static final Map<UUID, Integer> QUANDO = new HashMap<>();
	/**
	 * Quem deu as costas aos três: {desde quando, quando a barra o lembrou, 1 = fechou o convite}. A quem fechou, o convite não toma mais
	 * a tela nesta entrada, nem quando eles o perdem de vista e aparecem de novo mais adiante. Quem só saiu correndo, sem nunca ter visto
	 * a tela, é convidado de novo a cada encontro.
	 */
	private static final Map<UUID, int[]> DEPOIS = new HashMap<>();

	private Estreia() {}

	/** Servidor → cliente: o atrevido está desafiando (ou o convite acabou). */
	public record Convite(boolean aberto, String especie) implements CustomPacketPayload {
		public static final Type<Convite> TIPO = new Type<>(GaletocraftMod.id("estreia_convite"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Convite> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Convite::aberto,
				ByteBufCodecs.STRING_UTF8, Convite::especie, Convite::new);

		@Override
		public Type<Convite> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: aceitou o desafio, ou já sabe jogar. */
	public record Resposta(boolean aceita) implements CustomPacketPayload {
		public static final Type<Resposta> TIPO = new Type<>(GaletocraftMod.id("estreia_resposta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Resposta> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Resposta::aceita, Resposta::new);

		@Override
		public Type<Resposta> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: fechou o convite sem responder. */
	public record Depois() implements CustomPacketPayload {
		public static final Type<Depois> TIPO = new Type<>(GaletocraftMod.id("estreia_depois"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Depois> CODEC = StreamCodec.unit(new Depois());

		@Override
		public Type<Depois> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Convite.TIPO, Convite.CODEC);
		PayloadTypeRegistry.playC2S().register(Resposta.TIPO, Resposta.CODEC);
		PayloadTypeRegistry.playC2S().register(Depois.TIPO, Depois.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Resposta.TIPO, (r, ctx) -> {
			if (r.aceita())
				aceitar(ctx.player());
			else
				dispensar(ctx.player());
		});
		ServerPlayNetworking.registerGlobalReceiver(Depois.TIPO, (r, ctx) -> {
			// morrer também fecha a tela, e aí o convite volta sozinho
			if (ctx.player().isAlive())
				DEPOIS.put(ctx.player().getUUID(), new int[] { agora(ctx.player()), agora(ctx.player()), 1 });
		});
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> {
			if (pendente(conexao.getPlayer()))
				QUANDO.put(conexao.getPlayer().getUUID(), servidor.getTickCount() + Elenco.get().esperaEntrada());
		});
		ServerPlayerEvents.LEAVE.register(p -> {
			desfazer(p);
			QUANDO.remove(p.getUUID());
			DEPOIS.remove(p.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			GRUPOS.clear();
			QUANDO.clear();
			DEPOIS.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Estreia::tick);
		EventosRinha.TERMINOU.register(Estreia::terminou);
		// tocar num dos três abre o convite de novo
		UseEntityCallback.EVENT.register((jogador, mundo, mao, alvo, onde) -> {
			if (!(alvo instanceof GaloEntity g) || g.papel() != Papel.ESTREIA || jogador.isSpectator())
				return InteractionResult.PASS;
			if (jogador instanceof ServerPlayer p && GRUPOS.get(p.getUUID()) instanceof Grupo grupo && grupo.galetos.contains(g) && grupo.fase == Fase.ESPERANDO)
				convidar(p, grupo);
			return InteractionResult.SUCCESS;
		});
	}

	// ---------------------------------------------------------------- perguntas e respostas

	/** Este jogador ainda tem a estreia dele por fazer? */
	public static boolean pendente(ServerPlayer p) {
		return Boolean.TRUE.equals(p.getAttached(PENDENTE));
	}

	/** Os três estão com este jogador, ou a caminho? Quem fugiu deles só os vê na próxima entrada, e até lá os Mestres e os viajantes podem vir. */
	public static boolean porPerto(ServerPlayer p) {
		return GRUPOS.containsKey(p.getUUID()) || QUANDO.containsKey(p.getUUID());
	}

	/** Acabou de escolher o inicial: os três já vêm. */
	public static void comecar(ServerPlayer p) {
		p.setAttached(PENDENTE, true);
		DEPOIS.remove(p.getUUID());
		QUANDO.put(p.getUUID(), p.level().getServer().getTickCount() + Elenco.get().esperaEscolha());
	}

	/** Os três que estão no mundo por causa deste jogador (o atrevido primeiro). */
	public static List<GaloEntity> doJogador(ServerPlayer p) {
		final Grupo g = GRUPOS.get(p.getUUID());
		return g == null ? List.of() : List.copyOf(g.galetos);
	}

	/**
	 * A tecla de lançar num galeto da estreia: para o dono dela, é aceitar o desafio; os outros jogadores só ficam sabendo de
	 * quem é. Devolve true se era um deles.
	 */
	public static boolean lancarContra(ServerPlayer p, GaloEntity alvo) {
		if (alvo.papel() != Papel.ESTREIA)
			return false;
		final Grupo g = GRUPOS.get(p.getUUID());
		if (g == null || !g.galetos.contains(alvo))
			p.displayClientMessage(Textos.t("estreia.de_outro").withStyle(ChatFormatting.GRAY), true);
		else
			aceitar(p);
		return true;
	}

	/** Cansado, o Caipira da estreia é pego com certeza pela Pena. */
	public static boolean entregue(GaloEntity galeto, double vigor, double maximo) {
		return galeto.papel() == Papel.ESTREIA && vigor <= maximo * Elenco.get().cansado();
	}

	public static void aceitar(ServerPlayer p) {
		final Grupo g = GRUPOS.get(p.getUUID());
		if (g == null || g.fase != Fase.ESPERANDO && g.fase != Fase.CANTANDO || GerenciadorRinhas.emRinha(p) || !p.isAlive() || p.isSpectator())
			return;
		// ele luta diante do jogador: se a conversa ficou longe ou atrás de uma parede, vem até aqui
		if (!serve((ServerLevel) p.level(), p, g.atrevido().position(), true)) {
			final Vec3 perto = acharPalco(p);
			if (perto == null) {
				p.displayClientMessage(Textos.t("estreia.sem_espaco").withStyle(ChatFormatting.GRAY), true);
				return;
			}
			g.palco = perto;
			pular(g.atrevido(), perto);
		}
		if (GerenciadorRinhas.estrear(p, g.atrevido(), g.galetos.subList(1, g.galetos.size())))
			g.passar(Fase.RINHA, agora(p));
	}

	/** "Já sei jogar": os três vão embora e nunca mais aparecem. No meio da Rinha, só as dicas somem. */
	public static void dispensar(ServerPlayer p) {
		if (!pendente(p))
			return;
		p.removeAttached(PENDENTE);
		QUANDO.remove(p.getUUID());
		final Grupo g = GRUPOS.get(p.getUUID());
		if (g != null && g.fase != Fase.RINHA)
			irEmbora(p);
	}

	// ---------------------------------------------------------------- andamento

	private static int agora(ServerPlayer p) {
		return p.level().getServer().getTickCount();
	}

	private static void tick(MinecraftServer servidor) {
		if (QUANDO.isEmpty() && GRUPOS.isEmpty())
			return;
		final int agora = servidor.getTickCount();
		for (UUID id : List.copyOf(QUANDO.keySet())) {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(id);
			if (p == null || agora < QUANDO.get(id))
				continue;
			if (cansaram(id, agora) || podeReceber(p) && trazer(p, agora))
				QUANDO.remove(id);
			else
				QUANDO.put(id, agora + DE_NOVO);
		}
		for (UUID id : List.copyOf(GRUPOS.keySet())) {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(id);
			if (p != null)
				acompanhar(p, GRUPOS.get(id), agora);
		}
	}

	/** Deu as costas a eles há tempo demais? Enquanto os três estão por ali, nenhum Mestre nem viajante vem: eles desistem até a próxima entrada. */
	private static boolean cansaram(UUID id, int agora) {
		final int[] depois = DEPOIS.get(id);
		return depois != null && agora - depois[0] > PACIENCIA;
	}

	/** Para as cenas: como se ele tivesse fechado o convite tantos tiques antes. */
	public static void testeEsperou(ServerPlayer p, int tiques) {
		DEPOIS.get(p.getUUID())[0] -= tiques;
	}

	private static boolean podeReceber(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !p.isSleeping() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)
				&& !EquipeTreinador.de(p).equipe().isEmpty();
	}

	private static void acompanhar(ServerPlayer p, Grupo g, int agora) {
		if (g.fase == Fase.RINHA)
			return;
		if (g.fase == Fase.GRACA) {
			if (!GerenciadorRinhas.emCena(p))
				irEmbora(p);
			else if (agora - g.desde > 20 && (agora - g.desde) % 26 == 0)
				g.galetos.get(1 + (agora - g.desde) / 26 % 2).cantar();
			return;
		}
		// a quem ainda não fechou o convite eles não dão as costas de repente: a tela pode estar aberta
		if (cansaram(p.getUUID(), agora) && DEPOIS.get(p.getUUID())[2] == 1) {
			irEmbora(p);
			return;
		}
		// sumiram do mundo, ou o jogador foi longe demais (morreu, trocou de dimensão): tudo de novo daqui a pouco
		if (!p.isAlive() || g.galetos.stream().anyMatch(x -> !x.isAlive() || x.level() != p.level()) || g.atrevido().distanceTo(p) > LONGE) {
			if (p.isAlive())
				DEPOIS.putIfAbsent(p.getUUID(), new int[] { agora, agora, 0 });
			else
				DEPOIS.remove(p.getUUID());
			desfazer(p);
			QUANDO.put(p.getUUID(), agora + DE_NOVO);
			return;
		}
		final GaloEntity atrevido = g.atrevido();
		if (atrevido.isAssustado())
			return; // o jogador bateu nele: corre, e depois volta e canta de novo
		if (g.fase != Fase.VINDO)
			atrevido.getLookControl().setLookAt(p, 20, 20);
		switch (g.fase) {
			case VINDO -> {
				final boolean chegou = atrevido.position().distanceTo(g.palco) < 1.6 && atrevido.chegou();
				if (!chegou && agora - g.desde < CAMINHO)
					return;
				if (!chegou)
					pular(atrevido, g.palco);
				// quem ficou para trás, do outro lado de um barranco, também dá o pulo dele
				for (int i = 1; i < g.galetos.size(); i++) {
					if (g.galetos.get(i).position().distanceTo(g.palco) > 6)
						pular(g.galetos.get(i), aoLado(p, g.palco, i));
				}
				atrevido.sossegar();
				atrevido.setHomeTo(BlockPos.containing(g.palco), 1);
				encarar(atrevido, p);
				atrevido.cantar();
				g.passar(Fase.CANTANDO, agora);
			}
			case CANTANDO -> {
				if (agora - g.desde < CANTO)
					return;
				g.passar(Fase.ESPERANDO, agora);
				final int[] depois = DEPOIS.get(p.getUUID());
				if (depois == null || depois[2] == 0)
					convidar(p, g);
				else if (agora - depois[1] > LEMBRAR) {
					depois[1] = agora;
					p.displayClientMessage(Textos.t("estreia.depois", Component.keybind("key.galetocraft.lancar")), true);
				}
			}
			default -> {
				if (agora % 20 == 0 && atrevido.distanceTo(p) > ALCANCE)
					seguir(p, g, agora);
			}
		}
	}

	/** O jogador saiu andando: os três vão atrás dele e o atrevido canta de novo. */
	private static void seguir(ServerPlayer p, Grupo g, int agora) {
		final Vec3 perto = acharPalco(p);
		if (perto == null)
			return;
		g.palco = perto;
		for (int i = 0; i < g.galetos.size(); i++)
			mandar(g.galetos.get(i), i == 0 ? perto : aoLado(p, perto, i));
		g.passar(Fase.VINDO, agora);
	}

	private static void convidar(ServerPlayer p, Grupo g) {
		if (ServerPlayNetworking.canSend(p, Convite.TIPO))
			ServerPlayNetworking.send(p, new Convite(true, g.atrevido().especie()));
	}

	private static void terminou(EventosRinha.Resultado r) {
		final ServerPlayer p = r.jogador();
		final Grupo g = GRUPOS.get(p.getUUID());
		if (g == null || g.fase != Fase.RINHA)
			return;
		if (r.fim() == EventosRinha.Fim.FUGA || r.fim() == EventosRinha.Fim.INTERROMPIDA) {
			irEmbora(p); // sem luta até o fim, ela continua valendo para a próxima entrada
			return;
		}
		p.removeAttached(PENDENTE);
		if (r.fim() == EventosRinha.Fim.DERROTA) {
			// nem rival nem castigo: os três fazem graça e vão embora
			g.passar(Fase.GRACA, agora(p));
			p.displayClientMessage(Textos.t("estreia.perdeu").withStyle(ChatFormatting.YELLOW), false);
		} else
			irEmbora(p);
		// e agora? O Galetário responde, hoje e sempre. Só depois da cena do fim: nela, o que há para fazer é lançar a última Pena
		GerenciadorRinhas.dizer(p, Textos.t("agora.depois_da_estreia", Component.keybind("key.galetocraft.galetario")).withStyle(ChatFormatting.GRAY));
		final Dupla.Convite ajuda = Dupla.Convite.de(p);
		if (ajuda != null)
			GerenciadorRinhas.dizer(p, Textos.t("agora.ajuda.estreia", ajuda.frase(), Apelidos.nome(ajuda.quem())).withStyle(ChatFormatting.GRAY));
	}

	// ---------------------------------------------------------------- vir e ir

	private static boolean trazer(ServerPlayer p, int agora) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Vec3 palco = acharPalco(p);
		if (palco == null || rinhaPerto(p, palco))
			return false;
		final EquipeTreinador.Guardado meu = EquipeTreinador.de(p).equipe().get(0);
		final List<GaloEntity> galetos = new ArrayList<>();
		for (Especie e : Elenco.get().sortear(meu.especie(), p.getRandom())) {
			final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(e.id()));
			if (!(tipo.create(mundo, EntitySpawnReason.MOB_SUMMONED) instanceof GaloEntity g))
				return false;
			final int i = galetos.size();
			final Vec3 fica = i == 0 ? palco : aoLado(p, palco, i);
			// de um canto por ali; se não há por onde vir andando, já nasce no lugar dele
			final BlockPos de = Lugares.achar(p, new Lugares.Pedido(tipo, 8, 13, Lugares.Terreno.NIVEL, false, 0));
			final Vec3 nasce = de == null ? fica : Vec3.atBottomCenterOf(de);
			g.definirIndividuo(Individuo.novo(e, p.getRandom(), Elenco.nivel(meu.individuo().nivel())));
			g.definirPapel(Papel.ESTREIA);
			g.setInvulnerable(true);
			g.snapTo(nasce.x, nasce.y, nasce.z, 0, 0);
			encarar(g, p);
			mundo.addFreshEntity(g);
			mandar(g, fica);
			galetos.add(g);
		}
		GRUPOS.put(p.getUUID(), new Grupo(galetos, palco, agora));
		return true;
	}

	private static void mandar(GaloEntity g, Vec3 onde) {
		g.clearHome();
		g.setHomeTo(BlockPos.containing(onde), 3);
		g.chegar(onde, false);
	}

	/** Lugar de quem só veio olhar: um passo atrás do atrevido, um de cada lado; onde não há chão, mais juntinho dele. */
	private static Vec3 aoLado(ServerPlayer p, Vec3 palco, int i) {
		final Vec3 frente = p.position().subtract(palco).multiply(1, 0, 1).normalize(), lado = new Vec3(-frente.z, 0, frente.x).scale(i == 1 ? 1 : -1);
		for (double[] v : new double[][] { { 1.3, 2 }, { 0, 1.6 }, { 1.6, 0.8 }, { 2.6, 0.4 }, { 0, 0.9 } }) {
			final Vec3 aqui = palco.subtract(frente.scale(v[0])).add(lado.scale(v[1]));
			if (chao((ServerLevel) p.level(), aqui))
				return aqui;
		}
		return palco;
	}

	/** Não achou caminho: um pulo, uma poeira, e ele já está lá. */
	private static void pular(GaloEntity g, Vec3 onde) {
		final ServerLevel mundo = (ServerLevel) g.level();
		mundo.sendParticles(ParticleTypes.POOF, g.getX(), g.getY(0.5), g.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
		g.getNavigation().stop();
		g.teleportTo(onde.x, onde.y, onde.z);
		mundo.sendParticles(ParticleTypes.CLOUD, onde.x, onde.y + 0.4, onde.z, 10, 0.3, 0.3, 0.3, 0.02);
	}

	private static void encarar(GaloEntity g, ServerPlayer p) {
		g.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
		g.setXRot(0);
		g.setYBodyRot(g.getYRot());
	}

	/** Os três saem correndo; o convite se fecha. */
	private static void irEmbora(ServerPlayer p) {
		final Grupo g = GRUPOS.remove(p.getUUID());
		if (g == null)
			return;
		for (GaloEntity x : g.galetos)
			if (x.isAlive() && x.papel() == Papel.ESTREIA) {
				x.setNoAi(false);
				x.clearHome();
				x.irEmbora();
			}
		fecharConvite(p);
	}

	/** Somem agora, sem despedida (o jogador saiu ou está longe). */
	private static void desfazer(ServerPlayer p) {
		final Grupo g = GRUPOS.remove(p.getUUID());
		if (g == null)
			return;
		for (GaloEntity x : g.galetos)
			if (!x.isRemoved())
				x.discard();
		fecharConvite(p);
	}

	private static void fecharConvite(ServerPlayer p) {
		if (p.connection != null && !p.hasDisconnected() && ServerPlayNetworking.canSend(p, Convite.TIPO))
			ServerPlayNetworking.send(p, new Convite(false, ""));
	}

	// ---------------------------------------------------------------- lugar

	/** Alguém por perto está em Rinha? A arena dos dois não cabe com a dele. */
	private static boolean rinhaPerto(ServerPlayer p, Vec3 onde) {
		return ((ServerLevel) p.level()).players().stream().anyMatch(o -> o != p && o.position().closerThan(onde, Lugares.LONGE_DA_RINHA)
				&& (GerenciadorRinhas.emRinha(o) || GerenciadorRinhas.emCena(o)));
	}

	/**
	 * Onde o atrevido fica para desafiar: poucos passos à frente do jogador, com chão firme e à vista, e de preferência com
	 * espaço para o galeto dele pousar ao lado. Serve no campo, na caverna e na beira da água. Null se não há.
	 */
	static Vec3 acharPalco(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		for (boolean comPouso : new boolean[] { true, false })
			for (double longe : DISTANCIAS)
				for (int i = 0; i < 16; i++) {
					// da frente para as costas, um lado de cada vez
					final double giro = Math.toRadians(p.getYRot() + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 22.5);
					final double x = Mth.floor(p.getX() - Math.sin(giro) * longe) + 0.5, z = Mth.floor(p.getZ() + Math.cos(giro) * longe) + 0.5;
					for (int dy : new int[] { 0, 1, -1, 2, -2, 3, -3 }) {
						final Vec3 v = new Vec3(x, p.getBlockY() + dy, z);
						if (serve(mundo, p, v, comPouso))
							return v;
					}
				}
		return null;
	}

	private static boolean serve(ServerLevel mundo, ServerPlayer p, Vec3 v, boolean comPouso) {
		final double longe = v.distanceTo(p.position());
		if (longe < 3.2 || longe > ALCANCE || !chao(mundo, v) || mundo.clip(new ClipContext(p.getEyePosition(), v.add(0, 0.9, 0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS)
			return false;
		return !comPouso || chao(mundo, GerenciadorRinhas.pouso(p.getEyePosition(), v, 0.7));
	}

	/** Há chão firme ali, sem água, e cabe um galeto. */
	private static boolean chao(ServerLevel mundo, Vec3 v) {
		final BlockPos pes = BlockPos.containing(v);
		return mundo.isPositionEntityTicking(pes) && mundo.getWorldBorder().isWithinBounds(pes)
				&& mundo.getBlockState(pes.below()).isFaceSturdy(mundo, pes.below(), Direction.UP) && mundo.getFluidState(pes).isEmpty()
				&& mundo.noCollision(AABB.ofSize(new Vec3(v.x, pes.getY() + 0.85, v.z), 0.9, 1.6, 0.9));
	}
}
