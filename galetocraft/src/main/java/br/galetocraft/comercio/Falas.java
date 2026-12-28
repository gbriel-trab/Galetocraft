package br.galetocraft.comercio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.balanca.Recordes;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.evento.Vespera;
import br.galetocraft.galo.Peso;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * O que a gente da vila diz, em três camadas: repara em quem chegou, no dia e no lugar, ou fala do ofício. No mesmo dia
 * ninguém repete assunto nem frase, nem de uma loja para outra ({@link Caderno#falas}). As frases moram em
 * ferramentas/idiomas/comercio.json, numeradas a partir de 1: escrever mais uma lá basta para ela entrar no sorteio.
 */
final class Falas {
	/** O que há em volta para comentar. {@code oferta}: o nome do que está em oferta hoje. {@code dias}: de negócio nesta loja. */
	record Cena(Pessoa quem, String estilo, boolean aberta, int abre, @Nullable Component oferta, boolean xepa, boolean compra, int dias) {
		Oficio oficio() {
			return quem.oficio();
		}
	}

	private record Assunto(String chave, Object... args) {}

	private static final String FALA = "comercio.fala.";
	private static final int UMA_SEMANA = 7, PAPO_CHEIO = 500, BARRIGA_VAZIA = 8, ASA_CAIDA = 8;
	/** Até onde se vê a fumaça da fogueira de um Mestre. */
	private static final double FUMACA = 250;

	/** A última façanha de cada jogador que ainda não virou conversa. */
	private static final Map<UUID, Assunto> NOVIDADES = new HashMap<>();

	private Falas() {}

	static void registrar() {
		EventosRinha.VENCEU_MESTRE.register((p, slug, primeira) -> NOVIDADES.put(p.getUUID(), new Assunto("mestre_vencido", Mestres.nome(slug))));
		EventosRinha.CAPTUROU.register((p, novo, especieNova, naRinha) -> {
			if (especieNova)
				NOVIDADES.put(p.getUUID(), new Assunto("galeto_novo", nomeDaEspecie(novo.especie())));
		});
		ServerPlayerEvents.LEAVE.register(p -> NOVIDADES.remove(p.getUUID()));
	}

	private static String nomeDaEspecie(String id) {
		final var e = DadosGaletocraft.get().especie(id);
		return e == null ? id : e.nome();
	}

	/** Quantas frases existem com esta chave: ela termina em 1, 2, 3... */
	static int quantas(String chave) {
		return Textos.quantos(chave + "%d", 1);
	}

	/** Uma das frases com esta chave. */
	static Component uma(String chave, RandomSource sorte, Object... args) {
		return Textos.t(chave + (1 + sorte.nextInt(quantas(chave))), args);
	}

	static Component obrigado(Oficio o, RandomSource sorte) {
		return uma("comercio.obrigado." + o.id() + ".", sorte);
	}

	/** Fora de hora, pela janela: atende do mesmo jeito e diz quando abre. */
	static Component fechada(Oficio o, int abre) {
		return Textos.t("comercio.fechada." + o.id(), hora(abre));
	}

	/** "7h", "5h30". Só as horas que comercio.json usa têm texto. */
	static Component hora(int ticks) {
		return Textos.t("comercio.hora." + ticks);
	}

	/** O que a benzedeira deseja a um galeto do Bando. */
	static Component palavraBoa(ServerPlayer p) {
		final List<Guardado> bando = EquipeTreinador.de(p).equipe();
		return bando.isEmpty() ? Textos.t("comercio.bencao_sem_bando")
				: uma("comercio.bencao.", p.getRandom(), Apelidos.nome(bando.get(p.getRandom().nextInt(bando.size()))));
	}

	/** Quem não vende nada só conversa. A primeira do dia é da vida de quem fala (o pescador, a rendeira...); depois, a de todo mundo. */
	static Component naRua(ServerPlayer p, Caderno c, Pessoa quem, String estilo) {
		final String dela = "gente." + quem.oficio().id() + "." + quem.corpo();
		if (quem.povo().isEmpty() && !NOVIDADES.containsKey(p.getUUID()) && quantas(FALA + dela + ".") > 0 && c.falas.add(dela))
			return uma(FALA + dela + ".", p.getRandom());
		return conversar(p, c, new Cena(quem, estilo, true, 0, null, false, false, 1));
	}

	/** O que ela diz a quem acabou de chegar. {@code longe}: há quantos dias ele não vinha a esta loja. */
	static Component aoChegar(ServerPlayer p, Caderno c, Cena cena, long longe) {
		if (!cena.aberta() && c.falas.add("fechada." + cena.oficio().id()))
			return fechada(cena.oficio(), cena.abre());
		if (longe >= UMA_SEMANA && c.falas.add("voltou"))
			return uma(FALA + "voltou.", p.getRandom());
		return conversar(p, c, cena);
	}

	/** A próxima coisa que ela tem a dizer. */
	static Component conversar(ServerPlayer p, Caderno c, Cena cena) {
		final RandomSource sorte = p.getRandom();
		// quem nunca fez negócio aqui primeiro ouve o que esta loja faz
		if (cena.dias() == 0 && c.falas.add("estreia." + cena.oficio().id()))
			return Textos.t("comercio.estreia." + cena.oficio().id());
		final Component oi = oi(c, cena.quem(), sorte);
		if (oi != null)
			return oi;
		if (cena.oficio() == Oficio.BARBEARIA || cena.oficio() == Oficio.BOTEQUIM) // ali se sabe de tudo
			for (Vespera.Noticia n : Vespera.agora(p.level()))
				if (c.falas.add("evento." + n.chave()))
					return uma(FALA + "evento." + n.chave() + ".", sorte, n.args());
		final Assunto novidade = NOVIDADES.remove(p.getUUID());
		if (novidade != null && c.falas.add(novidade.chave))
			return uma(FALA + novidade.chave + ".", sorte, novidade.args);
		final int camada = switch (sorte.nextInt(5)) {
			case 0, 1 -> 0;
			case 2 -> 1;
			default -> 2;
		};
		for (int i = 0; i < 3; i++) {
			final Component fala = switch ((camada + i) % 3) {
				case 0 -> assunto(c, sobreVoce(p, cena), sorte);
				case 1 -> doDia(p, c, cena, sorte);
				default -> frase(c, FALA, doOficio(cena), sorte);
			};
			if (fala != null)
				return fala;
		}
		return uma(FALA + "acabou.", sorte);
	}

	/** Quem é de um povo do mundo cumprimenta na língua dele, uma vez por dia. */
	private static @Nullable Component oi(Caderno c, Pessoa quem, RandomSource sorte) {
		final String dele = "povo." + quem.povo() + ".oi.";
		if (quem.povo().isEmpty() || quantas(dele) == 0 || !c.falas.add("oi." + quem.nome().getString()))
			return null;
		final Component nova = frase(c, "", dele, sorte);
		return nova == null ? uma(dele, sorte) : nova;
	}

	/** O que se diz deste ofício: na terra de um povo que tem as suas frases para ele, são essas. */
	private static String doOficio(Cena cena) {
		final String todos = "oficio." + cena.oficio().id() + ".", dali = todos + cena.estilo() + ".";
		return quantas(FALA + dali) > 0 ? dali : todos;
	}

	/** Um destes assuntos, se algum ainda não saiu hoje. */
	private static @Nullable Component assunto(Caderno c, List<Assunto> assuntos, RandomSource sorte) {
		final List<Assunto> novos = assuntos.stream().filter(a -> !c.falas.contains(a.chave)).toList();
		if (novos.isEmpty())
			return null;
		final Assunto a = novos.get(sorte.nextInt(novos.size()));
		c.falas.add(a.chave);
		return uma(FALA + a.chave + ".", sorte, a.args);
	}

	/** Uma frase desta lista que ainda não saiu hoje. */
	private static @Nullable Component frase(Caderno c, String de, String lista, RandomSource sorte) {
		final List<Integer> novas = IntStream.rangeClosed(1, quantas(de + lista)).filter(i -> !c.falas.contains(lista + i)).boxed().toList();
		if (novas.isEmpty())
			return null;
		final String qual = lista + novas.get(sorte.nextInt(novas.size()));
		c.falas.add(qual);
		return Textos.t(de + qual);
	}

	private static List<Assunto> sobreVoce(ServerPlayer p, Cena cena) {
		final List<Assunto> l = new ArrayList<>();
		final EquipeTreinador e = EquipeTreinador.de(p);
		if (ColoEMontaria.levando(p)) {
			final Guardado g = e.achar(ColoEMontaria.quemEstaFora(p));
			if (g != null)
				l.add(new Assunto("no_braco", Apelidos.nome(g)));
		}
		e.equipe().stream().filter(g -> !g.memoria().apelido().isEmpty()).findFirst().ifPresent(g -> l.add(new Assunto("famoso", Apelidos.nome(g))));
		e.equipe().stream().filter(g -> List.of("Mítico", "Lendário", "Lendário Original").contains(raridade(g))).findFirst()
				.ifPresent(g -> l.add(new Assunto("raro", nomeDaEspecie(g.especie()))));
		if (Plumas.todas(p))
			l.add(new Assunto("plumas_todas"));
		else if (Plumas.quantas(p) > 1)
			l.add(new Assunto("plumas", Plumas.quantas(p)));
		else if (Plumas.quantas(p) == 1)
			l.add(new Assunto("pluma"));
		if (e.equipe().isEmpty())
			l.add(new Assunto("sem_galeto"));
		else if (e.equipe().size() >= EquipeTreinador.VAGAS_EQUIPE)
			l.add(new Assunto("bando_cheio"));
		if (Papo.de(p) >= PAPO_CHEIO)
			l.add(new Assunto("papo_cheio"));
		else if (Papo.de(p) < DadosComercio.get().punhado() && cena.compra())
			l.add(new Assunto("papo_vazio"));
		if (p.getHealth() <= ASA_CAIDA)
			l.add(new Assunto("asa_caida"));
		else if (p.getFoodData().getFoodLevel() <= BARRIGA_VAZIA)
			l.add(new Assunto("fome"));
		return l;
	}

	private static String raridade(Guardado g) {
		final var e = DadosGaletocraft.get().especie(g.especie());
		return e == null ? "" : e.raridade();
	}

	/** O tempo e a hora, ou a terra onde ela mora. */
	private static @Nullable Component doDia(ServerPlayer p, Caderno c, Cena cena, RandomSource sorte) {
		final String terra = "terra." + cena.estilo() + ".";
		final Component daTerra = sorte.nextBoolean() ? frase(c, FALA, terra, sorte) : null, doTempo = daTerra == null ? assunto(c, sobreODia(p, cena), sorte) : daTerra;
		return doTempo == null ? frase(c, FALA, terra, sorte) : doTempo;
	}

	private static List<Assunto> sobreODia(ServerPlayer p, Cena cena) {
		final List<Assunto> l = new ArrayList<>();
		final ServerLevel mundo = p.level();
		final long hora = Math.floorMod(mundo.getDayTime(), 24000L);
		if (mundo.isRaining() && mundo.getBiome(p.blockPosition()).value().hasPrecipitation())
			l.add(new Assunto(mundo.isThundering() ? "trovoada" : "chuva"));
		if (hora >= 23000 || hora < 1500)
			l.add(new Assunto("cedo"));
		else if (hora >= 10500 && hora < 13000)
			l.add(new Assunto("tardinha"));
		else if (hora >= 13000)
			l.add(new Assunto("noite"));
		if (cena.xepa())
			l.add(new Assunto("xepa"));
		if (cena.oferta() != null)
			l.add(new Assunto("oferta", cena.oferta()));
		if (!mundo.getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(FUMACA), m -> m.campo() != null && !m.convidado()).isEmpty())
			l.add(new Assunto("fumaca"));
		final Recordes.Novidade n = Recordes.novidade(mundo, UMA_SEMANA);
		if (n != null) {
			final Object[] oque = { n.marca().galeto(), n.marca().dono(), Peso.texto(n.marca().peso()), nomeDaEspecie(n.especie()) };
			l.add(n.maior() ? new Assunto("balanca.maior", oque) : new Assunto("balanca.menor", oque));
		}
		return l;
	}
}
