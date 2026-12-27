package br.galetocraft.foto;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.foto.Olhar.Visto;
import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A máquina que o fotógrafo empresta. Um clique a levanta até o olho, outro bate a foto; quem se agacha a guarda. Ela serve para qualquer
 * galeto que se vê, do mato ou da vila, sem luta e sem susto. Quem perde a sua pede outra: ninguém fica com duas.
 */
public final class MaquinaEmprestada extends ItemDoTerreiro {
	/** O visor e o clique são do computador de quem a segura ({@code client.foto.Visor}). */
	public static Runnable aoUsar = () -> {};

	/** De quantos em quantos ticks o servidor diz o que há no quadro, e quanto se espera entre duas fotos. */
	private static final int OLHA = 4, ENTRE_FOTOS = 16;

	/** Cliente → servidor: a máquina está no olho, aproximando tantas vezes; 0 = guardada. {@code bate}: e a foto é agora. */
	public record Mirar(float zoom, boolean bate) implements CustomPacketPayload {
		public static final Type<Mirar> TIPO = new Type<>(GaletocraftMod.id("foto_mirar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mirar> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Mirar::zoom, ByteBufCodecs.BOOL, Mirar::bate, Mirar::new);

		@Override
		public Type<Mirar> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → cliente: o que sairia agora.
	 *
	 * @param quem  o número do galeto no mundo; −1 = não há nenhum no quadro
	 * @param longe ele sairia pequeno demais
	 * @param cena  a cena que esta foto seria
	 * @param falta e ela ainda falta no álbum (ou, sem cena, o retrato da espécie)
	 */
	public record NaLente(int quem, boolean longe, Optional<Cena> cena, boolean falta) implements CustomPacketPayload {
		public static final Type<NaLente> TIPO = new Type<>(GaletocraftMod.id("foto_na_lente"));
		public static final StreamCodec<RegistryFriendlyByteBuf, NaLente> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, NaLente::quem, ByteBufCodecs.BOOL, NaLente::longe,
				ByteBufCodecs.optional(Cena.REDE), NaLente::cena, ByteBufCodecs.BOOL, NaLente::falta, NaLente::new);
		public static final NaLente NADA = new NaLente(-1, false, Optional.empty(), false);

		@Override
		public Type<NaLente> type() {
			return TIPO;
		}
	}

	private static final class Olho {
		float zoom;
		long foto = -ENTRE_FOTOS;
		NaLente disse = NaLente.NADA;
	}

	/** Só com o mundo aberto: quem está com a máquina no olho. */
	private static final Map<UUID, Olho> NO_OLHO = new HashMap<>();

	public MaquinaEmprestada(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Mirar.TIPO, Mirar.CODEC);
		PayloadTypeRegistry.playS2C().register(NaLente.TIPO, NaLente.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mirar.TIPO, (o, ctx) -> mirar(ctx.player(), o));
		ServerPlayerEvents.LEAVE.register(p -> NO_OLHO.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> NO_OLHO.clear());
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				final Olho o = NO_OLHO.get(p.getUUID());
				if (o != null && (p.tickCount + p.getId()) % OLHA == 0)
					dizer(p, o);
			}
		});
	}

	@Override
	public InteractionResult use(Level mundo, Player quem, InteractionHand mao) {
		if (mundo.isClientSide())
			aoUsar.run();
		return InteractionResult.CONSUME;
	}

	/** Esta pessoa já está com uma? */
	static boolean leva(Player p) {
		return p.getInventory().contains(x -> x.is(ModItens.MAQUINA_EMPRESTADA)) || p.containerMenu.getCarried().is(ModItens.MAQUINA_EMPRESTADA);
	}

	private static boolean naMao(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p) && (p.getMainHandItem().is(ModItens.MAQUINA_EMPRESTADA) || p.getOffhandItem().is(ModItens.MAQUINA_EMPRESTADA));
	}

	private static void mirar(ServerPlayer p, Mirar o) {
		if (!(o.zoom() >= 1) || !naMao(p)) { // também um número que não é número
			NO_OLHO.remove(p.getUUID());
			return;
		}
		final Olho olho = NO_OLHO.computeIfAbsent(p.getUUID(), x -> new Olho());
		olho.zoom = Math.min(o.zoom(), Olhar.ZOOM);
		if (o.bate())
			bater(p, olho);
		else
			dizer(p, olho);
	}

	private static void dizer(ServerPlayer p, Olho o) {
		if (!naMao(p)) {
			NO_OLHO.remove(p.getUUID());
			return;
		}
		final Visto v = Olhar.naLente(p, o.zoom);
		final Optional<Cena> cena = v == null || v.longe() ? Optional.empty() : Olhar.cena(p, v.quem());
		final Album a = Album.de(p);
		final NaLente n = v == null ? NaLente.NADA : new NaLente(v.quem().getId(), v.longe(), cena, cena.map(c -> !a.cenas().containsKey(c)).orElse(!a.retratos().containsKey(v.quem().especie())));
		if (n.equals(o.disse))
			return;
		o.disse = n;
		ServerPlayNetworking.send(p, n);
	}

	private static void bater(ServerPlayer p, Olho o) {
		final long agora = p.level().getGameTime();
		final Visto v = Olhar.naLente(p, o.zoom);
		if (agora - o.foto < ENTRE_FOTOS)
			return;
		o.foto = agora;
		p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8f, 1.6f);
		if (v == null || v.longe())
			return; // o visor já dizia
		p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.DISPENSER_DISPENSE, SoundSource.PLAYERS, 0.4f, 1.8f);
		Estudio.revelar(p, Olhar.foto(p, v.quem()));
		dizer(p, o); // o que faltava já não falta
	}

	// ---------------------------------------------------------------- para as provas

	public static boolean testeNoOlho(ServerPlayer p) {
		return NO_OLHO.containsKey(p.getUUID());
	}
}
