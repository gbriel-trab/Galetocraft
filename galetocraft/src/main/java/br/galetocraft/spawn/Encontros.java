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
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.VassouraBlock;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.Lugares.Terreno;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * Encontros raros: as espécies que não chegam de visita (campo "encontro" do habitats.json). A cada minuto, para cada jogador
 * que está no bioma certo com o clima e o horário certos, há uma chance pequena de a espécie aparecer por perto; no máximo um
 * encontro ativo por jogador. Valem as mesmas regras das visitas: teto do mundo (0 = ninguém), surgimento de criaturas ligado
 * e longe de Rinha ({@link Visitas#recebe}). Quem é de cantar avisa que chegou ({@link CantoRaro}).
 * <p>
 * A Lenda (pedido de 25/12/2026) é uma aparição raríssima, e não tem limite de quantidade: só na tempestade, só para quem tem
 * galetos dos 6 elementos, uma de cada vez no mundo e uma por tempestade, com aviso para todos. Ela espera pelo menos
 * {@link #ESPERA}, mesmo que o céu limpe antes, e só aceita a Pena depois de vencida.
 * <p>
 * O Wukocó é a Lenda que vem quando a tempestade vai embora: de cada dez que terminam de dia, uma o faz descer, na frente do
 * primeiro que estiver no lugar dele com um galeto de nível 50 nos cinco minutos seguintes.
 * <p>
 * O Nidhárok não depende do céu: mora no Nether e sai do chão, também só para quem tem um galeto de nível 50.
 */
public final class Encontros {
	private static final int INTERVALO = 1200;
	/** O menor tempo que a Lenda fica, em ticks: cinco minutos. Um amigo que dorme e acaba com a tempestade não a manda embora na hora. */
	static final int ESPERA = 6000;
	/** Marca da Lenda que desceu (sobrevive a fechar e abrir o jogo). */
	private static final String MARCA_UNICO = "galetocraft_encontro_unico";
	private static final Set<Elemento> SEIS = EnumSet.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO);

	/** Até a 0.4.0 a Lenda capturada não voltava mais. Ninguém lê isto: fica para o mundo daquele tempo abrir sem reclamar. */
	private static final AttachmentType<List<String>> CAPTURADOS = AttachmentRegistry.create(GaletocraftMod.id("unicos_capturados"),
			b -> b.persistent(Codec.STRING.listOf()));

	/** O clima de quem vem depois da tempestade. */
	private static final String FIM_DA_TEMPESTADE = "fim_da_tempestade";

	/** Regra de um encontro: o habitat da espécie mais o que é só do encontro. A chance é por minuto, ou por tempestade que termina. */
	record Regra(EntityType<GaloEntity> tipo, HabitatGaletos.Habitat habitat, double chance, String clima, boolean naAgua, boolean unico,
			int exigeElementos, int exigeNivel) {
		boolean depoisDaTempestade() {
			return FIM_DA_TEMPESTADE.equals(clima);
		}

		/** Vem com a tempestade e vai embora com ela. */
		boolean daTempestade() {
			return "tempestade".equals(clima);
		}

		/** Como os recados da Lenda contam a chegada e a partida dela: com a tempestade (vazio), na nuvem, ou saindo do chão. */
		String jeito() {
			return depoisDaTempestade() ? ".nuvem" : daTempestade() ? "" : ".abismo";
		}
	}

	private static final List<Regra> REGRAS = new ArrayList<>();
	/** Jogador → o encontro que ele tem agora. */
	private static final Map<UUID, UUID> ATIVO = new HashMap<>();
	/** As Lendas carregadas agora, e a hora do mundo até a qual cada uma espera (quem voltou de um mundo fechado espera de novo). */
	private static final Map<GaloEntity, Long> UNICOS = new HashMap<>();
	/** Já desceu uma nesta tempestade. */
	private static boolean unicoNestaTempestade;
	/** Uma tempestade ainda não terminou de passar; e quem o fim da última chamou, até que hora do mundo ele ainda desce. */
	private static boolean tempestadePassando;
	static final Map<Regra, Long> CHAMADOS = new HashMap<>();

	private Encontros() {}

	static void adicionar(EntityType<GaloEntity> tipo, HabitatGaletos.Habitat h, JsonObject e) {
		REGRAS.add(new Regra(tipo, h, e.get(e.has("chance_por_minuto") ? "chance_por_minuto" : "chance_por_tempestade").getAsDouble(), e.has("clima") ? e.get("clima").getAsString() : "qualquer",
				e.has("na_agua") && e.get("na_agua").getAsBoolean(), e.has("unico") && e.get("unico").getAsBoolean(),
				e.has("exige_elementos") ? e.get("exige_elementos").getAsInt() : 0, e.has("exige_nivel") ? e.get("exige_nivel").getAsInt() : 0));
	}

	static List<Regra> regras() {
		return List.copyOf(REGRAS);
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Encontros raros: {} espécies ({})", REGRAS.size(), CAPTURADOS.identifier());
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity g && g.getTags().contains(MARCA_UNICO))
				UNICOS.put(g, mundo.getGameTime() + ESPERA);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> UNICOS.remove(e));
		ServerTickEvents.END_SERVER_TICK.register(Encontros::tick);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			ATIVO.clear();
			UNICOS.clear();
			CHAMADOS.clear();
			unicoNestaTempestade = tempestadePassando = false;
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
		if (servidor.getTickCount() % 100 == 0) {
			despedidas(servidor);
			depoisDaTempestade(servidor);
		}
		if (servidor.getTickCount() % INTERVALO != 0)
			return;
		for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
			sortear(p);
	}

	/** O céu abriu: sorteia quem desce agora. Quem foi chamado aparece para o primeiro que estiver no lugar dele, até o prazo acabar. */
	static void depoisDaTempestade(MinecraftServer servidor) {
		final ServerLevel mundo = servidor.overworld();
		if (mundo.isThundering()) {
			tempestadePassando = true;
			CHAMADOS.clear();
		} else if (tempestadePassando && !mundo.isRaining()) {
			tempestadePassando = false;
			for (Regra r : REGRAS)
				if (r.depoisDaTempestade() && HabitatGaletos.horarioCerto(r.habitat().horario(), mundo) && mundo.getRandom().nextDouble() < r.chance())
					CHAMADOS.put(r, mundo.getGameTime() + ESPERA);
		}
		CHAMADOS.values().removeIf(ate -> mundo.getGameTime() > ate);
		for (Regra r : List.copyOf(CHAMADOS.keySet()))
			for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
				if (livre(p) && vale(r, p) && chegar(p, r) != null) {
					CHAMADOS.remove(r);
					break;
				}
	}

	/** Este jogador pode receber um encontro agora: está onde visita chega, fora de Rinha e sem outro encontro por perto. */
	private static boolean livre(ServerPlayer p) {
		return Visitas.recebe(p) && !GerenciadorRinhas.emRinha(p) && !temEncontro(p);
	}

	/**
	 * A tempestade passou e ela já esperou o que tinha de esperar: a Lenda vai embora. Nunca no meio de uma Rinha, e a que virou
	 * rival no tempo da 0.4.0 espera a revanche ({@link br.galetocraft.rival.Rivais} cuida do prazo). Uma que ficou num pedaço
	 * descarregado pode voltar com outra já no mundo: das repetidas fica uma só.
	 */
	private static void despedidas(MinecraftServer servidor) {
		final boolean tempestade = servidor.overworld().isThundering();
		if (!tempestade)
			unicoNestaTempestade = false;
		final Set<EntityType<?>> vistos = new HashSet<>();
		final List<GaloEntity> todos = UNICOS.keySet().stream().filter(g -> !g.isRemoved()).sorted(java.util.Comparator
				.<GaloEntity>comparingInt(g -> g.emRinha() ? 0 : g.papel().rival() ? 1 : 2).thenComparingInt(g -> g.level().getNearestPlayer(g, 128) != null ? 0 : 1)).toList();
		for (GaloEntity g : todos) {
			final Especie esp = g.dadosEspecie();
			final boolean sobra = !vistos.add(g.getType());
			final Regra regra = esp == null ? null : REGRAS.stream().filter(r -> r.habitat().id().equals(esp.id())).findFirst().orElse(null);
			if (g.emRinha() || g.preso() || !sobra && (tempestade && (regra == null || regra.daTempestade()) || g.papel().rival() || g.level().getGameTime() < UNICOS.get(g)))
				continue;
			g.discard();
			if (!sobra)
				avisar(servidor, Textos.t("encontro.partiu" + (regra == null ? "" : regra.jeito()), esp == null ? g.getName() : esp.nome()), ChatFormatting.GRAY);
		}
	}

	private static void sortear(ServerPlayer p) {
		if (!livre(p))
			return;
		ATIVO.remove(p.getUUID());
		for (Regra r : REGRAS)
			if (!r.depoisDaTempestade() && vale(r, p) && p.getRandom().nextDouble() < chance(r, p) && chegar(p, r) != null)
				return;
	}

	/** Primeiro o lugar, depois a vaga: nenhuma visita vai embora por quem não tem onde aparecer. */
	static GaloEntity chegar(ServerPlayer p, Regra r) {
		final BlockPos onde = lugar(p, r);
		return onde != null && Visitas.abrirVaga(p) ? por(p, r, onde) : null;
	}

	/** Na lua cheia, os da noite vêm em dobro. */
	static double chance(Regra r, ServerPlayer p) {
		return r.chance() * LuaCheia.vezes((ServerLevel) p.level(), r.habitat().id());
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
			case "limpo", FIM_DA_TEMPESTADE -> !mundo.isRaining();
			default -> true;
		};
		if (!clima || r.unico() && (unicoNestaTempestade && r.daTempestade() || UNICOS.keySet().stream().anyMatch(g -> g.getType() == r.tipo() && g.isAlive())))
			return false;
		return (r.exigeElementos() <= 0 || elementosDoBando(p) >= r.exigeElementos()) && (r.exigeNivel() <= 0 || maiorNivel(p) >= r.exigeNivel());
	}

	/** O nível do galeto mais forte do jogador, entre o bando e o plantel. */
	private static int maiorNivel(ServerPlayer p) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		return java.util.stream.Stream.concat(eq.equipe().stream(), eq.reservas().stream()).mapToInt(g -> g.individuo().nivel()).max().orElse(0);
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
			unicoNestaTempestade |= r.daTempestade();
			desceu(g, r.jeito());
		}
		if (CantoRaro.avisar(g))
			g.chegar(null, true);
		ATIVO.put(p.getUUID(), g.getUUID());
		GaletocraftMod.LOGGER.info("Encontro raro: {} perto de {}", r.habitat().id(), p.getName().getString());
		return g;
	}

	/** A Lenda desceu: todos ficam sabendo na conversa, e quem está no mesmo mundo, também para que lado. */
	private static void desceu(GaloEntity g, String como) {
		final String nome = g.dadosEspecie().nome();
		for (ServerPlayer p : ((ServerLevel) g.level()).getServer().getPlayerList().getPlayers())
			Recados.avisar(p, Recados.Assunto.AVISO, p.level() == g.level() ? Textos.t("encontro.desceu.rumo" + como, nome, Rumo.nome(p.position(), g.blockPosition()))
					: Textos.t("encontro.desceu" + como, nome), ChatFormatting.LIGHT_PURPLE, false, null);
	}

	/** Só para o teste automático: como se ela já tivesse esperado os cinco minutos. */
	static void testeEsperou() {
		UNICOS.replaceAll((g, ate) -> 0L);
	}

	/** Todo mundo fica sabendo, e quem não viu a conversa acha nos recados. */
	private static void avisar(MinecraftServer s, MutableComponent texto, ChatFormatting cor) {
		s.getPlayerList().getPlayers().forEach(p -> Recados.avisar(p, Recados.Assunto.AVISO, texto, cor, false, null));
	}
}
