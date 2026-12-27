package br.galetocraft.foto;

import java.util.Map;
import java.util.Optional;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.chefe.VooCurto;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.foto.Foto.Clima;
import br.galetocraft.foto.Foto.Hora;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Fotografo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um galeto no tapete do fotógrafo: ele aparece ao lado, pula para cima e fica na pose que a pessoa escolheu, até ela sair, se afastar ou
 * chamar outro.
 */
public final class Sessao {
	private enum Fase { CHEGA, PULA, POSA }

	/** Quanto ele espera antes de pular, quanto respira entre um gesto e o mesmo gesto outra vez, e quanto vai do "Olha o passarinho!" até a foto. Em ticks. */
	private static final int RESPIRA = 9, OUTRA_VEZ = 14, PASSARINHO = 14;
	/** Quantas frases o fotógrafo tem para essa hora ("foto.fala.1"...). */
	private static final int FALAS = 4;
	/** A que distância do meio do tapete ele aparece, e a que altura fica quem posa voando, em blocos. */
	private static final double AO_LADO = 2.2;
	/** Quanto quem posa voando fica acima do tapete, em blocos. */
	public static final double NO_AR = 0.55;
	/** Ele olha um pouco para a direita de quem o vê, como nas fotos, em graus. */
	private static final float DE_LADO = 35;
	/** O clipe de cada pose que é um gesto: ele o repete. */
	private static final Map<Pose, String> GESTOS = Map.of(Pose.OLHANDO, "olhar", Pose.CANTANDO, GaloEntity.CANTAR, Pose.EXIBINDO, GaloEntity.EXIBIR, Pose.CISCANDO, "ciscar", Pose.BOCEJANDO,
			GaloEntity.BOCEJAR);

	final ServerPlayer quem;
	final Guardado galeto;
	private final ServerLevel mundo;
	private final PanoMemoria pano;
	final GaloEntity corpo;
	private final BlockPos maquina;
	private final Vec3 tapete;
	private final float giro;
	private Fase fase = Fase.CHEGA;
	private Pose pose;
	private long desde, gesto;
	/** Em que tick a foto sai; 0 = ninguém pediu. */
	private long clique;
	private @Nullable VooCurto voo;
	private double alto;
	private boolean fechada;

	private Sessao(ServerPlayer quem, PanoMemoria pano, Guardado galeto, GaloEntity corpo, Direction frente, Pose pose) {
		this.quem = quem;
		this.mundo = quem.level();
		this.pano = pano;
		this.galeto = galeto;
		this.corpo = corpo;
		final BlockPos onde = PanoBlock.tapete(pano.getBlockPos(), frente);
		this.maquina = PanoBlock.maquina(onde, frente);
		this.tapete = Vec3.atBottomCenterOf(onde);
		this.giro = frente.toYRot() - DE_LADO;
		this.pose = pose;
		this.desde = mundo.getGameTime();
		pano.usar(quem.getUUID());
	}

	/** Esta espécie sabe fazer esta pose? Quem não tem pernas não cisca. */
	public static boolean sabe(String especie, Pose pose) {
		return !GESTOS.containsKey(pose) || Animacoes.de(especie).tem(GESTOS.get(pose));
	}

	/** null = ele não pôde aparecer aqui. */
	static @Nullable Sessao chamar(ServerPlayer quem, PanoMemoria pano, Guardado galeto, Pose pose) {
		final Direction frente = pano.getBlockState().getValue(BlocoDoTerreiro.FACING);
		final Vec3 meio = Vec3.atBottomCenterOf(PanoBlock.tapete(pano.getBlockPos(), frente));
		// ele chega pelo lado de quem chamou
		final Direction lado = quem.position().subtract(meio).dot(Vec3.atLowerCornerOf(frente.getClockWise().getUnitVec3i())) > 0 ? frente.getClockWise() : frente.getCounterClockWise();
		final Vec3 de = meio.relative(lado, AO_LADO).relative(frente, 0.6);
		if (galeto.id().equals(ColoEMontaria.quemEstaFora(quem)))
			ColoEMontaria.recolher(quem);
		final GaloEntity corpo = GaloEntity.porCopia(quem.level(), galeto.especie(), galeto.individuo(), Papel.PLATEIA, de, Estrada.giro(de, meio));
		if (corpo == null)
			return null;
		corpo.setNoAi(true);
		corpo.prender(true); // quem posa não canta nem cisca por conta própria
		corpo.setNoGravity(true);
		corpo.setInvulnerable(true);
		PoleiroVida.sopro(quem.level(), corpo);
		return new Sessao(quem, pano, galeto, corpo, frente, pose);
	}

	boolean acabouDeChegar() {
		return fase == Fase.CHEGA;
	}

