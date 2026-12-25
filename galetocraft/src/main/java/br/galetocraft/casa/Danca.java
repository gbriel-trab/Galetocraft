package br.galetocraft.casa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * O arrasta-pé: com um disco tocando numa jukebox perto do poleiro, quem está à toa forma par (tamanhos parecidos juntos), vai para
 * perto da caixa, fica frente a frente e dança. Sobrou um, dança sozinho; chegou outro, faz par com ele na próxima volta. Todos
 * começam na virada do compasso, que sai do relógio do mundo: quem entra depois já entra no passo dos outros. Acabou o disco (ou
 * tiraram, ou quebraram a caixa), cada um se sacode e volta a ciscar.
 */
final class Danca implements Folia {
	/** Até onde a música chama, em blocos a partir do poleiro. */
	static final int OUVEM = 10;
	/** Quanto tempo ele tem para chegar ao lugar, quanto se sacode no fim e quanto espera para tentar de novo quem não achou lugar. */
	private static final int CAMINHO = 260, SACODE = 26, DE_NOVO = 200;
	/** A folga entre os dois corpos, além do que cada um alcança dançando. */
	private static final double FOLGA = 0.15;

	private enum Passo { INDO, PRONTO, DANCANDO, SACUDINDO }

	private static final class Dancarino {
		final GaloEntity corpo;
		/** O par faz o espelho de quem abre. */
		final boolean par;
		Vec3 lugar;
		float giro;
		Passo passo = Passo.INDO;
		long desde;

		Dancarino(GaloEntity corpo, boolean par, Vec3 lugar, float giro, long agora) {
			this.corpo = corpo;
			this.par = par;
			this.lugar = lugar;
			this.giro = giro;
			this.desde = agora;
		}
	}

	/** Dois que dançam juntos, ou um que sobrou. */
	private static final class Par {
		final List<Dancarino> dois = new ArrayList<>(2);
	}

	private final PoleiroMemoria casa;
	private final List<Par> pares = new ArrayList<>();
	/** Quem não achou lugar ou caminho, e quando pode tentar de novo. */
	private final Map<GaloEntity, Long> semLugar = new HashMap<>();
	private @Nullable BlockPos caixa;
	/** Quem dança agora nos terreiros vizinhos, em volta da mesma caixa. */
	private List<Par> vizinhos = List.of();

	Danca(PoleiroMemoria casa) {
		this.casa = casa;
	}

	// ---------------------------------------------------------------- quem com quem

	/**
	 * Forma os pares pelos tamanhos: vizinhos na fila do menor para o maior. Se sobra um, fica de fora aquele que deixa os outros
	 * pares mais parecidos. Devolve as posições na lista, dois a dois; o que sobrou vem sozinho no fim.
	 */
	static List<int[]> formar(List<Double> tamanhos) {
		final List<Integer> fila = new ArrayList<>();
		for (int i = 0; i < tamanhos.size(); i++)
			fila.add(i);
		fila.sort(Comparator.comparingDouble(tamanhos::get));
		int fora = -1;
		if (fila.size() % 2 == 1) {
			double melhor = Double.MAX_VALUE;
			for (int f = 0; f < fila.size(); f += 2) { // tirando um do meio de um par os outros ficariam trocados: só os ímpares servem
				double soma = 0;
				for (int i = 0; i + 1 < fila.size(); i += 2) {
					final int a = i < f ? i : i + 1;
					soma += tamanhos.get(fila.get(a + 1)) - tamanhos.get(fila.get(a));
				}
				if (soma < melhor - 1e-9) {
					melhor = soma;
					fora = f;
				}
			}
		}
		final List<int[]> pares = new ArrayList<>();
		final int sozinho = fora < 0 ? -1 : fila.remove(fora);
		for (int i = 0; i + 1 < fila.size(); i += 2)
			pares.add(new int[] { fila.get(i), fila.get(i + 1) });
		if (sozinho >= 0)
			pares.add(new int[] { sozinho });
		return pares;
	}

	/** A distância entre os dois, de meio a meio: a cauda de quem roda não pega o par, que nessa hora está de frente batendo asa. */
	static double distancia(Animacoes.Danca a, Animacoes.Danca b) {
		return FOLGA + Math.max(a.frente() + b.frente(), Math.max(a.roda() + b.frente(), a.frente() + b.roda()));
	}

	private static double tamanho(GaloEntity g) {
		return g.getBbHeight() + g.getBbWidth();
	}

	// ---------------------------------------------------------------- a cada tick

