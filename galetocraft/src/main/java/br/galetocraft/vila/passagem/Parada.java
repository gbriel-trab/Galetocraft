package br.galetocraft.vila.passagem;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.vila.Oficio;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Alguém que veio vender hoje: quem é e onde armou. A pessoa some do mundo quando não há ninguém por perto e volta para o mesmo
 * lugar quando alguém chega; aqui fica a lembrança dela até o fim do dia.
 */
final class Parada {
	final ServerLevel mundo;
	final long dia;
	final Oficio oficio;
	final int corpo;
	final Component nome;
	/** A feira de que ela faz parte; null = veio até um jogador. */
	final @Nullable Feira feira;
	/** Quem já a viu: só eles a têm no mapa. */
	final Set<UUID> viram = new HashSet<>();
	/** Onde armou (o balcão, ou a canoa), e para que lado olha; null = ainda não chegou. */
	@Nullable Vec3 lugar;
	float giro;
	/** O canto da barraca ou da toalha; null = vende da canoa ou da sela. */
	@Nullable Canto canto;
	/** Onde o galeto do mascate espera. */
	@Nullable Vec3 vaga;
	/** Ela no mundo agora. */
	@Nullable ViajanteEntity pessoa;
	/** Já guardou tudo e foi embora: hoje não volta. */
	boolean foi;

	Parada(ServerLevel mundo, long dia, Oficio oficio, int corpo, Component nome, @Nullable Feira feira) {
		this.mundo = mundo;
		this.dia = dia;
		this.oficio = oficio;
		this.corpo = corpo;
		this.nome = nome;
		this.feira = feira;
	}

	/** Onde ela está, ou onde armou; null = não se sabe. */
	@Nullable Vec3 onde() {
		return pessoa != null && !pessoa.isRemoved() ? pessoa.position() : lugar;
	}

	/** O bloco para o mapa e para os avisos. */
	BlockPos bloco() {
		final Vec3 v = onde();
		return v == null ? BlockPos.ZERO : BlockPos.containing(v);
	}

	boolean noMundo() {
		return pessoa != null && !pessoa.isRemoved();
	}

	/** Hoje ela não volta mais: pegou a estrada, ou a hora de ir passou sem ninguém por perto para ver. */
	boolean acabou() {
		return foi || !noMundo() && Viagem.hora(mundo) >= DadosDaPassagem.get().horaDeIr();
	}
}
