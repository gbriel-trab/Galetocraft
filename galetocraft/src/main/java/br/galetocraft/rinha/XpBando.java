package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.itens.Trato;
import br.galetocraft.jogador.AjustesDoMundo;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import org.jspecify.annotations.Nullable;

/**
 * De grão em grão (ideia 15): a XP do Bando. Dentro da Rinha quem reparte e narra é a {@link Rinha}, que sabe quem lutou;
 * aqui moram as contas que as duas usam, o que acontece com quem ganha (nível e golpes novos) e a XP dada fora dela, com
 * aviso no chat: a da captura no mundo, a do amigo na arquibancada e a da cartela do terreiro.
 */
public final class XpBando {
	private XpBando() {}

	/** O que a XP fez com um galeto: o nível a que ele subiu (0 = não subiu) e os golpes que aprendeu no caminho. */
	record Ganho(int subiuPara, List<Aprendizado.Item> golpes, long aMais) {
		boolean subiu() {
			return subiuPara > 0;
		}
	}

	public static void registrar() {
		EventosRinha.CAPTUROU.register((jogador, novo, especieNova, naRinha) -> {
			if (!naRinha)
				capturaNoMundo(jogador, novo, especieNova);
		});
	}

	// ---------------------------------------------------------------- contas

	/** Uma conta da progressão, quantas vezes o jogo e este mundo mandam pagar. */
	private static long vale(long conta) {
		return PartilhaXp.parte(AjustesDoMundo.vezes() * conta, PartilhaXp.get().vitoria());
	}

	/** A XP inteira de uma vitória contra um galeto desta espécie e nível, para um lado cujo mais forte tem {@code maiorNivel}. */
	public static long vitoria(Especie especie, int nivel, int maiorNivel) {
		return vale(Regras.xpRinha(DadosGaletocraft.get(), especie.raridade(), nivel, maiorNivel, "PvE_selvagem"));
	}

	/**
	 * A XP inteira de capturar um galeto: de espécie nova, a de uma vitória contra ele; de espécie repetida, uma parte de uma conta
	 * menor, que só olha o nível dele ({@link Regras#xpCapturaRepetida}).
	 */
	public static long captura(Especie especie, int nivel, int maiorNivel, boolean especieNova) {
		return PartilhaXp.get().captura(especieNova ? vitoria(especie, nivel, maiorNivel)
				: vale(Regras.xpCapturaRepetida(DadosGaletocraft.get(), especie.raridade(), nivel, maiorNivel)), especieNova);
	}

	/** A XP que cada um do Bando ganha por uma linha da cartela: a de vencer um Caipira do nível do mais forte. */
	public static long daCartela(int maiorNivel) {
		return vale(Regras.xpRinha(DadosGaletocraft.get(), "Comum", maiorNivel, maiorNivel, "PvE_selvagem"));
	}

	private static int maiorNivel(List<EquipeTreinador.Guardado> galetos) {
		return galetos.stream().mapToInt(g -> g.individuo().nivel()).max().orElse(1);
	}

	/** Ainda ganha XP? (No nível máximo não há o que ganhar nem o que avisar.) */
	static boolean sobe(Individuo individuo) {
		return individuo.nivel() < Regras.NIVEL_MAXIMO;
	}

	/** O resto do Bando, que assistiu e ainda pode subir. Ninguém, se o jogador desligou a divisão. */
	static List<EquipeTreinador.Guardado> assistiram(ServerPlayer jogador, Collection<UUID> menosEstes) {
		return !Preferencias.de(jogador, Preferencias.DIVIDIR_XP) ? List.of()
				: EquipeTreinador.de(jogador).equipe().stream().filter(g -> !menosEstes.contains(g.id()) && sobe(g.individuo())).toList();
	}

	/** Soma a XP. Quem sobe aprende os golpes do caminho. */
	static Ganho ganhar(Especie especie, Individuo individuo, long xp) {
		final int antes = individuo.nivel();
		final long aMais = individuo.aMais(xp);
		individuo.ganharXp(xp);
		return cresceu(especie, individuo, antes, aMais);
	}

