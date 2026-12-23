package br.galetocraft.mundo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.stream.Collectors;

import com.mojang.serialization.MapCodec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Só galetos no mundo (pedido do dono, 23/12/2026): nenhum bicho do próprio Minecraft existe mais no jogo. Nem animal, nem
 * monstro, nem aldeão, nem dragão.
 * <p>
 * O Minecraft já sabe lidar com um tipo de criatura desligado: {@code EntityType.create} devolve null e cada parte do jogo
 * segue sem ela. É essa porta que os mixins fecham (EntityTypeMixin); a outra, a de entrada no mundo
 * (PersistentEntitySectionManagerMixin), pega o que alguém criar por fora. Galetos, Mestres, galinhas da torcida, jogadores,
 * suportes de armadura, barcos e quadros não são afetados, nem criaturas de outros mods.
 * <p>
 * Em mundo de antes desta versão, os bichos somem quando o pedaço do mundo carrega. Os que tinham nome, dono ou coleira são
 * antes copiados para o arquivo {@value #ARQUIVO}, na pasta do mundo.
 */
public final class SemBichos {
	static final String ARQUIVO = "galetocraft_bichos_guardados.txt";
	private static final MapCodec<CompoundTag> TUDO = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);
	/** O que tem vida mas não é bicho. */
	private static final Set<EntityType<?>> FICAM = Set.of(EntityType.PLAYER, EntityType.ARMOR_STAND, EntityType.MANNEQUIN);

	private static volatile Set<EntityType<?>> fora;
	/** Alguém com nome ou dono foi copiado para o arquivo nesta sessão e os jogadores ainda não foram avisados. */
	private static volatile boolean avisar;
	private static boolean avisado;

	private SemBichos() {}

	/** Os tipos que não existem mais: tudo o que tem vida no Minecraft, menos {@link #FICAM}. */
	private static Set<EntityType<?>> fora() {
		Set<EntityType<?>> f = fora;
		if (f == null)
			fora = f = BuiltInRegistries.ENTITY_TYPE.stream()
					.filter(t -> doMinecraft(BuiltInRegistries.ENTITY_TYPE.getKey(t)) && DefaultAttributes.hasSupplier(t) && !FICAM.contains(t))
					.collect(Collectors.toUnmodifiableSet());
		return f;
	}

	private static boolean doMinecraft(Identifier id) {
		return Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace());
	}

	/** É um tipo de bicho do Minecraft? */
	public static boolean bicho(EntityType<?> tipo) {
		return fora().contains(tipo);
	}

	/** É um bicho do Minecraft? */
	public static boolean bicho(Object entidade) {
		return entidade instanceof Mob m && bicho(m.getType());
	}

	public static void registrar() {
		// não gasta tempo sorteando quem não pode nascer
		BiomeModifications.create(GaletocraftMod.id("sem_bichos")).add(ModificationPhase.REMOVALS, BiomeSelectors.all(),
				ctx -> ctx.getSpawnSettings().removeSpawns((categoria, entrada) -> bicho(entrada.type())));
		// a tela de Progressos deixa de pedir o que só dava para fazer com eles (a lista está em resourcepacks/so_galetos)
		ResourceLoader.registerBuiltinPack(GaletocraftMod.id("so_galetos"), FabricLoader.getInstance().getModContainer(GaletocraftMod.MOD_ID).orElseThrow(),
				PackActivationType.ALWAYS_ENABLED);
		// nem ovo gerador nem balde de bicho no modo criativo
		ItemGroupEvents.MODIFY_ENTRIES_ALL.register((aba, entradas) -> {
			entradas.getDisplayStacks().removeIf(SemBichos::guardaBicho);
			entradas.getSearchTabStacks().removeIf(SemBichos::guardaBicho);
		});
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			if (!avisar || avisado || servidor.getPlayerList().getPlayers().isEmpty())
				return;
			avisado = true;
			servidor.getPlayerList().broadcastSystemMessage(Textos.t("mundo.bichos_guardados", ARQUIVO).withStyle(ChatFormatting.GRAY), false);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> avisar = avisado = false); // o próximo mundo aberto tem os bichos dele
	}

	private static boolean guardaBicho(ItemStack pilha) {
		final Item item = pilha.getItem();
		return (item instanceof SpawnEggItem || item instanceof MobBucketItem) && doMinecraft(BuiltInRegistries.ITEM.getKey(item));
	}

	/** Um bicho salvo num mundo antigo vai deixar de existir: se era de alguém (nome, dono, coleira), guarda uma cópia dele. */
	public static void despedir(ValueInput salvo, Level mundo) {
		if (mundo instanceof ServerLevel nivel)
			salvo.read(TUDO).ifPresent(tudo -> guardar(tudo, nivel));
	}

	/** O mesmo para quem está guardado dentro de um bloco (a abelha na colmeia). Devolve false se não é um bicho do Minecraft. */
	public static boolean despedir(TypedEntityData<EntityType<?>> salvo, Level mundo) {
		if (!bicho(salvo.type()))
			return false;
		if (mundo instanceof ServerLevel nivel) {
			final CompoundTag tudo = salvo.copyTagWithoutId();
			tudo.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(salvo.type()).toString());
			guardar(tudo, nivel);
		}
		return true;
	}

	private static void guardar(CompoundTag tudo, ServerLevel nivel) {
		if (!(tudo.contains("CustomName") || tudo.contains("Owner") || tudo.contains("leash")))
			return;
		final Path arquivo = nivel.getServer().getWorldPath(LevelResource.ROOT).resolve(ARQUIVO);
		try {
			Files.writeString(arquivo, nivel.dimension().identifier() + " " + tudo + System.lineSeparator(), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			avisar = true;
		} catch (IOException e) {
			GaletocraftMod.LOGGER.error("Não deu para guardar a cópia de um bicho em {}: {}", arquivo, tudo, e);
		}
	}

	/** Barra na entrada do mundo quem foi criado sem passar pelo EntityType. */
	public static boolean barrar(Object entidade) {
		if (!bicho(entidade))
			return false;
		final Entity e = (Entity) entidade;
		e.stopRiding();
		e.ejectPassengers();
		return true;
	}
}
