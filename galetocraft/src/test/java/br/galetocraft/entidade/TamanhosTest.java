package br.galetocraft.entidade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import br.galetocraft.registro.ModEntidades;

/** Os tamanhos que o dono pediu. */
class TamanhosTest {
	/** Pedido de 01/01/2027: o Pirococó, que era baixinho (2 blocos), fica da mesma altura do Renacocó. */
	@Test
	void oPirococoTemAAlturaDoRenacoco() {
		assertEquals(2.5f, ModEntidades.RENACOCO.getHeight(), "o Renacocó não mudou");
		assertEquals(ModEntidades.RENACOCO.getHeight(), ModEntidades.PIROCOCO.getHeight());
		assertEquals(ModEntidades.alturaDoDesenho(ModEntidades.RENACOCO), ModEntidades.alturaDoDesenho(ModEntidades.PIROCOCO), 1e-6);
	}
}
