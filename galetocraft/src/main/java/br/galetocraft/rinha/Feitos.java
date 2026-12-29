package br.galetocraft.rinha;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.meta.CartelaRegras;
import br.galetocraft.rinha.EventosRinha.Fato;

/**
 * O caderno da Torcida: o que cada galeto do jogador fez nesta Rinha, para ela gritar um nome no fim ({@link Facanha}).
 * Só observa, sem mudar nada na luta. A {@link Rinha} avisa quando alguém age, esquiva ou cai, e a cada passo da linha do
 * tempo o Vigor de quem é do jogador é olhado de novo (toda perda e toda cura viram um passo).
 */
final class Feitos {
	private static final JsonObject LIMITES = ler();
	/** Venceu por um fio: até esta fração do Vigor. */
	static final double FIO = LIMITES.get("fio_vigor").getAsDouble();
	/** Quantas esquivas; quantos nocautes sem ninguém mais do bando lutar; e quantos depois que o resto do bando caiu. */
	static final int ESQUIVAS = LIMITES.get("esquivas").getAsInt(), NOCAUTES = LIMITES.get("nocautes").getAsInt(),
			NOCAUTES_SOZINHO = LIMITES.get("nocautes_sozinho").getAsInt();
	/** "Bem mais forte": níveis acima. Num golpe só: o outro não pode estar mais de tantos níveis abaixo. */
	static final int NIVEIS_ACIMA = LIMITES.get("niveis_acima").getAsInt(), GOLPE_SO_ABAIXO = LIMITES.get("golpe_so_niveis_abaixo").getAsInt();
	/** Virada: esteve com até tanto do Vigor e voltou a pelo menos tanto. */
	static final double VIRADA_DE = LIMITES.get("virada_de").getAsDouble(), VIRADA_ATE = LIMITES.get("virada_ate").getAsDouble();
	/** Duro na queda: quantos golpes super eficazes aguentou, cada um tirando pelo menos esta fração do Vigor. */
	static final int AGUENTOU = LIMITES.get("aguentou_golpes").getAsInt();
	static final double AGUENTOU_VIGOR = LIMITES.get("aguentou_vigor").getAsDouble();
	/** Duelo comprido: ações contra o mesmo adversário. Ileso: ataques que recebeu sem perder Vigor. */
	static final int DUELO = LIMITES.get("acoes_do_duelo").getAsInt(), ILESO = LIMITES.get("ileso_ataques").getAsInt();
	/** Derrubou com o Embalo estando com até esta fração do Vigor. */
	static final double EMBALO_VIGOR = LIMITES.get("embalo_vigor").getAsDouble();

	/** O que se anotou de um galeto. */
	private static final class Conta {
		/** O último Vigor visto (−1 = ainda não foi visto). */
		int vigor = -1;
		/** O nível com que entrou (a XP da vitória chega antes do fim). */
		final int nivel;
		int esquivas, nocautes, nocautesSozinho, aguentou, atacado;
		boolean perdeuVigor, quaseCaiu, virou, umGolpeSo, comEmbalo, bateuLevou, maisForte;
		/** O duelo de agora: contra quem, quantas ações e quanto de Vigor já tirou dele; e o duelo mais comprido que venceu. */
		Combatente contra;
		int acoes, tirou, duelo;

		Conta(int nivel) {
			this.nivel = nivel;
		}
	}

	private final Map<Combatente, Conta> contas = new IdentityHashMap<>();
	/** Quem já caiu: cada nocaute conta uma vez, para um galeto só. */
	private final Set<Combatente> caidos = Collections.newSetFromMap(new IdentityHashMap<>());
	/** O Vigor do alvo quando a ação começou. */
	private int vigorAntes;
	/** O estado do alvo quando a ação começou, os golpes que o bando já usou e o que aconteceu até agora. */
	private String estadoAntes;
	private final Set<String> golpes = new HashSet<>();
	private final EnumSet<Fato> fatos = EnumSet.noneOf(Fato.class);

	private Conta conta(Combatente c) {
		return contas.computeIfAbsent(c, x -> new Conta(x.individuo.nivel()));
	}

