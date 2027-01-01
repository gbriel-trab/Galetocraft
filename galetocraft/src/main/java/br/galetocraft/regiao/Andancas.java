package br.galetocraft.regiao;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.jogador.Recados;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.terra.Maravilhas;
import br.galetocraft.texto.Textos;

/**
 * Por onde o jogador já andou: cada bioma em que ele pisou fica guardado, e o Atlas do livro vai se pintando. Chegar a uma região pela
 * primeira vez é achado, e andar por todos os lugares dela também.
 */
public final class Andancas {
	/** Grãos por uma região nova e por uma andada inteira. */
	private static final int NOVA = 25, INTEIRA = 50;
	/** De quanto em quanto tempo se olha onde cada um está, em ticks. */
	private static final int OLHA = 40;

	/** Os biomas em que ele já esteve ("minecraft:plains"). */
	private static final AttachmentType<Set<String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("andancas"),
			b -> b.persistent(Codec.STRING.listOf().xmap(Set::copyOf, s -> s.stream().sorted().toList())).copyOnDeath()
					.syncWith(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf), AttachmentSyncPredicate.targetOnly()));

	private Andancas() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers())
				if ((s.getTickCount() + p.getId()) % OLHA == 0 && p.isAlive() && !p.isSpectator() && !GerenciadorRinhas.emRinha(p))
					p.level().getBiome(p.blockPosition()).unwrapKey().ifPresent(k -> pisou(p, k.identifier().toString()));
		});
	}

	public static Set<String> de(Player p) {
		return p.getAttachedOrElse(TIPO, Set.of());
	}

	/** Em quantos lugares desta região ele já esteve. */
	public static int quantos(Player p, Regioes.Regiao r) {
		final Set<String> foi = de(p);
		return (int) r.biomas().stream().filter(foi::contains).count();
	}

	public static boolean conhece(Player p, Regioes.Regiao r) {
		return quantos(p, r) > 0;
	}

	/** As regiões por onde ele já andou. */
	public static Set<String> regioes(Player p) {
		return Regioes.todas().stream().filter(r -> conhece(p, r)).map(Regioes.Regiao::id).collect(Collectors.toSet());
	}

	public static Component nome(String bioma) {
		return Component.translatable(Identifier.parse(bioma).toLanguageKey("biome"));
	}

	/** O jogador está neste bioma. Devolve se foi a primeira vez. */
	public static boolean pisou(ServerPlayer p, String bioma) {
		final Regioes.Regiao r = Regioes.doBioma(bioma);
		final Set<String> antes = de(p);
		if (r == null || antes.contains(bioma))
			return false;
		final boolean nova = !conhece(p, r);
		final Set<String> agora = new HashSet<>(antes);
		agora.add(bioma);
		p.setAttached(TIPO, Set.copyOf(agora));
		if (EquipeTreinador.de(p).todos().isEmpty())
			return true; // ainda nem escolheu o primeiro galeto: o lugar fica no Atlas sem festa
		final int foi = quantos(p, r), total = r.biomas().size();
		if (foi == total && total > 1) {
			Maravilhas.letreiro(p, r.nome().withColor(r.cor()), Textos.t("atlas.inteira"));
			Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, INTEIRA));
			Recados.guardar(p, Recados.Assunto.ATLAS, Textos.t("atlas.recado.inteira", r.nome()), p.blockPosition());
		} else if (nova) {
			Maravilhas.letreiro(p, r.nome().withColor(r.cor()), Textos.t("atlas.nova", regioes(p).size(), Regioes.todas().size()));
			Maravilhas.dar(p, new ItemStack(ModItens.GRAOS, NOVA));
			Recados.guardar(p, Recados.Assunto.ATLAS, Textos.t("atlas.recado.nova", r.nome()), p.blockPosition());
		} else
			p.displayClientMessage(Textos.t("atlas.lugar", nome(bioma), foi, total).withStyle(ChatFormatting.GOLD), true);
		return true;
	}

	/** Para as provas: ele já andou por aqui, sem festa. */
	public static void testeGuardar(ServerPlayer p, Set<String> biomas) {
		p.setAttached(TIPO, Set.copyOf(biomas));
	}
}
