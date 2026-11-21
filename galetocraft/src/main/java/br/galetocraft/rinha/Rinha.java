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
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Uma Rinha contra um galeto selvagem, no próprio mundo (formato 3v3: até 3 galetos do treinador, 1 ativo).
 * Regras do banco vigente (combat_rules, Concentração V2.3, captura v1215–v1256, XP v1260):
 * <ul>
 * <li>energia 100 ao entrar em campo, +20 no início de cada rodada (também na reserva), teto 100;</li>
 * <li>trocas voluntárias e a Pena de Captura agem antes dos golpes; golpes pela velocidade (empate 50/50);</li>
 * <li>dano = max(1, ceil(1,2·poder·atk/(atk+1,5·def))) × elemento; esquiva 5–10%; golpe duplo por velocidade
 * (2º acerto com metade do poder; o 1º esquivado encerra a ação);</li>
 * <li>Concentração: 0 de energia, +35 de energia e cria a Pena de Ritmo (+12% no primeiro acerto, válida nas
 * duas próximas oportunidades da equipe);</li>
 * <li>derrota do ativo: troca obrigatória e gratuita; sem galetos aptos, derrota;</li>
 * <li>XP só em Rinha vencida, para quem entrou em campo.</li>
 * </ul>
 */
final class Rinha {
	private static final int MAX_LOG = 5;

	final ServerPlayer jogador;
	final ServerLevel mundo;
	final List<Combatente> meus;
	final Combatente adv;
	final GaloEntity entAdv;
	GaloEntity entMeu;
	final Vec3 posJogador;
	private int ativo;
	private int turno = 1;
	private boolean penaRitmo;
	private int penaValidade;
	private boolean penaCriadaAgora;
	private boolean trocaObrigatoria;
	private boolean encerrada;
	private final Deque<String> log = new ArrayDeque<>();
	private final RandomSource rnd;

	Rinha(ServerPlayer jogador, List<Combatente> meus, Combatente adv, GaloEntity entMeu, GaloEntity entAdv) {
		this.jogador = jogador;
		this.mundo = (ServerLevel) jogador.level();
		this.meus = meus;
		this.adv = adv;
		this.entMeu = entMeu;
		this.entAdv = entAdv;
		this.posJogador = jogador.position();
		this.rnd = jogador.getRandom();
		meus.get(0).entrouEmCampo = true;
		adv.entrouEmCampo = true;
		msg("Um " + adv.nome() + " selvagem!");
		msg("Vai, " + meus.get(0).nome() + "!");
	}

	Combatente meu() {
		return meus.get(ativo);
	}

	boolean encerrada() {
		return encerrada;
	}

	private void msg(String s) {
		log.addLast(s);
		while (log.size() > MAX_LOG)
			log.removeFirst();
	}

	// ------------------------------------------------------------------ ações

	void acao(RedeRinha.Acao a) {
		if (encerrada)
			return;
		if (trocaObrigatoria) {
			if ("troca".equals(a.tipo()) && trocaValida(a.indice())) {
				trocar(a.indice(), true);
				trocaObrigatoria = false;
				enviarEstado();
			}
			return;
		}

		final Golpe golpeAdv = escolherGolpeIA();
		switch (a.tipo()) {
			case "fugir" -> {
				msg("Você fugiu da Rinha.");
				encerrar("Você fugiu da Rinha.", false);
				return;
			}
			case "captura" -> {
				if (tentarCaptura())
					return;
				executarGolpe(adv, meu(), golpeAdv, false, false);
			}
			case "troca" -> {
				if (!trocaValida(a.indice()))
					return;
				trocar(a.indice(), false);
				executarGolpe(adv, meu(), golpeAdv, false, false);
			}
			case "golpe" -> {
				final Combatente m = meu();
				if (a.indice() < 0 || a.indice() >= m.golpes.size() || !m.podeUsar(m.golpes.get(a.indice())))
					return;
				final Golpe meuGolpe = m.golpes.get(a.indice());
				final int vm = m.atr(Atributo.VELOCIDADE), va = adv.atr(Atributo.VELOCIDADE);
				final boolean euPrimeiro = vm > va || (vm == va && rnd.nextBoolean());
				if (euPrimeiro) {
					executarGolpe(m, adv, meuGolpe, a.usarPena(), true);
					if (adv.vivo())
						executarGolpe(adv, m, golpeAdv, false, false);
				} else {
					executarGolpe(adv, m, golpeAdv, false, false);
					if (m.vivo())
						executarGolpe(m, adv, meuGolpe, a.usarPena(), true);
				}
			}
			default -> {
				return;
			}
		}
		fimDaRodada();
	}

