package br.galetocraft.terra;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mato.Trilha;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * As maravilhas do mapa: construções soltas (balão-galo, ninho gigante, esfinge, navio encalhado...) que aparecem no caminho de quem anda.
 * Chegar numa delas é achado: o nome dela na tela, um punhado de Grãos e o lugar marcado no mapa. São {@link #TODAS}, e quem viu todas
 * ganha uma Pena Mestra.
 */
public final class Maravilhas {
	public static final TagKey<Structure> ETIQUETA = TagKey.create(Registries.STRUCTURE, GaletocraftMod.id("maravilha"));
	static final ResourceKey<StructureSet> CONJUNTO = ResourceKey.create(Registries.STRUCTURE_SET, GaletocraftMod.id("maravilhas"));
	private static final String NOME = "maravilha_";
	public static final List<String> TODAS = List.of("labirinto", "ninho", "cabeca", "balao", "moinho", "mirante", "acampamento", "navio", "arvore", "esfinge",
			"ovo_de_gelo", "carroca", "pegada");
	/** Grãos por uma que ele nunca viu, e por outra igual em outro lugar. */
	private static final int NOVA = 25, OUTRA = 5;
	/** Quantas o jogador guarda: das mais antigas ele esquece o lugar, nunca o nome. */
	private static final int LEMBRA = 200;

	/** Uma que ele achou. */
	record Vista(String qual, BlockPos onde) {
		static final Codec<Vista> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("qual").forGetter(Vista::qual), BlockPos.CODEC.fieldOf("onde").forGetter(Vista::onde))
				.apply(i, Vista::new));
	}

	private static final AttachmentType<List<Vista>> VISTAS = AttachmentRegistry.create(GaletocraftMod.id("maravilhas"), b -> b.persistent(Vista.CODEC.listOf()).copyOnDeath());

	private Maravilhas() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			for (ServerPlayer p : s.getPlayerList().getPlayers())
				if ((s.getTickCount() + p.getId()) % 20 == 0 && !p.isSpectator() && p.isAlive() && p.level().dimension() == Level.OVERWORLD)
					olhar((ServerLevel) p.level(), p);
		});
		Lugares.fonte((p, saida) -> de(p).forEach(v -> saida.accept(new Lugar("maravilha", Level.OVERWORLD, v.onde(), nome(v.qual())))));
	}

	static List<Vista> de(ServerPlayer p) {
		return p.getAttachedOrElse(VISTAS, List.of());
	}

	/** Quantas das {@link #TODAS} este jogador já viu. */
	public static int quantas(ServerPlayer p) {
		return (int) de(p).stream().map(Vista::qual).distinct().count();
	}

	public static Component nome(String qual) {
		return Textos.t("maravilha." + qual);
	}

	private static void olhar(ServerLevel mundo, ServerPlayer p) {
		if (!mundo.structureManager().hasAnyStructureAt(p.blockPosition()))
			return;
		final StructureStart qual = mundo.structureManager().getStructureWithPieceAt(p.blockPosition(), ETIQUETA);
		if (!qual.isValid())
			return;
		final Identifier id = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(qual.getStructure());
		if (id != null && id.getPath().startsWith(NOME))
			achou(p, id.getPath().substring(NOME.length()), qual.getBoundingBox().getCenter());
	}

	/** O jogador chegou a uma maravilha. Devolve se foi achado (e não um lugar em que ele já esteve). */
	public static boolean achou(ServerPlayer p, String qual, BlockPos onde) {
		final List<Vista> antes = de(p);
		if (antes.stream().anyMatch(v -> v.onde().equals(onde)))
			return false;
		final boolean nova = antes.stream().noneMatch(v -> v.qual().equals(qual));
		final List<Vista> depois = new ArrayList<>(antes);
		depois.add(new Vista(qual, onde));
		// lotou: sai a mais antiga que tem outra igual
		for (int i = 0; depois.size() > LEMBRA && i < depois.size(); i++) {
			final String q = depois.get(i).qual();
			if (depois.stream().filter(v -> v.qual().equals(q)).count() > 1)
				depois.remove(i--);
		}
		p.setAttached(VISTAS, List.copyOf(depois));
		final int quantas = quantas(p);
		letreiro(p, nome(qual).copy().withStyle(ChatFormatting.GOLD), nova ? Textos.t("maravilha.quantas", quantas, TODAS.size()) : Textos.t("maravilha.outra"));
		dar(p, new ItemStack(ModItens.GRAOS, nova ? NOVA : OUTRA));
		if (nova) {
			Trilha.maravilha(p, qual);
			Recados.guardar(p, Recados.Assunto.AVISO, Textos.t("maravilha.recado", nome(qual), quantas, TODAS.size()), onde);
			if (quantas == TODAS.size()) {
				dar(p, new ItemStack(ModItens.PENAS_ESPECIAIS.get(PenaEspecial.MESTRA)));
				Recados.avisar(p, Recados.Assunto.PENA, Textos.t("maravilha.todas"), ChatFormatting.LIGHT_PURPLE, true, null);
			}
		}
		return true;
	}

	/** O nome grande no meio da tela, com uma linha embaixo e um toque de sino. */
	public static void letreiro(ServerPlayer p, Component grande, Component pequeno) {
		if (p.connection == null)
			return;
		p.connection.send(new ClientboundSetSubtitleTextPacket(pequeno));
		p.connection.send(new ClientboundSetTitleTextPacket(grande));
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.5f);
	}

	/** Para a mochila; se não cabe, aos pés dele. */
	public static void dar(ServerPlayer p, ItemStack pilha) {
		if (p.getInventory().getFreeSlot() < 0 || !p.getInventory().add(pilha))
			p.drop(pilha, false);
	}
}
