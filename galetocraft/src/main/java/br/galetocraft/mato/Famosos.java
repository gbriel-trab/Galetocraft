package br.galetocraft.mato;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.terra.Maravilhas;
import br.galetocraft.terra.Terras;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Os famosos do mato: quem ganha uma briga ganha um apelido com a cara da espécie, vira o dono daquele pedaço e canta lá em cima do que é
 * dele. Vencer um famoso na Rinha rende mais, e quem o captura fica com ele já com o nome.
 */
public final class Famosos {
	/** O que rende vencer um famoso. */
	static final int GRAOS = 10, PENAS = 2;
	/** Até onde o dono do pedaço passeia, e até onde quem perdeu corre. */
	private static final int PEDACO = 20;
	/** De quão longe se fica sabendo de uma briga, e quantas vezes a dica aparece para cada pessoa. */
	private static final double OUVE = 40;
	private static final int DICAS = 3;
	private static final AttachmentType<Integer> VIU = AttachmentRegistry.create(GaletocraftMod.id("brigas_vistas"), b -> b.persistent(Codec.INT).copyOnDeath());

	/** O nome de um famoso, e se ainda há prêmio por ele: cada um paga uma vez só, e os das terras já pagam o prêmio delas. */
	private record Nome(String apelido, boolean paga) {}

	/** O nome de cada famoso que está no mundo: na captura, só o indivíduo passa adiante. */
	private static final Map<Individuo, Nome> NOMES = Collections.synchronizedMap(new WeakHashMap<>());

	private Famosos() {}

	static void registrar() {
		EventosRinha.TERMINOU.register(r -> {
			final GaloEntity g = r.indomado();
			if (!r.venceu() || g == null || !(NOMES.get(g.individuo()) instanceof Nome n) || !n.paga())
				return;
			NOMES.put(g.individuo(), new Nome(n.apelido(), false)); // a última Pena ainda pode pegá-lo: o nome vai junto, o prêmio já saiu
			premiar(r.jogador(), Apelidos.chamado(g.especie(), g.apelidoDoMato()));
		});
		EventosRinha.CAPTUROU.register((p, novo, especieNova, naRinha) -> {
			if (NOMES.remove(novo.individuo()) instanceof Nome n && n.paga())
				premiar(p, Apelidos.chamado(novo));
		});
	}

	private static void premiar(ServerPlayer p, String nome) {
		Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, GRAOS));
		Maravilhas.dar(p, new ItemStack(PenaEspecial.PRIMEIRA.item(), PENAS));
		p.displayClientMessage(Textos.t("famoso.venceu", nome, GRAOS, PENAS).withStyle(ChatFormatting.GOLD), true);
	}

	/** O galeto do mundo se chama assim ("" = perdeu o nome): quem o capturar fica com o nome. */
	public static void lembrar(GaloEntity g, String apelido) {
		if (g.individuo() == null)
			return;
		if (apelido.isEmpty())
			NOMES.remove(g.individuo());
		else
			NOMES.put(g.individuo(), new Nome(apelido, !Terras.ehChefe(g) && !Terras.ehInvasor(g)));
	}

	/** O nome que este indivíduo tinha no mato; "" = nenhum. */
	public static String nomeDe(Individuo ind) {
		return NOMES.get(ind) instanceof Nome n ? n.apelido() : "";
	}

	/** Dá a ele um dos apelidos da espécie, na língua de quem está mais perto. */
	public static void batizar(ServerLevel mundo, GaloEntity g) {
		if (g.apelidoDoMato().isEmpty())
			g.apelidarNoMato("=" + Apelidos.daEspecie(Textos.Lingua.de(mundo.getNearestPlayer(g, 128) instanceof ServerPlayer p ? p : null), g.especie(), mundo.getRandom().nextInt()) + "=");
	}

	/** Como esta pessoa lê o nome dele. */
	public static net.minecraft.network.chat.Component nome(ServerPlayer p, GaloEntity g) {
		return g.apelidoDoMato().isEmpty() ? net.minecraft.network.chat.Component.translatable("entity.galetocraft." + g.especie())
				: net.minecraft.network.chat.Component.literal(Apelidos.chamado(g.especie(), g.apelidoDoMato()));
	}

	/** Dois vão brigar: quem está perto e ainda não sabe como funciona lê uma frase. */
	public static void avisarBriga(ServerLevel mundo, GaloEntity um, GaloEntity dois) {
		for (ServerPlayer p : mundo.players()) {
			final int viu = p.getAttachedOrElse(VIU, 0);
			if (viu >= DICAS || p.isSpectator() || p.distanceTo(um) > OUVE)
				continue;
			p.setAttached(VIU, viu + 1);
			p.displayClientMessage(Textos.t("briga.dica").withStyle(ChatFormatting.YELLOW), true);
		}
	}

	/** Larga penas (e às vezes algo mais) no chão e corre para longe. */
	public static void perdeuABriga(ServerLevel mundo, GaloEntity g, GaloEntity deQuem) {
		g.apelidarNoMato("");
		g.clearHome();
		Despojos.daBriga(mundo, g);
		g.assustarJunto(deQuem);
	}

	/** Canta, ganha nome e fica dono do pedaço. */
	public static void venceuABriga(ServerLevel mundo, GaloEntity g) {
		batizar(mundo, g);
		g.setHomeTo(g.blockPosition(), PEDACO);
		g.comemorarVitoria();
		br.galetocraft.entidade.Vozes.cantar(g);
		final Vec3 c = g.position();
		mundo.sendParticles(br.galetocraft.efeito.Miudos.ESTRELINHA, c.x, c.y + g.getBbHeight() + 0.2, c.z, 10, 0.5, 0.25, 0.5, 0.03);
	}

	/** Só para as provas: esta pessoa volta a ver a dica. */
	public static void testeEsquecer(Player p) {
		p.removeAttached(VIU);
	}
}
