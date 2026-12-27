package br.galetocraft.mundo;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.MoonPhase;

/**
 * A lua cheia do próprio Minecraft, uma noite em cada oito. Até o sol nascer, quem só sai de noite vem em dobro e canta mais, a pena
 * dourada aparece duas vezes mais, e nas vilas a gente fica na rua até tarde, de lanterna na mão. Não há perigo nenhum: é uma noite bonita
 * para sair de casa.
 */
public final class LuaCheia {
	/** A noite, em ticks do dia; e entre que horas sai o aviso: com o sol ainda no céu, dá tempo de se arrumar. */
	private static final int ESCURECE = 12523, CLAREIA = 23478, AVISA = 11500, AVISA_ATE = 13500;
	/** Quantas vezes mais eles vêm; e quantos ticks a gente das vilas fica a mais na rua. */
	private static final int VEZES = 2, SERAO = 3500;
	/** De quanto em quanto tempo alguém canta perto de uma pessoa, em ticks, e até que distância dela. */
	private static final int CANTA = 400, PERTO = 48;

	/** O dia do último aviso, no mundo de cima: uma linha só por lua, mesmo se o mundo fechar no meio da tarde. */
	private static final AttachmentType<Long> AVISOU = AttachmentRegistry.create(GaletocraftMod.id("lua_cheia"), b -> b.persistent(Codec.LONG));

	private LuaCheia() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 100 == 0)
				avisar(s.overworld());
			if (s.getTickCount() % CANTA == 0 && agora(s.overworld()))
				cantar(s.overworld());
		});
	}

	private static MoonPhase fase(ServerLevel mundo) {
		return mundo.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, BlockPos.ZERO);
	}

	/** A lua desta noite é cheia: vale o dia inteiro, desde que o sol nasce. */
	public static boolean hoje(ServerLevel mundo) {
		final ServerLevel principal = mundo.getServer().overworld();
		return Calendario.ligado(principal) && fase(principal) == MoonPhase.FULL_MOON;
	}

	/** A de amanhã é. */
	public static boolean amanha(ServerLevel mundo) {
		final ServerLevel principal = mundo.getServer().overworld();
		return Calendario.ligado(principal) && fase(principal) == MoonPhase.WAXING_GIBBOUS;
	}

	/** É noite de lua cheia agora, no mundo de cima. */
	public static boolean agora(ServerLevel mundo) {
		return mundo == mundo.getServer().overworld() && noite(Math.floorMod(mundo.getDayTime(), 24000L)) && hoje(mundo);
	}

	static boolean noite(long hora) {
		return hora >= ESCURECE && hora < CLAREIA;
	}

	/** Quantas vezes mais esta espécie aparece agora: só quem é da noite, e só nesta noite. */
	public static int vezes(ServerLevel mundo, String especie) {
		return HabitatGaletos.noturno(especie) && agora(mundo) ? VEZES : 1;
	}

	/** Quantas vezes mais visitas chegam cantando ao anoitecer. */
	public static int vezes(ServerLevel mundo) {
		return agora(mundo) ? VEZES : 1;
	}

	/** De quantos em quantos nasce um de pena dourada agora. */
	public static int penaDourada(ServerLevel mundo) {
		return agora(mundo) ? PenaDourada.N.luaCheia() : PenaDourada.N.umEm();
	}

	/** Quantos ticks a mais a gente das vilas fica acordada esta noite. */
	public static int serao(ServerLevel mundo) {
		return agora(mundo) ? SERAO : 0;
	}

	/** Uma linha só, ao entardecer, para quem está no mundo de cima. */
	private static void avisar(ServerLevel mundo) {
		final long hora = Math.floorMod(mundo.getDayTime(), 24000L);
		if (hora < AVISA || hora >= AVISA_ATE || mundo.players().isEmpty() || !hoje(mundo))
			return;
		final long dia = Dia.hoje(mundo);
		if (mundo.getAttachedOrElse(AVISOU, -1L) == dia)
			return;
		mundo.setAttached(AVISOU, dia);
		for (ServerPlayer p : mundo.players())
			GerenciadorRinhas.dizer(p, Textos.t("lua.cheia").withStyle(ChatFormatting.GOLD));
	}

	/** Perto de cada pessoa, um galeto do mato que está acordado e à toa canta para a lua. */
	private static void cantar(ServerLevel mundo) {
		final Set<GaloEntity> ja = new HashSet<>();
		for (ServerPlayer p : mundo.players()) {
			if (!p.isAlive() || GerenciadorRinhas.emRinha(p))
				continue;
			final List<GaloEntity> l = mundo.getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(PERTO), g -> !ja.contains(g) && g.papel() == Papel.MATO
					&& !g.isDormindo() && !g.emRinha() && !g.isAssustado() && !g.preso() && g.onGround() && g.getNavigation().isDone());
			if (l.isEmpty())
				continue;
			final GaloEntity g = l.get(p.getRandom().nextInt(l.size()));
			ja.add(g);
			g.cantar();
		}
	}

	/** Para o teste automático: como se ninguém tivesse sido avisado ainda. */
	public static void testeEsquecer(ServerLevel mundo) {
		mundo.getServer().overworld().removeAttached(AVISOU);
	}
}
