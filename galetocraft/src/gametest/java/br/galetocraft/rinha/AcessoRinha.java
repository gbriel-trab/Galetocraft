package br.galetocraft.rinha;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.server.level.ServerPlayer;

/** Abre às cenas de teste (que ficam em outro pacote) o que a Rinha guarda para si. */
public final class AcessoRinha {
	private AcessoRinha() {}

	/**
	 * Para a luta que a cena precisa vencer não depender da sorte: quando só sobrou um de pé no time do jogador, ele volta a ter
	 * o triplo do Vigor. (Contra um Mestre no nível 50, os três podiam cair antes de acertar o último golpe; e o último, mesmo
	 * inteiro, às vezes caía num golpe só.)
	 */
	public static void socorrerUltimo(ServerPlayer p) {
		final Rinha r = rinha(p);
		final List<Combatente> dePe = r == null ? List.of() : r.meus.stream().filter(Combatente::vivo).toList();
		if (dePe.size() == 1 && r.meus.size() > 1)
			dePe.get(0).hp = dePe.get(0).hpMax * 3;
	}

	/** O último já caiu, e só faltam as mensagens do fim? */
	public static boolean decidida(ServerPlayer p) {
		return rinha(p) != null && rinha(p).finalizando();
	}

	/** Todos de pé com o Vigor e o fôlego cheios, para a cena mostrar um golpe atrás do outro sem ninguém cair. */
	public static void descansarTodos(ServerPlayer p) {
		final Rinha r = rinha(p);
		if (r != null)
			java.util.stream.Stream.of(r.meus, r.advs).flatMap(List::stream).filter(Combatente::vivo).forEach(c -> {
				c.hp = c.hpMax;
				c.energia = 100;
			});
	}

	/** Este clima ou santuário está valendo na arena? */
	public static boolean campo(ServerPlayer p, String id) {
		return rinha(p).adv.campo.ativo(id);
	}

	private static Rinha ultima;

	/** O outro lado fica por um fio e sem fôlego para golpe nenhum, e os seus inteiros. */
	public static void semForcas(ServerPlayer p) {
		final Rinha r = rinha(p);
		if (r == null)
			return;
		ultima = r;
		descansarTodos(p); // os de pé
		r.advs.forEach(c -> {
			c.hp = Math.min(c.hp, 1);
			c.energia = 0;
		});
	}

	/** Os outros da turma ainda não deixam a Pena chegar perto? */
	public static boolean penasNegadas(ServerPlayer p) {
		final List<CapturaPena.Opcao> l = rinha(p).penas();
		return !l.isEmpty() && l.stream().allMatch(o -> "rinha.captura.turma".equals(o.porque()));
	}

	/** Guarda a Rinha de agora para {@link #venceu} e {@link #situacao}, sem mexer nela. */
	public static void guardar(ServerPlayer p) {
		ultima = rinha(p);
	}

	/** Em que pé está, ou ficou, a Rinha do último {@link #semForcas}, para o registro. */
	public static String situacao(ServerPlayer p) {
		final Rinha r = ultima;
		return "aberta agora: " + (rinha(p) != null) + (r == null ? ", nenhuma antes" : (r == rinha(p) ? ", é a mesma" : ", a última já era") + ", rodada " + r.turno() + ", meus "
				+ r.meus.stream().map(c -> c.nome() + " " + c.hp + "/" + c.hpMax).toList() + ", dele " + r.advs.stream().map(c -> c.nome() + " " + c.hp + "/" + c.hpMax + " fôlego " + c.energia).toList());
	}

	/** Foi o jogador que venceu a Rinha do último {@link #semForcas}? */
	public static boolean venceu() {
		return ultima != null && ultima.advs.stream().noneMatch(Combatente::vivo) && ultima.meus.stream().anyMatch(Combatente::vivo);
	}

