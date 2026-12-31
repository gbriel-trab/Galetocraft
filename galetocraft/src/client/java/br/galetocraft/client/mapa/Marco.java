package br.galetocraft.client.mapa;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.evento.encantado.Encantados;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Uma coisa parada do mapa: um lugar que o jogo contou, ou uma marca que a pessoa pôs.
 *
 * @param nota a marca, ou null se é um lugar do jogo
 */
public record Marco(String tipo, Identifier desenho, ResourceKey<Level> mundo, BlockPos onde, Component nome, @Nullable Nota nota) {
	static final int NAO_ESPERA = 4;
	/** Com a espécie depois: cada uma tem a sua fileira de figurinhas. */
	static final String REVOADA = "revoada";
	private static final String CAMINHO = "caminho";

	static Marco de(Lugar l) {
		return new Marco(l.tipo(), desenho("lugar_" + l.tipo()), l.mundo(), l.onde(), l.nome(), null);
	}

	static Marco de(Nota n) {
		return new Marco("nota", desenhoDaNota(n.desenho()), n.mundo(), n.onde(), n.nome().isEmpty() ? Textos.t("mapa.nota") : Component.literal(n.nome()), n);
	}

	/** Um lugar de que o compadre falou no Galetário: só está no mapa enquanto a pessoa vai para lá. */
	static Marco caminho(ResourceKey<Level> mundo, BlockPos onde, Component nome) {
		return new Marco(CAMINHO, desenho("lugar_" + CAMINHO), mundo, onde, nome, null);
	}

	private static Identifier desenho(String nome) {
		return GaletocraftMod.id("mapa/" + nome);
	}

	public static Identifier desenhoDaNota(int qual) {
		return desenho("nota_" + qual);
	}

	public Vec3 meio() {
		return Vec3.atBottomCenterOf(onde);
	}

	/** A vez dele na beira dos mapas, quando está longe: 0 é o primeiro da fila, e {@link #NAO_ESPERA} nem entra nela. */
	int vez() {
		return Rumo.ehEste(this) || encantado() ? 0 : tipo.equals("mestre") ? 1 : vila() ? 2 : nota != null ? 3 : NAO_ESPERA;
	}

	/** O evento de um Encantado: some logo, e por isso passa na frente. */
	boolean encantado() {
		return tipo.startsWith(Encantados.TIPO);
	}

	boolean vila() {
		return tipo.equals("vila");
	}

	boolean caminho() {
		return tipo.equals(CAMINHO);
	}

	/** A banca de um comerciante: uma cidade tem muitas, bem juntas. */
	boolean banca() {
		return tipo.equals("comerciante");
	}

	boolean revoada() {
		return tipo.startsWith(REVOADA);
	}

	/** Quem vem pela estrada, gente, o galo que não dorme ou a revoada: o lugar dele muda a cada vez que o servidor conta. */
	private boolean anda() {
		return tipo.equals("galista") || tipo.equals("mascate") || tipo.equals("insone") || revoada();
	}

	/** É o mesmo lugar, mesmo que o nome ou o desenho tenham mudado? Quem anda é o mesmo pelo nome, onde quer que esteja. */
	public boolean mesmo(@Nullable Marco outro) {
		return outro != null && tipo.equals(outro.tipo) && mundo == outro.mundo && (onde.equals(outro.onde) || anda() && nome.equals(outro.nome));
	}
}
