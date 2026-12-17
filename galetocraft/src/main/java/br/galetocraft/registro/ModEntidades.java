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
	// Uma linha cada: galo("id", largura, altura, imuneAFogo, vida, velocidade, dano)
	// (largura e altura da caixa de colisão em blocos: o modelo é escalado para ter a altura da caixa; velocidade =
	// atributo MOVEMENT_SPEED, que a ferramenta de animação também lê para casar o passo com o chão)

	/** Todas as espécies registradas, na ordem da RoosterTeca. */
	public static final List<EntityType<GaloEntity>> GALOS = Collections.unmodifiableList(LISTA);

	// #001 a #006: modelos do GPT Astra (entregas separadas), adaptados com ferramentas/animacao/adaptar_entrega.py
	public static final EntityType<GaloEntity> PIROCOCO = galo("pirococo", 0.85f, 2.0f, true, 40, 0.27, 6);
	public static final EntityType<GaloEntity> COCORREGO = galo("cocorrego", 1.2f, 2.75f, false, 52, 0.22, 7);
	public static final EntityType<GaloEntity> ESPOROCO = galo("esporoco", 0.93f, 1.75f, false, 36, 0.26, 4);
	public static final EntityType<GaloEntity> COCORAK = galo("cocorak", 1.65f, 3.5f, false, 60, 0.22, 9);
	public static final EntityType<GaloEntity> COCORION = galo("cocorion", 0.75f, 2.0f, false, 36, 0.30, 8);
	public static final EntityType<GaloEntity> COCORVOLT = galo("cocorvolt", 1.41f, 2.6f, false, 34, 0.30, 5);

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
