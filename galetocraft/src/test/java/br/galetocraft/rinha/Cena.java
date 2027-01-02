package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

/**
 * Uma Rinha de ensaio para os testes: o motor de verdade, com o dado na mão do teste. Com {@link Dado#valor} alto (0,999)
 * ninguém esquiva, não sai golpe duplo e nenhuma chance acontece; com 0, tudo acontece.
 */
final class Cena {
	static final double NUNCA = 0.999, SEMPRE = 0;

	static final class Dado implements RandomSource {
		double valor = NUNCA;

		@Override
		public RandomSource fork() {
			return this;
		}

		@Override
		public PositionalRandomFactory forkPositional() {
			throw new UnsupportedOperationException();
		}

		@Override
		public void setSeed(long semente) {}

		@Override
		public int nextInt() {
			return 0;
		}

		@Override
		public int nextInt(int n) {
			return (int) (valor * n);
		}

		@Override
		public long nextLong() {
			return 0;
		}

		@Override
		public boolean nextBoolean() {
			return valor < 0.5;
		}

		@Override
		public float nextFloat() {
			return (float) valor;
		}

		@Override
		public double nextDouble() {
			return valor;
		}

		@Override
		public double nextGaussian() {
			return 0;
		}
	}

	final Dado dado = new Dado();
	final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
	final List<String> narracao = new ArrayList<>();
	Rinha rinha;

	/**
	 * Um contra um (ou "a+b" para levar reserva). O dono do lado de lá é um Mestre: tem torcida. {@code agrados}: o que cada um
	 * do meu bando leva, na ordem dele (null = nada).
	 */
	Cena(String meuBando, String bandoDele, ItemDeRinha... agrados) {
		this(meuBando, bandoDele, null, agrados);
	}

	/** Contra um chefe: o primeiro do bando dele. */
	Cena(String meuBando, String bandoDele, Chefe chefe, ItemDeRinha... agrados) {
		SimuladorRinha.ligarRegistros();
		for (String e : meuBando.split("\\+"))
			meus.add(galeto(e));
		for (String e : bandoDele.split("\\+"))
			deles.add(galeto(e));
		for (int i = 0; i < agrados.length; i++)
			meus.get(i).agrado = agrados[i];
		rinha = new Rinha(meus, deles, dado, 0, true, Textos.Lingua.PT, null, chefe);
		rinha.narracao = narracao;
	}

	static Combatente galeto(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Combatente(e, Individuo.novo(e, RandomSource.create(7), 50), null);
	}

	Combatente eu() {
		return rinha.meu();
	}

	Combatente ele() {
		return rinha.adv;
	}

	/** O golpe da grade ou dos originais de qualquer espécie que o aprenda (o motor não confere de quem é). */
	static Golpe golpe(String id) {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			for (Golpe g : DadosGaletocraft.get().golpes(n))
				if (g.original() && id.equals(g.id()))
					return g;
			final int especie = n;
			final var it = Stream.concat(Aprendizado.get().porNivel(n).stream(), Aprendizado.get().porMestre(n).stream())
					.filter(i -> i.id().equals(id)).findFirst();
			if (it.isPresent())
				return Aprendizado.golpe(especie, it.get());
		}
		throw new AssertionError("ninguém aprende " + id);
	}

	/** Cada golpe é medido sozinho: o resguardo de quem usa apoio ({@code Regras.RESGUARDO}) só entra na cena que pedir. */
	boolean comResguardo;

	private void semResguardo() {
		if (!comResguardo)
			eu().resguardado = ele().resguardado = false;
	}

	/** O galeto do jogador usa o golpe. Devolve o Vigor que o adversário perdeu. */
	int uso(String id) {
		final Combatente alvo = ele();
		final int antes = alvo.hp;
		rinha.executar(eu(), alvo, golpe(id), false, true, 0);
		semResguardo();
		return antes - alvo.hp;
	}

	/** O galeto do adversário usa o golpe. Devolve o Vigor que o do jogador perdeu. */
	int usa(String id) {
		final Combatente alvo = eu();
		final int antes = alvo.hp;
		rinha.executar(ele(), alvo, golpe(id), false, false, 0);
		semResguardo();
		return antes - alvo.hp;
	}

	void fimDaRodada() {
		rinha.fimDaRodada();
	}

	/** Todo mundo com o Vigor e o fôlego cheios (para medir vários golpes na mesma cena). */
	void descansar() {
		for (List<Combatente> l : List.of(meus, deles))
			for (Combatente c : l) {
				c.hp = c.hpMax;
				c.energia = 100;
			}
	}

	boolean narrou(String trecho) {
		return narracao.stream().anyMatch(n -> n.contains(trecho));
	}

	static int pct(Combatente c, int porcento) {
		return (int) Math.ceil(c.hpMax * porcento / 100.0 - 1e-9);
	}
}
