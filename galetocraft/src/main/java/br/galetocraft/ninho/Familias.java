package br.galetocraft.ninho;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * O nome de família ({@link Familia}). Quando nasce o primeiro neto, a pessoa escolhe um nome e uma cor; os pais e os irmãos que ainda
 * são dela entram junto, e quem nascer deles já nasce com o nome. Depois ele se muda na tela da Linhagem.
 */
public final class Familias {
	/** Quanto a tábua espera depois do nascimento, para se ver o neto primeiro, em ticks. */
	private static final int DEPOIS_DE_NASCER = Choca.ABRE + 100;

	/** Servidor → cliente: abre a tábua do nome para este galeto. {@code podeEscrever}: o mundo aceita nome escrito à mão. */
	public record Oferecer(UUID galeto, boolean podeEscrever) implements CustomPacketPayload {
		public static final Type<Oferecer> TIPO = new Type<>(GaletocraftMod.id("familia_oferecer"));
		static final StreamCodec<RegistryFriendlyByteBuf, Oferecer> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Oferecer::galeto, ByteBufCodecs.BOOL, Oferecer::podeEscrever,
				Oferecer::new);

		@Override
		public Type<Oferecer> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: quero dar ou mudar o nome da família deste galeto. */
	public record Pedir(UUID galeto) implements CustomPacketPayload {
		public static final Type<Pedir> TIPO = new Type<>(GaletocraftMod.id("familia_pedir"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedir> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Pedir::galeto, Pedir::new);

		@Override
		public Type<Pedir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a família deste galeto passa a ter este nome ({@link Familia#nome}) e esta cor. */
	public record Batizar(UUID galeto, String nome, int cor) implements CustomPacketPayload {
		public static final Type<Batizar> TIPO = new Type<>(GaletocraftMod.id("familia_batizar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Batizar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Batizar::galeto,
				ByteBufCodecs.stringUtf8(Apelidos.TAMANHO * 4), Batizar::nome, ByteBufCodecs.VAR_INT, Batizar::cor, Batizar::new);

		@Override
		public Type<Batizar> type() {
			return TIPO;
		}
	}

	private record Espera(UUID galeto, int quando) {}

	/** Pessoa → o neto que espera nome. */
	private static final Map<UUID, Espera> AGENDA = new HashMap<>();

	private Familias() {}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Oferecer.TIPO, Oferecer.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedir.TIPO, Pedir.CODEC);
		PayloadTypeRegistry.playC2S().register(Batizar.TIPO, Batizar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedir.TIPO, (p, ctx) -> oferecer(ctx.player(), p.galeto()));
		ServerPlayNetworking.registerGlobalReceiver(Batizar.TIPO, (p, ctx) -> batizar(ctx.player(), p));
		ServerPlayerEvents.LEAVE.register(p -> AGENDA.remove(p.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(Familias::entregar);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> AGENDA.clear());
	}

	/** Dá para dar nome à família deste galeto? Só a partir dos netos, ou se ela já tem um. */
	public static boolean podeTerNome(Linhagem l) {
		return l.temAvos() || l.familia().tem();
	}

	/** Nasceu mais um: se é o primeiro neto de uma família sem nome, a pessoa vai escolher um. */
	static void nasceu(ServerPlayer p, Guardado filhote) {
		if (filhote.linhagem().temAvos() && !filhote.linhagem().familia().tem())
			AGENDA.put(p.getUUID(), new Espera(filhote.id(), p.level().getServer().getTickCount() + DEPOIS_DE_NASCER));
	}

	private static void entregar(MinecraftServer s) {
		if (AGENDA.isEmpty())
			return;
		AGENDA.entrySet().removeIf(e -> {
			final ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (p == null)
				return true;
			if (s.getTickCount() < e.getValue().quando() || !p.isAlive() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
				return false;
			oferecer(p, e.getValue().galeto());
			return true;
		});
	}

	private static boolean podeEscrever(ServerPlayer p) {
		return !p.level().getGameRules().get(ModRegras.SO_NOMES_PRONTOS);
	}

	private static void oferecer(ServerPlayer p, UUID galeto) {
		final Guardado g = EquipeTreinador.de(p).achar(galeto);
		if (g != null && podeTerNome(g.linhagem()) && ServerPlayNetworking.canSend(p, Oferecer.TIPO))
			ServerPlayNetworking.send(p, new Oferecer(galeto, podeEscrever(p)));
	}

	/** O nome como se guarda: um dos prontos ou, se o mundo deixa, o que a pessoa escreveu. Null = não vale. */
	private static @Nullable String nome(ServerPlayer p, String pedido) {
		if (pedido.startsWith("#"))
			return Familia.PRONTOS.contains(pedido.substring(1)) ? pedido : null;
		final String escrito = podeEscrever(p) ? Apelidos.escrito(pedido) : "";
		return escrito.isEmpty() ? null : escrito;
	}

	/** Devolve false se o pedido não vale. */
	public static boolean batizar(ServerPlayer p, Batizar pedido) {
		final Guardado g = EquipeTreinador.de(p).achar(pedido.galeto());
		final String nome = nome(p, pedido.nome());
		if (g == null || nome == null || !podeTerNome(g.linhagem()) || pedido.cor() < 0 || pedido.cor() >= Familia.CORES.length)
			return false;
		final Familia nova = new Familia(nome, pedido.cor());
		final Predicate<Guardado> entra = parentes(g);
		final UnaryOperator<Guardado> muda = q -> entra.test(q) ? q.comLinhagem(q.linhagem().comFamilia(nova)) : q;
		final EquipeTreinador eq = EquipeTreinador.de(p);
		EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe().stream().map(muda).toList(), eq.reservas().stream().map(muda).toList(), eq.recebeuPena(), eq.escolheuInicial()));
		Ninhada.mudarPais(p, muda);
		p.displayClientMessage(Textos.t("familia.pegou", nova.completo(Textos.Lingua.de(p))).withStyle(ChatFormatting.GOLD), false);
		return true;
	}

	/** Quem entra na família junto com este: se ela já tinha nome, todos os que o usam; se não, os pais, o gêmeo e os irmãos. */
	static Predicate<Guardado> parentes(Guardado g) {
		final Linhagem l = g.linhagem();
		if (l.familia().tem())
			return q -> q.linhagem().familia().equals(l.familia());
		return q -> !q.linhagem().familia().tem() && (q.id().equals(g.id()) || l.pais().contains(q.id()) || l.gemeo().filter(o -> o.id().equals(q.id())).isPresent()
				|| !l.pais().isEmpty() && q.linhagem().pais().equals(l.pais()));
	}
}
