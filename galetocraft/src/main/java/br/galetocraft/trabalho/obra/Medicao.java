package br.galetocraft.trabalho.obra;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.companheiro.Medidas;
import br.galetocraft.trabalho.companheiro.Ordens;
import br.galetocraft.vila.Vilas;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Aprender uma planta: quem olha para uma casa de vila e tem quem construa pede que ele a meça ({@link MedirCasa}); quem não tem copia
 * com a prancheta na mão, agachado. Só o servidor sabe que casa é aquela, pelo que o mundo lembra das vilas: de tempos em tempos ele
 * conta à pessoa o que ela está olhando, e os dois lados respondem igual.
 */
public final class Medicao {
	/** De quantos em quantos ticks se olha para onde cada pessoa olha. */
	private static final int OLHA = 5;
	private static final DustParticleOptions GIZ = new DustParticleOptions(0xF6F0E0, 0.9f);

	/** Servidor → a própria pessoa: a casa na mira dela. {@code caixa} vazia = nenhuma. */
	public record Mira(Optional<BoundingBox> caixa, String planta, String variante, boolean conhecida) implements CustomPacketPayload {
		static final Mira NADA = new Mira(Optional.empty(), "", "", true);
		public static final Type<Mira> TIPO = new Type<>(GaletocraftMod.id("casa_na_mira"));
		private static final StreamCodec<RegistryFriendlyByteBuf, BoundingBox> CAIXA = StreamCodec.composite(BlockPos.STREAM_CODEC, c -> new BlockPos(c.minX(), c.minY(), c.minZ()),
				BlockPos.STREAM_CODEC, c -> new BlockPos(c.maxX(), c.maxY(), c.maxZ()), BoundingBox::fromCorners);
		static final StreamCodec<RegistryFriendlyByteBuf, Mira> CODEC = StreamCodec.composite(ByteBufCodecs.optional(CAIXA), Mira::caixa, ByteBufCodecs.STRING_UTF8, Mira::planta,
				ByteBufCodecs.STRING_UTF8, Mira::variante, ByteBufCodecs.BOOL, Mira::conhecida, Mira::new);

		/** Este bloco é da casa, e ela ainda não está no livro? */
		boolean nova(BlockPos p) {
			return !conhecida && dentro(p);
		}

		boolean dentro(BlockPos p) {
			return caixa.isPresent() && caixa.get().isInside(p);
		}

		@Override
		public Type<Mira> type() {
			return TIPO;
		}
	}

	private static final Map<UUID, Mira> MIRAS = new HashMap<>();
	/** No jogo de quem olha, o que o servidor contou. */
	private static volatile Mira minha = Mira.NADA;

