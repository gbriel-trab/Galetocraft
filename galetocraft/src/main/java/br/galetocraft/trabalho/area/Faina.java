package br.galetocraft.trabalho.area;

import java.util.Locale;

import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** O que se faz numa área marcada com a estaca. */
public enum Faina implements StringRepresentable {
	/** Tira tudo, de cima para baixo, até o fundo pedido. Fundo zero: só aplaina o que passa do chão. */
	CAVAR(Talento.MINA, 0xFF3F9BE0, 32, 5),
	/** Derruba as árvores de dentro e planta de novo. */
	LENHA(Talento.LENHA, 0xFFE2582E, 0, 0),
	/** Ara, semeia e colhe. */
	ROCA(Talento.PLANTIO, 0xFFF2C230, 0, 0),
	/** Levanta um muro em volta, da altura pedida. Altura zero: um piso rente ao chão. */
	CONSTRUIR(Talento.OBRA, 0xFFA46BE0, 16, 3);

	private final Talento talento;
	private final int cor, maior, comeca;

	Faina(Talento talento, int cor, int maior, int comeca) {
		this.talento = talento;
		this.cor = cor;
		this.maior = maior;
		this.comeca = comeca;
	}

	/** Quem sabe isto é quem sabe este trabalho. */
	public Talento talento() {
		return talento;
	}

	/** A cor das bandeirinhas. */
	public int cor() {
		return cor;
	}

	/** O maior fundo, ou a maior altura (0 = não se mede). */
	public int maior() {
		return maior;
	}

	/** Com que fundo, ou altura, a área começa a ser marcada. */
	public int comeca() {
		return comeca;
	}

	/** Um dia acaba? A roça e o mato dão sempre mais. */
	public boolean acaba() {
		return maior > 0;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}

	public Component nome() {
		return Textos.t("area.faina." + id());
	}

	/** O que acontece ali, numa frase curta. */
	public Component frase() {
		return Textos.t("area.faina." + id() + ".frase");
	}
}
