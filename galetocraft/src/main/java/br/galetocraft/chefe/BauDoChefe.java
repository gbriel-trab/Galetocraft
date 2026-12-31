package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.itens.PlumaViva;
import br.galetocraft.itens.Premios;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.ninho.Ovo;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * O baú que um chefão deixa: abre com três prêmios, e a pessoa escolhe um. O que há dentro já foi sorteado quando ele caiu: abrir e fechar
 * não muda nada.
 */
public final class BauDoChefe extends ItemDoTerreiro {
	/** Cliente → servidor: o prêmio escolhido do baú que está nesta mão. */
	public record Escolher(boolean outraMao, int qual) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("bau_escolher"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Escolher::outraMao, ByteBufCodecs.VAR_INT, Escolher::qual, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	private static final DataComponentType<ItemContainerContents> DENTRO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GaletocraftMod.id("dentro_do_bau"),
			DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build());
	/** Abre a tela no computador de quem clicou. O cliente troca na inicialização; no servidor não há tela. */
	public static Consumer<InteractionHand> abrir = mao -> {};

	/** 0 = bronze, 1 = prata, 2 = ouro. */
	public final int grau;

	public BauDoChefe(int grau, Properties propriedades) {
		super(propriedades);
		this.grau = grau;
	}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Escolher.TIPO, Escolher.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Escolher.TIPO, (pacote, ctx) -> escolher(ctx.player(), pacote));
	}

	private static Item item(int grau) {
		return switch (grau) {
			case 0 -> ModItens.BAU_DE_BRONZE;
			case 1 -> ModItens.BAU_DE_PRATA;
			default -> ModItens.BAU_DE_OURO;
		};
	}

	/** O baú deste grau, já com os prêmios de quem caiu. @param especie quem era o chefão; "" = qualquer um */
	public static ItemStack com(int grau, String especie, RandomSource sorte) {
		final ItemStack bau = new ItemStack(item(grau));
		bau.set(DENTRO, ItemContainerContents.fromItems(sortear(grau, especie, sorte)));
		return bau;
	}

	/** O que há dentro; vazio = ninguém sorteou ainda. */
	public static List<ItemStack> dentro(ItemStack bau) {
		final ItemContainerContents c = bau.get(DENTRO);
		return c == null ? List.of() : c.stream().toList();
	}

	/** Um de cada lista do grau: três prêmios sempre diferentes. */
	static List<ItemStack> sortear(int grau, String especie, RandomSource sorte) {
		final Especie dono = especie.isEmpty() ? null : DadosGaletocraft.get().especie(especie);
		final List<ItemStack> l = new ArrayList<>();
		for (List<String> podem : ChefoesRegras.N.graus().get(grau).bau()) {
			final ItemStack p = premio(podem.get(sorte.nextInt(podem.size())), dono);
			l.add(p);
		}
		return l;
	}

	/** "ovo" e "3 pluma" são da espécie do chefão. Lenda não bota ovo, e só Encantado tem pluma: no lugar vêm Milhos ou Espigas. */
	private static ItemStack premio(String texto, @Nullable Especie dono) {
		if (texto.equals("ovo"))
			return dono != null && NinhoRegras.fazNinho(dono) ? OvoItem.com(Ovo.achado(dono, "minecraft:plains"), null) : new ItemStack(ModItens.ESPIGA_GRANDE, 3);
		if (texto.endsWith(" pluma")) {
			final int quantas = Integer.parseInt(texto.substring(0, texto.indexOf(' ')));
			return dono != null && EncantadosRegras.N.de(dono.id()) != null ? PlumaViva.com(dono.id(), quantas) : new ItemStack(ModItens.ESPIGA_GRANDE, 2);
		}
		return Premios.pilha(texto);
	}

	@Override
	public InteractionResult use(Level mundo, Player quem, InteractionHand mao) {
		if (mundo.isClientSide())
			abrir.accept(mao);
		else {
			final ItemStack bau = quem.getItemInHand(mao);
			if (!bau.has(DENTRO)) // do criativo ou de um comando
				bau.set(DENTRO, ItemContainerContents.fromItems(sortear(this.grau, "", quem.getRandom())));
			mundo.playSound(null, quem.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.7f, 1.1f);
		}
		return InteractionResult.SUCCESS;
	}

	/** O cliente pode mentir: o que vale é o baú que está mesmo na mão. */
	public static boolean escolher(ServerPlayer p, Escolher pedido) {
		final ItemStack bau = p.getItemInHand(pedido.outraMao() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		final List<ItemStack> l = bau.getItem() instanceof BauDoChefe ? dentro(bau) : List.of();
		if (pedido.qual() < 0 || pedido.qual() >= l.size() || !p.isAlive() || GerenciadorRinhas.emRinha(p))
			return false;
		final ItemStack premio = l.get(pedido.qual()).copy();
		bau.shrink(1);
		p.getInventory().placeItemBackInInventory(premio);
		p.level().sendParticles(Miudos.ESTRELINHA, p.getX(), p.getY() + 1.3, p.getZ(), 18, 0.5, 0.4, 0.5, 0.08);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.25f);
		return true;
	}
}