	private Medicao() {}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Mira.TIPO, Mira.CODEC);
		Ordens.registrar(5, new MedirCasa());
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % OLHA == 0)
				PenaQueVolta.quemEsta(s).forEach(Medicao::olhar);
		});
		ServerPlayerEvents.LEAVE.register(p -> MIRAS.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> MIRAS.clear());
		UseBlockCallback.EVENT.register((quem, mundo, mao, onde) -> {
			if (!quem.isSecondaryUseActive() || quem.isSpectator() || !ehPrancheta(quem.getItemInHand(mao)) || !mira(quem).dentro(onde.getBlockPos()))
				return InteractionResult.PASS;
			if (quem instanceof ServerPlayer p) {
				final Mira casa = mira(p);
				if (copiar(p, casa))
					riscar(p.level(), casa.caixa().orElseThrow(), new Parede(casa.caixa().get(), onde.getBlockPos(), p.getDirection()), 0, 1);
			}
			return InteractionResult.SUCCESS;
		});
	}

	private static boolean ehPrancheta(ItemStack s) {
		return s.is(PostosDaBase.PRANCHETA.asItem());
	}

	/** A casa que esta pessoa está olhando, como os dois lados a conhecem. */
	public static Mira mira(Player quem) {
		return quem.level().isClientSide() ? minha : MIRAS.getOrDefault(quem.getUUID(), Mira.NADA);
	}

	/** No cliente: o servidor contou, ou a pessoa saiu do mundo (null). */
	public static void doServidor(@Nullable Mira nova) {
		minha = nova == null ? Mira.NADA : nova;
	}

	/** Só se procura para quem tem como aprender: um construtor no Bando, ou a prancheta na mão. */
	private static void olhar(ServerPlayer quem) {
		final boolean serve = !quem.isSpectator() && (ehPrancheta(quem.getMainHandItem()) || ehPrancheta(quem.getOffhandItem())
				|| EquipeTreinador.de(quem).equipe().stream().anyMatch(g -> Talentos.nivel(g, Talento.OBRA) > 0));
		final Mira antes = MIRAS.getOrDefault(quem.getUUID(), Mira.NADA), agora = serve ? procurar(quem) : Mira.NADA;
		if (agora.equals(antes))
			return;
		MIRAS.put(quem.getUUID(), agora);
		ServerPlayNetworking.send(quem, agora);
	}

	private static Mira procurar(ServerPlayer quem) {
		if (!(quem.pick(Medidas.ALCANCE + 1, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK || !quem.level().isLoaded(h.getBlockPos()))
			return Mira.NADA;
		final Vilas.Peca p = Vilas.peca(quem.level(), h.getBlockPos());
		final Plantas.Qual q = p == null ? null : Plantas.daPeca(p.caminho());
		return q == null || Plantas.folha(q.id()) == null ? Mira.NADA : new Mira(Optional.of(p.caixa()), q.id(), q.variante(), Livro.tem(quem, q.id()));
	}

	/** A planta desta casa entra no livro. False = já estava lá, ou não há casa. */
	static boolean copiar(ServerPlayer quem, Mira casa) {
		if (casa.caixa().isEmpty())
			return false;
		if (!Livro.aprender(quem, new Plantas.Qual(casa.planta(), casa.variante()))) {
			quem.displayClientMessage(Textos.t("obra.ja_conhece", Plantas.nome(casa.planta())).withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		quem.level().playSound(null, quem.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8f, 1);
		olhar(quem);
		return true;
	}

	/** O trecho da parede para que a pessoa olha, de uma ponta à outra, à altura do bloco na mira e um passo para fora dela. */
	record Parede(Vec3 de, Vec3 ate, Direction olha) {
		private static final int PARA_CADA_LADO = 4;

		Parede(BoundingBox c, BlockPos alvo, Direction olha) {
			this(ponta(c, alvo, olha, -PARA_CADA_LADO), ponta(c, alvo, olha, PARA_CADA_LADO), olha);
		}

		private static Vec3 ponta(BoundingBox c, BlockPos alvo, Direction olha, int passos) {
			final BlockPos p = alvo.relative(olha.getClockWise(), passos);
			return Vec3.atCenterOf(new BlockPos(Math.clamp(p.getX(), c.minX(), c.maxX()), p.getY(), Math.clamp(p.getZ(), c.minZ(), c.maxZ()))).relative(olha.getOpposite(), 1.4);
		}

		/** Onde está quem mede, de 0 a 1. */
		Vec3 onde(double t) {
			return de.lerp(ate, t);
		}
	}

	/**
	 * Risca de giz um trecho da casa, de {@code de} até {@code ate} (0 a 1): na parede para que se olha, uma régua com um tracinho em cada
	 * bloco; em volta do terreno, o chão primeiro, depois os cantos, depois o telhado.
	 */
	static void riscar(ServerLevel mundo, BoundingBox c, Parede parede, double de, double ate) {
		final double comprida = parede.de.distanceTo(parede.ate);
		for (double t = de; t < ate; t += 0.012) {
			final Vec3 p = parede.onde(t).relative(parede.olha, 0.82);
			mundo.sendParticles(GIZ, p.x, p.y, p.z, 1, 0, 0, 0, 0);
			if (Math.abs(t * comprida - Math.round(t * comprida)) < 0.05)
				for (int i = 1; i <= 4; i++)
					mundo.sendParticles(GIZ, p.x, p.y + i * 0.12, p.z, 1, 0, 0, 0, 0);
		}
		final double[][] cantos = { { c.minX(), c.minZ() }, { c.maxX() + 1, c.minZ() }, { c.maxX() + 1, c.maxZ() + 1 }, { c.minX(), c.maxZ() + 1 } };
		final double chao = Math.min(c.minY() + 4.05, c.maxY()), alto = c.maxY() + 1;
		for (double t = de; t < ate; t += 0.004) {
			final double v = t * 3, lado = v % 1 * 4;
			final int i = (int) lado % 4;
			final double f = lado - Math.floor(lado);
			final double[] a = cantos[i], b = cantos[(i + 1) % 4];
			if (v < 1 || v >= 2)
				mundo.sendParticles(GIZ, a[0] + (b[0] - a[0]) * f, v < 1 ? chao : alto, a[1] + (b[1] - a[1]) * f, 1, 0, 0, 0, 0);
			else
				mundo.sendParticles(GIZ, a[0], chao + (alto - chao) * f, a[1], 1, 0, 0, 0, 0);
		}
	}
}