	/** Os do jogador, de pé ou caídos, inteiros de novo. */
	public static void descansarSeus(ServerPlayer p) {
		rinha(p).meus.forEach(c -> {
			if (c == rinha(p).meu() && c.hp <= 0)
				return; // este caiu agora: a Rinha está à espera da troca
			c.hp = c.hpMax;
			c.energia = 100;
		});
	}

	/** O chefe fica com o Vigor um pouco acima do próximo risco dele: qualquer golpe o encosta lá. */
	public static void pertoDoRisco(ServerPlayer p) {
		final Combatente c = rinha(p).adv;
		if (c.risco > 0)
			c.hp = Math.min(c.hp, c.risco + 1);
	}

	/** Em que parte da luta o chefe está (0 = a primeira; −1 = não é chefe). */
	public static int parteDoChefe(ServerPlayer p) {
		final Rinha r = rinha(p);
		return r == null || r.chefe == null ? -1 : r.chefe.parte;
	}

	/** O Vigor deste galeto do jogador agora, esteja ou não em campo (0 = fora do time, ou caído). */
	public static int vigorDoMeu(ServerPlayer p, java.util.UUID id) {
		return rinha(p).meus.stream().filter(c -> c.guardado.id().equals(id)).mapToInt(c -> Math.max(0, c.hp)).findFirst().orElse(0);
	}

	/** O Vigor do adversário em campo, e quanto ele tem inteiro. */
	public static int vigorDele(ServerPlayer p) {
		return rinha(p).adv.hp;
	}

	public static int vigorInteiroDele(ServerPlayer p) {
		return rinha(p).adv.hpMax;
	}

	/** O adversário com cinco vezes o Vigor nesta rodada: nem o golpe mais forte acaba com a luta antes de a cena ver os outros. */
	public static void adversarioAguenta(ServerPlayer p) {
		if (rinha(p) != null)
			rinha(p).advs.stream().filter(Combatente::vivo).forEach(c -> c.hp = c.hpMax * 5);
	}

	/**
	 * Arruma a luta para este golpe do ativo poder ser usado agora: o clima ou o santuário que ele pede, o estado ou o bônus do
	 * adversário, um ferido ou um caído na reserva. Devolve o que ainda falta, ou null se ele já pode.
	 */
	public static String prepararPara(ServerPlayer p, String golpe) {
		final Rinha r = rinha(p);
		final Golpe g = r == null ? null : r.meu().golpes.stream().filter(x -> x.id().equals(golpe)).findFirst().orElse(null);
		if (g == null)
			return "não está na grade";
		final JsonObject sup = Suportes.get().efeito(golpe);
		if (sup != null) {
			final JsonObject ex = sup.has("exige") ? sup.getAsJsonObject("exige") : new JsonObject();
			for (String k : List.of("clima", "santuario"))
				if (ex.has(k))
					r.campo.invocar(ex.get(k).getAsString());
			if (ex.has("estado_alvo"))
				r.adv.estado = "Queimadura";
			if (ex.has("bonus_alvo")) {
				final Modificador m = new Modificador("teste", "teste");
				m.dano = 10;
				m.ataques = 3;
				r.adv.mods.add(m);
			}
			final List<Combatente> reserva = r.meus.stream().filter(c -> c != r.meu()).toList();
			for (JsonElement e : sup.getAsJsonArray("efeitos"))
				switch (e.getAsJsonObject().get("tipo").getAsString()) {
					case "ressuscita" -> reserva.getLast().hp = 0;
					case "sacrificio" -> reserva.getFirst().hp = reserva.getFirst().hpMax / 2;
					default -> {
					}
				}
		}
		return r.motivo(g, r.meu());
	}

	/** Quem o jogador tem em campo fica com este tanto de Vigor (%), este Fôlego e este estado (null = nenhum), e a tela fica sabendo. */
	public static void deixar(ServerPlayer p, int vigor, int folego, String estado) {
		final Rinha r = rinha(p);
		final Combatente c = r.meu();
		c.hp = Math.max(1, c.hpMax * vigor / 100);
		c.energia = folego;
		c.estado = estado;
		contar(p);
	}

