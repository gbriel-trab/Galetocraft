package br.galetocraft.guia;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.terra.Terras;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.vila.Vilas;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * O guia de quem acaba de chegar: uma coisa para fazer por vez ({@link Passo}), mostrada num cartão no canto da tela, com a tecla desenhada
 * e a seta de para onde ir. Quem faz ganha um presente, em qualquer ordem. Quem já jogava antes de o guia existir não ouve de novo o que já
 * sabe: o que já fez conta como feito, sem presente.
 */
public final class Guia {
	/**
	 * O que uma pessoa já aprendeu.
	 *
	 * @param feitos os passos cumpridos ou pulados ({@link Passo#id})
	 * @param terra  o meio da terra com dono mais perto, enquanto é para lá que se vai; {@code dono} a espécie que manda nela
	 */
	public record Estado(List<String> feitos, Optional<BlockPos> terra, String dono) {
		static final Estado NOVO = new Estado(List.of(), Optional.empty(), "");
		static final Codec<Estado> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.listOf().optionalFieldOf("feitos", List.of()).forGetter(Estado::feitos),
				BlockPos.CODEC.optionalFieldOf("terra").forGetter(Estado::terra), Codec.STRING.optionalFieldOf("dono", "").forGetter(Estado::dono)).apply(i, Estado::new));

		public boolean fez(Passo passo) {
			return this.feitos.contains(passo.id());
		}

		/** A coisa da vez: a primeira que falta; null = já sabe tudo. */
		public @Nullable Passo daVez() {
			for (Passo p : Passo.values())
				if (!fez(p))
					return p;
			return null;
		}

		Estado com(Passo passo) {
			final List<String> l = new ArrayList<>(this.feitos);
			l.add(passo.id());
			return passo == Passo.TERRA ? new Estado(List.copyOf(l), Optional.empty(), "") : new Estado(List.copyOf(l), this.terra, this.dono);
		}
	}

	public static final AttachmentType<Estado> TIPO = AttachmentRegistry.create(GaletocraftMod.id("guia"),
			b -> b.persistent(Estado.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(Estado.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** De quanto em quanto tempo se olha o que cada um fez, e se procura de novo a terra mais perto, em tiques. */
	private static final int OLHA = 20, PROCURA = 200;

	private Guia() {}

	/** Servidor → cliente: aprendeu isto (e o presente já está na mochila). */
	public record Cumpriu(String passo) implements CustomPacketPayload {
		public static final Type<Cumpriu> TIPO = new Type<>(GaletocraftMod.id("guia_cumpriu"));
		static final StreamCodec<RegistryFriendlyByteBuf, Cumpriu> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Cumpriu::passo, Cumpriu::new);

		@Override
		public Type<Cumpriu> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: abriu o mapa, que o servidor não vê, ou quer pular este passo. */
	public record Pedido(String passo, boolean pular) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("guia_pedido"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Pedido::passo, ByteBufCodecs.BOOL, Pedido::pular, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Cumpriu.TIPO, Cumpriu.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (r, ctx) -> {
			for (Passo passo : Passo.values())
				if (passo.id().equals(r.passo()))
					pedir(ctx.player(), passo, r.pular());
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) {
				final int vez = s.getTickCount() + p.getId();
				if (vez % OLHA == 0)
					olhar(p, vez % PROCURA == 0);
			}
		});
		// perder também ensina: ninguém fica preso na primeira luta
		EventosRinha.TERMINOU.register(r -> {
			if (r.fim() != EventosRinha.Fim.FUGA && r.fim() != EventosRinha.Fim.INTERROMPIDA)
				cumprir(r.jogador(), Passo.LUTAR);
		});
	}

	/** O que esta pessoa já aprendeu. O cliente dela também sabe. */
	public static Estado de(Player p) {
		return p.getAttachedOrElse(TIPO, Estado.NOVO);
	}

	private static void pedir(ServerPlayer p, Passo passo, boolean pular) {
		if (pular) {
			if (de(p).daVez() == passo && passo != Passo.ESCOLHER)
				p.setAttached(TIPO, de(p).com(passo));
		} else if (passo == Passo.MAPA)
			cumprir(p, passo);
	}

	/** Ela acabou de fazer isto: quem viu (o Curador, a Caixa) conta. */
	public static void marcar(ServerPlayer p, Passo passo) {
		cumprir(p, passo);
	}

	/** Guarda o presente sem ocupar a mão vazia: é com ela que se põe o galeto no chão e se faz carinho. */
	private static void guardar(ServerPlayer p, ItemStack pilha) {
		final net.minecraft.world.entity.player.Inventory mochila = p.getInventory();
		final int mao = mochila.getSelectedSlot();
		if (mochila.getItem(mao).isEmpty() && mochila.getSlotWithRemainingSpace(pilha) < 0)
			for (int i = 0; i < mochila.getNonEquipmentItems().size(); i++)
				if (i != mao && mochila.getItem(i).isEmpty()) {
					mochila.setItem(i, pilha);
					return;
				}
		if (mochila.getFreeSlot() < 0 || !mochila.add(pilha))
			p.drop(pilha, false);
	}

	/** Fez: anota e dá o presente, uma vez só. */
	private static void cumprir(ServerPlayer p, Passo passo) {
		if (!p.hasAttached(TIPO) || de(p).fez(passo))
			return;
		p.setAttached(TIPO, de(p).com(passo));
		for (ItemStack pilha : passo.premio())
			guardar(p, pilha);
		if (ServerPlayNetworking.canSend(p, Cumpriu.TIPO))
			ServerPlayNetworking.send(p, new Cumpriu(passo.id()));
	}

	private static void olhar(ServerPlayer p, boolean procura) {
		if (!p.isAlive() || p.isSpectator())
			return;
		if (!p.hasAttached(TIPO)) {
			chegou(p);
			return;
		}
		final Estado e = de(p);
		if (e.daVez() == null || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		for (Passo passo : Passo.values())
			if (!e.fez(passo) && fez(p, passo)) {
				cumprir(p, passo);
				return; // um por vez: cada um tem a sua festa
			}
		if (e.daVez() == Passo.TERRA && (procura || e.terra().isEmpty()))
			apontar(p, e);
	}

	/** A primeira vez que o guia vê esta pessoa: o que ela já fez antes dele conta, calado. */
	private static void chegou(ServerPlayer p) {
		Estado e = Estado.NOVO;
		for (Passo passo : Passo.values())
			if (fez(p, passo))
				e = e.com(passo);
		p.setAttached(TIPO, e);
	}

	/** O que dá para ver que ela já fez. O mapa, só o cliente sabe; o Curador, a Caixa, a área marcada e o recanto contam sozinhos ({@link #marcar}). */
	private static boolean fez(ServerPlayer p, Passo passo) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		return switch (passo) {
			case ESCOLHER -> eq.total() > 0;
			case LUTAR -> Caderneta.cumprida(p, Meta.RINHA);
			case SOLTAR -> ColoEMontaria.guardadoFora(p) != null;
			case CAPTURAR -> Caderneta.cumprida(p, Meta.PENA);
			case AJUDAR -> !eq.equipe().isEmpty() && Dupla.jaTrabalhou(p);
			case AREA, MAPA, CURAR, GUARDAR, TROCAR, RECANTO -> false;
			case TRES -> eq.equipe().size() >= GerenciadorRinhas.TAMANHO_EQUIPE_RINHA;
			case POLEIRO -> Caderneta.cumprida(p, Meta.POLEIRO);
			case TERRA -> Terras.conhece(p);
			case VILA -> Vilas.achouAlguma(p);
			case CRESCER -> eq.equipe().stream().anyMatch(g -> g.individuo().nivel() >= Evolucao.NIVEL && Evolucao.adulta(g) == null);
		};
	}

	private static void apontar(ServerPlayer p, Estado e) {
		final Terras.Terra t = Terras.maisPerto((ServerLevel) p.level(), p.blockPosition());
		final Estado novo = new Estado(e.feitos(), Optional.ofNullable(t).map(Terras.Terra::centro), t == null ? "" : t.especie());
		if (!novo.equals(e))
			p.setAttached(TIPO, novo);
	}

	/** Para as cenas: como se tivesse feito só estes. */
	public static void testePassos(ServerPlayer p, List<Passo> feitos) {
		Estado e = Estado.NOVO;
		for (Passo passo : feitos)
			e = e.com(passo);
		p.setAttached(TIPO, e);
	}

	/** Para as cenas: cumpre agora. */
	public static void testeCumprir(ServerPlayer p, Passo passo) {
		cumprir(p, passo);
	}
}
