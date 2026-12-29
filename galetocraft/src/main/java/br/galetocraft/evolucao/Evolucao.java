package br.galetocraft.evolucao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * Evolução (pedido do dono, 29/12): a primeira forma vira a adulta no nível {@value #NIVEL}, e só por ele. O jogo pergunta antes; quem
 * diz "agora não" é perguntado de novo no nível seguinte, e o botão fica na página do galeto o tempo todo. O galeto é o mesmo:
 * nível, Sangue, Têmpera, golpes, nome de guerra e história continuam com ele.
 */
public final class Evolucao {
	public static final int NIVEL = 20;

	/** Servidor → cliente: este galeto está pronto; pergunte quando a pessoa sossegar. */
	public record Oferecer(UUID galeto) implements CustomPacketPayload {
		public static final Type<Oferecer> TIPO = new Type<>(GaletocraftMod.id("evolucao_oferecer"));
		static final StreamCodec<RegistryFriendlyByteBuf, Oferecer> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Oferecer::galeto, Oferecer::new);

		@Override
		public Type<Oferecer> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: sim, evolua este. */
	public record Evoluir(UUID galeto) implements CustomPacketPayload {
		public static final Type<Evoluir> TIPO = new Type<>(GaletocraftMod.id("evolucao_sim"));
		static final StreamCodec<RegistryFriendlyByteBuf, Evoluir> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Evoluir::galeto, Evoluir::new);

		@Override
		public Type<Evoluir> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: evoluiu; a cena começa. {@code golpes}: os que ele aprendeu na hora, por ser adulto. */
	public record Evoluiu(UUID galeto, String de, String para, List<String> golpes) implements CustomPacketPayload {
		public static final Type<Evoluiu> TIPO = new Type<>(GaletocraftMod.id("evolucao_cena"));
		static final StreamCodec<RegistryFriendlyByteBuf, Evoluiu> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Evoluiu::galeto, ByteBufCodecs.STRING_UTF8,
				Evoluiu::de, ByteBufCodecs.STRING_UTF8, Evoluiu::para, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Evoluiu::golpes, Evoluiu::new);

		@Override
		public Type<Evoluiu> type() {
			return TIPO;
		}
	}

	/** Em que nível cada galeto já foi oferecido, por jogador: a pergunta só volta quando ele sobe mais um. */
	private static final Map<UUID, Map<UUID, Integer>> PERGUNTADOS = new HashMap<>();

	private Evolucao() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Oferecer.TIPO, Oferecer.CODEC);
		PayloadTypeRegistry.playS2C().register(Evoluiu.TIPO, Evoluiu.CODEC);
		PayloadTypeRegistry.playC2S().register(Evoluir.TIPO, Evoluir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Evoluir.TIPO, (p, ctx) -> evoluir(ctx.player(), p.galeto()));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> vigiar(conexao.getPlayer(), EquipeTreinador.de(conexao.getPlayer())));
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> PERGUNTADOS.remove(conexao.getPlayer().getUUID()));
	}

	// ---------------------------------------------------------------- as contas

	/** Em quem este galeto vira (null = já é adulto, ou a espécie não é conhecida). */
	public static @Nullable Especie adulta(Guardado g) {
		return adulta(DadosGaletocraft.get().especie(g.especie()));
	}

	public static @Nullable Especie adulta(@Nullable Especie e) {
		return e == null || !e.primeiraForma() ? null : DadosGaletocraft.get().especie(e.formaAdulta());
	}

	/** Já pode evoluir? */
	public static boolean pronto(Guardado g) {
		return g.individuo().nivel() >= NIVEL && adulta(g) != null;
	}

	/** O mesmo galeto, adulto: tudo o que é dele continua. Os golpes que só o adulto sabe entram nas vagas livres. */
	static Guardado adulto(Guardado g) {
		final Especie para = adulta(g);
		final Individuo ind = g.individuo().copia();
		final List<String> leva = EquiparGolpes.escolhidos(para, ind);
		if (!leva.isEmpty()) {
			for (Aprendizado.Item novo : novos(g))
				if (leva.size() < Individuo.VAGAS_GOLPES && !leva.contains(novo.id()))
					leva.add(novo.id());
			ind.escolherGolpes(leva);
		}
		return new Guardado(g.id(), para.id(), ind, g.memoria(), g.agrado(), g.linhagem());
	}

	/** Os golpes que ele aprende na hora em que vira adulto. */
	static List<Aprendizado.Item> novos(Guardado g) {
		final Especie de = DadosGaletocraft.get().especie(g.especie()), para = adulta(de);
		final List<String> sabia = Aprendizado.get().porNivel(de.numero()).stream().map(Aprendizado.Item::id).toList();
		return Aprendizado.get().porNivel(para.numero()).stream().filter(i -> i.nivel() <= g.individuo().nivel() && !sabia.contains(i.id())).toList();
	}

	// ---------------------------------------------------------------- no mundo

	/** Chamado toda vez que a equipe é gravada: quem acaba de chegar ao nível (ou subiu mais um depois de um "agora não") é oferecido. */
	public static void vigiar(ServerPlayer p, EquipeTreinador eq) {
		for (Guardado g : eq.equipe()) {
			if (!pronto(g))
				continue;
			final Map<UUID, Integer> dele = PERGUNTADOS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
			if (dele.getOrDefault(g.id(), 0) >= g.individuo().nivel() || !ServerPlayNetworking.canSend(p, Oferecer.TIPO))
				continue;
			dele.put(g.id(), g.individuo().nivel());
			ServerPlayNetworking.send(p, new Oferecer(g.id()));
		}
	}

	/** Evolui o galeto desta pessoa. Devolve o galeto adulto, ou null se não era a hora. */
	public static @Nullable Guardado evoluir(ServerPlayer p, UUID id) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado antes = eq.achar(id);
		if (antes == null || !pronto(antes) || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return null;
		final Especie para = adulta(antes);
		final List<String> golpes = new ArrayList<>(novos(antes).stream().map(Aprendizado.Item::id).toList());
		final Guardado depois = adulto(antes);
		// o corpo que está no mundo é o do pequeno: sai, e o grande volta para o mesmo lugar
		final boolean aoLado = ColoEMontaria.aoLado(p) != null && id.equals(ColoEMontaria.quemEstaFora(p));
		ColoEMontaria.deixou(p, id);
		EquipeTreinador.gravar(p, eq.mudar(id, g -> depois));
		Descobertas.capturar(p, para, depois.individuo());
		if (aoLado)
			ColoEMontaria.porAoLado(p, depois);
		if (ServerPlayNetworking.canSend(p, Evoluiu.TIPO))
			ServerPlayNetworking.send(p, new Evoluiu(id, antes.especie(), para.id(), golpes));
		final ServerLevel mundo = p.level();
		mundo.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.8, 0.6, 0.25);
		mundo.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6f, 1.4f);
		p.displayClientMessage(Textos.t("evolucao.virou", Apelidos.nome(antes), para.nome()).withStyle(ChatFormatting.GOLD), false);
		return depois;
	}
}
