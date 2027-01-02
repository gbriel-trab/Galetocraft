package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Nado;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Registro das criaturas do Galetocraft. */
public final class ModEntidades {
	private static final Map<EntityType<GaloEntity>, AttributeSupplier.Builder> ATRIBUTOS = new LinkedHashMap<>();
	private static final List<EntityType<GaloEntity>> LISTA = new ArrayList<>();
	/** Quem é desenhado maior que a caixa: a asa erguida passa por cima dela (altura do desenho, em blocos). */
	private static final Map<String, Float> DESENHO = Map.of("nidharok", 6.0f);

	// ---- As espécies aprovadas (modelos/aprovados), pela ordem em que foram criadas (a do Galetário é outra: DadosGaletocraft#especies).
	// galo(id, largura e altura da caixa em blocos, imune a fogo, vida, velocidade, dano)
	// O modelo é desenhado com a ALTURA da caixa (GaloRenderer mede e escala), então a altura daqui é o tamanho no jogo.
	// ferramentas/integrar_aprovados.py e ferramentas/animacao/gerar.py leem estas linhas (altura e velocidade).
	/** #001 Pirococó, o galo-fênix das chamas (da altura do Renacocó, pedido do dono em 01/01/2027; imune a fogo). */
	public static final EntityType<GaloEntity> PIROCOCO = galo("pirococo", 0.96f, 2.5f, true, 40, 0.27, 6);
	/** #002 Cocórrego, o Galo do Mar (pesado e resistente). */
	public static final EntityType<GaloEntity> COCORREGO = galo("cocorrego", 1.2f, 2.75f, false, 52, 0.22, 7);
	/** #003 Esporocó, a galoa das plantas tóxicas. */
	public static final EntityType<GaloEntity> ESPOROCO = galo("esporoco", 0.93f, 1.75f, false, 36, 0.26, 4);
	/** #004 Cocórak, o colosso das dunas (3,5 blocos, decidido pelo dono em 22/11/2026). */
	public static final EntityType<GaloEntity> COCORAK = galo("cocorak", 1.65f, 3.5f, false, 60, 0.22, 9);
	/** #005 Cocórion, o Espadachim dos Vendavais (no máximo 2 blocos, pedido do dono em 27/11/2026). */
	public static final EntityType<GaloEntity> COCORION = galo("cocorion", 0.75f, 2.0f, false, 36, 0.30, 8);
	/** #006 Cocórvolt, o Senhor da Tempestade. */
	public static final EntityType<GaloEntity> COCORVOLT = galo("cocorvolt", 1.2f, 2.6f, false, 34, 0.30, 5);
	/** #007 Taturico, o galo-tatu das rochas. */
	public static final EntityType<GaloEntity> TATURICO = galo("taturico", 0.75f, 1.2f, false, 50, 0.23, 5);
	/** #008 Axococó, o galo-axolote das águas. */
	public static final EntityType<GaloEntity> AXOCOCO = galo("axococo", 0.72f, 1.15f, false, 38, 0.26, 4);
	/** #009 Vagaló, o galo-vaga-lume veloz. */
	public static final EntityType<GaloEntity> VAGALO = galo("vagalo", 0.66f, 1.2f, false, 30, 0.33, 4);
	/** #010 Morcegalo, o galo-morcego das sombras. */
	public static final EntityType<GaloEntity> MORCEGALO = galo("morcegalo", 0.9f, 1.25f, false, 34, 0.29, 6);
	/** #011 Espinhocó, o galo-espinho da floresta. */
	public static final EntityType<GaloEntity> ESPINHOCO = galo("espinhoco", 0.78f, 1.25f, false, 44, 0.24, 5);
	/** #012 Salambrasa, o galo-salamandra das brasas (imune a fogo). */
	public static final EntityType<GaloEntity> SALAMBRASA = galo("salambrasa", 0.9f, 1.1f, true, 42, 0.26, 7);
	/** #013 Quartzaló, o galo dos cristais. */
	public static final EntityType<GaloEntity> QUARTZALO = galo("quartzalo", 0.8f, 1.5f, false, 43, 0.24, 5);
	/** #014 Carangocó, o galo-caranguejo. */
	public static final EntityType<GaloEntity> CARANGOCO = galo("carangoco", 0.95f, 1.5f, false, 46, 0.24, 6);
	/** #015 Faíscocó, o galo das faíscas (imune a fogo). */
	public static final EntityType<GaloEntity> FAISCOCO = galo("faiscoco", 0.8f, 1.55f, true, 36, 0.29, 6);
	/** #016 Libelocó, o galo-libélula (paira: não tem pernas). */
	public static final EntityType<GaloEntity> LIBELOCO = galo("libeloco", 0.7f, 1.5f, false, 32, 0.32, 4);
	/** #017 Castorocó, o galo-castor. */
	public static final EntityType<GaloEntity> CASTOROCO = galo("castoroco", 0.95f, 1.34f, false, 46, 0.22, 6);
	/** #018 Mariposocó, o galo-mariposa (imune a fogo). */
	public static final EntityType<GaloEntity> MARIPOSOCO = galo("mariposoco", 0.85f, 1.65f, true, 34, 0.28, 5);
	/** #019 Renacocó, o curandeiro das três chamas (imune a fogo). O Pirococó tem a mesma altura: mudou um, mude o outro. */
	public static final EntityType<GaloEntity> RENACOCO = galo("renacoco", 0.96f, 2.5f, true, 60, 0.28, 5);
	/** #020 Frankocó, o galo remendado (altura provisória). */
	public static final EntityType<GaloEntity> FRANKOCO = galo("frankoco", 1.3f, 2.88f, false, 58, 0.21, 9);
	/** #021 Cabacocó, a casa assombrada (altura provisória). */
	public static final EntityType<GaloEntity> CABACOCO = galo("cabacoco", 1.1f, 2.69f, false, 48, 0.22, 6);
	/** #022 Sirenocó, a cantora das marés (altura provisória). */
	public static final EntityType<GaloEntity> SIRENOCO = galo("sirenoco", 0.85f, 2.44f, false, 40, 0.28, 6);
	/** #023 Quetzalcocó, a serpente emplumada (Lendário Original; altura provisória). */
	public static final EntityType<GaloEntity> QUETZALCOCO = galo("quetzalcoco", 1.4f, 3.25f, false, 120, 0.29, 12);
	/** #024 Wukocó, o rei da nuvem dourada (altura com a nuvem; ficha provisória). */
	public static final EntityType<GaloEntity> WUKOCO = galo("wukoco", 1.1f, 2.97f, false, 70, 0.30, 9);

