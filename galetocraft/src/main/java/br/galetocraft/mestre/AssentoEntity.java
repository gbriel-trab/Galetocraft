package br.galetocraft.mestre;

import java.util.function.BooleanSupplier;

import br.galetocraft.registro.ModEntidades;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O lugar invisível que segura o jogador sentado numa cadeira ou numa rede. Só existe enquanto alguém está nela e nunca é salvo. */
public class AssentoEntity extends Entity {
	/** Bloco em que alguém se senta: sem ele, quem estava sentado se levanta. */
	public interface DeSentar {}

	/** Até onde a cabeça de quem está sentado vira para o lado, em graus. */
	private static final float VIRA = 100;

	public static final EntityType<AssentoEntity> TIPO = ModEntidades.registrar("assento",
			EntityType.Builder.<AssentoEntity>of(AssentoEntity::new, MobCategory.MISC).sized(0.1f, 0.01f).noSummon().fireImmune().clientTrackingRange(8));

	/** {@link #sentar(ServerLevel, Vec3, float, Player, BooleanSupplier)} */
	private @Nullable BooleanSupplier enquanto;

	public AssentoEntity(EntityType<? extends AssentoEntity> tipo, Level mundo) {
		super(tipo, mundo);
		noPhysics = true;
	}

	/** Senta o jogador nesta cadeira. Devolve false se já tem alguém nela. */
	static boolean sentar(ServerLevel mundo, BlockPos cadeira, BlockState estado, Player jogador) {
		return em(mundo, cadeira) == null && sentar(mundo, CadeiraBlock.assento(cadeira, estado), estado.getValue(CadeiraBlock.FACING).toYRot(), jogador);
	}

	/** Senta o jogador neste ponto, que fica dentro de um bloco {@link DeSentar}, olhando para {@code giro}. */
	public static boolean sentar(ServerLevel mundo, Vec3 p, float giro, Player jogador) {
		return sentar(mundo, p, giro, jogador, null);
	}

	/**
	 * O mesmo, onde não há bloco de sentar: a pessoa fica enquanto isto for verdade.
	 *
	 * @param enquanto null = enquanto o bloco estiver ali
	 */
	public static boolean sentar(ServerLevel mundo, Vec3 p, float giro, Player jogador, @Nullable BooleanSupplier enquanto) {
		final AssentoEntity a = new AssentoEntity(TIPO, mundo);
		a.enquanto = enquanto;
		a.snapTo(p.x, p.y, p.z, giro, 0);
		mundo.addFreshEntity(a);
		if (jogador.startRiding(a)) {
			jogador.forceSetRotation(giro, false, 0, false); // avisa também a tela da pessoa, que vinha olhando para o assento
			return true;
		}
		a.discard();
		return false;
	}

	/** Quem está sentado nesta cadeira (null = ninguém). */
	public static Entity em(Level mundo, BlockPos cadeira) {
		return mundo.getEntitiesOfClass(AssentoEntity.class, new net.minecraft.world.phys.AABB(cadeira), Entity::isVehicle).stream()
				.map(Entity::getFirstPassenger).findFirst().orElse(null);
	}

	@Override
	public void tick() {
		if (!level().isClientSide() && (!isVehicle() || !(enquanto != null ? enquanto.getAsBoolean() : level().getBlockState(blockPosition()).getBlock() instanceof DeSentar)))
			discard();
	}

	@Override
	protected void positionRider(Entity quem, MoveFunction mover) {
		super.positionRider(quem, mover);
		virar(quem);
	}

	@Override
	public void onPassengerTurned(Entity quem) {
		virar(quem);
	}

	/** O corpo fica de costas para o encosto; só a cabeça vira. */
	private void virar(Entity quem) {
		quem.setYBodyRot(getYRot());
		final float d = Mth.wrapDegrees(quem.getYRot() - getYRot()), preso = Mth.clamp(d, -VIRA, VIRA);
		quem.yRotO += preso - d;
		quem.setYRot(quem.getYRot() + preso - d);
		quem.setYHeadRot(quem.getYRot());
	}

	/** Levanta para a frente da cadeira ou, se a frente está tapada, para um dos lados. */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity quem) {
		final Direction frente = getDirection();
		for (Direction d : new Direction[] { frente, frente.getClockWise(), frente.getCounterClockWise(), frente.getOpposite() }) {
			final Vec3 p = DismountHelper.findSafeDismountLocation(quem.getType(), level(), blockPosition().relative(d), false);
			if (p != null)
				return p;
		}
		return super.getDismountLocationForPassenger(quem);
	}

	/** O jogo não deixa ninguém montar num tipo de entidade marcado para não salvar; por isso é aqui que o assento não se salva. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {}

	@Override
	public boolean hurtServer(ServerLevel mundo, DamageSource fonte, float quanto) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput entrada) {}

	@Override
	protected void addAdditionalSaveData(ValueOutput saida) {}
}
