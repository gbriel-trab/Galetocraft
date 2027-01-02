package br.galetocraft.rinha;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.captura.Tentativas;
import br.galetocraft.captura.Tentativas.Momento;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.jogador.AjustesDoMundo;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rival.Rivais;
import br.galetocraft.texto.Textos;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Uma Rinha contra um galeto selvagem, no próprio mundo (formato 3v3: até 3 galetos do treinador, 1 ativo).
 * <p>
 * Cada turno é resolvido de uma vez com as regras do banco vigente (combat_rules, Concentração V2.3, estados,
 * passivas, captura v1215–v1256, XP v1260) e vira uma <b>linha do tempo</b>: cada mensagem, investida, dano e
 * barra de HP chega à tela em sequência, ~1 segundo de cada vez, para o combate ser fácil de acompanhar.
 */
final class Rinha {
	private static final int MAX_LOG = 6;
	/** Ticks entre um passo e outro da linha do tempo. */
	private static final int RITMO = 14, RITMO_ACELERADO = 4;
	/**
	 * Ritmo do golpe (estudo 3 do Cobblemon, §2 e §9.4): o anúncio "X usou Y!" segura a cena enquanto o galeto se
	 * prepara e dá o bote, e o impacto (partículas, som, piscar e a barra de vida descendo) vem no pico do bote,
	 * ~1,1 s depois. Depois do impacto, uma pausa para o jogador ler o resultado. No Cobblemon: impacto em ~1,25–1,5 s,
	 * a barra desce no impacto e há ~1,8 s antes do próximo golpe. O desmaio fica 2 s na tela (lá, 2,5 s).
	 */
	private static final int ANUNCIO_ATAQUE = 22, ANUNCIO_EFEITO = 16, PASSO_GUARDA = 10, POS_IMPACTO = 24, DESMAIO = 40;
	/** O aviso contado enquanto o corpo arma o golpe, e o mínimo que o nome do golpe fica sozinho na tela. */
	private static final int AVISO = 9, ANUNCIO_MINIMO = 6;
	/** O jogador clicou para acelerar as mensagens deste turno. */
	private boolean acelerado;
	/** Opção do jogador: toda Rinha acelerada (guardada no computador dele e enviada ao abrir a tela). */
	private boolean sempreAcelerado;

	final ServerPlayer jogador;
	/** A língua em que esta Rinha é narrada (a do jogador, quando ela começou). */
	final Textos.Lingua lingua;
	final ServerLevel mundo;
	/** Nas Rinhas fáceis, o golpe do outro lado chega mais leve. */
	private final double maoDoAdversario;
	final List<Combatente> meus;
	/** A equipe do adversário (o indomado sozinho, ou os 3 do Mestre) e quem está em campo. */
	final List<Combatente> advs;
	private int ativoAdv;
	Combatente adv;
	GaloEntity entAdv;
	/** Os do mato que toparam a briga juntos (null = é um só, ou o outro lado é de alguém). */
	final @Nullable TurmaNaRinha turma;
	/** Quem é o adversário: Mestre, galista, escada... (null contra um indomado). */
	final Desafio desafio;
	/** Quem comanda o lado de lá (null = ninguém: indomado). */
	Comandante comandante;
	/** A regra da noite, igual para os dois lados (null = nenhuma). */
	final Mote mote;
	/** O adversário luta como chefe (null = um galeto como os outros). */
	final @Nullable Chefe chefe;
	/** Os do lado de lá são lutas seguidas ({@link Desafio.Seguidas}), e não um time. */
	final boolean seguidas;
	GaloEntity entMeu;
	Vec3 posJogador;
	/** Numa Rinha marcada, onde o jogador estava antes de se ajeitar para ver a luta: no fim, volta para lá (null = não saiu do lugar). */
	@Nullable Vec3 volta;
	/** O treinador já está de pé (ou boiando): quem lança o galeto no meio de um pulo termina de cair antes de ficar parado. */
	boolean pousou;
	private int ativo;
	private int turno = 1;
	private boolean penaRitmo;
	private int penaValidade;
	private boolean penaCriadaAgora;
	/** Pena de Ritmo declarada nesta rodada: 0 = não usar, 1 = no ataque, 2 = na Guarda. */
	private int penaModo;
	/** Guarda de cada lado nesta rodada (−1 = neutra), escolhida em segredo. */
	private int guardaJogador = -1, guardaAdv = -1;
	private boolean trocaObrigatoria;
	private boolean encerrada;
	private boolean finalizando;
	private final Deque<String> log = new ArrayDeque<>();
	/** Golpes que o jogador já viu nesta Rinha, de cada galeto do outro lado (na ordem em que apareceram). */
	private final java.util.Map<Combatente, java.util.Set<Golpe>> golpesVistosAdv = new java.util.IdentityHashMap<>();
	/** O último golpe que o adversário em campo usou (mostrado no cartão dele). */
	private Combatente ultimoGolpeDe;
	private Golpe ultimoGolpeAdv;
	private final RandomSource rnd;

	/** Linha do tempo: estado da tela + efeito no mundo, em ordem. {@code minimo}: o que a Rinha acelerada não atropela, em ticks. */
	private record Passo(JsonObject estado, Runnable efeito, int espera, int minimo, int batida, int anuncio, String auraMinha, String auraDele) {
		Passo comEspera(int ticks) {
			return new Passo(estado, efeito, ticks, minimo, batida, anuncio, auraMinha, auraDele);
		}
	}

	/** O número da ação que está sendo contada (cada golpe usado é uma), e se o próximo passo é a hora em que ele bate. */
	private int acao;
	private boolean aBatida;
	/** O próximo passo é o anúncio de um golpe: o corpo começa o gesto nele. */
	private boolean oAnuncio;
	/** A ação que já foi anunciada e ainda não bateu (0 = nenhuma). */
	private int semBater;
	/** O passo que está na tela agora. */
	private @Nullable Passo passoAtual;
	/** Golpe de suporte usado que ainda não mostrou o que faz: o primeiro passo dele leva o efeito. */
	private @Nullable String suporteNoAr;
	private boolean suporteMeu;

	private final Deque<Passo> fila = new ArrayDeque<>();
	private int esperaAtual;
	/** Contador de eventos de dano/cura (a tela usa para mostrar o número flutuante só uma vez). */
	private int eventoId;
	private JsonObject ultimoEvento;
	/** Investida em andamento (o galeto avança e volta). */
	private GaloEntity investindo;
	private Vec3 origemInvestida, direcaoInvestida;
	private int tickInvestida = -1;

	// ---- golpes de suporte (suportes.json) e campo (campos.json) ----
	/** Clima e santuário da Rinha: valem para os dois lados e continuam depois das trocas. */
	final Campo campo = new Campo();
	/**
	 * Armadilha armada num lado do campo: pega quem entra nele ou ataca de lá, até acabarem as cargas. As de lado próprio são a favor (Círculo de Rebentos, Ninho das
	 * Cinzas) e agem só na entrada. {@code rodadas} = 0 sem prazo.
	 */
	private record Armadilha(String fonte, String nome, JsonObject efeito, int[] cargas, int[] rodadas) {
		boolean aFavor() {
			return efeito.has("lado") && "proprio".equals(efeito.get("lado").getAsString());
		}
	}

	/** Armadilhas no MEU lado (armadas pelo adversário) e no lado do adversário (armadas por mim). */
	private final List<Armadilha> armadilhasMeuLado = new ArrayList<>(), armadilhasLadoAdv = new ArrayList<>();
	/** Onde o fim da rodada está (para continuar depois de uma troca obrigatória): 0 estados, 1 efeitos, 2 contagens. */
	private int fase;
	/** Golpe de troca do jogador: o aliado da reserva escolhido na tela. */
	private int reservaEscolhida = -1;
	private final MotorSuporte.Contexto ctx = new Ctx();

	// ---- Torcida do Terreiro (03/12, no lugar da Mira) ----
	/** A torcida do jogador (guardada com ele) e a do Mestre; contra indomado é null (bicho do mato não tem torcida). */
	private final Torcida torcidaMinha, torcidaAdv;
	/** Golpes que cada bando já usou nesta Rinha: golpe inédito anima a torcida. */
	private final java.util.Set<String> usadosMeu = new java.util.HashSet<>(), usadosAdv = new java.util.HashSet<>();
	/** O jogador pediu para embalar o golpe desta rodada (só vale com a torcida cheia). */
	private boolean embaloPedido;
	/** A arena da Rinha (peças de exibição, desmontada no fim). */
	final ArenaTerreiro arena;
	/** Carimbo de impacto para a tela ("SUPER EFICAZ!", "NOCAUTE!"...), com id para aparecer uma vez. */
	private JsonObject impacto;
	private int impactoId, ultimoNumero;
	/** A última passiva de cada lado que agiu ({@link Combatente#passivaAgiu}), com id para a fita dela descer uma vez. */
	private JsonObject passivaMinha, passivaDele;
	private int passivaId;
	/** A torcida no mundo: galinhas em volta da rinha (a do adversário só em Rinha marcada). */
	final Plateia plateiaMinha, plateiaAdv;
	/** O que cada galeto meu fez, para a Torcida gritar um nome no fim ({@link Facanha}). */
	final Feitos feitos = new Feitos();
	/** Os últimos ganhos de torcida, para a tela mostrar flutuando ("+20 golpe inédito"). */
	private final com.google.gson.JsonArray eventosTorcida = new com.google.gson.JsonArray();
	private int idTorcida;

	// ---- comida, marmita e adereço (Agrados) ----
	/** O que o jogador já deu de comer nesta Rinha. */
	private final java.util.Set<ItemDeRinha> comidas = java.util.EnumSet.noneOf(ItemDeRinha.class);
	/** Ensaio: a comida que o jogador tem (no jogo, a da mochila). */
	final java.util.Map<ItemDeRinha, Integer> despensa = new java.util.EnumMap<>(ItemDeRinha.class);
	/** A Torcida que a Matraca chamou é emprestada: quem corre da Rinha não a leva para casa. */
	private int torcidaEmprestada;
	/** Quantas vezes um agrado do meu lado já agiu: a cada uma, a medalha dele salta na tela. */
	private int agradoAgiu;

	/** Contra um indomado do mato, que pode ser um chefe (a Lenda). */
	Rinha(ServerPlayer jogador, List<Combatente> meus, List<Combatente> advs, GaloEntity entMeu, GaloEntity entAdv, @Nullable TurmaNaRinha turma, @Nullable Chefe chefe) {
		this(jogador, meus, advs, entMeu, entAdv, null, turma, chefe);
	}

	Rinha(ServerPlayer jogador, List<Combatente> meus, List<Combatente> advs, GaloEntity entMeu, GaloEntity entAdv, Desafio desafio) {
		this(jogador, meus, advs, entMeu, entAdv, desafio, null, desafio.chefe);
	}

	private Rinha(ServerPlayer jogador, List<Combatente> meus, List<Combatente> advs, GaloEntity entMeu, GaloEntity entAdv, @Nullable Desafio desafio, @Nullable TurmaNaRinha turma,
			@Nullable Chefe chefe) {
		this.jogador = jogador;
		this.lingua = Textos.Lingua.de(jogador);
		this.mundo = (ServerLevel) jogador.level();
		this.maoDoAdversario = AjustesDoMundo.maoDoAdversario(mundo.getServer());
		this.meus = meus;
		this.advs = advs;
		this.adv = advs.get(0);
		this.entMeu = entMeu;
		this.entAdv = entAdv;
		this.desafio = desafio;
		this.turma = turma;
		this.comandante = desafio == null ? null : desafio.comandante;
		this.mote = desafio == null ? null : desafio.mote;
		this.chefe = chefe;
		this.seguidas = desafio != null && desafio.seguidas != null;
		this.posJogador = jogador.position();
		this.rnd = jogador.getRandom();
		this.torcidaMinha = new Torcida(Mote.torcida(mote, Torcida.de(jogador).valor()));
		this.torcidaAdv = desafio != null ? new Torcida(Mote.torcida(mote, 0)) : null;
		// quem do Bando ficou fora da lista assiste da arquibancada (a XP deles sai na vitória, com ou sem lugar para eles)
		final List<EquipeTreinador.Guardado> deFora = EquipeTreinador.de(jogador).equipe().stream()
				.filter(g -> DadosGaletocraft.get().especie(g.especie()) != null && meus.stream().noneMatch(c -> c.guardado != null && c.guardado.id().equals(g.id()))).toList();
		// a arena do terreiro (chão de terra, cerca, estandartes dos cantos, arquibancada de feno) e a torcida sentada nela
		this.arena = new ArenaTerreiro(mundo, posJogador, entMeu.position(), entAdv.position());
		arena.hastear(jogador, entMeu, entAdv, desafio == null ? null : desafio.npc);
		arena.sentar(desafio != null, deFora.stream().map(Plateia::corpo).toList());
		final Vec3 meioDaRoda = entMeu.position().lerp(entAdv.position(), 0.5);
		this.plateiaMinha = new Plateia(mundo, meioDaRoda, arena.assentos(true));
		this.plateiaAdv = desafio != null ? new Plateia(mundo, meioDaRoda, arena.assentos(false)) : null;
		plateiaMinha.receber(deFora, arena.lugaresDoBando());
		plateiaMinha.arquibancada = new Arquibancada(this, arena, plateiaMinha, torcidaMinha.valor());
		plateiaMinha.ajustar(torcidaMinha.valor());
		if (torcidaMinha.acesa())
			plateiaMinha.festa(true);
		if (plateiaAdv != null)
			plateiaAdv.ajustar(torcidaAdv.valor());
		prepararCampo();
		// o mote da chuva já trouxe a dele, que não acaba
		final boolean chove = mote != Mote.CHUVA && ChuvaDoCeu.molha(jogador, entMeu, entAdv);
		if (chove)
			campo.invocar("chuva");
		if (Agrados.valem(desafio))
			for (Combatente c : meus)
				c.agrado = c.guardado == null ? null : c.guardado.leva();
		if (desafio != null)
			comidas.addAll(desafio.jaComeu);
		meus.get(0).entrar();
		adv.entrar();
		// Galetário: encontrar a espécie revela aparência, nome e elementos
		br.galetocraft.captura.Descobertas.encontrar(jogador, adv.especie);
		if (desafio == null)
			passo(!entAdv.apelidoDoMato().isEmpty() ? t("famoso.entra", adv.nome(), adv.especie.nome())
					: turma != null ? t("rinha.turma.topou", advs.size(), adv.nome())
					: Apelidos.guerra(adv.apelido).isEmpty() ? t("rinha.apareceu", adv.nome())
					: t("rival.entrada." + Apelidos.sexo(adv.individuo), adv.nomeCompleto(lingua)), () -> seExibir(entAdv));
		else {
			desafio.abertura.forEach(frase -> passo(frase, null));
			if (desafio.ensina())
				passo(t(desafio.ofensivo() ? "rinha.treino.abre.ataque" : "rinha.treino.abre.efeito", desafio.golpe.nome(lingua), desafio.aprendiz.nome()), null);
			passo(seguidas ? desafio.seguidas.chamadas().getFirst() : adv.nomeProprio != null ? t("chefe.entra", adv.nome()) : t("rinha.manda", desafio.curto, adv.nomeCompleto(lingua)), () -> seExibir(entAdv));
		}
		passo(chamada(meus.get(0)), () -> seExibir(this.entMeu));
		if (chove)
			passo(t("rinha.chove"), this::ambienteDoCampo);
		agradoAoEntrar();
		Especiais.aoEntrar(adv, ctx);
		Especiais.aoEntrar(meu(), ctx);
		Novatos.aoEntrar(adv, ctx);
		Novatos.aoEntrar(meu(), ctx);
		if (chefe != null)
			chefe.aoComecar(this);
		passoFinal();
	}

	/**
	 * Rinha de ensaio: as mesmas regras, sem mundo, sem jogador e sem tela. Serve aos testes automáticos e ao simulador
	 * (src/test), que assim medem o jogo de verdade, e não uma cópia das contas.
	 */
	Rinha(List<Combatente> meus, List<Combatente> advs, RandomSource rnd, int torcidaDoJogador, boolean comTorcidaAdv) {
		this(meus, advs, rnd, torcidaDoJogador, comTorcidaAdv, Textos.Lingua.PT);
	}

	/** Rinha de ensaio narrada nesta língua. */
	Rinha(List<Combatente> meus, List<Combatente> advs, RandomSource rnd, int torcidaDoJogador, boolean comTorcidaAdv, Textos.Lingua lingua) {
		this(meus, advs, rnd, torcidaDoJogador, comTorcidaAdv, lingua, null);
	}

	/** Rinha de ensaio sob um mote. */
	Rinha(List<Combatente> meus, List<Combatente> advs, RandomSource rnd, int torcidaDoJogador, boolean comTorcidaAdv, Textos.Lingua lingua, Mote mote) {
		this(meus, advs, rnd, torcidaDoJogador, comTorcidaAdv, lingua, mote, null);
	}

	/** Rinha de ensaio contra um chefe. */
	Rinha(List<Combatente> meus, List<Combatente> advs, RandomSource rnd, int torcidaDoJogador, boolean comTorcidaAdv, Textos.Lingua lingua, Mote mote,
			@Nullable Chefe chefe) {
		this(meus, advs, rnd, torcidaDoJogador, comTorcidaAdv, lingua, mote, chefe, false);
	}

	/** Rinha de ensaio de lutas seguidas ({@link Desafio.Seguidas}). */
	Rinha(List<Combatente> meus, List<Combatente> advs, RandomSource rnd, int torcidaDoJogador, boolean comTorcidaAdv, Textos.Lingua lingua, Mote mote,
			@Nullable Chefe chefe, boolean seguidas) {
		this.mote = mote;
		this.chefe = chefe;
		this.seguidas = seguidas;
		this.jogador = null;
		this.maoDoAdversario = 1;
		this.lingua = lingua;
		this.mundo = null;
		this.meus = meus;
		this.advs = advs;
		this.turma = null;
		this.adv = advs.get(0);
		this.desafio = null;
		this.posJogador = Vec3.ZERO;
		this.rnd = rnd;
		this.torcidaMinha = new Torcida(Mote.torcida(mote, torcidaDoJogador));
		this.torcidaAdv = comTorcidaAdv ? new Torcida(Mote.torcida(mote, 0)) : null;
		this.arena = null;
		this.plateiaMinha = null;
		this.plateiaAdv = null;
		prepararCampo();
		meus.get(0).entrar();
		adv.entrar();
		agradoAoEntrar();
		Especiais.aoEntrar(adv, ctx);
		Especiais.aoEntrar(meu(), ctx);
		Novatos.aoEntrar(adv, ctx);
		Novatos.aoEntrar(meu(), ctx);
		if (chefe != null)
			chefe.aoComecar(this);
	}

	/** Antes de o primeiro entrar: o chefe cresce, todos conhecem o campo, e o mote que mexe nele já vale. */
	private void prepararCampo() {
		if (chefe != null)
			chefe.preparar(this);
		if (mote == Mote.CHUVA)
			campo.fixar("chuva");
		campo.arena = new Campo.Arena() {
			@Override
			public @Nullable Combatente adversario(Combatente c) {
				return ctx.adversario(c);
			}

			@Override
			public boolean armadilhaContra(Combatente c) {
				return (meus.contains(c) ? armadilhasMeuLado : armadilhasLadoAdv).stream().anyMatch(a -> !a.aFavor());
			}
		};
		for (List<Combatente> lado : List.of(meus, advs))
			for (Combatente c : lado) {
				c.campo = campo;
				c.folegoAoEntrar = Mote.folego(mote);
			}
		if (chefe != null)
			chefe.aoArmar(this);
	}

	/** Ensaio: quem escolhe o golpe do adversário (null = a IA do jogo). */
	java.util.function.Function<Rinha, Golpe> escolhaAdv;
	/** Ensaio: tudo o que foi narrado, em ordem (null = não guarda). */
	List<String> narracao;
	/** Ensaio: null enquanto a Rinha não acabou; depois, se o jogador venceu. */
	Boolean venceu;

	private boolean ensaio() {
		return jogador == null;
	}

	Combatente meu() {
		return meus.get(ativo);
	}

	/** O seu galeto entra: na primeira vez, quem tem nome de guerra ou de família é anunciado com ele. No resto da luta, o nome curto. */
	private String chamada(Combatente c) {
		if (c.guardado != null && c.guardado.linhagem().familia().tem() && !c.jaEntrou)
			return t("familia.entra", c.nomeCompleto(lingua), c.guardado.linhagem().familia().completo(lingua));
		return Apelidos.guerra(c.apelido).isEmpty() || c.jaEntrou ? t("rinha.vai", c.nome()) : t("apelido.entra", c.nomeCompleto(lingua));
	}

	/** Quem manda os galetos do lado de lá: "Braseiro" ou "O adversário". */
	private String adversario() {
		return desafio != null ? desafio.curto : t("rinha.adversario");
	}

	int turno() {
		return turno;
	}

	boolean trocaObrigatoria() {
		return trocaObrigatoria;
	}

	boolean encerrada() {
		return encerrada;
	}

	// ------------------------------------------------------------------ o que o chefe usa

	/** Como a narração chama o galeto do outro lado que está em campo. */
	String nomeDele() {
		return nomeLado(adv, false);
	}

	/** O chefe conta o que fez: a frase e o jeito dele no mundo, com tempo para ler. */
	void narrar(String frase, @Nullable Runnable efeito) {
		passo(frase, efeito, ANUNCIO_ATAQUE);
	}

	/** O chefe canta de peito cheio (a exibição da espécie e a voz dela), com um carimbo na tela. */
	void cantar(String carimbo, String frase) {
		carimbo(carimbo, 0xFFD54A);
		narrar(frase, () -> {
			if (entAdv != null)
				entAdv.tocar(GaloEntity.EXIBIR);
			Vozes.cantar(entAdv);
		});
	}

	/** A casa que anda senta e apaga a janela, ou acende e fica de pé. Só o desenho: a regra é do {@link Chefes.Casa}. */
	void casaSenta(boolean senta) {
		if (entAdv == null || entAdv.isDesmaiado())
			return;
		entAdv.sentarFeitoCasa(senta ? GaloEntity.FeitoCasa.APAGADA : GaloEntity.FeitoCasa.NAO);
		som(entAdv, senta ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_OPEN, 0.7f);
	}

	/** Um clima ou santuário que o chefe chama e que fica até outro entrar no lugar. */
	void chamarCampo(String id) {
		if (campo.barrado(id))
			return;
		campo.invocar(id, Campo.SEM_FIM);
		mostrar(new MotorSuporte.Nota(Campo.anuncio(lingua, id), adv, MotorSuporte.Visual.CAMPO, id));
	}

	/** Quem bateu onde não devia perde esta parte do próprio Vigor (sem cair). */
	void ferirQuemBateu(Combatente quem, double parte, String frase) {
		final int perda = quem.podePagar((int) Math.ceil(quem.vigorDeUm() * parte - 1e-9));
		quem.hp -= perda;
		evento(true, perda, "dano");
		passo(t(frase, nomeLado(quem, true), perda), () -> {
			voltarInvestida();
			sinal("tranco", true);
			sentirDor(ent(true));
		}, POS_IMPACTO);
	}

	// ------------------------------------------------------------------ linha do tempo

	/** Texto na língua desta Rinha. */
	String t(String chave, Object... args) {
		return Textos.em(lingua, chave, args);
	}

	private void passo(String mensagem, Runnable efeito) {
		passo(mensagem, efeito, RITMO);
	}

	/** Passo com espera própria (ticks até o próximo passo). */
	private void passo(String frase, Runnable efeito, int espera) {
		passo(frase, efeito, espera, RITMO_ACELERADO);
	}

	/** Um momento que ninguém pode perder: nem a Rinha acelerada passa por ele em menos de {@code minimo} ticks. */
	private void passo(String frase, Runnable efeito, int espera, int minimo) {
		final String mensagem = frase == null ? null : Textos.maiuscula(frase);
		feitos.olhar(meus);
		if (ensaio()) {
			if (mensagem != null && narracao != null)
				narracao.add(mensagem);
			return;
		}
		if (mensagem != null) {
			log.addLast(mensagem);
			while (log.size() > MAX_LOG)
				log.removeFirst();
		}
		Runnable mostra = efeito;
		for (Combatente c : olharPassivas()) {
			final Runnable antes = mostra;
			final int depois = aBatida ? DEPOIS_DA_BATIDA : 0;
			mostra = () -> {
				if (antes != null)
					antes.run();
				passivaNoMundo(c, depois);
			};
		}
		if (suporteNoAr != null && espera > 0) {
			final Runnable daqui = mostra;
			final String golpe = suporteNoAr;
			final boolean meu = suporteMeu;
			suporteNoAr = null;
			aBatida = true;
			mostra = () -> {
				bater(golpe, meu, 1);
				if (daqui != null)
					daqui.run();
			};
		}
		if (aBatida && semBater == acao)
			juntarAvisos();
		fila.addLast(new Passo(estado(true), mostra, espera, minimo, aBatida ? acao : 0, oAnuncio ? acao : 0, Auras.de(meu(), adv, campo), Auras.de(adv, meu(), campo)));
		if (oAnuncio)
			semBater = acao;
		aBatida = oAnuncio = false;
	}

	/**
	 * Entre o anúncio e a pancada às vezes cabe um aviso (o preço do golpe, a Fúria, a Guarda furada). Ele é contado enquanto o corpo
	 * arma, para a pancada continuar caindo na batida do gesto; o que não couber atrasa o gesto junto ({@link #comecarGesto}).
	 */
	private void juntarAvisos() {
		semBater = 0;
		final Deque<Passo> avisos = new ArrayDeque<>();
		while (!fila.isEmpty() && fila.peekLast().anuncio() != acao)
			avisos.addFirst(fila.pollLast());
		final Passo anuncio = fila.pollLast();
		int tempo = 0;
		if (anuncio != null) {
			for (Passo p : avisos)
				tempo += Math.min(p.espera(), AVISO) + 1;
			fila.addLast(tempo == 0 ? anuncio : anuncio.comEspera(Math.min(anuncio.espera(), Math.max(ANUNCIO_MINIMO, anuncio.espera() - tempo))));
		}
		for (Passo p : avisos)
			fila.addLast(anuncio == null ? p : p.comEspera(Math.min(p.espera(), AVISO)));
	}

	/** Alguma passiva agiu desde o último passo? O nome dela vai para a tela, do lado de quem a tem. */
	private List<Combatente> olharPassivas() {
		final List<Combatente> agiram = new ArrayList<>();
		for (Combatente c : List.of(meu(), adv)) {
			if (!c.passivaAgiu)
				continue;
			c.passivaAgiu = false;
			agiram.add(c);
			final JsonObject o = new JsonObject();
			o.addProperty("id", ++passivaId);
			o.addProperty("nome", c.especie.passiva(lingua));
			if (c == adv)
				passivaDele = o;
			else
				passivaMinha = o;
		}
		return agiram;
	}

	/** Quando a passiva age na mesma hora da pancada, o desenho dela espera o estouro do golpe abrir. */
	private static final int DEPOIS_DA_BATIDA = 6;

	/** O estouro próprio da passiva, em quem a tem ou em quem ela pegou. */
	private void passivaNoMundo(Combatente c, int depois) {
		final boolean lado = meus.contains(c);
		efeito("sinal:passiva_" + c.especie.passivaId(), ent(lado), Auras.noOutro(c) && ent(!lado) != null ? ent(!lado) : ent(lado), RedeRinha.Momento.BATEU, depois, 1);
	}

