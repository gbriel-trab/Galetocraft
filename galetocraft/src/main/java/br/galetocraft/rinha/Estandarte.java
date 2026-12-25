package br.galetocraft.rinha;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Fita;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * O estandarte do terreiro: a cor do pano, o desenho e o nome que o jogador escolheu no Galetário e que a arena mostra do lado
 * dele. Quem nunca escolheu tem o de sempre: pano verde, losango dourado, sem nome.
 *
 * @param cor     a lã do pano, pelo nome da tinta do Minecraft ("green")
 * @param desenho um de {@link #DESENHOS}; para quem ganhou a fita dele na escada, de {@link #PRENDAS}; ou um troféu dele ({@link Trofeus})
 * @param especie de quem é a silhueta, se o desenho é {@link #GALETO}; senão, vazio
 * @param nome    "#serra" é um dos prontos (cada um lê na sua língua); outro texto foi escrito pelo jogador; vazio = sem nome
 */
public record Estandarte(String cor, String desenho, String especie, String nome) {
	/** Os panos. Nenhum vermelho nem rosa: vermelho é o do adversário. */
	public static final List<String> CORES = List.of("green", "lime", "cyan", "light_blue", "blue", "purple", "yellow", "orange", "brown", "black", "gray", "white");
	/** O desenho que é a silhueta de um galeto que o jogador já teve. */
	public static final String GALETO = "galeto";
	/** Os desenhos, na ordem da página (ferramentas/gerar_estandarte.py). */
	public static final List<String> DESENHOS = List.of("losango", "mandacaru", "sol", "lua", "estrela", "pena", "milho", "ovo", "crista", "chapeu", "pegada", GALETO);
	/** Os desenhos que a escada do galinheiro dá, um por fita, na ordem delas. */
	public static final List<String> PRENDAS = Arrays.stream(Fita.values()).map(f -> f.prenda).filter(Objects::nonNull).toList();
	/** Os nomes prontos ({@code estandarte.nome.<id>}). */
	public static final List<String> NOMES = List.of("serra", "mandacaru", "sol", "lua", "vento", "riacho", "milharal", "caatinga", "poleiro", "crista", "pluma",
			"madrugada", "porteira", "palha", "barro", "vovo");
	public static final Estandarte PADRAO = new Estandarte("green", "losango", "", "");

	private static final Codec<Estandarte> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("cor", PADRAO.cor).forGetter(Estandarte::cor),
			Codec.STRING.optionalFieldOf("desenho", PADRAO.desenho).forGetter(Estandarte::desenho),
			Codec.STRING.optionalFieldOf("especie", "").forGetter(Estandarte::especie),
			Codec.STRING.optionalFieldOf("nome", "").forGetter(Estandarte::nome)).apply(i, Estandarte::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, Estandarte> NA_REDE = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Estandarte::cor,
			ByteBufCodecs.stringUtf8(32), Estandarte::desenho, ByteBufCodecs.stringUtf8(64), Estandarte::especie, ByteBufCodecs.stringUtf8(128), Estandarte::nome,
			Estandarte::new);

	private static final AttachmentType<Estandarte> TIPO = AttachmentRegistry.create(GaletocraftMod.id("estandarte"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(NA_REDE, AttachmentSyncPredicate.targetOnly()));

	/** Cliente → servidor: quero este. */
	public record Escolher(Estandarte estandarte) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("estandarte_escolher"));
		static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(NA_REDE, Escolher::estandarte, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: abri a página. */
	public record Abrir() implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("estandarte_abrir"));
		static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.unit(new Abrir());

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o que a página não tem como saber sozinha: se este mundo deixa escrever o nome e o recorde na escada (a fita). */
	public record Aberto(boolean podeEscrever, int recorde) implements CustomPacketPayload {
		public static final Type<Aberto> TIPO = new Type<>(GaletocraftMod.id("estandarte_aberto"));
		static final StreamCodec<RegistryFriendlyByteBuf, Aberto> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Aberto::podeEscrever, ByteBufCodecs.VAR_INT,
				Aberto::recorde, Aberto::new);

		@Override
		public Type<Aberto> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Escolher.TIPO, Escolher.CODEC);
		PayloadTypeRegistry.playC2S().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Aberto.TIPO, Aberto.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Escolher.TIPO, (e, ctx) -> escolher(ctx.player(), e.estandarte()));
		ServerPlayNetworking.registerGlobalReceiver(Abrir.TIPO,
				(e, ctx) -> ctx.responseSender().sendPacket(new Aberto(podeEscrever(ctx.player()), Escada.de(ctx.player()).recorde())));
	}

	/** O estandarte deste jogador. O que o jogo não conhece mais (um desenho que saiu) volta ao de sempre. */
	public static Estandarte de(Player jogador) {
		final Estandarte e = jogador.getAttachedOrElse(TIPO, PADRAO);
		return new Estandarte(CORES.contains(e.cor) ? e.cor : PADRAO.cor, e.existe() ? e.desenho : PADRAO.desenho, e.existe() ? e.especie : "",
				!pronto(e.nome) || NOMES.contains(e.nome.substring(1)) ? e.nome : "");
	}

	private boolean existe() {
		return (DESENHOS.contains(desenho) || PRENDAS.contains(desenho) || Trofeus.TODOS.contains(desenho)) && (!GALETO.equals(desenho) || DadosGaletocraft.get().especie(especie) != null);
	}

	private static boolean podeEscrever(ServerPlayer jogador) {
		return !jogador.level().getGameRules().get(ModRegras.SO_NOMES_PRONTOS);
	}

	/** O pedido do jogador. O cliente pode mentir: o que não confere não muda nada, e ele volta a ver o que está valendo. */
	static void escolher(ServerPlayer jogador, Estandarte pedido) {
		final Descobertas sabe = Descobertas.de(jogador);
		final Estandarte novo = conferir(pedido, de(jogador).nome, podeEscrever(jogador), Escada.de(jogador).recorde(),
				e -> sabe.conhecimento(e) == Descobertas.Conhecimento.CAPTURADA, d -> Trofeus.tem(jogador, d));
		if (novo != null)
			jogador.setAttached(TIPO, novo);
		else if (!pedido.nome.isEmpty() && !pronto(pedido.nome) && !podeEscrever(jogador))
			jogador.displayClientMessage(Textos.t("estandarte.so_prontos").withStyle(ChatFormatting.GRAY), true);
	}

	/** Só para as cenas de teste: guarda sem conferir. */
	public static void testePor(ServerPlayer jogador, Estandarte e) {
		jogador.setAttached(TIPO, e);
	}

	/**
	 * O pedido limpo e pronto para guardar, ou null se ele pede algo que não existe ou não pode.
	 *
	 * @param nomeDeHoje o que já está guardado: escrito antes da regra dos nomes prontos, ele fica, e trocar só o pano ou o desenho vale
	 * @param recorde    até que degrau da escada ele já chegou: é o que solta os desenhos das fitas
	 * @param trofeu     ele já ganhou este troféu?
	 */
	static Estandarte conferir(Estandarte p, String nomeDeHoje, boolean podeEscrever, int recorde, Predicate<String> capturada, Predicate<String> trofeu) {
		if (!CORES.contains(p.cor) || !DESENHOS.contains(p.desenho) && !liberada(p.desenho, recorde) && !(Trofeus.TODOS.contains(p.desenho) && trofeu.test(p.desenho)))
			return null;
		final boolean galeto = GALETO.equals(p.desenho);
		if (galeto && !capturada.test(p.especie))
			return null;
		final String nome = pronto(p.nome) ? p.nome : Apelidos.limpar(p.nome);
		if (pronto(nome) ? !NOMES.contains(nome.substring(1)) : !nome.isEmpty() && !podeEscrever && !nome.equals(nomeDeHoje))
			return null;
		return new Estandarte(p.cor, p.desenho, galeto ? p.especie : "", nome);
	}

	/** O desenho é a prenda de uma fita que quem tem este recorde na escada já ganhou? */
	public static boolean liberada(String desenho, int recorde) {
		final Fita fita = Fita.daPrenda(desenho);
		return fita != null && recorde >= fita.degrau();
	}

	public static boolean pronto(String nome) {
		return nome.startsWith("#");
	}

	/** O bloco do pano, na arena e na página. */
	public String pano() {
		return cor + "_wool";
	}

	/** O nome do desenho em {@code textures/item/estandarte} e no modelo do item. */
	public String figura() {
		return GALETO.equals(desenho) ? GALETO + "_" + especie : desenho;
	}

	public Estandarte comCor(String nova) {
		return new Estandarte(nova, desenho, especie, nome);
	}

	/** @param deQuem a espécie da silhueta (só vale para o desenho {@link #GALETO}) */
	public Estandarte comDesenho(String novo, String deQuem) {
		return new Estandarte(cor, novo, GALETO.equals(novo) ? deQuem : "", nome);
	}

	public Estandarte comNome(String novo) {
		return new Estandarte(cor, desenho, especie, novo);
	}

	/** O nome como cada um lê na língua dele ("" = sem nome). */
	public static Component dizeres(String nome) {
		return pronto(nome) ? Textos.t("estandarte.nome." + nome.substring(1)) : Component.literal(nome);
	}

	/** O nome que a arena mostra: com a regra dos nomes prontos ligada, o que foi escrito antes dela fica guardado, mas não aparece. */
	static String naArena(ServerPlayer jogador) {
		final String nome = de(jogador).nome;
		return pronto(nome) || podeEscrever(jogador) ? nome : "";
	}

	/**
	 * Quantos pontos da letra do Minecraft este texto ocupa. O servidor não tem a letra: são as larguras das que fogem do comum, e
	 * a tábua do nome tem folga para o resto.
	 */
	static int largura(String texto) {
		return texto.codePoints().map(c -> switch (c) {
			case '!', '\'', ',', '.', ':', ';', 'i', '|' -> 2;
			case '`', 'l', 'í', 'ì' -> 3;
			case ' ', '"', '(', ')', '*', 'I', '[', ']', 't', '{', '}', 'Í', 'î', 'ï' -> 4;
			case '<', '>', 'f', 'k' -> 5;
			case '@', '~' -> 7;
			default -> c < 0x500 ? 6 : 9;
		}).sum();
	}
}