	/** Os golpes do caminho desde o nível {@code antes}: o golpe novo já entra na vaga que o jogador deixou livre. */
	private static Ganho cresceu(Especie especie, Individuo individuo, int antes, long aMais) {
		if (individuo.nivel() <= antes)
			return new Ganho(0, List.of(), aMais);
		final List<Aprendizado.Item> golpes = especie == null ? List.of() : Aprendizado.get().porNivel(especie.numero()).stream()
				.filter(g -> g.nivel() > antes && g.nivel() <= individuo.nivel()).toList();
		for (Aprendizado.Item novo : golpes) {
			final List<String> escolhidos = EquiparGolpes.escolhidos(especie, individuo);
			if (escolhidos.isEmpty() || escolhidos.size() >= Individuo.VAGAS_GOLPES || escolhidos.contains(novo.id()))
				continue;
			escolhidos.add(novo.id());
			individuo.escolherGolpes(escolhidos);
		}
		return new Ganho(individuo.nivel(), golpes, aMais);
	}

	static Ganho ganhar(EquipeTreinador.Guardado g, long xp) {
		return ganhar(DadosGaletocraft.get().especie(g.especie()), g.individuo(), g.leva(), xp);
	}

	/** Igual, com o que ele leva: a Caneleira de Chumbo faz a XP render em dobro. O que entrou a mais conta em {@link Ganho#aMais}. */
	static Ganho ganhar(Especie especie, Individuo individuo, @Nullable ItemDeRinha leva, long xp) {
		if (leva != ItemDeRinha.CANELEIRA || !sobe(individuo))
			return ganhar(especie, individuo, xp);
		final long inteira = xp * Numeros.CANELEIRA_XP;
		final Ganho g = ganhar(especie, individuo, inteira);
		return new Ganho(g.subiuPara(), g.golpes(), g.aMais() + inteira - xp);
	}

	// ---------------------------------------------------------------- fora da Rinha

	/**
	 * Dá XP a um galeto do jogador fora da Rinha, com tudo o que vem junto: ele sobe de nível, aprende golpes, a equipe é
	 * gravada e o jogador é avisado no chat.
	 */
	public static void dar(ServerPlayer jogador, UUID galeto, long xp) {
		final EquipeTreinador.Guardado g = EquipeTreinador.de(jogador).achar(galeto);
		if (g == null || xp <= 0 || !sobe(g.individuo()))
			return;
		final Avisos avisos = new Avisos();
		avisos.repartir(Textos.t("xp.ganhou", Apelidos.nome(g), xp), List.of(g), xp);
		avisos.gravar(jogador);
	}

	/** Ele comeu um Milho Dourado (um nível certo) ou uma Espiga (a XP dela, sem a Caneleira): sobe, aprende os golpes e o jogador fica sabendo. */
	public static void comeu(ServerPlayer jogador, EquipeTreinador.Guardado g, Trato trato) {
		final Especie especie = DadosGaletocraft.get().especie(g.especie());
		final Individuo ind = g.individuo();
		final int antes = ind.nivel();
		final Avisos avisos = new Avisos();
		if (trato == Trato.MILHO_DOURADO) {
			ind.definirNivel(antes + 1);
			avisos.contar(g, Textos.t("xp.milho_dourado", Apelidos.nome(g)), cresceu(especie, ind, antes, 0));
		} else
			avisos.contar(g, Textos.t("xp.ganhou", Apelidos.nome(g), trato.xp()), ganhar(especie, ind, trato.xp()));
		avisos.gravar(jogador);
	}

