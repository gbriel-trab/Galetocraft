package br.galetocraft.teste.mixin;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;

import com.google.common.collect.ConcurrentHashMultiset;
import net.fabricmc.fabric.impl.client.gametest.threading.NetworkSynchronizer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Só nos testes: a ferramenta do Fabric espera os pacotes por um aviso que pode chegar um instante antes de ela começar a esperar;
 * aí ela dorme 10 segundos com tudo já entregue e derruba o jogo ("Network synchronizer in invalid state"). Aqui ela olha de novo a
 * toda hora, e só desiste depois de um minuto de verdade sem resposta. Se o mundo fechou com um pacote ainda no ar, esse pacote não
 * chega mais a ninguém: ela para de contar com ele.
 */
@Mixin(value = NetworkSynchronizer.class, remap = false)
abstract class EsperaDaRedeMixin {
	private static final int OLHADA_MS = 20, PACIENCIA_S = 60, FECHOU_S = 15;

	@Shadow
	@Final
	private AtomicInteger inFlightPackets;
	@Shadow
	@Final
	private ConcurrentHashMultiset<?> mainThreadPacketHandlers;

	@Redirect(method = "waitForPacketHandlers", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/locks/Condition;await(JLjava/util/concurrent/TimeUnit;)Z"))
	private boolean galetocraft$esperar(Condition aviso, long tempo, TimeUnit unidade) throws InterruptedException {
		final long comeco = System.nanoTime();
		while (inFlightPackets.get() > 0 && mainThreadPacketHandlers.isEmpty()) {
			if (aviso.await(OLHADA_MS, TimeUnit.MILLISECONDS))
				continue;
			final long s = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - comeco);
			if (s >= PACIENCIA_S)
				return false;
			if (s >= FECHOU_S && Minecraft.getInstance().getConnection() == null)
				inFlightPackets.set(0);
		}
		return true;
	}

	@ModifyConstant(method = "lambda$waitForPacketHandlers$0", constant = @Constant(longValue = 10_000_000_000L))
	private long galetocraft$paciencia(long dez) {
		return TimeUnit.SECONDS.toNanos(PACIENCIA_S);
	}
}
