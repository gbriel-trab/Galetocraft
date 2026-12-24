package br.galetocraft.comercio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.comercio.Loja.Fato;
import br.galetocraft.comercio.Loja.Momento;
import br.galetocraft.comercio.Loja.Motivo;
import br.galetocraft.comercio.Loja.Quem;
import br.galetocraft.comercio.Loja.Servico;
import br.galetocraft.comercio.Loja.Vaga;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.BancaBlock;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A conversa com quem vende: comprar, vender, trocar, consertar, ouvir notícia, contar história e receber a bênção. Tudo se
 * decide aqui; a tela só pede. Os números ficam em galetocraft_dados/comercio.json ({@link DadosComercio}), o que está na
 * prateleira sai de {@link Prateleira}, e o que cada jogador já fez, do {@link Caderno}.
 * <p>
 * Ninguém encontra a porta fechada: fora de hora a pessoa atende pela janela, com o preço de sempre, só sem oferta e sem xepa.
 */
public final class Comercio {
	/** Milho caindo no Papo ou saindo dele. */
	public static final SoundEvent NO_PAPO = ModSons.registrar("graos");
	/** Distância para negociar, em blocos. */
	public static final double ALCANCE = 8;

	/** De onde sai o que se vende: a mochila, a barra e a mão esquerda; o que está vestido não conta. */
	private static final int[] LUGARES = IntStream.concat(IntStream.range(0, Inventory.INVENTORY_SIZE), IntStream.of(Inventory.SLOT_OFFHAND)).toArray();

	/** As conversas abertas agora. */
	private static final Map<UUID, Visita> VISITAS = new HashMap<>();

	private Comercio() {}

	/** O que a tela pede. */
	public enum Acao {
		COMPRAR, VENDER, CONSERTAR, SERVICO, PUNHADO, CONVERSAR, FECHAR
	}

	/**
	 * Cliente → servidor: um pedido na loja aberta.
	 *
	 * @param id    a mercadoria ou o serviço
	 * @param vaga  o lugar da mochila de onde sai a ferramenta a consertar
	 * @param preco o preço que estava na tela: se mudou, nada é cobrado e a tela se atualiza
	 */
	public record Pedir(Acao acao, String id, int vaga, int preco) implements CustomPacketPayload {
		public static final Type<Pedir> TIPO = new Type<>(GaletocraftMod.id("loja_pedir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedir> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT.map(i -> Acao.values()[Math.floorMod(i, Acao.values().length)], Acao::ordinal), Pedir::acao, ByteBufCodecs.stringUtf8(128), Pedir::id,
				ByteBufCodecs.VAR_INT, Pedir::vaga, ByteBufCodecs.VAR_INT, Pedir::preco, Pedir::new);

		@Override
		public Type<Pedir> type() {
			return TIPO;
		}
	}

	/** Uma conversa aberta. */
	private static final class Visita {
		private final Quem quem;
		private final String loja, estilo;
		private final boolean dePassagem;
		private final ResourceKey<Level> mundo;
		private final @Nullable PovoEntity pessoa;
		/** Quantas histórias o cordelista já ouviu nesta conversa. */
		private int historias;
		/** A última loja que o jogador viu. */
		private @Nullable Loja vista;

		private Visita(Quem quem, String estilo, @Nullable BlockPos vila, ResourceKey<Level> mundo, @Nullable PovoEntity pessoa) {
			this.quem = quem;
			this.estilo = estilo;
			this.mundo = mundo;
			this.pessoa = pessoa;
			dePassagem = vila == null;
			// quem anda pela estrada leva o caderno junto: vale o ofício, não a pessoa
			loja = (vila == null ? "estrada" : vila.getX() + "," + vila.getZ()) + ":" + quem.oficio().id();
		}
	}

