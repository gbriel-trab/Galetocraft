package br.galetocraft.trabalho.obra;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Os sete materiais de uma obra. O que vale cada um está em {@link Custos}. */
public enum Material {
	MADEIRA, PEDRA, BARRO, VIDRO, PANO, METAL, LUZ;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static @Nullable Material de(String id) {
		for (Material m : values())
			if (m.id().equals(id))
				return m;
		return null;
	}

	public Component nome() {
		return Textos.t("obra.material." + id());
	}

	/** O desenho de 16×16 deste material. */
	public Identifier desenho() {
		return GaletocraftMod.id("obra/" + id());
	}
}
