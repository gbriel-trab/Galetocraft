package br.galetocraft.vila;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Uma coisa por fazer no largo de uma vila. De cada uma há dois desenhos: por fazer e feita. O que ela pede está em {@link Pedido}. */
public enum Coisa implements StringRepresentable {
	FORNO, CISTERNA, MUDA, BURACO, VARAL, LUMINARIA, TORAS, CARROCA, PAREDE, PEDREGULHO, PEIXE, CANTEIRO, FLORES, ASSADEIRA, BANQUINHO, PONTE, PIPA, BALANCA, BANCO, BERCO, ENCOMENDA, SINO,
	PALQUINHO, ESTANTE;

	static final Codec<Coisa> CODEC = StringRepresentable.fromEnum(Coisa::values);
	static final StreamCodec<ByteBuf, Coisa> NA_REDE = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Enum::ordinal);

	/** "forno", "cisterna": como ela é escrita nos dados, nos textos e nos desenhos. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}

	/** "O forno apagou" */
	public MutableComponent titulo() {
		return Textos.t("pedido." + id());
	}

	/** O que diz quem pede. */
	public MutableComponent fala() {
		return Textos.t("pedido." + id() + ".fala");
	}

	/** O que diz quem pediu, depois. */
	public MutableComponent obrigado() {
		return Textos.t("pedido." + id() + ".obrigado");
	}

	/** O bloco dela, com a frente para o norte. */
	public BlockState bloco(boolean feita) {
		return CoisaBlock.COISA.defaultBlockState().setValue(CoisaBlock.QUAL, this).setValue(CoisaBlock.FEITO, feita).setValue(CoisaBlock.FACING, Direction.NORTH);
	}

	/** Ela mesma, para desenhar numa tela ou na cabeça de um galeto. */
	public ItemStack desenho(boolean feita) {
		final ItemStack s = new ItemStack(CoisaBlock.COISA);
		s.set(DataComponents.ITEM_MODEL, GaletocraftMod.id("pedidos/" + id() + (feita ? "_feito" : "")));
		return s;
	}
}
