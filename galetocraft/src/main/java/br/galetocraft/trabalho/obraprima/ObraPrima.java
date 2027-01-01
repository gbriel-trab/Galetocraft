package br.galetocraft.trabalho.obraprima;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.efeito.EfeitoNoLugar;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A obra-prima: quem trabalhou bastante num ofício para tudo, na frente do dono, e faz uma peça só dele, com o nome embaixo. É um enfeite, um por
 * galeto e por ofício, e na base ele anima quem faz aquele trabalho.
 */
public final class ObraPrima {
	/**
	 * A plaquinha da peça.
	 *
	 * @param nome como ele se chamava no dia ("" = o nome da espécie)
	 * @param dia  o dia do mundo em que a fez
	 */
	public record Assinatura(String nome, String especie, long dia) {
		public static final Codec<Assinatura> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("nome", "").forGetter(Assinatura::nome),
				Codec.STRING.fieldOf("especie").forGetter(Assinatura::especie), Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Assinatura::dia)).apply(i, Assinatura::new));
		static final StreamCodec<ByteBuf, Assinatura> REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Assinatura::nome, ByteBufCodecs.STRING_UTF8, Assinatura::especie,
				ByteBufCodecs.VAR_LONG, Assinatura::dia, Assinatura::new);
	}

	public static final DataComponentType<Assinatura> ASSINATURA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GaletocraftMod.id("assinatura"),
			DataComponentType.<Assinatura>builder().persistent(Assinatura.CODEC).networkSynchronized(Assinatura.REDE).build());

	private static final Map<Talento, Block> PECAS = new EnumMap<>(Talento.class);
	static BlockEntityType<ObraPrimaBlock.Memoria> memoria;

	/** A cena, em ticks, igual ao clipe "obra_prima": a primeira batida, o compasso delas e quantas são; quando a peça aparece; e o fim. */
	public static final int BATE = 16, CADA = 8, BATIDAS = 8, PRONTA = 92;
	private static final int MOSTRA = 116;
	public static final int CENA = 124;
	/** Até onde o dono tem de estar para ele começar: a cena é para ser vista. */
	private static final double PERTO = 12;

	private ObraPrima() {}

	/**
	 * Servidor → quem vê o galeto: a peça começou a nascer neste ponto do chão (o resto é desenho, no compasso da cena).
	 *
	 * @param de quem a faz; ela some se ele sumir
	 */
	public record Nasce(int de, Talento oficio, Vec3 onde, float giro) implements CustomPacketPayload {
		public static final Type<Nasce> TIPO = new Type<>(GaletocraftMod.id("obra_prima_nasce"));
		static final StreamCodec<RegistryFriendlyByteBuf, Nasce> FIO = StreamCodec.composite(ByteBufCodecs.VAR_INT, Nasce::de, ByteBufCodecs.STRING_UTF8.map(Talento::de, Talento::id), Nasce::oficio,
				Vec3.STREAM_CODEC, Nasce::onde, ByteBufCodecs.FLOAT, Nasce::giro, Nasce::new);

		@Override
		public Type<Nasce> type() {
			return TIPO;
		}
	}

	/** Onde a peça nasce: no chão, entre ele e a pessoa, e ele de frente para as duas. */
	public record Bancada(Vec3 chao, float giro) {
		public static Bancada entre(GaloEntity c, ServerPlayer dono) {
			final Vec3 para = dono.position().subtract(c.position());
			final float giro = para.horizontalDistanceSqr() < 0.01 ? c.getYRot() : (float) Math.toDegrees(Math.atan2(para.z, para.x)) - 90;
			return new Bancada(c.position().add(Vec3.directionFromRotation(0, giro).scale(c.getBbWidth() / 2 + 0.35)), giro);
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Nasce.TIPO, Nasce.FIO);
		for (Talento t : Talento.values()) {
			final String nome = "obra_prima_" + t.id();
			final int luz = t == Talento.FOGO ? 10 : t == Talento.ENERGIA ? 7 : t == Talento.MINA ? 5 : 0;
			PECAS.put(t, ModBlocos.registrar(nome, p -> new ObraPrimaBlock(p, t), BlockBehaviour.Properties.of().strength(1, 3).noOcclusion().forceSolidOn()
					.lightLevel(e -> luz).sound(t == Talento.MINA || t == Talento.REGA ? SoundType.STONE : t == Talento.CUIDADO ? SoundType.WOOL : SoundType.WOOD), ModBlocos.comDica(nome)));
		}
		memoria = ModBlocos.memoria("obra_prima", ObraPrimaBlock.Memoria::new, PECAS.values().toArray(Block[]::new));
	}

	public static Map<Talento, Block> todas() {
		return Collections.unmodifiableMap(PECAS);
	}

	/** O dono está ali para ver, de dia e acordado? */
	public static boolean haQuemVeja(@Nullable ServerPlayer dono, GaloEntity c) {
		return dono != null && dono.level() == c.level() && dono.isAlive() && !dono.isSpectator() && dono.closerThan(c, PERTO) && !c.emRinha() && !c.isPassenger();
	}

	public static ItemStack peca(Guardado g, Talento t, ServerLevel mundo) {
		final ItemStack s = new ItemStack(PECAS.get(t));
		s.set(ASSINATURA, new Assinatura(g.memoria().nomeProprio(), g.especie(), Dia.hoje(mundo) + 1));
		return s;
	}

	/** Um tick da cena. Ela anda sozinha: bate oito vezes, cada vez mais agudo, e a peça salta; no fim vai para o dono. False = acabou. */
	public static boolean cena(ServerLevel mundo, ServerPlayer dono, GaloEntity c, Guardado g, Talento t, Bancada onde, int quando, List<GaloEntity> plateia) {
		final Vec3 bancada = onde.chao.add(0, 0.25, 0);
		c.setYRot(onde.giro);
		c.setYBodyRot(onde.giro);
		c.setYHeadRot(onde.giro);
		if (quando == 0) {
			c.labuta().vestir(t);
			c.tocar("obra_prima");
			c.pedir(GaloEntity.PEDE_NADA);
			final Nasce nasce = new Nasce(c.getId(), t, onde.chao, onde.giro);
			PlayerLookup.tracking(c).forEach(p -> ServerPlayNetworking.send(p, nasce));
		}
		final int n = quando - BATE;
		if (n >= 0 && n % CADA == 0 && n / CADA < BATIDAS) {
			final int qual = n / CADA;
			mundo.sendParticles(ParticleTypes.CRIT, bancada.x, bancada.y, bancada.z, 5 + qual, 0.15, 0.1, 0.15, 0.25);
			mundo.sendParticles(ParticleTypes.CLOUD, bancada.x, bancada.y - 0.15, bancada.z, 2, 0.2, 0.02, 0.2, 0.02);
			mundo.playSound(null, c.blockPosition(), som(t), SoundSource.NEUTRAL, 0.5f, 0.8f + 0.05f * qual);
			mundo.playSound(null, c.blockPosition(), br.galetocraft.trabalho.Toada.instrumento(t).value(), SoundSource.NEUTRAL, 0.45f, (float) Math.pow(2, (new int[] { -7, -5, -3, 0, 2, 4, 7, 9 }[qual]) / 12.0));
		}
		if (quando == PRONTA) {
			c.levar(peca(g, t, mundo));
			EfeitoNoLugar.soltar(mundo, "obra_prima", c, c.position().add(0, c.getBbHeight() * 0.5, 0));
			mundo.playSound(null, c.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5f, 1.3f);
			for (GaloEntity p : plateia)
				if (p != c && p.closerThan(c, 16) && !p.isDormindo())
					p.tocar("aplaudir");
		}
		if (quando == MOSTRA)
			entregar(mundo, dono, c, g, t);
		return quando < CENA;
	}

	private static SoundEvent som(Talento t) {
		return switch (t) {
			case MINA, REGA -> SoundEvents.STONE_HIT;
			case FOGO, ENERGIA -> SoundEvents.CHAIN_HIT;
			case CUIDADO, CARGA -> SoundEvents.WOOL_HIT;
			default -> SoundEvents.WOOD_HIT;
		};
	}

	private static void entregar(ServerLevel mundo, ServerPlayer dono, GaloEntity c, Guardado g, Talento t) {
		c.levar(ItemStack.EMPTY);
		final EquipeTreinador eq = EquipeTreinador.de(dono);
		final Guardado agora = eq.achar(g.id());
		if (agora == null || agora.memoria().comObraPrima(t))
			return;
		EquipeTreinador.gravar(dono, eq.mudar(g.id(), v -> v.comMemoria(v.memoria().fezObraPrima(t))));
		final ItemEntity e = new ItemEntity(mundo, c.getX(), c.getY() + c.getBbHeight(), c.getZ(), peca(agora, t, mundo));
		final Vec3 para = dono.position().subtract(c.position()).multiply(1, 0, 1);
		e.setDeltaMovement(para.scale(0.07).add(0, 0.28, 0));
		e.setTarget(dono.getUUID());
		e.setPickUpDelay(8);
		e.setUnlimitedLifetime();
		mundo.addFreshEntity(e);
		Recados.avisar(dono, Recados.Assunto.BASE, Textos.t("obra_prima.fez", Apelidos.nome(agora), Textos.t("obra_prima." + t.id())), ChatFormatting.GOLD, false, c.blockPosition());
	}
}
