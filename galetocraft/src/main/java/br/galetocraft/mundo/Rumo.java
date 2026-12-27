package br.galetocraft.mundo;

import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Para que lado fica um lugar, por escrito: "ao norte", "a nordeste"... O norte do Minecraft é o z que diminui. */
public final class Rumo {
	private Rumo() {}

	public static Component nome(Vec3 daqui, BlockPos la) {
		return Textos.t("comercio.rumo." + de(la.getX() + 0.5 - daqui.x, la.getZ() + 0.5 - daqui.z));
	}

	/** Quantos blocos até lá, em conta redonda e sem contar a altura: quem anda não sabe se a praça fica no alto do morro. */
	public static int longe(Vec3 daqui, BlockPos la) {
		return Math.max(10, Mth.roundToward((int) Math.hypot(la.getX() + 0.5 - daqui.x, la.getZ() + 0.5 - daqui.z), 10));
	}

	/** Dos oito rumos, qual: 0 = norte, e daí no sentido do relógio. */
	static int de(double dx, double dz) {
		return Math.floorMod(Math.round((float) (Math.atan2(dx, -dz) / (Math.PI / 4))), 8);
	}
}
