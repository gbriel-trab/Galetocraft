package br.galetocraft.vila;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Ponto;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Os lampiões do largo. Ao anoitecer, dois galetos que sabem de luz ou de fogo saem do poleiro um para cada lado e acendem um por um,
 * até se encontrarem; de manhã apagam do mesmo jeito. Se ninguém dali sabe, ou se passou da hora, acendem todos de uma vez
 * ({@link Povo}).
 */
final class Lampioes {
	private static final int QUANTOS = 2;
	/** Quanto tempo antes da hora eles são escolhidos: assim não vão dormir com os outros. */
	private static final int ANTES = 600;
	/** O largo espera por eles este tanto de ticks de cada vez. */
	private static final int ESPERA = 60;

	private final PoleiroMemoria casa;
	private final Map<UUID, Deque<Lampiao>> filas = new LinkedHashMap<>();
	/** Já é hora de mexer neles? Antes disso os dois esperam ao lado do primeiro. */
	private boolean naHora;
	/** O dia e a metade dele em que já foram escolhidos. */
	private long turno = -1;

	Lampioes(PoleiroMemoria casa) {
		this.casa = casa;
	}

	/** Ele tem lampião para acender ou apagar hoje? */
	boolean tem(UUID quem) {
		return filas.containsKey(quem);
	}

	/** O lampião da vez dele (null = nenhum). */
	@Nullable Lampiao daVez(UUID quem) {
		final Deque<Lampiao> fila = filas.get(quem);
		return fila == null ? null : fila.peek();
	}

	void largar() {
		filas.clear();
	}

	void tick(ServerLevel mundo, List<GaloEntity> corpos, int hora) {
		final boolean tarde = hora >= DadosDaVila.ACENDEM.abre() - ANTES && hora < DadosDaVila.ACENDEM.fecha(), manha = DadosDaVila.APAGAM.aberto(hora);
		if (!tarde && !manha) {
			filas.clear();
			return;
		}
		naHora = manha || hora >= DadosDaVila.ACENDEM.abre();
		final LugarMemoria praca = praca(mundo);
		if (praca == null || praca.rinha != null) { // com Rinha no largo ninguém passa pelo meio: as luzes acendem sozinhas
			filas.clear();
			return;
		}
		final long este = (mundo.getDayTime() - (manha && hora < Povo.DIA / 2 ? Povo.DIA : 0)) / Povo.DIA * 2 + (manha ? 1 : 0);
		if (este != turno) {
			turno = este;
			escolher(mundo, praca, corpos, tarde);
		}
		// quem saiu do mundo não acende mais nada, e quem acabou vai dormir
		filas.entrySet().removeIf(e -> e.getValue().isEmpty() || corpos.stream().noneMatch(c -> casa.quemE(c) instanceof Guardado g && g.id().equals(e.getKey())));
		if (!filas.isEmpty())
			praca.aMao = mundo.getGameTime() + ESPERA;
	}

	private @Nullable LugarMemoria praca(ServerLevel mundo) {
		final BlockPos p = casa.vila() == null ? null : casa.vila().praca().below();
		return p != null && mundo.isLoaded(p) && mundo.getBlockEntity(p) instanceof LugarMemoria m ? m : null;
	}