	// Os cinco de 27/12/2026 vêm no tamanho em que foram aprovados.
	/** #025 Garnaparte, o Imperador do Poleiro (garnisé). */
	public static final EntityType<GaloEntity> GARNAPARTE = galo("garnaparte", 0.65f, 1.2f, false, 36, 0.29, 5);
	/** #026 Karakanto, o Titereiro de Laca. */
	public static final EntityType<GaloEntity> KARAKANTO = galo("karakanto", 0.9f, 1.9f, false, 50, 0.25, 8);
	/** #027 Alvorante, o Galo do Eclipse. */
	public static final EntityType<GaloEntity> ALVORANTE = galo("alvorante", 0.95f, 2.6f, false, 44, 0.29, 8);
	/** #028 Esporacus, o Rebelde da Rinha (imune a fogo: já fugiu do espeto). */
	public static final EntityType<GaloEntity> ESPORACUS = galo("esporacus", 0.85f, 1.82f, true, 42, 0.29, 7);
	/** #029 Kintsugema, o Vaso que Não se Rendeu. */
	public static final EntityType<GaloEntity> KINTSUGEMA = galo("kintsugema", 1.0f, 1.75f, false, 48, 0.23, 5);
	/** #030 Cisnevão, o Guardião da Aurora: o inicial de Gelo. */
	public static final EntityType<GaloEntity> CISNEVAO = galo("cisnevao", 0.95f, 2.42f, false, 50, 0.25, 6);
	/** #031 Corvéu, o Senhor dos Corvos: o inicial de Escuridão. */
	public static final EntityType<GaloEntity> CORVEU = galo("corveu", 0.95f, 2.54f, false, 42, 0.29, 8);
	/** #032 Alectarion, o General das Oito Voltas: a coroa de pedra conta na altura. */
	public static final EntityType<GaloEntity> ALECTARION = galo("alectarion", 1.15f, 3.08f, false, 58, 0.21, 7);

