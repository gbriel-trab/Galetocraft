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
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Encontros raros: as espécies que não entram na lista de animais do bioma (campo "encontro" do habitats.json). A cada
 * minuto, para cada jogador que está no bioma certo com o clima e o horário certos, há uma chance pequena de a espécie
 * aparecer por perto; no máximo um encontro ativo por jogador.
 * <p>
 * O Quetzalcocó (item H, 18/11/2026) é único no mundo: só na tempestade, só para quem tem galetos dos 6 elementos,
 * nível 70, com aviso para todos; vai embora quando a tempestade passa e, capturado, não volta mais.
 */
public final class Encontros {
	private static final int INTERVALO = 1200;
	/** Marca do encontro único no mundo (sobrevive a fechar e abrir o jogo). */
	private static final String MARCA_UNICO = "galetocraft_encontro_unico";
	private static final Set<Elemento> SEIS = EnumSet.of(Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO);

	/** Espécies únicas já capturadas neste mundo (guardado no mundo principal). */
	private static final AttachmentType<List<String>> CAPTURADOS = AttachmentRegistry.create(GaletocraftMod.id("unicos_capturados"),
			b -> b.persistent(Codec.STRING.listOf()));

	/** Regra de um encontro: o habitat da espécie mais o que é só do encontro. */
	record Regra(EntityType<GaloEntity> tipo, HabitatGaletos.Habitat habitat, double chance, String clima, boolean naAgua, boolean unico,
			int nivel, int exigeElementos) {}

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
				e.has("nivel") ? e.get("nivel").getAsInt() : 0, e.has("exige_elementos") ? e.get("exige_elementos").getAsInt() : 0));
	}

	static List<Regra> regras() {
		return List.copyOf(REGRAS);
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Encontros raros: {} espécies ({})", REGRAS.size(), CAPTURADOS.identifier());
		ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e instanceof GaloEntity g && g.getTags().contains(MARCA_UNICO))
				UNICOS.add(g);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((e, mundo) -> UNICOS.remove(e));
		ServerTickEvents.END_SERVER_TICK.register(Encontros::tick);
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
									ctx.getSource().sendFailure(Component.literal("Não há lugar para o encontro aqui perto."));
									return 0;
								}
							ctx.getSource().sendFailure(Component.literal("Esta espécie não aparece em encontros: " + id));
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

	/** A tempestade passou: o encontro único vai embora (nunca no meio de uma Rinha). */
	private static void despedidas(MinecraftServer servidor) {
		if (servidor.overworld().isThundering())
			return;
		unicoNestaTempestade = false;
		for (GaloEntity g : List.copyOf(UNICOS)) {
			if (g.isRemoved() || g.emRinha())
				continue;
			final Especie esp = g.dadosEspecie();
			g.discard();
			avisar(servidor, "A tempestade passou e o " + (esp == null ? "visitante" : esp.nome()) + " partiu com os ventos.", ChatFormatting.GRAY);
		}
	}

	private static void sortear(ServerPlayer p) {
		if (p.isSpectator() || GerenciadorRinhas.emRinha(p))
			return;
		final ServerLevel mundo = (ServerLevel) p.level();
		final UUID ativo = ATIVO.get(p.getUUID());
		if (ativo != null && mundo.getEntity(ativo) instanceof GaloEntity g && g.isAlive())
			return;
		ATIVO.remove(p.getUUID());
		for (Regra r : REGRAS)
			if (vale(r, p) && p.getRandom().nextDouble() < r.chance() && gerar(p, r) != null)
				return;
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
		if (!clima || r.unico() && (unicoNestaTempestade || jaCapturado(mundo.getServer(), r.habitat().id())))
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

	private static boolean jaCapturado(MinecraftServer s, String especie) {
		final List<String> l = s.overworld().getAttached(CAPTURADOS);
		return l != null && l.contains(especie);
	}

	/** Captura de uma espécie única: ela nunca mais aparece neste mundo. */
	public static void aoCapturar(ServerPlayer jogador, String especie) {
		for (Regra r : REGRAS)
			if (r.unico() && r.habitat().id().equals(especie)) {
				final ServerLevel principal = ((ServerLevel) jogador.level()).getServer().overworld();
				final Set<String> l = new java.util.TreeSet<>(principal.getAttachedOrElse(CAPTURADOS, List.of()));
				l.add(especie);
				principal.setAttached(CAPTURADOS, List.copyOf(l));
			}
	}

	/** Faz o encontro aparecer a 12–24 blocos do jogador. Devolve null se não achou lugar. */
	static GaloEntity gerar(ServerPlayer p, Regra r) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final RandomSource rnd = p.getRandom();
		for (int tentativa = 0; tentativa < 24; tentativa++) {
			final double ang = rnd.nextDouble() * Math.PI * 2, longe = 12 + rnd.nextDouble() * 12;
			final int x = (int) Math.floor(p.getX() + Math.cos(ang) * longe), z = (int) Math.floor(p.getZ() + Math.sin(ang) * longe);
			if (!mundo.hasChunkAt(new BlockPos(x, p.getBlockY(), z)))
				continue;
			for (int y = p.getBlockY() + 12; y >= p.getBlockY() - 12; y--) {
				final BlockPos pos = new BlockPos(x, y, z);
				if (!lugar(mundo, pos, r))
					continue;
				final GaloEntity g = r.tipo().create(mundo, EntitySpawnReason.EVENT);
				if (g == null)
					return null;
				g.snapTo(x + 0.5, y, z + 0.5, rnd.nextFloat() * 360f, 0);
				g.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
				if (r.nivel() > 0)
					g.individuo().definirNivel(r.nivel());
				if (r.unico()) {
					g.addTag(MARCA_UNICO);
					g.setPersistenceRequired();
					unicoNestaTempestade = true;
					avisar(mundo.getServer(), "Os ventos se curvam: um " + g.dadosEspecie().nome() + " desceu com a tempestade!",
							ChatFormatting.LIGHT_PURPLE);
				}
				mundo.addFreshEntity(g);
				ATIVO.put(p.getUUID(), g.getUUID());
				GaletocraftMod.LOGGER.info("Encontro raro: {} perto de {}", r.habitat().id(), p.getName().getString());
				return g;
			}
		}
		return null;
	}

	/** Chão firme (ou a superfície da água) com espaço para o corpo inteiro. */
	private static boolean lugar(ServerLevel mundo, BlockPos pos, Regra r) {
		final BlockPos baixo = pos.below();
		final BlockState chao = mundo.getBlockState(baixo);
		if (r.naAgua() ? !mundo.getFluidState(baixo).is(FluidTags.WATER)
				: !chao.isFaceSturdy(mundo, baixo, Direction.UP) || chao.is(BlockTags.LEAVES))
			return false;
		return mundo.getFluidState(pos).isEmpty() && (!r.habitat().ceuAberto() || mundo.canSeeSky(pos))
				&& mundo.noCollision(r.tipo().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
	}

	private static void avisar(MinecraftServer s, String texto, ChatFormatting cor) {
		s.getPlayerList().broadcastSystemMessage(Component.literal(texto).withStyle(cor), false);
	}
}
