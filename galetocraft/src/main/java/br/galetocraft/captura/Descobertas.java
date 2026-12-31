package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.VarInt;
import net.minecraft.network.VarLong;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * O que o jogador já descobriu no Galetário (pedido do dono, 21/11): só se sabe o que foi visto.
 * <ul>
 * <li><b>Encontro</b> (Rinha com um indomado): aparência, nome e elementos, e cada golpe que ele usou.</li>
 * <li><b>Captura</b>: tudo da espécie (ficha, passiva, peso, ala) e os golpes que aquele galeto já sabe (os de
 * nível até o nível dele, com o nível).</li>
 * <li><b>Subir de nível</b> um galeto do bando revela os golpes de nível que ele aprende.</li>
 * <li><b>Mestres Elementais</b> revelam o que a espécie aprende em treino ({@link #aprenderComMestre}); até lá, esses
 * golpes aparecem como "????".</li>
 * </ul>
 * Fica salvo no jogador (continua ao morrer) e é enviado só para ele.
 *
 * @param pistas espécie → quem contou onde ela mora (o galista de passagem que perdeu a Rinha)
 */
public record Descobertas(Map<String, Registro> especies, Map<String, String> pistas) {

	/**
	 * O que se sabe de uma espécie. Estar no mapa = já foi encontrada.
	 *
	 * @param golpes golpes da espécie cujo nome o jogador conhece
	 * @param niveis golpes de nível cujo nível de aprendizado o jogador conhece
	 */
	public record Registro(boolean capturada, List<String> golpes, List<String> niveis) {
		public static final Codec<Registro> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.BOOL.optionalFieldOf("capturada", false).forGetter(Registro::capturada),
				Codec.STRING.listOf().optionalFieldOf("golpes", List.of()).forGetter(Registro::golpes),
				Codec.STRING.listOf().optionalFieldOf("niveis", List.of()).forGetter(Registro::niveis))
				.apply(i, Registro::new));

		static final Registro NOVO = new Registro(false, List.of(), List.of());
	}

	public enum Conhecimento { DESCONHECIDA, ENCONTRADA, CAPTURADA }

	public static final Codec<Descobertas> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Codec.STRING, Registro.CODEC).optionalFieldOf("especies", Map.of()).forGetter(Descobertas::especies),
			Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("pistas", Map.of()).forGetter(Descobertas::pistas))
			.apply(i, Descobertas::new));

	public static final Descobertas VAZIA = new Descobertas(Map.of(), Map.of());

	/**
	 * O caminho até a tela dela. Por extenso, o Galetário inteiro passaria do que cabe num pacote (16 KB) e quem o completasse não entraria mais no
	 * mundo: aqui cada golpe da grade da espécie é um bit, na ordem da grade, e só o que não está nela (de uma versão antiga) vai por extenso.
	 */
	public static final StreamCodec<ByteBuf, Descobertas> REDE = StreamCodec.of(Descobertas::escrever, Descobertas::ler);

	private static List<String> grade(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return e == null ? List.of()
				: Stream.concat(Aprendizado.get().porNivel(e.numero()).stream(), Aprendizado.get().porMestre(e.numero()).stream()).map(Aprendizado.Item::id).distinct().toList();
	}

	private static void escrever(ByteBuf fio, Descobertas d) {
		VarInt.write(fio, d.especies.size());
		d.especies.forEach((id, r) -> {
			ByteBufCodecs.STRING_UTF8.encode(fio, id);
			fio.writeBoolean(r.capturada());
			final List<String> grade = grade(id);
			escrever(fio, grade, r.golpes());
			escrever(fio, grade, r.niveis());
		});
		VarInt.write(fio, d.pistas.size());
		d.pistas.forEach((id, quem) -> {
			ByteBufCodecs.STRING_UTF8.encode(fio, id);
			ByteBufCodecs.STRING_UTF8.encode(fio, quem);
		});
	}

	private static void escrever(ByteBuf fio, List<String> grade, List<String> golpes) {
		long quais = 0;
		final List<String> fora = new ArrayList<>();
		for (String g : golpes) {
			final int i = grade.indexOf(g);
			if (i >= 0 && i < Long.SIZE)
				quais |= 1L << i;
			else
				fora.add(g);
		}
		VarLong.write(fio, quais);
		LISTA.encode(fio, fora);
	}

	private static final StreamCodec<ByteBuf, List<String>> LISTA = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());

	private static Descobertas ler(ByteBuf fio) {
		final Map<String, Registro> especies = new HashMap<>();
		for (int n = VarInt.read(fio); n > 0; n--) {
			final String id = ByteBufCodecs.STRING_UTF8.decode(fio);
			final boolean capturada = fio.readBoolean();
			final List<String> grade = grade(id);
			especies.put(id, new Registro(capturada, ler(fio, grade), ler(fio, grade)));
		}
		final Map<String, String> pistas = new HashMap<>();
		for (int n = VarInt.read(fio); n > 0; n--)
			pistas.put(ByteBufCodecs.STRING_UTF8.decode(fio), ByteBufCodecs.STRING_UTF8.decode(fio));
		return new Descobertas(Map.copyOf(especies), Map.copyOf(pistas));
	}

	private static List<String> ler(ByteBuf fio, List<String> grade) {
		final long quais = VarLong.read(fio);
		final List<String> l = new ArrayList<>();
		for (int i = 0; i < Math.min(grade.size(), Long.SIZE); i++)
			if ((quais & 1L << i) != 0)
				l.add(grade.get(i));
		l.addAll(LISTA.decode(fio));
		return List.copyOf(l);
	}

	public static final AttachmentType<Descobertas> TIPO = AttachmentRegistry.create(
			GaletocraftMod.id("descobertas"),
			b -> b.persistent(CODEC).initializer(() -> VAZIA).copyOnDeath()
					.syncWith(REDE, AttachmentSyncPredicate.targetOnly()));

	/** Chamado na inicialização do mod para registrar o tipo antes de o mundo carregar. */
	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Descobertas do Galetário: {}", TIPO);
	}

	public static Descobertas de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, VAZIA);
	}

	// ---------------------------------------------------------------- consultas (cliente e servidor)

	public Conhecimento conhecimento(String especie) {
		final Registro r = especies.get(especie);
		return r == null ? Conhecimento.DESCONHECIDA : r.capturada() ? Conhecimento.CAPTURADA : Conhecimento.ENCONTRADA;
	}

	/** Ela já o encontrou, ou alguém lhe contou onde ele mora. */
	public boolean ouviuFalar(String especie) {
		return especies.containsKey(especie) || pistas.containsKey(especie);
	}

	public boolean conheceGolpe(String especie, String golpe) {
		final Registro r = especies.get(especie);
		return r != null && r.golpes().contains(golpe);
	}

	public boolean conheceNivel(String especie, String golpe) {
		final Registro r = especies.get(especie);
		return r != null && r.niveis().contains(golpe);
	}

	public int encontradas() {
		return especies.size();
	}

	public int capturadas() {
		return (int) especies.values().stream().filter(Registro::capturada).count();
	}

	// ---------------------------------------------------------------- descobertas (servidor)

	/** Aplica uma mudança no registro da espécie e grava (só se mudou, para não reenviar à toa). */
	private static void mudar(ServerPlayer jogador, String especie, boolean capturada, List<String> golpes, List<String> niveis) {
		final Descobertas d = de(jogador);
		final Registro antes = d.especies.getOrDefault(especie, null);
		final Registro base = antes == null ? Registro.NOVO : antes;
		final Set<String> g = new LinkedHashSet<>(base.golpes()), n = new LinkedHashSet<>(base.niveis());
		g.addAll(golpes);
		n.addAll(niveis);
		final Registro depois = new Registro(base.capturada() || capturada, List.copyOf(g), List.copyOf(n));
		if (depois.equals(antes))
			return;
		final Map<String, Registro> m = new HashMap<>(d.especies);
		m.put(especie, depois);
		jogador.setAttached(TIPO, new Descobertas(Map.copyOf(m), d.pistas));
		if (capturada && !base.capturada()) {
			QuadrosDasAlas.aoCapturar(jogador);
			br.galetocraft.jogador.PenaDoJogador.acompanhar(jogador);
			br.galetocraft.itens.Premios.daColecao(jogador);
		}
	}

	/** Um galista contou onde esta espécie mora: o Galetário mostra a pista (galista/Pistas) com o nome de quem contou. */
	public static void guardarPista(ServerPlayer jogador, String especie, String quemContou) {
		final Descobertas d = de(jogador);
		final Map<String, String> p = new HashMap<>(d.pistas);
		p.put(especie, quemContou);
		jogador.setAttached(TIPO, new Descobertas(d.especies, Map.copyOf(p)));
	}

	/** Encontrou a espécie numa Rinha: aparência, nome e elementos. */
	public static void encontrar(ServerPlayer jogador, Especie especie) {
		mudar(jogador, especie.id(), false, List.of(), List.of());
	}

	/** Viu um indomado da espécie usar um golpe. */
	public static void verGolpe(ServerPlayer jogador, Especie especie, String golpe) {
		mudar(jogador, especie.id(), false, List.of(golpe), List.of());
	}

	/** Capturou (ou recebeu) um galeto: tudo da espécie e os golpes que ele já sabe, com o nível. */
	public static void capturar(ServerPlayer jogador, Especie especie, Individuo individuo) {
		final List<String> ids = new ArrayList<>();
		for (Aprendizado.Item i : Aprendizado.get().sabe(especie.numero(), individuo.nivel(), individuo.golpesDeMestre()))
			ids.add(i.id());
		mudar(jogador, especie.id(), true, ids, ids);
	}

	/** Um Mestre Elemental mostrou que a espécie aprende este golpe em treino (para quando os Mestres existirem). */
	public static void aprenderComMestre(ServerPlayer jogador, Especie especie, String golpe) {
		mudar(jogador, especie.id(), false, List.of(golpe), List.of());
	}

	/**
	 * Revê o bando e o plantel: cada galeto que o jogador tem conta como capturado e revela os golpes de nível até
	 * o nível dele. Chamado depois de ganhar XP (subir de nível revela golpes) e ao entrar no mundo.
	 */
	public static void sincronizarBando(ServerPlayer jogador) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final DadosGaletocraft d = DadosGaletocraft.get();
		final List<EquipeTreinador.Guardado> todos = new ArrayList<>(eq.equipe());
		todos.addAll(eq.reservas());
		for (EquipeTreinador.Guardado g : todos) {
			final Especie e = d.especie(g.especie());
			if (e != null)
				capturar(jogador, e, g.individuo());
		}
	}
}