	// As primeiras formas (28/12/2026), no tamanho em que foram aprovadas: pouco mais de um bloco.
	/** #033 Cinerim, a primeira forma do Pirococó (imune a fogo, como ele). */
	public static final EntityType<GaloEntity> CINERIM = galo("cinerim", 0.75f, 1.17f, true, 24, 0.27, 4);
	/** #034 Marulino, a primeira forma do Cocórrego. */
	public static final EntityType<GaloEntity> MARULINO = galo("marulino", 0.8f, 1.1f, false, 30, 0.24, 4);
	/** #035 Oleana, a primeira forma da Esporocó. */
	public static final EntityType<GaloEntity> OLEANA = galo("oleana", 0.75f, 1.15f, false, 22, 0.26, 3);

	/** #036 Dunico, a primeira forma do Cocórak. */
	public static final EntityType<GaloEntity> DUNICO = galo("dunico", 0.8f, 1.16f, false, 34, 0.24, 5);
	/** #037 Ventisco, a primeira forma do Cocórion. */
	public static final EntityType<GaloEntity> VENTISCO = galo("ventisco", 0.75f, 1.2f, false, 22, 0.30, 5);
	/** #038 Trovim, a primeira forma do Cocórvolt: o chapéu conta na altura. */
	public static final EntityType<GaloEntity> TROVIM = galo("trovim", 0.8f, 1.11f, false, 20, 0.30, 3);
	/** #039 Cisneve, a primeira forma do Cisnevão. */
	public static final EntityType<GaloEntity> CISNEVE = galo("cisneve", 0.75f, 1.14f, false, 30, 0.25, 4);
	/** #040 Corvino, a primeira forma do Corvéu. */
	public static final EntityType<GaloEntity> CORVINO = galo("corvino", 0.75f, 1.14f, false, 25, 0.29, 5);

	/** #041 Vésperon, o Cavaleiro da Véspera: 1,90 bloco até a crista, como foi aprovado. */
	public static final EntityType<GaloEntity> VESPERON = galo("vesperon", 0.95f, 1.9f, false, 54, 0.27, 9);

	// A turma do mar e o Nidhárok (31/12/2026), no tamanho em que foram aprovados.
	/** #042 Tartugalo, o Navegante: anda com as quatro nadadeiras. */
	public static final EntityType<GaloEntity> TARTUGALO = galo("tartugalo", 1.0f, 1.3f, false, 46, 0.22, 5);
	/** #043 Polvocó, o Mestre do Disfarce: oito tentáculos. */
	public static final EntityType<GaloEntity> POLVOCO = galo("polvoco", 0.8f, 1.15f, false, 34, 0.27, 5);
	/** #044 Baiacó, o Balão Espinhoso: anda quicando na barriga. */
	public static final EntityType<GaloEntity> BAIACO = galo("baiaco", 0.8f, 1.0f, false, 42, 0.24, 5);
	/** #045 Martélion, o Gladiador Oceânico: nada um palmo acima do chão. */
	public static final EntityType<GaloEntity> MARTELION = galo("martelion", 0.95f, 1.6f, false, 46, 0.29, 7);
	/** #046 Morsgard, o Guardião dos Fiordes: arrasta a barriga como foca. */
	public static final EntityType<GaloEntity> MORSGARD = galo("morsgard", 1.35f, 1.98f, false, 56, 0.22, 7);
	/** #047 Medusíria, a Bailarina das Marés: flutua como água-viva. */
	public static final EntityType<GaloEntity> MEDUSIRIA = galo("medusiria", 1.0f, 2.49f, false, 36, 0.28, 5);
	/** #048 Abissolume, a Luz do Abismo. */
	public static final EntityType<GaloEntity> ABISSOLUME = galo("abissolume", 1.05f, 1.54f, false, 42, 0.27, 7);
	/** #049 Glacibala, a Ilha Errante (a ilha conta na altura). A ficha é provisória. */
	public static final EntityType<GaloEntity> GLACIBALA = galo("glacibala", 2.0f, 3.09f, false, 64, 0.22, 8);
	/** #050 Orcarrasco, o Executor dos Mares (o vapor conta na altura; imune a fogo). A ficha é provisória. */
	public static final EntityType<GaloEntity> ORCARRASCO = galo("orcarrasco", 1.35f, 3.09f, true, 54, 0.27, 9);
	/** #051 Nidhárok, o Devorador do Abismo: 6 blocos até a ponta da asa erguida, e a caixa só até a cabeça (ver DESENHO). A ficha é provisória. */
	public static final EntityType<GaloEntity> NIDHAROK = galo("nidharok", 2.6f, 4.2f, true, 120, 0.27, 12);

