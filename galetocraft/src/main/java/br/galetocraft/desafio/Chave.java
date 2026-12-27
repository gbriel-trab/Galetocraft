package br.galetocraft.desafio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.rinha.Mote;
import br.galetocraft.vila.Competidores.Competidor;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;

/**
 * A chave de uma Copa: oito vagas, sete lutas. A vaga 0 é de quem joga. As lutas 0 a 3 são as quartas (0×1, 2×3, 4×5 e 6×7), a 4 e a 5 as
 * semifinais (os vencedores de 0 e 1, e os de 2 e 3) e a 6 a final.
 *
 * @param motes   um de cada fase
 * @param venceu  a vaga que venceu cada luta; {@link #FALTA} = ainda não lutaram
 */
public record Chave(List<Vaga> vagas, List<Mote> motes, List<Integer> venceu) {
	public static final int VAGAS = 8, LUTAS = 7, FASES = 3, FALTA = -1;
	/** Como cada fase se chama nos textos. */
	public static final List<String> NOMES = List.of("quartas", "semifinal", "final");
	/** O corpo do espantalho que fica no lugar de quem não está ali. */
	public static final String ESPANTALHO = "copa/copa_0";

	/**
	 * Quem está numa vaga.
	 *
	 * @param cara  {@link Pessoa#cara}; vazia = a gente de sempre, com este corpo
	 * @param amigo quem é a pessoa de verdade de que este Bando é cópia; vazio = alguém das vilas
	 * @param trio  os galetos, sem nível: ele é o de quem luta contra eles
	 */
	public record Vaga(String nome, String cara, int corpo, Optional<UUID> amigo, List<Guardado> trio) {
		static final Codec<Vaga> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("nome", "").forGetter(Vaga::nome),
				Codec.STRING.optionalFieldOf("cara", "").forGetter(Vaga::cara), Codec.INT.optionalFieldOf("corpo", 0).forGetter(Vaga::corpo),
				UUIDUtil.STRING_CODEC.optionalFieldOf("amigo").forGetter(Vaga::amigo), Guardado.CODEC.listOf().optionalFieldOf("trio", List.of()).forGetter(Vaga::trio)).apply(i, Vaga::new));

		static Vaga daVila(Competidor c, Random sorte) {
			return new Vaga(c.pessoa().nome().getString(), c.pessoa().cara(), c.pessoa().corpo(), Optional.empty(), CopaRegras.time(c.galetos(), sorte));
		}

		static Vaga de(UUID quem, String nome, List<Guardado> trio) {
			return new Vaga(nome, ESPANTALHO, 0, Optional.of(quem), trio);
		}

		boolean copia() {
			return amigo.isPresent();
		}

		/** Quem fica atrás dos galetos dela na arena: a própria pessoa ou, no lugar de um amigo, um espantalho com o nome dele. */
		Pessoa pessoa() {
			return new Pessoa(Oficio.MORADOR, corpo, cara, Component.literal(nome));
		}
	}

	private static final Codec<Mote> MOTE = Codec.STRING.xmap(m -> Mote.valueOf(m.toUpperCase(Locale.ROOT)), Mote::id);
	static final Codec<Chave> CODEC = RecordCodecBuilder.<Chave>create(i -> i.group(Vaga.CODEC.listOf().fieldOf("vagas").forGetter(Chave::vagas),
			MOTE.listOf().fieldOf("motes").forGetter(Chave::motes), Codec.INT.listOf().fieldOf("venceu").forGetter(Chave::venceu)).apply(i, Chave::new));

	/** Uma chave nova: quem joga na vaga 0 e os outros sete embaralhados. */
	static Chave nova(Vaga eu, List<Vaga> outros, List<Mote> motes, Random sorte) {
		final List<Vaga> l = new ArrayList<>(outros);
		Collections.shuffle(l, sorte);
		l.addFirst(eu);
		return new Chave(List.copyOf(l), motes, Collections.nCopies(LUTAS, FALTA));
	}

	/** Uma chave guardada por outra versão, ou com um galeto que saiu do jogo, não serve mais. */
	boolean inteira() {
		return vagas.size() == VAGAS && motes.size() == FASES && venceu.size() == LUTAS && venceu.stream().allMatch(v -> v >= FALTA && v < VAGAS)
				&& vagas.subList(1, VAGAS).stream().allMatch(v -> !v.trio().isEmpty() && Ficha.queExistem(v.trio()).size() == v.trio().size());
	}

	// ---------------------------------------------------------------- as lutas

	/** A luta de quem joga em cada fase. */
	public static int minha(int fase) {
		return fase == 0 ? 0 : fase == 1 ? 4 : 6;
	}

	public static int fase(int luta) {
		return luta < 4 ? 0 : luta < 6 ? 1 : 2;
	}

	/** Quem está de cada lado desta luta: duas vagas, ou {@link #FALTA} se ainda não se sabe. */
	public int[] lados(int luta) {
		if (luta < 4)
			return new int[] { 2 * luta, 2 * luta + 1 };
		final int de = luta < 6 ? 2 * (luta - 4) : 4;
		return new int[] { venceu.get(de), venceu.get(de + 1) };
	}

	Chave com(int luta, int vencedor) {
		final List<Integer> l = new ArrayList<>(venceu);
		l.set(luta, vencedor);
		return new Chave(vagas, motes, List.copyOf(l));
	}

	/** Quantas lutas quem joga já venceu nesta Copa: 3 = é o campeão. */
	public int vencidas() {
		return (int) IntStream.range(0, FASES).takeWhile(f -> venceu.get(minha(f)) == 0).count();
	}

	/** Quem joga já caiu? */
	public boolean caiu() {
		return IntStream.range(0, FASES).anyMatch(f -> venceu.get(minha(f)) > 0);
	}

	/** Ainda há luta para quem joga? */
	public boolean viva() {
		return !caiu() && vencidas() < FASES;
	}

	/** Contra quem é a próxima luta dela; {@link #FALTA} = acabou, ou a luta de onde ele sai ainda não terminou. */
	public int adversario() {
		return viva() ? lados(minha(vencidas()))[1] : FALTA;
	}

	/** O campeão, ou {@link #FALTA}. */
	public int campeao() {
		return venceu.get(LUTAS - 1);
	}

	/**
	 * A próxima luta entre dois que não são quem joga; {@link #FALTA} = nenhuma. As da fase dela só se resolvem depois que ela vence a sua; se
	 * ela caiu, a Copa segue até a final.
	 */
	int porConta() {
		return IntStream.range(0, LUTAS).filter(l -> venceu.get(l) == FALTA && (caiu() || fase(l) < vencidas()) && lados(l)[0] != FALTA && lados(l)[1] != FALTA)
				.findFirst().orElse(FALTA);
	}
}
