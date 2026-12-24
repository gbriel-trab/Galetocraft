package br.galetocraft.vila.passagem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.jogador.Recados;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Oficio;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A feira de um sino num dia: quem vem, em que canto arma e o aviso. Tudo sai do lugar do sino e do dia, então quem sai e volta
 * encontra a mesma feira. Ela não mexe em bloco nenhum e não é salva.
 */
final class Feira {
	/** Quem pode vir vender: todos os ofícios com banca, menos os dois que têm a viagem deles. */
	static final List<Oficio> OFICIOS = java.util.Arrays.stream(Oficio.values()).filter(o -> o != Oficio.MORADOR && o != Oficio.MASCATE && o != Oficio.REGATAO).toList();
	/** Com menos que isto não há feira. */
	private static final int MINIMO = 2;
	/** De onde se ouve o sino e se vê a feira. */
	private static final double OUVE = 36;
	/** Sem ninguém a esta distância e sem ninguém vendo, a feira já aparece armada. */
	private static final double LONGE = 26;
	/** Um sino no alto de uma torre ainda chama a feira para o pé dela, até esta altura. */
	private static final int TORRE = 20;
	/** Sem lugar para as barracas, ela olha o terreiro outra vez dali a tantos ticks: podem ter aberto espaço. */
	private static final int OLHA_DE_NOVO = 1200;
	/** Depois de tantas tentativas sem caminho (um quintal murado, uma ilha), quem falta aparece quando ninguém está olhando. */
	private static final int SEM_CAMINHO = 14;

	final ServerLevel mundo;
	final BlockPos sino;
	final long dia;
	private final long nasceu;
	final List<Parada> paradas = new ArrayList<>();
	private final Set<UUID> avisados = new HashSet<>();
	/** Onde alguém fica de pé para tocar o sino, ou para puxar a corda dele, se ele está no alto. */
	private BlockPos junto;
	private boolean tocou, acabou;
	private int tentativas;

	private Feira(ServerLevel mundo, BlockPos sino, long dia) {
		this.mundo = mundo;
		this.sino = this.junto = sino.immutable();
		this.dia = dia;
		this.nasceu = mundo.getGameTime();
	}

	/** Sorteia quem vem e escolhe os cantos planos em volta do sino. Sem lugar para dois, hoje ela não acontece: fica vazia. */
	static Feira montar(ServerLevel mundo, BlockPos sino, long dia) {
		final Feira f = new Feira(mundo, sino, dia);
		final DadosDaPassagem.Feira d = DadosDaPassagem.get().feira();
		final long semente = Passagem.mistura(mundo.getSeed() ^ sino.asLong(), dia);
		final List<Oficio> vem = quemVem(semente, d.feirantes());
		for (BlockPos base : bases(mundo, sino)) {
			final Canto.Redondeza volta = new Canto.Redondeza(mundo, base, d.doSino().ate() + 1);
			final List<Canto> cantos = cantos(mundo, new Vec3(sino.getX() + 0.5, base.getY(), sino.getZ() + 0.5), volta, vem.size(), semente);
			if (cantos.size() < MINIMO)
				continue;
			f.junto = volta.juntoDe(sino);
			final RandomSource sorte = RandomSource.create(semente);
			final Set<String> nomes = new HashSet<>();
			for (int i = 0; i < cantos.size(); i++) {
				final Oficio o = vem.get(i);
				final int corpo = sorte.nextInt(o.corpos);
				final Parada p = new Parada(mundo, dia, o, corpo, nome(o, corpo, semente + i, nomes), f);
				p.canto = cantos.get(i);
				p.lugar = p.canto.chao(mundo);
				p.giro = p.canto.frente().toYRot();
				f.paradas.add(p);
			}
			break;
		}
		return f;
	}

