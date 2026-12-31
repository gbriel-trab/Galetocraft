package br.galetocraft.evento;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.chefe.VooCurto;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.evento.Canto.Decisao;
import br.galetocraft.evento.Canto.Fase;
import br.galetocraft.evento.CantoRegras.Pedido;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.Premios;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.LugarMemoria;
import br.galetocraft.vila.Ouvintes;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Um concurso de canto acontecendo num largo: o caixote no meio, os quatro galetos em volta, os donos dos três da vila atrás deles, e quem se
 * inscreveu de frente, com a tela dizendo a hora de segurar e de parar. Cada um voa até o caixote na sua vez, canta e desce. Nada disto é
 * gravado nem põe bloco no mundo: acabou, some tudo e fica só o nome na tábua ({@link PalcoMemoria}).
 */
public final class Concurso {
	private static final CantoRegras N = CantoRegras.N;
	private static final CantoRegras.Tempos T = N.tempos();
	/** A quantos blocos do caixote fica quem julga, quanto olha para baixo (em graus) e até onde pode ser levado sem o concurso acabar. */
	private static final int LONGE = 5, SAIU = 12;
	private static final float OLHA = 9;
	/** Em volta do caixote: a quantos graus do lado de quem julga e a que distância cada galeto espera a vez, o de quem se inscreveu primeiro... */
	private static final double[][] ESPERAM = { { 88, 3.2 }, { -88, 3.2 }, { 138, 3 }, { -138, 3 } };
	/** ...e, na mesma ordem, os donos dos três da vila, cada um ao lado do seu, sem ninguém tapar ninguém de quem julga. */
	private static final double[][] DONOS = { {}, { -97, 4.6 }, { 128, 4.3 }, { -128, 4.3 } };
	/** Quem canta depois de quem: os da vila e, por último, quem se inscreveu, que assim sabe quanto precisa fazer. */
	private static final int QUEM_JULGA = 0;
	private static final int FALAS = 2, ACENAM = 44;

	private static final class Cantor {
		final String especie, galeto, dono;
		final Individuo individuo;
		/** O dono dele, se é da vila. */
		final @Nullable Pessoa pessoa;
		final List<Integer> pontos = new ArrayList<>();
		Vec3 lugar = Vec3.ZERO;
		@Nullable GaloEntity corpo;
		@Nullable PovoEntity ali;
		@Nullable VooCurto voo;
		/** Quantos fôlegos ele quer dar nesta rodada: os da vila decidem antes de cantar. */
		int quer;

		Cantor(String especie, String galeto, String dono, Individuo individuo, @Nullable Pessoa pessoa) {
			this.especie = especie;
			this.galeto = galeto;
			this.dono = dono;
			this.individuo = individuo;
			this.pessoa = pessoa;
		}

		Canto.Cantor vista() {
			return new Canto.Cantor(especie, galeto, dono, List.copyOf(pontos));
		}
	}

	private final ServerLevel mundo;
	private final ServerPlayer juiz;
	private final BlockPos praca, palco;
	private final Direction frente;
	/** O meio do largo, na altura em que se pisa, e em cima do caixote. */
	private final Vec3 meio, alto;
	private final Random sorte = new Random();
	private final List<Cantor> cantores = new ArrayList<>();
	private final Display.BlockDisplay caixote;
	private Fase fase = Fase.CHEGAM;
	/** Quando a fase começou, em ticks do mundo, e até quando os donos acenam. */
	private long desde, acenam;
	private int rodada, canta = -1, folegos;
	private Pedido pedido = Pedido.COMPRIDO;
	private @Nullable Decisao decisao;
	private List<Integer> venceram = List.of();
	private boolean cantou, fechado;

