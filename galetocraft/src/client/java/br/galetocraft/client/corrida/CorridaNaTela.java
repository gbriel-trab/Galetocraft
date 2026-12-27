package br.galetocraft.client.corrida;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.Montaria;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.tela.PlacaDaCorrida;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Corrida.Acabou;
import br.galetocraft.corrida.Corrida.Largada;
import br.galetocraft.corrida.Porteira;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A corrida no computador de quem corre: a contagem, que segura o galeto, o relógio que anda com os passos dele, a próxima porteira e a
 * sombra do lado. O tempo que vale é o do servidor, que conta os mesmos passos.
 */
public final class CorridaNaTela {
	/** ESPERA = a pessoa pediu para correr, e o servidor ainda não respondeu. */
	public enum Fase { NADA, ESPERA, CONTA, VALENDO, FIM }

	/** Quanto se espera a resposta do servidor e a pessoa aparecer montada, e quanto o resultado fica na tela, em tiques. */
	private static final int MONTA = 60, FICA = 60;
	/** Quanto o galeto ainda corre depois da chegada, antes de frear sozinho. */
	private static final int FREIA = 8;

	private static Fase fase = Fase.NADA;
	private static @Nullable Largada largada;
	private static @Nullable Acabou fim;
	private static @Nullable Sombra sombra;
	/** Tiques desde que a fase começou, e quanto já se esperou para montar. */
	private static int relogio, espera, feitas;
	/** A diferença para a sombra na última porteira, em centésimos, e em que tique ela saiu (-1 = nenhuma). */
	private static int diferenca, diferencaEm = -1;

	private CorridaNaTela() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Largada.TIPO, (l, ctx) -> comecar(l));
		ClientPlayNetworking.registerGlobalReceiver(Corrida.Passou.TIPO, (p, ctx) -> {
			feitas = p.feitas();
			medir(p.feitas(), p.tempo());
		});
		ClientPlayNetworking.registerGlobalReceiver(Acabou.TIPO, (a, ctx) -> {
			if (fase != Fase.VALENDO)
				return;
			feitas = largada.porteiras().size();
			medir(feitas, a.tempo());
			fim = a;
			mudar(Fase.FIM);
		});
		ClientPlayNetworking.registerGlobalReceiver(Corrida.Parou.TIPO, (p, ctx) -> {
			parar();
			ctx.client().gui.setOverlayMessage(p.motivo().copy().withStyle(ChatFormatting.GOLD), false);
		});
		ClientTickEvents.END_CLIENT_TICK.register(CorridaNaTela::tick);
		AoSair.registrar(CorridaNaTela::parar);
		Montaria.segura = () -> fase == Fase.ESPERA || fase == Fase.CONTA || fase == Fase.FIM && relogio > FREIA;
		HudElementRegistry.addLast(GaletocraftMod.id("corrida"), PlacaDaCorrida::desenhar);
	}

	private static void mudar(Fase nova) {
		fase = nova;
		relogio = 0;
	}

	/** A pessoa pediu para correr: daqui até o "já" o galeto dela não sai do lugar. */
	public static void vaiCorrer() {
		parar();
		mudar(Fase.ESPERA);
	}

	private static void comecar(Largada l) {
		parar();
		largada = l;
		mudar(Fase.CONTA);
	}

	private static void parar() {
		mudar(Fase.NADA);
		if (sombra != null)
			sombra.discard();
		sombra = null;
		largada = null;
		fim = null;
		espera = feitas = 0;
		diferencaEm = -1;
	}

	private static void medir(int porteira, int tempo) {
		if (largada == null || largada.sombra().isEmpty() || largada.sombra().get().passagens().size() < porteira)
			return;
		diferenca = tempo - largada.sombra().get().passagens().get(porteira - 1);
		diferencaEm = relogio;
	}

	private static void som(Minecraft mc, float tom) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), tom, 0.8f));
	}

	private static void tick(Minecraft mc) {
		if (fase == Fase.NADA || mc.level == null || mc.player == null || mc.isPaused())
			return;
		if (fase == Fase.ESPERA && relogio > MONTA) {
			parar();
			return;
		}
		if (fase == Fase.CONTA && relogio == 0) {
			if (!(mc.player.getVehicle() instanceof GaloEntity)) {
				if (++espera > MONTA)
					parar();
				return;
			}
			sombra = largada.sombra().map(s -> Sombra.nascer(mc.level, inicio(), s)).orElse(null);
		}
		if (fase == Fase.CONTA && relogio % 20 == 0 && relogio < Corrida.CONTAGEM)
			som(mc, 1);
		relogio++;
		if (fase == Fase.CONTA && relogio >= Corrida.CONTAGEM) {
			som(mc, 2);
			ClientPlayNetworking.send(new Corrida.Valendo());
			mudar(Fase.VALENDO);
		} else if (fase == Fase.FIM && relogio > FICA)
			parar();
	}

	private static Vec3 inicio() {
		return largada.porteiras().getFirst().meio();
	}

	// ---------------------------------------------------------------- o que os desenhos perguntam

	public static Fase fase() {
		return fase;
	}

	public static int relogio() {
		return relogio;
	}

	public static @Nullable Acabou fim() {
		return fim;
	}

	/** Quantas porteiras já foram, e quantas são. */
	public static int feitas() {
		return feitas;
	}

	public static int todas() {
		return largada == null ? 0 : largada.porteiras().size();
	}

	/** A diferença para a sombra na última porteira, por três segundos; null = nada a dizer. */
	public static @Nullable Integer diferenca() {
		return diferencaEm < 0 || fase != Fase.VALENDO || relogio - diferencaEm > 60 ? null : (Integer) diferenca;
	}

	/** A chapa da próxima porteira de quem corre; null = ninguém corre aqui. */
	public static @Nullable BlockPos proxima() {
		if (largada == null || fase != Fase.CONTA && fase != Fase.VALENDO)
			return null;
		final List<Porteira> p = largada.porteiras();
		return p.get((feitas + 1) % p.size()).onde();
	}

	/** Em que passo a sombra está no tique que corre agora. */
	static int passoDaSombra() {
		return fase == Fase.VALENDO ? relogio + 1 : fase == Fase.FIM && fim != null ? fim.tempo() / 5 + relogio : 0;
	}

	/** Só para a prova: a sombra que corre do lado. */
	public static @Nullable Entity testeSombra() {
		return sombra;
	}
}