	private void escolher(ServerLevel mundo, LugarMemoria praca, List<GaloEntity> corpos, boolean acender) {
		filas.clear();
		final Vec3 meio = Vec3.atCenterOf(praca.getBlockPos());
		final double daqui = rumo(meio, Vec3.atCenterOf(casa.getBlockPos()));
		final List<BlockPos> luzes = praca.lugares("luz").map(Marca.Lugar::onde).filter(p -> falta(mundo, p, acender))
				.sorted(Comparator.comparingDouble(p -> Mth.positiveModulo(rumo(meio, Vec3.atCenterOf(p)) - daqui, 2 * Math.PI))).toList();
		final List<Guardado> sabem = corpos.stream().map(casa::quemE).filter(g -> g != null && nota(g) > 0).sorted(Comparator.comparingInt(Lampioes::nota).reversed()).limit(QUANTOS).toList();
		for (int i = 0; i < sabem.size(); i++) {
			final Guardado g = sabem.get(i);
			final List<BlockPos> dele = new ArrayList<>(sabem.size() == 1 ? luzes : i == 0 ? luzes.subList(0, (luzes.size() + 1) / 2) : luzes.subList((luzes.size() + 1) / 2, luzes.size()));
			if (i == 1)
				java.util.Collections.reverse(dele);
			final Talento t = Talentos.nivel(g, Talento.ENERGIA) > 0 ? Talento.ENERGIA : Talento.FOGO;
			final Deque<Lampiao> fila = new ArrayDeque<>();
			dele.forEach(p -> fila.add(new Lampiao(this, p, pe(mundo, p), t, acender, fila)));
			if (!fila.isEmpty())
				filas.put(g.id(), fila);
		}
	}

	/** Luz antes de fogo. */
	private static int nota(Guardado g) {
		return Talentos.nivel(g, Talento.ENERGIA) * 10 + Talentos.nivel(g, Talento.FOGO);
	}

	private static double rumo(Vec3 meio, Vec3 p) {
		return Math.atan2(p.z - meio.z, p.x - meio.x);
	}

	private static boolean falta(ServerLevel mundo, BlockPos p, boolean acender) {
		if (!mundo.isLoaded(p))
			return false;
		final BlockState s = mundo.getBlockState(p);
		return s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) != acender;
	}

	/** O chão em volta deste lampião: em cima, se ele é do calçamento; no pé do poste, se está no alto de um. */
	private static Vec3 pe(ServerLevel mundo, BlockPos luz) {
		if (mundo.getBlockState(luz.above()).getCollisionShape(mundo, luz.above()).isEmpty() && mundo.getBlockState(luz).isCollisionShapeFullBlock(mundo, luz)
				&& mundo.getBlockState(luz.below()).isCollisionShapeFullBlock(mundo, luz.below()))
			return Vec3.atBottomCenterOf(luz.above());
		BlockPos p = luz;
		for (int i = 0; i < 6 && !mundo.getBlockState(p.below()).isCollisionShapeFullBlock(mundo, p.below()); i++)
			p = p.below();
		return Vec3.atBottomCenterOf(p);
	}

	/** Um lampião à espera de um golpe. */
	record Lampiao(Lampioes dono, BlockPos onde, Vec3 perto, Talento talento, boolean acender, Deque<Lampiao> fila) implements Ponto {
		@Override
		public Vec3 foco() {
			return onde.getCenter();
		}

		@Override
		public boolean trabalhando() {
			return dono.naHora;
		}

		@Override
		public boolean pressa() {
			return true;
		}

		@Override
		public boolean golpe(long agora) {
			return agora % 16 == 0;
		}

		@Override
		public @Nullable Carreto feito(ServerLevel mundo, GaloEntity quem) {
			mexer(mundo);
			return null;
		}

		@Override
		public boolean semCaminho(UUID quem) {
			fila.remove(this); // o do canto a que não se chega: fica para quando acenderem todos
			return true;
		}

		private void mexer(ServerLevel mundo) {
			fila.remove(this);
			if (!falta(mundo, onde, acender))
				return;
			mundo.setBlock(onde, mundo.getBlockState(onde).setValue(BlockStateProperties.LIT, acender), Block.UPDATE_ALL);
			final Vec3 p = onde.getCenter().add(0, 0.7, 0);
			mundo.sendParticles(!acender ? ParticleTypes.SMOKE : talento == Talento.FOGO ? ParticleTypes.FLAME : ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 10, 0.3, 0.25, 0.3, 0.03);
			mundo.playSound(null, onde, acender ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS, 0.7f, 1);
		}
	}
}
