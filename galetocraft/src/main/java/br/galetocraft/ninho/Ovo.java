package br.galetocraft.ninho;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Linhagem.Puxou;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;

/**
 * Um ovo de uma pessoa. Ele é dela, e não do ninho: se o ninho some, o ovo fica guardado e espera outro, com o tempo parado.
 * Tirado do ninho, vira um item ({@link OvoItem}) que se dá a quem quiser.
 *
 * @param id       a identidade de quem vai sair dele; dela saem também o sexo, a pena dourada e as duas gemas ({@link Segredo})
 * @param especie  quem vai sair dele
 * @param mae      como ela era quando pôs o ovo: o que for feito dela depois não muda o ovo. Vazio = achado no mato, sem pais
 * @param anilha   a que a mãe ou o pai estava usando
 * @param origem   de onde ele veio, como em {@link Linhagem#origem}
 * @param presente quem o deu de presente, ou ""
 */
public record Ovo(UUID id, String especie, Optional<Guardado> mae, Optional<Guardado> pai, Tempo tempo, Escolha escolha, Anilha.Posta anilha, String origem, String presente) {
	/**
	 * Em que ponto do choco ele está.
	 *
	 * @param onde    o ninho em que ele está (vazio = guardado)
	 * @param falta   quanto falta com o ninho frio, em ticks; vale enquanto ele está guardado
	 * @param pronto  em que tick do mundo ele fica pronto, no ritmo de agora
	 * @param quente  há fogo perto do ninho
	 * @param avisado a pessoa já sabe que ele está pronto
	 * @param bolsa   já ganhou uma Bolsa de Água Quente: só cabe uma em cada ovo
	 */
	public record Tempo(Optional<GlobalPos> onde, long falta, long pronto, boolean quente, boolean avisado, boolean bolsa) {
		static final MapCodec<Tempo> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				GlobalPos.CODEC.optionalFieldOf("onde").forGetter(Tempo::onde),
				Codec.LONG.optionalFieldOf("falta", 0L).forGetter(Tempo::falta),
				Codec.LONG.optionalFieldOf("pronto", 0L).forGetter(Tempo::pronto),
				Codec.BOOL.optionalFieldOf("quente", false).forGetter(Tempo::quente),
				Codec.BOOL.optionalFieldOf("avisado", false).forGetter(Tempo::avisado),
				Codec.BOOL.optionalFieldOf("bolsa", false).forGetter(Tempo::bolsa))
				.apply(i, Tempo::new));
	}

	/**
	 * O que a pessoa decide com o ovo no ninho.
	 *
	 * @param puxou        o atributo que vem certo de um dos pais ({@code Atributo#ordinal}), ou −1
	 * @param daMae        ele vem da mãe, e não do pai
	 * @param daAnilha     o segundo atributo certo, de quem usa a {@link Anilha}, ou −1
	 * @param golpe        o golpe que alguém ensina a ele antes de nascer, ou ""
	 * @param quem         a {@link Assinatura} de quem ensina
	 * @param professor    a identidade de quem ensina, para a tela o mostrar e ele cantar no nascimento
	 * @param familiaDoPai entre duas famílias, a do pai
	 */
	public record Escolha(int puxou, boolean daMae, int daAnilha, String golpe, String quem, Optional<UUID> professor, boolean familiaDoPai) {
		static final Escolha NENHUMA = new Escolha(-1, false, -1, "", "", Optional.empty(), false);
		static final Codec<Escolha> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("puxou", -1).forGetter(Escolha::puxou),
				Codec.BOOL.optionalFieldOf("da_mae", false).forGetter(Escolha::daMae),
				Codec.INT.optionalFieldOf("da_anilha", -1).forGetter(Escolha::daAnilha),
				Codec.STRING.optionalFieldOf("golpe", "").forGetter(Escolha::golpe),
				Codec.STRING.optionalFieldOf("quem", "").forGetter(Escolha::quem),
				UUIDUtil.CODEC.optionalFieldOf("professor").forGetter(Escolha::professor),
				Codec.BOOL.optionalFieldOf("familia_do_pai", false).forGetter(Escolha::familiaDoPai))
				.apply(i, Escolha::new));

		private Escolha certos(int um, boolean aMae, int daAnilha) {
			return new Escolha(um, aMae, daAnilha, golpe, quem, professor, familiaDoPai);
		}
	}

	public static final Codec<Ovo> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Ovo::id),
			Codec.STRING.fieldOf("especie").forGetter(Ovo::especie),
			Guardado.CODEC.optionalFieldOf("mae").forGetter(Ovo::mae),
			Guardado.CODEC.optionalFieldOf("pai").forGetter(Ovo::pai),
			Tempo.CODEC.forGetter(Ovo::tempo),
			Escolha.CODEC.optionalFieldOf("escolha", Escolha.NENHUMA).forGetter(Ovo::escolha),
			Codec.STRING.optionalFieldOf("anilha", "").forGetter(o -> o.anilha.qual()),
			Codec.BOOL.optionalFieldOf("anilha_na_mae", false).forGetter(o -> o.anilha.naMae()),
			Codec.STRING.optionalFieldOf("origem", "").forGetter(Ovo::origem),
			Codec.STRING.optionalFieldOf("presente", "").forGetter(Ovo::presente))
			.apply(i, (id, especie, mae, pai, tempo, escolha, anilha, naMae, origem, presente) -> new Ovo(id, especie, mae, pai, tempo, escolha,
					anilha.isEmpty() ? Anilha.Posta.NENHUMA : new Anilha.Posta(anilha, naMae), origem, presente)));

	/** Um ovo novo deste casal, ainda fora do ninho. */
	public static Ovo de(Guardado mae, Guardado pai, Anilha.Posta anilha, String origem) {
		final var d = DadosGaletocraft.get();
		final Especie nasce = NinhoRegras.nasce(d.especie(mae.especie()), d.especie(pai.especie()));
		return novo(nasce, Optional.of(retrato(mae)), Optional.of(retrato(pai)), anilha, origem);
	}

	static Ovo de(Guardado mae, Guardado pai) {
		return de(mae, pai, Anilha.Posta.NENHUMA, "");
	}

	/** Um ovo sem pai nem mãe, achado no ninho do mato deste bioma. */
	public static Ovo achado(Especie especie, String bioma) {
		return novo(DadosGaletocraft.get().primeiraFormaDe(especie), Optional.empty(), Optional.empty(), Anilha.Posta.NENHUMA, Linhagem.ACHADO + "|" + bioma);
	}

	private static Ovo novo(Especie especie, Optional<Guardado> mae, Optional<Guardado> pai, Anilha.Posta anilha, String origem) {
		return new Ovo(UUID.randomUUID(), especie.id(), mae, pai, guardado(NinhoRegras.demora(especie), false, false), Escolha.NENHUMA, anilha, origem, "");
	}

	private static Guardado retrato(Guardado g) {
		return new Guardado(g.id(), g.especie(), g.individuo().copia(), g.memoria()).comLinhagem(g.linhagem());
	}

	private Ovo com(Tempo novo) {
		return new Ovo(id, especie, mae, pai, novo, escolha, anilha, origem, presente);
	}

	private Ovo com(Escolha nova) {
		return nova.equals(escolha) ? this : new Ovo(id, especie, mae, pai, tempo, nova, anilha, origem, presente);
	}

	// ---------------------------------------------------------------- os pais

	/** Achado no mato: ninguém sabe de quem ele é filho. */
	public boolean semPais() {
		return mae.isEmpty() || pai.isEmpty();
	}

	private boolean ehPai(UUID quem) {
		return mae.filter(m -> m.id().equals(quem)).isPresent() || pai.filter(p -> p.id().equals(quem)).isPresent();
	}

	Ovo comPais(UnaryOperator<Guardado> mudanca) {
		return new Ovo(id, especie, mae.map(mudanca), pai.map(mudanca), tempo, escolha, anilha, origem, presente);
	}

	// ---------------------------------------------------------------- na mão

	/** Tirado do ninho para levar: o tempo para, e o que se tinha escolhido fica para quem o puser noutro. */
	Ovo naMao(long agora) {
		return new Ovo(id, especie, mae, pai, guardado(falta(agora), tempo.avisado, tempo.bolsa), Escolha.NENHUMA, anilha, origem, presente);
	}

	/** Um igual, com outra identidade. */
	Ovo outro() {
		return new Ovo(UUID.randomUUID(), especie, mae, pai, tempo, escolha, anilha, origem, presente);
	}

	/** Quem o pôs no ninho ganhou-o desta pessoa. Vale o primeiro presente. */
	Ovo dadoPor(String nome) {
		return presente.isEmpty() ? new Ovo(id, especie, mae, pai, tempo, escolha, anilha, origem, nome) : this;
	}

	// ---------------------------------------------------------------- o tempo

	private static Tempo guardado(long falta, boolean avisado, boolean bolsa) {
		return new Tempo(Optional.empty(), falta, 0, false, avisado, bolsa);
	}

	/** O mesmo, a que faltam estes ticks. */
	Ovo faltando(long ticks) {
		return com(guardado(ticks, tempo.avisado, tempo.bolsa));
	}

	/** Posto neste ninho agora. */
	Ovo noNinho(GlobalPos ninho, long agora, boolean calor) {
		return com(new Tempo(Optional.of(ninho), tempo.falta, agora + NinhoRegras.comCalor(tempo.falta, calor), calor, tempo.avisado, tempo.bolsa));
	}

	/** O ninho sumiu: guardado, com o tempo parado. */
	Ovo semNinho(long agora) {
		return com(guardado(falta(agora), tempo.avisado, tempo.bolsa));
	}

	/** Acenderam ou apagaram o fogo ao lado do ninho: o que falta passa a correr noutro ritmo. */
	Ovo comCalor(long agora, boolean calor) {
		return calor == quente() || pronto(agora) ? this
				: com(new Tempo(tempo.onde, tempo.falta, agora + NinhoRegras.comCalor(falta(agora), calor), calor, tempo.avisado, tempo.bolsa));
	}

	Ovo comAviso() {
		return com(new Tempo(tempo.onde, tempo.falta, tempo.pronto, tempo.quente, true, tempo.bolsa));
	}

	/** Ganhou uma Bolsa de Água Quente: o que falta cai pela metade. */
	Ovo comBolsa(long agora) {
		return com(new Tempo(tempo.onde, tempo.falta, agora + Math.ceilDiv(tempo.pronto - agora, 2L), tempo.quente, tempo.avisado, true));
	}

	/** Fica pronto tantos ticks mais cedo. */
	Ovo adiantado(long ticks, long agora) {
		return com(new Tempo(tempo.onde, tempo.falta, Math.max(agora, tempo.pronto - ticks), tempo.quente, tempo.avisado, tempo.bolsa));
	}

	boolean temBolsa() {
		return tempo.bolsa;
	}

	/** Para as cenas de teste: fica pronto daqui a estes ticks. */
	public Ovo prontoEm(long tick) {
		return com(new Tempo(tempo.onde, tempo.falta, tick, tempo.quente, tempo.avisado, tempo.bolsa));
	}

	/** Quantos ticks faltam com o ninho frio. */
	public long falta(long agora) {
		return tempo.onde.isEmpty() ? tempo.falta : NinhoRegras.semCalor(Math.max(0, tempo.pronto - agora), tempo.quente);
	}

	/** Quantos ticks faltam no ritmo de agora. */
	public long restam(long agora) {
		return tempo.onde.isEmpty() ? tempo.falta : Math.max(0, tempo.pronto - agora);
	}

	/** Já pode abrir: está num ninho e o tempo dele passou. */
	public boolean pronto(long agora) {
		return tempo.onde.isPresent() && agora >= tempo.pronto;
	}

	/** Já dá para ver alguma coisa dentro dele contra a luz: passou da metade do choco. */
	public boolean transparece(long agora) {
		return falta(agora) * 2 <= NinhoRegras.demora(DadosGaletocraft.get().especie(especie));
	}

	public Optional<GlobalPos> onde() {
		return tempo.onde;
	}

	public long pronto() {
		return tempo.pronto;
	}

	public boolean quente() {
		return tempo.quente;
	}

	public boolean avisado() {
		return tempo.avisado;
	}

	// ---------------------------------------------------------------- a escolha

	/**
	 * Tocaram neste atributo de um dos pais. Sem anilha, é ele que vem certo. Com ela, são dois: um de quem a usa e outro de quem a
	 * pessoa quiser; tocar de novo num dos dois o tira.
	 */
	Ovo puxando(int atributo, boolean aMae) {
		final Escolha e = escolha;
		final boolean oMesmo = e.puxou == atributo && e.daMae == aMae;
		if (!anilha.tem())
			return com(e.certos(atributo, aMae, -1));
		if (oMesmo)
			return com(e.certos(-1, false, e.daAnilha));
		if (aMae != anilha.naMae()) // do lado sem anilha só pode vir um, e o mesmo atributo não vem dos dois
			return com(e.certos(atributo, aMae, e.daAnilha == atributo ? -1 : e.daAnilha));
		if (e.daAnilha == atributo)
			return com(e.certos(e.puxou, e.daMae, -1));
		final boolean troca = e.puxou == atributo;
		if (e.daAnilha < 0 || e.puxou >= 0 && !troca)
			return com(e.certos(troca ? -1 : e.puxou, !troca && e.daMae, atributo));
		return com(e.certos(atributo, aMae, e.daAnilha));
	}

	/** Os atributos que já se sabe que vêm certos. */
	public List<Puxou> certos() {
		final List<Puxou> l = new ArrayList<>(2);
		if (escolha.puxou >= 0)
			l.add(new Puxou(escolha.puxou, escolha.daMae));
		if (escolha.daAnilha >= 0)
			l.add(new Puxou(escolha.daAnilha, anilha.naMae()));
		return l;
	}

	public boolean vemCerto(Atributo a, boolean daMae) {
		return certos().contains(new Puxou(a.ordinal(), daMae));
	}

	/** Quantos atributos ainda falta escolher. */
	public int faltaEscolher() {
		return semPais() ? 0 : (anilha.tem() ? 2 : 1) - certos().size();
	}

	/** Este galeto ensina este golpe antes de ele nascer (golpe vazio = ninguém ensina). */
	Ovo aprendendo(Guardado professor, String qual) {
		final boolean nada = qual.isEmpty();
		return com(new Escolha(escolha.puxou, escolha.daMae, escolha.daAnilha, qual, nada ? "" : Assinatura.de(professor), nada ? Optional.empty() : Optional.of(professor.id()),
				escolha.familiaDoPai));
	}

	public String golpe() {
		return escolha.golpe;
	}

	public String quemEnsina() {
		return escolha.quem;
	}

	/** Quem ensina não é a mãe nem o pai: é o padrinho. */
	public boolean padrinho() {
		return escolha.professor.filter(p -> !ehPai(p)).isPresent();
	}

	// ---------------------------------------------------------------- a família

	private static Familia familia(Optional<Guardado> quem) {
		return quem.map(g -> g.linhagem().familia()).orElse(Familia.NENHUMA);
	}

	public Familia familiaDaMae() {
		return familia(mae);
	}

	public Familia familiaDoPai() {
		return familia(pai);
	}

	/** A mãe e o pai são de famílias diferentes: a pessoa escolhe qual ele leva. */
	public boolean duasFamilias() {
		return familiaDaMae().tem() && familiaDoPai().tem() && !familiaDaMae().equals(familiaDoPai());
	}

	Ovo daFamilia(boolean doPai) {
		return com(new Escolha(escolha.puxou, escolha.daMae, escolha.daAnilha, escolha.golpe, escolha.quem, escolha.professor, doPai));
	}

	/** Com que família ele nasce. */
	public Familia familia() {
		return !familiaDaMae().tem() || duasFamilias() && escolha.familiaDoPai ? familiaDoPai() : familiaDaMae();
	}
}
