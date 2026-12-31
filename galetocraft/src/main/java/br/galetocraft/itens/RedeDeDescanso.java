package br.galetocraft.itens;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.cura.Saude;
import br.galetocraft.efeito.Miudos;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Rede de Descanso: armou, o Bando inteiro fica novo, em qualquer lugar. Uma vez por dia do mundo. */
public final class RedeDeDescanso extends ItemDoTerreiro {
	/** Servidor → quem está perto: a rede armada na frente desta pessoa, virada para ela. */
	public record Armou(Vec3 onde, float giro) implements CustomPacketPayload {
		public static final Type<Armou> TIPO = new Type<>(GaletocraftMod.id("rede_armou"));
		public static final StreamCodec<ByteBuf, Armou> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, Armou::onde, ByteBufCodecs.FLOAT, Armou::giro, Armou::new);

		@Override
		public Type<Armou> type() {
			return TIPO;
		}
	}

	/** O último dia em que esta pessoa armou a rede. */
	private static final AttachmentType<Long> ARMOU = AttachmentRegistry.create(GaletocraftMod.id("rede_de_descanso"), b -> b.persistent(Codec.LONG).copyOnDeath());

	public RedeDeDescanso(Properties propriedades) {
		super(propriedades);
	}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Armou.TIPO, Armou.CODEC);
	}

	@Override
	public InteractionResult use(Level mundo, Player quem, InteractionHand mao) {
		if (quem instanceof ServerPlayer p && mundo instanceof ServerLevel s) {
			p.getCooldowns().addCooldown(p.getItemInHand(mao), 20);
			armar(s, p);
		}
		return InteractionResult.SUCCESS;
	}

	private static void armar(ServerLevel mundo, ServerPlayer p) {
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		final long hoje = Dia.hoje(mundo);
		final boolean gasta = p.getAttachedOrElse(ARMOU, -1L) == hoje && !p.hasInfiniteMaterials();
		if (EquipeTreinador.de(p).equipe().isEmpty() || gasta || !Saude.alguemFerido(p)) {
			p.displayClientMessage(EquipeTreinador.de(p).equipe().isEmpty() ? Textos.t("curador.sem_bando").withStyle(ChatFormatting.GRAY) : !Saude.alguemFerido(p) ? Textos.t("curador.inteiros").withStyle(ChatFormatting.GREEN)
					: Textos.t("rede_de_descanso.amanha").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		p.setAttached(ARMOU, hoje);
		Saude.curar(p);
		final Vec3 rumo = Vec3.directionFromRotation(0, p.getYRot()), la = p.position().add(rumo.scale(1.7));
		final Armou pacote = new Armou(la, p.getYRot());
		PlayerLookup.tracking(p).forEach(q -> ServerPlayNetworking.send(q, pacote));
		ServerPlayNetworking.send(p, pacote);
		mundo.sendParticles(Miudos.CORACAO, la.x, la.y + 1.1, la.z, 8, 0.6, 0.25, 0.6, 0);
		mundo.playSound(null, p.blockPosition(), SoundEvents.LEAD_TIED, SoundSource.PLAYERS, 1, 0.8f);
		mundo.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.35f, 1.6f);
		p.displayClientMessage(Textos.t("curador.pronto").withStyle(ChatFormatting.GREEN), true);
	}

	/** Só para as provas: como se fosse outro dia. */
	public static void testeOutroDia(ServerPlayer p) {
		p.removeAttached(ARMOU);
	}
}