	public static void registrar() {
		Papo.registrar();
		Caderno.registrar();
		Falas.registrar();
		DadosComercio.get();
		PayloadTypeRegistry.playS2C().register(Loja.TIPO, Loja.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedir.TIPO, Pedir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedir.TIPO, (p, ctx) -> pedir(ctx.player(), p));
		PovoEntity.aoClicar = Comercio::conversar;
		BancaBlock.atendimento = Comercio::atender;
		Lugares.fonte(Noticias::lugares);
		ServerTickEvents.END_SERVER_TICK.register(Comercio::tick);
		ServerTickEvents.END_SERVER_TICK.register(Noticias::tick);
		ServerPlayerEvents.LEAVE.register(p -> VISITAS.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> VISITAS.clear());
	}

	// ---------------------------------------------------------------- a conversa

	/** Alguém clicou numa pessoa da vila ou da estrada. */
	public static void conversar(ServerPlayer p, PovoEntity pessoa) {
		if (DadosComercio.get().banca(pessoa.oficio()) == null)
			pessoa.dizer(Falas.naRua(p, caderno(p), pessoa.oficio(), pessoa.corpo(), pessoa.estilo()));
		else
			atender(p, pessoa.oficio(), pessoa.corpo(), nome(pessoa), pessoa.blockPosition(), pessoa.estilo(), pessoa.vila(), pessoa);
	}

	private static Component nome(PovoEntity pessoa) {
		return pessoa.getCustomName() == null ? NomesDeGente.de(pessoa.oficio(), pessoa.corpo(), pessoa.getUUID().getLeastSignificantBits()) : pessoa.getCustomName();
	}

	/**
	 * Abre a loja para este jogador. Serve também para quem já se recolheu: a banca fechada chama a pessoa à janela sem que
	 * ela precise estar no mundo.
	 *
	 * @param onde   onde ela está, ou a banca dela: longe dali a conversa acaba
	 * @param estilo o estilo da vila; vazio = de passagem
	 * @param vila   o meio da praça: com o ofício, é o nome da loja no caderno (null = de passagem, sempre aberta)
	 * @param pessoa quem se despede no mundo quando a tela fecha, se estiver por ali
	 */
	public static void atender(ServerPlayer p, Oficio oficio, int corpo, Component nome, BlockPos onde, String estilo, @Nullable BlockPos vila, @Nullable PovoEntity pessoa) {
		if (!p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || !p.blockPosition().closerThan(onde, ALCANCE))
			return;
		final Visita v = new Visita(new Quem(oficio, corpo, nome, onde), estilo, vila, p.level().dimension(), pessoa);
		final Caderno c = caderno(p);
		final long longe = c.loja(v.loja).visitar(Dia.hoje(p.level()));
		int graos = 0;
		final Component fala;
		if (c.boasVindas)
			fala = Falas.aoChegar(p, c, cena(p, v), longe);
		else {
			c.boasVindas = true;
			graos = DadosComercio.get().boasVindas();
			Papo.guardar(p, graos);
			fala = Falas.uma("comercio.boas_vindas.", p.getRandom(), graos);
		}
		VISITAS.put(p.getUUID(), v);
		mostrar(p, v, new Momento(Fato.ABRIU, "", graos), fala);
	}

	private static Caderno caderno(ServerPlayer p) {
		return Caderno.de(p, Dia.hoje(p.level()));
	}

	private static long hora(ServerPlayer p) {
		return Math.floorMod(p.level().getDayTime(), 24000L);
	}

	private static boolean aberta(ServerPlayer p, Visita v) {
		return v.dePassagem || banca(v).aberta(hora(p));
	}

	private static Banca banca(Visita v) {
		return DadosComercio.get().banca(v.quem.oficio());
	}

	/** O que há em volta para ela comentar. */
	private static Falas.Cena cena(ServerPlayer p, Visita v) {
		final Loja l = montar(p, v, Momento.de(Fato.MUDOU), Component.empty());
		final Component oferta = l.prateleira().stream().filter(x -> x.motivo() == Motivo.OFERTA).findFirst()
				.map(x -> x.oque().pilha(p.registryAccess()).getHoverName()).orElse(null);
		return new Falas.Cena(v.quem.oficio(), v.estilo, l.aberta(), banca(v).abre(), oferta, l.prateleira().stream().anyMatch(x -> x.motivo() == Motivo.XEPA),
				!l.compra().isEmpty(), caderno(p).loja(v.loja).dias());
	}

