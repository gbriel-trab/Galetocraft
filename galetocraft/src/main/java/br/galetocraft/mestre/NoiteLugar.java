package br.galetocraft.mestre;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Onde fica cada coisa na Noite dos sete. São dois arranjos em volta do mesmo ponto: a roda (os sete em meia-lua em volta
 * do fogo) e, na hora da luta, o palanque atrás da arquibancada, de onde eles assistem por cima do feno.
 *
 * @param centro o bloco do fogo, que é também o meio da arena
 * @param giro   para que lado olha quem está diante da meia-lua, em graus do jogo (0 = sul)
 * @param chaoDasCadeiras  a altura do chão em cada cadeira, contada do centro (4 bits cada)
 * @param chaoDoPalanque   o mesmo no palanque
 */
public record NoiteLugar(BlockPos centro, float giro, int chaoDasCadeiras, int chaoDoPalanque) {
	/** Quem senta em cada cadeira, da esquerda para a direita: o Mestre Terreiro fica no meio. */
	public static final List<String> ORDEM = List.of("braseiro", "mare", "verdejar", "terreiro", "cascalho", "ventania", "faisca");
	/** A meia-lua em volta do fogo e o palanque: raio e graus entre um e outro. */
	private static final double RAIO_RODA = 4.7, PASSO_RODA = 26, RAIO_PALANQUE = 10.2, PASSO_PALANQUE = 17;
	/** Altura do palanque: a cabeça deles aparece entre a última fila da torcida e os cartões da tela da Rinha. */
	public static final double ALTO = 2.1;
	/** Do jogador ao meio da arena, para a frente e para o lado, como em {@code GerenciadorRinhas.iniciar}. */
	private static final double A_FRENTE = 3.9, AO_LADO = 3.4, ATE_O_MEIO = Math.hypot(A_FRENTE, AO_LADO);
	private static final int LADEIRA = 7;

	public Vec3 meio() {
		return Vec3.atBottomCenterOf(centro);
	}

	public Vec3 frente() {
		return rumo(0);
	}

	/** Direção a tantos graus da frente, para a direita de quem olha a meia-lua. */
	private Vec3 rumo(double graus) {
		final double a = Math.toRadians(giro + graus);
		return new Vec3(-Math.sin(a), 0, Math.cos(a));
	}

	/** O ponto do chão da cadeira {@code i}. */
	public Vec3 cadeira(int i) {
		return meio().add(rumo((i - 3) * PASSO_RODA).scale(RAIO_RODA)).add(0, altura(chaoDasCadeiras, i), 0);
	}

	/** O ponto do chão embaixo do lugar {@code i} do palanque. */
	public Vec3 palanque(int i) {
		return meio().add(rumo((i - 3) * PASSO_PALANQUE).scale(RAIO_PALANQUE)).add(0, altura(chaoDoPalanque, i), 0);
	}

	/** O giro de quem senta no lugar {@code i}: de frente para o fogo. */
	public float olhaDaCadeira(int i) {
		return Mth.wrapDegrees((float) (giro + (i - 3) * PASSO_RODA + 180));
	}

	public float olhaDoPalanque(int i) {
		return Mth.wrapDegrees((float) (giro + (i - 3) * PASSO_PALANQUE + 180));
	}

	/** Onde o sorteado para em pé: entre a cadeira dele e o fogo. */
	public Vec3 diante(int i) {
		return meio().add(rumo((i - 3) * PASSO_RODA).scale(2.7));
	}

	/** Um passo à frente da cadeira: onde cada um fica na festa. */
	public Vec3 emPe(int i) {
		return meio().add(rumo((i - 3) * PASSO_RODA).scale(3.6));
	}

	/** Os dois lampiões, nas pontas da meia-lua. */
	public Vec3 lampiao(boolean direita, boolean noPalanque) {
		return meio().add(rumo((noPalanque ? 71 : 102) * (direita ? 1 : -1)).scale(noPalanque ? RAIO_PALANQUE : RAIO_RODA));
	}

	/** De onde eles saem do escuro, todos lado a lado. */
	public Vec3 chegada(int i, double longe) {
		return meio().add(rumo(0).scale(longe + Math.abs(i - 3) * 0.6)).add(rumo(90).scale((i - 3) * 1.8));
	}