	/** O que cada lado está mostrando em volta do corpo agora, e em qual galeto. */
	private final String[] auraDoLado = { "", "" };
	private final @Nullable GaloEntity[] auraDeQuem = new GaloEntity[2];

	/** Manda o que mudou em volta de cada galeto: a conta das luzes, o estado, a ilusão. */
	private void mostrarAura(boolean lado, String aura, boolean deNovo) {
		final int i = lado ? 0 : 1;
		final GaloEntity e = ent(lado), antes = auraDeQuem[i];
		if (e == antes && aura.equals(auraDoLado[i]) && !(deNovo && !aura.isEmpty()))
			return;
		if (antes != null && antes != e && antes.isAlive())
			efeito("fica:", antes, antes, RedeRinha.Momento.PASSOU, 0, 0);
		auraDeQuem[i] = e;
		auraDoLado[i] = aura;
		efeito("fica:" + aura, e, ent(!lado) == null ? e : ent(!lado), RedeRinha.Momento.PASSOU, 0, 0);
	}

	/** Último passo do turno: a tela volta a aceitar escolhas. */
	private void passoFinal() {
		if (ensaio())
			return;
		fila.addLast(new Passo(estado(false), null, 0, 0, 0, 0, Auras.de(meu(), adv, campo), Auras.de(adv, meu(), campo)));
	}

	/** Chamado a cada tick do servidor. */
	void tick() {
		if (gestoGuardado != null && --gestoEm <= 0) {
			final Runnable gesto = gestoGuardado;
			gestoGuardado = null;
			gesto.run();
		}
		animarInvestida();
		repetirGesto();
		animarChamas();
		arena.tick();
		plateiaMinha.tick();
		if (plateiaAdv != null)
			plateiaAdv.tick();
		if (esperaAtual > 0) {
			esperaAtual--;
			return;
		}
		if (!gritos.isEmpty() && fila.isEmpty() && !finalizando)
			animarPeloGrito();
		final Passo p = fila.pollFirst();
		if (p == null) {
			if (chefe != null && !finalizando && chefe.mudouLaFora())
				bateramLaFora();
			return;
		}
		passoAtual = p;
		if (p.efeito() != null)
			p.efeito().run();
		if (!encerrada) { // no fim da rodada vai tudo de novo, para quem chegou agora na plateia
			final boolean fim = p.efeito() == null && p.espera() == 0;
			mostrarAura(true, p.auraMinha(), fim);
			mostrarAura(false, p.auraDele(), fim);
		}
		numeroNoMundo(p.estado());
		if (!encerrada && p.estado() != null)
			plateiaMinha.arquibancada.ver(p.estado());
		if (podePular && p.estado() != null)
			p.estado().addProperty("pular", true);
		if (!encerrada && p.estado() != null && jogador.connection != null)
			ServerPlayNetworking.send(jogador, new RedeRinha.Estado(p.estado().toString()));
		esperaAtual = espera(p);
		if (fila.isEmpty())
			acelerado = false; // o clique vale até o fim da rodada
	}

	private int espera(Passo p) {
		return acelerado || sempreAcelerado ? Math.min(p.espera(), p.minimo()) : p.espera();
	}

	/** Em quantos ticks esta ação bate (outra vez), a partir do passo de agora; −1 se ela não bate mais. */
	private int ateABatida(int qual) {
		int ticks = passoAtual == null ? 0 : espera(passoAtual) + 1;
		for (Passo p : fila) {
			if (p.batida() == qual)
				return ticks;
			ticks += espera(p) + 1;
		}
		return -1;
	}

	private boolean reproduzindo() {
		return !fila.isEmpty();
	}

	// ------------------------------------------------------------------ amigo na arquibancada (ideia 27)

	/** Torcida que veio de fora da luta e ainda não foi contada: o grito de quem senta no feno, o Embalo de quem luta ao lado. */
	private record Empurrao(int pontos, String motivo) {}

	private final Deque<Empurrao> gritos = new ArrayDeque<>();
	/** A XP inteira desta vitória, para a parte dos amigos (0 = a Rinha não dá XP). */
	private long xpDaRinha;

	/** Um amigo gritou: a torcida sobe assim que a luta respirar, para não atropelar a rodada que está sendo contada. */
	void grito(String quem) {
		empurrar(Torcida.GRITO, t("arquibancada.motivo", quem));
	}

	/** A Torcida do jogador sobe por causa de alguém que não está nesta luta. */
	void empurrar(int pontos, String motivo) {
		gritos.add(new Empurrao(pontos, motivo));
	}

	void animarPeloGrito() {
		final Empurrao e = gritos.poll();
		animar(true, e.pontos(), e.motivo());
		// só a barra subiu: a tela não chega a sair da vez do jogador, nem fecha o menu que ele abriu
		if (fila.size() == 1) {
			fila.peekFirst().estado().addProperty("reproduzindo", false);
			fila.peekFirst().estado().addProperty("trocaObrigatoria", trocaObrigatoria);
		} else if (!fila.isEmpty())
			passoFinal();
	}

	/** Do adversário já se foi mais da metade do Vigor: quem senta agora chegou tarde para ganhar XP. */
	boolean passouDaMetade() {
		return advs.stream().mapToInt(c -> c.hp).sum() * 2 < advs.stream().mapToInt(c -> c.hpMax).sum();
	}

	/** Outra Rinha tirou Vigor do chefe que é dos dois: a barra desce aqui também, e quem o derruba derruba para todos. */
	private void bateramLaFora() {
		if (chefe.abrir())
			passoFinal();
		else {
			trocaObrigatoria = false;
			vitoria();
		}
	}

	// ------------------------------------------------------------------ ações

	void acao(RedeRinha.Acao a) {
		if (chefe == null || encerrada || finalizando || reproduzindo()) {
			agir(a);
			return;
		}
		if (!chefe.abrir()) {
			bateramLaFora();
			return;
		}
		agir(a);
		chefe.fechar();
	}

	private void agir(RedeRinha.Acao a) {
		if ("acelerar".equals(a.tipo())) {
			acelerado = !fila.isEmpty();
			return;
		}
		if ("ritmo".equals(a.tipo())) { // opção da tela: 1 = Rinha sempre acelerada
			sempreAcelerado = a.indice() == 1;
			return;
		}
		if (encerrada || finalizando || reproduzindo())
			return;
		if (trocaObrigatoria) {
			if ("troca".equals(a.tipo()) && trocaValida(a.indice())) {
				trocaObrigatoria = false;
				trocar(a.indice(), true);
				continuarRodada(); // o fim da rodada continua de onde parou
			} else
				passoFinal(); // toda recusa responde: sem isso a tela esperaria para sempre
			return;
		}

		ultimoEvento = null;
		final ItemDeRinha comida = "item".equals(a.tipo()) ? comida(a.indice()) : null;
		if ("item".equals(a.tipo()) && (comida == null || comidaBloqueada(comida) != null)) {
			passoFinal(); // recusa sem gastar a vez: a tela já diz por quê
			return;
		}
		if (comida != null && !comida.gastaVez()) { // bebeu e continua na vez, antes de o outro lado decidir qualquer coisa
			comer(comida, a.regiao());
			passoFinal();
			return;
		}
		final boolean deGraca = trocaDeGraca();
		if ("troca".equals(a.tipo()) && trocaValida(a.indice()) && trocaBloqueada(true) == null && (deGraca || Agrados.trocaLivre(meus.get(a.indice())))) {
			trocaDeGraca = false;
			trocar(a.indice(), false);
			if (!deGraca) // o Cata-vento só gira quando a troca custaria a vez
				Agrados.girou(meu(), ctx);
			if (meu().vivo())
				passoFinal();
			else // caiu numa armadilha ao entrar: a rodada acaba aqui
				fimDaRodada();
			return;
		}
		final boolean quieto = quieto();
		final Escolha dele = escolhaDele();
		final int trocaAdv = dele.troca();
		final Golpe golpeAdv = dele.golpe();
		// Mira anatômica: guarda e mira de cada lado (as do selvagem são escolhidas aqui, em segredo)
		guardaJogador = Regiao.de(a.guarda()) == null || !Regras.MIRA_ATIVA ? -1 : a.guarda();
		guardaAdv = Regras.MIRA_ATIVA ? guardaIA() : -1;
		final int miraMinha = Regiao.de(a.regiao()) == null || !Regras.MIRA_ATIVA ? Regiao.TRONCO.ordinal() : a.regiao();
		final int miraAdv = Regras.MIRA_ATIVA ? miraIA() : Regiao.TRONCO.ordinal();
		penaModo = penaRitmo && !penaCriadaAgora ? Math.max(0, Math.min(2, a.pena())) : 0;
		// sem a Mira, o campo "pena" da ação passa a ser o pedido de Embalo (1 = embalar o golpe desta rodada)
		embaloPedido = !Regras.MIRA_ATIVA && a.pena() == 1 && torcidaMinha.acesa();
		if (!Regras.MIRA_ATIVA)
			penaModo = 0;
		meu().acertadoNaRodada = false;
		adv.acertadoNaRodada = false;
		switch (a.tipo()) {
			case "fugir" -> {
				passo(t(desafio == null ? "rinha.fugiu" : desafio.ensina() ? "rinha.deixou_treino" : "rinha.deixou"), null);
				finalizar(desafio == null ? t("rinha.fim.fugiu") : desafio.fraseDeixou != null ? desafio.fraseDeixou
						: t("rinha.fim.deixou", Textos.noMeio(desafio.nome)), EventosRinha.Fim.FUGA);
				return;
			}
			case "captura" -> {
				if (desafio != null) {
					passoFinal(); // galeto dos outros não se captura
					return;
				}
				final String naoDa = temTurmaDePe() ? "rinha.captura.turma" : CapturaPena.naoPodeNaRinha(jogador, entAdv, comoVai(), a.indice());
				if (naoDa != null) {
					passo(t(naoDa), null);
					passoFinal(); // recusa sem gastar a rodada nem a tentativa
					return;
				}
				if (tentarCaptura(a.indice()))
					return;
				vezDele(golpeAdv, miraAdv);
			}
			case "item" -> {
				comer(comida, a.regiao());
				if (trocaAdv >= 0)
					trocarMestre(trocaAdv);
				else
					vezDele(golpeAdv, miraAdv);
			}
			case "troca" -> {
				if (!trocaValida(a.indice())) {
					passoFinal(); // recusa sem gastar o turno: a tela volta a aceitar escolhas
					return;
				}
				if (trocaBloqueada(true) != null) {
					passo(t("rinha.nao_troca", meu().nome(), trocaBloqueada(true)), null);
					passoFinal();
					return;
				}
				trocar(a.indice(), false);
				if (trocaAdv >= 0)
					trocarMestre(trocaAdv);
				else
					vezDele(golpeAdv, miraAdv);
			}
			case "golpe" -> {
				final Combatente m = meu();
				// golpe de troca (Maré de Retirada...): a tela manda o aliado da reserva no campo da região
				reservaEscolhida = a.regiao();
				final boolean valido = a.indice() >= 0 && a.indice() < m.golpes.size() && m.podeUsar(m.golpes.get(a.indice()))
						&& motivo(m.golpes.get(a.indice()), m) == null
						&& (!temTroca(m.golpes.get(a.indice())) || trocaValida(reservaEscolhida));
				if (!valido) {
					passoFinal(); // recusa sem gastar o turno: a tela volta a aceitar escolhas
					return;
				}
				final Golpe meuGolpe = m.golpes.get(a.indice());
				if (trocaAdv >= 0) { // a troca do Mestre acontece antes dos golpes, como a sua
					trocarMestre(trocaAdv);
					if (adv.vivo())
						executar(m, adv, meuGolpe, penaModo == 1, true, miraMinha);
					break;
				}
				if (quieto) {
					executar(m, adv, meuGolpe, penaModo == 1, true, miraMinha);
					vezDele(null, miraAdv);
					break;
				}
				final int vm = m.atrEfetivo(Atributo.VELOCIDADE), va = adv.atrEfetivo(Atributo.VELOCIDADE);
				// quem "age primeiro" ou "por último" vem antes da Agilidade; o golpe embalado também age primeiro (o Mestre
				// usa o Embalo assim que a torcida dele enche)
				final int pm = prioridade(meuGolpe, m) + ((embaloPedido || m.musica) && ofensivo(meuGolpe) ? 1 : 0);
				final int pa = prioridade(golpeAdv, adv) + (torcidaAdv != null && torcidaAdv.acesa() && ofensivo(golpeAdv) ? 1 : 0);
				final boolean euPrimeiro = pm != pa ? pm > pa : maisRapido(vm, va);
				// o Guizo já está na prioridade: ele só toca quando foi por causa dele
				if (euPrimeiro && ofensivo(meuGolpe) && Agrados.guizo(m) && (pm - 1 < pa || pm - 1 == pa && (vm == va || !maisRapido(vm, va))))
					Agrados.tocou(m, ctx);
				if (euPrimeiro) {
					executar(m, adv, meuGolpe, penaModo == 1, true, miraMinha);
					// depois de um golpe de troca, o adversário ataca quem entrou
					if (adv.vivo() && meu().vivo())
						executar(adv, meu(), golpeAdv, false, false, miraAdv);
				} else {
					executar(adv, m, golpeAdv, false, false, miraAdv);
					if (m.vivo() && meu() == m)
						executar(m, adv, meuGolpe, penaModo == 1, true, miraMinha);
				}
			}
			default -> {
				passoFinal();
				return;
			}
		}
		trocaDeGraca = false;
		fimDaRodada();
	}

	/** O que o adversário vai fazer nesta rodada: trocar para o de índice {@code troca} (−1 = não troca) ou usar {@code golpe} (null = está quieto). */
	record Escolha(int rodada, Combatente quem, int troca, @Nullable Golpe golpe) {}

	/** A escolha já feita para esta rodada: quem leva a Luneta vê antes, e ver não muda nada. */
	private @Nullable Escolha escolhida;

	/** Nesta rodada ele não age? */
	private boolean quieto() {
		return chefe != null && chefe.quieto(this) || vaiSeGabar();
	}

	Escolha escolhaDele() {
		if (quieto())
			return new Escolha(turno, adv, -1, null);
		final Golpe outraVez = adv.disco ? adv.golpes.stream().filter(g -> g.id().equals(adv.ultimoGolpe)).findFirst().orElse(null) : null;
		if (outraVez != null) // o Disco Riscado passa por cima de tudo: até do "não repete" do golpe
			return new Escolha(turno, adv, -1, outraVez);
		if (escolhaAdv != null)
			return new Escolha(turno, adv, -1, escolhaAdv.apply(this));
		if (escolhida == null || escolhida.rodada != turno || escolhida.quem != adv || !aindaDa(escolhida))
			escolhida = new Escolha(turno, adv, trocaDoMestre(), escolherGolpeIA());
		return escolhida;
	}

	private boolean aindaDa(Escolha e) {
		return e.troca >= 0 ? advs.get(e.troca).vivo() : Combatente.concentracao(e.golpe) || adv.podeUsar(e.golpe) && motivo(e.golpe, adv) == null;
	}

	/** A vez do outro lado: o golpe que ele escolheu ou, se o chefe está quieto, por que ele não age. */
	private void vezDele(@Nullable Golpe golpe, int mira) {
		if (golpe != null)
			executar(adv, meu(), golpe, false, false, mira);
		else if (adv.vivo() && chefe != null && chefe.quieto(this))
			passo(chefe.porQueNaoAge(this), null);
		else if (adv.vivo()) {
			adv.seGabou = true;
			passo(t("rinha.se_gabou", nomeLado(adv, false)), () -> {
				if (ent(false) != null)
					ent(false).tocar(GaloEntity.EXIBIR);
			});
		}
	}

	/** Exibido (o jeito de brigar do Wukocó): quando o bastão chega ao tamanho máximo, ele perde uma rodada se gabando. */
	boolean vaiSeGabar() {
		return escolhaAdv == null && adv.vivo() && adv.tem("wukoco") && adv.bastao >= Especiais.BASTAO_MAX && !adv.seGabou;
	}

	/** Ajo antes dele, quando nenhum golpe fura a fila? No mote Devagar a Agilidade vale ao contrário. */
	boolean maisRapido(int minha, int dele) {
		return minha == dele ? rnd.nextBoolean() : minha > dele != (mote == Mote.DEVAGAR);
	}

	void fimDaRodada() {
		fase = 0;
		continuarRodada();
	}

	/**
	 * O fim da rodada em fases: estados, efeitos de rodada e contagens. Se um galeto cai no meio, a troca acontece e a
	 * rodada continua da fase em que parou (quem acabou de entrar não sofre o fim dela).
	 */
	private void continuarRodada() {
		while (true) {
			Agrados.cantil(meu(), ctx);
			estourarBombinhas();
			while (!adv.vivo()) // quem entra já ferido pode cair ali mesmo, numa armadilha
				if (!proximoAdv()) {
					vitoria();
					return;
				}
			// antes de escolher quem entra no lugar do que caiu, já se vê o que o chefe virou
			if (chefe != null && meus.stream().anyMatch(Combatente::vivo))
				chefe.olharRisco(this);
			if (!verificarDerrotaMinha())
				return;
			switch (fase++) {
				case 0 -> {
					estadoFimDeRodada(meu(), true);
					estadoFimDeRodada(adv, false);
					olharAsas();
				}
				case 1 -> {
					anatomiaFimDeRodada(meu(), true);
					anatomiaFimDeRodada(adv, false);
					curaDoCampo(meu(), true);
					curaDoCampo(adv, false);
					efeitosDeRodada(meu(), true);
					efeitosDeRodada(adv, false);
					contarArmadilhas(armadilhasMeuLado, meu(), true);
					contarArmadilhas(armadilhasLadoAdv, adv, false);
					olharAsas();
				}
				default -> {
					virarRodada();
					return;
				}
			}
		}
	}

	/** Última fase: contam o clima e a prisão, o fôlego volta e a rodada nova começa. */
	private void virarRodada() {
		for (String fim : campo.contarRodada())
			passo(Campo.fim(lingua, fim), null);
		if (!campo.ativos().isEmpty())
			passo(null, this::ambienteDoCampo, 0);
		for (Combatente c : List.of(meu(), adv)) {
			if (c.presoNovo)
				c.presoNovo = false;
			else if (c.preso > 0 && --c.preso == 0)
				passo(t("rinha.se_soltou", nomeLado(c, c == meu())), null);
			c.chegouAgora = false;
		}
		for (List<Combatente> lado : List.of(meus, advs))
			for (Combatente c : lado) {
				c.jaAgiu = false;
				if (c.semCongelar > 0)
					c.semCongelar--;
			}
		// Pena de Ritmo: vale nas duas próximas oportunidades da equipe
		if (penaRitmo && !penaCriadaAgora && --penaValidade <= 0) {
			penaRitmo = false;
			passo(t("rinha.pena.expirou"), null);
		}
		penaCriadaAgora = false;
		// fôlego da próxima rodada: +20 (Afogamento: −20; Arco de Interferência: nada); a reserva também recupera
		for (Combatente c : meus)
			if (c.vivo())
				c.ganharEnergia(c == meu() ? folegoDaRodada(c) : Regras.ENERGIA_REGEN);
		adv.ganharEnergia(folegoDaRodada(adv));
		for (Combatente c : List.of(meu(), adv)) {
			if ("Afogamento".equals(c.estado))
				Novatos.sofreuEstado(c);
			Novatos.fimDaRodada(c, ctx);
		}
		turno++;
		avisarPrazo();
		if (chefe != null)
			chefe.virarRodada(this);
		passoFinal();
	}

	/** Um pedido com prazo ({@link Desafio.Pedido}): avisa nas três últimas rodadas, na última e quando ele acaba. */
	private void avisarPrazo() {
		if (desafio == null || desafio.pedido == null || desafio.pedido.rodadas() == 0)
			return;
		final int faltam = desafio.pedido.rodadas() - turno + 1; // com esta
		if (faltam == 3 || faltam == 1 || faltam == 0)
			passo(t("pedido.prazo." + faltam, desafio.pedido.rodadas()), null);
	}

	/** Fôlego que o galeto em campo ganha (ou perde) na virada da rodada; o Santuário dos Raios dá mais aos Elétricos. */
	private int folegoDaRodada(Combatente c) {
		final boolean semAr = c.mods.stream().anyMatch(m -> m.semFolego);
		return ("Afogamento".equals(c.estado) ? -Regras.ENERGIA_REGEN : semAr ? 0 : Agrados.folego(c, Regras.ENERGIA_REGEN))
				+ (semAr ? 0 : campo.energiaInicioDaRodada(c.especie));
	}

	/** O galeto do Mestre caiu: entra o próximo da equipe dele. Devolve false se não sobrou ninguém. */
	private boolean proximoAdv() {
		feitos.caiu(adv, meu(), meus);
		int prox = -1;
		for (int i = 0; i < advs.size(); i++)
			if (advs.get(i).vivo()) {
				prox = i;
				break;
			}
		if (prox < 0)
			return false;
		final Combatente caido = adv;
		carimbo(t("rinha.carimbo.nocaute"), 0xFF4A3A);
		passo(t("rinha.caiu", nomeLado(caido, false)), () -> cair(ent(false)), DESMAIO);
		Agrados.derrubou(meu(), ctx);
		caido.sairDeCampo();
		if (seguidas)
			entreLutas(ativoAdv);
		else
			animar(false, Torcida.AZARAO, t("rinha.torcida.azarao")); // a torcida abraça o azarão (só o Mestre tem torcida)
		ativoAdv = prox;
		adv = advs.get(prox);
		adv.entrar();
		adv.chegouAgora = true;
		final Combatente entra = adv;
		if (!ensaio())
			br.galetocraft.captura.Descobertas.encontrar(jogador, entra.especie);
		passo(seguidas ? chamadaDaVez(entra) : chefe != null && entra == chefe.quem ? t("chefe.volta", entra.nome()) : manda(entra),
				() -> entAdv = GerenciadorRinhas.trocarEntidadeAdv(this, entAdv, entra));
		entrada(false);
		dispararArmadilhas(armadilhasLadoAdv, entra);
		Especiais.aoEntrar(entra, ctx);
		Novatos.aoEntrar(entra, ctx);
		cairNoProximo(entra);
		return true;
	}

	/** O que se lê quando entra o adversário de mais uma luta seguida. */
	private String chamadaDaVez(Combatente entra) {
		return ensaio() ? t("rinha.manda", adversario(), entra.nome()) : desafio.seguidas.chamadas().get(ativoAdv);
	}

	/** Numa luta seguida que acaba de começar, a primeira troca do jogador não gasta a vez: ele escolhe quem recebe o que chegou. */
	private boolean trocaDeGraca;

	boolean trocaDeGraca() {
		return trocaDeGraca && trocaBloqueada(true) == null;
	}

	/** Acabou uma das lutas seguidas: ela já paga o que vale, e os que ficaram de pé tomam fôlego para a próxima. Só o Vigor não volta. */
	private void entreLutas(int qual) {
		if (!ensaio()) {
			pagar(qual);
			gravarEquipe();
		}
		if (torcidaAdv != null && torcidaAdv.valor() > 0) { // a torcida de lá era do que caiu
			torcidaAdv.empurrar(-torcidaAdv.valor());
			passo(null, () -> {
				plateiaAdv.ajustar(0);
				plateiaAdv.festa(false);
			}, 0);
		}
		usadosMeu.clear();
		usadosAdv.clear();
		if (meus.stream().noneMatch(Combatente::vivo))
			return;
		for (Combatente c : meus)
			if (c.vivo())
				c.respirar();
		trocaDeGraca = meus.stream().filter(Combatente::vivo).count() > 1;
		passo(t(trocaDeGraca ? "rinha.seguidas.folego_e_troca" : "rinha.seguidas.folego"), null);
	}

	/** Dominó de Osso: o dano que sobrou ao derrubar cai em quem entrou. Se ele também cai, o que ainda sobra vai para o seguinte. */
	private void cairNoProximo(Combatente entra) {
		final int perda = entra.vivo() ? entra.aguenta(sobra) : 0;
		if (perda <= 0)
			return;
		sobra -= perda;
		entra.hp -= perda;
		Agrados.domino(meu(), ctx);
		evento(false, perda, "dano");
		passo(t("agrado.domino.bateu", nomeLado(entra, false), perda), () -> {
			sinal("tranco", false);
			sentirDor(ent(false));
		});
		if (entra.vivo())
			sobra = 0;
		else
			chamaReencarnada(entra, false);
	}

	/** O dano que passou do Vigor de quem o Dominó derrubou, à espera do próximo. */
	private int sobra;
	/** Quem caiu levava a Caixinha de Música: o próximo dos meus entra no Embalo. */
	private boolean tocando;

	/** O meu caiu com as Bombinhas no pescoço: elas estouram em quem está do outro lado, antes de qualquer outra conta. */
	private void estourarBombinhas() {
		final Combatente c = meu();
		if (c.vivo() || !adv.vivo() || !Agrados.vaiEstourar(c))
			return;
		contarQueda(c);
		Agrados.aoCair(c, ItemDeRinha.BOMBINHAS, ctx);
		final int perda = adv.aguenta((int) Math.ceil(adv.vigorDeUm() * Numeros.BOMBINHAS_VIGOR / 100.0 - 1e-9));
		adv.hp -= perda;
		evento(false, perda, "dano");
		passo(t("agrado.bombinhas.bateu", nomeLado(adv, false), perda), () -> {
			sinal("tranco", false);
			sentirDor(ent(false));
		});
		if (adv.vivo())
			return;
		chamaReencarnada(adv, false);
		if (!adv.vivo())
			animar(true, Torcida.NOCAUTE, t("rinha.torcida.nocaute"));
	}

	/** Um dos meus caiu: conta uma vez só. */
	private void contarQueda(Combatente caido) {
		if (caido.caiu)
			return;
		caido.caiu = true;
		carimbo(t("rinha.carimbo.nocaute"), 0xFF4A3A);
		passo(t("rinha.caiu", caido.nome()), () -> cair(ent(true)), DESMAIO);
		if (desafio != null && desafio.pedido != null && desafio.pedido.emPe() && meus.stream().filter(c -> !c.vivo()).count() == 1)
			passo(t("pedido.caiu"), null);
	}

	/** Se o meu ativo caiu: troca obrigatória (se houver outro) ou derrota. Devolve false se a Rinha parou aqui. */
	private boolean verificarDerrotaMinha() {
		if (meu().vivo())
			return true;
		contarQueda(meu());
		if (meus.stream().anyMatch(Combatente::vivo)) {
			trocaObrigatoria = true;
			tocando |= Agrados.aoCair(meu(), ItemDeRinha.CAIXINHA_DE_MUSICA, ctx);
			animar(true, Torcida.AZARAO, t("rinha.torcida.azarao")); // a torcida abraça o azarão
			passo(t("rinha.escolha_o_proximo"), null);
			passoFinal();
		} else {
			passo(t("rinha.todos_cairam"), () -> podePular = true);
			finalizar(desafio == null ? t("rinha.fim.perdeu_no_mato", adv.nome())
					: desafio.frasePerdeu != null ? desafio.frasePerdeu : t("rinha.fim.perdeu", desafio.nome), EventosRinha.Fim.DERROTA);
		}
		return false;
	}