	/** A loja como ela está agora para este jogador. */
	private static Loja montar(ServerPlayer p, Visita v, Momento momento, Component fala) {
		final DadosComercio d = DadosComercio.get();
		final Banca b = banca(v);
		final Caderno c = caderno(p);
		final Caderno.Conta conta = c.loja(v.loja);
		final long dia = Dia.hoje(p.level()), hora = hora(p);
		conta.visitar(dia);
		final boolean aberta = aberta(p, v);
		final List<Vaga> prateleira = new ArrayList<>();
		for (Prateleira.Vaga x : Prateleira.montar(b, v.estilo, Prateleira.semente(p.level().getSeed(), v.loja), dia)) {
			final Mercadoria m = x.oque();
			final Prateleira.Preco preco = Prateleira.preco(d, m, v.estilo, conta.dias(), x.oferta(), aberta, hora);
			final int porDia = d.porcoes(m.preco());
			prateleira.add(new Vaga(m.oque(), m.preco(), preco.graos(), preco.motivo(), x.quer(), Math.max(0, porDia - conta.comprou(m.oque().id())), porDia, x.hoje()));
		}
		final boolean cobra = prateleira.stream().anyMatch(x -> !x.troca());
		return new Loja(v.quem, momento, fala, aberta, cobra ? conta.dias() : -1, prateleira, b.compra(), d.compraPorDia() - conta.recebeu(), servicos(p, v, b, c));
	}

	private static List<Servico> servicos(ServerPlayer p, Visita v, Banca b, Caderno c) {
		final DadosComercio d = DadosComercio.get();
		final List<Servico> l = new ArrayList<>();
		for (String s : b.servicos())
			l.add(s.equals("bencao") ? new Servico(s, 0, !c.bencao) : new Servico(s, c.noticias == 0 ? 0 : d.noticia(), true));
		if (b.ouveHistorias()) {
			final int novas = Math.min(novas(p, c).size(), d.historiasPorConversa() - v.historias);
			l.add(new Servico("historias", -novas * d.historia(), novas > 0));
		}
		return l;
	}

	private static void mostrar(ServerPlayer p, Visita v, Momento momento, Component fala) {
		final Loja l = montar(p, v, momento, fala);
		v.vista = l.parada();
		if (ServerPlayNetworking.canSend(p, Loja.TIPO))
			ServerPlayNetworking.send(p, l);
	}

	/** A prateleira muda sozinha quando o dia vira, a loja fecha ou a xepa começa. */
	private static void tick(MinecraftServer servidor) {
		if (VISITAS.isEmpty())
			return;
		for (UUID id : List.copyOf(VISITAS.keySet())) {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(id);
			final Visita v = VISITAS.get(id);
			if (p == null || !podeFalar(p, v)) {
				VISITAS.remove(id);
				continue;
			}
			if (v.pessoa != null)
				v.pessoa.getLookControl().setLookAt(p);
			if (servidor.getTickCount() % 20 == 0 && !montar(p, v, Momento.de(Fato.MUDOU), Component.empty()).parada().equals(v.vista))
				mudou(p, v);
		}
	}

	/** Conta o que mudou desde a última prateleira que ele viu. */
	private static void mudou(ServerPlayer p, Visita v) {
		final boolean fechou = v.vista != null && v.vista.aberta() && !aberta(p, v);
		mostrar(p, v, Momento.de(Fato.MUDOU), fechou ? Falas.fechada(v.quem.oficio(), banca(v).abre()) : Textos.t("comercio.mudou"));
	}

	/** Esta pessoa está atendendo alguém agora? Quem está de passagem espera a conversa acabar antes de ir embora. */
	public static boolean ocupada(PovoEntity pessoa) {
		return VISITAS.values().stream().anyMatch(v -> v.pessoa == pessoa);
	}