	private void fimDaRodada() {
		if (!adv.vivo()) {
			vitoria();
			return;
		}
		if (!meu().vivo()) {
			msg(meu().nome() + " foi derrotado!");
			if (meus.stream().anyMatch(Combatente::vivo)) {
				trocaObrigatoria = true;
				msg("Escolha o próximo galeto.");
			} else {
				msg("Todos os seus galetos foram derrotados.");
				encerrar("Seus galetos foram derrotados. O " + adv.nome() + " selvagem venceu.", false);
				return;
			}
		}
		// Pena de Ritmo: vale nas duas próximas oportunidades da equipe
		if (penaRitmo && !penaCriadaAgora && --penaValidade <= 0) {
			penaRitmo = false;
			msg("A Pena de Ritmo expirou.");
		}
		penaCriadaAgora = false;
		// +20 de energia no início da rodada seguinte (ativos e reserva)
		for (Combatente c : meus)
			if (c.vivo())
				c.ganharEnergia(Regras.ENERGIA_REGEN);
		adv.ganharEnergia(Regras.ENERGIA_REGEN);
		turno++;
		enviarEstado();
	}

	private boolean trocaValida(int i) {
		return i >= 0 && i < meus.size() && i != ativo && meus.get(i).vivo();
	}

	private void trocar(int i, boolean obrigatoria) {
		final Combatente sai = meu();
		ativo = i;
		final Combatente entra = meu();
		entra.entrouEmCampo = true;
		entra.energia = Regras.ENERGIA_MAX; // todo galeto entra em campo com 100/100
		if (!obrigatoria)
			msg("Volte, " + sai.nome() + "!");
		msg("Vai, " + entra.nome() + "!");
		entMeu = GerenciadorRinhas.trocarEntidade(this, entMeu, entra);
	}

	/** IA do selvagem: um golpe de dano que ele possa pagar, ao acaso; senão Concentração. */
	private Golpe escolherGolpeIA() {
		final List<Golpe> possiveis = new ArrayList<>();
		Golpe concentracao = null;
		for (Golpe g : adv.golpes) {
			if (Combatente.concentracao(g))
				concentracao = g;
			else if (g.causaDano() && adv.podeUsar(g) && ("fisico".equals(g.categoria()) || "magico".equals(g.categoria())))
				possiveis.add(g);
		}
		if (possiveis.isEmpty())
			return concentracao != null ? concentracao : adv.golpes.get(0);
		return possiveis.get(rnd.nextInt(possiveis.size()));
	}

	private void executarGolpe(Combatente atk, Combatente def, Golpe g, boolean usarPena, boolean atkMeu) {
		if (!atk.vivo() || !def.vivo())
			return;
		if (!atk.podeUsar(g)) {
			msg(atk.nome() + " não tem energia para " + g.nome() + ".");
			return;
		}
		if (g.energia() != null)
			atk.energia -= g.energia();
		final String quem = atkMeu ? atk.nome() : atk.nome() + " selvagem";
		msg(quem + " usou " + g.nome() + "!");
		final GaloEntity eAtk = atkMeu ? entMeu : entAdv, eDef = atkMeu ? entAdv : entMeu;

		if (Combatente.concentracao(g)) {
			atk.ganharEnergia(Regras.ENERGIA_CONCENTRACAO);
			particulas(eAtk, ParticleTypes.ENCHANT, 20);
			if (atkMeu && !penaRitmo) {
				penaRitmo = true;
				penaValidade = 2;
				penaCriadaAgora = true;
				msg("Ganhou uma Pena de Ritmo!");
			}
			return;
		}
		final boolean fisico = "fisico".equals(g.categoria());
		if (!g.causaDano() || !(fisico || "magico".equals(g.categoria()))) {
			msg("(o efeito deste golpe ainda está em desenvolvimento)");
			particulas(eAtk, ParticleTypes.HAPPY_VILLAGER, 8);
			return;
		}

		final DadosGaletocraft d = DadosGaletocraft.get();
		final int ataque = atk.atr(fisico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO);
		final int defesa = def.atr(fisico ? Atributo.DEFESA_FISICA : Atributo.DEFESA_MAGICA);
		final int va = atk.atr(Atributo.VELOCIDADE), vd = def.atr(Atributo.VELOCIDADE);
		final double mult = Regras.multiplicadorElemental(d, g.elemento(), def.especie);
		final int acertos = rnd.nextDouble() * 100 < Regras.chanceGolpeAdicional(va, vd) ? 2 : 1;

		for (int h = 0; h < acertos && def.vivo(); h++) {
			if (rnd.nextDouble() * 100 < Regras.chanceEsquiva(va, vd)) {
				msg(def.nome() + " esquivou!");
				break;
			}
			final int poder = h == 0 ? g.poder() : (int) Math.floor(g.poder() * Regras.FRACAO_SEGUNDO_GOLPE);
			int dano = Regras.danoElemental(Regras.danoBasico(poder, ataque, defesa), mult);
			if (h == 0 && atkMeu && usarPena && penaRitmo && !penaCriadaAgora) {
				dano = (int) Math.ceil(dano * (1 + Regras.BONUS_PENA_RITMO));
				penaRitmo = false;
				msg("Canto Ofensivo: +12% com a Pena de Ritmo!");
			}
			dano = Math.min(dano, def.hp);
			def.hp -= dano;
			if (h == 0) {
				if (mult >= 2)
					msg("É super eficaz!");
				else if (mult <= 0.5)
					msg("Não é muito eficaz...");
			} else {
				msg("Golpe duplo!");
			}
			impacto(eDef, g.elemento());
		}
	}