	Concurso(ServerPlayer juiz, BlockPos praca, BlockPos palco, String estilo, Guardado quem, List<Canto.Rival> rivais) {
		this.mundo = juiz.level();
		this.juiz = juiz;
		this.praca = praca;
		this.palco = palco;
		this.frente = lado(mundo, praca, palco);
		this.meio = Vec3.atBottomCenterOf(praca.above());
		this.alto = meio.add(0, PalcoBlock.ALTO, 0);
		ColoEMontaria.recolher(juiz);
		juiz.stopRiding();
		juiz.stopUsingItem();
		final Vec3 la = Vec3.atBottomCenterOf(deQuemJulga(praca, frente));
		juiz.connection.teleport(la.x, la.y, la.z, Estrada.giro(la, meio), OLHA);

		cantores.add(new Cantor(quem.especie(), Apelidos.nome(Textos.Lingua.de(juiz), quem), juiz.getName().getString(), quem.individuo(), null));
		for (Canto.Rival r : rivais) {
			final Canto.Cantor v = vista(r);
			cantores.add(new Cantor(v.especie(), v.galeto(), v.dono(), Individuo.novo(DadosGaletocraft.get().especie(v.especie()), mundo.getRandom(), 10), r.pessoa()));
		}
		caixote = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, mundo) {
			@Override
			public boolean shouldBeSaved() {
				return false;
			}
		};
		caixote.setBlockState(PalcoBlock.de(estilo, frente));
		caixote.snapTo(praca.getX(), praca.getY() + 1, praca.getZ(), 0, 0); // ele é desenhado a partir do canto do bloco
		mundo.addFreshEntity(caixote);
		mundo.sendParticles(Miudos.NUVEM, meio.x, meio.y + 0.3, meio.z, 10, 0.3, 0.2, 0.3, 0.02);
		mundo.playSound(null, praca.above(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 0.8f);
		for (int i = 0; i < cantores.size(); i++)
			por(cantores.get(i), i);
		passar(Fase.CHEGAM);
	}

	/** Como a tela mostra alguém que ainda não cantou. */
	static Canto.Cantor vista(Canto.Rival r) {
		return new Canto.Cantor(r.especie(), DadosGaletocraft.get().especie(r.especie()).nome(), r.pessoa().nome().getString(), List.of());
	}

	// ---------------------------------------------------------------- os lugares

	private static boolean vazio(ServerLevel mundo, BlockPos p) {
		final BlockState s = mundo.getBlockState(p);
		return s.getCollisionShape(mundo, p).isEmpty() && s.getFluidState().isEmpty();
	}

	private static boolean cabeAlguem(ServerLevel mundo, BlockPos pe) {
		return mundo.isLoaded(pe) && vazio(mundo, pe) && vazio(mundo, pe.above()) && mundo.getBlockState(pe.below()).isFaceSturdy(mundo, pe.below(), Direction.UP);
	}

	/** O bloco em que quem julga pisa, deste lado do caixote. */
	private static BlockPos deQuemJulga(BlockPos praca, Direction lado) {
		return praca.above().relative(lado, LONGE);
	}

	/** De que lado do meio do largo quem julga fica: o do caixote guardado, se há lugar. null = o meio, ou os quatro lados, estão tapados. */
	static @Nullable Direction lado(ServerLevel mundo, BlockPos praca, BlockPos palco) {
		if (!vazio(mundo, praca.above()) || !vazio(mundo, praca.above(2)) || !vazio(mundo, praca.above(3)))
			return null;
		final Direction d = Direction.getApproximateNearest(palco.getX() - praca.getX(), 0, palco.getZ() - praca.getZ());
		for (Direction x : new Direction[] { d, d.getClockWise(), d.getCounterClockWise(), d.getOpposite() })
			if (cabeAlguem(mundo, deQuemJulga(praca, x)))
				return x;
		return null;
	}

	/** O ângulo do lado de quem julga, visto do caixote, em radianos. */
	private double giro() {
		return Math.atan2(frente.getStepZ(), frente.getStepX());
	}

	/** Um lugar em volta do caixote; se construíram ali, um passo mais perto ou mais longe. */
	private Vec3 emVolta(double[] onde) {
		final double a = giro() + Math.toRadians(onde[0]);
		for (double d : new double[] { 0, 0.7, -0.6, 1.4 }) {
			final Vec3 p = meio.add(Math.cos(a) * (onde[1] + d), 0, Math.sin(a) * (onde[1] + d));
			if (cabeAlguem(mundo, BlockPos.containing(p)))
				return p;
		}
		return meio.add(Math.cos(a) * onde[1], 0, Math.sin(a) * onde[1]);
	}