	/** Ela cansou de esperar e vai embora: a loja que ficou aberta na tela de alguém se fecha. */
	public static void encerrar(PovoEntity pessoa) {
		for (ServerPlayer p : ((ServerLevel) pessoa.level()).players())
			if (VISITAS.get(p.getUUID()) instanceof Visita v && v.pessoa == pessoa) {
				VISITAS.remove(p.getUUID());
				p.closeContainer();
			}
	}

	private static boolean podeFalar(ServerPlayer p, Visita v) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && p.level().dimension() == v.mundo && p.blockPosition().closerThan(v.quem.onde(), ALCANCE + 2);
	}

	// ---------------------------------------------------------------- o que a tela pede

	private static void pedir(ServerPlayer p, Pedir pedido) {
		final Visita v = VISITAS.get(p.getUUID());
		if (v == null || !podeFalar(p, v))
			return;
		switch (pedido.acao()) {
			case COMPRAR -> comprar(p, v, pedido.id(), pedido.preco());
			case VENDER -> vender(p, v, pedido.id());
			case CONSERTAR -> consertar(p, v, pedido.vaga(), pedido.preco());
			case SERVICO -> servir(p, v, pedido.id(), pedido.preco());
			case PUNHADO -> punhado(p, v);
			case CONVERSAR -> mostrar(p, v, Momento.de(Fato.CONVERSOU), Falas.conversar(p, caderno(p), cena(p, v)));
			case FECHAR -> {
				VISITAS.remove(p.getUUID());
				if (v.pessoa != null && !v.pessoa.isRemoved())
					v.pessoa.dizer(Falas.uma("comercio.tchau.", p.getRandom()));
			}
		}
	}

	private static void naoDeu(ServerPlayer p, Visita v, Fato fato, String id) {
		mostrar(p, v, new Momento(fato, id, 0), Falas.uma(switch (fato) {
			case FALTOU_GRAO -> "comercio.faltou_grao.";
			case FALTOU_LUGAR -> "comercio.faltou_lugar.";
			case FALTOU_COISA -> "comercio.faltou_coisa.";
			default -> "comercio.por_hoje_chega.";
		}, p.getRandom()));
	}

	/** Compra ou troca uma vez. */
	private static void comprar(ServerPlayer p, Visita v, String id, int preco) {
		final Vaga vaga = montar(p, v, Momento.de(Fato.MUDOU), Component.empty()).prateleira().stream().filter(x -> x.oque().id().equals(id)).findFirst().orElse(null);
		if (vaga == null || vaga.preco() != preco) {
			mudou(p, v);
			return;
		}
		final ItemStack pilha = vaga.oque().pilha(p.registryAccess());
		if (pilha.isEmpty() || vaga.restam() <= 0) {
			naoDeu(p, v, Fato.POR_HOJE_CHEGA, id);
			return;
		}
		if (vaga.troca() ? quantos(p, vaga.quer()) < vaga.quer().quantos() : Papo.de(p) < preco) {
			naoDeu(p, v, vaga.troca() ? Fato.FALTOU_COISA : Fato.FALTOU_GRAO, id);
			return;
		}
		if (!cabe(p.getInventory(), pilha)) {
			naoDeu(p, v, Fato.FALTOU_LUGAR, id);
			return;
		}
		if (vaga.troca())
			tirar(p, vaga.quer());
		else
			Papo.tirar(p, preco);
		p.getInventory().add(pilha);
		caderno(p).loja(v.loja).levou(id);
		negocio(p, v, new Momento(vaga.troca() ? Fato.TROCOU : Fato.COMPROU, id, -preco));
	}

	private static void vender(ServerPlayer p, Visita v, String id) {
		final Mercadoria m = banca(v).compra().stream().filter(x -> x.oque().id().equals(id)).findFirst().orElse(null);
		if (m == null)
			return;
		final Caderno.Conta conta = caderno(p).loja(v.loja);
		if (quantos(p, m.oque()) < m.oque().quantos()) {
			naoDeu(p, v, Fato.FALTOU_COISA, id);
			return;
		}
		if (conta.recebeu() + m.preco() > DadosComercio.get().compraPorDia()) {
			mostrar(p, v, new Momento(Fato.POR_HOJE_CHEGA, id, 0), Falas.uma("comercio.nao_compra_mais.", p.getRandom()));
			return;
		}
		tirar(p, m.oque());
		conta.vendeu(m.preco());
		Papo.guardar(p, m.preco());
		negocio(p, v, new Momento(Fato.VENDEU, id, m.preco()));
	}

