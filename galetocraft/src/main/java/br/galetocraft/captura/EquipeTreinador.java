package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.meta.Caderneta;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Os Cocorídeos de um treinador (regras v1254/v1255): equipe principal de até 5 e reservas sem limite.
 * Toda captura entra na equipe se houver vaga; senão vai para as reservas. Nenhum é perdido.
 * Fica salva no jogador (e continua com ele ao morrer) e chega só à tela dele, um galeto por vez ({@link SincroniaEquipe}).
 */
public record EquipeTreinador(List<Guardado> equipe, List<Guardado> reservas, boolean recebeuPena, boolean escolheuInicial) {
	public static final int VAGAS_EQUIPE = 5;

	/**
	 * Um Cocorídeo guardado: espécie + indivíduo (nível, sexo, Sangue) + identidade permanente + o que ele viveu + o que ele
	 * leva ({@link ItemDeRinha#id} da marmita ou do adereço; "" = nada) + de quem ele é filho.
	 */
	public record Guardado(UUID id, String especie, Individuo individuo, Memoria memoria, String agrado, Linhagem linhagem) {
		public static final Codec<Guardado> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Guardado::id),
				Codec.STRING.fieldOf("especie").forGetter(Guardado::especie),
				Individuo.CODEC.fieldOf("individuo").forGetter(Guardado::individuo),
				Memoria.CODEC.optionalFieldOf("memoria", Memoria.NOVA).forGetter(Guardado::memoria),
				Codec.STRING.optionalFieldOf("agrado", "").forGetter(Guardado::agrado),
				Linhagem.CODEC.optionalFieldOf("linhagem", Linhagem.DO_MATO).forGetter(Guardado::linhagem))
				.apply(i, Guardado::new));

		public Guardado(UUID id, String especie, Individuo individuo, Memoria memoria, String agrado) {
			this(id, especie, individuo, memoria, agrado, Linhagem.DO_MATO);
		}

		public Guardado(UUID id, String especie, Individuo individuo, Memoria memoria) {
			this(id, especie, individuo, memoria, "");
		}

		public Guardado(UUID id, String especie, Individuo individuo) {
			this(id, especie, individuo, Memoria.NOVA);
		}

		public Guardado comMemoria(Memoria nova) {
			return new Guardado(id, especie, individuo, nova, agrado, linhagem);
		}

		public Guardado comIndividuo(Individuo novo) {
			return new Guardado(id, especie, novo, memoria, agrado, linhagem);
		}

		public Guardado comLinhagem(Linhagem nova) {
			return new Guardado(id, especie, individuo, memoria, agrado, nova);
		}

		/** Com esta marmita ou este adereço (null = sem nada). */
		public Guardado comAgrado(@Nullable ItemDeRinha novo) {
			return new Guardado(id, especie, individuo, memoria, novo == null ? "" : novo.id, linhagem);
		}

		/** A marmita ou o adereço que ele leva, ou null. */
		public @Nullable ItemDeRinha leva() {
			return ItemDeRinha.de(agrado);
		}

		/** A estrela é também uma trava: favorito não é solto nem trocado. */
		public boolean podeSair() {
			return !memoria.favorito();
		}
	}

	public static final Codec<EquipeTreinador> CODEC = RecordCodecBuilder.create(i -> i.group(
			Guardado.CODEC.listOf().optionalFieldOf("equipe", List.of()).forGetter(EquipeTreinador::equipe),
			Guardado.CODEC.listOf().optionalFieldOf("reservas", List.of()).forGetter(EquipeTreinador::reservas),
			Codec.BOOL.optionalFieldOf("recebeu_pena", false).forGetter(EquipeTreinador::recebeuPena),
			Codec.BOOL.optionalFieldOf("escolheu_inicial", false).forGetter(EquipeTreinador::escolheuInicial))
			.apply(i, EquipeTreinador::new));

	public static final EquipeTreinador VAZIA = new EquipeTreinador(List.of(), List.of(), false, false);

	/** Não usa a sincronia do Fabric (ela manda o valor inteiro a cada mudança): quem leva ao cliente é {@link SincroniaEquipe}. */
	public static final AttachmentType<EquipeTreinador> TIPO = AttachmentRegistry.create(
			GaletocraftMod.id("equipe_treinador"),
			b -> b.persistent(CODEC).initializer(() -> VAZIA).copyOnDeath());

	public static EquipeTreinador de(Player jogador) {
		return jogador.getAttachedOrCreate(TIPO);
	}

	/** Chamado na inicialização do mod para registrar o tipo antes de o mundo carregar. */
	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Equipe do treinador: {}", TIPO);
		SincroniaEquipe.registrar();
	}

	/**
	 * Grava a equipe nova no jogador e manda para a tela dele o que mudou. Todo o jogo passa por aqui: nada de setAttached
	 * solto. Serve também depois de mexer no {@link Individuo} de um galeto (que é o mesmo objeto): {@code gravar(p, de(p).copia())}.
	 */
	public static void gravar(ServerPlayer jogador, EquipeTreinador pedida) {
		final EquipeTreinador nova = Caixas.arrumar(pedida);
		jogador.setAttached(TIPO, nova);
		SincroniaEquipe.mandar(jogador, nova);
		nova.marcarMetas(jogador);
		br.galetocraft.evolucao.Evolucao.vigiar(jogador, nova);
	}

	/** Metas da caderneta que a equipe mostra sozinha (na entrada também, para quem já jogava antes delas). */
	void marcarMetas(ServerPlayer jogador) {
		if (escolheuInicial)
			Caderneta.marcar(jogador, Caderneta.Meta.INICIAL);
		if (equipe.size() >= VAGAS_EQUIPE)
			Caderneta.marcar(jogador, Caderneta.Meta.BANDO);
	}

	public int total() {
		return equipe.size() + reservas.size();
	}

	/** O bando e depois o plantel, numa lista só. */
	public List<Guardado> todos() {
		final List<Guardado> l = new ArrayList<>(equipe);
		l.addAll(reservas);
		return l;
	}

	/** O galeto com esta identidade, no bando ou no plantel (null se não é deste treinador). */
	public Guardado achar(UUID id) {
		for (Guardado g : equipe)
			if (g.id().equals(id))
				return g;
		for (Guardado g : reservas)
			if (g.id().equals(id))
				return g;
		return null;
	}

	/** O maior nível do bando (1 se ele está vazio): é por ele que os Mestres vêm. Quem está guardado no plantel não conta. */
	public int maiorNivel() {
		return equipe.stream().mapToInt(g -> g.individuo().nivel()).max().orElse(1);
	}

	/** Mesma equipe com um galeto mudado (apelido, estrela...); se ele não é daqui, devolve a mesma equipe. */
	public EquipeTreinador mudar(UUID id, java.util.function.UnaryOperator<Guardado> mudanca) {
		final java.util.function.UnaryOperator<Guardado> um = g -> g.id().equals(id) ? mudanca.apply(g) : g;
		return new EquipeTreinador(equipe.stream().map(um).toList(), reservas.stream().map(um).toList(), recebeuPena, escolheuInicial);
	}

	/** Equipe sem este galeto (solto ou trocado). Null se ele não é daqui, se é favorito (trava) ou se o bando ficaria vazio. */
	public EquipeTreinador sem(UUID id) {
		final Guardado sai = achar(id);
		if (sai == null || !sai.podeSair() || equipe.size() <= 1 && indice(equipe, id) >= 0)
			return null;
		return new EquipeTreinador(equipe.stream().filter(g -> !g.id().equals(id)).toList(),
				reservas.stream().filter(g -> !g.id().equals(id)).toList(), recebeuPena, escolheuInicial);
	}

	/** Nova equipe com o capturado (na equipe se houver vaga, senão nas reservas). */
	public EquipeTreinador comCapturado(Guardado novo) {
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		if (e.size() < VAGAS_EQUIPE)
			e.add(novo);
		else
			r.add(novo);
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	public boolean foiParaEquipe(Guardado g) {
		return equipe.contains(g);
	}

	public EquipeTreinador comPenaRecebida() {
		return new EquipeTreinador(equipe, reservas, true, escolheuInicial);
	}

	/**
	 * Nova equipe com o galeto inicial escolhido (só uma vez por jogador). Ele entra na frente do bando, à frente de quem foi
	 * capturado antes da escolha; com o bando cheio, vai para o plantel.
	 */
	public EquipeTreinador comInicial(Guardado inicial) {
		final Guardado novo = inicial.comMemoria(inicial.memoria().comInicial());
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		if (e.size() < VAGAS_EQUIPE)
			e.add(0, novo);
		else
			r.add(novo);
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, true);
	}

	// ---- organizar bando e plantel (tela do Plantel) ----

	private static int indice(List<Guardado> l, UUID id) {
		for (int i = 0; i < l.size(); i++)
			if (l.get(i).id().equals(id))
				return i;
		return -1;
	}

	/**
	 * Dois galetos trocam de lugar: um do bando com um do plantel (cada um fica na vaga do outro) ou dois do bando (muda a
	 * ordem de entrada na Rinha). Null se não der.
	 */
	public EquipeTreinador trocar(UUID a, UUID b) {
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		final int ea = indice(e, a), eb = indice(e, b), ra = indice(r, a), rb = indice(r, b);
		if (ea >= 0 && eb >= 0 && ea != eb)
			Collections.swap(e, ea, eb);
		else if (ea >= 0 && rb >= 0)
			e.set(ea, r.set(rb, naVagaDe(e.get(ea), r.get(rb))));
		else if (eb >= 0 && ra >= 0)
			e.set(eb, r.set(ra, naVagaDe(e.get(eb), r.get(ra))));
		else
			return null;
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Quem vai para a Caixa fica no lugar de quem saiu dela. */
	private static Guardado naVagaDe(Guardado entra, Guardado sai) {
		return entra.comMemoria(entra.memoria().comVaga(sai.memoria().vaga()));
	}

	/** Leva um galeto do plantel para o bando (se houver vaga). Null se não der. */
	public EquipeTreinador levarAoBando(UUID doPlantel) {
		final int p = indice(reservas, doPlantel);
		if (p < 0 || equipe.size() >= VAGAS_EQUIPE)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		e.add(r.remove(p));
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Guarda um galeto do bando no plantel (o bando nunca fica vazio). Null se não der. */
	public EquipeTreinador guardarNoPlantel(UUID doBando) {
		final int b = indice(equipe, doBando);
		if (b < 0 || equipe.size() <= 1)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe), r = new ArrayList<>(reservas);
		r.add(e.remove(b));
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Põe um galeto do bando na frente (é ele que entra primeiro na Rinha). Null se não der. */
	public EquipeTreinador porNaFrente(UUID doBando) {
		final int b = indice(equipe, doBando);
		if (b <= 0)
			return null;
		final List<Guardado> e = new ArrayList<>(equipe);
		e.add(0, e.remove(b));
		return new EquipeTreinador(List.copyOf(e), reservas, recebeuPena, escolheuInicial);
	}

	/** Liga ou desliga a estrela de favorito. Null se o galeto não é daqui. */
	public EquipeTreinador favoritar(UUID id) {
		return achar(id) == null ? null : mudar(id, g -> g.comMemoria(g.memoria().comFavorito(!g.memoria().favorito())));
	}

	/**
	 * Troca o bando inteiro pelo time pedido, nesta ordem (Bando pronto). Quem não é mais deste treinador fica de fora; quem
	 * estava no bando e não foi pedido vai para o fim do plantel. Null se ninguém do pedido é daqui.
	 */
	public EquipeTreinador comBando(List<UUID> pedidos) {
		final List<Guardado> time = pedidos.stream().distinct().map(this::achar).filter(Objects::nonNull).limit(VAGAS_EQUIPE).toList();
		if (time.isEmpty())
			return null;
		final Set<UUID> escalados = new HashSet<>(time.stream().map(Guardado::id).toList());
		final List<Guardado> r = new ArrayList<>(reservas);
		r.addAll(equipe);
		r.removeIf(g -> escalados.contains(g.id()));
		return new EquipeTreinador(time, List.copyOf(r), recebeuPena, escolheuInicial);
	}

	/** Mesma equipe, com os indivíduos atualizados (XP e níveis), para salvar e mandar ao cliente. */
	public EquipeTreinador copia() {
		return new EquipeTreinador(List.copyOf(equipe), List.copyOf(reservas), recebeuPena, escolheuInicial);
	}
}
