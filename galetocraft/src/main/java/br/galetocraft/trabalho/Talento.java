package br.galetocraft.trabalho;

import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Um trabalho que um galeto sabe fazer. Quem sabe o quê, e de que nível, está em {@link Talentos}. */
public enum Talento {
	OBRA, LENHA, MINA, PLANTIO, REGA, FOGO, ENERGIA, CARGA, PESCA, CUIDADO;

	/** "obra", "lenha": como ele é escrito nos dados, nos textos e nos desenhos. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static @Nullable Talento de(String id) {
		for (Talento t : values())
			if (t.id().equals(id))
				return t;
		return null;
	}

	/** "Obra", "Lenha", na língua de quem lê. */
	public Component nome() {
		return Textos.t("trabalho.talento." + id());
	}

	/** O que ele faz, numa frase curta (para a dica do desenho). */
	public Component frase() {
		return Textos.t("trabalho.talento." + id() + ".frase");
	}

	/** O desenho de 16 x 16 (sprite de interface). */
	public Identifier desenho() {
		return GaletocraftMod.id("trabalho/" + id());
	}
}