	private static void consertar(ServerPlayer p, Visita v, int vaga, int preco) {
		if (!banca(v).conserta() || vaga < 0 || vaga >= p.getInventory().getContainerSize())
			return;
		final ItemStack gasta = p.getInventory().getItem(vaga);
		final int custo = DadosComercio.get().conserto(gasta);
		if (custo == 0 || custo != preco) {
			mudou(p, v);
			return;
		}
		if (!Papo.tirar(p, custo)) {
			naoDeu(p, v, Fato.FALTOU_GRAO, "");
			return;
		}
		gasta.setDamageValue(0);
		negocio(p, v, new Momento(Fato.CONSERTOU, "", -custo));
	}

	private static void servir(ServerPlayer p, Visita v, String id, int graos) {
		final Caderno c = caderno(p);
		final Servico s = servicos(p, v, banca(v), c).stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
		if (s == null)
			return;
		if (s.graos() != graos)
			mudou(p, v);
		else if (id.equals("bencao"))
			benzer(p, v, c);
		else if (id.equals("historias"))
			ouvirHistorias(p, v, c);
		else
			contarNoticia(p, v, c, s);
	}

	private static void contarNoticia(ServerPlayer p, Visita v, Caderno c, Servico s) {
		if (Papo.de(p) < s.graos()) {
			naoDeu(p, v, Fato.FALTOU_GRAO, s.id());
			return;
		}
		final Component noticia = Noticias.contar(s.id(), p, c, v.quem.nome().getString());
		if (noticia == null) { // não sabe de nada novo: não cobra, e a de graça continua valendo
			mostrar(p, v, new Momento(Fato.POR_HOJE_CHEGA, s.id(), 0), Textos.t("comercio.sem_" + s.id()));
			return;
		}
		Papo.tirar(p, s.graos());
		c.noticias++;
		c.loja(v.loja).carimbar(Dia.hoje(p.level()));
		mostrar(p, v, new Momento(Fato.OUVIU_NOTICIA, s.id(), -s.graos()), noticia);
	}

