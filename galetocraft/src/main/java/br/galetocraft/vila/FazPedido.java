package br.galetocraft.vila;

import java.util.function.Consumer;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.companheiro.Tarefa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** O galeto fazendo o que uma vila pediu: chega perto da coisa, repete o gesto algumas vezes e ela fica pronta. */
final class FazPedido implements Tarefa {
	/** De um gesto a outro, em ticks; quanto se espera ele chegar; e a que distância dela ele já está no lugar, fora a largura dele. */
	private static final int PASSO = 40, DE_UM_CANTO = 60, ESPERA = 160;
	private static final double PERTO = 3;

	final BlockPos onde;
	private final Pedido pedido;
	private final Consumer<ServerPlayer> pronto;
	private int feitos, espera;
	private double relogio;

	FazPedido(BlockPos onde, Pedido pedido, Consumer<ServerPlayer> pronto) {
		this.onde = onde;
		this.pedido = pedido;
		this.pronto = pronto;
	}

	@Override
	public boolean andar(ServerPlayer quem, double ritmo) {
		if (!quem.level().getBlockState(onde).is(CoisaBlock.COISA))
			return false;
		final GaloEntity c = ColoEMontaria.corpo(quem);
		if (feitos == 0 && espera < ESPERA && (c == null || !c.position().closerThan(foco(), PERTO + c.getBbWidth() / 2))) {
			espera++;
			return true;
		}
		relogio += passo(pedido, ritmo);
		if (relogio < (pedido.tipo() == Pedido.Tipo.CANTO ? DE_UM_CANTO : PASSO))
			return true;
		relogio = 0;
		feitos++;
		faiscas(quem.level(), foco(), pedido);
		if (feitos < pedido.vezes())
			return true;
		pronto.accept(quem);
		return false;
	}

	/** Quanto o serviço anda num tick. Só o trabalho que se pediu depende do talento: pelo elemento, pelo peso ou pelo canto, quem foi escolhido dá conta. */
	static double passo(Pedido pedido, double ritmo) {
		return pedido.tipo() == Pedido.Tipo.TRABALHO ? Math.min(ritmo, 1.6) : 1;
	}

	@Override
	public Vec3 foco() {
		return Vec3.atCenterOf(onde);
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public int total() {
		return pedido.vezes();
	}

	@Override
	public DeNovo deNovo(BlockPos alvo) {
		return alvo.equals(onde) ? DeNovo.MESMO : DeNovo.OUTRO;
	}

	/** Só conta para ele aprender um trabalho quando é trabalho que se pediu. */
	@Override
	public boolean ensina() {
		return pedido.tipo() == Pedido.Tipo.TRABALHO;
	}

	@Override
	public void gesto(GaloEntity c, Talento talento) {
		if (pedido.tipo() == Pedido.Tipo.CANTO)
			c.cantar();
		else if (pedido.coisa() != Coisa.VARAL || !c.tocar(GaloEntity.EXIBIR)) // para secar a roupa ele abre as asas
			c.trabalhar(talento);
	}

	/** O que salta da coisa a cada gesto. */
	private static void faiscas(ServerLevel mundo, Vec3 onde, Pedido p) {
		final ParticleOptions qual = p.tipo() == Pedido.Tipo.CANTO ? ParticleTypes.NOTE : switch (p.gesto()) {
			case FOGO -> ParticleTypes.FLAME;
			case REGA, PESCA -> ParticleTypes.SPLASH;
			case ENERGIA -> ParticleTypes.ELECTRIC_SPARK;
			case PLANTIO -> ParticleTypes.HAPPY_VILLAGER;
			case CUIDADO -> p.coisa() == Coisa.VARAL ? ParticleTypes.CLOUD : ParticleTypes.HEART;
			default -> ParticleTypes.POOF;
		};
		mundo.sendParticles(qual, onde.x, onde.y + 0.35, onde.z, p.tipo() == Pedido.Tipo.CANTO ? 3 : 6, 0.3, 0.2, 0.3, 0.02);
	}
}
