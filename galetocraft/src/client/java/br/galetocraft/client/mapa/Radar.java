package br.galetocraft.client.mapa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.client.mapa.Figuras.Marca;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mapa.DadosMapa;
import br.galetocraft.rival.Rivais;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os galetos do mato por perto. A lista é conferida uma vez por tique; onde cada um está, os mapas leem a cada quadro. */
public final class Radar {
	/** Quantos tiques um galeto leva para aparecer, e para sumir depois que foi embora. */
	private static final int SURGE = 8;

	/** Um galeto que o mapa mostra. */
	public static final class Visto {
		public final GaloEntity quem;
		public final Especie especie;
		/** O anel em volta dele, ou null. */
		public @Nullable Marca marca;
		/** A pessoa já encontrou esta espécie? Se não, só o vulto aparece. */
		public boolean conhecido;
		/** O Apito achou este. */
		public boolean destaque;
		private double longe;
		private int forca;
		private boolean aqui;

		private Visto(GaloEntity quem, Especie especie) {
			this.quem = quem;
			this.especie = especie;
		}

		public Vec3 onde(float parte) {
			return quem.getPosition(parte);
		}

		/** A distância do jogador, em blocos. */
		public double longe() {
			return longe;
		}

		/** Dos que ela pode desafiar e pegar agora: nem chefe, nem rival. */
		public boolean solto() {
			return aqui && (marca == null || marca == Marca.ENCANTADO);
		}

		/** 0 a 255: chega e sai aos poucos. */
		public int opacidade(float parte) {
			return Math.clamp((int) ((forca + (aqui ? parte : -parte)) * 255 / SURGE), 0, 255);
		}

		/** Quem importa mais fica por cima e não perde a vaga: destaque, Lenda, chefe, rival, Encantado, espécie nova e os mais perto. */
		private int peso() {
			return destaque ? 0 : marca == Marca.LENDA || marca == Marca.CHEFE ? 1 : marca == Marca.RIVAL ? 2 : marca == Marca.ENCANTADO ? 3 : marca == Marca.VENCIDO ? 4 : conhecido ? 6 : 5;
		}
	}

	private final Map<Integer, Visto> porId = new HashMap<>();
	/** Entidade → até que tique do mundo ela fica acesa. */
	private final Map<Integer, Long> acesos = new HashMap<>();
	private List<Visto> vistos = List.of();

	/** Do mais importante para o menos. */
	public List<Visto> vistos() {
		return vistos;
	}

	public @Nullable Visto achar(int entidade) {
		return porId.get(entidade);
	}

	void acender(int entidade, long ate) {
		acesos.merge(entidade, ate, Math::max);
	}

	void esquecer() {
		porId.clear();
		acesos.clear();
		vistos = List.of();
	}

	/**
	 * @param todos   a regra do mundo e o filtro deixam ver os galetos; sem isso, só os do Apito
	 * @param seguido este aparece mesmo com o filtro desligado; −1 = nenhum
	 */
	void tique(ClientLevel mundo, LocalPlayer eu, boolean todos, int seguido) {
		acesos.values().removeIf(ate -> mundo.getGameTime() >= ate);
		final Descobertas sabe = Descobertas.de(eu);
		final double alcance = DadosMapa.get().alcance();
		porId.values().forEach(v -> v.aqui = false);
		if (todos || seguido >= 0 || !acesos.isEmpty())
			for (Entity e : mundo.entitiesForRendering()) {
				if (!(e instanceof GaloEntity g) || !mostra(g, eu) || !todos && g.getId() != seguido && !acesos.containsKey(g.getId()))
					continue;
				final double longe = Math.sqrt(Mth.square(g.getX() - eu.getX()) + Mth.square(g.getZ() - eu.getZ()));
				final Especie especie = g.dadosEspecie();
				if (longe > alcance || especie == null)
					continue;
				final Visto antes = porId.get(g.getId()), v = antes != null && antes.quem == g ? antes : new Visto(g, especie);
				if (v != antes) {
					// quem renasce ali perto recebe de novo os mesmos galetos, com os mesmos números: o desenho passa para o que vale agora
					v.forca = antes == null ? 0 : antes.forca;
					porId.put(g.getId(), v);
				}
				v.aqui = true;
				v.longe = longe;
				v.destaque = acesos.containsKey(g.getId()) || g.brigando();
				v.conhecido = sabe.conhecimento(especie.id()) != Conhecimento.DESCONHECIDA;
				v.marca = marca(g, especie);
			}
		porId.values().removeIf(v -> (v.forca = Math.min(SURGE, v.forca + (v.aqui ? 1 : -1))) < 0);
		vistos = new ArrayList<>(porId.values());
		vistos.sort(Comparator.comparingInt(Visto::peso).thenComparingDouble(Visto::longe));
	}

	/** Os do mato, à solta: a mesma regra do nível na mira (client/NivelNaMira). Cópia de galeto de alguém e rival dos outros não aparecem. */
	private static boolean mostra(GaloEntity g, LocalPlayer eu) {
		return g.isAlive() && g.selvagem() && g.papel() != Papel.DESPEDIDA && !g.emRinha() && !g.isDesmaiado() && !g.isLevantando() && g.nivelVisto() > 0
				&& (!g.papel().rival() || Rivais.ehRival(g, eu)) && ChefesNoMundo.noMapa(g);
	}

	private static @Nullable Marca marca(GaloEntity g, Especie especie) {
		if (g.papel().rival())
			return g.papel() == Papel.RIVAL ? Marca.RIVAL : Marca.VENCIDO;
		if (g.papel() == Papel.CHEFE)
			return Marca.CHEFE;
		return Regras.lendario(especie.raridade()) ? Marca.LENDA : "Mítico".equals(especie.raridade()) ? Marca.ENCANTADO : null;
	}

	/** Vários que cairiam quase no mesmo ponto do mapa: aparece o mais importante, com o número ao lado. */
	public record Grupo(Visto quem, int quantos) {}

	/**
	 * Junta quem ficaria um em cima do outro: os iguais que se encostam (quem a pessoa não conhece é igual aos outros que ela não
	 * conhece) e os diferentes que se tapam.
	 *
	 * @param vezes    pixels por bloco
	 * @param diametro o do medalhão, em pixels
	 */
	public static List<Grupo> juntar(List<Visto> vistos, double vezes, int diametro) {
		final List<Visto> quem = new ArrayList<>();
		final List<Integer> quantos = new ArrayList<>();
		for (Visto v : vistos) {
			int i = 0;
			for (; i < quem.size(); i++) {
				final Visto a = quem.get(i);
				final double perto = Math.hypot(a.quem.getX() - v.quem.getX(), a.quem.getZ() - v.quem.getZ()) * vezes / diametro;
				final boolean iguais = a.conhecido == v.conhecido && a.marca == v.marca && (a.especie == v.especie || !a.conhecido);
				if (perto < (iguais ? 1 : 0.7))
					break;
			}
			if (i < quem.size())
				quantos.set(i, quantos.get(i) + 1);
			else {
				quem.add(v);
				quantos.add(1);
			}
		}
		final List<Grupo> grupos = new ArrayList<>();
		for (int i = 0; i < quem.size(); i++)
			grupos.add(new Grupo(quem.get(i), quantos.get(i)));
		return grupos;
	}
}
