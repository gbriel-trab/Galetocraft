package br.galetocraft.evento;

import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.LuaCheia;
import br.galetocraft.texto.Textos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * O que as vilas contam dos eventos do mundo, hoje e na véspera. Quem sabe de tudo é quem corta cabelo, quem serve chá ou café e o quadro
 * do largo: assim ninguém perde uma revoada por falta de aviso, e quem não quer saber não ouve nada.
 */
public final class Vespera {
	/** @param chave o evento e quando ele é: "revoada.amanha", "lua.hoje"... */
	public record Noticia(String chave, Object... args) {}

	private Vespera() {}

	/** O que há para contar agora, do que tem dia marcado para o que o céu mostra. */
	public static List<Noticia> agora(ServerLevel aqui) {
		final ServerLevel mundo = aqui.getServer().overworld();
		final List<Noticia> l = new ArrayList<>();
		if (Calendario.hoje(mundo) == Calendario.Evento.REVOADA && Math.floorMod(mundo.getDayTime(), 24000L) < RevoadaRegras.ANOITECE)
			l.add(new Noticia("revoada.hoje", Revoada.daVez(mundo, 0).nome()));
		if (Canto.aberto(mundo))
			l.add(new Noticia("canto.hoje"));
		final Calendario.Evento amanha = Calendario.amanha(mundo);
		if (amanha == Calendario.Evento.REVOADA)
			l.add(new Noticia("revoada.amanha", Revoada.daVez(mundo, 1).nome()));
		if (amanha == Calendario.Evento.TRIO)
			l.add(new Noticia("trio.amanha"));
		if (amanha == Calendario.Evento.CANTO)
			l.add(new Noticia("canto.amanha"));
		if (LuaCheia.hoje(mundo))
			l.add(new Noticia("lua.hoje"));
		if (LuaCheia.amanha(mundo))
			l.add(new Noticia("lua.amanha"));
		return l;
	}

	/** O que alguém escreveu num pedaço de papel e prendeu embaixo do quadro do largo; vazio = nada. */
	public static Component noQuadro(ServerLevel mundo) {
		return agora(mundo).stream().findFirst().<Component>map(n -> Textos.t("quadro.aviso." + n.chave(), n.args())).orElse(Component.empty());
	}
}
