package br.galetocraft.client;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.Cisma;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Quem está solto no mundo mostra o nível a quem mira nele, até a distância em que dá para desafiá-lo: e, se ele
 * anda em turma, de quantos ela é. O jogador precisa ver isso antes de comprar a briga. O desenho é do {@link GaloRenderer}.
 */
public final class NivelNaMira {
	private static final int COR_NOME = 0xFFF4DC, COR_NIVEL = 0xFFC23D, COR_CISMA = 0xFF8A6B, COR_BRAVO = 0xFF5A48, COR_CANSADO = 0x9FD8FF;
	private static GaloEntity alvo, antes;

	private NivelNaMira() {}

	public static void registrar() {
		ClientTickEvents.END_CLIENT_TICK.register(NivelNaMira::olhar);
	}

	/** Uma vez por tick, só o que está na linha da mira (a mesma conta da tecla de desafiar). */
	private static void olhar(Minecraft mc) {
		alvo = mc.player == null || mc.level == null || mc.screen != null || Visor.aberto() ? null
				: CapturaPena.alvoQuaseNaMira(mc.player, GerenciadorRinhas.ALCANCE_ARREMESSO, NivelNaMira::mostra);
		if (mc.screen == null)
			antes = alvo;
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

	/** O indomado que estava na mira quando a tela de agora abriu, ou null. */
	public static GaloEntity antesDaTela() {
		return antes != null && mostra(antes) ? antes : null;
	}

	/** "Taturico · Nv. 12". */
	public static Component rotulo(GaloEntity g) {
		return ChefesNoMundo.nome(g) == null || ChefesNoMundo.comNivel(g) ? comNivel(nome(g), g) : nome(g).copy().withColor(COR_NOME);
	}

	/** Como ele se chama para quem joga: o chefe diz sempre o nome dele, e a espécie que ninguém encontrou ainda fica sem nome. */
	public static Component nome(GaloEntity g) {
		final Component chefe = ChefesNoMundo.nome(g);
		return chefe != null ? chefe : g.hasCustomName() ? g.getCustomName() : g.papel() == Papel.MATO && !g.apelidoDoMato().isEmpty()
				? Component.literal(br.galetocraft.captura.Apelidos.chamado(g.especie(), g.apelidoDoMato())) : nome(g.especie());
	}

	/** O nome da espécie, se quem joga já a encontrou, como no Galetário. */
	public static Component nome(String especie) {
		final Minecraft mc = Minecraft.getInstance();
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e == null || mc.player != null && Descobertas.de(mc.player).conhecimento(especie) == Conhecimento.DESCONHECIDA ? Textos.t("mira.desconhecida") : Component.literal(e.nome());
	}

	/** O nome com o nível ao lado (o do rival já fica à vista de longe) e, se ele não aceita mais Pena de quem olha, "cismado". */
	static Component comNivel(Component nome, GaloEntity g) {
		if (g.nivelVisto() <= 0 || g.emRinha())
			return nome;
		final Component sozinho = Textos.t("mira.nivel", nome.getStyle().getColor() != null ? nome : nome.copy().withColor(COR_NOME), Component.literal(String.valueOf(g.nivelVisto())).withColor(COR_NIVEL)).withColor(COR_NIVEL);
		final Component comNivel = g.naTurma() > 1 ? Textos.t("mira.turma", sozinho, g.naTurma()).withColor(COR_BRAVO) : sozinho;
		final Minecraft mc = Minecraft.getInstance();
		final boolean cismado = mc.player != null && g.papel() != Papel.RIVAL_VENCIDO && g.papel() != Papel.TONTO && Cisma.cismado(g, mc.player);
		if (g.bravo())
			return Textos.t("mato.bravo.nome", comNivel).withColor(COR_BRAVO);
		return cismado ? Textos.t("mira.cismado", comNivel).withColor(COR_CISMA) : g.brigando() ? Textos.t("mira.brigando", comNivel).withColor(COR_CISMA)
				: g.cansado() ? Textos.t("mira.cansado", comNivel).withColor(COR_CANSADO) : comNivel;
	}
}