	/** Pena de Captura pelo botão ITENS: força = R·F·H·S; gasta a ação do treinador. */
	private boolean tentarCaptura() {
		final ItemStack pena = acharPena();
		if (pena.isEmpty()) {
			msg("Você não tem a Pena de Captura.");
			return false;
		}
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int nivelPena = PenaCapturaItem.nivel(pena);
		if (Regras.lendario(adv.especie.raridade()) && nivelPena < 5) {
			msg("Só a Pena de nível 5 captura Lendários.");
			return false;
		}
		final double chance = Regras.chanceCaptura(d, adv.especie.raridade(), adv.individuo.nivel(), nivelPena,
				Regras.fatorHpCaptura(adv.hp, adv.hpMax), 1.0);
		msg("Você usou a Pena de Captura!");
		if (rnd.nextDouble() * 100 >= chance) {
			msg("A captura falhou!");
			return false;
		}
		CapturaPena.feixeDoRubi(mundo, jogador, entAdv);
		final EquipeTreinador.Guardado novo = new EquipeTreinador.Guardado(UUID.randomUUID(), adv.especie.id(), adv.individuo);
		final EquipeTreinador depois = EquipeTreinador.de(jogador).comCapturado(novo);
		jogador.setAttached(EquipeTreinador.TIPO, depois);
		CapturaPena.ganharXpPena(jogador, pena, adv.especie, adv.individuo.nivel());
		entAdv.discard();
		final String onde = depois.foiParaEquipe(novo) ? "equipe" : "reservas";
		encerrar(adv.nome() + " capturado! (" + onde + ")", true);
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
		msg("O " + adv.nome() + " selvagem foi derrotado!");
		particulas(entAdv, ParticleTypes.POOF, 20);
		entAdv.discard();

		final DadosGaletocraft d = DadosGaletocraft.get();
		final int maior = meus.stream().filter(c -> c.entrouEmCampo).mapToInt(c -> c.individuo.nivel()).max().orElse(1);
		final long xp = Regras.xpRinha(d, adv.especie.raridade(), adv.individuo.nivel(), maior, "PvE_selvagem");
		final StringBuilder resumo = new StringBuilder("Vitória! +" + xp + " XP");
		for (Combatente c : meus) {
			if (!c.entrouEmCampo)
				continue;
			final int subiu = c.individuo.ganharXp(xp);
			if (subiu > 0)
				resumo.append(" · ").append(c.nome()).append(" subiu para o Nv. ").append(c.individuo.nivel());
		}
		// grava a XP na equipe (e manda para o cliente)
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		jogador.setAttached(EquipeTreinador.TIPO, new EquipeTreinador(List.copyOf(eq.equipe()), List.copyOf(eq.reservas()),
				eq.recebeuPena()));
		encerrar(resumo.toString(), true);
	}

	void encerrar(String mensagem, boolean vitoria) {
		if (encerrada)
			return;
		encerrada = true;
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
		if (entAdv.isAlive())
			entAdv.definirEmRinha(false);
		GerenciadorRinhas.remover(jogador);
	}

	// ------------------------------------------------------------------ visual

	private void particulas(GaloEntity e, net.minecraft.core.particles.ParticleOptions p, int n) {
		if (e == null)
			return;
		final Vec3 c = e.getBoundingBox().getCenter();
		mundo.sendParticles(p, c.x, c.y, c.z, n, e.getBbWidth() / 3, e.getBbHeight() / 3, e.getBbWidth() / 3, 0.05);
	}

