package br.galetocraft.spawn;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CafeCoado;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.VassouraBlock;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Lugares.Terreno;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

/**
 * Encontros raros: as espécies que não chegam de visita (campo "encontro" do habitats.json). A cada minuto, para cada jogador
 * que está no bioma certo com o clima e o horário certos, há uma chance pequena de a espécie aparecer por perto; no máximo um
 * encontro ativo por jogador. Valem as mesmas regras das visitas: teto do mundo (0 = ninguém), surgimento de criaturas ligado
 * e longe de Rinha ({@link Visitas#recebe}). Quem é de cantar avisa que chegou ({@link CantoRaro}).
 * <p>
 * O Quetzalcocó (item H, 18/11/2026) é único no mundo: só na tempestade, só para quem tem galetos dos 6 elementos,
 * com aviso para todos; vai embora quando a tempestade passa e, capturado, não volta mais.
 */
public final class Encontros {
	private static final int INTERVALO = 1200;
	/** Marca do encontro único no mundo (sobrevive a fechar e abrir o jogo). */
	private static final String MARCA_UNICO = "galetocraft_encontro_unico";
	private static final Set<Elemento> SEIS = EnumSet.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO);

	/** Espécies únicas já capturadas neste mundo (guardado no mundo principal). */
	static final AttachmentType<List<String>> CAPTURADOS = AttachmentRegistry.create(GaletocraftMod.id("unicos_capturados"),
			b -> b.persistent(Codec.STRING.listOf()));
	/** A Lenda deste mundo já tem dono: cada jogador leva isto para as telas dele, que param de mandar procurar. */
	private static final AttachmentType<Boolean> TEM_DONO = AttachmentRegistry.create(GaletocraftMod.id("lenda_tem_dono"),
			b -> b.copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));

	/** Regra de um encontro: o habitat da espécie mais o que é só do encontro. */
	record Regra(EntityType<GaloEntity> tipo, HabitatGaletos.Habitat habitat, double chance, String clima, boolean naAgua, boolean unico,
			int exigeElementos) {}

	private static final List<Regra> REGRAS = new ArrayList<>();
	/** Jogador → o encontro que ele tem agora. */
	private static final Map<UUID, UUID> ATIVO = new HashMap<>();
	/** Os encontros únicos carregados agora (some quando a tempestade passa). */
	private static final Set<GaloEntity> UNICOS = new HashSet<>();
	/** Já apareceu um único nesta tempestade. */
	private static boolean unicoNestaTempestade;

	private Encontros() {}

	static void adicionar(EntityType<GaloEntity> tipo, HabitatGaletos.Habitat h, JsonObject e) {
		REGRAS.add(new Regra(tipo, h, e.get("chance_por_minuto").getAsDouble(), e.has("clima") ? e.get("clima").getAsString() : "qualquer",
				e.has("na_agua") && e.get("na_agua").getAsBoolean(), e.has("unico") && e.get("unico").getAsBoolean(),
				e.has("exige_elementos") ? e.get("exige_elementos").getAsInt() : 0));
	}

	static List<Regra> regras() {
		return List.copyOf(REGRAS);
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Encontros raros: {} espécies ({})", REGRAS.size(), CAPTURADOS.identifier());
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity g && g.getTags().contains(MARCA_UNICO))
				UNICOS.add(g);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> UNICOS.remove(e));
		ServerTickEvents.END_SERVER_TICK.register(Encontros::tick);
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> contarDono(conexao.getPlayer()));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ATIVO.clear();
			UNICOS.clear();
			unicoNestaTempestade = false;
		});
		// /galetos encontro <espécie>: chama um encontro para perto (teste e servidores)
		CommandRegistrationCallback.EVENT.register((comandos, registros, ambiente) -> comandos.register(
				Commands.literal("galetos").then(Commands.literal("encontro").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.argument("especie", StringArgumentType.word()).suggests((ctx, b) -> {
							REGRAS.forEach(r -> b.suggest(r.habitat().id()));
							return b.buildFuture();
						}).executes(ctx -> {
							final String id = StringArgumentType.getString(ctx, "especie");
							for (Regra r : REGRAS)
								if (r.habitat().id().equals(id)) {
									if (gerar(ctx.getSource().getPlayerOrException(), r) != null)
										return 1;
									ctx.getSource().sendFailure(Textos.t("encontro.sem_lugar"));
									return 0;
								}
							ctx.getSource().sendFailure(Textos.t("encontro.nao_aparece", id));
							return 0;
						})))));
	}

	private static void tick(MinecraftServer servidor) {
		if (servidor.getTickCount() % 100 == 0)
			despedidas(servidor);
		if (servidor.getTickCount() % INTERVALO != 0)
			return;
		for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
			sortear(p);
	}

	/**
	 * A tempestade passou, ou a espécie já tem dono: o encontro único vai embora. Nunca no meio de uma Rinha, e quem virou rival
	 * espera a revanche ({@link br.galetocraft.rival.Rivais} cuida do prazo). Um que ficou num pedaço descarregado pode voltar
	 * com outro já no mundo: dos repetidos fica um só.
	 */
	private static void despedidas(MinecraftServer servidor) {
		final boolean tempestade = servidor.overworld().isThundering();
		if (!tempestade)
			unicoNestaTempestade = false;
		final Set<EntityType<?>> vistos = new HashSet<>();
		final List<GaloEntity> todos = UNICOS.stream().filter(g -> !g.isRemoved()).sorted(java.util.Comparator
				.<GaloEntity>comparingInt(g -> g.emRinha() ? 0 : g.papel().rival() ? 1 : 2).thenComparingInt(g -> g.level().getNearestPlayer(g, 128) != null ? 0 : 1)).toList();
		for (GaloEntity g : todos) {
			final Especie esp = g.dadosEspecie();
			final boolean sobra = !vistos.add(g.getType()) || esp != null && jaCapturado(servidor, esp.id());
			if (g.emRinha() || g.preso() || !sobra && (tempestade || g.papel().rival()))
				continue;
			g.discard();
			if (!sobra)
				avisar(servidor, Textos.t("encontro.partiu", esp == null ? g.getName() : esp.nome()), ChatFormatting.GRAY);
		}
	}

	private static void sortear(ServerPlayer p) {
		if (!Visitas.recebe(p) || GerenciadorRinhas.emRinha(p))
			return;
		if (temEncontro(p))
			return;
		ATIVO.remove(p.getUUID());
		for (Regra r : REGRAS)
			if (vale(r, p) && p.getRandom().nextDouble() < chance(r, p) && chegar(p, r) != null)
				return;
	}

	/** Primeiro o lugar, depois a vaga: nenhuma visita vai embora por quem não tem onde aparecer. */
	static GaloEntity chegar(ServerPlayer p, Regra r) {
		final BlockPos onde = lugar(p, r);
		return onde != null && Visitas.abrirVaga(p) ? por(p, r, onde) : null;
	}

	/** Com Café Coado, os Encantados vêm em dobro também nos encontros. */
	static double chance(Regra r, ServerPlayer p) {
		return r.chance() * (Visitas.encantado(r.habitat().id()) ? CafeCoado.vezes(p) : 1);
	}

	/** O último encontro ainda está por aí. O que virou rival ou ganhou etiqueta de nome já é outra história: não segura os próximos. */
	static boolean temEncontro(ServerPlayer p) {
		final UUID ativo = ATIVO.get(p.getUUID());
		return ativo != null && ((ServerLevel) p.level()).getEntity(ativo) instanceof GaloEntity g && g.isAlive() && !g.papel().rival()
				&& (!g.isPersistenceRequired() || g.getTags().contains(MARCA_UNICO));
	}

	/** O lugar, o clima, o horário e o bando do jogador permitem este encontro agora. */
	static boolean vale(Regra r, ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		if (!HabitatGaletos.combina(mundo.getBiome(p.blockPosition()), r.habitat().biomas())
				|| !HabitatGaletos.horarioCerto(r.habitat().horario(), mundo))
			return false;
		final boolean clima = switch (r.clima()) {
			case "tempestade" -> mundo.isThundering();
			case "chuva" -> mundo.isRaining();
			case "limpo" -> !mundo.isRaining();
			default -> true;
		};
		if (!clima || r.unico() && (unicoNestaTempestade || jaCapturado(mundo.getServer(), r.habitat().id())
				|| UNICOS.stream().anyMatch(g -> g.getType() == r.tipo() && g.isAlive())))
			return false;
		return r.exigeElementos() <= 0 || elementosDoBando(p) >= r.exigeElementos();
	}

	/** Quantos dos 6 elementos o jogador tem entre o bando e o plantel. */
	static int elementosDoBando(ServerPlayer p) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Set<Elemento> tem = EnumSet.noneOf(Elemento.class);
		for (List<EquipeTreinador.Guardado> l : List.of(eq.equipe(), eq.reservas()))
			for (EquipeTreinador.Guardado g : l) {
				final Especie e = DadosGaletocraft.get().especie(g.especie());
				if (e != null)
					tem.addAll(e.elementos());
			}
		tem.retainAll(SEIS);
		return tem.size();
	}

	/** A espécie única já foi capturada por alguém neste mundo (não volta mais). */
	public static boolean jaCapturado(MinecraftServer s, String especie) {
		final List<String> l = s.overworld().getAttached(CAPTURADOS);
		return l != null && l.contains(especie);
	}

	/** Captura de uma espécie única: ela nunca mais aparece neste mundo. */
	public static void aoCapturar(ServerPlayer jogador, String especie) {
		for (Regra r : REGRAS)
			if (r.unico() && r.habitat().id().equals(especie)) {
				final MinecraftServer servidor = ((ServerLevel) jogador.level()).getServer();
				final Set<String> l = new java.util.TreeSet<>(servidor.overworld().getAttachedOrElse(CAPTURADOS, List.of()));
				l.add(especie);
				servidor.overworld().setAttached(CAPTURADOS, List.copyOf(l));
				servidor.getPlayerList().getPlayers().forEach(Encontros::contarDono);
			}
	}

	/** Conta a este jogador se a Lenda ainda está livre. */
	static void contarDono(ServerPlayer p) {
		final MinecraftServer servidor = ((ServerLevel) p.level()).getServer();
		p.setAttached(TEM_DONO, REGRAS.stream().anyMatch(r -> r.unico() && jaCapturado(servidor, r.habitat().id())) ? true : null);
	}

	/** A Lenda deste mundo já é de alguém, e por isso não aparece mais? O cliente também sabe. */
	public static boolean temDono(Player p) {
		return p.hasAttached(TEM_DONO);
	}

	/** Faz o encontro aparecer perto do jogador, haja vaga ou não. Devolve null se não achou lugar, ou se há uma vassoura por perto. */
	static GaloEntity gerar(ServerPlayer p, Regra r) {
		final BlockPos onde = lugar(p, r);
		return onde == null ? null : por(p, r, onde);
	}

	/** Um lugar a 12–24 blocos do jogador, longe de vassouras, ou null. */
	private static BlockPos lugar(ServerPlayer p, Regra r) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final Terreno terreno = r.naAgua() ? Terreno.AGUA : mundo.dimensionType().hasCeiling() ? Terreno.NIVEL : Terreno.SUPERFICIE;
		final BlockPos pos = Lugares.achar(p, new Lugares.Pedido(r.tipo(), 12, 24, terreno, r.habitat().ceuAberto(), 0));
		return pos == null || VassouraBlock.espanta(mundo, pos) ? null : pos;
	}

	/** Põe o encontro ali, cantando se for de cantar. */
	private static GaloEntity por(ServerPlayer p, Regra r, BlockPos pos) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final GaloEntity g = r.tipo().create(mundo, EntitySpawnReason.EVENT);
		if (g == null)
			return null;
		g.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getRandom().nextFloat() * 360f, 0);
		g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		if (r.unico()) {
			g.addTag(MARCA_UNICO);
			g.setPersistenceRequired();
		}
		if (!mundo.addFreshEntity(g))
			return null;
		if (r.unico()) {
			unicoNestaTempestade = true;
			avisar(mundo.getServer(), Textos.t("encontro.desceu", g.dadosEspecie().nome()), ChatFormatting.LIGHT_PURPLE);
		}
		if (CantoRaro.avisar(g))
			g.chegar(null, true);
		ATIVO.put(p.getUUID(), g.getUUID());
		GaletocraftMod.LOGGER.info("Encontro raro: {} perto de {}", r.habitat().id(), p.getName().getString());
		return g;
	}

	/** Todo mundo fica sabendo, e quem não viu a conversa acha nos recados. */
	private static void avisar(MinecraftServer s, MutableComponent texto, ChatFormatting cor) {
		s.getPlayerList().getPlayers().forEach(p -> Recados.avisar(p, Recados.Assunto.AVISO, texto, cor, false, null));
	}
}
