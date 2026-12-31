package br.galetocraft.itens;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Troca;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fora da Rinha: dar a marmita ou o adereço a um galeto do Bando, tirar dele, e os tratos que agem na hora ({@link Trato}). */
public final class Itens {
	private Itens() {}

	/** Cliente → servidor: o que está nesta mão vai para este galeto. {@code atributo} só serve à Ração de Treino e ao Banho de Folhas. */
	public record Dar(UUID galeto, boolean outraMao, int atributo) implements CustomPacketPayload {
		public static final Type<Dar> TIPO = new Type<>(GaletocraftMod.id("agrado_dar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Dar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Dar::galeto,
				ByteBufCodecs.BOOL, Dar::outraMao, ByteBufCodecs.VAR_INT, Dar::atributo, Dar::new);

		@Override
		public Type<Dar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: o que está neste lugar da mochila vai para este galeto. É o que os botões das telas mandam: nada precisa ir à mão antes. */
	public record DarDaMochila(UUID galeto, int lugar, int atributo) implements CustomPacketPayload {
		public static final Type<DarDaMochila> TIPO = new Type<>(GaletocraftMod.id("agrado_dar_da_mochila"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DarDaMochila> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, DarDaMochila::galeto,
				ByteBufCodecs.VAR_INT, DarDaMochila::lugar, ByteBufCodecs.VAR_INT, DarDaMochila::atributo, DarDaMochila::new);

		@Override
		public Type<DarDaMochila> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: tira deste galeto o que ele leva. */
	public record Tirar(UUID galeto) implements CustomPacketPayload {
		public static final Type<Tirar> TIPO = new Type<>(GaletocraftMod.id("agrado_tirar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tirar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Tirar::galeto,
				Tirar::new);

		@Override
		public Type<Tirar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Dar.TIPO, Dar.CODEC);
		PayloadTypeRegistry.playC2S().register(Tirar.TIPO, Tirar.CODEC);
		PayloadTypeRegistry.playC2S().register(DarDaMochila.TIPO, DarDaMochila.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DarDaMochila.TIPO, (d, ctx) -> {
			if (d.lugar() >= 0 && d.lugar() < ctx.player().getInventory().getContainerSize())
				dar(ctx.player(), d.galeto(), ctx.player().getInventory().getItem(d.lugar()), d.atributo());
		});
		ServerPlayNetworking.registerGlobalReceiver(Dar.TIPO, (d, ctx) -> dar(ctx.player(), d));
		ServerPlayNetworking.registerGlobalReceiver(Tirar.TIPO, (t, ctx) -> tirar(ctx.player(), t.galeto()));
	}

	/** No meio de uma Rinha, da cena do fim ou de uma troca com outro jogador, ninguém mexe no que os galetos levam. */
	private static boolean livre(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && !Troca.trocando(p);
	}

	/** Dá o que está na mão a um galeto do Bando. O que ele levava volta para a mochila. Devolve false se não vale agora. */
	public static boolean dar(ServerPlayer p, Dar d) {
		return dar(p, d.galeto(), p.getItemInHand(d.outraMao() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND), d.atributo());
	}

	/** Igual, com a pilha que se quer dar. */
	public static boolean dar(ServerPlayer p, UUID galeto, ItemStack pilha, int atributo) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.equipe().stream().filter(q -> q.id().equals(galeto)).findFirst().orElse(null);
		if (g == null || !livre(p))
			return false;
		final Trato trato = Trato.de(pilha);
		if (trato != null)
			return tratar(p, eq, g, pilha, trato, atributo);
		final ItemDeRinha novo = ItemDeRinha.de(pilha), antes = g.leva();
		if (novo == null || !novo.agrado() || novo == antes || !novo.serve(g))
			return false;
		EquipeTreinador.gravar(p, eq.mudar(g.id(), q -> q.comAgrado(novo)));
		br.galetocraft.casa.ColoEMontaria.mudou(p, g.id());
		pilha.consume(1, p);
		devolver(p, antes);
		som(p, novo.uso == ItemDeRinha.Uso.MARMITA ? SoundEvents.BUNDLE_INSERT : SoundEvents.ARMOR_EQUIP_LEATHER.value());
		return true;
	}

	/** Um trato que age na hora. O que não faria nada neste galeto não se gasta. */
	private static boolean tratar(ServerPlayer p, EquipeTreinador eq, Guardado g, ItemStack pilha, Trato t, int qual) {
		if (t.escolheAtributo() && (qual < 0 || qual >= Atributo.values().length || !t.serve(g, Atributo.values()[qual])) || !t.serve(g))
			return false;
		if (t.cresce()) {
			pilha.consume(1, p);
			som(p, SoundEvents.GENERIC_EAT.value());
			XpBando.comeu(p, g, t);
			return true;
		}
		final Individuo ind = t.aplicado(g);
		if (t == Trato.RACAO_DE_TREINO)
			ind.ganharTempera(Atributo.values()[qual], Numeros.RACAO_TEMPERA);
		final int saiu = t == Trato.BANHO_DE_FOLHAS ? ind.tirarTempera(Atributo.values()[qual]) : 0;
		EquipeTreinador.gravar(p, eq.mudar(g.id(), q -> q.comIndividuo(ind)));
		pilha.consume(1, p);
		if (saiu > 0) // o resto que não dá uma ração inteira também volta: ninguém perde treino
			p.getInventory().placeItemBackInInventory(new ItemStack(ModItens.RACAO_DE_TREINO, Math.ceilDiv(saiu, Numeros.RACAO_TEMPERA)));
		if (t == Trato.PURPURINA)
			br.galetocraft.casa.ColoEMontaria.mudou(p, g.id());
		som(p, switch (t) {
			case BANHO_DE_FOLHAS -> SoundEvents.PLAYER_SPLASH;
			case PURPURINA -> SoundEvents.AMETHYST_BLOCK_CHIME;
			default -> SoundEvents.GENERIC_EAT.value();
		});
		return true;
	}

	/** O nome deste item no mod ("guizo"), ou "" se ele é de outro lugar. */
	public static String id(ItemStack pilha) {
		final Identifier quem = BuiltInRegistries.ITEM.getKey(pilha.getItem());
		return pilha.isEmpty() || !quem.getNamespace().equals(GaletocraftMod.MOD_ID) ? "" : quem.getPath();
	}

	/** Tira o que ele leva e põe na mochila. Devolve false se não levava nada, ou se não vale agora. */
	public static boolean tirar(ServerPlayer p, UUID id) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.achar(id);
		if (g == null || g.leva() == null || !livre(p))
			return false;
		EquipeTreinador.gravar(p, eq.mudar(id, q -> q.comAgrado(null)));
		br.galetocraft.casa.ColoEMontaria.mudou(p, id);
		devolver(p, g.leva());
		som(p, SoundEvents.BUNDLE_REMOVE_ONE);
		return true;
	}

	/** De volta à mochila do dono (ou aos pés dele, se ela está cheia). Null = o galeto não levava nada. */
	public static void devolver(ServerPlayer p, @Nullable ItemDeRinha item) {
		if (item != null)
			p.getInventory().placeItemBackInInventory(new ItemStack(item.item()));
	}

	private static void som(ServerPlayer p, SoundEvent s) {
		p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 0.8f, 1.1f);
	}
}
