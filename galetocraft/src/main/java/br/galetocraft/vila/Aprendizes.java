package br.galetocraft.vila;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Roda;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.Galistas;
import br.galetocraft.galista.TimeGalista;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.rival.Rivais;
import br.galetocraft.texto.Textos;
import it.unimi.dsi.fastutil.HashCommon;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O aprendiz de cada vila: alguém jovem de um povo do mundo que quer ser Galista e cresce junto com quem joga. Em cinco Rinhas ele troca o
 * chapéu emprestado pela roupa de festa da terra dele e aprende a lutar com três galetos. Depois vira Galista: pede revanche uma vez
 * por dia e às vezes aparece na estrada. Perder também conta: quem perde ganha uma dica do que faltou.
 * <ul>
 * <li>a história é de cada jogador com cada vila ({@link Rivalidade}), e cada um vê a roupa do seu;</li>
 * <li>o dia dele no largo é o {@link Aprendiz}; os números estão em aprendiz.json.</li>
 * </ul>
 */
public final class Aprendizes {
	/** Quantas Rinhas até ele virar Galista. */
	public static final int ENCONTROS;
	/** Quantos dias ele treina entre uma e outra. */
	static final int DIAS;
	static final double CHAMA_A;
	private static final int[] TIME;
	private static final int MESTRE_DESDE, LEMBRA, DE_PASSAGEM;
	/** Quem está começando quase não se lembra dos golpes de suporte e não troca de galeto. */
	private static final Comandante COMECANDO;
	/** Vitórias → o que ele dá nessa. Na última vem também a fita do povo dele ({@link #fita}). */
	private static final Map<Integer, List<Lote>> PREMIOS = new HashMap<>();

	static {
		try (InputStream in = Aprendizes.class.getResourceAsStream("/galetocraft_dados/aprendiz.json")) {
			if (in == null)
				throw new IllegalStateException("Falta galetocraft_dados/aprendiz.json");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			ENCONTROS = o.get("encontros").getAsInt();
			DIAS = o.get("dias").getAsInt();
			CHAMA_A = o.get("chama_a").getAsDouble();
			TIME = o.getAsJsonArray("time").asList().stream().mapToInt(JsonElement::getAsInt).toArray();
			MESTRE_DESDE = o.get("mestre_desde").getAsInt();
			LEMBRA = o.get("lembra").getAsInt();
			DE_PASSAGEM = o.get("de_passagem").getAsInt();
			COMECANDO = new Comandante(o.get("suporte_no_comeco").getAsDouble(), 0, 0);
			o.getAsJsonObject("premios").entrySet().forEach(e -> PREMIOS.put(Integer.parseInt(e.getKey()),
					e.getValue().getAsJsonArray().asList().stream().map(l -> Lote.ler(l.getAsString())).toList()));
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo aprendiz.json", e);
		}
	}

	/** Quantas frases há de cada tipo em ferramentas/idiomas/aprendiz.json (as chaves terminam em 1, 2, 3...). */
	static final int CONVITES = 4, REVANCHES = 3, PERDEU = 3, GANHOU = 3;
	/** O nome do desenho dele: "estepe/estepe_aprendiz0" é a moça e o 1 é o moço; a roupa é mais um "_0", "_1" ou "_2" no fim. */
	private static final String MARCA = "_aprendiz";
	/** De quantas vilas o jogador se lembra. */
	static final int GUARDA = 200;
	/** Distância para conversar e responder. */
	private static final double ALCANCE = 12;

	/** No jogador: a história dele com o aprendiz de cada vila, a mais recente no fim. */
	static final AttachmentType<List<Rivalidade>> HISTORIAS = AttachmentRegistry.create(GaletocraftMod.id("aprendizes"),
			b -> b.persistent(Rivalidade.CODEC.listOf()).copyOnDeath().syncWith(Rivalidade.NA_REDE.apply(ByteBufCodecs.list(GUARDA)), AttachmentSyncPredicate.targetOnly()));
	/** No jogador: as espécies que lutaram por ele nas últimas Rinhas, a mais recente no fim. */
	static final AttachmentType<List<String>> USADOS = AttachmentRegistry.create(GaletocraftMod.id("galetos_usados"),
			b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());

