package br.galetocraft.trabalho.area;

import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Arvore;
import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Cava a área inteira, uma camada de cada vez, de cima para baixo. O que é fundo fica com uma escadinha de um bloco por camada, em volta
 * da parede, para a pessoa descer e subir. Não mexe no que segura água ou lava, nem em coisa de gente.
 */
final class Cava extends Roteiro {
	/** Quantas camadas olha de cada vez, à procura de uma que tenha o que tirar. */
	private static final int CAMADAS = 4;
	/** Com este fundo já se faz a escadinha; e o lado mais curto em que ela cabe sem atrapalhar. */
	private static final int COM_ESCADA = 3, LADO_DA_ESCADA = 3;

	private final int fim;
	private int camada;
	private boolean arvores;
	/** O nível de bico com que se procurou: quem sabe mais tira mais. */
	private int nivel = 1;

	Cava(Estaca estaca, Area area) {
		super(estaca, area);
		this.camada = area.caixa().maxY();
		this.fim = area.caixa().minY();
	}

	@Override
	public void olhar(ServerLevel mundo) {
		nivel = Math.max(1, estaca.melhorBico());
		if (!arvores) {
			arvores = true;
			final int y = area.y();
			for (int x = area.x0(); x <= area.x1(); x++)
				for (int z = area.z0(); z <= area.z1(); z++)
					for (int dy = -1; dy <= 6; dy++) {
						final BlockPos p = new BlockPos(x, y + dy, z);
						if (Natureza.tora(mundo.getBlockState(p)) && !Natureza.tora(mundo.getBlockState(p.below()))) {
							afazer.add(p);
							break;
						}
					}
		}
		for (int n = 0; n < CAMADAS && afazer.isEmpty() && camada >= fim; n++) {
			boolean espera = false;
			for (int x = area.x0(); x <= area.x1(); x++)
				for (int z = area.z0(); z <= area.z1(); z++) {
					final BlockPos p = new BlockPos(x, camada, z);
					if (!serve(mundo, p, nivel))
						continue;
					if (estaca.tentar(p))
						afazer.add(p);
					else
						espera |= estaca.espera(p);
				}
			if (espera && afazer.isEmpty())
				return; // alguém está em cima, ou ainda não se chega lá: daqui a pouco
			if (afazer.isEmpty())
				camada--; // só desce quando a camada está limpa: o cascalho que caiu é tirado antes
		}
	}

	@Override
	public boolean serve(ServerLevel mundo, BlockPos p, int nivel) {
		final BlockState s = mundo.getBlockState(p);
		if (Natureza.tora(s))
			return arvore(mundo, p) != null;
		return Natureza.terreno(s) && tira(s, nivel) && !Maos.intocavel(mundo, p, s) && !degrau(s, p) && !Natureza.seguraLiquido(mundo, p) && !p.above().equals(estaca.getBlockPos());
	}

	@Override
	public @Nullable Arvore arvore(ServerLevel mundo, BlockPos p) {
		return Arvore.achar(mundo, p);
	}

	/** Um bloco por camada fica: juntos, descem em volta da parede. */
	private boolean degrau(BlockState s, BlockPos p) {
		return ehDegrau(area, estaca.getBlockPos(), p) && !(s.getBlock() instanceof FallingBlock) && !Natureza.minerio(s);
	}

	static boolean ehDegrau(Area a, BlockPos estaca, BlockPos p) {
		final int fundo = a.y() - 1 - p.getY(), l = a.largura(), f = a.fundo();
		return a.medida() >= COM_ESCADA && Math.min(l, f) >= LADO_DA_ESCADA && fundo >= 0 && a.naBeira(p.getX(), p.getZ()) && volta(a, estaca, p) == fundo % (2 * (l + f) - 4);
	}

	/** A quantos passos da quina da estaca este lugar da beirada está, dando a volta. */
	private static int volta(Area a, BlockPos estaca, BlockPos p) {
		final int l = a.largura() - 1, f = a.fundo() - 1;
		final int x = estaca.getX() <= a.x0() ? p.getX() - a.x0() : a.x1() - p.getX(), z = estaca.getZ() <= a.z0() ? p.getZ() - a.z0() : a.z1() - p.getZ();
		return z == 0 ? x : x == l ? l + z : z == f ? l + f + l - x : 2 * (l + f) - z;
	}

	@Override
	public int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
		return Bicada.quantas(mundo.getBlockState(p).getDestroySpeed(mundo, p), ritmo);
	}

	/** Alguém está em cima dele: vai depois dos outros. */
	@Override
	double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
		return super.nota(mundo, p, daqui) + (segura(mundo, p) ? 1e4 : 0);
	}

	private static boolean segura(ServerLevel mundo, BlockPos p) {
		return !mundo.getEntitiesOfClass(Player.class, new AABB(p).move(0, 0.6, 0), q -> !q.isSpectator() && q.getY() >= p.getY() + 0.9).isEmpty();
	}

	@Override
	public @Nullable List<ItemStack> fazer(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, BlockPos p, int nivel) {
		return segura(mundo, p) ? null : Maos.quebrar(mundo, quem, p, Maos.picareta(nivel), c);
	}

	@Override
	public boolean acabou() {
		return arvores && afazer.isEmpty() && camada < fim;
	}

	@Override
	public int contar(ServerLevel mundo) {
		int n = 0;
		final var caixa = area.caixa();
		for (BlockPos p : BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ()))
			if (Natureza.terreno(mundo.getBlockState(p)) && !degrau(mundo.getBlockState(p), p))
				n++;
		return n;
	}
}