	/** As espécies que ele capturou e o cordelista ainda não ouviu, na ordem do Galetário. */
	private static List<Especie> novas(ServerPlayer p, Caderno c) {
		final Descobertas d = Descobertas.de(p);
		return StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).filter(e -> d.conhecimento(e.id()) == Descobertas.Conhecimento.CAPTURADA && !c.historias.contains(e.id())).toList();
	}

	private static void ouvirHistorias(ServerPlayer p, Visita v, Caderno c) {
		final DadosComercio d = DadosComercio.get();
		final List<Especie> conta = novas(p, c).stream().limit(d.historiasPorConversa() - v.historias).toList();
		if (conta.isEmpty()) {
			mostrar(p, v, new Momento(Fato.POR_HOJE_CHEGA, "historias", 0), Textos.t(v.historias > 0 ? "comercio.mao_cansada" : "comercio.sem_historias"));
			return;
		}
		conta.forEach(e -> c.historias.add(e.id()));
		v.historias += conta.size();
		final int graos = conta.size() * d.historia();
		Papo.guardar(p, graos);
		c.loja(v.loja).carimbar(Dia.hoje(p.level()));
		mostrar(p, v, new Momento(Fato.CONTOU_HISTORIA, "historias", graos), conta.size() == 1 ? Falas.uma("comercio.historia.", p.getRandom(), conta.getFirst().nome())
				: Falas.uma("comercio.historias.", p.getRandom(), conta.size(), conta.getFirst().nome(), conta.getLast().nome()));
	}

	/** Uma vez por dia, de graça: tira o cansaço e o que estiver fazendo mal, e deixa uma palavra boa. */
	private static void benzer(ServerPlayer p, Visita v, Caderno c) {
		if (c.bencao) {
			mostrar(p, v, new Momento(Fato.POR_HOJE_CHEGA, "bencao", 0), Textos.t("comercio.ja_benzeu"));
			return;
		}
		c.bencao = true;
		c.loja(v.loja).carimbar(Dia.hoje(p.level()));
		p.heal(p.getMaxHealth());
		p.getFoodData().eat(20, 0.6f);
		p.clearFire();
		p.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL).toList().forEach(p::removeEffect);
		mostrar(p, v, new Momento(Fato.BENZEU, "bencao", 0), Falas.palavraBoa(p));
	}

	private static void punhado(ServerPlayer p, Visita v) {
		final ItemStack graos = new ItemStack(ModItens.GRAOS);
		final int vale = DadosComercio.get().punhado();
		if (Papo.de(p) < vale)
			naoDeu(p, v, Fato.FALTOU_GRAO, "");
		else if (!cabe(p.getInventory(), graos))
			naoDeu(p, v, Fato.FALTOU_LUGAR, "");
		else {
			Papo.tirar(p, vale);
			p.getInventory().add(graos);
			mostrar(p, v, new Momento(Fato.TIROU_PUNHADO, "", -vale), Component.empty());
		}
	}

	/** Deu negócio: carimba o cartão de freguês, e ela agradece de vez em quando. */
	private static void negocio(ServerPlayer p, Visita v, Momento momento) {
		final DadosComercio d = DadosComercio.get();
		final Caderno.Conta conta = caderno(p).loja(v.loja);
		final boolean diaNovo = conta.carimbar(Dia.hoje(p.level()));
		final int desconto = d.doFregues(conta.dias());
		final Component fala;
		if (diaNovo && !banca(v).sempre().isEmpty() && desconto > d.doFregues(conta.dias() - 1))
			fala = Textos.t("comercio.virou_fregues", desconto);
		else
			fala = diaNovo || p.getRandom().nextInt(4) == 0 ? Falas.obrigado(v.quem.oficio(), p.getRandom()) : Component.empty();
		mostrar(p, v, momento, fala);
	}

	// ---------------------------------------------------------------- a mochila

	/** O que serve de mercadoria: do jeito que veio do mundo. Coisa com nome, encanto ou estampa ninguém vende sem querer. */
	public static Predicate<ItemStack> serve(Lote lote) {
		return pilha -> lote.serve(pilha) && pilha.getComponentsPatch().isEmpty();
	}

	/** Quantas dessas coisas ele tem na mochila e nas mãos. */
	public static int quantos(Player p, Lote lote) {
		final Predicate<ItemStack> serve = serve(lote);
		int n = 0;
		for (int i : LUGARES)
			if (serve.test(p.getInventory().getItem(i)))
				n += p.getInventory().getItem(i).getCount();
		return n;
	}

	private static void tirar(ServerPlayer p, Lote lote) {
		final Predicate<ItemStack> serve = serve(lote);
		int falta = lote.quantos();
		for (int i : LUGARES) {
			final ItemStack pilha = p.getInventory().getItem(i);
			if (falta > 0 && serve.test(pilha)) {
				final int leva = Math.min(falta, pilha.getCount());
				pilha.shrink(leva);
				falta -= leva;
			}
		}
	}

	/** Para o teste: nenhum comerciante conhece este jogador ainda. */
	public static void testeEsquecer(ServerPlayer p) {
		Caderno.esquecer(p);
	}

	/** Para o teste: ele já ganhou os Grãos de boas-vindas, ou ainda não. */
	public static void testeBoasVindas(ServerPlayer p, boolean ganhou) {
		caderno(p).boasVindas = ganhou;
	}

	/** Cabe inteira na mochila? */
	static boolean cabe(Inventory mochila, ItemStack pilha) {
		int cabem = 0;
		for (ItemStack aqui : mochila.getNonEquipmentItems())
			cabem += aqui.isEmpty() ? pilha.getMaxStackSize() : ItemStack.isSameItemSameComponents(aqui, pilha) ? aqui.getMaxStackSize() - aqui.getCount() : 0;
		return cabem >= pilha.getCount();
	}
}
