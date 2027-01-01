package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * A cara de cada caixa ({@link Caixas}): o nome que a pessoa deu a ela e a paisagem do fundo, que pode ser a de qualquer região que ela
 * já conheceu ({@link Andancas}). Também é daqui o pedido de pôr uma caixa em ordem.
 */
public final class Capas {
	/** Quantas letras cabem no nome de uma caixa. */
	public static final int TAMANHO = 16;

	/** O nome ("" = o número dela) e a região do fundo ("" = os ninhos de palha) de uma caixa, contada do zero. */
	public record Capa(int caixa, String nome, String fundo) {
		static final Codec<Capa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("caixa").forGetter(Capa::caixa),
				Codec.STRING.optionalFieldOf("nome", "").forGetter(Capa::nome), Codec.STRING.optionalFieldOf("fundo", "").forGetter(Capa::fundo)).apply(i, Capa::new));
		static final StreamCodec<io.netty.buffer.ByteBuf, Capa> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Capa::caixa,
				ByteBufCodecs.stringUtf8(TAMANHO * 4), Capa::nome, ByteBufCodecs.stringUtf8(64), Capa::fundo, Capa::new);

		boolean nua() {
			return nome.isEmpty() && fundo.isEmpty();
		}
	}

	/** Em que ordem ficam os galetos de uma caixa. Dois iguais nisso ficam como no Galetário, e o mais forte primeiro. */
	public enum Ordem {
		NUMERO(g -> 0),
		NIVEL(g -> -g.individuo().nivel()),
		ELEMENTO(g -> {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			return e == null || e.elementos().isEmpty() ? 99 : DadosGaletocraft.get().elementosDosGaletos().stream().toList().indexOf(e.elementos().getFirst());
		}),
		RARIDADE(g -> {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			return e == null ? 1 : -Regras.degrau(e.raridade());
		});

		final Comparator<Guardado> como;

		Ordem(Function<Guardado, Integer> chave) {
			como = Comparator.comparing(chave).thenComparing(Ordem::lugar).thenComparing(g -> -g.individuo().nivel()).thenComparing(Guardado::id);
		}

		private static int lugar(Guardado g) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			return e == null ? Integer.MAX_VALUE : e.lugar();
		}
	}

	/** Cliente → servidor: esta caixa passa a ter este nome e este fundo. */
	public record Mudar(Capa capa) implements CustomPacketPayload {
		public static final Type<Mudar> TIPO = new Type<>(GaletocraftMod.id("caixa_capa"));
		static final StreamCodec<RegistryFriendlyByteBuf, Mudar> CODEC = StreamCodec.composite(Capa.REDE, Mudar::capa, Mudar::new);

		@Override
		public Type<Mudar> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: põe os galetos desta caixa em ordem. */
	public record Arrumar(int caixa, int ordem) implements CustomPacketPayload {
		public static final Type<Arrumar> TIPO = new Type<>(GaletocraftMod.id("caixa_arrumar"));
		static final StreamCodec<RegistryFriendlyByteBuf, Arrumar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Arrumar::caixa,
				ByteBufCodecs.VAR_INT, Arrumar::ordem, Arrumar::new);

		@Override
		public Type<Arrumar> type() {
			return TIPO;
		}
	}

	/** Só as caixas que a pessoa enfeitou. */
	private static final AttachmentType<List<Capa>> GUARDADAS = AttachmentRegistry.create(GaletocraftMod.id("capas_das_caixas"),
			b -> b.persistent(Capa.CODEC.listOf()).copyOnDeath().syncWith(Capa.REDE.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly()));

	private Capas() {}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Mudar.TIPO, Mudar.CODEC);
		PayloadTypeRegistry.playC2S().register(Arrumar.TIPO, Arrumar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mudar.TIPO, (p, ctx) -> mudar(ctx.player(), p.capa()));
		ServerPlayNetworking.registerGlobalReceiver(Arrumar.TIPO, (p, ctx) -> arrumar(ctx.player(), p));
	}

	/** A capa desta caixa; sem enfeite nenhum, uma vazia. */
	public static Capa de(@Nullable Player p, int caixa) {
		if (p != null)
			for (Capa c : p.getAttachedOrElse(GUARDADAS, List.<Capa>of()))
				if (c.caixa() == caixa)
					return c;
		return new Capa(caixa, "", "");
	}

	/** Para o teste: esta capa, sem conferir nada. */
	public static void testeGuardar(ServerPlayer p, List<Capa> capas) {
		p.setAttached(GUARDADAS, List.copyOf(capas));
	}

	/** O que a pessoa escreveu, pronto para guardar. */
	public static String limpar(String escrito) {
		return Apelidos.limpar(escrito, TAMANHO);
	}

	/** Só o que vale: uma caixa que existe, um nome limpo e um fundo que ela já conheceu. */
	static void mudar(ServerPlayer p, Capa pedida) {
		if (pedida.caixa() < 0 || pedida.caixa() >= Caixas.quantas(Caixas.arrumar(EquipeTreinador.de(p))) || !Caixas.pertoDela(p))
			return;
		final Regioes.Regiao r = Regioes.de(pedida.fundo());
		final String fundo = r != null && Andancas.conhece(p, r) ? r.id() : pedida.fundo().isEmpty() ? "" : de(p, pedida.caixa()).fundo();
		final Capa nova = new Capa(pedida.caixa(), limpar(pedida.nome()), fundo);
		final List<Capa> l = new ArrayList<>(p.getAttachedOrElse(GUARDADAS, List.<Capa>of()));
		l.removeIf(c -> c.caixa() == nova.caixa());
		if (!nova.nua())
			l.add(nova);
		p.setAttached(GUARDADAS, List.copyOf(l));
	}

	static void arrumar(ServerPlayer p, Arrumar pedido) {
		if (pedido.ordem() < 0 || pedido.ordem() >= Ordem.values().length || GerenciadorRinhas.emRinha(p))
			return;
		final EquipeTreinador nova = ordenar(EquipeTreinador.de(p), pedido.caixa(), Ordem.values()[pedido.ordem()]);
		if (nova == null || !Caixas.pertoDela(p))
			return;
		EquipeTreinador.gravar(p, nova);
		Saude.soOBando(p);
	}

	/** Os galetos desta caixa nesta ordem, nos primeiros lugares dela; as outras caixas não mudam. Null se já estão assim. */
	public static @Nullable EquipeTreinador ordenar(EquipeTreinador agora, int caixa, Ordem ordem) {
		final EquipeTreinador eq = Caixas.arrumar(agora);
		final List<Guardado> nela = eq.reservas().stream().filter(g -> g.memoria().vaga() / Caixas.LUGARES == caixa).sorted(ordem.como).toList();
		final List<Guardado> todas = new ArrayList<>(eq.reservas());
		boolean mudou = false;
		for (int i = 0; i < nela.size(); i++) {
			final Guardado g = nela.get(i);
			final int casa = caixa * Caixas.LUGARES + i;
			if (g.memoria().vaga() == casa)
				continue;
			todas.set(todas.indexOf(g), g.comMemoria(g.memoria().comVaga(casa)));
			mudou = true;
		}
		return mudou ? new EquipeTreinador(eq.equipe(), List.copyOf(todas), eq.recebeuPena(), eq.escolheuInicial()) : null;
	}
}