	/** Os dois em campo ficam com este estado, e a tela fica sabendo. */
	public static void adoecer(ServerPlayer p, String estado) {
		rinha(p).meu().estado = rinha(p).adv.estado = estado;
		contar(p);
	}

	/** A Torcida do jogador com este tanto, e a tela fica sabendo. */
	public static void torcida(ServerPlayer p, int valor) {
		final Torcida t = rinha(p).torcida(true);
		t.empurrar(-Torcida.PONTA);
		t.empurrar(valor);
		contar(p);
	}

	/** Um pedido que não vale nada: a Rinha só responde como está. */
	private static void contar(ServerPlayer p) {
		rinha(p).acao(new RedeRinha.Acao("item", -1, 0, 0, -1));
	}

	/** Daqui em diante o adversário só faz isto: o ataque mais forte que puder pagar, ou a Concentração. */
	public static void obrigar(ServerPlayer p, boolean atacar) {
		rinha(p).escolhaAdv = r -> r.adv.golpes.stream().filter(g -> r.adv.podeUsar(g) && Rinha.ofensivo(g) == atacar)
				.max(java.util.Comparator.comparingInt(g -> atacar ? g.poder() : Combatente.concentracao(g) ? 1 : 0)).orElseGet(r.adv.golpes::getLast);
	}

	/** O adversário em campo com este tanto de Vigor (%), este Fôlego e este estado, e a tela fica sabendo. */
	public static void deixarDele(ServerPlayer p, int vigor, int folego, String estado) {
		final Combatente c = rinha(p).adv;
		c.hp = Math.max(1, c.hpMax * vigor / 100);
		c.energia = folego;
		c.estado = estado;
		contar(p);
	}

	/** Este do time (0 = o primeiro), em campo ou na reserva, com este Vigor em pontos. */
	public static void vigorDe(ServerPlayer p, int qual, int pontos) {
		rinha(p).meus.get(qual).hp = pontos;
		contar(p);
	}

	/** O adversário em campo com este Vigor em pontos. */
	public static void vigorDele(ServerPlayer p, int pontos) {
		rinha(p).adv.hp = pontos;
		contar(p);
	}

	/** Quem o jogador tem em campo só tem este golpe para usar. */
	public static void soCom(ServerPlayer p, String golpe) {
		try {
			final var campo = Combatente.class.getDeclaredField("golpes");
			campo.setAccessible(true);
			campo.set(rinha(p).meu(), List.of(golpe(golpe)));
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
		contar(p);
	}

	/** Um golpe pelo id, seja de quem for: original, aprendido no nível ou com um Mestre. */
	public static Golpe golpe(String id) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		for (int n = 1; n <= d.totalEspecies(); n++) {
			for (Golpe g : d.golpes(n))
				if (g.original() && id.equals(g.id()))
					return g;
			final var aprende = java.util.stream.Stream.concat(Aprendizado.get().porNivel(n).stream(), Aprendizado.get().porMestre(n).stream()).filter(i -> i.id().equals(id)).findFirst();
			if (aprende.isPresent())
				return Aprendizado.golpe(n, aprende.get());
		}
		throw new AssertionError("nenhuma espécie tem o golpe " + id);
	}

	/** Daqui em diante o adversário só usa este golpe, que nem precisa ser dele. */
	public static void eleUsa(ServerPlayer p, String golpe) {
		final Golpe g = golpe(golpe);
		rinha(p).escolhaAdv = r -> g;
	}

	/** Quem está em campo de um lado, em números: o que a passiva deixou nele. */
	public record Lado(String id, int vigor, int inteiro, int folego, String estado, boolean renasceu, int danoFisico, int danoMagico, int recebeFisico, int escudo, int bastao, int chamas,
			int mare, int nuvens, boolean encantado, java.util.Set<String> marcas, boolean ilusao, int emendas, int eclipse, boolean asa) {}

