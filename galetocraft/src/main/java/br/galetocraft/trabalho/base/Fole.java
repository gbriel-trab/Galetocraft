package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import br.galetocraft.mixin.FornalhaAcesso;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * O fole: mantém acesas, sem gastar carvão, as fornalhas encostadas nele ou a um bloco dele. Quem trabalha acima do ritmo 1 faz a
 * comida assar mais depressa, até o dobro.
 */
public final class Fole extends PostoDaBase {
	/** Até onde o calor chega, de quanto em quanto tempo procura as fornalhas e quanto fogo deixa em cada uma, em ticks. */
	private static final int PERTO = 2, CONFERE = 40, BRASA = 20;
	private static final double NO_MAXIMO = 2;

	private List<BlockPos> fornalhas = List.of();
	private long olhou = -CONFERE;
	/** O pedaço de tick a mais que as fornalhas já ganharam. */
	private double pressa;

	public Fole(BlockPos onde, BlockState estado) {
		super(PostosDaBase.memoria("fole"), onde, estado);
	}

	@Override
	public Talento talento() {
		return Talento.FOGO;
	}

	@Override
	protected @Nullable Parado impede(ServerLevel mundo) {
		if (mundo.getGameTime() - olhou >= CONFERE) {
			olhou = mundo.getGameTime();
			fornalhas = Baus.achar(mundo, worldPosition, PERTO, PERTO, b -> b instanceof AbstractFurnaceBlockEntity).stream().limit(BaseRegras.N.fornalhas()).toList();
			servidos(fornalhas.stream().collect(Collectors.toMap(p -> mundo.getBlockState(p).getBlock().asItem(), p -> 1, Integer::sum)));
		}
		return comComida(mundo).isEmpty() ? Parado.ESPERANDO : null;
	}

	/** As fornalhas que têm o que assar e onde pôr o que assarem. */
	private List<AbstractFurnaceBlockEntity> comComida(ServerLevel mundo) {
		final List<AbstractFurnaceBlockEntity> l = new ArrayList<>();
		for (BlockPos p : fornalhas)
			if (mundo.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity f && assa(mundo, f))
				l.add(f);
		return l;
	}

	private static boolean assa(ServerLevel mundo, AbstractFurnaceBlockEntity f) {
		final FornalhaAcesso a = (FornalhaAcesso) f;
		final SingleRecipeInput entra = new SingleRecipeInput(f.getItem(0));
		return !f.getItem(0).isEmpty() && FornalhaAcesso.galetocraft$assa(mundo.registryAccess(), a.galetocraft$receitas().getRecipeFor(entra, mundo).orElse(null), entra,
				a.galetocraft$dentro(), f.getMaxStackSize());
	}

	/** Fogo que não vem do carvão: se há carvão queimando, ele queima até o fim, e o próximo não se gasta. */
	private static void acender(ServerLevel mundo, AbstractFurnaceBlockEntity f) {
		final FornalhaAcesso a = (FornalhaAcesso) f;
		if (a.galetocraft$fogo() >= BRASA)
			return;
		a.galetocraft$fogo(BRASA);
		a.galetocraft$fogoInteiro(BRASA);
		final BlockState s = f.getBlockState();
		if (!s.getValue(AbstractFurnaceBlock.LIT))
			mundo.setBlock(f.getBlockPos(), s.setValue(AbstractFurnaceBlock.LIT, true), Block.UPDATE_ALL);
	}

	@Override
	public void tick(ServerLevel mundo) {
		super.tick(mundo);
		if (!trabalhando())
			return;
		final double ritmo = turma().stream().mapToDouble(Escalado::ritmo).sum();
		pressa += Math.clamp(ritmo, 1, NO_MAXIMO) - 1;
		final int aMais = (int) pressa;
		pressa -= aMais;
		for (AbstractFurnaceBlockEntity f : comComida(mundo)) {
			acender(mundo, f);
			for (int i = 0; i < aMais; i++)
				AbstractFurnaceBlockEntity.serverTick(mundo, f.getBlockPos(), f.getBlockState(), f);
		}
	}

	/** O calor é dado a cada tick, e o serviço só conta o tempo. Com o dono longe, as fornalhas assam agora o que teriam assado. */
	@Override
	protected int servir(ServerLevel mundo, int quantos) {
		if (devendo()) {
			final double ritmo = turma().stream().mapToDouble(Escalado::ritmo).sum();
			for (AbstractFurnaceBlockEntity f : comComida(mundo))
				assar(mundo, f, (int) (quantos * ticksPorServico() / ritmo * Math.clamp(ritmo, 1, NO_MAXIMO)));
		}
		mostrar(mundo, ParticleTypes.SMALL_FLAME, 5, worldPosition.getCenter().add(0, 0.1, 0), SoundEvents.FIRE_AMBIENT, 0.5f);
		return quantos;
	}

	/** Assa de uma vez o que caberia em tantos ticks de fogo. */
	private static void assar(ServerLevel mundo, AbstractFurnaceBlockEntity f, int ticks) {
		final FornalhaAcesso a = (FornalhaAcesso) f;
		int resta = ticks;
		while (assa(mundo, f)) {
			acender(mundo, f);
			final int falta = Math.max(1, a.galetocraft$paraAssar() - a.galetocraft$assando());
			if (falta > resta) {
				a.galetocraft$assando(a.galetocraft$assando() + resta);
				return;
			}
			resta -= falta;
			a.galetocraft$assando(a.galetocraft$paraAssar() - 1);
			AbstractFurnaceBlockEntity.serverTick(mundo, f.getBlockPos(), f.getBlockState(), f);
		}
	}
}