	private Aprendizes() {}

	/**
	 * Servidor → cliente: a conversa com ele.
	 *
	 * @param falta  quantos dias faltam para a próxima Rinha (0 = pode ser agora; aí, e só aí, vêm os galetos)
	 * @param premio o tesouro da vila, enquanto a pessoa não o ganhou (vazio = já é dela)
	 */
	public record Abrir(int entidade, Component fala, List<Galistas.Galeto> galetos, int encontros, int vitorias, int falta, ItemStack premio) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("aprendiz_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade, ComponentSerialization.STREAM_CODEC, Abrir::fala,
				Galistas.Galeto.CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Abrir::galetos, ByteBufCodecs.VAR_INT, Abrir::encontros, ByteBufCodecs.VAR_INT, Abrir::vitorias,
				ByteBufCodecs.VAR_INT, Abrir::falta, ItemStack.OPTIONAL_STREAM_CODEC, Abrir::premio, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: aceita a Rinha ou não. */
	public record Responder(int entidade, boolean aceita) implements CustomPacketPayload {
		public static final Type<Responder> TIPO = new Type<>(GaletocraftMod.id("aprendiz_responder"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Responder> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Responder::entidade, ByteBufCodecs.BOOL, Responder::aceita, Responder::new);

		@Override
		public Type<Responder> type() {
			return TIPO;
		}
	}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Responder.TIPO, Responder.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Responder.TIPO, (r, ctx) -> responder(ctx.player(), r));
		EventosRinha.TERMINOU.register(r -> r.jogador().setAttached(USADOS, maisEstes(r.jogador().getAttachedOrElse(USADOS, List.of()), r.lutaram().stream().map(Guardado::especie).toList())));
	}

	// ---------------------------------------------------------------- quem ele é

	/** Esta cara é a de um aprendiz, com ou sem a roupa? */
	public static boolean ehAprendiz(String cara) {
		return cara.contains(MARCA);
	}

	/** Todos os desenhos dos aprendizes deste povo: dois jovens, com três roupas cada um. */
	public static List<String> caras(PovoDoMundo povo) {
		final List<String> l = new ArrayList<>();
		for (boolean mulher : new boolean[] { true, false })
			for (int roupa = 0; roupa < Rivalidade.ROUPAS; roupa++)
				l.add(vestido(cara(povo, mulher), roupa));
		return l;
	}

	private static String cara(PovoDoMundo povo, boolean mulher) {
		return povo.id() + "/" + povo.id() + MARCA + (mulher ? 0 : 1);
	}

	private static String vestido(String cara, int roupa) {
		return cara + "_" + roupa;
	}

	/** Nas vilas dos seis estilos de sempre ele também é de um povo do mundo, e povo novo no jogo só muda o das vilas que ficarem com ele. */
	static @Nullable PovoDoMundo povo(List<PovoDoMundo> povos, long semente) {
		return povos.stream().max(Comparator.comparingLong(p -> HashCommon.murmurHash3(semente ^ HashCommon.murmurHash3((long) p.id().hashCode())))).orElse(null);
	}

	/** @param nomes os que já têm dono nesta vila; o dele entra */
	static Pessoa pessoa(PovoDoMundo povo, long semente, Set<String> nomes) {
		final long s = HashCommon.murmurHash3(semente ^ 0xA94E4D12L);
		final boolean mulher = (s & 1) == 0;
		return povo.pessoa(Oficio.MORADOR, new PovoDoMundo.Corpo(cara(povo, mulher), mulher, mulher ? "moca" : "moco", List.of()), s >>> 8, nomes);
	}

