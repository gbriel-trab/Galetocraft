package br.galetocraft.client.tela;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.client.AoSair;
import br.galetocraft.meta.Caminhos.Pergunta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Caminhos.Resposta;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** O que o servidor já respondeu sobre os lugares de que o Galetário fala: a primeira tela que quer saber pergunta, e as outras leem daqui. */
final class Achados {
	/** Quantos ticks uma resposta vale, e até que distância de onde a pergunta foi feita. */
	private static final int VALE = 2400, PERTO = 200;

	/** @param resposta null = o servidor ainda procura */
	private record Achado(ResourceKey<Level> mundo, BlockPos daqui, long quando, @Nullable Resposta resposta) {}

	private static final Map<Pergunta, Achado> ACHADOS = new HashMap<>();

	private Achados() {}

	static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Resposta.TIPO, (r, ctx) -> ACHADOS.computeIfPresent(r.pergunta(), (q, a) -> new Achado(a.mundo, a.daqui, a.quando, r)));
		AoSair.registrar(ACHADOS::clear);
	}

	/**
	 * A resposta desta pergunta; null enquanto o servidor procura.
	 *
	 * @param passou a resposta já não serve: a pessoa venceu quem estava lá, ou já esteve no lugar
	 */
	static @Nullable Resposta sobre(LocalPlayer eu, Que que, String especie, Predicate<Resposta> passou) {
		final Pergunta q = new Pergunta(que, especie);
		final Achado a = ACHADOS.get(q);
		final ResourceKey<Level> mundo = eu.level().dimension();
		final long agora = eu.level().getGameTime();
		final Resposta serve = a == null || a.mundo != mundo || a.resposta == null || passou.test(a.resposta) ? null : a.resposta;
		final boolean velha = a == null || a.mundo != mundo || agora - a.quando > VALE || !a.daqui.closerThan(eu.blockPosition(), PERTO);
		if (velha || a.resposta != null && serve == null) {
			// a de antes continua na tela até a nova chegar
			ACHADOS.put(q, new Achado(mundo, eu.blockPosition(), agora, serve));
			ClientPlayNetworking.send(q);
		}
		return serve;
	}

	/** Para o teste automático: como se o servidor tivesse respondido isto aqui, agora. */
	static void testeResponder(LocalPlayer eu, Resposta r) {
		ACHADOS.put(r.pergunta(), new Achado(eu.level().dimension(), eu.blockPosition(), eu.level().getGameTime(), r));
	}

	static void testeEsquecer() {
		ACHADOS.clear();
	}
}