	public static Lado lado(ServerPlayer p, boolean meu) {
		final Combatente c = meu ? rinha(p).meu() : rinha(p).adv;
		return new Lado(c.id(), c.hp, c.hpMax, c.energia, c.estado, c.renasceu, c.danoCausado(true), c.danoCausado(false), c.danoRecebido(true, false), c.escudo, c.bastao, c.chamas, c.mare,
				c.nuvens, c.encantado, java.util.Set.copyOf(c.marcas.keySet()), c.ilusao, c.emendas, c.eclipse, c.asa);
	}

	/** O elemento com que este golpe sai agora, contra quem está do outro lado. */
	public static br.galetocraft.dados.Elemento saiCom(ServerPlayer p, String golpe) {
		return Novatos.comoSai(golpe(golpe), rinha(p).meu(), rinha(p).adv).elemento();
	}

	/** Qual do time do jogador está na arena (0 = o primeiro). */
	public static int ativo(ServerPlayer p) {
		final Rinha r = rinha(p);
		return r == null ? -1 : r.meus.indexOf(r.meu());
	}

	/** Quanto o clima e o santuário da Rinha dão a um golpe deste elemento (0,25 = +25%). */
	public static double bonusDoCampo(ServerPlayer p, br.galetocraft.dados.Elemento golpe) {
		return rinha(p).campo.bonusDano(golpe);
	}

	/** As penas que o menu da Rinha mostra agora. */
	public static List<CapturaPena.Opcao> penas(ServerPlayer p) {
		return rinha(p).penas();
	}

	/** Onde o seu galeto e o adversário aparecem na tela, em graus a partir do meio (negativo = à esquerda). */
	public static double[] naTela(ServerPlayer p) {
		final Rinha r = rinha(p);
		return java.util.stream.Stream.of(r.entMeu, r.entAdv).mapToDouble(g -> net.minecraft.util.Mth.wrapDegrees(
				Math.toDegrees(Math.atan2(p.getX() - g.getX(), g.getZ() - p.getZ())) - p.getYRot())).toArray();
	}

	/** De onde o jogador está, quanto aparece do seu galeto e do adversário, de 0 a 1: o resto está atrás de algum bloco. */
	public static double[] aparece(ServerPlayer p) {
		return java.util.Arrays.stream(emCampo(p)).mapToDouble(g -> GerenciadorRinhas.aparece(p, p.position(), g.position(), g.getDimensions(g.getPose()))).toArray();
	}

	/** Quem está em campo: o seu galeto e o adversário (null = nenhuma Rinha). */
	public static GaloEntity[] emCampo(ServerPlayer p) {
		final Rinha r = rinha(p);
		return r == null ? null : new GaloEntity[] { r.entMeu, r.entAdv };
	}

	/** O último golpe que o adversário usou. */
	public static String ultimoDele(ServerPlayer p) {
		return rinha(p).adv.ultimoGolpe;
	}

	/** Em que turno a Rinha está. */
	public static int turno(ServerPlayer p) {
		return rinha(p).turno();
	}

	@SuppressWarnings("unchecked")
	private static Rinha rinha(ServerPlayer p) {
		try {
			final var campo = GerenciadorRinhas.class.getDeclaredField("RINHAS");
			campo.setAccessible(true);
			return ((Map<UUID, Rinha>) campo.get(null)).get(p.getUUID());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** O gesto que este galeto faz neste golpe, o tick em que ele bate, se vai até o outro e os ticks das outras pancadas que o mesmo gesto traz. */
	public record Gesto(String nome, int bate, boolean avanca, int... outras) {}

	public static Gesto gesto(String especie, br.galetocraft.dados.Golpe g) {
		final ClipesRinha.Clipe c = ClipesRinha.toca(especie, g);
		return new Gesto(c.nome(), c.impacto(), c.avanca(), c.outros());
	}

	/** Quantos blocos a mais o adversário fica longe dele. */
	public static double pescoco(String especie) {
		return GerenciadorRinhas.pescoco(especie, 1);
	}
}
