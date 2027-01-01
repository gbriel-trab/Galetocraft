package br.galetocraft.casa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.galista.Pistas;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Dia;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.spawn.HabitatGaletos;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.base.BaseRegras;

/**
 * As viagens: galetos da Caixa passam um dia numa região que o dono já conhece e voltam de manhã com coisas de lá no balaio, mais
 * espertos e, às vezes, com a notícia de alguém que viram. Quem é daquela região rende o dobro. Ninguém fica preso: o dono pode levar
 * um deles para o Bando a qualquer hora, e aí ele só deixa a viagem.
 */
public final class Jornadas {
	/** Mais longe que isto do poleiro o pedido não vale; e o dono só vê quem parte e quem chega estando por perto. */
	private static final double ALCANCE = 8, PERTO = 48;
	/** De onde eles vêm a pé, e quanto tempo têm para chegar, cantar e sumir, em ticks. */
	private static final double DE_LONGE = 11;
	private static final int CAMINHO = 240, CANTA = 12, FICA = 70;

	/** Cliente → servidor: estes galetos vão para esta região. */
	public record Partir(BlockPos onde, String regiao, List<UUID> quem) implements CustomPacketPayload {
		public static final Type<Partir> TIPO = new Type<>(GaletocraftMod.id("jornada_partir"));
		static final StreamCodec<RegistryFriendlyByteBuf, Partir> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Partir::onde, ByteBufCodecs.STRING_UTF8, Partir::regiao,
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(8)).cast(), Partir::quem, Partir::new);

		@Override
		public Type<Partir> type() {
			return TIPO;
		}
	}

	/** Alguém chegando a pé com o que trouxe na cabeça. */
	private static final class Chegada {
		final GaloEntity corpo;
		final Vec3 ate;
		int tique, chegou = -1;

		Chegada(GaloEntity corpo, Vec3 ate) {
			this.corpo = corpo;
			this.ate = ate;
		}
	}

	private static final List<Chegada> CHEGANDO = new ArrayList<>();
	/** Os corpos que ainda estão se despedindo: se o dia vira antes de eles sumirem (o dono foi dormir), dão lugar a quem volta. */
	private static final Map<UUID, GaloEntity> SAINDO = new HashMap<>();

	/** Quem está na estrada, de qualquer poleiro deste dono, e o dia em que saiu: ninguém viaja por dois lugares ao mesmo tempo. O cliente sabe. */
	private static final AttachmentType<Map<UUID, Long>> FORA = AttachmentRegistry.create(GaletocraftMod.id("na_estrada"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG)).copyOnDeath()
					.syncWith(ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.VAR_LONG), AttachmentSyncPredicate.targetOnly()));

	private Jornadas() {}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Partir.TIPO, Partir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Partir.TIPO, (p, ctx) -> partir(ctx.player(), p));
		ServerTickEvents.END_SERVER_TICK.register(s -> CHEGANDO.removeIf(Jornadas::andar));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			CHEGANDO.clear();
			SAINDO.clear();
		});
	}

	// ---------------------------------------------------------------- quem pode ir

	/** Os galetos da Caixa que não moram em poleiro nenhum: os que estão sem o que fazer. */
	private static List<Guardado> parados(Player jogador) {
		final var casas = Moradores.de(jogador);
		return EquipeTreinador.de(jogador).reservas().stream().filter(g -> !casas.containsKey(g.id())).toList();
	}

	/** Desses, os que não estão na estrada. */
	public static List<Guardado> livres(Player jogador) {
		return parados(jogador).stream().filter(g -> !fora(jogador).containsKey(g.id())).toList();
	}

	/** Os galetos dele que estão viajando agora, e o dia em que saíram. */
	public static Map<UUID, Long> fora(Player jogador) {
		return jogador.getAttachedOrElse(FORA, Map.of());
	}

	/** Uma vez por segundo: quem saiu ontem já pode viajar de novo, mesmo que o poleiro dele esteja longe. */
	static void liberar(MinecraftServer servidor) {
		for (ServerPlayer p : servidor.getPlayerList().getPlayers()) {
			final Map<UUID, Long> antes = fora(p);
			if (antes.isEmpty())
				continue;
			final long hoje = Dia.hoje(p.level());
			final Map<UUID, Long> agora = new HashMap<>(antes);
			agora.values().removeIf(saiu -> saiu < hoje);
			if (agora.size() < antes.size())
				p.setAttached(FORA, Map.copyOf(agora));
		}
	}

	/** Este galeto é daquela região? */
	public static boolean deLa(Guardado g, Regiao r) {
		return HabitatGaletos.daRegiao(r).contains(g.especie());
	}

	// ---------------------------------------------------------------- partir

	/** Confere e manda. Devolve se partiram. */
	public static boolean partir(ServerPlayer jogador, Partir p) {
		final ServerLevel mundo = jogador.level();
		final Regiao r = Regioes.de(p.regiao());
		if (r == null || !Andancas.conhece(jogador, r) || !jogador.position().closerThan(Vec3.atCenterOf(p.onde()), ALCANCE)
				|| !(mundo.getBlockEntity(p.onde()) instanceof PoleiroMemoria casa) || !casa.ehDe(jogador) || casa.jornada() != null && !casa.jornada().voltou())
			return false;
		final List<Guardado> vao = livres(jogador).stream().filter(g -> p.quem().contains(g.id())).limit(BaseRegras.jornada().galetos()).toList();
		if (vao.isEmpty())
			return false;
		casa.jornada(new Jornada(r.id(), vao.stream().map(Guardado::id).toList(), Dia.hoje(mundo), false));
		final Map<UUID, Long> agora = new HashMap<>(fora(jogador));
		vao.forEach(g -> agora.put(g.id(), Dia.hoje(mundo)));
		jogador.setAttached(FORA, Map.copyOf(agora));
		for (int i = 0; i < vao.size(); i++)
			saiDeCena(mundo, jogador, casa, vao.get(i), i);
		jogador.displayClientMessage(Textos.t("viagem.partiram", r.nome()).withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	/** O que vai: desce perto do poleiro, canta para o dono, anda para longe, olha para trás e some. */
	private static void saiDeCena(ServerLevel mundo, ServerPlayer jogador, PoleiroMemoria casa, Guardado g, int qual) {
		final Vec3 onde = lugar(mundo, casa, g, 2.2, qual * 70 - 70 + casa.getBlockState().getValue(BlocoDoTerreiro.FACING).toYRot());
		final GaloEntity c = onde == null ? null : GaloEntity.porCopia(mundo, g, Papel.COMPANHIA, onde, 0);
		if (c == null)
			return;
		c.setInvulnerable(true);
		c.setCustomName(Apelidos.nome(g));
		PoleiroVida.sopro(mundo, c);
		c.despedirDe(jogador);
		SAINDO.put(g.id(), c);
	}

	/** Um lugar no chão a esta distância do poleiro, o mais perto possível deste rumo, em graus. */
	private static @Nullable Vec3 lugar(ServerLevel mundo, PoleiroMemoria casa, Guardado g, double longe, float rumo) {
		final var tipo = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(g.especie()));
		final Vec3 meio = Vec3.atBottomCenterOf(casa.getBlockPos());
		for (int i = 0; i < 12; i++) {
			final double a = Math.toRadians(rumo + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 30);
			final Vec3 p = PoleiroVida.chao(mundo, meio.add(-Math.sin(a) * (longe + tipo.getWidth() / 2), 0, Math.cos(a) * (longe + tipo.getWidth() / 2)), tipo.getWidth(), tipo.getHeight());
			if (p != null)
				return p;
		}
		return null;
	}

	// ---------------------------------------------------------------- voltar

	/** O dia virou e o dono está no jogo? Então eles estão de volta: o que trouxeram entra no balaio. */
	static void conferir(ServerLevel mundo, PoleiroMemoria casa) {
		final Jornada j = casa.jornada();
		if (j == null || j.voltou() || Dia.hoje(mundo) <= j.saiu() || casa.dono() == null || !(mundo.getServer().getPlayerList().getPlayer(casa.dono()) instanceof ServerPlayer dono))
			return;
		casa.jornada(j.deVolta());
		j.quem().forEach(q -> {
			if (SAINDO.remove(q) instanceof GaloEntity c)
				c.discard();
		});
		final Regiao r = Regioes.de(j.regiao());
		final List<Guardado> foram = parados(dono).stream().filter(g -> j.quem().contains(g.id())).toList();
		if (r == null || foram.isEmpty())
			return; // o dono os chamou de volta antes da hora
		final List<Balaio.Presente> trazem = trazer(r, foram, mundo.getRandom().nextInt(r.traz().size()));
		casa.guardarPresentes(mundo, trazem);
		final Map<UUID, Integer> servicos = new HashMap<>();
		foram.forEach(g -> servicos.put(g.id(), BaseRegras.jornada().servicos() * (deLa(g, r) ? 2 : 1)));
		XpBando.trabalhou(dono, servicos, 1);
		Recados.avisar(dono, Recados.Assunto.BASE, Textos.t("viagem.voltaram", r.nome(), lista(trazem)), ChatFormatting.GREEN, false, casa.getBlockPos());
		if (mundo.getRandom().nextInt(100) < BaseRegras.jornada().pista()) {
			final Component viu = Pistas.contarDaRegiao(dono, Apelidos.nome(foram.getFirst()).getString(), HabitatGaletos.daRegiao(r));
			if (viu != null)
				Recados.avisar(dono, Recados.Assunto.GALISTA, Textos.t("viagem.viu", Apelidos.nome(foram.getFirst()), viu), ChatFormatting.AQUA, false, null);
		}
		if (dono.level() == mundo && dono.position().closerThan(Vec3.atCenterOf(casa.getBlockPos()), PERTO))
			for (int i = 0; i < trazem.size(); i++)
				chega(mundo, casa, foram.get(i), trazem.get(i).item(), i);
	}

	/** O que cada um traz: uma coisa de lá, uma diferente para cada, e em dobro para quem está em casa naquela terra. */
	static List<Balaio.Presente> trazer(Regiao r, List<Guardado> foram, int comeca) {
		final List<Balaio.Presente> l = new ArrayList<>();
		for (int i = 0; i < foram.size(); i++) {
			final Guardado g = foram.get(i);
			final ItemStack item = r.traz().get((comeca + i) % r.traz().size()).pilha(deLa(g, r) ? 2 : 1);
			l.add(new Balaio.Presente(g.id(), Apelidos.nome(g), false, 1, item));
		}
		return Collections.unmodifiableList(l);
	}

	private static Component lista(List<Balaio.Presente> trazem) {
		final var l = Component.empty();
		for (Balaio.Presente p : trazem) {
			if (!l.getSiblings().isEmpty())
				l.append(" · ");
			l.append(Component.empty().append(p.item().getHoverName()).append(" ×" + p.item().getCount()));
		}
		return l;
	}

	/** Um deles aparece ao longe com o que trouxe na cabeça e vem andando até o balaio. */
	private static void chega(ServerLevel mundo, PoleiroMemoria casa, Guardado g, ItemStack item, int qual) {
		final Vec3 onde = lugar(mundo, casa, g, DE_LONGE - qual, casa.getBlockState().getValue(BlocoDoTerreiro.FACING).toYRot() + qual * 14 - 14);
		final GaloEntity c = onde == null ? null : GaloEntity.porCopia(mundo, g, Papel.COMPANHIA, onde, 0);
		if (c == null)
			return;
		c.setInvulnerable(true);
		c.setCustomName(Apelidos.nome(g));
		c.removeAllGoals(o -> !(o instanceof LookAtPlayerGoal));
		c.levar(item);
		CHEGANDO.add(new Chegada(c, PoleiroBlock.balaio(casa.getBlockPos(), casa.getBlockState())));
	}

	/** Um tick de quem chega. Devolve true quando ele já se recolheu. */
	private static boolean andar(Chegada v) {
		final GaloEntity c = v.corpo;
		if (c.isRemoved() || !(c.level() instanceof ServerLevel mundo))
			return true;
		v.tique++;
		if (v.chegou < 0) {
			final boolean perto = c.position().closerThan(v.ate, 1.4 + c.getBbWidth() / 2);
			if (perto || v.tique > CAMINHO || v.tique > 20 && v.tique % 20 == 0 && c.getNavigation().isDone()) {
				v.chegou = v.tique;
				c.getNavigation().stop();
				c.getLookControl().setLookAt(v.ate);
				c.levar(ItemStack.EMPTY);
			} else if (v.tique % 20 == 1) {
				c.getNavigation().moveTo(v.ate.x, v.ate.y, v.ate.z, 1);
			}
			return false;
		}
		if (v.tique == v.chegou + CANTA) {
			c.cantar();
		} else if (v.tique >= v.chegou + FICA) {
			PoleiroVida.sopro(mundo, c);
			c.discard();
			return true;
		}
		return false;
	}
}
