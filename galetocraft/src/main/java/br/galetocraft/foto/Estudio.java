package br.galetocraft.foto;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.foto.Album.Moldura;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Fotografo;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * "Olha o passarinho!" No largo das vilas e das cidades trabalha um fotógrafo, com a máquina de caixote, o pano preto e uma terra pintada
 * atrás do tapete. Um galeto do Bando sobe no tapete e faz a pose que a pessoa escolhe ({@link Sessao}); a foto vai para o {@link Album}.
 * Ele também empresta uma máquina de levar ({@link MaquinaEmprestada}), para fotografar por aí.
 * <p>
 * Aqui estão as portas do estúdio e do álbum.
 */
public final class Estudio {
	/** De que distância do tapete se chama um galeto, em blocos; um pouco mais longe, quem está posando vai embora. */
	public static final double ALCANCE = 9, SAIU = 12;

	/** Servidor → cliente: o estúdio em que se clicou. {@code leva}: a pessoa já está com a máquina emprestada. */
	public record Abrir(BlockPos pano, boolean leva) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("foto_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::pano, ByteBufCodecs.BOOL, Abrir::leva, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: este galeto no tapete, nesta pose. */
	public record Posar(BlockPos pano, UUID galeto, Pose pose) implements CustomPacketPayload {
		public static final Type<Posar> TIPO = new Type<>(GaletocraftMod.id("foto_posar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Posar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Posar::pano, UUIDUtil.STREAM_CODEC, Posar::galeto, Pose.REDE, Posar::pose,
				Posar::new);

		@Override
		public Type<Posar> type() {
			return TIPO;
		}
	}

	/** O que se pede no estúdio, além de posar. */
	public enum Pedido { BATER, EMPRESTAR, SAIR }

	/** Cliente → servidor. */
	public record Pedir(BlockPos pano, Pedido oQue) implements CustomPacketPayload {
		public static final Type<Pedir> TIPO = new Type<>(GaletocraftMod.id("foto_pedir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Pedir::pano,
				ByteBufCodecs.idMapper(i -> Pedido.values()[Math.floorMod(i, Pedido.values().length)], Pedido::ordinal), Pedir::oQue, Pedir::new);

		@Override
		public Type<Pedir> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → cliente: a foto que acabou de sair. Ela é sempre a primeira do rolo.
	 *
	 * @param retrato colou-se sozinha como o retrato da espécie (e {@code cena}, como a cena que ela é)
	 * @param ganhou  a moldura de uma página que ela completou
	 */
	public record Revelou(Foto foto, boolean retrato, boolean cena, Optional<Moldura> ganhou) implements CustomPacketPayload {
		public static final Type<Revelou> TIPO = new Type<>(GaletocraftMod.id("foto_revelou"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Revelou> CODEC = StreamCodec.composite(Foto.REDE, Revelou::foto, ByteBufCodecs.BOOL, Revelou::retrato, ByteBufCodecs.BOOL, Revelou::cena,
				ByteBufCodecs.optional(Moldura.REDE), Revelou::ganhou, Revelou::new);

		@Override
		public Type<Revelou> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: cola esta foto do rolo no álbum, no lugar da que está lá. {@code foto}: a que se via, para o rolo não ter andado no meio. */
	public record Colar(int doRolo, boolean naCena, Foto foto) implements CustomPacketPayload {
		public static final Type<Colar> TIPO = new Type<>(GaletocraftMod.id("foto_colar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Colar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Colar::doRolo, ByteBufCodecs.BOOL, Colar::naCena, Foto.REDE, Colar::foto, Colar::new);

		@Override
		public Type<Colar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: esta moldura no álbum. */
	public record Emoldurar(Moldura qual) implements CustomPacketPayload {
		public static final Type<Emoldurar> TIPO = new Type<>(GaletocraftMod.id("foto_moldura"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Emoldurar> CODEC = StreamCodec.composite(Moldura.REDE, Emoldurar::qual, Emoldurar::new);

		@Override
		public Type<Emoldurar> type() {
			return TIPO;
		}
	}

	/** Só com o mundo aberto: quem está posando em cada estúdio, pelo meio do pano. */
	private static final Map<GlobalPos, Sessao> POSANDO = new HashMap<>();

	private Estudio() {}

	public static void registrar() {
		PanoBlock.registrar();
		MaquinaBlock.registrar();
		Album.registrar();
		MaquinaEmprestada.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playS2C().register(Revelou.TIPO, Revelou.CODEC);
		PayloadTypeRegistry.playC2S().register(Posar.TIPO, Posar.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedir.TIPO, Pedir.CODEC);
		PayloadTypeRegistry.playC2S().register(Colar.TIPO, Colar.CODEC);
		PayloadTypeRegistry.playC2S().register(Emoldurar.TIPO, Emoldurar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Posar.TIPO, (o, ctx) -> posar(ctx.player(), o));
		ServerPlayNetworking.registerGlobalReceiver(Pedir.TIPO, (o, ctx) -> pedir(ctx.player(), o));
		ServerPlayNetworking.registerGlobalReceiver(Colar.TIPO, (o, ctx) -> {
			final Album a = Album.de(ctx.player());
			if (o.doRolo() >= 0 && o.doRolo() < a.rolo().size() && a.rolo().get(o.doRolo()).equals(o.foto()))
				ctx.player().setAttached(Album.TIPO, a.colando(o.doRolo(), o.naCena()));
		});
		ServerPlayNetworking.registerGlobalReceiver(Emoldurar.TIPO, (o, ctx) -> ctx.player().setAttached(Album.TIPO, Album.de(ctx.player()).comMoldura(o.qual())));
		ServerPlayerEvents.LEAVE.register(Estudio::recolher);
		ServerTickEvents.END_SERVER_TICK.register(s -> POSANDO.values().removeIf(x -> !x.tick()));
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			POSANDO.values().forEach(Sessao::fechar);
			POSANDO.clear();
		});
	}

	// ---------------------------------------------------------------- o estúdio

	/** Clicaram no pano, na máquina ou em quem trabalha nela. Sem o fotógrafo ali, não há foto. */
	public static void clicou(ServerPlayer p, BlockPos pano) {
		if (p.isSpectator() || GerenciadorRinhas.emRinha(p) || !(p.level().getBlockEntity(pano) instanceof PanoMemoria))
			return;
		if (Fotografo.noPosto(p.level(), maquina(p.level(), pano)) == null)
			p.displayClientMessage(Textos.t("foto.fechado").withStyle(ChatFormatting.GOLD), true);
		else
			ServerPlayNetworking.send(p, new Abrir(pano, MaquinaEmprestada.leva(p)));
	}

	private static Direction frente(ServerLevel mundo, BlockPos pano) {
		return mundo.getBlockState(pano).getValue(BlocoDoTerreiro.FACING);
	}

	private static BlockPos maquina(ServerLevel mundo, BlockPos pano) {
		return PanoBlock.maquina(PanoBlock.tapete(pano, frente(mundo, pano)), frente(mundo, pano));
	}

	/** Está perto, com o fotógrafo no lugar e sem uma Rinha no meio? */
	private static boolean atende(ServerPlayer p, BlockPos pano) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && p.blockPosition().closerThan(pano, ALCANCE) && p.level().getBlockEntity(pano) instanceof PanoMemoria
				&& Fotografo.noPosto(p.level(), maquina(p.level(), pano)) != null;
	}

	private static void posar(ServerPlayer p, Posar o) {
		if (!atende(p, o.pano()) || !(p.level().getBlockEntity(o.pano()) instanceof PanoMemoria m) || !Pose.DO_ESTUDIO.contains(o.pose()))
			return;
		final Guardado g = EquipeTreinador.de(p).equipe().stream().filter(x -> x.id().equals(o.galeto())).findFirst().orElse(null);
		final GlobalPos la = GlobalPos.of(p.level().dimension(), o.pano());
		final Sessao ja = POSANDO.get(la);
		if (g == null || !Sessao.sabe(g.especie(), o.pose()) || ja != null && ja.quem != p)
			return; // a tela já mostra que é a vez de outra pessoa
		if (ja != null && ja.galeto.id().equals(g.id())) {
			ja.pose(o.pose());
			return;
		}
		if (ja != null && ja.acabouDeChegar())
			return;
		recolher(p);
		final Sessao nova = Sessao.chamar(p, m, g, o.pose());
		if (nova != null)
			POSANDO.put(la, nova);
	}

	private static void pedir(ServerPlayer p, Pedir o) {
		final Sessao ja = POSANDO.get(GlobalPos.of(p.level().dimension(), o.pano()));
		switch (o.oQue()) {
			case SAIR -> recolher(p);
			case BATER -> {
				if (ja != null && ja.quem == p && atende(p, o.pano()))
					ja.bater();
			}
			case EMPRESTAR -> {
				if (atende(p, o.pano()) && !MaquinaEmprestada.leva(p)) {
					final ItemStack nova = new ItemStack(ModItens.MAQUINA_EMPRESTADA);
					if (!p.getInventory().add(nova))
						p.drop(nova, false);
					p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1.2f);
					ServerPlayNetworking.send(p, new Abrir(o.pano(), true));
				}
			}
		}
	}

	/** O galeto que esta pessoa pôs em algum tapete vai embora. */
	private static void recolher(ServerPlayer p) {
		POSANDO.values().removeIf(x -> {
			if (x.quem != p)
				return false;
			x.fechar();
			return true;
		});
	}

	/** Quem posa agora para esta máquina, ou null. */
	public static @Nullable GaloEntity posando(ServerLevel mundo, BlockPos maquina) {
		if (!mundo.isLoaded(maquina) || !mundo.getBlockState(maquina).is(MaquinaBlock.MAQUINA))
			return null;
		final Sessao s = POSANDO.get(GlobalPos.of(mundo.dimension(), PanoBlock.daMaquina(maquina, mundo.getBlockState(maquina).getValue(BlocoDoTerreiro.FACING))));
		return s == null ? null : s.corpo;
	}

	// ---------------------------------------------------------------- a foto

	/** Saiu uma foto: vai para o rolo, cola-se onde faltava, e quem a tirou a vê. */
	static void revelar(ServerPlayer p, Foto f) {
		final Album era = Album.de(p), novo = era.com(f);
		p.setAttached(Album.TIPO, novo);
		Optional<Moldura> ganhou = Optional.empty();
		for (Moldura m : Moldura.values())
			if (novo.ganhou(m) && !era.ganhou(m))
				ganhou = Optional.of(m);
		ServerPlayNetworking.send(p, new Revelou(f, !era.retratos().containsKey(f.especie()), f.cena().filter(c -> !era.cenas().containsKey(c)).isPresent(), ganhou));
	}

	// ---------------------------------------------------------------- para as provas

	public static @Nullable Sessao testeSessao(ServerLevel mundo, BlockPos pano) {
		return POSANDO.get(GlobalPos.of(mundo.dimension(), pano));
	}

	public static void testePosar(ServerPlayer p, BlockPos pano, UUID galeto, Pose pose) {
		posar(p, new Posar(pano, galeto, pose));
	}

	public static void testeRevelar(ServerPlayer p, Foto f) {
		revelar(p, f);
	}

	public static void testeEsquecer(ServerPlayer p) {
		p.removeAttached(Album.TIPO);
	}
}
