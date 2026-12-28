package br.galetocraft.ninho;

import java.util.Optional;
import java.util.UUID;

import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;

/**
 * Um ovo de uma pessoa. Ele é dela, e não do ninho: se o ninho some, o ovo fica guardado e espera outro, com o tempo parado.
 *
 * @param id      a identidade de quem vai sair dele
 * @param especie quem vai sair dele
 * @param mae     como ela era quando pôs o ovo: o que for feito dela depois não muda o ovo
 * @param onde    o ninho em que ele está (vazio = guardado)
 * @param falta   quanto falta com o ninho frio, em ticks; vale enquanto ele está guardado
 * @param pronto  em que tick do mundo ele fica pronto, no ritmo de agora
 * @param quente  há fogo perto do ninho
 * @param avisado a pessoa já sabe que ele está pronto
 * @param escolha a quem ele puxou e quem ensina o primeiro golpe
 */
public record Ovo(UUID id, String especie, Guardado mae, Guardado pai, Optional<GlobalPos> onde, long falta, long pronto, boolean quente, boolean avisado, Escolha escolha) {
	/**
	 * @param puxou    o atributo que vem certo de um dos pais ({@code Atributo#ordinal}), ou −1
	 * @param daMae    ele vem da mãe, e não do pai
	 * @param golpe    o golpe que alguém ensina a ele antes de nascer, ou ""
	 * @param quem     a {@link Assinatura} de quem ensina
	 * @param professor a identidade de quem ensina, para a tela o mostrar e ele cantar no nascimento
	 */
	public record Escolha(int puxou, boolean daMae, String golpe, String quem, Optional<UUID> professor) {
		static final Escolha NENHUMA = new Escolha(-1, false, "", "", Optional.empty());
		static final Codec<Escolha> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("puxou", -1).forGetter(Escolha::puxou),
				Codec.BOOL.optionalFieldOf("da_mae", false).forGetter(Escolha::daMae),
				Codec.STRING.optionalFieldOf("golpe", "").forGetter(Escolha::golpe),
				Codec.STRING.optionalFieldOf("quem", "").forGetter(Escolha::quem),
				UUIDUtil.CODEC.optionalFieldOf("professor").forGetter(Escolha::professor))
				.apply(i, Escolha::new));
	}

	public static final Codec<Ovo> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Ovo::id),
			Codec.STRING.fieldOf("especie").forGetter(Ovo::especie),
			Guardado.CODEC.fieldOf("mae").forGetter(Ovo::mae),
			Guardado.CODEC.fieldOf("pai").forGetter(Ovo::pai),
			GlobalPos.CODEC.optionalFieldOf("onde").forGetter(Ovo::onde),
			Codec.LONG.optionalFieldOf("falta", 0L).forGetter(Ovo::falta),
			Codec.LONG.optionalFieldOf("pronto", 0L).forGetter(Ovo::pronto),
			Codec.BOOL.optionalFieldOf("quente", false).forGetter(Ovo::quente),
			Codec.BOOL.optionalFieldOf("avisado", false).forGetter(Ovo::avisado),
			Escolha.CODEC.optionalFieldOf("escolha", Escolha.NENHUMA).forGetter(Ovo::escolha))
			.apply(i, Ovo::new));

	/** Um ovo novo deste casal, ainda fora do ninho. */
	static Ovo de(Guardado mae, Guardado pai) {
		final var d = DadosGaletocraft.get();
		final var nasce = NinhoRegras.nasce(d.especie(mae.especie()), d.especie(pai.especie()));
		return new Ovo(UUID.randomUUID(), nasce.id(), retrato(mae), retrato(pai), Optional.empty(), NinhoRegras.demora(nasce), 0, false, false, Escolha.NENHUMA);
	}

	/** O mesmo, a que faltam estes ticks. */
	Ovo faltando(long ticks) {
		return new Ovo(id, especie, mae, pai, onde, ticks, pronto, quente, avisado, escolha);
	}

	private static Guardado retrato(Guardado g) {
		return new Guardado(g.id(), g.especie(), g.individuo().copia(), g.memoria()).comLinhagem(g.linhagem());
	}

	// ---------------------------------------------------------------- o tempo

	/** Posto neste ninho agora. */
	Ovo noNinho(GlobalPos ninho, long agora, boolean calor) {
		return new Ovo(id, especie, mae, pai, Optional.of(ninho), falta, agora + NinhoRegras.comCalor(falta, calor), calor, avisado, escolha);
	}

	/** O ninho sumiu: guardado, com o tempo parado. */
	Ovo semNinho(long agora) {
		return new Ovo(id, especie, mae, pai, Optional.empty(), falta(agora), 0, false, avisado, escolha);
	}

	/** Acenderam ou apagaram o fogo ao lado do ninho: o que falta passa a correr noutro ritmo. */
	Ovo comCalor(long agora, boolean calor) {
		return calor == quente || pronto(agora) ? this
				: new Ovo(id, especie, mae, pai, onde, falta, agora + NinhoRegras.comCalor(falta(agora), calor), calor, avisado, escolha);
	}

	Ovo comAviso() {
		return new Ovo(id, especie, mae, pai, onde, falta, pronto, quente, true, escolha);
	}

	/** Para as cenas de teste: fica pronto daqui a estes ticks. */
	public Ovo prontoEm(long tick) {
		return new Ovo(id, especie, mae, pai, onde, falta, tick, quente, avisado, escolha);
	}

	/** Quantos ticks faltam com o ninho frio. */
	private long falta(long agora) {
		return onde.isEmpty() ? falta : NinhoRegras.semCalor(Math.max(0, pronto - agora), quente);
	}

	/** Quantos ticks faltam no ritmo de agora. */
	public long restam(long agora) {
		return onde.isEmpty() ? falta : Math.max(0, pronto - agora);
	}

	/** Já pode abrir: está num ninho e o tempo dele passou. */
	public boolean pronto(long agora) {
		return onde.isPresent() && agora >= pronto;
	}

	// ---------------------------------------------------------------- a escolha

	Ovo puxando(int atributo, boolean aMae) {
		return com(new Escolha(atributo, aMae, golpe(), quemEnsina(), escolha.professor()));
	}

	/** Este galeto ensina este golpe antes de ele nascer (golpe vazio = ninguém ensina). */
	Ovo aprendendo(Guardado professor, String qual) {
		return com(qual.isEmpty() ? new Escolha(puxou(), daMae(), "", "", Optional.empty())
				: new Escolha(puxou(), daMae(), qual, Assinatura.de(professor), Optional.of(professor.id())));
	}

	private Ovo com(Escolha nova) {
		return new Ovo(id, especie, mae, pai, onde, falta, pronto, quente, avisado, nova);
	}

	public int puxou() {
		return escolha.puxou();
	}

	public boolean daMae() {
		return escolha.daMae();
	}

	public String golpe() {
		return escolha.golpe();
	}

	public String quemEnsina() {
		return escolha.quem();
	}

	/** Quem ensina não é a mãe nem o pai: é o padrinho. */
	public boolean padrinho() {
		return escolha.professor().filter(p -> !p.equals(mae.id()) && !p.equals(pai.id())).isPresent();
	}
}
