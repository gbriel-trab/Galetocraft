package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Rinha marcada: contra um Mestre, um galista, a escada, o espantalho... Tudo o que não é o indomado do mato. Diz quem é o
 * adversário, que galetos ele manda, o que a vitória paga e o que acontece depois. Quem precisa de uma Rinha nova monta um
 * Desafio e chama {@link GerenciadorRinhas#iniciar}; o motor da luta é o mesmo de sempre.
 *
 * <pre>
 * new Desafio(Desafio.Tipo.GALISTA, nome, curto, galetos)
 *     .falando("Tonho aceitou o desafio!")
 *     .com(npc)                       // ou .em(posição)
 *     .aoTerminar(r -&gt; { if (r.venceu()) ... });
 * </pre>
 * Os textos já vêm prontos na língua do jogador (Textos.em).
 */
public final class Desafio {
	public enum Tipo {
		/** Treino com Mestre: ensina um golpe, se a pessoa escolheu um. */
		TREINO,
		/** Galista de passagem (ideia 21). */
		GALISTA,
		/** Mestre vencido, sentado na cadeira da calçada (ideia 22). */
		REVANCHE,
		/** Noite dos nove Mestres (ideia 23). */
		NOITE,
		/** Escada do galinheiro (ideia 25). */
		ESCADA,
		/** Espantalho de outro jogador (ideia 26). */
		ESPANTALHO,
		/** Dono do Pedaço: um Caipira que manda num canto do mundo. */
		DONO,
		/** Um chefão de coroa, dos que se encontram andando pelo mundo. */
		CHEFAO,
		/** O teimoso da estrada, que várias pessoas enfrentam juntas, e o galo que não dorme. */
		MUTIRAO, INSONE,
		/** Um dos cinco moradores de uma ruína. */
		RUINA,
		/** O velho do Fim do mundo. */
		FIM,
		/** Uma luta da Copa dos espantalhos. */
		COPA,
		/** O aprendiz de galista de uma vila. */
		APRENDIZ,
		/** A casa que não estava ali ontem. */
		CASA,
		/** O Trio do Papo Furado, com o plano infalível do dia ({@link Plano}). */
		TRIO;

		/** Vale comer, e levar marmita e adereço? Onde se prova só o galeto contra o galeto, não. */
		public boolean comAgrados() {
			return switch (this) {
				case TREINO, GALISTA, REVANCHE, DONO, CHEFAO, MUTIRAO, INSONE, RUINA, APRENDIZ, CASA, TRIO -> true;
				case NOITE, ESCADA, ESPANTALHO, FIM, COPA -> false;
			};
		}
	}

	public final Tipo tipo;
	/** Nome do adversário, inteiro ("Mestre Braseiro") e curto ("Braseiro"), na língua do jogador. */
	public final String nome, curto;
	/** Os galetos dele, na ordem em que entram ({@link #cabem} no máximo). */
	public final List<EquipeTreinador.Guardado> galetos;

	final List<String> abertura = new ArrayList<>();
	/** Frases do fim (null = a frase padrão da Rinha). */
	String frasePerdeu, fraseDeixou, fraseVenceu;
	/** Nível dos dois lados (0 = cada um no seu). Com nível fixo lutam cópias: nada muda nos galetos de verdade. */
	int nivelFixo;
	boolean daXp = true, daTempera = true;
	Comandante comandante = Comandante.MESTRE;
	/** A regra da noite, igual para os dois lados (null = a Rinha de sempre), e o elemento dela, se ela pede um. */
	Mote mote;
	Elemento elementoDoMote;
	/** Quantos galetos a pessoa e o adversário levam, no máximo. */
	int cabem = GerenciadorRinhas.TAMANHO_EQUIPE_RINHA, cabemDele = cabem;
	/** Vale comer, e levar marmita e adereço? */
	boolean agrados;
	/** Galetos que o adversário empresta: a pessoa luta com eles, e os dela assistem (vazio = luta com os dela). */
	List<EquipeTreinador.Guardado> emprestados = List.of();
	/** O que ele pede além da vitória (null = nada). */
	Pedido pedido;
	/**
	 * Um pedido além da vitória. Aparece na plaquinha do mote, e a Rinha avisa quando o prazo aperta ou quando um dos seus cai. Quem marcou a
	 * luta confere no fim se foi cumprido.
	 *
	 * @param rodadas em quantas é preciso vencer (0 = tanto faz)
	 * @param emPe    nenhum galeto da pessoa pode cair
	 */
	public record Pedido(String id, String nome, String regra, int rodadas, boolean emPe) {}

	/** O primeiro galeto dele (o último, em lutas seguidas) luta como chefe (null = não). */
	Chefe chefe;
	/** Os galetos dele são lutas seguidas, e não um time (null = são um time). */
	Seguidas seguidas;
	/**
	 * Várias lutas numa Rinha só: cai um, entra o seguinte, e ninguém sai da arena. Nenhum deles troca com quem espera, e cada um que cai já
	 * vale a vitória contra ele, mesmo que a pessoa perca ou vá embora depois.
	 *
	 * @param chamadas  o que se lê quando cada um entra, na ordem em que vêm
	 * @param pagaDesde a partir de qual, contado de 0, a vitória dá XP, Têmpera e Grãos (as de antes já deram)
	 */
	record Seguidas(List<String> chamadas, int pagaDesde) {
		boolean paga(int qual) {
			return qual >= pagaDesde;
		}
	}

	/** O Vigor com que cada galeto do jogador entra (quem não está aqui entra inteiro) e o que ele já comeu nas lutas de antes. */
	Map<UUID, Integer> vigor = Map.of();
	Set<ItemDeRinha> jaComeu = Set.of();
	/** O adversário no mundo (vai para trás do galeto dele) ou o lugar dele, se ele não é uma pessoa. */
	Entity npc;
	Vec3 lugar;
	Consumer<EventosRinha.Resultado> aoTerminar = r -> {};

	// ---- treino com Mestre (Mestres v1.1 + Competência Didática) ----
	/**
	 * O golpe que o Mestre demonstra na primeira oportunidade válida (null fora do treino): golpe de dano precisa acertar o
	 * aprendiz, golpe sem dano direto basta o aprendiz ver. Só é aprendido se o jogador vencer na mesma Rinha.
	 */
	final Golpe golpe;
	Combatente aprendiz;
	boolean demonstrado;

	public Desafio(Tipo tipo, String nome, String curto, List<EquipeTreinador.Guardado> galetos) {
		this(tipo, nome, curto, galetos, null);
	}

	private Desafio(Tipo tipo, String nome, String curto, List<EquipeTreinador.Guardado> galetos, Golpe golpe) {
		this.tipo = tipo;
		this.nome = nome;
		this.curto = curto;
		this.galetos = List.copyOf(galetos);
		this.golpe = golpe;
		this.agrados = tipo.comAgrados();
	}

	/** Treino com um Mestre: ele demonstra {@code golpe} (null = é só um desafio), e o primeiro galeto escolhido é o aprendiz. */
	public static Desafio treino(Textos.Lingua lingua, br.galetocraft.dados.Aprendizado.Mestre mestre, List<EquipeTreinador.Guardado> galetos, Golpe golpe) {
		return new Desafio(Tipo.TREINO, mestre.nome(lingua), mestre.curto(lingua), galetos, golpe);
	}

	/** Frases que abrem a Rinha, antes de o adversário mandar o primeiro galeto. */
	public Desafio falando(String... frases) {
		abertura.addAll(List.of(frases));
		return this;
	}

	/** O que aparece no chat se o jogador perder e se ele deixar a Rinha no meio. */
	public Desafio nofim(String perdeu, String deixou) {
		this.frasePerdeu = perdeu;
		this.fraseDeixou = deixou;
		return this;
	}

	/** O que a Rinha diz quando o último galeto do adversário cai. */
	public Desafio aoVencer(String frase) {
		this.fraseVenceu = frase;
		return this;
	}

	/** Os dois lados lutam neste nível, com cópias (não dá XP nem Têmpera). */
	public Desafio noNivel(int nivel) {
		this.nivelFixo = nivel;
		return semXp().semTempera();
	}

	public Desafio semXp() {
		this.daXp = false;
		return this;
	}

	public Desafio semTempera() {
		this.daTempera = false;
		return this;
	}

	/** Quão bem o adversário joga (sem isto, como um Mestre). */
	public Desafio comandadoPor(Comandante quem) {
		this.comandante = quem;
		return this;
	}

	/** Luta sob este mote (null = nenhum). Quem monta o Desafio já conferiu quem entra e quantos ({@link Mote#barra}). */
	public Desafio comMote(Mote mote, Elemento elemento) {
		this.mote = mote;
		this.elementoDoMote = elemento;
		return this;
	}

	/** Até tantos galetos de cada lado (sem isto, 3). */
	public Desafio comAte(int galetos) {
		return comAte(galetos, galetos);
	}

	/** Até tantos da pessoa contra até tantos dele. */
	public Desafio comAte(int seus, int dele) {
		this.cabem = seus;
		this.cabemDele = dele;
		return this;
	}

	/** Nesta luta vale (ou não) comer e levar marmita e adereço, seja qual for o tipo dela. */
	public Desafio comAgrados(boolean valem) {
		this.agrados = valem;
		return this;
	}

	/** A pessoa luta com estes, que são do adversário. Os dela ficam no feno e não ganham nada. */
	public Desafio emprestando(List<EquipeTreinador.Guardado> galetos) {
		this.emprestados = List.copyOf(galetos);
		return semXp().semTempera();
	}

	/** Além de vencer, é preciso cumprir isto. */
	public Desafio pedindo(Pedido pedido) {
		this.pedido = pedido;
		return this;
	}

	/** O primeiro galeto dele luta como este chefe, e os outros são os ajudantes. Em lutas seguidas, o chefe é o último. */
	public Desafio comChefe(Chefe chefe) {
		this.chefe = chefe;
		return this;
	}

	/** Lutas seguidas: cada galeto entra com o Vigor que sobrou da anterior, e o que já foi comido não se come de novo. */
	public Desafio continuando(EventosRinha.Sobra daUltima) {
		this.vigor = Map.copyOf(daUltima.vigor());
		this.jaComeu = Set.copyOf(daUltima.comidas());
		return this;
	}

	/** Os galetos dele vêm um depois do outro, cada um numa luta ({@link Seguidas}). */
	public Desafio seguidas(List<String> chamadas, int pagaDesde) {
		this.seguidas = new Seguidas(List.copyOf(chamadas), Math.max(0, pagaDesde));
		return comAte(cabem, galetos.size());
	}

	/** O adversário no mundo: vai para trás do galeto dele, de frente para a luta. */
	public Desafio com(Entity adversario) {
		this.npc = adversario;
		this.lugar = adversario.position();
		return this;
	}

	/** Sem pessoa nenhuma: a arena sai na direção deste lugar (o bloco da escada, o espantalho). */
	public Desafio em(Vec3 lugar) {
		this.lugar = lugar;
		return this;
	}

	/** Chamado uma vez quando a Rinha acaba, com o jogador já solto (também se ela for interrompida). */
	public Desafio aoTerminar(Consumer<EventosRinha.Resultado> acao) {
		this.aoTerminar = this.aoTerminar.andThen(acao);
		return this;
	}

	/** É um treino, com golpe para aprender? */
	public boolean ensina() {
		return golpe != null;
	}

	/** O golpe do treino precisa acertar o aprendiz (golpe de dano), ou basta ele ver? */
	boolean ofensivo() {
		return golpe.causaDano() && ("fisico".equals(golpe.categoria()) || "magico".equals(golpe.categoria()));
	}
}
