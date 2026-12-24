package br.galetocraft.client.mapa;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Uma coisa parada do mapa: um lugar que o jogo contou, ou uma marca que a pessoa pôs.
 *
 * @param nota a marca, ou null se é um lugar do jogo
 */
public record Marco(String tipo, Identifier desenho, ResourceKey<Level> mundo, BlockPos onde, Component nome, @Nullable Nota nota) {
	static Marco de(Lugar l) {
		return new Marco(l.tipo(), desenho("lugar_" + l.tipo()), l.mundo(), l.onde(), l.nome(), null);
	}

	static Marco de(Nota n) {
		return new Marco("nota", desenhoDaNota(n.desenho()), n.mundo(), n.onde(), n.nome().isEmpty() ? Textos.t("mapa.nota") : Component.literal(n.nome()), n);
	}

	private static Identifier desenho(String nome) {
		return GaletocraftMod.id("mapa/" + nome);
	}

	public static Identifier desenhoDaNota(int qual) {
		return desenho("nota_" + qual);
	}

	public Vec3 meio() {
		return Vec3.atBottomCenterOf(onde);
	}

	/** Vale a viagem: de longe, aparece na beira dos mapas, mostrando o lado. */
	public boolean importante() {
		return tipo.equals("mestre") || tipo.equals("vila");
	}

	/** A banca de um comerciante: uma cidade tem muitas, bem juntas. */
	boolean banca() {
		return tipo.equals("comerciante");
	}

	/** É o mesmo lugar, mesmo que o nome ou o desenho tenham mudado? */
	public boolean mesmo(@Nullable Marco outro) {
		return outro != null && tipo.equals(outro.tipo) && mundo == outro.mundo && onde.equals(outro.onde);
	}
}
