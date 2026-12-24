package br.galetocraft.desafio;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha.Fim;
import br.galetocraft.rinha.EventosRinha.Resultado;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Espantalho desafiante (ideia 26): a cópia de três galetos do dono luta por ele, comandada pelo jogo como um Mestre, mesmo com
 * ele fora. Só o dono muda o trio; quebrar, qualquer um quebra, como todo bloco. A primeira vitória do dia de cada visitante contra
 * cada dono dá XP e Têmpera; as outras são por esporte, e o dono treina de graça.
 */
public final class Espantalhos {
	public static BlockEntityType<EspantalhoMemoria> MEMORIA;

	/** O dia da última vitória paga contra cada dono. Fica com quem visita: pôr outro espantalho, ou o mesmo de novo, não paga duas vezes. */
	private static final AttachmentType<Map<UUID, Long>> PAGOS = AttachmentRegistry.create(GaletocraftMod.id("espantalhos_pagos"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG)).initializer(Map::of).copyOnDeath());

	private Espantalhos() {}

	/**
	 * Servidor → cliente: abre a tela (ou atualiza a que está aberta).
	 *
	 * @param guardou  resposta de quem acabou de guardar a cópia: só atualiza a tela que ainda estiver aberta
	 * @param meu      quem abriu é o dono: ele escolhe o trio e lê os papéis
	 * @param vale     a próxima vitória dá XP e Têmpera
	 * @param novos    chegou papel desde a última vez que o dono leu
	 * @param bilhetes só o dono recebe, do mais velho para o mais novo
	 */
	public record Abrir(BlockPos onde, boolean guardou, String dono, boolean meu, boolean vale, boolean novos, long hoje, List<Ficha> trio, List<Bilhete> bilhetes)
			implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("espantalho_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Abrir::onde, ByteBufCodecs.BOOL, Abrir::guardou,
				ByteBufCodecs.stringUtf8(64), Abrir::dono, ByteBufCodecs.BOOL, Abrir::meu, ByteBufCodecs.BOOL, Abrir::vale, ByteBufCodecs.BOOL, Abrir::novos,
				ByteBufCodecs.VAR_LONG, Abrir::hoje, Ficha.CODEC.apply(ByteBufCodecs.list(EspantalhoMemoria.QUANTOS)), Abrir::trio,
				ByteBufCodecs.<List<Bilhete>>fromCodecWithRegistries(Bilhete.CODEC.listOf()), Abrir::bilhetes, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: o dono quer que a cópia destes galetos, como estão agora, lute por ele. */
	public record Escolher(BlockPos onde, List<UUID> galetos) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("espantalho_escolher"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Escolher::onde,
				UUIDUtil.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list(EspantalhoMemoria.QUANTOS)), Escolher::galetos, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: aceito a Rinha. */
	public record Lutar(BlockPos onde) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("espantalho_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Lutar::onde, Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		EspantalhoBlock.registrar();
		MEMORIA = ModBlocos.memoria("espantalho", EspantalhoMemoria::new, EspantalhoBlock.ESPANTALHO);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Escolher.TIPO, Escolher.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Escolher.TIPO, (p, ctx) -> escolher(ctx.player(), p.onde(), p.galetos()));
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (p, ctx) -> lutar(ctx.player(), p.onde()));
	}

	// ---------------------------------------------------------------- a vitória que vale

	/** Uma vitória deste jogador contra este espantalho, neste dia, dá XP e Têmpera? */
	static boolean vale(ServerPlayer quem, EspantalhoMemoria e, long dia) {
		return !e.de(quem.getUUID()) && e.fregues(quem.getUUID()).vale(dia) && vale(quem.getAttachedOrElse(PAGOS, Map.of()), e.dono(), dia);
	}

	/** Um dia que já passou não volta a valer se o relógio do mundo andar para trás. */
	static boolean vale(Map<UUID, Long> pagos, UUID dono, long dia) {
		return dono == null || pagos.getOrDefault(dono, -1L) < dia;
	}

	/** Venceu este dono neste dia. Os dias que já passaram saem da conta. */
	static Map<UUID, Long> pagou(Map<UUID, Long> pagos, UUID dono, long dia) {
		final Map<UUID, Long> m = new HashMap<>(pagos);
		m.values().removeIf(d -> d < dia);
		m.merge(dono, dia, Math::max);
		return Map.copyOf(m);
	}

	/** O espantalho desta metade de baixo, se o jogador pode mexer nele agora. */
	private static EspantalhoMemoria deste(ServerPlayer jogador, BlockPos onde) {
		return !GerenciadorRinhas.emRinha(jogador) && Escada.podeUsar(jogador, onde) && jogador.level().getBlockEntity(onde) instanceof EspantalhoMemoria e ? e : null;
	}

	/** O jogador clicou no espantalho. O dono que abre leu os papéis; espantalho sem dono (posto por comando) fica com quem clica. */
	public static void abrir(ServerPlayer jogador, BlockPos onde) {
		final EspantalhoMemoria e = deste(jogador, onde);
		if (e == null)
			return;
		if (e.semDono() || e.de(jogador.getUUID()))
			e.doDono(jogador);
		else if (e.trio().isEmpty()) {
			Roda.avisar(jogador, Textos.t("espantalho.vazio", e.nome()));
			return;
		}
		mandar(jogador, onde, e, e.getBlockState().getValue(EspantalhoBlock.BILHETE), false);
		if (e.de(jogador.getUUID()))
			EspantalhoBlock.bilhete(jogador.level(), onde, false);
	}

	private static void mandar(ServerPlayer jogador, BlockPos onde, EspantalhoMemoria e, boolean novos, boolean guardou) {
		final boolean meu = e.de(jogador.getUUID());
		final long hoje = Dia.hoje(jogador.level());
		ServerPlayNetworking.send(jogador, new Abrir(onde, guardou, e.nome(), meu, vale(jogador, e, hoje), meu && novos, hoje,
				e.trio().stream().map(Ficha::de).toList(), meu ? e.bilhetes() : List.of()));
	}

	/** O dono escolheu de um a três galetos, do Bando ou do Plantel. Vai o retrato deles neste momento: o que mudar depois não muda aqui. */
	public static boolean escolher(ServerPlayer jogador, BlockPos onde, List<UUID> pedidos) {
		final EspantalhoMemoria e = deste(jogador, onde);
		if (e == null || !e.de(jogador.getUUID()))
			return false;
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final List<Guardado> trio = Ficha.queExistem(pedidos.stream().distinct().limit(EspantalhoMemoria.QUANTOS).map(eq::achar).filter(Objects::nonNull)
				.map(g -> new Guardado(g.id(), g.especie(), g.individuo().copia(), Memoria.NOVA.comApelido(g.memoria().apelido()))).toList());
		if (trio.isEmpty())
			return false;
		e.trio(trio);
		jogador.level().playSound(null, onde, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1, 0.9f);
		mandar(jogador, onde, e, false, true);
		return true;
	}

	/** O jogador aceitou o desafio (ou o dono quer treinar). Devolve se a Rinha começou. */
	public static boolean lutar(ServerPlayer jogador, BlockPos onde) {
		final EspantalhoMemoria e = deste(jogador, onde);
		if (e == null || e.trio().isEmpty())
			return false;
		if (EquipeTreinador.de(jogador).equipe().isEmpty()) {
			Roda.avisar(jogador, Textos.t("desafio.sem_bando"));
			return false;
		}
		final Vec3 lugar = Roda.abrir(jogador, onde);
		if (lugar == null)
			return false;
		final long hoje = Dia.hoje(jogador.level());
		final boolean meu = e.de(jogador.getUUID()), vale = vale(jogador, e, hoje);
		final UUID dono = e.dono();
		final String titulo = Textos.em(jogador, meu ? "espantalho.titulo.meu" : "espantalho.titulo", e.nome());
		final Desafio d = new Desafio(Desafio.Tipo.ESPANTALHO, titulo, meu ? Textos.em(jogador, "espantalho.curto") : e.nome(), e.trio())
				.falando(Textos.em(jogador, meu ? "espantalho.abertura.meu" : vale ? "espantalho.abertura.vale" : "espantalho.abertura", e.nome()))
				.aoVencer(Textos.em(jogador, meu ? "espantalho.venceu.meu" : "espantalho.venceu", e.nome()))
				.nofim(Textos.em(jogador, meu ? "espantalho.perdeu.meu" : "espantalho.perdeu", e.nome()),
						Textos.em(jogador, meu ? "espantalho.largou.meu" : "espantalho.largou", e.nome()))
				.em(lugar)
				.aoTerminar(r -> acabou(r, onde, dono, hoje));
		if (!vale)
			d.semXp().semTempera();
		return GerenciadorRinhas.iniciar(jogador, d, null);
	}

	/**
	 * O papel vai para o chapéu, se o espantalho ainda está lá. Treino do dono e Rinha que o mundo interrompeu não deixam papel.
	 *
	 * @param dia o dia em que a Rinha começou, que é o que decidiu se ela valia: se o dia vira no meio, o prêmio de amanhã continua lá
	 */
	private static void acabou(Resultado r, BlockPos onde, UUID dono, long dia) {
		final ServerPlayer p = r.jogador();
		if (r.venceu() && dono != null && !dono.equals(p.getUUID()))
			p.setAttached(PAGOS, pagou(p.getAttachedOrElse(PAGOS, Map.of()), dono, dia));
		if (r.fim() != Fim.INTERROMPIDA && p.level().isLoaded(onde) && p.level().getBlockEntity(onde) instanceof EspantalhoMemoria e && !e.de(p.getUUID()))
			e.anotar(p.getUUID(), p.getGameProfile().name(), dia, r.venceu());
	}

	/** Só para o teste automático: passa o espantalho para outro dono (quem não está no jogo). */
	public static void testeDono(ServerPlayer p, BlockPos onde, UUID dono, String nome) {
		if (p.level().getBlockEntity(onde) instanceof EspantalhoMemoria e)
			e.testeDono(dono, nome);
	}

	/** Só para o teste automático: uma semana de gente passando por aqui. */
	public static void testeVisitas(ServerPlayer p, BlockPos onde) {
		if (!(p.level().getBlockEntity(onde) instanceof EspantalhoMemoria e))
			return;
		final long hoje = Dia.hoje(p.level());
		final String[] gente = { "Zeca", "Bia", "Bia_do_Terreiro9", "Tonho", "MariaBonita" };
		for (int dia = 6; dia >= 0; dia--)
			for (int i = 0; i < gente.length; i++)
				for (int vez = 0; vez <= (dia * 3 + i) % 4; vez++)
					e.anotar(new UUID(40 + i, i), gente[i], hoje - dia, (dia + i + vez) % 5 == 0);
	}
}
