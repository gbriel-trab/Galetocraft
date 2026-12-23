package br.galetocraft.banda;

/**
 * Um som da bandinha.
 *
 * @param som    o nome dele em sounds.json ("banda.zabumba")
 * @param volume antes do volume que o jogador escolheu
 * @param tom    0,5 a 2, como nos blocos musicais
 * @param lado   de que lado da roda ele vem: −1 esquerda, 1 direita
 */
public record Batida(Instrumento instrumento, String som, float volume, float tom, float lado) {}
