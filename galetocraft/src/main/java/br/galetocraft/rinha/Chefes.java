package br.galetocraft.rinha;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Os chefes do jogo, prontos para um {@link Desafio#comChefe}. Os números de cada um saíram do simulador (ferramentas/simular_rinha.sh chefes). */
public final class Chefes {
	private Chefes() {}

	/** O chefe que este indomado do mato é, ou null se ele é um galeto como os outros. */
	static @Nullable Chefe doMato(GaloEntity alvo) {
		final Especie e = alvo.dadosEspecie();
		if (e == null || !Regras.lendario(e.raridade()))
			return null;
		return switch (e.id()) {
			case "wukoco" -> new Rei();
			case "nidharok" -> new Abismo();
			default -> new Lenda();
		};
	}

	/** Um Dono do Pedaço: na metade do Vigor, ele chama um ajudante, que luta no lugar dele até cair. */
	public static Chefe dono(String nome, double vigor) {
		return new Dono(nome, vigor);
	}

	/** Um chefão do mundo: só ele, grande e de coroa. Na metade do Vigor ele se zanga, e daí em diante bate mais forte. */
	public static Chefe chefao(String nome, double vigor, float tamanho, int coroa) {
		return new Chefao(nome, vigor, tamanho, coroa);
	}

	/** O dono de uma ruína: só tem mais Vigor que os outros moradores. */
	public static Chefe daRuina(double vigor) {
		return new Simples(null, vigor, 1);
	}

	/**
	 * Um galeto que várias pessoas enfrentam ao mesmo tempo, cada uma na sua Rinha.
	 *
	 * @param teimosia  quanto por cento os golpes dele machucam a mais
	 * @param aoEmbalar avisa os amigos de que um galeto desta pessoa entrou em Embalo
	 * @param juntos    quantas pessoas batem nesta barra agora
	 */
	public static Chefe deTodos(String nome, float tamanho, int teimosia, Chefe.Poco poco, Consumer<ServerPlayer> aoEmbalar, IntSupplier juntos) {
		final Chefe c = new Simples(nome, 1, tamanho) {
			@Override
			void aoEmbalar(Rinha r) {
				aoEmbalar.accept(r.jogador);
			}

			@Override
			Aviso aviso(Rinha r) {
				return new Aviso(juntos.getAsInt() > 1 ? r.t("chefe.todos.juntos", juntos.getAsInt()) : r.t("chefe.todos.so"), false);
			}
		};
		c.teimosia = teimosia;
		c.poco = poco;
		return c;
	}

	/** Só o Vigor é de chefe. */
	private static class Simples extends Chefe {
		Simples(@Nullable String nome, double vigor, float tamanho) {
			super(vigor);
			this.nome = nome;
			this.tamanho = tamanho;
		}
	}

	private static final class Chefao extends Chefe {
		/** Quanto por cento a mais ele bate zangado. */
		private static final int ZANGA = 25;

		Chefao(String nome, double vigor, float tamanho, int coroa) {
			super(vigor, 0.5);
			this.nome = nome;
			this.tamanho = tamanho;
			this.coroa = coroa;
		}

		@Override
		void aoMudar(Rinha r, int parte) {
			final Modificador zanga = new Modificador("chefao_zangado", r.t("chefe.chefao.zanga"));
			zanga.dano = ZANGA;
			zanga.doChefe = true;
			quem.mods.add(zanga);
			r.cantar(r.t("chefe.chefao.zanga"), r.t("chefe.chefao.zangou", r.nomeDele(), ZANGA));
		}

		@Override
		Aviso aviso(Rinha r) {
			return new Aviso(parte == 0 ? r.t("chefe.chefao.metade") : r.t("chefe.chefao.zangado", ZANGA), parte > 0);
		}
	}

	private static final class Dono extends Chefe {
		Dono(String nome, double vigor) {
			super(vigor, 0.5);
			this.nome = nome;
			this.tamanho = 1.5f;
		}

		@Override
		void aoMudar(Rinha r, int parte) {
			r.entraAjudante();
		}

		@Override
		@Nullable Aviso aviso(Rinha r) {
			return parte == 0 ? new Aviso(r.t("chefe.dono.metade"), false) : r.adv == quem ? null : new Aviso(r.t("chefe.dono.espera", nome), false);
		}
	}

	/**
	 * O Quetzalcocó, a Lenda em três cantos: o vento, a raiz e o céu. A cada um o céu da arena muda, e antes de cada mudança
	 * ela para uma rodada e canta. O clima dela sai se outro entrar no lugar: é assim que se enfraquece a Lenda.
	 */
	static final class Lenda extends Chefe {
		Lenda() {
			super(3, 2 / 3.0, 1 / 3.0); // o Vigor de um galeto por canto
		}

		@Override
		void aoComecar(Rinha r) {
			r.cantar(r.t("chefe.lenda.carimbo.1"), r.t("chefe.lenda.canto.1", r.nomeDele()));
		}

		@Override
		void aoMudar(Rinha r, int parte) {
			parar(1);
			r.cantar(r.t("chefe.lenda.carimbo." + (parte + 1)), r.t("chefe.lenda.canto." + (parte + 1), r.nomeDele()));
			if (parte == 1)
				r.chamarCampo("santuario_raizes");
			else
				quem.ascensao = 1; // +50% de Ataque mágico e de Agilidade
		}

		@Override
		String porQueNaoAge(Rinha r) {
			return r.t("chefe.lenda.canta", r.nomeDele());
		}

		@Override
		Aviso aviso(Rinha r) {
			return new Aviso(r.t(age() ? "chefe.lenda.aviso." + (parte + 1) : "chefe.lenda.aviso.canta"), age() && parte == 2);
		}
	}

	/**
	 * O Wukocó, a Lenda da nuvem dourada, em três partes. Na Nuvem ele esquiva mais; na Montanha desce batendo no chão, e a areia sobe
	 * (trocar o clima o enfraquece); o Rei começa com o bastão no tamanho máximo e não para mais. Entre uma parte e outra o bastão
	 * encolhe, e ele perde uma rodada se gabando.
	 */
	static final class Rei extends Chefe {
		private static final int ESQUIVA = 25;
		private Modificador nuvem;

		Rei() {
			super(3, 2 / 3.0, 1 / 3.0);
		}

		@Override
		void aoComecar(Rinha r) {
			nuvem = new Modificador("nuvem_dourada", r.t("chefe.rei.nuvem"));
			nuvem.esquiva = ESQUIVA;
			nuvem.doChefe = true;
			quem.mods.add(nuvem);
			r.cantar(r.t("chefe.rei.carimbo.1"), r.t("chefe.rei.parte.1", r.nomeDele()));
		}

		@Override
		void aoMudar(Rinha r, int parte) {
			parar(1);
			quem.mods.remove(nuvem);
			quem.bastao = parte == 1 ? 0 : Especiais.BASTAO_MAX;
			quem.seGabou = parte != 1; // o Rei não perde mais tempo se gabando
			r.cantar(r.t("chefe.rei.carimbo." + (parte + 1)), r.t("chefe.rei.parte." + (parte + 1), r.nomeDele()));
			if (parte == 1)
				r.chamarCampo("tempestade_areia");
		}

		@Override
		String porQueNaoAge(Rinha r) {
			return r.t("rinha.se_gabou", r.nomeDele());
		}

		@Override
		Aviso aviso(Rinha r) {
			if (!age() || r.vaiSeGabar())
				return new Aviso(r.t("chefe.rei.aviso.gaba"), false);
			return new Aviso(r.t("chefe.rei.aviso." + (parte + 1)), parte == 2);
		}
	}

	/**
	 * O Nidhárok, o Devorador do Abismo, em três partes, e cada uma é um golpe dele: o Devorador de Trevas; a Queda do Abismo, com as
	 * sombras tomando a arena; e a Ruína Abissal. O fôlego dele não acaba. O couro fechado segura metade do dano; no fim a rachadura do
	 * peito se abre, e a mesma metade passa a entrar a mais. Entre uma parte e outra ele toma fôlego, e a rodada é livre. Provisório,
	 * como a ficha dele, que é do dono.
	 */
	static final class Abismo extends Chefe {
		/** O golpe de cada parte. */
		private static final java.util.List<String> GOLPES = java.util.List.of("gc051o003", "gc051o004", "gc051o005");
		/** Quanto por cento ele bate a mais, a luta toda. */
		private static final int FORCA = 50;
		/** Quanto por cento o couro segura fechado, e deixa entrar a mais de peito aberto. */
		private static final int COURO = 50;

		Abismo() {
			super(3.5, 2 / 3.0, 1 / 3.0); // com isto ele é tão difícil quanto a outra Lenda para um time bem escolhido
		}

		private void vestir(String id, String nome, int recebido) {
			quem.mods.removeIf(m -> "couro_do_abismo".equals(m.fonte));
			final Modificador m = new Modificador(id, nome);
			m.dano = FORCA;
			m.recebido = recebido;
			m.doChefe = true;
			quem.mods.add(m);
		}

		@Override
		void aoComecar(Rinha r) {
			vestir("couro_do_abismo", r.t("chefe.abismo.couro"), -COURO);
			r.cantar(r.t("chefe.abismo.carimbo.1"), r.t("chefe.abismo.parte.1", r.nomeDele()));
		}

		@Override
		void aoMudar(Rinha r, int parte) {
			parar(1);
			r.cantar(r.t("chefe.abismo.carimbo." + (parte + 1)), r.t("chefe.abismo.parte." + (parte + 1), r.nomeDele()));
			if (parte == 1)
				r.chamarCampo("santuario_sombras");
			else
				vestir("peito_aberto", r.t("chefe.abismo.peito"), COURO);
		}

		@Override
		void aoVirarRodada(Rinha r) {
			quem.ganharEnergia(Regras.ENERGIA_MAX);
		}

		@Override
		Golpe escolher(Rinha r) {
			return DadosGaletocraft.get().golpes(quem.especie.numero()).stream().filter(g -> g.id().equals(GOLPES.get(parte)) && quem.podeUsar(g)).findFirst().orElse(null);
		}

		@Override
		String porQueNaoAge(Rinha r) {
			return r.t("chefe.abismo.folego", r.nomeDele());
		}

		@Override
		Aviso aviso(Rinha r) {
			return new Aviso(r.t(age() ? "chefe.abismo.aviso." + (parte + 1) : "chefe.abismo.aviso.folego"), age() && parte == 1);
		}
	}

	/**
	 * A casa que não estava ali ontem: porta aberta numa rodada, porta fechada na outra. Fechada, nenhum golpe entra, quem bate
	 * leva uma portada, e ela também não ataca.
	 */
	static final class Casa extends Chefe {
		static final double PORTADA = 0.1;
		private boolean fechada;

		Casa() {
			super(2.5);
		}

		@Override
		void aoComecar(Rinha r) {
			r.narrar(r.t("chefe.casa.levanta"), () -> r.casaSenta(false));
		}

		@Override
		void aoVirarRodada(Rinha r) {
			fechada = !fechada;
			final boolean senta = fechada;
			r.narrar(r.t(fechada ? "chefe.casa.fechou" : "chefe.casa.abriu"), () -> r.casaSenta(senta));
		}

		@Override
		boolean age() {
			return !fechada && super.age();
		}

		@Override
		boolean barra(Rinha r, Combatente quemBate) {
			if (!fechada)
				return false;
			r.ferirQuemBateu(quemBate, PORTADA, "chefe.casa.portada");
			return true;
		}

		@Override
		String porQueNaoAge(Rinha r) {
			return r.t("chefe.casa.quieta");
		}

		@Override
		Aviso aviso(Rinha r) {
			return new Aviso(r.t(fechada ? "chefe.casa.aviso.fechada" : "chefe.casa.aviso.aberta"), fechada);
		}
	}

	/** A casa que não estava ali ontem. */
	public static Chefe casa() {
		return new Casa();
	}
}