	/**
	 * Captura fora da Rinha: o primeiro do Bando conta como quem lutou e o resto assistiu; o recém-capturado não ganha. A
	 * conta usa o mais forte do Bando: um galeto fraco na frente não leva o bônus
	 * de azarão por uma captura sem luta.
	 */
	static void capturaNoMundo(ServerPlayer jogador, EquipeTreinador.Guardado novo, boolean especieNova) {
		final Especie especie = DadosGaletocraft.get().especie(novo.especie());
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(jogador).equipe().stream().filter(g -> !g.id().equals(novo.id())).toList();
		if (especie == null || bando.isEmpty())
			return;
		final PartilhaXp p = PartilhaXp.get();
		final int maior = maiorNivel(bando);
		final long captura = captura(especie, novo.individuo().nivel(), maior, especieNova);
		final long inteira = PartilhaXp.parte(captura, p.lutou()), metade = PartilhaXp.parte(captura, p.assistiu());
		final EquipeTreinador.Guardado primeiro = bando.get(0);
		final Avisos avisos = new Avisos();
		if (sobe(primeiro.individuo()))
			avisos.repartir(Textos.t(especieNova ? "xp.ganhou_especie_nova" : "xp.ganhou_captura", Apelidos.nome(primeiro), inteira),
					List.of(primeiro), inteira);
		avisos.repartir(Textos.t("xp.assistiu", metade), assistiram(jogador, List.of(primeiro.id(), novo.id())), metade);
		avisos.gravar(jogador);
	}

	/**
	 * O amigo que assistiu e gritou: o Bando inteiro dele leva a sua parte da vitória de {@code deQuem}, até o que valeria vencer um
	 * Caipira do nível do mais forte dele. Sem esse teto, um novato subiria seis níveis só por ver um trio de Mestre cair.
	 */
	static void amigo(ServerPlayer jogador, String deQuem, long vitoria) {
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(jogador).equipe();
		final long xp = Math.min(PartilhaXp.parte(vitoria, PartilhaXp.get().amigo()), daCartela(maiorNivel(bando)));
		final Avisos avisos = new Avisos();
		avisos.repartir(Textos.t("arquibancada.xp", deQuem, xp), bando.stream().filter(g -> sobe(g.individuo())).toList(), xp);
		avisos.gravar(jogador);
	}

	/**
	 * Quem ajudou a vencer um galeto que é de todos e não estava em campo quando ele caiu: a mesma XP de quem estava.
	 *
	 * @param lutaram os galetos que entraram em campo; o resto do Bando assistiu
	 */
	public static void ajudou(ServerPlayer jogador, Especie especie, int nivel, Collection<UUID> lutaram) {
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final List<EquipeTreinador.Guardado> foram = equipe.todos().stream().filter(g -> lutaram.contains(g.id())).toList();
		final PartilhaXp p = PartilhaXp.get();
		final long inteira = vitoria(especie, nivel, maiorNivel(foram.isEmpty() ? equipe.equipe() : foram));
		final long lutou = PartilhaXp.parte(inteira, p.lutou()), assistiu = PartilhaXp.parte(inteira, p.assistiu());
		final Avisos avisos = new Avisos();
		avisos.repartir(Textos.t("xp.lutou", lutou), foram.stream().filter(g -> sobe(g.individuo())).toList(), lutou);
		avisos.repartir(Textos.t("xp.assistiu", assistiu), assistiram(jogador, lutaram), assistiu);
		avisos.gravar(jogador);
	}

	/** Três em linha na cartela do terreiro: o Bando inteiro leva a XP de uma vitória, sem dividir. */
	public static void cartela(ServerPlayer jogador) {
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(jogador).equipe();
		final long xp = daCartela(maiorNivel(bando));
		final Avisos avisos = new Avisos();
		avisos.repartir(Textos.t("cartela.xp", xp), bando.stream().filter(g -> sobe(g.individuo())).toList(), xp);
		avisos.gravar(jogador);
	}

	/** A XP de tantos serviços para um galeto deste nível: trabalhar também é treino. */
	public static long doServico(int nivel, int quantos) {
		return PartilhaXp.parte(daCartela(nivel) * quantos, PartilhaXp.get().servico());
	}

