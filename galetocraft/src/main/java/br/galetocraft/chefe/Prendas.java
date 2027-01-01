package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.Recados;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * O que ganha quem ajudou a vencer um galeto que é de todos, ou uma vila. Quem não está no jogo na hora não perde nada: a prenda espera por
 * ele no mundo e é entregue quando ele volta.
 */
public final class Prendas {
	/** @param lutaram os galetos dele que entraram em campo */
	public record Luta(String especie, int nivel, List<UUID> lutaram) {
		static final Codec<Luta> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Luta::especie), Codec.INT.fieldOf("nivel").forGetter(Luta::nivel),
				UUIDUtil.CODEC.listOf().fieldOf("lutaram").forGetter(Luta::lutaram)).apply(i, Luta::new));
	}

	/**
	 * @param frase  o texto do aviso: "mutirao.premio", com a vila e a lista do que veio
	 * @param trofeu o desenho para o estandarte; vazio = nenhum
	 * @param itens  do mod: "buuz", "rede"
	 * @param luta   a XP que a Rinha não deu, porque ele já não estava em campo quando o outro caiu
	 */
	public record Prenda(String frase, Component vila, String trofeu, List<String> itens, Optional<Luta> luta) {
		static final Codec<Prenda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("frase").forGetter(Prenda::frase),
				ComponentSerialization.CODEC.fieldOf("vila").forGetter(Prenda::vila), Codec.STRING.fieldOf("trofeu").forGetter(Prenda::trofeu),
				Codec.STRING.listOf().fieldOf("itens").forGetter(Prenda::itens), Luta.CODEC.optionalFieldOf("luta").forGetter(Prenda::luta)).apply(i, Prenda::new));
	}

	/** No mundo de cima: as que esperam alguém voltar. */
	private static final AttachmentType<Map<UUID, List<Prenda>>> ESPERAM = AttachmentRegistry.create(GaletocraftMod.id("prendas"),
			b -> b.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Prenda.CODEC.listOf())));

	private Prendas() {}

	public static void registrar() {
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> receber(conexao.getPlayer()));
		ServerPlayerEvents.AFTER_RESPAWN.register((antes, p, vivo) -> receber(p));
	}

	/** Para agora, se a pessoa está no jogo, viva, e não luta; senão espera por ela. Na tela de morte, a mochila já não é dela. */
	public static void dar(ServerLevel mundo, UUID quem, Prenda prenda) {
		if (mundo.getServer().getPlayerList().getPlayer(quem) instanceof ServerPlayer p && p.isAlive() && !GerenciadorRinhas.emRinha(p))
			entregar(p, prenda);
		else
			guardar(mundo, quem, prenda);
	}

	private static void guardar(ServerLevel mundo, UUID quem, Prenda prenda) {
		final ServerLevel deCima = mundo.getServer().overworld();
		final Map<UUID, List<Prenda>> todas = new HashMap<>(deCima.getAttachedOrElse(ESPERAM, Map.of()));
		final List<Prenda> dele = new ArrayList<>(todas.getOrDefault(quem, List.of()));
		dele.add(prenda);
		todas.put(quem, List.copyOf(dele));
		deCima.setAttached(ESPERAM, Map.copyOf(todas));
	}

	/** O que esperava por esta pessoa: ela voltou ao jogo, renasceu, ou a Rinha dela acabou. */
	public static void receber(ServerPlayer p) {
		if (!p.isAlive())
			return;
		final ServerLevel deCima = p.level().getServer().overworld();
		final Map<UUID, List<Prenda>> todas = new HashMap<>(deCima.getAttachedOrElse(ESPERAM, Map.of()));
		final List<Prenda> dele = todas.remove(p.getUUID());
		if (dele == null)
			return;
		deCima.setAttached(ESPERAM, Map.copyOf(todas));
		dele.forEach(q -> entregar(p, q));
	}

	private static void entregar(ServerPlayer p, Prenda q) {
		final MutableComponent nomes = Component.empty();
		for (String id : q.itens()) {
			final ItemStack item = new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)));
			if (item.isEmpty())
				continue;
			nomes.append(nomes.getSiblings().isEmpty() ? "" : " · ").append(item.getHoverName());
			p.getInventory().placeItemBackInInventory(item);
		}
		Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t(q.frase(), q.vila(), nomes), ChatFormatting.GREEN, false, null);
		if (!q.trofeu().isEmpty())
			Trofeus.ganhar(p, q.trofeu());
		q.luta().ifPresent(l -> XpBando.ajudou(p, DadosGaletocraft.get().especie(l.especie()), l.nivel(), l.lutaram()));
	}

	/** Só para o teste automático: quantas esperam por esta pessoa. */
	public static int testeEsperam(ServerLevel mundo, UUID quem) {
		return mundo.getServer().overworld().getAttachedOrElse(ESPERAM, Map.of()).getOrDefault(quem, List.of()).size();
	}
}
