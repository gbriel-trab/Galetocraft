package br.galetocraft.casa;

import br.galetocraft.entidade.GaloEntity;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.level.ServerPlayer;

/** Abre às cenas de teste a conta de quanto tempo o dono passou longe. */
public final class AcessoSaudade {
	private static final long UM_DIA = 86_400_000L;

	private AcessoSaudade() {}

	/** Ele esteve perto do poleiro pela última vez há tantos dias de verdade e tantos do jogo. */
	public static void longe(ServerPlayer p, int deVerdade, int doJogo) {
		p.setAttached(Saudade.TIPO, new UltimaVez(p.level().getDayTime() - doJogo * 24000L, p.level().getGameTime() - doJogo * 24000L,
				System.currentTimeMillis() - deVerdade * UM_DIA, 0));
	}

	/** Nunca esteve perto (mundo antigo). */
	public static void nunca(ServerPlayer p) {
		p.removeAttached(Saudade.TIPO);
	}

	/** Dias de festa que ainda se deve a ele (−1 = nada anotado). */
	public static int devidos(ServerPlayer p) {
		return p.getAttached(Saudade.TIPO) == null ? -1 : p.getAttached(Saudade.TIPO).devidos();
	}

	public static String texto(ServerPlayer p) {
		return p.getAttached(Saudade.TIPO) == null ? "nada" : UltimaVez.CODEC.encodeStart(JsonOps.INSTANCE, p.getAttached(Saudade.TIPO)).getOrThrow().toString();
	}

	/** Há uma festa (e não uma dança) neste poleiro? */
	public static boolean acontece(PoleiroMemoria poleiro) {
		return poleiro.vida.saudade().acontece();
	}

	/** Quanto o mais atrasado da festa está longe do lugar dele, em blocos. */
	public static double foraDoLugar(PoleiroMemoria poleiro) {
		return poleiro.vida.saudade().foraDoLugar();
	}

	/** Quem da festa ainda não está no lugar, a quantos blocos dele, e se anda. */
	public static java.util.List<String> atrasados(PoleiroMemoria poleiro) {
		return poleiro.vida.saudade().atrasados();
	}

	/** Está numa festa (ou numa dança) agora? */
	public static boolean naFesta(PoleiroMemoria poleiro, GaloEntity g) {
		return poleiro.vida.emprestado(g);
	}
}