	/** Agora assim. */
	void pose(Pose nova) {
		if (nova == pose)
			return;
		pose = nova;
		if (fase == Fase.POSA)
			comecar();
	}

	private void passar(Fase nova) {
		fase = nova;
		desde = mundo.getGameTime();
	}

	/** Um tick. Devolve false quando ele já foi embora. */
	boolean tick() {
		if (fechada)
			return false;
		if (pano.isRemoved() || corpo.isRemoved() || !quem.isAlive() || quem.level() != mundo || !quem.position().closerThan(tapete, Estudio.SAIU) || GerenciadorRinhas.emRinha(quem)
				|| Fotografo.noPosto(mundo, maquina) == null) {
			fechar();
			return false;
		}
		final long agora = mundo.getGameTime();
		switch (fase) {
			case CHEGA -> {
				if (agora - desde < RESPIRA)
					return true;
				voo = VooCurto.levantar(mundo, corpo, tapete);
				if (voo == null)
					corpo.setPos(tapete);
				passar(Fase.PULA);
			}
			case PULA -> {
				if (voo != null && voo.voar(mundo))
					return true;
				voo = null;
				passar(Fase.POSA);
				comecar();
			}
			case POSA -> posar(agora);
		}
		return true;
	}

	private void comecar() {
		corpo.setDormindo(pose == Pose.DORMINDO);
		corpo.setDeitado(pose == Pose.DEITADO);
		if (pose == Pose.VOANDO || corpo.isVoando())
			corpo.voar(pose == Pose.VOANDO);
		corpo.dancar(pose == Pose.DANCANDO ? GaloEntity.DANCA_ABRE : GaloEntity.SEM_DANCA);
		corpo.setAggressive(pose == Pose.BRIGANDO);
		gesto = 0;
	}

	private void posar(long agora) {
		if (clique > 0 && agora >= clique) {
			clique = 0;
			revelar();
		}
		final double la = pose == Pose.VOANDO ? NO_AR : 0;
		alto += Math.clamp(la - alto, -0.08, 0.08);
		corpo.setPos(tapete.x, tapete.y + alto, tapete.z);
		corpo.setYRot(giro);
		corpo.setYBodyRot(giro);
		corpo.setYHeadRot(giro);
		final String clipe = GESTOS.get(pose);
		if (clipe == null || agora < gesto)
			return;
		gesto = agora + OUTRA_VEZ + (pose == Pose.CANTANDO ? corpo.cantar() : corpo.tocar(clipe) ? Animacoes.de(corpo.especie()).ticks(clipe) : 0);
	}

	/** "Olha o passarinho!" */
	void bater() {
		if (fase != Fase.POSA || clique > 0)
			return;
		clique = mundo.getGameTime() + PASSARINHO;
		final PovoEntity pessoa = Fotografo.noPosto(mundo, maquina);
		if (pessoa != null)
			pessoa.dizer(Textos.t("foto.fala." + (1 + mundo.getRandom().nextInt(FALAS))));
	}

	/** Clarão, e a foto sai. */
	private void revelar() {
		final Vec3 lente = Vec3.atBottomCenterOf(maquina).add(0, 1.2, 0).lerp(tapete.add(0, 1.2, 0), 0.25);
		mundo.sendParticles(ParticleTypes.POOF, lente.x, lente.y + 0.5, lente.z, 6, 0.12, 0.1, 0.12, 0.01);
		mundo.playSound(null, lente.x, lente.y, lente.z, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1, 1.5f);
		mundo.playSound(null, lente.x, lente.y, lente.z, SoundEvents.DISPENSER_DISPENSE, SoundSource.PLAYERS, 0.5f, 1.8f);
		final Vila vila = Vilas.daqui(mundo, pano.getBlockPos());
		final String nome = galeto.memoria().apelido().isEmpty() ? "" : Apelidos.nome(Textos.Lingua.de(quem), galeto);
		Estudio.revelar(quem, new Foto(galeto.especie(), pose, pano.fundo().isEmpty() ? "campo" : pano.fundo(), Hora.DIA, Clima.LIMPO, galeto.individuo().penaDourada(), nome,
				vila == null ? "" : Foto.lugar(vila.nome()), (int) Dia.hoje(mundo), Optional.empty(), ""));
	}

	/** Ele vai embora numa nuvenzinha. */
	void fechar() {
		if (fechada)
			return;
		fechada = true;
		if (!pano.isRemoved())
			pano.usar(null);
		if (!corpo.isRemoved()) {
			PoleiroVida.sopro(mundo, corpo);
			corpo.discard();
		}
	}

	// ---------------------------------------------------------------- para as provas

	public GaloEntity testeCorpo() {
		return corpo;
	}

	public String testeFase() {
		return fase.name();
	}

	public Pose testePose() {
		return pose;
	}
}
