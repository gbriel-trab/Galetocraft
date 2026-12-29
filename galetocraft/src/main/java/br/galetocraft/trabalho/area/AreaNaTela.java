package br.galetocraft.trabalho.area;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.companheiro.Companheiro;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** A conversa entre quem marca uma área e o servidor. */
public final class AreaNaTela {
	/** Quem marca pode ter andado até o outro canto. */
	public static final double LONGE = 64;

	/** Servidor → a pessoa: diga o que se vai fazer com esta estaca. */
	public record Escolher(BlockPos estaca) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("area_escolher"));
		static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Escolher::estaca, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	/** A pessoa → servidor: é daqui da estaca até este canto, com este fundo ou esta altura. O servidor confere tudo. */
	public record Marcar(BlockPos estaca, Faina faina, int cantoX, int cantoZ, int medida) implements CustomPacketPayload {
		public static final Type<Marcar> TIPO = new Type<>(GaletocraftMod.id("area_marcar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Marcar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Marcar::estaca,
				ByteBufCodecs.VAR_INT.map(i -> Faina.values()[Math.floorMod(i, Faina.values().length)], Faina::ordinal), Marcar::faina, ByteBufCodecs.VAR_INT, Marcar::cantoX, ByteBufCodecs.VAR_INT, Marcar::cantoZ,
				ByteBufCodecs.VAR_INT, Marcar::medida, Marcar::new);

		@Override
		public Type<Marcar> type() {
			return TIPO;
		}
	}

	private AreaNaTela() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Escolher.TIPO, Escolher.CODEC);
		PayloadTypeRegistry.playC2S().register(Marcar.TIPO, Marcar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Marcar.TIPO, (p, ctx) -> marcar(ctx.player(), p));
	}

	public static void escolher(ServerPlayer quem, BlockPos estaca) {
		ServerPlayNetworking.send(quem, new Escolher(estaca));
	}

	/** Confere e marca. Devolve se valeu. */
	public static boolean marcar(ServerPlayer quem, Marcar m) {
		final ServerLevel mundo = quem.level();
		if (!quem.position().closerThan(Vec3.atCenterOf(m.estaca), LONGE) || !mundo.isLoaded(m.estaca) || !(mundo.getBlockEntity(m.estaca) instanceof Estaca e) || !e.ehDe(quem))
			return false;
		final Area a = Area.de(m.faina, m.estaca, m.cantoX, m.cantoZ, m.medida);
		if (Moradores.poleiros(mundo).anyMatch(o -> !o.daVila() && o.dono() != null && !o.dono().equals(quem.getUUID()) && o.turma().alcanca(a.caixa()))) {
			quem.displayClientMessage(Textos.t("area.de_outro"), true);
			return false;
		}
		e.marcar(mundo, a);
		Guia.marcar(quem, Passo.AREA);
		mundo.playSound(null, m.estaca, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 0.8f);
		boolean naBase = false;
		for (PoleiroMemoria p : Moradores.poleiros(mundo).filter(p -> quem.getUUID().equals(p.dono()) && p.turma().alcanca(m.estaca)).toList()) {
			naBase |= p.turma().alguemSabe(a.faina().talento());
			p.turma().refazer();
		}
		if (!NaArea.chamar(quem, e, naBase) && !naBase && Companheiro.fazendo(quem) == null)
			Companheiro.quemSabe(quem, a.faina().talento(), 1);
		return true;
	}

	/** Está tudo feito. */
	public static void pronta(ServerPlayer quem, Area a) {
		quem.displayClientMessage(Textos.t("area.pronta", a.faina().nome(), tamanho(a)), false);
	}

	/** "8 × 6", ou "8 × 6 × 5" quando há fundo ou altura. */
	public static Component tamanho(Area a) {
		return a.medida() > 0 ? Textos.t("area.tamanho.com_medida", a.largura(), a.fundo(), a.medida()) : Textos.t("area.tamanho", a.largura(), a.fundo());
	}
}
