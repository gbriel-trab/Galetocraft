package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.GaloEntity.FeitoCasa;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Dia;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * As casas que vieram da mata morar na beira de uma vila: uma em cada vila, no chão plano mais perto do largo, virada para ele. Acendem a
 * janela toda noite, e quem passa por perto ganha uma piscada.
 */
final class CasasNasVilas {
	/** O texto do corpo das que moram em vila. */
	static final String QUEM = CasaDaMata.TIPO + ":vila";
	/** A que distância ela repara em quem passa, e quantos ticks dura a piscada. */
	private static final double REPARA = 9;
	private static final int PISCA = 20;
	/** Sem chão que sirva, espera tantos ticks antes de procurar de novo. */
	private static final int OUTRA_VEZ = 600;

	/**
	 * Uma casa que mora numa vila.
	 *
	 * @param lugar onde ela fica em pé; vazio enquanto ninguém chegou perto da vila depois que ela se mudou
	 */
	record Moradora(BlockPos praca, Optional<BlockPos> lugar, Individuo ela) {
		static final Codec<Moradora> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("praca").forGetter(Moradora::praca),
				BlockPos.CODEC.optionalFieldOf("lugar").forGetter(Moradora::lugar), Individuo.CODEC.fieldOf("ela").forGetter(Moradora::ela)).apply(i, Moradora::new));
	}

	/** No mundo principal: só nele há vilas. */
	private static final AttachmentType<List<Moradora>> TODAS = AttachmentRegistry.create(GaletocraftMod.id("casas_nas_vilas"), b -> b.persistent(Moradora.CODEC.listOf()));

	private static final Map<BlockPos, Presenca> CORPOS = new HashMap<>();
	/** Até que tick cada uma está piscando, a quem ela já deu bom-dia, e desde quando não vale a pena procurar chão. */
	private static final Map<BlockPos, Integer> PISCANDO = new HashMap<>(), TENTAR = new HashMap<>();
	private static final Map<UUID, Map<BlockPos, Long>> VIU = new HashMap<>();

	private CasasNasVilas() {}

	static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(CasasNasVilas::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> List.of(CORPOS, PISCANDO, TENTAR, VIU).forEach(Map::clear));
	}

	private static List<Moradora> todas(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(TODAS, List.of());
	}

	/** A vila que esta pessoa conhece, a mais perto daqui, que ainda não tem uma casa dessas; null se não há. */
	static @Nullable Vila ondeCabe(ServerPlayer p, BlockPos daqui) {
		final ServerLevel mundo = p.level().getServer().overworld();
		final List<BlockPos> ocupadas = todas(mundo).stream().map(Moradora::praca).toList();
		return Vilas.conhecidas(p, mundo).stream().filter(v -> !ocupadas.contains(v.praca())).min(Comparator.comparingDouble(v -> v.praca().distSqr(daqui))).orElse(null);
	}

	/** Ela vai morar ali. */
	static void receber(ServerPlayer p, Vila vila, Individuo ela) {
		final ServerLevel mundo = p.level().getServer().overworld();
		final List<Moradora> l = new ArrayList<>(todas(mundo));
		l.add(new Moradora(vila.praca(), Optional.empty(), ela));
		mundo.setAttached(TODAS, List.copyOf(l));
		Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("casa.foi_morar", vila.nome()), ChatFormatting.GOLD, false, vila.praca());
	}

	// ---------------------------------------------------------------- na vila

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		final int agora = s.getTickCount();
		if (agora % 4 == 0)
			PISCANDO.entrySet().removeIf(e -> {
				final Presenca corpo = CORPOS.get(e.getKey());
				final GaloEntity g = corpo == null ? null : corpo.corpo();
				if (g == null)
					return true;
				final boolean acabou = agora >= e.getValue(), acesa = CasaDaMata.noite(mundo) ^ (!acabou && agora / 4 % 2 == 0);
				g.sentarFeitoCasa(acesa ? FeitoCasa.ACESA : FeitoCasa.APAGADA);
				return acabou;
			});
		if (agora % 20 == 0)
			todas(mundo).forEach(m -> olhar(mundo, m, agora));
	}

	private static void olhar(ServerLevel mundo, Moradora m, int agora) {
		if (mundo.players().stream().noneMatch(p -> Math.hypot(p.getX() - m.praca().getX(), p.getZ() - m.praca().getZ()) < 200))
			return;
		final BlockPos onde = m.lugar().orElseGet(() -> escolher(mundo, m, agora));
		if (onde == null)
			return;
		final GaloEntity g = CORPOS.computeIfAbsent(m.praca(), k -> new Presenca()).olhar(mundo, Vec3.atBottomCenterOf(onde),
				() -> ChefesNoMundo.nascer(mundo, QUEM, CasaRegras.ESPECIE, m.ela(), Vec3.atBottomCenterOf(onde), Estrada.giro(Vec3.atBottomCenterOf(onde), Vec3.atBottomCenterOf(m.praca())), 1, 0));
		if (g == null || PISCANDO.containsKey(m.praca()))
			return;
		g.sentarFeitoCasa(CasaDaMata.noite(mundo) ? FeitoCasa.ACESA : FeitoCasa.APAGADA);
		final long hoje = Dia.hoje(mundo);
		for (ServerPlayer p : mundo.players())
			if (p.isAlive() && !p.isSpectator() && p.distanceTo(g) < REPARA && !Long.valueOf(hoje).equals(VIU.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(m.praca(), hoje)))
				cumprimentar(p, g);
	}

	/** A janela pisca, e a pessoa lê o bom-dia. */
	static void cumprimentar(ServerPlayer p, GaloEntity g) {
		final ServerLevel mundo = p.level();
		CORPOS.forEach((praca, corpo) -> {
			if (corpo.corpo() == g)
				PISCANDO.put(praca, mundo.getServer().getTickCount() + PISCA);
		});
		mundo.playSound(null, g.blockPosition(), SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.NEUTRAL, 0.7f, 0.8f);
		p.displayClientMessage(Textos.t(CasaDaMata.noite(mundo) ? "casa.vila.noite" : "casa.vila.dia").withStyle(ChatFormatting.GREEN), true);
	}

	// ---------------------------------------------------------------- o lugar dela

	private static @Nullable BlockPos escolher(ServerLevel mundo, Moradora m, int agora) {
		if (agora < TENTAR.getOrDefault(m.praca(), 0) || !mundo.hasChunkAt(m.praca()))
			return null;
		TENTAR.put(m.praca(), agora + OUTRA_VEZ);
		final BlockPos onde = lugar(Vilas.pecas(mundo, m.praca()), m.praca(), CasaRegras.N.naVilaPerto(), CasaRegras.N.naVilaLonge(), new Terreno() {
			@Override
			public int chao(int x, int z) {
				return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			}

			@Override
			public boolean bom(int x, int z) {
				final BlockPos p = new BlockPos(x, 0, z);
				return mundo.hasChunkAt(p) && Estrada.chaoFirme(mundo, Estrada.chao(mundo, x, z)) && mundo.getFluidState(Estrada.chao(mundo, x, z).below()).isEmpty()
						&& mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) == chao(x, z);
			}
		});
		if (onde == null) {
			GaletocraftMod.LOGGER.debug("Na beira da vila de {} não sobrou chão para a casa", m.praca());
			return null;
		}
		mundo.setAttached(TODAS, todas(mundo).stream().map(x -> x.praca().equals(m.praca()) ? new Moradora(x.praca(), Optional.of(onde), x.ela()) : x).toList());
		return onde;
	}

	/** O chão em volta da vila. */
	interface Terreno {
		/** A altura em que se pisa. */
		int chao(int x, int z);

		/** Chão firme, seco e de céu aberto, já carregado? */
		boolean bom(int x, int z);
	}

	/**
	 * O chão plano mais perto do largo, fora das casas e das ruas. Se não sobra nenhum plano ali, serve um pouco mais longe e, por fim, um
	 * com degraus.
	 */
	static @Nullable BlockPos lugar(List<BoundingBox> pecas, BlockPos praca, int perto, int longe, Terreno t) {
		if (pecas.isEmpty())
			return null;
		for (int[] como : new int[][] { { longe, 0 }, { longe, 5 }, { longe * 2, 5 }, { longe * 2, 12 } }) {
			final BlockPos p = lugar(pecas, praca, perto, como[0], como[1], t);
			if (p != null)
				return p;
		}
		return null;
	}

	/** @param degraus quantas das 25 colunas em volta podem estar um bloco acima ou abaixo */
	private static @Nullable BlockPos lugar(List<BoundingBox> pecas, BlockPos praca, int perto, int longe, int degraus, Terreno t) {
		int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
		for (BoundingBox b : pecas) {
			x0 = Math.min(x0, b.minX() - longe);
			x1 = Math.max(x1, b.maxX() + longe);
			z0 = Math.min(z0, b.minZ() - longe);
			z1 = Math.max(z1, b.maxZ() + longe);
		}
		double melhor = Double.MAX_VALUE;
		BlockPos onde = null;
		for (int x = x0; x <= x1; x += 2)
			for (int z = z0; z <= z1; z += 2) {
				final int d = daVila(pecas, x, z);
				final double n = Math.hypot(x - praca.getX(), z - praca.getZ()) + d;
				if (d < perto || d > longe || n >= melhor || !plano(t, x, z, degraus))
					continue;
				melhor = n;
				onde = new BlockPos(x, t.chao(x, z), z);
			}
		return onde;
	}

	/** A quantos blocos esta coluna está da peça mais perto (0 = dentro de uma). */
	private static int daVila(List<BoundingBox> pecas, int x, int z) {
		int perto = Integer.MAX_VALUE;
		for (BoundingBox b : pecas)
			perto = Math.min(perto, Math.max(Math.max(b.minX() - x, x - b.maxX()), Math.max(Math.max(b.minZ() - z, z - b.maxZ()), 0)));
		return perto;
	}

	private static boolean plano(Terreno t, int x, int z, int degraus) {
		if (!t.bom(x, z))
			return false;
		final int y = t.chao(x, z);
		int n = 0;
		for (int i = -2; i <= 2; i++)
			for (int k = -2; k <= 2; k++) {
				if (!t.bom(x + i, z + k))
					return false;
				final int d = Math.abs(t.chao(x + i, z + k) - y);
				if (d > 1 || d == 1 && ++n > degraus)
					return false;
			}
		return true;
	}

	// ---------------------------------------------------------------- para as provas

	static void testeEsquecer(ServerLevel mundo) {
		mundo.getServer().overworld().removeAttached(TODAS);
		CORPOS.values().forEach(Presenca::tirar);
		List.of(CORPOS, PISCANDO, TENTAR, VIU).forEach(Map::clear);
	}

	/** Praça de cada uma → onde ela mora (vazio = ainda não escolheu). */
	static Map<BlockPos, Optional<BlockPos>> testeTodas(ServerLevel mundo) {
		final Map<BlockPos, Optional<BlockPos>> l = new HashMap<>();
		todas(mundo).forEach(m -> l.put(m.praca(), m.lugar()));
		return l;
	}

	static @Nullable GaloEntity testeCorpo(BlockPos praca) {
		final Presenca c = CORPOS.get(praca);
		return c == null ? null : c.corpo();
	}
}
