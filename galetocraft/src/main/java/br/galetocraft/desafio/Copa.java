package br.galetocraft.desafio;

import br.galetocraft.captura.Escolhido;
import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.desafio.Chave.Vaga;
import br.galetocraft.desafio.TacaBlock.Gravado;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Disputa;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.Competidores;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Copa dos Espantalhos, no largo de toda cidade: oito Bandos, três lutas seguidas, cada uma com um mote. Contra quem joga vêm cópias dos
 * Bandos das outras pessoas deste mundo, estejam elas no jogo ou não (no lugar delas fica um espantalho), e, no que faltar, gente dos povos. Os
 * três motes e quem vem se sabem antes; o Bando volta inteiro a cada luta, e entre uma e outra se escolhem outros três. Perdeu, começa outra
 * quando quiser. Cada prêmio sai uma vez por semana do jogo ({@link CopaRegras}).
 */
public final class Copa {
	private static final CopaRegras N = CopaRegras.N;
	/** O que já saiu nesta semana, somado: os três prêmios e a XP de cada fase ({@code XP << fase}). */
	public static final int SEMIFINAL = 1, VICE = 2, CAMPEAO = 4, XP = 8;
	/** Entre os outros sete, pelo menos um é sempre da própria cidade. */
	private static final int OUTROS = Chave.VAGAS - 1, AMIGOS = OUTROS - 1;

