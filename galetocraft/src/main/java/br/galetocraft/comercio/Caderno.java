package br.galetocraft.comercio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;

/**
 * O caderno que os comerciantes têm de cada jogador: os dias de freguês em cada loja, o que já foi comprado e vendido hoje, as
 * histórias contadas, as notícias com lugar no mapa e as falas que ele já ouviu hoje. Só o servidor lê.
 */
final class Caderno {
	/** Uma loja no caderno. O que é do dia zera sozinho quando o dia vira. */
	static final class Conta {
		private static final Codec<Conta> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("dias", 0).forGetter(c -> c.dias),
				Codec.LONG.optionalFieldOf("negocio", -1L).forGetter(c -> c.negocio),
				Codec.LONG.optionalFieldOf("visita", -1L).forGetter(c -> c.visita),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("comprou", Map.of()).forGetter(c -> c.comprou),
				Codec.INT.optionalFieldOf("recebeu", 0).forGetter(c -> c.recebeu)).apply(i, Conta::new));

		/** Em quantos dias diferentes houve negócio, o último deles e o último em que ele passou por aqui. */
		private int dias;
		private long negocio, visita;
		/** Hoje: quantas porções de cada coisa e quantos Grãos esta loja já pagou. */
		private final Map<String, Integer> comprou;
		private int recebeu;

		private Conta(int dias, long negocio, long visita, Map<String, Integer> comprou, int recebeu) {
			this.dias = dias;
			this.negocio = negocio;
			this.visita = visita;
			this.comprou = new HashMap<>(comprou);
			this.recebeu = recebeu;
		}

		Conta() {
			this(0, -1, -1, Map.of(), 0);
		}

		int dias() {
			return dias;
		}

		/** Passou na loja hoje. Devolve há quantos dias não vinha (0 = já veio hoje; −1 = primeira vez). */
		long visitar(long dia) {
			final long longe = visita < 0 ? -1 : dia - visita;
			if (dia != visita) {
				visita = dia;
				comprou.clear();
				recebeu = 0;
			}
			return longe;
		}

		int comprou(String id) {
			return comprou.getOrDefault(id, 0);
		}

		int recebeu() {
			return recebeu;
		}

		void levou(String id) {
			comprou.merge(id, 1, Integer::sum);
		}

		void vendeu(int graos) {
			recebeu += graos;
		}

		/** Houve negócio hoje. Devolve se este dia é novo na conta de freguês. */
		boolean carimbar(long dia) {
			if (dia == negocio)
				return false;
			negocio = dia;
			dias++;
			return true;
		}
	}

	/** Uma vila de que alguém falou e a que ele ainda não foi. */
	record Ouvida(GlobalPos onde, Component nome) {
		private static final Codec<Ouvida> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("onde").forGetter(Ouvida::onde),
				ComponentSerialization.CODEC.fieldOf("nome").forGetter(Ouvida::nome)).apply(i, Ouvida::new));
	}

	private static final Codec<Caderno> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.optionalFieldOf("boas_vindas", false).forGetter(c -> c.boasVindas),
			Codec.BOOL.optionalFieldOf("primeira_vila", false).forGetter(c -> c.primeiraVila),
			Codec.unboundedMap(Codec.STRING, Conta.CODEC).optionalFieldOf("lojas", Map.of()).forGetter(c -> c.lojas),
			Codec.STRING.listOf().optionalFieldOf("historias", List.of()).forGetter(c -> List.copyOf(c.historias)),
			Ouvida.CODEC.listOf().optionalFieldOf("vilas", List.of()).forGetter(c -> c.vilas),
			Codec.LONG.optionalFieldOf("dia", -1L).forGetter(c -> c.dia),
			Codec.INT.optionalFieldOf("noticias", 0).forGetter(c -> c.noticias),
			Codec.BOOL.optionalFieldOf("bencao", false).forGetter(c -> c.bencao),
			Codec.STRING.listOf().optionalFieldOf("falas", List.of()).forGetter(c -> List.copyOf(c.falas))).apply(i, Caderno::new));

	private static final AttachmentType<Caderno> TIPO = AttachmentRegistry.create(GaletocraftMod.id("caderno_da_feira"),
			b -> b.persistent(CODEC).initializer(Caderno::new).copyOnDeath());

	/** Já ganhou os Grãos de boas-vindas. */
	boolean boasVindas;
	/** Já ouviu para que lado fica a primeira vila dele. */
	boolean primeiraVila;
	private final Map<String, Conta> lojas;
	/** As espécies cuja história o cordelista já ouviu. */
	final Set<String> historias;
	final List<Ouvida> vilas;
	private long dia;
	/** Hoje: quantas notícias ouviu, se já recebeu a bênção e o que já lhe disseram. */
	int noticias;
	boolean bencao;
	final Set<String> falas;

	private Caderno(boolean boasVindas, boolean primeiraVila, Map<String, Conta> lojas, List<String> historias, List<Ouvida> vilas, long dia, int noticias, boolean bencao, List<String> falas) {
		this.boasVindas = boasVindas;
		this.primeiraVila = primeiraVila;
		this.lojas = new HashMap<>(lojas);
		this.historias = new HashSet<>(historias);
		this.vilas = new ArrayList<>(vilas);
		this.dia = dia;
		this.noticias = noticias;
		this.bencao = bencao;
		this.falas = new HashSet<>(falas);
	}

	Caderno() {
		this(false, false, Map.of(), List.of(), List.of(), -1, 0, false, List.of());
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Caderno da feira: {}", TIPO);
	}

	static void esquecer(ServerPlayer jogador) {
		jogador.removeAttached(TIPO);
	}

	/** O caderno deste jogador, já na página de hoje. */
	static Caderno de(ServerPlayer jogador, long hoje) {
		final Caderno c = jogador.getAttachedOrCreate(TIPO);
		if (c.dia != hoje) {
			c.dia = hoje;
			c.noticias = 0;
			c.bencao = false;
			c.falas.clear();
		}
		return c;
	}

	Conta loja(String chave) {
		return lojas.computeIfAbsent(chave, k -> new Conta());
	}
}
