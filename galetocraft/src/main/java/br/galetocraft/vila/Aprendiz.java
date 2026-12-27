package br.galetocraft.vila;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O dia do aprendiz de uma vila: fica no largo, treinando com o galeto dele, e chama quem passa para uma Rinha. Chama uma vez por visita e
 * não anda atrás de ninguém. Quem ele é e a história dele com cada pessoa: {@link Aprendizes}.
 */
final class Aprendiz extends Morador {
	/** A beira de dentro do largo: no meio dele ficaria no caminho de todo mundo. */
	private static final double DO_MEIO = 4;
	private static final int GESTO = 40;

	/** Quem ele já chamou desde que saiu de casa. */
	private final Set<UUID> chamou = new HashSet<>();
	/** Com quem está numa Rinha, até a cena do fim acabar e ele dizer o que tem a dizer. */
	private @Nullable ServerPlayer luta;
	private boolean acabou;
	private long desde;
	/** O que ainda vai dizer, uma frase de cada vez. */
	private final Deque<Component> falas = new ArrayDeque<>();
	private long proximaFala, treino, gesto;

	Aprendiz(PovoEntity eu, LugarMemoria casa, int vaga) {
		super(eu, casa, vaga);
		Aprendizes.trocarDeRoupa((ServerLevel) eu.level(), vila());
	}

	Vila vila() {
		return casa.vila();
	}

	/** Só para o teste automático: como se tivesse acabado de sair de casa. */
	void testeEsquecer() {
		chamou.clear();
	}

	/** Está numa Rinha, ou acabando de sair de uma? */
	boolean lutando() {
		return luta != null;
	}

	// ---------------------------------------------------------------- o largo

	@Override
	void decidir(ServerLevel mundo, int hora) {
		if (casa.rinha != null || ehTarde(hora) && sorte.nextBoolean() || !treinarNoLargo(mundo))
			super.decidir(mundo, hora);
	}

	private boolean treinarNoLargo(ServerLevel mundo) {
		final Marca.Lugar l = maisVazio(mundo, Vec3.atBottomCenterOf(vila().praca()), DO_MEIO, Povo.LARGO - 0.6);
		if (l == null)
			return false;
		ir(l.onde(), () -> chegouEm(l, 500 + sorte.nextInt(700)));
		return true;
	}

	/** Os dois treinando: ele mostra como se faz, e o galeto faz. */
	private void treinar(long agora) {
		if (gesto > 0 && agora >= gesto) {
			gesto = 0;
			eu.gesticular(false);
		}
		final GaloEntity c = compadre == null ? null : compadre.corpo();
		if (agora < treino || c == null || !sozinha() || eu.sentado() || eu.acenando() || !c.closerThan(eu, 4))
			return;
		treino = agora + 90 + sorte.nextInt(70);
		gesto = agora + GESTO;
		eu.gesticular(true);
		c.tocar(GaloEntity.EXIBIR);
	}

	// ---------------------------------------------------------------- o convite

	@Override
	void reparar(ServerLevel mundo, long agora) {
		if (!voltando())
			for (ServerPlayer p : mundo.players())
				if (p.closerThan(eu, Aprendizes.CHAMA_A) && !chamou.contains(p.getUUID()) && !p.isInvisible() && eu.hasLineOfSight(p) && Aprendizes.podeChamar(p, vila())
						&& Povo.podeOuvir(p.getUUID(), agora, FALA)) {
					convidar(p);
					return;
				}
		super.reparar(mundo, agora);
	}

	private void convidar(ServerPlayer p) {
		chamou.add(p.getUUID());
		Aprendizes.trocarDeRoupa(p, vila());
		conversar(p);
		acenar(60);
		eu.dizer(Aprendizes.convite(p, vila(), sorte));
		if (compadre != null && compadre.corpo() != null)
			compadre.corpo().tocar(GaloEntity.CANTAR);
	}

	// ---------------------------------------------------------------- a Rinha

	/** Começou: o corpo dele já está atrás do galeto dele, e o do lado é o que está em campo. */
	void lutar(ServerPlayer com) {
		soltar();
		chamou.add(com.getUUID());
		falas.clear();
		eu.gesticular(false);
		eu.dizer(Component.empty());
		luta = com;
		acabou = false;
		desde = eu.level().getGameTime();
	}

	/** Acabou: é isto que ele diz, assim que o último galeto cair. */
	void terminou(List<Component> oQue) {
		falas.addAll(oQue);
		acabou = true;
		desde = proximaFala = eu.level().getGameTime() + 10;
	}

	@Override
	boolean ocupada(ServerLevel mundo, long agora) {
		if (luta == null) {
			treinar(agora);
			return false;
		}
		if (!acabou) {
			final GerenciadorRinhas.EmCampo c = GerenciadorRinhas.emCampo(luta);
			if (c != null)
				eu.getLookControl().setLookAt(c.dele(), 30, 30);
			if (GerenciadorRinhas.emRinha(luta))
				desde = agora;
			else if (agora - desde > 200) // quem avisa o fim é a Rinha; se o aviso nunca vier, ele não fica plantado ali
				terminou(List.of());
			return true;
		}
		eu.getLookControl().setLookAt(luta, 30, 30);
		if (agora >= proximaFala && !falas.isEmpty()) {
			final Component frase = falas.poll();
			eu.dizer(frase);
			luta.sendSystemMessage(GalistaEntity.noChat(eu.getName().getString(), frase));
			proximaFala = agora + FALA;
		}
		if (agora < proximaFala || !falas.isEmpty() || GerenciadorRinhas.emCenaCom(eu))
			return true;
		luta = null;
		parou(eu.blockPosition());
		ficar(20);
		return false;
	}
}