	/** Uma coisa a escolher. */
	private record Coisa(String id, int quantos) {
		static final Codec<Coisa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("id").forGetter(Coisa::id), Codec.INT.fieldOf("quantos").forGetter(Coisa::quantos)).apply(i, Coisa::new));

		ItemStack item() {
			return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)), quantos);
		}
	}

	/**
	 * A Copa de uma pessoa.
	 *
	 * @param chave   a que está no meio, ou a última que acabou
	 * @param onde    a chave da cidade em que ela lutou por último
	 * @param semana  de que semana é o que está em {@code levou}
	 * @param escolha o prêmio que falta escolher; vazio = nenhum
	 */
	private record Livro(Optional<Chave> chave, Optional<GlobalPos> onde, long semana, int levou, int titulos, List<Coisa> escolha) {
		static final Codec<Livro> CODEC = RecordCodecBuilder.create(i -> i.group(Chave.CODEC.lenientOptionalFieldOf("chave").forGetter(Livro::chave),
				GlobalPos.CODEC.lenientOptionalFieldOf("onde").forGetter(Livro::onde), Codec.LONG.optionalFieldOf("semana", -1L).forGetter(Livro::semana), Codec.INT.optionalFieldOf("levou", 0).forGetter(Livro::levou),
				Codec.INT.optionalFieldOf("titulos", 0).forGetter(Livro::titulos), Coisa.CODEC.listOf().optionalFieldOf("escolha", List.of()).forGetter(Livro::escolha)).apply(i, Livro::new));
		static final Livro NOVO = new Livro(Optional.empty(), Optional.empty(), -1, 0, 0, List.of());

		Livro com(Chave c, GlobalPos la) {
			return new Livro(Optional.of(c), Optional.of(la), semana, levou, titulos, escolha);
		}

		Livro naSemana(long agora) {
			return agora == semana ? this : new Livro(chave, onde, agora, 0, titulos, escolha);
		}

		boolean jaLevou(int premio) {
			return (levou & premio) != 0;
		}

		Livro levando(int premio) {
			return new Livro(chave, onde, semana, levou | premio, titulos, escolha);
		}

		Livro campeao() {
			return new Livro(chave, onde, semana, levou, titulos + 1, escolha);
		}

		Livro escolher(List<Coisa> l) {
			return new Livro(chave, onde, semana, levou, titulos, l);
		}
	}

	private static final AttachmentType<Livro> LIVRO = AttachmentRegistry.create(GaletocraftMod.id("copa"), b -> b.persistent(Livro.CODEC).copyOnDeath());

	/** O Bando de alguém, como estava da última vez que a pessoa entrou no jogo, saiu dele ou abriu uma chave. */
	private record Copia(String nome, List<Guardado> trio, long quando) {
		static final Codec<Copia> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Copia::nome), Guardado.CODEC.listOf().fieldOf("trio").forGetter(Copia::trio),
				Codec.LONG.optionalFieldOf("quando", 0L).forGetter(Copia::quando)).apply(i, Copia::new));
	}

	/** Os Bandos de todos, guardados no mundo. */
	private static final AttachmentType<Map<UUID, Copia>> BANDOS = AttachmentRegistry.create(GaletocraftMod.id("copa_bandos"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Copia.CODEC)).initializer(Map::of));

	/** Quem está numa vaga, para a tela: os golpes ficam em segredo, e o nível é o de quem luta contra eles. */
	public record Vista(String nome, String cara, int corpo, Optional<UUID> amigo, List<Ficha> trio) {
		static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Vista::nome, ByteBufCodecs.stringUtf8(64), Vista::cara,
				ByteBufCodecs.VAR_INT, Vista::corpo, UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional), Vista::amigo, Ficha.CODEC.apply(ByteBufCodecs.list(3)), Vista::trio, Vista::new);

		private static Vista de(Vaga v) {
			return new Vista(v.nome(), v.cara(), v.corpo(), v.amigo(), v.trio().stream().map(Ficha::de).toList());
		}
	}

	/**
	 * Servidor → cliente: a chave.
	 *
	 * @param venceu  {@link Chave#venceu}
	 * @param levou   {@link #SEMIFINAL}, {@link #VICE} e {@link #CAMPEAO}, somados: o que já saiu nesta semana
	 * @param faltam  dias até a semana virar
	 * @param escolha os prêmios de escolher; vazio = nenhum esperando
	 * @param voltou  uma luta acabou de acabar: a tela espera a hora e se abre sozinha
	 */
	public record Abrir(BlockPos onde, List<Vista> vagas, List<Mote> motes, List<Integer> venceu, int levou, int faltam, int titulos, List<ItemStack> escolha, boolean voltou) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("copa_abrir"));
		private static final StreamCodec<RegistryFriendlyByteBuf, List<Vista>> VAGAS = Vista.CODEC.apply(ByteBufCodecs.list(Chave.VAGAS));
		private static final StreamCodec<ByteBuf, List<Integer>> VENCEU = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Chave.LUTAS));
		private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> COISAS = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(4));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.of((b, a) -> {
			b.writeBlockPos(a.onde());
			VAGAS.encode(b, a.vagas());
			a.motes().forEach(b::writeEnum);
			VENCEU.encode(b, a.venceu());
			b.writeVarInt(a.levou());
			b.writeVarInt(a.faltam());
			b.writeVarInt(a.titulos());
			COISAS.encode(b, a.escolha());
			b.writeBoolean(a.voltou());
		}, b -> new Abrir(b.readBlockPos(), VAGAS.decode(b), List.of(b.readEnum(Mote.class), b.readEnum(Mote.class), b.readEnum(Mote.class)), VENCEU.decode(b), b.readVarInt(), b.readVarInt(),
				b.readVarInt(), COISAS.decode(b), b.readBoolean()));

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}

		/** A chave, só com o que a tela sabe. */
		public Chave chave() {
			return new Chave(vagas.stream().map(v -> new Vaga(v.nome(), v.cara(), v.corpo(), v.amigo(), List.of())).toList(), motes, venceu);
		}
	}

	public enum Acao { LUTAR, NOVA, LEVAR }

	/** Cliente → servidor. {@code qual}: que prêmio leva; {@code vao}: quem luta, na ordem em que entra. */
	public record Fazer(BlockPos onde, Acao acao, int qual, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Fazer> TIPO = new Type<>(GaletocraftMod.id("copa_fazer"));
		private static final StreamCodec<ByteBuf, List<UUID>> QUEM = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fazer> CODEC = StreamCodec.of((b, f) -> {
			b.writeBlockPos(f.onde());
			b.writeEnum(f.acao());
			b.writeVarInt(f.qual());
			QUEM.encode(b, f.vao());
		}, b -> new Fazer(b.readBlockPos(), b.readEnum(Acao.class), b.readVarInt(), QUEM.decode(b)));

		@Override
		public Type<Fazer> type() {
			return TIPO;
		}
	}

	/** Quem está do outro lado numa luta. Só fica no mundo enquanto ela dura. */
	private static final class Rival extends PovoEntity {
		private final boolean palha;

		private Rival(ServerLevel mundo, Vaga v) {
			super(TIPO, mundo);
			palha = v.copia();
			definir(v.pessoa());
		}

		@Override
		protected InteractionResult mobInteract(Player quem, InteractionHand mao) {
			if (!palha)
				return super.mobInteract(quem, mao);
			dizer(Textos.t("copa.palha"));
			return InteractionResult.SUCCESS;
		}
	}

	// só com o mundo aberto
	/** Quem está lutando na Copa, e contra quem. */
	private static final Map<UUID, Rival> RIVAIS = new HashMap<>();
	/** De quem uma luta acabou de acabar: as dos outros se resolvem, uma por tique, e a tela volta, neste bloco. */
	private static final Map<UUID, BlockPos> VOLTAM = new HashMap<>();

	private Copa() {}

	public static void registrar() {
		CopaBlock.registrar();
		TacaBlock.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Fazer.TIPO, Fazer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Fazer.TIPO, (f, ctx) -> fazer(ctx.player(), f));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> lembrar(conexao.getPlayer()));
		ServerPlayerEvents.LEAVE.register(p -> {
			lembrar(p);
			VOLTAM.remove(p.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(Copa::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			RIVAIS.clear();
			VOLTAM.clear();
		});
		Lugares.fonte((p, saida) -> {
			final Livro b = p.getAttachedOrElse(LIVRO, Livro.NOVO);
			if (b.onde().isPresent() && (!b.escolha().isEmpty() || b.chave().filter(c -> c.viva() && c.vencidas() > 0).isPresent()))
				saida.accept(new Lugares.Lugar("copa", b.onde().get().dimension(), b.onde().get().pos().below(), Textos.t("copa.nome")));
		});
	}

	private static Livro livro(ServerPlayer p) {
		return p.getAttachedOrElse(LIVRO, Livro.NOVO).naSemana(Dia.hoje(p.level()) / N.semana());
	}

	// ---------------------------------------------------------------- os Bandos deste mundo

	/** Guarda o escolhido e mais dois do Bando desta pessoa, para lutarem por ela na Copa dos outros. */
	private static void lembrar(ServerPlayer p) {
		final List<Guardado> trio = Ficha.queExistem(Escolhido.time(p)).stream().limit(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
				.map(g -> new Guardado(g.id(), g.especie(), g.individuo().copia(), Memoria.NOVA.comApelido(g.memoria().apelido()))).toList();
		if (trio.size() == GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
			lembrar(p.level().getServer(), p.getUUID(), new Copia(p.getGameProfile().name(), trio, Dia.hoje(p.level())));
	}

	private static void lembrar(MinecraftServer s, UUID quem, Copia bando) {
		final Map<UUID, Copia> todos = new HashMap<>(s.overworld().getAttachedOrElse(BANDOS, Map.of()));
		todos.put(quem, bando);
		if (todos.size() > N.guarda())
			todos.entrySet().stream().filter(e -> !e.getKey().equals(quem)).min(Comparator.comparingLong(e -> e.getValue().quando())).map(Map.Entry::getKey).ifPresent(todos::remove);
		s.overworld().setAttached(BANDOS, Map.copyOf(todos));
	}

	/** Uma chave nova: até seis cópias dos Bandos dos outros e, no que faltar, gente dos povos. */
	private static Chave nova(ServerPlayer p, BlockPos onde) {
		final Random sorte = new Random(p.getRandom().nextLong());
		final List<Vaga> outros = new ArrayList<>(p.level().getServer().overworld().getAttachedOrElse(BANDOS, Map.of()).entrySet().stream()
				.filter(e -> !e.getKey().equals(p.getUUID()) && Ficha.queExistem(e.getValue().trio()).size() == GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)
				.map(e -> Vaga.de(e.getKey(), e.getValue().nome(), e.getValue().trio())).toList());
		Collections.shuffle(outros, sorte);
		outros.subList(Math.min(AMIGOS, outros.size()), outros.size()).clear();
		final Vila vila = Vilas.daqui(p.level(), onde);
		// posta à mão, fora de uma cidade: a casa é a de um povo qualquer
		final String estilo = vila != null ? vila.estilo() : Povos.todos().get(sorte.nextInt(Povos.todos().size())).id();
		Competidores.chamar(estilo, OUTROS - outros.size(), sorte).forEach(c -> outros.add(Vaga.daVila(c, sorte)));
		return Chave.nova(new Vaga(p.getGameProfile().name(), "", 0, Optional.of(p.getUUID()), List.of()), outros, N.sortearMotes(sorte), sorte);
	}

	// ---------------------------------------------------------------- a tela

	static void abrir(ServerPlayer p, BlockPos onde) {
		if (p.isSpectator() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		if (EquipeTreinador.de(p).equipe().isEmpty())
			Roda.avisar(p, Textos.t("desafio.sem_bando"));
		else
			mostrar(p, onde, false);
	}

	private static void mostrar(ServerPlayer p, BlockPos onde, boolean voltou) {
		lembrar(p);
		VOLTAM.remove(p.getUUID());
		Livro b = livro(p);
		Chave c = b.chave().filter(Chave::inteira).orElseGet(() -> nova(p, onde));
		while (c.porConta() != Chave.FALTA)
			c = resolver(p, c);
		b = b.com(c, GlobalPos.of(p.level().dimension(), onde));
		p.setAttached(LIVRO, b);
		ServerPlayNetworking.send(p, pacote(p, onde, c, b, voltou));
	}

	private static Abrir pacote(ServerPlayer p, BlockPos onde, Chave c, Livro b, boolean voltou) {
		return new Abrir(onde, c.vagas().stream().map(Vista::de).toList(), c.motes(), c.venceu(), b.levou() & (SEMIFINAL | VICE | CAMPEAO),
				N.semana() - (int) Math.floorMod(Dia.hoje(p.level()), (long) N.semana()), b.titulos(), b.escolha().stream().map(Coisa::item).toList(), voltou);
	}

	private static void fazer(ServerPlayer p, Fazer f) {
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || !Escada.podeUsar(p, f.onde()) || !(p.level().getBlockEntity(f.onde()) instanceof CopaMemoria))
			return;
		final Livro b = livro(p);
		switch (f.acao()) {
			case LUTAR -> lutar(p, f.onde(), f.vao());
			case NOVA -> {
				if (b.escolha().isEmpty() && (b.chave().isEmpty() || !b.chave().get().viva())) {
					p.setAttached(LIVRO, b.com(nova(p, f.onde()), GlobalPos.of(p.level().dimension(), f.onde())));
					mostrar(p, f.onde(), false);
				}
			}
			case LEVAR -> {
				if (f.qual() < 0 || f.qual() >= b.escolha().size())
					return;
				final ItemStack i = b.escolha().get(f.qual()).item();
				p.setAttached(LIVRO, b.escolher(List.of()));
				dar(p, "copa.premio.escolhido", i);
				mostrar(p, f.onde(), false);
			}
		}
	}

	// ---------------------------------------------------------------- as lutas

	/** Uma das lutas dos outros, por conta, no nível de quem joga. */
	private static Chave resolver(ServerPlayer p, Chave c) {
		final int luta = c.porConta(), nivel = TrioDaEscada.nivel(EquipeTreinador.de(p).equipe());
		final int[] l = c.lados(luta);
		final boolean primeiro = Disputa.vence(CopaRegras.noNivel(c.vagas().get(l[0]).trio(), nivel), CopaRegras.noNivel(c.vagas().get(l[1]).trio(), nivel), c.motes().get(Chave.fase(luta)), p.getRandom());
		return c.com(luta, l[primeiro ? 0 : 1]);
	}

	private static void lutar(ServerPlayer p, BlockPos onde, List<UUID> vao) {
		final Livro b = livro(p);
		final Chave c = b.chave().orElse(null);
		if (c == null || c.adversario() == Chave.FALTA || !b.escolha().isEmpty())
			return;
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final List<Guardado> seus = vao.stream().distinct().map(eq::achar).filter(Objects::nonNull).toList();
		if (seus.isEmpty())
			return;
		// a roda se abre para o meio do largo, com o espantalho às costas de quem luta
		final Vec3 pe = p.position(), lugar = Roda.abrir(p, pe.add(pe.subtract(Vec3.atBottomCenterOf(onde))), true);
		if (lugar == null)
			return;
		final int fase = c.vencidas();
		final String qual = Chave.NOMES.get(fase);
		final Vaga ele = c.vagas().get(c.adversario());
		final Rival rival = new Rival(p.level(), ele);
		final Desafio d = new Desafio(Desafio.Tipo.COPA, ele.nome(), ele.nome(), CopaRegras.noNivel(ele.trio(), TrioDaEscada.nivel(seus)))
				.falando(Textos.em(p, "copa.abertura." + qual, ele.nome())).aoVencer(Textos.em(p, "copa.venceu." + qual, ele.nome()))
				.nofim(Textos.em(p, "copa.perdeu", ele.nome()), Textos.em(p, "copa.largou", ele.nome()))
				.comandadoPor(N.fases().get(fase)).comMote(c.motes().get(fase), null).com(rival).em(lugar).aoTerminar(r -> acabou(r, onde));
		if (ele.copia())
			d.falando(Textos.em(p, "copa.abertura.amigo", ele.nome()));
		if (b.jaLevou(XP << fase))
			d.semXp().semTempera();
		if (!GerenciadorRinhas.iniciar(p, d, seus.stream().map(Guardado::id).toList()))
			return;
		p.level().addFreshEntity(rival); // já no lugar dele, atrás do galeto que manda
		p.level().sendParticles(Miudos.NUVEM, rival.getX(), rival.getY() + 1, rival.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
		RIVAIS.put(p.getUUID(), rival);
	}

	private static void tick(MinecraftServer s) {
		RIVAIS.entrySet().removeIf(e -> {
			final ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (p != null && GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCenaCom(e.getValue()))
				return false;
			final Rival r = e.getValue();
			if (r.isAlive() && r.level() instanceof ServerLevel m) {
				m.sendParticles(Miudos.NUVEM, r.getX(), r.getY() + 1, r.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
				r.discard();
			}
			return true;
		});
		for (UUID id : List.copyOf(VOLTAM.keySet())) {
			final ServerPlayer p = s.getPlayerList().getPlayer(id);
			final BlockPos onde = VOLTAM.get(id);
			if (p == null || p.isRemoved() || GerenciadorRinhas.emRinha(p)) {
				VOLTAM.remove(id);
				continue;
			}
			final Livro b = livro(p);
			if (b.chave().isPresent() && b.chave().get().porConta() != Chave.FALTA) {
				p.setAttached(LIVRO, b.com(resolver(p, b.chave().get()), GlobalPos.of(p.level().dimension(), onde)));
				return; // uma por tique, no servidor inteiro
			}
			if (GerenciadorRinhas.emCena(p))
				continue;
			if (Escada.podeUsar(p, onde))
				mostrar(p, onde, true);
			else
				VOLTAM.remove(id);
		}
	}

	/** Só não conta a luta que o próprio mundo atrapalhou ({@link Escada}). */
	private static void acabou(EventosRinha.Resultado r, BlockPos onde) {
		final ServerPlayer p = r.jogador();
		Livro b = livro(p);
		if (b.chave().isEmpty() || b.chave().get().adversario() == Chave.FALTA)
			return;
		final boolean aqui = p.connection.isAcceptingMessages() && p.isAlive();
		if (aqui)
			VOLTAM.put(p.getUUID(), onde);
		if (r.fim() == EventosRinha.Fim.INTERROMPIDA && aqui && Escada.podeUsar(p, onde)) {
			GerenciadorRinhas.dizer(p, Textos.t("copa.nao_valeu").withStyle(ChatFormatting.GRAY));
			return;
		}
		final Chave c = b.chave().get();
		final int fase = c.vencidas(), contra = c.adversario();
		b = b.com(c.com(Chave.minha(fase), r.venceu() ? 0 : contra), GlobalPos.of(p.level().dimension(), onde));
		if (r.venceu())
			b = b.levando(XP << fase);
		p.setAttached(LIVRO, b);
		final Vaga ele = c.vagas().get(contra);
		if (r.venceu() && fase == 0)
			premio(p, SEMIFINAL, "copa.premio.semifinal", ele, "semifinal", null);
		else if (!r.venceu() && fase == Chave.FASES - 1)
			premio(p, VICE, "copa.premio.vice", ele, "vice", "escolha_do_vice");
		else if (r.venceu() && fase == Chave.FASES - 1)
			campeao(p, r, ele, onde);
	}

	// ---------------------------------------------------------------- os prêmios

	/** O prêmio de uma fase, se ele ainda não saiu nesta semana. */
	private static void premio(ServerPlayer p, int qual, String chave, Vaga ele, String leva, @Nullable String escolhe) {
		final Livro b = livro(p);
		if (b.jaLevou(qual))
			return;
		p.setAttached(LIVRO, (escolhe == null ? b : b.escolher(coisas(p, ele, escolhe))).levando(qual));
		dar(p, chave, coisas(p, ele, leva).stream().map(Coisa::item).toArray(ItemStack[]::new));
	}

	private static void campeao(ServerPlayer p, EventosRinha.Resultado r, Vaga ele, BlockPos onde) {
		final Livro b = livro(p);
		final Guardado ultimo = r.lutaram().stream().filter(g -> g.id().equals(r.sobra().emCampo())).findFirst().orElse(r.lutaram().getFirst());
		final Gravado gravado = Gravado.de(p.getGameProfile().name(), ultimo);
		if (p.level().getBlockEntity(onde) instanceof CopaMemoria m)
			m.campeao(gravado);
		p.level().getServer().getPlayerList().getPlayers().stream().filter(o -> o != p)
				.forEach(o -> o.displayClientMessage(Textos.t("copa.campeao.todos", p.getName(), gravado.galeto()).withStyle(ChatFormatting.GOLD), false));
		if (b.jaLevou(CAMPEAO)) {
			p.setAttached(LIVRO, b.campeao());
			GerenciadorRinhas.dizer(p, Textos.t("copa.premio.de_novo").withStyle(ChatFormatting.GOLD));
			return;
		}
		p.setAttached(LIVRO, b.campeao().levando(CAMPEAO).escolher(coisas(p, ele, "escolha_do_campeao")));
		final ItemStack taca = TacaBlock.gravada(gravado);
		// a estátua de quem deu o último golpe; se ela já está no livro, a de outro do time
		final String estatua = Stream.concat(Stream.of(ultimo), r.lutaram().stream()).map(Guardado::especie).filter(e -> br.galetocraft.trabalho.obra.Livro.ganharEstatua(p, e)).findFirst().orElse(null);
		if (estatua != null)
			dar(p, "copa.premio.campeao", Plantas.nome(Plantas.estatua(estatua)), taca);
		else
			dar(p, "copa.premio.campeao.sem_estatua", Stream.concat(Stream.of(taca), coisas(p, ele, "sem_estatua").stream().map(Coisa::item)).toArray(ItemStack[]::new));
		Trofeus.ganhar(p, "copa");
	}

	/** As coisas de um prêmio, já sorteadas. Os pratos são do povo de quem estava do outro lado; de um amigo, os de um povo qualquer. */
	private static List<Coisa> coisas(ServerPlayer p, Vaga ele, String premio) {
		final PovoDoMundo dele = Povos.de(Pessoa.povo(ele.cara())), povo = dele != null ? dele : Povos.todos().get(p.getRandom().nextInt(Povos.todos().size()));
		return N.premios().get(premio).entrySet().stream().map(e -> new Coisa(switch (e.getKey()) {
			case "prato" -> povo.prato().id();
			case "adereco" -> sorteado(p, ItemDeRinha.Uso.ADERECO);
			case "marmita" -> sorteado(p, ItemDeRinha.Uso.MARMITA);
			default -> e.getKey();
		}, e.getValue())).toList();
	}

	private static String sorteado(ServerPlayer p, ItemDeRinha.Uso uso) {
		final List<ItemDeRinha> l = Stream.of(ItemDeRinha.values()).filter(i -> i.uso == uso && i.deLuta() && !i.exclusivo()).toList();
		return l.get(p.getRandom().nextInt(l.size())).id;
	}

	private static void dar(ServerPlayer p, String chave, ItemStack... coisas) {
		dar(p, chave, null, coisas);
	}

	/** Dá estas coisas e diz quais são: "3 × Pena do Vento, Buuz". */
	private static void dar(ServerPlayer p, String chave, @Nullable Component mais, ItemStack... coisas) {
		final MutableComponent nomes = Component.empty();
		for (ItemStack i : coisas) {
			if (!nomes.getSiblings().isEmpty())
				nomes.append(", ");
			nomes.append(i.getCount() == 1 ? i.getHoverName() : Component.literal(i.getCount() + " × ").append(i.getHoverName()));
		}
		for (ItemStack i : coisas)
			p.getInventory().placeItemBackInInventory(i.copy());
		p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1);
		Recados.avisar(p, Recados.Assunto.TROFEU, mais == null ? Textos.t(chave, nomes) : Textos.t(chave, nomes, mais), ChatFormatting.GOLD, false, null);
	}

	// ---------------------------------------------------------------- para o teste automático

	/** Como se esta pessoa nunca tivesse visto uma Copa, num mundo sem o Bando de mais ninguém. */
	public static void testeEsquecer(ServerPlayer p) {
		p.removeAttached(LIVRO);
		p.level().getServer().overworld().removeAttached(BANDOS);
		VOLTAM.remove(p.getUUID());
	}

	public static @Nullable Chave testeChave(ServerPlayer p) {
		return p.getAttachedOrElse(LIVRO, Livro.NOVO).chave().orElse(null);
	}

	/** O Bando de alguém que já jogou neste mundo. */
	public static void testeLembrar(ServerPlayer p, UUID quem, String nome, List<Guardado> trio) {
		lembrar(p.level().getServer(), quem, new Copia(nome, trio, Dia.hoje(p.level())));
	}

	/** De quem o mundo lembra o Bando. */
	public static List<String> testeLembrados(ServerPlayer p) {
		return p.level().getServer().overworld().getAttachedOrElse(BANDOS, Map.of()).values().stream().map(Copia::nome).sorted().toList();
	}

	/** A primeira luta passa a ser contra uma das cópias da chave. */
	public static void testeCopiaPrimeiro(ServerPlayer p) {
		final Livro b = livro(p);
		final Chave c = b.chave().orElseThrow();
		final List<Vaga> l = new ArrayList<>(c.vagas());
		Collections.swap(l, 1, l.indexOf(l.stream().skip(1).filter(Vaga::copia).findFirst().orElseThrow()));
		p.setAttached(LIVRO, b.com(new Chave(List.copyOf(l), c.motes(), c.venceu()), b.onde().orElseThrow()));
	}

	/** Quem está do outro lado da luta desta pessoa. */
	public static @Nullable PovoEntity testeRival(ServerPlayer p) {
		return RIVAIS.get(p.getUUID());
	}

	/** Uma chave para abrir numa tela: com estas lutas já resolvidas, isto já levado e, se não for vazio, este prêmio por escolher. */
	public static Abrir testeMostra(ServerPlayer p, BlockPos onde, List<Integer> venceu, int levou, int titulos, String premio) {
		final Chave c = nova(p, onde);
		return pacote(p, onde, new Chave(c.vagas(), c.motes(), venceu), new Livro(Optional.empty(), Optional.empty(), 0, levou, titulos, premio.isEmpty() ? List.of() : coisas(p, c.vagas().get(1), premio)), false);
	}
}