	private void estadoFimDeRodada(Combatente c, boolean meuLado) {
		if (!c.vivo() || c.estado == null || c.chegouAgora)
			return;
		if ("Queimadura".equals(c.estado) || "Envenenamento".equals(c.estado))
			Novatos.sofreuEstado(c);
		switch (c.estado) {
			case "Queimadura" -> {
				final int dano = c.aguenta((int) Math.ceil(c.vigorDeUm() * Regras.QUEIMADURA_POR_RODADA - 1e-9));
				c.hp -= dano;
				evento(meuLado, dano, "dano");
				passo(t("rinha.sofre.queimadura", nomeLado(c, meuLado)), () -> {
					sinal("queimadura", meuLado);
					sentirDor(ent(meuLado));
				});
			}
			case "Envenenamento" -> {
				c.ocorrenciasVeneno++;
				final double fracao = 0.1 * Math.min(3, 1 + (c.ocorrenciasVeneno - 1) / 2);
				final int dano = c.aguenta((int) Math.ceil(c.vigorDeUm() * fracao - 1e-9));
				c.hp -= dano;
				evento(meuLado, dano, "dano");
				passo(t("rinha.sofre.envenenamento", nomeLado(c, meuLado)), () -> {
					sinal("envenenamento", meuLado);
					sentirDor(ent(meuLado));
				});
				// Simbiose Venenosa (Esporocó): cura 10% quando um inimigo sofre dano de veneno
				final Combatente outro = meuLado ? adv : meu();
				if (outro.vivo() && outro.tem("esporoco")) {
					final int cura = outro.curar((int) Math.ceil(outro.vigorDeUm() * Passivas.SIMBIOSE / 100.0 - 1e-9));
					if (cura > 0) {
						outro.passivaAgiu = true;
						evento(!meuLado, cura, "cura");
						passo(t("motor.recuperou_vigor_por", outro.especie.passiva(lingua), nomeLado(outro, !meuLado), cura),
								() -> sinal("cura", !meuLado));
					}
				}
			}
			default -> {
			}
		}
		if (!c.vivo())
			chamaReencarnada(c, meuLado);
	}

	/** Sem acerto na rodada a pressão cai 10; a ruptura dura 2 oportunidades do alvo. */
	private void anatomiaFimDeRodada(Combatente c, boolean meuLado) {
		if (!c.vivo())
			return;
		if (!c.acertadoNaRodada)
			for (int i = 0; i < c.pressao.length; i++)
				if (i != c.rompida)
					c.pressao[i] = Math.max(0, c.pressao[i] - Regiao.DECAIMENTO);
		c.acertadoNaRodada = false;
		if (c.rompida >= 0 && --c.rupturaRestante <= 0) {
			final Regiao r = Regiao.values()[c.rompida];
			c.pressao[c.rompida] = 0;
			c.rompida = -1;
			c.finalizador = false;
			passo(r.t(lingua, "recuperou_se", nomeLado(c, meuLado)), null);
		}
	}

	private boolean trocaValida(int i) {
		return i >= 0 && i < meus.size() && i != ativo && meus.get(i).vivo();
	}

	private void trocar(int i, boolean obrigatoria) {
		final Combatente sai = meu();
		sai.sairDeCampo();
		ativo = i;
		final Combatente entra = meu();
		entra.entrar(); // todo galeto entra em campo com 100/100 de fôlego
		entra.musica = tocando;
		tocando = false;
		entra.chegouAgora = obrigatoria;
		if (!obrigatoria)
			passo(t("rinha.volte", sai.nome()), null);
		passo(chamada(entra), () -> entMeu = GerenciadorRinhas.trocarEntidade(this, entMeu, entra));
		entrada(true);
		agradoAoEntrar();
		dispararArmadilhas(armadilhasMeuLado, entra);
		Especiais.aoEntrar(entra, ctx);
		Novatos.aoEntrar(entra, ctx);
	}

	private void trocarMestre(int i) {
		trocasDoMestre++;
		trocarAdv(i);
	}

	/** O adversário (Mestre) troca por vontade própria (golpe de troca ou desvantagem de elemento). */
	private void trocarAdv(int i) {
		trocarAdv(i, turma != null ? t("rinha.turma.sai", adv.nome()) : t("rinha.chama_de_volta", adversario(), adv.nome()), manda(advs.get(i)));
	}

	/** Entra outro do lado de lá: ninguém manda na turma do mato, ela se reveza sozinha. */
	private String manda(Combatente entra) {
		return turma != null ? t("rinha.turma.entra", entra.nome()) : t("rinha.manda", adversario(), entra.nome());
	}

	/** O chefe sai de campo, e um ajudante luta no lugar dele até cair. Devolve false se não sobrou nenhum de pé. */
	boolean entraAjudante() {
		for (int i = 0; i < advs.size(); i++)
			if (advs.get(i) != adv && advs.get(i).vivo()) {
				trocarAdv(i, t("chefe.chama", adv.nome()), t("chefe.ajudante", advs.get(i).nome()));
				return true;
			}
		return false;
	}

	/** O galeto em campo sai, e entra o seguinte da roda, queiram ou não. Devolve false se não há outro de pé. */
	boolean rodizio(String saiu, java.util.function.Function<Combatente, String> entrou) {
		for (int passo = 1; passo < advs.size(); passo++) {
			final int i = (ativoAdv + passo) % advs.size();
			if (advs.get(i).vivo()) {
				trocarAdv(i, saiu, entrou.apply(advs.get(i)));
				return true;
			}
		}
		return false;
	}

	private void trocarAdv(int i, String saiu, String entrou) {
		final Combatente sai = adv;
		sai.sairDeCampo();
		ativoAdv = i;
		adv = advs.get(i);
		adv.entrar();
		final Combatente entra = adv;
		if (!ensaio())
			br.galetocraft.captura.Descobertas.encontrar(jogador, entra.especie);
		passo(saiu, null);
		passo(entrou, () -> entAdv = GerenciadorRinhas.trocarEntidadeAdv(this, entAdv, entra));
		entrada(false);
		dispararArmadilhas(armadilhasLadoAdv, entra);
		Especiais.aoEntrar(entra, ctx);
		Novatos.aoEntrar(entra, ctx);
	}

	/** Alguém entrou num lado com armadilhas. */
	private void dispararArmadilhas(List<Armadilha> lado, Combatente entra) {
		for (Armadilha a : new ArrayList<>(lado))
			disparar(lado, a, entra);
		if (!entra.vivo())
			chamaReencarnada(entra, lado == armadilhasMeuLado);
	}

	/** Quem ataca de um lado com armadilhas também cai nelas, depois de bater. */
	private void armadilhasNoAtaque(Combatente atk, boolean atkMeu) {
		final List<Armadilha> lado = atkMeu ? armadilhasMeuLado : armadilhasLadoAdv;
		for (Armadilha a : new ArrayList<>(lado))
			if (!a.aFavor())
				disparar(lado, a, atk);
		if (!atk.vivo())
			chamaReencarnada(atk, atkMeu);
	}

	/** A armadilha só gasta carga quando tem o que fazer (veneno em quem já está Envenenado não conta). */
	private void disparar(List<Armadilha> lado, Armadilha a, Combatente quem) {
		if (!quem.vivo() || !MotorSuporte.armadilhaServe(a.efeito(), quem) || !a.aFavor() && Agrados.pulaArmadilha(quem, a.nome(), ctx))
			return;
		final String antes = quem.estado;
		MotorSuporte.dispararArmadilha(a.efeito(), a.nome(), a.fonte(), quem, ctx);
		if (quem.estado != null && !quem.estado.equals(antes) && !meus.contains(quem))
			feitos.deixouEstado();
		if (a.cargas()[0] > 0 && --a.cargas()[0] == 0) {
			lado.remove(a);
			if (!a.aFavor())
				passo(t("rinha.se_desfez", a.nome()), null);
		}
	}

	/** Fim da rodada: o Ninho das Cinzas cura quem está em campo, e as que têm prazo contam. */
	private void contarArmadilhas(List<Armadilha> lado, Combatente c, boolean meuLado) {
		for (Armadilha a : new ArrayList<>(lado)) {
			if (a.efeito().has("cura_rodada") && c.vivo() && !c.chegouAgora && c.hp < c.hpMax) {
				final int cura = c.curar((int) Math.ceil(c.vigorDeUm() * a.efeito().get("cura_rodada").getAsDouble() - 1e-9));
				if (cura > 0) {
					evento(meuLado, cura, "cura");
					passo(t("rinha.recupera", a.nome(), nomeLado(c, meuLado), cura),
							() -> sinal("cura", meuLado));
				}
			}
			if (a.rodadas()[0] > 0 && --a.rodadas()[0] == 0) {
				lado.remove(a);
				passo(t("rinha.acabou", a.nome()), null);
			}
		}
	}

	// ------------------------------------------------------------------ golpes de suporte e campo

	/** O bando de quem luta. Nas lutas seguidas, cada um do outro lado luta por si: os da fila e os que já perderam não são aliados dele. */
	List<Combatente> time(Combatente c) {
		return meus.contains(c) ? meus : seguidas ? List.of(c) : advs;
	}

	private static boolean temTroca(Golpe g) {
		return temTroca(br.galetocraft.dados.Suportes.get().efeito(g.id()));
	}

	private static boolean temTroca(JsonObject sup) {
		if (sup == null)
			return false;
		for (com.google.gson.JsonElement e : sup.getAsJsonArray("efeitos"))
			if ("troca".equals(e.getAsJsonObject().get("tipo").getAsString()))
				return true;
		return false;
	}

	/** Por que o galeto não pode usar este golpe agora ("precisa do Ensolarado"), ou null. */
	String motivo(Golpe g, Combatente usuario) {
		if (Combatente.concentracao(g))
			return null; // sempre dá para recuperar o fôlego
		if (g.id().equals(usuario.ultimoGolpe) && (marca(br.galetocraft.dados.Suportes.get().ataque(g.id()), "nao_repete")
				|| marca(br.galetocraft.dados.Suportes.get().efeito(g.id()), "nao_repete")))
			return t("rinha.motivo.nao_repete");
		if (mote == Mote.SEM_REPETIR && g.id().equals(usuario.ultimoGolpe))
			return t("mote.sem_repetir.nao");
		return naoFunciona(g, usuario);
	}

	/** O mesmo, menos a repetição: na hora do golpe, o último que ele usou já é este. */
	private String naoFunciona(Golpe g, Combatente usuario) {
		for (Modificador m : usuario.mods) {
			if (g.id().equals(m.travaGolpe))
				return t("rinha.motivo.nao_repete_por", m.nome);
			if (m.soAtaca && !ofensivo(g))
				return t("rinha.motivo.so_ataca", m.nome);
		}
		final String doItem = Agrados.naoDeixa(lingua, usuario, g);
		if (doItem != null || ofensivo(g))
			return doItem;
		if (mote == Mote.SEM_SUPORTE)
			return t("mote.sem_suporte.nao");
		final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
		if (sup == null || sup.getAsJsonArray("efeitos").isEmpty())
			return t("rinha.motivo.sem_efeito");
		if (soMudaOClima(sup) && campo.climaFixo)
			return t("mote.chuva.nao");
		final boolean meuLado = meus.contains(usuario);
		if (meuLado && desafio != null && desafio.pedido != null && desafio.pedido.emPe() && ressuscita(sup))
			return t("rinha.item.nao.pedido");
		final String b = MotorSuporte.bloqueio(lingua, sup, usuario, meuLado ? adv : meu(), campo, time(usuario));
		return b == null && temTroca(sup) ? trocaBloqueada(meuLado) : b;
	}

	/** Traz de volta quem caiu? */
	static boolean ressuscita(JsonObject sup) {
		return sup.getAsJsonArray("efeitos").asList().stream().anyMatch(e -> "ressuscita".equals(e.getAsJsonObject().get("tipo").getAsString()));
	}

	/** O golpe não faz mais nada além de chamar um clima? */
	private static boolean soMudaOClima(JsonObject sup) {
		return sup.getAsJsonArray("efeitos").asList().stream().map(com.google.gson.JsonElement::getAsJsonObject)
				.allMatch(e -> "campo".equals(e.get("tipo").getAsString()) && br.galetocraft.dados.Campos.get().def(e.get("campo").getAsString()).clima());
	}

	/** Por que este lado não pode trocar por vontade própria agora, ou null. */
	private String trocaBloqueada(boolean meuLado) {
		if (mote == Mote.SEM_TROCA)
			return t("mote.sem_troca.nao");
		final int n = (meuLado ? meu() : adv).preso;
		return n <= 0 ? null : n == 1 ? t("rinha.motivo.preso.rodada") : t("rinha.motivo.preso.rodadas", n);
	}

	/** Golpe sem dano direto: aplica o efeito estruturado do suportes.json. */
	private void suporte(Combatente atk, Combatente def, Golpe g, boolean atkMeu) {
		final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
		final String b = naoFunciona(g, atk);
		if (b != null) {
			passo(t("rinha.nao_funcionou", b), () -> sinal("falha", atkMeu));
			return;
		}
		suporteNoAr = ensaio() ? null : g.id();
		suporteMeu = atkMeu;
		MotorSuporte.aplicar(sup, g.id(), g.nome(lingua), atk, def, ctx);
		if (suporteNoAr != null) // nada contou o que ele fez: o efeito aparece assim mesmo
			passo(null, null, 1);
	}

