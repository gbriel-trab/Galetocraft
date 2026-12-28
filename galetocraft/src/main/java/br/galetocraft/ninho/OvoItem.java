package br.galetocraft.ninho;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * Um {@link Ovo} fora do ninho, numa cestinha de palha: o que se dá de presente, o que se acha no mato e o que um Mestre entrega. O
 * tempo dele está parado; clicando num ninho de choco vazio, ele volta a chocar.
 */
public final class OvoItem extends Item {
	/**
	 * O ovo que vai na cesta e quem o levou.
	 *
	 * @param de vazio = ninguém ainda: quem o puser no ninho é o primeiro dono
	 */
	public record Levado(Ovo ovo, Optional<UUID> de, String nome) {
		static final Codec<Levado> CODEC = RecordCodecBuilder.create(i -> i.group(
				Ovo.CODEC.fieldOf("ovo").forGetter(Levado::ovo),
				UUIDUtil.CODEC.optionalFieldOf("de").forGetter(Levado::de),
				Codec.STRING.optionalFieldOf("nome", "").forGetter(Levado::nome))
				.apply(i, Levado::new));

		/** O mesmo ovo é a mesma cesta: os pais guardados nele não se comparam. */
		@Override
		public boolean equals(Object outro) {
			return outro instanceof Levado l && l.ovo.id().equals(ovo.id()) && l.ovo.tempo().equals(ovo.tempo()) && l.de.equals(de);
		}

		@Override
		public int hashCode() {
			return ovo.id().hashCode();
		}
	}

	private static final DataComponentType<Levado> LEVADO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GaletocraftMod.id("ovo_levado"),
			DataComponentType.<Levado>builder().persistent(Levado.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Levado.CODEC)).build());

	public static final OvoItem ITEM = ModItens.novo("ovo_de_galeto", OvoItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());

	private OvoItem(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Ovo na mão: {}", LEVADO);
	}

	/** Este ovo na cesta. {@code quem}: de quem ele é (null = de ninguém ainda). */
	public static ItemStack com(Ovo ovo, @Nullable ServerPlayer quem) {
		final ItemStack pilha = new ItemStack(ITEM);
		pilha.set(LEVADO, new Levado(ovo, Optional.ofNullable(quem).map(ServerPlayer::getUUID), quem == null ? "" : quem.getPlainTextName()));
		pilha.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(ovo.especie()), List.of()));
		return pilha;
	}

	/** O que vai nesta cesta (null = nada, ou uma espécie que não existe mais). */
	public static @Nullable Levado em(ItemStack pilha) {
		final Levado l = pilha.get(LEVADO);
		return l == null || DadosGaletocraft.get().especie(l.ovo().especie()) == null ? null : l;
	}

	@Override
	public Component getName(ItemStack pilha) {
		final Levado l = em(pilha);
		return l == null ? super.getName(pilha) : Textos.t("ovo.nome", DadosGaletocraft.get().especie(l.ovo().especie()).nome());
	}

	@Override
	public void appendHoverText(ItemStack pilha, TooltipContext contexto, TooltipDisplay exibicao, Consumer<Component> linhas, TooltipFlag flag) {
		final Levado l = em(pilha);
		if (l != null) {
			final Ovo o = l.ovo();
			if (!o.semPais())
				linhas.accept(Textos.t("ovo.pais", nome(o.mae().get()), nome(o.pai().get())).withStyle(ChatFormatting.GOLD));
			final String mestre = Linhagem.veioDe(o.origem(), Linhagem.DO_MESTRE);
			if (mestre != null)
				linhas.accept(Textos.t("ovo.do_mestre", Textos.t("mestres.do." + mestre)).withStyle(ChatFormatting.LIGHT_PURPLE));
			else if (o.semPais())
				linhas.accept(Textos.t("ovo.achado").withStyle(ChatFormatting.GREEN));
			linhas.accept((o.falta(0) <= 0 ? Textos.t("ovo.pronto") : Textos.t("ovo.falta", Math.ceilDiv(o.falta(0), 1200))).withStyle(ChatFormatting.GRAY));
		}
		linhas.accept(Component.translatable(getDescriptionId() + ".dica").withStyle(ChatFormatting.GRAY));
	}

	private static Component nome(Guardado g) {
		return Component.literal(g.individuo().sexo().simbolo + " ").append(Apelidos.nome(g));
	}

	/** Só para as cenas de teste: a mesma cesta, vinda de outra pessoa. */
	public static ItemStack testeDe(ItemStack pilha, String nome) {
		final ItemStack outra = pilha.copy();
		outra.set(LEVADO, new Levado(em(pilha).ovo(), Optional.of(new UUID(7, 7)), nome));
		return outra;
	}

	/** Para a aba do criativo: um de cada galeto que faz ninho, como os que se acham no mato. */
	public static List<ItemStack> exemplos() {
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(NinhoRegras::fazNinho).map(OvoItem::exemplo).toList();
	}

	private static ItemStack exemplo(Especie e) {
		return com(Ovo.achado(e, "minecraft:plains"), null);
	}
}