	// ---------------------------------------------------------------- a história com cada jogador

	private static List<Rivalidade> todas(Player jogador) {
		return jogador.getAttachedOrElse(HISTORIAS, List.of());
	}

	private static @Nullable Rivalidade procurar(Player jogador, GlobalPos vila) {
		return todas(jogador).stream().filter(r -> r.vila().equals(vila)).findFirst().orElse(null);
	}

	/** O que os dois já viveram; quem ainda não se conhece começa do zero. */
	static Rivalidade de(ServerPlayer jogador, Vila vila) {
		final GlobalPos onde = GlobalPos.of(jogador.level().dimension(), vila.praca());
		final Rivalidade r = procurar(jogador, onde);
		final Pessoa quem = Vizinhos.de(vila).aprendiz();
		return r != null ? r : Rivalidade.nova(onde, quem.nome(), quem.cara());
	}

	/** Esta vai para o fim, no lugar da antiga; de quem não se vê há mais tempo, o jogador se esquece. */
	static List<Rivalidade> com(List<Rivalidade> antes, Rivalidade nova) {
		final List<Rivalidade> l = new ArrayList<>(antes);
		l.removeIf(r -> r.vila().equals(nova.vila()));
		l.add(nova);
		return List.copyOf(l.subList(Math.max(0, l.size() - GUARDA), l.size()));
	}

	/** O desenho dele para este jogador, com a roupa de agora. Serve também no computador de quem joga. */
	public static String vestidoPara(@Nullable Player jogador, String cara, GlobalPos vila) {
		final Rivalidade r = jogador == null ? null : procurar(jogador, vila);
		return vestido(cara, r == null ? 0 : r.roupa());
	}

	/** Ele saiu de casa: quem já treinou com ele o encontra com a roupa nova. */
	static void trocarDeRoupa(ServerLevel mundo, Vila vila) {
		mundo.getServer().getPlayerList().getPlayers().forEach(p -> trocarDeRoupa(p, vila));
	}

	/** Só enquanto ele não está treinando: na frente do jogador, logo depois da Rinha, a roupa não muda. */
	static void trocarDeRoupa(ServerPlayer jogador, Vila vila) {
		final Rivalidade r = procurar(jogador, GlobalPos.of(jogador.level().dimension(), vila.praca()));
		if (r != null && r.roupa() != r.vestida().roupa() && r.dia() != Dia.hoje(jogador.level()))
			jogador.setAttached(HISTORIAS, com(todas(jogador), r.vestida()));
	}

	/** As últimas que lutaram, com mais estas. A Lenda não conta: ninguém arranja uma igual. */
	static List<String> maisEstes(List<String> antes, List<String> especies) {
		final List<String> l = new ArrayList<>(antes);
		especies.stream().filter(e -> !Regras.lendario(DadosGaletocraft.get().especie(e).raridade())).forEach(l::add);
		return List.copyOf(l.subList(Math.max(0, l.size() - LEMBRA), l.size()));
	}

	/** A espécie que mais aparece aqui; no empate, a que lutou por último. "" = nenhuma. */
	static String maisUsada(List<String> usados) {
		return usados.stream().max(Comparator.<String>comparingInt(e -> Collections.frequency(usados, e)).thenComparingInt(usados::lastIndexOf)).orElse("");
	}

	// ---------------------------------------------------------------- o time

