package br.galetocraft.trabalho.companheiro;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Quem anda ao lado desta pessoa. Fica anotado nela: ao voltar para o mundo, ele volta junto. Morreu, ele volta para o Bando. */
public record Dupla(UUID galeto, String especie) {
	private static final Codec<Dupla> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("galeto").forGetter(Dupla::galeto),
			Codec.STRING.fieldOf("especie").forGetter(Dupla::especie)).apply(i, Dupla::new));

	public static final AttachmentType<Dupla> TIPO = AttachmentRegistry.create(GaletocraftMod.id("ao_lado"), b -> b.persistent(CODEC));

	/** Quantas vezes a pessoa já pediu cada trabalho com a tecla: quem já sabe não precisa mais da dica. */
	public static final AttachmentType<Map<String, Integer>> PEDIDOS = AttachmentRegistry.create(GaletocraftMod.id("ajudas_pedidas"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).initializer(Map::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.unboundedMap(Codec.STRING, Codec.INT)), AttachmentSyncPredicate.targetOnly()));

	/** Quantas vezes ela já pediu este trabalho. Vale nos dois lados. */
	public static int pedidos(Player quem, Talento t) {
		return quem.getAttachedOrElse(PEDIDOS, Map.of()).getOrDefault(t.id(), 0);
	}

	/** Como fica anotado quem só chamou o galeto para fora. */
	private static final String CHAMAR = "chamar";

	/** Já usou a tecla da ajuda alguma vez na vida? */
	public static boolean jaPediu(Player quem) {
		return !quem.getAttachedOrElse(PEDIDOS, Map.of()).isEmpty();
	}

	/** Já pediu um serviço de verdade? Só chamar o galeto para fora não conta. */
	public static boolean jaTrabalhou(Player quem) {
		return quem.getAttachedOrElse(PEDIDOS, Map.of()).keySet().stream().anyMatch(o -> !o.equals(CHAMAR));
	}

	static void pediu(Player quem, Talento t) {
		conta(quem, t.id());
	}

	/** Chamou o galeto sem pedir nada: a tecla ela já conhece. */
	public static void chamou(Player quem) {
		if (!jaPediu(quem))
			conta(quem, CHAMAR);
	}

	private static void conta(Player quem, String oque) {
		final Map<String, Integer> m = new HashMap<>(quem.getAttachedOrElse(PEDIDOS, Map.of()));
		m.merge(oque, 1, Integer::sum);
		quem.setAttached(PEDIDOS, Map.copyOf(m));
	}

	/** O primeiro serviço, para quem nunca usou a tecla: quem do Bando dela o faz. */
	public record Convite(Guardado quem, Talento t) {
		/** Se alguém sabe lenhar, uma árvore, que há em toda parte; se não, o que o primeiro do Bando mais sabe. null = já usou a tecla ou desligou a ajuda. Vale nos dois lados. */
		public static @Nullable Convite de(Player p) {
			final List<Guardado> bando = EquipeTreinador.de(p).equipe();
			if (bando.isEmpty() || jaPediu(p) || !Preferencias.de(p, Companheiro.AJUDA))
				return null;
			final Guardado lenhador = Talentos.melhor(bando.stream().filter(g -> Talentos.nivel(g, Talento.LENHA) > 0).toList(), Talento.LENHA);
			if (lenhador != null)
				return new Convite(lenhador, Talento.LENHA);
			final Guardado primeiro = bando.getFirst();
			return Talentos.de(primeiro).entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> new Convite(primeiro, e.getKey())).orElse(null);
		}

		/** "Aperte Z olhando para uma árvore" */
		public Component frase() {
			return Textos.t("agora.ajuda." + t.id(), Component.keybind("key.galetocraft.ajuda"));
		}
	}
}