	private void impacto(GaloEntity alvo, Elemento elemento) {
		if (alvo == null)
			return;
		final Vec3 c = alvo.getBoundingBox().getCenter();
		mundo.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 14, alvo.getBbWidth() / 3, alvo.getBbHeight() / 4,
				alvo.getBbWidth() / 3, 0.3);
		if (elemento != null)
			mundo.sendParticles(new DustParticleOptions(elemento.cor, 1.3f), c.x, c.y, c.z, 16, alvo.getBbWidth() / 2,
					alvo.getBbHeight() / 3, alvo.getBbWidth() / 2, 0);
		mundo.playSound(null, alvo.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.8f, 1.1f);
		mundo.playSound(null, alvo.blockPosition(), SoundEvents.CHICKEN_HURT, SoundSource.NEUTRAL, 1.0f, 0.8f);
	}

	// ------------------------------------------------------------------ estado para a tela

	void enviarEstado() {
		if (encerrada || jogador.connection == null)
			return;
		final DadosGaletocraft d = DadosGaletocraft.get();
		final JsonObject o = new JsonObject();
		o.addProperty("aberta", true);
		o.addProperty("turno", turno);
		o.addProperty("selvagem", true);
		o.addProperty("trocaObrigatoria", trocaObrigatoria);
		o.addProperty("penaRitmo", penaRitmo && !penaCriadaAgora ? 1 : 0);
		o.addProperty("penaRitmoNova", penaRitmo && penaCriadaAgora);

		final Combatente m = meu();
		final JsonObject jm = lado(m);
		jm.addProperty("energia", m.energia);
		final long ini = d.xpTotal(m.individuo.nivel()), fim = d.xpTotal(m.individuo.nivel() + 1);
		jm.addProperty("xpFracao", m.individuo.nivel() >= Regras.NIVEL_MAXIMO ? 1.0
				: (m.individuo.xp() - ini) / (double) Math.max(1, fim - ini));
		o.add("meu", jm);
		o.add("adv", lado(adv));

		final JsonArray equipe = new JsonArray();
		for (int i = 0; i < meus.size(); i++) {
			final Combatente c = meus.get(i);
			final JsonObject e = new JsonObject();
			e.addProperty("especie", c.especie.id());
			e.addProperty("nome", c.nome());
			e.addProperty("nivel", c.individuo.nivel());
			e.addProperty("hp", c.hp);
			e.addProperty("hpMax", c.hpMax);
			e.addProperty("ativo", i == ativo);
			equipe.add(e);
		}
		o.add("equipe", equipe);
		final JsonArray eqAdv = new JsonArray();
		final JsonObject ea = new JsonObject();
		ea.addProperty("especie", adv.especie.id());
		ea.addProperty("hp", adv.hp);
		ea.addProperty("hpMax", adv.hpMax);
		eqAdv.add(ea);
		o.add("equipeAdv", eqAdv);

		final JsonArray golpes = new JsonArray();
		for (Golpe g : m.golpes) {
			final JsonObject j = new JsonObject();
			j.addProperty("nome", g.nome());
			j.addProperty("elemento", g.elemento() == null ? "" : g.elemento().name());
			j.addProperty("poder", g.poder() == null ? 0 : g.poder());
			j.addProperty("energia", g.energia() == null ? 0 : g.energia());
			j.addProperty("categoria", g.categoria() == null ? "suporte" : g.categoria());
			j.addProperty("pode", m.podeUsar(g));
			golpes.add(j);
		}
		o.add("golpes", golpes);

		final ItemStack pena = acharPena();
		o.addProperty("temPenaCaptura", !pena.isEmpty());
		if (!pena.isEmpty())
			o.addProperty("nivelPenaCaptura", PenaCapturaItem.nivel(pena));

		final JsonArray jl = new JsonArray();
		log.forEach(jl::add);
		o.add("log", jl);
		ServerPlayNetworking.send(jogador, new RedeRinha.Estado(o.toString()));
	}

	private static JsonObject lado(Combatente c) {
		final JsonObject j = new JsonObject();
		j.addProperty("especie", c.especie.id());
		j.addProperty("nome", c.nome());
		j.addProperty("nivel", c.individuo.nivel());
		j.addProperty("sexo", c.individuo.sexo().simbolo);
		final JsonArray el = new JsonArray();
		c.especie.elementos().forEach(e -> el.add(e.name()));
		j.add("elementos", el);
		j.addProperty("passiva", c.especie.passiva() == null ? "" : c.especie.passiva());
		j.addProperty("hp", c.hp);
		j.addProperty("hpMax", c.hpMax);
		return j;
	}
}
