package br.galetocraft.itens;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Troca;
import br.galetocraft.registro.ModItens;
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
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fora da Rinha: dar a marmita ou o adereço a um galeto do Bando, tirar dele, e a Ração de Treino. */
public final class Itens {
	private Itens() {}

	/** Cliente → servidor: o que está nesta mão vai para este galeto. {@code atributo} só serve à Ração de Treino. */
	public record Dar(UUID galeto, boolean outraMao, int atributo) implements CustomPacketPayload {
		public static final Type<Dar> TIPO = new Type<>(GaletocraftMod.id("agrado_dar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Dar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Dar::galeto,
				ByteBufCodecs.BOOL, Dar::outraMao, ByteBufCodecs.VAR_INT, Dar::atributo, Dar::new);

		@Override
		public Type<Dar> type() {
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
		ServerPlayNetworking.registerGlobalReceiver(Dar.TIPO, (d, ctx) -> dar(ctx.player(), d));
		ServerPlayNetworking.registerGlobalReceiver(Tirar.TIPO, (t, ctx) -> tirar(ctx.player(), t.galeto()));
	}

	/** No meio de uma Rinha, da cena do fim ou de uma troca com outro jogador, ninguém mexe no que os galetos levam. */
	private static boolean livre(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && !Troca.trocando(p);
	}

	/** Dá o que está na mão a um galeto do Bando. O que ele levava volta para a mochila. Devolve false se não vale agora. */
	public static boolean dar(ServerPlayer p, Dar d) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.equipe().stream().filter(q -> q.id().equals(d.galeto())).findFirst().orElse(null);
		final ItemStack pilha = p.getItemInHand(d.outraMao() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (g == null || !livre(p))
			return false;
		if (pilha.is(ModItens.RACAO_DE_TREINO))
			return treinar(p, eq, g, pilha, d.atributo());
		final ItemDeRinha novo = ItemDeRinha.de(pilha), antes = g.leva();
		if (novo == null || !novo.agrado() || novo == antes || !novo.serve(g))
			return false;
		EquipeTreinador.gravar(p, eq.mudar(g.id(), q -> q.comAgrado(novo)));
		pilha.consume(1, p);
		devolver(p, antes);
		som(p, novo.uso == ItemDeRinha.Uso.MARMITA ? SoundEvents.BUNDLE_INSERT : SoundEvents.ARMOR_EQUIP_LEATHER.value());
		return true;
	}

	/** Uma Ração: mais Têmpera no atributo escolhido, até o teto dele. No teto, ela não se gasta. */
	private static boolean treinar(ServerPlayer p, EquipeTreinador eq, Guardado g, ItemStack racao, int atributo) {
		if (atributo < 0 || atributo >= Atributo.values().length)
			return false;
		final Individuo ind = g.individuo().copia();
		if (ind.ganharTempera(Atributo.values()[atributo], Numeros.RACAO_TEMPERA) == 0)
			return false;
		EquipeTreinador.gravar(p, eq.mudar(g.id(), q -> q.comIndividuo(ind)));
		racao.consume(1, p);
		som(p, SoundEvents.GENERIC_EAT.value());
		return true;
	}

	/** Tira o que ele leva e põe na mochila. Devolve false se não levava nada, ou se não vale agora. */
	public static boolean tirar(ServerPlayer p, UUID id) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.achar(id);
		if (g == null || g.leva() == null || !livre(p))
			return false;
		EquipeTreinador.gravar(p, eq.mudar(id, q -> q.comAgrado(null)));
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
