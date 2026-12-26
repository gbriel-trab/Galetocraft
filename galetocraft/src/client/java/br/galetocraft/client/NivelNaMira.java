package br.galetocraft.client;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.Cisma;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Quem está solto no mundo mostra o nível a quem mira nele, até a distância em que dá para desafiá-lo: o nível é sorteado, e o
 * jogador precisa vê-lo antes de comprar a briga. O desenho é do {@link GaloRenderer}.
 */
public final class NivelNaMira {
	private static final int COR_NOME = 0xFFF4DC, COR_NIVEL = 0xFFC23D, COR_CISMA = 0xFF8A6B;
	private static GaloEntity alvo;

	private NivelNaMira() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(NivelNaMira::olhar);
	}

	/** Uma vez por tick, só o que está na linha da mira (a mesma conta da tecla de desafiar). */
	private static void olhar(Minecraft mc) {
		alvo = mc.player == null || mc.level == null || mc.screen != null ? null
				: CapturaPena.alvoNaMira(mc.player, GerenciadorRinhas.ALCANCE_ARREMESSO, NivelNaMira::mostra);
	}

	/** Solto no mundo, sem estar de partida nem numa Rinha. */
	private static boolean mostra(GaloEntity g) {
		return g.isAlive() && g.selvagem() && g.papel() != Papel.DESPEDIDA && !g.emRinha() && !g.isDesmaiado() && !g.isLevantando() && g.nivelVisto() > 0
				&& ChefesNoMundo.visivel(g);
	}

	/** O galeto na mira do jogador agora, ou null. */
	public static GaloEntity alvo() {
		return alvo;
	}

	/** "Taturico · Nv. 12". A espécie que o jogador ainda não encontrou fica sem nome, como no Galetário; o chefe diz sempre o dele. */
	public static Component rotulo(GaloEntity g) {
		final Component chefe = ChefesNoMundo.nome(g);
		if (chefe != null)
			return ChefesNoMundo.comNivel(g) ? comNivel(chefe, g) : chefe.copy().withColor(COR_NOME);
		final Minecraft mc = Minecraft.getInstance();
		final Especie especie = g.dadosEspecie();
		final boolean conhece = especie == null || mc.player != null && Descobertas.de(mc.player).conhecimento(especie.id()) != Conhecimento.DESCONHECIDA;
		return comNivel(g.hasCustomName() ? g.getCustomName() : conhece ? g.getType().getDescription() : Textos.t("mira.desconhecida"), g);
	}

	/** O nome com o nível ao lado (o do rival já fica à vista de longe) e, se ele não aceita mais Pena de quem olha, "cismado". */
	static Component comNivel(Component nome, GaloEntity g) {
		if (g.nivelVisto() <= 0 || g.emRinha())
			return nome;
		final Component comNivel = Textos.t("mira.nivel", nome.getStyle().getColor() != null ? nome : nome.copy().withColor(COR_NOME), Component.literal(String.valueOf(g.nivelVisto())).withColor(COR_NIVEL)).withColor(COR_NIVEL);
		final Minecraft mc = Minecraft.getInstance();
		final boolean cismado = mc.player != null && g.papel() != Papel.RIVAL_VENCIDO && g.papel() != Papel.TONTO && Cisma.cismado(g, mc.player);
		return cismado ? Textos.t("mira.cismado", comNivel).withColor(COR_CISMA) : comNivel;
	}
}
