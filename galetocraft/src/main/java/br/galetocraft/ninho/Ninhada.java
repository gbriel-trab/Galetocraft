package br.galetocraft.ninho;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.jogador.Recados.Assunto;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mato.Milho;
import br.galetocraft.mato.Trilha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Os ovos de uma pessoa ({@link Ovo}), salvos nela: o ninho no mundo só mostra. O tempo do ovo é o relógio do mundo, então ele
 * continua chocando com a pessoa longe; quando fica pronto, avisa e espera por ela. O servidor confere todo pedido com as mesmas
 * contas que a tela mostra ({@link NinhoRegras}).
 */
public final class Ninhada {
	private static final Codec<List<Ovo>> CODEC = Ovo.CODEC.listOf();
	private static final AttachmentType<List<Ovo>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("ninhada"),
			b -> b.persistent(CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	/** O que esquenta um ninho; o que acende e apaga só conta aceso. */
	private static final TagKey<Block> CALOR = TagKey.create(Registries.BLOCK, GaletocraftMod.id("esquenta_ninho"));
	/** Até onde o braço alcança o ninho, em blocos. */
	private static final double ALCANCE = 8;
	/** De quanto em quanto tempo se conferem os ovos, e o calor em volta deles, em ticks. */
	private static final int CONFERE = 20, CONFERE_CALOR = 100;

	private Ninhada() {}

	// ---------------------------------------------------------------- pacotes

	/** Servidor → cliente: abre a tela deste ninho dele. O resto o cliente já sabe. */
	public record Abrir(BlockPos onde) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("ninho_abrir"));
		static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::onde, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: este casal põe um ovo neste ninho. */
	public record Botar(BlockPos onde, UUID mae, UUID pai) implements CustomPacketPayload {
		public static final Type<Botar> TIPO = new Type<>(GaletocraftMod.id("ninho_botar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Botar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Botar::onde, UUIDUtil.STREAM_CODEC, Botar::mae,
				UUIDUtil.STREAM_CODEC, Botar::pai, Botar::new);

		@Override
		public Type<Botar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a quem o filhote puxa ({@code atributo}, da mãe ou do pai). */
	public record Puxar(UUID ovo, int atributo, boolean daMae) implements CustomPacketPayload {
		public static final Type<Puxar> TIPO = new Type<>(GaletocraftMod.id("ninho_puxar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Puxar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Puxar::ovo, ByteBufCodecs.VAR_INT, Puxar::atributo,
				ByteBufCodecs.BOOL, Puxar::daMae, Puxar::new);

		@Override
		public Type<Puxar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: quem ensina um golpe ao filhote antes de ele nascer, e qual ("" = ninguém). */
	public record Ensinar(UUID ovo, UUID professor, String golpe) implements CustomPacketPayload {
		public static final Type<Ensinar> TIPO = new Type<>(GaletocraftMod.id("ninho_ensinar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Ensinar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Ensinar::ovo, UUIDUtil.STREAM_CODEC, Ensinar::professor,
				ByteBufCodecs.stringUtf8(64), Ensinar::golpe, Ensinar::new);

		@Override
		public Type<Ensinar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: abre este ovo, que já está pronto. */
	public record Nascer(UUID ovo) implements CustomPacketPayload {
		public static final Type<Nascer> TIPO = new Type<>(GaletocraftMod.id("ninho_nascer"));
		static final StreamCodec<RegistryFriendlyByteBuf, Nascer> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Nascer::ovo, Nascer::new);

		@Override
		public Type<Nascer> type() {
			return TIPO;
		}
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Ovos no ninho: {}", TIPO);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Botar.TIPO, Botar.CODEC);
		PayloadTypeRegistry.playC2S().register(Puxar.TIPO, Puxar.CODEC);
		PayloadTypeRegistry.playC2S().register(Ensinar.TIPO, Ensinar.CODEC);
		PayloadTypeRegistry.playC2S().register(Nascer.TIPO, Nascer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Botar.TIPO, (p, ctx) -> botar(ctx.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(Puxar.TIPO, (p, ctx) -> puxar(ctx.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(Ensinar.TIPO, (p, ctx) -> ensinar(ctx.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(Nascer.TIPO, (p, ctx) -> nascer(ctx.player(), p));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % CONFERE == 0)
				s.getPlayerList().getPlayers().forEach(p -> conferir(p, s.getTickCount() % CONFERE_CALOR == 0));
		});
		Lugares.fonte(Ninhada::noMapa);
	}

	// ---------------------------------------------------------------- os ovos

	public static List<Ovo> de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	/** O ovo que está neste ninho (null = nenhum dele). */
	public static @Nullable Ovo em(Player jogador, GlobalPos ninho) {
		return de(jogador).stream().filter(o -> o.onde().filter(ninho::equals).isPresent()).findFirst().orElse(null);
	}

	/** O ovo que esta fêmea já está chocando (null = nenhum). */
	public static @Nullable Ovo choca(Player jogador, UUID mae) {
		return de(jogador).stream().filter(o -> o.mae().id().equals(mae)).findFirst().orElse(null);
	}

	private static void gravar(ServerPlayer jogador, List<Ovo> ovos) {
		jogador.setAttached(TIPO, List.copyOf(ovos));
	}

	/** Muda um ovo; o que não mudou de verdade não é gravado nem mandado de novo. */
	private static void mudar(ServerPlayer jogador, UUID qual, UnaryOperator<Ovo> mudanca) {
		final List<Ovo> antes = de(jogador), depois = antes.stream().map(o -> o.id().equals(qual) ? mudanca.apply(o) : o).toList();
		if (Stream.iterate(0, i -> i < antes.size(), i -> i + 1).anyMatch(i -> antes.get(i) != depois.get(i)))
			gravar(jogador, depois);
	}

	/** Só para as cenas de teste. */
	public static void testeMudar(ServerPlayer jogador, UUID qual, UnaryOperator<Ovo> mudanca) {
		mudar(jogador, qual, mudanca);
		conferir(jogador, true);
	}

	/** Só para as cenas de teste: um ovo destes dois neste ninho, sem milho e sem perguntar nada. */
	public static void testePor(ServerPlayer jogador, BlockPos onde, Guardado mae, Guardado pai) {
		final NinhoMemoria ninho = (NinhoMemoria) jogador.level().getBlockEntity(onde);
		ninho.tomarPosse(jogador);
		final Ovo ovo = Ovo.de(mae, pai);
		gravar(jogador, List.of(ovo));
		por(jogador, ovo, ninho);
	}

	/** Só para as cenas de teste. */
	public static void testeEsvaziar(ServerPlayer jogador) {
		gravar(jogador, List.of());
	}

	private static @Nullable Ovo achar(Player jogador, UUID id) {
		return de(jogador).stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
	}

	/** Tem lugar para mais um ovo e um casal que o ponha? */
	public static boolean temCasal(Player jogador) {
		if (de(jogador).size() >= NinhoRegras.N.ovos())
			return false;
		final List<Especie> maes = new ArrayList<>(), pais = new ArrayList<>();
		for (Guardado g : EquipeTreinador.de(jogador).todos()) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e != null && NinhoRegras.fazNinho(e) && choca(jogador, g.id()) == null)
				(g.individuo().sexo() == Sexo.FEMEA ? maes : pais).add(e);
		}
		return maes.stream().distinct().anyMatch(m -> pais.stream().distinct().anyMatch(p -> NinhoRegras.combinam(m, p)));
	}

	/** Um ovo dele que já pode abrir (null = nenhum). */
	public static @Nullable Ovo pronto(Player jogador) {
		return de(jogador).stream().filter(o -> o.pronto(agora(jogador.level()))).findFirst().orElse(null);
	}

	/** O relógio dos ovos: o mesmo em todos os mundos, e anda com a pessoa longe. */
	public static long agora(net.minecraft.world.level.Level mundo) {
		return mundo.getGameTime();
	}

	/** Quem pode ensinar o primeiro golpe: a mãe e o pai, como estavam quando puseram o ovo, e o resto do Bando de hoje. */
	public static List<Guardado> professores(EquipeTreinador equipe, Ovo ovo) {
		final List<Guardado> l = new ArrayList<>(List.of(ovo.mae(), ovo.pai()));
		equipe.equipe().stream().filter(g -> !g.id().equals(ovo.mae().id()) && !g.id().equals(ovo.pai().id())).forEach(l::add);
		return l;
	}

	// ---------------------------------------------------------------- o tempo passa

	/** O ninho ainda está lá? Há fogo perto? Já dá para abrir? */
	private static void conferir(ServerPlayer p, boolean olharCalor) {
		for (Ovo o : de(p)) {
			final GlobalPos onde = o.onde().orElse(null);
			final ServerLevel mundo = onde == null ? null : p.level().getServer().getLevel(onde.dimension());
			if (mundo == null)
				continue;
			final long agora = agora(mundo);
			if (mundo.hasChunkAt(onde.pos())) {
				if (!(mundo.getBlockEntity(onde.pos()) instanceof NinhoMemoria ninho) || !ninho.ehDe(p)) {
					perdeuONinho(p, onde);
					continue;
				}
				if (olharCalor)
					mudar(p, o.id(), x -> x.comCalor(agora, quente(mundo, onde.pos(), o)));
				ninho.mostrar(retrato(achar(p, o.id())));
			}
			if (!o.avisado() && achar(p, o.id()).pronto(agora)) {
				mudar(p, o.id(), Ovo::comAviso);
				final Component texto = Textos.t("ninho.pronto", DadosGaletocraft.get().especie(o.especie()).nome());
				GerenciadorRinhas.dizer(p, texto.copy().withStyle(ChatFormatting.GOLD));
				Recados.guardarEm(p, Assunto.NINHO, texto, onde);
			}
		}
	}

	private static NinhoMemoria.Visto retrato(Ovo o) {
		return new NinhoMemoria.Visto(o.especie(), o.pronto(), 0);
	}

	/** A mãe é de Fogo, há fogo encostado ou um galeto de Fogo por perto? */
	private static boolean quente(ServerLevel mundo, BlockPos ninho, Ovo ovo) {
		if (NinhoRegras.esquenta(DadosGaletocraft.get().especie(ovo.mae().especie())))
			return true;
		final int r = NinhoRegras.N.raio();
		for (BlockPos b : BlockPos.betweenClosed(ninho.offset(-r, -1, -r), ninho.offset(r, 1, r))) {
			if (!mundo.isLoaded(b)) // na beira do que está carregado, não se carrega mais mundo só para isto
				continue;
			final BlockState e = mundo.getBlockState(b);
			if (e.is(CALOR) && e.getValueOrElse(BlockStateProperties.LIT, true))
				return true;
		}
		return !mundo.getEntitiesOfClass(GaloEntity.class, new AABB(ninho).inflate(NinhoRegras.N.raioDoGaleto()), g -> g.isAlive() && g.dadosEspecie() != null
				&& NinhoRegras.esquenta(g.dadosEspecie())).isEmpty();
	}

	/** O ninho deste lugar acabou: o ovo que estava nele fica guardado. */
	static void perdeuONinho(ServerPlayer p, GlobalPos onde) {
		final Ovo o = em(p, onde);
		if (o == null)
			return;
		mudar(p, o.id(), x -> x.semNinho(agora(p.level())));
		p.displayClientMessage(Textos.t("ninho.guardado").withStyle(ChatFormatting.GOLD), false);
	}

	/** Põe neste ninho vazio o primeiro ovo guardado, se há um. */
	static void acomodar(ServerPlayer p, NinhoMemoria ninho) {
		if (em(p, ninho.lugar()) != null)
			return;
		de(p).stream().filter(o -> o.onde().isEmpty()).findFirst().ifPresent(o -> {
			por(p, o, ninho);
			p.displayClientMessage(Textos.t("ninho.acomodou"), true);
		});
	}

	private static void por(ServerPlayer p, Ovo ovo, NinhoMemoria ninho) {
		final ServerLevel mundo = p.level();
		mudar(p, ovo.id(), o -> o.noNinho(ninho.lugar(), agora(mundo), quente(mundo, ninho.getBlockPos(), ovo)));
		ninho.mostrar(retrato(achar(p, ovo.id())));
		mundo.playSound(null, ninho.getBlockPos(), SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 0.9f, 0.9f);
	}

	/** No mapa dele, os ninhos com ovo. */
	private static void noMapa(ServerPlayer p, Consumer<Lugar> saida) {
		for (Ovo o : de(p))
			o.onde().ifPresent(onde -> saida.accept(new Lugar("ninho", onde.dimension(), onde.pos(),
					Textos.t(o.pronto(agora(p.level())) ? "mapa.lugar.ninho.pronto" : "mapa.lugar.ninho", DadosGaletocraft.get().especie(o.especie()).nome()))));
	}

	// ---------------------------------------------------------------- o que a pessoa pede

	/** Tocou no ninho. O que ninguém tomou (posto por comando) fica com o primeiro que mexe. */
	static void tocar(ServerPlayer p, NinhoMemoria ninho) {
		if (ninho.dono() == null)
			ninho.tomarPosse(p);
		if (!ninho.ehDe(p)) {
			p.displayClientMessage(ninho.ovo().vazio() ? Textos.t("ninho.de_outro", ninho.nomeDoDono())
					: Textos.t("ninho.de_outro.ovo", DadosGaletocraft.get().especie(ninho.ovo().especie()).nome(), ninho.nomeDoDono()), true);
			return;
		}
		if (Choca.abrindo(ninho)) // está se partindo agora
			return;
		if (em(p, ninho.lugar()) == null) // o servidor parou no meio de um nascimento: sobrou o desenho
			ninho.mostrar(NinhoMemoria.Visto.NENHUM);
		acomodar(p, ninho);
		ServerPlayNetworking.send(p, new Abrir(ninho.getBlockPos()));
	}

	private static boolean pode(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p);
	}

	private static @Nullable NinhoMemoria ninhoDele(ServerPlayer p, BlockPos onde) {
		return p.blockPosition().closerThan(onde, ALCANCE) && p.level().getBlockEntity(onde) instanceof NinhoMemoria n && n.ehDe(p) ? n : null;
	}

	/** O casal come o milho e põe o ovo. Devolve false se o pedido não vale agora. */
	public static boolean botar(ServerPlayer p, Botar pedido) {
		final NinhoMemoria ninho = pode(p) ? ninhoDele(p, pedido.onde()) : null;
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado mae = eq.achar(pedido.mae()), pai = eq.achar(pedido.pai());
		if (ninho == null || !ninho.ovo().vazio() || em(p, ninho.lugar()) != null || mae == null || pai == null || NinhoRegras.recusa(mae, pai) != null
				|| de(p).size() >= NinhoRegras.N.ovos() || choca(p, mae.id()) != null || !comerMilho(p))
			return false;
		Ovo ovo = Ovo.de(mae, pai);
		ovo = ovo.faltando(NinhoRegras.demora(DadosGaletocraft.get().especie(ovo.especie()), p));
		gravar(p, Stream.concat(de(p).stream(), Stream.of(ovo)).toList());
		por(p, ovo, ninho);
		final var meio = pedido.onde().getBottomCenter();
		p.level().sendParticles(ParticleTypes.HEART, meio.x, meio.y + 0.9, meio.z, 5, 0.35, 0.2, 0.35, 0);
		return true;
	}

	/** Quantas espigas ele leva. */
	public static int milho(Player p) {
		return p.getInventory().countItem(Milho.ESPIGA);
	}

	private static boolean comerMilho(ServerPlayer p) {
		if (p.hasInfiniteMaterials())
			return true;
		if (milho(p) < NinhoRegras.N.milho())
			return false;
		p.getInventory().clearOrCountMatchingItems(i -> i.is(Milho.ESPIGA), NinhoRegras.N.milho(), p.inventoryMenu.getCraftSlots());
		return true;
	}

	public static boolean puxar(ServerPlayer p, Puxar pedido) {
		if (achar(p, pedido.ovo()) == null || pedido.atributo() < 0 || pedido.atributo() >= Atributo.values().length)
			return false;
		mudar(p, pedido.ovo(), o -> o.puxando(pedido.atributo(), pedido.daMae()));
		return true;
	}

	public static boolean ensinar(ServerPlayer p, Ensinar pedido) {
		final Ovo ovo = achar(p, pedido.ovo());
		final Guardado quem = ovo == null ? null : professores(EquipeTreinador.de(p), ovo).stream().filter(g -> g.id().equals(pedido.professor())).findFirst().orElse(null);
		if (quem == null || !pedido.golpe().isEmpty() && Compadres.ensina(quem, NinhoRegras.aluno(ovo)).stream().noneMatch(i -> i.id().equals(pedido.golpe())))
			return false;
		mudar(p, ovo.id(), o -> o.aprendendo(quem, pedido.golpe()));
		return true;
	}

	/** Abre o ovo: o filhote já entra no Bando (ou no Plantel), e a cena acontece no ninho ({@link Choca}). */
	public static boolean nascer(ServerPlayer p, Nascer pedido) {
		final Ovo ovo = pode(p) ? achar(p, pedido.ovo()) : null;
		if (ovo == null || !ovo.pronto(agora(p.level())) || ovo.puxou() < 0 || !ovo.onde().get().dimension().equals(p.level().dimension()))
			return false;
		final NinhoMemoria ninho = ninhoDele(p, ovo.onde().get().pos());
		if (ninho == null)
			return false;
		final Especie esp = DadosGaletocraft.get().especie(ovo.especie());
		final Guardado filhote = NinhoRegras.filhote(ovo, p.getRandom()).comMemoria(Memoria.deHoje(p));
		final EquipeTreinador depois = EquipeTreinador.de(p).comCapturado(filhote);
		gravar(p, de(p).stream().filter(o -> !o.id().equals(ovo.id())).toList());
		EquipeTreinador.gravar(p, depois);
		Descobertas.capturar(p, esp, filhote.individuo());
		Trilha.nasceu(p, filhote.linhagem().temAvos());
		Choca.nascer(p, ninho, filhote, padrinho(p, ovo), Textos.t(depois.foiParaEquipe(filhote) ? "ninho.nasceu.bando" : "ninho.nasceu.plantel", Apelidos.nome(filhote)));
		return true;
	}

	private static @Nullable Guardado padrinho(ServerPlayer p, Ovo ovo) {
		return ovo.padrinho() ? Optional.ofNullable(EquipeTreinador.de(p).achar(ovo.escolha().professor().get())).orElse(null) : null;
	}
}
