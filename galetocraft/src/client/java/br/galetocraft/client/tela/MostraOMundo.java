package br.galetocraft.client.tela;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Uma tela que deixa o mundo à vista: ela pode pedir à câmera que recue, para um galeto grande caber inteiro, ou ter a sua própria, e dizer quem está tapando a cena. */
public interface MostraOMundo {
	/** Quantos blocos a câmera fica atrás do olho de quem joga; uma parede no caminho a segura antes. */
	default float recuo(float tick) {
		return 0;
	}

	/**
	 * Onde está uma câmera, e para onde ela olha, em graus.
	 *
	 * @param deFora ela saiu dos olhos de quem joga: o corpo dele aparece na cena
	 */
	record Camara(Vec3 onde, float giro, float desce, boolean deFora) {
		public Camara(Vec3 onde, float giro, float desce) {
			this(onde, giro, desce, false);
		}
	}

	/** De onde se vê a cena; null = do olho de quem joga. */
	default @Nullable Camara camara(float tick) {
		return null;
	}

	/** O campo de visão desta tela, em graus; 0 = o que a pessoa escolheu nas opções. */
	default float campo() {
		return 0;
	}

	/** Ele está entre a câmera e o que a tela mostra? */
	boolean tapa(Entity quem);

	/**
	 * Está colado na câmera, ou na frente da cena?
	 *
	 * @param cena  o meio dela
	 * @param larga metade da largura dela, em blocos
	 * @param perto a que distância da câmera qualquer um tapa
	 */
	static boolean noCaminho(Entity quem, Vec3 cena, double larga, double perto) {
		final Vec3 olho = Minecraft.getInstance().gameRenderer.getMainCamera().position(), la = cena.subtract(olho).multiply(1, 0, 1), ele = quem.position().subtract(olho).multiply(1, 0, 1);
		final double longe = la.length(), adiante = ele.dot(la) / longe, meia = quem.getBbWidth() / 2, fora = Math.sqrt(Math.max(0, ele.lengthSqr() - adiante * adiante)) - meia;
		return ele.length() - meia < perto || adiante > 0 && adiante - meia < longe - 0.6 && fora < larga * adiante / longe;
	}

	/** Quem tapa a cena não se desenha; no mundo ele continua ali. */
	static boolean some(Entity quem) {
		return Minecraft.getInstance().screen instanceof MostraOMundo t && t.tapa(quem);
	}
}