	/**
	 * Os galetos que ele traz: sempre os mesmos para o mesmo encontro. No primeiro, o que anda com ele; depois, na frente, um da espécie que o
	 * jogador mais usa, e atrás os da terra dele.
	 *
	 * @param dele    o galeto que anda com ele, já no nível da Rinha
	 * @param daTerra as espécies do poleiro da vila
	 */
	static List<Guardado> time(List<Guardado> bando, String maisUsada, Guardado dele, List<String> daTerra, int encontros, long semente) {
		final RandomSource sorte = RandomSource.create(semente + encontros * 7919L);
		final Set<String> quais = new LinkedHashSet<>();
		if (encontros > 0 && !maisUsada.isEmpty())
			quais.add(maisUsada);
		quais.add(dele.especie());
		final List<String> outros = new ArrayList<>(daTerra);
		Collections.shuffle(outros, new Random(sorte.nextLong()));
		quais.addAll(outros);
		final List<Especie> vao = quais.stream().limit(quantos(bando.size(), encontros)).map(DadosGaletocraft.get()::especie).toList();
		return Mestres.galetos(vao, dele.individuo().nivel(), sorte).stream().map(g -> g.especie().equals(dele.especie()) ? dele : g).toList();
	}

	/** Quantos ele leva a este encontro: nunca mais do que o jogador tem. */
	static int quantos(int bando, int encontros) {
		return Math.clamp(bando, 1, TIME[Math.min(encontros, TIME.length - 1)]);
	}

	private static List<Guardado> time(ServerPlayer p, Aprendiz a, Rivalidade r) {
		final List<Guardado> bando = EquipeTreinador.de(p).equipe();
		return time(bando, maisUsada(p.getAttachedOrElse(USADOS, List.of())), a.compadre.paraARinha(TimeGalista.nivel(Escolhido.time(p))), DadosDaVila.galetos(a.vila().estilo()), r.encontros(),
				HashCommon.murmurHash3(a.vila().praca().asLong() ^ p.getUUID().getLeastSignificantBits()));
	}

	// ---------------------------------------------------------------- a conversa

