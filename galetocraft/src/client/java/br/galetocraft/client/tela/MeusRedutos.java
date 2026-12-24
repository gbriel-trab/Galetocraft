package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.lacos.LugaresDoMato;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Os lugares do jogador, como o servidor mandou por último. Quando um lugar novo fica pronto e os cinco redutos estão
 * ocupados, a escolha abre sozinha, mas só depois de o galeto se despedir.
 */
public final class MeusRedutos {
	/** Ticks para a despedida acabar antes de a escolha abrir. */
	private static final int DESPEDIDA = 240;
	private static LugaresDoMato lugares = LugaresDoMato.NENHUM;
	private static int espera = -1;

	private MeusRedutos() {}

	public static void receber(Redutos.Meus pacote) {
		lugares = pacote.lugares();
		if (pacote.cheio() && !(Minecraft.getInstance().screen instanceof TelaRedutos))
			espera = DESPEDIDA;
		else if (lugares.pronto() == null)
			espera = -1;
	}

	/** A cada tick: abre a escolha quando a vez dela chega e o jogador sossega. */
	public static void tick(Minecraft mc) {
		if (espera < 0 || mc.player == null)
			return;
		if (espera > 0)
			espera--;
		else if (Sossego.agora()) {
			espera = -1;
			mc.setScreen(new TelaRedutos());
		}
	}

	public static void esquecer() {
		lugares = LugaresDoMato.NENHUM;
		espera = -1;
	}

	static LugaresDoMato lugares() {
		return lugares;
	}

	/** Os redutos desta espécie. */
	static List<Reduto> de(String especie) {
		return lugares.redutos().stream().filter(r -> r.especie().equals(especie)).toList();
	}

	private static String dimensao() {
		return Minecraft.getInstance().level.dimension().identifier().toString();
	}

	static int soltosAqui(String especie) {
		return lugares.juntos(especie, dimensao(), Minecraft.getInstance().player.blockPosition());
	}

	/** O reduto que recebe um desta espécie solto onde o jogador está, ou null. */
	static Reduto ondeEstou(String especie) {
		return lugares.daqui(especie, dimensao(), Minecraft.getInstance().player.blockPosition());
	}

	/** Um ninho para cada tamanho que o reduto já tem, encostados. Devolve a largura. */
	static int ninhos(GuiGraphics g, Reduto r, int x, int y) {
		for (int i = 0; i < r.tamanho(); i++)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("reduto"), x + 6 * i, y, 13, 11);
		return 7 + 6 * r.tamanho();
	}

	/** Quantos já foram soltos, sobre quantos pedem o próximo tamanho. */
	static String conta(Reduto r) {
		return r.proximo() == 0 ? "" + r.soltos() : r.soltos() + "/" + r.proximo();
	}

	/** O que ele traz agora e o que falta para trazer mais. */
	static Component explica(Reduto r) {
		return Textos.t("reduto.tamanho." + r.tamanho(), r.soltos(), r.proximo());
	}

	/** O jogador está dentro deste reduto. */
	static boolean aqui(Reduto r) {
		return r.dimensao().equals(dimensao()) && LugaresDoMato.perto(r.onde(), Minecraft.getInstance().player.blockPosition());
	}

	/** O nome do bioma, como o jogo escreve ("Savana"); sem nome conhecido, o do mundo. */
	static Component bioma(String id) {
		final String chave = "biome." + id.replace(':', '.').replace('/', '.');
		return I18n.exists(chave) ? Component.translatable(chave) : Component.literal("?");
	}

	/** "Você está nele", "a 120 blocos" ou o nome do outro mundo em que ele fica. */
	static Component longe(Reduto r) {
		if (aqui(r))
			return Textos.t("reduto.perto");
		if (!r.dimensao().equals(dimensao()))
			return Textos.t("reduto.mundo." + (r.dimensao().endsWith("the_nether") ? "nether" : r.dimensao().endsWith("the_end") ? "end" : "normal"));
		final BlockPos eu = Minecraft.getInstance().player.blockPosition();
		return Textos.t("reduto.longe", (int) Math.round(Math.hypot(r.onde().getX() - eu.getX(), r.onde().getZ() - eu.getZ())));
	}

	static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "lacos/" + nome);
	}
}
