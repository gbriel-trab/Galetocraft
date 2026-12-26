package br.galetocraft.chefe;

import java.util.Optional;

import br.galetocraft.registro.ModEntidades;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O corpo do velho do Fim. Sentado, ele olha o escuro, e só vira a cabeça para quem fala com ele. O que ele faz é de {@link VelhoDoFim}. */
public class VelhoEntity extends PovoEntity {
	/** Onde ficam as pedras dele e a roda riscada, com ele sentado nelas ou não. */
	private static final EntityDataAccessor<Optional<BlockPos>> CASA = SynchedEntityData.defineId(VelhoEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
	private static final EntityDataAccessor<Float> FRENTE = SynchedEntityData.defineId(VelhoEntity.class, EntityDataSerializers.FLOAT);
	/** O assento da pedra vazia: quanto ela fica para a esquerda dele, e a que altura se senta. */
	private static final double AO_LADO = 23.5 / 16, ASSENTO = 0.5;
	/** De quantos em quantos ticks ele muda de estrela, e quanto dura a atenção que ele dá a alguém. */
	private static final int ESTRELA = 160, ATENCAO = 90;

	public static final EntityType<VelhoEntity> TIPO = ModEntidades.registrar("velho_do_fim",
			EntityType.Builder.<VelhoEntity>of(VelhoEntity::new, MobCategory.MISC).sized(PovoEntity.LARGO, PovoEntity.ALTO).fireImmune().noSave().noLootTable().clientTrackingRange(8));

	private @Nullable Player atende;
	private int atencao;
	private Vec3 estrela = Vec3.ZERO;

	public VelhoEntity(EntityType<? extends VelhoEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	static void registrarTipo() {
		FabricDefaultAttributeRegistry.register(TIPO, criarAtributos());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(CASA, Optional.empty());
		b.define(FRENTE, 0f);
	}

	/** O lugar dele: em cima deste chão, de frente para {@code giro}. */
	void morar(BlockPos onde, float giro) {
		entityData.set(CASA, Optional.of(onde.immutable()));
		entityData.set(FRENTE, giro);
	}

	/** O meio da pedra dele, no chão. */
	public Vec3 casa() {
		return entityData.get(CASA).map(Vec3::atBottomCenterOf).orElse(position());
	}

	/** Para onde ele olha quando está sentado, em graus. */
	public float frente() {
		return entityData.get(FRENTE);
	}

	/** Um ponto medido a partir da pedra dele: tantos blocos para a frente e tantos para a esquerda. */
	public Vec3 aPartirDaPedra(double paraFrente, double paraEsquerda) {
		final double a = Math.toRadians(frente());
		return casa().add(-Math.sin(a) * paraFrente + Math.cos(a) * paraEsquerda, 0, Math.cos(a) * paraFrente + Math.sin(a) * paraEsquerda);
	}

	/** Onde fica o assento da outra pedra. */
	public Vec3 outraPedra() {
		return aPartirDaPedra(0, AO_LADO).add(0, ASSENTO, 0);
	}

	/** Volta para a pedra dele. */
	void sentarSe() {
		final Vec3 c = casa();
		snapTo(c.x, c.y, c.z, frente(), 0);
		setYHeadRot(frente());
		sentar(true);
	}

	/** Olha para esta pessoa por uns segundos. */
	void atender(Player quem) {
		atende = quem;
		atencao = ATENCAO;
	}

	@Override
	protected void customServerAiStep(ServerLevel mundo) {
		super.customServerAiStep(mundo);
		if (!sentado())
			return;
		if (atencao > 0 && atende != null && atende.isAlive() && atende.level() == mundo) {
			atencao--;
			getLookControl().setLookAt(atende, 14, 40);
			return;
		}
		if (tickCount % ESTRELA == 1 || estrela == Vec3.ZERO) {
			final double giro = Math.toRadians(frente() + (random.nextDouble() - 0.5) * 80), sobe = Math.toRadians(8 + random.nextInt(28));
			estrela = getEyePosition().add(-Math.sin(giro) * Math.cos(sobe) * 60, Math.sin(sobe) * 60, Math.cos(giro) * Math.cos(sobe) * 60);
		}
		getLookControl().setLookAt(estrela.x, estrela.y, estrela.z, 1.5f, 1);
	}

	@Override
	protected InteractionResult mobInteract(Player jogador, InteractionHand mao) {
		if (mao == InteractionHand.MAIN_HAND && jogador instanceof ServerPlayer s)
			VelhoDoFim.clicar(s, this);
		return InteractionResult.SUCCESS;
	}
}