	/** Vale a pena chamar este jogador agora? Quem tem um rival de topete à espera já tem com quem se preocupar. */
	static boolean podeChamar(ServerPlayer p, Vila vila) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && !EquipeTreinador.de(p).equipe().isEmpty() && !Rivais.espera(p)
				&& de(p, vila).faltam(Dia.hoje(p.level())) == 0;
	}

	/** O que ele grita para quem passa. */
	static Component convite(ServerPlayer p, Vila vila, RandomSource sorte) {
		return Textos.t(de(p, vila).ehGalista() ? "aprendiz.convite.revanche" : "aprendiz.convite." + (1 + sorte.nextInt(CONVITES)));
	}

	static void clicar(ServerPlayer p, Aprendiz a) {
		if (GerenciadorRinhas.emRinha(p))
			return;
		if (a.lutando()) {
			p.displayClientMessage(Textos.t("aprendiz.em_rinha", a.eu.getName()).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		trocarDeRoupa(p, a.vila());
		final Rivalidade r = de(p, a.vila());
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			a.eu.dizer(Textos.t("aprendiz.sem_galeto"));
			return;
		}
		final int falta = r.faltam(Dia.hoje(p.level()));
		final List<Guardado> time = falta > 0 ? List.of() : time(p, a, r);
		ServerPlayNetworking.send(p, new Abrir(a.eu.getId(), falta > 0 ? Textos.t(falta == 1 ? "aprendiz.volte.amanha" : "aprendiz.volte.dias", falta) : fala(r, time, maisUsada(p.getAttachedOrElse(USADOS, List.of()))),
				time.stream().map(g -> new Galistas.Galeto(g.especie(), g.individuo().nivel())).toList(), r.encontros(), r.vitorias(), falta,
				tesouro(p, r)));
	}

	/** O que só o povo dele tem, para quem ainda não o venceu; vazio para quem já ganhou. */
	private static ItemStack tesouro(ServerPlayer p, Rivalidade r) {
		final PovoDoMundo povo = r.deu() ? null : Povos.de(Pessoa.povo(r.cara()));
		return povo == null ? ItemStack.EMPTY : povo.guarda().pilha(p.registryAccess());
	}

	/** Cada encontro tem a fala dele; a que fala do time só vale se o time é aquele. */
	static Component fala(Rivalidade r, List<Guardado> time, String maisUsada) {
		final int n = r.encontros() + 1;
		if (n > ENCONTROS)
			return Textos.t(n == ENCONTROS + 1 ? "aprendiz.galista" : "aprendiz.revanche." + (1 + n % REVANCHES));
		if (n == 2)
			return time.getFirst().especie().equals(maisUsada) ? Textos.t("aprendiz.fala.2", DadosGaletocraft.get().especie(maisUsada).nome()) : Textos.t("aprendiz.fala.2.outra");
		return Textos.t(n == 4 && time.size() < 3 ? "aprendiz.fala.4.outra" : "aprendiz.fala." + n);
	}

	private static void responder(ServerPlayer p, Responder r) {
		if (!(p.level().getEntity(r.entidade()) instanceof PovoEntity eu) || !(eu.rotina instanceof Aprendiz a) || !eu.isAlive() || eu.distanceTo(p) > ALCANCE || !p.isAlive() || p.isSpectator()
				|| GerenciadorRinhas.emRinha(p) || a.lutando())
			return;
		if (!r.aceita())
			eu.dizer(Textos.t("aprendiz.recusa"));
		else if (de(p, a.vila()).faltam(Dia.hoje(p.level())) == 0)
			comecar(p, a);
	}

	private static void comecar(ServerPlayer p, Aprendiz a) {
		final Rivalidade antes = de(p, a.vila());
		final List<Guardado> time = time(p, a, antes);
		if (time.isEmpty() || EquipeTreinador.de(p).equipe().isEmpty())
			return;
		final String nome = a.eu.getName().getString();
		final Vila vila = a.vila();
		final Desafio d = new Desafio(Desafio.Tipo.APRENDIZ, nome, nome, time)
				.falando(Textos.em(p, "aprendiz.abertura", nome))
				.nofim(Textos.em(p, "galista.fim.perdeu", nome), Textos.em(p, "galista.fim.deixou", nome))
				.com(a.eu)
				.comandadoPor(antes.encontros() + 1 < MESTRE_DESDE ? COMECANDO : Comandante.MESTRE)
				.aoTerminar(r -> acabou(r, a, vila));
		final Vec3 lugar = Roda.lugar(p, a.eu.position(), true);
		if (lugar != null && GerenciadorRinhas.iniciar(p, d.em(lugar), null))
			a.lutar(p);
		else
			a.eu.dizer(Textos.t("galista.nao_cabe"));
	}

	// ---------------------------------------------------------------- depois da Rinha

	private static void acabou(EventosRinha.Resultado r, Aprendiz a, Vila vila) {
		if (r.fim() == EventosRinha.Fim.INTERROMPIDA) { // alguém saiu do jogo: este encontro não aconteceu
			a.terminou(List.of());
			return;
		}
		final ServerPlayer p = r.jogador();
		final Rivalidade antes = de(p, vila), agora = antes.mais(r.venceu(), Dia.hoje(p.level()));
		p.setAttached(HISTORIAS, com(todas(p), agora));
		final List<Component> falas = new ArrayList<>();
		if (r.venceu())
			falas.add(Textos.t("aprendiz.perdeu." + (1 + agora.encontros() % PERDEU)));
		else if (r.fim() == EventosRinha.Fim.FUGA)
			falas.add(Textos.t("aprendiz.deixou"));
		else {
			falas.add(Textos.t("aprendiz.ganhou." + (1 + agora.encontros() % GANHOU)));
			final Component dica = dica(EquipeTreinador.de(p).equipe(), r.lutaram(), r.adversarios());
			if (dica != null)
				falas.add(dica);
		}
		a.terminou(falas);
		if (r.venceu())
			premiar(p, agora, !antes.deu());
		if (agora.encontros() == ENCONTROS)
			Recados.avisar(p, Recados.Assunto.GALISTA, Textos.t("aprendiz.virou_galista", agora.quem(), vila.nome()), ChatFormatting.GOLD, false, vila.praca());
	}

	/** O troféu do estandarte com o desenho do povo dele. */
	static String fita(String povo) {
		return "povo_" + povo;
	}

	/** @param primeira ele ainda não tinha perdido para esta pessoa: entrega também o que só o povo dele tem */
	private static void premiar(ServerPlayer p, Rivalidade r, boolean primeira) {
		final PovoDoMundo povo = Povos.de(Pessoa.povo(r.cara()));
		if (primeira && povo != null)
			entregar(p, "aprendiz.guarda", r, povo.guarda());
		final String fita = fita(Pessoa.povo(r.cara()));
		if (r.vitorias() == ENCONTROS && Trofeus.TODOS.contains(fita) && Trofeus.ganhar(p, fita))
			return;
		for (Lote l : PREMIOS.getOrDefault(r.vitorias(), List.of()))
			entregar(p, "aprendiz.deu", r, l);
	}

	private static void entregar(ServerPlayer p, String frase, Rivalidade r, Lote l) {
		final ItemStack pilha = l.pilha(p.registryAccess());
		GerenciadorRinhas.dizer(p, Textos.t(frase, r.quem(), pilha.getCount(), pilha.getHoverName()).withStyle(ChatFormatting.GOLD));
		p.getInventory().placeItemBackInInventory(pilha);
	}

	/**
	 * O que faltou, para quem perdeu: um galeto do Bando que daria trabalho e ficou no feno, ou o elemento que aquele time menos aguenta.
	 * Sai das mesmas contas da Rinha: nunca mente.
	 */
	static @Nullable Component dica(List<Guardado> bando, List<Guardado> lutaram, List<Especie> dele) {
		final int nivel = lutaram.stream().mapToInt(g -> g.individuo().nivel()).max().orElse(1);
		Guardado quem = null;
		Especie contra = null;
		for (Guardado g : bando)
			for (Especie e : dele)
				if (quem == null && g.individuo().nivel() >= nivel - 5 && lutaram.stream().noneMatch(l -> l.id().equals(g.id()))
						&& DadosGaletocraft.get().especie(g.especie()).elementos().stream().anyMatch(x -> forca(x, e) > 1)) {
					quem = g;
					contra = e;
				}
		if (quem != null)
			return Textos.t("aprendiz.dica.mande", Apelidos.nome(quem), contra.nome());
		final Elemento qual = DadosGaletocraft.get().emJogo().stream().filter(x -> dele.stream().anyMatch(e -> forca(x, e) > 1))
				.max(Comparator.comparingDouble(x -> dele.stream().mapToDouble(e -> Math.log(forca(x, e))).sum())).orElse(null);
		if (qual == null)
			return null;
		return Textos.t("aprendiz.dica.elemento", Textos.t("elemento." + qual.name().toLowerCase(Locale.ROOT)),
				dele.stream().max(Comparator.comparingDouble(e -> forca(qual, e))).orElseThrow().nome());
	}

	private static double forca(Elemento ataque, Especie defesa) {
		return Regras.multiplicadorElemental(DadosGaletocraft.get(), ataque, defesa);
	}

	// ---------------------------------------------------------------- na estrada

	/** De vez em quando, quem vem pela estrada desafiar o jogador é um aprendiz que já virou Galista. Null = desta vez, não. */
	public static DadosGalista.@Nullable Pessoa naEstrada(ServerPlayer p, RandomSource sorte) {
		final List<Rivalidade> l = todas(p).stream().filter(Rivalidade::ehGalista).toList();
		if (l.isEmpty() || sorte.nextInt(DE_PASSAGEM) > 0)
			return null;
		final Rivalidade r = l.get(sorte.nextInt(l.size()));
		return new DadosGalista.Pessoa(r.quem().getString(), Aparencia.VAQUEIRO, vestido(r.cara(), Rivalidade.ROUPAS - 1));
	}
}
