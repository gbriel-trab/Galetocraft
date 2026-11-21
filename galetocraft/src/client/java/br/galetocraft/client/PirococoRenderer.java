package br.galetocraft.client;

import br.galetocraft.entidade.PirococoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Desenha o Pirococó: o mesmo {@link GaloRenderer} das outras espécies (modelo do GeckoLib, brilho só nas chamas e
 * gemas, LOD de longe). O modelo passa da hitbox (asas para os lados, correntes até ~1,4 bloco para trás), por isso a
 * folga de 0,5 bloco na caixa usada para decidir se ele está na tela.
 */
public class PirococoRenderer extends GaloRenderer<PirococoEntity> {
	/**
	 * 2 blocos de altura no jogo (pedido do dono em 19/11): a escala é só do desenho. Modelo v10 r22 (refeito do zero
	 * pela ficha Galetário v3 em 20/11, olho aprovado pelo dono; elmo, juba e armadura refeitos na r19–r21; chifre
	 * desenhado + crista em blocos, a "opção 3" escolhida pelo dono): 52,2 unidades até o topo. A r20b anterior (53,1)
	 * está em modelos/pirococo/v10/bak/mod_r20b_antes_r22; a r57 (56,3 unidades) em modelos/pirococo/oficial.
	 */
	private static final float ESCALA = 32f / 52.2f;

	public PirococoRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, "pirococo", 0.62f, 1.3);
		withScale(ESCALA);
	}
}