	/** Olha o Vigor de cada um do bando do jogador. */
	void olhar(List<Combatente> meus) {
		for (Combatente c : meus) {
			if (!c.entrouEmCampo)
				continue;
			if (c.campo != null && c.campo.ativo("chuva"))
				fatos.add(Fato.CHUVA);
			final Conta n = conta(c);
			if (n.vigor == c.hp)
				continue;
			n.perdeuVigor |= c.hp < (n.vigor < 0 ? c.chegou : n.vigor);
			n.vigor = c.hp;
			n.quaseCaiu |= c.vivo() && c.hp <= c.hpMax * VIRADA_DE;
			n.virou |= n.quaseCaiu && c.hp - c.vigorDeComida >= c.hpMax * VIRADA_ATE; // com Broa não é virada
		}
	}

	void esquivou(Combatente quem) {
		conta(quem).esquivas++;
	}

	/** Alguém vai agir contra {@code alvo}. */
	void vaiAgir(Combatente alvo) {
		vigorAntes = alvo.hp;
		estadoAntes = alvo.estado;
	}

	/** A ação acabou: quem caiu, e o que o galeto do jogador aguentou. */
	void agiu(Combatente atk, Combatente alvo, Golpe g, List<Combatente> meus) {
		if (meus.contains(atk)) {
			anotar(atk, alvo, g);
			final Conta n = conta(atk);
			if (n.contra != alvo) {
				n.contra = alvo;
				n.acoes = n.tirou = 0;
			}
			n.acoes++;
			n.tirou += Math.max(0, vigorAntes - alvo.hp);
			if (!alvo.vivo() && nocaute(atk, alvo, meus)) {
				// num golpe só, sem a Torcida empurrar e contra alguém do nível dele: derrubar pintinho não é façanha
				n.umGolpeSo |= vigorAntes >= alvo.hpMax && !atk.embalado
						&& alvo.individuo.nivel() >= atk.individuo.nivel() - GOLPE_SO_ABAIXO;
				n.comEmbalo |= atk.embalado && atk.hp <= atk.hpMax * EMBALO_VIGOR;
			}
			return;
		}
		final Conta n = conta(alvo);
		if (!Rinha.ofensivo(g))
			return;
		n.atacado++;
		if (!alvo.vivo())
			return;
		if (!atk.vivo())
			n.bateuLevou |= nocaute(alvo, atk, meus);
		if (vigorAntes - alvo.hp >= alvo.hpMax * AGUENTOU_VIGOR
				&& Regras.multiplicadorElemental(DadosGaletocraft.get(), g.elemento(), alvo.especie) >= 2)
			n.aguentou++;
	}

	private void anotar(Combatente atk, Combatente alvo, Golpe g) {
		if (Combatente.concentracao(g))
			fatos.add(Fato.CONCENTRACAO);
		else {
			golpes.add(g.id());
			if (golpes.size() >= 4)
				fatos.add(Fato.QUATRO_GOLPES);
			if (!Rinha.ofensivo(g))
				fatos.add(Fato.SUPORTE);
			else if (alvo.hp < vigorAntes && Regras.multiplicadorElemental(DadosGaletocraft.get(), g.elemento(), alvo.especie) >= 2)
				fatos.add(Fato.SUPER_EFICAZ);
		}
		if (atk.embalado)
			fatos.add(Fato.EMBALO);
		if (alvo.estado != null && !alvo.estado.equals(estadoAntes))
			deixouEstado();
	}

	/** O adversário ficou com um estado por causa do jogador. Fora da ação dele: armadilha, ou proteção que devolve em quem bate. */
	void deixouEstado() {
		fatos.add(Fato.ESTADO);
	}

	/** Tudo o que aconteceu nesta Rinha, que acabou agora. */
	Set<Fato> fatos(Rinha r) {
		final EnumSet<Fato> l = EnumSet.copyOf(fatos);
		if (r.meus.size() > 1 && r.meus.stream().filter(Combatente::vivo).count() == 1)
			l.add(Fato.ULTIMO_DE_PE);
		if (r.meu().hp - r.meu().vigorDeComida > r.meu().hpMax * CartelaRegras.N.vigor())
			l.add(Fato.FOLGADO);
		final int meu = r.meus.stream().filter(c -> c.entrouEmCampo).mapToInt(c -> conta(c).nivel).max().orElse(0);
		if (r.advs.stream().anyMatch(c -> c.individuo.nivel() > meu))
			l.add(Fato.MAIS_FORTE);
		return Set.copyOf(l);
	}

