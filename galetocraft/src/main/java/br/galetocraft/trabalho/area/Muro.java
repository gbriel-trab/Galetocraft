package br.galetocraft.trabalho.area;

import java.util.List;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Natureza;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Levanta um muro em volta da área, de baixo para cima, ou põe um piso rente ao chão, com os blocos que a pessoa deixou na estaca ou no
 * baú encostado nela. O que já foi posto uma vez não é posto de novo: a porta que ela abrir no muro fica aberta.
 */
final class Muro extends Roteiro {
	/** Olhou tudo e não falta nada (o que ninguém alcança fica para a pessoa). */
	private boolean pronto;

	Muro(Estaca estaca, Area area) {
		super(estaca, area);
	}

	/** Dá para levantar um muro com isto? Bloco inteiro, cerca, mureta ou vidraça: nada que caia, guarde coisa ou precise de lado. */
	static boolean serveDeMaterial(ItemStack i) {
		if (!(i.getItem() instanceof BlockItem b) || b.getBlock() instanceof EntityBlock || b.getBlock() instanceof FallingBlock)
			return false;
		final BlockState s = b.getBlock().defaultBlockState();
		return b.getBlock() instanceof FenceBlock || b.getBlock() instanceof WallBlock || b.getBlock() instanceof IronBarsBlock || s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	@Override
	public void olhar(ServerLevel mundo) {
		if (!afazer.isEmpty() || pronto)
			return;
		pronto = true;
		final var caixa = area.caixa();
		for (int y = caixa.minY(); y <= caixa.maxY(); y++)
			for (int x = area.x0(); x <= area.x1(); x++)
				for (int z = area.z0(); z <= area.z1(); z++) {
					final BlockPos p = new BlockPos(x, y, z);
					if (area.medida() > 0 && !area.naBeira(x, z) || !serve(mundo, p, 1))
						continue;
					if (estaca.tentar(p))
						afazer.add(p);
					pronto &= !estaca.tentar(p) && !estaca.espera(p);
				}
	}

	/** Falta um bloco da pessoa aqui? No piso, o chão que nasceu ali dá lugar; no muro, só o que está vazio. */
	private boolean falta(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		return s.canBeReplaced() || area.medida() == 0 && Natureza.terreno(s) && !Maos.intocavel(mundo, p, s) && !Natureza.seguraLiquido(mundo, p);
	}

	@Override
	public boolean serve(ServerLevel mundo, BlockPos p, int nivel) {
		return !estaca.jaPos(p) && falta(mundo, p);
	}

	@Override
	public int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
		final BlockState s = mundo.getBlockState(p);
		return s.canBeReplaced() ? 1 : Bicada.quantas(s.getDestroySpeed(mundo, p), ritmo);
	}

	/** Primeiro a camada de baixo. */
	@Override
	double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
		return (p.getY() - area.caixa().minY()) * 1e4 + Vec3.atBottomCenterOf(p).distanceToSqr(daqui);
	}

	/** Só abre o lugar do bloco no piso: quem o põe já o traz ({@link Servente}). */
	@Override
	public @Nullable List<ItemStack> fazer(ServerLevel mundo, ServerPlayer quem, @Nullable GaloEntity c, BlockPos p, int nivel) {
		return mundo.getBlockState(p).canBeReplaced() ? List.of() : Maos.quebrar(mundo, quem, p, Maos.picareta(nivel), c);
	}

	/** Põe este bloco aqui, já ligado aos vizinhos. */
	static boolean encaixar(ServerLevel mundo, ServerPlayer quem, BlockPos p, ItemStack oque) {
		final Block b = ((BlockItem) oque.getItem()).getBlock();
		return Maos.por(mundo, quem, p, Block.updateFromNeighbourShapes(b.defaultBlockState(), mundo, p));
	}

	@Override
	public boolean acabou() {
		return pronto && afazer.isEmpty();
	}

	@Override
	public int contar(ServerLevel mundo) {
		olhar(mundo);
		return afazer.size();
	}

	/** Enquanto há obra, o que está na caixa é dela. */
	@Override
	public int guarda(ItemStack oque) {
		return acabou() ? 0 : serveDeMaterial(oque) ? Integer.MAX_VALUE / 2 : 0;
	}
}
