package br.galetocraft.casa;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** Abre às cenas de teste o que o poleiro guarda para si. */
public final class AcessoPoleiro {
	private AcessoPoleiro() {}

	/** O poleiro passa a ser deste jogador, que pode nem estar na lista de quem joga (o dono fora do ar). */
	public static void dono(PoleiroMemoria p, ServerPlayer novo) {
		p.tomarPosse(novo);
		p.atualizar(novo);
	}

	/** A distância de meio a meio que estes dois pedem no arrasta-pé. */
	public static double distanciaDaDanca(br.galetocraft.entidade.GaloEntity a, br.galetocraft.entidade.GaloEntity b) {
		return Danca.distancia(a.clipes().danca(), b.clipes().danca());
	}

	public static double distanciaDaDanca(String a, String b) {
		return Danca.distancia(br.galetocraft.dados.Animacoes.de(a).danca(), br.galetocraft.dados.Animacoes.de(b).danca());
	}

	/** O que sobra do poleiro depois de salvar e abrir o mundo. */
	public static PoleiroMemoria salvarELer(PoleiroMemoria p) {
		final var registros = p.getLevel().registryAccess();
		final CompoundTag salvo = p.saveWithoutMetadata(registros);
		final PoleiroMemoria novo = new PoleiroMemoria(p.getBlockPos(), p.getBlockState());
		novo.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registros, salvo));
		return novo;
	}

	/** O que está no balaio: "taturico: 1 leather", na ordem em que chegou. */
	public static List<String> presentes(PoleiroMemoria p) {
		return p.presentes().stream().map(x -> x.nome().getString() + ": " + x.item().getCount() + " " + BuiltInRegistries.ITEM.getKey(x.item().getItem()).getPath()).toList();
	}

	/** Quantas fêmeas deixaram presente: cada uma põe também um ovo. */
	public static int ovos(PoleiroMemoria p) {
		return (int) p.presentes().stream().filter(Balaio.Presente::femea).count();
	}

	/** O balaio confere o dia agora, sem esperar a vez dele. */
	public static void conferirBalaio(PoleiroMemoria p) {
		p.deixarPresentes((ServerLevel) p.getLevel());
	}

	/** O meio da boca do balaio, no mundo. */
	public static Vec3 balaio(PoleiroMemoria p) {
		return PoleiroBlock.balaio(p.getBlockPos(), p.getBlockState());
	}

	/** Como se ninguém tivesse viajado por este poleiro. */
	public static void semJornada(PoleiroMemoria casa) {
		casa.jornada(null);
	}

	/** Daqui em diante, quem descansa quer só este mimo, e já (null = volta ao normal). */
	public static void querMimo(PoleiroMemoria casa, br.galetocraft.trabalho.base.Mimo qual) {
		casa.vida.lida().testeMimo = qual;
	}

	/** Quem está aproveitando este mimo agora. */
	public static List<br.galetocraft.entidade.GaloEntity> noMimo(PoleiroMemoria casa, br.galetocraft.trabalho.base.Mimo qual) {
		return casa.vida.lida().noMimo(qual);
	}
}