	@Override
	public void tick(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		final boolean daAVez = terreiro.saudade().espera();
		if (agora % 5 == 0 && this.caixa != null && (daAVez || !tocando(mundo, this.caixa)))
			this.caixa = null;
		if ((agora + this.casa.getBlockPos().hashCode()) % 20 == 0) {
			if (this.caixa == null && !daAVez && (!this.pares.isEmpty() || terreiro.ouve()))
				this.caixa = procurar(mundo, this.casa.getBlockPos());
			if (this.caixa != null)
				convidar(mundo, terreiro, agora);
		}
		for (Par p : this.pares) {
			p.dois.removeIf(d -> !terreiro.emprestado(d.corpo));
			p.dois.removeIf(d -> acabou(mundo, terreiro, d, agora));
			final boolean prontos = p.dois.stream().allMatch(d -> d.passo == Passo.PRONTO || d.passo == Passo.DANCANDO);
			for (Dancarino d : p.dois)
				dirigir(d, prontos, agora);
		}
		this.pares.removeIf(p -> p.dois.isEmpty());
		if (this.caixa == null && this.pares.isEmpty()) {
			this.semLugar.clear();
			this.vizinhos = List.of();
		}
	}

	/** Há música tocando por perto? */
	boolean toca() {
		return this.caixa != null;
	}

	@Override
	public void interromper() {
		for (Par p : this.pares)
			p.dois.forEach(d -> d.corpo.dancar(GaloEntity.SEM_DANCA));
		this.pares.clear();
		this.semLugar.clear();
		this.caixa = null;
	}

	/** Este já não dança mais? Sem música ele acaba a voltinha, se sacode e volta para o poleiro. */
	private boolean acabou(ServerLevel mundo, PoleiroVida terreiro, Dancarino d, long agora) {
		final boolean perdido = d.passo == Passo.INDO && agora - d.desde > CAMINHO;
		if (d.passo == Passo.SACUDINDO ? agora - d.desde >= SACODE : perdido || this.caixa == null && d.passo != Passo.DANCANDO) {
			if (perdido)
				this.semLugar.put(d.corpo, agora + DE_NOVO);
			terreiro.devolver(d.corpo);
			return true;
		}
		if (this.caixa == null && d.passo == Passo.DANCANDO && !GaloEntity.naVoltinha(agora, d.par)) {
			d.corpo.dancar(GaloEntity.SEM_DANCA);
			d.corpo.tocar("sacudir");
			PoleiroVida.penas(mundo, d.corpo, 3);
			d.passo = Passo.SACUDINDO;
			d.desde = agora;
		}
		return false;
	}

	private static void dirigir(Dancarino d, boolean prontos, long agora) {
		final GaloEntity c = d.corpo;
		final double falta = d.lugar.subtract(c.position()).horizontalDistance();
		switch (d.passo) {
			case INDO -> {
				final long t = agora - d.desde;
				if (falta < 0.2) {
					c.getNavigation().stop();
					d.passo = Passo.PRONTO;
				} else if (falta < 1.6 && c.getNavigation().isDone()) { // só o finzinho vai em linha reta: antes disso a caixa pode estar no meio
					c.getMoveControl().setWantedPosition(d.lugar.x, d.lugar.y, d.lugar.z, c.modPasseio());
				} else if (c.getNavigation().isDone() && t % 10 == 0)
					// a música chamou: vai correndo (no passeio, os mais lentos levariam meia música), e só o fim é andando
					c.getNavigation().moveTo(d.lugar.x, d.lugar.y, d.lugar.z, GaloEntity.MOD_PERSEGUIR);
			}
			case PRONTO -> {
				PoleiroVida.virar(c, d.giro);
				c.getLookControl().setLookAt(c.getX() - Mth.sin(d.giro * Mth.DEG_TO_RAD) * 4, c.getEyeY(), c.getZ() + Mth.cos(d.giro * Mth.DEG_TO_RAD) * 4);
				// os dois juntos, na virada do compasso
				if (prontos && GaloEntity.viradaDoCompasso(agora) && Mth.degreesDifferenceAbs(c.getYRot(), d.giro) < 5) {
					c.dancar(d.par ? GaloEntity.DANCA_PAR : GaloEntity.DANCA_ABRE);
					d.passo = Passo.DANCANDO;
				}
				if (falta > 0.6)
					voltar(d, agora);
			}
			case DANCANDO -> {
				PoleiroVida.virar(c, d.giro);
				c.setYHeadRot(c.getYRot());
				c.setXRot(0);
				if (falta > 0.6) // água, pistão, vara de pescar: ele volta para o lugar e entra de novo
					voltar(d, agora);
			}
			case SACUDINDO -> {}
		}
	}

	private static void voltar(Dancarino d, long agora) {
		d.corpo.dancar(GaloEntity.SEM_DANCA);
		d.passo = Passo.INDO;
		d.desde = agora;
	}

	// ---------------------------------------------------------------- a caixa