	/** Como esta pessoa se chama, sem repetir o nome de quem já está na feira. */
	static Component nome(Oficio oficio, int corpo, long semente, Set<String> usados) {
		Component nome;
		int volta = 0;
		do
			nome = NomesDeGente.de(oficio, corpo, semente + 1009L * volta);
		while (!usados.add(nome.getString().replaceFirst("^(Seu|Dona) ", "")) && volta++ < 20);
		return nome;
	}

	/** Um canto plano para cada um, cada qual puxando para um lado do sino, sem amontoar nem barrar porta. */
	private static List<Canto> cantos(ServerLevel mundo, Vec3 meio, Canto.Redondeza volta, int quantos, long semente) {
		final DadosDaPassagem.Feira d = DadosDaPassagem.get().feira();
		final RandomSource sorte = RandomSource.create(semente);
		final List<Canto> cantos = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			final double lado = Math.PI * 2 * (i + sorte.nextDouble() * 0.5) / quantos + (semente & 7);
			final Vec3 puxa = meio.add(new Vec3(Math.cos(lado), 0, Math.sin(lado)).scale((d.doSino().de() + d.doSino().ate()) / 2.0));
			final Canto c = volta.achar(meio, x -> {
				final Vec3 aqui = Vec3.atBottomCenterOf(x.balcao());
				final double doSino = aqui.subtract(meio).horizontalDistance();
				return doSino < d.doSino().de() || doSino > d.doSino().ate() || cantos.stream().anyMatch(o -> Vec3.atBottomCenterOf(o.balcao()).distanceTo(aqui) < d.entre())
						? Double.POSITIVE_INFINITY : aqui.distanceTo(puxa) * 0.6;
			}, x -> Passagem.livre(mundo, x) && !Estrada.pertoDePorta(mundo, x.posto()));
			if (c != null)
				cantos.add(c);
		}
		return cantos;
	}

	/** Os ofícios desta feira, sem repetir. */
	static List<Oficio> quemVem(long semente, DadosDaPassagem.Faixa quantos) {
		final RandomSource sorte = RandomSource.create(semente * 31 + 7);
		final List<Oficio> resto = new ArrayList<>(OFICIOS), vem = new ArrayList<>();
		final int n = quantos.de() + sorte.nextInt(quantos.ate() - quantos.de() + 1);
		while (vem.size() < n && !resto.isEmpty())
			vem.add(resto.remove(sorte.nextInt(resto.size())));
		return vem;
	}

	/** De que chão a feira pode se espalhar: o do sino; se ele está pendurado, o que está embaixo; e, se está numa torre, o do pé dela. */
	private static List<BlockPos> bases(ServerLevel mundo, BlockPos sino) {
		final List<BlockPos> l = new ArrayList<>();
		if (Direction.Plane.HORIZONTAL.stream().anyMatch(d -> Canto.piso(mundo, sino.relative(d))))
			l.add(sino);
		BlockPos chao = sino;
		while (chao.getY() > sino.getY() - TORRE && Canto.vao(mundo, chao.below()))
			chao = chao.below();
		if (chao != sino && Canto.piso(mundo, chao))
			l.add(chao);
		for (int longe = 1; longe <= 4; longe++)
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockPos p = Estrada.chao(mundo, sino.getX() + d.getStepX() * longe, sino.getZ() + d.getStepZ() * longe);
				if (p.getY() < sino.getY() && p.getY() > sino.getY() - TORRE && Canto.piso(mundo, p)) {
					l.add(p);
					return l;
				}
			}
		return l;
	}

	// ---------------------------------------------------------------- o sino

	/** Ele ainda está lá? Longe demais para ver, conta que sim. */
	boolean temSino() {
		return !mundo.isLoaded(sino) || mundo.getBlockState(sino).getBlock() instanceof BellBlock;
	}

	boolean tocou() {
		return tocou;
	}

	/** Há alguém perto o bastante para ouvir? */
	boolean ouvida() {
		return !ninguem(OUVE);
	}

	BlockPos junto() {
		return junto;
	}

	/** Toca o sino e avisa quem ouviu, uma vez por feira. */
	void tocar() {
		if (tocou)
			return;
		tocou = true;
		if (mundo.getBlockState(sino).getBlock() instanceof BellBlock b)
			b.attemptToRing(mundo, sino, null);
		avisar();
	}

	// ---------------------------------------------------------------- a cada segundo

	boolean vazia() {
		return paradas.isEmpty();
	}

	/** Não coube ninguém, e já faz tempo que ela olhou. */
	boolean olharDeNovo() {
		return vazia() && mundo.getGameTime() - nasceu > OLHA_DE_NOVO;
	}

	/** Acabou de vez: todos foram embora. */
	boolean acabou() {
		return acabou || !paradas.isEmpty() && paradas.stream().allMatch(Parada::acabou);
	}

	void tick() {
		if (vazia() || acabou())
			return;
		if (!temSino() && paradas.stream().noneMatch(Parada::noMundo)) {
			acabou = true;
			return;
		}
		if (Viagem.hora(mundo) < DadosDaPassagem.get().horaDeIr() && temSino())
			chamar();
		if (!tocou && ouvida() && semSineiro())
			tocar();
		avisar();
	}

	/** Traz quem falta: a pé se alguém pode ver, já com a barraca armada se não há ninguém. */
	private void chamar() {
		if (ninguem(Passagem.VISTA))
			return;
		final boolean longe = ninguem(LONGE);
		boolean sineiro = !tocou && paradas.stream().noneMatch(Parada::noMundo);
		for (Parada p : paradas) {
			if (p.foi || p.noMundo() || !mundo.isPositionEntityTicking(p.canto.balcao()))
				continue;
			final boolean vista = avista(p.lugar) || avista(Vec3.atBottomCenterOf(p.canto.posto())) || sineiro && avista(Vec3.atBottomCenterOf(junto));
			if (!vista && (longe || tentativas > SEM_CAMINHO)) {
				if (p.canto.mato(mundo) < 0) // construíram ali
					p.foi = true;
				else
					Feirante.devolver(p, sineiro);
				sineiro = false;
			} else {
				if (Viagem.hora(mundo) < DadosDaPassagem.get().horaMax() + 500 && (++tentativas <= SEM_CAMINHO || tentativas % 5 == 0))
					Feirante.chamar(p, sineiro);
				return; // um de cada vez: chegam em fila, não em bando
			}
		}
	}

	/** Alguém veria uma pessoa surgir aqui? */
	private boolean avista(Vec3 pe) {
		return Estrada.avistado(mundo, pe.add(0, 1.4, 0), Passagem.VISTA);
	}

	private boolean ninguem(double raio) {
		return mundo.getNearestPlayer(sino.getX() + 0.5, sino.getY(), sino.getZ() + 0.5, raio, e -> !e.isSpectator()) == null;
	}

	/** Todos já estão nas barracas: quem ia tocar não conseguiu. */
	private boolean semSineiro() {
		return paradas.stream().noneMatch(p -> p.noMundo() && p.pessoa.viagem != null && p.pessoa.viagem.momento() == Viagem.Momento.CHEGANDO)
				&& paradas.stream().anyMatch(Parada::noMundo);
	}

	/** A linha de aviso, uma vez para cada jogador que chega perto com a feira de pé. */
	private void avisar() {
		if (!tocou)
			return;
		for (ServerPlayer p : mundo.players())
			if (!p.isSpectator() && p.blockPosition().closerThan(sino, OUVE + 12) && avisados.add(p.getUUID()))
				Recados.avisar(p, Recados.Assunto.VILA, Textos.t("passagem.feira.aviso"), ChatFormatting.GOLD, true, sino);
	}

	/** Este jogador sabe desta feira? */
	boolean avisou(ServerPlayer p) {
		return avisados.contains(p.getUUID());
	}
}
