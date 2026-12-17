package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

/** Registro das criaturas do Galetocraft. */
public final class ModEntidades {
	private static final Map<EntityType<GaloEntity>, AttributeSupplier.Builder> ATRIBUTOS = new LinkedHashMap<>();
	private static final List<EntityType<GaloEntity>> LISTA = new ArrayList<>();

	// Espécies: cada uma é um GaloEntity com modelo, textura e animações próprios em assets/galetocraft
	// (geckolib/models/entity/<id>.geo.json, textures/entity/<id>.png, geckolib/animations/entity/<id>.animation.json).
	// Os modelos antigos foram descartados; as espécies voltam aqui quando chegarem os modelos novos, uma linha cada:
	// public static final EntityType<GaloEntity> ID = galo("id", largura, altura, imuneAFogo, vida, velocidade, dano);
	// (largura e altura da caixa de colisão em blocos; velocidade = atributo MOVEMENT_SPEED, que a ferramenta de
	// animação também lê para casar o passo com o chão)

	/** Todas as espécies registradas, na ordem da RoosterTeca. */
	public static final List<EntityType<GaloEntity>> GALOS = Collections.unmodifiableList(LISTA);

	private static EntityType<GaloEntity> galo(String nome, float largura, float altura, boolean imuneAFogo,
			double vida, double velocidade, double dano) {
		EntityType.Builder<GaloEntity> builder = EntityType.Builder.of(GaloEntity::new, MobCategory.CREATURE)
				.sized(largura, altura);

		if (imuneAFogo)
			builder = builder.fireImmune();

		final EntityType<GaloEntity> tipo = registrar(nome, builder);
		ATRIBUTOS.put(tipo, GaloEntity.criarAtributos(vida, velocidade, dano));
		LISTA.add(tipo);
		return tipo;
	}

	private static <T extends Entity> EntityType<T> registrar(String nome, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> chave = ResourceKey.create(Registries.ENTITY_TYPE, GaletocraftMod.id(nome));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, chave, builder.build(chave));
	}

	/** Id da espécie (o caminho do id do tipo). */
	public static String id(EntityType<?> tipo) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath();
	}

	public static void registrar() {
		ATRIBUTOS.forEach(FabricDefaultAttributeRegistry::register);
	}

	private ModEntidades() {}
}
