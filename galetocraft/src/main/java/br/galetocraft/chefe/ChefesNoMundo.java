package br.galetocraft.chefe;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os tipos de chefe que existem e o que o resto do jogo pergunta sobre eles. Vale nos dois lados. */
public final class ChefesNoMundo {
	private static final Map<String, ChefeNoMundo> TIPOS = new HashMap<>();

	private ChefesNoMundo() {}

	/** @param tipo a primeira parte do texto do corpo ("dono"); chamado uma vez, na abertura do jogo, nos dois lados */
	public static void registrar(String tipo, ChefeNoMundo chefe) {
		if (TIPOS.put(tipo, chefe) != null)
			throw new IllegalStateException("dois chefes com o nome " + tipo);
	}

	/** O tipo deste galeto, ou null: não é chefe, ou é de um tipo que esta versão não conhece. */
	public static @Nullable ChefeNoMundo de(GaloEntity g) {
		return g.papel() == Papel.CHEFE ? TIPOS.get(tipo(g.chefe())) : null;
	}

	private static String tipo(String quem) {
		final int corte = quem.indexOf(':');
		return corte < 0 ? quem : quem.substring(0, corte);
	}

	/** Jogou o galeto contra um chefe: é ele quem decide o que acontece. Devolve se era um. */
	public static boolean lancarContra(ServerPlayer jogador, GaloEntity alvo) {
		final ChefeNoMundo c = de(alvo);
		if (c != null)
			c.lancar(jogador, alvo, alvo.chefe());
		return c != null;
	}

	/** Tocou num chefe com a mão. Devolve se era um. */
	public static boolean tocar(ServerPlayer jogador, GaloEntity alvo) {
		final ChefeNoMundo c = de(alvo);
		if (c != null)
			c.tocar(jogador, alvo, alvo.chefe());
		return c != null;
	}

	/** O mapa pode mostrar este galeto? Só um chefe diz que não. */
	public static boolean noMapa(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c == null ? g.papel() != Papel.CHEFE : c.noMapa(g.chefe());
	}

	/** A mira pode dizer quem é este galeto? */
	public static boolean visivel(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c == null ? g.papel() != Papel.CHEFE : c.visivel(g.chefe());
	}

	/** Quem mira este chefe lê também o nível dele? */
	public static boolean comNivel(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c == null || c.comNivel(g.chefe());
	}

	public static boolean canta(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c != null && c.canta(g.chefe());
	}

	public static boolean dorme(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c != null && c.dorme(g.chefe());
	}

	/** O nome do chefe, ou null se este galeto não é um. */
	public static @Nullable Component nome(GaloEntity g) {
		final ChefeNoMundo c = de(g);
		return c == null ? null : c.nome(g.chefe());
	}

	/**
	 * Põe o corpo de um chefe no mundo, virado para {@code giro}. Ele não sai de perto dali, não foge, não se empurra, não se captura e não
	 * é salvo.
	 *
	 * @param quem    o texto que diz quem ele é ("dono:vagalo")
	 * @param tamanho 1 = o da espécie
	 * @param volta   até quantos blocos ele passeia em volta dali (0 = fica no lugar)
	 */
	public static @Nullable GaloEntity nascer(ServerLevel mundo, String quem, String especie, Individuo ind, Vec3 onde, float giro, float tamanho, int volta) {
		final GaloEntity g = GaloEntity.criarCopia(mundo, especie, ind, Papel.CHEFE);
		if (g == null || !TIPOS.containsKey(tipo(quem))) {
			GaletocraftMod.LOGGER.error("Chefe {} ({}) não existe", quem, especie);
			return null;
		}
		g.definirChefe(quem);
		final AttributeInstance escala = g.getAttribute(Attributes.SCALE);
		if (tamanho != 1 && escala != null)
			escala.setBaseValue(tamanho);
		g.snapTo(onde.x, onde.y, onde.z, giro, 0);
		g.setYHeadRot(giro);
		g.setYBodyRot(giro);
		g.setHomeTo(net.minecraft.core.BlockPos.containing(onde), Math.max(1, volta));
		return mundo.addFreshEntity(g) ? g : null;
	}
}
