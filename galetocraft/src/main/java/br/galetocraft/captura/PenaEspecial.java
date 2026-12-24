package br.galetocraft.captura;

import java.util.Collections;
import java.util.Locale;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.spawn.Lugares;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * As onze penas especiais. Cada uma é um item à parte (empilha 16), usa o nível de Pena do jogador e só se gasta quando
 * captura. A hora de cada uma está em {@link #naoServe}; os números, em {@code galetocraft_dados/penas.json}.
 */
public enum PenaEspecial {
	/** À noite. */
	SERENO,
	/** Em caverna e no Nether. */
	TOCA,
	/** Na água ou na chuva. */
	MOLHADA,
	/** Galeto pesado. */
	CHUMBO,
	/** Galeto veloz. */
	VENTO,
	/** Espécie que o jogador já capturou. */
	FIGURINHA,
	/** Mesmo elemento do primeiro do Bando. */
	PINTADA,
	/** Galeto que já escapou deste jogador. */
	TEIMOSA,
	/** Só na primeira tentativa; errou, ele cisma na hora. */
	PRIMEIRA,
	/** Não ajuda a capturar: quem vem com ela chega com Têmpera. */
	CAFUNE,
	/** Captura certa, menos Lenda. Uma por Mestre vencido. */
	MESTRA;

	/** O nome do item: "pena_sereno", "pena_toca"... */
	public final String id = "pena_" + name().toLowerCase(Locale.ROOT);

	public Item item() {
		return BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id));
	}

	/** A pena especial deste item, ou null se ele é outra coisa (a Pena de Captura, por exemplo). */
	public static @Nullable PenaEspecial de(ItemStack pilha) {
		return pilha.getItem() instanceof PenaEspecialItem i ? i.pena : null;
	}

	/** O que ela soma na conta, na hora certa. */
	int soma() {
		return this == PRIMEIRA ? ContaDaPena.DE_PRIMEIRA : this == CAFUNE ? 0 : ContaDaPena.ESPECIAL;
	}

	/** Por que não é a hora dela com este galeto (chave do texto), ou null se é. Na hora errada ela nem tenta. */
	@Nullable String naoServe(ServerPlayer jogador, GaloEntity alvo) {
		return serve(jogador, alvo) ? null : "captura.nao_serve." + name().toLowerCase(Locale.ROOT);
	}

	private boolean serve(ServerPlayer jogador, GaloEntity alvo) {
		final Especie esp = alvo.dadosEspecie();
		final ServerLevel mundo = (ServerLevel) alvo.level();
		return switch (this) {
			case SERENO -> mundo.isDarkOutside();
			case TOCA -> Lugares.naToca(mundo, alvo.blockPosition(), ContaDaPena.numero("especiais", "toca_luz_do_ceu"));
			case MOLHADA -> alvo.isInWater() || mundo.isRaining() && Lugares.aCeuAberto(mundo, alvo.blockPosition());
			case CHUMBO -> esp.pesoKg() >= ContaDaPena.numero("especiais", "chumbo_kg");
			case VENTO -> esp.base(Atributo.VELOCIDADE) >= ContaDaPena.numero("especiais", "vento_agilidade");
			case FIGURINHA -> Descobertas.de(jogador).conhecimento(esp.id()) == Descobertas.Conhecimento.CAPTURADA;
			case PINTADA -> {
				final EquipeTreinador eq = EquipeTreinador.de(jogador);
				final Especie primeiro = eq.equipe().isEmpty() ? null : DadosGaletocraft.get().especie(eq.equipe().get(0).especie());
				yield primeiro != null && !Collections.disjoint(primeiro.elementos(), esp.elementos());
			}
			case TEIMOSA -> Cisma.escapou(alvo, jogador);
			case PRIMEIRA -> Cisma.erros(alvo, jogador) == 0;
			case CAFUNE -> true;
			case MESTRA -> !Regras.lendario(esp.raridade());
		};
	}
}
