package br.galetocraft.captura;

import java.util.function.Consumer;

import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * A Pena de Captura, com o rubi no meio. Não é arremessada nem se gasta: mirar no galeto do mato e usar o botão direito
 * ({@link CapturaPena}). O nível dela, de 1 a 5, é do jogador e sobe com o álbum ({@link PenaDoJogador}).
 */
public class PenaCapturaItem extends Item {
	private static final int NIVEL_MAXIMO = 5;

	public PenaCapturaItem(Properties propriedades) {
		super(propriedades);
	}

	/**
	 * Quem está olhando a Pena (o jogador deste computador), para o brilho e a descrição mostrarem o nível dele. No
	 * servidor não há ninguém olhando. O cliente troca na inicialização.
	 */
	public static java.util.function.Supplier<Player> quemOlha = () -> null;

	/** XP que ainda mora no item (Pena de mundo antigo; ver {@link PenaDoJogador#recolher}). */
	public static long xpAntiga(ItemStack pena) {
		return pena.getOrDefault(ModItens.PENA_XP, 0L);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		return CapturaPena.usar(mundo, jogador, mao);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack pena, Player jogador, LivingEntity alvo, InteractionHand mao) {
		return CapturaPena.usarEm(pena, jogador, alvo);
	}

	@Override
	public void appendHoverText(ItemStack pena, TooltipContext contexto, TooltipDisplay exibicao,
			Consumer<Component> linhas, TooltipFlag flag) {
		final Player dono = quemOlha.get();
		final int nivel = PenaDoJogador.nivel(dono);
		linhas.accept((dono == null || nivel >= NIVEL_MAXIMO ? Textos.t("pena_item.nivel", nivel)
				: Textos.t("pena_item.especies", nivel, Descobertas.de(dono).capturadas(), nivel * ContaDaPena.ESPECIES_POR_NIVEL)).withStyle(ChatFormatting.GOLD));
		linhas.accept(Textos.t("pena_item.como").withStyle(ChatFormatting.GRAY));
	}
}
