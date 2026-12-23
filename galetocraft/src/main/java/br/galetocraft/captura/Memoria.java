package br.galetocraft.captura;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * O que um galeto viveu com o treinador: apelido, lugar e dia em que chegou, Rinhas e vitórias, primeiro dono e a estrela
 * de favorito. É opcional: galeto de antes deste registro começa com {@link #NOVA}. O que não for anotado não volta, por
 * isso lugar, dia e Rinhas são guardados desde já.
 *
 * @param apelido      nome de guerra: "#teimoso" é um dos prontos (muda com a língua e o sexo); outro texto foi escrito
 *                     pelo jogador; vazio = sem apelido
 * @param nomeOferecido a Torcida já ofereceu um nome a ele (só uma vez por galeto)
 * @param favorito     estrela do Plantel: não pode ser solto nem trocado sem querer
 * @param inicial      é o galeto escolhido no começo do jogo (não entra em troca)
 * @param lugar        bioma onde foi capturado ("minecraft:savanna"); vazio = não anotado
 * @param dia          dia do mundo em que chegou; −1 = não anotado
 * @param primeiroDono nome de quem o capturou primeiro (só preenchido quando ele é trocado)
 */
public record Memoria(String apelido, boolean nomeOferecido, boolean favorito, boolean inicial, String lugar, long dia,
		int rinhas, int vitorias, String primeiroDono) {
	public static final Memoria NOVA = new Memoria("", false, false, false, "", -1, 0, 0, "");

	public static final Codec<Memoria> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("apelido", "").forGetter(Memoria::apelido),
			Codec.BOOL.optionalFieldOf("nome_oferecido", false).forGetter(Memoria::nomeOferecido),
			Codec.BOOL.optionalFieldOf("favorito", false).forGetter(Memoria::favorito),
			Codec.BOOL.optionalFieldOf("inicial", false).forGetter(Memoria::inicial),
			Codec.STRING.optionalFieldOf("lugar", "").forGetter(Memoria::lugar),
			Codec.LONG.optionalFieldOf("dia", -1L).forGetter(Memoria::dia),
			Codec.INT.optionalFieldOf("rinhas", 0).forGetter(Memoria::rinhas),
			Codec.INT.optionalFieldOf("vitorias", 0).forGetter(Memoria::vitorias),
			Codec.STRING.optionalFieldOf("primeiro_dono", "").forGetter(Memoria::primeiroDono))
			.apply(i, Memoria::new));

	/** Memória de um galeto que chega agora: onde e em que dia. */
	public static Memoria deHoje(ServerPlayer jogador) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final String lugar = mundo.getBiome(jogador.blockPosition()).unwrapKey().map(k -> k.identifier().toString()).orElse("");
		return new Memoria("", false, false, false, lugar, mundo.getDayCount(), 0, 0, "");
	}

	public Memoria comApelido(String novo) {
		return new Memoria(novo == null ? "" : novo, true, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono);
	}

	/** A Torcida ofereceu um nome e o jogador recusou: não oferece de novo. */
	public Memoria semApelido() {
		return new Memoria(apelido, true, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono);
	}

	public Memoria comFavorito(boolean valor) {
		return new Memoria(apelido, nomeOferecido, valor, inicial, lugar, dia, rinhas, vitorias, primeiroDono);
	}

	public Memoria comInicial() {
		return new Memoria(apelido, nomeOferecido, favorito, true, lugar, dia, rinhas, vitorias, primeiroDono);
	}

	/** Mais uma Rinha para a conta (conta quem entrou em campo). */
	public Memoria comRinha(boolean venceu) {
		return new Memoria(apelido, nomeOferecido, favorito, inicial, lugar, dia, rinhas + 1, vitorias + (venceu ? 1 : 0), primeiroDono);
	}

	/** Trocado: guarda o primeiro dono (só o primeiro) e perde a estrela, que era do dono antigo. */
	public Memoria trocadoPor(String donoDeAntes) {
		return new Memoria(apelido, nomeOferecido, false, false, lugar, dia, rinhas, vitorias,
				primeiroDono.isEmpty() ? donoDeAntes : primeiroDono);
	}
}
