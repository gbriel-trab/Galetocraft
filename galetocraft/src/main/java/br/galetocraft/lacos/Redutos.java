package br.galetocraft.lacos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.jogador.Recados;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.LugaresDoMato.Solto;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mundo.Dia;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Os redutos (ideia 13): o mato onde alguém soltou três galetos iguais. Todo dia, quando há gente por ali, um daquela espécie
 * aparece e fica até o dia virar. Quem solta mais ali faz o reduto crescer: dois por dia, e depois um deles com sangue melhor. As contas são de {@link LugaresDoMato}; aqui elas moram no mundo, com o dono, e chegam à
 * tela dele. Com a regra das visitas em zero, o reduto também não traz ninguém.
 */
public final class Redutos {
	/** De quem → os lugares dele. Guardado no mundo principal: vale para quem passar por ali, com o dono jogando ou não. */
	private static final AttachmentType<Map<UUID, LugaresDoMato>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("redutos"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, LugaresDoMato.CODEC)));
	/** De quanto em quanto tempo olhar se há alguém num reduto (ticks). */
	private static final int OLHADA = 100;

	private Redutos() {}

	/** Servidor → cliente: os lugares do jogador. {@code cheio}: um lugar ficou pronto e os cinco redutos estão ocupados. */
	public record Meus(LugaresDoMato lugares, boolean cheio) implements CustomPacketPayload {
		public static final Type<Meus> TIPO = new Type<>(GaletocraftMod.id("redutos"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Meus> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(LugaresDoMato.CODEC), Meus::lugares, ByteBufCodecs.BOOL, Meus::cheio, Meus::new);

		@Override
		public Type<Meus> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: desfaz este reduto (ou desiste do lugar que estava esperando vaga). */
	public record Desfazer(Reduto reduto) implements CustomPacketPayload {
		public static final Type<Desfazer> TIPO = new Type<>(GaletocraftMod.id("desfazer_reduto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Desfazer> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(Reduto.CODEC), Desfazer::reduto, Desfazer::new);

		@Override
		public Type<Desfazer> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Meus.TIPO, Meus.CODEC);
		PayloadTypeRegistry.playC2S().register(Desfazer.TIPO, Desfazer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Desfazer.TIPO, (d, ctx) -> desfazer(ctx.player(), d.reduto()));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> mandar(conexao.getPlayer(), false));
		ServerTickEvents.END_SERVER_TICK.register(Redutos::tick);
		Lugares.fonte((p, saida) -> de(p).redutos().forEach(r -> saida.accept(new Lugar("reduto",
				ResourceKey.create(Registries.DIMENSION, Identifier.parse(r.dimensao())), r.onde(),
				Textos.t("mapa.lugar.reduto", DadosGaletocraft.get().especie(r.especie()).nome())))));
	}

	// ---------------------------------------------------------------- guardar

	private static Map<UUID, LugaresDoMato> todos(MinecraftServer s) {
		return s.overworld().getAttachedOrElse(TIPO, Map.of());
	}

	public static LugaresDoMato de(ServerPlayer p) {
		return todos(p.level().getServer()).getOrDefault(p.getUUID(), LugaresDoMato.NENHUM);
	}

	private static void guardar(MinecraftServer s, UUID dono, LugaresDoMato novo) {
		final Map<UUID, LugaresDoMato> m = new HashMap<>(todos(s));
		if (novo.soltos().isEmpty() && novo.redutos().isEmpty())
			m.remove(dono);
		else
			m.put(dono, novo);
		s.overworld().setAttached(TIPO, Map.copyOf(m));
	}

	private static void mandar(ServerPlayer p, boolean cheio) {
		if (p.connection != null && ServerPlayNetworking.canSend(p, Meus.TIPO))
			ServerPlayNetworking.send(p, new Meus(de(p), cheio));
	}

	private static String dimensao(ServerLevel mundo) {
		return mundo.dimension().identifier().toString();
	}

	/** O jogador soltou um Caipira ou um Raçudo aqui: anota e, no terceiro igual, o lugar vira reduto. */
	static void soltou(ServerPlayer p, String especie, BlockPos onde) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final String bioma = mundo.getBiome(onde).unwrapKey().map(k -> k.identifier().toString()).orElse("");
		final LugaresDoMato antes = de(p), anotado = antes.mais(new Solto(especie, dimensao(mundo), onde.immutable(), bioma));
		guardarEAvisar(p, antes, anotado);
		for (Reduto r : anotado.redutos())
			if (antes.redutos().stream().anyMatch(a -> a.mesmo(r) && a.tamanho() < r.tamanho()))
				Recados.avisar(p, Recados.Assunto.REDUTO, Textos.t("mato.reduto_cresceu." + r.tamanho(), DadosGaletocraft.get().especie(r.especie()).nome()), ChatFormatting.GOLD, false, r.onde());
	}

	static void desfazer(ServerPlayer p, Reduto qual) {
		final LugaresDoMato antes = de(p), depois = antes.sem(qual);
		if (depois != antes)
			guardarEAvisar(p, antes, depois);
	}

	/** Se um lugar está pronto e cabe, vira reduto; se não cabe, o jogador escolhe qual desfaz. */
	private static void guardarEAvisar(ServerPlayer p, LugaresDoMato antes, LugaresDoMato anotado) {
		final Reduto pronto = anotado.pronto();
		final LugaresDoMato depois = anotado.comReduto(Dia.hoje((ServerLevel) p.level()));
		if (depois.equals(antes))
			return;
		guardar(p.level().getServer(), p.getUUID(), depois);
		final boolean cheio = pronto != null && depois == anotado;
		if (pronto != null && !cheio)
			Recados.avisar(p, Recados.Assunto.REDUTO, Textos.t("mato.virou_reduto", DadosGaletocraft.get().especie(pronto.especie()).nome()), ChatFormatting.GOLD, false, pronto.onde());
		mandar(p, cheio);
	}

	// ---------------------------------------------------------------- um por dia

	private static void tick(MinecraftServer s) {
		if (s.getTickCount() % OLHADA != 0 || todos(s).isEmpty())
			return;
		for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers()))
			visitar(p);
	}

	/** Os redutos em que este jogador está agora: em cada um, o galeto do dia aparece se ainda não veio. */
	static void visitar(ServerPlayer p) {
		final ServerLevel mundo = (ServerLevel) p.level();
		final String aqui = dimensao(mundo);
		final long hoje = Dia.hoje(mundo);
		if (!Visitas.recebe(p))
			return;
		for (Map.Entry<UUID, LugaresDoMato> dono : todos(mundo.getServer()).entrySet())
			for (Reduto r : dono.getValue().redutos())
				if (r.falta(hoje) && r.dimensao().equals(aqui) && LugaresDoMato.perto(r.onde(), p.blockPosition())
						&& Visitas.trazerMorador(p, r.especie(), r.onde(), Numeros.RAIO) instanceof GaloEntity g) {
					if (r.sangueMelhor(hoje))
						g.individuo().melhorarSangue(g.getRandom());
					// um por olhada: o mapa mudou, os outros ficam para a próxima
					guardar(mundo.getServer(), dono.getKey(), dono.getValue().veioAlguem(r, hoje));
					return;
				}
	}

	/** Marca, no galeto, o dia em que ele veio. */
	private static final String DIA = "galetocraft_dia_";

	/** O galeto do reduto fica o dia inteiro; quando o dia vira, passa a ser uma visita como as outras. */
	public static void tick(GaloEntity g, ServerLevel mundo) {
		if (g.papel() != Papel.REDUTO || g.tickCount % 40 != 0 || g.emRinha())
			return;
		final String hoje = DIA + Dia.hoje(mundo);
		if (g.getTags().contains(hoje))
			return;
		if (g.getTags().stream().noneMatch(t -> t.startsWith(DIA))) {
			g.addTag(hoje);
			return;
		}
		List.copyOf(g.getTags()).stream().filter(t -> t.startsWith(DIA)).forEach(g::removeTag);
		g.addTag(Visitas.MARCA);
		g.definirPapel(Papel.MATO);
	}

	// ---------------------------------------------------------------- teste

	/** Teste: troca os lugares do jogador. */
	public static void testeGuardar(ServerPlayer p, LugaresDoMato novo) {
		guardar(p.level().getServer(), p.getUUID(), novo);
		mandar(p, false);
	}
}
