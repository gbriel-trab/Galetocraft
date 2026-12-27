package br.galetocraft.foto;

import java.util.List;
import java.util.Locale;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** Como o galeto saiu na foto. As figuras de cada uma estão em textures/gui/foto (ferramentas/gerar_fotos.py). */
public enum Pose implements StringRepresentable {
	PARADO, OLHANDO, CANTANDO, EXIBINDO, DANCANDO, CORRENDO, ANDANDO, VOANDO, BRIGANDO, CISCANDO, BOCEJANDO, DEITADO, DORMINDO, TRABALHANDO;

	/** As que o fotógrafo da praça oferece, na ordem das setas: o galeto as faz de verdade em cima do tapete. */
	public static final List<Pose> DO_ESTUDIO = List.of(OLHANDO, CANTANDO, EXIBINDO, DANCANDO, BRIGANDO, VOANDO, CISCANDO, BOCEJANDO, DEITADO, DORMINDO);

	public static final Codec<Pose> CODEC = StringRepresentable.fromEnum(Pose::values);
	public static final StreamCodec<ByteBuf, Pose> REDE = ByteBufCodecs.idMapper(ByIdMap.continuous(Pose::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Pose::ordinal);

	/** O nome dela nos arquivos e nos textos ("foto.pose.cantando"). */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}
}
