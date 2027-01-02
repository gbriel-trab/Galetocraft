package br.galetocraft.captura;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.trabalho.Talento;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * O que um galeto viveu com o treinador: apelido, lugar e dia em que chegou, Rinhas e vitórias, primeiro dono e a estrela
 * de favorito. É opcional: galeto de antes deste registro começa com {@link #NOVA}. O que não for anotado não volta, por
 * isso lugar, dia e Rinhas são guardados desde já.
 *
 * @param apelido      nome de guerra: "#teimoso" é um dos prontos (muda com a língua e o sexo); outro texto foi escrito
 *                     pelo jogador; vazio = sem apelido. O nome próprio vem na frente, "=Bolinha=#teimoso" ({@link Apelidos})
 * @param nomeOferecido a Torcida já ofereceu um nome a ele (só uma vez por galeto)
 * @param favorito     estrela do Plantel: não pode ser solto nem trocado sem querer
 * @param inicial      é o galeto escolhido no começo do jogo (não entra em troca)
 * @param lugar        bioma onde foi capturado ("minecraft:savanna"); vazio = não anotado
 * @param dia          dia do mundo em que chegou; −1 = não anotado
 * @param primeiroDono nome de quem o capturou primeiro (só preenchido quando ele é trocado)
 * @param servicos     quantos serviços ele já fez em cada trabalho, pelo {@link Talento#id} (um trabalho que deixe de existir não apaga o resto)
 * @param vaga         em que lugar da Caixa ele mora ({@link Caixas}); −1 = anda no Bando, ou ainda não ganhou lugar
 */
public record Memoria(String apelido, boolean nomeOferecido, boolean favorito, boolean inicial, String lugar, long dia,
		int rinhas, int vitorias, String primeiroDono, Map<String, Integer> servicos, int vaga) {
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
			Codec.STRING.optionalFieldOf("primeiro_dono", "").forGetter(Memoria::primeiroDono),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("servicos", Map.of()).forGetter(Memoria::servicos),
			Codec.INT.optionalFieldOf("vaga", -1).forGetter(Memoria::vaga))
			.apply(i, Memoria::new));

	/** Uma memória de quem ainda não trabalhou. */
	public Memoria(String apelido, boolean nomeOferecido, boolean favorito, boolean inicial, String lugar, long dia, int rinhas, int vitorias,
			String primeiroDono) {
		this(apelido, nomeOferecido, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, Map.of(), -1);
	}

	/** Memória de um galeto que chega agora: onde e em que dia. */
	public static Memoria deHoje(ServerPlayer jogador) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final String lugar = mundo.getBiome(jogador.blockPosition()).unwrapKey().map(k -> k.identifier().toString()).orElse("");
		return new Memoria("", false, false, false, lugar, mundo.getDayCount(), 0, 0, "");
	}

	/** Morando neste lugar da Caixa (−1 = em nenhum). */
	public Memoria comVaga(int lugar) {
		return lugar == vaga ? this : new Memoria(apelido, nomeOferecido, favorito, inicial, lugar(), dia, rinhas, vitorias, primeiroDono, servicos, lugar);
	}

	/** O nome próprio dele ("Bolinha"), ou "" se ele se chama como a espécie. */
	public String nomeProprio() {
		return Apelidos.proprio(apelido);
	}

	/** O nome de guerra dele, sem o nome próprio; "" se ele não tem. */
	public String guerra() {
		return Apelidos.guerra(apelido);
	}

	/** Com este nome próprio ("" = o da espécie). O nome de guerra fica. */
	public Memoria comNome(String proprio) {
		return new Memoria(Apelidos.juntar(proprio, guerra()), nomeOferecido, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, servicos, vaga);
	}

	/** Com este nome de guerra. O nome próprio fica, a não ser que {@code novo} já traga o dele (a cópia de outro galeto). */
	public Memoria comApelido(String novo) {
		return new Memoria(novo == null ? "" : novo.startsWith("=") ? novo : Apelidos.juntar(nomeProprio(), novo), true, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, servicos, vaga);
	}

	/** A Torcida ofereceu um nome e o jogador recusou: não oferece de novo. */
	public Memoria semApelido() {
		return new Memoria(apelido, true, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, servicos, vaga);
	}

	public Memoria comFavorito(boolean valor) {
		return new Memoria(apelido, nomeOferecido, valor, inicial, lugar, dia, rinhas, vitorias, primeiroDono, servicos, vaga);
	}

	public Memoria comInicial() {
		return new Memoria(apelido, nomeOferecido, favorito, true, lugar, dia, rinhas, vitorias, primeiroDono, servicos, vaga);
	}

	/** Mais uma Rinha para a conta (conta quem entrou em campo). */
	public Memoria comRinha(boolean venceu) {
		return new Memoria(apelido, nomeOferecido, favorito, inicial, lugar, dia, rinhas + 1, vitorias + (venceu ? 1 : 0), primeiroDono, servicos, vaga);
	}

	/** Trocado: guarda o primeiro dono (só o primeiro) e perde a estrela, que era do dono antigo. */
	public Memoria trocadoPor(String donoDeAntes) {
		return new Memoria(apelido, nomeOferecido, false, false, lugar, dia, rinhas, vitorias,
				primeiroDono.isEmpty() ? donoDeAntes : primeiroDono, servicos, -1);
	}

	/** Quantos serviços ele já fez neste trabalho. */
	public int servicos(Talento t) {
		return servicos.getOrDefault(t.id(), 0);
	}

	/** Mais {@code quantos} serviços neste trabalho. */
	public Memoria comServicos(Talento t, int quantos) {
		final Map<String, Integer> m = new HashMap<>(servicos);
		m.merge(t.id(), quantos, Integer::sum);
		return new Memoria(apelido, nomeOferecido, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, Map.copyOf(m), vaga);
	}

	/** Já fez a obra-prima deste ofício? Fica guardado com os serviços, com uma estrelinha no nome. */
	public boolean comObraPrima(Talento t) {
		return servicos.containsKey("*" + t.id());
	}

	public Memoria fezObraPrima(Talento t) {
		final Map<String, Integer> m = new HashMap<>(servicos);
		m.put("*" + t.id(), 1);
		return new Memoria(apelido, nomeOferecido, favorito, inicial, lugar, dia, rinhas, vitorias, primeiroDono, Map.copyOf(m), vaga);
	}
}
