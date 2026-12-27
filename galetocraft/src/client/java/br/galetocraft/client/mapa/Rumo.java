package br.galetocraft.client.mapa;

import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.mundo.PenasDouradas;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Aonde a pessoa está indo: um lugar ou um galeto que ela escolheu seguir no mapa. Um de cada vez, até chegar. */
public final class Rumo {
	private static @Nullable Marco lugar;
	/** O galeto seguido, pelo número da entidade; −1 = nenhum. */
	private static int galeto = -1;
	/** A que distância ele estava da última vez que apareceu. */
	private static double estava;
	/** Até aqui a pessoa vê o que foi feito dele: é onde o feixe da Pena se parte. */
	private static final int VISTA = 24;

	private Rumo() {}

	public static void seguir(Marco m) {
		lugar = m;
		galeto = -1;
	}

	public static void seguir(Lugar l) {
		seguir(Marco.de(l));
	}

	/** Um lugar que o mapa não conhece: ele o mostra até a pessoa chegar ou seguir outra coisa. */
	public static void indicar(ResourceKey<Level> mundo, BlockPos onde, Component nome) {
		seguir(Marco.caminho(mundo, onde, nome));
	}

	/** O lugar indicado, que não está em lista nenhuma: quem o guarda é só o rumo. */
	static Stream<Marco> indicado() {
		return Stream.ofNullable(lugar).filter(Marco::caminho);
	}

	public static void seguir(Radar.Visto v) {
		lugar = null;
		galeto = v.quem.getId();
		estava = v.longe();
	}

	public static void parar() {
		lugar = null;
		galeto = -1;
	}

	public static boolean ehEste(Marco m) {
		return m.mesmo(lugar);
	}

	public static boolean ehEste(Radar.Visto v) {
		return v.quem.getId() == galeto;
	}

	static @Nullable Marco lugar() {
		return lugar;
	}

	static int galeto() {
		return galeto;
	}

	/** Por cinco segundos, penas douradas voam para lá. */
	public static void mostrarCaminho(Vec3 onde) {
		PenasDouradas.apontar(onde.add(0, 1, 0));
	}

	/** Quanto falta, em blocos, sem contar a altura; −1 se ela não está seguindo nada nesta dimensão. */
	static int falta(LocalPlayer eu, Radar radar) {
		final Radar.Visto v = radar.achar(galeto);
		final Vec3 onde = v != null ? v.quem.position() : lugar != null && lugar.mundo() == eu.level().dimension() ? lugar.meio() : null;
		return onde == null ? -1 : (int) Math.round(Math.sqrt(Mth.square(onde.x - eu.getX()) + Mth.square(onde.z - eu.getZ())));
	}

	static void tique(Minecraft mc, LocalPlayer eu, List<Marco> marcos, Radar radar) {
		if (galeto >= 0) {
			final Radar.Visto v = radar.achar(galeto);
			if (v != null)
				estava = v.longe();
			if (v == null && estava <= VISTA)
				parar(); // quase sempre foi ela que o pegou: um aviso agora apagaria o da captura
			else if (v == null)
				acabar(mc, Textos.t("mapa.rumo.sumiu"), false);
			else if (v.quem.distanceTo(eu) <= DadosMapa.get().chegou())
				acabar(mc, Textos.t("mapa.rumo.chegou.galeto"), true);
		} else if (lugar != null && lugar.mundo() == eu.level().dimension()) {
			final Marco agora = marcos.stream().filter(m -> m.mesmo(lugar)).findFirst().orElse(null);
			if (falta(eu, radar) <= DadosMapa.get().chegou())
				acabar(mc, Textos.t("mapa.rumo.chegou", lugar.nome()), true);
			else if (agora == null)
				acabar(mc, Textos.t("mapa.rumo.sumiu"), false);
			else
				lugar = agora;
		}
	}

	/** Quem começou uma Rinha com o galeto que seguia já o achou: ali, nada de aviso. */
	private static void acabar(Minecraft mc, Component aviso, boolean chegou) {
		parar();
		if (Bandinha.naRinha())
			return;
		mc.gui.setOverlayMessage(aviso.copy().withStyle(chegou ? ChatFormatting.GOLD : ChatFormatting.WHITE), false);
		if (chegou)
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 0.4f));
	}
}
