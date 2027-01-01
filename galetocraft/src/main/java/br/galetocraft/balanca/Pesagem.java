package br.galetocraft.balanca;

import java.util.UUID;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.chefe.VooCurto;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Peso;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Ouvintes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um galeto na balança: ele aparece ao lado do estrado, pula em cima, o tampo afunda, o ponteiro gira e pára, o livro é conferido e ele vai
 * embora. Se a pessoa se afasta, entra numa Rinha ou chama outro no meio, este desce na hora, e o que não chegou a ser pesado não conta.
 */
public final class Pesagem {
	private enum Fase { CHEGA, PULA, PESA, MOSTRA }

	/** Quanto ele espera antes de pular e quanto fica em cima depois de o ponteiro parar; com menos do primeiro, chamá-lo outra vez não recomeça nada. Em ticks. */
	private static final int RESPIRA = 9, FICA = 80;
	/** A que distância do meio do estrado ele aparece, em blocos. */
	private static final double AO_LADO = 1.7;
	private static final int FRASES = 3;

	final ServerPlayer quem;
	private final ServerLevel mundo;
	private final BalancaMemoria balanca;
	private final Guardado galeto;
	private final GaloEntity corpo;
	private final int peso;
	/** Em cima do estrado, com o tampo em repouso. */
	private final Vec3 tampo;
	private Fase fase = Fase.CHEGA;
	private long desde;
	private @Nullable VooCurto voo;
	private boolean fechada;

	private Pesagem(ServerPlayer quem, BalancaMemoria balanca, Guardado galeto, GaloEntity corpo, Vec3 tampo) {
		this.quem = quem;
		this.mundo = quem.level();
		this.balanca = balanca;
		this.galeto = galeto;
		this.corpo = corpo;
		this.tampo = tampo;
		this.peso = Peso.de(galeto.especie(), galeto.individuo());
		this.desde = mundo.getGameTime();
	}

	/** null = ele não pôde aparecer aqui. */
	static @Nullable Pesagem chamar(ServerPlayer quem, BalancaMemoria balanca, Guardado galeto) {
		final ServerLevel mundo = quem.level();
		final BlockPos estrado = balanca.getBlockPos();
		// para longe da coluna; quem é mais largo que o estrado pisa um pouco para fora, para não encostar nela
		final Direction fora = balanca.getBlockState().getValue(BlocoDoTerreiro.FACING).getClockWise();
		final Vec3 meio = Vec3.atBottomCenterOf(estrado), lado = meio.relative(fora, AO_LADO);
		if (galeto.id().equals(ColoEMontaria.quemEstaFora(quem)))
			ColoEMontaria.recolher(quem);
		final GaloEntity corpo = GaloEntity.porCopia(mundo, galeto, Papel.PLATEIA, lado, Estrada.giro(lado, meio));
		if (corpo == null)
			return null;
		corpo.setNoAi(true);
		corpo.setNoGravity(true); // quem o segura é o tampo, que afunda
		corpo.setInvulnerable(true);
		PoleiroVida.sopro(mundo, corpo);
		balanca.chamou(quem.getUUID());
		return new Pesagem(quem, balanca, galeto, corpo, meio.relative(fora, Math.max(0, (corpo.getBbWidth() - 1) / 2)).add(0, BalancaBlock.TAMPO, 0));
	}

	/** É este mesmo, e ele ainda nem pulou? */
	boolean acabouDeChegar(UUID qual) {
		return fase == Fase.CHEGA && galeto.id().equals(qual);
	}

	private void passar(Fase nova) {
		fase = nova;
		desde = mundo.getGameTime();
	}

	/** Um tick. Devolve false quando ele já desceu. */
	boolean tick() {
		if (fechada)
			return false;
		if (balanca.isRemoved() || corpo.isRemoved() || !quem.isAlive() || quem.level() != mundo || !quem.position().closerThan(tampo, Balanca.SAIU) || GerenciadorRinhas.emRinha(quem)) {
			fechar();
			return false;
		}
		final long agora = mundo.getGameTime(), passou = agora - desde;
		switch (fase) {
			case CHEGA -> {
				if (passou < RESPIRA)
					return true;
				voo = VooCurto.levantar(mundo, corpo, tampo);
				if (voo == null)
					corpo.setPos(tampo);
				passar(Fase.PULA);
			}
			case PULA -> {
				if (voo != null && voo.voar(mundo))
					return true;
				voo = null;
				balanca.pesar(peso);
				som(SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_ON, 0.8f, 1.1f - Math.min(0.5f, peso / 600f));
				passar(Fase.PESA);
			}
			case PESA -> {
				ficar(agora);
				if (balanca.parou(agora)) {
					anunciar();
					passar(Fase.MOSTRA);
				}
			}
			case MOSTRA -> {
				ficar(agora);
				if (passou >= FICA) {
					fechar();
					return false;
				}
			}
		}
		return true;
	}

	/** Ele afunda com o tampo e se vira para quem o trouxe. */
	private void ficar(long agora) {
		corpo.setPos(tampo.x, tampo.y - BalancaBlock.AFUNDA * balanca.afunda(agora), tampo.z);
		final float giro = Mth.approachDegrees(corpo.getYRot(), Estrada.giro(corpo.position(), quem.position()), 15);
		corpo.setYRot(giro);
		corpo.setYBodyRot(giro);
		corpo.setYHeadRot(giro);
	}

	private void anunciar() {
		final Recordes livro = Recordes.de(mundo);
		final Recordes.Bateu bateu = livro.trouxe(quem, galeto);
		ServerPlayNetworking.send(quem, new Balanca.Pesou(galeto.id(), peso, bateu.maior(), bateu.menor(), livro.linha(DadosGaletocraft.get().especie(galeto.especie()), mundo.getSeed())));
		som(SoundEvents.NOTE_BLOCK_BELL.value(), 1, bateu.algum() ? 1.5f : 0.9f);
		if (!bateu.algum())
			return;
		final String nome = Apelidos.nome(Textos.Lingua.de(quem), galeto), tipo = bateu.maior() ? "maior" : "menor";
		balanca.quadrinho(new BalancaMemoria.Quadrinho(galeto.especie(), bateu.maior(), peso, nome, quem.getName().getString()));
		corpo.cantar();
		final Component fala = Textos.t("balanca.povo." + tipo + "." + (1 + mundo.getRandom().nextInt(FRASES)), nome, Peso.texto(peso));
		if (Ouvintes.reparar(mundo, tampo, fala))
			som(ModSons.PALMAS, 0.7f, 1);
	}

	private void som(SoundEvent qual, float volume, float tom) {
		mundo.playSound(null, tampo.x, tampo.y + 0.5, tampo.z, qual, SoundSource.BLOCKS, volume, tom);
	}

	/** Ele vai embora numa nuvenzinha, e o ponteiro volta ao zero. */
	void fechar() {
		if (fechada)
			return;
		fechada = true;
		if (!corpo.isRemoved()) {
			PoleiroVida.sopro(mundo, corpo);
			corpo.discard();
		}
		if (!balanca.isRemoved())
			balanca.pesar(0);
	}

	// ---------------------------------------------------------------- para as provas

	public GaloEntity testeCorpo() {
		return corpo;
	}

	public String testeFase() {
		return fase.name();
	}
}
