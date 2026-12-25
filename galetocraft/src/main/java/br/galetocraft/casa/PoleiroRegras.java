package br.galetocraft.casa;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.world.level.Level;

/** As contas do poleiro: vagas, quem cabe numa vara, as horas do dia e quem ganha o lugar mais alto. */
public final class PoleiroRegras {
	private static final long DIA_INTEIRO = 24000;
	/** Quantas varas o poleiro tem. */
	public static final int VARAS = PoleiroBlock.VARAS.size();

	/** Os números de galetocraft_dados/poleiro.json. */
	record Numeros(int vagas, int vagasNoMaximo, int raio, int aparecem, int somem, double largura, double altura, int tarde, int dormir, int amanhecer) {}

	/** O que os moradores fazem agora: passeiam, disputam o lugar mais alto ou dormem. */
	public enum Hora { DIA, TARDE, NOITE }

	static final Numeros N = ler();

	private PoleiroRegras() {}

	private static Numeros ler() {
		try (InputStream in = PoleiroRegras.class.getResourceAsStream("/galetocraft_dados/poleiro.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new Numeros(o.get("vagas_do_comeco").getAsInt(), o.get("vagas_no_maximo").getAsInt(), o.get("raio").getAsInt(),
					o.get("aparecem_a").getAsInt(), o.get("somem_a").getAsInt(), o.get("largura_na_vara").getAsDouble(),
					o.get("altura_na_vara").getAsDouble(), o.get("fim_da_tarde").getAsInt(), o.get("hora_de_dormir").getAsInt(), o.get("amanhecer").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo poleiro.json", e);
		}
	}

	/** Quantos galetos podem morar nos poleiros de quem já abriu tantas vagas (as plumas e os níveis da base). */
	public static int vagas(int abertas) {
		return Math.min(N.vagasNoMaximo(), N.vagas() + abertas);
	}

	public static int vagasNoMaximo() {
		return N.vagasNoMaximo();
	}

	/** Cabe numa vara? Quem é maior dorme no chão. */
	public static boolean cabeNaVara(double largura, double altura) {
		return largura <= N.largura() && altura <= N.altura();
	}

	public static Hora hora(long tempo) {
		final long t = Math.floorMod(tempo, DIA_INTEIRO);
		return t < N.tarde() || t >= N.amanhecer() ? Hora.DIA : t < N.dormir() ? Hora.TARDE : Hora.NOITE;
	}

	/** Que horas são neste mundo. Onde não há dia nem noite, é sempre dia. */
	public static Hora hora(Level mundo) {
		return mundo.dimensionType().hasFixedTime() ? Hora.DIA : hora(mundo.getDayTime());
	}

	/** Ainda dá tempo de disputar com calma antes de dormir? Quem chega depois só se ajeita. */
	static boolean daTempoDeDisputar(long tempo) {
		return hora(tempo) == Hora.TARDE && Math.floorMod(tempo, DIA_INTEIRO) < N.dormir() - 700;
	}

	/**
	 * Quem dorme em cada vara nesta noite, da mais alta para a mais baixa. O lugar mais alto roda entre todos os que cabem:
	 * o vencedor de hoje não é o de ontem (a não ser que more sozinho).
	 *
	 * @param varas quantas varas estão livres
	 */
	public static List<UUID> naVara(Collection<UUID> cabem, long dia, int varas) {
		final List<UUID> fila = new ArrayList<>(cabem);
		if (fila.isEmpty() || varas <= 0)
			return List.of();
		Collections.sort(fila);
		final UUID vencedor = fila.remove((int) Math.floorMod(dia, (long) fila.size()));
		Collections.shuffle(fila, new Random(dia));
		fila.add(0, vencedor);
		return List.copyOf(fila.subList(0, Math.min(varas, fila.size())));
	}

	static long dia(long tempo) {
		return Math.floorDiv(tempo, DIA_INTEIRO);
	}
}
