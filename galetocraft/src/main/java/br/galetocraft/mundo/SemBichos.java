package br.galetocraft.mundo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

import com.mojang.serialization.MapCodec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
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
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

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
 * antes copiados para o arquivo {@value #ARQUIVO}, na pasta do mundo, e o que carregavam (o baú do burro, a sela, a espada
 * que o zumbi apanhou) fica no chão, no lugar deles.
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
	/** O que os bichos de antes carregavam. Cai no chão no fim do tick: {@link #despedir} roda no meio da carga do mundo. */
	private static final Queue<Largado> LARGADOS = new ConcurrentLinkedQueue<>();

	private record Largado(ServerLevel mundo, Vec3 onde, ItemStack pilha) {}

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
			for (Largado l; (l = LARGADOS.poll()) != null;) {
				final ItemEntity e = new ItemEntity(l.mundo(), l.onde().x, l.onde().y + 0.2, l.onde().z, l.pilha(), 0, 0, 0);
				e.setUnlimitedLifetime(); // espera quanto for preciso até alguém passar por ali
				l.mundo().addFreshEntity(e);
			}
			if (!avisar || avisado || servidor.getPlayerList().getPlayers().isEmpty())
				return;
			avisado = true;
			servidor.getPlayerList().getPlayers().forEach(p -> Recados.avisar(p, Recados.Assunto.AVISO, Textos.t("mundo.bichos_guardados", ARQUIVO), ChatFormatting.GRAY, false, null));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { // o próximo mundo aberto tem os bichos dele
			avisar = avisado = false;
			LARGADOS.clear();
		});
	}

	private static boolean guardaBicho(ItemStack pilha) {
		final Item item = pilha.getItem();
		return (item instanceof SpawnEggItem || item instanceof MobBucketItem) && doMinecraft(BuiltInRegistries.ITEM.getKey(item));
	}

	/**
	 * Um bicho salvo num mundo antigo vai deixar de existir: se era de alguém (nome, dono, coleira), guarda uma cópia dele. O
	 * que ele carregava de um jogador fica no chão.
	 */
	public static void despedir(ValueInput salvo, Level mundo) {
		if (!(mundo instanceof ServerLevel nivel))
			return;
		final CompoundTag tudo = salvo.read(TUDO).orElseGet(CompoundTag::new);
		guardar(tudo, nivel);
		final Vec3 onde = salvo.read(Entity.TAG_POS, Vec3.CODEC).orElse(null);
		if (onde == null)
			return;
		if (salvo.getBooleanOr("ChestedHorse", false)) {
			LARGADOS.add(new Largado(nivel, onde, new ItemStack(Items.CHEST)));
			for (ItemStackWithSlot i : salvo.listOrEmpty("Items", ItemStackWithSlot.CODEC))
				LARGADOS.add(new Largado(nivel, onde, i.stack()));
		}
		if (tudo.contains("leash"))
			LARGADOS.add(new Largado(nivel, onde, new ItemStack(Items.LEAD)));
		// o allay só segura o que um jogador lhe deu, e junta mais do mesmo para ele
		final boolean allay = EntityType.by(salvo).filter(t -> t == EntityType.ALLAY).isPresent();
		if (allay)
			for (ItemStack i : salvo.listOrEmpty(InventoryCarrier.TAG_INVENTORY, ItemStack.CODEC))
				LARGADOS.add(new Largado(nivel, onde, i));
		// manso ou com nome: tudo o que veste veio de alguém. Os outros só devolvem o que apanharam do chão
		final boolean deAlguem = allay || deAlguem(tudo) || salvo.getBooleanOr("Tame", false);
		final DropChances chances = salvo.read(Mob.TAG_DROP_CHANCES, DropChances.CODEC).orElse(DropChances.DEFAULT);
		final EntityEquipment veste = salvo.read(Mob.TAG_EQUIPMENT, EntityEquipment.CODEC).orElseGet(EntityEquipment::new);
		for (EquipmentSlot s : EquipmentSlot.VALUES)
			if (!veste.get(s).isEmpty() && (deAlguem || chances.isPreserved(s)))
				LARGADOS.add(new Largado(nivel, onde, veste.get(s)));
	}

	private static boolean deAlguem(CompoundTag tudo) {
		return tudo.contains("CustomName") || tudo.contains("Owner") || tudo.contains("leash");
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
		if (!deAlguem(tudo))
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
