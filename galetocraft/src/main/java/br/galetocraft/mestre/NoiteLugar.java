package br.galetocraft.mestre;

import java.util.List;
import java.util.function.ToIntFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Onde fica cada coisa na Noite dos Mestres. São dois arranjos em volta do mesmo ponto: a roda (os nove em meia-lua em volta
 * do fogo) e, na hora da luta, o palanque atrás da arquibancada, de onde eles assistem por cima do feno.
 *
 * @param centro o bloco do fogo, que é também o meio da arena
 * @param giro   para que lado olha quem está diante da meia-lua, em graus do jogo (0 = sul)
 * @param chaoDasCadeiras  a altura do chão em cada cadeira, contada do centro (3 bits cada)
 * @param chaoDoPalanque   o mesmo no palanque
 */
public record NoiteLugar(BlockPos centro, float giro, int chaoDasCadeiras, int chaoDoPalanque) {
	/** Quem senta em cada cadeira, da esquerda para a direita: o Mestre Terreiro fica no meio. */
	public static final List<String> ORDEM = List.of("braseiro", "mare", "verdejar", "granizo", "terreiro", "penumbra", "cascalho", "ventania", "faisca");
	/** O lugar do meio. */
	public static final int MEIO = ORDEM.size() / 2;
	/** A meia-lua em volta do fogo e o palanque: raio e graus entre um e outro. */
	private static final double RAIO_RODA = 5.2, PASSO_RODA = 21, RAIO_PALANQUE = 10.2, PASSO_PALANQUE = 13;
	/** Quem luta assiste uns passos à direita: o palanque vira meio lugar para a esquerda, e o leque e o estandarte da arena tapam menos Mestres. */
	private static final double VIRA_PALANQUE = -PASSO_PALANQUE / 2;
	/** Altura do palanque: a cabeça deles aparece entre a última fila da torcida e os cartões da tela da Rinha. */
	public static final double ALTO = 2.1;
	/** Do jogador ao meio da arena, para a frente e para o lado, como em {@code GerenciadorRinhas.iniciar}. */
	private static final double A_FRENTE = 3.9, AO_LADO = 3.4, ATE_O_MEIO = Math.hypot(A_FRENTE, AO_LADO);
	private static final int SEM_CHAO = 99;
	/** A altura de cada cadeira cabe em três bits: de 0 a 7, com {@code LADEIRA} no nível do meio. */
	static final int LADEIRA = 3, BITS = 3;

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
		return meio().add(rumo((i - MEIO) * PASSO_RODA).scale(RAIO_RODA)).add(0, altura(chaoDasCadeiras, i), 0);
	}

	private static double grausNoPalanque(int i) {
		return (i - MEIO) * PASSO_PALANQUE + VIRA_PALANQUE;
	}

	/** O ponto do chão embaixo do lugar {@code i} do palanque. */
	public Vec3 palanque(int i) {
		return meio().add(rumo(grausNoPalanque(i)).scale(RAIO_PALANQUE)).add(0, altura(chaoDoPalanque, i), 0);
	}

	/** O giro de quem senta no lugar {@code i}: de frente para o fogo. */
	public float olhaDaCadeira(int i) {
		return Mth.wrapDegrees((float) (giro + (i - MEIO) * PASSO_RODA + 180));
	}

	public float olhaDoPalanque(int i) {
		return Mth.wrapDegrees((float) (giro + grausNoPalanque(i) + 180));
	}

	/** Onde o sorteado para em pé: entre a cadeira dele e o fogo. */
	public Vec3 diante(int i) {
		return meio().add(rumo((i - MEIO) * PASSO_RODA).scale(2.9));
	}

	/** Um passo à frente da cadeira: onde cada um fica na festa. */
	public Vec3 emPe(int i) {
		return meio().add(rumo((i - MEIO) * PASSO_RODA).scale(4.1));
	}

	/** Os dois lampiões, nas pontas da meia-lua. */
	public Vec3 lampiao(boolean direita, boolean noPalanque) {
		final int lado = direita ? 1 : -1;
		return meio().add(noPalanque ? rumo(71 * lado + VIRA_PALANQUE).scale(RAIO_PALANQUE) : rumo(105 * lado).scale(RAIO_RODA));
	}

	/** De onde eles saem do escuro, todos lado a lado. */
	public Vec3 chegada(int i, double longe) {
		return meio().add(rumo(0).scale(longe + Math.abs(i - MEIO) * 0.5)).add(rumo(90).scale((i - MEIO) * 1.7));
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
		return (todas >> i * BITS & 7) - LADEIRA;
	}

	// ---- achar lugar

	/**
	 * Um lugar aberto diante de quem está em {@code pes}, de preferência para onde ele olha: primeiro o chão plano, depois um
	 * torto e, por fim, o que der (com alguém do palanque enfiado numa árvore ou num barranco). Nunca em cima do acampamento de um Mestre nem do telhado da casa. Nulo se nada serve.
	 */
	public static NoiteLugar procurar(Level mundo, Vec3 pes, float olhar) {
		final List<AABB> campos = mundo.getEntitiesOfClass(MestreEntity.class, AABB.ofSize(pes, 64, 32, 64), m -> m.campo() != null).stream()
				.map(m -> m.campo().caixa().inflate(RAIO_RODA + 1, 4, RAIO_RODA + 1)).toList();
		for (int rigor = 2; rigor >= 0; rigor--)
			for (double longe : new double[] { ATE_O_MEIO, 9, 14 })
				for (int k : new int[] { 0, 1, -1, 2, -2, 3, -3, 4 }) {
					final float giro = Mth.wrapDegrees(olhar + k * 45);
					final double a = Math.toRadians(giro), x = pes.x - Math.sin(a) * longe, z = pes.z + Math.cos(a) * longe;
					final int y = chao(mundo, x, z);
					final NoiteLugar l = Math.abs(y - pes.y) > 4 || telhado(mundo, x, y, z, pes.y) || campos.stream().anyMatch(c -> c.contains(x, y, z)) ? null
							: montar(p -> desnivel(mundo, y, p), new BlockPos(Mth.floor(x), y, Mth.floor(z)), giro, rigor);
					if (l != null)
						return l;
				}
		return null;
	}

	/** Este chão tem vão embaixo na altura do jogador: é o telhado de onde ele está, não o terreiro. */
	private static boolean telhado(Level mundo, double x, int y, double z, double pes) {
		for (int b = Mth.floor(pes + 0.5); b < y - 1; b++) {
			final BlockPos p = BlockPos.containing(x, b, z);
			if (mundo.getBlockState(p).getCollisionShape(mundo, p).isEmpty())
				return true;
		}
		return false;
	}

	/**
	 * A roda com o fogo em {@code centro}, ou nulo se ela não cabe.
	 *
	 * @param desnivel quanto o chão sobe ou desce num ponto ({@link #SEM_CHAO} = não dá para pisar)
	 * @param rigor    2 = tudo quase plano; 1 = o palanque pode ficar num buraco, mas não dentro da terra; 0 = o que der
	 */
	static NoiteLugar montar(ToIntFunction<Vec3> desnivel, BlockPos centro, float giro, int rigor) {
		final NoiteLugar l = new NoiteLugar(centro, giro, 0, 0);
		if (desnivel.applyAsInt(l.meio()) != 0 || Math.abs(desnivel.applyAsInt(l.doJogador())) > 1)
			return null;
		// a arena quer chão quase plano
		for (int g = 0; g < 360; g += 30)
			if (Math.abs(desnivel.applyAsInt(l.meio().add(l.rumo(g).scale(3)))) > 1)
				return null;
		int cadeiras = 0, palanque = 0;
		for (int i = 0; i < ORDEM.size(); i++) {
			final int c = desnivel.applyAsInt(l.meio().add(l.rumo((i - MEIO) * PASSO_RODA).scale(RAIO_RODA)));
			final int p = desnivel.applyAsInt(l.meio().add(l.rumo(grausNoPalanque(i)).scale(RAIO_PALANQUE)));
			if (Math.abs(c) > (rigor == 2 ? 1 : 2) || rigor == 2 && Math.abs(p) > 2 || rigor == 1 && p > 2 && p != SEM_CHAO)
				return null;
			cadeiras |= c + LADEIRA << i * BITS;
			palanque |= (Math.abs(p) > 2 ? 0 : p) + LADEIRA << i * BITS;
		}
		return new NoiteLugar(centro, giro, cadeiras, palanque);
	}

	/** Quantos blocos o chão sobe ou desce ali, contado da altura {@code y} ({@link #SEM_CHAO} = água, ou pedaço de mundo que não carregou). */
	private static int desnivel(Level mundo, int y, Vec3 p) {
		if (!mundo.hasChunkAt(BlockPos.containing(p)))
			return SEM_CHAO;
		final BlockPos chao = BlockPos.containing(p.x, chao(mundo, p.x, p.z), p.z);
		final BlockState embaixo = mundo.getBlockState(chao.below());
		return embaixo.getFluidState().isEmpty() && !embaixo.isAir() ? chao.getY() - y : SEM_CHAO;
	}

	static int chao(Level mundo, double x, double z) {
		return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
	}
}
