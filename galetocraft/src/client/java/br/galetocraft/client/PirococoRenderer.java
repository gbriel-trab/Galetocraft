package br.galetocraft.client;

import br.galetocraft.entidade.PirococoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Desenha o Pirococó: o mesmo {@link GaloRenderer} das outras espécies (modelo do GeckoLib, brilho, LOD de longe).
 * Na briga a asa esquerda abre em leque ~3 blocos para o lado, por isso a folga de 3 blocos na caixa usada para decidir
 * se ele está na tela (com menos, a asa sumiria na borda da tela antes de sair dela).
 */
public class PirococoRenderer extends GaloRenderer<PirococoEntity> {
	/**
	 * 2 blocos de altura no jogo (pedido do dono em 19/11): a escala é só do desenho. Modelo v120, o galo-fênix
	 * (refeito do zero pela ficha Galetário v3, design aprovado pelo dono em 30/11): a crista chega a 63,9 unidades em
	 * idle, walk e dor. O r22 anterior (52,2 unidades) está em modelos/pirococo/salvos/oficial_r22.
	 */
	private static final float ESCALA = 32f / 63.9f;

	public PirococoRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, "pirococo", 0.62f, 3.0);
		withScale(ESCALA);
	}
}
