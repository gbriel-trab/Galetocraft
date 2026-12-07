package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.PirococoEntity;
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

	/** #001 Pirococó: o galo-fênix das chamas (2 blocos de altura, um pouco mais alto que um jogador; imune a fogo). */
	public static final EntityType<PirococoEntity> PIROCOCO = registrar("pirococo",
			EntityType.Builder.of(PirococoEntity::new, MobCategory.CREATURE)
					.sized(0.85f, 2.0f)
					.fireImmune());

	// Espécies com modelo próprio e comportamento de galo genérico (GaloEntity).
	// galo(id, largura e altura da caixa de colisão (altura = tabela oficial em ferramentas/dimensoes.py; largura = 0,6 × o menor lado), imune a fogo, vida, velocidade, dano)
	/**
	 * #002 Cocórrego, o Galo do Mar (ficha Galetário: 2,6–2,9 blocos; 2,75 no jogo, mais alto e mais largo que o
	 * Pirococó). Atributos PROVISÓRIOS: pesado e resistente.
	 */
	public static final EntityType<GaloEntity> COCORREGO = galo("cocorrego", 1.2f, 2.75f, false, 52, 0.22, 7);
	/** #003 Esporocó, a galoa das plantas tóxicas. */
	public static final EntityType<GaloEntity> ESPOROCO = galo("esporoco", 0.93f, 1.75f, false, 36, 0.26, 4);
	// ---- Fora do jogo até o modelo ser aprovado pela régua e commitado como oficial (pedido do dono, 21/11/2026).
	// Para liberar uma espécie, descomente a linha dela (os modelos e texturas antigos continuam nos assets):
	/**
	 * #004 Cocórak, o colosso das dunas (ficha nova de 22/11/2026, modelo v24 feito no Blockbench). Liberado para o TESTE no
	 * jogo pedido pelo dono em 22/11; 3,5 blocos de altura. Modelo v50 APROVADO pelo dono em 22/11
	 * (modelos/cocorak/oficial). Atributos ainda PROVISÓRIOS.
	 */
	public static final EntityType<GaloEntity> COCORAK = galo("cocorak", 1.65f, 3.5f, false, 60, 0.22, 9);
	/**
	 * #005 Cocórion, o Espadachim dos Vendavais (ficha 005_cocorion_ficha_galetario_v2). Modelo v80 APROVADO pelo dono em
	 * 27/11/2026 (modelos/cocorion/oficial; a v42 foi para modelos/cocorion/v20/salvos); no máximo 2 blocos de altura, a
	 * pedido do dono. Atributos ainda PROVISÓRIOS.
	 */
	// (27/11/2026: o dono quer no máximo 2 blocos de altura → caixa 0,75 × 2,0, a mesma proporção da v42)
	public static final EntityType<GaloEntity> COCORION = galo("cocorion", 0.75f, 2.0f, false, 36, 0.30, 8);
	/**
	 * #006 Cocórvolt, o Senhor da Tempestade (ficha 006_cocorvolt_ficha_galetario). Modelo v20 APROVADO pelo dono em
	 * 05/12/2026 (modelos/cocorvolt/oficial), feito do zero pela skill galeto-3d; 2,6 blocos de altura, com o golpe
	 * elétrico (raio de asa a asa e descarga no adversário). Atributos ainda PROVISÓRIOS.
	 */
	public static final EntityType<GaloEntity> COCORVOLT = galo("cocorvolt", 1.41f, 2.6f, false, 34, 0.30, 5);
	// #007 Taturico, o galo-tatu das rochas.
	public static final EntityType<GaloEntity> TATURICO = galo("taturico", 0.75f, 1.2f, false, 50, 0.23, 5);
	// #008 Axococó, o galo-axolote das águas.
	public static final EntityType<GaloEntity> AXOCOCO = galo("axococo", 0.72f, 1.15f, false, 38, 0.26, 4);
	// #009 Vagaló, o galo-vaga-lume veloz.
	public static final EntityType<GaloEntity> VAGALO = galo("vagalo", 0.66f, 1.2f, false, 30, 0.33, 4);
	// #010 Morcegalo, o galo-morcego das sombras.
	public static final EntityType<GaloEntity> MORCEGALO = galo("morcegalo", 0.9f, 1.25f, false, 34, 0.29, 6);
	// #011 Espinhocó, o galo-espinho da floresta.
	public static final EntityType<GaloEntity> ESPINHOCO = galo("espinhoco", 0.78f, 1.25f, false, 44, 0.24, 5);
	// #012 Salambrasa, o galo-salamandra das brasas (anda em 4 patas; imune a fogo).
	public static final EntityType<GaloEntity> SALAMBRASA = galo("salambrasa", 0.9f, 1.1f, true, 42, 0.26, 7);
	public static final EntityType<GaloEntity> CARANGOCO = galo("carangoco", 0.95f, 1.5f, false, 46, 0.24, 6);
	public static final EntityType<GaloEntity> LIBELOCO = galo("libeloco", 0.7f, 1.5f, false, 32, 0.32, 4);
	public static final EntityType<GaloEntity> QUARTZALO = galo("quartzalo", 0.8f, 1.5f, false, 43, 0.24, 5);
	public static final EntityType<GaloEntity> FAISCOCO = galo("faiscoco", 0.8f, 1.55f, true, 36, 0.29, 6);
	public static final EntityType<GaloEntity> MARIPOSOCO = galo("mariposoco", 0.85f, 1.65f, true, 34, 0.28, 5);
	public static final EntityType<GaloEntity> CASTOROCO = galo("castoroco", 0.95f, 1.34f, false, 46, 0.22, 6);
	// #019 Renacocó, o curandeiro da ressurreição (mítico, suporte; altura provisória 2,5; imune a fogo).
	// public static final EntityType<GaloEntity> RENACOCO = galo("renacoco", 0.96f, 2.5f, true, 40, 0.28, 4);

	/** Todas as espécies que usam {@link GaloEntity}, na ordem da RoosterTeca. */
	public static final List<EntityType<GaloEntity>> GALOS = Collections.unmodifiableList(LISTA);

	/** Mestre Elemental (NPC de treino; o mesmo tipo para os 7, que mudam pelo id salvo). */
	public static final EntityType<br.galetocraft.mestre.MestreEntity> MESTRE = registrar("mestre",
			EntityType.Builder.<br.galetocraft.mestre.MestreEntity>of(br.galetocraft.mestre.MestreEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.95f).clientTrackingRange(10));

	/** Galinha da Torcida do Terreiro: colorida e de tamanho sorteado, só existe durante a Rinha (não é salva). */
	public static final EntityType<br.galetocraft.rinha.GalinhaTorcida> GALINHA_TORCIDA = registrar("galinha_torcida",
			EntityType.Builder.<br.galetocraft.rinha.GalinhaTorcida>of(br.galetocraft.rinha.GalinhaTorcida::new, MobCategory.MISC)
					.sized(0.4f, 0.7f).noSave().clientTrackingRange(10));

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

	/** Id da espécie ("esporoco", "cocorak"...). */
	public static String id(EntityType<?> tipo) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath();
	}

	public static void registrar() {
		FabricDefaultAttributeRegistry.register(PIROCOCO, PirococoEntity.criarAtributos());
		ATRIBUTOS.forEach(FabricDefaultAttributeRegistry::register);
		FabricDefaultAttributeRegistry.register(MESTRE, br.galetocraft.mestre.MestreEntity.criarAtributos());
		FabricDefaultAttributeRegistry.register(GALINHA_TORCIDA, net.minecraft.world.entity.animal.chicken.Chicken.createAttributes());
	}

	private ModEntidades() {}
}
