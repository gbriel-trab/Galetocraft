package br.galetocraft.meta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.meta.MetaDaCartela.Quem;
import br.galetocraft.meta.MetaDaCartela.Tipo;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * A cartela do terreiro de um jogador: nove metas, três por três, e quais já têm o carimbo. Três em linha fecham a cartela, e
 * outra entra no lugar ({@link Cartelas}). Não tem prazo.
 *
 * @param metas    os ids das nove, da esquerda para a direita e de cima para baixo
 * @param feitas   um bit para cada casa carimbada
 * @param fechadas quantas cartelas ele já fechou
 */
public record Cartela(List<String> metas, int feitas, int fechadas) {
	public static final int LADO = 3, CASAS = LADO * LADO;
	/** As oito linhas, com um bit para cada casa: três deitadas, três em pé e duas de atravessado. */
	public static final List<Integer> LINHAS = List.of(0b000_000_111, 0b000_111_000, 0b111_000_000, 0b001_001_001, 0b010_010_010, 0b100_100_100, 0b100_010_001, 0b001_010_100);
	/** Quantas linhas, pelo menos, são só de metas fáceis. */
	static final int LINHAS_FACEIS = 3;

	static final Cartela NENHUMA = new Cartela(List.of(), 0, 0);

	public static final Codec<Cartela> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("metas", List.of()).forGetter(Cartela::metas),
			Codec.INT.optionalFieldOf("feitas", 0).forGetter(Cartela::feitas),
			Codec.INT.optionalFieldOf("fechadas", 0).forGetter(Cartela::fechadas)).apply(i, Cartela::new));

	public static final AttachmentType<Cartela> TIPO = AttachmentRegistry.create(GaletocraftMod.id("cartela"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	/** A cartela deste jogador (vazia se ele ainda não recebeu nenhuma). */
	public static Cartela de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, NENHUMA);
	}

	/** Dá para jogar com ela? A de uma versão com outras metas não serve mais. */
	public boolean vale() {
		return metas.size() == CASAS && new HashSet<>(metas).size() == CASAS && metas.stream().allMatch(m -> MetaDaCartela.de(m) != null);
	}

	public MetaDaCartela meta(int casa) {
		return MetaDaCartela.de(metas.get(casa));
	}

	public boolean feita(int casa) {
		return (feitas >> casa & 1) == 1;
	}

	/** Três em linha? */
	public boolean fechou() {
		return LINHAS.stream().anyMatch(l -> (feitas & l) == l);
	}

	/** A linha em que falta menos, ou 0 se não há nenhum carimbo. Entre iguais, a que tem mais do que falta fácil. */
	public int maisPerto() {
		int melhor = 0, nota = 0;
		for (int l : LINHAS) {
			int n = 0;
			for (int casa = 0; casa < CASAS; casa++)
				if ((l >> casa & 1) == 1)
					n += feita(casa) ? 10 : meta(casa).tipo.facil() ? 1 : 0;
			if (n > nota && (feitas & l) != 0) {
				nota = n;
				melhor = l;
			}
		}
		return melhor;
	}

	/** A mesma cartela com estas metas carimbadas (as que ela não tem não mudam nada). */
	Cartela carimbar(Collection<MetaDaCartela> cumpridas) {
		int novas = feitas;
		for (MetaDaCartela m : cumpridas) {
			final int casa = metas.indexOf(m.id());
			if (casa >= 0)
				novas |= 1 << casa;
		}
		return novas == feitas ? this : new Cartela(metas, novas, fechadas);
	}

	// ---------------------------------------------------------------- a próxima

	static final int EMBARALHA = 5000;

	/**
	 * Uma cartela nova, só com metas que este jogador consegue cumprir. Seis são fáceis, sempre há a de um elemento e pelo menos
	 * três linhas são só de fáceis. Das que saem sozinhas numa vitória comum vêm poucas, cada uma na sua linha: com muitas, uma
	 * luta só fechava a cartela e a XP dela virava parte de toda vitória.
	 */
	static Cartela nova(Quem quem, int fechadas, Random rnd) {
		final List<MetaDaCartela> cabem = new ArrayList<>(Arrays.stream(MetaDaCartela.values()).filter(m -> m.cabe(quem)).toList());
		Collections.shuffle(cabem, rnd);
		final List<MetaDaCartela> nove = new ArrayList<>();
		juntar(nove, cabem.stream().filter(m -> m.tipo == Tipo.DE_PROPOSITO).toList(), CartelaRegras.N.faceis() - CartelaRegras.N.sozinhas());
		juntar(nove, cabem.stream().filter(m -> m.tipo == Tipo.DE_PASSAGEM).toList(), CartelaRegras.N.faceis());
		juntar(nove, cabem.stream().filter(MetaDaCartela::elemento).toList(), Math.min(CASAS, nove.size() + 1));
		juntar(nove, cabem.stream().filter(m -> !m.tipo.facil()).toList(), CASAS);
		// boa sempre aparece nas primeiras tentativas; o limite é só para o servidor nunca ficar embaralhando para sempre
		int vezes = 0;
		do
			Collections.shuffle(nove, rnd);
		while (!boa(nove) && ++vezes < EMBARALHA);
		return new Cartela(nove.stream().map(MetaDaCartela::id).toList(), 0, fechadas);
	}

	/** Completa a lista até {@code quantas}, sem repetir. */
	private static void juntar(List<MetaDaCartela> nove, List<MetaDaCartela> de, int quantas) {
		de.stream().filter(m -> !nove.contains(m)).limit(Math.max(0, quantas - nove.size())).toList().forEach(nove::add);
	}

	static boolean boa(List<MetaDaCartela> nove) {
		// quem está começando só tem duas de propósito, e aí duas das outras dividem uma linha
		final int naLinha = nove.stream().filter(m -> m.tipo == Tipo.DE_PASSAGEM).count() <= 2 ? 1 : 2;
		int faceis = 0;
		for (int l : LINHAS) {
			final List<Tipo> tipos = new ArrayList<>();
			for (int casa = 0; casa < CASAS; casa++)
				if ((l >> casa & 1) == 1)
					tipos.add(nove.get(casa).tipo);
			if (tipos.stream().filter(t -> t == Tipo.DE_PASSAGEM).count() > naLinha)
				return false;
			if (tipos.stream().allMatch(Tipo::facil))
				faceis++;
		}
		return faceis >= LINHAS_FACEIS;
	}
}
