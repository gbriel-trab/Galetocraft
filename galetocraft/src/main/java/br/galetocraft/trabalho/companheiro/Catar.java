package br.galetocraft.trabalho.companheiro;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Acabou o serviço e ficou coisa espalhada pelo chão: ele vai de uma à outra e cata ({@link Papo}). */
final class Catar implements Tarefa {
	/** Quanto insiste numa só (ticks): a que rolou para um buraco fica para a pessoa. */
	private static final int INSISTE = 160;

	private final Papo papo;
	private @Nullable ItemEntity agora;
	private Vec3 foco;
	private int insiste, tinha;
	/** O corpo dele não chega até este. */
	private boolean longeDemais;

	/** @param daqui para onde ele olha enquanto o que caiu ainda não parou */
	Catar(Papo papo, Vec3 daqui) {
		this.papo = papo;
		this.foco = daqui;
		this.tinha = papo.noChao();
	}

	@Override
	public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
		final int ha = papo.noChao();
		tinha = Math.max(tinha, ha);
		final var c = Companheiro.corpo(quem);
		if (agora != null && c != null && (longeDemais || ++insiste > INSISTE)) {
			papo.puxar(c, agora);
			agora = null;
		}
		longeDemais = false;
		if (agora == null || !agora.isAlive()) {
			agora = papo.maisPerto(c == null ? quem.position() : c.position());
			insiste = 0;
		}
		if (agora == null)
			return ha > 0; // o que acabou de cair ainda vai
		foco = agora.position().add(0, 0.2, 0);
		return true;
	}

	@Override
	public Vec3 foco() {
		return foco;
	}

	/** Bem perto: ele cata com o bico. */
	@Override
	public double braco() {
		return 1.2;
	}

	@Override
	public boolean semLugar() {
		longeDemais = true;
		return true;
	}

	@Override
	public int feitos() {
		return tinha - papo.noChao();
	}

	@Override
	public int total() {
		return tinha;
	}

	@Override
	public boolean bica() {
		return true; // ele só se abaixa: quem o faz catar é o Papo
	}

	@Override
	public boolean ensina() {
		return false;
	}
}
