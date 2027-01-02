package br.galetocraft.rinha;

import br.galetocraft.captura.Escolhido;
import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.estreia.Elenco;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.rival.Rivais;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.passagem.TendaEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Começo e fim das Rinhas: o treinador arremessa o primeiro galeto da equipe (tecla R) num galeto selvagem
 * na mira; o seu galeto surge diante do outro e a Rinha abre. O treinador fica parado e protegido até o fim. Depois dela,
 * com ele já solto, a {@link CenaFinal} toca até acabar ou até outra Rinha precisar do lugar.
 */
public final class GerenciadorRinhas {
	/** Alcance do arremesso do galeto. PROVISÓRIO (o banco não define). */
	public static final double ALCANCE_ARREMESSO = 20.0;
	/** Galetos do treinador que entram na Rinha (formato oficial 3v3). */
	public static final int TAMANHO_EQUIPE_RINHA = 3;

	private static final Map<UUID, Rinha> RINHAS = new HashMap<>();
	/** A cena do fim da última Rinha de cada jogador, enquanto ela toca. */
	private static final Map<UUID, CenaFinal> CENAS = new HashMap<>();
	/** O que se tem a dizer a cada jogador quando a cena dele acabar. */
	private static final Map<UUID, List<Component>> DEPOIS = new HashMap<>();

	private GerenciadorRinhas() {}

