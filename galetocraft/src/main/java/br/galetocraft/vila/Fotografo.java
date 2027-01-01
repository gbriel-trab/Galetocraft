package br.galetocraft.vila;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.foto.Estudio;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.registro.BlocoDoTerreiro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O dia de quem fotografa: de manhã à tardinha está ao lado da máquina, no largo; depois, é mais uma pessoa da vila. */
public final class Fotografo extends Morador {
	/** Quem está a esta distância do posto já atende, em blocos. */
	private static final double PERTO = 0.8;
	private static final int DESISTE = 1200;

	private boolean noPosto, mostra;

	Fotografo(PovoEntity eu, LugarMemoria casa, int vaga) {
		super(eu, casa, vaga);
	}

	/** Quem cuida desta máquina, se já está ao lado dela; null = ainda não chegou, ou já foi para casa. */
	public static @Nullable PovoEntity noPosto(ServerLevel mundo, BlockPos maquina) {
		return Povo.acordados(mundo).stream().filter(p -> p.rotina instanceof Fotografo f && f.noPosto && f.maquina(mundo) != null && f.maquina(mundo).equals(maquina)).findFirst().orElse(null);
	}

	/** A máquina dela, enquanto o estúdio está de pé e carregado. */
	private @Nullable BlockPos maquina(ServerLevel mundo) {
		final Direction frente = frente(mundo);
		return frente == null ? null : PanoBlock.maquina(PanoBlock.tapete(casa.estudio(), frente), frente);
	}

	private @Nullable Direction frente(ServerLevel mundo) {
		final BlockPos pano = casa.estudio();
		return pano != null && mundo.isLoaded(pano) && mundo.getBlockState(pano).is(PanoBlock.PANO) ? mundo.getBlockState(pano).getValue(BlocoDoTerreiro.FACING) : null;
	}

	/** De que lado da máquina ela fica: sempre no mesmo, se os dois servem. */
	private @Nullable BlockPos posto(ServerLevel mundo) {
		final BlockPos maquina = maquina(mundo);
		if (maquina == null)
			return null;
		final Direction lado = (casa.semente(vaga) >>> 21 & 1) == 0 ? frente(mundo).getClockWise() : frente(mundo).getCounterClockWise();
		return livre(mundo, maquina.relative(lado)) ? maquina.relative(lado) : livre(mundo, maquina.relative(lado, -1)) ? maquina.relative(lado, -1) : null;
	}

	/** O estúdio está aberto a esta hora? */
	private static boolean aberto(int hora) {
		return hora < Povo.SEIS_DA_TARDE;
	}

	@Override
	void decidir(ServerLevel mundo, int hora) {
		final BlockPos posto = aberto(hora) ? posto(mundo) : null;
		if (posto == null) {
			noPosto = false;
			super.decidir(mundo, hora);
			return;
		}
		if (Vec3.atBottomCenterOf(posto).closerThan(eu.position(), PERTO)) {
			chegou(mundo, posto);
			return;
		}
		noPosto = false;
		if (falhas() > 0 && !alguemVe(mundo) || eu.tickCount > DESISTE) { // o caminho não deu: ela já está lá quando ninguém está olhando, ou depois de um tempo
			final Vec3 p = Vec3.atBottomCenterOf(posto);
			eu.snapTo(p.x, p.y, p.z, 0, 0);
			chegou(mundo, posto);
		} else
			ir(posto, () -> chegou(mundo, posto));
	}

	private void chegou(ServerLevel mundo, BlockPos posto) {
		if (maquina(mundo) == null) { // tiraram o pano enquanto ela vinha: não há mais estúdio
			noPosto = false;
			ficar(20);
			return;
		}
		noPosto = true;
		parou(posto);
		eu.trabalhar(!eu.trabalhando() && sorte.nextInt(3) == 0);
		if (eu.trabalhando())
			virar(giro(eu.position(), Vec3.atCenterOf(maquina(mundo))));
		else if (sorte.nextBoolean())
			virar(frente(mundo).getOpposite().toYRot());
		ficar(eu.trabalhando() ? 60 + sorte.nextInt(60) : 120 + sorte.nextInt(160));
	}

	/** Com um galeto no tapete, ela só tem olhos para ele. */
	@Override
	boolean ocupada(ServerLevel mundo, long agora) {
		if (!noPosto)
			return false;
		final BlockPos maquina = maquina(mundo);
		final GaloEntity posa = maquina == null ? null : Estudio.posando(mundo, maquina);
		if (posa == null) {
			if (mostra)
				eu.gesticular(false);
			mostra = false;
			return false;
		}
		mostra = true;
		eu.trabalhar(false);
		eu.gesticular(agora % 90 < 50);
		eu.getLookControl().setLookAt(posa, 30, 30);
		return true;
	}

	/** Uma Rinha ou um concurso no largo não a tira do lugar. */
	@Override
	boolean acabouODia(ServerLevel mundo, int hora) {
		final boolean acabou = !saiDeCasa(mundo, casa, vaga, hora);
		if (acabou || !aberto(hora))
			noPosto = false;
		else if (!noPosto) { // quem dorme na vila pula a noite: ela não acaba primeiro o descanso da tardinha
			final BlockPos posto = posto(mundo);
			if (posto != null && (parada() || !posto.equals(lugar()))) // às vezes ela descansa bem no posto: parada ali, também tem de decidir já
				largar();
		}
		return acabou;
	}

	/** Clicaram nela, no trabalho. */
	boolean clicou(ServerPlayer p) {
		if (!noPosto || casa.estudio() == null)
			return false;
		Estudio.clicou(p, casa.estudio());
		return true;
	}
}
