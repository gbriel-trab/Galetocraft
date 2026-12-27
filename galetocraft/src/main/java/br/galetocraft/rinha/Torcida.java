package br.galetocraft.rinha;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/**
 * Torcida do Terreiro (03/12/2026, no lugar da Mira anatômica, que não decidia lutas curtas).
 * <p>
 * Cada galista tem a sua torcida, de 0 a {@link #PONTA}. O indomado não tem: é bicho do mato. Ela enche com o
 * espetáculo do próprio bando (golpe que o bando ainda não usou nesta Rinha, golpe super eficaz, golpe forte, esquiva,
 * estado aplicado, bravura e nocaute) e com o empurrão do azarão (perder um galeto). Cheia, acende o <b>Embalo</b>: o
 * jogador escolhe o golpe embalado, que age primeiro, causa +50% de dano e não pode ser esquivado; depois a torcida
 * volta a zero. A torcida do jogador acompanha o galista de uma Rinha para outra (anexo persistente); a do Mestre
 * começa vazia em cada treino.
 * <p>
 * Números medidos em ferramentas/simular_torcida.py (kits do nível 35): Embalo a cada ~2,5 Rinhas contra indomado
 * (+5 pontos de vitória) e ~1,3 por lado num treino 3×3.
 */
public final class Torcida {
	public static final int PONTA = 100;
	/** Golpe inédito +20, perder um galeto +50, todo o resto (até o grito do amigo no feno) +10. */
	public static final int INEDITO = 20, SUPER_EFICAZ = 10, GOLPE_FORTE = 10, ESQUIVA = 10, ESTADO = 10, BRAVURA = 10,
			NOCAUTE = 10, AZARAO = 50, GRITO = 10;
	/** Golpe forte: dano de uma ação de pelo menos esta fração do Vigor máximo do alvo. Bravura: Vigor até esta fração. */
	public static final double FRACAO_FORTE = 0.50, FRACAO_BRAVURA = 0.25;
	/** Golpe embalado: +50% de dano, age primeiro e não pode ser esquivado. */
	public static final double EMBALO_DANO = 0.5;

	/** A torcida do jogador fica guardada com ele (passa de uma Rinha para outra e sobrevive à morte). */
	public static final AttachmentType<Integer> TIPO = AttachmentRegistry.create(GaletocraftMod.id("torcida"),
			b -> b.persistent(Codec.INT).initializer(() -> 0).copyOnDeath());

	private int valor;

	public Torcida(int valor) {
		this.valor = Math.max(0, Math.min(PONTA, valor));
	}

	public static Torcida de(Player jogador) {
		return new Torcida(jogador.getAttachedOrElse(TIPO, 0));
	}

	public void salvar(Player jogador) {
		jogador.setAttached(TIPO, valor);
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Torcida do Terreiro: {}", TIPO);
	}

	public int valor() {
		return valor;
	}

	/** Cheia: o Embalo está aceso (não enche mais até ser usado). */
	public boolean acesa() {
		return valor >= PONTA;
	}

	/** Enche (n > 0) ou esfria (n < 0). Devolve true se acabou de encher agora. */
	public boolean empurrar(int n) {
		if (n == 0 || n > 0 && acesa())
			return false;
		final boolean antes = acesa();
		valor = Math.max(0, Math.min(PONTA, valor + n));
		return !antes && acesa();
	}

	/** Usa o Embalo: a torcida volta a zero. Devolve false se ela não estava cheia. */
	public boolean usar() {
		if (!acesa())
			return false;
		valor = 0;
		return true;
	}
}