	private static boolean tocando(ServerLevel mundo, BlockPos onde) {
		return mundo.isLoaded(onde) && mundo.getBlockEntity(onde) instanceof JukeboxBlockEntity j && j.getSongPlayer().isPlaying();
	}

	/** A jukebox tocando mais perto daqui: olha só os blocos com memória dos pedaços de mundo que já estão carregados. */
	static @Nullable BlockPos procurar(ServerLevel mundo, BlockPos meio) {
		BlockPos perto = null;
		for (int cx = SectionPos.blockToSectionCoord(meio.getX() - OUVEM); cx <= SectionPos.blockToSectionCoord(meio.getX() + OUVEM); cx++)
			for (int cz = SectionPos.blockToSectionCoord(meio.getZ() - OUVEM); cz <= SectionPos.blockToSectionCoord(meio.getZ() + OUVEM); cz++) {
				final var pedaco = mundo.getChunkSource().getChunkNow(cx, cz);
				if (pedaco == null)
					continue;
				for (var b : pedaco.getBlockEntities().values())
					if (b instanceof JukeboxBlockEntity j && j.getSongPlayer().isPlaying() && b.getBlockPos().closerThan(meio, OUVEM + 0.5)
							&& (perto == null || b.getBlockPos().distSqr(meio) < perto.distSqr(meio)))
						perto = b.getBlockPos();
			}
		return perto;
	}

	// ---------------------------------------------------------------- os lugares

	/** Chama quem está à toa: primeiro para fazer par com quem dança sozinho, depois os outros entre si. */
	private void convidar(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		this.vizinhos = terreiro.vizinhos(mundo).stream().filter(v -> v != terreiro).flatMap(v -> v.danca().pares.stream()).toList();
		final List<GaloEntity> livres = new ArrayList<>(terreiro.aToa());
		livres.removeIf(g -> this.semLugar.getOrDefault(g, 0L) > agora || !g.onGround() || g.isPassenger());
		final List<Par> sozinhos = new ArrayList<>(this.pares.stream().filter(p -> p.dois.size() == 1 && p.dois.getFirst().passo != Passo.SACUDINDO).toList());
		// dois sozinhos (os pares deles foram embora): um vai até o outro
		while (livres.isEmpty() && sozinhos.size() > 1) {
			final Dancarino vai = sozinhos.removeLast().dois.getFirst(), fica = sozinhos.removeLast().dois.getFirst();
			if (this.semLugar.getOrDefault(vai.corpo, 0L) > agora)
				continue;
			final Dancarino novo = aFrenteDe(mundo, fica, vai.corpo, agora);
			if (novo == null) {
				this.semLugar.put(vai.corpo, agora + DE_NOVO);
				continue;
			}
			vai.corpo.dancar(GaloEntity.SEM_DANCA);
			parDe(vai).dois.clear();
			parDe(fica).dois.add(novo);
		}
		for (Par p : sozinhos) {
			final Dancarino fica = p.dois.getFirst();
			livres.stream().min(Comparator.comparingDouble(g -> Math.abs(tamanho(g) - tamanho(fica.corpo)))).ifPresent(g -> {
				final Dancarino novo = aFrenteDe(mundo, fica, g, agora);
				if (novo != null && terreiro.emprestar(g)) {
					p.dois.add(novo);
					livres.remove(g);
				}
			});
		}
		for (int[] quem : formar(livres.stream().map(Danca::tamanho).toList())) {
			final GaloEntity a = livres.get(quem[0]), b = quem.length > 1 ? livres.get(quem[1]) : null;
			if (!juntar(mundo, terreiro, a, b, agora) && b != null) { // não cabem os dois de frente: cada um onde couber
				juntar(mundo, terreiro, a, null, agora);
				juntar(mundo, terreiro, b, null, agora);
			}
		}
	}

	private Par parDe(Dancarino d) {
		return this.pares.stream().filter(p -> p.dois.contains(d)).findFirst().orElseThrow();
	}

	/** O lugar de um par para quem já está dançando sozinho: bem na frente dele, se couber. */
	private @Nullable Dancarino aFrenteDe(ServerLevel mundo, Dancarino fica, GaloEntity g, long agora) {
		final double longe = distancia(fica.corpo.clipes().danca(), g.clipes().danca()), rad = Math.toRadians(fica.giro);
		final Vec3 p = lugar(mundo, fica.lugar.add(-Math.sin(rad) * longe, 0, Math.cos(rad) * longe), g, fica, 0.7);
		return p == null || !alcanca(g, p) ? null : new Dancarino(g, !fica.par, p, fica.giro + 180, agora);
	}