	/** #052 Abissário, o Capitão dos Naufrágios (02/01/2027): 2 blocos até a crista, como foi aprovado. A ficha é provisória. */
	public static final EntityType<GaloEntity> ABISSARIO = galo("abissario", 1.0f, 2.0f, false, 52, 0.27, 8);

	/** A altura que o modelo desta espécie tem no jogo, em blocos: a da caixa, menos em quem tem asa erguida. */
	public static float alturaDoDesenho(EntityType<?> tipo) {
		return DESENHO.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath(), tipo.getHeight());
	}

	/** Todas as espécies, pela ordem de criação (#001 a #052). */
	public static final List<EntityType<GaloEntity>> GALOS = Collections.unmodifiableList(LISTA);

	/** Mestre Elemental (NPC de treino; o mesmo tipo para os 7, que mudam pelo id salvo). */
	public static final EntityType<br.galetocraft.mestre.MestreEntity> MESTRE = registrar("mestre",
			EntityType.Builder.<br.galetocraft.mestre.MestreEntity>of(br.galetocraft.mestre.MestreEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.95f).fireImmune().clientTrackingRange(10));

	/** Galinha da Torcida do Terreiro: colorida e de tamanho sorteado, só existe durante a Rinha (não é salva). */
	public static final EntityType<br.galetocraft.rinha.GalinhaTorcida> GALINHA_TORCIDA = registrar("galinha_torcida",
			EntityType.Builder.<br.galetocraft.rinha.GalinhaTorcida>of(br.galetocraft.rinha.GalinhaTorcida::new, MobCategory.MISC)
					.sized(0.4f, 0.7f).noSave().clientTrackingRange(10));

	private static EntityType<GaloEntity> galo(String nome, float largura, float altura, boolean imuneAFogo,
			double vida, double velocidade, double dano) {
		// o cliente os conhece a até 128 blocos (o jogo já os apaga daí para lá): é o alcance do mapa
		EntityType.Builder<GaloEntity> builder = EntityType.Builder.of(GaloEntity::new, MobCategory.CREATURE)
				.sized(largura, altura).clientTrackingRange(8);

		if (imuneAFogo)
			builder = builder.fireImmune();
		if (DESENHO.containsKey(nome)) // o nome, por cima da asa
			builder = builder.nameTagOffset(DESENHO.get(nome));

		final EntityType<GaloEntity> tipo = registrar(nome, builder);
		ATRIBUTOS.put(tipo, GaloEntity.criarAtributos(vida, velocidade, dano).add(Attributes.WATER_MOVEMENT_EFFICIENCY, Nado.sabe(nome) ? 1 : 0));
		LISTA.add(tipo);
		return tipo;
	}

	/**
	 * Registra um tipo de entidade do mod. Cada parte do jogo registra as suas na própria classe; as que têm vida também
	 * precisam de {@code FabricDefaultAttributeRegistry.register}.
	 */
	public static <T extends Entity> EntityType<T> registrar(String nome, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> chave = ResourceKey.create(Registries.ENTITY_TYPE, GaletocraftMod.id(nome));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, chave, builder.build(chave));
	}

	/** Id da espécie ("esporoco", "cocorak"...). */
	public static String id(EntityType<?> tipo) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath();
	}

	public static void registrar() {
		ATRIBUTOS.forEach(FabricDefaultAttributeRegistry::register);
		FabricDefaultAttributeRegistry.register(MESTRE, br.galetocraft.mestre.MestreEntity.criarAtributos());
		FabricDefaultAttributeRegistry.register(GALINHA_TORCIDA, net.minecraft.world.entity.animal.chicken.Chicken.createAttributes());
	}

	private ModEntidades() {}
}