	/** De onde sobe um foguete: atrás da meia-lua, de uma ponta (-1) à outra (1). */
	Vec3 doCeu(double lado, double longe) {
		return meio().add(rumo(lado * 52).scale(longe));
	}

	/** Onde o jogador fica durante as lutas: dali a arena sai com o meio no lugar do fogo. */
	public Vec3 doJogador() {
		return meio().subtract(frente().scale(ATE_O_MEIO));
	}

	/** Para onde a arena vai, visto do jogador (veja {@code Desafio.em}). */
	public Vec3 rumoDaLuta() {
		return doJogador().add(frente().scale(A_FRENTE / ATE_O_MEIO * 8)).add(rumo(90).scale(AO_LADO / ATE_O_MEIO * 8));
	}

	private static int altura(int todas, int i) {
		return (todas >> i * 4 & 15) - LADEIRA;
	}

	// ---- achar lugar

	/**
	 * Um lugar aberto diante de quem está em {@code pes}, de preferência para onde ele olha: primeiro o chão plano, depois o
	 * que der (uma árvore atrás do palanque não atrapalha). Nunca em cima do acampamento de um Mestre. Nulo se nada serve.
	 */
	public static NoiteLugar procurar(Level mundo, Vec3 pes, float olhar) {
		final List<AABB> campos = mundo.getEntitiesOfClass(MestreEntity.class, AABB.ofSize(pes, 64, 32, 64), m -> m.campo() != null).stream()
				.map(m -> m.campo().caixa().inflate(RAIO_RODA + 1, 4, RAIO_RODA + 1)).toList();
		for (boolean exigente : new boolean[] { true, false })
			for (double longe : new double[] { ATE_O_MEIO, 9, 14 })
				for (int k : new int[] { 0, 1, -1, 2, -2, 3, -3, 4 }) {
					final float giro = Mth.wrapDegrees(olhar + k * 45);
					final double a = Math.toRadians(giro), x = pes.x - Math.sin(a) * longe, z = pes.z + Math.cos(a) * longe;
					final int y = chao(mundo, x, z);
					final NoiteLugar l = Math.abs(y - pes.y) > 4 || campos.stream().anyMatch(c -> c.contains(x, y, z)) ? null
							: montar(mundo, new BlockPos(Mth.floor(x), y, Mth.floor(z)), giro, exigente);
					if (l != null)
						return l;
				}
		return null;
	}

	private static NoiteLugar montar(Level mundo, BlockPos centro, float giro, boolean exigente) {
		final NoiteLugar l = new NoiteLugar(centro, giro, 0, 0);
		if (desnivel(mundo, l, l.meio()) != 0 || Math.abs(desnivel(mundo, l, l.doJogador())) > 1)
			return null;
		// a arena quer chão quase plano
		for (int g = 0; g < 360; g += 30)
			if (Math.abs(desnivel(mundo, l, l.meio().add(l.rumo(g).scale(3)))) > 1)
				return null;
		int cadeiras = 0, palanque = 0;
		for (int i = 0; i < ORDEM.size(); i++) {
			final int c = desnivel(mundo, l, l.meio().add(l.rumo((i - 3) * PASSO_RODA).scale(RAIO_RODA)));
			final int p = desnivel(mundo, l, l.meio().add(l.rumo((i - 3) * PASSO_PALANQUE).scale(RAIO_PALANQUE)));
			if (Math.abs(c) > (exigente ? 1 : 2) || exigente && Math.abs(p) > 2)
				return null;
			cadeiras |= c + LADEIRA << i * 4;
			palanque |= (Math.abs(p) > 2 ? 0 : p) + LADEIRA << i * 4;
		}
		return new NoiteLugar(centro, giro, cadeiras, palanque);
	}

	/** Quantos blocos o chão sobe ou desce ali, contado do centro (99 = água, ou pedaço de mundo que não carregou). */
	private static int desnivel(Level mundo, NoiteLugar l, Vec3 p) {
		if (!mundo.hasChunkAt(BlockPos.containing(p)))
			return 99;
		final BlockPos chao = BlockPos.containing(p.x, chao(mundo, p.x, p.z), p.z);
		final BlockState embaixo = mundo.getBlockState(chao.below());
		return embaixo.getFluidState().isEmpty() && !embaixo.isAir() ? chao.getY() - l.centro.getY() : 99;
	}

	static int chao(Level mundo, double x, double z) {
		return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
	}
}