	/** Acha lugar para estes dois (ou para um só) e manda os dois para lá. */
	private boolean juntar(ServerLevel mundo, PoleiroVida terreiro, GaloEntity a, @Nullable GaloEntity b, long agora) {
		final Vec3 poleiro = terreiro.centro(), musica = Vec3.atBottomCenterOf(this.caixa);
		final double longe = b == null ? 0 : distancia(a.clipes().danca(), b.clipes().danca());
		final int raio = Math.min(PoleiroRegras.N.raio(), OUVEM);
		final List<Vec3> meios = new ArrayList<>();
		for (int x = -raio; x <= raio; x++)
			for (int z = -raio; z <= raio; z++)
				meios.add(musica.add(x, 0, z));
		meios.removeIf(m -> m.subtract(poleiro).horizontalDistance() > raio);
		// perto da caixa, puxando para o lado do poleiro
		meios.sort(Comparator.comparingDouble(m -> m.distanceTo(musica) + m.subtract(poleiro).horizontalDistance() * 0.4));
		int semCaminho = 0;
		for (double aperto : new double[] { 1, 0.75, 0.5 })
			for (Vec3 meio : meios)
				for (int g = 0; g < 180; g += 45) {
					final double rad = Math.toRadians(g);
					final Vec3 rumo = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
					final Vec3 pa = lugar(mundo, meio.add(rumo.scale(-longe / 2)), a, null, aperto);
					if (pa == null)
						continue;
					final Vec3 pb = b == null ? null : lugar(mundo, new Vec3(meio.x, pa.y, meio.z).add(rumo.scale(longe / 2)), b, null, aperto);
					if (b != null && (pb == null || Math.abs(pa.y - pb.y) > 0.6))
						continue;
					// quem dança sozinho guarda a frente livre, para o caso de chegar um par
					final boolean cabePar = b != null || lugar(mundo, pa.add(rumo.scale(distancia(a.clipes().danca(), a.clipes().danca()))), a, null, aperto) != null;
					if (!cabePar && aperto > 0.5)
						continue;
					// a caixa está atrás de uma parede: dança-se do lado do poleiro
					if (semCaminho >= 3 && !terreiro.aVista(mundo, pa))
						continue;
					if (!alcanca(a, pa) || b != null && !alcanca(b, pb)) {
						if (++semCaminho >= 8) { // do outro lado de uma cerca: não adianta procurar mais
							recusar(a, b, agora);
							return false;
						}
						continue;
					}
					final float giro = cabePar ? g : PoleiroVida.giroPara(pa, musica);
					final Par p = new Par();
					if (terreiro.emprestar(a))
						p.dois.add(new Dancarino(a, false, pa, giro, agora));
					if (b != null && terreiro.emprestar(b))
						p.dois.add(new Dancarino(b, true, pb, giro + 180, agora));
					if (!p.dois.isEmpty())
						this.pares.add(p);
					return true;
				}
		recusar(a, b, agora);
		return false;
	}

	/** De novo só daqui a um tempo. Com dois, ainda vão tentar um a um. */
	private void recusar(GaloEntity a, @Nullable GaloEntity b, long agora) {
		if (b == null)
			this.semLugar.put(a, agora + DE_NOVO);
	}

	private static boolean alcanca(GaloEntity g, Vec3 p) {
		if (g.position().distanceTo(p) < 1.6)
			return true;
		final var caminho = g.getNavigation().createPath(BlockPos.containing(p.x, p.y + 0.1, p.z), 0);
		return caminho != null && caminho.canReach();
	}

	/**
	 * O chão deste ponto serve para ele dançar? Cabe o passo de lado, e está longe do poleiro, da caixa e dos outros que dançam.
	 *
	 * @param comigo  o par dele, que já tem a distância certa
	 * @param aperto quanto do alcance de cada um conta (1 = nem a ponta da asa de um encosta na do outro)
	 */
	private @Nullable Vec3 lugar(ServerLevel mundo, Vec3 p, GaloEntity g, @Nullable Dancarino comigo, double aperto) {
		final Animacoes.Danca d = g.clipes().danca();
		final double alcance = Math.max(d.roda(), d.lado() * 0.8);
		if (p.subtract(Vec3.atBottomCenterOf(this.casa.getBlockPos())).horizontalDistance() < 1 + alcance * aperto
				|| this.caixa != null && p.subtract(Vec3.atBottomCenterOf(this.caixa)).horizontalDistance() < 0.6 + alcance * aperto)
			return null;
		for (List<Par> roda : List.of(this.pares, this.vizinhos))
			for (Par par : roda)
				for (Dancarino o : par.dois) {
					final Animacoes.Danca dele = o.corpo.clipes().danca();
					if (o != comigo && o.lugar.subtract(p).horizontalDistance() < (alcance + Math.max(dele.roda(), dele.lado() * 0.8)) * aperto)
						return null;
				}
		return PoleiroVida.chao(mundo, p, g.getBbWidth() + 0.5, g.getBbHeight());
	}
}
