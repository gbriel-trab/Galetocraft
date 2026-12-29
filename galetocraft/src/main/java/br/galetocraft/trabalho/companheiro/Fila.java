package br.galetocraft.trabalho.companheiro;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Bicada;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Um serviço que é um punhado de lugares, feitos um de cada vez: ele vai até o mais perto, bica quantas vezes for preciso e passa ao seguinte. */
abstract class Fila implements Tarefa {
	/** Um bloco sem nenhum lado livre só vai depois de todos os que têm. */
	private static final double TAPADO = 1e6;
	/** Quantos blocos ele tira do caminho, no máximo, para chegar a um só. */
	private static final int ABRE = 8;

	private final Set<BlockPos> falta;
	private final Talento gesto;
	private final Bicada bicada = new Bicada();
	/** Os que não dá para alcançar por enquanto: o que for quebrado ali perto pode abrir caminho. */
	private final Set<BlockPos> foraDeAlcance = new HashSet<>();
	private final Map<BlockPos, Integer> abertos = new HashMap<>();
	private @Nullable BlockPos agora;
	private int feitos;
	private Vec3 foco;

	Fila(Collection<BlockPos> lugares, Talento gesto) {
		this.falta = new LinkedHashSet<>(lugares);
		this.gesto = gesto;
		this.foco = lugares.isEmpty() ? Vec3.ZERO : Vec3.atCenterOf(falta.iterator().next());
	}

	/** Ainda há o que fazer aqui? Não: passa ao próximo, sem contar. */
	abstract boolean serve(ServerPlayer quem, ServerLevel mundo, BlockPos p);

	/** A última bicada encostou: faz o que há para fazer aqui. False = não pôde; passa ao próximo, sem contar. */
	abstract boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p);

	/** O que há para fazer acabou: há mais alguma coisa? (Pode pôr mais lugares com {@link #mais}.) */
	boolean depois(ServerPlayer quem, ServerLevel mundo) {
		return false;
	}

	/** Quantas bicadas leva este lugar. */
	int bicadas(ServerLevel mundo, BlockPos p, double ritmo) {
		return 1;
	}

	/** Quanto menor, antes ele vai: por padrão, o mais perto de onde ele está. */
	double nota(ServerLevel mundo, BlockPos p, Vec3 daqui) {
		return Vec3.atBottomCenterOf(p).distanceToSqr(daqui);
	}

	final void mais(Collection<BlockPos> lugares) {
		falta.addAll(lugares);
	}

	final void olhar(Vec3 onde) {
		foco = onde;
	}

	/** Já tentou este, e o corpo dele não chega? */
	final boolean fora(BlockPos p) {
		return foraDeAlcance.contains(p);
	}

	final boolean inalcancaveis() {
		return !foraDeAlcance.isEmpty();
	}

	@Override
	public boolean andar(ServerPlayer quem, double ritmo, boolean chegou) {
		final ServerLevel mundo = quem.level();
		final GaloEntity c = Companheiro.corpo(quem);
		if (agora != null && !serve(quem, mundo, agora))
			tirar(mundo, c);
		if (agora == null) {
			falta.removeIf(p -> !serve(quem, mundo, p));
			agora = proximo(mundo, c == null ? quem.position() : c.position());
			if (agora == null && abrirCaminho(quem, mundo))
				return true;
			if (agora == null)
				return depois(quem, mundo);
			foco = Vec3.atCenterOf(agora);
			return true;
		}
		if (!chegou || c == null || !bicada.bicar(mundo, c, agora, bicadas(mundo, agora, ritmo), gesto))
			return true;
		final BlockPos p = agora;
		if (fazer(quem, mundo, p)) {
			feitos++;
			foraDeAlcance.removeIf(q -> q.closerThan(p, 4));
		}
		tirar(mundo, c);
		return true;
	}

	/** Um bloco que está na frente deste, que ninguém alcança, e que se pode tirar para chegar nele (null = nenhum). */
	@Nullable BlockPos naFrente(ServerPlayer quem, ServerLevel mundo, BlockPos p) {
		return null;
	}

	/** O que sobrou está todo tapado: tira mais um bloco da frente de um deles, como quem abre passagem. */
	private boolean abrirCaminho(ServerPlayer quem, ServerLevel mundo) {
		for (BlockPos p : List.copyOf(foraDeAlcance)) {
			final BlockPos q = abertos.merge(p, 1, Integer::sum) <= ABRE ? naFrente(quem, mundo, p) : null;
			if (q != null) { // o de trás continua fora de alcance até este sair
				falta.add(q);
				return true;
			}
		}
		return false;
	}

	private void tirar(ServerLevel mundo, @Nullable GaloEntity c) {
		bicada.parar(mundo, c);
		falta.remove(agora);
		foraDeAlcance.remove(agora);
		agora = null;
	}

	private @Nullable BlockPos proximo(ServerLevel mundo, Vec3 daqui) {
		BlockPos melhor = null;
		double menor = Double.MAX_VALUE;
		for (BlockPos p : falta) {
			if (foraDeAlcance.contains(p))
				continue;
			final double n = nota(mundo, p, daqui) + (exposto(mundo, p) ? 0 : TAPADO);
			if (n < menor) {
				menor = n;
				melhor = p;
			}
		}
		return melhor;
	}

	/** Dá para encostar nele por algum lado? */
	static boolean exposto(ServerLevel mundo, BlockPos p) {
		for (Direction d : Direction.values())
			if (!mundo.getBlockState(p.relative(d)).isCollisionShapeFullBlock(mundo, p.relative(d)))
				return true;
		return false;
	}

	@Override
	public boolean semLugar() {
		if (agora != null)
			foraDeAlcance.add(agora);
		agora = null;
		return true;
	}

	@Override
	public void encerrar(ServerPlayer quem) {
		bicada.parar(quem.level(), Companheiro.corpo(quem));
		if (feitos == 0 && !foraDeAlcance.isEmpty())
			Companheiro.avisar(quem, "companheiro.nao_alcanco");
	}

	@Override
	public Vec3 foco() {
		return foco;
	}

	@Override
	public BlockPos onde() {
		return agora != null ? agora : Tarefa.super.onde();
	}

	@Override
	public boolean bica() {
		return true;
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public int total() {
		return feitos + falta.size();
	}

	@Override
	public DeNovo deNovo(BlockPos alvo) {
		return falta.contains(alvo) ? DeNovo.MESMO : DeNovo.OUTRO;
	}
}