	public static void registrar() {
		RedeRinha.registrar();
		Arquibancada.registrar();
		ServerPlayNetworking.registerGlobalReceiver(RedeRinha.Lancar.TIPO, (p, ctx) -> lancar(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(RedeRinha.Acao.TIPO, (p, ctx) -> {
			final Rinha r = RINHAS.get(ctx.player().getUUID());
			if (r == null)
				return;
			ctx.player().resetLastActionTime(); // o servidor que tira quem fica parado não conta botão de tela como se mexer
			r.acao(p);
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> new ArrayList<>(RINHAS.values()).forEach(GerenciadorRinhas::vigiar));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			CENAS.values().removeIf(c -> !c.tick());
			DEPOIS.entrySet().removeIf(e -> !CENAS.containsKey(e.getKey()) && dizerTudo(s.getPlayerList().getPlayer(e.getKey()), e.getValue()));
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> limparSobras());
		// LEAVE, e não o DISCONNECT da conexão: aquele roda na linha da rede, com o mundo andando ao mesmo tempo, e pode
		// chegar depois de o jogador ter sido salvo. Este é do servidor, antes de salvar, e vale também para fechar o mundo.
		ServerPlayerEvents.LEAVE.register(p -> {
			final Rinha r = RINHAS.get(p.getUUID());
			if (r != null)
				r.encerrar(null, EventosRinha.Fim.INTERROMPIDA);
			if (CENAS.get(p.getUUID()) instanceof CenaFinal c)
				c.aoSair();
			encerrarCenas(c -> c.de(p));
			SEM_PENA.remove(p.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			// antes de o mundo ser gravado: o prêmio de quem já venceu sai, a arena se desmonta e o amigo desce do feno
			for (Rinha r : List.copyOf(RINHAS.values()))
				r.encerrar(null, EventosRinha.Fim.INTERROMPIDA);
			CENAS.values().forEach(CenaFinal::aoSair);
			encerrarCenas(c -> true);
		});
		// peças da arena e galinhas da Torcida que sobraram de uma Rinha interrompida (servidor fechado no meio) vão
		// embora. Nunca na hora do carregamento: no servidor, execute() roda na mesma hora e apagar uma entidade no meio
		// do carregamento mexe na lista que o mundo está percorrendo (derrubou o servidor em 07/12). Vão para uma fila
		// esvaziada no fim do tick.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, mundo) -> {
			if (e.getTags().contains(ArenaTerreiro.MARCA) && !ArenaTerreiro.ativa(e)
					|| e.getTags().contains(Plateia.MARCA) && !Plateia.ativa(e.getUUID()))
				SOBRAS.add(e);
		});
		// o treinador não leva dano durante a Rinha
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, fonte, qtd) -> !(e instanceof ServerPlayer p && emRinha(p)));
	}

	/** Sobras de Rinhas interrompidas, apagadas no fim do tick (fora de qualquer percurso das entidades). */
	private static final java.util.List<net.minecraft.world.entity.Entity> SOBRAS = new ArrayList<>();

	private static void limparSobras() {
		if (SOBRAS.isEmpty())
			return;
		final var lista = new ArrayList<>(SOBRAS);
		SOBRAS.clear();
		for (var e : lista)
			if (e.isAlive() && !(e.getTags().contains(ArenaTerreiro.MARCA) ? ArenaTerreiro.ativa(e) : Plateia.ativa(e.getUUID())))
				e.discard();
	}

	public static boolean emRinha(ServerPlayer p) {
		return RINHAS.containsKey(p.getUUID());
	}

	/** Quem está em campo agora: os dois galetos no mundo e a identidade do que é do jogador. */
	public record EmCampo(GaloEntity meu, GaloEntity dele, UUID guardado) {}

	/** Para quem assiste e quer comentar: quem este jogador tem em campo (null = não está em Rinha). */
	public static EmCampo emCampo(ServerPlayer p) {
		final Rinha r = RINHAS.get(p.getUUID());
		return r == null || r.entMeu == null || r.entAdv == null ? null
				: new EmCampo(r.entMeu, r.entAdv, r.meu().guardado == null ? null : r.meu().guardado.id());
	}

	/** Os galetos deste jogador que estão na Rinha dele: os que lutam e o resto do Bando, no feno (vazio = não está em Rinha). */
	public static java.util.Set<UUID> levados(ServerPlayer p) {
		final java.util.Set<UUID> ids = new java.util.HashSet<>();
		if (emRinha(p) || emCena(p))
			EquipeTreinador.de(p).equipe().forEach(g -> ids.add(g.id()));
		final Rinha r = RINHAS.get(p.getUUID());
		if (r != null)
			r.meus.stream().filter(c -> c.guardado != null).forEach(c -> ids.add(c.guardado.id()));
		return ids;
	}

	/** A arquibancada da Rinha em andamento de que esta entidade faz parte, ou null. */
	static Arquibancada arquibancadaDe(Entity e) {
		for (Rinha r : RINHAS.values())
			if (r.mundo == e.level() && r.plateiaMinha.arquibancada.tem(e) || r.plateiaAdv != null && r.plateiaAdv.tem(e))
				return r.plateiaMinha.arquibancada;
		return null;
	}

	static void remover(ServerPlayer p) {
		RINHAS.remove(p.getUUID());
	}

	/** A Rinha deste jogador acabou com alguém caído: a cena do fim começa, com ele já solto. */
	static void comecarCena(ServerPlayer jogador, CenaFinal cena) {
		CENAS.put(jogador.getUUID(), cena);
	}

	/** O fim da última Rinha deste jogador ainda está na tela do mundo? */
	public static boolean emCena(ServerPlayer p) {
		return CENAS.containsKey(p.getUUID());
	}

	/**
	 * Uma linha na conversa, que espera a cena do fim acabar: a primeira vitória contra um Mestre traz pluma, Pena e cadeira
	 * de uma vez, e tantas linhas juntas tapariam o galeto que comemora.
	 */
	public static void dizer(ServerPlayer p, Component linha) {
		if (emCena(p))
			DEPOIS.computeIfAbsent(p.getUUID(), id -> new ArrayList<>()).add(linha);
		else
			p.displayClientMessage(linha, false);
	}

	private static boolean dizerTudo(@Nullable ServerPlayer p, List<Component> linhas) {
		if (p != null)
			linhas.forEach(l -> p.displayClientMessage(l, false));
		return true;
	}

	/** A Torcida desta pessoa sobe por causa de um amigo que luta ao lado. Fora de uma Rinha, nada acontece. */
	public static void torcerPor(UUID quem, int pontos, Function<ServerPlayer, String> motivo) {
		if (RINHAS.get(quem) instanceof Rinha r && r.venceu == null)
			r.empurrar(pontos, motivo.apply(r.jogador));
	}

	/** A cena do fim de uma Rinha contra esta pessoa ainda toca? Até ela acabar, o galeto que lutou por ela está na arena. */
	public static boolean emCenaCom(net.minecraft.world.entity.Entity pessoa) {
		return CENAS.values().stream().anyMatch(c -> c.com(pessoa));
	}

	// ---- a última Pena (CenaFinal) ----

	private static @Nullable CenaFinal cenaDe(GaloEntity tonto) {
		return CENAS.values().stream().filter(c -> c.espera(tonto)).findFirst().orElse(null);
	}

	/** Foi este jogador que venceu este galeto tonto? Só ele tem a última Pena. */
	public static boolean ultimaPenaDe(GaloEntity tonto, ServerPlayer jogador) {
		return cenaDe(tonto) instanceof CenaFinal c && c.de(jogador);
	}

	/** A última Pena pega este galeto com certeza? */
	public static boolean ultimaPenaCerta(GaloEntity tonto) {
		return cenaDe(tonto) instanceof CenaFinal c && c.penaCerta();
	}

	/** A última Pena já deu o que tinha de dar. */
	public static void fimDaUltimaPena(GaloEntity tonto, boolean pegou) {
		if (cenaDe(tonto) instanceof CenaFinal c)
			c.fimDaUltimaPena(pegou);
	}

	private static void encerrarCenas(java.util.function.Predicate<CenaFinal> quais) {
		CENAS.values().removeIf(c -> {
			if (!quais.test(c))
				return false;
			c.encerrar();
			return true;
		});
	}

	/** Mantém o treinador parado e encerra a Rinha se algo sumir (galeto morto por fora, jogador morto...). */
	private static void vigiar(Rinha r) {
		if (r.encerrada())
			return;
		r.tick();
		if (r.encerrada())
			return;
		if (!r.finalizando() && (!r.jogador.isAlive() || r.jogador.level() != r.mundo || !r.entAdv.isAlive() || r.entMeu == null || !r.entMeu.isAlive()
				|| r.turma != null && r.turma.falta())) {
			r.encerrar(r.t("rinha.fim.interrompida"), EventosRinha.Fim.INTERROMPIDA);
			return;
		}
		if (r.jogador.level() == r.mundo)
			segurar(r);
	}

	/**
	 * O treinador fica parado onde está. Quem lançou o galeto no meio de um pulo termina de cair primeiro, e quem está num
	 * barco ou carrinho fica com ele. A queda não se acumula: parado no ar, ele chegaria ao fim da Rinha com metros de queda.
	 */
	private static void segurar(Rinha r) {
		final ServerPlayer p = r.jogador;
		p.resetFallDistance();
		if (p.isPassenger() || !r.pousou) {
			if (p.getVehicle() != null)
				p.getVehicle().setDeltaMovement(Vec3.ZERO);
			else if (p.isFallFlying())
				p.stopFallFlying();
			final boolean caindo = !r.pousou && p.getY() < r.posJogador.y;
			r.posJogador = p.position();
			r.pousou = apoiado(p);
			if (caindo && r.pousou) // lá do alto ele mirava o chão
				virarCamera(p, r.entMeu, r.entAdv);
		} else if (p.position().distanceToSqr(r.posJogador) > 0.04)
			p.teleportTo(r.posJogador.x, r.posJogador.y, r.posJogador.z);
	}

	/**
	 * De pé em alguma coisa, na água, numa escada ou voando no criativo. O "no chão" do jogo não serve aqui: o servidor
	 * adianta a queda e já responde que sim um tick antes de o jogador chegar, e ele ficaria preso a um palmo do chão.
	 */
	private static boolean apoiado(ServerPlayer p) {
		return p.isInLiquid() || p.onClimbable() || p.getAbilities().flying
				|| !p.level().noCollision(p, p.getBoundingBox().deflate(0.001, 0, 0.001).move(0, -0.02, 0));
	}

	static void lancar(ServerPlayer jogador) {
		if (jogador.isSpectator() || !jogador.isAlive()) // a tecla também chega de quem só espia
			return;
		final Rinha luta = RINHAS.get(jogador.getUUID());
		if (luta != null && !luta.pular())
			return;
		if (CENAS.get(jogador.getUUID()) instanceof CenaFinal c) {
			// quem pulou as mensagens ainda não viu que o vencido ficou tonto: a última Pena é escolha dele, com outro toque
			if (luta == null || !c.temChance())
				c.pular();
			return;
		}
		if (luta != null)
			return;
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		if (equipe.equipe().isEmpty()) {
			aviso(jogador, "rinha.aviso.bando_vazio");
			return;
		}
		final GaloEntity alvo = CapturaPena.alvoQuaseNaMira(jogador, ALCANCE_ARREMESSO, Rivais::naMira);
		if (alvo == null) { // ninguém para desafiar: o galeto sai para o mundo, ou volta de lá
			br.galetocraft.casa.ColoEMontaria.lancar(jogador);
			return;
		}
		if (Rivais.barrarRinha(jogador, alvo) || Estreia.lancarContra(jogador, alvo) || br.galetocraft.chefe.ChefesNoMundo.lancarContra(jogador, alvo) || lendaSemPena(jogador, alvo))
			return;
		desafiar(jogador, alvo);
	}

	/** Quem já foi avisado de que está sem Pena diante de uma Lenda, e a hora do mundo até a qual isso vale. */
	private static final Map<UUID, Long> SEM_PENA = new HashMap<>();
	private static final int LEMBRA_DO_AVISO = 600;

	/** Vencer uma Lenda sem ter Pena é ficar sem ela: o primeiro lançamento avisa, e o segundo vale. */
	private static boolean lendaSemPena(ServerPlayer jogador, GaloEntity alvo) {
		final long agora = jogador.level().getGameTime();
		if (!Regras.lendario(alvo.dadosEspecie().raridade()) || CapturaPena.temPena(jogador) || SEM_PENA.getOrDefault(jogador.getUUID(), 0L) > agora)
			return false;
		SEM_PENA.put(jogador.getUUID(), agora + LEMBRA_DO_AVISO);
		jogador.sendSystemMessage(Textos.t("captura.lenda.sem_pena").withStyle(ChatFormatting.GOLD));
		return true;
	}

	/**
	 * A Rinha da estreia (ideia 1), contra o mais atrevido dos três Caipiras. Os outros assistem de dentro da cerca, na beira
	 * da roda. Devolve false se não deu para começar.
	 */
	public static boolean estrear(ServerPlayer jogador, GaloEntity atrevido, List<GaloEntity> outros) {
		if (emRinha(jogador) || !desafiar(jogador, atrevido))
			return false;
		final ArenaTerreiro arena = RINHAS.get(jogador.getUUID()).arena;
		for (int i = 0; i < outros.size(); i++) {
			final GaloEntity g = outros.get(i);
			final Vec3 v = arena.beira(i);
			g.setNoAi(true);
			if (v != null)
				g.snapTo(v.x, v.y, v.z, 0, 0);
			virar(g, arena.centro());
		}
		return true;
	}

	/** Do galeto do mato ao lançado: quanto mais perto de quem lança e, contando a largura do primeiro, quanto para o lado. */
	private static final double ATRAS = 1.4, AO_LADO = 2.4;
	/** Mais largo que isto, o galeto precisa de mais espaço que os outros para não lutar encostado. */
	private static final double GRANDE = 1.65;
	/** Até onde a cabeça pode ir à frente do corpo, em blocos, sem encostar em quem luta com ele na distância de sempre. */
	private static final double PESCOCO = 1.6;
	/** Desnível em que a luta ainda se vê bem, e o máximo que a arena aceita (ArenaTerreiro.chao). */
	private static final double[] DEGRAUS = { 1.1, 2.2 };
	/** No mato, os passos que quem lança pode dar para uma árvore sair da frente (menos que zero = para a esquerda). */
	private static final double[] DESVIOS = { 0, 0.8, 1.5, -0.8, -1.5, 2.2, 3, -2.2, -3 };
	/** Quanto de um galeto tem de aparecer para ele não estar atrás de nada (um pé no barranco ainda passa), e o mínimo do outro. */
	private static final double INTEIRO = 0.9, PEDACO = 0.6;

	/**
	 * Onde pousa o galeto lançado contra quem está em {@code destino}: à esquerda dele, do lado do cartão na tela (escolha do
	 * dono, 24/12/2026), e um pouco mais perto de quem lança.
	 */
	public static Vec3 pouso(Vec3 deOnde, Vec3 destino, double largura) {
		return pouso(deOnde, destino, ATRAS, largura / 2 + AO_LADO);
	}

	private static Vec3 pouso(Vec3 deOnde, Vec3 destino, double atras, double esquerda) {
		final Vec3 dir = new Vec3(deOnde.x - destino.x, 0, deOnde.z - destino.z).normalize();
		return destino.add(dir.scale(atras)).add(new Vec3(-dir.z, 0, dir.x).scale(esquerda));
	}

	/** Onde pousa o galeto lançado e onde fica quem lançou. */
	private record Lugares(Vec3 galeto, Vec3 jogador) {}

	/**
	 * O mesmo, onde ele cabe de pé e à vista. Com parede, água ou barranco à esquerda, mais perto do outro, mais para trás ou a
	 * meio caminho, um passo só para o lado: de quem lança, continua à esquerda. Se nem isso cabe, à direita; e num túnel, na
	 * frente do outro. Null se não cabe em lugar nenhum (cercado de água).
	 * <p>
	 * Quem lança se ajeita para ver os dois: de perto demais, recua até o rosto de um galeto alto sair de trás do cartão; com uma
	 * árvore na frente de um deles, dá uns passos para o lado; e, se o galeto dele taparia o outro, chega um passo para a direita.
	 */
	private static @Nullable Lugares pouso(ServerPlayer jogador, GaloEntity alvo, EntityDimensions corpo, double pescoco) {
		final Vec3 destino = alvo.position(), aqui = jogador.position(), tras = aqui.subtract(destino).multiply(1, 0, 1).normalize();
		final double lado = alvo.getBbWidth() / 2 + AO_LADO + 0.65 * Math.max(0, corpo.width() - GRANDE) + pescoco, olho = jogador.getEyeHeight(), daqui = aqui.subtract(destino).horizontalDistance();
		final double boa = Math.min(8.5, 5 * Math.max(0.9 * corpo.height() - olho + ATRAS / 5, 0.9 * alvo.getBbHeight() - olho));
		for (Vec3 pes : List.of(passo(jogador, aqui, tras, boa - daqui, destino), aqui)) {
			final double longe = pes.subtract(destino).horizontalDistance(), atras = Math.min(2 * ATRAS, 0.6 * longe);
			final double[][] esquerda = { { ATRAS, lado }, { ATRAS, 0.7 * lado }, { atras, lado }, { atras, 0.7 * lado }, { longe / 2, 0.6 * lado },
					{ longe / 2, 0.5 * lado }, { longe / 2, 0.35 * lado }, { longe / 2, 0.25 * lado } };
			// com as asas ele ocupa o dobro da caixa: só mais para o lado que isto não tapa o outro
			final double[][] semTapar = Arrays.stream(esquerda).filter(l -> l[1] > corpo.width() + 0.06 * (longe - l[0])).toArray(double[][]::new);
			final Vec3 direita = new Vec3(tras.z, 0, -tras.x);
			if (semNadaNaFrente(jogador, alvo, pes, direita, semTapar, corpo) instanceof Lugares achado)
				return achado;
			final List<Vec3> deOnde = List.of(pes, passo(jogador, pes, direita, 1.5, destino));
			for (double degrau : DEGRAUS) {
				for (Vec3 de : deOnde)
					for (double[] l : semTapar)
						if (cabe(jogador, de, destino, l, degrau, corpo) instanceof Lugares achado)
							return achado;
				for (double[] l : esquerda)
					for (Vec3 de : deOnde)
						if (cabe(jogador, de, destino, l, degrau, corpo) instanceof Lugares achado)
							return achado;
			}
		}
		for (double degrau : DEGRAUS)
			for (double[] l : new double[][] { { ATRAS, -lado }, { Math.min(2 * ATRAS, 0.6 * daqui), -lado }, { daqui / 2, 0 } })
				if (cabe(jogador, aqui, destino, l, degrau, corpo) instanceof Lugares achado)
					return achado;
		return null;
	}

	/**
	 * O primeiro destes lugares de onde os dois aparecem inteiros, nem que quem lança precise dar uns passos para o lado. No mato
	 * fechado, onde não há nenhum, o de onde se vê mais. Null se o galeto não cabe em nenhum, ou se de lá mal se veria o outro.
	 */
	private static @Nullable Lugares semNadaNaFrente(ServerPlayer jogador, GaloEntity alvo, Vec3 pes, Vec3 direita, double[][] lugares, EntityDimensions corpo) {
		Lugares melhor = null;
		double visto = 0;
		for (double desvio : DESVIOS) {
			final Vec3 de = desvio == 0 ? pes : anda(jogador, pes, direita.scale(Math.signum(desvio)), Math.abs(desvio));
			final double dele = de == null ? 0 : aparece(jogador, de, alvo.position(), alvo.getDimensions(alvo.getPose()));
			if (dele < PEDACO)
				continue;
			for (double[] l : lugares)
				if (cabe(jogador, de, alvo.position(), l, DEGRAUS[0], corpo) instanceof Lugares achado) {
					final double quanto = Math.min(dele, aparece(jogador, de, achado.galeto(), corpo));
					if (quanto >= INTEIRO)
						return achado;
					if (quanto > visto) {
						visto = quanto;
						melhor = achado;
					}
				}
		}
		return melhor;
	}

	/** Este lugar (quanto mais perto de quem lança, quanto para a esquerda), se o galeto cabe ali e se vê. */
	private static @Nullable Lugares cabe(ServerPlayer jogador, Vec3 pes, Vec3 destino, double[] lugar, double degrau, EntityDimensions corpo) {
		final Vec3 olho = pes.add(0, jogador.getEyeHeight(), 0);
		final boolean mar = !Double.isNaN(ArenaTerreiro.conves(jogador.level(), destino));
		final Vec3 v = chaoFirme((ServerLevel) jogador.level(), pouso(olho, destino, lugar[0], lugar[1]), degrau, corpo, mar);
		return v != null && seVe(jogador, olho, v) && seVe(jogador, destino.add(0, 0.9, 0), v) ? new Lugares(v, pes) : null;
	}

	/** Quanto mais longe do outro este precisa ficar para não lutar com a cabeça em cima dele: a do Nidhárok vai quase quatro blocos à frente. */
	static double pescoco(String especie, double tamanho) {
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie));
		return Math.max(0, br.galetocraft.dados.Efeitos.get().bico(especie)[1] * br.galetocraft.registro.ModEntidades.alturaDoDesenho(tipo) * tamanho - PESCOCO);
	}

	private static double pescoco(Combatente c) {
		return pescoco(c.especie.id(), c.tamanho);
	}

	private static EntityDimensions corpo(Combatente c) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(c.especie.id())).getDimensions().scale(c.tamanho);
	}

	/** O maior passo do jogador daqui para lá (até tantos blocos) de onde ainda se vê o outro. Aqui mesmo, se não há. */
	private static Vec3 passo(ServerPlayer jogador, Vec3 aqui, Vec3 rumo, double ate, Vec3 destino) {
		for (double d = ate; d > 0.5; d -= 0.3)
			if (anda(jogador, aqui, rumo, d) instanceof Vec3 v && seVe(jogador, v.add(0, jogador.getEyeHeight(), 0), destino))
				return v;
		return aqui;
	}

	/** O jogador anda tantos blocos daqui para lá, em chão firme e à vista. Null se não dá. */
	private static @Nullable Vec3 anda(ServerPlayer jogador, Vec3 aqui, Vec3 rumo, double quanto) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		if (jogador.isPassenger() || jogador.isInLiquid() || !apoiado(jogador))
			return null;
		final Vec3 v = chaoFirme(mundo, aqui.add(rumo.scale(quanto)), DEGRAUS[0], jogador.getDimensions(Pose.STANDING));
		return v != null && seVe(jogador, aqui.add(0, jogador.getEyeHeight(), 0), v) && !EntityType.PLAYER.isBlockDangerous(mundo.getBlockState(BlockPos.containing(v)))
				&& !EntityType.PLAYER.isBlockDangerous(mundo.getBlockState(BlockPos.containing(v).below())) ? v : null;
	}

	/** O companheiro do desafiado espera a vez um passo atrás dele, cada um de um lado. Se não há chão ali, fica onde está. */
	private static void esperarAtras(ServerLevel mundo, GaloEntity meu, GaloEntity alvo, GaloEntity quem, int vez) {
		final Vec3 tras = alvo.position().subtract(meu.position()).multiply(1, 0, 1).normalize(), lado = new Vec3(-tras.z, 0, tras.x).scale(vez % 2 == 0 ? 1 : -1);
		final EntityDimensions corpo = quem.getDimensions(Pose.STANDING);
		for (double longe : new double[] { 2.4, 1.8, 3.2 }) {
			final Vec3 v = chaoFirme(mundo, alvo.position().add(tras.scale(longe)).add(lado.scale(1.1 + corpo.width() / 2)), DEGRAUS[0], corpo, alvo.isInWater());
			if (v != null) {
				quem.setPos(v);
				return;
			}
		}
	}

	/** Onde cada um fica numa Rinha marcada: os dois galetos, quem comanda o adversário e o jogador. */
	private record Marcada(Vec3 meu, Vec3 adv, Vec3 atras, Vec3 jogador) {}

	/**
	 * A arena fica à esquerda da linha até o adversário, para quem comanda lá assistir de lado sem tapar a briga, e o jogador dá
	 * uns passos à direita: o galeto dele aparece inteiro entre o cartão e o painel, sem tapar o outro. Quando o passo inteiro não
	 * cabe ou poria alguma coisa na frente dos dois (o espantalho, para quem clicou de perto), ele anda menos e a arena vai o resto.
	 */
	private static Marcada marcar(ServerPlayer jogador, Desafio desafio, Vec3 dir, double passo, EntityDimensions meu, EntityDimensions adv, double pescoco) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Vec3 aqui = jogador.position(), lado = new Vec3(-dir.z, 0, dir.x), comando = dir.scale(2.4).add(lado.scale(-0.4));
		final double folga = Math.max(0, (meu.width() + adv.width()) / 2 - 0.9 * GRANDE) + pescoco;
		final Vec3 pMeu = chao(mundo, aqui.add(dir.scale(2.4)).add(lado.scale(-3.2))), pAdv = chao(mundo, aqui.add(dir.scale(5.4 + folga)).add(lado.scale(-3.6)));
		// primeiro, sem nada na frente dos dois; em chão torto, basta ver o peito; por fim, sem chão bom à esquerda, a arena não anda
		for (int vez = 0; vez < 3; vez++) {
			final boolean inteiro = vez == 0, presa = vez == 2 || desafio.tipo == Desafio.Tipo.NOITE; // a da Noite é em volta do fogo
			for (double d = passo; d > -0.1; d -= 0.3) {
				final Vec3 v = d < 0.5 ? aqui : anda(jogador, aqui, lado, d);
				if (v == null)
					continue;
				final Vec3 resto = lado.scale(v.subtract(aqui).horizontalDistance() - passo);
				final Vec3 m = presa ? pMeu : chaoFirme(mundo, pMeu.add(resto), DEGRAUS[0], meu), a = presa ? pAdv : chaoFirme(mundo, pAdv.add(resto), DEGRAUS[0], adv);
				if (m == null || a == null || !aVista(jogador, v, m, meu, inteiro) || !aVista(jogador, v, a, adv, inteiro))
					continue;
				final Vec3 atras = presa || desafio.npc == null ? chao(mundo, a.add(comando)) : chaoFirme(mundo, a.add(comando), DEGRAUS[1], desafio.npc.getDimensions(Pose.STANDING));
				if (atras != null)
					return new Marcada(m, a, atras, v);
			}
		}
		return new Marcada(pMeu, pAdv, chao(mundo, pAdv.add(comando)), aqui);
	}

	/** Dali se vê este galeto? Inteiro, ou só o peito. */
	private static boolean aVista(ServerPlayer jogador, Vec3 deOnde, Vec3 galeto, EntityDimensions corpo, boolean inteiro) {
		return seVe(jogador, deOnde.add(0, jogador.getEyeHeight(), 0), galeto) && (!inteiro || aparece(jogador, deOnde, galeto, corpo) == 1);
	}

	/** Quanto deste galeto se vê dali, de 0 a 1: do pé à crista e de uma asa à outra (elas passam um pouco da caixa). */
	static double aparece(ServerPlayer jogador, Vec3 deOnde, Vec3 galeto, EntityDimensions corpo) {
		final Vec3 olho = deOnde.add(0, jogador.getEyeHeight(), 0), ate = galeto.subtract(olho).multiply(1, 0, 1).normalize();
		final Vec3 asa = new Vec3(-ate.z, 0, ate.x).scale(0.8 * corpo.width());
		// a barraca da feira é entidade: tapa a luta como uma árvore, e o raio que procura blocos passa por ela
		final List<AABB> barracas = jogador.level().getEntitiesOfClass(TendaEntity.class, new AABB(olho, galeto).inflate(2), TendaEntity::barraca).stream()
				.map(t -> t.getBoundingBox().expandTowards(0, 1.2, 0)).toList();
		int pontos = 0, vistos = 0;
		for (double alto = 0.2; alto < 0.95 * corpo.height(); alto += 0.35)
			for (double l = -1; l <= 1; l += 0.5) {
				pontos++;
				final Vec3 ponto = galeto.add(asa.scale(l)).add(0, alto, 0);
				if (seVe(jogador, olho, ponto.subtract(0, 0.9, 0)) && barracas.stream().noneMatch(b -> b.clip(olho, ponto).isPresent()))
					vistos++;
			}
		return pontos == 0 ? 1 : (double) vistos / pontos;
	}

	/** O chão mais perto da altura deste ponto, até tantos blocos acima ou abaixo, em que este corpo cabe fora da água. Null se não há. */
	private static Vec3 chaoFirme(ServerLevel mundo, Vec3 ponto, double degrau, EntityDimensions corpo) {
		return chaoFirme(mundo, ponto, degrau, corpo, false);
	}

	/** O mesmo; com {@code mar}, também serve a água funda: a luta é em cima de uma jangada ({@link ArenaTerreiro#conves}). */
	private static Vec3 chaoFirme(ServerLevel mundo, Vec3 ponto, double degrau, EntityDimensions corpo, boolean mar) {
		if (mar) {
			final Vec3 v = new Vec3(ponto.x, ArenaTerreiro.conves(mundo, ponto), ponto.z);
			if (Math.abs(v.y - ponto.y) <= degrau && mundo.getWorldBorder().isWithinBounds(BlockPos.containing(v)) && mundo.noCollision(corpo.makeBoundingBox(v)))
				return v;
		}
		Vec3 melhor = null;
		for (int dy = 2; dy >= -3; dy--) {
			final BlockPos pes = BlockPos.containing(ponto.x, ponto.y + dy, ponto.z);
			final double altura = mundo.getBlockFloorHeight(pes);
			final Vec3 v = new Vec3(ponto.x, pes.getY() + altura, ponto.z);
			final double longe = Math.abs(v.y - ponto.y);
			if (DismountHelper.isBlockFloorValid(altura) && longe <= degrau && (melhor == null || longe < Math.abs(melhor.y - ponto.y))
					&& mundo.isPositionEntityTicking(pes) && mundo.getWorldBorder().isWithinBounds(pes) && mundo.getFluidState(pes).isEmpty()
					&& !mundo.getBlockState(pes.below()).is(BlockTags.FENCES) && !mundo.getBlockState(pes.below()).is(BlockTags.WALLS)
					&& mundo.noCollision(corpo.makeBoundingBox(v).deflate(0.05).move(0, 0.06, 0)))
				melhor = v;
		}
		return melhor;
	}

	/** Deste ponto se vê quem está de pé ali? */
	private static boolean seVe(ServerPlayer jogador, Vec3 deOnde, Vec3 pes) {
		return jogador.level().clip(new ClipContext(deOnde, pes.add(0, 0.9, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, jogador)).getType() == HitResult.Type.MISS;
	}

	/** O escolhido voa da mão até ali e a Rinha contra este galeto começa. */
	private static boolean desafiar(ServerPlayer jogador, GaloEntity alvo) {
		br.galetocraft.evolucao.Evolucao.apressar(jogador);
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final Especie espAlvo = alvo.dadosEspecie();
		if (espAlvo == null)
			return false;

		// até 3 galetos da equipe, o escolhido na frente, com o Vigor que cada um trouxe da última luta; quem dorme de cansaço fica de fora
		final List<Combatente> meus = combatentes(Escolhido.time(jogador).stream().filter(g -> !Saude.dorme(jogador, g.id())).toList(), 0, TAMANHO_EQUIPE_RINHA);
		if (meus.isEmpty()) {
			jogador.displayClientMessage(Textos.t("cura.todos_dormem", Math.max(1, (Saude.acordaEm(jogador) + 19) / 20)).withStyle(ChatFormatting.YELLOW), true);
			return false;
		}
		meus.forEach(c -> c.cansado(Saude.agora(jogador, c.guardado.id())));
		alvo.pousar();
		final List<GaloEntity> companheiros = br.galetocraft.spawn.TurmasDoMato.entramCom(jogador, alvo, meus.size());
		final Combatente adv = new Combatente(espAlvo, alvo.individuo(), null).comApelido(Rivais.apelidoDe(alvo));
		if (alvo.folego() < 100)
			adv.cansado(alvo.folego()); // acabou de brigar com outro galeto
		if (alvo.papel() == Papel.ESTREIA) {
			adv.hp = (int) Math.ceil(adv.hpMax * Elenco.get().vigor()); // veio de longe
			adv.forca = Elenco.get().forca();
		}

		final Vec3 saida = br.galetocraft.casa.ColoEMontaria.antesDaRinha(jogador, meus.get(0).guardado);
		Arquibancada.levantar(jogador);
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final double conves = alvo.isInWater() ? ArenaTerreiro.conves(mundo, alvo.position()) : Double.NaN;
		if (!Double.isNaN(conves))
			alvo.setPos(alvo.getX(), conves, alvo.getZ());
		final Vec3 destino = alvo.position();
		Lugares achado = null;
		for (EntityDimensions corpo : List.of(corpo(meus.get(0)), PEQUENO))
			if (achado == null)
				achado = pouso(jogador, alvo, corpo, pescoco(meus.get(0)) + pescoco(adv));
		final Vec3 pouso = achado == null ? pouso(jogador.getEyePosition(), destino, alvo.getBbWidth()) : achado.galeto();
		if (achado != null && !achado.jogador().equals(jogador.position()))
			jogador.teleportTo(achado.jogador().x, achado.jogador().y, achado.jogador().z);
		final Vec3 mao = jogador.getEyePosition().add(jogador.getViewVector(1f).scale(0.5)).subtract(0, 0.3, 0);
		mundo.playSound(null, jogador.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 1.0f, 0.8f);

		final GaloEntity meu = criarEntidade(mundo, meus.get(0), saida == null ? pouso : saida, destino);
		if (meu == null)
			return false;
		meu.setPos(pouso);
		// arremesso: as penas que ele solta no caminho, da frente da mão (coladas na vista, tapariam a luta) até onde pousou
		final List<Integer> cores = meu.clipes().penas();
		for (int i = 4; i <= 16; i++) {
			final double t = i / 16.0;
			final Vec3 p = mao.lerp(pouso.add(0, 0.6, 0), t).add(0, Math.sin(Math.PI * t) * 1.6, 0);
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.02);
		}
		encerrarCenas(c -> c.de(jogador) || c.perto(mundo, destino));
		alvo.definirEmRinha(true);
		olharUmParaOOutro(meu, alvo);
		jogador.stopUsingItem();
		virarCamera(jogador, meu, alvo);

		final List<Combatente> advs = new ArrayList<>(List.of(adv));
		final TurmaNaRinha turma = companheiros.isEmpty() ? null : new TurmaNaRinha();
		if (turma != null)
			turma.entra(adv, alvo);
		for (GaloEntity g : companheiros) {
			g.pousar();
			esperarAtras(mundo, meu, alvo, g, advs.size());
			final Combatente c = new Combatente(g.dadosEspecie(), g.individuo(), null).comApelido(Rivais.apelidoDe(g));
			if (g.folego() < 100)
				c.cansado(g.folego());
			advs.add(c);
			turma.entra(c, g);
			virar(g, meu.position());
		}
		final Rinha r = new Rinha(jogador, meus, advs, meu, alvo, turma, Chefes.doMato(alvo));
		RINHAS.put(jogador.getUUID(), r);
		if (jogador.isInWater() && !jogador.isPassenger() && !jogador.getAbilities().flying)
			r.arena.barrica(jogador);
		br.galetocraft.casa.ColoEMontaria.pularParaArena(meu, saida);
		PenaDourada.naAbertura(meu, alvo);
		GaletocraftMod.LOGGER.debug("Rinha: {} x {}", meus.get(0).nome(), adv.nome());
		return true;
	}

	/** Um galeto grande numa gruta baixa: ao menos o peito dele cabe. */
	private static final EntityDimensions PEQUENO = EntityDimensions.scalable(0.9f, 1.6f);

	/** O treinador olha para o meio da luta: o galeto dele fica à esquerda e o outro à direita, cada um do lado do seu cartão. */
	static void virarCamera(ServerPlayer jogador, GaloEntity meu, GaloEntity alvo) {
		jogador.lookAt(EntityAnchorArgument.Anchor.EYES, meu.position().lerp(alvo.position(), 0.5).add(0, 0.9, 0));
	}

	/** Os primeiros galetos desta lista, até quantos couberem, prontos para lutar; com nível fixo, são cópias naquele nível. */
	private static List<Combatente> combatentes(List<EquipeTreinador.Guardado> galetos, int nivelFixo, int cabem) {
		final List<Combatente> l = new ArrayList<>();
		for (EquipeTreinador.Guardado g : galetos) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e == null || l.size() >= cabem)
				continue;
			l.add(new Combatente(e, noNivel(g.individuo(), nivelFixo), g));
		}
		return l;
	}

	/** Os que o adversário empresta: não são de ninguém, e nada fica anotado neles. */
	private static List<Combatente> emprestados(Desafio desafio) {
		final List<Combatente> l = new ArrayList<>();
		for (EquipeTreinador.Guardado g : desafio.emprestados)
			if (DadosGaletocraft.get().especie(g.especie()) instanceof Especie e && l.size() < desafio.cabem)
				l.add(new Combatente(e, noNivel(g.individuo(), desafio.nivelFixo), null));
		return l;
	}

	private static br.galetocraft.galo.Individuo noNivel(br.galetocraft.galo.Individuo ind, int nivelFixo) {
		if (nivelFixo <= 0)
			return ind;
		final br.galetocraft.galo.Individuo copia = ind.copia();
		copia.definirNivel(nivelFixo);
		return copia;
	}

	/**
	 * Começa uma Rinha marcada (formato oficial 3 × 3, um de cada lado em campo): Mestre, galista, escada... Os galetos
	 * surgem entre o jogador e o adversário.
	 *
	 * @param escolhidos os galetos do jogador, na ordem em que entram, do bando ou do plantel (null = os 3 primeiros do
	 *                   bando). Num treino, o primeiro é o aprendiz e os outros são completados com o bando.
	 * @return false se não deu para começar (já está em Rinha, sem galetos, sem espaço)
	 */
	public static boolean iniciar(ServerPlayer jogador, Desafio desafio, List<UUID> escolhidos) {
		if (emRinha(jogador) || desafio.galetos.isEmpty() || desafio.lugar == null)
			return false;
		br.galetocraft.evolucao.Evolucao.apressar(jogador);
		final EquipeTreinador equipe = EquipeTreinador.de(jogador);
		final List<EquipeTreinador.Guardado> vao = new ArrayList<>();
		if (escolhidos != null)
			for (UUID id : escolhidos) {
				final EquipeTreinador.Guardado g = equipe.achar(id);
				if (g != null && !vao.contains(g))
					vao.add(g);
			}
		if (escolhidos == null || desafio.ensina() && !vao.isEmpty())
			for (EquipeTreinador.Guardado g : Escolhido.time(jogador))
				if (vao.stream().noneMatch(v -> v.id().equals(g.id())))
					vao.add(g);
		vao.removeIf(g -> desafio.vigor.getOrDefault(g.id(), 1) <= 0); // já caiu numa luta de antes
		final List<Combatente> meus = desafio.emprestados.isEmpty() ? combatentes(vao, desafio.nivelFixo, desafio.cabem) : emprestados(desafio);
		if (meus.isEmpty())
			return false;
		meus.forEach(c -> c.hp = c.guardado == null ? c.hpMax : Math.min(c.hpMax, desafio.vigor.getOrDefault(c.guardado.id(), c.hpMax)));
		desafio.aprendiz = meus.get(0);
		final Vec3 posMestre = desafio.lugar;
		final List<Combatente> advs = new ArrayList<>();
		for (EquipeTreinador.Guardado g : desafio.galetos) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null && advs.size() < desafio.cabemDele)
				advs.add(new Combatente(e, noNivel(g.individuo(), desafio.nivelFixo), null, desafio.golpe).comApelido(g.memoria().apelido()));
		}
		if (advs.isEmpty())
			return false;
		final List<Combatente> podemSerAltos = desafio.seguidas != null ? advs : desafio.chefe != null ? advs.subList(0, 1) : List.of();
		if (desafio.chefe != null)
			(desafio.seguidas != null ? advs.getLast() : advs.getFirst()).tamanho = desafio.chefe.tamanho;

		Arquibancada.levantar(jogador);
		final ServerLevel mundo = (ServerLevel) jogador.level();
		final Vec3 saida = br.galetocraft.casa.ColoEMontaria.antesDaRinha(jogador, meus.get(0).guardado);
		final Vec3 pj = jogador.position();
		Vec3 dir = new Vec3(posMestre.x - pj.x, 0, posMestre.z - pj.z);
		dir = dir.lengthSqr() < 0.01 ? jogador.getViewVector(1f).multiply(1, 0, 1).normalize() : dir.normalize();
		// com um dos muito altos no time, um passo a mais
		final boolean alto = Stream.concat(meus.stream(), podemSerAltos.stream()).anyMatch(c -> corpo(c).height() > 3);
		final Marcada onde = marcar(jogador, desafio, dir, alto ? 4.2 : 3, corpo(meus.get(0)), corpo(advs.get(0)), pescoco(meus.get(0)) + pescoco(advs.get(0)));
		final Vec3 pMeu = onde.meu(), pAdv = onde.adv();
		final GaloEntity meu = criarEntidade(mundo, meus.get(0), saida == null ? pMeu : saida, pAdv);
		final GaloEntity adv = criarEntidade(mundo, advs.get(0), pAdv, pMeu);
		if (meu == null || adv == null) {
			if (meu != null)
				meu.discard();
			if (adv != null)
				adv.discard();
			return false;
		}
		meu.setPos(pMeu);
		encerrarCenas(c -> c.de(jogador) || c.perto(mundo, pMeu));
		olharUmParaOOutro(meu, adv);
		// o adversário vai para trás do galeto dele, de frente para a luta (como o treinador comandando)
		if (desafio.npc != null) {
			desafio.npc.stopRiding();
			desafio.npc.teleportTo(onde.atras().x, onde.atras().y, onde.atras().z);
			desafio.npc.lookAt(EntityAnchorArgument.Anchor.EYES, meu.getEyePosition());
		}
		mundo.playSound(null, jogador.blockPosition(), SoundEvents.EGG_THROW, SoundSource.PLAYERS, 1.0f, 0.8f);
		jogador.stopUsingItem();
		final boolean mudou = !onde.jogador().equals(pj);
		if (mudou)
			jogador.teleportTo(onde.jogador().x, onde.jogador().y, onde.jogador().z);
		virarCamera(jogador, meu, adv);
		final Rinha r = new Rinha(jogador, meus, advs, meu, adv, desafio);
		r.volta = mudou ? pj : null;
		RINHAS.put(jogador.getUUID(), r);
		br.galetocraft.casa.ColoEMontaria.pularParaArena(meu, saida);
		PenaDourada.naAbertura(meu, adv);
		return true;
	}

	/** Só para o teste automático: deixa a equipe adversária com 1 de Vigor (para conferir a vitória do treino). */
	public static void testeEnfraquecerAdversario(ServerPlayer p) {
		final Rinha r = RINHAS.get(p.getUUID());
		if (r != null)
			r.advs.forEach(c -> c.hp = Math.min(c.hp, 1));
	}

	/** Teste automático: as espécies da equipe adversária, na ordem dela. */
	public static List<String> testeAdversarios(ServerPlayer p) {
		return RINHAS.get(p.getUUID()) instanceof Rinha r ? r.advs.stream().map(c -> c.especie.id()).toList() : List.of();
	}

	/** Só para o teste automático: o mesmo com os seus (para conferir a derrota). */
	public static void testeEnfraquecerSeus(ServerPlayer p) {
		final Rinha r = RINHAS.get(p.getUUID());
		if (r != null)
			r.meus.forEach(c -> c.hp = Math.min(c.hp, 1));
	}

	/** Teste automático: este jogador aperta a tecla de lançar (um segundo jogador não tem computador do outro lado). */
	public static void testeLancar(ServerPlayer p) {
		lancar(p);
	}

	/** Teste automático: este jogador escolhe isto na tela dele. */
	public static void testeAgir(ServerPlayer p, RedeRinha.Acao acao) {
		if (RINHAS.get(p.getUUID()) instanceof Rinha r)
			r.acao(acao);
	}

	/** Só para o teste automático: a Rinha deste jogador acaba agora, deste jeito. */
	public static void testeAcabar(ServerPlayer p, EventosRinha.Fim fim) {
		final Rinha r = RINHAS.get(p.getUUID());
		if (r != null)
			r.encerrar(null, fim);
	}

	/** O ponto no chão (topo do terreno) na coluna da posição. */
	private static Vec3 chao(ServerLevel mundo, Vec3 p) {
		final int y = mundo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				net.minecraft.util.Mth.floor(p.x), net.minecraft.util.Mth.floor(p.z));
		return new Vec3(p.x, y, p.z);
	}

	/** Onde entra quem toma o lugar deste: ali mesmo, ou um pouco mais para trás, se o pescoço é comprido, sem sair do piso da arena. */
	private static Vec3 noLugarDe(Rinha r, GaloEntity sai, Combatente entra, GaloEntity outro) {
		final Vec3 pos = sai.position(), centro = r.arena.centro(), tras = pos.subtract(outro.position()).multiply(1, 0, 1).normalize();
		final double ate = r.arena.raio() - 1.4 - pos.subtract(centro).horizontalDistance(), mais = Math.min(ate, pescoco(entra) - pescoco(sai.especie(), sai.getScale()));
		return Math.abs(mais) < 0.1 ? pos : pos.add(tras.scale(mais));
	}

	/** Troca o galeto do Mestre em campo (o anterior caiu). */
	static GaloEntity trocarEntidadeAdv(Rinha r, GaloEntity antigo, Combatente entra) {
		final Vec3 pos = noLugarDe(r, antigo, entra, r.entMeu);
		r.mundo.sendParticles(Miudos.NUVEM, pos.x, pos.y + 0.8, pos.z, 12, 0.3, 0.5, 0.3, 0.02);
		if (r.turma != null && r.turma.trocar(antigo, entra, pos) instanceof GaloEntity deles) {
			olharUmParaOOutro(deles, r.entMeu);
			PenaDourada.entrarEmCampo(deles);
			return deles;
		}
		antigo.discard();
		final GaloEntity novo = criarEntidade(r.mundo, entra, pos, r.entMeu.position());
		if (novo != null)
			olharUmParaOOutro(novo, r.entMeu);
		PenaDourada.entrarEmCampo(novo);
		return novo;
	}

	/** Troca o modelo do galeto do treinador em campo (troca voluntária ou obrigatória). */
	static GaloEntity trocarEntidade(Rinha r, GaloEntity antigo, Combatente entra) {
		final Vec3 pos = noLugarDe(r, antigo, entra, r.entAdv);
		r.mundo.sendParticles(Miudos.NUVEM, pos.x, pos.y + 0.8, pos.z, 12, 0.3, 0.5, 0.3, 0.02);
		antigo.discard();
		final GaloEntity novo = criarEntidade(r.mundo, entra, pos, r.entAdv.position());
		if (novo != null)
			olharUmParaOOutro(novo, r.entAdv);
		PenaDourada.entrarEmCampo(novo);
		return novo;
	}

	private static GaloEntity criarEntidade(ServerLevel mundo, Combatente c, Vec3 pos, Vec3 olharPara) {
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(c.especie.id()));
		final Entity e = tipo.create(mundo, EntitySpawnReason.MOB_SUMMONED);
		if (!(e instanceof GaloEntity g))
			return null;
		g.tornarDoTreinador(c.individuo);
		g.vestir(Agrados.aVista(c));
		if (c.tamanho != 1 && g.getAttribute(Attributes.SCALE) instanceof AttributeInstance escala)
			escala.setBaseValue(c.tamanho);
		g.snapTo(pos.x, pos.y, pos.z, 0, 0);
		g.definirEmRinha(true);
		mundo.addFreshEntity(g);
		mundo.sendParticles(Miudos.NUVEM, pos.x, pos.y + 0.6, pos.z, 16, 0.4, 0.4, 0.4, 0.02);
		return g;
	}

	private static void olharUmParaOOutro(GaloEntity a, GaloEntity b) {
		virar(a, b.position());
		virar(b, a.position());
	}

	private static void virar(GaloEntity e, Vec3 alvo) {
		final double dx = alvo.x - e.getX(), dz = alvo.z - e.getZ();
		final float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		e.setYRot(yaw);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
	}

	private static void aviso(ServerPlayer p, String chave) {
		GaletocraftMod.LOGGER.info("Rinha não começou: {}", chave);
		p.displayClientMessage(Textos.t(chave).withStyle(ChatFormatting.GRAY), true);
	}
}
