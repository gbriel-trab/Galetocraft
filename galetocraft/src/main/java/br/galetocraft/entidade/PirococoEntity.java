package br.galetocraft.entidade;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * #001 Pirococó, o galo-fênix das chamas. Mesmo comportamento e mesmos dados de indivíduo do {@link GaloEntity}
 * (animações "animation.pirococo.idle/walk"); tem tipo e renderizador próprios. Imune a fogo (pelo tipo).
 */
public class PirococoEntity extends GaloEntity {
	public PirococoEntity(EntityType<? extends PirococoEntity> tipo, Level mundo) {
		super(tipo, mundo);
	}

	public static AttributeSupplier.Builder criarAtributos() {
		return PathfinderMob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.27)
				.add(Attributes.ATTACK_DAMAGE, 6.0)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}
}
