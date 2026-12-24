package br.galetocraft.captura;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.rival.Rivais;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Apito de Taquara: o galeto do mato mais perto responde, penas douradas voam para ele e o mapa o mostra por um minuto. */
public final class ApitoItem extends ItemDoTerreiro {
	private static final int BLOCOS = ContaDaPena.numero("apito", "blocos"), DESCANSA = 20 * ContaDaPena.numero("apito", "descanso_segundos"),
			NO_MAPA = 20 * ContaDaPena.numero("apito", "no_mapa_segundos");
	/** Sem resposta, ele só toma fôlego. */
	private static final int FOLEGO = 60, SOPRO = 26;
	/** O assobio: em que tique e que nota. */
	private static final float[][] ASSOBIO = { { 0, 1.122f }, { 4, 1.498f }, { 9, 1.26f }, { 12, 1.498f }, { 15, 1.888f } };
	/** Quem está assobiando e há quantos tiques: um toque no botão já toca o assobio inteiro. */
	private static final Map<ServerPlayer, Integer> ASSOBIANDO = new HashMap<>();

	public ApitoItem(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		jogador.startUsingItem(mao);
		if (jogador instanceof ServerPlayer p) {
			p.getCooldowns().addCooldown(p.getItemInHand(mao), chamar(p) ? DESCANSA : FOLEGO);
			ASSOBIANDO.put(p, 0);
		}
		return InteractionResult.CONSUME;
	}

	static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> ASSOBIANDO.entrySet().removeIf(ApitoItem::assobiar));
	}

	/** Um tique do assobio. Devolve true quando acabou. */
	private static boolean assobiar(Map.Entry<ServerPlayer, Integer> e) {
		final ServerPlayer quem = e.getKey();
		final int t = e.getValue();
		e.setValue(t + 1);
		if (quem.isRemoved())
			return true;
		for (float[] nota : ASSOBIO)
			if ((int) nota[0] == t)
				quem.level().playSound(null, quem.getX(), quem.getEyeY(), quem.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.2f, nota[1]);
		return t >= SOPRO;
	}

	private static boolean chamar(ServerPlayer jogador) {
		final GaloEntity g = jogador.level().getEntitiesOfClass(GaloEntity.class, jogador.getBoundingBox().inflate(BLOCOS),
				x -> x.desafiavel() && x.capturavel() && (!x.papel().rival() || Rivais.ehRival(x, jogador)) && x.distanceToSqr(jogador) <= BLOCOS * BLOCOS)
				.stream().min(Comparator.comparingDouble(jogador::distanceToSqr)).orElse(null);
		if (g == null) {
			jogador.displayClientMessage(Textos.t("apito.ninguem").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		ServerPlayNetworking.send(jogador, new CoisasDoMato.Apito(g.getId(), g.getBoundingBox().getCenter(), NO_MAPA));
		if (!g.isDormindo() && g.chegou() && !QuireraGoal.comendo(g))
			g.chegar(null, true);
		jogador.displayClientMessage(Textos.t("apito.respondeu").withStyle(ChatFormatting.GOLD), true);
		return true;
	}

	@Override
	public int getUseDuration(ItemStack pilha, LivingEntity quem) {
		return SOPRO;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack pilha) {
		return ItemUseAnimation.TOOT_HORN;
	}
}