	/** Põe no largo o galeto e, se é da vila, o dono dele. */
	private void por(Cantor c, int qual) {
		c.lugar = emVolta(ESPERAM[qual]);
		c.corpo = GaloEntity.porCopia(mundo, c.especie, c.individuo, Papel.PLATEIA, c.lugar, Estrada.giro(c.lugar, meio));
		if (c.corpo != null) {
			c.corpo.setNoAi(true);
			c.corpo.setNoGravity(true); // em cima do caixote não há bloco que o segure
			c.corpo.setInvulnerable(true);
			PoleiroVida.sopro(mundo, c.corpo);
		}
		if (c.pessoa == null)
			return;
		final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.EVENT);
		p.definir(c.pessoa);
		final Vec3 onde = emVolta(DONOS[qual]);
		Estrada.pousar(p, onde, meio);
		mundo.addFreshEntity(p);
		mundo.sendParticles(Miudos.NUVEM, onde.x, onde.y + 0.9, onde.z, 10, 0.25, 0.5, 0.25, 0.02);
		c.ali = p;
	}

	// ---------------------------------------------------------------- o que acontece

	ServerPlayer juiz() {
		return juiz;
	}

	LugarMemoria.Show show() {
		return new LugarMemoria.Show(meio, Vec3.atBottomCenterOf(deQuemJulga(praca, frente)), canta < 0 ? null : cantores.get(canta).corpo);
	}

	private void passar(Fase nova) {
		fase = nova;
		desde = mundo.getGameTime();
		ServerPlayNetworking.send(juiz, new Canto.Estado(fase, rodada, pedido, canta, folegos, cantores.stream().map(Cantor::vista).toList(), venceram));
	}

	/** Um tick. Devolve false quando não há mais concurso. */
	boolean tick() {
		if (fechado)
			return false;
		if (juiz.isRemoved() || !juiz.isAlive() || juiz.level() != mundo || !juiz.position().closerThan(meio, SAIU)) {
			fechar(false);
			return false;
		}
		mexer();
		final long faz = mundo.getGameTime() - desde;
		switch (fase) {
			case CHEGAM -> {
				if (faz >= T.chegam())
					pedir();
			}
			case PEDIDO -> {
				if (faz >= T.pedido())
					chamar(1);
			}
			case SOBE -> {
				if (cantores.get(canta).voo == null && deFrente(cantores.get(canta)))
					darFolego();
			}
			case CANTA -> {
				if (faz >= T.folego())
					depoisDoFolego();
			}
			case ESPERA -> {
				if (decisao != null || faz >= T.desiste())
					resolver();
			}
			case DESAFINA -> {
				if (faz >= T.desafina())
					if (N.furado(pedido) > 0)
						palmas();
					else
						proximo();
			}
			case PALMAS -> {
				if (faz >= T.palmas())
					proximo();
			}
			case FIM -> {
				comemorar();
				if (faz >= T.fim())
					fechar(true);
			}
			default -> {}
		}
		return !fechado;
	}

	/** O que quem julga mandou pela tela. */
	void decidir(Decisao oque) {
		switch (oque) {
			case SEGURA, PARA -> {
				if (canta == QUEM_JULGA && (fase == Fase.CANTA || fase == Fase.ESPERA)) // decidiu antes de o fôlego acabar? Então não espera
					decisao = oque;
			}
			case ADIANTA -> adiantar();
			case SAI -> fechar(true);
		}
	}

	// ---- as rodadas

	/** Mais uma rodada: o caixote fica vazio e o povo diz o que quer ouvir. */
	private void pedir() {
		descer();
		canta = -1;
		folegos = 0;
		pedido = Canto.testePedido != null ? Canto.testePedido : Pedido.de(sorte.nextInt(Pedido.values().length));
		dizer("canto.pede." + pedido.id() + ".");
		passar(Fase.PEDIDO);
	}

	/** Alguém da roda diz isto, ou um dos donos, se a gente da vila ainda não chegou. */
	private void dizer(String frases) {
		final Component fala = Textos.t(frases + (1 + sorte.nextInt(FALAS)));
		if (Ouvintes.dizer(mundo, meio, juiz, fala))
			return;
		final PovoEntity um = cantores.get(1 + sorte.nextInt(Canto.RIVAIS)).ali;
		if (um != null)
			um.dizer(fala);
	}

	/** É a vez deste: ele voa para o caixote, e quem estava lá volta para o lugar. */
	private void chamar(int qual) {
		if (canta != qual)
			descer();
		canta = qual;
		folegos = 0;
		decisao = null;
		final Cantor c = cantores.get(qual);
		if (qual != QUEM_JULGA)
			c.quer = N.rival(pedido, qual - 1, sorte);
		voar(c, alto);
		passar(Fase.SOBE);
	}

	private void darFolego() {
		folegos++;
		final GaloEntity g = cantores.get(canta).corpo;
		if (g != null) {
			g.tocar(GaloEntity.NOTA);
			Vozes.nota(g, N.sobe(folegos));
			for (int i = 0; i < folegos; i++) // uma nota no ar para cada fôlego: quem está longe também conta
				mundo.sendParticles(Miudos.NOTA, g.getX() + (i - (folegos - 1) / 2.0) * 0.32, g.getY() + g.getBbHeight() + 0.25, g.getZ(), 0, (folegos * 4 + i) / 24.0, 0, 0, 1);
		}
		passar(Fase.CANTA);
	}

	/** O fôlego acabou: mais um, ou parar? */
	private void depoisDoFolego() {
		if (folegos >= N.folegos())
			parar();
		else if (canta == QUEM_JULGA) {
			if (decisao == null)
				passar(Fase.ESPERA);
			else
				resolver();
		} else if (folegos >= cantores.get(canta).quer)
			parar();
		else
			arriscar();
	}

	/** Quem julga já respondeu, ou demorou demais: então a nota acaba com o que tem. */
	private void resolver() {
		final boolean segura = decisao == Decisao.SEGURA;
		decisao = null;
		if (segura)
			arriscar();
		else
			parar();
	}

	/** Este fôlego racha a voz? */
	private boolean racha(int dados) {
		return Canto.testeDesafina != null ? Canto.testeDesafina && N.chance(dados) > 0 : sorte.nextDouble() < N.chance(dados);
	}

	private void arriscar() {
		if (!racha(folegos)) {
			darFolego();
			return;
		}
		final Cantor c = cantores.get(canta);
		c.pontos.add(N.furado(pedido));
		if (c.corpo != null) {
			c.corpo.tocar(GaloEntity.DESAFINA);
			Vozes.desafinar(c.corpo);
			mundo.sendParticles(Miudos.FUMACA, c.corpo.getX(), c.corpo.getY() + c.corpo.getBbHeight(), c.corpo.getZ(), 6, 0.12, 0.1, 0.12, 0.01);
		}
		dizer(N.furado(pedido) > 0 ? "canto.riso." : "canto.ih.");
		passar(Fase.DESAFINA);
	}

	private void parar() {
		cantores.get(canta).pontos.add(N.valor(pedido, folegos));
		palmas();
	}

	private void palmas() {
		aplaudir();
		passar(Fase.PALMAS);
	}

	private void aplaudir() {
		acenam = mundo.getGameTime() + ACENAM;
		Ouvintes.aplaudir(mundo, meio, ACENAM);
		mundo.playSound(null, meio.x, meio.y + 1, meio.z, ModSons.PALMAS, SoundSource.NEUTRAL, 1, 0.95f + sorte.nextFloat() * 0.1f);
	}

	private void proximo() {
		if (canta != QUEM_JULGA)
			chamar(canta == Canto.RIVAIS ? QUEM_JULGA : canta + 1);
		else if (rodada + 1 < N.rodadas()) {
			rodada++;
			pedir();
		} else
			acabar();
	}

	/** Quem julga não quer ver os outros cantarem: o que falta deles nesta rodada se resolve agora, com a mesma sorte. */
	private void adiantar() {
		if (canta == QUEM_JULGA || fase == Fase.CHEGAM || fase == Fase.FIM)
			return;
		for (int i = 1; i <= Canto.RIVAIS; i++) {
			final Cantor c = cantores.get(i);
			if (c.pontos.size() > rodada)
				continue;
			int n = 0;
			if (i == canta)
				n = folegos;
			else
				c.quer = N.rival(pedido, i - 1, sorte);
			boolean furou = false;
			while (n < c.quer && !furou)
				if (racha(n))
					furou = true;
				else
					n++;
			c.pontos.add(furou ? N.furado(pedido) : N.valor(pedido, n));
		}
		chamar(QUEM_JULGA);
	}

	// ---- o fim

	private void acabar() {
		final int maior = cantores.stream().mapToInt(c -> c.vista().total()).max().orElse(0);
		venceram = IntStream.range(0, cantores.size()).filter(i -> cantores.get(i).vista().total() == maior).boxed().toList();
		final int qual = venceram.getFirst(); // quem se inscreveu é o primeiro da lista: no empate, é o nome do galeto dele que fica
		if (canta != qual) {
			descer();
			voar(cantores.get(qual), alto);
		}
		canta = qual;
		final Cantor c = cantores.get(qual);
		if (mundo.getBlockEntity(palco) instanceof PalcoMemoria m)
			m.campeao(new PalcoMemoria.Campeao(c.especie, c.galeto, c.dono, Dia.hoje(mundo), maior));
		aplaudir();
		passar(Fase.FIM);
	}

	/** Quem ganhou canta do alto do caixote, e a vila inteira responde. */
	private void comemorar() {
		final Cantor c = cantores.get(canta);
		if (cantou || c.voo != null || c.corpo == null || !deFrente(c))
			return;
		cantou = true;
		c.corpo.cantar();
		mundo.sendParticles(Miudos.BRILHO, c.corpo.getX(), c.corpo.getY(0.6), c.corpo.getZ(), 14, 0.5, 0.4, 0.5, 0);
		Ouvintes.festejar(mundo, meio);
	}

	/**
	 * Some tudo do largo. Se o concurso já tinha acabado, quem ganhou recebe a fita, aconteça o que acontecer.
	 *
	 * @param valeu a vez desta pessoa nesta vila foi gasta, mesmo saindo no meio; false = o mundo é que atrapalhou
	 */
	void fechar(boolean valeu) {
		if (fechado)
			return;
		fechado = true;
		final boolean acabou = fase == Fase.FIM;
		if (valeu || acabou)
			Canto.cantou(juiz, praca);
		if (!acabou && !juiz.hasDisconnected())
			ServerPlayNetworking.send(juiz, Canto.Estado.FORA);
		for (Cantor c : cantores) {
			if (c.corpo != null) {
				PoleiroVida.sopro(mundo, c.corpo);
				c.corpo.discard();
			}
			if (c.ali != null) {
				mundo.sendParticles(Miudos.NUVEM, c.ali.getX(), c.ali.getY(0.5), c.ali.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
				c.ali.discard();
			}
		}
		mundo.sendParticles(Miudos.NUVEM, meio.x, meio.y + 0.3, meio.z, 10, 0.3, 0.2, 0.3, 0.02);
		caixote.discard();
		if (acabou && venceram.contains(QUEM_JULGA)) {
			Trofeus.ganhar(juiz, Canto.TROFEU);
			Premios.dar(juiz, "concurso");
		}
	}

	// ---- os corpos

	private void descer() {
		if (canta >= 0)
			voar(cantores.get(canta), cantores.get(canta).lugar);
	}

	private void voar(Cantor c, Vec3 ate) {
		if (c.corpo == null)
			return;
		if (c.voo != null)
			c.voo.largar();
		c.voo = c.corpo.position().closerThan(ate, 0.1) ? null : VooCurto.levantar(mundo, c.corpo, ate);
		if (c.voo == null)
			c.corpo.setPos(ate);
	}

	/** Um passo de quem voa, e quem está parado se vira: para quem julga, se é a vez dele, ou para o caixote. */
	private void mexer() {
		final long agora = mundo.getGameTime();
		for (int i = 0; i < cantores.size(); i++) {
			final Cantor c = cantores.get(i);
			if (c.ali != null) {
				c.ali.acenar(agora < acenam);
				c.ali.getLookControl().setLookAt(canta < 0 || cantores.get(canta).corpo == null ? juiz : cantores.get(canta).corpo, 30, 30);
			}
			if (c.corpo == null)
				continue;
			if (c.voo != null) {
				if (!c.voo.voar(mundo))
					c.voo = null;
				continue;
			}
			final float giro = Mth.approachDegrees(c.corpo.getYRot(), Estrada.giro(c.corpo.position(), i == canta ? juiz.position() : meio), 15);
			c.corpo.setYRot(giro);
			c.corpo.setYBodyRot(giro);
			c.corpo.setYHeadRot(giro);
		}
	}

	private boolean deFrente(Cantor c) {
		return c.corpo == null || Math.abs(Mth.wrapDegrees(Estrada.giro(c.corpo.position(), juiz.position()) - c.corpo.getYRot())) < 8;
	}

	// ---------------------------------------------------------------- para as provas

	public Fase testeFase() {
		return fase;
	}

	/** Só para o teste automático: quem canta agora (−1 = ninguém), e em que fôlego está. */
	public int[] testeVez() {
		return new int[] { canta, folegos, rodada };
	}

	/** Só para o teste automático: os quatro galetos, o de quem se inscreveu primeiro. */
	public List<GaloEntity> testeGaletos() {
		return cantores.stream().map(c -> c.corpo).toList();
	}

	public List<PovoEntity> testeDonos() {
		return cantores.stream().map(c -> c.ali).filter(java.util.Objects::nonNull).toList();
	}

	public List<Canto.Cantor> testePlacar() {
		return cantores.stream().map(Cantor::vista).toList();
	}

	public Vec3 testeMeio() {
		return meio;
	}
}
