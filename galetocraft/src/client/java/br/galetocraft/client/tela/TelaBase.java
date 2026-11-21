package br.galetocraft.client.tela;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Base das telas do Galetocraft: painel, cores e o modelo 3D de um galeto desenhado na tela. */
public abstract class TelaBase extends Screen {
	static final int COR_FUNDO = 0xEE1B1418;
	static final int COR_BORDA = 0xFFE0115F;      // rubi da Pena
	static final int COR_BORDA_FRACA = 0xFF5A2A3A;
	static final int COR_CARTAO = 0xFF2A2026;
	static final int COR_CARTAO_SOBRE = 0xFF3C2D35;
	static final int BRANCO = 0xFFFFFFFF, CINZA = 0xFFAAAAAA, CINZA_ESCURO = 0xFF666666, OURO = 0xFFFFC94A;

	/** Um modelo por espécie, criado só para desenhar (não existe no mundo). */
	private static final Map<String, LivingEntity> MODELOS = new HashMap<>();

	protected TelaBase(Component titulo) {
		super(titulo);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	static void painel(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, COR_FUNDO);
		g.renderOutline(x, y, w, h, COR_BORDA);
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, COR_BORDA_FRACA);
	}

	static void barra(GuiGraphics g, int x, int y, int w, int h, double fracao, int cor) {
		g.fill(x, y, x + w, y + h, 0xFF101010);
		g.fill(x, y, x + (int) Math.round(w * Math.max(0, Math.min(1, fracao))), y + h, cor);
	}

	/** Modelo do galeto da espécie, centrado na caixa e olhando para o mouse. */
	static void modelo(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null)
			return;
		final float altura = Math.max(1.0f, e.getBbHeight());
		final int escala = (int) Math.max(8, (y2 - y1) * 0.82f / altura);
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, escala, 0.0625f, mouseX, mouseY, e);
	}

	/** Ajuste do retrato: ampliação (alturas de caixa por altura do galeto) e deslocamento vertical (fração da altura). */
	public static float RETRATO_ESCALA = 2.6f, RETRATO_Y = 0.24f;

	/** Retrato (busto) do galeto: o modelo ampliado e cortado pela caixa, mostrando cabeça e peito. */
	static void retrato(GuiGraphics g, String especie, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
		final LivingEntity e = MODELOS.computeIfAbsent(especie, TelaBase::criarModelo);
		if (e == null)
			return;
		final float altura = Math.max(1.0f, e.getBbHeight());
		final int escala = (int) Math.max(8, (y2 - y1) * RETRATO_ESCALA / altura);
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, escala, altura * RETRATO_Y, mouseX, mouseY, e);
	}

	private static LivingEntity criarModelo(String especie) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return null;
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(especie)))
			return null;
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie));
		final Entity e = tipo == null ? null : tipo.create(mc.level, EntitySpawnReason.LOAD);
		return e instanceof LivingEntity vivo ? vivo : null;
	}

	/** Esquece os modelos quando o mundo muda. */
	public static void limparModelos() {
		MODELOS.clear();
	}
}
