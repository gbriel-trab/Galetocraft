package br.galetocraft.rinha;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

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
	/** O jogador clicou para acelerar as mensagens deste turno. */
	private boolean acelerado;

	final ServerPlayer jogador;
	final ServerLevel mundo;
	final List<Combatente> meus;
	/** A equipe do adversário (o indomado sozinho, ou os 3 do Mestre) e quem está em campo. */
	final List<Combatente> advs;
	private int ativoAdv;
	Combatente adv;
	GaloEntity entAdv;
	/** Treino com Mestre Elemental (null numa Rinha contra indomado). */
	final Treino treino;

	/**
	 * Treino oficial (Mestres v1.1 + Competência Didática): o Mestre demonstra o golpe escolhido na primeira
	 * oportunidade válida; golpe de dano precisa acertar o aprendiz, golpe sem dano direto basta o aprendiz ver.
	 * O golpe só é aprendido se o jogador vencer na mesma batalha.
	 */
	static final class Treino {
		final br.galetocraft.dados.Aprendizado.Mestre mestre;
		final Golpe golpe;
		final Combatente aprendiz;
		boolean demonstrado;

		Treino(br.galetocraft.dados.Aprendizado.Mestre mestre, Golpe golpe, Combatente aprendiz) {
			this.mestre = mestre;
			this.golpe = golpe;
			this.aprendiz = aprendiz;
		}

		boolean ofensivo() {
			return golpe.causaDano() && ("fisico".equals(golpe.categoria()) || "magico".equals(golpe.categoria()));
		}
	}
	GaloEntity entMeu;
	final Vec3 posJogador;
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
	/** Golpes do selvagem que o jogador já viu nesta Rinha (na ordem em que apareceram). */
	private final java.util.LinkedHashSet<Golpe> golpesVistosAdv = new java.util.LinkedHashSet<>();
	/** O último golpe que o adversário em campo usou (mostrado no cartão dele). */
	private Combatente ultimoGolpeDe;
	private Golpe ultimoGolpeAdv;
	private final RandomSource rnd;

	/** Linha do tempo: estado da tela + efeito no mundo, em ordem. */
	private record Passo(JsonObject estado, Runnable efeito, int espera) {}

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
	/** Armadilha armada num lado do campo: pega quem entra nele por troca voluntária. */
	private record Armadilha(String fonte, String nome, JsonObject efeito, int[] cargas) {}

	/** Armadilhas no MEU lado (armadas pelo adversário) e no lado do adversário (armadas por mim). */
	private final List<Armadilha> armadilhasMeuLado = new ArrayList<>(), armadilhasLadoAdv = new ArrayList<>();
	/** Pátio Sem Saída: rodadas em que cada lado não pode trocar por vontade própria. */
	private int confinadoMeu, confinadoAdv;
	/** Golpe de troca do jogador: o aliado da reserva escolhido na tela. */
	private int reservaEscolhida = -1;
	private final MotorSuporte.Contexto ctx = new Ctx();

	Rinha(ServerPlayer jogador, List<Combatente> meus, Combatente adv, GaloEntity entMeu, GaloEntity entAdv) {
		this(jogador, meus, List.of(adv), entMeu, entAdv, null);
	}

	Rinha(ServerPlayer jogador, List<Combatente> meus, List<Combatente> advs, GaloEntity entMeu, GaloEntity entAdv, Treino treino) {
		this.jogador = jogador;
		this.mundo = (ServerLevel) jogador.level();
		this.meus = meus;
		this.advs = advs;
		this.adv = advs.get(0);
		this.entMeu = entMeu;
		this.entAdv = entAdv;
		this.treino = treino;
		this.posJogador = jogador.position();
		this.rnd = jogador.getRandom();
		for (Combatente c : meus)
			c.campo = campo;
		for (Combatente c : advs)
			c.campo = campo;
		meus.get(0).entrouEmCampo = true;
		adv.entrouEmCampo = true;
		// Galetário: encontrar a espécie revela aparência, nome e elementos
		br.galetocraft.captura.Descobertas.encontrar(jogador, adv.especie);
		if (treino == null)
			passo("Um " + adv.nome() + " indomado apareceu!", null);
		else {
			passo(treino.mestre.nome() + " aceitou o treino!", null);
			passo("Ele vai demonstrar " + treino.golpe.nome() + ". " + treino.aprendiz.nome()
					+ (treino.ofensivo() ? " precisa levar o golpe e vencer." : " precisa ver o golpe e vencer."), null);
			passo(treino.mestre.curto() + " manda " + adv.nome() + "!", null);
		}
		passo("Vai, " + meus.get(0).nome() + "!", null);
		passoFinal();
	}

	Combatente meu() {
		return meus.get(ativo);
	}

	boolean encerrada() {
		return encerrada;
	}

	// ------------------------------------------------------------------ linha do tempo

	private void passo(String mensagem, Runnable efeito) {
		passo(mensagem, efeito, RITMO);
	}

	/** Passo com espera própria (ticks até o próximo passo). */
	private void passo(String mensagem, Runnable efeito, int espera) {
		if (mensagem != null) {
			log.addLast(mensagem);
			while (log.size() > MAX_LOG)
				log.removeFirst();
		}
		fila.addLast(new Passo(estado(true), efeito, espera));
	}

	/** Último passo do turno: a tela volta a aceitar escolhas. */
	private void passoFinal() {
		fila.addLast(new Passo(estado(false), null, 0));
	}

	/** Chamado a cada tick do servidor. */
	void tick() {
		animarInvestida();
		if (esperaAtual > 0) {
			esperaAtual--;
			return;
		}
		final Passo p = fila.pollFirst();
		if (p == null)
			return;
		if (p.efeito() != null)
			p.efeito().run();
		if (!encerrada && p.estado() != null && jogador.connection != null)
			ServerPlayNetworking.send(jogador, new RedeRinha.Estado(p.estado().toString()));
		esperaAtual = acelerado ? Math.min(p.espera(), RITMO_ACELERADO) : p.espera();
		if (p.espera() == 0)
			acelerado = false;
	}

	private boolean reproduzindo() {
		return !fila.isEmpty();
	}

	// ------------------------------------------------------------------ ações

	void acao(RedeRinha.Acao a) {
		if ("acelerar".equals(a.tipo())) {
			acelerado = !fila.isEmpty();
			return;
		}
		if (encerrada || finalizando || reproduzindo())
			return;
		if (trocaObrigatoria) {
			if ("troca".equals(a.tipo()) && trocaValida(a.indice())) {
				trocaObrigatoria = false;
				trocar(a.indice(), true);
				passoFinal();
			}
			return;
		}

		ultimoEvento = null;
		final Golpe golpeAdv = escolherGolpeIA();
		// Mira anatômica: guarda e mira de cada lado (as do selvagem são escolhidas aqui, em segredo)
		guardaJogador = Regiao.de(a.guarda()) == null ? -1 : a.guarda();
		guardaAdv = guardaIA();
		final int miraMinha = Regiao.de(a.regiao()) == null ? Regiao.TRONCO.ordinal() : a.regiao();
		final int miraAdv = miraIA();
		penaModo = penaRitmo && !penaCriadaAgora ? Math.max(0, Math.min(2, a.pena())) : 0;
		meu().acertadoNaRodada = false;
		adv.acertadoNaRodada = false;
		switch (a.tipo()) {
			case "fugir" -> {
				passo(treino == null ? "Você fugiu em segurança." : "Você deixou o treino.", null);
				finalizar(treino == null ? "Você fugiu da Rinha." : "Você deixou o treino. O Mestre continua lá quando quiser voltar.", false);
				return;
			}
			case "captura" -> {
				if (treino != null)
					return; // galeto de Mestre não se captura
				if (tentarCaptura())
					return;
				executar(adv, meu(), golpeAdv, false, false, miraAdv);
			}
			case "troca" -> {
				if (!trocaValida(a.indice())) {
					passoFinal(); // recusa sem gastar o turno: a tela volta a aceitar escolhas
					return;
				}
				if (trocaBloqueada(true) != null) {
					passo(meu().nome() + " não pode trocar agora: " + trocaBloqueada(true) + ".", null);
					passoFinal();
					return;
				}
				trocar(a.indice(), false);
				executar(adv, meu(), golpeAdv, false, false, miraAdv);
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
				final int vm = m.atrEfetivo(Atributo.VELOCIDADE), va = adv.atrEfetivo(Atributo.VELOCIDADE);
				final boolean euPrimeiro = vm > va || (vm == va && rnd.nextBoolean());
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
				return;
			}
		}
		fimDaRodada();
	}

	private void fimDaRodada() {
		if (!adv.vivo() && !proximoAdv()) {
			vitoria();
			return;
		}
		if (!verificarDerrotaMinha())
			return;

		// estados no fim da rodada (só de quem está em campo)
		estadoFimDeRodada(meu(), true);
		estadoFimDeRodada(adv, false);
		if (!adv.vivo() && !proximoAdv()) {
			vitoria();
			return;
		}
		if (!verificarDerrotaMinha())
			return;

		anatomiaFimDeRodada(meu(), true);
		anatomiaFimDeRodada(adv, false);

		// campo: o Santuário das Raízes cura no fim da rodada; depois contam as rodadas do clima e do santuário
		curaDoCampo(meu(), true);
		curaDoCampo(adv, false);
		for (String fim : campo.contarRodada())
			passo(Campo.fim(fim), null);
		if (!campo.ativos().isEmpty())
			passo(null, this::ambienteDoCampo, 0);
		// Pátio Sem Saída e Ruído Branco contam rodadas
		if (confinadoMeu > 0 && --confinadoMeu == 0)
			passo(meu().nome() + " pode trocar de novo.", null);
		if (confinadoAdv > 0)
			confinadoAdv--;
		for (Combatente c : List.of(meu(), adv))
			if (c.enfraquecidoRodadas > 0 && --c.enfraquecidoRodadas == 0)
				c.enfraquecido = 0;
		meus.forEach(c -> c.entrouPorTroca = false);
		advs.forEach(c -> c.entrouPorTroca = false);

		// Pena de Ritmo: vale nas duas próximas oportunidades da equipe
		if (penaRitmo && !penaCriadaAgora && --penaValidade <= 0) {
			penaRitmo = false;
			passo("A Pena de Ritmo expirou.", null);
		}
		penaCriadaAgora = false;
		// energia da próxima rodada: +20 (Afogamento: −20); a reserva também recupera
		for (Combatente c : meus)
			if (c.vivo())
				c.ganharEnergia(c == meu() && "Afogamento".equals(c.estado) ? -perdaAfogamento(c, true) : Regras.ENERGIA_REGEN);
		adv.ganharEnergia("Afogamento".equals(adv.estado) ? -perdaAfogamento(adv, false) : Regras.ENERGIA_REGEN);
		// Santuário dos Raios: fôlego extra no começo da rodada para o galeto Elétrico em campo
		energiaDoCampo(meu(), true);
		energiaDoCampo(adv, false);
		turno++;
		passoFinal();
	}

	/** O galeto do Mestre caiu: entra o próximo da equipe dele. Devolve false se não sobrou ninguém. */
	private boolean proximoAdv() {
		int prox = -1;
		for (int i = 0; i < advs.size(); i++)
			if (advs.get(i).vivo()) {
				prox = i;
				break;
			}
		if (prox < 0)
			return false;
		final Combatente caido = adv;
		final GaloEntity e = entAdv;
		passo(nomeLado(caido, false) + " não pode mais lutar!", () -> particulas(e, ParticleTypes.POOF, 16), DESMAIO);
		caido.sairDeCampo();
		confinadoAdv = 0; // a troca obrigatória encerra o Pátio Sem Saída
		ativoAdv = prox;
		adv = advs.get(prox);
		adv.entrouEmCampo = true;
		adv.energia = Regras.ENERGIA_MAX;
		final Combatente entra = adv;
		br.galetocraft.captura.Descobertas.encontrar(jogador, entra.especie);
		passo((treino != null ? treino.mestre.curto() : "O adversário") + " manda " + entra.nome() + "!",
				() -> entAdv = GerenciadorRinhas.trocarEntidadeAdv(this, entAdv, entra));
		return true;
	}

	/** Se o meu ativo caiu: troca obrigatória (se houver outro) ou derrota. Devolve false se a Rinha parou aqui. */
	private boolean verificarDerrotaMinha() {
		if (meu().vivo())
			return true;
		final Combatente caido = meu();
		final GaloEntity e = entMeu;
		passo(caido.nome() + " não pode mais lutar!", () -> particulas(e, ParticleTypes.POOF, 16), DESMAIO);
		if (meus.stream().anyMatch(Combatente::vivo)) {
			trocaObrigatoria = true;
			confinadoMeu = 0; // a troca obrigatória encerra o Pátio Sem Saída
			passo("Escolha o próximo galeto.", null);
			passoFinal();
		} else {
			passo("Todos os seus galetos foram derrotados...", null);
			finalizar(treino != null ? treino.mestre.nome() + " venceu o treino. Volte quando quiser tentar de novo."
					: "Seus galetos foram derrotados. O " + adv.nome() + " indomado venceu.", false);
		}
		return false;
	}

	private void estadoFimDeRodada(Combatente c, boolean meuLado) {
		if (!c.vivo() || c.estado == null)
			return;
		switch (c.estado) {
			case "Queimadura" -> {
				final int dano = Math.min(c.hp, (int) Math.ceil(c.hpMax * Regras.QUEIMADURA_POR_RODADA));
				c.hp -= dano;
				c.sofreuDanoEstado = dano > 0;
				evento(meuLado, dano, "dano");
				passo(nomeLado(c, meuLado) + " sofre com a Chamusca.", () -> {
					particulas(ent(meuLado), ParticleTypes.FLAME, 14);
					sentirDor(ent(meuLado));
				});
			}
			case "Envenenamento" -> {
				c.ocorrenciasVeneno++;
				final double fracao = 0.1 * Math.min(3, 1 + (c.ocorrenciasVeneno - 1) / 2);
				final int dano = Math.min(c.hp, (int) Math.ceil(c.hpMax * fracao));
				c.hp -= dano;
				c.sofreuDanoEstado = dano > 0;
				evento(meuLado, dano, "dano");
				passo(nomeLado(c, meuLado) + " sofre com o veneno.", () -> {
					particulas(ent(meuLado), new DustParticleOptions(0x8A3FD1, 1.2f), 18);
					sentirDor(ent(meuLado));
				});
				// Simbiose Venenosa (Esporocó): cura 10% quando um inimigo sofre dano de veneno
				final Combatente outro = meuLado ? adv : meu();
				if (outro.vivo() && "esporoco".equals(outro.id())) {
					final int cura = outro.curar((int) Math.ceil(outro.hpMax * 0.1));
					if (cura > 0) {
						evento(!meuLado, cura, "cura");
						passo("Simbiose Venenosa: " + outro.nome() + " recupera Vigor!",
								() -> particulas(ent(!meuLado), ParticleTypes.HAPPY_VILLAGER, 12));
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
			passo(r.curto + " de " + nomeLado(c, meuLado) + " " + r.verbo("se recuperou", "se recuperaram") + ".", null);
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
		entra.entrouEmCampo = true;
		entra.energia = Regras.ENERGIA_MAX; // todo galeto entra em campo com 100/100
		if (!obrigatoria)
			passo("Volte, " + sai.nome() + "!", null);
		passo("Vai, " + entra.nome() + "!", () -> entMeu = GerenciadorRinhas.trocarEntidade(this, entMeu, entra));
		if (!obrigatoria) {
			entra.entrouPorTroca = true;
			dispararArmadilhas(armadilhasMeuLado, entra);
		}
	}

	/** O adversário (Mestre) troca por vontade própria (golpe de troca). */
	private void trocarAdv(int i) {
		final Combatente sai = adv;
		sai.sairDeCampo();
		ativoAdv = i;
		adv = advs.get(i);
		adv.entrouEmCampo = true;
		adv.energia = Regras.ENERGIA_MAX;
		final Combatente entra = adv;
		br.galetocraft.captura.Descobertas.encontrar(jogador, entra.especie);
		final String quem = treino != null ? treino.mestre.curto() : "O adversário";
		passo(quem + " chama " + sai.nome() + " de volta!", null);
		passo(quem + " manda " + entra.nome() + "!", () -> entAdv = GerenciadorRinhas.trocarEntidadeAdv(this, entAdv, entra));
		entra.entrouPorTroca = true;
		dispararArmadilhas(armadilhasLadoAdv, entra);
	}

	private void dispararArmadilhas(List<Armadilha> lado, Combatente entra) {
		for (Armadilha a : new ArrayList<>(lado)) {
			MotorSuporte.dispararArmadilha(a.efeito(), a.nome(), a.fonte(), entra, ctx);
			if (a.cargas()[0] > 0 && --a.cargas()[0] == 0)
				lado.remove(a);
		}
	}

	// ------------------------------------------------------------------ golpes de suporte e campo

	private List<Combatente> time(Combatente c) {
		return meus.contains(c) ? meus : advs;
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

	/** Por que o galeto não pode usar este golpe agora ("precisa de Ensolarado"), ou null. */
	private String motivo(Golpe g, Combatente usuario) {
		final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
		if (sup == null || sup.getAsJsonArray("efeitos").isEmpty())
			return semEfeito(g) ? "o efeito deste golpe ainda não foi definido no banco" : null;
		final boolean meuLado = meus.contains(usuario);
		final String b = MotorSuporte.bloqueio(sup, usuario, meuLado ? adv : meu(), campo, time(usuario));
		if (b == null && temTroca(sup))
			return trocaBloqueada(meuLado);
		return b;
	}

	/** Por que este lado não pode trocar por vontade própria agora (Pátio Sem Saída, Prisão das Areias), ou null. */
	private String trocaBloqueada(boolean meuLado) {
		if ((meuLado ? confinadoMeu : confinadoAdv) > 0)
			return "cercado pelo Pátio Sem Saída";
		if ((meuLado ? meu() : adv).presoAcoes > 0)
			return "preso pela Prisão das Areias";
		return null;
	}

	/** Golpe sem dano e sem efeito no motor (o banco não tem a descrição vigente ou o poder dele). */
	private static boolean semEfeito(Golpe g) {
		final boolean ofensivo = g.causaDano() && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria()));
		return !ofensivo && !Combatente.concentracao(g) && !"cura".equals(g.categoria()) && !"jardim_da_discordia".equals(g.id());
	}

	/** Golpe sem dano direto: aplica o efeito estruturado do suportes.json. */
	private void suporte(Combatente atk, Combatente def, Golpe g, boolean atkMeu) {
		final JsonObject sup = br.galetocraft.dados.Suportes.get().efeito(g.id());
		if (sup == null || sup.getAsJsonArray("efeitos").isEmpty()) {
			passo("O efeito de " + g.nome() + " ainda não foi definido no banco do jogo.",
					() -> particulas(ent(atkMeu), ParticleTypes.SMOKE, 8));
			return;
		}
		final String b = motivo(g, atk);
		if (b != null) {
			passo("Não funcionou: " + b + ".", () -> particulas(ent(atkMeu), ParticleTypes.SMOKE, 10));
			return;
		}
		MotorSuporte.aplicar(sup, g.id(), g.nome(), atk, def, ctx);
	}

	/** Golpe que invoca clima ou santuário junto do efeito (Prisão Abissal, Jardim da Discórdia, Sepultamento). */
	private void invocacaoDoGolpe(Golpe g, Combatente atk) {
		final JsonObject n = g.efeitoNucleo();
		if (n == null || !n.has("environment_invocation"))
			return;
		final String id = n.getAsJsonObject("environment_invocation").get("field_id").getAsString();
		if (br.galetocraft.dados.Campos.get().def(id) != null)
			MotorSuporte.invocar(id, atk, ctx);
	}

	/** Uma linha da narração dos suportes, com o efeito visual no galeto certo. */
	private void mostrar(MotorSuporte.Nota n) {
		final boolean lado = meus.contains(n.quem());
		final Runnable efeito = switch (n.visual()) {
			case BUFF -> () -> particulas(ent(lado), new DustParticleOptions(0xFFD54A, 1.2f), 18);
			case DEBUFF -> () -> particulas(ent(lado), new DustParticleOptions(0x6A4AA0, 1.2f), 18);
			case CURA -> () -> particulas(ent(lado), ParticleTypes.HAPPY_VILLAGER, 16);
			case PROTECAO -> () -> particulas(ent(lado), ParticleTypes.END_ROD, 10);
			case ENERGIA -> () -> particulas(ent(lado), ParticleTypes.ENCHANT, 24);
			case ARMADILHA -> () -> {
				particulas(ent(lado), ParticleTypes.CRIT, 14);
				sentirDor(ent(lado));
			};
			case CAMPO -> () -> {
				particulas(entMeu, particulaDoCampo(n.campo()), 24);
				particulas(entAdv, particulaDoCampo(n.campo()), 24);
				som(ent(lado), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f);
			};
			case FALHA -> () -> particulas(ent(lado), ParticleTypes.SMOKE, 8);
		};
		passo(n.texto(), efeito, n.visual() == MotorSuporte.Visual.CAMPO ? ANUNCIO_ATAQUE : RITMO);
	}

	private static ParticleOptions particulaDoCampo(String id) {
		return switch (id == null ? "" : id) {
			case "ensolarado" -> ParticleTypes.WAX_ON;
			case "chuva" -> ParticleTypes.FALLING_WATER;
			case "ventania" -> ParticleTypes.WHITE_ASH;
			case "tempestade_areia" -> new DustParticleOptions(0xD8B26A, 1.3f);
			case "santuario_raizes" -> ParticleTypes.SPORE_BLOSSOM_AIR;
			case "santuario_raios" -> ParticleTypes.ELECTRIC_SPARK;
			default -> ParticleTypes.CLOUD;
		};
	}

	/** Poucas partículas do clima e do santuário em cada rodada (estilo "A discreto" do banco). */
	private void ambienteDoCampo() {
		for (String id : campo.ativos()) {
			particulas(entMeu, particulaDoCampo(id), 6);
			particulas(entAdv, particulaDoCampo(id), 6);
		}
	}

	private void curaDoCampo(Combatente c, boolean meuLado) {
		final double f = campo.curaFimDaRodada(c.especie);
		if (f <= 0 || !c.vivo() || c.hp >= c.hpMax)
			return;
		final int cura = c.curar((int) Math.ceil(c.hpMax * f));
		evento(meuLado, cura, "cura");
		passo(Campo.nome(campo.santuario) + ": " + nomeLado(c, meuLado) + " recupera " + cura + " de " + Nomes.VIGOR + ".",
				() -> particulas(ent(meuLado), ParticleTypes.HAPPY_VILLAGER, 12));
	}

	private void energiaDoCampo(Combatente c, boolean meuLado) {
		final int en = campo.energiaInicioDaRodada(c.especie);
		if (en > 0 && c.vivo())
			c.ganharEnergia(en);
	}

	/** Fôlego perdido pelo Afogamento nesta rodada (Véu de Maré protege uma parte, uma vez). */
	private int perdaAfogamento(Combatente c, boolean meuLado) {
		int perda = Regras.ENERGIA_REGEN;
		for (Modificador m : c.mods)
			if (m.protegeAfogamento > 0 && perda > 0) {
				final int p = Math.min(perda, m.protegeAfogamento);
				perda -= p;
				m.protegeAfogamento = 0;
				passo(m.nome + " protegeu " + p + " de fôlego de " + nomeLado(c, meuLado) + ".", null);
			}
		return perda;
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
		public boolean armadilhaContra(Combatente c) {
			return !(meus.contains(c) ? armadilhasMeuLado : armadilhasLadoAdv).isEmpty();
		}

		@Override
		public Combatente trocarPorGolpe(Combatente usuario) {
			if (meus.contains(usuario)) {
				if (!trocaValida(reservaEscolhida) || trocaBloqueada(true) != null)
					return null;
				trocar(reservaEscolhida, false);
				return meu();
			}
			// o Mestre manda o da reserva com mais Vigor
			int melhor = -1;
			for (int i = 0; i < advs.size(); i++) {
				final Combatente c = advs.get(i);
				if (c != adv && c.vivo() && (melhor < 0 || c.hp / (double) c.hpMax > advs.get(melhor).hp / (double) advs.get(melhor).hpMax))
					melhor = i;
			}
			if (melhor < 0 || trocaBloqueada(false) != null)
				return null;
			trocarAdv(melhor);
			return adv;
		}

		@Override
		public void armar(Combatente usuario, String fonte, String nome, JsonObject efeito) {
			final boolean meuLado = meus.contains(usuario);
			final List<Armadilha> lado = meuLado ? armadilhasLadoAdv : armadilhasMeuLado;
			lado.removeIf(a -> a.fonte().equals(fonte)); // não acumula: renova
			lado.add(new Armadilha(fonte, nome, efeito, new int[] { efeito.has("cargas") ? efeito.get("cargas").getAsInt() : 0 }));
			mostrar(new MotorSuporte.Nota(nome + " ficou armado no lado " + (meuLado ? "do adversário" : "do " + Nomes.BANDO.toLowerCase())
					+ ": pega quem entrar por troca.", meuLado ? adv : meu(), MotorSuporte.Visual.ARMADILHA));
		}

		@Override
		public void limparArmadilhas(Combatente usuario, JsonObject efeito) {
			final List<Armadilha> lado = meus.contains(usuario) ? armadilhasMeuLado : armadilhasLadoAdv;
			final boolean havia = !lado.isEmpty();
			lado.clear();
			mostrar(new MotorSuporte.Nota(havia ? "As armadilhas do lado de " + nome(usuario) + " foram removidas!"
					: "Não havia armadilhas para remover.", usuario, havia ? MotorSuporte.Visual.CURA : MotorSuporte.Visual.FALHA));
			if (havia && efeito.has("energia")) {
				final int en = efeito.get("energia").getAsInt();
				usuario.ganharEnergia(en);
				mostrar(new MotorSuporte.Nota(nome(usuario) + " recuperou " + en + " de fôlego!", usuario, MotorSuporte.Visual.ENERGIA));
			}
		}

		@Override
		public void confinar(Combatente usuario, JsonObject efeito) {
			final int t = efeito.get("turnos").getAsInt();
			final boolean meuLado = meus.contains(usuario);
			if (meuLado)
				confinadoAdv = t;
			else
				confinadoMeu = t;
			final Combatente vitima = meuLado ? adv : meu();
			mostrar(new MotorSuporte.Nota(nome(vitima) + " está cercado: não pode trocar por " + t + " rodadas!", vitima,
					MotorSuporte.Visual.DEBUFF));
		}
	}

	/** IA do selvagem: cura se estiver mal, Concentração se faltar energia, senão um golpe de dano ao acaso. */
	private Golpe escolherGolpeIA() {
		// treino: o Mestre demonstra o golpe escolhido na primeira oportunidade válida (aprendiz em campo e fôlego)
		if (treino != null && !treino.demonstrado && meu() == treino.aprendiz)
			for (Golpe g : adv.golpes)
				if (g.id().equals(treino.golpe.id()) && adv.podeUsar(g))
					return g;
		final List<Golpe> dano = new ArrayList<>();
		Golpe concentracao = null, cura = null;
		for (Golpe g : adv.golpes) {
			if (Combatente.concentracao(g))
				concentracao = g;
			else if ("cura".equals(g.categoria()) && adv.podeUsar(g))
				cura = g;
			else if (g.causaDano() && adv.podeUsar(g) && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria())))
				dano.add(g);
		}
		if (cura != null && adv.hp < adv.hpMax * 0.4 && rnd.nextBoolean())
			return cura;
		if (dano.isEmpty() || (concentracao != null && adv.energia < 30 && rnd.nextInt(3) == 0))
			return concentracao != null ? concentracao : adv.golpes.get(0);
		return dano.get(rnd.nextInt(dano.size()));
	}

	private String nomeLado(Combatente c, boolean meuLado) {
		return meuLado ? c.nome() : treino != null ? c.nome() + " de " + treino.mestre.curto() : c.nome() + " indomado";
	}

	private boolean demonstracao(Golpe g, boolean atkMeu) {
		return treino != null && !atkMeu && !treino.demonstrado && g.id().equals(treino.golpe.id());
	}

	private void executar(Combatente atk, Combatente def, Golpe g, boolean usarPena, boolean atkMeu, int mira) {
		if (!atk.vivo() || !def.vivo())
			return;
		atk.ultimaCategoria = null; // só conta o golpe que foi executado de verdade
		if (!atk.podeUsar(g)) {
			passo(nomeLado(atk, atkMeu) + " não tem fôlego para " + g.nome() + ".", null);
			return;
		}
		if ("Paralisia".equals(atk.estado) && rnd.nextDouble() < Regras.PARALISIA_CHANCE) {
			passo(nomeLado(atk, atkMeu) + " está em choque e não conseguiu agir!",
					() -> particulas(ent(atkMeu), ParticleTypes.ELECTRIC_SPARK, 16));
			return;
		}
		if (g.energia() != null)
			atk.energia -= g.energia();
		if ("Tontura".equals(atk.estado) && !Combatente.concentracao(g) && rnd.nextDouble() < Regras.TONTURA_CHANCE) {
			int autodano = 0;
			if (g.causaDano() && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria()))) {
				autodano = Math.min(atk.hp, (int) Math.ceil(danoBruto(atk, def, g) * Regras.TONTURA_AUTODANO));
				atk.hp -= autodano;
				evento(atkMeu, autodano, "dano");
			}
			passo(nomeLado(atk, atkMeu) + " está tonto e se atrapalhou" + (autodano > 0 ? ": perdeu " + autodano + " de Vigor!" : "!"),
					() -> {
						particulas(ent(atkMeu), ParticleTypes.NOTE, 10);
						sentirDor(ent(atkMeu));
					});
			atk.contarAcao();
			return;
		}
		if (!atkMeu) {
			golpesVistosAdv.add(g);
			ultimoGolpeDe = atk;
			ultimoGolpeAdv = g;
			// o golpe demonstrado no treino não é da espécie do Mestre: não entra no Galetário dela
			if (treino == null || !g.id().equals(treino.golpe.id()))
				br.galetocraft.captura.Descobertas.verGolpe(jogador, adv.especie, g.id());
		}
		final boolean ofensivo = g.causaDano() && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria()));
		passo(nomeLado(atk, atkMeu) + " usou " + g.nome() + (ofensivo ? " " + Regiao.values()[mira].comPreposicao() : "") + "!", () -> {
			if (ofensivo)
				investir(atkMeu ? entMeu : entAdv, atkMeu ? entAdv : entMeu);
			som(ent(atkMeu), SoundEvents.CHICKEN_AMBIENT, 1.2f);
		}, ofensivo ? ANUNCIO_ATAQUE : ANUNCIO_EFEITO);
		// treino, golpe sem dano direto: basta o aprendiz em campo ver a execução
		if (demonstracao(g, atkMeu) && !ofensivo && def == treino.aprendiz) {
			treino.demonstrado = true;
			passo(def.nome() + " observou " + g.nome() + " com atenção! Agora é vencer o treino.",
					() -> particulas(ent(true), ParticleTypes.ENCHANT, 24));
		}

		atk.ultimaCategoria = g.categoria();
		try {
			if (Combatente.concentracao(g)) {
				atk.ganharEnergia(Regras.ENERGIA_CONCENTRACAO);
				String extra = "";
				if (atk.estado != null && rnd.nextDouble() < 0.4) {
					extra = " e se livrou da " + atk.estado;
					atk.estado = null;
				}
				passo(nomeLado(atk, atkMeu) + " recuperou fôlego" + extra + "!",
						() -> particulas(ent(atkMeu), ParticleTypes.ENCHANT, 30));
				if (atkMeu && !penaRitmo) {
					penaRitmo = true;
					penaValidade = 2;
					penaCriadaAgora = true;
					passo("Você ganhou uma Pena de Ritmo!", null);
				}
				return;
			}
			if ("cura".equals(g.categoria())) {
				final int cura = atk.curar((int) Math.ceil(atk.hpMax * g.numero("cura_hp_maximo", 0.25)));
				evento(atkMeu, cura, "cura");
				passo(nomeLado(atk, atkMeu) + " recuperou " + cura + " de Vigor!", () -> particulas(ent(atkMeu), ParticleTypes.HAPPY_VILLAGER, 20));
				return;
			}
			if ("jardim_da_discordia".equals(g.id())) {
				if (esquivou(atk, def)) {
					passo(nomeLado(def, !atkMeu) + " se esquivou!", () -> particulas(ent(!atkMeu), ParticleTypes.CLOUD, 8));
					return;
				}
				if (def.discordia.size() < 3)
					def.discordia.add(3);
				passo("Os ataques de " + nomeLado(def, !atkMeu) + " ficaram mais fracos!",
						() -> particulas(ent(!atkMeu), new DustParticleOptions(0x6BBF3A, 1.2f), 20));
				tentarEstado(g, atk, def, !atkMeu);
				return;
			}
			if (!ofensivo) {
				suporte(atk, def, g, atkMeu);
				return;
			}
			atacar(atk, def, g, usarPena, atkMeu, mira);
		} finally {
			// clima ou santuário integrado ao golpe: vale na execução, mesmo se errar ou o alvo cair
			invocacaoDoGolpe(g, atk);
			atk.contarAcao();
		}
	}

	private boolean esquivou(Combatente atk, Combatente def) {
		final boolean e = rnd.nextDouble() * 100 < Regras.chanceEsquiva(atk.atrEfetivo(Atributo.VELOCIDADE),
				def.atrEfetivo(Atributo.VELOCIDADE)) + def.esquivaExtra();
		if (e)
			def.esquivouDesdeAcao = true;
		return e;
	}

	/** Dano do golpe sem Mira, Guarda nem passivas (usado pela Tontura). */
	private int danoBruto(Combatente atk, Combatente def, Golpe g) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final boolean fisico = "fisico".equals(g.categoria());
		final int ataque = atk.atrEfetivo(fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO);
		final int defesa = def.atrEfetivo(fisico ? Atributo.DEFESA_FISICA : Atributo.DEFESA_MAGICA);
		return Regras.danoElemental(Regras.danoBasico(g.poder(), ataque, defesa, Regras.fatorNivel(d, atk.individuo.nivel())),
				Regras.multiplicadorElemental(d, g.elemento(), def.especie));
	}

	private void atacar(Combatente atk, Combatente def, Golpe g, boolean usarPena, boolean atkMeu, int mira) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Regiao reg = Regiao.values()[mira];
		final boolean fisico = "fisico".equals(g.categoria());
		final Atributo atrAtaque = g.marca("usa_defesa_fisica_em_vez_de_ataque_fisico") ? Atributo.DEFESA_FISICA
				: fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO;
		// Impacto Blindado usa 80% da Defesa Física como ataque (Punho da Fortaleza, 100%)
		final double fracaoDefesa = atrAtaque == Atributo.DEFESA_FISICA ? g.numero("fracao_defesa_fisica_para_calculo_ataque", 1.0) : 1.0;
		final int ataque = (int) Math.max(1, Math.round(atk.atrEfetivo(atrAtaque) * fracaoDefesa));
		// Lança de Obsidiana e Quebra-Forja ignoram parte dos bônus temporários de defesa do alvo
		final int defesa = def.atrEfetivo(fisico ? Atributo.DEFESA_FISICA : Atributo.DEFESA_MAGICA, MotorSuporte.ignoraBonusDefesa(g));
		final int va = atk.atrEfetivo(Atributo.VELOCIDADE), vd = def.atrEfetivo(Atributo.VELOCIDADE);
		final double mult = Regras.multiplicadorElemental(d, g.elemento(), def.especie);
		boolean segundo = rnd.nextDouble() * 100 < Regras.chanceGolpeAdicional(va, vd);
		// Lâminas de Vento: chance própria de segundo golpe, verificada à parte da Agilidade (máximo 2)
		if (!segundo && g.marca("possui_chance_intrinseca_segundo_golpe"))
			segundo = rnd.nextDouble() < g.numero("chance_intrinseca", 0);
		final int acertos = segundo ? 2 : 1;
		// poder desta execução: regra condicional do golpe (ataques.json) ou do núcleo do banco
		final int poderBase = MotorSuporte.poder(g, atk, def, campo);
		final int poderSegundo = MotorSuporte.poderSegundoAcerto(g, atk, def, campo);
		// dano extra decidido no começo da ação ([0] todos os acertos, [1] só o primeiro)
		final double[] extra = MotorSuporte.danoExtra(g, atk, def, campo);
		final int guardaDef = atkMeu ? guardaAdv : guardaJogador;
		final boolean guardaCerta = guardaDef == mira, guardaErrada = guardaDef >= 0 && guardaDef != mira;
		final boolean expostaAntes = def.pressao[mira] >= Regiao.EXPOSTA;
		final String alvo = nomeLado(def, !atkMeu);
		boolean acertou = false;
		int ganhoNaAcao = 0;
		// proteção do alvo contra este golpe (Névoa Protetora, Revide das Marés...) e o dano sofrido sob ela
		final Protecao protecao = def.protecaoPara(fisico);
		boolean protecaoValeu = false, cobreAinda = protecao != null;
		int sofrido = 0, sofridoSegundo = 0;

		for (int h = 0; h < acertos && def.vivo(); h++) {
			final boolean semEsquiva = cobreAinda && protecao.semEsquiva;
			if (!semEsquiva && rnd.nextDouble() * 100 < Regras.chanceEsquiva(va, vd) + def.esquivaExtra()) {
				passo(alvo + " se esquivou!", () -> {
					voltarInvestida();
					particulas(ent(!atkMeu), ParticleTypes.CLOUD, 8);
				});
				def.esquivouDesdeAcao = true;
				MotorSuporte.aoEsquivar(def, ctx);
				break; // o primeiro golpe esquivado encerra a ação
			}
			if (rnd.nextDouble() >= reg.precisao) {
				passo("Errou a mira " + reg.comPreposicao() + "!", () -> {
					voltarInvestida();
					particulas(ent(!atkMeu), ParticleTypes.SMOKE, 8);
				});
				break;
			}
			final int poder = h == 0 ? poderBase : (int) Math.floor(poderSegundo * Regras.FRACAO_SEGUNDO_GOLPE);
			double dano = Regras.danoElemental(Regras.danoBasico(poder, ataque, defesa,
					Regras.fatorNivel(d, atk.individuo.nivel())), mult);
			final List<String> notas = new ArrayList<>();
			// clima e santuário: bônus pelo elemento do golpe, depois do multiplicador elemental
			for (String id : campo.ativos()) {
				final double b = br.galetocraft.dados.Campos.get().def(id).dano().getOrDefault(g.elemento(), 0.0);
				if (b != 0) {
					dano *= 1 + b;
					notas.add(Campo.nome(id) + " " + (b > 0 ? "+" : "−") + Math.round(Math.abs(b) * 100) + "%");
				}
			}
			final double pctExtra = extra[0] + (h == 0 ? extra[1] : 0);
			if (pctExtra > 0) {
				dano *= 1 + pctExtra / 100.0;
				notas.add(g.nome() + " +" + Math.round(pctExtra) + "%");
			}
			// Ruído Branco: a próxima ação ofensiva causa menos dano
			if (atk.enfraquecido > 0) {
				dano *= 1 - atk.enfraquecido / 100.0;
				notas.add("ruído −" + atk.enfraquecido + "%");
			}
			if (cobreAinda) {
				final int red = protecao.reducao(fisico, h);
				if (red > 0) {
					dano *= 1 - red / 100.0;
					notas.add(protecao.nome + " −" + red + "%");
				}
			}
			// anatomia: região exposta +15% ou golpe final na região rompida +25% (não acumulam; teto 1,4)
			double anatomia = 1.0;
			if (def.rompida == mira && def.finalizador && guardaDef != mira) {
				anatomia = 1 + Regiao.BONUS_FINALIZADOR;
				def.finalizador = false;
				notas.add("golpe final +25%");
			} else if (def.pressao[mira] >= Regiao.EXPOSTA) {
				anatomia = 1 + Regiao.BONUS_EXPOSTA;
				notas.add("região exposta +15%");
			}
			dano *= Math.min(Regiao.TETO_ANATOMIA, anatomia);
			boolean penaNoAtaque = false;
			if (h == 0 && atkMeu && usarPena && penaRitmo && !penaCriadaAgora) {
				dano *= 1 + Regras.BONUS_PENA_RITMO;
				penaRitmo = false;
				penaNoAtaque = true;
				notas.add("Pena de Ritmo +12%");
			}
			if (guardaCerta)
				dano *= Regiao.GUARDA_CERTA_DANO;
			else if (guardaErrada)
				dano *= Regiao.GUARDA_ERRADA_DANO;
			// Maré de Refluxo (Cocórrego): −10% em todo dano direto recebido
			if ("cocorrego".equals(def.id()))
				dano *= 0.9;
			int calculado = Math.min(def.hp, (int) Math.max(1, Math.ceil(dano - 1e-9)));
			// Revide das Marés: o golpe coberto não derruba (fica com o Vigor mínimo)
			if (cobreAinda && protecao.hpMinimo > 0)
				calculado = Math.max(0, Math.min(calculado, def.hp - protecao.hpMinimo));
			final int final_ = calculado;
			if (cobreAinda) {
				protecaoValeu = true;
				sofrido += final_;
				if (h > 0)
					sofridoSegundo = final_;
				if (!protecao.cobreAcao)
					cobreAinda = false; // "próximo acerto": só o primeiro
			}
			// a guarda aparece ANTES do impacto (com a vida ainda cheia): a barra só desce no passo do impacto
			if (h == 0 && guardaCerta)
				passo("Guarda certa! " + alvo + " protegeu " + reg.comPreposicao().substring(reg.comPreposicao().indexOf(' ') + 1) + ".", null, PASSO_GUARDA);
			else if (h == 0 && guardaErrada)
				passo("Guarda errada! " + alvo + " protegia " + Regiao.values()[guardaDef].curto + ".", null, PASSO_GUARDA);
			def.hp -= final_;
			def.acertadoNaRodada = true;
			acertou = true;
			evento(!atkMeu, final_, "dano");

			// pressão na região (não sobe numa região já rompida; no máximo 65 por ação)
			if (def.rompida != mira) {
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
				final int add = Math.max(0, Math.min((int) Math.round(ganho), Regiao.MAX_POR_ACAO - ganhoNaAcao));
				ganhoNaAcao += add;
				final int teto = def.rompida >= 0 ? Regiao.TETO_OUTRAS_DURANTE_RUPTURA : Regiao.RUPTURA;
				def.pressao[mira] = Math.min(teto, def.pressao[mira] + add);
			}

			final String eficacia = h > 0 ? "Golpe duplo!" : mult >= 2 ? "É super eficaz!" : mult <= 0.5 ? "Não é muito eficaz..." : null;
			final Elemento el = g.elemento();
			// o impacto: barra de vida, número de dano, piscar, partículas e som juntos, no pico do bote
			passo((eficacia != null ? eficacia + " " : "") + alvo + " perdeu " + final_ + " de Vigor"
					+ (notas.isEmpty() ? "" : " (" + String.join(", ", notas) + ")") + ".", () -> {
						voltarInvestida();
						impacto(ent(!atkMeu), el);
					}, POS_IMPACTO);
		}
		// a proteção usada some; a que devolve dano devolve agora
		if (protecaoValeu) {
			def.protecoes.remove(protecao);
			final int dev = (int) Math.round(sofrido * protecao.devolve + sofridoSegundo * protecao.devolveSegundo);
			if (dev > 0 && atk.vivo() && def.vivo()) {
				final int volta = Math.min(atk.hp, dev);
				atk.hp -= volta;
				evento(atkMeu, volta, "dano");
				passo(protecao.nome + ": " + alvo + " devolveu " + volta + " de dano!", () -> {
					particulas(ent(atkMeu), ParticleTypes.CRIT, 14);
					sentirDor(ent(atkMeu));
				});
				if (!atk.vivo())
					chamaReencarnada(atk, atkMeu);
			}
		}
		// o Ruído Branco vale só para esta ação ofensiva
		atk.enfraquecido = 0;
		atk.enfraquecidoRodadas = 0;
		// efeitos do fim da ação que valem mesmo se errar (Manto de Cinza Viva)
		MotorSuporte.aposAcao(g, atk, def, ctx);
		if (!acertou)
			return;
		// Coração de Duas Chamas: depois de um golpe com dano, perde parte do Vigor (sem cair abaixo de 1)
		double recuo = 0;
		for (Modificador m : atk.mods)
			recuo = Math.max(recuo, m.recuoHp);
		if (recuo > 0 && atk.vivo()) {
			final int perda = Math.min(atk.hp - 1, (int) Math.ceil(atk.hpMax * recuo));
			if (perda > 0) {
				atk.hp -= perda;
				evento(atkMeu, perda, "dano");
				passo(nomeLado(atk, atkMeu) + " sente o calor das duas chamas: perdeu " + perda + " de " + Nomes.VIGOR + ".",
						() -> particulas(ent(atkMeu), ParticleTypes.FLAME, 10));
			}
		}
		// Prisão das Areias: o alvo não troca por vontade própria nas próximas ações dele (não renova nem empilha)
		if (g.marca("bloqueia_troca_voluntaria") && def.vivo() && def.presoAcoes == 0) {
			def.presoAcoes = (int) g.numero("duracao_oportunidades_acao_alvo", 2);
			passo(alvo + " ficou preso nas areias: não pode trocar por " + def.presoAcoes + " ações!",
					() -> particulas(ent(!atkMeu), new DustParticleOptions(0xD8B26A, 1.3f), 24));
		}
		// regras do golpe depois do dano (redutores, fôlego...), antes da tentativa de estado
		MotorSuporte.aposDano(g, atk, def, ctx);
		// treino, golpe de dano: o aprendiz precisa receber um acerto válido
		if (demonstracao(g, atkMeu) && def == treino.aprendiz) {
			treino.demonstrado = true;
			passo(def.nome() + " sentiu " + g.nome() + " na pele! Agora é vencer o treino.",
					() -> particulas(ent(true), ParticleTypes.ENCHANT, 24));
		}
		if (def.vivo()) {
			// ruptura só depois da ação inteira; exposta ao passar de 50
			if (def.pressao[mira] >= Regiao.RUPTURA && def.rompida < 0) {
				def.rompida = mira;
				def.rupturaRestante = Regiao.DURACAO_RUPTURA;
				def.finalizador = true;
				passo("RUPTURA! " + reg.curto + " de " + alvo + " " + reg.verbo("rompeu", "romperam") + ": " + reg.textoRuptura() + "!", () -> {
					particulas(ent(!atkMeu), ParticleTypes.EXPLOSION, 1);
					som(ent(!atkMeu), SoundEvents.SHIELD_BREAK.value(), 1.0f);
				});
			} else if (!expostaAntes && def.pressao[mira] >= Regiao.EXPOSTA) {
				passo(reg.curto + " de " + alvo + " " + reg.verbo("ficou", "ficaram") + " " + reg.exposta() + "! (+15% de dano ali)", null);
			}
			// Leitura Perfeita: guarda certa numa região que já estava exposta, com dano, sem romper agora
			if (guardaCerta && expostaAntes && def.rompida != mira && !def.bonusLeitura) {
				def.bonusLeitura = true;
				passo("Leitura Perfeita! " + def.nome() + " ganha +8 de pressão no próximo ataque.", null);
			}
			// Canto da Guarda (Pena de Ritmo na Guarda): guarda certa devolve +15 de energia
			if (!atkMeu && penaModo == 2 && penaRitmo && !penaCriadaAgora && guardaDef >= 0) {
				penaRitmo = false;
				if (guardaCerta) {
					def.ganharEnergia(Regiao.PENA_GUARDA_ENERGIA);
					passo("Canto da Guarda: " + def.nome() + " recuperou 15 de fôlego!", null);
				} else {
					passo("A Pena de Ritmo foi gasta na guarda errada.", null);
				}
			}
			tentarEstado(g, atk, def, !atkMeu);
			// Maré de Refluxo: ao sobreviver a um ataque com dano, recupera 20 de energia
			if ("cocorrego".equals(def.id())) {
				def.ganharEnergia(20);
				passo("Maré de Refluxo: " + def.nome() + " recuperou 20 de fôlego.", null);
			}
		} else {
			chamaReencarnada(def, !atkMeu);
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

	/**
	 * Aplica o estado do golpe pela chance (máximo 1 estado por galeto; reaplicar é ignorado). As regras do golpe
	 * (ataques.json) podem trocar a chance ou o estado: Sopro de Cinzas não queima sob Chuva, Espiral de Monção afoga
	 * mais na Ventania.
	 */
	private void tentarEstado(Golpe g, Combatente usuario, Combatente alvo, boolean alvoMeu) {
		final MotorSuporte.EstadoGolpe eg = MotorSuporte.estadoDoGolpe(g, usuario, alvo, campo);
		if (eg == null || alvo.estado != null || !alvo.vivo())
			return;
		final String estado = eg.estado();
		if (!List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia").contains(estado))
			return;
		if (rnd.nextDouble() >= eg.chance())
			return;
		// Manto da Fornalha: a primeira Queimadura não pega e gasta só essa proteção
		for (Modificador m : alvo.mods)
			if (estado.equals(m.bloqueiaEstado)) {
				m.bloqueiaEstado = null;
				passo(m.nome + " protegeu " + nomeLado(alvo, alvoMeu) + " da " + Nomes.estado(estado) + "!",
						() -> particulas(ent(alvoMeu), ParticleTypes.END_ROD, 10));
				return;
			}
		alvo.estado = estado;
		alvo.ocorrenciasVeneno = 0;
		final ParticleOptions p = switch (estado) {
			case "Queimadura" -> ParticleTypes.FLAME;
			case "Afogamento" -> ParticleTypes.BUBBLE_POP;
			case "Tontura" -> ParticleTypes.NOTE;
			case "Paralisia" -> ParticleTypes.ELECTRIC_SPARK;
			default -> new DustParticleOptions(0x8A3FD1, 1.3f);
		};
		passo(nomeLado(alvo, alvoMeu) + " recebeu " + Nomes.estado(estado) + "!", () -> particulas(ent(alvoMeu), p, 20));
	}

	/** Chama Reencarnada (Pirococó): uma vez por Rinha, renasce com 15% do HP e +20% de AtM por 3 ações. */
	private void chamaReencarnada(Combatente c, boolean meuLado) {
		if (c.vivo() || c.renasceu || !"pirococo".equals(c.id()))
			return;
		c.renasceu = true;
		c.hp = Math.max(1, (int) Math.ceil(c.hpMax * 0.15));
		c.estado = null;
		c.bonusAtmAcoes = 3;
		evento(meuLado, c.hp, "cura");
		passo("Chama Reencarnada! " + nomeLado(c, meuLado) + " renasceu das cinzas!", () -> {
			particulas(ent(meuLado), ParticleTypes.FLAME, 40);
			particulas(ent(meuLado), ParticleTypes.LAVA, 8);
			som(ent(meuLado), SoundEvents.BLAZE_SHOOT, 1.0f);
		});
	}

	/** Pena de Captura pelo botão ITENS: força = R·F·H·S; gasta a ação do treinador. */
	private boolean tentarCaptura() {
		final ItemStack pena = acharPena();
		if (pena.isEmpty()) {
			passo("Você não tem a Pena de Captura.", null);
			return false;
		}
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int nivelPena = PenaCapturaItem.nivel(pena);
		if (Regras.lendario(adv.especie.raridade()) && nivelPena < 5) {
			passo("Só a Pena de nível 5 captura Lendas.", null);
			return false;
		}
		final double chance = Regras.chanceCaptura(d, adv.especie.raridade(), adv.individuo.nivel(), nivelPena,
				Regras.fatorHpCaptura(adv.hp, adv.hpMax), "Paralisia".equals(adv.estado) ? Regras.PARALISIA_CAPTURA : 1.0);
		passo("Você usou a Pena de Captura!", () -> particulas(entAdv, new DustParticleOptions(0xE0115F, 1.2f), 20));
		if (rnd.nextDouble() * 100 >= chance) {
			passo("Ah, não! O " + adv.nome() + " escapou da Pena!", null);
			return false;
		}
		final EquipeTreinador.Guardado novo = new EquipeTreinador.Guardado(UUID.randomUUID(), adv.especie.id(), adv.individuo);
		passo("Pegou! " + adv.nome() + " foi capturado!", () -> {
			CapturaPena.feixeDoRubi(mundo, jogador, entAdv);
			final EquipeTreinador depois = EquipeTreinador.de(jogador).comCapturado(novo);
			jogador.setAttached(EquipeTreinador.TIPO, depois);
			br.galetocraft.captura.Descobertas.capturar(jogador, adv.especie, adv.individuo);
			CapturaPena.ganharXpPena(jogador, pena, adv.especie, adv.individuo.nivel());
			entAdv.discard();
		});
		finalizar(adv.nome() + " capturado! Veja seu bando com a tecla G.", true);
		return true;
	}

	private ItemStack acharPena() {
		for (int i = 0; i < jogador.getInventory().getContainerSize(); i++) {
			final ItemStack s = jogador.getInventory().getItem(i);
			if (s.is(ModItens.PENA_CAPTURA))
				return s;
		}
		return ItemStack.EMPTY;
	}

	private void vitoria() {
		final GaloEntity caiu = entAdv;
		passo(treino == null ? "O " + adv.nome() + " indomado foi derrotado!" : "Você venceu o treino de " + treino.mestre.nome() + "!", () -> {
			particulas(caiu, ParticleTypes.POOF, 24);
			caiu.discard();
		});
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int maior = meus.stream().filter(c -> c.entrouEmCampo).mapToInt(c -> c.individuo.nivel()).max().orElse(1);
		final long xp = Regras.xpRinha(d, adv.especie.raridade(), adv.individuo.nivel(), maior, "PvE_selvagem");
		passo("Seus galetos ganharam " + xp + " de XP!", null);
		final StringBuilder resumo = new StringBuilder("Vitória! +" + xp + " XP");
		for (Combatente c : meus) {
			if (!c.entrouEmCampo)
				continue;
			final int antes = c.individuo.nivel();
			final int subiu = c.individuo.ganharXp(xp);
			if (subiu > 0) {
				resumo.append(" · ").append(c.nome()).append(" Nv. ").append(c.individuo.nivel());
				passo(c.nome() + " subiu para o nível " + c.individuo.nivel() + "!", () -> som(entMeu, SoundEvents.PLAYER_LEVELUP, 1.0f));
				// golpes novos: avisa e, se o jogador escolheu menos de 4, o novo entra na vaga livre
				for (br.galetocraft.dados.Aprendizado.Item novo : br.galetocraft.dados.Aprendizado.get().porNivel(c.especie.numero())) {
					if (novo.nivel() <= antes || novo.nivel() > c.individuo.nivel())
						continue;
					final List<String> escolhidos = new java.util.ArrayList<>(c.individuo.golpesEscolhidos());
					if (!escolhidos.isEmpty() && escolhidos.size() < br.galetocraft.galo.Individuo.VAGAS_GOLPES && !escolhidos.contains(novo.id())) {
						escolhidos.add(novo.id());
						c.individuo.escolherGolpes(escolhidos);
					}
					passo(c.nome() + " aprendeu " + novo.nome() + "!", null);
				}
			}
		}
		// treino: aprende o golpe se a demonstração valeu (acerto ou observação) e venceu na mesma batalha
		if (treino != null) {
			final Combatente ap = treino.aprendiz;
			if (treino.demonstrado) {
				ap.individuo.aprenderComMestre(treino.golpe.id());
				final List<String> escolhidos = new java.util.ArrayList<>(ap.individuo.golpesEscolhidos());
				if (!escolhidos.isEmpty() && escolhidos.size() < br.galetocraft.galo.Individuo.VAGAS_GOLPES) {
					escolhidos.add(treino.golpe.id());
					ap.individuo.escolherGolpes(escolhidos);
				}
				br.galetocraft.captura.Descobertas.aprenderComMestre(jogador, ap.especie, treino.golpe.id());
				resumo.append(" · ").append(ap.nome()).append(" aprendeu ").append(treino.golpe.nome());
				passo(ap.nome() + " aprendeu " + treino.golpe.nome() + " com " + treino.mestre.nome() + "!",
						() -> som(entMeu, SoundEvents.PLAYER_LEVELUP, 1.4f));
			} else
				passo("Vitória, mas " + ap.nome() + " não " + (treino.ofensivo() ? "levou" : "viu") + " " + treino.golpe.nome()
						+ ". Tente de novo!", null);
		}
		// grava a XP na equipe (e manda para o cliente)
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		jogador.setAttached(EquipeTreinador.TIPO, eq.copia());
		// subir de nível revela no Galetário os golpes que a espécie aprende até lá
		br.galetocraft.captura.Descobertas.sincronizarBando(jogador);
		finalizar(resumo.toString(), true);
	}

	/** Agenda o fim depois das mensagens que ainda estão na fila. */
	private void finalizar(String mensagem, boolean vitoria) {
		finalizando = true;
		fila.addLast(new Passo(null, () -> encerrar(mensagem, vitoria), 0));
	}

	/** Fecha a Rinha agora (também usado quando o jogador sai ou algo some do mundo). */
	void encerrar(String mensagem, boolean vitoria) {
		if (encerrada)
			return;
		encerrada = true;
		fila.clear();
		final JsonObject fim = new JsonObject();
		fim.addProperty("aberta", false);
		if (jogador.connection != null)
			ServerPlayNetworking.send(jogador, new RedeRinha.Estado(fim.toString()));
		if (mensagem != null)
			jogador.displayClientMessage(Component.literal(mensagem).withStyle(vitoria ? ChatFormatting.GOLD : ChatFormatting.GRAY), false);
		if (entMeu != null && entMeu.isAlive()) {
			particulas(entMeu, ParticleTypes.POOF, 12);
			entMeu.discard();
		}
		if (entAdv != null && entAdv.isAlive()) {
			restaurarPosicao(entAdv);
			if (treino != null)
				entAdv.discard(); // galeto do Mestre só existe durante o treino
			else
				entAdv.definirEmRinha(false);
		}
		GerenciadorRinhas.remover(jogador);
	}

	// ------------------------------------------------------------------ visual no mundo

	/** O galeto em campo de um lado, no momento em que o efeito acontece (pode ter havido troca). */
	private GaloEntity ent(boolean meuLado) {
		return meuLado ? entMeu : entAdv;
	}

	boolean finalizando() {
		return finalizando;
	}

	private void evento(boolean meuLado, int valor, String tipo) {
		ultimoEvento = new JsonObject();
		ultimoEvento.addProperty("id", ++eventoId);
		ultimoEvento.addProperty("lado", meuLado ? "meu" : "adv");
		ultimoEvento.addProperty("valor", valor);
		ultimoEvento.addProperty("tipo", tipo);
	}

	/**
	 * Investida em 3 atos (estudo 3 do Cobblemon, §4: preparação, bote, volta). O galeto recua um pouco
	 * ({@link #INV_PREPARA} ticks), avança acelerando até o alvo ({@link #INV_BOTE} ticks, o pico cai no fim do anúncio
	 * do golpe) e SEGURA lá até o impacto, a esquiva ou o erro pedirem a volta ({@link #voltarInvestida()}), que leva
	 * {@link #INV_VOLTA} ticks. Se ninguém pedir, volta sozinho depois de {@link #INV_MAXIMO} ticks.
	 */
	private static final int INV_PREPARA = 12, INV_BOTE = 8, INV_VOLTA = 10, INV_MAXIMO = 40;
	private static final double INV_RECUO = 0.15, INV_AVANCO = 0.9;
	/** A volta da investida começou (tick da volta, deslocamento de onde voltou). */
	private int tickVolta = -1;
	private double deslocamento, deslocamentoNaVolta;

	private void investir(GaloEntity atk, GaloEntity alvo) {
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
		// a investida com golpe da espécie (se tiver; Cocórion: corrida ninja e corte em X): começa junto com a investida e
		// o corte cai em 1,0 s = tick 20, o fim do bote (INV_PREPARA + INV_BOTE), a chegada ao alvo
		atk.investirComGolpe();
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
		if (tickVolta < 0 && tickInvestida >= INV_MAXIMO)
			voltarInvestida();
		if (tickVolta >= 0) {
			if (tickVolta >= INV_VOLTA) {
				restaurarPosicao(investindo);
				return;
			}
			final double f = (double) ++tickVolta / INV_VOLTA;
			deslocamento = deslocamentoNaVolta * (1 - Math.sin(f * Math.PI / 2));   // sai rápido e assenta devagar
		} else if (tickInvestida < INV_PREPARA) {
			deslocamento = -INV_RECUO * Math.sin((double) tickInvestida / INV_PREPARA * Math.PI / 2);
		} else if (tickInvestida < INV_PREPARA + INV_BOTE) {
			final double f = (double) (tickInvestida - INV_PREPARA + 1) / INV_BOTE;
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

	/**
	 * Quem apanha reage com o tranco de dor da espécie (animação "dor", 1,25 s: tranco para trás em 0,1 s, olhos
	 * fechados, volta em 0,5 s), como o "recoil" do Cobblemon em todo dano (estudo 3, §4). Substitui o piscar vermelho
	 * do Minecraft.
	 */
	private void sentirDor(GaloEntity e) {
		if (e != null && e.isAlive())
			e.triggerAnim(GaloEntity.CONTROLADOR_ACAO, GaloEntity.ACAO_DOR);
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

	private void impacto(GaloEntity alvo, Elemento elemento) {
		if (alvo == null)
			return;
		sentirDor(alvo);
		final Vec3 c = alvo.getBoundingBox().getCenter();
		mundo.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 16, alvo.getBbWidth() / 3, alvo.getBbHeight() / 4,
				alvo.getBbWidth() / 3, 0.35);
		if (elemento != null && elemento != Elemento.NEUTRO)
			mundo.sendParticles(new DustParticleOptions(elemento.cor, 1.4f), c.x, c.y, c.z, 22, alvo.getBbWidth() / 2,
					alvo.getBbHeight() / 3, alvo.getBbWidth() / 2, 0);
		mundo.playSound(null, alvo.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.8f, 1.1f);
		mundo.playSound(null, alvo.blockPosition(), SoundEvents.CHICKEN_HURT, SoundSource.NEUTRAL, 1.0f, 0.8f);
	}

	// ------------------------------------------------------------------ estado para a tela

	private JsonObject estado(boolean reproduzindo) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final JsonObject o = new JsonObject();
		o.addProperty("aberta", true);
		o.addProperty("reproduzindo", reproduzindo);
		o.addProperty("turno", turno);
		o.addProperty("selvagem", treino == null);
		if (treino != null) {
			final JsonObject t = new JsonObject();
			t.addProperty("mestre", treino.mestre.nome());
			t.addProperty("golpe", treino.golpe.nome());
			t.addProperty("aprendiz", treino.aprendiz.nome());
			t.addProperty("demonstrado", treino.demonstrado);
			t.addProperty("ofensivo", treino.ofensivo());
			o.add("treino", t);
		}
		o.addProperty("trocaObrigatoria", trocaObrigatoria && !reproduzindo);
		o.addProperty("penaRitmo", penaRitmo && !penaCriadaAgora ? 1 : 0);
		o.addProperty("penaRitmoNova", penaRitmo && penaCriadaAgora);
		if (ultimoEvento != null)
			o.add("evento", ultimoEvento.deepCopy());

		final Combatente m = meu();
		final JsonObject jm = lado(m);
		final long ini = d.xpTotal(m.individuo.nivel()), fim = d.xpTotal(m.individuo.nivel() + 1);
		jm.addProperty("xpFracao", m.individuo.nivel() >= Regras.NIVEL_MAXIMO ? 1.0
				: (m.individuo.xp() - ini) / (double) Math.max(1, fim - ini));
		final JsonArray atrs = new JsonArray();
		for (Atributo a : Atributo.values()) {
			final JsonObject at = new JsonObject();
			at.addProperty("sigla", a.sigla);
			at.addProperty("valor", m.atrEfetivo(a));
			atrs.add(at);
		}
		jm.add("atributos", atrs);
		o.add("meu", jm);
		final JsonObject ja = lado(adv);
		final JsonArray vistos = new JsonArray();
		for (Golpe g : golpesVistosAdv)
			vistos.add(golpeJson(g, adv));
		ja.add("golpesVistos", vistos);
		ja.addProperty("totalGolpes", adv.golpes.size());
		if (ultimoGolpeAdv != null && ultimoGolpeDe == adv)
			ja.add("ultimoGolpe", golpeJson(ultimoGolpeAdv, adv));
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
		for (Golpe g : m.golpes) {
			final JsonObject j = new JsonObject();
			j.addProperty("nome", g.nome());
			j.addProperty("elemento", g.elemento() == null ? "" : g.elemento().name());
			j.addProperty("poder", g.poder() == null ? 0 : g.poder());
			j.addProperty("energia", g.energia() == null ? 0 : g.energia());
			j.addProperty("categoria", g.categoria() == null ? "suporte" : g.categoria());
			j.addProperty("descricao", g.descricao() == null ? "" : g.descricao());
			j.addProperty("estado", g.estado() == null ? "" : g.estado());
			j.addProperty("chanceEstado", g.chanceEstado() == null ? 0 : g.chanceEstado());
			final String motivo = motivo(g, m);
			j.addProperty("pode", m.podeUsar(g) && motivo == null);
			if (motivo != null)
				j.addProperty("motivo", "Não dá agora: " + motivo + ".");
			j.addProperty("troca", temTroca(g));
			golpes.add(j);
		}
		o.add("golpes", golpes);

		// clima e santuário ativos (ícone do elemento + rodadas na tela)
		final JsonArray cp = new JsonArray();
		for (String id : campo.ativos()) {
			final JsonObject c = new JsonObject();
			c.addProperty("id", id);
			c.addProperty("nome", Campo.nome(id));
			c.addProperty("rodadas", campo.rodadas(id));
			c.addProperty("elemento", Campo.elemento(id).name());
			c.addProperty("descricao", Campo.descricao(id));
			cp.add(c);
		}
		o.add("campo", cp);
		final String bloqueio = trocaBloqueada(true);
		if (bloqueio != null)
			o.addProperty("trocaBloqueada", bloqueio);

		final ItemStack pena = acharPena();
		o.addProperty("temPenaCaptura", !pena.isEmpty());
		if (!pena.isEmpty())
			o.addProperty("nivelPenaCaptura", PenaCapturaItem.nivel(pena));

		final JsonArray jl = new JsonArray();
		log.forEach(jl::add);
		o.add("log", jl);
		return o;
	}

	private static JsonObject golpeJson(Golpe g, Combatente dono) {
		final JsonObject j = new JsonObject();
		j.addProperty("nome", g.nome());
		j.addProperty("elemento", g.elemento() == null ? "" : g.elemento().name());
		j.addProperty("poder", g.poder() == null ? 0 : g.poder());
		j.addProperty("energia", g.energia() == null ? 0 : g.energia());
		j.addProperty("categoria", g.categoria() == null ? "suporte" : g.categoria());
		j.addProperty("descricao", g.descricao() == null ? "" : g.descricao());
		j.addProperty("estado", g.estado() == null ? "" : g.estado());
		j.addProperty("chanceEstado", g.chanceEstado() == null ? 0 : g.chanceEstado());
		j.addProperty("pode", dono.podeUsar(g));
		return j;
	}

	private static JsonObject lado(Combatente c) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final JsonObject j = new JsonObject();
		j.addProperty("especie", c.id());
		j.addProperty("nome", c.nome());
		j.addProperty("nivel", c.individuo.nivel());
		j.addProperty("sexo", c.individuo.sexo().simbolo);
		j.addProperty("raridade", c.especie.raridade());
		final JsonArray el = new JsonArray();
		c.especie.elementos().forEach(e -> el.add(e.name()));
		j.add("elementos", el);
		j.addProperty("passiva", c.especie.passiva() == null ? "" : c.especie.passiva());
		j.addProperty("passivaDescricao", c.especie.passivaDescricao() == null ? "" : c.especie.passivaDescricao());
		j.addProperty("hp", c.hp);
		j.addProperty("hpMax", c.hpMax);
		j.addProperty("energia", c.energia);
		j.addProperty("estado", c.estado == null ? "" : c.estado);
		j.addProperty("estadoDescricao", c.estado == null ? "" : d.descricaoEstado(c.estado));
		final JsonArray ef = new JsonArray();
		c.efeitosAtivos().forEach(ef::add);
		j.add("efeitos", ef);
		final JsonArray pr = new JsonArray();
		for (int v : c.pressao)
			pr.add(v);
		j.add("pressao", pr);
		j.addProperty("rompida", c.rompida);
		j.addProperty("rupturaRestante", c.rupturaRestante);
		j.addProperty("finalizador", c.finalizador);
		return j;
	}
}
