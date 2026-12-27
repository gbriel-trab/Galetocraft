package br.galetocraft.teste;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;

import br.galetocraft.entidade.Vozes;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;

/** Tudo o que o servidor mandou o jogador do teste ouvir: a máquina de teste não tem placa de som. */
public final class Ouvido {
	/** Um som que chegou: o nome, de onde vem, o tick do jogo e como ele toca. */
	public record Som(String nome, Vec3 onde, long quando, float volume, float tom) {
		/** Um galeto abriu o bico para cantar, chamar ou comemorar: na voz dele ou no cacarejo de quem ainda não tem a sua. */
		public boolean canta() {
			return nome.equals("voz.canto") || nome.matches("voz\\.\\w+\\.(canto|chamado|alegria)");
		}

		/** Quem cantou, se foi um canto de propósito, no tom certinho da espécie; nulo no canto à toa, que varia um pouco. */
		public @Nullable String cantor() {
			return quem(Vozes.Som.CANTO);
		}

		/** De quem é este som, no tom certinho da espécie; nulo se não é deste tipo. */
		public @Nullable String quem(Vozes.Som tipo) {
			return ModEntidades.GALOS.stream().map(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath())
					.filter(e -> nome.equals(Vozes.nome(e, tipo)) && tom == Vozes.tom(e, tipo)).findFirst().orElse(null);
		}
	}

	public static final List<Som> SONS = new CopyOnWriteArrayList<>();

	private Ouvido() {}
}