	/** O adversário caiu (se foi fora de uma ação, por veneno ou chamusca, o nocaute é de quem está em campo). */
	void caiu(Combatente adv, Combatente emCampo, List<Combatente> meus) {
		if (emCampo.vivo())
			nocaute(emCampo, adv, meus);
	}

	private boolean nocaute(Combatente quem, Combatente caiu, List<Combatente> meus) {
		if (!caidos.add(caiu))
			return false;
		final Conta n = conta(quem);
		n.nocautes++;
		if (meus.size() > 1 && meus.stream().allMatch(c -> c == quem || !c.vivo()))
			n.nocautesSozinho++;
		if (n.contra == caiu) {
			n.duelo = Math.max(n.duelo, n.acoes);
			n.maisForte |= caiu.individuo.nivel() - quem.individuo.nivel() >= NIVEIS_ACIMA && n.tirou * 2 >= caiu.hpMax;
		}
		return true;
	}

	/** As façanhas deste galeto numa Rinha que o jogador acabou de vencer. {@code ultimo}: é ele quem está em campo no fim. */
	EnumSet<Facanha> de(Combatente c, List<Combatente> meus, boolean ultimo, boolean contraRival) {
		final EnumSet<Facanha> l = EnumSet.noneOf(Facanha.class);
		if (!c.entrouEmCampo || !c.vivo())
			return l;
		olhar(meus);
		final Conta n = conta(c);
		if (n.esquivas >= ESQUIVAS)
			l.add(Facanha.SABONETE);
		if (ultimo && contraRival)
			l.add(Facanha.BAIXA_CRISTA);
		if (ultimo && c.hp <= c.hpMax * FIO)
			l.add(Facanha.TEIMOSO);
		if (n.nocautes == 0)
			return l; // daqui para baixo, só quem derrubou alguém
		if (n.nocautes >= NOCAUTES && meus.stream().noneMatch(x -> x != c && x.entrouEmCampo))
			l.add(Facanha.RAPA_TUDO);
		if (n.nocautesSozinho >= NOCAUTES_SOZINHO)
			l.add(Facanha.QUEBRA_GALHO);
		if (n.maisForte)
			l.add(Facanha.ATREVIDO);
		if (n.bateuLevou)
			l.add(Facanha.BATEU_LEVOU);
		if (n.virou)
			l.add(Facanha.VOLTA_POR_CIMA);
		if (n.duelo >= DUELO)
			l.add(Facanha.SETE_FOLEGOS);
		if (n.umGolpeSo)
			l.add(Facanha.PE_DE_RAIO);
		if (n.aguentou >= AGUENTOU)
			l.add(Facanha.DURO_NA_QUEDA);
		if (!n.perdeuVigor && n.atacado >= ILESO)
			l.add(Facanha.ENGOMADINHO);
		if (n.comEmbalo)
			l.add(Facanha.QUERIDINHO);
		return l;
	}

	/** A façanha mais rara de cada galeto do jogador, na ordem do bando, numa Rinha que ele acabou de vencer. */
	Map<Combatente, Facanha> melhores(Rinha r) {
		final Map<Combatente, Facanha> l = new java.util.LinkedHashMap<>();
		final boolean contraRival = r.desafio == null && !br.galetocraft.captura.Apelidos.guerra(r.adv.apelido).isEmpty();
		for (Combatente c : r.meus)
			de(c, r.meus, c == r.meu(), contraRival).stream().findFirst().ifPresent(f -> l.put(c, f));
		return l;
	}

	/** O mesmo, pelo id de cada galeto (o que vai para o {@link br.galetocraft.captura.NomeDeGuerra}). */
	Map<java.util.UUID, Facanha> deQuemLutou(Rinha r) {
		final Map<java.util.UUID, Facanha> l = new java.util.LinkedHashMap<>();
		melhores(r).forEach((c, f) -> {
			if (c.guardado != null)
				l.put(c.guardado.id(), f);
		});
		return l;
	}

	private static JsonObject ler() {
		try (InputStream in = Feitos.class.getResourceAsStream("/galetocraft_dados/facanhas.json")) {
			if (in == null)
				throw new IllegalStateException("facanhas.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo facanhas.json", e);
		}
	}
}
