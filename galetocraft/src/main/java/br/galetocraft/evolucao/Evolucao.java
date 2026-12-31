package br.galetocraft.evolucao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

/**
 * Evolução: a primeira forma vira a adulta no nível {@value #NIVEL}, e quem decide a hora é a pessoa. Quando ele está pronto o jogo só avisa,
 * uma vez, e o botão "Evoluir" fica na roda, no Bando e na página dele. Apertou, a tela fecha e tudo acontece no mundo, na frente da pessoa
 * ({@link CenaDaEvolucao}). O galeto é o mesmo: nível, Sangue, Têmpera, golpes, nome de guerra e história continuam com ele.
 * <p>
 * Um "sim" nunca se perde calado: no meio de uma Rinha, da festa dela ou com outro evoluindo, ele fica na fila e a pessoa é avisada.
 */
public final class Evolucao {
	public static final int NIVEL = 20;

	/** Cliente → servidor: evolua este. */
	public record Evoluir(UUID galeto) implements CustomPacketPayload {
		public static final Type<Evoluir> TIPO = new Type<>(GaletocraftMod.id("evolucao_sim"));
		static final StreamCodec<RegistryFriendlyByteBuf, Evoluir> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Evoluir::galeto, Evoluir::new);

		@Override
		public Type<Evoluir> type() {
			return TIPO;
		}
	}

	/** Servidor → quem está perto: este corpo começou a mudar, e estoura daqui a tantos ticks. {@code cresce}: o adulto é tantas vezes mais alto. */
	public record Comecou(int corpo, String para, int estoura, float cresce) implements CustomPacketPayload {
		public static final Type<Comecou> TIPO = new Type<>(GaletocraftMod.id("evolucao_comecou"));
		static final StreamCodec<RegistryFriendlyByteBuf, Comecou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Comecou::corpo, ByteBufCodecs.STRING_UTF8, Comecou::para,
				ByteBufCodecs.VAR_INT, Comecou::estoura, ByteBufCodecs.FLOAT, Comecou::cresce, Comecou::new);

		@Override
		public Type<Comecou> type() {
			return TIPO;
		}
	}

	/** Servidor → quem está perto: estourou, e o adulto é este corpo. Só o dono recebe o nome e os golpes que ele aprendeu ({@code nome} vazio = é de outra pessoa). */
	public record Virou(int corpo, int antigo, float cresce, String nome, String para, List<String> golpes) implements CustomPacketPayload {
		public static final Type<Virou> TIPO = new Type<>(GaletocraftMod.id("evolucao_virou"));
		static final StreamCodec<RegistryFriendlyByteBuf, Virou> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Virou::corpo, ByteBufCodecs.VAR_INT, Virou::antigo, ByteBufCodecs.FLOAT,
				Virou::cresce, ByteBufCodecs.STRING_UTF8, Virou::nome, ByteBufCodecs.STRING_UTF8, Virou::para, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Virou::golpes, Virou::new);

		@Override
		public Type<Virou> type() {
			return TIPO;
		}
	}

	/** De quem cada pessoa já foi avisada desde que entrou, e os avisos que esperam a Rinha e a festa acabarem. */
	private static final Map<UUID, Set<UUID>> AVISADOS = new HashMap<>(), AVISAR = new HashMap<>();
	/** Os que já têm o "sim" e esperam a vez, por pessoa. */
	private static final Map<UUID, List<UUID>> FILA = new HashMap<>();

	private Evolucao() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Comecou.TIPO, Comecou.CODEC);
		PayloadTypeRegistry.playS2C().register(Virou.TIPO, Virou.CODEC);
		PayloadTypeRegistry.playC2S().register(Evoluir.TIPO, Evoluir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Evoluir.TIPO, (p, ctx) -> pedir(ctx.player(), p.galeto()));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> vigiar(conexao.getPlayer(), EquipeTreinador.de(conexao.getPlayer())));
		ServerPlayerEvents.LEAVE.register(p -> {
			// quem já disse "sim" e saiu volta com ele adulto
			CenaDaEvolucao.apressar(p);
			final List<UUID> esperavam = FILA.remove(p.getUUID());
			if (esperavam != null)
				esperavam.forEach(id -> virar(p, id));
			AVISADOS.remove(p.getUUID());
			AVISAR.remove(p.getUUID());
		});
		ServerTickEvents.END_SERVER_TICK.register(Evolucao::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			AVISADOS.clear();
			AVISAR.clear();
			FILA.clear();
			CenaDaEvolucao.limpar();
		});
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

	/** Chamado toda vez que a equipe é gravada: quem acaba de chegar ao nível rende um aviso, um só. */
	public static void vigiar(ServerPlayer p, EquipeTreinador eq) {
		for (Guardado g : eq.equipe())
			if (pronto(g) && AVISADOS.computeIfAbsent(p.getUUID(), k -> new HashSet<>()).add(g.id()))
				AVISAR.computeIfAbsent(p.getUUID(), k -> new LinkedHashSet<>()).add(g.id());
	}

	/** Nada no caminho: nem Rinha, nem festa, nem outro evoluindo. */
	private static boolean livre(ServerPlayer p) {
		return p.isAlive() && !p.isSpectator() && !p.isSleeping() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && !CenaDaEvolucao.corre(p);
	}

	private static void tick(MinecraftServer s) {
		CenaDaEvolucao.tick(s);
		if (FILA.isEmpty() && AVISAR.isEmpty())
			return;
		for (ServerPlayer p : new ArrayList<>(s.getPlayerList().getPlayers())) {
			if (!FILA.containsKey(p.getUUID()) && !AVISAR.containsKey(p.getUUID()) || !livre(p))
				continue;
			final Set<UUID> avisar = AVISAR.remove(p.getUUID());
			if (avisar != null)
				avisar.forEach(id -> avisar(p, id));
			final List<UUID> fila = FILA.get(p.getUUID());
			if (fila == null)
				continue;
			final UUID vez = fila.removeFirst();
			if (fila.isEmpty())
				FILA.remove(p.getUUID());
			pedir(p, vez);
		}
	}

	/** Uma Rinha vai começar: quem estava no meio da evolução termina na hora, e já entra adulto. */
	public static void apressar(ServerPlayer p) {
		CenaDaEvolucao.apressar(p);
	}

	/** Há um galeto desta pessoa evoluindo agora? */
	public static boolean corre(ServerPlayer p) {
		return CenaDaEvolucao.corre(p);
	}

	/** Este galeto está evoluindo agora, na frente da pessoa? */
	public static boolean evoluindo(ServerPlayer p, UUID galeto) {
		return CenaDaEvolucao.evoluindo(p, galeto);
	}

	/** Para as provas: o corpo de quem está evoluindo com esta pessoa (null = ninguém). */
	public static br.galetocraft.entidade.@Nullable GaloEntity testeCorpo(ServerPlayer p) {
		return CenaDaEvolucao.corpo(p);
	}

	private static void avisar(ServerPlayer p, UUID id) {
		final Guardado g = EquipeTreinador.de(p).achar(id);
		if (g == null || !pronto(g))
			return;
		p.displayClientMessage(Textos.t("evolucao.avisa", Apelidos.nome(g), Component.keybind("key.galetocraft.lancar").withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GOLD), false);
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.5f);
	}

	/** A pessoa mandou evoluir: começa já ou, se não é hora, entra na fila e ela fica sabendo. */
	public static void pedir(ServerPlayer p, UUID id) {
		final Guardado g = EquipeTreinador.de(p).achar(id);
		if (g == null || adulta(g) == null || CenaDaEvolucao.evoluindo(p, id))
			return;
		if (!pronto(g)) {
			p.displayClientMessage(Textos.t("evolucao.no_nivel", NIVEL).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (livre(p) && CenaDaEvolucao.comecar(p, g))
			return;
		final List<UUID> fila = FILA.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
		if (!fila.contains(id))
			fila.add(id);
		p.displayClientMessage(Textos.t("evolucao.espera", Apelidos.nome(g)).withStyle(ChatFormatting.GOLD), true);
	}

	/** Ele vira o adulto agora: troca na equipe, entra no Galetário e a pessoa lê a notícia. Devolve o adulto (null = não era a hora, ou ele não está mais com ela). */
	static @Nullable Guardado virar(ServerPlayer p, UUID id) {
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final Guardado antes = eq.achar(id);
		if (antes == null || !pronto(antes))
			return null;
		final Especie para = adulta(antes);
		final Guardado depois = adulto(antes);
		EquipeTreinador.gravar(p, eq.mudar(id, g -> depois));
		Descobertas.capturar(p, para, depois.individuo());
		p.displayClientMessage(Textos.t("evolucao.virou", Apelidos.nome(antes), para.nome()).withStyle(ChatFormatting.GOLD), false);
		return depois;
	}
}