	/**
	 * Quem trabalhou, na base ou ao lado, aprende com o que fez. Só quem sobe de nível vira notícia: o resto entra calado, para não encher a conversa.
	 *
	 * @param vezes 2 numa base com o dom das cavernas
	 */
	public static void trabalhou(ServerPlayer jogador, Map<UUID, Integer> servicos, int vezes) {
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final Avisos avisos = new Avisos();
		servicos.forEach((id, quantos) -> {
			final EquipeTreinador.Guardado g = equipe.achar(id);
			if (g != null && quantos > 0 && sobe(g.individuo()))
				avisos.somar(g, vezes * doServico(g.individuo().nivel(), quantos));
		});
		avisos.gravar(jogador);
	}

	/** O que contar ao jogador depois de repartir: quanto cada grupo ganhou, quem subiu e o que aprendeu. */
	private static final class Avisos {
		private record Subiu(Component nome, int nivel) {}

		private final List<Component> ganhos = new ArrayList<>(), aprenderam = new ArrayList<>();
		private final List<Subiu> subiram = new ArrayList<>();
		private boolean calado;

		void repartir(Component linha, List<EquipeTreinador.Guardado> quem, long xp) {
			if (quem.isEmpty() || xp <= 0)
				return;
			ganhos.add(linha);
			for (EquipeTreinador.Guardado g : quem) {
				final Ganho ganho = ganhar(g, xp);
				if (ganho.aMais() > 0)
					ganhos.add(Textos.t("xp.depressa", Apelidos.nome(g), ganho.aMais()));
				if (!ganho.subiu())
					continue;
				subiram.add(new Subiu(Apelidos.nome(g), ganho.subiuPara()));
				ganho.golpes().forEach(n -> aprenderam.add(Textos.t("xp.aprendeu", Apelidos.nome(g), n.nome())));
			}
		}

		/** Um ganho que já aconteceu, com a linha dele. */
		void contar(EquipeTreinador.Guardado g, Component linha, Ganho ganho) {
			ganhos.add(linha);
			if (!ganho.subiu())
				return;
			subiram.add(new Subiu(Apelidos.nome(g), ganho.subiuPara()));
			ganho.golpes().forEach(n -> aprenderam.add(Textos.t("xp.aprendeu", Apelidos.nome(g), n.nome())));
		}

		/** O mesmo, sem uma linha para a XP. */
		void somar(EquipeTreinador.Guardado g, long xp) {
			calado = true;
			final Ganho ganho = ganhar(g, xp);
			if (!ganho.subiu())
				return;
			subiram.add(new Subiu(Apelidos.nome(g), ganho.subiuPara()));
			ganho.golpes().forEach(n -> aprenderam.add(Textos.t("xp.aprendeu", Apelidos.nome(g), n.nome())));
		}

		void gravar(ServerPlayer jogador) {
			if (ganhos.isEmpty() && !calado)
				return;
			EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).copia());
			// subir de nível revela no Galetário os golpes que a espécie aprende até lá
			Descobertas.sincronizarBando(jogador);
			ganhos.forEach(l -> dizer(jogador, l, ChatFormatting.GOLD));
			if (subiram.isEmpty())
				return;
			dizer(jogador, quemSubiu(), ChatFormatting.YELLOW);
			aprenderam.forEach(l -> dizer(jogador, l, ChatFormatting.YELLOW));
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.0f);
		}

		/** Uma linha só para todos. O separador é um ponto no meio porque nome de guerra tem vírgula ("Taturico, o Teimoso"). */
		private Component quemSubiu() {
			if (subiram.size() == 1)
				return Textos.t("xp.subiu", subiram.get(0).nome(), subiram.get(0).nivel());
			final MutableComponent todos = Component.empty();
			for (Subiu s : subiram)
				todos.append(todos.getSiblings().isEmpty() ? "" : " · ").append(Textos.t("xp.nome_e_nivel", s.nome(), s.nivel()));
			return Textos.t("xp.subiram", todos);
		}

		private static void dizer(ServerPlayer jogador, Component linha, ChatFormatting cor) {
			jogador.displayClientMessage(linha.copy().withStyle(cor), false);
		}
	}
}
