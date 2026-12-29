package br.galetocraft.registro;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** Regras do mundo (tela de criar mundo e comando /gamerule). */
public final class ModRegras {
	/** Quão cheio de galetos é o mato, de 0 (nenhum chega) a 10: cada ponto são quatro perto de cada jogador ({@code spawn.Visitas}). */
	public static final GameRule<Integer> VISITAS_POR_JOGADOR = GameRuleBuilder.forInteger(10).range(0, 10)
			.category(GameRuleCategory.SPAWNING).buildAndRegister(GaletocraftMod.id("visitas_por_jogador"));
	/** Nome de guerra só dos prontos, sem texto escrito pelo jogador: bom para servidor (ideia 8). */
	public static final GameRule<Boolean> SO_NOMES_PRONTOS = GameRuleBuilder.forBoolean(false)
			.category(GameRuleCategory.PLAYER).buildAndRegister(GaletocraftMod.id("so_nomes_prontos"));

	/** O mapa de cada jogador mostra os galetos por perto? Um servidor pode desligar (leva 4). */
	public static final GameRule<Boolean> MAPA_MOSTRA_GALETOS = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.PLAYER).buildAndRegister(GaletocraftMod.id("mapa_mostra_galetos"));

	/** Os eventos do mundo: a revoada, a lua cheia, o Trio... Um servidor pode desligar (leva 5). */
	public static final GameRule<Boolean> EVENTOS = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.PLAYER).buildAndRegister(GaletocraftMod.id("eventos"));

	/** Galetos bravos, que avançam em quem joga no escuro, no Nether e no Fim (leva 6). No Pacífico não há nenhum. */
	public static final GameRule<Boolean> BRAVOS = GameRuleBuilder.forBoolean(true)
			.category(GameRuleCategory.MOBS).buildAndRegister(GaletocraftMod.id("bravos"));

	/** O adversário da Rinha bate mais leve ({@code jogador.AjustesDoMundo}): para quem está começando, ou é criança. */
	public static final GameRule<Boolean> RINHAS_FACEIS = GameRuleBuilder.forBoolean(false)
			.category(GameRuleCategory.PLAYER).buildAndRegister(GaletocraftMod.id("rinhas_faceis"));

	/** Quantas vezes conta a XP que os galetos ganham. */
	public static final GameRule<Integer> EXPERIENCIA = GameRuleBuilder.forInteger(1).range(1, 3)
			.category(GameRuleCategory.PLAYER).buildAndRegister(GaletocraftMod.id("experiencia"));

	private ModRegras() {}

	public static void registrar() {}
}
