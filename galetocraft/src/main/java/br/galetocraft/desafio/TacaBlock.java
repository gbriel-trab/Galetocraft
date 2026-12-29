package br.galetocraft.desafio;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A taça de quem ganhou uma {@link Copa}: na chapa, o nome da pessoa e o do galeto do último golpe; na alça, a fita do elemento dele. */
public final class TacaBlock extends BlocoDoTerreiro implements EntityBlock {
	/**
	 * O que está escrito nela.
	 *
	 * @param dono    o nome da pessoa
	 * @param especie a do galeto que deu o último golpe
	 * @param apelido o nome de guerra dele, se tem um
	 */
	public record Gravado(String dono, String especie, String apelido) {
		public static final Gravado NINGUEM = new Gravado("", "", "");
		public static final Codec<Gravado> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("dono", "").forGetter(Gravado::dono),
				Codec.STRING.optionalFieldOf("especie", "").forGetter(Gravado::especie), Codec.STRING.optionalFieldOf("apelido", "").forGetter(Gravado::apelido)).apply(i, Gravado::new));
		static final StreamCodec<ByteBuf, Gravado> NA_REDE = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Gravado::dono, ByteBufCodecs.stringUtf8(64), Gravado::especie,
				ByteBufCodecs.stringUtf8(96), Gravado::apelido, Gravado::new);

		static Gravado de(String dono, Guardado g) {
			return new Gravado(dono, g.especie(), g.memoria().apelido());
		}

		public boolean vazio() {
			return dono.isEmpty();
		}

		/** "Trovão", ou "Cocórvolt" se ele não tem nome de guerra. */
		public String galeto() {
			final String proprio = br.galetocraft.captura.Apelidos.proprio(apelido), guerra = br.galetocraft.captura.Apelidos.guerra(apelido);
			return !proprio.isEmpty() ? proprio : guerra.isEmpty() ? br.galetocraft.captura.Apelidos.chamado(especie, "") : guerra;
		}
	}

	/** A cor da fita na alça. */
	public enum Fita implements StringRepresentable {
		FOGO, AGUA, PLANTA, TERRA, AR, ELETRICO, NEUTRO, GELO, ESCURIDAO;

		static Fita de(String especie) {
			final Especie e = DadosGaletocraft.get().especie(especie);
			return e == null || e.elementos().isEmpty() ? NEUTRO : de(e.elementos().getFirst());
		}

		private static Fita de(Elemento e) {
			return valueOf(e.name());
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static TacaBlock TACA;
	public static final EnumProperty<Fita> FITA = EnumProperty.create("fita", Fita.class);
	public static final DataComponentType<Gravado> GRAVADO = DataComponentType.<Gravado>builder().persistent(Gravado.CODEC).networkSynchronized(Gravado.NA_REDE).build();
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(Shapes.or(box(3, 0, 3, 13, 3, 13), box(6, 3, 6, 10, 8, 10), box(2, 8, 4, 14, 15.6, 12)));

	private TacaBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(FITA, Fita.NEUTRO));
	}

	static void registrar() {
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GaletocraftMod.id("gravado"), GRAVADO);
		TACA = ModBlocos.registrar("taca_da_copa", TacaBlock::new, propriedades().mapColor(MapColor.GOLD).sound(SoundType.COPPER), ModBlocos.comDica("taca_da_copa").stacksTo(1).rarity(Rarity.RARE));
		TacaMemoria.TIPO = ModBlocos.memoria("taca_da_copa", TacaMemoria::new, TACA);
	}

	/** A taça de quem ganhou, já gravada. */
	static ItemStack gravada(Gravado g) {
		final ItemStack i = new ItemStack(TACA);
		i.set(GRAVADO, g);
		i.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(FITA, Fita.de(g.especie())));
		i.set(DataComponents.LORE, new ItemLore(List.of(linha("copa.taca.dono", g.dono(), ChatFormatting.GOLD), linha("copa.taca.golpe", g.galeto(), ChatFormatting.GRAY))));
		return i;
	}

	private static MutableComponent linha(String chave, String quem, ChatFormatting cor) {
		return Textos.t(chave, quem).withStyle(s -> s.withItalic(false).withColor(cor));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(FITA);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	/** Um clique diz de quem ela é, para quem não consegue ler a chapa. */
	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p && mundo.getBlockEntity(onde) instanceof TacaMemoria t && !t.gravado().vazio())
			p.displayClientMessage(Component.empty().append(Textos.t("copa.taca.dono", t.gravado().dono())).append(" · ").append(Textos.t("copa.taca.golpe", t.gravado().galeto()))
					.withStyle(ChatFormatting.GOLD), true);
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new TacaMemoria(onde, estado);
	}
}
