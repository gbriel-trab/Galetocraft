package br.galetocraft.client.itens;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.tela.PlacaDaBussola;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.itens.Numeros;
import br.galetocraft.itens.Uteis;
import br.galetocraft.registro.ModItens;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Bússola de Pluma: a pluma aponta para o galeto do mato mais perto de uma espécie que a pessoa ainda não tem. A propriedade
 * "galetocraft:rumo" escolhe um dos 16 desenhos dela ({@code items/bussola.json}): 0 = em frente, e daí no sentido do relógio.
 */
public record BussolaDePluma() implements RangeSelectItemModelProperty {
	public static final MapCodec<BussolaDePluma> CODEC = MapCodec.unit(new BussolaDePluma());
	/** De quantos em quantos ticks ela procura de novo, e em quantos dá uma volta quando não acha ninguém. */
	private static final int PROCURA = 10, VOLTA = 50;

	private static @Nullable GaloEntity alvo;
	/** A pluma tem peso: vai atrás do rumo certo aos poucos. Em voltas, de 0 a 1. */
	private static float pluma, plumaAntes;

	static void registrar() {
		RangeSelectItemModelProperties.ID_MAPPER.put(GaletocraftMod.id("rumo"), CODEC);
		ClientTickEvents.END_CLIENT_TICK.register(BussolaDePluma::tick);
		AoSair.registrar(() -> alvo = null);
		PlacaDaBussola.registrar();
	}

	private static void tick(Minecraft mc) {
		final LocalPlayer eu = mc.player;
		if (eu == null || mc.level == null || mc.isPaused())
			return;
		plumaAntes = pluma;
		if (!Uteis.noBolso(eu, ModItens.BUSSOLA)) {
			alvo = null;
			return;
		}
		if (eu.tickCount % PROCURA == 0 || alvo != null && !serve(alvo, eu, Descobertas.de(eu)))
			alvo = procurar(mc.level, eu);
		if (alvo == null) { // ninguém por perto: a pluma roda
			pluma += 1f / VOLTA;
			return;
		}
		final float falta = Mth.wrapDegrees((rumo(eu, alvo) - pluma) * 360) / 360;
		pluma += falta * 0.35f;
	}

	/** Para que lado de quem olha ele está, em voltas: 0 = em frente, 0,25 = à direita. */
	static float rumo(Entity eu, Entity ele) {
		final double para = Math.toDegrees(Math.atan2(-(ele.getX() - eu.getX()), ele.getZ() - eu.getZ()));
		return Mth.positiveModulo((float) (para - eu.getYRot()) / 360, 1);
	}

	private static boolean serve(GaloEntity g, LocalPlayer eu, Descobertas sabe) {
		return g.isAlive() && g.level() == eu.level() && g.selvagem() && g.papel() == Papel.MATO && !g.emRinha() && !g.isDesmaiado() && g.dadosEspecie() != null
				&& sabe.conhecimento(g.especie()) != Conhecimento.CAPTURADA && g.distanceToSqr(eu) <= Numeros.BUSSOLA_BLOCOS * Numeros.BUSSOLA_BLOCOS;
	}

	private static @Nullable GaloEntity procurar(ClientLevel mundo, LocalPlayer eu) {
		final Descobertas sabe = Descobertas.de(eu);
		GaloEntity melhor = null;
		for (Entity e : mundo.entitiesForRendering())
			if (e instanceof GaloEntity g && serve(g, eu, sabe) && (melhor == null || g.distanceToSqr(eu) < melhor.distanceToSqr(eu)))
				melhor = g;
		return melhor;
	}

	/** Para quem ela aponta agora; null = ninguém. */
	public static @Nullable GaloEntity alvo() {
		return alvo;
	}

	/** Ela está na mão de quem joga neste computador? */
	public static boolean naMao(@Nullable Player p) {
		return p != null && (p.getMainHandItem().is(ModItens.BUSSOLA) || p.getOffhandItem().is(ModItens.BUSSOLA));
	}

	@Override
	public float get(ItemStack pilha, @Nullable ClientLevel mundo, @Nullable ItemOwner dono, int semente) {
		return Mth.positiveModulo(Mth.lerp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), plumaAntes, pluma), 1);
	}

	@Override
	public MapCodec<BussolaDePluma> type() {
		return CODEC;
	}
}