	/** Ataque que invoca clima ou santuário (Prisão Abissal, Sepultamento...): vale mesmo se errar. */
	private void invocacaoDoGolpe(Golpe g, Combatente atk) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq != null && atq.has("invoca") && atk.vivo())
			MotorSuporte.invocar(atq.getAsJsonObject("invoca").get("campo").getAsString(), atk, ctx);
	}

	/** Uma linha da narração dos suportes, com o efeito visual no galeto certo. */
	private void mostrar(MotorSuporte.Nota n) {
		final boolean lado = meus.contains(n.quem());
		final MotorSuporte.Visual v = n.visual();
		if (v == MotorSuporte.Visual.FALHA)
			suporteNoAr = null;
		final boolean daPassiva = meu().passivaAgiu || adv.passivaAgiu; // a passiva também tem o dela
		final boolean doGolpe = suporteNoAr != null; // o golpe tem o efeito dele: o sinal de sempre só repetiria
		final ItemDeRinha aVista = v == MotorSuporte.Visual.AGRADO ? Agrados.aVista(lado ? meu() : adv) : null;
		final Runnable efeito = switch (v) {
			case ARMADILHA -> () -> {
				sinal("armadilha", lado);
				sentirDor(ent(lado));
			};
			case CAMPO -> doGolpe ? null : () -> sinal("campo_" + n.campo(), lado);
			case AGRADO -> () -> {
				agradoAgiu++;
				agir(ItemDeRinha.de(n.campo()), lado, n.texto() != null);
				ent(lado).vestir(aVista);
			};
			default -> doGolpe || daPassiva && v != MotorSuporte.Visual.CURA && v != MotorSuporte.Visual.FALHA ? null : () -> sinal(v.name().toLowerCase(java.util.Locale.ROOT), lado);
		};
		final int coroa = Novatos.coroa(lado ? meu() : adv);
		passo(n.texto(), () -> {
			if (efeito != null)
				efeito.run();
			if (ent(lado) != null)
				ent(lado).acenderCoroa(coroa);
		}, v == MotorSuporte.Visual.CAMPO ? ANUNCIO_ATAQUE : n.texto() == null ? 0 : RITMO);
	}

	/** Um pouco do clima e do santuário em cada rodada (estilo "A discreto" do banco). */
	private void ambienteDoCampo() {
		for (String id : campo.ativos())
			sinal("ambiente_" + id, true);
	}

	private void curaDoCampo(Combatente c, boolean meuLado) {
		final double f = campo.curaFimDaRodada(c.especie);
		if (f <= 0 || !c.vivo() || c.chegouAgora || c.hp >= c.hpMax)
			return;
		final int cura = c.curar((int) Math.ceil(c.vigorDeUm() * f - 1e-9));
		if (cura <= 0)
			return;
		evento(meuLado, cura, "cura");
		passo(t("rinha.recupera", Campo.nome(lingua, campo.santuario), nomeLado(c, meuLado), cura),
				() -> sinal("cura", meuLado));
	}

	/** Efeitos de quem está em campo no fim da rodada: marcas, passivas e o que os golpes deixaram; depois a contagem desce. */
	private void efeitosDeRodada(Combatente c, boolean meuLado) {
		if (!c.vivo())
			return;
		if (!c.chegouAgora) {
			final int perdaSelo = Especiais.perdaDoSelo(c);
			if (perdaSelo > 0 && (meuLado ? adv : meu()).tem("cabacoco"))
				(meuLado ? adv : meu()).passivaAgiu = true;
			if (perdaSelo > 0)
				perdaDeRodada(c, meuLado, perdaSelo, t("rinha.perdeu_por", t("motor.marca.selo_da_cabana"), nomeLado(c, meuLado), perdaSelo), "selo");
			final int renovo = Passivas.curaDaRodada(c);
			if (renovo > 0)
				curaDeRodada(meuLado, renovo, t("rinha.recupera", c.especie.passiva(lingua), nomeLado(c, meuLado), renovo));
			// Três Chamas da Vida (Renacocó): a chama vai para o mais ferido do Bando, em campo ou na reserva
			final Combatente frio = Especiais.quemAquece(c, time(c));
			final int calor = frio == null ? 0 : Especiais.aquecer(c, frio);
			if (calor > 0 && frio == c)
				curaDeRodada(meuLado, calor, t("rinha.recupera", c.especie.passiva(lingua), nomeLado(c, meuLado), calor));
			else if (calor > 0)
				passo(t("rinha.recupera", c.especie.passiva(lingua), frio.nome(), calor), () -> sinal("cura", meuLado));
		}
		Especiais.contarRodada(c);
		for (Modificador m : new ArrayList<>(c.mods)) {
			// sem prazo, o que cura, drena ou dá fôlego vale enquanto ele estiver em campo
			if (m.rodadas <= 0 && !m.porRodada() || !c.vivo())
				continue;
			if (m.recemCriado) {
				m.recemCriado = false; // a rodada em que nasceu não conta
				continue;
			}
			if (m.curaRodada > 0 && (m.soSob == null || campo.ativo(m.soSob)) && c.hp < c.hpMax) {
				final int cura = c.curar((int) Math.ceil(c.vigorDeUm() * m.curaRodada - 1e-9));
				if (cura > 0)
					curaDeRodada(meuLado, cura, t("rinha.recupera", m.nome, nomeLado(c, meuLado), cura));
			}
			if (m.folegoRodada > 0) {
				c.ganharEnergia(m.folegoRodada);
				passo(t("rinha.folego_para", m.nome, m.folegoRodada, nomeLado(c, meuLado)),
						() -> sinal("energia", meuLado));
			}
			if (m.drenoRodada > 0) {
				final int perda = c.aguenta((int) Math.ceil(c.vigorDeUm() * m.drenoRodada - 1e-9));
				c.hp -= perda;
				final Combatente dono = m.drenoPara;
				final boolean donoEmCampo = dono != null && dono.vivo() && (dono == meu() || dono == adv);
				final int cura = donoEmCampo ? dono.curar(perda) : 0;
				perdaDeRodada(c, meuLado, perda, cura > 0 ? t("rinha.perdeu_e_recuperou", m.nome, nomeLado(c, meuLado), perda, nomeLado(dono, !meuLado), cura)
						: t("rinha.perdeu_por", m.nome, nomeLado(c, meuLado), perda), "dreno");
			}
			if (m.rodadas <= 0 || --m.rodadas > 0)
				continue;
			c.mods.remove(m);
			if (m.danoAtrasado > 0 && c.vivo()) {
				final int perda = c.aguenta(m.danoAtrasado);
				c.hp -= perda;
				perdaDeRodada(c, meuLado, perda, t("rinha.eco", m.nome, nomeLado(c, meuLado), perda), "eco");
			} else if (c.vivo())
				passo(t("rinha.acabou", m.nome), null);
		}
	}

	private void curaDeRodada(boolean meuLado, int cura, String texto) {
		evento(meuLado, cura, "cura");
		passo(texto, () -> sinal("cura", meuLado));
	}

	/** O Vigor já desceu: mostra a perda e, se ele caiu, tenta a Chama Reencarnada. */
	private void perdaDeRodada(Combatente c, boolean meuLado, int perda, String texto, String sinal) {
		evento(meuLado, perda, "dano");
		passo(texto, () -> {
			sinal(sinal, meuLado);
			sentirDor(ent(meuLado));
		});
		if (!c.vivo())
			chamaReencarnada(c, meuLado);
		Novatos.olharAsa(c, ctx);
	}

	/** A ponte entre o motor dos suportes e esta Rinha. */
	private final class Ctx implements MotorSuporte.Contexto {
		@Override
		public Campo campo() {
			return campo;
		}

		@Override
		public List<Combatente> time(Combatente c) {
			return Rinha.this.time(c);
		}

		@Override
		public boolean emCampo(Combatente c) {
			return c == meu() || c == adv;
		}

		@Override
		public Textos.Lingua lingua() {
			return lingua;
		}

		@Override
		public String nome(Combatente c) {
			return nomeLado(c, meus.contains(c));
		}

		@Override
		public boolean esquivou(Combatente atk, Combatente def) {
			return Rinha.this.esquivou(atk, def);
		}

		@Override
		public double sorteio() {
			return rnd.nextDouble();
		}

		@Override
		public void nota(MotorSuporte.Nota n) {
			mostrar(n);
		}

		@Override
		public Combatente adversario(Combatente c) {
			return c == meu() ? adv : c == adv ? meu() : null;
		}

		@Override
		public Combatente trocarPorGolpe(Combatente usuario) {
			if (meus.contains(usuario)) {
				final int quem = trocaValida(reservaEscolhida) ? reservaEscolhida : maisInteiro(meus, usuario);
				if (quem < 0 || trocaBloqueada(true) != null)
					return null;
				trocar(quem, false);
				return meu();
			}
			final int melhor = seguidas ? -1 : maisInteiro(advs, adv); // o Mestre manda o da reserva com mais Vigor
			if (melhor < 0 || trocaBloqueada(false) != null)
				return null;
			trocarAdv(melhor);
			return adv;
		}

		@Override
		public void armar(Combatente usuario, String fonte, String nome, JsonObject efeito) {
			final boolean meuLado = meus.contains(usuario);
			// Círculo de Rebentos: armadilha a favor, no próprio lado
			final boolean proprio = efeito.has("lado") && "proprio".equals(efeito.get("lado").getAsString());
			final boolean noMeu = meuLado == proprio;
			final List<Armadilha> lado = noMeu ? armadilhasMeuLado : armadilhasLadoAdv;
			lado.removeIf(a -> a.fonte().equals(fonte)); // não acumula: renova
			lado.add(new Armadilha(fonte, nome, efeito, new int[] { efeito.has("cargas") ? efeito.get("cargas").getAsInt() : 0 },
					new int[] { !efeito.has("rodadas") ? 0 : efeito.get("rodadas").getAsInt() + (efeito.has("recebido") ? 1 : 0) })); // a Guarda da Aurora não conta a rodada em que nasceu
			mostrar(new MotorSuporte.Nota(t("rinha.armadilha." + (!proprio ? meuLado ? "adversario" : "bando"
					: efeito.has("cura_rodada") ? "propria.cura" : efeito.has("recebido") ? "propria.guarda" : "propria.ajuda"), nome),
					noMeu ? meu() : adv, proprio ? MotorSuporte.Visual.BUFF : MotorSuporte.Visual.ARMADILHA));
		}

		@Override
		public boolean limparArmadilhas(Combatente usuario, JsonObject efeito) {
			final List<Armadilha> lado = meus.contains(usuario) ? armadilhasMeuLado : armadilhasLadoAdv;
			final boolean havia = lado.removeIf(a -> !a.aFavor()); // o que ajuda fica
			if (havia || !marca(efeito, "silencioso"))
				mostrar(new MotorSuporte.Nota(havia ? t("rinha.armadilhas_removidas", nome(usuario)) : t("rinha.armadilhas_nenhuma"), usuario, havia ? MotorSuporte.Visual.CURA : MotorSuporte.Visual.FALHA));
			return havia;
		}

		@Override
		public void dispararArmadilhas(Combatente alvo) {
			final List<Armadilha> lado = meus.contains(alvo) ? armadilhasMeuLado : armadilhasLadoAdv;
			for (Armadilha a : new ArrayList<>(lado))
				if (!a.aFavor())
					disparar(lado, a, alvo);
		}

		@Override
		public boolean darEstado(Combatente alvo, String estado) {
			return aplicarEstado(alvo, meus.contains(alvo), estado, true);
		}

		@Override
		public void torcida(Combatente quem, int quanto, String golpe) {
			if (quanto > 0)
				animar(meus.contains(quem), quanto, golpe);
			else
				esfriar(meus.contains(quem), -quanto);
		}
	}

	/** O adversário segue o hábito da espécie; fora dele, cura se estiver mal, se concentra sem fôlego ou ataca ao acaso. */
	Golpe escolherGolpeIA() {
		// treino: o Mestre demonstra o golpe escolhido na primeira oportunidade válida (aprendiz em campo e fôlego)
		if (faltaDemonstrar())
			for (Golpe g : adv.golpes)
				if (g.id().equals(desafio.golpe.id()) && adv.podeUsar(g) && naoFunciona(g, adv) == null)
					return g;
		if (chefe != null && adv == chefe.quem && chefe.escolher(this) instanceof Golpe dele && naoFunciona(dele, adv) == null) // o Silêncio do Selo também trava o dele
			return dele;
		if (comandante != null && (comandante.naoPerdoa() || comandante.esperteza() > 0)) {
			final Golpe certeiro = Comandante.melhor(this, adv, meu());
			if (certeiro != null && (comandante.naoPerdoa() && Comandante.dano(this, adv, meu(), certeiro) >= meu().hp
					|| comandante.esperteza() > 0 && rnd.nextDouble() < comandante.esperteza()))
				return certeiro;
		}
		final Golpe habitual = habito();
		if (habitual != null)
			return habitual;
		final List<Golpe> dano = new ArrayList<>(), curas = new ArrayList<>();
		Golpe concentracao = null;
		for (Golpe g : adv.golpes) {
			if (Combatente.concentracao(g))
				concentracao = g;
			else if (adv.podeUsar(g) && motivo(g, adv) == null) {
				if (ofensivo(g))
					dano.add(g);
				else if (curaQuemUsa(g))
					curas.add(g);
			}
		}
		if (!curas.isEmpty() && adv.hp < adv.hpMax * 0.4 && rnd.nextBoolean())
			return curas.get(rnd.nextInt(curas.size()));
		// Mestre (balanceamento de 29/11): de vez em quando usa um suporte que ainda não está valendo; o indomado não
		if (comandante != null && rnd.nextDouble() < comandante.suporte()) {
			final Golpe sup = suporteUtilIA();
			if (sup != null)
				return sup;
		}
		if (dano.isEmpty() || (concentracao != null && adv.energia < 30 && rnd.nextInt(3) == 0))
			return concentracao != null ? concentracao : adv.golpes.get(0);
		return dano.get(rnd.nextInt(dano.size()));
	}

	/** O golpe que o hábito da espécie pede agora, ou null (nenhuma regra vale, ou falta fôlego). */
	private Golpe habito() {
		final br.galetocraft.dados.Habito h = adv.especie.habito();
		if (h == null)
			return null;
		for (br.galetocraft.dados.Habito.Regra r : h.regras()) {
			if (!MotorSuporte.condicao(r.quando(), adv, meu(), campo))
				continue;
			final Golpe g = r.golpes().isEmpty() ? porJeito(r.usa()) : r.golpes().stream()
					.flatMap(id -> adv.golpes.stream().filter(x -> x.id().equals(id))).filter(this::habitoPode).findFirst().orElse(null);
			if (g != null)
				return g;
		}
		return null;
	}

	/** Um suporte do hábito não se repete em duas ações seguidas nem sai enquanto o efeito anterior ainda vale. */
	private boolean habitoPode(Golpe g) {
		return adv.podeUsar(g) && motivo(g, adv) == null && (ofensivo(g) || Combatente.concentracao(g) || !g.id().equals(adv.ultimoGolpe) && !jaVale(g));
	}

	private Golpe porJeito(String jeito) {
		final List<Golpe> ataques = adv.golpes.stream().filter(g -> ofensivo(g) && motivo(g, adv) == null).toList();
		final List<Golpe> agora = ataques.stream().filter(adv::podeUsar).toList();
		final java.util.Comparator<Golpe> forca = java.util.Comparator.comparingInt(Rinha::forca), preco = java.util.Comparator.comparingInt(adv::custo);
		return switch (jeito) {
			case "mais_forte" -> agora.stream().max(forca).orElse(null);
			case "mais_barato" -> agora.stream().min(preco.thenComparing(forca.reversed())).orElse(null);
			case "mais_caro" -> { // junta fôlego até poder pagar
				final Golpe g = ataques.stream().max(preco.thenComparing(forca)).orElse(null);
				yield g == null || adv.podeUsar(g) ? g : adv.golpes.stream().filter(Combatente::concentracao).findFirst().orElse(null);
			}
			case "outro_elemento" -> {
				final List<Golpe> l = agora.stream().filter(g -> g.elemento() != null && g.elemento() != Elemento.NEUTRO
						&& !g.elemento().name().equals(adv.ultimoElemento)).toList();
				yield l.isEmpty() ? null : l.get(rnd.nextInt(l.size()));
			}
			case "fisico", "magico" -> agora.stream().filter(g -> jeito.equals(g.categoria())).max(forca).orElse(null);
			case "repete" -> meu().acoesEmCampo == 0 ? null : agora.stream().filter(g -> g.id().equals(adv.ultimoGolpe)).findFirst().orElse(null);
			default -> throw new IllegalStateException("hábito desconhecido: " + jeito);
		};
	}

	/** Força para comparar golpes: o poder do cartão, contando os acertos certos. */
	private static int forca(Golpe g) {
		return br.galetocraft.dados.Suportes.get().poderInteiro(g.id(), g.poder());
	}

	/** Suporte que recupera o Vigor de quem usa (Reacender, Pólen Revigorante...). */
	static boolean curaQuemUsa(Golpe g) {
		final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
		if (sup != null)
			for (com.google.gson.JsonElement el : sup.getAsJsonArray("efeitos"))
				if ("cura".equals(el.getAsJsonObject().get("tipo").getAsString()))
					return true;
		return false;
	}

	/** Um suporte do Mestre que pode ser usado agora e ainda não está valendo (sem troca nem ajuda para quem entra). */
	private Golpe suporteUtilIA() {
		final List<Golpe> l = new ArrayList<>();
		for (Golpe g : adv.golpes) {
			final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
			if (sup == null || ofensivo(g) || Combatente.concentracao(g) || !adv.podeUsar(g) || motivo(g, adv) != null || temTroca(sup))
				continue;
			if (!jaVale(g))
				l.add(g);
		}
		return l.isEmpty() ? null : l.get(rnd.nextInt(l.size()));
	}

	/** O suporte seria desperdiçado agora: o efeito dele já está valendo, ou é cura e ele está quase inteiro. */
	private boolean jaVale(Golpe g) {
		boolean soCura = true;
		for (com.google.gson.JsonElement el : br.galetocraft.dados.Suportes.get().efeito(g.id()).getAsJsonArray("efeitos")) {
			final JsonObject e = el.getAsJsonObject();
			final String tipo = e.get("tipo").getAsString();
			if (tipo.equals("armadilha") && (e.has("lado") && !e.has("recebido")
					|| (e.has("lado") ? armadilhasLadoAdv : armadilhasMeuLado).stream().anyMatch(a -> a.fonte().equals(g.id())))
					|| tipo.equals("ilusao") && adv.ilusao
					|| tipo.equals("adaptar") && !Novatos.podeAdaptar(adv, meu())
					|| tipo.equals("acorda_asa") && adv.asa
					|| tipo.equals("estado") && !e.has("alvo") && Novatos.imune(meu(), e.get("estado").getAsString())
					|| tipo.equals("campo") && campo.ativo(e.get("campo").getAsString())
					|| tipo.equals("estado") && !e.has("alvo") && (meu().estado != null || meu().semCongelar > 0 && "Congelamento".equals(e.get("estado").getAsString())))
				return true;
			soCura &= tipo.startsWith("cura");
		}
		return soCura && adv.hp > adv.hpMax * 0.7
				|| adv.mods.stream().anyMatch(m -> m.fonte.startsWith(g.id())) || meu().mods.stream().anyMatch(m -> m.fonte.startsWith(g.id()))
				|| adv.protecoes.stream().anyMatch(p -> p.fonte.equals(g.id()));
	}

	/** Quantas vezes o Mestre já trocou por vontade própria neste treino. */
	int trocasDoMestre;
	static final int TROCAS_DO_MESTRE = 2;

	/**
	 * O Mestre (3 contra 3) tira do campo um galeto em desvantagem de elemento quando tem outro melhor, até 2 vezes por
	 * treino. Só depois que o galeto agiu uma vez e nunca antes de demonstrar o golpe do treino. −1 = não troca.
	 */
	int trocaDoMestre() {
		if (advs.size() < 2 || seguidas || turma != null || mote == Mote.SEM_TROCA || trocasDoMestre >= (comandante == null ? TROCAS_DO_MESTRE : comandante.trocas()) || adv.preso > 0 || adv.acoesEmCampo == 0
				|| faltaDemonstrar())
			return -1;
		int melhor = -1;
		double nota = vantagem(adv);
		if (nota >= 0)
			return -1;
		for (int i = 0; i < advs.size(); i++)
			if (advs.get(i) != adv && advs.get(i).vivo() && vantagem(advs.get(i)) > nota) {
				melhor = i;
				nota = vantagem(advs.get(i));
			}
		return melhor;
	}

	/** Vantagem de elemento contra o meu galeto em campo: o quanto bate nele menos o quanto apanha dele. */
	double vantagem(Combatente c) {
		return bate(c.especie, meu().especie) - bate(meu().especie, c.especie);
	}

	/** O mesmo, de um dos meus contra quem está em campo do lado de lá. */
	double vantagemDe(Combatente c) {
		return bate(c.especie, adv.especie) - bate(adv.especie, c.especie);
	}

	private static double bate(br.galetocraft.dados.Especie quem, br.galetocraft.dados.Especie alvo) {
		return quem.elementos().stream().mapToDouble(e -> Regras.multiplicadorElemental(DadosGaletocraft.get(), e, alvo)).max().orElse(1);
	}

	/** A chave da frase que tem uma versão para cada estado negativo. */
	private static String doEstado(String chave, String estado) {
		return chave + estado.toLowerCase(java.util.Locale.ROOT);
	}

	private String nomeLado(Combatente c, boolean meuLado) {
		return meuLado || c.nomeProprio != null ? c.nome() : desafio != null ? t("motor.nome.de", c.nome(), Textos.de(lingua, desafio.curto)) : t("motor.nome.indomado", c.nome());
	}

	/** Treino: o aprendiz está em campo e o Mestre ainda não demonstrou o golpe. */
	private boolean faltaDemonstrar() {
		return desafio != null && desafio.ensina() && !desafio.demonstrado && meu() == desafio.aprendiz;
	}

	private boolean demonstracao(Golpe g, boolean atkMeu) {
		return desafio != null && desafio.ensina() && !atkMeu && !desafio.demonstrado && g.id().equals(desafio.golpe.id());
	}

	/** Uma ação inteira, de quem quer que seja (os testes chamam direto). */
	void executar(Combatente atk, Combatente def, Golpe cartao, boolean usarPena, boolean atkMeu, int mira) {
		if (!atk.vivo() || !def.vivo())
			return;
		usarGolpe(atk, def, cartao, usarPena, atkMeu, mira);
		olharAsas();
	}

	/** Quem está em campo perdeu Vigor de um jeito ou de outro (o preço, o tranco, o estado): a asa do Vésperon pode ter acordado. */
	private void olharAsas() {
		Novatos.olharAsa(meu(), ctx);
		Novatos.olharAsa(adv, ctx);
	}

	private void usarGolpe(Combatente atk, Combatente def, Golpe cartao, boolean usarPena, boolean atkMeu, int mira) {
		final Golpe g = Novatos.comoSai(cartao, atk, def);
		atk.disco = false;
		feitos.vaiAgir(def);
		atk.ultimaCategoria = null; // só conta o golpe que foi executado de verdade
		atk.comecarAcao();
		atk.jaAgiu = true;
		// Congelamento: perde a vez, e o gelo quebra
		if ("Congelamento".equals(atk.estado)) {
			atk.limparEstado();
			passo(t("rinha.congelado", nomeLado(atk, atkMeu)), () -> {
				sinal("gelo_quebrou", atkMeu);
			});
			Novatos.avisarVencido(atk, "Congelamento", ctx);
			return;
		}
		// Partitura das Marés: quem ouviu a melodia inteira perde a vez
		if (atk.encantado) {
			atk.encantado = false;
			passo(t("rinha.encantado", nomeLado(atk, atkMeu)), () -> sinal("encantado", atkMeu));
			return;
		}
		if (!atk.podeUsar(g)) {
			passo(t("rinha.sem_folego", nomeLado(atk, atkMeu), g.nome(lingua)), null);
			return;
		}
		if ("Paralisia".equals(atk.estado) || "Tontura".equals(atk.estado))
			Novatos.sofreuEstado(atk);
		if ("Paralisia".equals(atk.estado) && rnd.nextDouble() < Regras.PARALISIA_CHANCE) {
			passo(t("rinha.em_choque", nomeLado(atk, atkMeu)),
					() -> sinal("paralisia", atkMeu));
			return;
		}
		atk.folegoCheio = atk.energia >= Regras.ENERGIA_MAX;
		atk.folegoGasto = atk.preco(g);
		atk.energia -= atk.custo(g);
		atk.resguardado = false; // agiu de novo
		atk.gengibre &= Combatente.concentracao(g);
		if ("Tontura".equals(atk.estado) && !Combatente.concentracao(g) && rnd.nextDouble() < Regras.TONTURA_CHANCE) {
			int autodano = 0;
			if (g.causaDano() && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria()))) {
				autodano = atk.aguenta((int) Math.ceil(danoBruto(atk, def, g) * Regras.TONTURA_AUTODANO));
				atk.hp -= autodano;
				evento(atkMeu, autodano, "dano");
			}
			passo(autodano > 0 ? t("rinha.tonto_perdeu", nomeLado(atk, atkMeu), autodano) : t("rinha.tonto", nomeLado(atk, atkMeu)),
					() -> {
						sinal("tontura", atkMeu);
						sentirDor(ent(atkMeu));
					});
			if (!atk.vivo())
				chamaReencarnada(atk, atkMeu);
			atk.contarAcao(false);
			atk.folegoGasto = 0;
			return;
		}
		if (!atkMeu) {
			golpesVistosAdv.computeIfAbsent(atk, c -> new java.util.LinkedHashSet<>()).add(cartao);
			ultimoGolpeDe = atk;
			ultimoGolpeAdv = cartao;
			// o golpe demonstrado no treino não é da espécie do Mestre: não entra no Galetário dela
			if (!ensaio() && (desafio == null || !desafio.ensina() || !g.id().equals(desafio.golpe.id())))
				br.galetocraft.captura.Descobertas.verGolpe(jogador, adv.especie, g.id());
		}
		final boolean ofensivo = ofensivo(g);
		atk.lembrarGolpe(g);
		// Torcida: o valor vale nesta ação (Cabeçada de Basalto); o Embalo sai se o jogador pediu (o Mestre usa já)
		final Torcida tor = torcida(atkMeu);
		atk.torcida = tor == null ? -1 : tor.valor();
		final boolean musica = ofensivo && atk.musica; // a Caixinha de Música embala de graça
		if (musica || ofensivo && tor != null && tor.acesa() && (!atkMeu || embaloPedido)) {
			atk.musica = false;
			if (!musica)
				tor.usar();
			if (atkMeu) {
				embaloPedido = false;
				salvarTorcida();
				if (chefe != null)
					chefe.aoEmbalar(this);
			}
			atk.embalado = true;
			final Plateia pl = plateia(atkMeu);
			carimbo(t("rinha.carimbo.embalo"), 0xFFD54A);
			passo(t("rinha.embalo", nomeLado(atk, atkMeu)), () -> {
				sinal("embalo", atkMeu);
				pl.fogos();
				if (atkMeu)
					Caderneta.marcar(jogador, Caderneta.Meta.EMBALO);
			}, ANUNCIO_ATAQUE);
		}
		final ClipesRinha.Clipe clipe = ClipesRinha.toca(atk.id(), g);
		final int estaAcao = ++acao;
		oAnuncio = true;
		final boolean quartoGolpe = atkMeu && usadosMeu.size() == 3 && !Combatente.concentracao(g) && !usadosMeu.contains(g.id());
		passo(ofensivo && Regras.MIRA_ATIVA ? t("rinha.usou_em", nomeLado(atk, atkMeu), g.nome(lingua), Regiao.values()[mira].comPreposicao(lingua))
				: t("rinha.usou", nomeLado(atk, atkMeu), g.nome(lingua)), () -> {
			// o corpo faz o gesto do golpe: no lugar, ou indo até o adversário se for de contato
			gestoDaAcao = clipe;
			comecarGesto(clipe, ent(atkMeu), ent(!atkMeu), ateABatida(estaAcao));
			if (ent(atkMeu) != null)
				Vozes.tocar(Vozes.Som.CHAMADO, mundo, ent(atkMeu), ent(atkMeu).especie(), 1);
			final int falta = ateABatida(estaAcao);
			if (falta > 0)
				efeito(g.id(), ent(atkMeu), ent(!atkMeu), RedeRinha.Momento.COMECOU, falta, 1);
			if (quartoGolpe)
				Caderneta.marcar(jogador, Caderneta.Meta.INEDITO);
		}, clipe.impacto());
		// treino, golpe sem dano direto: basta o aprendiz em campo ver a execução
		if (demonstracao(g, atkMeu) && !ofensivo && def == desafio.aprendiz) {
			desafio.demonstrado = true;
			passo(t("rinha.treino.viu", def.nome(), g.nome(lingua)),
					() -> sinal("treino", true));
		}

		if (g != cartao)
			passo(t("rinha.saiu_com", g.nome(lingua), g.elemento().nome(lingua)), null);
		// golpe que o bando ainda não usou nesta Rinha anima a torcida (variar o kit compensa)
		if (!Combatente.concentracao(g) && (atkMeu ? usadosMeu : usadosAdv).add(g.id()))
			animar(atkMeu, Torcida.INEDITO, t("rinha.torcida.inedito"));
		final List<Modificador> contamSuporte = atk.mods.stream().filter(m -> m.suportes > 0).toList();
		try {
			if (Combatente.concentracao(g)) {
				atk.ganharEnergia(Regras.ENERGIA_CONCENTRACAO);
				String folego = "rinha.folego";
				if (atk.estado != null && rnd.nextDouble() < Regras.CONCENTRACAO_LIMPA) {
					folego = doEstado("rinha.folego_livrou.", atk.estado);
					atk.limparEstado();
				}
				aBatida = true;
				passo(t(folego, nomeLado(atk, atkMeu)), () -> bater(g.id(), atkMeu, 1));
				Agrados.cuia(atk, ctx);
				if (atkMeu && !penaRitmo && Regras.MIRA_ATIVA) {
					penaRitmo = true;
					penaValidade = 2;
					penaCriadaAgora = true;
					passo(t("rinha.pena.ganhou"), null);
				}
				return;
			}
			if (!ofensivo) {
				suporte(atk, def, g, atkMeu);
				atk.resguardado = turno <= Regras.RESGUARDO_ATE && !Combatente.concentracao(g) && ctx.emCampo(atk);
				return;
			}
			atacar(atk, def, g, usarPena, atkMeu, mira);
		} finally {
			// clima ou santuário integrado ao golpe: vale na execução, mesmo se errar ou o alvo cair
			invocacaoDoGolpe(g, atk);
			// Partitura das Marés: a nota do golpe entra no fim da ação
			Especiais.nota(g, atk, def, ctx);
			// quem ataca de um lado com armadilhas cai nelas; depois disso o Relé Luminoso volta para a reserva
			if (ofensivo && ctx.emCampo(atk) && atk.vivo())
				armadilhasNoAtaque(atk, atkMeu);
			if (bateuEVolta) {
				bateuEVolta = false;
				if (atk.vivo() && ctx.emCampo(atk) && time(atk).stream().anyMatch(c -> c != atk && c.vivo())) {
					final String preso = trocaBloqueada(atkMeu);
					if (preso != null)
						passo(t("rinha.nao_voltou", nomeLado(atk, atkMeu), preso), null);
					else
						ctx.trocarPorGolpe(atk);
				}
			}
			// só gasta a contagem de "próximos golpes de suporte" o que já valia neste
			if (!ofensivo && !Combatente.concentracao(g))
				atk.gastar(contamSuporte);
			atk.ultimoElemento = g.elemento() == null ? null : g.elemento().name();
			atk.contarAcao(ofensivo);
			atk.folegoGasto = 0;
			feitos.agiu(atk, def, g, meus);
			atk.embalado = false;
			if (atk.vivo() && ctx.emCampo(atk))
				Agrados.usou(atk, g, ctx);
			for (Combatente c : List.of(atk, def))
				if (ctx.emCampo(c))
					Agrados.cantil(c, ctx);
		}
	}

	/** Relé Luminoso acertou: o usuário volta para a reserva no fim da ação. */
	private boolean bateuEVolta;

	/** O aliado vivo da reserva com mais Vigor (em %), ou −1. */
	private static int maisInteiro(List<Combatente> time, Combatente fora) {
		int melhor = -1;
		for (int i = 0; i < time.size(); i++) {
			final Combatente c = time.get(i);
			if (c != fora && c.vivo() && (melhor < 0 || MotorSuporte.fracaoVigor(c) > MotorSuporte.fracaoVigor(time.get(melhor))))
				melhor = i;
		}
		return melhor;
	}

	static boolean ofensivo(Golpe g) {
		return g.causaDano() && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria()));
	}

	// ------------------------------------------------------------------ Torcida do Terreiro

	/** A torcida de um lado: a do jogador, ou a do Mestre (null contra indomado). */
	Torcida torcida(boolean meuLado) {
		return meuLado ? torcidaMinha : torcidaAdv;
	}

	private void salvarTorcida() {
		if (!ensaio() && mote != Mote.TORCIDA) // a Torcida do mote é só desta Rinha: a do jogador espera como estava
			torcidaMinha.salvar(jogador);
	}

	private Plateia plateia(boolean meuLado) {
		return meuLado ? plateiaMinha : plateiaAdv;
	}

	/**
	 * O espetáculo de um lado anima a torcida dele. Cada ganho vira um ponto flutuando na tela ("+20 golpe inédito")
	 * e a plateia de galinhas comemora no mundo, no mesmo passo; ao encher, acende o Embalo e a plateia faz festa.
	 */
	private void animar(boolean meuLado, int pontos, String motivo) {
		final Torcida t = torcida(meuLado);
		if (t == null)
			return;
		final int antes = t.valor();
		final boolean encheu = t.empurrar(pontos);
		final int ganho = t.valor() - antes;
		if (ganho <= 0)
			return; // cheia: espera o Embalo
		if (meuLado)
			salvarTorcida();
		eventoTorcida(meuLado, ganho, motivo);
		final Plateia pl = plateia(meuLado);
		final int valor = t.valor();
		passo(null, () -> {
			pl.ajustar(valor);
			pl.comemorar(ganho);
		}, 0);
		if (encheu)
			passo(meuLado ? t("rinha.torcida.festa.sua") : desafio != null ? t("rinha.torcida.festa.dele", Textos.de(lingua, desafio.curto)) : t("rinha.torcida.festa.adversaria"), () -> {
						pl.festa(true);
						som(ent(meuLado), SoundEvents.PLAYER_LEVELUP, 1.4f);
					});
	}

	/** Esfria a torcida de um lado (Cinza nos Olhos). */
	private void esfriar(boolean meuLado, int pontos) {
		final Torcida t = torcida(meuLado);
		if (t == null || t.valor() == 0)
			return;
		final int antes = t.valor();
		t.empurrar(-pontos);
		if (meuLado)
			salvarTorcida();
		eventoTorcida(meuLado, t.valor() - antes, t("rinha.torcida.esfriou"));
		final Plateia pl = plateia(meuLado);
		passo(t(meuLado ? "rinha.torcida.esfriou.sua" : "rinha.torcida.esfriou.adversaria"), () -> pl.festa(false));
	}

	/** Guarda o ganho (ou a perda) para a tela mostrar flutuando ao lado da barra da torcida. */
	private void eventoTorcida(boolean meuLado, int pontos, String motivo) {
		final JsonObject e = new JsonObject();
		e.addProperty("id", ++idTorcida);
		e.addProperty("meu", meuLado);
		e.addProperty("pontos", pontos);
		e.addProperty("motivo", motivo);
		eventosTorcida.add(e);
		while (eventosTorcida.size() > 8)
			eventosTorcida.remove(0);
	}

	private static JsonObject torcidaJson(Torcida t) {
		final JsonObject j = new JsonObject();
		j.addProperty("valor", t.valor());
		j.addProperty("ponta", Torcida.PONTA);
		j.addProperty("acesa", t.acesa());
		return j;
	}

	private boolean esquivou(Combatente atk, Combatente def) {
		if (Agrados.naoErra(atk) || def.semEsquiva() || rnd.nextDouble() * 100 >= chanceEsquiva(atk, def))
			return false;
		aoEsquivar(def);
		return true;
	}

	/** Chance de esquiva em %: a de todo galeto (5 a 10, pela Agilidade) mais a dos golpes e passivas, até 75. */
	private static double chanceEsquiva(Combatente atk, Combatente def) {
		return Math.min(Combatente.TETO_ESQUIVA, Regras.chanceEsquiva(atk.atrEfetivo(Atributo.VELOCIDADE), def.atrEfetivo(Atributo.VELOCIDADE))
				+ def.esquivaExtra());
	}

	private void aoEsquivar(Combatente def) {
		if (meus.contains(def))
			feitos.esquivou(def);
		if (def.tem("cocorion"))
			def.bonusDanca = true;
		def.passivaAgiu |= def.bonusDanca;
		MotorSuporte.aoEsquivar(def, ctx);
		animar(meus.contains(def), Torcida.ESQUIVA, t("rinha.torcida.esquiva"));
	}

	/** Dano do golpe sem Mira, Guarda nem passivas (usado pela Tontura). */
	int danoBruto(Combatente atk, Combatente def, Golpe g) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final boolean fisico = "fisico".equals(g.categoria());
		final int ataque = atk.atrEfetivo(fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO);
		final int defesa = def.atrEfetivo(fisico ? Atributo.DEFESA_FISICA : Atributo.DEFESA_MAGICA);
		return Regras.danoElemental(Regras.danoBasico(g.poder(), ataque, defesa, Regras.fatorNivel(d, atk.individuo.nivel())),
				Regras.multiplicadorElemental(d, g.elemento(), def.especie));
	}

	private static boolean marca(JsonObject regras, String chave) {
		return regras != null && regras.has(chave) && regras.get(chave).getAsBoolean();
	}

	private static double numero(JsonObject regras, String chave, double padrao) {
		return regras != null && regras.has(chave) ? regras.get(chave).getAsDouble() : padrao;
	}

	/**
	 * Ordem da rodada: +1 age primeiro, −1 age por último, 0 decide a Agilidade. Soma a regra do golpe (Gota Disparada, Guarda do
	 * Tatu, Pisada de Lastro) e o que já está no galeto (Caçada Cortavento, Pisão Sísmico).
	 */
	int prioridade(Golpe g, Combatente usuario) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		int p = marca(atq, "prioridade") || marca(br.galetocraft.dados.Suportes.get().efeito(g.id()), "prioridade")
				|| atq != null && atq.has("prioridade_sob") && campo.ativo(atq.get("prioridade_sob").getAsString())
				|| MotorSuporte.valeSe(atq, "prioridade_se", usuario, ctx.adversario(usuario), campo) ? 1 : 0;
		if (marca(atq, "por_ultimo"))
			p--;
		if (ofensivo(g) && usuario.contamAtaque("fisico".equals(g.categoria())).stream().anyMatch(m -> m.agePrimeiro))
			p++;
		if (ofensivo(g) && Agrados.guizo(usuario))
			p++;
		if (usuario.mods.stream().anyMatch(m -> m.ageDepois))
			p -= 2;
		return p;
	}

	/** O atributo que dá a força: o Ataque do tipo do golpe, ou uma das defesas (o golpe de corpo e o Caco de Porcelana). */
	static Atributo atributoDoGolpe(@Nullable JsonObject regras, boolean fisico) {
		if (regras != null && regras.has("usa_defesa"))
			return Atributo.DEFESA_FISICA;
		if (regras != null && regras.has("usa_defesa_magica"))
			return Atributo.DEFESA_MAGICA;
		return fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO;
	}

	private void atacar(Combatente atk, Combatente def, Golpe g, boolean usarPena, boolean atkMeu, int mira) {
		if (chefe != null && def == chefe.quem && chefe.barra(this, atk)) {
			passo(null, this::voltarInvestida, 0);
			return;
		}
		final int estaAcao = acao;
		final DadosGaletocraft d = DadosGaletocraft.get();
		final JsonObject regras = br.galetocraft.dados.Suportes.get().ataque(g.id());
		final Regiao reg = Regiao.values()[mira];
		final boolean fisico = "fisico".equals(g.categoria());
		final String alvo = nomeLado(def, !atkMeu);
		// os efeitos que contam ataques (de quem bate) e golpes recebidos (de quem leva): valem na ação inteira e só estes gastam
		final List<Modificador> contamAtaque = atk.contamAtaque(fisico), contamRecebido = def.contamRecebido(fisico);
		final Atributo doGolpe = atributoDoGolpe(regras, fisico), forca = Agrados.forca(atk, doGolpe);
		final int ataque = atk.atrEfetivo(forca);
		// tudo o que depende de condição é decidido no começo da ação
		final int pctExtra = MotorSuporte.danoExtra(g, atk, def, campo) + Novatos.extra(g, atk, time(atk));
		final JsonObject gasta = regras != null && regras.has("gasta")
				&& MotorSuporte.condicao(regras.getAsJsonObject("gasta").getAsJsonObject("se"), atk, def, campo) ? regras.getAsJsonObject("gasta") : null;
		// Asa Desparafusadora: o Vigor é o preço do golpe, acerte ou não
		final int preco = atk.podePagar((int) Math.ceil(atk.vigorDeUm() * numero(regras, "custa_vigor", 0) - 1e-9));
		if (preco > 0) {
			atk.hp -= preco;
			evento(atkMeu, preco, "dano");
			passo(t("rinha.gastou_vigor", nomeLado(atk, atkMeu), preco), () -> sinal("tranco", atkMeu));
		}
		// Quebra-Forja: antes do dano, desfaz as proteções, o escudo e os bônus de defesa do alvo
		final boolean quebrou = marca(regras, "quebra") && MotorSuporte.arrancarDefesas(def);
		if (quebrou)
			passo(t("rinha.quebrou_defesas", g.nome(lingua), alvo), () -> sinal("quebrou", !atkMeu), 0); // quebra e bate de uma vez
		// Lança de Obsidiana: proteções, escudo e bônus de defesa não contam
		final boolean atravessa = marca(regras, "ignora_protecao") || MotorSuporte.valeSe(regras, "ignora_protecao_se", atk, def, campo);
		// Ferrão de Laca, Fogo-Fátuo e Aurora de Diamante: o estado pega com certeza se a condição já valia no começo
		final boolean garantido = MotorSuporte.valeSe(regras, "estado_garantido_se", atk, def, campo);
		final boolean noEclipse = atk.eclipse > 0;
		// Guarda da Aurora: cobre quem estiver em campo daquele lado
		final Armadilha guardaDoLado = atravessa ? null
				: (atkMeu ? armadilhasLadoAdv : armadilhasMeuLado).stream().filter(a -> a.efeito().has("recebido")).findFirst().orElse(null);
		final int df = def.atrEfetivo(Atributo.DEFESA_FISICA, atravessa), dm = def.atrEfetivo(Atributo.DEFESA_MAGICA, atravessa);
		double ignora = 0;
		if (regras != null && regras.has("ignora_defesa_se")) {
			final JsonObject i = regras.getAsJsonObject("ignora_defesa_se");
			if (!i.has("se") || MotorSuporte.condicao(i.getAsJsonObject("se"), atk, def, campo))
				ignora = i.get("fracao").getAsDouble();
		}
		final int defesa = (int) Math.max(1, Math.round((marca(regras, "defesa_fraca") ? Math.min(df, dm) : fisico ? df : dm) * (1 - ignora)));
		final int va = atk.atrEfetivo(Atributo.VELOCIDADE), vd = def.atrEfetivo(Atributo.VELOCIDADE);
		final double doElemento = Regras.multiplicadorElemental(d, g.elemento(), def.especie), mult = Agrados.elemento(doElemento, atk, def);
		// a Moeda ou a Pedra de Amolar mudou este golpe? A Máscara de Baile disfarçou quem levou?
		final boolean mudou = forca != doGolpe || mult > doElemento, disfarce = mult < doElemento;

		// ---- quantos acertos e com que fração do poder cada um ----
		// normal: 1, ou 2 pela Agilidade/chance própria (o 2º com metade do dano);
		// golpe múltiplo fixo (Asa Riscante, Rosácea...): N acertos com o poder cheio; em sequência (Cerco das
		// Pinças): cada acerto seguinte tem a sua chance e a ação para na primeira falha.
		double[] chances;
		double[] fracao;
		boolean multiplo = false;
		if (regras != null && regras.has("sequencia")) {
			final var seq = regras.getAsJsonArray("sequencia");
			chances = new double[seq.size()];
			for (int i = 0; i < chances.length; i++)
				chances[i] = Agrados.sorte(atk, seq.get(i).getAsDouble());
			fracao = new double[chances.length];
			java.util.Arrays.fill(fracao, 1.0);
			multiplo = true;
		} else if (regras != null && (regras.has("acertos") || regras.has("acertos_se")
				&& MotorSuporte.condicao(regras.getAsJsonObject("acertos_se").getAsJsonObject("se"), atk, def, campo))) {
			final JsonObject ac = regras.has("acertos") ? regras : regras.getAsJsonObject("acertos_se");
			final int n = ac.get("acertos").getAsInt();
			chances = new double[n];
			java.util.Arrays.fill(chances, 1.0);
			fracao = new double[n];
			java.util.Arrays.fill(fracao, 1.0);
			for (int i = 1; i < n; i++)
				fracao[i] = numero(ac, "fracao_segundo", 1.0);
			multiplo = true;
		} else if (regras != null && regras.has("quedas")) { // Três Quedas: o poder do cartão dividido em pancadas cada vez mais fortes
			final double[] quedas = regras.getAsJsonArray("quedas").asList().stream().mapToDouble(com.google.gson.JsonElement::getAsDouble).toArray();
			final double soma = java.util.Arrays.stream(quedas).sum();
			chances = new double[quedas.length];
			java.util.Arrays.fill(chances, 1.0);
			fracao = java.util.Arrays.stream(quedas).map(q -> q / soma).toArray();
			multiplo = true;
		} else {
			boolean segundo = rnd.nextDouble() * 100 < Regras.chanceGolpeAdicional(va, vd);
			// Lâminas de Vento: chance própria de segundo golpe, verificada à parte da Agilidade (máximo 2)
			if (!segundo && regras != null && regras.has("chance_segundo"))
				segundo = rnd.nextDouble() < Agrados.sorte(atk, regras.get("chance_segundo").getAsDouble());
			// Revoada do Eclipse: a ilusão ataca junto
			segundo |= MotorSuporte.valeSe(regras, "segundo_se", atk, def, campo);
			chances = new double[segundo ? 2 : 1];
			java.util.Arrays.fill(chances, 1.0);
			fracao = segundo ? new double[] { 1.0, Regras.FRACAO_SEGUNDO_GOLPE } : new double[] { 1.0 };
		}
		// Descarga Sináptica: mais um acerto, com metade do dano (e mesmo que a sequência do golpe pare antes)
		final int doGolpeSo = chances.length;
		for (int maisUm = (Passivas.bisa(atk, rnd.nextDouble()) ? 1 : 0) + (atk.arremesso ? 1 : 0) + (contamAtaque.stream().anyMatch(m -> m.duplica) ? 1 : 0); maisUm > 0; maisUm--) { // e o Bumerangue
			chances = java.util.Arrays.copyOf(chances, chances.length + 1);
			chances[chances.length - 1] = 1.0;
			fracao = java.util.Arrays.copyOf(fracao, chances.length);
			fracao[fracao.length - 1] = Regras.FRACAO_SEGUNDO_GOLPE;
		}
		final int poderBase = MotorSuporte.poder(g, atk);

		// Guarda: Grito Harmônico, Lança de Obsidiana... atravessam; Cinza nos Olhos tira a Guarda do alvo
		int guardaDef = atkMeu ? guardaAdv : guardaJogador;
		if (guardaDef >= 0 && (marca(regras, "ignora_guarda") || def.semGuarda())) {
			passo(marca(regras, "ignora_guarda") ? t("rinha.guarda.atravessou", g.nome(lingua), alvo) : t("rinha.guarda.sem", alvo), null, PASSO_GUARDA);
			guardaDef = -1;
		}
		final boolean guardaCerta = guardaDef == mira, guardaErrada = guardaDef >= 0 && guardaDef != mira;
		final boolean expostaAntes = def.pressao[mira] >= Regiao.EXPOSTA;
		// Mira: Pena certeira e Instinto de Briga não erram a região; Neblina e Sopro de Cinzas tiram precisão
		final boolean miraCerta = marca(regras, "precisao_total") || atk.focoPrecisao();
		// sem a Mira, todo golpe acerta, menos quando a precisão foi reduzida (Neblina de Contrafoco, Sopro de Cinzas)
		final double precisao = miraCerta ? 1.0 : (Regras.MIRA_ATIVA ? reg.precisao : 1.0) * (1 + atk.precisaoExtra() / 100.0);
		final int pressaoExtra = (int) numero(regras, "pressao_extra", 0) + atk.focoPressao();

		// Fúria do Deserto (Cocórak): o Vigor dele vira dano físico; na Tempestade de Areia, de graça
		final boolean furia = fisico && atk.tem("cocorak");
		atk.passivaAgiu |= furia;
		if (furia && !campo.ativo("tempestade_areia")) {
			final int perda = atk.podePagar((int) Math.ceil(atk.vigorDeUm() * Passivas.FURIA_CUSTO / 100.0 - 1e-9));
			if (perda > 0) {
				atk.hp -= perda;
				evento(atkMeu, perda, "dano");
				passo(t("rinha.furia", atk.especie.passiva(lingua), nomeLado(atk, atkMeu), perda),
						() -> sinal("furia", atkMeu));
			}
		}
		// Galope de Carvão: mais dano quanto menos Vigor (depois do que o golpe custou)
		final int vigorPerdido = (int) Math.round(numero(regras, "vigor_perdido", 0) * (1 - atk.hp / (double) Math.max(1, atk.hpMax)));
		final int danoCausado = atk.danoCausado(fisico), danoRecebido = def.danoRecebido(fisico, atravessa);
		final double bonusRegiao = numero(regras, "bonus_regiao", 0);

		boolean acertou = false;
		int ganhoNaAcao = 0, total = 0, acertosComDano = 0, passou = 0;
		// a melhor proteção do alvo contra este golpe (vale na ação inteira) e a que só segura um nocaute
		final Protecao protecao = atravessa ? null : def.protecaoPara(fisico), salva = atravessa ? null : def.salvaVidas(fisico);
		boolean salvou = false, firme = false;
		// Fivelas de Reserva: o que este golpe ainda pode tirar
		final double teto = atravessa ? 0 : def.tetoDano();
		int resta = teto > 0 ? (int) Math.ceil(def.vigorDeUm() * teto - 1e-9) : Integer.MAX_VALUE;
		// Asa Caída: ela bate depois da espada, se nada a parou no caminho; aqui se soma o que cada acerto tirou
		boolean parou = false;
		int somaBruta = 0, ultimoAcerto = -1;
		final int[] antesDaAsa = { -1 };
		final ClipesRinha.Clipe corpo = ClipesRinha.toca(atk.id(), g);
		// golpe embalado (Torcida), Pluma de Corte e alvo Preso ou marcado: sem esquiva
		final boolean inesquivavel = atk.embalado || noEclipse || Agrados.naoErra(atk) || marca(regras, "sem_esquiva") || MotorSuporte.valeSe(regras, "sem_esquiva_se", atk, def, campo) || def.semEsquiva() || protecao != null && protecao.semEsquiva;

		for (int h = 0; h < chances.length && def.vivo(); h++) {
			final int vez = h;
			encaixar(corpo.vao(h));
			// golpe em sequência: cada acerto seguinte tem a sua chance
			if (h > 0 && rnd.nextDouble() >= chances[h]) {
				passo(t(h == 1 ? "rinha.parou.acerto" : "rinha.parou.acertos", g.nome(lingua), h), null);
				h = doGolpeSo - 1;
				continue;
			}
			if (!inesquivavel && rnd.nextDouble() * 100 < chanceEsquiva(atk, def)) {
				carimbo(t("rinha.carimbo.esquivou"), 0xF0E6CC);
				aBatida = true;
				passo(t("motor.esquivou", alvo), () -> {
					voltarInvestida();
					if (ent(!atkMeu) != null)
						ent(!atkMeu).tocar(GaloEntity.ESQUIVA);
					passar(g.id(), atkMeu);
				});
				aoEsquivar(def);
				parou = true;
				break; // o primeiro golpe esquivado encerra a ação
			}
			if (rnd.nextDouble() >= precisao) {
				aBatida = true;
				passo(Regras.MIRA_ATIVA ? t("rinha.errou_mira", reg.comPreposicao(lingua)) : t("rinha.errou", nomeLado(atk, atkMeu)), () -> {
					voltarInvestida();
					passar(g.id(), atkMeu);
				});
				parou = true;
				break;
			}
			// o golpe ia acertar, mas quem estava ali era a ilusão; os outros acertos da mesma ação já pegam nele
			if (def.ilusao) {
				aBatida = true;
				passo(t("rinha.ilusao", alvo), () -> {
					if (corpo.vao(vez + 1) == 0 || !baterDeNovo(ent(atkMeu), ateABatida(estaAcao), vez))
						voltarInvestida();
					passar(g.id(), atkMeu);
					sinal("ilusao", !atkMeu);
					comecarDeNovo(g.id(), atkMeu, estaAcao);
				});
				Novatos.desfazerIlusao(def, ctx);
				continue;
			}
			final int poder = (int) Math.floor(poderBase * fracao[h] + 1e-9);
			double dano = Regras.danoElemental(Regras.danoBasico(poder, ataque, defesa,
					Regras.fatorNivel(d, atk.individuo.nivel())), mult);
			final List<String> notas = new ArrayList<>();
			// clima e santuário: bônus pelo elemento do golpe, depois do multiplicador elemental
			for (String id : campo.ativos()) {
				final double b = Especiais.bonusCampo(atk, g, id, br.galetocraft.dados.Campos.get().def(id).dano().getOrDefault(g.elemento(), 0.0));
				if (b != 0 && Agrados.abrigado(atk, def, id, b)) {
					final Combatente dela = b > 0 ? def : atk;
					dela.agradoBateu = true;
					notas.add(dela.agrado.nome(lingua));
				} else if (b != 0) {
					dano *= 1 + b;
					notas.add(Campo.nome(lingua, id) + " " + (b > 0 ? "+" : "−") + Math.round(Math.abs(b) * 100) + "%");
				}
			}
			if (pctExtra > 0) {
				dano *= 1 + pctExtra / 100.0;
				notas.add(g.nome(lingua) + " +" + pctExtra + "%");
			}
			if (quebrou)
				dano *= Passivas.bonus(t("rinha.nota.quebra"), (int) numero(regras, "quebra_dano", 0), notas);
			dano *= Passivas.fatorDano(lingua, g, atk, def, h, notas) * Especiais.fatorDano(lingua, g, atk, def, mult, campo, notas)
					* Novatos.fatorDano(lingua, g, atk, def, notas);
			if (h == 0)
				dano *= Especiais.fatorPrimeiroAcerto(lingua, g, atk, def, notas);
			if (furia)
				dano *= Passivas.bonus(t("rinha.nota.furia"), Passivas.FURIA_DANO, notas);
			if (vigorPerdido > 0)
				dano *= Passivas.bonus(t("rinha.nota.vigor_baixo"), vigorPerdido, notas);
			if (atk.embalado)
				dano *= Passivas.bonus(t("rinha.nota.embalo"), (int) Math.round(Torcida.EMBALO_DANO * 100), notas);
			if ("Queimadura".equals(atk.estado))
				dano *= Passivas.bonus(Nomes.estado(lingua, atk.estado), -(int) Math.round(Regras.QUEIMADURA_DANO * 100), notas);
			dano *= atk.forca * (atkMeu ? 1 : maoDoAdversario);
			if (chefe != null && atk == chefe.quem && chefe.teimosia != 0)
				dano *= Passivas.bonus(t("rinha.nota.teimosia"), chefe.teimosia, notas);
			if (danoCausado != 0)
				dano *= Passivas.bonus(t(danoCausado > 0 ? "rinha.nota.bonus" : "rinha.nota.redutor"), danoCausado, notas);
			if (danoRecebido != 0)
				dano *= Passivas.bonus(t(danoRecebido < 0 ? "rinha.nota.defesa" : "rinha.nota.exposto"), danoRecebido, notas);
			if (guardaDoLado != null)
				dano *= Passivas.bonus(guardaDoLado.nome(), guardaDoLado.efeito().get("recebido").getAsInt(), notas);
			if (def.resguardado)
				dano *= Passivas.bonus(t("rinha.nota.resguardo"), -(int) Math.round(Regras.RESGUARDO * 100), notas);
			dano *= Agrados.fatorDano(lingua, atk, def, notas);
			if (mudou) {
				atk.agradoBateu = true;
				notas.add(atk.agrado.nome(lingua));
			}
			if (protecao != null && protecao.reducao(fisico) > 0)
				dano *= Passivas.bonus(protecao.nome, -protecao.reducao(fisico), notas);
			// anatomia: região exposta +15% ou golpe final na região rompida +25% (não acumulam; teto 1,4)
			double anatomia = 1.0;
			if (!Regras.MIRA_ATIVA) {
				// sem a Mira: sem região exposta nem golpe final
			} else if (def.rompida == mira && def.finalizador && guardaDef != mira) {
				anatomia = 1 + Regiao.BONUS_FINALIZADOR;
				def.finalizador = false;
				notas.add(t("rinha.nota.golpe_final"));
			} else if (def.pressao[mira] >= Regiao.EXPOSTA) {
				anatomia = 1 + Regiao.BONUS_EXPOSTA;
				notas.add(t("rinha.nota.regiao_exposta"));
			}
			dano *= Math.min(Regiao.TETO_ANATOMIA, anatomia);
			// Cabeçada de Basalto: golpe de finalização numa região exposta ou rompida
			if (bonusRegiao > 0 && (def.pressao[mira] >= Regiao.EXPOSTA || def.rompida == mira)) {
				dano *= 1 + bonusRegiao / 100.0;
				notas.add(g.nome(lingua) + " +" + Math.round(bonusRegiao) + "%");
			}
			boolean penaNoAtaque = false;
			if (h == 0 && atkMeu && usarPena && penaRitmo && !penaCriadaAgora) {
				dano *= 1 + Regras.BONUS_PENA_RITMO;
				penaRitmo = false;
				penaNoAtaque = true;
				notas.add(t("rinha.nota.pena"));
			}
			if (guardaCerta)
				dano *= Regiao.GUARDA_CERTA_DANO;
			else if (guardaErrada)
				dano *= Regiao.GUARDA_ERRADA_DANO;
			dano += Passivas.soltarMare(lingua, atk, notas);
			final int bruto = Math.min(resta, (int) Math.max(1, Math.ceil(dano - 1e-9)));
			resta -= bruto;
			somaBruta += bruto;
			ultimoAcerto = h;
			final Pancada pancada = aparar(def, bruto, atravessa, protecao, salva, firme);
			final int noEscudo = pancada.noEscudo(), final_ = pancada.vigor();
			salvou |= pancada.salvou();
			if (noEscudo > 0)
				notas.add(t("rinha.nota.escudo", noEscudo));
			firme |= pancada.firme();
			passou = bruto - noEscudo - final_;
			// a guarda aparece ANTES do impacto (com a vida ainda cheia): a barra só desce no passo do impacto
			if (h == 0 && guardaCerta)
				passo(t("rinha.guarda.certa", alvo, reg.curto(lingua)), null, PASSO_GUARDA);
			else if (h == 0 && guardaErrada)
				passo(t("rinha.guarda.errada", alvo, Regiao.values()[guardaDef].curto(lingua)), null, PASSO_GUARDA);
			def.hp -= final_;
			def.acertadoNaRodada = true;
			if (final_ > 0 || noEscudo > 0) {
				def.atingidoDesdeAcao = true;
				acertosComDano++;
			}
			acertou = true;
			total += final_;
			evento(!atkMeu, final_, "dano");

			// pressão na região (não sobe numa região já rompida; no máximo 65 por ação, mais a pressão extra do golpe)
			if (Regras.MIRA_ATIVA && def.rompida != mira) {
				double ganho = (Regiao.PRESSAO_FIXA + Regiao.FATOR_PROPORCIONAL * final_ / (double) def.hpMax) * reg.fatorPressao;
				if (guardaCerta)
					ganho *= Regiao.GUARDA_CERTA_PRESSAO;
				else if (guardaErrada)
					ganho += Regiao.GUARDA_ERRADA_PRESSAO;
				if (penaNoAtaque)
					ganho += Regiao.PENA_PRESSAO;
				if (atk.bonusLeitura) {
					ganho += Regiao.LEITURA_PERFEITA;
					atk.bonusLeitura = false;
				}
				ganho += pressaoExtra;
				final int tetoPressao = Regiao.MAX_POR_ACAO + pressaoExtra * chances.length;
				final int add = Math.max(0, Math.min((int) Math.round(ganho), tetoPressao - ganhoNaAcao));
				ganhoNaAcao += add;
				final int tetoRegiao = def.rompida >= 0 ? Regiao.TETO_OUTRAS_DURANTE_RUPTURA : Regiao.RUPTURA;
				def.pressao[mira] = Math.min(tetoRegiao, def.pressao[mira] + add);
			}

			final String eficacia = h > 0 ? (multiplo && h < doGolpeSo ? t("rinha.acerto_n", h + 1) : t("rinha.golpe_duplo"))
					: mult >= 2 ? t("rinha.eficacia.super") : mult <= 0.5 ? t("rinha.eficacia.pouca") : null;
			if (h == 0 && mult >= 2)
				carimbo(t("rinha.carimbo.super_eficaz"), 0xFFC83A);
			else if (h > 0)
				carimbo(multiplo && h < doGolpeSo ? t("rinha.carimbo.acerto_n", h + 1) : t("rinha.carimbo.golpe_duplo"), 0xFFE07A);
			// o impacto: barra de vida, número de dano, piscar, partículas e som juntos, no pico do bote
			final String perdeu = Textos.maiuscula(notas.isEmpty() ? t("rinha.perdeu", alvo, final_) : t("rinha.perdeu_com", alvo, final_, String.join(", ", notas)));
			aBatida = true;
			final boolean emCheio = mult >= 2 || final_ >= DOR_FORTE * def.vigorDeUm();
			passo(eficacia != null ? eficacia + " " + perdeu : perdeu, () -> {
						final boolean asaVem = antesDaAsa[0] == vez;
						if (!(asaVem ? asaCaida(ent(atkMeu), ateABatida(estaAcao)) : baterDeNovo(ent(atkMeu), ateABatida(estaAcao), vez)))
							voltarInvestida();
						doer(ent(!atkMeu), emCheio);
						bater(g.id(), atkMeu, mult >= 2 ? 2 : mult <= 0.5 ? 0 : 1);
						comecarDeNovo(asaVem ? "sinal:asa_caida" : g.id(), atkMeu, estaAcao);
						if (atkMeu && mult >= 2)
							Caderneta.marcar(jogador, Caderneta.Meta.VANTAGEM);
					}, POS_IMPACTO);
			feriu(def, !atkMeu, pancada);
		}
		// Asa Caída: com ela acordada, o ataque físico que acertou ganha um golpe dela, com metade do que a espada tirou (uma vez por ataque)
		if (fisico && atk.asa && acertou && !parou && def.vivo() && resta > 0) {
			antesDaAsa[0] = ultimoAcerto;
			final int brutoDaAsa = Math.min(resta, (int) Math.ceil(somaBruta * Novatos.ASA - 1e-9));
			final Pancada daAsa = aparar(def, brutoDaAsa, atravessa, protecao, salva, firme);
			passou = brutoDaAsa - daAsa.noEscudo() - daAsa.vigor();
			salvou |= daAsa.salvou();
			firme |= daAsa.firme();
			def.hp -= daAsa.vigor();
			total += daAsa.vigor();
			evento(!atkMeu, daAsa.vigor(), "dano");
			carimbo(t("rinha.carimbo.asa"), 0xB48CFF);
			aBatida = true;
			passo(t("rinha.asa_bateu") + " " + Textos.maiuscula(daAsa.noEscudo() == 0 ? t("rinha.perdeu", alvo, daAsa.vigor())
					: t("rinha.perdeu_com", alvo, daAsa.vigor(), t("rinha.nota.escudo", daAsa.noEscudo()))), () -> {
						voltarInvestida();
						doer(ent(!atkMeu), daAsa.vigor() >= DOR_FORTE * def.vigorDeUm());
						bater("sinal:asa_caida", atkMeu, mult >= 2 ? 2 : mult <= 0.5 ? 0 : 1);
					}, POS_IMPACTO);
			feriu(def, !atkMeu, daAsa);
		}
		def.escapou = !acertou;
		// golpe de Fogo derrete quem está congelado
		if (acertou && def.vivo() && g.elemento() == Elemento.FOGO && "Congelamento".equals(def.estado)) {
			def.limparEstado();
			passo(t("rinha.derreteu", alvo), () -> sinal("derreteu", !atkMeu));
		}
		// a contagem dos efeitos: ataque usado conta mesmo se errar; golpe recebido só conta se acertou
		atk.gastar(contamAtaque);
		if (acertou)
			def.gastar(contamRecebido);
		Agrados.atacou(atk, def, acertou, ultimoAcerto >= doGolpeSo, disfarce, ctx);
		if (salvou) {
			def.protecoes.remove(salva);
			passo(t("rinha.aguentou", salva.nome, alvo), () -> sinal("protecao", !atkMeu));
		}
		if (firme)
			passo(t("rinha.aguentou", def.especie.passiva(lingua), alvo), () -> sinal("protecao", !atkMeu));
		// a proteção usada some; a que devolve dano devolve agora
		if (acertou && protecao != null) {
			def.protecoes.remove(protecao);
			final int dev = (int) Math.round(total * protecao.devolve);
			if (dev > 0 && atk.vivo() && def.vivo()) {
				final int volta = atk.aguenta(dev);
				atk.hp -= volta;
				evento(atkMeu, volta, "dano");
				passo(t("rinha.devolveu", protecao.nome, alvo, volta), () -> {
					sinal("tranco", atkMeu);
					sentirDor(ent(atkMeu));
				});
			}
			// Retorno de Cinzas: quem acertou sai com Chamusca
			if (protecao.estadoAtacante != null && atk.vivo() && aplicarEstado(atk, atkMeu, protecao.estadoAtacante, true) && !atkMeu)
				feitos.deixouEstado();
			MotorSuporte.reagir(protecao, def, atk, ctx);
		}
		if (acertou) {
			for (Protecao p : def.gastarReacoes(fisico))
				MotorSuporte.reagir(p, def, atk, ctx);
			reacoesDeQuemLevou(atk, def, atkMeu, contamRecebido);
		}
		// efeitos do fim da ação que valem mesmo se errar (Manto de Cinza Viva)
		MotorSuporte.aposAcao(g, atk, def, ctx);
		Novatos.fimDoAtaque(g, atk, def, noEclipse, acertou, ctx);
		if (!acertou)
			return;
		// espetáculo que anima a torcida: super eficaz, golpe forte, bravura (acertar com pouco Vigor)
		if (mult >= 2)
			animar(atkMeu, Torcida.SUPER_EFICAZ, t("rinha.torcida.super_eficaz"));
		if (total >= def.vigorDeUm() * Torcida.FRACAO_FORTE)
			animar(atkMeu, Torcida.GOLPE_FORTE, t("rinha.torcida.golpe_forte"));
		if (atk.vivo() && atk.hp <= atk.hpMax * Torcida.FRACAO_BRAVURA)
			animar(atkMeu, Torcida.BRAVURA, t("rinha.torcida.bravura"));
		// recuo do golpe (Investida de Terreiro) e o preço do Coração de Duas Chamas: sem cair abaixo de 1
		final double recuo = contamAtaque.stream().mapToDouble(m -> m.recuoHp).sum();
		final int perdaRecuo = (int) Math.ceil(atk.vigorDeUm() * recuo - 1e-9) + (int) Math.ceil(total * numero(regras, "recuo", 0) - 1e-9);
		if (perdaRecuo > 0 && atk.vivo()) {
			final int perda = atk.podePagar(perdaRecuo);
			if (perda > 0) {
				atk.hp -= perda;
				evento(atkMeu, perda, "dano");
				passo(t("rinha.tranco", nomeLado(atk, atkMeu), perda),
						() -> sinal("tranco", atkMeu));
			}
		}
		Novatos.olharAsa(atk, ctx);
		// Pacto da Retomada: o primeiro ataque que acerta depois de entrar cura
		final Modificador retomada = atk.vivo() ? atk.gastarCuraAoAcertar() : null;
		if (retomada != null) {
			final int cura = atk.curar((int) Math.ceil(atk.vigorDeUm() * retomada.curaAoAcertar - 1e-9));
			if (cura > 0) {
				evento(atkMeu, cura, "cura");
				passo(t("motor.recuperou_vigor_por", retomada.nome, nomeLado(atk, atkMeu), cura),
						() -> sinal("cura", atkMeu));
			}
		}
		// Semente Atirada: recupera parte do dano causado
		final double dreno = numero(regras, "dreno", 0);
		if (dreno > 0 && atk.vivo()) {
			final int cura = atk.curar((int) Math.ceil(total * dreno - 1e-9));
			if (cura > 0) {
				evento(atkMeu, cura, "cura");
				passo(t("rinha.sugou", nomeLado(atk, atkMeu), cura),
						() -> sinal("cura", atkMeu));
			}
		}
		// o que o golpe consome quando a condição valeu (o estado, o clima ou a marca do alvo)
		if (gasta != null)
			gastarCondicao(gasta.get("o_que").getAsString(), def, atk);
		Especiais.aposAcertar(g, atk, def, ctx);
		Novatos.aposAcertar(g, atk, def, ctx);
		// o que o golpe deixa depois do dano, antes da tentativa de estado
		MotorSuporte.aposDano(g, atk, def, ctx);
		if (regras != null && regras.has("eco") && def.vivo() && total > 0) {
			final Modificador eco = new Modificador(g.id() + "#" + turno, g.nome(lingua));
			eco.danoAtrasado = (int) Math.ceil(total * regras.get("eco").getAsDouble() - 1e-9);
			eco.rodadas = 1;
			eco.recemCriado = true;
			MotorSuporte.darMod(def, eco, ctx);
		}
		bateuEVolta = marca(regras, "bate_e_volta");
		// treino, golpe de dano: o aprendiz precisa receber um acerto válido
		if (demonstracao(g, atkMeu) && def == desafio.aprendiz) {
			desafio.demonstrado = true;
			passo(t("rinha.treino.sentiu", def.nome(), g.nome(lingua)),
					() -> sinal("treino", true));
		}
		if (acertosComDano > 0)
			Passivas.aposAtacar(g, atk, def, acertosComDano, ctx);
		if (def.vivo()) {
			// ruptura só depois da ação inteira; exposta ao passar de 50 (só com a Mira ligada)
			if (!Regras.MIRA_ATIVA) {
				// sem Mira: nada de ruptura, Leitura Perfeita nem Canto da Guarda
			} else if (def.pressao[mira] >= Regiao.RUPTURA && def.rompida < 0) {
				def.rompida = mira;
				def.rupturaRestante = Regiao.DURACAO_RUPTURA;
				def.finalizador = true;
				passo(reg.t(lingua, "rompeu", alvo, reg.textoRuptura(lingua)), () -> {
					particulas(ent(!atkMeu), ParticleTypes.EXPLOSION, 1);
					som(ent(!atkMeu), SoundEvents.SHIELD_BREAK.value(), 1.0f);
				});
			} else if (!expostaAntes && def.pressao[mira] >= Regiao.EXPOSTA) {
				passo(reg.t(lingua, "se_expos", alvo), null);
			}
			// Leitura Perfeita: guarda certa numa região que já estava exposta, com dano, sem romper agora
			if (guardaCerta && expostaAntes && def.rompida != mira && !def.bonusLeitura) {
				def.bonusLeitura = true;
				passo(t("rinha.leitura", def.nome()), null);
			}
			// Canto da Guarda (Pena de Ritmo na Guarda): guarda certa devolve +15 de energia
			if (!atkMeu && penaModo == 2 && penaRitmo && !penaCriadaAgora && guardaDef >= 0) {
				penaRitmo = false;
				if (guardaCerta) {
					def.ganharEnergia(Regiao.PENA_GUARDA_ENERGIA);
					passo(t("rinha.pena.canto", def.nome()), null);
				} else {
					passo(t("rinha.pena.guarda_errada"), null);
				}
			}
			tentarEstado(g, atk, def, !atkMeu, marca(regras, "estado_por_acerto") ? acertosComDano : 1, garantido);
			Especiais.aoSobreviver(def, ctx);
			if (acertosComDano > 0) {
				Passivas.aposReceber(g, atk, def, total, ctx);
				Novatos.aposReceber(g, atk, def, ctx);
			}
		} else {
			chamaReencarnada(def, !atkMeu);
			if (!def.vivo())
				animar(atkMeu, Torcida.NOCAUTE, t("rinha.torcida.nocaute"));
			sobra = !def.vivo() && Agrados.empurra(atk) ? passou : 0;
		}
		if (!atk.vivo())
			chamaReencarnada(atk, atkMeu);
	}

	/** O que uma pancada tira de verdade: do escudo, do Vigor, e o que impediu a queda (a proteção, o Osso Duro, ou o Vésperon de joelhos). */
	private record Pancada(int noEscudo, int vigor, boolean salvou, boolean firme, boolean deJoelhos) {}

	/** O que segura o dano antes de ele chegar ao Vigor de quem leva. O escudo já sai gasto daqui; o Vigor, quem tira é quem chama. */
	private static Pancada aparar(Combatente def, int bruto, boolean atravessa, @Nullable Protecao protecao, @Nullable Protecao salva, boolean jaFirme) {
		// o escudo absorve antes do Vigor
		final int noEscudo = atravessa ? 0 : Math.min(def.escudo, bruto);
		def.escudo -= noEscudo;
		int vigor = def.aguenta(bruto - noEscudo);
		// Revide das Marés: o golpe coberto não derruba; Asas da Vigília: segura só o golpe que derrubaria
		if (protecao != null && protecao.hpMinimo > 0)
			vigor = Math.max(0, Math.min(vigor, def.hp - protecao.hpMinimo));
		final boolean salvou = salva != null && vigor >= def.hp;
		if (salvou)
			vigor = Math.max(0, def.hp - salva.hpMinimo);
		// Osso Duro: uma vez por Rinha, e vale para todas as batidas do mesmo golpe
		final boolean firme = vigor >= def.hp && (jaFirme || Passivas.aguentaFirme(def));
		if (firme)
			vigor = def.hp - 1;
		// Asa Caída: o golpe que o derrubaria com a asa dormindo o deixa com 1 de Vigor, uma vez por Rinha
		final boolean deJoelhos = vigor >= def.hp && Novatos.ajoelha(def);
		if (deJoelhos) {
			def.ajoelhou = true;
			vigor = def.hp - 1;
		}
		return new Pancada(noEscudo, vigor, salvou, firme, deJoelhos);
	}

	/** Depois de cada pancada, já contada: o Vésperon que ela derrubaria crava a espada, e a asa de quem ficou abaixo da metade acorda. */
	private void feriu(Combatente def, boolean meuLado, Pancada p) {
		if (p.deJoelhos()) {
			carimbo(t("rinha.carimbo.de_joelhos"), 0xB48CFF);
			passo(t("rinha.de_joelhos", nomeLado(def, meuLado)), () -> {
				if (ent(meuLado) != null)
					ent(meuLado).tocar(ClipesRinha.DE_JOELHOS);
			}, DESMAIO);
		}
		Novatos.olharAsa(def, ctx);
	}

	/** Espinhos ferem quem bateu (Armadura de Brasa) e o Refúgio do Manto cura quem aguentou. */
	private void reacoesDeQuemLevou(Combatente atk, Combatente def, boolean atkMeu, List<Modificador> contamRecebido) {
		final double espinhos = def.mods.stream().mapToDouble(m -> m.espinhos).sum();
		if (espinhos > 0 && atk.vivo()) {
			final int perda = atk.aguenta((int) Math.ceil(atk.vigorDeUm() * espinhos - 1e-9));
			atk.hp -= perda;
			evento(atkMeu, perda, "dano");
			passo(t("rinha.se_feriu", nomeLado(atk, atkMeu), perda), () -> {
				sinal("tranco", atkMeu);
				sentirDor(ent(atkMeu));
			});
		}
		final double cura = contamRecebido.stream().mapToDouble(m -> m.curaAoApanhar).sum();
		final int ganho = cura > 0 && def.vivo() ? def.curar((int) Math.ceil(def.vigorDeUm() * cura - 1e-9)) : 0;
		if (ganho > 0) {
			evento(!atkMeu, ganho, "cura");
			passo(t("rinha.se_recolheu", nomeLado(def, !atkMeu), ganho),
					() -> sinal("cura", !atkMeu));
		}
	}

	/** Arrasto Magmático, Julgamento dos Raios (estado), Cone de Vácuo (clima) e Veredito da Porta Fechada (Selo). */
	private void gastarCondicao(String oQue, Combatente def, Combatente atk) {
		switch (oQue) {
			case "estado" -> MotorSuporte.livrar(def, ctx);
			case "clima" -> {
				final String id = campo.clima;
				if (id != null && !campo.climaFixo) {
					campo.acabarClima();
					mostrar(new MotorSuporte.Nota(Campo.fim(lingua, id), atk, MotorSuporte.Visual.CAMPO, id));
				}
			}
			case "marca" -> {
				if (def.marcas.remove(Especiais.SELO) != null)
					passo(t("rinha.selo_se_desfez"), null);
			}
			default -> throw new IllegalStateException("gasta desconhecido: " + oQue);
		}
	}

	/** Mira do selvagem: prefere uma região exposta ou rompida (golpe final); senão, o Tronco é o mais comum. */
	private int miraIA() {
		final Combatente alvo = meu();
		if (alvo.rompida >= 0 && alvo.finalizador && rnd.nextBoolean())
			return alvo.rompida;
		for (int i = 0; i < alvo.pressao.length; i++)
			if (alvo.pressao[i] >= Regiao.EXPOSTA && i != alvo.rompida && rnd.nextDouble() < 0.6)
				return i;
		final double r = rnd.nextDouble();
		return r < 0.4 ? Regiao.TRONCO.ordinal() : r < 0.6 ? Regiao.CABECA.ordinal() : r < 0.8 ? Regiao.ASAS.ordinal() : Regiao.PERNAS.ordinal();
	}

	/** Guarda do selvagem: metade das vezes neutra; senão protege a região mais pressionada (ou uma ao acaso). */
	private int guardaIA() {
		if (rnd.nextBoolean())
			return -1;
		int melhor = -1;
		for (int i = 0; i < adv.pressao.length; i++)
			if (adv.pressao[i] >= 25 && (melhor < 0 || adv.pressao[i] > adv.pressao[melhor]))
				melhor = i;
		return melhor >= 0 ? melhor : rnd.nextInt(Regiao.values().length);
	}

	/** O estado do golpe, pela chance do cartão (ou {@code garantido}), uma vez por tentativa. "Garantido" avisa quando não pega. */
	private void tentarEstado(Golpe g, Combatente atk, Combatente alvo, boolean alvoMeu, int tentativas, boolean garantido) {
		if (g.estado() == null || g.chanceEstado() == null)
			return;
		final double chance = garantido ? 1 : Agrados.sorte(atk, g.chanceEstado());
		for (int i = 0; i < tentativas && alvo.vivo() && (alvo.estado == null || chance >= 1); i++)
			if (rnd.nextDouble() < chance) {
				aplicarEstado(alvo, alvoMeu, g.estado(), chance >= 1);
				return;
			}
	}

	/**
	 * Deixa o alvo com o estado negativo (máximo 1 por galeto; reaplicar é ignorado) respeitando as imunidades
	 * (Redoma de Orvalho, Manto da Fornalha). Com {@code avisar}, narra também quando não pega. Devolve true se pegou.
	 */
	private boolean aplicarEstado(Combatente alvo, boolean alvoMeu, String estado, boolean avisar) {
		if (!alvo.vivo() || !List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia", "Congelamento").contains(estado))
			return false;
		if (Especiais.barrouEstado(alvo, ctx))
			return false;
		if (alvo.estado != null) {
			if (avisar)
				passo(t("rinha.ja_esta_com", nomeLado(alvo, alvoMeu), Nomes.estado(lingua, alvo.estado)), null);
			return false;
		}
		if (Novatos.barrouEstado(alvo, estado, ctx))
			return false;
		if ("Congelamento".equals(estado) && alvo.semCongelar > 0) {
			if (avisar)
				passo(t("rinha.nao_congela", nomeLado(alvo, alvoMeu)), null);
			return false;
		}
		// Guarda da Primeira Luz: o primeiro estado não pega e volta para quem está do outro lado
		for (Modificador m : new ArrayList<>(alvo.mods))
			if (m.bloqueiaEstado != null && ("*".equals(m.bloqueiaEstado) || m.bloqueiaEstado.equals(estado))) {
				alvo.mods.remove(m);
				passo(t(doEstado("rinha.protegeu.", estado), m.nome, nomeLado(alvo, alvoMeu)),
						() -> sinal("protecao", alvoMeu));
				final Combatente outro = ctx.adversario(alvo);
				if (m.devolveEstado && outro != null && outro.vivo() && aplicarEstado(outro, !alvoMeu, estado, true) && alvoMeu)
					feitos.deixouEstado();
				return false;
			}
		final Modificador imune = alvo.imuneA(estado);
		if (imune != null) {
			passo(t(doEstado("rinha.protegeu.", estado), imune.nome, nomeLado(alvo, alvoMeu)),
					() -> sinal("protecao", alvoMeu));
			return false;
		}
		if (Agrados.lenco(alvo, doEstado("rinha.protegeu.", estado), ctx))
			return false;
		alvo.estado = estado;
		alvo.sofreuEstado = false;
		alvo.ocorrenciasVeneno = 0;
		passo(t(doEstado("rinha.recebeu.", estado), nomeLado(alvo, alvoMeu)), () -> sinal(estado.toLowerCase(java.util.Locale.ROOT), alvoMeu));
		animar(!alvoMeu, Torcida.ESTADO, t("rinha.torcida.estado"));
		final Combatente outro = ctx.adversario(alvo);
		if (Agrados.espelho(alvo, outro, ctx) && aplicarEstado(outro, !alvoMeu, estado, true) && alvoMeu)
			feitos.deixouEstado();
		return true;
	}

	/** Chama Reencarnada (Pirococó): uma vez por Rinha, renasce com 10% do Vigor e +25% de dano nos 3 próximos ataques. */
	private void chamaReencarnada(Combatente c, boolean meuLado) {
		if (c.vivo() || c.renasceu || !c.tem("pirococo"))
			return;
		c.renasceu = true;
		// primeiro ele apaga de verdade, com a barra no zero: só quem viu o monte de cinza entende que ele voltou
		passo(t("rinha.cinzas", nomeLado(c, meuLado)), () -> {
			virarCinzas(ent(meuLado));
			sinal("cinzas", meuLado);
		}, CINZAS, CINZAS_MINIMO);
		c.hp = Math.max(1, (int) Math.ceil(c.vigorDeUm() * 0.10 - 1e-9));
		c.estado = null;
		c.passivaAgiu = true;
		evento(meuLado, c.hp, "cura");
		carimbo(t("rinha.carimbo.renasceu"), 0xFF7A1A);
		passo(t("rinha.renasceu", c.especie.passiva(lingua), Textos.maiuscula(nomeLado(c, meuLado))), () -> renascer(ent(meuLado)), RENASCER, RENASCER_MINIMO);
		final Modificador m = new Modificador("chama_reencarnada", c.especie.passiva(lingua));
		m.dano = 25;
		m.ataques = 3;
		MotorSuporte.darMod(c, m, ctx);
	}

	/** O Pirococó caído nas cinzas, o fogo que o levanta e quanto disso a Rinha acelerada ainda deixa ver, em ticks. */
	private static final int CINZAS = 38, CINZAS_MINIMO = 34, RENASCER = 58, RENASCER_MINIMO = 50;
	/** Quando o ovo de brasa racha, no clipe de renascer: é nesta hora que a roda de fogo chega ao alto e se abre. */
	private static final int CHAMAS = 21;
	/** Quem está renascendo agora, e há quantos ticks. */
	private GaloEntity emChamas;
	private int tickChamas;

	/** Ele se apaga: vira cinza, com um ovo de brasa no meio. O outro já acha que ganhou. */
	private void virarCinzas(@Nullable GaloEntity e) {
		if (e == null || !e.isAlive() || !e.virarCinzas()) {
			cair(e);
			return;
		}
		Vozes.cair(e);
		exibirSe(e == ent(true) ? ent(false) : ent(true));
	}

	/** Levanta das cinzas: o fogo sobe em roda, o ovo racha e ele sai de asas abertas ({@link GaloEntity#levantar}). */
	private void renascer(GaloEntity e) {
		if (e == null || !e.isAlive())
			return;
		e.levantar();
		emChamas = e;
		tickChamas = 0;
		som(e, SoundEvents.BLAZE_SHOOT, 0.8f);
		som(e, SoundEvents.FIRECHARGE_USE, 0.7f);
		particulas(e, Miudos.BRASA, 14);
		if (e == entMeu)
			plateiaMinha.comemorar(Torcida.NOCAUTE);
	}

	/** Duas voltas de fogo que sobem dos pés à crista e, no alto, se abrem. */
	private void animarChamas() {
		if (emChamas == null)
			return;
		final GaloEntity e = emChamas;
		if (!e.isAlive() || ++tickChamas > CHAMAS) {
			emChamas = null;
			return;
		}
		final double raio = 0.35 + e.getBbWidth() * 0.6, altura = e.getBbHeight() * 1.05, f = (double) tickChamas / CHAMAS;
		for (int braco = 0; braco < 3; braco++) {
			final double a = f * Math.PI * 4 + braco * Math.PI * 2 / 3;
			mundo.sendParticles(Miudos.CHAMA, e.getX() + Math.cos(a) * raio, e.getY() + 0.1 + altura * f, e.getZ() + Math.sin(a) * raio, 2, 0.04, 0.06, 0.04, 0.008);
		}
		if (tickChamas % 6 == 0)
			mundo.sendParticles(Miudos.CHAMA, e.getX(), e.getY() + 0.1, e.getZ(), 10, raio, 0.05, raio, 0.01);
		if (tickChamas < CHAMAS)
			return;
		for (int i = 0; i < 24; i++) {
			final double a = Math.PI * 2 * i / 24;
			mundo.sendParticles(Miudos.CHAMA, e.getX(), e.getY() + altura * 0.75, e.getZ(), 0, Math.cos(a), 0.12, Math.sin(a), 0.16);
		}
		som(e, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8f);
	}

	// ------------------------------------------------------------------ comida, marmita e adereço

	/** O meu galeto entrou: na primeira vez come a marmita (que some da ficha dele), e a Matraca chama a Torcida. */
	private void agradoAoEntrar() {
		final Combatente c = meu();
		if (Agrados.comer(c, ctx) && !ensaio())
			EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).mudar(c.guardado.id(), g -> g.comAgrado(null)));
		final int chama = Agrados.matraca(c, meus, torcidaMinha.valor(), ctx);
		if (chama > 0)
			animarEmprestado(chama, ItemDeRinha.MATRACA.nome(lingua));
		Agrados.gongo(c, adv, ctx);
	}

	/** A Torcida do jogador sobe por uma coisa que só vale nesta Rinha: quem corre dela não a leva para casa. */
	void animarEmprestado(int pontos, String motivo) {
		final int antes = torcidaMinha.valor();
		animar(true, pontos, motivo);
		torcidaEmprestada += torcidaMinha.valor() - antes;
	}

	/** O item agindo no mundo: a figura dele salta de quem o usa e o som que ele faz. {@code inteiro}: a festa toda, e não só um lembrete no meio do golpe. */
	private void agir(ItemDeRinha item, boolean meuLado, boolean inteiro) {
		// o que se joga no adversário sai do outro lado e cai neste
		final GaloEntity quem = ent(meuLado != item.noAdversario()), outro = ent(meuLado == item.noAdversario());
		efeito("sinal:" + (inteiro ? "item_" : "item_leve_") + item.id, quem, outro, RedeRinha.Momento.BATEU, 0, 1);
		if (!inteiro)
			return;
		switch (item) {
			case ESPELHO_DE_OBSIDIANA, MASCARA_DE_BAILE -> som(quem, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f);
			case TAIKO -> som(quem, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.7f);
			case GONGO -> som(quem, SoundEvents.BELL_BLOCK, 0.6f);
			case CHIFRE_DE_BANQUETE -> som(quem, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.2f);
			case CAIXINHA_DE_MUSICA -> som(quem, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4f);
			case AMPULHETA -> som(quem, SoundEvents.SAND_BREAK, 1.4f);
			case SOMBRINHA, PONCHO, PIPA -> som(quem, SoundEvents.WOOL_PLACE, 1.1f);
			case LUNETA, OCULOS_DE_AVIADOR -> som(quem, SoundEvents.SPYGLASS_USE, 1);
			case ANTOLHOS -> som(quem, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.9f);
			case DOMINO -> som(quem, SoundEvents.BONE_BLOCK_PLACE, 1.5f);
			case BUMERANGUE, CATAVENTO -> som(quem, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3f);
			case BOMBINHAS -> som(quem, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.2f);
			case ANCORA -> som(quem, SoundEvents.CHAIN_PLACE, 0.6f);
			case TREVO -> som(quem, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f);
			case PEDRA_DE_AMOLAR -> som(quem, SoundEvents.GRINDSTONE_USE, 1.3f);
			case MOEDA_DE_DUAS_CARAS -> som(quem, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), 1.8f);
			case CUIA, CANTIL -> som(quem, SoundEvents.GENERIC_DRINK.value(), 1);
			case SAIS_DE_CHEIRO -> som(quem, SoundEvents.BOTTLE_EMPTY, 1.3f);
			case DISCO_RISCADO -> som(quem, SoundEvents.NOTE_BLOCK_BIT.value(), 0.6f);
			case LIMAO_EM_CONSERVA, TINTA_DE_LULA -> som(quem, SoundEvents.SPLASH_POTION_THROW, 0.9f);
			case QUEBRA_QUEIXO -> som(quem, SoundEvents.HONEY_BLOCK_PLACE, 0.8f);
			case GUIZO -> som(quem, SoundEvents.NOTE_BLOCK_BELL.value(), 1.6f);
			case MATRACA -> som(quem, SoundEvents.NOTE_BLOCK_SNARE.value(), 1.3f);
			case CALDO_DE_CANA, CHA_DE_BOLDO -> som(quem, SoundEvents.GENERIC_DRINK.value(), 1.2f);
			case CHAPEU_DE_PALHA, LENCO_NO_PESCOCO, BOTINA -> som(quem, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.2f);
			default -> som(quem, SoundEvents.GENERIC_EAT.value(), 1.2f);
		}
	}

	private static @Nullable ItemDeRinha comida(int indice) {
		return indice >= 0 && indice < ItemDeRinha.values().length && ItemDeRinha.values()[indice].uso == ItemDeRinha.Uso.COMIDA
				? ItemDeRinha.values()[indice] : null;
	}

	private int quantas(ItemDeRinha comida) {
		return ensaio() ? despensa.getOrDefault(comida, 0) : jogador.getInventory().countItem(comida.item());
	}

	/** Por que esta comida não serve agora (chave do texto), ou null se dá. */
	@Nullable String comidaBloqueada(ItemDeRinha comida) {
		final Combatente c = meu();
		if (!Agrados.valem(desafio))
			return "rinha.item.nao.aqui";
		if (comidas.contains(comida))
			return "rinha.item.nao.repete";
		if (comidas.size() >= Numeros.COMIDAS)
			return "rinha.item.nao.limite";
		if (quantas(comida) == 0)
			return "rinha.item.nao.tem";
		return switch (comida) {
			case BROA_DE_FUBA -> c.hp >= c.hpMax ? "rinha.item.nao.vigor" : c.nadaCura() ? "rinha.item.nao.cura" : null;
			case CALDO_DE_CANA -> c.energia >= Regras.ENERGIA_MAX ? "rinha.item.nao.folego" : null;
			case SAIS_DE_CHEIRO -> desafio != null && desafio.pedido != null && desafio.pedido.emPe() ? "rinha.item.nao.pedido" : noBanco(comida).isEmpty() ? "rinha.item.nao.ninguem_caiu" : null;
			case SOPA_DE_PEDRA -> noBanco(comida).isEmpty() ? "rinha.item.nao.banco" : null;
			case DISCO_RISCADO -> adv.ultimoGolpe == null ? "rinha.item.nao.sem_golpe" : null;
			case LIMAO_EM_CONSERVA -> adv.mods.stream().noneMatch(Modificador::viravel) ? "rinha.item.nao.sem_mudanca" : null;
			case QUEBRA_QUEIXO, TINTA_DE_LULA -> adv.mods.stream().anyMatch(m -> m.imuneReducao) ? "rinha.item.nao.ele_protegido" : null;
			case GENGIBRE -> null;
			default -> c.estado == null && c.hp >= c.hpMax && c.imuneA("*") != null ? "rinha.item.nao.protegido" : null;
		};
	}

	/** Quem do banco pode receber isto: os que caíram (Sais de Cheiro) ou os feridos (Sopa de Pedra), pelo lugar no time. */
	private List<Integer> noBanco(ItemDeRinha item) {
		return java.util.stream.IntStream.range(0, meus.size()).filter(i -> i != ativo && (item == ItemDeRinha.SAIS_DE_CHEIRO ? !meus.get(i).vivo()
				: item == ItemDeRinha.SOPA_DE_PEDRA && meus.get(i).vivo() && meus.get(i).hp < meus.get(i).hpMax)).boxed().toList();
	}

	/** % do Vigor que a comida devolve (0 = nenhum). */
	private static int vigorDa(ItemDeRinha comida) {
		return comida == ItemDeRinha.BROA_DE_FUBA ? Numeros.BROA_VIGOR : comida == ItemDeRinha.CHA_DE_BOLDO ? Numeros.CHA_VIGOR : 0;
	}

	private static int parte(Combatente c, int porcento) {
		return (int) Math.ceil(c.hpMax * porcento / 100.0 - 1e-9);
	}

	private static long porcento(int hp, int hpMax) {
		return hp <= 0 ? 0 : Math.max(1, Math.round(100.0 * hp / hpMax));
	}

	/**
	 * O menu ITENS, na ordem em que aparece: a Pena de Captura, as comidas e as penas especiais (penas, só contra o do mato).
	 * Vazio onde não vale item.
	 */
	private JsonArray itensJson() {
		final JsonArray penas = new JsonArray(), l = new JsonArray();
		for (CapturaPena.Opcao p : penas())
			(p.indice() == 0 ? l : penas).add(itemJson("captura", p.indice(), BuiltInRegistries.ITEM.getKey(p.item()).getPath(), p.quantos(),
						p.pode() ? null : p.porque(), t("rinha.item.efeito.pena")));
		noMenu().forEach(c -> l.add(comidaJson(c)));
		l.addAll(penas);
		return l;
	}

	/** Os itens da mochila que aparecem no menu: as três comidas de sempre e, dos que se acham pelo mundo, só o que ele tem ou acabou de usar. */
	List<ItemDeRinha> noMenu() {
		return !Agrados.valem(desafio) ? List.of() : java.util.Arrays.stream(ItemDeRinha.values())
				.filter(c -> c.uso == ItemDeRinha.Uso.COMIDA && (!c.exclusivo() || comidas.contains(c) || quantas(c) > 0)).toList();
	}

	/** Uma comida com o que ela faria agora: em palavras ("Vigor 40% → 90%") e em números, para a tela desenhar a barra. */
	private JsonObject comidaJson(ItemDeRinha comida) {
		final Combatente c = meu();
		final List<String> faz = new ArrayList<>();
		final JsonArray barra = new JsonArray();
		if (comida == ItemDeRinha.CHA_DE_BOLDO)
			faz.add(c.estado == null ? t("rinha.item.efeito.protege", Numeros.CHA_RODADAS) : t("rinha.item.efeito.livra", Nomes.estado(lingua, c.estado)));
		if (vigorDa(comida) > 0) {
			if (!c.nadaCura()) {
				barra.add(porcento(c.hp, c.hpMax));
				barra.add(porcento(Math.min(c.hpMax, c.hp + Especiais.curaRecebida(c, parte(c, vigorDa(comida)))), c.hpMax));
				faz.add(t("rinha.item.efeito.vigor", barra.get(0).getAsLong(), barra.get(1).getAsLong()));
			}
		} else if (comida != ItemDeRinha.CALDO_DE_CANA)
			faz.add(t("rinha.item.efeito." + comida.id));
		else {
			barra.add(c.energia);
			barra.add(Math.min(Regras.ENERGIA_MAX, c.energia + Numeros.CALDO_FOLEGO));
			faz.add(t("rinha.item.efeito.folego", barra.get(0).getAsInt(), barra.get(1).getAsInt()));
		}
		final JsonObject j = itemJson("item", comida.ordinal(), comida.id, quantas(comida), comidaBloqueada(comida), String.join(" · ", faz));
		if (!barra.isEmpty())
			j.add(vigorDa(comida) > 0 ? "vigor" : "folego", barra);
		if (comida.noBanco()) {
			final JsonArray quem = new JsonArray();
			noBanco(comida).forEach(quem::add);
			j.add("banco", quem);
		}
		j.addProperty("livre", !comida.gastaVez());
		if (comidas.contains(comida))
			j.addProperty("ja", true);
		return j;
	}

	private JsonObject itemJson(String acao, int indice, String id, int quantos, @Nullable String porque, String efeito) {
		final JsonObject j = new JsonObject();
		j.addProperty("acao", acao);
		j.addProperty("indice", indice);
		j.addProperty("id", id);
		j.addProperty("quantos", quantos);
		j.addProperty("pode", porque == null);
		j.addProperty("porque", porque == null ? "" : t(porque));
		j.addProperty("efeito", efeito);
		return j;
	}

	/** Usa um item da mochila: em quem está em campo, no adversário ou em {@code banco}, o lugar de um companheiro no time. */
	private void comer(ItemDeRinha comida, int banco) {
		final Combatente c = meu();
		comidas.add(comida);
		if (ensaio())
			despensa.merge(comida, -1, Integer::sum);
		else if (!jogador.hasInfiniteMaterials())
			jogador.getInventory().clearOrCountMatchingItems(p -> p.is(comida.item()), 1, jogador.inventoryMenu.getCraftSlots());
		if (comida.exclusivo()) {
			usar(comida, banco);
			return;
		}
		passo(t("rinha.item.deu", c.nome(), comida.nome(lingua)), () -> agir(comida, true, true), ANUNCIO_EFEITO);
		if (comida == ItemDeRinha.CALDO_DE_CANA)
			MotorSuporte.ganhar(c, Numeros.CALDO_FOLEGO, ctx);
		if (comida == ItemDeRinha.CHA_DE_BOLDO)
			MotorSuporte.livrar(c, ctx);
		final int cura = c.curar(parte(c, vigorDa(comida)));
		if (cura > 0) {
			c.vigorDeComida += cura;
			evento(true, cura, "cura");
			passo(t("motor.recuperou_vigor", c.nome(), cura), () -> sinal("cura", true));
		}
		if (comida == ItemDeRinha.CHA_DE_BOLDO) {
			final Modificador m = new Modificador(comida.id, comida.nome(lingua));
			m.imuneEstado = "*";
			m.rodadas = Numeros.CHA_RODADAS;
			m.recemCriado = true;
			MotorSuporte.darMod(c, m, ctx);
		}
	}

	/** Os sete que só se acham pelo mundo ({@link ItemDeRinha#exclusivo}), cada um com o seu jeito. */
	private void usar(ItemDeRinha item, int banco) {
		final Combatente c = meu();
		final String nome = item.nome(lingua);
		passo(t(item.noAdversario() ? "rinha.item.usou_em" : "rinha.item.usou", nome, nomeLado(adv, false)), () -> agir(item, !item.noAdversario(), true), ANUNCIO_EFEITO);
		switch (item) {
			case SAIS_DE_CHEIRO, SOPA_DE_PEDRA -> {
				final List<Integer> podem = noBanco(item);
				final Combatente alvo = meus.get(podem.contains(banco) ? banco : podem.getFirst());
				final int antes = alvo.hp;
				if (item == ItemDeRinha.SAIS_DE_CHEIRO) {
					alvo.hp = parte(alvo, Numeros.SAIS_VIGOR);
					alvo.estado = null;
					alvo.ocorrenciasVeneno = 0;
					alvo.caiu = false;
				} else
					alvo.curar(parte(alvo, Numeros.SOPA_VIGOR));
				alvo.vigorDeComida += alvo.hp - antes;
				passo(t("rinha.item." + item.id, alvo.nome(), alvo.hp - antes), () -> sinal("cura", true));
			}
			case DISCO_RISCADO -> {
				adv.disco = true;
				final Golpe g = escolhaDele().golpe();
				passo(t("rinha.item.disco_riscado", nomeLado(adv, false), g == null ? "" : g.nome(lingua)), () -> sinal("debuff", false));
			}
			case LIMAO_EM_CONSERVA -> {
				adv.mods.forEach(Modificador::virar);
				passo(t("rinha.item.limao_em_conserva", nomeLado(adv, false)), () -> sinal("debuff", false));
			}
			case QUEBRA_QUEIXO -> {
				final Modificador m = new Modificador(item.id, nome);
				m.soAtaca = true;
				m.rodadas = Numeros.QUEIXO_RODADAS;
				m.recemCriado = false; // a rodada de agora já conta: ele ainda vai agir nela
				MotorSuporte.darMod(adv, m, ctx);
			}
			case TINTA_DE_LULA -> {
				final Modificador m = new Modificador(item.id, nome);
				m.precisao = -Numeros.TINTA_ERRA;
				m.ataques = 1;
				MotorSuporte.darMod(adv, m, ctx);
			}
			case GENGIBRE -> {
				c.gengibre = true;
				passo(t("rinha.item.gengibre", c.nome()), () -> sinal("energia", true));
			}
			default -> throw new IllegalStateException(item.id);
		}
	}

	// ---- a Pena no meio da luta: a conta é de captura/CapturaPena ----

	/** Quanto dura cada uma das três pulsadas do rubi antes do resultado, em ticks. */
	private static final int PULSO = ContaDaPena.SUSPENSE / 3;
	/** Tentativas com a Pena que esta Rinha já gastou. */
	private int penasGastas;

	private CapturaPena.Luta comoVai() {
		return new CapturaPena.Luta(ContaDaPena.naRinha(adv.hp, adv.hpMax, adv.estado != null), penasGastas,
				br.galetocraft.estreia.Estreia.entregue(entAdv, adv.hp, adv.hpMax));
	}

	/** Cada pena que o jogador tem e se ela serve agora, para o menu ITENS. Galeto dos outros não se captura: nenhuma. */
	List<CapturaPena.Opcao> penas() {
		if (desafio != null)
			return List.of();
		final List<CapturaPena.Opcao> l = CapturaPena.opcoesNaRinha(jogador, entAdv, comoVai());
		return !temTurmaDePe() ? l : l.stream().map(o -> new CapturaPena.Opcao(o.indice(), o.item(), o.quantos(), false, "rinha.captura.turma")).toList();
	}

	/** Há outro do lado de lá à espera: os companheiros não deixam a Pena chegar perto. Ela só serve no último. */
	private boolean temTurmaDePe() {
		return turma != null && advs.stream().filter(Combatente::vivo).count() > 1;
	}

	/** A pena deste índice, no lugar da vez: o rubi pulsa três vezes e sai o resultado. */
	private boolean tentarCaptura(int indice) {
		PenaDoJogador.recolher(jogador, acharPena());
		final CapturaPena.Lance lance = CapturaPena.tentarNaRinha(jogador, entAdv, comoVai(), indice);
		penasGastas = lance.cismou() ? ContaDaPena.TENTATIVAS : penasGastas + 1;
		passo(t("rinha.captura.usou", CapturaPena.nome(lingua, indice)), () -> Tentativas.mostrar(Momento.PRENDEU, jogador, entAdv, indice,
				3 * (acelerado || sempreAcelerado ? Math.min(PULSO, RITMO_ACELERADO) : PULSO)), PULSO);
		passo(null, null, PULSO);
		passo(null, null, PULSO);
		if (!lance.pegou()) {
			final int restam = ContaDaPena.TENTATIVAS - penasGastas;
			passo(restam == 0 ? t("rinha.captura.escapou.nenhuma", adv.nome()) : restam == 1 ? t("rinha.captura.escapou.uma", adv.nome())
					: t("rinha.captura.escapou", adv.nome(), restam), () -> {
				Tentativas.mostrar(Momento.ESCAPOU, jogador, entAdv, indice, 0);
				entAdv.tocar("sacudir");
			}, ANUNCIO_ATAQUE);
			return false;
		}
		finalizando = true;
		// a XP sai no mesmo passo em que ele é guardado: se o jogador sair antes, não há nem uma coisa nem outra
		passo(t("rinha.captura.pegou", adv.nome()), () -> {
			final boolean especieNova = br.galetocraft.captura.Descobertas.de(jogador).conhecimento(adv.id())
					!= br.galetocraft.captura.Descobertas.Conhecimento.CAPTURADA;
			final EquipeTreinador.Guardado novo = CapturaPena.guardarDaRinha(jogador, entAdv, lance);
			if (novo == null) { // a pena especial saiu da mochila no meio do suspense: como no mato, o feixe se desfaz
				Tentativas.mostrar(Momento.DESFEZ, jogador, entAdv, indice, 0);
				encerrar(null, EventosRinha.Fim.INTERROMPIDA);
				return;
			}
			Tentativas.mostrar(especieNova ? Momento.PEGOU_NOVA : Momento.PEGOU, jogador, entAdv, indice, 0);
			entAdv.discard();
			final StringBuilder resumo = new StringBuilder(t("rinha.captura.resumo", adv.nome()));
			repartirXp(especieNova ? "xp.lutou_especie_nova" : "xp.lutou_captura", XpBando.captura(adv.especie, adv.individuo.nivel(), maiorQueLutou(), especieNova),
					novo.id(), resumo);
			final List<Combatente> caidos = advs.stream().filter(c -> !c.vivo()).toList();
			if (!caidos.isEmpty())
				pagar(caidos, resumo); // os da turma que caíram antes dele
			gravarEquipe();
			finalizar(resumo.toString(), EventosRinha.Fim.CAPTURA);
			podePular = true;
		}, FESTA_DA_PENA);
		return true;
	}

	/** O galeto encolhe no feixe e as penas estouram: a tela espera isto antes de fechar. */
	private static final int FESTA_DA_PENA = 30;

	private ItemStack acharPena() {
		for (int i = 0; i < jogador.getInventory().getContainerSize(); i++) {
			final ItemStack s = jogador.getInventory().getItem(i);
			if (s.is(ModItens.PENA_CAPTURA))
				return s;
		}
		return ItemStack.EMPTY;
	}

	private void vitoria() {
		if (ensaio()) {
			passo(t("rinha.vitoria"), null);
			finalizar(t("rinha.vitoria"), EventosRinha.Fim.VITORIA);
			return;
		}
		// ele cai e fica: o resto do fim é a CenaFinal, com o jogador já solto
		carimbo(t("rinha.carimbo.vitoria"), 0xFFD54A);
		passo(turma != null ? t("rinha.turma.venceu", adv.nome()) : desafio == null ? t("rinha.venceu.no_mato", adv.nome()) : desafio.fraseVenceu != null ? desafio.fraseVenceu
				: t(desafio.ensina() ? "rinha.venceu.treino" : "rinha.venceu", Textos.noMeio(desafio.nome)), () -> {
					cair(ent(false));
					podePular = true;
				}, DESMAIO);
		Agrados.derrubou(meu(), ctx);
		final StringBuilder resumo = new StringBuilder(t("rinha.vitoria"));
		if (seguidas)
			pagar(ativoAdv);
		else
			pagar(advs, resumo);
		gravarEquipe();
		finalizar(resumo.toString(), EventosRinha.Fim.VITORIA);
	}

	/** O que vale ter vencido estes: a XP, a Têmpera e, num treino, o golpe. */
	private void pagar(List<Combatente> vencidos, StringBuilder resumo) {
		if (desafio == null || desafio.daXp) {
			final long xp = xpDaVitoria(vencidos);
			xpDaRinha += xp;
			repartirXp("xp.lutou", xp, null, resumo);
		}
		if (desafio != null && desafio.ensina())
			aprenderNoTreino(resumo);
		final String tempera = desafio == null || desafio.daTempera ? darTempera(vencidos) : null;
		if (tempera != null)
			passo(tempera, null);
	}

	/** Uma das lutas seguidas foi vencida. Quanto ela deu de XP se lê na hora; no fim, o resumo traz a soma ({@link #xpDeQuemLutou}). */
	private void pagar(int qual) {
		if (desafio.seguidas.paga(qual))
			pagar(List.of(advs.get(qual)), new StringBuilder());
	}

	/** A XP que cada um que lutou já ganhou nesta Rinha. */
	private long xpDeQuemLutou;

	/** Grava a XP e a Têmpera na equipe (e manda para o cliente). */
	private void gravarEquipe() {
		EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).copia());
		// subir de nível revela no Galetário os golpes que a espécie aprende até lá
		br.galetocraft.captura.Descobertas.sincronizarBando(jogador);
	}

	/** A XP inteira da vitória: a de cada um que o outro lado trouxe. O trio de um Mestre vale três. */
	private long xpDaVitoria(List<Combatente> vencidos) {
		final int maior = maiorQueLutou();
		return vencidos.stream().mapToLong(c -> XpBando.vitoria(c.especie, c.individuo.nivel(), maior)).sum();
	}

	/** O nível do mais forte dos meus que entraram em campo. */
	private int maiorQueLutou() {
		return meus.stream().filter(c -> c.entrouEmCampo).mapToInt(c -> c.individuo.nivel()).max().orElse(1);
	}

	/**
	 * De grão em grão: quem entrou em campo leva a sua parte (a XP inteira) e o resto do Bando, que assistiu, leva a dele (a
	 * metade). Uma linha para cada grupo; quem subiu de nível aparece pelo nome.
	 *
	 * @param linha         a frase de quem lutou ("xp.lutou"...)
	 * @param capturadoAgora o galeto que acabou de entrar no Bando e não ganha nada (null se não houve captura)
	 */
	private void repartirXp(String linha, long inteira, UUID capturadoAgora, StringBuilder resumo) {
		final PartilhaXp p = PartilhaXp.get();
		final long lutou = PartilhaXp.parte(inteira, p.lutou()), assistiu = PartilhaXp.parte(inteira, p.assistiu());
		final List<Combatente> lutaram = meus.stream().filter(c -> c.entrouEmCampo).toList();
		if (lutou > 0 && lutaram.stream().anyMatch(c -> XpBando.sobe(c.individuo))) {
			passo(t(linha, lutou), null);
			resumo.append(" +").append(lutou).append(" XP");
			xpDeQuemLutou += lutou;
			for (Combatente c : lutaram)
				subir(c, lutou, resumo);
		}
		final List<UUID> foraDaPlateia = new ArrayList<>();
		if (capturadoAgora != null)
			foraDaPlateia.add(capturadoAgora);
		lutaram.stream().filter(c -> c.guardado != null).forEach(c -> foraDaPlateia.add(c.guardado.id()));
		final List<EquipeTreinador.Guardado> assistiram = assistiu <= 0 ? List.of() : XpBando.assistiram(jogador, foraDaPlateia);
		if (!assistiram.isEmpty())
			aprenderAssistindo(assistiram, assistiu, resumo);
	}

	/** Os golpes que os do feno aprenderam subindo de nível: o jogador lê no chat depois da cena do fim, para não taparem a dica da última Pena. */
	private final List<String> aprendidosAssistindo = new ArrayList<>();

	private void subir(Combatente c, long xp, StringBuilder resumo) {
		final XpBando.Ganho ganho = XpBando.ganhar(c.especie, c.individuo, c.agrado, xp);
		if (ganho.aMais() > 0)
			passo(t("xp.depressa", c.nome(), ganho.aMais()), null);
		if (!ganho.subiu())
			return;
		resumo.append(t("xp.resumo_nivel", c.nome(), ganho.subiuPara()));
		passo(t("xp.subiu", c.nome(), ganho.subiuPara()), () -> som(entMeu, SoundEvents.PLAYER_LEVELUP, 1.0f));
		ganho.golpes().forEach(novo -> passo(t("xp.aprendeu", c.nome(), novo.nome(lingua)), null));
	}

	/** O resto do Bando: uma linha com a XP, outra com quem subiu. Os golpes novos deles vão para o chat, no fim. */
	private void aprenderAssistindo(List<EquipeTreinador.Guardado> assistiram, long xp, StringBuilder resumo) {
		passo(t("xp.assistiu", xp), null);
		resumo.append(t("xp.resumo_bando", xp));
		final List<String> subiram = new ArrayList<>();
		String umSo = null;
		for (EquipeTreinador.Guardado g : assistiram) {
			final XpBando.Ganho ganho = XpBando.ganhar(g, xp);
			if (!ganho.subiu())
				continue;
			final String nome = Apelidos.nome(lingua, g);
			umSo = t("xp.subiu", nome, ganho.subiuPara());
			subiram.add(t("xp.nome_e_nivel", nome, ganho.subiuPara()));
			resumo.append(t("xp.resumo_nivel", nome, ganho.subiuPara()));
			ganho.golpes().forEach(novo -> aprendidosAssistindo.add(t("xp.aprendeu", nome, novo.nome(lingua))));
		}
		if (!subiram.isEmpty())
			passo(subiram.size() == 1 ? umSo : t("xp.subiram", String.join(" · ", subiram)),
					() -> som(entMeu, SoundEvents.PLAYER_LEVELUP, 1.2f), RITMO + 6 * subiram.size());
	}

	/** Treino: aprende o golpe se a demonstração valeu (acerto ou observação) e venceu na mesma batalha. */
	private void aprenderNoTreino(StringBuilder resumo) {
		final Combatente ap = desafio.aprendiz;
		if (!desafio.demonstrado) {
			passo(t(desafio.ofensivo() ? "rinha.treino.nao_levou" : "rinha.treino.nao_viu", ap.nome(), desafio.golpe.nome(lingua)), null);
			return;
		}
		ap.individuo.aprenderComMestre(desafio.golpe.id());
		final List<String> escolhidos = br.galetocraft.captura.EquiparGolpes.escolhidos(ap.especie, ap.individuo);
		if (!escolhidos.isEmpty() && escolhidos.size() < br.galetocraft.galo.Individuo.VAGAS_GOLPES) {
			escolhidos.add(desafio.golpe.id());
			ap.individuo.escolherGolpes(escolhidos);
		}
		br.galetocraft.captura.Descobertas.aprenderComMestre(jogador, ap.especie, desafio.golpe.id());
		resumo.append(t("rinha.treino.resumo", ap.nome(), desafio.golpe.nome(lingua)));
		passo(t("rinha.treino.aprendeu", ap.nome(), desafio.golpe.nome(lingua), desafio.nome),
				() -> som(entMeu, SoundEvents.PLAYER_LEVELUP, 1.4f));
	}

	/**
	 * Têmpera da vitória: cada galeto derrotado dá +10 no atributo mais alto da espécie dele a quem entrou em campo (até
	 * 100 em cada atributo). Devolve o aviso, ou null se ninguém ganhou.
	 */
	String darTempera(List<Combatente> vencidos) {
		final java.util.EnumMap<Atributo, Integer> ganho = new java.util.EnumMap<>(Atributo.class);
		for (Combatente c : vencidos)
			ganho.merge(c.especie.maiorAtributo(), br.galetocraft.galo.Individuo.TEMPERA_POR_VITORIA, Integer::sum);
		boolean alguem = false;
		for (Combatente c : meus)
			if (c.entrouEmCampo)
				for (var g : ganho.entrySet())
					alguem |= c.individuo.ganharTempera(g.getKey(), g.getValue()) > 0;
		if (!alguem)
			return null;
		return t("rinha.tempera", String.join(", ", ganho.entrySet().stream().map(g -> t("rinha.tempera.ponto", g.getValue(), g.getKey().nome(lingua))).toList()));
	}

	/** Agenda o fim depois das mensagens que ainda estão na fila. */
	private void finalizar(String mensagem, EventosRinha.Fim fim) {
		finalizando = true;
		if (ensaio()) {
			encerrada = true;
			venceu = fim == EventosRinha.Fim.VITORIA || fim == EventosRinha.Fim.CAPTURA;
			return;
		}
		decidido = fim;
		resumoDoFim = mensagem;
		fila.addLast(new Passo(null, () -> encerrar(mensagem, fim), 0, 0, 0, 0, "", ""));
	}

	/** Como a Rinha acabou, se o último galeto já caiu e só faltam as mensagens (null = ainda não acabou). */
	private EventosRinha.Fim decidido;
	private String resumoDoFim;
	/** O último já caiu à vista de todos: daqui em diante só há mensagens, e a pessoa pode pular o que falta. */
	private boolean podePular;

	/** A tecla R depois do último nocaute: o que se ganhou já está guardado, e as mensagens que faltam não se esperam. Devolve se acabou agora. */
	boolean pular() {
		if (!podePular || decidido == null || encerrada)
			return false;
		encerrar(resumoDoFim, decidido);
		return true;
	}

	/**
	 * Fecha a Rinha agora (também usado quando o jogador sai ou algo some do mundo: INTERROMPIDA) e solta o jogador. Com
	 * vencedor, os dois galetos e a arena passam para a {@link CenaFinal}; nos outros fins tudo se desmonta na hora. Quem
	 * sai depois do último nocaute não perde (nem apaga) o que já estava decidido.
	 */
	void encerrar(String mensagem, EventosRinha.Fim pedido) {
		if (encerrada)
			return;
		mostrarAura(true, "", false);
		mostrarAura(false, "", false);
		encerrada = true;
		final EventosRinha.Fim comoAcabou = pedido == EventosRinha.Fim.INTERROMPIDA && decidido != null ? decidido : pedido;
		if (torcidaEmprestada > 0 && (comoAcabou == EventosRinha.Fim.FUGA || comoAcabou == EventosRinha.Fim.INTERROMPIDA)) {
			torcidaMinha.empurrar(-torcidaEmprestada);
			salvarTorcida();
		}
		fila.clear();
		final JsonObject fim = new JsonObject();
		fim.addProperty("aberta", false);
		fim.addProperty("fim", comoAcabou.name());
		if (jogador.connection != null)
			ServerPlayNetworking.send(jogador, new RedeRinha.Estado(fim.toString()));
		if (mensagem != null) {
			final MutableComponent resumo = Component.literal(seguidas && xpDeQuemLutou > 0 ? mensagem + " +" + xpDeQuemLutou + " XP" : mensagem);
			jogador.displayClientMessage(resumo.withStyle(
					comoAcabou == EventosRinha.Fim.VITORIA || comoAcabou == EventosRinha.Fim.CAPTURA ? ChatFormatting.GOLD : ChatFormatting.GRAY), false);
		}
		restaurarPosicao(investindo);
		if (volta != null && jogador.isAlive() && jogador.level() == mundo && jogador.position().closerThan(posJogador, 1)) {
			jogador.teleportTo(volta.x, volta.y, volta.z);
			if (entMeu != null && entAdv != null)
				GerenciadorRinhas.virarCamera(jogador, entMeu, entAdv);
		}
		GerenciadorRinhas.remover(jogador);
		if (turma != null)
			turma.soltar(entAdv);
		plateiaMinha.arquibancada.terminou(comoAcabou, xpDaRinha);
		if ((comoAcabou == EventosRinha.Fim.VITORIA || comoAcabou == EventosRinha.Fim.DERROTA) && jogador.isAlive()
				&& entMeu != null && entMeu.isAlive() && entAdv != null && entAdv.isAlive())
			GerenciadorRinhas.comecarCena(jogador, new CenaFinal(this, comoAcabou == EventosRinha.Fim.VITORIA, arena, plateiaMinha, plateiaAdv));
		else
			desmontar(comoAcabou);
		aprendidosAssistindo.forEach(a -> GerenciadorRinhas.dizer(jogador, Component.literal(a).withStyle(ChatFormatting.YELLOW)));
		avisarFim(comoAcabou);
	}

	/** Fim sem cena: os galetos de alguém somem, o indomado fica livre e a arena vai embora. */
	private void desmontar(EventosRinha.Fim comoAcabou) {
		if (entMeu != null && entMeu.isAlive()) {
			particulas(entMeu, Miudos.NUVEM, 12);
			entMeu.discard();
		}
		if (entAdv != null && entAdv.isAlive()) {
			if (desafio != null)
				entAdv.discard(); // galeto do desafiante só existe durante a Rinha
			else {
				entAdv.definirEmRinha(false);
				if (comoAcabou == EventosRinha.Fim.VITORIA && !entAdv.papel().rival())
					entAdv.irEmbora(); // o jogador venceu, mas não está ali para ver a cena (o rival fica: Rivais cuida dele)
			}
		}
		arena.remover();
		plateiaMinha.remover();
		if (plateiaAdv != null)
			plateiaAdv.remover();
	}

	/** Como cada galeto meu saiu, e o que eles comeram. */
	private EventosRinha.Sobra sobra() {
		final java.util.Map<UUID, Integer> vigor = new java.util.HashMap<>();
		for (Combatente c : meus)
			if (c.guardado != null)
				vigor.put(c.guardado.id(), c.hp);
		return new EventosRinha.Sobra(vigor, java.util.Set.copyOf(comidas), meu().guardado == null ? null : meu().guardado.id());
	}

	/** Anota a Rinha na memória de quem lutou e avisa o resto do jogo ({@link EventosRinha#TERMINOU}). */
	private void avisarFim(EventosRinha.Fim comoAcabou) {
		if (comoAcabou == EventosRinha.Fim.VITORIA)
			Caderneta.marcar(jogador, Caderneta.Meta.RINHA);
		final List<UUID> lutaram = meus.stream().filter(c -> c.entrouEmCampo && c.guardado != null).map(c -> c.guardado.id()).toList();
		if (comoAcabou != EventosRinha.Fim.INTERROMPIDA && comoAcabou != EventosRinha.Fim.FUGA) {
			EquipeTreinador eq = EquipeTreinador.de(jogador);
			for (UUID id : lutaram)
				eq = eq.mudar(id, g -> g.comMemoria(g.memoria().comRinha(comoAcabou != EventosRinha.Fim.DERROTA)));
			EquipeTreinador.gravar(jogador, eq);
		}
		if (comoAcabou == EventosRinha.Fim.VITORIA)
			NomeDeGuerra.vitoria(jogador, feitos.deQuemLutou(this));
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final EventosRinha.Resultado r = new EventosRinha.Resultado(jogador, desafio, comoAcabou,
				lutaram.stream().map(eq::achar).filter(java.util.Objects::nonNull).toList(), advs.stream().map(c -> c.especie).toList(),
				advs.stream().mapToInt(c -> c.individuo.nivel()).max().orElse(1),
				desafio == null && entAdv != null && entAdv.isAlive() ? entAdv : null, turno, feitos.fatos(this), sobra(),
				advs.stream().filter(c -> !c.vivo()).map(c -> c.individuo.nivel()).toList());
		if (desafio != null)
			desafio.aoTerminar.accept(r);
		EventosRinha.TERMINOU.invoker().terminou(r);
	}

	// ------------------------------------------------------------------ visual no mundo

	/** O galeto em campo de um lado, no momento em que o efeito acontece (pode ter havido troca). */
	private GaloEntity ent(boolean meuLado) {
		return meuLado ? entMeu : entAdv;
	}

	boolean finalizando() {
		return finalizando;
	}

	/** Carimbo de impacto na tela, no próximo passo da linha do tempo ("SUPER EFICAZ!", "NOCAUTE!", "EMBALO!"). */
	private void carimbo(String texto, int cor) {
		impacto = new JsonObject();
		impacto.addProperty("id", ++impactoId);
		impacto.addProperty("texto", texto);
		impacto.addProperty("cor", cor);
	}

	/** Quando o passo com um dano ou cura novo toca, o número sai de cima do galeto, no mundo. */
	private void numeroNoMundo(JsonObject estado) {
		if (estado == null || !estado.has("evento"))
			return;
		final JsonObject ev = estado.getAsJsonObject("evento");
		final int id = ev.get("id").getAsInt();
		if (id <= ultimoNumero)
			return;
		ultimoNumero = id;
		final boolean cura = "cura".equals(ev.get("tipo").getAsString());
		final int valor = ev.get("valor").getAsInt();
		if (valor > 0)
			arena.numero(ent("meu".equals(ev.get("lado").getAsString())), (cura ? "+" : "-") + valor, cura ? 0x5DDC5A : 0xFF4A3A);
	}

	private void evento(boolean meuLado, int valor, String tipo) {
		ultimoEvento = new JsonObject();
		ultimoEvento.addProperty("id", ++eventoId);
		ultimoEvento.addProperty("lado", meuLado ? "meu" : "adv");
		ultimoEvento.addProperty("valor", valor);
		ultimoEvento.addProperty("tipo", tipo);
	}

	/**
	 * Investida em 3 atos, no compasso do gesto do golpe: recua um pouco enquanto arma ({@link #INV_PREPARA} ticks), avança
	 * acelerando ({@link #INV_BOTE} ticks, a chegada cai junto com a batida) e segura até a batida, a esquiva ou o erro pedirem a
	 * volta ({@link #voltarInvestida()}): fica mais {@link #INV_FICA} ticks, para o golpe ter peso, e volta num pulinho de costas de
	 * {@link #INV_VOLTA} ticks. Se ninguém pedir, volta sozinho depois de {@link #INV_MAXIMO} ticks. Gesto mais comprido espera a
	 * parte em que ele só arma o golpe; mais curto, recua menos.
	 */
	private static final int INV_PREPARA = 14, INV_BOTE = 8, INV_FICA = 3, INV_VOLTA = 8, INV_MAXIMO = 40;
	private static final double INV_RECUO = 0.15, INV_AVANCO = 0.9;
	/** A partir de que parte do Vigor de quem apanha o tranco é o forte. */
	private static final double DOR_FORTE = 0.25;
	/** A volta da investida começou (tick da volta, deslocamento de onde voltou). */
	private int tickVolta = -1;
	private double deslocamento, deslocamentoNaVolta;
	/** Ticks parado antes de recuar, e quantos o recuo leva desta vez. */
	private int esperaInvestida, preparaInvestida = INV_PREPARA, maximoInvestida = INV_MAXIMO;
	/** O gesto da ação de agora, e em quantos ticks ele recomeça (golpe de vários acertos); 0 = não recomeça. */
	private ClipesRinha.@Nullable Clipe gestoDaAcao;
	private @Nullable GaloEntity quemRepete;
	private int repeteEm;
	private String gestoQueRepete = "";
	/** O gesto que ainda vai começar, e em quantos ticks: houve aviso demais antes da pancada. */
	private @Nullable Runnable gestoGuardado;
	private int gestoEm;

	/** Golpe de vários acertos: ele fica onde está e faz o gesto outra vez, na conta de bater junto com o próximo acerto. */
	private boolean baterDeNovo(@Nullable GaloEntity quem, int falta, int vez) {
		return gestoDaAcao != null && emendar(quem, falta, gestoDaAcao.vao(vez + 1) > 0 ? null : gestoDaAcao); // o clipe que já traz a próxima pancada só segue
	}

	/** O golpe da asa do Vésperon, emendado no da espada. */
	private boolean asaCaida(@Nullable GaloEntity quem, int falta) {
		return emendar(quem, falta, ClipesRinha.ASA_CAIDA);
	}

	private boolean emendar(@Nullable GaloEntity quem, int falta, ClipesRinha.@Nullable Clipe gesto) {
		if (quem == null || falta <= 0)
			return false;
		if (gesto != null) {
			quemRepete = quem;
			gestoQueRepete = gesto.nome();
			repeteEm = Math.max(1, falta - gesto.impacto());
		}
		if (investindo == quem && tickVolta < 0)
			maximoInvestida = tickInvestida + falta + INV_MAXIMO;
		return true;
	}

	/**
	 * Golpe com todas as pancadas num clipe só: a próxima cai {@code vao} ticks depois da de antes. Os avisos do meio (a ilusão que se
	 * desfez, a asa que acordou) ficam na tela só o que couber entre as duas.
	 */
	private void encaixar(int vao) {
		if (vao <= 0 || ensaio())
			return;
		final Deque<Passo> avisos = new ArrayDeque<>();
		while (!fila.isEmpty() && fila.peekLast().batida() != acao)
			avisos.addFirst(fila.pollLast());
		final Passo antes = fila.pollLast();
		final int cada = Math.max(1, vao / (avisos.size() + 1) - 1);
		int tempo = 0;
		for (Passo p : avisos)
			tempo += Math.min(p.espera(), cada) + 1;
		if (antes != null)
			fila.addLast(antes.comEspera(Math.max(1, vao - tempo - 1)));
		for (Passo p : avisos)
			fila.addLast(p.comEspera(Math.min(p.espera(), cada)));
	}

	/** O corpo começa o golpe na conta de a batida do gesto cair junto com a pancada, que vem daqui a {@code falta} ticks. */
	private void comecarGesto(ClipesRinha.Clipe clipe, @Nullable GaloEntity quem, @Nullable GaloEntity alvo, int falta) {
		if (quem == null)
			return;
		gestoGuardado = () -> {
			if (!quem.isAlive() || quem.isDesmaiado())
				return;
			quem.tocar(clipe.nome());
			if (clipe.avanca())
				investir(quem, alvo, clipe.impacto());
		};
		gestoEm = falta - 1 - clipe.impacto();
		if (gestoEm <= 0) {
			gestoGuardado.run();
			gestoGuardado = null;
		}
	}

	private void repetirGesto() {
		if (repeteEm <= 0 || --repeteEm > 0)
			return;
		if (quemRepete != null && quemRepete.isAlive() && !quemRepete.isDesmaiado())
			quemRepete.tocar(gestoQueRepete);
		quemRepete = null;
	}

	private void investir(@Nullable GaloEntity atk, @Nullable GaloEntity alvo, int impacto) {
		if (atk == null || alvo == null)
			return;
		restaurarPosicao(investindo);
		investindo = atk;
		origemInvestida = atk.position();
		final Vec3 d = alvo.position().subtract(atk.position());
		direcaoInvestida = new Vec3(d.x, 0, d.z).normalize();
		tickInvestida = 0;
		tickVolta = -1;
		deslocamento = 0;
		esperaInvestida = Math.max(0, impacto - INV_PREPARA - INV_BOTE);
		preparaInvestida = Math.clamp(impacto - INV_BOTE, 1, INV_PREPARA);
		maximoInvestida = INV_MAXIMO;
	}

	/** O impacto (ou a esquiva, ou o erro) chegou: o atacante volta ao lugar. */
	private void voltarInvestida() {
		if (investindo != null && tickInvestida >= 0 && tickVolta < 0) {
			tickVolta = 0;
			deslocamentoNaVolta = deslocamento;
		}
	}

	private void animarInvestida() {
		if (investindo == null || tickInvestida < 0)
			return;
		if (!investindo.isAlive()) {
			restaurarPosicao(investindo);
			return;
		}
		if (esperaInvestida > 0 && tickVolta < 0) {
			esperaInvestida--;
			return;
		}
		if (tickVolta < 0 && tickInvestida >= maximoInvestida)
			voltarInvestida();
		if (tickVolta >= 0) {
			if (tickVolta >= INV_FICA + INV_VOLTA) {
				restaurarPosicao(investindo);
				return;
			}
			final double f = Math.max(0, ++tickVolta - INV_FICA) / (double) INV_VOLTA;
			deslocamento = deslocamentoNaVolta * (1 - f * f * (3 - 2 * f));             // o pulinho de costas: junto com os pés do gesto
		} else if (tickInvestida < preparaInvestida) {
			deslocamento = -INV_RECUO * Math.sin((double) tickInvestida / preparaInvestida * Math.PI / 2);
		} else if (tickInvestida < preparaInvestida + INV_BOTE) {
			final double f = (double) (tickInvestida - preparaInvestida + 1) / INV_BOTE;
			deslocamento = -INV_RECUO + (INV_AVANCO + INV_RECUO) * f * f;               // acelera até o alvo
		} else {
			deslocamento = INV_AVANCO;                                                  // segura no alvo
		}
		final Vec3 p = origemInvestida.add(direcaoInvestida.scale(deslocamento));
		investindo.setPos(p.x, p.y, p.z);
		tickInvestida++;
	}

	private void restaurarPosicao(GaloEntity e) {
		if (e != null && e == investindo && origemInvestida != null) {
			e.setPos(origemInvestida.x, origemInvestida.y, origemInvestida.z);
			investindo = null;
			tickInvestida = -1;
			tickVolta = -1;
			deslocamento = 0;
		}
	}

	/** Quem apanha reage com o corpo: um tranco curto, ou, no golpe em cheio, é jogado para trás e quase cai. */
	private void sentirDor(@Nullable GaloEntity e, boolean emCheio) {
		if (e != null && e.isAlive() && !e.isDesmaiado())
			e.tocar(emCheio ? GaloEntity.DOR_FORTE : GaloEntity.ACAO_DOR);
	}

	/** O corpo reclama do que não foi pancada: o veneno, o fogo, o próprio erro. */
	private void sentirDor(@Nullable GaloEntity e) {
		sentirDor(e, false);
	}

	/** Cai desmaiado e fica no chão até sair de cena. */
	private void cair(GaloEntity e) {
		if (e != null && e.isAlive()) {
			e.desmaiar(true);
			Vozes.cair(e);
			exibirSe(e == ent(true) ? ent(false) : ent(true));
		}
		particulas(e, Miudos.NUVEM, 8);
	}

	/** Quanto quem ficou de pé olha o tombo antes de se exibir, em ticks. */
	private static final int OLHA_O_TOMBO = 14;

	/** O outro caiu: quem ficou de pé vê o tombo e estufa o peito. */
	private void exibirSe(@Nullable GaloEntity quem) {
		if (quem == null)
			return;
		gestoGuardado = () -> {
			if (quem.isAlive() && !quem.isDesmaiado())
				quem.tocar(GaloEntity.EXIBIR);
		};
		gestoEm = OLHA_O_TOMBO;
	}

	/** Entrada em cena: a apresentação da espécie, se ela tiver; senão, a exibição que todas têm. */
	private void seExibir(GaloEntity e) {
		if (e != null && e.isAlive() && !e.tocar(GaloEntity.APRESENTACAO))
			e.tocar(GaloEntity.EXIBIR);
	}

	/** Quem acabou de entrar se exibe 2 ticks depois (o jogo do jogador precisa receber o galeto antes da animação). */
	private void entrada(boolean meuLado) {
		passo(null, null, 2);
		passo(null, () -> seExibir(ent(meuLado)), RITMO);
	}

	private void som(GaloEntity e, SoundEvent som, float tom) {
		if (e != null)
			mundo.playSound(null, e.blockPosition(), som, SoundSource.NEUTRAL, 0.9f, tom);
	}

	private void particulas(GaloEntity e, ParticleOptions p, int n) {
		if (e == null)
			return;
		final Vec3 c = e.getBoundingBox().getCenter();
		mundo.sendParticles(p, c.x, c.y, c.z, n, e.getBbWidth() / 3, e.getBbHeight() / 3, e.getBbWidth() / 3, 0.05);
	}

	/** Quem levou o golpe se encolhe e reclama. */
	private void doer(GaloEntity alvo, boolean emCheio) {
		if (alvo == null)
			return;
		sentirDor(alvo, emCheio);
		mundo.playSound(null, alvo.blockPosition(), Vozes.som(alvo.especie(), Vozes.Som.DOR), SoundSource.NEUTRAL, 1.0f, Vozes.tom(alvo.especie(), Vozes.Som.DOR));
	}

	/** Manda mostrar o golpe para quem luta e para quem vê a Rinha de fora. O desenho é feito no computador de cada um. */
	private void efeito(String qual, @Nullable GaloEntity de, @Nullable GaloEntity em, RedeRinha.Momento momento, int ticks, int forca) {
		if (de == null || em == null)
			return;
		final RedeRinha.Efeito e = new RedeRinha.Efeito(qual, de.getId(), em.getId(), momento, ticks, forca);
		if (jogador.connection != null && !jogador.isRemoved())
			ServerPlayNetworking.send(jogador, e);
		PlayerLookup.tracking(de).stream().filter(p -> p != jogador).forEach(p -> ServerPlayNetworking.send(p, e));
	}

	private void bater(String golpe, boolean atkMeu, int forca) {
		efeito(golpe, ent(atkMeu), ent(!atkMeu), RedeRinha.Momento.BATEU, 0, forca);
	}

	private void passar(String golpe, boolean atkMeu) {
		efeito(golpe, ent(atkMeu), ent(!atkMeu), RedeRinha.Momento.PASSOU, 0, 1);
	}

	/** Golpe de vários acertos: o próximo já sai para chegar na hora certa. */
	private void comecarDeNovo(String golpe, boolean atkMeu, int qual) {
		final int falta = ateABatida(qual);
		if (falta > 0)
			efeito(golpe, ent(atkMeu), ent(!atkMeu), RedeRinha.Momento.COMECOU, falta, 1);
	}

	/** O que não é golpe: estado, cura, clima, proteção. */
	private void sinal(String qual, boolean meuLado) {
		efeito("sinal:" + qual, ent(meuLado), ent(meuLado), RedeRinha.Momento.BATEU, 0, 1);
	}

	// ------------------------------------------------------------------ estado para a tela

	private JsonObject estado(boolean reproduzindo) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final JsonObject o = new JsonObject();
		o.addProperty("aberta", true);
		o.addProperty("reproduzindo", reproduzindo);
		o.addProperty("turno", turno);
		o.addProperty("selvagem", desafio == null);
		if (desafio != null) {
			final JsonObject de = new JsonObject();
			de.addProperty("tipo", desafio.tipo.name());
			de.addProperty("nome", desafio.nome);
			de.addProperty("curto", desafio.curto);
			if (mote != null) {
				final JsonObject mo = new JsonObject();
				mo.addProperty("id", mote.id());
				mo.addProperty("elemento", desafio.elementoDoMote == null ? "" : desafio.elementoDoMote.name());
				mo.addProperty("nome", mote.nome(lingua, desafio.elementoDoMote));
				mo.addProperty("regra", mote.regra(lingua, desafio.elementoDoMote));
				de.add("mote", mo);
			} else if (desafio.pedido != null) {
				final JsonObject mo = new JsonObject();
				mo.addProperty("id", desafio.pedido.id());
				mo.addProperty("elemento", "");
				mo.addProperty("nome", desafio.pedido.nome());
				mo.addProperty("regra", desafio.pedido.regra());
				de.add("mote", mo);
			}
			o.add("desafio", de);
			if (desafio.ensina()) {
				final JsonObject t = new JsonObject();
				t.addProperty("golpe", desafio.golpe.nome(lingua));
				t.addProperty("aprendiz", desafio.aprendiz.nome());
				t.addProperty("demonstrado", desafio.demonstrado);
				t.addProperty("ofensivo", desafio.ofensivo());
				o.add("treino", t);
			}
		}
		o.addProperty("trocaObrigatoria", trocaObrigatoria && !reproduzindo);
		if (arena != null) { // a câmera da tela gira em volta dela
			final JsonArray ar = new JsonArray();
			ar.add(arena.centro().x);
			ar.add(arena.centro().y);
			ar.add(arena.centro().z);
			ar.add(arena.raio());
			o.add("arena", ar);
			o.addProperty("corpoMeu", entMeu == null ? -1 : entMeu.getId());
			o.addProperty("corpoDele", entAdv == null ? -1 : entAdv.getId());
		}
		if (desafio == null && entAdv != null && entAdv.papel() == br.galetocraft.entidade.Papel.ESTREIA)
			o.addProperty("estreia", true); // a tela ensina uma coisa por vez
		o.addProperty("penaRitmo", penaRitmo && !penaCriadaAgora ? 1 : 0);
		o.addProperty("penaRitmoNova", penaRitmo && penaCriadaAgora);
		// Mira desligada (03/12): a tela pula "Onde mirar?" e troca Guarda/Pena pela Torcida e pelo Embalo
		o.addProperty("mira", Regras.MIRA_ATIVA);
		o.add("torcida", torcidaJson(torcidaMinha));
		if (torcidaAdv != null)
			o.add("torcidaAdv", torcidaJson(torcidaAdv));
		o.add("torcidaEventos", eventosTorcida.deepCopy());
		if (impacto != null)
			o.add("impacto", impacto.deepCopy());
		if (passivaMinha != null)
			o.add("passivaMinha", passivaMinha);
		if (passivaDele != null)
			o.add("passivaDele", passivaDele);
		if (ultimoEvento != null)
			o.add("evento", ultimoEvento.deepCopy());

		final Combatente m = meu();
		final JsonObject jm = lado(m);
		nomeDeGuerra(jm, m);
		final long ini = d.xpTotal(m.individuo.nivel()), fim = d.xpTotal(m.individuo.nivel() + 1);
		jm.addProperty("xpFracao", m.individuo.nivel() >= Regras.NIVEL_MAXIMO ? 1.0
				: (m.individuo.xp() - ini) / (double) Math.max(1, fim - ini));
		final JsonArray atrs = new JsonArray();
		for (Atributo a : Atributo.values()) {
			final JsonObject at = new JsonObject();
			at.addProperty("sigla", a.sigla(lingua));
			at.addProperty("valor", m.atrEfetivo(a));
			atrs.add(at);
		}
		jm.add("atributos", atrs);
		o.add("meu", jm);
		final JsonObject ja = lado(adv);
		nomeDeGuerra(ja, adv);
		final JsonArray vistos = new JsonArray();
		for (Golpe g : golpesVistos(adv))
			vistos.add(golpeJson(g, adv));
		ja.add("golpesVistos", vistos);
		ja.addProperty("totalGolpes", adv.golpes.size());
		if (ultimoGolpeAdv != null && ultimoGolpeDe == adv)
			ja.add("ultimoGolpe", golpeJson(ultimoGolpeAdv, adv));
		if (!reproduzindo && !trocaObrigatoria && !encerrada && !finalizando && adv.vivo() && meu().vivo() && (Agrados.espia(meu()) || adv.disco))
			ja.add("vaiUsar", vaiUsar());
		if (chefe != null)
			ja.add("chefe", chefe.json(this));
		o.add("adv", ja);

		final JsonArray equipe = new JsonArray();
		for (int i = 0; i < meus.size(); i++) {
			final Combatente c = meus.get(i);
			final JsonObject e = new JsonObject();
			e.addProperty("especie", c.id());
			e.addProperty("nome", c.nome());
			e.addProperty("nivel", c.individuo.nivel());
			e.addProperty("hp", c.hp);
			e.addProperty("hpMax", c.hpMax);
			e.addProperty("ativo", i == ativo);
			e.addProperty("estado", c.estado == null ? "" : c.estado);
			agradoJson(e, c);
			if (trocaDeGraca() || Agrados.trocaLivre(c))
				e.addProperty("trocaLivre", trocaDeGraca() ? "graca" : "item");
			equipe.add(e);
		}
		o.add("equipe", equipe);
		final JsonArray eqAdv = new JsonArray();
		for (Combatente c : advs) {
			final JsonObject ea = new JsonObject();
			ea.addProperty("especie", c.id());
			ea.addProperty("hp", c.hp);
			ea.addProperty("hpMax", c.hpMax);
			ea.addProperty("ativo", c == adv);
			eqAdv.add(ea);
		}
		o.add("equipeAdv", eqAdv);

		final JsonArray golpes = new JsonArray();
		for (Golpe cartao : m.golpes) {
			final Golpe g = Novatos.comoSai(cartao, m, adv);
			final JsonObject j = new JsonObject();
			j.addProperty("nome", g.nome(lingua));
			j.addProperty("elemento", g.elemento() == null ? "" : g.elemento().name());
			j.addProperty("poder", g.poder() == null ? 0 : g.poder());
			j.addProperty("energia", m.custo(g));
			j.addProperty("categoria", g.categoria() == null ? "suporte" : g.categoria());
			j.addProperty("descricao", g.descricao() == null ? "" : g.descricao(lingua));
			j.addProperty("estado", g.estado() == null ? "" : g.estado());
			j.addProperty("chanceEstado", g.chanceEstado() == null ? 0 : Agrados.sorte(m, g.chanceEstado()));
			j.addProperty("id", g.id());
			j.addProperty("vantagem", vantagem(g, m, adv));
			final String motivo = motivo(g, m);
			j.addProperty("pode", m.podeUsar(g) && motivo == null);
			if (motivo != null)
				j.addProperty("motivo", t("rinha.nao_da_agora", motivo));
			j.addProperty("troca", temTroca(g) || marca(br.galetocraft.dados.Suportes.get().ataque(g.id()), "bate_e_volta") && trocaBloqueada(true) == null
					&& maisInteiro(meus, m) >= 0);
			golpes.add(j);
		}
		o.add("golpes", golpes);

		// clima e santuário ativos (ícone do elemento + rodadas na tela)
		final JsonArray cp = new JsonArray();
		for (String id : campo.ativos()) {
			final JsonObject c = new JsonObject();
			c.addProperty("id", id);
			c.addProperty("nome", Campo.nome(lingua, id));
			c.addProperty("rodadas", campo.rodadas(id));
			c.addProperty("elemento", Campo.elemento(id).name());
			c.addProperty("descricao", Campo.descricao(lingua, id));
			cp.add(c);
		}
		o.add("campo", cp);
		final String bloqueio = trocaBloqueada(true);
		if (bloqueio != null)
			o.addProperty("trocaBloqueada", bloqueio);

		o.add("itens", itensJson());
		o.addProperty("agradoAgiu", agradoAgiu);
		if (Agrados.valem(desafio)) {
			o.addProperty("comidas", comidas.size());
			o.addProperty("comidasCabem", Numeros.COMIDAS);
		}
		final ItemStack pena = acharPena();
		o.addProperty("temPenaCaptura", !pena.isEmpty());
		if (!pena.isEmpty())
			o.addProperty("nivelPenaCaptura", PenaDoJogador.nivel(jogador));

		final JsonArray jl = new JsonArray();
		log.forEach(jl::add);
		o.add("log", jl);
		return o;
	}

	/** O elemento deste golpe contra quem está do outro lado: 1 = forte, −1 = fraco, 0 = tanto faz (ou nem é de ataque). */
	private static int vantagem(Golpe g, Combatente atk, Combatente alvo) {
		if (g.poder() == null || g.poder() <= 0 || !"fisico".equals(g.categoria()) && !"magico".equals(g.categoria()))
			return 0;
		final double m = Agrados.elemento(Regras.multiplicadorElemental(DadosGaletocraft.get(), g.elemento(), alvo.especie), atk, null);
		return m > 1.01 ? 1 : m < 0.99 ? -1 : 0;
	}

	/** O nome completo e a linha do apelido ("o Teimoso"), para o cartão e a abertura; quem não tem fica sem os campos. */
	private void nomeDeGuerra(JsonObject lado, Combatente c) {
		if (c.apelido.isEmpty())
			return;
		lado.addProperty("nomeCompleto", c.nomeCompleto(lingua));
		if (!Apelidos.guerra(c.apelido).isEmpty())
			lado.addProperty("apelido", Apelidos.comArtigo(lingua, c.individuo, c.apelido));
	}

	/** O que ele vai fazer nesta rodada: o golpe (com tudo do cartão), "troca" ou "quieto". */
	private JsonObject vaiUsar() {
		final Escolha e = escolhaDele();
		final JsonObject j = e.golpe() == null || e.troca() >= 0 ? new JsonObject() : golpeJson(e.golpe(), adv);
		if (e.troca() >= 0)
			j.addProperty("troca", true);
		else if (e.golpe() == null)
			j.addProperty("quieto", true);
		else
			j.addProperty("vantagem", vantagem(Novatos.comoSai(e.golpe(), adv, meu()), adv, meu()));
		return j;
	}

	/** O que este galeto do outro lado já mostrou: nada dos companheiros dele. */
	java.util.Set<Golpe> golpesVistos(Combatente c) {
		return golpesVistosAdv.getOrDefault(c, java.util.Set.of());
	}

	private JsonObject golpeJson(Golpe cartao, Combatente dono) {
		final Golpe g = Novatos.comoSai(cartao, dono, ctx.adversario(dono));
		final JsonObject j = new JsonObject();
		j.addProperty("nome", g.nome(lingua));
		j.addProperty("elemento", g.elemento() == null ? "" : g.elemento().name());
		j.addProperty("poder", g.poder() == null ? 0 : g.poder());
		j.addProperty("energia", g.energia() == null ? 0 : g.energia());
		j.addProperty("categoria", g.categoria() == null ? "suporte" : g.categoria());
		j.addProperty("descricao", g.descricao() == null ? "" : g.descricao(lingua));
		j.addProperty("estado", g.estado() == null ? "" : g.estado());
		j.addProperty("chanceEstado", g.chanceEstado() == null ? 0 : g.chanceEstado());
		j.addProperty("pode", dono.podeUsar(g));
		j.addProperty("id", g.id());
		return j;
	}

	private JsonObject lado(Combatente c) {
		final JsonObject j = new JsonObject();
		j.addProperty("especie", c.id());
		j.addProperty("nome", c.nome());
		j.addProperty("nivel", c.individuo.nivel());
		j.addProperty("sexo", c.individuo.sexo().simbolo);
		j.addProperty("raridade", c.especie.raridade());
		final JsonArray el = new JsonArray();
		c.especie.elementos().forEach(e -> el.add(e.name()));
		j.add("elementos", el);
		j.addProperty("passiva", c.especie.passiva() == null ? "" : c.especie.passiva(lingua));
		j.addProperty("passivaDescricao", c.especie.passivaDescricao() == null ? "" : c.especie.passivaDescricao(lingua));
		j.addProperty("hp", c.hp);
		j.addProperty("hpMax", c.hpMax);
		j.addProperty("energia", c.energia);
		j.addProperty("estado", c.estado == null ? "" : c.estado);
		j.addProperty("estadoDescricao", Nomes.estadoTexto(lingua, c.estado));
		final JsonArray ef = new JsonArray();
		c.efeitosAtivos(lingua).forEach(ef::add);
		Especiais.efeitosDoClima(lingua, c, campo).forEach(ef::add);
		j.add("efeitos", ef);
		final JsonArray pr = new JsonArray();
		for (int v : c.pressao)
			pr.add(v);
		j.add("pressao", pr);
		j.addProperty("rompida", c.rompida);
		j.addProperty("rupturaRestante", c.rupturaRestante);
		j.addProperty("finalizador", c.finalizador);
		if (c.especie.habito() != null)
			j.addProperty("habito", c.especie.habito().cabeEm(c.golpes)); // ainda novo, ele ataca ao acaso
		agradoJson(j, c);
		return j;
	}

	/** A marmita ou o adereço ao lado do nome, e quantas vezes ainda age (0 = já fez a sua parte e fica apagado). */
	private static void agradoJson(JsonObject j, Combatente c) {
		if (c.agrado == null)
			return;
		j.addProperty("agrado", c.agrado.id);
		j.addProperty("agradoResta", Agrados.restam(c));
		if (Agrados.armado(c))
			j.addProperty("agradoArmado", true);
	}
}
