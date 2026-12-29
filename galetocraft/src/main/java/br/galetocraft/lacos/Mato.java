package br.galetocraft.lacos;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.itens.Itens;
import br.galetocraft.jogador.Recados;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/**
 * De volta ao mato (ideia 13): soltar um galeto onde a espécie dele vive. Ele aparece na frente do dono, canta, anda para o
 * mato, olha para trás e some ({@link GaloEntity#despedirDe}). Três iguais no mesmo lugar viram reduto ({@link Redutos}).
 */
public final class Mato {
	private Mato() {}

	/** Por que este galeto não pode ser solto agora. */
	public enum Trava {
		/** Pode. */
		NENHUMA,
		/** A Lenda não volta para o mato. */
		LENDA,
		/** Tem a estrela. */
		FAVORITO,
		/** O Bando ficaria vazio. */
		ULTIMO,
		/** A espécie não mora neste bioma. */
		LONGE
	}

	/** Cliente → servidor: solta este galeto aqui. */
	public record Soltar(UUID galeto) implements CustomPacketPayload {
		public static final Type<Soltar> TIPO = new Type<>(GaletocraftMod.id("soltar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Soltar> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Soltar::galeto,
				Soltar::new);

		@Override
		public Type<Soltar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Soltar.TIPO, Soltar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Soltar.TIPO, (p, ctx) -> soltar(ctx.player(), p.galeto()));
	}

	/** A mesma conta na tela e no servidor. */
	public static Trava trava(EquipeTreinador eq, Guardado g, Holder<Biome> bioma) {
		final Especie esp = DadosGaletocraft.get().especie(g.especie());
		if (esp == null || esp.raridade().startsWith("Lend"))
			return Trava.LENDA;
		if (!g.podeSair())
			return Trava.FAVORITO;
		if (eq.sem(g.id()) == null)
			return Trava.ULTIMO;
		return HabitatGaletos.vive(g.especie(), bioma) ? Trava.NENHUMA : Trava.LONGE;
	}

	/** Só os mais comuns formam reduto: Caipira e Raçudo. As primeiras formas, não: elas andam com a mãe. */
	public static boolean formaReduto(Especie esp) {
		return !esp.primeiraForma() && ("Comum".equals(esp.raridade()) || "Raro".equals(esp.raridade()));
	}

	/** Solta o galeto na frente do jogador. Devolve quem está indo embora, ou null se não pode agora. */
	public static GaloEntity soltar(ServerPlayer p, UUID id) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado g = eq.achar(id);
		final ServerLevel mundo = (ServerLevel) p.level();
		if (g == null || !p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p)
				|| trava(eq, g, mundo.getBiome(p.blockPosition())) != Trava.NENHUMA)
			return null;
		final Vec3 onde = naFrente(p, g.especie());
		final GaloEntity galo = GaloEntity.porCopia(mundo, g.especie(), g.individuo(), Papel.DESPEDIDA, onde,
				p.getYRot() + 180);
		if (galo == null)
			return null;
		EquipeTreinador.gravar(p, eq.sem(id));
		Itens.devolver(p, g.leva());
		ColoEMontaria.deixou(p, id);
		galo.despedirDe(p);
		Recados.avisar(p, Recados.Assunto.MATO, Textos.t("mato.voltou", Apelidos.nome(g)), ChatFormatting.GOLD, true, p.blockPosition());
		Caderneta.marcar(p, Caderneta.Meta.MATO);
		final Especie esp = DadosGaletocraft.get().especie(g.especie());
		if (formaReduto(esp))
			Redutos.soltou(p, g.especie(), p.blockPosition());
		return galo;
	}

	/** Três passos à frente do jogador, no chão, onde o corpo couber; no aperto, aos pés dele. */
	private static Vec3 naFrente(ServerPlayer p, String especie) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final EntityType<?> tipo = BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie));
		if (!ModEntidades.GALOS.contains(tipo))
			return p.position();
		for (double passos : new double[] { 3, 2.4, 1.8 })
			for (int giro : new int[] { 0, 25, -25, 50, -50, 90, -90 }) {
				final Vec3 la = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + giro).scale(passos + tipo.getWidth() / 2));
				for (int dy : new int[] { 0, 1, -1, 2, -2, -3 }) {
					final BlockPos pes = BlockPos.containing(la.x, p.getY() + dy + 0.01, la.z);
					final double y = pes.getY() + mundo.getBlockState(pes).getCollisionShape(mundo, pes).max(net.minecraft.core.Direction.Axis.Y, 0.5, 0.5);
					final double chao = Double.isInfinite(y) ? pes.getY() : y;
					final boolean apoiado = !mundo.getFluidState(pes).isEmpty()
							|| !mundo.getBlockState(pes.below()).getCollisionShape(mundo, pes.below()).isEmpty() || chao > pes.getY();
					if (apoiado && mundo.noCollision(tipo.getSpawnAABB(la.x, chao, la.z)))
						return new Vec3(la.x, chao, la.z);
				}
			}
		return p.position();
	}
}
