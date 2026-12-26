package br.galetocraft.client.tela;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Uma tela que deixa o mundo à vista: ela pode pedir à câmera que recue, para um galeto grande caber inteiro, e dizer quem está tapando a cena. */
public interface MostraOMundo {
	/** Quantos blocos a câmera fica atrás do olho de quem joga; uma parede no caminho a segura antes. */
	default float recuo(float tick) {
		return 0;
	}

	/** Ele está entre a câmera e o que a tela mostra? */
	boolean tapa(Entity quem);

	/** Quem tapa a cena não se desenha; no mundo ele continua ali. */
	static boolean some(Entity quem) {
		return Minecraft.getInstance().screen instanceof MostraOMundo t && t.tapa(quem);
	}
}
